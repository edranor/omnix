import io
import json
import os
import sys
import tempfile
import unittest
from unittest import mock

PLUGINS_DIR = os.path.abspath(
    os.path.join(
        os.path.dirname(__file__),
        "..",
        "..",
        "shared",
        "src",
        "commonMain",
        "composeResources",
        "files",
        "plugins",
    )
)
if PLUGINS_DIR not in sys.path:
    sys.path.insert(0, PLUGINS_DIR)

import upa_to_omc  # noqa: E402


class TestUpaToOmcPlugin(unittest.TestCase):
    def test_describe_outputs_required_input_schema(self):
        buf = io.StringIO()
        with mock.patch.object(sys, "stdout", buf):
            rc = upa_to_omc.main(["--describe"])
        self.assertEqual(rc, 0)
        data = json.loads(buf.getvalue())
        self.assertIn("inputs", data)
        keys = [item["key"] for item in data["inputs"]]
        self.assertEqual(
            keys,
            ["catalogue_pdf", "results_pdf", "output_path", "default_catalog_system"],
        )
        output_field = next(i for i in data["inputs"] if i["key"] == "output_path")
        self.assertEqual(output_field["type"], "output_file")
        self.assertEqual(output_field["suggestExtension"], ".omc.json")

    def test_ipc_mode_writes_output_file_and_respects_omit_inline_json(self):
        with tempfile.TemporaryDirectory() as tmpdir:
            cat_pdf = os.path.join(tmpdir, "UPA103-Catalogue.pdf")
            res_pdf = os.path.join(tmpdir, "UPA103-PricesRealised.pdf")
            out_omc = os.path.join(tmpdir, "UPA103.omc.json")
            with open(cat_pdf, "wb") as fh:
                fh.write(b"%PDF-1.4")
            with open(res_pdf, "wb") as fh:
                fh.write(b"%PDF-1.4")

            fake_doc = {"format": "omnix_market_comps_v1", "comps": []}
            fake_summary = {
                "source_name": "UPA 103",
                "event_date": "2026-09-24",
                "joined_sold_lots": 12,
                "single_item_lots": 10,
                "set_lots": 2,
            }
            req = json.dumps(
                {
                    "catalogue_pdf": cat_pdf,
                    "results_pdf": res_pdf,
                    "output_path": out_omc,
                    "omit_inline_json": True,
                }
            )
            out_buf = io.StringIO()
            with (
                mock.patch.object(sys, "stdin", io.StringIO(req)),
                mock.patch.object(sys, "stdout", out_buf),
                mock.patch.object(
                    upa_to_omc,
                    "build_omc_document",
                    return_value=(fake_doc, fake_summary, ["Sample warning"]),
                ),
            ):
                rc = upa_to_omc.run_ipc_mode()

            self.assertEqual(rc, 0)
            resp = json.loads(out_buf.getvalue())
            self.assertEqual(resp["status"], "ok")
            self.assertNotIn("omc_json", resp)
            self.assertEqual(resp["output_path"], os.path.abspath(out_omc))
            self.assertIn("UPA 103 (2026-09-24)", resp["message"])
            self.assertEqual(resp["warnings"], ["Sample warning"])
            self.assertTrue(os.path.isfile(out_omc))
            with open(out_omc, "r", encoding="utf-8") as fh:
                written = json.load(fh)
            self.assertEqual(written["format"], "omnix_market_comps_v1")

    def test_ipc_mode_rejects_json_list_gracefully(self):
        out_buf = io.StringIO()
        with (
            mock.patch.object(sys, "stdin", io.StringIO('[{"id": "item-1"}]')),
            mock.patch.object(sys, "stdout", out_buf),
        ):
            rc = upa_to_omc.run_ipc_mode()
        self.assertEqual(rc, 1)
        resp = json.loads(out_buf.getvalue())
        self.assertEqual(resp["status"], "error")
        self.assertIs(resp["success"], False)
        self.assertIn("Settings > Tools", resp["error"])
        self.assertEqual(resp["error"], resp["errorMessage"])

    def test_classify_lot_marks_plural_strips_as_multiple(self):
        lot = upa_to_omc.CatalogueLot(
            lot_number="10245",
            country="Great Britain",
            section="KGVI",
            raw_cat_no="486a-89a",
            description="1941-42 WATERMARK SIDEWAYS 1d, 2d and 2½d in strips of 6, excellent perfs {UM}",
            estimate=30.0,
            page_number=100,
        )
        classified = upa_to_omc.classify_lot(lot)
        self.assertEqual(classified["lot_scope"], "multiple")


if __name__ == "__main__":
    unittest.main()
