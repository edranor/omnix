from __future__ import annotations

import io
import json
import os
import sys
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

import ebay_sold_search  # noqa: E402


def _make_stamp(
    item_id: str,
    code: str,
    country_name: str = "Great Britain",
    country_code: str = "GB",
    year: int = 1951,
    pub_code: str = "SG",
    pub_name: str = "Stanley Gibbons",
    all_catalogs: list | None = None,
) -> dict:
    return {
        "id": item_id,
        "title": f"Stamp {code}",
        "categoryCode": "stamps",
        "categoryName": "Stamps",
        "countryName": country_name,
        "countryCode": country_code,
        "issueYear": year,
        "catalogCode": code,
        "defaultCatalogName": pub_code,
        "defaultCatalogFullName": pub_name,
        "allCatalogs": all_catalogs
        if all_catalogs is not None
        else [{"code": "uuid-pub-sg", "name": pub_name, "value": code}],
    }


class TestEbaySoldSearchPlugin(unittest.TestCase):
    def test_single_item_builds_targeted_ebay_sold_url(self):
        item = _make_stamp("ref-509", "GB 509")
        out_buf = io.StringIO()
        opened: list[str] = []

        with (
            mock.patch.object(sys, "stdin", io.StringIO(json.dumps(item))),
            mock.patch.object(sys, "stdout", out_buf),
            mock.patch.object(ebay_sold_search.webbrowser, "open_new_tab", side_effect=opened.append),
        ):
            rc = ebay_sold_search.main([])

        self.assertEqual(rc, 0)
        resp = json.loads(out_buf.getvalue())
        self.assertTrue(resp["success"])
        self.assertEqual(resp["action"], "NONE")
        self.assertEqual(len(opened), 1)
        url = opened[0]
        self.assertTrue(url.startswith("https://www.ebay.co.uk/sch/i.html?"))
        self.assertIn("LH_Sold=1", url)
        self.assertIn("LH_Complete=1", url)
        self.assertIn("_ipg=240", url)
        self.assertIn("_sacat=260", url)
        self.assertIn("SG+509", url)

    def test_multi_item_or_group_strips_country_prefix_and_preserves_series_prefix(self):
        items = [
            _make_stamp("ref-509", "GB 509"),
            _make_stamp("ref-510", "GB 510"),
            _make_stamp("ref-511", "GB 511"),
            _make_stamp("ref-512", "GB 512"),
            _make_stamp("ref-ms", "GB MS3272"),
        ]
        plan = ebay_sold_search.build_search_plan(items)

        self.assertEqual(len(plan.batches), 1)
        batch = plan.batches[0]
        self.assertEqual(batch.codes, ["509", "510", "511", "512", "MS3272"])
        self.assertIn("(509,510,511,512,MS3272)", batch.sold_query)
        self.assertIn('(GB,"Great Britain")', batch.sold_query)
        self.assertIn("-(lot,bundle,collection,mixture,album,reprint,forgery)", batch.sold_query)
        self.assertEqual(batch.sacat, "260")

    def test_separates_countries_and_categories_into_distinct_batches(self):
        gb_stamp = _make_stamp("ref-gb-509", "GB 509")
        us_coin = {
            "id": "ref-us-coin",
            "title": "Morgan Dollar",
            "categoryCode": "coins",
            "countryName": "United States",
            "countryCode": "US",
            "issueYear": 1921,
            "catalogCode": "KM 110",
            "defaultCatalogName": "KM",
            "defaultCatalogFullName": "Krause",
            "allCatalogs": [{"code": "uuid-km", "name": "Krause", "value": "KM 110"}],
        }

        plan = ebay_sold_search.build_search_plan([gb_stamp, us_coin], use_exclusions=False)
        self.assertEqual(len(plan.batches), 2)
        by_cat = {b.category_key: b for b in plan.batches}
        self.assertEqual(by_cat["stamps"].sacat, "260")
        self.assertEqual(by_cat["coins"].sacat, "11116")
        self.assertIn('(US,USA,"United States") KM 110', by_cat["coins"].sold_query)

    def test_preferred_publisher_selects_matching_catalog_from_all_catalogs(self):
        item_with_sg = _make_stamp(
            "ref-1",
            "Mi 500",
            pub_code="Mi",
            pub_name="Michel",
            all_catalogs=[
                {"code": "uuid-mi", "name": "Michel", "value": "Mi 500"},
                {"code": "uuid-sg", "name": "Stanley Gibbons", "value": "GB 100"},
            ],
        )
        item_without_sg = _make_stamp(
            "ref-2",
            "Sc 200",
            pub_code="Sc",
            pub_name="Scott",
            all_catalogs=[{"code": "uuid-sc", "name": "Scott", "value": "Sc 200"}],
        )

        plan = ebay_sold_search.build_search_plan([item_with_sg, item_without_sg], preferred_publisher="SG")
        self.assertEqual(len(plan.batches), 1)
        self.assertEqual(plan.batches[0].publisher_code, "SG")
        self.assertEqual(plan.batches[0].codes, ["100"])

    def test_large_selection_exceeding_max_tabs_opens_single_checklist_html(self):
        items = [_make_stamp(f"ref-{n}", f"GB {n}", year=1937 + (n % 14)) for n in range(462, 512)]  # 50 KGVI stamps
        out_buf = io.StringIO()
        opened: list[str] = []

        with (
            mock.patch.object(sys, "stdin", io.StringIO(json.dumps(items))),
            mock.patch.object(sys, "stdout", out_buf),
            mock.patch.object(ebay_sold_search.webbrowser, "open_new_tab", side_effect=opened.append),
        ):
            rc = ebay_sold_search.main(["--batch-size", "15", "--max-tabs", "3"])

        self.assertEqual(rc, 0)
        resp = json.loads(out_buf.getvalue())
        self.assertTrue(resp["success"])
        self.assertEqual(len(opened), 1, "Must open only 1 checklist tab instead of flooding browser")
        self.assertTrue(opened[0].startswith("file://"))
        checklist_path = resp["checklistPath"]
        self.assertTrue(os.path.isfile(checklist_path))
        try:
            with open(checklist_path, "r", encoding="utf-8") as fh:
                html_doc = fh.read()
            self.assertIn("Batch 1/4", html_doc)
            self.assertIn("Batch 4/4", html_doc)
            self.assertIn("Broad Sweep", html_doc)
            self.assertIn("KGVI", html_doc)
            self.assertIn("Open Seller Hub 3-Year Research", html_doc)
        finally:
            os.remove(checklist_path)

    def test_research_mode_and_us_site_and_max_items_and_inventory_wrapper(self):
        items = [
            {"id": f"inv-{n}", "referenceItem": _make_stamp(f"ref-{n}", f"GB {n}")}
            for n in range(509, 515)
        ]
        out_buf = io.StringIO()
        with (
            mock.patch.object(sys, "stdin", io.StringIO(json.dumps(items))),
            mock.patch.object(sys, "stdout", out_buf),
        ):
            rc = ebay_sold_search.main(
                ["--site", "ebay.com", "--mode", "research", "--max-items", "3", "--dry-run"]
            )

        self.assertEqual(rc, 0)
        resp = json.loads(out_buf.getvalue())
        self.assertTrue(resp["success"])
        self.assertEqual(resp["batchCount"], 1)
        self.assertTrue(resp["urls"][0].startswith("https://www.ebay.com/sh/research?marketplace=EBAY-US"))
        self.assertIn("dayRange=1095", resp["urls"][0])
        self.assertIn("tabName=SOLD", resp["urls"][0])
        self.assertEqual(resp["queries"][0], "GB SG (509,510,511)")

    def test_empty_stdin_returns_error(self):
        out_buf = io.StringIO()
        with (
            mock.patch.object(sys, "stdin", io.StringIO("")),
            mock.patch.object(sys, "stdout", out_buf),
        ):
            rc = ebay_sold_search.main([])
        self.assertEqual(rc, 1)
        resp = json.loads(out_buf.getvalue())
        self.assertFalse(resp["success"])

    def test_checklist_file_uri_percent_encodes_spaces_and_uses_valid_file_uri(self):
        import tempfile

        with tempfile.TemporaryDirectory(prefix="omnix temp dir ") as tmpdir:
            checklist_file = os.path.join(tmpdir, "my checklist.html")
            with open(checklist_file, "w", encoding="utf-8") as fh:
                fh.write("<html></html>")

            uri = ebay_sold_search.path_to_file_uri(checklist_file)
            self.assertTrue(uri.startswith("file:///"), f"Expected RFC 8089 file:/// URI, got: {uri}")
            self.assertIn("%20", uri)
            self.assertNotIn(" ", uri)

            item = _make_stamp("ref-509", "GB 509")
            out_buf = io.StringIO()
            opened: list[str] = []
            with (
                mock.patch.object(sys, "stdin", io.StringIO(json.dumps(item))),
                mock.patch.object(sys, "stdout", out_buf),
                mock.patch.object(ebay_sold_search, "write_checklist_file", return_value=checklist_file),
                mock.patch.object(ebay_sold_search.webbrowser, "open_new_tab", side_effect=opened.append),
            ):
                rc = ebay_sold_search.main(["--checklist"])

            self.assertEqual(rc, 0)
            self.assertEqual(opened, [uri])

    def test_shared_catalog_common_keeps_converter_and_search_tables_in_sync(self):
        import ebay_catalog_common
        import ebay_to_omc

        self.assertIs(ebay_to_omc.PUBLISHER_PREFIX_MAP, ebay_catalog_common.PUBLISHER_ALIASES)
        self.assertIs(ebay_sold_search.PUBLISHER_CODE_ALIASES, ebay_catalog_common.PUBLISHER_ALIASES)
        self.assertEqual(ebay_to_omc.canonicalize_publisher("Yvert & Tellier"), "YT")
        self.assertEqual(ebay_sold_search.normalize_publisher_code("S.G."), "SG")
        self.assertEqual(ebay_sold_search.normalize_publisher_code("KM#"), "KM")
        self.assertEqual(ebay_sold_search.format_research_country_token("United Kingdom", "united kingdom"), "GB")
        self.assertEqual(ebay_sold_search.format_research_country_token("United States", "usa"), "USA")

    def test_write_checklist_file_avoids_same_second_collisions_and_prunes_old_files(self):
        import tempfile

        plan = ebay_sold_search.build_search_plan([_make_stamp("ref-509", "GB 509")])
        with tempfile.TemporaryDirectory() as tmpdir:
            created: list[str] = []
            for idx in range(5):
                path = ebay_sold_search.write_checklist_file(
                    plan,
                    site="ebay.co.uk",
                    output_dir=tmpdir,
                    max_retained=3,
                )
                # Ensure deterministic mtime ordering for pruning assertions
                os.utime(path, (1_700_000_000 + idx, 1_700_000_000 + idx))
                created.append(path)

            # All 5 calls in the same second must produce distinct filenames
            self.assertEqual(len(set(created)), 5)

            # Only the 3 most recent checklist files should remain on disk
            remaining = [
                f for f in os.listdir(tmpdir)
                if f.startswith(ebay_sold_search.CHECKLIST_FILE_PREFIX)
                and f.endswith(ebay_sold_search.CHECKLIST_FILE_SUFFIX)
            ]
            self.assertEqual(len(remaining), 3)
            self.assertTrue(os.path.isfile(created[-1]))
            self.assertFalse(os.path.exists(created[0]))


if __name__ == "__main__":
    unittest.main()
