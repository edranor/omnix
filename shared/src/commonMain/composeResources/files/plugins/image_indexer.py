#!/usr/bin/env python3
"""
Omnix Image Feature Indexer Plugin

Indexes collectible images stored in the Omnix SQLite database using OpenCV.
Extracts:
1. 64-bit DCT perceptual hash (pHash)
2. 64-bit gradient difference hash (dHash)
3. 3D HSV color histogram (normalized float32 vector)
4. ORB keypoints and descriptors

This plugin can be invoked manually or triggered reactively by Omnix lifecycle hooks
(e.g., ToolHook.ON_IMAGE_CHANGED).
"""

import sys
import os
import sqlite3
import json
import base64
from pathlib import Path
import tempfile
import subprocess
import re
import numpy as np
import cv2
import concurrent.futures

def bits_to_int64(bit_array) -> int:
    """Converts an array/iterable of 64 booleans into a signed 64-bit integer."""
    val = 0
    for bit in bit_array:
        val = (val << 1) | (1 if bit else 0)
    if val >= (1 << 63):
        val -= (1 << 64)
    return val

def int64_to_bits(val: int) -> list:
    """Converts a signed 64-bit integer back to a list of 64 boolean bits (0 or 1)."""
    if val < 0:
        val += (1 << 64)
    return [(val >> (63 - i)) & 1 for i in range(64)]

def hamming_distance(h1: int, h2: int) -> int:
    """Calculates bitwise Hamming distance between two signed 64-bit integers."""
    u1 = h1 if h1 >= 0 else h1 + (1 << 64)
    u2 = h2 if h2 >= 0 else h2 + (1 << 64)
    return bin(u1 ^ u2).count('1')

def compute_phash(img_gray: np.ndarray) -> int:
    """Computes a 64-bit perceptual hash (pHash) using 32x32 DCT."""
    resized = cv2.resize(img_gray, (32, 32), interpolation=cv2.INTER_AREA)
    dct = cv2.dct(np.float32(resized))
    dct_low = dct[:8, :8]
    med = float(np.median(dct_low))
    bits = (dct_low > med).flatten()
    return bits_to_int64(bits)

def compute_dhash(img_gray: np.ndarray) -> int:
    """Computes a 64-bit gradient difference hash (dHash)."""
    resized = cv2.resize(img_gray, (9, 8), interpolation=cv2.INTER_AREA)
    diff = resized[:, :-1] > resized[:, 1:]
    return bits_to_int64(diff.flatten())

def normalize_illuminant_white_balance(img_bgr: np.ndarray) -> np.ndarray:
    """Neutralizes warm or cold room lighting temperature using 98th-percentile white patch estimation."""
    try:
        if img_bgr is None or img_bgr.size == 0:
            return img_bgr
        small = cv2.resize(img_bgr, (64, 64), interpolation=cv2.INTER_AREA)
        p98 = np.percentile(small, 98, axis=(0, 1))
        max_val = float(np.max(p98))
        if max_val < 30.0:
            return img_bgr
        gains = np.clip(max_val / np.maximum(p98, 10.0), 0.7, 1.8)
        if np.all(np.abs(gains - 1.0) < 0.05):
            return img_bgr
        balanced = np.empty_like(img_bgr, dtype=np.uint8)
        for c in range(3):
            balanced[:, :, c] = np.clip(img_bgr[:, :, c].astype(np.float32) * gains[c], 0, 255).astype(np.uint8)
        return balanced
    except Exception:
        return img_bgr

def auto_orient_stamp(img_bgr: np.ndarray) -> np.ndarray:
    """Detects if a stamp photo was captured sideways and rotates it 90 degrees upright."""
    try:
        if img_bgr is None or img_bgr.size == 0:
            return img_bgr
        gray = cv2.cvtColor(img_bgr, cv2.COLOR_BGR2GRAY) if len(img_bgr.shape) == 3 else img_bgr

        # Check text and horizontal baseline orientation
        k_h = cv2.getStructuringElement(cv2.MORPH_RECT, (21, 1))
        k_v = cv2.getStructuringElement(cv2.MORPH_RECT, (1, 21))

        grad_y = np.abs(cv2.Sobel(gray, cv2.CV_32F, 0, 1, ksize=3))
        grad_x = np.abs(cv2.Sobel(gray, cv2.CV_32F, 1, 0, ksize=3))

        lines_h = cv2.morphologyEx(grad_y, cv2.MORPH_OPEN, k_h)
        lines_v = cv2.morphologyEx(grad_x, cv2.MORPH_OPEN, k_v)

        score_h = float(np.sum(lines_h))
        score_v = float(np.sum(lines_v))
        ratio = score_h / max(score_v, 1.0)

        # If vertical lines/strokes strongly dominate (ratio < 0.88),
        # the stamp is rotated sideways (90 or 270 degrees).
        if ratio < 0.88:
            return cv2.rotate(img_bgr, cv2.ROTATE_90_CLOCKWISE)
        return img_bgr
    except Exception:
        return img_bgr

def segment_collectible_item(img_bgr: np.ndarray) -> np.ndarray:
    """Isolates collectible item (stamp/coin) from surrounding album pages,
    table tops, scanner beds, or white margins using 4-corner bilinear background flattening,
    adaptive Otsu thresholding, and contour analysis.
    """
    try:
        if img_bgr is None or img_bgr.size == 0:
            return img_bgr
        h, w = img_bgr.shape[:2]
        if h < 50 or w < 50:
            return img_bgr

        max_dim = 400
        scale = max_dim / float(max(h, w)) if max(h, w) > max_dim else 1.0
        sw, sh = int(w * scale), int(h * scale)
        small = cv2.resize(img_bgr, (sw, sh), interpolation=cv2.INTER_AREA) if scale < 1.0 else img_bgr

        gray = cv2.cvtColor(small, cv2.COLOR_BGR2GRAY)
        blurred = cv2.GaussianBlur(gray, (7, 7), 0)
        img_area = sw * sh

        # 1. Check if all 4 individual edges have high variance (isolated stamp with teeth on all borders)
        b_edge = max(2, int(min(sw, sh) * 0.02))
        edge_stds = [
            float(np.std(blurred[:b_edge, :])),
            float(np.std(blurred[-b_edge:, :])),
            float(np.std(blurred[:, :b_edge])),
            float(np.std(blurred[:, -b_edge:]))
        ]
        if min(edge_stds) > 40.0:
            return img_bgr

        # 2. Inset corner patches to model background illumination
        mx = max(2, int(sw * 0.02))
        my = max(2, int(sh * 0.02))
        pw = max(3, int(sw * 0.04))
        ph = max(3, int(sh * 0.04))

        tl_patch = blurred[my:my+ph, mx:mx+pw]
        tr_patch = blurred[my:my+ph, sw-mx-pw:sw-mx]
        bl_patch = blurred[sh-my-ph:sh-my, mx:mx+pw]
        br_patch = blurred[sh-my-ph:sh-my, sw-mx-pw:sw-mx]

        corners = [tl_patch, tr_patch, bl_patch, br_patch]
        stds = [float(np.std(p)) for p in corners]
        means = [float(np.mean(p)) for p in corners]

        valid_corners = [i for i in range(4) if stds[i] < 18.0]
        if not valid_corners:
            valid_corners = list(range(4))

        clean_means = [means[i] for i in valid_corners]
        bg_median = float(np.median(clean_means))

        # Bilinear interpolation
        c_tl = means[0] if 0 in valid_corners else bg_median
        c_tr = means[1] if 1 in valid_corners else bg_median
        c_bl = means[2] if 2 in valid_corners else bg_median
        c_br = means[3] if 3 in valid_corners else bg_median

        u = np.linspace(0, 1, sw)[None, :]
        v = np.linspace(0, 1, sh)[:, None]
        expected_bg = (1.0 - u) * (1.0 - v) * c_tl + u * (1.0 - v) * c_tr + (1.0 - u) * v * c_bl + u * v * c_br

        # Flatten illumination so shadows / gradients across white paper are normalized
        norm_gray = np.clip(128.0 + (blurred.astype(np.float32) - expected_bg), 0, 255).astype(np.uint8)

        # Otsu thresholding on background-flattened image
        open_k = cv2.getStructuringElement(cv2.MORPH_RECT, (7, 7))
        opened = cv2.morphologyEx(norm_gray, cv2.MORPH_OPEN, open_k)

        modes = [cv2.THRESH_BINARY_INV, cv2.THRESH_BINARY] if bg_median > 128 else [cv2.THRESH_BINARY, cv2.THRESH_BINARY_INV]
        for mode in modes:
            _, thresh = cv2.threshold(opened, 0, 255, mode + cv2.THRESH_OTSU)
            close_k = cv2.getStructuringElement(cv2.MORPH_RECT, (11, 11))
            mask = cv2.morphologyEx(thresh, cv2.MORPH_CLOSE, close_k)
            cnts, _ = cv2.findContours(mask, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_SIMPLE)
            valid = [c for c in cnts if (img_area * 0.10) < cv2.contourArea(c) < (img_area * 0.92)]
            if valid:
                best_c = max(valid, key=cv2.contourArea)
                sx, sy, sw_box, sh_box = cv2.boundingRect(best_c)
                margin_x = min(sx, sw - (sx + sw_box))
                margin_y = min(sy, sh - (sy + sh_box))
                if (sw_box * sh_box < img_area * 0.92) and (margin_x > 2 or margin_y > 2):
                    orig_x = max(0, int(sx / scale))
                    orig_y = max(0, int(sy / scale))
                    orig_w = min(w - orig_x, int(sw_box / scale))
                    orig_h = min(h - orig_y, int(sh_box / scale))
                    if orig_w > 30 and orig_h > 30:
                        return img_bgr[orig_y:orig_y + orig_h, orig_x:orig_x + orig_w]

        return img_bgr
    except Exception:
        return img_bgr

def get_central_design_crop(img_bgr: np.ndarray, margin_ratio: float = 0.08) -> np.ndarray:
    """Extracts central stamp design area, excluding outer perforations and paper margins."""
    h, w = img_bgr.shape[:2]
    if h > 30 and w > 30:
        dy = int(h * margin_ratio)
        dx = int(w * margin_ratio)
        crop = img_bgr[dy:h - dy, dx:w - dx]
        if crop.shape[0] > 10 and crop.shape[1] > 10:
            return crop
    return img_bgr

def compute_color_histogram(img_bgr: np.ndarray) -> bytes:
    """Computes a normalized 64-bin color feature vector (256 bytes) comprising:
    - 32 circular-Gaussian smoothed Hue bins for chromatic ink (weighted by saturation)
    - 16 Saturation bins for ink intensity distribution
    - 16 Achromatic lightness bins for paper/cancellations/monochrome stamps
    Strongly discriminates between color hues (e.g. Red vs Orange) and is highly robust
    against lighting exposure and scan brightness variations.
    """
    if img_bgr is None or img_bgr.size == 0:
        return np.zeros(64, dtype=np.float32).tobytes()

    segmented = segment_collectible_item(img_bgr)
    design = get_central_design_crop(segmented, margin_ratio=0.08)

    hsv = cv2.cvtColor(design, cv2.COLOR_BGR2HSV)
    H = hsv[:, :, 0].astype(np.float32)
    S = hsv[:, :, 1].astype(np.float32) / 255.0
    V = hsv[:, :, 2].astype(np.float32) / 255.0

    n_hue, n_sat, n_achrom = 32, 16, 16
    chrom_mask = (S >= 0.15) & (V >= 0.15) & (V <= 0.95)
    achrom_mask = ~chrom_mask
    total_pixels = design.shape[0] * design.shape[1]
    chrom_count = int(np.sum(chrom_mask))
    chrom_fraction = float(chrom_count) / float(total_pixels) if total_pixels > 0 else 0.0

    # 1. 32-bin Hue distribution for chromatic ink
    hue_hist = np.zeros(n_hue, dtype=np.float32)
    if chrom_count > 0:
        h_vals = H[chrom_mask]
        s_vals = S[chrom_mask]
        # Weight each pixel by saturation so vivid ink dominates faint paper tint
        weights = s_vals
        bin_idx = (h_vals * n_hue / 180.0).astype(int) % n_hue
        np.add.at(hue_hist, bin_idx, weights)

        # Circular Gaussian smoothing along Hue circle (wraps around red 0 and 31)
        kernel = np.array([0.20, 0.60, 0.20], dtype=np.float32)
        padded = np.pad(hue_hist, 1, mode='wrap')
        hue_hist = np.convolve(padded, kernel, mode='valid')
        norm_h = np.linalg.norm(hue_hist)
        if norm_h > 0:
            hue_hist /= norm_h

    # 2. 16-bin Saturation distribution for chromatic ink
    sat_hist = np.zeros(n_sat, dtype=np.float32)
    if chrom_count > 0:
        s_vals = S[chrom_mask]
        s_bins = np.clip((s_vals * n_sat).astype(int), 0, n_sat - 1)
        np.add.at(sat_hist, s_bins, 1.0)
        norm_s = np.linalg.norm(sat_hist)
        if norm_s > 0:
            sat_hist /= norm_s

    # 3. 16-bin Achromatic Lightness distribution (for paper, cancellations, monochrome stamps)
    achrom_hist = np.zeros(n_achrom, dtype=np.float32)
    achrom_count = total_pixels - chrom_count
    if achrom_count > 0:
        v_achrom = V[achrom_mask]
        a_bins = np.clip((v_achrom * n_achrom).astype(int), 0, n_achrom - 1)
        np.add.at(achrom_hist, a_bins, 1.0)
        norm_a = np.linalg.norm(achrom_hist)
        if norm_a > 0:
            achrom_hist /= norm_a

    if chrom_fraction > 0.15:
        w_hue, w_sat, w_achrom = 0.92, 0.05, 0.03
    else:
        # Monochrome or black/grey stamps (e.g. Penny Black)
        w_hue, w_sat, w_achrom = 0.05, 0.05, 0.90

    vec = np.concatenate([hue_hist * w_hue, sat_hist * w_sat, achrom_hist * w_achrom])
    norm = np.linalg.norm(vec)
    if norm > 0:
        vec /= norm
    return vec.astype(np.float32).tobytes()

PHILATELIC_KEYWORDS = {
    # Currencies & units
    "PENCE", "PENNY", "SHILLING", "SHILLINGS", "POUND", "POUNDS", "CENT", "CENTS", "CENTIME", "CENTIMES",
    "CENTAVO", "CENTAVOS", "FRANC", "FRANCS", "PFENNIG", "PFENNIGE", "MARK", "MARKS", "KREUZER", "HELLER",
    "GROSCHEN", "RUBLE", "RUBLES", "KOPEK", "KOPEKS", "PESETA", "PESETAS", "ESCUDO", "ESCUDOS", "DRACHMA",
    "LIRA", "LIRE", "YEN", "SEN", "WON", "PIASTRE", "ANNA", "ANNAS", "RUPEE", "RUPEES",
    # Inscriptions & countries
    "POSTAGE", "REVENUE", "POSTES", "POSTA", "HELVETIA", "SUOMI", "MAGYAR", "CCCP", "DEUTSCHES", "REICH",
    "CORREOS", "ESPANA", "ESPAÑA", "OESTERREICH", "NIPPON", "BELGIQUE", "BELGIE", "NEDERLAND", "DANMARK",
    "NORGE", "SVERIGE", "CESKOSLOVENSKO", "POLSKA", "ROMANIA", "BULGARIA", "COMMEMORATIVE", "OFFICIAL",
    "AIRMAIL", "EXPRESS", "SERVICE", "STATE", "STATES", "UNITED", "KINGDOM", "EMPIRE", "COMMONWEALTH",
    "REPUBLIC", "BRIEFMARKE", "FREIMARKE", "CORONATION", "JUBILEE", "ISLANDS", "NEW", "SOUTH", "WALES",
    "ZEALAND", "AUSTRALIA", "CANADA", "INDIA", "AFRICA", "CENTENARY",
}

VALID_CURRENCY_LETTERS = {"D", "S", "C", "P", "PF", "MK", "R", "F", "K", "L"}

def is_valid_philatelic_token(w: str) -> bool:
    """Returns True if token represents a genuine philatelic inscription, value, or currency unit."""
    t = w.upper()
    if t in PHILATELIC_KEYWORDS or t in VALID_CURRENCY_LETTERS:
        return True
    if t.endswith("/-"):
        try:
            val = float(t[:-2])
            return 0 < val <= 500
        except Exception:
            return False
    if re.fullmatch(r"^\d+(?:/\d+|\.\d+)?$", t):
        try:
            val = float(eval(t) if "/" in t else t)
            if 0 < val <= 500:
                return True
            if len(t) == 4 and "/" not in t and "." not in t:
                return True
            return False
        except Exception:
            return False
    if re.fullmatch(r"^\d+-\d+/\d+$", t):
        return True
    match = re.fullmatch(r"^(\d+(?:/\d+|\.\d+)?)([A-Z]+)$", t)
    if match:
        num, unit = match.groups()
        if unit in VALID_CURRENCY_LETTERS:
            return True
    return False

def extract_stamp_text(img_bgr: np.ndarray) -> str:
    """Lightweight, query-side OCR extracting denomination markings and philatelic tokens."""
    if img_bgr is None or img_bgr.size == 0:
        return ""
    try:
        h, w = img_bgr.shape[:2]
        if h < 20 or w < 20:
            return ""

        worker_code = """
import sys, ctypes, os, cv2
try:
    lib = ctypes.cdll.LoadLibrary('libtesseract.so.5')
except Exception:
    try:
        lib = ctypes.cdll.LoadLibrary('libtesseract.so')
    except Exception:
        sys.exit(1)

api = ctypes.c_void_p(lib.TessBaseAPICreate())
if not api or lib.TessBaseAPIInit2(api, None, b'eng', 1) != 0:
    sys.exit(1)

lib.TessBaseAPISetPageSegMode.argtypes = [ctypes.c_void_p, ctypes.c_int]
lib.TessBaseAPISetImage.argtypes = [ctypes.c_void_p, ctypes.c_char_p, ctypes.c_int, ctypes.c_int, ctypes.c_int, ctypes.c_int]
lib.TessBaseAPISetPageSegMode(api, 11)

for path in sys.argv[1:]:
    img = cv2.imread(path, cv2.IMREAD_GRAYSCALE)
    if img is None: continue
    lib.TessBaseAPISetImage(api, img.ctypes.data_as(ctypes.c_char_p), img.shape[1], img.shape[0], 1, img.shape[1])
    ptr = lib.TessBaseAPIGetUTF8Text(api)
    if ptr:
        text = ctypes.string_at(ptr).decode('utf-8', errors='ignore')
        if text:
            print(text)

sys.stdout.flush()
os._exit(0)
"""
        # Primary margin areas: bottom margin (denominations) and top margin (country/postage)
        rois = [
            img_bgr[int(h * 0.68):h, :],
            img_bgr[:int(h * 0.28), :],
        ]

        with tempfile.TemporaryDirectory() as tmpdir:
            paths = []
            idx = 0
            for roi in rois:
                if roi.shape[0] < 8 or roi.shape[1] < 8:
                    continue
                gray = cv2.cvtColor(roi, cv2.COLOR_BGR2GRAY)
                if gray.std() < 5:
                    continue
                scale = max(2, min(4, 260 // max(gray.shape[0], 1)))
                scaled = cv2.resize(gray, (gray.shape[1] * scale, gray.shape[0] * scale), interpolation=cv2.INTER_CUBIC)
                _, th1 = cv2.threshold(scaled, 0, 255, cv2.THRESH_BINARY + cv2.THRESH_OTSU)
                th2 = 255 - th1
                for im in [th1, th2]:
                    p = os.path.join(tmpdir, f"{idx}.png")
                    cv2.imwrite(p, cv2.copyMakeBorder(im, 15, 15, 15, 15, cv2.BORDER_CONSTANT, value=255))
                    paths.append(p)
                    idx += 1

            if not paths:
                return ""

            proc = subprocess.run([sys.executable, "-c", worker_code] + paths, capture_output=True, text=True, timeout=5)
            raw = (proc.stdout
                .replace("½", " 1/2 ")
                .replace("¼", " 1/4 ")
                .replace("¾", " 3/4 ")
                .replace("⅓", " 1/3 ")
                .replace("⅔", " 2/3 ")
                .replace("⅛", " 1/8 ")
                .replace("⅜", " 3/8 ")
                .replace("⅝", " 5/8 ")
                .replace("⅞", " 7/8 "))

        tokens = set()
        for word in re.findall(r"[A-Za-z0-9/\-]+", raw):
            w_up = word.upper().strip("-")
            if is_valid_philatelic_token(w_up):
                tokens.add(w_up)

        return " ".join(sorted(tokens))
    except Exception:
        return ""

def compute_orb_features(img_gray: np.ndarray) -> tuple:
    """Computes ORB keypoints and descriptors with packed (x, y) spatial coordinates (36 bytes/keypoint)."""
    orb = cv2.ORB_create(nfeatures=500)
    kp, des = orb.detectAndCompute(img_gray, None)
    if not kp or des is None:
        return 0, None
    kp_count = len(kp)
    packed = bytearray(kp_count * 36)
    for i, (k, d) in enumerate(zip(kp, des)):
        offset = i * 36
        x = max(0, min(65535, int(round(k.pt[0]))))
        y = max(0, min(65535, int(round(k.pt[1]))))
        packed[offset:offset + 2] = x.to_bytes(2, byteorder='little')
        packed[offset + 2:offset + 4] = y.to_bytes(2, byteorder='little')
        packed[offset + 4:offset + 36] = d.tobytes()
    return kp_count, bytes(packed)

def decode_image_bytes(image_bytes: bytes) -> np.ndarray:
    """Decodes raw binary image data into a BGR OpenCV numpy image."""
    nparr = np.frombuffer(image_bytes, np.uint8)
    img_bgr = cv2.imdecode(nparr, cv2.IMREAD_COLOR)
    if img_bgr is None:
        raise ValueError("Failed to decode image data using OpenCV")
    return img_bgr

def compute_stamp_cartouche_hashes(img_bgr: np.ndarray) -> tuple:
    """Extracts (bottom_cartouche_phash, top_margin_dhash) for denomination and country tablets."""
    if img_bgr is None or img_bgr.size == 0:
        return 0, 0
    h, w = img_bgr.shape[:2]
    if h < 20 or w < 20:
        return 0, 0
    # Bottom margin (denominations, value tablets)
    bot_roi = img_bgr[int(h * 0.70):h, :]
    # Top margin (country inscriptions, postal headers)
    top_roi = img_bgr[:int(h * 0.30), :]

    bot_gray = cv2.cvtColor(bot_roi, cv2.COLOR_BGR2GRAY)
    top_gray = cv2.cvtColor(top_roi, cv2.COLOR_BGR2GRAY)

    bot_hash = compute_phash(bot_gray) if bot_gray.std() >= 3 else 0
    top_hash = compute_dhash(top_gray) if top_gray.std() >= 3 else 0
    return bot_hash, top_hash

def extract_features(img_bgr: np.ndarray) -> dict:
    """Extracts all visual features from an OpenCV BGR image."""
    h, w = img_bgr.shape[:2]
    aspect_ratio = float(w) / float(h) if h > 0 else 1.0
    gray = cv2.cvtColor(img_bgr, cv2.COLOR_BGR2GRAY)
    phash = compute_phash(gray)
    dhash = compute_dhash(gray)
    color_hist = compute_color_histogram(img_bgr)
    
    # Downscale for ORB feature extraction to match query image scale (480px max dimension)
    if max(h, w) > 480:
        scale_orb = 480.0 / float(max(h, w))
        orb_gray = cv2.resize(gray, (int(w * scale_orb), int(h * scale_orb)), interpolation=cv2.INTER_AREA)
    else:
        orb_gray = gray
    kp_count, des_bytes = compute_orb_features(orb_gray)
    cart_phash, cart_dhash = compute_stamp_cartouche_hashes(img_bgr)

    return {
        "width": w,
        "height": h,
        "aspect_ratio": aspect_ratio,
        "phash": phash,
        "dhash": dhash,
        "color_hist": color_hist,
        "orb_descriptors": des_bytes,
        "orb_keypoint_count": kp_count,
        "cartouche_phash": cart_phash,
        "cartouche_dhash": cart_dhash,
    }

def extract_stamp_candidates(img_bgr: np.ndarray) -> list:
    """Extracts candidate image crops (e.g. segmented stamp vs full frame).

    Relies on segment_collectible_item to isolate items on backgrounds (scanner lids,
    cards, cutting mats) while strictly preserving already-isolated stamps to avoid
    inadvertently slicing out internal high-contrast artwork (e.g. buildings, portraits).
    """
    candidates = [img_bgr]
    try:
        segmented = segment_collectible_item(img_bgr)
        if segmented is not img_bgr and segmented.size > 0 and segmented.shape != img_bgr.shape:
            candidates.append(segmented)
    except Exception:
        pass
    return candidates

def process_query_image(img_bgr: np.ndarray) -> dict:
    """Computes multi-orientation pHash, dHash, HSV color histogram, ORB keypoints,
    cartouche hashes, light OCR text, and a base64-encoded thumbnail for Omnix visual search.
    """
    if img_bgr is None or img_bgr.size == 0:
        return {"success": False, "errorMessage": "Empty image provided."}

    # Fast pre-scale normalization:
    # High-resolution camera/phone photos (e.g. 4000x3000) cause multi-orientation rotations
    # and feature extractors to take 2-3 seconds. Pre-scaling to 800px max dimension accelerates
    # query processing by ~6x (< 350ms) while retaining full philatelic detail and perforations.
    h_orig, w_orig = img_bgr.shape[:2]
    if max(h_orig, w_orig) > 800:
        scale_norm = 800.0 / float(max(h_orig, w_orig))
        img_bgr = cv2.resize(img_bgr, (int(w_orig * scale_norm), int(h_orig * scale_norm)), interpolation=cv2.INTER_AREA)

    candidates = extract_stamp_candidates(img_bgr)
    best_img = candidates[-1] if len(candidates) > 1 else img_bgr

    query_phashes = []
    query_dhashes = []

    for c_img in candidates:
        c_gray = cv2.cvtColor(c_img, cv2.COLOR_BGR2GRAY)
        rot0 = c_gray
        rot90 = cv2.rotate(c_gray, cv2.ROTATE_90_CLOCKWISE)
        rot180 = cv2.rotate(c_gray, cv2.ROTATE_180)
        rot270 = cv2.rotate(c_gray, cv2.ROTATE_90_COUNTERCLOCKWISE)

        for rot in (rot0, rot90, rot180, rot270):
            p = compute_phash(rot)
            d = compute_dhash(rot)
            if p not in query_phashes:
                query_phashes.append(p)
            if d not in query_dhashes:
                query_dhashes.append(d)

    # Primary hashes (rot 0 of best image)
    primary_gray = cv2.cvtColor(best_img, cv2.COLOR_BGR2GRAY)
    primary_phash = compute_phash(primary_gray)
    primary_dhash = compute_dhash(primary_gray)

    # Generate a thumbnail (max 400px) of best_img for preview in Omnix results dialog
    h, w = best_img.shape[:2]
    aspect_ratio = round(float(w) / float(h), 4) if h > 0 else 1.0
    max_dim = 400
    if max(h, w) > max_dim:
        scale = max_dim / float(max(h, w))
        thumb = cv2.resize(best_img, (int(w * scale), int(h * scale)), interpolation=cv2.INTER_AREA)
    else:
        thumb = best_img

    _, buffer = cv2.imencode('.jpg', thumb, [int(cv2.IMWRITE_JPEG_QUALITY), 85])
    thumb_b64 = "data:image/jpeg;base64," + base64.b64encode(buffer).decode("ascii")

    # Generate HSV color histogram (4x4x4 bins, 64 float32 values, 256 bytes)
    try:
        color_hist_bytes = compute_color_histogram(best_img)
        color_hist_b64 = base64.b64encode(color_hist_bytes).decode("ascii")
    except Exception:
        color_hist_b64 = None

    # Extract ORB keypoints and descriptors at normalized 480px catalog scale
    try:
        if max(h, w) > 480:
            scale_orb = 480.0 / float(max(h, w))
            orb_img = cv2.resize(best_img, (int(w * scale_orb), int(h * scale_orb)), interpolation=cv2.INTER_AREA)
        else:
            orb_img = best_img
        orb_gray = cv2.cvtColor(orb_img, cv2.COLOR_BGR2GRAY)
        orb_kp_count, orb_des_bytes = compute_orb_features(orb_gray)
        orb_des_b64 = base64.b64encode(orb_des_bytes).decode("ascii") if orb_des_bytes is not None else None
    except Exception:
        orb_kp_count = 0
        orb_des_b64 = None

    # Extract mathematical cartouche / value tablet hashes (bottom & top margins)
    try:
        cart_phash, cart_dhash = compute_stamp_cartouche_hashes(best_img)
    except Exception:
        cart_phash, cart_dhash = 0, 0

    # Extract lightweight query text / denomination tokens using OCR
    try:
        query_text = extract_stamp_text(best_img)
    except Exception:
        query_text = None

    return {
        "success": True,
        "action": "IMAGE_SEARCH",
        "queryImageBase64": thumb_b64,
        "aspectRatio": aspect_ratio,
        "colorHistBase64": color_hist_b64,
        "orbDescriptorsBase64": orb_des_b64,
        "orbKeypointCount": orb_kp_count,
        "phash": primary_phash,
        "dhash": primary_dhash,
        "cartouchePhash": cart_phash,
        "cartoucheDhash": cart_dhash,
        "queryPhashes": query_phashes,
        "queryDhashes": query_dhashes,
        "queryText": query_text if query_text else None,
        "displayMessage": "Visual features extracted successfully."
    }

def ensure_schema(conn: sqlite3.Connection):
    """Ensures the image_index table and its indexes exist."""
    cursor = conn.cursor()
    cursor.execute("""
        CREATE TABLE IF NOT EXISTS image_index (
            image_hash TEXT PRIMARY KEY REFERENCES images(hash) ON DELETE CASCADE,
            aspect_ratio REAL NOT NULL,
            phash INTEGER NOT NULL,
            dhash INTEGER NOT NULL,
            color_hist BLOB NOT NULL,
            orb_descriptors BLOB,
            orb_keypoint_count INTEGER NOT NULL DEFAULT 0,
            cartouche_phash INTEGER NOT NULL DEFAULT 0,
            cartouche_dhash INTEGER NOT NULL DEFAULT 0,
            indexed_at TEXT DEFAULT CURRENT_TIMESTAMP
        );
    """)
    cursor.execute("PRAGMA table_info(image_index)")
    columns = [row[1] for row in cursor.fetchall()]
    if "cartouche_phash" not in columns:
        try:
            cursor.execute("ALTER TABLE image_index ADD COLUMN cartouche_phash INTEGER NOT NULL DEFAULT 0;")
        except Exception:
            pass
    if "cartouche_dhash" not in columns:
        try:
            cursor.execute("ALTER TABLE image_index ADD COLUMN cartouche_dhash INTEGER NOT NULL DEFAULT 0;")
        except Exception:
            pass
    if "extracted_text" in columns:
        try:
            cursor.execute("ALTER TABLE image_index DROP COLUMN extracted_text;")
        except Exception:
            pass
    if "width" in columns:
        try:
            cursor.execute("ALTER TABLE image_index DROP COLUMN width;")
        except Exception:
            pass
    if "height" in columns:
        try:
            cursor.execute("ALTER TABLE image_index DROP COLUMN height;")
        except Exception:
            pass
    cursor.execute("CREATE INDEX IF NOT EXISTS idx_image_index_phash ON image_index(phash);")
    cursor.execute("CREATE INDEX IF NOT EXISTS idx_image_index_dhash ON image_index(dhash);")
    cursor.execute("CREATE INDEX IF NOT EXISTS idx_image_index_cartouche_phash ON image_index(cartouche_phash);")
    conn.commit()

def get_index_stats(db_path: str) -> tuple:
    """Returns (total_indexed, total_images) from the database."""
    conn = sqlite3.connect(db_path)
    cursor = conn.cursor()
    cursor.execute("SELECT count(*) FROM image_index")
    total_indexed = cursor.fetchone()[0]
    cursor.execute("SELECT count(*) FROM images")
    total_images = cursor.fetchone()[0]
    conn.close()
    return total_indexed, total_images

def process_single_image(item: tuple) -> tuple:
    """Extracts features for a single (img_hash, img_blob) pair, safe for multi-core thread pool execution."""
    img_hash, img_blob = item
    if not img_blob:
        return img_hash, None, None
    try:
        img_bgr = decode_image_bytes(img_blob)
        features = extract_features(img_bgr)
        return img_hash, features, None
    except Exception as e:
        return img_hash, None, e

def sync_database(db_path: str, force: bool = False, batch_size: int = 50, max_workers: int = None) -> int:
    """Indexes unindexed (or all if force=True) images from the images table into image_index."""
    if max_workers is None:
        max_workers = min(8, os.cpu_count() or 4)

    conn = sqlite3.connect(db_path)
    ensure_schema(conn)

    read_cursor = conn.cursor()
    write_cursor = conn.cursor()
    if force:
        read_cursor.execute("SELECT hash, image_data FROM images")
    else:
        read_cursor.execute("""
            SELECT hash, image_data FROM images
            WHERE hash NOT IN (SELECT image_hash FROM image_index)
        """)

    count = 0
    batch_count = 0

    while True:
        batch = read_cursor.fetchmany(batch_size)
        if not batch:
            break

        valid_items = [item for item in batch if item[1]]
        if not valid_items:
            continue

        if max_workers > 1 and len(valid_items) > 1:
            with concurrent.futures.ThreadPoolExecutor(max_workers=max_workers) as executor:
                results = list(executor.map(process_single_image, valid_items))
        else:
            results = [process_single_image(item) for item in valid_items]

        for img_hash, features, err in results:
            if err:
                print(f"Warning: Failed to index image {img_hash}: {err}", file=sys.stderr)
                continue
            if features is None:
                continue
            write_cursor.execute("""
                INSERT OR REPLACE INTO image_index
                (image_hash, aspect_ratio, phash, dhash, color_hist, orb_descriptors, orb_keypoint_count, cartouche_phash, cartouche_dhash)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """, (
                img_hash,
                features["aspect_ratio"],
                features["phash"],
                features["dhash"],
                features["color_hist"],
                features["orb_descriptors"],
                features["orb_keypoint_count"],
                features["cartouche_phash"],
                features["cartouche_dhash"],
            ))
            count += 1
            batch_count += 1

        if batch_count > 0:
            conn.commit()
            batch_count = 0

    conn.close()
    return count

def resolve_db_path(args: list = None) -> str:
    """Finds the active database path from environment, CLI arguments, or default locations."""
    if args is None:
        args = []

    # 1. Environment variable
    env_db = os.environ.get("OMNIX_DB_PATH")
    if env_db and os.path.exists(env_db):
        return os.path.abspath(env_db)

    # 2. CLI flags --db <path> or -d <path>
    for i, arg in enumerate(args):
        if arg in ("--db", "-d") and i + 1 < len(args):
            candidate = args[i + 1]
            if os.path.exists(candidate):
                return os.path.abspath(candidate)

    # 3. CLI positional arguments ending in .db or .sqlite
    for arg in args:
        if not arg.startswith("-") and (arg.endswith((".db", ".sqlite")) or os.path.isfile(arg)):
            if os.path.exists(arg):
                return os.path.abspath(arg)

    # 4. Canonical Omnix workspace database paths
    home = Path.home()
    script_dir = Path(__file__).resolve().parent

    candidates = [
        # Omnix canonical desktop workspace database
        home / "Documents" / "Omnix" / "Data" / "Databases" / "omnix.db",
        # Relative to ~/Documents/Omnix/Config/Plugins/
        script_dir.parent.parent / "Data" / "Databases" / "omnix.db",
        # Fallbacks
        home / "Documents" / "Omnix" / "omnix.db",
        home / ".local" / "share" / "omnix" / "omnix.db",
        Path.cwd() / "omnix.db",
        Path.cwd() / "desktopApp" / "omnix.db",
        Path.cwd() / "desktopApp" / "run" / "omnix.db",
    ]
    for p in candidates:
        if p.exists():
            return str(p.resolve())

    # 5. Check if any other .db / .sqlite exists in Omnix Databases folder
    databases_dir = home / "Documents" / "Omnix" / "Data" / "Databases"
    if databases_dir.exists():
        db_files = [f for f in databases_dir.iterdir() if f.suffix.lower() in (".db", ".sqlite")]
        if db_files:
            # Sort newest first
            db_files.sort(key=lambda f: f.stat().st_mtime, reverse=True)
            return str(db_files[0].resolve())

    return ""

def main():
    args = sys.argv[1:]
    db_path = resolve_db_path(args)
    force = "--reindex" in args or "--force" in args

    if "--help" in args or "-h" in args:
        print("Omnix Image Feature Indexer")
        print("Usage: image_indexer.py [--sync] [--reindex] [--db <path>] [--image <file>] [--query-image <file|->]")
        sys.exit(0)

    if "--query-image" in args or "--extract-query" in args:
        flag = "--query-image" if "--query-image" in args else "--extract-query"
        idx = args.index(flag)
        if idx + 1 < len(args):
            img_path = args[idx + 1]
            if img_path == "-":
                raw_bytes = sys.stdin.buffer.read()
                if not raw_bytes:
                    print(json.dumps({"success": False, "errorMessage": "No image data received via stdin"}))
                    sys.exit(1)
                img = cv2.imdecode(np.frombuffer(raw_bytes, dtype=np.uint8), cv2.IMREAD_COLOR)
            else:
                img = cv2.imread(img_path)
            if img is None:
                print(json.dumps({"success": False, "errorMessage": f"Could not load image: {img_path}"}))
                sys.exit(1)
            result = process_query_image(img)
            print(json.dumps(result))
            sys.exit(0)

    if "--image" in args:
        idx = args.index("--image")
        if idx + 1 < len(args):
            img_path = args[idx + 1]
            img = cv2.imread(img_path)
            if img is None:
                print(json.dumps({"success": False, "errorMessage": f"Could not load image: {img_path}"}))
                sys.exit(1)
            feats = extract_features(img)
            feats["color_hist"] = base64.b64encode(feats["color_hist"]).decode("ascii")
            if feats["orb_descriptors"] is not None:
                feats["orb_descriptors"] = base64.b64encode(feats["orb_descriptors"]).decode("ascii")
            feats["success"] = True
            print(json.dumps(feats))
            sys.exit(0)

    # Sync mode (or default mode when triggered by hook/manual)
    if db_path and os.path.exists(db_path):
        indexed_count = sync_database(db_path, force=force)
        total_indexed, total_images = get_index_stats(db_path)
        db_name = os.path.basename(db_path)
        if indexed_count > 0:
            msg = f"Image Indexer: indexed {indexed_count} image(s). Total indexed: {total_indexed}/{total_images} in {db_name}."
        else:
            msg = f"Image Indexer: database is up to date ({total_indexed}/{total_images} images indexed in {db_name})."
        response = {
            "success": True,
            "action": "NONE",
            "indexedCount": indexed_count,
            "totalIndexed": total_indexed,
            "totalImages": total_images,
            "database": db_path,
            "displayMessage": msg
        }
        print(json.dumps(response))
    else:
        # Check if JSON input from stdin specifies items or DB
        stdin_data = ""
        if not sys.stdin.isatty():
            try:
                stdin_data = sys.stdin.read().strip()
            except Exception:
                pass

        response = {
            "success": False,
            "action": "NONE",
            "errorMessage": "Database not found. Checked default paths like ~/Documents/Omnix/Data/Databases/omnix.db. Specify database path via --db <path>.",
            "displayMessage": "Image Indexer: database not found. Specify --db <path> or ensure database exists in ~/Documents/Omnix/Data/Databases/."
        }
        print(json.dumps(response))

if __name__ == "__main__":
    main()
