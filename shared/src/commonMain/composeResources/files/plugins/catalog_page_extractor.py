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
import sys
import urllib.error
import urllib.request
from typing import Any, Callable, Dict, List, Optional, Tuple

DEFAULT_OLLAMA_URL = "http://127.0.0.1:11434"
DEFAULT_OLLAMA_MODEL = "qwen2.5vl"
DEFAULT_GEMINI_MODEL = "gemini-2.5-flash"
MAX_IMAGE_EDGE = 2048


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


def build_extraction_prompt(
    publisher_name: Optional[str],
    country_name: Optional[str],
    edition_year: Optional[int],
    currency_code: str,
    default_mint_state: str,
) -> str:
    """Builds a strict structured-output prompt for extracting catalog price tables."""
    pub = publisher_name or "collectibles catalog"
    country = country_name or "the shown country"
    year_str = f" ({edition_year} edition)" if edition_year else ""
    mint_hint = "Unmounted Mint (MNH)" if default_mint_state == "mint_unhinged" else "Mounted Mint (MH)"
    return (
        f"You are extracting catalog price tables from a photograph of a {pub}{year_str} page for {country}.\n"
        f"Currency is {currency_code}. The left/mint price column represents {mint_hint} and the right column represents Used "
        f"(or extract any explicit grade columns shown).\n"
        "Rules:\n"
        "1. Extract ONLY individual catalog items with a catalog number and at least one numeric price.\n"
        "2. Preserve letter suffixes on catalog numbers (e.g. '465a', '465w'). Ignore narrative text, 'Set of N' lines, and footnotes.\n"
        "3. Convert pence like '10p' to decimal '0.10' and strip currency symbols/commas (e.g. '£1,200' -> 1200).\n"
        "4. Use null for unpriced/dashed ('—', '-') columns.\n"
        "5. Return ONLY valid JSON matching this schema:\n"
        '{"baselines": [{"catalog_code": "465", "mint": 0.40, "used": 0.20}]}\n'
    )


def strip_json_fences(raw_text: str) -> str:
    """Removes optional markdown code fences surrounding a JSON response."""
    text = raw_text.strip()
    fence_match = re.search(r"```(?:json)?\s*([\s\S]*?)```", text, re.IGNORECASE)
    if fence_match:
        return fence_match.group(1).strip()
    return text


def parse_ai_baselines_json(raw_text: str) -> List[Dict[str, Any]]:
    """Parses the AI vision model's JSON response into a list of baseline row dicts."""
    cleaned = strip_json_fences(raw_text)
    data = json.loads(cleaned)
    if isinstance(data, list):
        items = data
    elif isinstance(data, dict):
        items = data.get("baselines") or data.get("items") or data.get("rows") or []
    else:
        raise ValueError("AI response root must be a JSON object or array.")

    if not isinstance(items, list):
        raise ValueError("AI response 'baselines' field must be a JSON array.")

    result: List[Dict[str, Any]] = []
    for entry in items:
        if not isinstance(entry, dict):
            continue
        code = str(entry.get("catalog_code") or entry.get("code") or entry.get("sg") or "").strip()
        if not code:
            continue
        normalized: Dict[str, Any] = {"catalog_code": code}
        for key, val in entry.items():
            if key in ("catalog_code", "code", "sg") or val is None:
                continue
            if isinstance(val, str) and val.strip() in ("", "-", "—", "–", "null", "N/A"):
                continue
            normalized[key] = val
        if len(normalized) > 1:
            result.append(normalized)
    return result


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
        with urllib.request.urlopen(req, timeout=180) as resp:
            body = json.loads(resp.read().decode("utf-8"))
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
        with urllib.request.urlopen(req, timeout=120) as resp:
            body = json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as exc:
        err_body = exc.read().decode("utf-8", errors="replace")
        raise RuntimeError(f"Gemini API HTTP {exc.code}: {err_body[:300]}") from exc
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
    try:
        raw_bytes, mime_type = load_input_image(request)
        cleaned_bytes, cleaned_mime, clean_warnings = clean_image_bytes(raw_bytes, mime_type)
        warnings.extend(clean_warnings)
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
        else:
            model = str(request.get("aiModel") or DEFAULT_OLLAMA_MODEL).strip()
            ollama_url = str(request.get("ollamaUrl") or DEFAULT_OLLAMA_URL).strip()
            raw_ai_text = call_ollama_vision(cleaned_b64, prompt, ollama_url, model)

        baselines = parse_ai_baselines_json(raw_ai_text)
        if not baselines:
            warnings.append("AI model returned 0 catalog price rows from this image.")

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
            "warnings": warnings,
            "error": None,
        }
    except Exception as exc:
        return {
            "status": "error",
            "format": str(request.get("outputFormat") or "json"),
            "content": None,
            "savedPath": None,
            "warnings": warnings,
            "error": str(exc),
        }


def main() -> int:
    parser = argparse.ArgumentParser(description="Omnix Catalog Page Baseline Extractor")
    parser.add_argument("--image", help="Path to a catalog page image (standalone CLI mode)")
    parser.add_argument("--provider", default="ollama", choices=["ollama", "gemini"])
    parser.add_argument("--model", default=None)
    parser.add_argument("--ollama-url", default=DEFAULT_OLLAMA_URL)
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
