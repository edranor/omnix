#!/usr/bin/env python3
"""
Unit tests for tools/enrich_catalog.py.
Verifies parsing, offline concordance matching, and database updates.
"""

import io
import json
import os
import sqlite3
import tempfile
import unittest
from pathlib import Path
from unittest import mock

from enrich_catalog import (
    CatalogEnricher,
    NumistaClient,
    handle_stdin_plugin_mode,
    parse_catalog_code,
    resolve_default_database,
)


class TestCatalogEnricher(unittest.TestCase):
    def test_parse_catalog_code(self):
        prefix, num, suffix = parse_catalog_code("S.4080")
        self.assertEqual(prefix, "S.")
        self.assertEqual(num, 4080.0)
        self.assertEqual(suffix, None)

        prefix, num, suffix = parse_catalog_code("KM# 856a")
        self.assertEqual(prefix, "KM#")
        self.assertEqual(num, 856.0)
        self.assertEqual(suffix, "a")

        prefix, num, suffix = parse_catalog_code("123")
        self.assertIsNone(prefix)
        self.assertEqual(num, 123.0)

    def test_offline_concordance_matching(self):
        enricher = CatalogEnricher(db_path=":memory:", offline_only=True)

        # 1943 George VI Silver Half Crown
        match1 = enricher.find_offline_match("Great Britain", "Half Crowns", 1943)
        self.assertIsNotNone(match1)
        self.assertEqual(match1["spink"], "S.4080")
        self.assertEqual(match1["km"], "KM# 856")
        self.assertIn("Silver", match1["composition"])

        # 1950 George VI Cu-Ni Half Crown
        match2 = enricher.find_offline_match("Great Britain", "Half Crown", 1950)
        self.assertIsNotNone(match2)
        self.assertEqual(match2["spink"], "S.4113")
        self.assertEqual(match2["km"], "KM# 879")
        self.assertIn("Cupro-Nickel", match2["composition"])

        # 1964 Elizabeth II Cu-Ni Half Crown
        match3 = enricher.find_offline_match("Great Britain", "Half Crowns", 1964)
        self.assertIsNotNone(match3)
        self.assertEqual(match3["spink"], "S.4147")
        self.assertEqual(match3["km"], "KM# 907")

        # Unknown country should return None
        match4 = enricher.find_offline_match("France", "Half Crown", 1943)
        self.assertIsNone(match4)

        # Colnect base units and fractional pennies must NOT falsely match George VI Penny (S.4114)
        self.assertIsNone(enricher.find_offline_match("Great Britain", "British old penny", 1937))
        self.assertIsNone(enricher.find_offline_match("Great Britain", "Half Penny", 1937))
        self.assertIsNone(enricher.find_offline_match("Great Britain", "3 penny", 1937))
        self.assertIsNone(enricher.find_offline_match("Great Britain", "British shilling", 1937))
        # Exact Penny / 1d still matches
        match_penny = enricher.find_offline_match("Great Britain", "Penny", 1937)
        self.assertIsNotNone(match_penny)
        self.assertEqual(match_penny["spink"], "S.4114")

    def test_database_enrichment_flow(self):
        with tempfile.NamedTemporaryFile(suffix=".db", delete=False) as f:
            temp_db = f.name

        try:
            conn = sqlite3.connect(temp_db)
            cur = conn.cursor()
            cur.executescript(
                """
                CREATE TABLE category_schema (
                    id TEXT PRIMARY KEY,
                    name TEXT NOT NULL,
                    code TEXT NOT NULL
                );
                CREATE TABLE country (
                    id TEXT PRIMARY KEY,
                    name TEXT NOT NULL
                );
                CREATE TABLE country_denomination (
                    id TEXT PRIMARY KEY,
                    country_id TEXT,
                    name TEXT NOT NULL
                );
                CREATE TABLE catalog_section (
                    id TEXT PRIMARY KEY,
                    name TEXT NOT NULL
                );
                CREATE TABLE publisher (
                    id TEXT PRIMARY KEY,
                    code TEXT NOT NULL UNIQUE,
                    name TEXT NOT NULL UNIQUE,
                    is_pricing_catalog INTEGER DEFAULT 1
                );
                CREATE TABLE reference_item (
                    id TEXT PRIMARY KEY,
                    category_id TEXT,
                    country_id TEXT,
                    denomination_id TEXT,
                    section_id TEXT,
                    issue_year INTEGER,
                    title TEXT NOT NULL,
                    details TEXT,
                    updated_at TEXT
                );
                CREATE TABLE reference_item_publisher_code (
                    reference_item_id TEXT NOT NULL,
                    publisher_id TEXT NOT NULL,
                    code_value TEXT NOT NULL,
                    code_prefix TEXT,
                    code_number REAL,
                    code_suffix TEXT,
                    PRIMARY KEY (reference_item_id, publisher_id)
                );

                INSERT INTO category_schema VALUES ('cat_coins', 'Coins', 'coins');
                INSERT INTO country VALUES ('co_gb', 'Great Britain');
                INSERT INTO country_denomination VALUES ('den_hc', 'co_gb', 'Half Crowns');
                INSERT INTO reference_item (id, category_id, country_id, denomination_id, issue_year, title, details)
                VALUES ('item_test_1', 'cat_coins', 'co_gb', 'den_hc', 1943, 'Half Crown 1943', '{"Original Note": "Clean coin"}');
                """
            )
            conn.commit()
            conn.close()

            enricher = CatalogEnricher(db_path=temp_db, offline_only=True)
            stats = enricher.enrich_all()

            self.assertEqual(stats["enriched_types"], 1)
            self.assertEqual(stats["enriched_items"], 1)

            # Verify database contents
            conn = sqlite3.connect(temp_db)
            cur = conn.cursor()

            # Check Spink and KM publisher codes were added
            cur.execute(
                "SELECT publisher_id, code_value, code_number FROM reference_item_publisher_code WHERE reference_item_id = 'item_test_1' ORDER BY publisher_id"
            )
            codes = cur.fetchall()
            self.assertEqual(len(codes), 2)
            self.assertEqual(codes[0], ("pub_km", "KM# 856", 856.0))
            self.assertEqual(codes[1], ("pub_spink", "S.4080", 4080.0))

            # Check details was merged without losing original data
            cur.execute("SELECT details FROM reference_item WHERE id = 'item_test_1'")
            row = cur.fetchone()
            details = json.loads(row[0])
            self.assertEqual(details["Original Note"], "Clean coin")
            self.assertIn(".500 Silver", details["Composition"])
            self.assertEqual(details["Weight"], "14.14 g")
            self.assertEqual(details["Diameter"], "32.3 mm")
            self.assertEqual(details["Edge"], "Milled / Reeded")
            self.assertEqual(details["Shape"], "Round")

            conn.close()
        finally:
            Path(temp_db).unlink(missing_ok=True)

    def test_ensure_country_default_publishers(self):
        with tempfile.NamedTemporaryFile(suffix=".db", delete=False) as f:
            temp_db = f.name

        try:
            conn = sqlite3.connect(temp_db)
            cur = conn.cursor()
            cur.executescript(
                """
                CREATE TABLE category_schema (
                    id TEXT PRIMARY KEY,
                    name TEXT NOT NULL,
                    code TEXT NOT NULL
                );
                CREATE TABLE country (
                    id TEXT PRIMARY KEY,
                    name TEXT NOT NULL,
                    code TEXT
                );
                CREATE TABLE publisher (
                    id TEXT PRIMARY KEY,
                    code TEXT NOT NULL UNIQUE,
                    name TEXT NOT NULL UNIQUE,
                    is_pricing_catalog INTEGER DEFAULT 1
                );
                CREATE TABLE country_default_publisher (
                    country_id TEXT NOT NULL,
                    category_id TEXT NOT NULL,
                    publisher_id TEXT NOT NULL,
                    PRIMARY KEY (country_id, category_id)
                );

                INSERT INTO category_schema VALUES ('cat_coins', 'Coins', 'coins');
                INSERT INTO country VALUES ('co_gb', 'Great Britain', 'GB');
                INSERT INTO country VALUES ('co_ca', 'Canada', 'CA');
                INSERT INTO country VALUES ('co_ir', 'Iran', 'IR');
                """
            )
            conn.commit()
            conn.close()

            enricher = CatalogEnricher(db_path=temp_db, offline_only=True)
            conn = sqlite3.connect(temp_db)
            enricher.ensure_country_default_publishers(conn)
            conn.close()

            conn = sqlite3.connect(temp_db)
            cur = conn.cursor()
            cur.execute(
                """
                SELECT c.code, p.code
                FROM country_default_publisher cdp
                JOIN country c ON cdp.country_id = c.id
                JOIN publisher p ON cdp.publisher_id = p.id
                ORDER BY c.code
                """
            )
            rows = cur.fetchall()
            self.assertEqual(
                rows,
                [
                    ("CA", "KM"),
                    ("GB", "SPINK"),
                    ("IR", "KM"),
                ],
            )
            conn.close()
        finally:
            Path(temp_db).unlink(missing_ok=True)

    def test_resolve_default_database_prefers_omnix_db_path_env(self):
        with mock.patch.dict(os.environ, {"OMNIX_DB_PATH": "/tmp/custom_demo_coins.db"}, clear=False):
            self.assertEqual(resolve_default_database(), "/tmp/custom_demo_coins.db")

    def test_catalog_code_extraction_and_wcc_search_queries(self):
        conn = sqlite3.connect(":memory:")
        conn.row_factory = sqlite3.Row
        conn.executescript(
            """
            CREATE TABLE publisher (
                id TEXT PRIMARY KEY,
                code TEXT NOT NULL,
                name TEXT NOT NULL
            );
            CREATE TABLE reference_item_publisher_code (
                reference_item_id TEXT NOT NULL,
                publisher_id TEXT NOT NULL,
                code_value TEXT NOT NULL
            );
            INSERT INTO publisher VALUES ('pub_colnect', 'COLNECT', 'Colnect');
            INSERT INTO publisher VALUES ('pub_wcc', 'WCC', 'World Coins');
            INSERT INTO reference_item_publisher_code VALUES ('coin_1', 'pub_colnect', 'GB-000286');
            INSERT INTO reference_item_publisher_code VALUES ('coin_1', 'pub_wcc', 'km908');
            """
        )

        enricher = CatalogEnricher(db_path=":memory:", offline_only=True)
        codes = enricher._get_item_catalog_codes(conn, "coin_1", "{}")
        self.assertEqual(codes, ["KM 908"])

        queries = enricher._build_search_queries(
            country="Great Britain",
            denom="1sovereign",
            year=1957,
            title="1 Sovereign (Elizabeth II)",
            catalog_codes=codes,
        )
        self.assertEqual(queries[0], "United Kingdom KM 908")
        self.assertIn("KM 908 1957", queries)
        self.assertIn("United Kingdom 1 sovereign 1957", queries)
        conn.close()

    def test_pick_best_numista_type_filters_by_country_for_catalog_code_results(self):
        enricher = CatalogEnricher(db_path=":memory:", offline_only=True)
        types_list = [
            {
                "id": 99999,
                "title": "1 Peso",
                "issuer": {"name": "Mexico"},
                "min_year": 1957,
                "max_year": 1967,
            },
            {
                "id": 12773,
                "title": "1 Sovereign - Elizabeth II",
                "issuer": {"name": "United Kingdom"},
                "min_year": 1957,
                "max_year": 1968,
            },
        ]
        picked = enricher._pick_best_numista_type(
            types_list, denom="1sovereign", year=1957, country="Great Britain"
        )
        self.assertIsNotNone(picked)
        self.assertEqual(picked["id"], 12773)

    def test_stdin_plugin_mode_reports_error_when_api_key_missing(self):
        with tempfile.NamedTemporaryFile(suffix=".db", delete=False) as f:
            temp_db = f.name

        try:
            conn = sqlite3.connect(temp_db)
            conn.executescript(
                """
                CREATE TABLE category_schema (id TEXT PRIMARY KEY, name TEXT NOT NULL, code TEXT NOT NULL);
                CREATE TABLE country (id TEXT PRIMARY KEY, name TEXT NOT NULL, code TEXT);
                CREATE TABLE country_denomination (id TEXT PRIMARY KEY, country_id TEXT, name TEXT NOT NULL);
                CREATE TABLE publisher (id TEXT PRIMARY KEY, code TEXT NOT NULL UNIQUE, name TEXT NOT NULL UNIQUE, is_pricing_catalog INTEGER DEFAULT 1);
                CREATE TABLE country_default_publisher (country_id TEXT NOT NULL, category_id TEXT NOT NULL, publisher_id TEXT NOT NULL, PRIMARY KEY (country_id, category_id));
                CREATE TABLE reference_item (
                    id TEXT PRIMARY KEY,
                    category_id TEXT,
                    country_id TEXT,
                    denomination_id TEXT,
                    issue_year INTEGER,
                    title TEXT NOT NULL,
                    details TEXT,
                    updated_at TEXT
                );
                CREATE TABLE reference_item_publisher_code (
                    reference_item_id TEXT NOT NULL,
                    publisher_id TEXT NOT NULL,
                    code_value TEXT NOT NULL,
                    code_prefix TEXT,
                    code_number REAL,
                    code_suffix TEXT,
                    PRIMARY KEY (reference_item_id, publisher_id)
                );
                INSERT INTO category_schema VALUES ('cat_coins', 'Coins', 'coins');
                INSERT INTO country VALUES ('co_gb', 'Great Britain', 'GB');
                INSERT INTO country_denomination VALUES ('den_sov', 'co_gb', '1sovereign');
                INSERT INTO reference_item (id, category_id, country_id, denomination_id, issue_year, title, details)
                VALUES ('coin_sov', 'cat_coins', 'co_gb', 'den_sov', 1957, '1 Sovereign (Elizabeth II)', '{}');
                """
            )
            conn.commit()
            conn.close()

            stdin_payload = json.dumps({"id": "coin_sov", "title": "1 Sovereign (Elizabeth II)", "issueYear": 1957})
            fake_stdin = io.StringIO(stdin_payload)
            fake_stdin.isatty = lambda: False
            fake_stdout = io.StringIO()

            with mock.patch("sys.stdin", fake_stdin), mock.patch("sys.stdout", fake_stdout):
                handled = handle_stdin_plugin_mode(temp_db, api_key="", offline_only=False)

            self.assertTrue(handled)
            resp = json.loads(fake_stdout.getvalue())
            self.assertFalse(resp["success"])
            self.assertIsNone(resp["displayMessage"])
            self.assertIn("Numista API key is missing", resp["errorMessage"])
        finally:
            Path(temp_db).unlink(missing_ok=True)

    def test_effective_denomination_uses_face_value_when_title_is_none(self):
        enricher = CatalogEnricher(db_path=":memory:", offline_only=True)
        eff = enricher._build_effective_denomination(
            denom_name="Australian cent",
            face_value="1",
            title="",
            country="Australia",
        )
        self.assertEqual(eff, "1 cent")
        queries = enricher._build_search_queries(
            country="Australia",
            denom=eff,
            year=1966,
            title="",
            catalog_codes=["KM 62"],
        )
        self.assertEqual(queries[0], "Australia KM 62")
        self.assertIn("Australia 1 cent 1966", queries)

    def test_stdin_plugin_mode_reports_wrong_database_error_when_item_not_found(self):
        with tempfile.NamedTemporaryFile(suffix=".db", delete=False) as f:
            temp_db = f.name

        try:
            conn = sqlite3.connect(temp_db)
            conn.executescript(
                """
                CREATE TABLE category_schema (id TEXT PRIMARY KEY, name TEXT NOT NULL, code TEXT NOT NULL);
                CREATE TABLE country (id TEXT PRIMARY KEY, name TEXT NOT NULL, code TEXT);
                CREATE TABLE country_denomination (id TEXT PRIMARY KEY, country_id TEXT, name TEXT NOT NULL);
                CREATE TABLE publisher (id TEXT PRIMARY KEY, code TEXT NOT NULL UNIQUE, name TEXT NOT NULL UNIQUE, is_pricing_catalog INTEGER DEFAULT 1);
                CREATE TABLE country_default_publisher (country_id TEXT NOT NULL, category_id TEXT NOT NULL, publisher_id TEXT NOT NULL, PRIMARY KEY (country_id, category_id));
                CREATE TABLE reference_item (
                    id TEXT PRIMARY KEY,
                    category_id TEXT,
                    country_id TEXT,
                    denomination_id TEXT,
                    issue_year INTEGER,
                    title TEXT,
                    details TEXT,
                    updated_at TEXT
                );
                """
            )
            conn.commit()
            conn.close()

            stdin_payload = json.dumps({"id": "non-existent-item-id", "title": None, "issueYear": 1966})
            fake_stdin = io.StringIO(stdin_payload)
            fake_stdin.isatty = lambda: False
            fake_stdout = io.StringIO()

            with mock.patch("sys.stdin", fake_stdin), mock.patch("sys.stdout", fake_stdout):
                handle_stdin_plugin_mode(temp_db, api_key="dummy-key", offline_only=False)

            resp = json.loads(fake_stdout.getvalue())
            self.assertFalse(resp["success"])
            self.assertIn("Item not found in database", resp["errorMessage"])
        finally:
            Path(temp_db).unlink(missing_ok=True)

    def test_codeless_offline_concordance_falls_through_to_numista_and_never_prints_none(self):
        with tempfile.NamedTemporaryFile(suffix=".db", delete=False) as f:
            temp_db = f.name

        try:
            conn = sqlite3.connect(temp_db)
            conn.executescript(
                """
                CREATE TABLE category_schema (id TEXT PRIMARY KEY, name TEXT NOT NULL, code TEXT NOT NULL);
                CREATE TABLE country (id TEXT PRIMARY KEY, name TEXT NOT NULL, code TEXT);
                CREATE TABLE country_denomination (id TEXT PRIMARY KEY, country_id TEXT, name TEXT NOT NULL);
                CREATE TABLE publisher (id TEXT PRIMARY KEY, code TEXT NOT NULL UNIQUE, name TEXT NOT NULL UNIQUE, is_pricing_catalog INTEGER DEFAULT 1);
                CREATE TABLE country_default_publisher (country_id TEXT NOT NULL, category_id TEXT NOT NULL, publisher_id TEXT NOT NULL, PRIMARY KEY (country_id, category_id));
                CREATE TABLE reference_item (
                    id TEXT PRIMARY KEY,
                    category_id TEXT,
                    country_id TEXT,
                    denomination_id TEXT,
                    issue_year INTEGER,
                    face_value TEXT,
                    title TEXT,
                    details TEXT,
                    updated_at TEXT
                );
                CREATE TABLE reference_item_publisher_code (
                    reference_item_id TEXT NOT NULL,
                    publisher_id TEXT NOT NULL,
                    code_value TEXT NOT NULL,
                    code_prefix TEXT,
                    code_number REAL,
                    code_suffix TEXT,
                    PRIMARY KEY (reference_item_id, publisher_id)
                );
                INSERT INTO category_schema VALUES ('cat_coins', 'Coins', 'coins');
                INSERT INTO country VALUES ('co_gb', 'Great Britain', 'GB');
                INSERT INTO country_denomination VALUES ('den_sh', 'co_gb', 'Shilling');
                INSERT INTO reference_item (id, category_id, country_id, denomination_id, issue_year, face_value, title, details)
                VALUES ('coin_sh_1953', 'cat_coins', 'co_gb', 'den_sh', 1953, '1/-', NULL, '{}');
                """
            )
            conn.commit()
            conn.close()

            # 1. Offline-only mode: should report Concordance (Shilling), never Concordance (None)
            stdin_payload = json.dumps({"id": "coin_sh_1953", "title": None, "issueYear": 1953})
            fake_in = io.StringIO(stdin_payload)
            fake_in.isatty = lambda: False
            fake_out = io.StringIO()
            with mock.patch("sys.stdin", fake_in), mock.patch("sys.stdout", fake_out):
                handle_stdin_plugin_mode(temp_db, api_key="", offline_only=True)
            resp_offline = json.loads(fake_out.getvalue())
            self.assertTrue(resp_offline["success"])
            self.assertNotIn("None", resp_offline["displayMessage"])
            self.assertIn("Concordance (Shilling)", resp_offline["displayMessage"])

            # 2. Online mode with API key: should fall through to Numista to fetch N# / Spink / KM
            fake_in2 = io.StringIO(stdin_payload)
            fake_in2.isatty = lambda: False
            fake_out2 = io.StringIO()
            fake_search = {"types": [{"id": 12345, "title": "1 Shilling - Elizabeth II", "issuer": {"name": "United Kingdom"}, "min_year": 1953, "max_year": 1953}]}
            fake_details = {
                "id": 12345,
                "references": [
                    {"catalogue": {"code": "KM"}, "number": "891"},
                    {"catalogue": {"code": "Sp"}, "number": "4148"},
                ],
            }
            with mock.patch("sys.stdin", fake_in2), mock.patch("sys.stdout", fake_out2), \
                 mock.patch.object(NumistaClient, "search_type", return_value=fake_search), \
                 mock.patch.object(NumistaClient, "get_type_details", return_value=fake_details):
                handle_stdin_plugin_mode(temp_db, api_key="valid-key", offline_only=False)
            resp_online = json.loads(fake_out2.getvalue())
            self.assertTrue(resp_online["success"])
            self.assertIn("Numista N#12345", resp_online["displayMessage"])

            # Verify Spink code was saved under the canonical SPINK publisher (not a duplicate SP publisher)
            conn = sqlite3.connect(temp_db)
            sp_rows = conn.execute(
                """
                SELECT p.code, rpc.code_value
                FROM reference_item_publisher_code rpc
                JOIN publisher p ON rpc.publisher_id = p.id
                WHERE rpc.reference_item_id = 'coin_sh_1953' AND p.code IN ('SP', 'SPINK')
                """
            ).fetchall()
            conn.close()
            self.assertEqual(sp_rows, [("SPINK", "S.4148")])
        finally:
            Path(temp_db).unlink(missing_ok=True)


if __name__ == "__main__":
    unittest.main()
