import base64
import importlib.util
import json
import os
import tempfile
import unittest
from pathlib import Path

PLUGIN_PATH = (
    Path(__file__).resolve().parents[2]
    / "shared"
    / "src"
    / "commonMain"
    / "composeResources"
    / "files"
    / "plugins"
    / "catalog_page_extractor.py"
)

spec = importlib.util.spec_from_file_location("catalog_page_extractor", PLUGIN_PATH)
extractor = importlib.util.module_from_spec(spec)
spec.loader.exec_module(extractor)

# Minimal valid 1x1 PNG bytes for testing without requiring external image files
TINY_PNG_B64 = (
    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII="
)


class TestCatalogPageExtractor(unittest.TestCase):
    def setUp(self):
        self.tmp_dir = tempfile.TemporaryDirectory()

    def tearDown(self):
        self.tmp_dir.cleanup()

    def test_strip_fences_and_parse_ai_json(self):
        fenced = """```json
        {
          "baselines": [
            {"catalog_code": "465", "mint": 0.40, "used": 0.20},
            {"catalog_code": "465a", "mint": 1.25, "used": "—"},
            {"catalog_code": "", "mint": 9.99}
          ]
        }
        ```"""
        rows = extractor.parse_ai_baselines_json(fenced)
        self.assertEqual(len(rows), 2)
        self.assertEqual(rows[0], {"catalog_code": "465", "mint": 0.40, "used": 0.20})
        self.assertEqual(rows[1], {"catalog_code": "465a", "mint": 1.25})

    def test_process_request_json_output_and_save_file(self):
        save_path = os.path.join(self.tmp_dir.name, "sg_2026_page.json")

        def fake_vision(_b64, _mime, prompt, _req):
            self.assertIn("Stanley Gibbons", prompt)
            self.assertIn("Great Britain", prompt)
            return json.dumps(
                {
                    "baselines": [
                        {"catalog_code": "SG 465", "mint": 0.40, "used": 0.20},
                        {"catalog_code": "SG 466", "mint": 0.65, "used": 0.30},
                    ]
                }
            )

        resp = extractor.process_request(
            {
                "imageBase64": TINY_PNG_B64,
                "mimeType": "image/png",
                "publisherName": "Stanley Gibbons",
                "countryName": "Great Britain",
                "editionYear": 2026,
                "currencyCode": "GBP",
                "outputFormat": "json",
                "saveOutputPath": save_path,
            },
            vision_caller=fake_vision,
        )

        self.assertEqual(resp["status"], "success")
        self.assertEqual(resp["format"], "json")
        self.assertEqual(resp["savedPath"], save_path)
        self.assertTrue(os.path.isfile(save_path))

        saved = json.loads(Path(save_path).read_text(encoding="utf-8"))
        self.assertEqual(saved["catalog_source"], "Stanley Gibbons")
        self.assertEqual(saved["edition_year"], 2026)
        self.assertEqual(saved["currency"], "GBP")
        self.assertEqual(saved["country"], "Great Britain")
        self.assertEqual(len(saved["baselines"]), 2)

    def test_process_request_csv_output_from_image_file(self):
        img_path = os.path.join(self.tmp_dir.name, "page.png")
        Path(img_path).write_bytes(base64.b64decode(TINY_PNG_B64))

        def fake_vision(_b64, _mime, _prompt, _req):
            return json.dumps(
                {
                    "baselines": [
                        {"catalog_code": "465", "mint": 0.40, "used": 0.20},
                        {"catalog_code": "465a", "mint": 1.50},
                    ]
                }
            )

        resp = extractor.process_request(
            {
                "imagePath": img_path,
                "publisherName": "Stanley Gibbons",
                "currencyCode": "GBP",
                "outputFormat": "csv",
            },
            vision_caller=fake_vision,
        )

        self.assertEqual(resp["status"], "success")
        self.assertEqual(resp["format"], "csv")
        lines = resp["content"].strip().splitlines()
        self.assertEqual(lines[0], "catalog_code,mint,used")
        self.assertEqual(lines[1], "465,0.4,0.2")
        self.assertEqual(lines[2], "465a,1.5,")

    def test_process_request_errors_cleanly_when_image_missing(self):
        resp = extractor.process_request({"imagePath": "/nonexistent/page.jpg"})
        self.assertEqual(resp["status"], "error")
        self.assertIn("not found", resp["error"].lower())

    def test_save_output_path_avoids_overwriting_existing_page_scans(self):
        base_path = os.path.join(self.tmp_dir.name, "sg_2026_baselines.json")
        Path(base_path).write_text("existing page 1", encoding="utf-8")

        def fake_vision(_b64, _mime, _prompt, _req):
            return json.dumps({"baselines": [{"catalog_code": "465", "used": 0.20}]})

        resp = extractor.process_request(
            {
                "imageBase64": TINY_PNG_B64,
                "mimeType": "image/png",
                "outputFormat": "json",
                "saveOutputPath": base_path,
            },
            vision_caller=fake_vision,
        )
        self.assertEqual(resp["status"], "success")
        expected_second = os.path.join(self.tmp_dir.name, "sg_2026_baselines_2.json")
        self.assertEqual(resp["savedPath"], expected_second)
        self.assertEqual(Path(base_path).read_text(encoding="utf-8"), "existing page 1")
        self.assertTrue(os.path.isfile(expected_second))


if __name__ == "__main__":
    unittest.main()
