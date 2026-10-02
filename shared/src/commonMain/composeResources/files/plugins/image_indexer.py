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

def compute_color_histogram(img_bgr: np.ndarray) -> bytes:
    """Computes a normalized 4x4x4 3D HSV color histogram (64 bins, 256 bytes)
    with illuminant white balance and central design sampling.
    """
    if img_bgr is None or img_bgr.size == 0:
        return np.zeros(64, dtype=np.float32).tobytes()

    balanced = normalize_illuminant_white_balance(img_bgr)
    design = get_central_design_crop(balanced, margin_ratio=0.08)

    hsv = cv2.cvtColor(design, cv2.COLOR_BGR2HSV)
    hist = cv2.calcHist([hsv], [0, 1, 2], None, [4, 4, 4], [0, 180, 0, 256, 0, 256])
    cv2.normalize(hist, hist)
    return hist.astype(np.float32).tobytes()

def compute_orb_features(img_gray: np.ndarray) -> tuple:
    """Computes ORB keypoints and descriptors."""
    orb = cv2.ORB_create(nfeatures=500)
    kp, des = orb.detectAndCompute(img_gray, None)
    kp_count = len(kp) if kp else 0
    des_bytes = des.tobytes() if des is not None else None
    return kp_count, des_bytes

def decode_image_bytes(image_bytes: bytes) -> np.ndarray:
    """Decodes raw binary image data into a BGR OpenCV numpy image."""
    nparr = np.frombuffer(image_bytes, np.uint8)
    img_bgr = cv2.imdecode(nparr, cv2.IMREAD_COLOR)
    if img_bgr is None:
        raise ValueError("Failed to decode image data using OpenCV")
    return img_bgr

PHILATELIC_KEYWORDS = {
    # Numbers
    "ONE", "TWO", "THREE", "FOUR", "FIVE", "SIX", "SEVEN", "EIGHT", "NINE", "TEN",
    "ELEVEN", "TWELVE", "THIRTEEN", "FOURTEEN", "FIFTEEN", "SIXTEEN", "SEVENTEEN", "EIGHTEEN", "NINETEEN",
    "TWENTY", "THIRTY", "FORTY", "FIFTY", "SIXTY", "SEVENTY", "EIGHTY", "NINETY", "HUNDRED", "HALF", "QUARTER",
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
    "ZEALAND", "AUSTRALIA", "CANADA", "INDIA", "AFRICA",
}

VALID_CURRENCY_LETTERS = {"D", "S", "C", "P", "PF", "MK", "R", "F", "K", "L"}

def is_valid_philatelic_token(w: str) -> bool:
    """Returns True if token represents a genuine philatelic inscription, value, or currency unit."""
    t = w.upper()
    if t in PHILATELIC_KEYWORDS or t in VALID_CURRENCY_LETTERS:
        return True
    if re.fullmatch(r"^\d+(?:/\d+|\.\d+)?$", t):
        try:
            val = float(eval(t) if "/" in t else t)
            return 0 < val <= 50000
        except Exception:
            return False
    match = re.fullmatch(r"^(\d+(?:/\d+|\.\d+)?)([A-Z]+)$", t)
    if match:
        num, unit = match.groups()
        if unit in VALID_CURRENCY_LETTERS:
            return True
    return False

def extract_stamp_text(img_bgr: np.ndarray) -> str:
    """Extracts text tokens and denomination markings using OCR (if tesseract is available)."""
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
                if gray.std() < 5:  # Skip blank, solid or uniform margins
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
            raw = proc.stdout

        tokens = set()
        for word in re.findall(r"[A-Za-z0-9/]+", raw):
            w_up = word.upper()
            if is_valid_philatelic_token(w_up):
                tokens.add(w_up)

        return " ".join(sorted(tokens))
    except Exception:
        return ""

def extract_features(img_bgr: np.ndarray) -> dict:
    """Extracts all visual features from an OpenCV BGR image."""
    h, w = img_bgr.shape[:2]
    aspect_ratio = float(w) / float(h) if h > 0 else 1.0
    gray = cv2.cvtColor(img_bgr, cv2.COLOR_BGR2GRAY)
    phash = compute_phash(gray)
    dhash = compute_dhash(gray)
    color_hist = compute_color_histogram(img_bgr)
    kp_count, des_bytes = compute_orb_features(gray)
    extracted_text = extract_stamp_text(img_bgr)

    return {
        "width": w,
        "height": h,
        "aspect_ratio": aspect_ratio,
        "phash": phash,
        "dhash": dhash,
        "color_hist": color_hist,
        "orb_descriptors": des_bytes,
        "orb_keypoint_count": kp_count,
        "extracted_text": extracted_text,
    }

def ensure_schema(conn: sqlite3.Connection):
    """Ensures the image_index table and its indexes exist."""
    cursor = conn.cursor()
    cursor.execute("""
        CREATE TABLE IF NOT EXISTS image_index (
            image_hash TEXT PRIMARY KEY REFERENCES images(hash) ON DELETE CASCADE,
            width INTEGER NOT NULL,
            height INTEGER NOT NULL,
            aspect_ratio REAL NOT NULL,
            phash INTEGER NOT NULL,
            dhash INTEGER NOT NULL,
            color_hist BLOB NOT NULL,
            orb_descriptors BLOB,
            orb_keypoint_count INTEGER NOT NULL DEFAULT 0,
            extracted_text TEXT,
            indexed_at TEXT DEFAULT CURRENT_TIMESTAMP
        );
    """)
    # Ensure extracted_text column exists in existing database schemas
    cursor.execute("PRAGMA table_info(image_index)")
    columns = [row[1] for row in cursor.fetchall()]
    if "extracted_text" not in columns:
        try:
            cursor.execute("ALTER TABLE image_index ADD COLUMN extracted_text TEXT;")
        except Exception:
            pass
    cursor.execute("CREATE INDEX IF NOT EXISTS idx_image_index_phash ON image_index(phash);")
    cursor.execute("CREATE INDEX IF NOT EXISTS idx_image_index_dhash ON image_index(dhash);")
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

def sync_database(db_path: str, force: bool = False) -> int:
    """Indexes unindexed (or all if force=True) images from the images table into image_index."""
    conn = sqlite3.connect(db_path)
    ensure_schema(conn)

    cursor = conn.cursor()
    if force:
        cursor.execute("SELECT hash, image_data FROM images")
    else:
        cursor.execute("""
            SELECT hash, image_data FROM images
            WHERE hash NOT IN (SELECT image_hash FROM image_index)
        """)
    unindexed = cursor.fetchall()
    count = 0

    for img_hash, img_blob in unindexed:
        if not img_blob:
            continue
        try:
            img_bgr = decode_image_bytes(img_blob)
            features = extract_features(img_bgr)
            cursor.execute("""
                INSERT OR REPLACE INTO image_index
                (image_hash, width, height, aspect_ratio, phash, dhash, color_hist, orb_descriptors, orb_keypoint_count, extracted_text)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """, (
                img_hash,
                features["width"],
                features["height"],
                features["aspect_ratio"],
                features["phash"],
                features["dhash"],
                features["color_hist"],
                features["orb_descriptors"],
                features["orb_keypoint_count"],
                features.get("extracted_text", ""),
            ))
            count += 1
        except Exception as e:
            print(f"Warning: Failed to index image {img_hash}: {e}", file=sys.stderr)

    conn.commit()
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
        print("Usage: image_indexer.py [--sync] [--reindex] [--db <path>] [--image <file>]")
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
