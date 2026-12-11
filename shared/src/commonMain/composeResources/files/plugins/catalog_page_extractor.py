#!/usr/bin/env python3
"""
Omnix Catalog Page Baseline Extractor Plugin (ToolHook.BASELINE_EXTRACTOR).

Captures a catalog page image (from stdin base64 or a local file path), cleans it
(EXIF orientation, autocontrast, sharpen, resize via Pillow when available), extracts
structured catalog prices using Local Ollama Vision or Google Gemini Vision, optionally
saves a CSV or JSON copy to disk, and returns standard Omnix CSV/JSON baseline data on
stdout for immediate pre-flight preview in Omnix.
"""

import argparse
import base64
import csv
import io
import json
import os
import re
import shutil
import ssl
import subprocess
import sys
import tempfile
import urllib.error
import urllib.request
import uuid
from typing import Any, Callable, Dict, List, Optional, Tuple

DEFAULT_OLLAMA_URL = "http://127.0.0.1:11434"
DEFAULT_OLLAMA_MODEL = "qwen2.5vl"
DEFAULT_GEMINI_MODEL = "gemini-2.5-flash"
DEFAULT_OPENCODE_URL = "https://opencode.ai/zen/go/v1"
DEFAULT_OPENCODE_MODEL = "kimi-k2.5"
MAX_IMAGE_EDGE = 2048

SYSTEM_CA_BUNDLES = (
    "/etc/ssl/ca-bundle.pem",
    "/etc/ssl/certs/ca-certificates.crt",
    "/etc/pki/tls/certs/ca-bundle.crt",
    "/etc/ssl/cert.pem",
)


def build_ssl_context() -> ssl.SSLContext:
    """Builds a verified SSLContext, falling back to certifi or system CA bundles when Python's default is missing."""
    defaults = ssl.get_default_verify_paths()
    if defaults.cafile and os.path.isfile(defaults.cafile):
        return ssl.create_default_context()
    try:
        import certifi  # type: ignore

        ca_file = certifi.where()
        if ca_file and os.path.isfile(ca_file):
            return ssl.create_default_context(cafile=ca_file)
    except ImportError:
        pass
    for candidate in SYSTEM_CA_BUNDLES:
        if os.path.isfile(candidate):
            return ssl.create_default_context(cafile=candidate)
    return ssl.create_default_context()


def detect_text_orientation_degrees(img: Any) -> int:
    """
    Detects clockwise rotation degrees (0, 90, 180, 270) needed to make catalog text upright.

    1. Tries Tesseract OSD (`--psm 0`) when available and `osd.traineddata` is installed.
    2. Falls back to morphological text-line elongation (OpenCV) to detect sideways text lines,
       using Tesseract `eng` (if installed) to distinguish 90° CW vs 270° CW (90° CCW).
    """
    osd_rot = _detect_orientation_via_tesseract_osd(img)
    if osd_rot is not None:
        return osd_rot
    if _is_sideways_text_image(img):
        return _choose_upright_quarter_turn(img)
    return 0


def _detect_orientation_via_tesseract_osd(img: Any) -> Optional[int]:
    """Returns clockwise rotation (0/90/180/270) from Tesseract OSD, or None if unavailable."""
    tesseract_bin = shutil.which("tesseract")
    if not tesseract_bin:
        return None
    tmp_path: Optional[str] = None
    try:
        sample = img.convert("L")
        longest = max(sample.size)
        if longest > 1200:
            scale = 1200.0 / float(longest)
            sample = sample.resize((max(1, int(sample.width * scale)), max(1, int(sample.height * scale))))
        with tempfile.NamedTemporaryFile(suffix=".png", delete=False) as tf:
            tmp_path = tf.name
        sample.save(tmp_path, format="PNG")
        proc = subprocess.run(
            [tesseract_bin, tmp_path, "stdout", "--psm", "0"],
            capture_output=True,
            text=True,
            timeout=5,
            check=False,
        )
        if proc.returncode != 0:
            return None
        rot_match = re.search(r"Rotate:\s*(\d+)", proc.stdout)
        conf_match = re.search(r"Orientation confidence:\s*([0-9.]+)", proc.stdout)
        if not rot_match:
            return None
        rot = int(rot_match.group(1)) % 360
        conf = float(conf_match.group(1)) if conf_match else 0.0
        if rot in (0, 90, 180, 270) and (rot == 0 or conf >= 1.5):
            return rot
        return None
    except Exception:
        return None
    finally:
        if tmp_path and os.path.exists(tmp_path):
            try:
                os.unlink(tmp_path)
            except OSError:
                pass


def _is_sideways_text_image(img: Any) -> bool:
    """
    Uses morphological dilation (OpenCV) to compare total horizontal vs vertical text-line
    elongation, filtering out large stamp/coin illustrations. Returns True when text runs vertically.
    """
    try:
        import cv2  # type: ignore
        import numpy as np  # type: ignore
    except ImportError:
        return False

    try:
        gray = np.array(img.convert("L"))
        longest = max(gray.shape)
        if longest < 64:
            return False
        scale = min(1.0, 800.0 / float(longest))
        if scale < 1.0:
            gray = cv2.resize(gray, (max(1, int(gray.shape[1] * scale)), max(1, int(gray.shape[0] * scale))))
        bw = cv2.adaptiveThreshold(gray, 255, cv2.ADAPTIVE_THRESH_GAUSSIAN_C, cv2.THRESH_BINARY_INV, 21, 12)
        kh = cv2.getStructuringElement(cv2.MORPH_RECT, (15, 2))
        kv = cv2.getStructuringElement(cv2.MORPH_RECT, (2, 15))
        dh = cv2.dilate(bw, kh)
        dv = cv2.dilate(bw, kv)
        nh, _, sh, _ = cv2.connectedComponentsWithStats(dh)
        nv, _, sv, _ = cv2.connectedComponentsWithStats(dv)
        horiz_score = sum(
            int(sh[i, cv2.CC_STAT_WIDTH])
            for i in range(1, nh)
            if sh[i, cv2.CC_STAT_HEIGHT] < 45 and sh[i, cv2.CC_STAT_WIDTH] > 3 * sh[i, cv2.CC_STAT_HEIGHT]
        )
        vert_score = sum(
            int(sv[i, cv2.CC_STAT_HEIGHT])
            for i in range(1, nv)
            if sv[i, cv2.CC_STAT_WIDTH] < 45 and sv[i, cv2.CC_STAT_HEIGHT] > 3 * sv[i, cv2.CC_STAT_WIDTH]
        )
        return vert_score > horiz_score * 1.25 and vert_score > 200
    except Exception:
        return False


def _choose_upright_quarter_turn(img: Any) -> int:
    """
    When an image is detected as sideways, compares OCR readability at 270° CW (90° CCW) vs
    90° CW using Tesseract if available; defaults to 270° CW (standard landscape phone photo).
    """
    tesseract_bin = shutil.which("tesseract")
    if not tesseract_bin:
        return 270

    def ocr_word_score(rot_cw: int) -> int:
        tmp_path: Optional[str] = None
        try:
            rotated = img.convert("L").rotate(-rot_cw, expand=True)
            longest = max(rotated.size)
            if longest > 1000:
                scale = 1000.0 / float(longest)
                rotated = rotated.resize((max(1, int(rotated.width * scale)), max(1, int(rotated.height * scale))))
            with tempfile.NamedTemporaryFile(suffix=".png", delete=False) as tf:
                tmp_path = tf.name
            rotated.save(tmp_path, format="PNG")
            proc = subprocess.run(
                [tesseract_bin, tmp_path, "stdout", "--psm", "6"],
                capture_output=True,
                text=True,
                timeout=5,
                check=False,
            )
            if proc.returncode != 0:
                return 0
            # Count readable alphanumeric tokens of length >= 2
            return sum(len(tok) for tok in re.findall(r"[A-Za-z0-9]{2,}", proc.stdout))
        except Exception:
            return 0
        finally:
            if tmp_path and os.path.exists(tmp_path):
                try:
                    os.unlink(tmp_path)
                except OSError:
                    pass

    score_270 = ocr_word_score(270)
    score_90 = ocr_word_score(90)
    return 90 if score_90 > score_270 else 270


def detect_fine_skew_ccw_degrees(img: Any) -> float:
    """
    Detects small page tilt in [-12°, +12°] and returns the counter-clockwise rotation
    degrees (for `PIL.Image.rotate`) needed to level horizontal text and price leader lines.

    Masks out high-saturation regions (colored stamp illustrations, desk background) and
    large non-text blobs, then maximizes row-projection transition sharpness.
    Returns 0.0 when OpenCV/NumPy are unavailable or the image is already level.
    """
    try:
        import cv2  # type: ignore
        import numpy as np  # type: ignore
    except ImportError:
        return 0.0

    try:
        rgb = np.array(img.convert("RGB"))
        longest = max(rgb.shape[:2])
        if longest < 120:
            return 0.0
        scale = min(1.0, 900.0 / float(longest))
        if scale < 1.0:
            rgb = cv2.resize(
                rgb,
                (max(1, int(rgb.shape[1] * scale)), max(1, int(rgb.shape[0] * scale))),
            )

        hsv = cv2.cvtColor(rgb, cv2.COLOR_RGB2HSV)
        gray = cv2.cvtColor(rgb, cv2.COLOR_RGB2GRAY)

        sat_mask = cv2.dilate(
            (hsv[:, :, 1] > 80).astype(np.uint8) * 255,
            np.ones((25, 25), np.uint8),
        ) > 0
        bw = cv2.adaptiveThreshold(
            gray,
            255,
            cv2.ADAPTIVE_THRESH_GAUSSIAN_C,
            cv2.THRESH_BINARY_INV,
            21,
            14,
        )
        bw[sat_mask] = 0

        num_labels, labels, stats, _ = cv2.connectedComponentsWithStats(bw)
        text_bw = np.zeros_like(bw)
        for i in range(1, num_labels):
            wc = int(stats[i, cv2.CC_STAT_WIDTH])
            hc = int(stats[i, cv2.CC_STAT_HEIGHT])
            area = int(stats[i, cv2.CC_STAT_AREA])
            if 2 <= area <= 1500 and hc <= 35 and wc <= 40:
                text_bw[labels == i] = 255

        if int(np.count_nonzero(text_bw)) < 150:
            return 0.0

        h, w = text_bw.shape
        center = (w / 2.0, h / 2.0)

        def sharpness(angle: float) -> float:
            matrix = cv2.getRotationMatrix2D(center, angle, 1.0)
            rot = cv2.warpAffine(text_bw, matrix, (w, h), flags=cv2.INTER_NEAREST, borderValue=0)
            row_sums = rot.sum(axis=1, dtype=np.float64)
            diffs = np.diff(row_sums)
            return float(np.mean(diffs * diffs))

        zero_score = sharpness(0.0)
        if zero_score <= 0.0:
            return 0.0

        best_coarse = max(range(-12, 13), key=sharpness)
        fine_candidates = [best_coarse + k * 0.25 for k in range(-4, 5)]
        best_angle = max(fine_candidates, key=sharpness)
        best_score = sharpness(best_angle)

        if abs(best_angle) < 0.5 or best_score <= zero_score * 1.10:
            return 0.0
        return float(best_angle)
    except Exception:
        return 0.0


def clean_image_bytes(
    raw_bytes: bytes,
    mime_type: str = "image/jpeg",
    max_edge: int = MAX_IMAGE_EDGE,
) -> Tuple[bytes, str, List[str]]:
    """Pre-cleans a catalog page photo using Pillow if installed; falls back cleanly otherwise."""
    warnings: List[str] = []
    try:
        from PIL import Image, ImageFilter, ImageOps  # type: ignore
    except ImportError:
        warnings.append("Pillow (PIL) is not installed; skipping image rotation/contrast cleaning.")
        return raw_bytes, mime_type, warnings

    try:
        with Image.open(io.BytesIO(raw_bytes)) as img:
            img = ImageOps.exif_transpose(img)
            if img.mode != "RGB":
                img = img.convert("RGB")
            auto_rot = detect_text_orientation_degrees(img)
            if auto_rot in (90, 180, 270):
                # PIL rotate() is counter-clockwise, so negate clockwise degrees
                img = img.rotate(-auto_rot, expand=True)
            fine_ccw = detect_fine_skew_ccw_degrees(img)
            if abs(fine_ccw) >= 0.5:
                resampling_rot = getattr(Image, "Resampling", Image).BICUBIC
                img = img.rotate(fine_ccw, resample=resampling_rot, expand=True, fillcolor=(255, 255, 255))
            w, h = img.size
            longest = max(w, h)
            if longest > max_edge and longest > 0:
                scale = max_edge / float(longest)
                new_size = (max(1, int(w * scale)), max(1, int(h * scale)))
                resampling = getattr(Image, "Resampling", Image).LANCZOS
                img = img.resize(new_size, resampling)
            img = ImageOps.autocontrast(img, cutoff=1)
            img = img.filter(ImageFilter.SHARPEN)
            out = io.BytesIO()
            img.save(out, format="JPEG", quality=90, optimize=True)
            return out.getvalue(), "image/jpeg", warnings
    except Exception as exc:
        warnings.append(f"Image cleaning failed ({exc}); using original image.")
        return raw_bytes, mime_type, warnings


def is_stanley_gibbons_gbp(
    publisher_name: Optional[str],
    currency_code: str,
) -> bool:
    """Returns True when extracting a Stanley Gibbons catalog priced in GBP."""
    if str(currency_code or "").strip().upper() != "GBP":
        return False
    pub = str(publisher_name or "").strip().lower()
    return (
        "gibbons" in pub
        or "concise" in pub
        or pub in ("sg", "s.g.", "s.g")
        or pub.startswith("sg ")
        or pub.startswith("sg-")
    )


def normalize_stanley_gibbons_price(val: Any) -> Any:
    """
    Converts a single extracted Stanley Gibbons GBP price into decimal pounds.

    In Stanley Gibbons catalogs:
    - Bare 1-2 digit integers without a £ sign or decimal/middle dot (e.g. 30, '30', '30p')
      are pence -> 0.30 GBP.
    - Prices with a decimal/middle dot (e.g. '30·00', '30.00', 30.0) are pounds -> 30.0 GBP.
    - Prices with a £ prefix (e.g. '£30', '£120', '£22000') or >= 100 are whole pounds.
    """
    if val is None or isinstance(val, bool):
        return val
    if isinstance(val, int):
        if 10 <= val <= 99:
            return round(val / 100.0, 2)
        return val
    if isinstance(val, float):
        return val
    if isinstance(val, str):
        s = val.strip().replace("·", ".").replace("∙", ".").replace(",", "")
        if not s:
            return val
        if s.startswith("£"):
            num = s[1:].strip()
            try:
                return float(num)
            except ValueError:
                return val
        pence_candidate = s.rstrip(".")
        if pence_candidate.lower().endswith("p") and pence_candidate[:-1].strip().isdigit():
            return round(int(pence_candidate[:-1].strip()) / 100.0, 2)
        if re.fullmatch(r"\d{1,2}", s):
            n = int(s)
            return round(n / 100.0, 2) if 10 <= n <= 99 else float(n)
        if re.fullmatch(r"\d+(?:\.\d+)?", s):
            return float(s)
    return val


def normalize_stanley_gibbons_gbp_prices(
    baselines: List[Dict[str, Any]],
    publisher_name: Optional[str],
    currency_code: str,
) -> List[Dict[str, Any]]:
    """Normalizes bare 1-2 digit pence integers to decimal pounds for Stanley Gibbons GBP scans."""
    if not is_stanley_gibbons_gbp(publisher_name, currency_code):
        return baselines
    normalized_rows: List[Dict[str, Any]] = []
    for row in baselines:
        updated = dict(row)
        for key, val in row.items():
            if key == "catalog_code":
                continue
            updated[key] = normalize_stanley_gibbons_price(val)
        normalized_rows.append(updated)
    return normalized_rows


def build_extraction_prompt(
    publisher_name: Optional[str],
    country_name: Optional[str],
    edition_year: Optional[int],
    currency_code: str,
    default_mint_state: str,
) -> str:
    """Builds a concise structured-output prompt for extracting catalog price tables."""
    pub = publisher_name or "collectibles catalog"
    country = country_name or "the shown country"
    year_str = f" ({edition_year})" if edition_year else ""
    mint_hint = "Unmounted Mint (MNH)" if default_mint_state == "mint_unhinged" else "Mounted Mint (MH)"
    if is_stanley_gibbons_gbp(publisher_name, currency_code):
        price_rule = (
            "- Copy prices verbatim as strings: \"30\" or \"75\" (no dot = pence), "
            "\"2.50\" or \"12.00\" (with centered dot = pounds, keep .00), \"£500\" (whole pounds). "
            "Use null for blank, —, or † (still include the row if the other column has a price).\n"
        )
        example_json = (
            '{"baselines": [{"catalog_code": "901", "mint": "2.50", "used": "40"}, '
            '{"catalog_code": "902", "mint": "30", "used": "75"}, '
            '{"catalog_code": "902a", "mint": "£500", "used": null}]}\n'
        )
    else:
        price_rule = (
            "- Normalize prices to numbers in the catalog currency (treat middle dots like 4·50 as 4.50). "
            "Use null for blank, —, or †.\n"
        )
        example_json = (
            '{"baselines": [{"catalog_code": "901", "mint": 0.30, "used": 0.30}, '
            '{"catalog_code": "901a", "mint": 500, "used": null}]}\n'
        )
    return (
        f"Extract the catalog price table from this {pub}{year_str} ({currency_code}) page for {country}.\n"
        f"Each row has: catalog number on the left, description in the middle, and TWO price columns on the far right (left = {mint_hint}, right = Used).\n"
        "Rules:\n"
        "- Extract EVERY priced row from the very first priced line at the top down to the bottom across all blocks.\n"
        "- Read each catalog_code verbatim including italic suffix letters attached to a number (e.g. 904a); never auto-increment sequential numbers.\n"
        "- Combine indented variety letters (a., b., Wi.) with the parent number above them (e.g. 902a, 902b). "
        "If a variety letter appears at the very top before any full number, output just the letter (e.g. \"b\").\n"
        f"{price_rule}"
        "- Keep each row's catalog_code aligned horizontally with its own prices (never shift prices from an adjacent row).\n"
        "- When a row starts with two numbers (e.g. '901  134  ½d. green'), the FIRST (leftmost, normal-weight) number is catalog_code ('901'); IGNORE the second bold design-type number ('134').\n"
        "- Ignore dates (e.g. 29.12.47), face values (e.g. 1s., 3d.), and 'Set of N' lines.\n"
        "Return ONLY valid JSON (format example only — extract actual codes/prices from the image):\n"
        f"{example_json}"
    )


def strip_json_fences(raw_text: str) -> str:
    """Removes optional markdown code fences surrounding a JSON response."""
    text = raw_text.strip()
    fence_match = re.search(r"```(?:json)?\s*([\s\S]*?)```", text, re.IGNORECASE)
    if fence_match:
        return fence_match.group(1).strip()
    return text


CATALOG_CODE_KEYS = (
    "catalog_code",
    "catalog_number",
    "catalogue_code",
    "catalogue_number",
    "catalog_ref",
    "cat_no",
    "code",
    "number",
    "no",
    "sg",
    "sg_number",
    "km",
    "pick",
    "scott",
    "michel",
    "id",
)

NON_CODE_KEYS = frozenset(
    {
        "mint",
        "used",
        "mnh",
        "mh",
        "price",
        "value",
        "currency",
        "currency_code",
        "label",
        "face_value",
        "description",
        "notes",
        "note",
        "grade",
        "condition",
        "state",
    }
)

IGNORED_METADATA_KEYS = frozenset(
    {
        "label",
        "description",
        "face_value",
        "notes",
        "note",
        "title",
        "design",
        "colour",
        "color",
    }
)


def _find_catalog_code_entry(entry: Dict[str, Any]) -> Tuple[Optional[str], str]:
    """Finds the catalog code key and cleaned value in a parsed AI baseline row dict."""
    lower_map = {str(k).strip().lower(): k for k in entry.keys()}
    for candidate_key in CATALOG_CODE_KEYS:
        orig_key = lower_map.get(candidate_key)
        if orig_key is not None and entry.get(orig_key) is not None:
            val_str = str(entry.get(orig_key)).strip().rstrip(".")
            if val_str:
                return orig_key, val_str

    # Fallback for model-invented code keys like "catalog_stamp_code", "stamp_code", "sg_code"
    for lower_key, orig_key in lower_map.items():
        if lower_key in NON_CODE_KEYS:
            continue
        if (
            "catalog" in lower_key
            or lower_key.startswith("cat_")
            or lower_key.endswith("_code")
            or lower_key.endswith("_number")
            or lower_key.endswith("_no")
            or lower_key.endswith("_ref")
        ):
            if entry.get(orig_key) is not None:
                val_str = str(entry.get(orig_key)).strip().rstrip(".")
                if val_str:
                    return orig_key, val_str

    return None, ""


def parse_ai_baselines_json(raw_text: str) -> List[Dict[str, Any]]:
    """Parses the AI vision model's JSON response into a list of baseline row dicts."""
    cleaned = strip_json_fences(raw_text)
    data = json.loads(cleaned)
    if isinstance(data, list):
        items = data
    elif isinstance(data, dict):
        items = None
        for wrapper_key in ("baselines", "items", "rows", "entries", "prices", "stamps", "coins", "banknotes", "data"):
            candidate = data.get(wrapper_key)
            if isinstance(candidate, list):
                items = candidate
                break
        if items is None:
            for val in data.values():
                if isinstance(val, list) and (not val or isinstance(val[0], dict)):
                    items = val
                    break
        if items is None:
            items = []
    else:
        raise ValueError("AI response root must be a JSON object or array.")

    if not isinstance(items, list):
        raise ValueError("AI response 'baselines' field must be a JSON array.")

    result: List[Dict[str, Any]] = []
    for entry in items:
        if not isinstance(entry, dict):
            continue
        matched_code_key, code = _find_catalog_code_entry(entry)
        if not code:
            continue
        normalized: Dict[str, Any] = {"catalog_code": code}
        for key, val in entry.items():
            if key == matched_code_key or val is None or str(key).strip().lower() in IGNORED_METADATA_KEYS:
                continue
            if isinstance(val, str):
                cleaned_val = val.strip()
                if cleaned_val in ("", "-", "—", "–", "†", "‡", "null", "N/A"):
                    continue
                val = cleaned_val.replace("·", ".").replace("∙", ".")
            normalized[key] = val
        if len(normalized) > 1:
            result.append(normalized)
    return result


def resolve_leading_orphan_varieties(
    baselines: List[Dict[str, Any]],
    continuation_parent_code: Optional[str] = None,
) -> Tuple[List[Dict[str, Any]], List[str]]:
    """
    Resolves leading top-of-column variety suffixes (e.g. 'b', 'Wi') that appear before the first
    full numbered catalog entry, using either [continuation_parent_code] from the previous column
    or inferring `(first_number - 1)` from the following sequential entry.
    """
    if not baselines:
        return baselines, []

    orphan_indices: List[int] = []
    first_full_code: Optional[str] = None
    for idx, row in enumerate(baselines):
        code = str(row.get("catalog_code") or "").strip()
        if re.fullmatch(r"[A-Za-z]{1,4}\.?", code):
            orphan_indices.append(idx)
        else:
            first_full_code = code
            break

    if not orphan_indices and not any(
        re.fullmatch(r"[A-Za-z]{1,4}\.?", str(row.get("catalog_code") or "").strip()) for row in baselines
    ):
        return baselines, []

    updated = [dict(row) for row in baselines]
    warnings: List[str] = []

    if orphan_indices:
        explicit_parent = (continuation_parent_code or "").strip()
        inferred_parent: Optional[str] = None
        source_desc = ""
        if explicit_parent:
            inferred_parent = explicit_parent
            source_desc = f"previous column parent '{explicit_parent}'"
        elif first_full_code:
            match = re.match(r"^([^0-9]*)(\d+)", first_full_code)
            if match:
                prefix, num_str = match.group(1), match.group(2)
                num_val = int(num_str)
                if num_val > 1:
                    inferred_parent = f"{prefix}{num_val - 1}"
                    source_desc = f"following item '{first_full_code}'"

        if inferred_parent:
            mappings: List[str] = []
            for idx in orphan_indices:
                raw_suffix = str(updated[idx]["catalog_code"]).strip().rstrip(".")
                resolved_code = f"{inferred_parent}{raw_suffix}"
                updated[idx]["catalog_code"] = resolved_code
                mappings.append(f"'{raw_suffix}' -> '{resolved_code}'")
            warnings.append(
                f"Resolved leading continuation variet{'y' if len(mappings) == 1 else 'ies'} "
                f"({', '.join(mappings)}) from {source_desc} — verify before importing."
            )

    # Also resolve any mid-list indented variety suffixes (e.g. 'a.', 'b.' after '491')
    current_parent_base: Optional[str] = None
    for row in updated:
        code = str(row.get("catalog_code") or "").strip()
        if re.fullmatch(r"[A-Za-z]{1,4}\.?", code):
            if current_parent_base:
                row["catalog_code"] = f"{current_parent_base}{code.rstrip('.')}"
        else:
            base_match = re.match(r"^([^0-9]*\d+)", code)
            if base_match:
                current_parent_base = base_match.group(1)

    return updated, warnings


def extract_http_error_message(err_body: str, fallback: str = "") -> str:
    """Extracts a human-readable error message from a JSON (Gemini/Ollama) or plain-text HTTP error body."""
    raw = (err_body or "").strip()
    if raw:
        try:
            parsed = json.loads(raw)
            if isinstance(parsed, dict):
                err_field = parsed.get("error")
                if isinstance(err_field, dict) and err_field.get("message"):
                    return str(err_field["message"]).strip()
                if isinstance(err_field, str) and err_field.strip():
                    return err_field.strip()
                if isinstance(parsed.get("message"), str) and parsed["message"].strip():
                    return parsed["message"].strip()
        except Exception:
            pass
        compact = " ".join(raw.split())
        return compact[:300]
    return fallback


def call_ollama_vision(
    image_b64: str,
    prompt: str,
    ollama_url: str = DEFAULT_OLLAMA_URL,
    model: str = DEFAULT_OLLAMA_MODEL,
) -> str:
    """Calls a local Ollama vision model via /api/chat and returns the assistant JSON content."""
    endpoint = ollama_url.rstrip("/") + "/api/chat"
    payload = {
        "model": model,
        "stream": False,
        "format": "json",
        "options": {"temperature": 0.0},
        "messages": [
            {
                "role": "user",
                "content": prompt,
                "images": [image_b64],
            }
        ],
    }
    req = urllib.request.Request(
        endpoint,
        data=json.dumps(payload).encode("utf-8"),
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=180, context=build_ssl_context()) as resp:
            body = json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as exc:
        err_body = exc.read().decode("utf-8", errors="replace")
        msg = extract_http_error_message(err_body, fallback=str(exc.reason))
        raise RuntimeError(f"Ollama (HTTP {exc.code}): {msg}") from exc
    except urllib.error.URLError as exc:
        raise RuntimeError(f"Could not reach Ollama at {endpoint}: {exc}") from exc

    message = body.get("message") or {}
    content = message.get("content") or body.get("response")
    if not content:
        raise RuntimeError("Ollama returned an empty response.")
    return str(content)


def call_gemini_vision(
    image_b64: str,
    mime_type: str,
    prompt: str,
    api_key: str,
    model: str = DEFAULT_GEMINI_MODEL,
) -> str:
    """Calls Google Gemini generateContent API with inline image data and JSON output mode."""
    if not api_key:
        raise ValueError("Gemini API key is required. Configure it in Omnix Settings -> APIs.")
    endpoint = (
        f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent"
        f"?key={api_key}"
    )
    payload = {
        "contents": [
            {
                "parts": [
                    {"text": prompt},
                    {"inline_data": {"mime_type": mime_type, "data": image_b64}},
                ]
            }
        ],
        "generationConfig": {
            "responseMimeType": "application/json",
            "temperature": 0.0,
        },
    }
    req = urllib.request.Request(
        endpoint,
        data=json.dumps(payload).encode("utf-8"),
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=120, context=build_ssl_context()) as resp:
            body = json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as exc:
        err_body = exc.read().decode("utf-8", errors="replace")
        msg = extract_http_error_message(err_body, fallback=str(exc.reason))
        raise RuntimeError(f"Gemini API (HTTP {exc.code}): {msg}") from exc
    except urllib.error.URLError as exc:
        raise RuntimeError(f"Could not reach Gemini API: {exc}") from exc

    candidates = body.get("candidates") or []
    if not candidates:
        raise RuntimeError("Gemini returned no candidates.")
    parts = (candidates[0].get("content") or {}).get("parts") or []
    texts = [str(p.get("text", "")) for p in parts if isinstance(p, dict) and p.get("text")]
    if not texts:
        raise RuntimeError("Gemini returned an empty text response.")
    return "\n".join(texts)


def call_opencode_vision(
    image_b64: str,
    mime_type: str,
    prompt: str,
    api_key: str,
    opencode_url: str = DEFAULT_OPENCODE_URL,
    model: str = DEFAULT_OPENCODE_MODEL,
) -> str:
    """Calls OpenCode Go / Zen (OpenAI-compatible /chat/completions) with a base64 image."""
    if not api_key:
        raise ValueError("OpenCode API key is required. Configure it in Omnix Settings -> APIs.")
    base = (opencode_url or DEFAULT_OPENCODE_URL).strip().rstrip("/")
    endpoint = base if base.endswith("/chat/completions") else f"{base}/chat/completions"
    payload = {
        "model": model,
        "temperature": 0.0,
        "messages": [
            {
                "role": "user",
                "content": [
                    {"type": "text", "text": prompt},
                    {
                        "type": "image_url",
                        "image_url": {"url": f"data:{mime_type};base64,{image_b64}"},
                    },
                ],
            }
        ],
    }
    session_id = f"omnix-{uuid.uuid4()}"
    req = urllib.request.Request(
        endpoint,
        data=json.dumps(payload).encode("utf-8"),
        headers={
            "Content-Type": "application/json",
            "Authorization": f"Bearer {api_key}",
            "x-opencode-session": session_id,
            "x-opencode-request": str(uuid.uuid4()),
            "User-Agent": "Omnix/1.0",
        },
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=120, context=build_ssl_context()) as resp:
            body = json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as exc:
        err_body = exc.read().decode("utf-8", errors="replace")
        msg = extract_http_error_message(err_body, fallback=str(exc.reason))
        raise RuntimeError(f"OpenCode API (HTTP {exc.code}): {msg}") from exc
    except urllib.error.URLError as exc:
        raise RuntimeError(f"Could not reach OpenCode API at {endpoint}: {exc}") from exc

    choices = body.get("choices") or []
    if not choices:
        raise RuntimeError("OpenCode returned no choices.")
    message = choices[0].get("message") or {}
    content = message.get("content")
    if isinstance(content, list):
        texts = [str(p.get("text", "")) for p in content if isinstance(p, dict) and p.get("text")]
        content = "\n".join(texts)
    if not content:
        raise RuntimeError("OpenCode returned an empty response.")
    return str(content)


def format_baselines_output(
    baselines: List[Dict[str, Any]],
    output_format: str,
    catalog_source: str,
    edition_year: Optional[int],
    currency_code: str,
    country_name: Optional[str],
) -> Tuple[str, str]:
    """Formats extracted baseline rows into standard Omnix JSON or CSV."""
    fmt = (output_format or "json").strip().lower()
    if fmt == "csv":
        extra_keys: List[str] = []
        for row in baselines:
            for key in row.keys():
                if key != "catalog_code" and key not in extra_keys:
                    extra_keys.append(key)
        fieldnames = ["catalog_code"] + (extra_keys or ["mint", "used"])
        buf = io.StringIO()
        writer = csv.DictWriter(buf, fieldnames=fieldnames, extrasaction="ignore")
        writer.writeheader()
        for row in baselines:
            writer.writerow({k: ("" if row.get(k) is None else row.get(k)) for k in fieldnames})
        return "csv", buf.getvalue()

    wrapper: Dict[str, Any] = {
        "catalog_source": catalog_source,
        "currency": currency_code,
        "baselines": baselines,
    }
    if edition_year is not None:
        wrapper["edition_year"] = edition_year
    if country_name:
        wrapper["country"] = country_name
    return "json", json.dumps(wrapper, indent=2)


def load_input_image(request: Dict[str, Any]) -> Tuple[bytes, str]:
    """Loads raw image bytes from request['imageBase64'] or request['imagePath']."""
    b64 = request.get("imageBase64")
    mime_type = str(request.get("mimeType") or "image/jpeg")
    if b64:
        clean_b64 = str(b64).split(",", 1)[-1].strip()
        return base64.b64decode(clean_b64), mime_type

    img_path = request.get("imagePath")
    if img_path:
        path_str = str(img_path).strip()
        if not os.path.isfile(path_str):
            raise FileNotFoundError(f"Image file not found: {path_str}")
        lower = path_str.lower()
        if lower.endswith(".png"):
            mime_type = "image/png"
        elif lower.endswith(".webp"):
            mime_type = "image/webp"
        else:
            mime_type = "image/jpeg"
        with open(path_str, "rb") as fh:
            return fh.read(), mime_type

    raise ValueError("Provide either 'imageBase64' or 'imagePath' in the plugin request.")


def resolve_non_colliding_path(target_path: str) -> str:
    """Appends _2, _3, ... if target_path already exists so multi-page scans never overwrite."""
    if not os.path.exists(target_path):
        return target_path
    stem, ext = os.path.splitext(target_path)
    counter = 2
    while True:
        candidate = f"{stem}_{counter}{ext}"
        if not os.path.exists(candidate):
            return candidate
        counter += 1


def process_request(
    request: Dict[str, Any],
    vision_caller: Optional[Callable[[str, str, str, Dict[str, Any]], str]] = None,
) -> Dict[str, Any]:
    """End-to-end plugin execution pipeline (injectable vision_caller for unit tests)."""
    warnings: List[str] = []
    saved_image_path: Optional[str] = None
    try:
        raw_bytes, mime_type = load_input_image(request)
        cleaned_bytes, cleaned_mime, clean_warnings = clean_image_bytes(raw_bytes, mime_type)
        warnings.extend(clean_warnings)

        requested_image_path = request.get("saveImagePath")
        if requested_image_path:
            img_target = str(requested_image_path).strip()
            if img_target:
                img_parent = os.path.dirname(img_target)
                if img_parent:
                    os.makedirs(img_parent, exist_ok=True)
                unique_img_target = resolve_non_colliding_path(img_target)
                with open(unique_img_target, "wb") as img_fh:
                    img_fh.write(cleaned_bytes)
                saved_image_path = unique_img_target

        cleaned_b64 = base64.b64encode(cleaned_bytes).decode("ascii")

        publisher_name = request.get("publisherName") or "Catalog"
        country_name = request.get("countryName")
        edition_year = request.get("editionYear")
        currency_code = str(request.get("currencyCode") or "GBP").upper()
        default_mint_state = str(request.get("defaultMintState") or "mint_unhinged")
        provider = str(request.get("aiProvider") or "ollama").strip().lower()
        output_format = str(request.get("outputFormat") or "json").strip().lower()

        prompt = build_extraction_prompt(
            publisher_name=publisher_name,
            country_name=country_name,
            edition_year=edition_year,
            currency_code=currency_code,
            default_mint_state=default_mint_state,
        )

        if vision_caller is not None:
            raw_ai_text = vision_caller(cleaned_b64, cleaned_mime, prompt, request)
        elif provider == "gemini":
            model = str(request.get("aiModel") or DEFAULT_GEMINI_MODEL).strip()
            api_key = str(request.get("geminiApiKey") or os.environ.get("GEMINI_API_KEY") or "").strip()
            raw_ai_text = call_gemini_vision(cleaned_b64, cleaned_mime, prompt, api_key, model)
        elif provider == "opencode":
            model = str(request.get("aiModel") or DEFAULT_OPENCODE_MODEL).strip()
            api_key = str(request.get("opencodeApiKey") or os.environ.get("OPENCODE_API_KEY") or "").strip()
            opencode_url = str(request.get("opencodeUrl") or DEFAULT_OPENCODE_URL).strip()
            raw_ai_text = call_opencode_vision(cleaned_b64, cleaned_mime, prompt, api_key, opencode_url, model)
        else:
            model = str(request.get("aiModel") or DEFAULT_OLLAMA_MODEL).strip()
            ollama_url = str(request.get("ollamaUrl") or DEFAULT_OLLAMA_URL).strip()
            raw_ai_text = call_ollama_vision(cleaned_b64, prompt, ollama_url, model)

        baselines = parse_ai_baselines_json(raw_ai_text)
        baselines = normalize_stanley_gibbons_gbp_prices(
            baselines=baselines,
            publisher_name=publisher_name,
            currency_code=currency_code,
        )
        baselines, continuation_warnings = resolve_leading_orphan_varieties(
            baselines=baselines,
            continuation_parent_code=request.get("continuationParentCode"),
        )
        warnings.extend(continuation_warnings)
        seen_codes: set = set()
        duplicate_codes: List[str] = []
        for row in baselines:
            c = str(row.get("catalog_code") or "").strip()
            if c in seen_codes and c not in duplicate_codes:
                duplicate_codes.append(c)
            seen_codes.add(c)
        if duplicate_codes:
            warnings.append(
                f"AI returned duplicate catalog code(s) ({', '.join(duplicate_codes[:5])}) — "
                "verify row alignment against the image before importing."
            )
        if not baselines:
            snippet = " ".join((raw_ai_text or "").split())[:220]
            warnings.append(
                f"AI model returned 0 catalog price rows from this image. Raw response: {snippet or '(empty)'}"
            )

        fmt, formatted_content = format_baselines_output(
            baselines=baselines,
            output_format=output_format,
            catalog_source=str(publisher_name),
            edition_year=edition_year,
            currency_code=currency_code,
            country_name=country_name,
        )

        saved_path: Optional[str] = None
        requested_save_path = request.get("saveOutputPath")
        if requested_save_path:
            save_target = str(requested_save_path).strip()
            if save_target:
                parent = os.path.dirname(save_target)
                if parent:
                    os.makedirs(parent, exist_ok=True)
                unique_target = resolve_non_colliding_path(save_target)
                with open(unique_target, "w", encoding="utf-8") as fh:
                    fh.write(formatted_content)
                saved_path = unique_target

        return {
            "status": "success",
            "format": fmt,
            "content": formatted_content,
            "savedPath": saved_path,
            "savedImagePath": saved_image_path,
            "warnings": warnings,
            "error": None,
        }
    except Exception as exc:
        return {
            "status": "error",
            "format": str(request.get("outputFormat") or "json"),
            "content": None,
            "savedPath": None,
            "savedImagePath": saved_image_path,
            "warnings": warnings,
            "error": str(exc),
        }


def main() -> int:
    parser = argparse.ArgumentParser(description="Omnix Catalog Page Baseline Extractor")
    parser.add_argument("--image", help="Path to a catalog page image (standalone CLI mode)")
    parser.add_argument("--provider", default="ollama", choices=["ollama", "gemini", "opencode"])
    parser.add_argument("--model", default=None)
    parser.add_argument("--ollama-url", default=DEFAULT_OLLAMA_URL)
    parser.add_argument("--opencode-url", default=DEFAULT_OPENCODE_URL)
    parser.add_argument("--format", default="json", choices=["json", "csv"])
    parser.add_argument("--currency", default="GBP")
    parser.add_argument("--publisher", default="Catalog")
    parser.add_argument("--country", default=None)
    parser.add_argument("--year", type=int, default=None)
    parser.add_argument("--mint-state", default="mint_unhinged")
    parser.add_argument("--out", default=None, help="Optional file path to save extracted CSV/JSON")
    args = parser.parse_args()

    if args.image:
        request: Dict[str, Any] = {
            "imagePath": args.image,
            "aiProvider": args.provider,
            "aiModel": args.model,
            "ollamaUrl": args.ollama_url,
            "opencodeUrl": args.opencode_url,
            "outputFormat": args.format,
            "currencyCode": args.currency,
            "publisherName": args.publisher,
            "countryName": args.country,
            "editionYear": args.year,
            "defaultMintState": args.mint_state,
            "saveOutputPath": args.out,
        }
    else:
        raw_stdin = sys.stdin.read().strip()
        if not raw_stdin:
            print(json.dumps({"status": "error", "error": "Empty stdin payload."}))
            return 1
        request = json.loads(raw_stdin)

    response = process_request(request)
    print(json.dumps(response))
    return 0 if response.get("status") == "success" else 1


if __name__ == "__main__":
    sys.exit(main())
