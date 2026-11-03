#!/usr/bin/env python3
"""
Unit tests for tools/enrich_catalog.py.
Verifies parsing, offline concordance matching, and database updates.
"""

import json
import sqlite3
import tempfile
import unittest
from pathlib import Path

from enrich_catalog import (
    CatalogEnricher,
    NumistaClient,
    parse_catalog_code,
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


if __name__ == "__main__":
    unittest.main()
