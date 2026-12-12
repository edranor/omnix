from __future__ import annotations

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

import csv_to_omc  # noqa: E402


class TestCsvToOmcPlugin(unittest.TestCase):
    def test_auto_detects_standard_headers_stamps_and_coins(self):
        with tempfile.TemporaryDirectory() as tmpdir:
            csv_path = os.path.join(tmpdir, "mixed.csv")
            with open(csv_path, "w", encoding="utf-8") as fh:
                fh.write("Lot,Country,Catalog,Code,Description,Grade,Sold Price,Currency,Sale Date,Source\n")
                fh.write('1,"Great Britain",SG,509,"1951 2s6d Festival",MNH,8.50,GBP,2026-11-10,"Club Auction"\n')
                fh.write('2,"United States",KM,110,"1921 Morgan Dollar",VF,32.00,USD,2026-11-11,"Club Auction"\n')
                fh.write('3,"Great Britain",SG,510,"1951 5s Red",U/M,Unsold,GBP,2026-11-11,"Club Auction"\n')

            doc, summary, _ = csv_to_omc.build_omc_document(input_path=csv_path)

        self.assertEqual(doc["source_name"], "Club Auction")
        self.assertEqual(summary["emitted_comps"], 2)
        self.assertEqual(summary["skipped_unsold"], 1)

        by_lot = {c["lot_number"]: c for c in doc["comps"]}
        self.assertEqual(by_lot["1"]["catalog_system"], "SG")
        self.assertEqual(by_lot["1"]["catalog_code"], "509")
        self.assertEqual(by_lot["1"]["market_state"], "mint_unhinged")
        self.assertAlmostEqual(by_lot["1"]["sale_price"], 8.50)

        self.assertEqual(by_lot["2"]["catalog_system"], "KM")
        self.assertEqual(by_lot["2"]["catalog_code"], "110")
        self.assertEqual(by_lot["2"]["market_state"], "vf")
        self.assertEqual(by_lot["2"]["currency"], "USD")

    def test_custom_column_overrides_and_ipc_mode(self):
        desc = csv_to_omc.describe_plugin()
        self.assertIn("Generic CSV", desc["name"])

        with tempfile.TemporaryDirectory() as tmpdir:
            tsv_path = os.path.join(tmpdir, "custom.tsv")
            out_path = os.path.join(tmpdir, "custom.omc.json")
            with open(tsv_path, "w", encoding="utf-8") as fh:
                fh.write("MyDesc\tHammerAmt\tMyDate\n")
                fh.write("Great Britain SG 512 £1 Brown U/M\t£22.00\t2026-11-25\n")

            req = {
                "input_path": tsv_path,
                "output_path": out_path,
                "source_name": "Spink London",
                "title_col": "MyDesc",
                "price_col": "HammerAmt",
                "date_col": "MyDate",
                "buyers_premium_pct": "20",
                "omit_inline_json": True,
            }
            out_buf = io.StringIO()
            with mock.patch.object(sys, "stdin", io.StringIO(json.dumps(req))), mock.patch.object(sys, "stdout", out_buf):
                rc = csv_to_omc.run_ipc()

            self.assertEqual(rc, 0)
            with open(out_path, "r", encoding="utf-8") as fh:
                written = json.load(fh)
            self.assertEqual(written["source_name"], "Spink London")
            self.assertEqual(written["comps"][0]["catalog_code"], "512")
            self.assertAlmostEqual(written["comps"][0]["sale_price"], 26.40)  # 22 * 1.20


if __name__ == "__main__":
    unittest.main()
