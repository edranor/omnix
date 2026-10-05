import unittest
import os
import sys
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
MOBILE_BRIDGE_DIR = PLUGIN_DIR / "mobile_bridge"
if str(MOBILE_BRIDGE_DIR) not in sys.path:
    sys.path.insert(0, str(MOBILE_BRIDGE_DIR))

from capture_image import process_image, get_ui, upload_b64, ImageData, capture_mobile_photo_to_file
from omnix_bridge import generate_dual_qr, find_tkinter_python, BridgeUI, find_available_port, TK_SUBPROCESS_SCRIPT

class TestMobileBridgeCapture(unittest.TestCase):
    def test_process_image_invalid_bytes(self):
        """Invalid or corrupt image bytes should return None without crashing."""
        self.assertIsNone(process_image(b"not-an-image"))
        self.assertIsNone(process_image(b""))

    def test_process_image_no_contours_fallback(self):
        """A uniform solid background has no contours; should return original image intact."""
        solid = np.full((400, 600, 3), 128, dtype=np.uint8)
        _, buf = cv2.imencode(".jpg", solid)
        res = process_image(buf.tobytes())
        self.assertIsNotNone(res)
        self.assertEqual(res.shape, solid.shape)

    def test_process_image_preserves_full_stamp_without_black_mask(self):
        """
        Validates that a stamp on a background is cleanly deskewed and cropped to its full
        bounding rectangle, and no black polygon mask (cv2.fillPoly) is applied to its borders.
        """
        # Create a background (e.g. green cutting mat)
        canvas = np.full((800, 1000, 3), (40, 80, 40), dtype=np.uint8)
        
        # Stamp area: 300x400 centered with white/pink paper and a dark drawing inside
        # Top-left at (300, 250) -> width=400, height=300
        stamp_paper = np.full((300, 400, 3), (200, 200, 240), dtype=np.uint8)
        # Add non-rectangular artwork (e.g. building silhouette)
        cv2.rectangle(stamp_paper, (50, 80), (350, 220), (30, 30, 100), -1)
        
        canvas[250:550, 300:700] = stamp_paper
        
        _, buf = cv2.imencode(".jpg", canvas)
        cropped = process_image(buf.tobytes())
        
        self.assertIsNotNone(cropped)
        ch, cw = cropped.shape[:2]
        
        # Crop should roughly be around 300x400 (with margin / padding), not a tiny strip
        self.assertGreater(cw, 350)
        self.assertLess(cw, 450)
        self.assertGreater(ch, 260)
        self.assertLess(ch, 350)
        
        # Critical: Verify NO black masking was applied to the outer corners of the stamp paper.
        # The corners (10, 10) of the stamp crop must be the paper color (200, 200, 240), NOT pitch black (0, 0, 0)
        corner_pixel = cropped[10, 10]
        self.assertGreater(np.mean(corner_pixel), 50, "Stamp corner should not be blacked out by a polygon mask")

    def test_process_image_no_micro_contour_selection(self):
        """
        Regression test: When a stamp does not have an inner rectangular frame,
        the segmentation must NOT fall back to tiny 1% text/noise contours.
        """
        canvas = np.full((800, 1000, 3), (50, 50, 50), dtype=np.uint8)
        
        # Large stamp (takes ~25% of frame)
        cv2.rectangle(canvas, (200, 200), (600, 600), (220, 220, 220), -1)
        
        # Add a tiny high-contrast 4-point text box inside (takes ~0.5% of frame)
        cv2.rectangle(canvas, (350, 350), (410, 380), (10, 10, 10), -1)
        
        _, buf = cv2.imencode(".jpg", canvas)
        cropped = process_image(buf.tobytes())
        
        self.assertIsNotNone(cropped)
        ch, cw = cropped.shape[:2]
        
        # The crop must encompass the entire stamp (~400x400), NOT just the 60x30 text box!
        self.assertGreater(cw, 350, f"Expected outer stamp width ~400, got {cw}")
        self.assertGreater(ch, 350, f"Expected outer stamp height ~400, got {ch}")

    def test_process_image_backing_card_with_stamp(self):
        """
        When a stamp is mounted on a large card filling > 55% of the frame,
        the inner stamp should be isolated rather than the backing card.
        """
        canvas = np.full((800, 1000, 3), (20, 20, 20), dtype=np.uint8)
        
        # Large black/grey backing card (takes ~65% of frame)
        cv2.rectangle(canvas, (100, 80), (900, 720), (80, 80, 80), -1)
        
        # Stamp on the card (takes ~15% of frame)
        cv2.rectangle(canvas, (350, 250), (650, 550), (240, 240, 240), -1)
        
        _, buf = cv2.imencode(".jpg", canvas)
        cropped = process_image(buf.tobytes())
        
        self.assertIsNotNone(cropped)
        ch, cw = cropped.shape[:2]
        
        # The crop should isolate the stamp (~300x300), not the entire 800x640 card
        self.assertGreater(cw, 260)
        self.assertLess(cw, 450)
        self.assertGreater(ch, 260)
        self.assertLess(ch, 450)

    def test_process_image_preserves_stamp_white_border_when_filling_frame(self):
        """
        Regression test: When a stamp is photographed closely and takes > 55% of the frame,
        its white perforated border must NOT be trimmed off by falsely treating the stamp as a backing card.
        """
        canvas = np.full((800, 1000, 3), (40, 80, 40), dtype=np.uint8)
        # Stamp paper (white) taking 60% of frame (600x800)
        stamp_paper = np.full((600, 800, 3), (240, 240, 240), dtype=np.uint8)
        # Inner printed vignette taking 70% of stamp area
        cv2.rectangle(stamp_paper, (60, 50), (740, 550), (100, 40, 120), -1)
        canvas[100:700, 100:900] = stamp_paper

        _, buf = cv2.imencode(".jpg", canvas)
        cropped = process_image(buf.tobytes())

        self.assertIsNotNone(cropped)
        ch, cw = cropped.shape[:2]
        # Full stamp paper dimensions (~800x600) must be preserved, not trimmed to the inner vignette (~680x500)
        self.assertGreater(cw, 750, f"Expected full stamp width ~800, got {cw}")
        self.assertGreater(ch, 550, f"Expected full stamp height ~600, got {ch}")

    def test_get_ui_offline_camera_capture(self):
        """
        Validates that get_ui() renders HTML supporting offline HTTP LAN native camera capture:
        includes capture="environment", accept="image/*", isSecureContext detection, and local Wi-Fi badge.
        """
        response = get_ui()
        html = response.body.decode("utf-8")
        self.assertIn('capture="environment"', html)
        self.assertIn('accept="image/*"', html)
        self.assertIn("isSecureContext", html)
        self.assertIn("Local Wi-Fi", html)
        self.assertIn("tunnel_url", html)
        self.assertIn("/upload_b64", html)

    def test_generate_dual_qr(self):
        """
        Validates that generate_dual_qr produces valid image files for both single local Wi-Fi
        and dual Local+Tunnel configurations.
        """
        local_url = "http://192.168.1.100:8000"
        p_single = generate_dual_qr(local_url, None)
        self.assertTrue(os.path.exists(p_single))
        self.assertGreater(os.path.getsize(p_single), 500)

        p_dual = generate_dual_qr(local_url, "https://xyz.pinggy.link")
        self.assertTrue(os.path.exists(p_dual))
        self.assertGreater(os.path.getsize(p_dual), 500)

    def test_get_ui_grid_and_spirit_level(self):
        """
        Validates that get_ui() includes the alignment grid overlay, spirit level bubble,
        and device motion tilt detection logic.
        """
        response = get_ui()
        html = response.body.decode("utf-8")
        self.assertIn('id="grid-overlay"', html)
        self.assertIn('id="level-container"', html)
        self.assertIn('id="level-bubble"', html)
        self.assertIn('id="enable-level"', html)
        self.assertIn('id="toggle-grid"', html)
        self.assertIn("devicemotion", html)
        self.assertIn("accelerationIncludingGravity", html)
        self.assertIn("handleMotion", html)

    def test_find_tkinter_python_and_bridge_ui(self):
        """Validates that BridgeUI initializes properly with working tkinter and can update without concealing QR."""
        ui = BridgeUI()
        self.assertIsNotNone(ui)
        if ui.is_subprocess:
            import time
            time.sleep(0.3)
            self.assertIsNone(ui.tk_proc.poll(), "Tkinter subprocess should remain alive without SyntaxError")
        ui.set_status("Testing Status Update")
        ui.close()

    def test_tk_subprocess_script_syntax_validity(self):
        """Regression test: TK_SUBPROCESS_SCRIPT must be a raw string without unterminated string literals when passed to python -c."""
        import subprocess
        py_tk = find_tkinter_python()
        if not py_tk:
            return
        # Launch with stdin that immediately sends QUIT
        proc = subprocess.Popen(
            [py_tk, "-c", TK_SUBPROCESS_SCRIPT],
            stdin=subprocess.PIPE,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            text=True
        )
        stdout, stderr = proc.communicate(input="QUIT\n", timeout=5)
        self.assertNotIn("SyntaxError", stderr)
        self.assertEqual(proc.returncode, 0, f"Subprocess failed with: {stderr}")

    def test_image_search_bridge_capture_mobile_photo(self):
        """Regression test: capture_mobile_photo delegates to capture_mobile_photo_to_file and cleans up."""
        from unittest.mock import patch
        import tempfile
        from image_search_bridge import capture_mobile_photo

        # 1. Success case: image file returned, loaded as ndarray, temp file deleted
        temp_img = tempfile.NamedTemporaryFile(suffix=".jpg", delete=False)
        temp_img_path = temp_img.name
        temp_img.close()
        dummy = np.full((50, 50, 3), 100, dtype=np.uint8)
        cv2.imwrite(temp_img_path, dummy)

        with patch("capture_image.capture_mobile_photo_to_file", return_value=temp_img_path):
            img = capture_mobile_photo()
            self.assertIsNotNone(img)
            self.assertEqual(img.shape, (50, 50, 3))
            self.assertFalse(os.path.exists(temp_img_path), "Temporary capture file should be removed after read")

        # 2. Cancel case: None returned
        with patch("capture_image.capture_mobile_photo_to_file", return_value=None):
            img = capture_mobile_photo()
            self.assertIsNone(img)

    def test_find_available_port(self):
        """Validates that find_available_port returns a valid integer port >= 8000."""
        port = find_available_port(8000)
        self.assertIsInstance(port, int)
        self.assertGreaterEqual(port, 8000)

    def test_upload_b64_raw_and_data_uri(self):
        """Validates that upload_b64 handles both raw base64 and data URI schemes safely without 500 error."""
        import asyncio
        import base64
        solid = np.full((100, 100, 3), 200, dtype=np.uint8)
        _, buf = cv2.imencode(".jpg", solid)
        raw_b64 = base64.b64encode(buf.tobytes()).decode("utf-8")
        data_uri = f"data:image/jpeg;base64,{raw_b64}"

        loop = asyncio.new_event_loop()
        try:
            asyncio.set_event_loop(loop)
            # Test data URI
            res1 = loop.run_until_complete(upload_b64(ImageData(image_b64=data_uri)))
            self.assertEqual(res1.get("status"), "ok")

            # Test raw base64 without prefix
            res2 = loop.run_until_complete(upload_b64(ImageData(image_b64=raw_b64)))
            self.assertEqual(res2.get("status"), "ok")

            # Test invalid base64 returns error dict rather than raising unhandled 500
            res3 = loop.run_until_complete(upload_b64(ImageData(image_b64="not-valid-b64!")))
            self.assertEqual(res3.get("status"), "error")
        finally:
            loop.close()

if __name__ == "__main__":
    unittest.main()
