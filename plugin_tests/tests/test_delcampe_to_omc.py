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

import delcampe_to_omc  # noqa: E402


DELCAMPE_HTML = """<!DOCTYPE html>
<html>
<head><title>Delcampe - Closed Sales - France Stamps</title></head>
<body>
  <div class="item-gallery" data-item-id="198422101">
    <a class="item-title" href="https://www.delcampe.net/en_GB/collectables/stamps/france-yt-321-198422101.html">
      France Yvert 321 neuf sans charnière **
    </a>
    <span class="item-price">18,50 €</span>
    <span class="end-date">12 nov. 2026</span>
  </div>
  <div class="item-gallery" data-item-id="198422102">
    <a class="item-title" href="https://www.delcampe.net/en_GB/collectables/stamps/gb-sg-509-198422102.html">
      Great Britain SG 509 oblitéré VFU
    </a>
    <span class="item-price">£4.25</span>
    <span class="end-date">10 Nov 2026</span>
  </div>
  <div class="item-gallery" data-item-id="198422103">
    <a class="item-title" href="https://www.delcampe.net/en_GB/collectables/stamps/france-yt-400-198422103.html">
      France Yvert 400 neuf **
    </a>
    <span class="item-price">12,00 €</span>
    <span class="item-status">Non vendu</span>
  </div>
</body>
</html>
"""


class TestDelcampeToOmcPlugin(unittest.TestCase):
    def test_parses_delcampe_closed_sales_multilingual_and_european_prices(self):
        with tempfile.TemporaryDirectory() as tmpdir:
            html_path = os.path.join(tmpdir, "delcampe.html")
            with open(html_path, "w", encoding="utf-8") as fh:
                fh.write(DELCAMPE_HTML)

            doc, summary, _ = delcampe_to_omc.build_omc_document(
                input_path=html_path,
                default_catalog_system="YT",
            )

        self.assertEqual(doc["source_name"], "Delcampe Closed Sales")
        self.assertEqual(doc["source_type"], "marketplace")
        self.assertEqual(summary["emitted_comps"], 2)
        self.assertEqual(summary["skipped_unsold"], 1)

        by_lot = {c["lot_number"]: c for c in doc["comps"]}
        fr = by_lot["198422101"]
        self.assertEqual(fr["country"], "France")
        self.assertEqual(fr["catalog_system"], "YT")
        self.assertEqual(fr["catalog_code"], "321")
        self.assertEqual(fr["market_state"], "mint_unhinged")
        self.assertAlmostEqual(fr["sale_price"], 18.50)
        self.assertEqual(fr["currency"], "EUR")
        self.assertEqual(fr["sale_date"], "2026-11-12")

        gb = by_lot["198422102"]
        self.assertEqual(gb["country"], "Great Britain")
        self.assertEqual(gb["catalog_system"], "SG")
        self.assertEqual(gb["catalog_code"], "509")
        self.assertEqual(gb["market_state"], "used")
        self.assertAlmostEqual(gb["sale_price"], 4.25)
        self.assertEqual(gb["currency"], "GBP")

    def test_ipc_mode_csv_and_describe(self):
        desc = delcampe_to_omc.describe_plugin()
        self.assertIn("Delcampe", desc["name"])

        with tempfile.TemporaryDirectory() as tmpdir:
            csv_path = os.path.join(tmpdir, "delcampe.csv")
            out_path = os.path.join(tmpdir, "delcampe.omc.json")
            with open(csv_path, "w", encoding="utf-8") as fh:
                fh.write("id;titre;prix;date;statut\n")
                fh.write("9001;Germany Michel 493 postfrisch;24,50 €;2026-11-18;Vendu\n")
                fh.write("9002;Germany Michel 494 postfrisch;10,00 €;2026-11-18;Invendu\n")

            req = {"input_path": csv_path, "output_path": out_path, "omit_inline_json": True}
            out_buf = io.StringIO()
            with mock.patch.object(sys, "stdin", io.StringIO(json.dumps(req))), mock.patch.object(sys, "stdout", out_buf):
                rc = delcampe_to_omc.run_ipc()

            self.assertEqual(rc, 0)
            resp = json.loads(out_buf.getvalue())
            self.assertEqual(resp["status"], "ok")
            with open(out_path, "r", encoding="utf-8") as fh:
                written = json.load(fh)
            self.assertEqual(len(written["comps"]), 1)
            self.assertEqual(written["comps"][0]["catalog_system"], "Mi")
            self.assertEqual(written["comps"][0]["catalog_code"], "493")
            self.assertEqual(written["comps"][0]["market_state"], "mint_unhinged")

    def test_parses_real_delcampe_item_bloc_markup_inverted_french_yt_and_glued_mnh(self):
        real_markup = """<!DOCTYPE html>
        <html><body>
          <div id="item-713290277" data-watch-item>
            <div class="item-bloc">
              <a class="img-link" href="https://www.delcampe.net/static/img_large/713290277_001.jpg" data-item-id="713290277">
                <img class="image-thumb" src="thumb.jpg">
              </a>
              <div class="item-info">
                <a href="/en_GB/collectables/stamps/gb-713290277.html" class="item-link" data-link-item-on-result>
                  <h2 class="item-title font-md">timbres neufs** de grande bretagne, n°239-40 yt, libération</h2>
                </a>
                <strong class="item-price font-xl nowrap">&plusmn; £0.25</strong>
              </div>
            </div>
          </div>
          <div id="item-2438286929" data-watch-item>
            <div class="item-bloc">
              <div class="item-info">
                <a href="/en_GB/collectables/stamps/gb-2438286929.html" class="item-link" data-link-item-on-result>
                  <h2 class="item-title font-md">GREAT BRITAIN.....1938:Michel189-92mnh**</h2>
                </a>
                <strong class="item-price font-xl nowrap">&plusmn; £1.46</strong>
              </div>
            </div>
          </div>
        </body></html>
        """
        with tempfile.TemporaryDirectory() as tmpdir:
            html_path = os.path.join(tmpdir, "real-delcampe.html")
            with open(html_path, "w", encoding="utf-8") as fh:
                fh.write(real_markup)

            doc, summary, _ = delcampe_to_omc.build_omc_document(input_path=html_path)

        self.assertEqual(summary["lots_parsed"], 2)
        self.assertEqual(summary["emitted_comps"], 2)
        by_lot = {c["lot_number"]: c for c in doc["comps"]}

        c1 = by_lot["713290277"]
        self.assertEqual(c1["country"], "Great Britain")
        self.assertEqual(c1["catalog_system"], "YT")
        self.assertEqual(c1["catalog_code"], "239-240")
        self.assertEqual(c1["market_state"], "mint_unhinged")
        self.assertAlmostEqual(c1["sale_price"], 0.25)
        self.assertEqual(c1["currency"], "GBP")
        self.assertEqual(c1["source_url"], "https://www.delcampe.net/en_GB/collectables/stamps/gb-713290277.html")

        c2 = by_lot["2438286929"]
        self.assertEqual(c2["catalog_system"], "Mi")
        self.assertEqual(c2["catalog_code"], "189-192")
        self.assertEqual(c2["market_state"], "mint_unhinged")


if __name__ == "__main__":
    unittest.main()
