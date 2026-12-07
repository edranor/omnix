import importlib.util
import io
import json
import os
import sqlite3
import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock

PLUGIN_PATH = (
    Path(__file__).resolve().parents[2]
    / "shared"
    / "src"
    / "commonMain"
    / "composeResources"
    / "files"
    / "plugins"
    / "sync_listing_valuations.py"
)

spec = importlib.util.spec_from_file_location("sync_listing_valuations", PLUGIN_PATH)
sync_plugin = importlib.util.module_from_spec(spec)
spec.loader.exec_module(sync_plugin)


class TestSyncListingValuations(unittest.TestCase):
    def setUp(self):
        self.tmp_dir = tempfile.TemporaryDirectory()
        self.db_path = os.path.join(self.tmp_dir.name, "test_omnix.db")
        self._init_schema()

    def tearDown(self):
        self.tmp_dir.cleanup()

    def _init_schema(self):
        conn = sqlite3.connect(self.db_path)
        conn.executescript(
            """
            PRAGMA foreign_keys = ON;
            CREATE TABLE currency_rate (
                code TEXT PRIMARY KEY,
                is_base INTEGER NOT NULL DEFAULT 0
            );
            INSERT INTO currency_rate (code, is_base) VALUES ('GBP', 1), ('USD', 0);

            CREATE TABLE inventory_item (
                id TEXT PRIMARY KEY,
                reference_item_id TEXT NOT NULL,
                status TEXT NOT NULL DEFAULT 'FOR_SALE'
            );

            CREATE TABLE inventory_item_storefront (
                inventory_item_id TEXT PRIMARY KEY REFERENCES inventory_item(id) ON DELETE CASCADE,
                listing_status TEXT NOT NULL DEFAULT 'ACTIVE',
                sku TEXT,
                asking_price REAL,
                currency TEXT NOT NULL DEFAULT 'GBP'
            );

            CREATE TABLE inventory_item_financial (
                inventory_item_id TEXT PRIMARY KEY REFERENCES inventory_item(id) ON DELETE CASCADE,
                currency TEXT NOT NULL DEFAULT 'GBP' REFERENCES currency_rate(code),
                current_value REAL,
                valuation_basis TEXT NOT NULL DEFAULT 'MANUAL',
                valuation_reviewed_at TEXT,
                valuation_locked INTEGER NOT NULL DEFAULT 0
            );

            CREATE TABLE inventory_item_valuation_history (
                id TEXT PRIMARY KEY,
                inventory_item_id TEXT NOT NULL REFERENCES inventory_item(id) ON DELETE CASCADE,
                valuation_date TEXT NOT NULL,
                valuation_date_num INTEGER,
                value REAL NOT NULL,
                currency TEXT NOT NULL DEFAULT 'GBP' REFERENCES currency_rate(code),
                valuation_type TEXT NOT NULL DEFAULT 'MANUAL',
                notes TEXT
            );

            -- 1. Unvalued FOR_SALE item with no financial row yet
            INSERT INTO inventory_item VALUES ('inv_1', 'ref_1', 'FOR_SALE');
            INSERT INTO inventory_item_storefront VALUES ('inv_1', 'ACTIVE', 'COAB-001', 25.00, 'GBP');

            -- 2. Already valued unlocked item
            INSERT INTO inventory_item VALUES ('inv_2', 'ref_2', 'FOR_SALE');
            INSERT INTO inventory_item_storefront VALUES ('inv_2', 'ACTIVE', 'COAB-002', 40.00, 'GBP');
            INSERT INTO inventory_item_financial VALUES ('inv_2', 'GBP', 30.00, 'MANUAL', '2026-01-01', 0);

            -- 3. Locked item (must be skipped by default)
            INSERT INTO inventory_item VALUES ('inv_3', 'ref_3', 'FOR_SALE');
            INSERT INTO inventory_item_storefront VALUES ('inv_3', 'ACTIVE', 'COAB-003', 100.00, 'GBP');
            INSERT INTO inventory_item_financial VALUES ('inv_3', 'GBP', 80.00, 'MANUAL', '2026-01-01', 1);

            -- 4. Sold item (must be ignored)
            INSERT INTO inventory_item VALUES ('inv_4', 'ref_4', 'SOLD');
            INSERT INTO inventory_item_storefront VALUES ('inv_4', 'SOLD', 'COAB-004', 50.00, 'GBP');
            """
        )
        conn.commit()
        conn.close()

    def test_default_fills_only_unvalued_and_skips_locked(self):
        stats = sync_plugin.sync_listing_valuations(
            db_path=self.db_path,
            today_iso="2026-12-07",
        )
        self.assertEqual(stats["updated"], 1)
        self.assertEqual(stats["skipped_existing"], 1)
        self.assertEqual(stats["skipped_locked"], 1)

        conn = sqlite3.connect(self.db_path)
        row1 = conn.execute(
            "SELECT current_value, currency, valuation_reviewed_at, valuation_locked FROM inventory_item_financial WHERE inventory_item_id = 'inv_1'"
        ).fetchone()
        self.assertEqual(row1, (25.0, "GBP", "2026-12-07", 0))

        hist = conn.execute(
            "SELECT value, currency, valuation_date, valuation_date_num, notes FROM inventory_item_valuation_history WHERE inventory_item_id = 'inv_1'"
        ).fetchall()
        self.assertEqual(len(hist), 1)
        self.assertEqual(hist[0][0], 25.0)
        self.assertEqual(hist[0][1], "GBP")
        self.assertEqual(hist[0][2], "2026-12-07")
        self.assertEqual(hist[0][3], 20261207)
        self.assertIn("COAB-001", hist[0][4])

        # inv_2 unchanged when overwrite=False
        row2 = conn.execute(
            "SELECT current_value FROM inventory_item_financial WHERE inventory_item_id = 'inv_2'"
        ).fetchone()
        self.assertEqual(row2[0], 30.0)
        conn.close()

    def test_overwrite_with_multiplier_and_lock_skips_locked(self):
        stats = sync_plugin.sync_listing_valuations(
            db_path=self.db_path,
            multiplier=0.85,
            overwrite=True,
            lock_updated=True,
            today_iso="2026-12-07",
        )
        self.assertEqual(stats["updated"], 2)
        self.assertEqual(stats["skipped_locked"], 1)

        conn = sqlite3.connect(self.db_path)
        val1, lock1 = conn.execute(
            "SELECT current_value, valuation_locked FROM inventory_item_financial WHERE inventory_item_id = 'inv_1'"
        ).fetchone()
        val2, lock2 = conn.execute(
            "SELECT current_value, valuation_locked FROM inventory_item_financial WHERE inventory_item_id = 'inv_2'"
        ).fetchone()
        val3 = conn.execute(
            "SELECT current_value FROM inventory_item_financial WHERE inventory_item_id = 'inv_3'"
        ).fetchone()[0]
        conn.close()

        self.assertAlmostEqual(val1, 21.25)
        self.assertEqual(lock1, 1)
        self.assertAlmostEqual(val2, 34.00)
        self.assertEqual(lock2, 1)
        self.assertAlmostEqual(val3, 80.00)

    def test_dry_run_makes_no_writes(self):
        stats = sync_plugin.sync_listing_valuations(
            db_path=self.db_path,
            overwrite=True,
            dry_run=True,
        )
        self.assertTrue(stats["dry_run"])
        self.assertEqual(stats["updated"], 2)

        conn = sqlite3.connect(self.db_path)
        row1 = conn.execute(
            "SELECT current_value FROM inventory_item_financial WHERE inventory_item_id = 'inv_1'"
        ).fetchone()
        conn.close()
        self.assertIsNone(row1)

    def test_cli_stdin_scoping_and_json_output(self):
        stdin_payload = json.dumps([{"id": "ref_2"}])
        stdout_buf = io.StringIO()
        with (
            mock.patch.dict(os.environ, {"OMNIX_DB_PATH": self.db_path}),
            mock.patch.object(sys, "stdin", io.StringIO(stdin_payload)),
            mock.patch.object(sys, "stdout", stdout_buf),
        ):
            exit_code = sync_plugin.main(["--overwrite"])

        self.assertEqual(exit_code, 0)
        response = json.loads(stdout_buf.getvalue())
        self.assertTrue(response["success"])
        self.assertEqual(response["stats"]["updated"], 1)

        conn = sqlite3.connect(self.db_path)
        self.assertIsNone(
            conn.execute(
                "SELECT current_value FROM inventory_item_financial WHERE inventory_item_id = 'inv_1'"
            ).fetchone()
        )
        self.assertEqual(
            conn.execute(
                "SELECT current_value FROM inventory_item_financial WHERE inventory_item_id = 'inv_2'"
            ).fetchone()[0],
            40.0,
        )
        conn.close()

    def test_resolve_db_path_prefers_explicit_flag_over_env(self):
        args = sync_plugin.parse_args(["--db", self.db_path])
        with mock.patch.dict(os.environ, {"OMNIX_DB_PATH": "/nonexistent/other.db"}):
            self.assertEqual(sync_plugin.resolve_db_path(args), self.db_path)

        # Unexpanded placeholder falls back to OMNIX_DB_PATH
        args_placeholder = sync_plugin.parse_args(["--db", "{db_path}"])
        with mock.patch.dict(os.environ, {"OMNIX_DB_PATH": self.db_path}):
            self.assertEqual(sync_plugin.resolve_db_path(args_placeholder), self.db_path)


if __name__ == "__main__":
    unittest.main()
