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
    compute_stamp_cartouche_hashes,
    segment_collectible_item,
    extract_stamp_text,
    is_valid_philatelic_token,
)
from image_search_bridge import extract_stamp_candidates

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
            cursor.execute("SELECT image_hash, aspect_ratio, phash, dhash FROM image_index")
            rows = cursor.fetchall()
            self.assertEqual(len(rows), 2)
            row_map = {r[0]: r for r in rows}
            self.assertIn("hash_a", row_map)
            self.assertIn("hash_b", row_map)
            self.assertAlmostEqual(row_map["hash_a"][1], 1.0, places=2)
            self.assertAlmostEqual(row_map["hash_b"][1], 80.0 / 120.0, places=2)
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
            self.assertEqual(len(raw_orb) % 36, 0)
            self.assertEqual(len(raw_orb) // 36, data["orbKeypointCount"])
            self.assertTrue(data.get("queryImageBase64", "").startswith("data:image/jpeg;base64,"))
            self.assertIn("queryText", data)
        finally:
            if os.path.exists(temp_img):
                os.remove(temp_img)

    def test_image_indexer_query_image_cli(self):
        indexer_script = str(PLUGIN_DIR / "image_indexer.py")
        temp_img = os.path.join(tempfile.gettempdir(), "test_omnix_query_cli.png")
        try:
            img = np.ones((160, 140, 3), dtype=np.uint8) * 190
            cv2.putText(img, "QUERY", (25, 75), cv2.FONT_HERSHEY_SIMPLEX, 0.9, (20, 80, 180), 2)
            cv2.imwrite(temp_img, img)

            p = subprocess.Popen(
                ["python3", indexer_script, "--query-image", temp_img],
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
            self.assertIn("colorHistBase64", data)
            self.assertIn("orbDescriptorsBase64", data)
            self.assertIn("orbKeypointCount", data)
            self.assertIn("cartouchePhash", data)
            self.assertIn("cartoucheDhash", data)
            self.assertIn("queryPhashes", data)
            self.assertIn("queryDhashes", data)
        finally:
            if os.path.exists(temp_img):
                os.remove(temp_img)

    def test_image_indexer_query_image_stdin(self):
        indexer_script = str(PLUGIN_DIR / "image_indexer.py")
        img = np.ones((140, 160, 3), dtype=np.uint8) * 190
        cv2.putText(img, "STDIN", (25, 75), cv2.FONT_HERSHEY_SIMPLEX, 0.9, (180, 50, 20), 2)
        _, raw_encoded = cv2.imencode(".png", img)

        p = subprocess.Popen(
            ["python3", indexer_script, "--query-image", "-"],
            stdin=subprocess.PIPE,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE
        )
        out, err = p.communicate(input=raw_encoded.tobytes())
        self.assertEqual(p.returncode, 0, f"Error: {err.decode('utf-8', errors='ignore')}")
        data = json.loads(out.decode("utf-8"))
        self.assertTrue(data.get("success"))
        self.assertEqual(data.get("action"), "IMAGE_SEARCH")
        self.assertIn("phash", data)
        self.assertIn("dhash", data)
        self.assertIn("colorHistBase64", data)
        self.assertIn("queryPhashes", data)
        self.assertIn("queryDhashes", data)

    def test_cartouche_sub_hashing(self):
        # Create two stamps with identical portrait design but different value tablet text
        stamp_1s = np.ones((300, 240, 3), dtype=np.uint8) * 200
        # Draw shared frame and portrait
        cv2.rectangle(stamp_1s, (20, 20), (220, 280), (50, 50, 50), 2)
        cv2.circle(stamp_1s, (120, 120), 40, (80, 80, 80), -1)
        # Top inscription
        cv2.putText(stamp_1s, "POSTAGE", (60, 45), cv2.FONT_HERSHEY_SIMPLEX, 0.6, (0, 0, 0), 2)

        stamp_11d = stamp_1s.copy()

        # Bottom value tablets
        cv2.putText(stamp_1s, "1/-", (70, 265), cv2.FONT_HERSHEY_SIMPLEX, 1.2, (0, 0, 0), 3)
        cv2.putText(stamp_11d, "11d", (60, 265), cv2.FONT_HERSHEY_SIMPLEX, 1.2, (0, 0, 0), 3)

        p1, d1 = compute_stamp_cartouche_hashes(stamp_1s)
        p2, d2 = compute_stamp_cartouche_hashes(stamp_11d)

        # Bottom tablet hash (p1 vs p2) must distinguish different denominations
        dist_bottom = hamming_distance(p1, p2)
        self.assertGreaterEqual(dist_bottom, 10, f"Expected distinct bottom hashes, got dist={dist_bottom}")

        # Top inscription hash (d1 vs d2) should match closely (both have POSTAGE)
        dist_top = hamming_distance(d1, d2)
        self.assertLessEqual(dist_top, 5, f"Expected matching top inscription hashes, got dist={dist_top}")

        # Identical image must have 0 distance
        p1_clone, d1_clone = compute_stamp_cartouche_hashes(stamp_1s.copy())
        self.assertEqual(hamming_distance(p1, p1_clone), 0)
        self.assertEqual(hamming_distance(d1, d1_clone), 0)

        # Feature extraction includes cartouche hashes
        feats = extract_features(stamp_1s)
        self.assertIn("cartouche_phash", feats)
        self.assertIn("cartouche_dhash", feats)
        self.assertEqual(feats["cartouche_phash"], p1)
        self.assertEqual(feats["cartouche_dhash"], d1)

    def test_orb_scale_normalization_large_image(self):
        # Create a large high-resolution image (1200x800) with salient features
        large_img = np.ones((800, 1200, 3), dtype=np.uint8) * 220
        cv2.circle(large_img, (600, 400), 200, (50, 100, 200), -1)
        cv2.rectangle(large_img, (100, 100), (1100, 700), (0, 0, 0), 10)
        for i in range(10):
            cv2.line(large_img, (150 * i, 0), (150 * i, 800), (30, 30, 30), 3)

        feats = extract_features(large_img)
        self.assertEqual(feats["width"], 1200)
        self.assertEqual(feats["height"], 800)
        self.assertAlmostEqual(feats["aspect_ratio"], 1.5, places=2)
        self.assertGreater(feats["orb_keypoint_count"], 0)
        self.assertIsNotNone(feats["orb_descriptors"])
        # Each ORB descriptor record is packed as: uint16 x (2), uint16 y (2), descriptor (32) = 36 bytes
        self.assertEqual(len(feats["orb_descriptors"]), feats["orb_keypoint_count"] * 36)
        x = int.from_bytes(feats["orb_descriptors"][:2], byteorder="little")
        y = int.from_bytes(feats["orb_descriptors"][2:4], byteorder="little")
        self.assertGreaterEqual(x, 0)
        self.assertLessEqual(x, 480)
        self.assertGreaterEqual(y, 0)
        self.assertLessEqual(y, 480)

    def test_sync_database_batch_streaming(self):
        fd, temp_db = tempfile.mkstemp(suffix=".db")
        os.close(fd)
        try:
            conn = sqlite3.connect(temp_db)
            conn.execute("CREATE TABLE images (hash TEXT PRIMARY KEY, image_data BLOB);")
            for i in range(5):
                img = np.ones((80, 80, 3), dtype=np.uint8) * (40 * i)
                cv2.circle(img, (40, 40), 20, (255, 255, 255), -1)
                _, buf = cv2.imencode(".jpg", img)
                conn.execute("INSERT INTO images VALUES (?, ?)", (f"batch_hash_{i}", buf.tobytes()))
            conn.commit()
            conn.close()

            # Sync with batch_size=2 to test multiple fetch chunks and periodic commits
            indexed_count = sync_database(temp_db, batch_size=2)
            self.assertEqual(indexed_count, 5)

            conn = sqlite3.connect(temp_db)
            cursor = conn.cursor()
            cursor.execute("SELECT count(*) FROM image_index")
            total = cursor.fetchone()[0]
            conn.close()
            self.assertEqual(total, 5)
        finally:
            if os.path.exists(temp_db):
                os.remove(temp_db)

    def test_sync_database_multicore_parallel(self):
        fd, temp_db = tempfile.mkstemp(suffix=".db")
        os.close(fd)
        try:
            conn = sqlite3.connect(temp_db)
            conn.execute("CREATE TABLE images (hash TEXT PRIMARY KEY, image_data BLOB);")
            for i in range(8):
                img = np.ones((100, 100, 3), dtype=np.uint8) * (25 * i)
                cv2.rectangle(img, (10, 10), (90, 90), (i * 20, 200, 100), -1)
                _, buf = cv2.imencode(".jpg", img)
                conn.execute("INSERT INTO images VALUES (?, ?)", (f"parallel_hash_{i}", buf.tobytes()))
            conn.commit()
            conn.close()

            # Sync with max_workers=4 across thread pool
            indexed_count = sync_database(temp_db, max_workers=4)
            self.assertEqual(indexed_count, 8)

            conn = sqlite3.connect(temp_db)
            cursor = conn.cursor()
            cursor.execute("SELECT count(*) FROM image_index")
            total = cursor.fetchone()[0]
            conn.close()
            self.assertEqual(total, 8)
        finally:
            if os.path.exists(temp_db):
                os.remove(temp_db)

    def test_adaptive_margin_segmentation(self):
        # 1. Image on black scanner background (lid)
        canvas_dark = np.zeros((300, 300, 3), dtype=np.uint8)
        stamp_dark = np.ones((160, 120, 3), dtype=np.uint8) * 180
        cv2.rectangle(stamp_dark, (10, 10), (110, 150), (200, 100, 50), -1)
        canvas_dark[70:230, 90:210] = stamp_dark

        crop_dark = segment_collectible_item(canvas_dark)
        self.assertAlmostEqual(crop_dark.shape[0], 160, delta=4)
        self.assertAlmostEqual(crop_dark.shape[1], 120, delta=4)

        # 2. Image on bright album page
        canvas_light = np.ones((300, 300, 3), dtype=np.uint8) * 245
        stamp_light = np.ones((160, 120, 3), dtype=np.uint8) * 60
        canvas_light[70:230, 90:210] = stamp_light

        crop_light = segment_collectible_item(canvas_light)
        self.assertAlmostEqual(crop_light.shape[0], 160, delta=4)
        self.assertAlmostEqual(crop_light.shape[1], 120, delta=4)

        # 3. Tightly cropped image should NOT be cropped
        tight = np.ones((200, 150, 3), dtype=np.uint8) * 150
        cv2.putText(tight, "OMNIX", (20, 100), cv2.FONT_HERSHEY_SIMPLEX, 1.0, (20, 20, 20), 2)
        crop_tight = segment_collectible_item(tight)
        self.assertEqual(crop_tight.shape, tight.shape)

        # 4. Color histogram on dark canvas should match stamp color histogram
        hist_isolated = compute_color_histogram(stamp_dark)
        hist_segmented = compute_color_histogram(canvas_dark)
        f_isolated = np.frombuffer(hist_isolated, dtype=np.float32)
        f_segmented = np.frombuffer(hist_segmented, dtype=np.float32)
        # Cosine similarity between isolated stamp hist and segmented canvas hist should be very high (> 0.95)
        cos_sim = float(np.dot(f_isolated, f_segmented) / (np.linalg.norm(f_isolated) * np.linalg.norm(f_segmented)))
        self.assertGreater(cos_sim, 0.95)

    def test_philatelic_token_filtering(self):
        # Valid denomination tokens
        self.assertTrue(is_valid_philatelic_token("2D"))
        self.assertTrue(is_valid_philatelic_token("1/2D"))
        self.assertTrue(is_valid_philatelic_token("10P"))
        self.assertTrue(is_valid_philatelic_token("2.5S"))
        self.assertTrue(is_valid_philatelic_token("1/-"))
        self.assertTrue(is_valid_philatelic_token("1-1/2"))
        self.assertTrue(is_valid_philatelic_token("1940"))
        self.assertTrue(is_valid_philatelic_token("1840"))
        self.assertTrue(is_valid_philatelic_token("POSTAGE"))
        self.assertTrue(is_valid_philatelic_token("REVENUE"))
        self.assertTrue(is_valid_philatelic_token("CENTENARY"))

        # Invalid junk tokens & OCR noise (non-philatelic words, arbitrary large numbers)
        self.assertFalse(is_valid_philatelic_token("XYZ123"))
        self.assertFalse(is_valid_philatelic_token("ASDF"))
        self.assertFalse(is_valid_philatelic_token("50001"))
        self.assertFalse(is_valid_philatelic_token("99999999"))

    def test_color_histogram_exposure_normalization(self):
        # Stamp at normal exposure (V ~ 210) with neutral paper margin
        img_bright = np.ones((150, 150, 3), dtype=np.uint8) * 250
        cv2.rectangle(img_bright, (15, 15), (135, 135), (30, 100, 210), -1)  # Orange design
        cv2.putText(img_bright, "2D", (35, 90), cv2.FONT_HERSHEY_SIMPLEX, 1.0, (255, 255, 255), 2)

        # Same stamp captured at darker exposure (V ~ 160)
        img_dark = (img_bright * 0.75).astype(np.uint8)

        hist_bright = compute_color_histogram(img_bright)
        hist_dark = compute_color_histogram(img_dark)

        f_bright = np.frombuffer(hist_bright, dtype=np.float32)
        f_dark = np.frombuffer(hist_dark, dtype=np.float32)

        # Exposure normalization and V-smoothing should ensure high similarity (> 0.80)
        cos_sim = float(np.dot(f_bright, f_dark) / (np.linalg.norm(f_bright) * np.linalg.norm(f_dark) + 1e-9))
        self.assertGreater(cos_sim, 0.80, f"Exposure variation caused color similarity to drop too low: {cos_sim}")

    def test_red_vs_orange_color_discrimination(self):
        # Orange catalog stamp (BGR: high red, significant green)
        orange_stamp = np.ones((150, 150, 3), dtype=np.uint8) * 240
        cv2.rectangle(orange_stamp, (15, 15), (135, 135), (60, 110, 220), -1)  # Orange

        # Scarlet/Red catalog stamp (BGR: high red, negligible green)
        red_stamp = np.ones((150, 150, 3), dtype=np.uint8) * 240
        cv2.rectangle(red_stamp, (15, 15), (135, 135), (20, 30, 210), -1)  # Scarlet red

        # Orange query stamp (BGR: real-world photo with slightly different lighting)
        orange_query = np.ones((150, 150, 3), dtype=np.uint8) * 230
        cv2.rectangle(orange_query, (15, 15), (135, 135), (45, 95, 190), -1)  # Orange photo

        f_q = np.frombuffer(compute_color_histogram(orange_query), dtype=np.float32)
        f_orange = np.frombuffer(compute_color_histogram(orange_stamp), dtype=np.float32)
        f_red = np.frombuffer(compute_color_histogram(red_stamp), dtype=np.float32)

        sim_orange = float(np.dot(f_q, f_orange) / (np.linalg.norm(f_q) * np.linalg.norm(f_orange) + 1e-9))
        sim_red = float(np.dot(f_q, f_red) / (np.linalg.norm(f_q) * np.linalg.norm(f_red) + 1e-9))

        self.assertGreater(sim_orange, 0.80, f"Orange query vs Orange stamp similarity too low: {sim_orange}")
        self.assertLess(sim_red, 0.55, f"Orange query vs Red stamp similarity too high: {sim_red}")
        self.assertGreater(sim_orange - sim_red, 0.25, f"Orange did not sufficiently outperform Red: {sim_orange} vs {sim_red}")

    def test_extract_stamp_candidates_preserves_isolated_stamp_with_internal_artwork(self):
        """Regression test: tightly-framed stamps with high-contrast internal artwork
        (e.g. dark buildings or portraits on light backgrounds) must not have their artwork
        sliced into a partial candidate crop.
        """
        # Stamp with border variance (teeth/margin) and a high-contrast central building
        stamp = np.ones((220, 300, 3), dtype=np.uint8) * 245
        for i in range(0, 300, 15):
            cv2.circle(stamp, (i, 0), 4, (100, 100, 100), -1)
            cv2.circle(stamp, (i, 219), 4, (100, 100, 100), -1)
        for j in range(0, 220, 15):
            cv2.circle(stamp, (0, j), 4, (100, 100, 100), -1)
            cv2.circle(stamp, (299, j), 4, (100, 100, 100), -1)
        cv2.rectangle(stamp, (30, 80), (270, 190), (30, 30, 30), -1)

        candidates = extract_stamp_candidates(stamp)
        self.assertEqual(len(candidates), 1)
        self.assertEqual(candidates[0].shape, stamp.shape)

    def test_white_vs_dark_background_segmentation_parity(self):
        """Regression test: photos of collectible stamps taken against white/light paper backgrounds
        must be segmented just as cleanly and accurately as photos taken against dark backgrounds,
        preventing background padding from distorting the aspect ratio or perceptual hashes.
        """
        # Create a realistic stamp (180x110) with perforations and artwork
        stamp_h, stamp_w = 180, 110
        stamp = np.ones((stamp_h, stamp_w, 3), dtype=np.uint8) * 230
        # Stamp design
        cv2.rectangle(stamp, (10, 10), (100, 170), (180, 70, 30), -1)
        cv2.circle(stamp, (55, 60), 25, (240, 240, 240), -1)
        cv2.putText(stamp, "2 1/2d", (20, 140), cv2.FONT_HERSHEY_SIMPLEX, 0.6, (255, 255, 255), 2)

        # Perforation teeth around all 4 edges
        for x in range(0, stamp_w, 10):
            cv2.circle(stamp, (x, 0), 3, (80, 80, 80), -1)
            cv2.circle(stamp, (x, stamp_h - 1), 3, (80, 80, 80), -1)
        for y in range(0, stamp_h, 10):
            cv2.circle(stamp, (0, y), 3, (80, 80, 80), -1)
            cv2.circle(stamp, (stamp_w - 1, y), 3, (80, 80, 80), -1)

        # 1. Mount on dark background (e.g. black card: 35, 35, 35)
        pad_x, pad_y = 60, 50
        dark_canvas = np.full((stamp_h + 2 * pad_y, stamp_w + 2 * pad_x, 3), 35, dtype=np.uint8)
        dark_canvas[pad_y:pad_y + stamp_h, pad_x:pad_x + stamp_w] = stamp

        # 2. Mount on white paper with lighting gradient (left: 170, right: 235)
        white_canvas = np.zeros((stamp_h + 2 * pad_y, stamp_w + 2 * pad_x, 3), dtype=np.uint8)
        tot_w = stamp_w + 2 * pad_x
        tot_h = stamp_h + 2 * pad_y
        u = np.linspace(170, 235, tot_w)[None, :]
        white_canvas[:, :] = np.clip(u, 0, 255).astype(np.uint8)[:, :, None]
        white_canvas[pad_y:pad_y + stamp_h, pad_x:pad_x + stamp_w] = stamp

        crop_dark = segment_collectible_item(dark_canvas)
        crop_white = segment_collectible_item(white_canvas)

        # Both must isolate the stamp cleanly (within 6px of original 180x110)
        self.assertAlmostEqual(crop_dark.shape[0], stamp_h, delta=6)
        self.assertAlmostEqual(crop_dark.shape[1], stamp_w, delta=6)
        self.assertAlmostEqual(crop_white.shape[0], stamp_h, delta=6)
        self.assertAlmostEqual(crop_white.shape[1], stamp_w, delta=6)

        # Aspect ratios must match within 0.05
        ar_dark = float(crop_dark.shape[1]) / float(crop_dark.shape[0])
        ar_white = float(crop_white.shape[1]) / float(crop_white.shape[0])
        ar_true = float(stamp_w) / float(stamp_h)
        self.assertAlmostEqual(ar_dark, ar_true, delta=0.05)
        self.assertAlmostEqual(ar_white, ar_true, delta=0.05)

if __name__ == "__main__":
    unittest.main()
