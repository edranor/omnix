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

import san_to_omc  # noqa: E402


SAN_HTML = """<!DOCTYPE html>
<html>
<head><title>StampAuctionNetwork - Prices Realized</title></head>
<body>
  <table>
    <tr><th>Lot</th><th>Catalog</th><th>Description</th><th>Realized</th></tr>
    <tr>
      <td>101</td>
      <td>#114</td>
      <td>United States 1869 3c Ultramarine MNH XF, CV $450</td>
      <td>$320.00</td>
    </tr>
    <tr>
      <td>102</td>
      <td>#230-245</td>
      <td>United States Columbian Issue complete set LH, slight thin on $1</td>
      <td>$4,500</td>
    </tr>
    <tr>
      <td>103</td>
      <td>#65</td>
      <td>United States 1861 3c Rose Used</td>
      <td>Unsold</td>
    </tr>
    <tr>
      <td>104</td>
      <td>#212</td>
      <td>United States horiz. pair MNH</td>
      <td>$85.00</td>
    </tr>
  </table>
</body>
</html>
"""


class TestSanToOmcPlugin(unittest.TestCase):
    def test_parses_san_prices_realized_table_with_buyers_premium_and_faults(self):
        with tempfile.TemporaryDirectory() as tmpdir:
            html_path = os.path.join(tmpdir, "san.html")
            with open(html_path, "w", encoding="utf-8") as fh:
                fh.write(SAN_HTML)

            doc, summary, warnings = san_to_omc.build_omc_document(
                input_path=html_path,
                default_country="United States",
                default_catalog_system="Sc",
                buyers_premium_pct=15.0,
            )

        self.assertEqual(doc["format"], "omnix_market_comps_v1")
        self.assertEqual(doc["source_type"], "auction")
        self.assertEqual(doc["source_name"], "StampAuctionNetwork")
        self.assertEqual(summary["emitted_comps"], 2)
        self.assertEqual(summary["skipped_unsold"], 1)
        self.assertEqual(summary["skipped_non_comparable"], 1)
        self.assertTrue(any("unsold" in w.lower() for w in warnings))

        by_lot = {c["lot_number"]: c for c in doc["comps"]}
        c101 = by_lot["101"]
        self.assertEqual(c101["catalog_system"], "Sc")
        self.assertEqual(c101["catalog_code"], "114")
        self.assertEqual(c101["market_state"], "mint_unhinged")
        self.assertAlmostEqual(c101["sale_price"], 368.00)  # 320 * 1.15
        self.assertAlmostEqual(c101["catalog_value"], 450.0)
        self.assertFalse(c101["has_faults"])

        c102 = by_lot["102"]
        self.assertEqual(c102["lot_scope"], "set")
        self.assertEqual(c102["range_start"], "230")
        self.assertEqual(c102["range_end"], "245")
        self.assertEqual(c102["market_state"], "mint_hinged")
        self.assertTrue(c102["has_faults"])
        self.assertIn("thin", c102["fault_tags"])

    def test_ipc_mode_and_describe_and_non_dict_guard(self):
        desc = san_to_omc.describe_plugin()
        self.assertIn("StampAuctionNetwork", desc["name"])
        self.assertTrue(any(f["key"] == "input_path" for f in desc["inputs"]))

        out_err = io.StringIO()
        with mock.patch.object(sys, "stdin", io.StringIO("[]")), mock.patch.object(sys, "stdout", out_err):
            rc = san_to_omc.run_ipc()
        self.assertEqual(rc, 1)
        self.assertEqual(json.loads(out_err.getvalue())["status"], "error")

        with tempfile.TemporaryDirectory() as tmpdir:
            csv_path = os.path.join(tmpdir, "san.csv")
            out_path = os.path.join(tmpdir, "san.omc.json")
            with open(csv_path, "w", encoding="utf-8") as fh:
                fh.write("Lot,Description,Realized,Currency,Date\n")
                fh.write('55,"Great Britain SG 509 2s6d MNH",14.50,GBP,2026-11-20\n')

            req = {"input_path": csv_path, "output_path": out_path, "omit_inline_json": True}
            out_ok = io.StringIO()
            with mock.patch.object(sys, "stdin", io.StringIO(json.dumps(req))), mock.patch.object(sys, "stdout", out_ok):
                rc_ok = san_to_omc.run_ipc()

            self.assertEqual(rc_ok, 0)
            resp = json.loads(out_ok.getvalue())
            self.assertEqual(resp["status"], "ok")
            self.assertNotIn("omc_json", resp)
            with open(out_path, "r", encoding="utf-8") as fh:
                written = json.load(fh)
            self.assertEqual(written["comps"][0]["catalog_code"], "509")


if __name__ == "__main__":
    unittest.main()
