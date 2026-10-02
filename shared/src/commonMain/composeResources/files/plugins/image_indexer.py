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

def compute_color_histogram(img_bgr: np.ndarray) -> bytes:
    """Computes a normalized 4x4x4 3D HSV color histogram (64 bins, 256 bytes)."""
    hsv = cv2.cvtColor(img_bgr, cv2.COLOR_BGR2HSV)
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

def extract_features(img_bgr: np.ndarray) -> dict:
    """Extracts all visual features from an OpenCV BGR image."""
    h, w = img_bgr.shape[:2]
    aspect_ratio = float(w) / float(h) if h > 0 else 1.0
    gray = cv2.cvtColor(img_bgr, cv2.COLOR_BGR2GRAY)
    phash = compute_phash(gray)
    dhash = compute_dhash(gray)
    color_hist = compute_color_histogram(img_bgr)
    kp_count, des_bytes = compute_orb_features(gray)

    return {
        "width": w,
        "height": h,
        "aspect_ratio": aspect_ratio,
        "phash": phash,
        "dhash": dhash,
        "color_hist": color_hist,
        "orb_descriptors": des_bytes,
        "orb_keypoint_count": kp_count,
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
            indexed_at TEXT DEFAULT CURRENT_TIMESTAMP
        );
    """)
    cursor.execute("CREATE INDEX IF NOT EXISTS idx_image_index_phash ON image_index(phash);")
    cursor.execute("CREATE INDEX IF NOT EXISTS idx_image_index_dhash ON image_index(dhash);")
    conn.commit()

def sync_database(db_path: str) -> int:
    """Indexes all unindexed images from the images table into image_index."""
    conn = sqlite3.connect(db_path)
    ensure_schema(conn)

    cursor = conn.cursor()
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
                (image_hash, width, height, aspect_ratio, phash, dhash, color_hist, orb_descriptors, orb_keypoint_count)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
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
            ))
            count += 1
        except Exception as e:
            print(f"Warning: Failed to index image {img_hash}: {e}", file=sys.stderr)

    conn.commit()
    conn.close()
    return count

def resolve_db_path(args: list) -> str:
    """Finds the active database path from environment, CLI arguments, or default locations."""
    if os.environ.get("OMNIX_DB_PATH"):
        return os.environ.get("OMNIX_DB_PATH")

    for i, arg in enumerate(args):
        if arg in ("--db", "-d") and i + 1 < len(args):
            return args[i + 1]
        if arg.endswith((".db", ".sqlite")) and os.path.exists(arg):
            return arg

    default_paths = [
        Path.home() / "Documents" / "Omnix" / "omnix.db",
        Path.home() / ".local" / "share" / "omnix" / "omnix.db",
    ]
    for p in default_paths:
        if p.exists():
            return str(p)

    return ""

def main():
    args = sys.argv[1:]
    db_path = resolve_db_path(args)

    if "--help" in args or "-h" in args:
        print("Omnix Image Feature Indexer")
        print("Usage: image_indexer.py [--sync] [--db <path>] [--image <file>]")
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
        indexed_count = sync_database(db_path)
        response = {
            "success": True,
            "action": "NONE",
            "indexedCount": indexed_count,
            "displayMessage": f"Image Indexer: indexed {indexed_count} new image(s)." if indexed_count > 0 else "Image Indexer: database is up to date."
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
            "success": True,
            "action": "NONE",
            "displayMessage": "Image Indexer executed (no unindexed images or database found)."
        }
        print(json.dumps(response))

if __name__ == "__main__":
    main()
