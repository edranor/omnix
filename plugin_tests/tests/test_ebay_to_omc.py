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

import ebay_to_omc  # noqa: E402


SAMPLE_EBAY_S_ITEM_HTML = """
<!DOCTYPE html>
<html>
<body>
  <ul class="srp-results">
    <li class="s-item">
      <div class="s-item__title">Shop on eBay</div>
      <span class="s-item__price">£20.00</span>
    </li>
    <li class="s-item" data-listingid="387000000509">
      <a href="https://www.ebay.co.uk/itm/387000000509?hash=itemabc">
        <div class="s-item__title"><span>New listing GB 1951 KGVI SG 509 2s6d yellow-green U/M Cat £7.50</span></div>
      </a>
      <span class="s-item__title--tag">Sold 10 Dec 2026</span>
      <span class="s-item__price">£3.25</span>
      <span class="s-item__shipping">+£1.50 postage</span>
    </li>
    <li class="s-item" data-listingid="387000000510">
      <a href="https://www.ebay.co.uk/itm/387000000510">
        <div class="s-item__title">Great Britain 1951 Festival SG 509-12 Set of 4 VFU</div>
      </a>
      <span class="s-item__title--tag">Sold 8 Dec 2026</span>
      <span class="s-item__price">£14.50</span>
      <span class="s-item__shipping">Free postage</span>
    </li>
    <li class="s-item" data-listingid="387000000511">
      <a href="https://www.ebay.co.uk/itm/387000000511">
        <div class="s-item__title">GB KGVI SG 510 5s red MNH</div>
      </a>
      <span class="s-item__title--tag">Sold 7 Dec 2026</span>
      <span class="s-item__price"><span class="STRIKETHROUGH">£25.00</span></span>
      <span class="s-item__formatBestOfferEnabled">Best offer accepted</span>
    </li>
    <li class="s-item" data-listingid="387000000512">
      <a href="https://www.ebay.co.uk/itm/387000000512">
        <div class="s-item__title">GB KGVI SG 462-475 Choose Your Stamp U/M</div>
      </a>
      <span class="s-item__price">£0.99 to £12.50</span>
    </li>
    <li class="s-item" data-listingid="387000000513">
      <a href="https://www.ebay.co.uk/itm/387000000513">
        <div class="s-item__title">GB 1951 SG 512 £1 brown Used short perf and light crease</div>
      </a>
      <span class="s-item__title--tag">Sold 5 Dec 2026</span>
      <span class="s-item__price">£4.00</span>
      <span class="s-item__shipping">+£1.20 postage</span>
    </li>
    <li class="s-item" data-listingid="387000000514">
      <a href="https://www.ebay.co.uk/itm/387000000514">
        <div class="s-item__title">GB KGVI SG 465 Job Lot Collection Mixture in Stockbook</div>
      </a>
      <span class="s-item__title--tag">Sold 4 Dec 2026</span>
      <span class="s-item__price">£22.00</span>
    </li>
    <li class="s-item" data-listingid="387000000515">
      <a href="https://www.ebay.co.uk/itm/387000000515">
        <div class="s-item__title">GB KGVI SG 467 3d violet U/M corner block of 4</div>
      </a>
      <span class="s-item__title--tag">Sold 3 Dec 2026</span>
      <span class="s-item__price">£18.00</span>
    </li>
    <li class="s-item" data-listingid="387000000516">
      <a href="https://www.ebay.co.uk/itm/387000000516">
        <div class="s-item__title">Great Britain 1951 nice old green 2s6d stamp</div>
      </a>
      <span class="s-item__title--tag">Sold 2 Dec 2026</span>
      <span class="s-item__price">£2.50</span>
    </li>
  </ul>
</body>
</html>
"""

SAMPLE_EBAY_S_CARD_HTML = """
<html><body>
  <ul class="srp-results">
    <li class="s-card">
      <a href="https://www.ebay.com/itm/296123456789?mkcid=1">
        <div class="s-card__title" role="heading">USA Scott 834 $5 Coolidge MNH Opens in a new window or tab</div>
      </a>
      <span class="s-card__caption">Sold Dec 9, 2026</span>
      <span class="s-card__price">US $42.50</span>
      <span class="s-card__shipping">+$4.25 shipping</span>
    </li>
  </ul>
</body></html>
"""

SAMPLE_PRODUCT_RESEARCH_HTML = """
<html><body>
  <table>
    <thead>
      <tr>
        <th>Listing</th>
        <th>Avg sold price</th>
        <th>Avg shipping</th>
        <th>Format</th>
        <th>Date last sold</th>
      </tr>
    </thead>
    <tbody>
      <tr>
        <td><a href="https://www.ebay.co.uk/itm/123456789012">GB 1951 SG 510 5s red LMM</a></td>
        <td>£16.00</td>
        <td>£1.50</td>
        <td>Best offer</td>
        <td>11 Dec 2026</td>
      </tr>
      <tr>
        <td><a href="https://www.ebay.co.uk/itm/123456789013">GB 1948 Silver Wedding SG 493-494 U/M (2)</a></td>
        <td>£18.50</td>
        <td>Free shipping</td>
        <td>Auction</td>
        <td>09 Dec 2026</td>
      </tr>
    </tbody>
  </table>
</body></html>
"""


class TestEbayToOmcPlugin(unittest.TestCase):
    def test_describe_outputs_expected_input_schema(self):
        buf = io.StringIO()
        with mock.patch.object(sys, "stdout", buf):
            rc = ebay_to_omc.main(["--describe"])
        self.assertEqual(rc, 0)
        data = json.loads(buf.getvalue())
        keys = [field["key"] for field in data["inputs"]]
        self.assertEqual(
            keys,
            [
                "input_path",
                "output_path",
                "default_country",
                "default_catalog_system",
                "skip_best_offer",
                "include_shipping",
            ],
        )
        out_field = next(f for f in data["inputs"] if f["key"] == "output_path")
        self.assertEqual(out_field["type"], "output_file")
        self.assertEqual(out_field["suggestExtension"], ".omc.json")

    def test_parse_s_item_html_filters_noise_best_offer_and_extracts_comps(self):
        with tempfile.TemporaryDirectory() as tmpdir:
            html_path = os.path.join(tmpdir, "ebay-sold.html")
            with open(html_path, "w", encoding="utf-8") as fh:
                fh.write(SAMPLE_EBAY_S_ITEM_HTML)

            doc, summary, warnings = ebay_to_omc.build_omc_document(
                input_path=html_path,
                default_country="Great Britain",
                default_catalog_system="SG",
                skip_best_offer=True,
                include_shipping=False,
            )

        self.assertEqual(doc["format"], "omnix_market_comps_v1")
        self.assertEqual(doc["source_type"], "marketplace")
        self.assertEqual(doc["source_name"], "eBay Sold")
        self.assertEqual(doc["currency"], "GBP")
        self.assertEqual(doc["event_date"], "2026-12-10")

        # Expected emitted: SG 509 (single), SG 509-512 (set), SG 512 (single, has_faults)
        self.assertEqual(summary["emitted_comps"], 3)
        self.assertEqual(summary["single_item_lots"], 2)
        self.assertEqual(summary["set_lots"], 1)
        self.assertEqual(summary["skipped_best_offer"], 1)
        self.assertEqual(summary["skipped_price_range"], 1)
        self.assertEqual(summary["skipped_no_catalog_code"], 1)
        self.assertEqual(summary["skipped_non_comparable"], 2)  # collection + corner block of 4
        self.assertTrue(any("Best Offer" in w for w in warnings))

        by_lot = {c["lot_number"]: c for c in doc["comps"]}

        c509 = by_lot["387000000509"]
        self.assertEqual(c509["country"], "Great Britain")
        self.assertEqual(c509["catalog_system"], "SG")
        self.assertEqual(c509["catalog_code"], "509")
        self.assertEqual(c509["market_state"], "mint_unhinged")
        self.assertEqual(c509["grade_label"], "U/M")
        self.assertAlmostEqual(c509["sale_price"], 3.25)
        self.assertAlmostEqual(c509["shipping_cost"], 0.0)
        self.assertAlmostEqual(c509["catalog_value"], 7.50)
        self.assertEqual(c509["sale_date"], "2026-12-10")
        self.assertEqual(c509["source_url"], "https://www.ebay.co.uk/itm/387000000509")
        self.assertFalse(c509["has_faults"])

        c_set = by_lot["387000000510"]
        self.assertEqual(c_set["lot_scope"], "set")
        self.assertEqual(c_set["catalog_code"], "509-512")
        self.assertEqual(c_set["range_start"], "509")
        self.assertEqual(c_set["range_end"], "512")
        self.assertEqual(c_set["item_count"], 4)
        self.assertEqual(c_set["market_state"], "used")
        self.assertEqual(c_set["grade_label"], "VFU")
        self.assertAlmostEqual(c_set["shipping_cost"], 0.0)

        c512 = by_lot["387000000513"]
        self.assertTrue(c512["has_faults"])
        self.assertIn("short_perf", c512["fault_tags"])
        self.assertIn("crease", c512["fault_tags"])

    def test_include_shipping_and_include_best_offer_flags(self):
        with tempfile.TemporaryDirectory() as tmpdir:
            html_path = os.path.join(tmpdir, "ebay-sold.html")
            with open(html_path, "w", encoding="utf-8") as fh:
                fh.write(SAMPLE_EBAY_S_ITEM_HTML)

            doc, summary, _ = ebay_to_omc.build_omc_document(
                input_path=html_path,
                default_country="Great Britain",
                skip_best_offer=False,
                include_shipping=True,
            )

        self.assertEqual(summary["emitted_comps"], 4)
        by_lot = {c["lot_number"]: c for c in doc["comps"]}
        self.assertIn("387000000511", by_lot)
        # include_shipping=True records shipping_cost separately (Omnix computes totalPrice = salePrice + shippingCost)
        self.assertAlmostEqual(by_lot["387000000509"]["sale_price"], 3.25)
        self.assertAlmostEqual(by_lot["387000000509"]["shipping_cost"], 1.50)

    def test_parse_s_card_html_us_scott(self):
        with tempfile.TemporaryDirectory() as tmpdir:
            html_path = os.path.join(tmpdir, "ebay-us.html")
            with open(html_path, "w", encoding="utf-8") as fh:
                fh.write(SAMPLE_EBAY_S_CARD_HTML)

            doc, summary, _ = ebay_to_omc.build_omc_document(input_path=html_path, include_shipping=True)

        self.assertEqual(summary["emitted_comps"], 1)
        comp = doc["comps"][0]
        self.assertEqual(comp["lot_number"], "296123456789")
        self.assertEqual(comp["country"], "United States")
        self.assertEqual(comp["catalog_system"], "Sc")
        self.assertEqual(comp["catalog_code"], "834")
        self.assertEqual(comp["currency"], "USD")
        self.assertEqual(comp["market_state"], "mint_unhinged")
        self.assertEqual(comp["sale_date"], "2026-12-09")
        self.assertAlmostEqual(comp["sale_price"], 42.50)
        self.assertAlmostEqual(comp["shipping_cost"], 4.25)

    def test_parse_seller_hub_product_research_preserves_best_offer_prices(self):
        with tempfile.TemporaryDirectory() as tmpdir:
            html_path = os.path.join(tmpdir, "terapeak.html")
            with open(html_path, "w", encoding="utf-8") as fh:
                fh.write(SAMPLE_PRODUCT_RESEARCH_HTML)

            doc, summary, _ = ebay_to_omc.build_omc_document(
                input_path=html_path,
                skip_best_offer=True,
            )

        self.assertEqual(doc["source_name"], "eBay Product Research")
        self.assertEqual(summary["emitted_comps"], 2)
        self.assertEqual(summary["skipped_best_offer"], 0)
        by_lot = {c["lot_number"]: c for c in doc["comps"]}
        self.assertEqual(by_lot["123456789012"]["market_state"], "mint_hinged")
        self.assertAlmostEqual(by_lot["123456789012"]["sale_price"], 16.00)
        self.assertEqual(by_lot["123456789013"]["lot_scope"], "set")
        self.assertEqual(by_lot["123456789013"]["range_start"], "493")
        self.assertEqual(by_lot["123456789013"]["range_end"], "494")
        self.assertEqual(by_lot["123456789013"]["item_count"], 2)

    def test_parse_csv_and_tsv_including_coins_and_directory_dedup(self):
        csv_content = (
            "Title,Sold Price,Shipping,Date Sold,URL\n"
            '"GB 1937 Crown KM# 857 EF Silver Coin",£38.00,£2.50,2026-11-20,https://www.ebay.co.uk/itm/999111222333\n'
            '"GB 1951 SG 509 2s6d FU",£1.10,Free postage,2026-11-21,https://www.ebay.co.uk/itm/999111222444\n'
        )
        tsv_content = (
            "Listing\tAvg sold price\tAvg shipping\tDate last sold\tURL\n"
            "GB 1951 SG 509 2s6d FU\t£1.10\t0\t21 Nov 2026\thttps://www.ebay.co.uk/itm/999111222444\n"
            "Australia 1938 SG 178 £1 Robes VFU\tAU $45.00\tAU $3.00\t22 Nov 2026\thttps://www.ebay.com.au/itm/999111222555\n"
        )
        with tempfile.TemporaryDirectory() as tmpdir:
            with open(os.path.join(tmpdir, "page1.csv"), "w", encoding="utf-8") as fh:
                fh.write(csv_content)
            with open(os.path.join(tmpdir, "page2.tsv"), "w", encoding="utf-8") as fh:
                fh.write(tsv_content)

            doc, summary, _ = ebay_to_omc.build_omc_document(input_path=tmpdir)

        self.assertEqual(summary["files_processed"], 2)
        self.assertEqual(summary["skipped_duplicates"], 1)
        self.assertEqual(summary["emitted_comps"], 3)
        by_lot = {c["lot_number"]: c for c in doc["comps"]}

        coin = by_lot["999111222333"]
        self.assertEqual(coin["catalog_system"], "KM")
        self.assertEqual(coin["catalog_code"], "857")
        self.assertEqual(coin["market_state"], "ef")
        self.assertAlmostEqual(coin["sale_price"], 38.00)

        aus = by_lot["999111222555"]
        self.assertEqual(aus["country"], "Australia")
        self.assertEqual(aus["currency"], "AUD")
        self.assertEqual(aus["catalog_code"], "178")

    def test_ipc_mode_writes_output_respects_omit_inline_json_and_guards_non_dict(self):
        with tempfile.TemporaryDirectory() as tmpdir:
            html_path = os.path.join(tmpdir, "sold.html")
            out_path = os.path.join(tmpdir, "sold.omc.json")
            with open(html_path, "w", encoding="utf-8") as fh:
                fh.write(SAMPLE_EBAY_S_ITEM_HTML)

            req = json.dumps(
                {
                    "input_path": html_path,
                    "output_path": out_path,
                    "default_country": "Great Britain",
                    "default_catalog_system": "SG",
                    "skip_best_offer": True,
                    "include_shipping": False,
                    "omit_inline_json": True,
                }
            )
            out_buf = io.StringIO()
            with (
                mock.patch.object(sys, "stdin", io.StringIO(req)),
                mock.patch.object(sys, "stdout", out_buf),
            ):
                rc = ebay_to_omc.main(["--ipc"])

            self.assertEqual(rc, 0)
            resp = json.loads(out_buf.getvalue())
            self.assertEqual(resp["status"], "ok")
            self.assertEqual(resp["output_path"], os.path.abspath(out_path))
            self.assertNotIn("omc_json", resp)
            self.assertTrue(os.path.isfile(out_path))
            with open(out_path, "r", encoding="utf-8") as fh:
                written = json.load(fh)
            self.assertEqual(written["format"], "omnix_market_comps_v1")
            self.assertEqual(len(written["comps"]), 3)

        # Non-dict stdin (e.g. accidental table-menu invocation) returns structured error
        err_buf = io.StringIO()
        with (
            mock.patch.object(sys, "stdin", io.StringIO('[{"id":"item-1"}]')),
            mock.patch.object(sys, "stdout", err_buf),
        ):
            rc = ebay_to_omc.main(["--ipc"])
        self.assertEqual(rc, 1)
        err_resp = json.loads(err_buf.getvalue())
        self.assertEqual(err_resp["status"], "error")
        self.assertFalse(err_resp["success"])
        self.assertIn("input_path", err_resp["error"])

    def test_real_ebay_s_card_void_img_tags_repeated_prefix_ranges_and_title_noise(self):
        real_style_html = """
        <html><body><ul>
          <li class="s-card s-card--horizontal" data-listingid="2500219655424533">
            <img class="s-card__image" src="ghost.png" alt="Shop on eBay">
            <div role="heading" class="s-card__title"><span>Shop on eBay</span></div>
            <span class="su-styled-text s-card__price">$20.00</span>
          </li>
          <li class="s-card s-card--horizontal" data-listingid="227346244695">
            <a href="https://www.ebay.co.uk/itm/227346244695"><img class="s-card__image" src="a.webp"></a>
            <div class="s-card__caption"><span>Sold  3 Dec 2026</span></div>
            <div role="heading" class="s-card__title">
              <span>GB KGVI 1951 Festival Set of 4 SG509 - SG512 MNH (F2)</span>
              <span class="clipped">Opens in a new window or tab</span><span>derosnopS</span>
            </div>
            <span class="su-styled-text positive bold s-card__price">£29.99</span>
            <span>+£3.00 delivery</span>
          </li>
          <li class="s-card s-card--horizontal" data-listingid="137976142221">
            <a href="https://www.ebay.co.uk/itm/137976142221"><img src="b.webp"></a>
            <div class="s-card__caption"><span>Sold  7 Dec 2026</span></div>
            <div role="heading" class="s-card__title">
              <span>GB KING GEORGE VI SG 512 £1 BROWN U/MINT Opens in a new window or tab derosnopS</span>
            </div>
            <span class="su-styled-text positive bold s-card__price">£7.50</span>
          </li>
          <li class="s-card s-card--horizontal" data-listingid="366787079923">
            <a href="https://www.ebay.co.uk/itm/366787079923"><img src="c.webp"></a>
            <div class="s-card__caption"><span>Sold  1 Dec 2026</span></div>
            <div role="heading" class="s-card__title">
              <span>Scott 296-299 GB SG 509/512 Set of 4 - Mounted to Margins Only</span>
            </div>
            <span class="su-styled-text positive bold s-card__price">£11.00</span>
          </li>
          <li class="s-card s-card--horizontal" data-listingid="960036087872">
            <a href="https://www.ebay.co.uk/itm/960036087872"><img src="d.webp"></a>
            <div class="s-card__caption"><span>Sold  26 Nov 2026</span></div>
            <div role="heading" class="s-card__title">
              <span>Great Britain | 1951 | SG 510 | 5s red | Good Used block</span>
            </div>
            <span class="su-styled-text positive bold s-card__price">£5.34</span>
          </li>
          <li class="s-card s-card--horizontal" data-listingid="147552131297">
            <a href="https://www.ebay.co.uk/itm/147552131297"><img src="e.webp"></a>
            <div class="s-card__caption"><span>Sold  7 Dec 2026</span></div>
            <div role="heading" class="s-card__title"><span>GB 1951 SG509/512 Fine Used</span></div>
            <span class="su-styled-text positive strikethrough s-card__price">£7.50</span>
            <span>Best Offer accepted</span>
          </li>
        </ul></body></html>
        """
        with tempfile.TemporaryDirectory() as tmpdir:
            html_path = os.path.join(tmpdir, "real-ebay.html")
            with open(html_path, "w", encoding="utf-8") as fh:
                fh.write(real_style_html)
            doc, summary, _ = ebay_to_omc.build_omc_document(
                input_path=html_path,
                default_country="Great Britain",
                default_catalog_system="SG",
            )

        self.assertEqual(summary["emitted_comps"], 3)
        self.assertEqual(summary["skipped_best_offer"], 1)
        self.assertEqual(summary["skipped_non_comparable"], 1)  # Good Used block
        by_lot = {c["lot_number"]: c for c in doc["comps"]}

        c_set = by_lot["227346244695"]
        self.assertEqual(c_set["lot_scope"], "set")
        self.assertEqual(c_set["catalog_code"], "509-512")
        self.assertEqual(c_set["item_count"], 4)
        self.assertNotIn("Opens in a new window", c_set["description"])
        self.assertNotIn("derosnopS", c_set["description"])

        c_umint = by_lot["137976142221"]
        self.assertEqual(c_umint["market_state"], "mint_unhinged")
        self.assertEqual(c_umint["catalog_code"], "512")

        c_mounted = by_lot["366787079923"]
        self.assertEqual(c_mounted["catalog_system"], "SG")
        self.assertEqual(c_mounted["catalog_code"], "509-512")
        self.assertEqual(c_mounted["market_state"], "mint_hinged")

    def test_comma_followed_by_issue_year_or_cross_catalog_does_not_reject_single(self):
        # Single followed by comma + issue year must NOT be rejected as multi-item comma list
        pub, code, _, _, is_range, is_multi = ebay_to_omc.extract_catalog_reference(
            "GB SG 509, 1951 Festival 2s6d yellow-green MNH",
            default_catalog_system="SG",
        )
        self.assertFalse(is_multi)
        self.assertFalse(is_range)
        self.assertEqual(pub, "SG")
        self.assertEqual(code, "509")

        # Cross-catalog citation of the same stamp (SG + Scott) must NOT be rejected
        pub2, code2, _, _, _, is_multi2 = ebay_to_omc.extract_catalog_reference(
            "Great Britain SG 509, Scott 286 Used",
            default_catalog_system="SG",
        )
        self.assertFalse(is_multi2)
        self.assertEqual(pub2, "SG")
        self.assertEqual(code2, "509")

        # True multi-item comma/ampersand listings MUST still be rejected
        for multi_title in (
            "GB SG 465, 468 U/M",
            "GB SG 465 & SG 468 Used",
            "GB SG 1950, 1951 MNH",
        ):
            _, _, _, _, _, is_m = ebay_to_omc.extract_catalog_reference(multi_title, default_catalog_system="SG")
            self.assertTrue(is_m, f"Expected multi-item rejection for: {multi_title}")

    def test_strikethrough_span_before_price_does_not_leak_to_actual_price(self):
        html_with_prior_strike = """
        <html><body><ul>
          <li class="s-card" data-listingid="555000000509">
            <a href="https://www.ebay.co.uk/itm/555000000509"><img src="a.jpg"></a>
            <div class="s-card__caption"><span>Sold 10 Dec 2026</span></div>
            <div role="heading" class="s-card__title"><span>GB 1951 SG 509 2s6d U/M</span></div>
            <span class="su-styled-text strikethrough">Was £12.00</span>
            <span class="su-styled-text positive bold s-card__price">£6.50</span>
          </li>
          <li class="s-card" data-listingid="555000000510">
            <a href="https://www.ebay.co.uk/itm/555000000510"><img src="b.jpg"></a>
            <div class="s-card__caption"><span>Sold 10 Dec 2026</span></div>
            <div role="heading" class="s-card__title"><span>GB 1951 SG 510 5s red U/M</span></div>
            <span class="su-styled-text positive strikethrough s-card__price">£25.00</span>
          </li>
        </ul></body></html>
        """
        with tempfile.TemporaryDirectory() as tmpdir:
            html_path = os.path.join(tmpdir, "strike-leak.html")
            with open(html_path, "w", encoding="utf-8") as fh:
                fh.write(html_with_prior_strike)
            doc, summary, _ = ebay_to_omc.build_omc_document(
                input_path=html_path,
                default_country="Great Britain",
                default_catalog_system="SG",
                skip_best_offer=True,
            )

        self.assertEqual(summary["emitted_comps"], 1)
        self.assertEqual(summary["skipped_best_offer"], 1)
        self.assertEqual(doc["comps"][0]["lot_number"], "555000000509")
        self.assertAlmostEqual(doc["comps"][0]["sale_price"], 6.50)

    def test_clipped_accessibility_spans_are_skipped_regardless_of_locale(self):
        localized_html = """
        <html><body><ul>
          <li class="s-card" data-listingid="777000000493">
            <a href="https://www.ebay.de/itm/777000000493"><img src="de.jpg"></a>
            <div class="s-card__caption"><span>Sold 10 Dez 2026</span></div>
            <div role="heading" class="s-card__title">
              <span>Germany Michel 493 Postfrisch MNH</span>
              <span class="clipped">Wird in neuem Fenster oder Tab geöffnet</span>
            </div>
            <span class="su-styled-text positive bold s-card__price">€14.50</span>
          </li>
        </ul></body></html>
        """
        with tempfile.TemporaryDirectory() as tmpdir:
            html_path = os.path.join(tmpdir, "ebay-de.html")
            with open(html_path, "w", encoding="utf-8") as fh:
                fh.write(localized_html)
            doc, summary, _ = ebay_to_omc.build_omc_document(
                input_path=html_path,
                default_catalog_system="Mi",
            )

        self.assertEqual(summary["emitted_comps"], 1)
        comp = doc["comps"][0]
        self.assertEqual(comp["description"], "Germany Michel 493 Postfrisch MNH")
        self.assertNotIn("Wird in neuem Fenster", comp["description"])
        self.assertEqual(comp["catalog_system"], "Mi")
        self.assertEqual(comp["catalog_code"], "493")
        self.assertEqual(comp["currency"], "EUR")

    def test_clean_listing_title_strips_leading_and_trailing_noise_independently(self):
        self.assertEqual(
            ebay_to_omc.clean_listing_title("New Listing: GB SG 509 2s6d MNH Opens in a new window or tab"),
            "GB SG 509 2s6d MNH",
        )
        self.assertEqual(
            ebay_to_omc.clean_listing_title("NEW LISTING - GB SG 510 5s Red derosnops extra"),
            "GB SG 510 5s Red",
        )
        self.assertEqual(
            ebay_to_omc.clean_listing_title("  GB   SG 511   10s   Used  "),
            "GB SG 511 10s Used",
        )


if __name__ == "__main__":
    unittest.main()
