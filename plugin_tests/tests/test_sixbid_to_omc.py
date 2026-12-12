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

import sixbid_to_omc  # noqa: E402


SIXBID_HTML = """<!DOCTYPE html>
<html>
<head><title>Sixbid Coin Archive - Auction Results</title></head>
<body>
  <article class="auction-lot" data-lot-id="215">
    <span class="lot-number">Los 215</span>
    <a class="lot-title" href="https://www.sixbid.com/en/lot/215">
      Germany 1901 Prussia 5 Mark KM# 526, vorzüglich
    </a>
    <span class="hammer-price">Ergebnis: 1.250 €</span>
    <span class="auction-date">18.11.2026</span>
  </article>
  <article class="auction-lot" data-lot-id="216">
    <span class="lot-number">Los 216</span>
    <a class="lot-title" href="https://www.sixbid.com/en/lot/216">
      Great Britain 1951 5 Pounds Banknote Pick 344a, UNC
    </a>
    <span class="hammer-price">Hammer: CHF 1'400</span>
    <span class="auction-date">2026-11-18</span>
  </article>
  <article class="auction-lot" data-lot-id="217">
    <span class="lot-number">Los 217</span>
    <a class="lot-title" href="https://www.sixbid.com/en/lot/217">
      France 1875 20 Francs KM# 825, TTB, gelocht
    </a>
    <span class="hammer-price">Nicht verkauft</span>
  </article>
</body>
</html>
"""


class TestSixbidToOmcPlugin(unittest.TestCase):
    def test_parses_sixbid_html_european_swiss_prices_and_banknote_pick_ref(self):
        with tempfile.TemporaryDirectory() as tmpdir:
            html_path = os.path.join(tmpdir, "sixbid.html")
            with open(html_path, "w", encoding="utf-8") as fh:
                fh.write(SIXBID_HTML)

            doc, summary, _ = sixbid_to_omc.build_omc_document(
                input_path=html_path,
                default_catalog_system="KM",
            )

        self.assertEqual(doc["source_name"], "Sixbid Archive")
        self.assertEqual(doc["source_type"], "auction")
        self.assertEqual(summary["emitted_comps"], 2)
        self.assertEqual(summary["skipped_unsold"], 1)

        by_lot = {c["lot_number"]: c for c in doc["comps"]}
        c215 = by_lot["215"]
        self.assertEqual(c215["country"], "Germany")
        self.assertEqual(c215["catalog_system"], "KM")
        self.assertEqual(c215["catalog_code"], "526")
        self.assertEqual(c215["market_state"], "ef")
        self.assertAlmostEqual(c215["sale_price"], 1250.0)
        self.assertEqual(c215["currency"], "EUR")

        c216 = by_lot["216"]
        self.assertEqual(c216["country"], "Great Britain")
        self.assertEqual(c216["catalog_system"], "Pick")
        self.assertEqual(c216["catalog_code"], "344a")
        self.assertEqual(c216["market_state"], "unc")
        self.assertAlmostEqual(c216["sale_price"], 1400.0)
        self.assertEqual(c216["currency"], "CHF")

    def test_ipc_mode_csv_and_describe(self):
        desc = sixbid_to_omc.describe_plugin()
        self.assertIn("Sixbid", desc["name"])

        with tempfile.TemporaryDirectory() as tmpdir:
            csv_path = os.path.join(tmpdir, "sixbid.csv")
            out_path = os.path.join(tmpdir, "sixbid.omc.json")
            with open(csv_path, "w", encoding="utf-8") as fh:
                fh.write("Los;Description;Ergebnis;Datum\n")
                fh.write("88;Austria 1915 1 Ducat KM# 2267 Polierte Platte;350,00 €;2026-11-22\n")

            req = {"input_path": csv_path, "output_path": out_path, "omit_inline_json": True}
            out_buf = io.StringIO()
            with mock.patch.object(sys, "stdin", io.StringIO(json.dumps(req))), mock.patch.object(sys, "stdout", out_buf):
                rc = sixbid_to_omc.run_ipc()

            self.assertEqual(rc, 0)
            with open(out_path, "r", encoding="utf-8") as fh:
                written = json.load(fh)
            self.assertEqual(written["comps"][0]["catalog_code"], "2267")
            self.assertEqual(written["comps"][0]["market_state"], "proof")


if __name__ == "__main__":
    unittest.main()
