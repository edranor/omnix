import unittest
import json
import subprocess
import os
import sqlite3
import tempfile
from pathlib import Path

DEFAULT_PLUGIN_DIR = (
    Path(__file__).resolve().parent.parent.parent
    / "shared"
    / "src"
    / "commonMain"
    / "composeResources"
    / "files"
    / "plugins"
)
PLUGIN_DIR = Path(os.environ.get("OMNIX_PLUGINS_DIR", str(DEFAULT_PLUGIN_DIR)))

class TestEventHookTester(unittest.TestCase):
    def setUp(self):
        self.plugin_path = str(PLUGIN_DIR / 'event_hook_tester.py')
        self.log_file = str(PLUGIN_DIR / 'omnix_events.log')
        if os.path.exists(self.log_file):
            os.remove(self.log_file)

    def tearDown(self):
        if os.path.exists(self.log_file):
            os.remove(self.log_file)

    def test_event_hook_with_database(self):
        with tempfile.NamedTemporaryFile(suffix='.db', delete=False) as f:
            temp_db = f.name

        try:
            conn = sqlite3.connect(temp_db)
            conn.execute('CREATE TABLE reference_item (id TEXT, title TEXT, catalog_code TEXT, updated_at TEXT)')
            conn.execute("INSERT INTO reference_item VALUES ('ref1', 'Penny Black', 'SG1', '2026-09-30')")
            conn.execute('CREATE TABLE images (hash TEXT)')
            conn.execute("INSERT INTO images VALUES ('hash1')")
            conn.commit()
            conn.close()

            p = subprocess.Popen(
                ['python3', self.plugin_path, temp_db],
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE
            )
            out, err = p.communicate()
            self.assertEqual(p.returncode, 0, f"Failed: {err.decode('utf-8')}")
            output_str = out.decode('utf-8')

            self.assertIn("=== Omnix Event Plugin Triggered", output_str)
            self.assertIn("Inspecting active SQLite database", output_str)
            self.assertIn("Catalog Items: 1", output_str)
            self.assertIn("Images: 1", output_str)
            self.assertIn("Penny Black", output_str)

            self.assertTrue(os.path.exists(self.log_file))
            with open(self.log_file, 'r', encoding='utf-8') as f:
                log_content = f.read()
                self.assertIn("Catalog Items: 1", log_content)
        finally:
            if os.path.exists(temp_db):
                os.remove(temp_db)

    def test_event_details_from_environment(self):
        with tempfile.NamedTemporaryFile(suffix='.db', delete=False) as f:
            temp_db = f.name

        try:
            conn = sqlite3.connect(temp_db)
            conn.execute('CREATE TABLE reference_item (id TEXT, title TEXT, catalog_code TEXT, updated_at TEXT)')
            conn.execute("INSERT INTO reference_item VALUES ('item_xyz', 'Inverted Jenny', 'US-C3a', '2026-09-30')")
            conn.commit()
            conn.close()

            custom_env = os.environ.copy()
            custom_env['OMNIX_EVENT_NAME'] = 'ITEM_UPDATED'
            custom_env['OMNIX_HOOK_NAME'] = 'ON_ITEM_SAVED'
            custom_env['OMNIX_ITEM_ID'] = 'item_xyz'

            p = subprocess.Popen(
                ['python3', self.plugin_path, temp_db],
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                env=custom_env
            )
            out, err = p.communicate()
            self.assertEqual(p.returncode, 0, f"Failed: {err.decode('utf-8')}")
            output_str = out.decode('utf-8')

            self.assertIn("--- Triggering Event Details ---", output_str)
            self.assertIn("Event Name: ITEM_UPDATED", output_str)
            self.assertIn("Lifecycle Hook: ON_ITEM_SAVED", output_str)
            self.assertIn("Item ID: item_xyz", output_str)
            self.assertIn("OMNIX_EVENT_NAME = ITEM_UPDATED", output_str)
            self.assertIn("Inverted Jenny", output_str)
            self.assertIn("US-C3a", output_str)

            # Check log file
            with open(self.log_file, 'r', encoding='utf-8') as f:
                log_content = f.read()
                self.assertIn("Event Name: ITEM_UPDATED", log_content)
                self.assertIn("Inverted Jenny", log_content)
        finally:
            if os.path.exists(temp_db):
                os.remove(temp_db)

    def test_event_details_with_reference_item_view(self):
        """Validates querying item details against a database schema matching real Omnix (reference_item_view)."""
        with tempfile.NamedTemporaryFile(suffix='.db', delete=False) as f:
            temp_db = f.name

        try:
            conn = sqlite3.connect(temp_db)
            conn.execute('CREATE TABLE reference_item (id TEXT, title TEXT, country_id TEXT, issue_year INTEGER)')
            conn.execute("INSERT INTO reference_item VALUES ('stamp_1', 'Penny Black', 'gb', 1840)")
            conn.execute('CREATE TABLE publisher (id TEXT, code TEXT, name TEXT)')
            conn.execute("INSERT INTO publisher VALUES ('pub_sg', 'SG', 'Stanley Gibbons')")
            conn.execute('CREATE TABLE reference_item_publisher_code (reference_item_id TEXT, publisher_id TEXT, code_value TEXT)')
            conn.execute("INSERT INTO reference_item_publisher_code VALUES ('stamp_1', 'pub_sg', 'SG 1')")
            conn.execute('''
                CREATE VIEW reference_item_view AS
                SELECT r.id, r.title, r.country_id, r.issue_year, p.code_value AS catalog_code
                FROM reference_item r
                LEFT JOIN reference_item_publisher_code p ON p.reference_item_id = r.id
            ''')
            conn.commit()
            conn.close()

            custom_env = os.environ.copy()
            custom_env['OMNIX_EVENT_NAME'] = 'ITEM_UPDATED'
            custom_env['OMNIX_ITEM_ID'] = 'stamp_1'

            p = subprocess.Popen(
                ['python3', self.plugin_path, temp_db],
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                env=custom_env
            )
            out, err = p.communicate()
            self.assertEqual(p.returncode, 0, f"Failed: {err.decode('utf-8')}")
            output_str = out.decode('utf-8')

            self.assertIn("Penny Black", output_str)
            self.assertIn("SG 1", output_str)
            self.assertNotIn("no such column: catalog_code", output_str)
        finally:
            if os.path.exists(temp_db):
                os.remove(temp_db)

    def test_event_details_from_cli_arguments(self):
        p = subprocess.Popen(
            ['python3', self.plugin_path, '--event', 'REPORT_COMPLETED', '--report', 'showcase_html'],
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE
        )
        out, err = p.communicate()
        self.assertEqual(p.returncode, 0, f"Failed: {err.decode('utf-8')}")
        output_str = out.decode('utf-8')

        self.assertIn("--- Triggering Event Details ---", output_str)
        self.assertIn("Event Name: REPORT_COMPLETED", output_str)
        self.assertIn("Report ID: showcase_html", output_str)

    def test_event_details_backup_completed(self):
        custom_env = os.environ.copy()
        custom_env['OMNIX_EVENT_NAME'] = 'BACKUP_COMPLETED'
        custom_env['OMNIX_HOOK_NAME'] = 'ON_BACKUP_COMPLETED'
        custom_env['OMNIX_BACKUP_PATH'] = '/backups/vault_snapshot.sqlite'
        custom_env['OMNIX_BACKUP_SIZE'] = '1048576'

        p = subprocess.Popen(
            ['python3', self.plugin_path],
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            env=custom_env
        )
        out, err = p.communicate()
        self.assertEqual(p.returncode, 0, f"Failed: {err.decode('utf-8')}")
        output_str = out.decode('utf-8')

        self.assertIn("Event Name: BACKUP_COMPLETED", output_str)
        self.assertIn("Backup File Path: /backups/vault_snapshot.sqlite", output_str)
        self.assertIn("1048576 bytes", output_str)

    def test_stdin_json_compatibility(self):
        input_data = [{"id": "item-1", "title": "Test Coin", "catalog_code": "TC-01"}]
        p = subprocess.Popen(
            ['python3', self.plugin_path],
            stdin=subprocess.PIPE,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE
        )
        out, err = p.communicate(json.dumps(input_data).encode('utf-8'))
        self.assertEqual(p.returncode, 0, f"Failed: {err.decode('utf-8')}")

        output_str = out.decode('utf-8')
        self.assertIn("--- Stdin Event Item Details ---", output_str)
        self.assertIn("ID: item-1 | Title: 'Test Coin' | Code: 'TC-01'", output_str)

        lines = [line for line in output_str.splitlines() if line.startswith('{')]
        self.assertTrue(len(lines) > 0, "Expected a JSON response line")
        response = json.loads(lines[0])
        self.assertTrue(response.get('success'))
        self.assertEqual(response.get('action'), 'UPDATE_ITEMS')

if __name__ == '__main__':
    unittest.main()
