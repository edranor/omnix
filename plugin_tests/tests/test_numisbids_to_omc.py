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

import numisbids_to_omc  # noqa: E402


NUMISBIDS_HTML = """<!DOCTYPE html>
<html>
<head><title>NumisBids - Auction Results</title></head>
<body>
  <div class="browse">
    <div class="lot"><a href="https://www.numisbids.com/n.php?p=lot&sid=1&lot=142">Lot 142</a></div>
    <div class="description">Great Britain 1937 George VI Crown, S. 4078, FDC Proof</div>
    <div class="prices">Estimate: £80 | Realized: £140</div>
    <div class="date">14 Nov 2026</div>
  </div>
  <div class="browse">
    <div class="lot"><a href="https://www.numisbids.com/n.php?p=lot&sid=1&lot=143">Lot 143</a></div>
    <div class="description">United States 1921 Morgan Dollar KM# 110, VF, lightly cleaned, rim knock</div>
    <div class="prices">Estimate: 30 EUR | Realized: 45 EUR</div>
  </div>
  <div class="browse">
    <div class="lot">Lot 144</div>
    <div class="description">Switzerland 1935 20 Francs Vreneli Fr. 499, Stempelglanz</div>
    <div class="prices">Realized: CHF 420</div>
  </div>
  <div class="browse">
    <div class="lot">Lot 145</div>
    <div class="description">Great Britain KM# 820 Shilling EF</div>
    <div class="prices">Realized: Unsold</div>
  </div>
  <div class="browse">
    <div class="lot">Lot 146</div>
    <div class="description">Group lot of 12 British silver coins KM# 818 VF</div>
    <div class="prices">Realized: £95</div>
  </div>
</body>
</html>
"""


class TestNumisBidsToOmcPlugin(unittest.TestCase):
    def test_parses_numisbids_html_grades_faults_currencies_and_buyers_premium(self):
        with tempfile.TemporaryDirectory() as tmpdir:
            html_path = os.path.join(tmpdir, "numisbids.html")
            with open(html_path, "w", encoding="utf-8") as fh:
                fh.write(NUMISBIDS_HTML)

            doc, summary, _ = numisbids_to_omc.build_omc_document(
                input_path=html_path,
                default_catalog_system="KM",
                buyers_premium_pct=20.0,
            )

        self.assertEqual(doc["source_name"], "NumisBids")
        self.assertEqual(doc["source_type"], "auction")
        self.assertEqual(summary["emitted_comps"], 3)
        self.assertEqual(summary["skipped_unsold"], 1)
        self.assertEqual(summary["skipped_non_comparable"], 1)

        by_lot = {c["lot_number"]: c for c in doc["comps"]}
        c142 = by_lot["142"]
        self.assertEqual(c142["country"], "Great Britain")
        self.assertEqual(c142["catalog_system"], "Spink")
        self.assertEqual(c142["catalog_code"], "4078")
        self.assertEqual(c142["market_state"], "proof")
        self.assertAlmostEqual(c142["sale_price"], 168.0)  # 140 * 1.20
        self.assertEqual(c142["currency"], "GBP")
        self.assertEqual(c142["sale_date"], "2026-11-14")

        c143 = by_lot["143"]
        self.assertEqual(c143["catalog_system"], "KM")
        self.assertEqual(c143["catalog_code"], "110")
        self.assertEqual(c143["market_state"], "vf")
        self.assertTrue(c143["has_faults"])
        self.assertIn("cleaned", c143["fault_tags"])
        self.assertIn("rim_knock", c143["fault_tags"])

        c144 = by_lot["144"]
        self.assertEqual(c144["country"], "Switzerland")
        self.assertEqual(c144["catalog_system"], "Fr")
        self.assertEqual(c144["catalog_code"], "499")
        self.assertEqual(c144["market_state"], "unc")
        self.assertEqual(c144["currency"], "CHF")

    def test_ipc_mode_and_describe(self):
        desc = numisbids_to_omc.describe_plugin()
        self.assertIn("NumisBids", desc["name"])

        with tempfile.TemporaryDirectory() as tmpdir:
            csv_path = os.path.join(tmpdir, "nb.csv")
            out_path = os.path.join(tmpdir, "nb.omc.json")
            with open(csv_path, "w", encoding="utf-8") as fh:
                fh.write("Lot,Description,Realized,Currency\n")
                fh.write('10,"Germany 1913 3 Mark KM# 189 vz",65.00,EUR\n')

            req = {"input_path": csv_path, "output_path": out_path, "omit_inline_json": True}
            out_buf = io.StringIO()
            with mock.patch.object(sys, "stdin", io.StringIO(json.dumps(req))), mock.patch.object(sys, "stdout", out_buf):
                rc = numisbids_to_omc.run_ipc()

            self.assertEqual(rc, 0)
            with open(out_path, "r", encoding="utf-8") as fh:
                written = json.load(fh)
            self.assertEqual(written["comps"][0]["catalog_code"], "189")
            self.assertEqual(written["comps"][0]["market_state"], "ef")


if __name__ == "__main__":
    unittest.main()
