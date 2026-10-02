import unittest
import os
import sys
import json
import base64
import sqlite3
import tempfile
import subprocess
from pathlib import Path
import numpy as np
import cv2

DEFAULT_PLUGIN_DIR = (
    Path(__file__).resolve().parent.parent.parent
    / "shared"
    / "src"
    / "commonMain"
    / "composeResources"
    / "files"
    / "plugins"
)
PLUGIN_DIR = Path(os.environ.get("OMNIX_PLUGINS_DIR", str(DEFAULT_PLUGIN_DIR)))
if str(PLUGIN_DIR) not in sys.path:
    sys.path.insert(0, str(PLUGIN_DIR))

from image_indexer import (
    bits_to_int64,
    int64_to_bits,
    hamming_distance,
    compute_phash,
    compute_dhash,
    compute_color_histogram,
    extract_features,
    normalize_illuminant_white_balance,
    get_central_design_crop,
    auto_orient_stamp,
    ensure_schema,
    sync_database,
    get_index_stats,
    resolve_db_path,
    extract_stamp_text,
    is_valid_philatelic_token,
)

class TestImageIndexer(unittest.TestCase):
    def test_bits_to_int64_roundtrip(self):
        # 0
        bits_zero = [0] * 64
        self.assertEqual(bits_to_int64(bits_zero), 0)
        self.assertEqual(int64_to_bits(0), bits_zero)

        # All 1s -> -1
        bits_all_ones = [1] * 64
        self.assertEqual(bits_to_int64(bits_all_ones), -1)
        self.assertEqual(int64_to_bits(-1), bits_all_ones)

        # 1
        bits_one = [0] * 63 + [1]
        self.assertEqual(bits_to_int64(bits_one), 1)
        self.assertEqual(int64_to_bits(1), bits_one)

        # Max signed 64-bit int (0x7FFFFFFFFFFFFFFF)
        max_int64 = (1 << 63) - 1
        bits_max = [0] + [1] * 63
        self.assertEqual(bits_to_int64(bits_max), max_int64)
        self.assertEqual(int64_to_bits(max_int64), bits_max)

        # Min signed 64-bit int (-0x8000000000000000)
        min_int64 = -(1 << 63)
        bits_min = [1] + [0] * 63
        self.assertEqual(bits_to_int64(bits_min), min_int64)
        self.assertEqual(int64_to_bits(min_int64), bits_min)

    def test_hamming_distance(self):
        self.assertEqual(hamming_distance(0, 0), 0)
        self.assertEqual(hamming_distance(123456789, 123456789), 0)
        self.assertEqual(hamming_distance(-1, -1), 0)

        # 0 vs all 1s (-1) has distance 64
        self.assertEqual(hamming_distance(0, -1), 64)

        # 0 vs 1 has distance 1
        self.assertEqual(hamming_distance(0, 1), 1)

        # 1-bit difference with negative numbers
        self.assertEqual(hamming_distance(-1, -2), 1)

    def test_perceptual_hashing_stability(self):
        # Create a synthetic stamp-like image: white canvas with a centered blue circle
        img1 = np.ones((200, 200, 3), dtype=np.uint8) * 255
        cv2.circle(img1, (100, 100), 50, (255, 0, 0), -1)
        cv2.putText(img1, "OMNIX", (60, 105), cv2.FONT_HERSHEY_SIMPLEX, 0.7, (255, 255, 255), 2)

        # Resize img1 to 400x400 (scaling invariant)
        img1_scaled = cv2.resize(img1, (400, 400), interpolation=cv2.INTER_LINEAR)

        # Completely different image: checkered pattern
        img2 = np.zeros((200, 200, 3), dtype=np.uint8)
        img2[::20, :, :] = 255
        img2[:, ::20, :] = 255

        feats1 = extract_features(img1)
        feats1_scaled = extract_features(img1_scaled)
        feats2 = extract_features(img2)

        # Same content scaled should have 0 or very small Hamming distance (<= 4)
        phash_dist_same = hamming_distance(feats1["phash"], feats1_scaled["phash"])
        dhash_dist_same = hamming_distance(feats1["dhash"], feats1_scaled["dhash"])
        self.assertLessEqual(phash_dist_same, 4, f"pHash distance on scaled image too high: {phash_dist_same}")
        self.assertLessEqual(dhash_dist_same, 4, f"dHash distance on scaled image too high: {dhash_dist_same}")

        # Completely different content should have significant distance (>= 10)
        phash_dist_diff = hamming_distance(feats1["phash"], feats2["phash"])
        dhash_dist_diff = hamming_distance(feats1["dhash"], feats2["dhash"])
        self.assertGreater(phash_dist_diff, 10, f"pHash distance on different image too low: {phash_dist_diff}")
        self.assertGreater(dhash_dist_diff, 10, f"dHash distance on different image too low: {dhash_dist_diff}")

    def test_color_histogram(self):
        img = np.zeros((100, 100, 3), dtype=np.uint8)
        img[:, :] = (0, 128, 255) # Orange-ish
        hist_bytes = compute_color_histogram(img)
        self.assertEqual(len(hist_bytes), 4 * 4 * 4 * 4) # 64 float32 numbers = 256 bytes

    def test_white_balance_and_central_crop(self):
        # Create an image with simulated yellow lighting (low blue, high red/green)
        tinted = np.zeros((100, 100, 3), dtype=np.uint8)
        tinted[:, :] = (120, 210, 240) # Warm yellowish
        balanced = normalize_illuminant_white_balance(tinted)
        self.assertEqual(balanced.shape, tinted.shape)
        # Blue channel should be boosted relative to yellow
        self.assertGreaterEqual(int(balanced[50, 50, 0]), 120)

        # Test central design crop
        full_img = np.zeros((100, 100, 3), dtype=np.uint8)
        # Put 255 in margins (outer 8%) and 50 in center
        full_img[:8, :] = 255
        full_img[92:, :] = 255
        full_img[:, :8] = 255
        full_img[:, 92:] = 255
        full_img[8:92, 8:92] = 50

        crop = get_central_design_crop(full_img, margin_ratio=0.08)
        self.assertEqual(crop.shape, (84, 84, 3))
        # The crop should contain only the inner value 50, no 255 margins
        self.assertTrue(np.all(crop == 50))

    def test_auto_orient_stamp(self):
        # Create an upright landscape stamp with horizontal text lines
        upright = np.ones((100, 200, 3), dtype=np.uint8) * 240
        # Draw multiple horizontal lines representing text strokes
        for y in range(20, 85, 12):
            cv2.line(upright, (20, y), (180, y), (30, 30, 30), 2)

        # Rotate it 90 degrees clockwise (becomes 200x100, sideways)
        sideways = cv2.rotate(upright, cv2.ROTATE_90_CLOCKWISE)
        self.assertEqual(sideways.shape[:2], (200, 100))

        # auto_orient_stamp should detect the vertical lines and rotate back to horizontal
        oriented = auto_orient_stamp(sideways)
        self.assertEqual(oriented.shape[:2], (100, 200))

    def test_database_sync(self):
        with tempfile.NamedTemporaryFile(suffix=".db", delete=False) as f:
            temp_db = f.name

        try:
            conn = sqlite3.connect(temp_db)
            conn.execute("CREATE TABLE images (hash TEXT PRIMARY KEY, image_data BLOB NOT NULL)")

            # Create two test images and encode to JPEG bytes
            img_a = np.ones((100, 100, 3), dtype=np.uint8) * 200
            cv2.rectangle(img_a, (20, 20), (80, 80), (0, 0, 255), -1)
            _, buf_a = cv2.imencode(".jpg", img_a)

            img_b = np.ones((120, 80, 3), dtype=np.uint8) * 100
            cv2.circle(img_b, (40, 60), 30, (0, 255, 0), -1)
            _, buf_b = cv2.imencode(".jpg", img_b)

            conn.execute("INSERT INTO images VALUES (?, ?)", ("hash_a", buf_a.tobytes()))
            conn.execute("INSERT INTO images VALUES (?, ?)", ("hash_b", buf_b.tobytes()))
            conn.commit()
            conn.close()

            # First sync: indexes 2 images
            count1 = sync_database(temp_db)
            self.assertEqual(count1, 2)

            conn = sqlite3.connect(temp_db)
            cursor = conn.cursor()
            cursor.execute("SELECT image_hash, width, height, phash, dhash FROM image_index")
            rows = cursor.fetchall()
            self.assertEqual(len(rows), 2)
            row_map = {r[0]: r for r in rows}
            self.assertIn("hash_a", row_map)
            self.assertIn("hash_b", row_map)
            self.assertEqual(row_map["hash_a"][1], 100)
            self.assertEqual(row_map["hash_a"][2], 100)
            self.assertEqual(row_map["hash_b"][1], 80)
            self.assertEqual(row_map["hash_b"][2], 120)
            conn.close()

            # Second sync: idempotent, 0 new images
            count2 = sync_database(temp_db)
            self.assertEqual(count2, 0)

            # Test get_index_stats
            total_indexed, total_images = get_index_stats(temp_db)
            self.assertEqual(total_indexed, 2)
            self.assertEqual(total_images, 2)

            # Force re-index: reprocesses all images
            count3 = sync_database(temp_db, force=True)
            self.assertEqual(count3, 2)

            # Test resolve_db_path with explicit flags and positional args
            resolved_flag = resolve_db_path(["--db", temp_db])
            self.assertEqual(resolved_flag, os.path.abspath(temp_db))
            resolved_pos = resolve_db_path([temp_db])
            self.assertEqual(resolved_pos, os.path.abspath(temp_db))
        finally:
            if os.path.exists(temp_db):
                os.remove(temp_db)

    def test_image_search_bridge_file_cli(self):
        bridge_script = str(PLUGIN_DIR / "image_search_bridge.py")
        with tempfile.NamedTemporaryFile(suffix=".jpg", delete=False) as f:
            temp_img = f.name

        try:
            img = np.ones((150, 150, 3), dtype=np.uint8) * 180
            cv2.putText(img, "TEST", (30, 80), cv2.FONT_HERSHEY_SIMPLEX, 1.0, (0, 100, 200), 2)
            cv2.imwrite(temp_img, img)

            p = subprocess.Popen(
                ["python3", bridge_script, "--file", temp_img],
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                text=True
            )
            out, err = p.communicate()
            self.assertEqual(p.returncode, 0, f"Error: {err}")
            data = json.loads(out)
            self.assertTrue(data.get("success"))
            self.assertEqual(data.get("action"), "IMAGE_SEARCH")
            self.assertIn("phash", data)
            self.assertIn("dhash", data)
            self.assertIn("aspectRatio", data)
            self.assertAlmostEqual(data["aspectRatio"], 1.0, places=2)
            self.assertIn("colorHistBase64", data)
            raw_hist = base64.b64decode(data["colorHistBase64"])
            self.assertEqual(len(raw_hist), 256)
            hist_floats = np.frombuffer(raw_hist, dtype=np.float32)
            self.assertEqual(len(hist_floats), 64)
            self.assertAlmostEqual(float(np.linalg.norm(hist_floats)), 1.0, places=2)
            self.assertIn("orbDescriptorsBase64", data)
            self.assertIn("orbKeypointCount", data)
            self.assertGreater(data["orbKeypointCount"], 0)
            raw_orb = base64.b64decode(data["orbDescriptorsBase64"])
            self.assertEqual(len(raw_orb) % 32, 0)
            self.assertEqual(len(raw_orb) // 32, data["orbKeypointCount"])
            self.assertTrue(data.get("queryImageBase64", "").startswith("data:image/jpeg;base64,"))
            self.assertIn("queryText", data)
        finally:
            if os.path.exists(temp_img):
                os.remove(temp_img)

    def test_extract_stamp_text(self):
        # Create a synthetic stamp with "ONE SHILLING" clearly rendered in bottom margin
        img = np.ones((250, 200, 3), dtype=np.uint8) * 255
        cv2.putText(img, "ONE SHILLING", (15, 220), cv2.FONT_HERSHEY_SIMPLEX, 0.6, (0, 0, 0), 2)
        text = extract_stamp_text(img)
        self.assertIn("ONE", text)
        self.assertIn("SHILLING", text)

        feats = extract_features(img)
        self.assertIn("extracted_text", feats)
        self.assertIn("ONE", feats["extracted_text"])

    def test_philatelic_token_filtering(self):
        # Valid tokens
        self.assertTrue(is_valid_philatelic_token("1"))
        self.assertTrue(is_valid_philatelic_token("1/2"))
        self.assertTrue(is_valid_philatelic_token("1D"))
        self.assertTrue(is_valid_philatelic_token("10C"))
        self.assertTrue(is_valid_philatelic_token("50PF"))
        self.assertTrue(is_valid_philatelic_token("ONE"))
        self.assertTrue(is_valid_philatelic_token("SHILLING"))
        self.assertTrue(is_valid_philatelic_token("HELVETIA"))
        self.assertTrue(is_valid_philatelic_token("CCCP"))
        self.assertTrue(is_valid_philatelic_token("POSTAGE"))

        # OCR hallucinations and noise must be rejected
        self.assertFalse(is_valid_philatelic_token("AA"))
        self.assertFalse(is_valid_philatelic_token("AE"))
        self.assertFalse(is_valid_philatelic_token("AY"))
        self.assertFalse(is_valid_philatelic_token("DNA"))
        self.assertFalse(is_valid_philatelic_token("EEL"))
        self.assertFalse(is_valid_philatelic_token("BONE"))
        self.assertFalse(is_valid_philatelic_token("SSQUTEANSTL"))
        self.assertFalse(is_valid_philatelic_token("STAGE"))
        self.assertFalse(is_valid_philatelic_token("SUING"))
        self.assertFalse(is_valid_philatelic_token("YAX"))
        self.assertFalse(is_valid_philatelic_token("YO"))

if __name__ == "__main__":
    unittest.main()
