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

    def test_build_ssl_context_loads_verified_ca_bundle(self):
        ctx = extractor.build_ssl_context()
        self.assertTrue(ctx.check_hostname)
        self.assertGreater(ctx.cert_store_stats()["x509_ca"], 0)

    def test_extract_http_error_message_unwraps_gemini_and_ollama_json(self):
        gemini_503 = json.dumps(
            {
                "error": {
                    "code": 503,
                    "message": "This model is currently experiencing high demand. Please try again later.",
                    "status": "UNAVAILABLE",
                }
            }
        )
        self.assertEqual(
            extractor.extract_http_error_message(gemini_503),
            "This model is currently experiencing high demand. Please try again later.",
        )

        ollama_404 = json.dumps({"error": "model 'qwen3-vl:30b' not found"})
        self.assertEqual(
            extractor.extract_http_error_message(ollama_404),
            "model 'qwen3-vl:30b' not found",
        )

        self.assertEqual(
            extractor.extract_http_error_message("  Gateway   Timeout  "),
            "Gateway Timeout",
        )
        self.assertEqual(
            extractor.extract_http_error_message("", fallback="Service Unavailable"),
            "Service Unavailable",
        )

    def test_parse_ai_baselines_json_accepts_alternate_wrapper_and_code_keys(self):
        raw = json.dumps(
            {
                "stamps": [
                    {"catalog_number": "465", "mint": 0.40, "used": 0.20},
                    {"number": "465a", "mint": 1.50, "used": None},
                    {"catalog_stamp_code": "479", "mint": "30", "used": "75"},
                    {"stamp_ref": "480", "mint": "40", "used": "20"},
                ]
            }
        )
        rows = extractor.parse_ai_baselines_json(raw)
        self.assertEqual(len(rows), 4)
        self.assertEqual(rows[0]["catalog_code"], "465")
        self.assertEqual(rows[1]["catalog_code"], "465a")
        self.assertEqual(rows[2], {"catalog_code": "479", "mint": "30", "used": "75"})
        self.assertEqual(rows[3], {"catalog_code": "480", "mint": "40", "used": "20"})

    def test_parse_ai_baselines_json_strips_trailing_variety_dots(self):
        raw = json.dumps({"baselines": [{"catalog_code": "462Wi.", "mint": "75", "used": "60"}]})
        rows = extractor.parse_ai_baselines_json(raw)
        self.assertEqual(len(rows), 1)
        self.assertEqual(rows[0]["catalog_code"], "462Wi")

    def test_parse_ai_baselines_json_normalizes_middle_dot_decimals(self):
        raw = json.dumps({"baselines": [{"catalog_code": "486a", "mint": "5·00", "used": "4·50"}]})
        rows = extractor.parse_ai_baselines_json(raw)
        self.assertEqual(len(rows), 1)
        self.assertEqual(rows[0]["mint"], "5.00")
        self.assertEqual(rows[0]["used"], "4.50")

    def test_morphology_detects_sideways_text_lines_and_keeps_upright_unchanged(self):
        from PIL import Image, ImageDraw

        # Upright image with horizontal text-like dark bars
        upright = Image.new("RGB", (300, 300), color=(255, 255, 255))
        draw = ImageDraw.Draw(upright)
        for y in range(40, 260, 24):
            draw.rectangle([30, y, 270, y + 8], fill=(20, 20, 20))
        self.assertFalse(extractor._is_sideways_text_image(upright))

        # Rotated 90° clockwise (vertical bars) should be detected as sideways
        sideways = upright.rotate(-90, expand=True)
        self.assertTrue(extractor._is_sideways_text_image(sideways))

    def test_resolve_leading_orphan_varieties_uses_explicit_parent_or_infers_n_minus_1(self):
        rows = [
            {"catalog_code": "b.", "mint": 22000},
            {"catalog_code": "467", "mint": 5.00, "used": 1.00},
        ]
        # 1. Infer from following sequential item (467 -> 466)
        inferred, warns = extractor.resolve_leading_orphan_varieties(rows)
        self.assertEqual(inferred[0]["catalog_code"], "466b")
        self.assertEqual(inferred[1]["catalog_code"], "467")
        self.assertEqual(len(warns), 1)
        self.assertIn("466b", warns[0])

        # 2. Explicit continuationParentCode overrides N-1 inference
        explicit, exp_warns = extractor.resolve_leading_orphan_varieties(rows, continuation_parent_code="465a")
        self.assertEqual(explicit[0]["catalog_code"], "465ab")
        self.assertEqual(len(exp_warns), 1)
        self.assertIn("465a", exp_warns[0])

        # 3. Normal rows without leading orphan variety are unchanged
        normal = [{"catalog_code": "467", "mint": 5.00}]
        same, no_warns = extractor.resolve_leading_orphan_varieties(normal)
        self.assertEqual(same[0]["catalog_code"], "467")
        self.assertEqual(no_warns, [])

        # 4. Mid-list indented variety suffixes inherit the preceding parent number
        mid_list = [
            {"catalog_code": "491", "mint": 0.20, "used": 0.20},
            {"catalog_code": "a.", "mint": 95.00},
            {"catalog_code": "b", "mint": 120},
            {"catalog_code": "492", "mint": 0.20, "used": 0.50},
            {"catalog_code": "a.", "mint": 50.00},
        ]
        resolved_mid, mid_warns = extractor.resolve_leading_orphan_varieties(mid_list)
        self.assertEqual(
            [r["catalog_code"] for r in resolved_mid],
            ["491", "491a", "491b", "492", "492a"],
        )
        self.assertEqual(mid_warns, [])

    def test_stanley_gibbons_gbp_converts_bare_pence_integers_and_preserves_pounds(self):
        def fake_vision(_b64, _mime, prompt, _req):
            self.assertIn("Copy prices verbatim as strings", prompt)
            self.assertIn("FIRST (leftmost, normal-weight) number is catalog_code", prompt)
            return json.dumps(
                {
                    "baselines": [
                        {"catalog_code": "462", "mint": "30", "used": "25"},
                        {"catalog_code": "462a", "mint": "75", "used": "60"},
                        {"catalog_code": "462ab", "mint": "£110", "used": None},
                        {"catalog_code": "465", "mint": "1·20", "used": 50},
                        {"catalog_code": "465a", "mint": "75·00", "used": "40·00"},
                        {"catalog_code": "465b", "mint": "†", "used": "50·00"},
                        {"catalog_code": "467", "mint": 5, "used": 1},
                        {"catalog_code": "466b", "mint": 22000, "used": None},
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
            },
            vision_caller=fake_vision,
        )
        self.assertEqual(resp["status"], "success")
        payload = json.loads(resp["content"])
        by_code = {row["catalog_code"]: row for row in payload["baselines"]}

        # Bare 1-2 digit integers (int or string) -> pence (decimal pounds)
        self.assertEqual(by_code["462"]["mint"], 0.30)
        self.assertEqual(by_code["462"]["used"], 0.25)
        self.assertEqual(by_code["462a"]["mint"], 0.75)
        self.assertEqual(by_code["462a"]["used"], 0.60)
        self.assertEqual(by_code["465"]["used"], 0.50)

        # Decimal / centered-dot, £-prefixed, and >= 100 values -> pounds
        self.assertEqual(by_code["462ab"]["mint"], 110.0)
        self.assertEqual(by_code["465"]["mint"], 1.20)
        self.assertEqual(by_code["465a"]["mint"], 75.0)
        self.assertEqual(by_code["465a"]["used"], 40.0)
        self.assertNotIn("mint", by_code["465b"])
        self.assertEqual(by_code["465b"]["used"], 50.0)
        # Single-digit bare integers (1-9) are pounds where a model dropped '.00', never 1p-9p
        self.assertEqual(by_code["467"]["mint"], 5)
        self.assertEqual(by_code["467"]["used"], 1)
        self.assertEqual(by_code["466b"]["mint"], 22000)

        # Non-SG catalog (e.g. Scott USD) must NOT divide integer 30 by 100
        scott_rows = extractor.normalize_stanley_gibbons_gbp_prices(
            [{"catalog_code": "100", "mint": 30, "used": 15}],
            publisher_name="Scott",
            currency_code="USD",
        )
        self.assertEqual(scott_rows[0]["mint"], 30)
        self.assertEqual(scott_rows[0]["used"], 15)

        # Spaced £ prefix, comma thousands, and 'p.' suffix edge cases
        self.assertEqual(extractor.normalize_stanley_gibbons_price("£ 120"), 120.0)
        self.assertEqual(extractor.normalize_stanley_gibbons_price("£1,200"), 1200.0)
        self.assertEqual(extractor.normalize_stanley_gibbons_price("1,200·00"), 1200.0)
        self.assertEqual(extractor.normalize_stanley_gibbons_price("75p."), 0.75)

    def test_opencode_vision_requires_api_key_and_parses_openai_response(self):
        with self.assertRaises(ValueError):
            extractor.call_opencode_vision(TINY_PNG_B64, "image/png", "prompt", api_key="")

        captured = {}

        class FakeResp:
            def __enter__(self):
                return self

            def __exit__(self, *args):
                return False

            def read(self):
                return json.dumps(
                    {
                        "choices": [
                            {
                                "message": {
                                    "content": '{"baselines": [{"catalog_code": "479", "mint": "30", "used": "75"}]}'
                                }
                            }
                        ]
                    }
                ).encode("utf-8")

        def fake_urlopen(req, timeout=None, context=None):
            captured["url"] = req.full_url
            captured["auth"] = req.get_header("Authorization")
            captured["session"] = req.get_header("X-opencode-session")
            captured["body"] = json.loads(req.data.decode("utf-8"))
            return FakeResp()

        orig_urlopen = extractor.urllib.request.urlopen
        try:
            extractor.urllib.request.urlopen = fake_urlopen
            resp = extractor.process_request(
                {
                    "imageBase64": TINY_PNG_B64,
                    "mimeType": "image/png",
                    "publisherName": "Stanley Gibbons",
                    "currencyCode": "GBP",
                    "aiProvider": "opencode",
                    "aiModel": "kimi-k2.5",
                    "opencodeApiKey": "oc-test-key",
                    "opencodeUrl": "https://opencode.ai/zen/go/v1",
                }
            )
        finally:
            extractor.urllib.request.urlopen = orig_urlopen

        self.assertEqual(resp["status"], "success")
        self.assertEqual(captured["url"], "https://opencode.ai/zen/go/v1/chat/completions")
        self.assertEqual(captured["auth"], "Bearer oc-test-key")
        self.assertTrue((captured["session"] or "").startswith("omnix-"))
        self.assertEqual(captured["body"]["model"], "kimi-k2.5")
        parsed = json.loads(resp["content"])
        self.assertEqual(parsed["baselines"][0], {"catalog_code": "479", "mint": 0.30, "used": 0.75})

    def test_row_anchor_label_prompt_and_stripping(self):
        prompt = extractor.build_extraction_prompt(
            publisher_name="Stanley Gibbons",
            country_name="Great Britain",
            edition_year=2026,
            currency_code="GBP",
            default_mint_state="mint_unhinged",
        )
        self.assertIn("aligned horizontally", prompt)
        self.assertIn("italic suffix", prompt)
        # Ensure synthetic numeric placeholders are used instead of real KGVI GB catalog codes like 467/468
        self.assertIn('"901"', prompt)
        self.assertIn('"902a"', prompt)
        self.assertNotIn('"467"', prompt)
        self.assertNotIn('"468"', prompt)
        self.assertNotIn('"468a"', prompt)

        raw = json.dumps(
            {
                "baselines": [
                    {
                        "catalog_code": "509",
                        "label": "2s.6d. yellow-green",
                        "mint": "7.50",
                        "used": "1.25",
                    },
                    {
                        "catalog_code": "510",
                        "description": "5s. red",
                        "mint": "35.00",
                        "used": "4.50",
                    },
                ]
            }
        )
        parsed = extractor.parse_ai_baselines_json(raw)
        self.assertEqual(parsed[0], {"catalog_code": "509", "mint": "7.50", "used": "1.25"})
        self.assertEqual(parsed[1], {"catalog_code": "510", "mint": "35.00", "used": "4.50"})

    def test_save_image_path_saves_photo_and_avoids_overwrite(self):
        img_target = os.path.join(self.tmp_dir.name, "sg_2026_gb_page.jpg")
        Path(img_target).write_bytes(b"existing-page-1")

        def fake_vision(_b64, _mime, _prompt, _req):
            return json.dumps({"baselines": [{"catalog_code": "509", "mint": "7.50"}]})

        resp = extractor.process_request(
            {
                "imageBase64": TINY_PNG_B64,
                "mimeType": "image/png",
                "publisherName": "Stanley Gibbons",
                "currencyCode": "GBP",
                "saveImagePath": img_target,
            },
            vision_caller=fake_vision,
        )

        self.assertEqual(resp["status"], "success")
        expected_second = os.path.join(self.tmp_dir.name, "sg_2026_gb_page_2.jpg")
        self.assertEqual(resp["savedImagePath"], expected_second)
        self.assertTrue(os.path.isfile(expected_second))
        self.assertGreater(os.path.getsize(expected_second), 0)
        self.assertEqual(Path(img_target).read_bytes(), b"existing-page-1")

    def test_duplicate_catalog_codes_emit_alignment_warning(self):
        def fake_vision(_b64, _mime, _prompt, _req):
            return json.dumps(
                {
                    "baselines": [
                        {"catalog_code": "468", "mint": "5.00", "used": "1.00"},
                        {"catalog_code": "468", "mint": "60", "used": "75"},
                    ]
                }
            )

        resp = extractor.process_request(
            {
                "imageBase64": TINY_PNG_B64,
                "mimeType": "image/png",
                "publisherName": "Stanley Gibbons",
                "currencyCode": "GBP",
            },
            vision_caller=fake_vision,
        )

        self.assertEqual(resp["status"], "success")
        self.assertTrue(
            any("duplicate catalog code" in w.lower() and "468" in w for w in resp["warnings"]),
            f"Expected duplicate code warning, got: {resp['warnings']}",
        )

    def test_detect_fine_skew_ccw_degrees_recovers_tilted_table_and_skips_level_table(self):
        try:
            import cv2  # noqa: F401
            from PIL import Image, ImageDraw
        except ImportError:
            self.skipTest("Pillow/OpenCV not installed")

        # Synthesize a crisp catalog-like page with horizontal text-sized bars & leader dots
        base = Image.new("RGB", (700, 500), (255, 255, 255))
        draw = ImageDraw.Draw(base)
        for row_idx in range(10):
            y = 60 + row_idx * 36
            # Simulate catalog number glyphs on left, description glyphs in middle, dots, prices on right
            for x in range(40, 95, 10):
                draw.rectangle([x, y, x + 6, y + 14], fill=(0, 0, 0))
            for x in range(140, 320, 12):
                draw.rectangle([x, y + 2, x + 7, y + 14], fill=(0, 0, 0))
            for x in range(340, 510, 12):
                draw.rectangle([x, y + 11, x + 3, y + 14], fill=(0, 0, 0))
            for x in range(540, 650, 12):
                draw.rectangle([x, y, x + 7, y + 14], fill=(0, 0, 0))

        # Already level page should report 0.0
        self.assertEqual(extractor.detect_fine_skew_ccw_degrees(base), 0.0)

        # Tilt page +4.0 deg CCW (right edge higher, just like angled phone photos)
        tilted = base.rotate(4.0, resample=Image.Resampling.BICUBIC, expand=True, fillcolor=(255, 255, 255))
        correction = extractor.detect_fine_skew_ccw_degrees(tilted)
        self.assertAlmostEqual(correction, -4.0, delta=0.75)


if __name__ == "__main__":
    unittest.main()
