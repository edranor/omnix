import os
import sys
import json
import base64
import unittest
from unittest.mock import patch, MagicMock
from pathlib import Path
import tempfile

# Add shared plugins directory to sys.path
PLUGINS_DIR = Path(__file__).resolve().parent.parent.parent / "shared" / "src" / "commonMain" / "composeResources" / "files" / "plugins"
sys.path.insert(0, str(PLUGINS_DIR))

import gemini_search_bridge

class TestGeminiSearchBridge(unittest.TestCase):
    def setUp(self):
        self.temp_dir = tempfile.TemporaryDirectory()
        self.temp_path = Path(self.temp_dir.name)

    def tearDown(self):
        self.temp_dir.cleanup()

    def test_prepare_image_bytes_from_base64(self):
        # Create a tiny 10x10 dummy PNG / JPEG image
        dummy_bytes = b"\xff\xd8\xff\xe0\x00\x10JFIF\x00\x01\x01\x01\x00`\x00`\x00\x00\xff\xdb\x00C\x00"
        b64_in = f"data:image/jpeg;base64,{base64.b64encode(dummy_bytes).decode('ascii')}"

        jpeg_bytes, data_uri = gemini_search_bridge.prepare_image_bytes(raw_b64=b64_in)
        self.assertIsNotNone(jpeg_bytes)
        self.assertTrue(data_uri.startswith("data:image/jpeg;base64,"))

    def test_prepare_image_bytes_from_file(self):
        test_file = self.temp_path / "test_stamp.jpg"
        test_bytes = b"fake_jpeg_content"
        test_file.write_bytes(test_bytes)

        jpeg_bytes, data_uri = gemini_search_bridge.prepare_image_bytes(image_path=str(test_file))
        self.assertEqual(jpeg_bytes, test_bytes)
        self.assertTrue(data_uri.startswith("data:image/jpeg;base64,"))

    def test_get_and_save_api_key(self):
        config_file = self.temp_path / "gemini_api_key.txt"
        with patch.object(gemini_search_bridge, "CONFIG_KEY_LOCATIONS", [config_file]):
            with patch.dict(os.environ, {}, clear=True):
                self.assertEqual(gemini_search_bridge.get_saved_api_key(), "")
                gemini_search_bridge.save_api_key("AIzaSyTestKey123")
                self.assertEqual(gemini_search_bridge.get_saved_api_key(), "AIzaSyTestKey123")

    def test_query_gemini_vision_success_with_markdown_fence(self):
        fake_gemini_json = {
            "country": "Great Britain",
            "year": "1940",
            "denomination": "3d",
            "series": "Stamp Centenary Issue",
            "catalog_number": "SG 484, Scott 257",
            "color": "Deep violet",
            "description": "Portraits of Queen Victoria and King George VI",
            "notes": "Centenary of the Penny Black, perf 14.5 x 14",
            "confidence": "HIGH"
        }
        # Simulate Gemini returning response wrapped in ```json ... ``` markdown fence
        model_output_text = f"```json\n{json.dumps(fake_gemini_json)}\n```"

        api_response_obj = {
            "candidates": [
                {
                    "content": {
                        "parts": [
                            {"text": model_output_text}
                        ]
                    }
                }
            ]
        }
        mock_response_bytes = json.dumps(api_response_obj).encode("utf-8")

        mock_cm = MagicMock()
        mock_cm.read.return_value = mock_response_bytes
        mock_cm.__enter__.return_value = mock_cm

        with patch("urllib.request.urlopen", return_value=mock_cm):
            result = gemini_search_bridge.query_gemini_vision(b"dummy_bytes", "fake_key")
            self.assertTrue(result["success"])
            data = result["data"]
            self.assertEqual(data["country"], "Great Britain")
            self.assertEqual(data["year"], "1940")
            self.assertEqual(data["denomination"], "3d")
            self.assertEqual(data["catalog_number"], "SG 484, Scott 257")

    def test_run_gemini_identification_end_to_end(self):
        fake_gemini_json = {
            "country": "Great Britain",
            "year": "1940",
            "denomination": "3d",
            "series": "Stamp Centenary Issue",
            "catalog_number": "SG 484",
            "color": "Deep violet",
            "description": "Portraits of Victoria and George VI",
            "notes": "Penny Black Centenary",
            "confidence": "HIGH"
        }
        test_file = self.temp_path / "test_stamp.jpg"
        test_file.write_bytes(b"dummy_image_data")

        with patch.object(gemini_search_bridge, "query_gemini_vision", return_value={"success": True, "data": fake_gemini_json}):
            resp = gemini_search_bridge.run_gemini_identification(image_path=str(test_file), api_key="test_key")

            self.assertTrue(resp["success"])
            self.assertEqual(resp["action"], "AI_IDENTIFY")
            self.assertIn("Great Britain (1940) 3d", resp["displayMessage"])
            self.assertEqual(resp["aiIdentification"]["country"], "Great Britain")
            self.assertEqual(resp["aiIdentification"]["year"], "1940")
            self.assertEqual(resp["aiIdentification"]["denomination"], "3d")
            self.assertEqual(resp["aiIdentification"]["catalog_number"], "SG 484")

    def test_run_gemini_identification_missing_key(self):
        test_file = self.temp_path / "test_stamp.jpg"
        test_file.write_bytes(b"dummy_image_data")

        with patch.object(gemini_search_bridge, "get_saved_api_key", return_value=""):
            with patch.object(gemini_search_bridge, "prompt_api_key_dialog", return_value=""):
                resp = gemini_search_bridge.run_gemini_identification(image_path=str(test_file))
                self.assertFalse(resp["success"])
                self.assertIn("Google Gemini API Key is required", resp["errorMessage"])

    def test_get_ssl_context_returns_valid_context(self):
        ctx = gemini_search_bridge.get_ssl_context()
        self.assertIsNotNone(ctx)

    def test_query_gemini_vision_retries_on_cert_verify_failed(self):
        fake_gemini_json = {
            "country": "France",
            "year": "1849",
            "denomination": "20c",
            "series": "Ceres Issue",
            "catalog_number": "Yvert 3",
            "color": "Black",
            "description": "Head of Ceres",
            "notes": "First stamp of France",
            "confidence": "HIGH"
        }
        api_response_obj = {
            "candidates": [
                {
                    "content": {
                        "parts": [
                            {"text": json.dumps(fake_gemini_json)}
                        ]
                    }
                }
            ]
        }
        mock_response_bytes = json.dumps(api_response_obj).encode("utf-8")
        mock_cm = MagicMock()
        mock_cm.read.return_value = mock_response_bytes
        mock_cm.__enter__.return_value = mock_cm

        import urllib.error
        ssl_fail = urllib.error.URLError("[SSL: CERTIFICATE_VERIFY_FAILED] certificate verify failed: unable to get local issuer certificate")

        # First call fails with SSL cert error, second succeeds via unverified fallback
        with patch("urllib.request.urlopen", side_effect=[ssl_fail, mock_cm]):
            result = gemini_search_bridge.query_gemini_vision(b"dummy_bytes", "fake_key")
            self.assertTrue(result["success"])
            self.assertEqual(result["data"]["country"], "France")

    def test_query_gemini_vision_includes_item_context(self):
        fake_gemini_json = {
            "country": "Great Britain",
            "year": "1840",
            "denomination": "1d",
            "series": "Line Engraved",
            "catalog_number": "SG 1, Scott 1",
            "color": "Black",
            "description": "Queen Victoria portrait",
            "notes": "Penny Black",
            "confidence": "HIGH"
        }
        api_response_obj = {
            "candidates": [
                {
                    "content": {
                        "parts": [
                            {"text": json.dumps(fake_gemini_json)}
                        ]
                    }
                }
            ]
        }
        mock_response_bytes = json.dumps(api_response_obj).encode("utf-8")
        mock_cm = MagicMock()
        mock_cm.read.return_value = mock_response_bytes
        mock_cm.__enter__.return_value = mock_cm

        captured_requests = []
        def fake_urlopen(req, **kwargs):
            mock_cm_instance = MagicMock()
            mock_cm_instance.read.return_value = mock_response_bytes
            mock_cm_instance.__enter__.return_value = mock_cm_instance
            captured_requests.append(req)
            return mock_cm_instance

        item_ctx = {
            "title": "Penny Black",
            "countryName": "Great Britain",
            "catalogCode": "SG 1",
            "issueYear": 1840,
            "faceValue": "1d"
        }

        with patch("urllib.request.urlopen", side_effect=fake_urlopen):
            result = gemini_search_bridge.query_gemini_vision(b"dummy_bytes", "fake_key", item_context=item_ctx)
            self.assertTrue(result["success"])
            self.assertEqual(result["data"]["country"], "Great Britain")
            self.assertEqual(len(captured_requests), 1)
            payload = json.loads(captured_requests[0].data.decode("utf-8"))
            prompt = payload["contents"][0]["parts"][0]["text"]
            self.assertIn("Penny Black", prompt)
            self.assertIn("Great Britain", prompt)
            self.assertIn("SG 1", prompt)
            self.assertIn("1840", prompt)

    def test_main_stdin_with_image_base64_and_context(self):
        b64_img = base64.b64encode(b"dummy_stamp_image").decode("ascii")
        input_data = {
            "id": "item_123",
            "title": "Penny Black",
            "countryName": "Great Britain",
            "imageBase64": b64_img,
            "geminiApiKey": "test_key_from_stdin"
        }
        fake_result = {
            "success": True,
            "data": {
                "country": "Great Britain",
                "year": "1840",
                "denomination": "1d",
                "series": "Line Engraved",
                "catalog_number": "SG 1",
                "notes": "Penny Black",
                "confidence": "HIGH"
            }
        }

        from io import StringIO
        import io
        stdin_stream = io.StringIO(json.dumps(input_data))
        stdout_stream = io.StringIO()

        with patch("sys.stdin", stdin_stream), patch("sys.stdout", stdout_stream), patch.object(stdin_stream, "isatty", return_value=False):
            with patch.object(gemini_search_bridge, "query_gemini_vision", return_value=fake_result) as mock_query:
                gemini_search_bridge.main()
                self.assertTrue(mock_query.called)
                _, kwargs = mock_query.call_args
                self.assertIsNotNone(kwargs.get("item_context"))
                self.assertEqual(kwargs["item_context"]["title"], "Penny Black")

        output = json.loads(stdout_stream.getvalue())
        self.assertTrue(output["success"])
        self.assertEqual(output["action"], "AI_IDENTIFY")
        self.assertEqual(output["aiIdentification"]["country"], "Great Britain")

    def test_run_gemini_identification_mobile_choice_success(self):
        fake_gemini_json = {
            "country": "France",
            "year": "1849",
            "denomination": "20c",
            "series": "Ceres",
            "catalog_number": "Yvert 3",
            "confidence": "HIGH"
        }
        test_file = self.temp_path / "captured_mobile_stamp.jpg"
        test_file.write_bytes(b"dummy_mobile_stamp_bytes")

        with patch.object(gemini_search_bridge, "show_choice_dialog", return_value="mobile"):
            with patch("capture_image.capture_mobile_photo_to_file", return_value=str(test_file)):
                with patch.object(gemini_search_bridge, "query_gemini_vision", return_value={"success": True, "data": fake_gemini_json}):
                    resp = gemini_search_bridge.run_gemini_identification(api_key="test_key")
                    self.assertTrue(resp["success"])
                    self.assertEqual(resp["action"], "AI_IDENTIFY")
                    self.assertEqual(resp["aiIdentification"]["country"], "France")

    def test_run_gemini_identification_mobile_choice_cancelled(self):
        with patch.object(gemini_search_bridge, "show_choice_dialog", return_value="mobile"):
            with patch("capture_image.capture_mobile_photo_to_file", return_value=None):
                resp = gemini_search_bridge.run_gemini_identification(api_key="test_key")
                self.assertFalse(resp["success"])
                self.assertEqual(resp["errorMessage"], "No image captured from mobile device.")

if __name__ == "__main__":
    unittest.main()


