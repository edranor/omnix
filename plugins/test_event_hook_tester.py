import unittest
import json
import subprocess
import os
import sqlite3
import tempfile
from pathlib import Path

class TestEventHookTester(unittest.TestCase):
    def setUp(self):
        self.plugin_path = os.path.join(os.path.dirname(__file__), 'event_hook_tester.py')
        self.log_file = os.path.join(os.path.dirname(__file__), 'omnix_events.log')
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

    def test_stdin_json_compatibility(self):
        input_data = [{"id": "item-1", "title": "Test Coin"}]
        p = subprocess.Popen(
            ['python3', self.plugin_path],
            stdin=subprocess.PIPE,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE
        )
        out, err = p.communicate(json.dumps(input_data).encode('utf-8'))
        self.assertEqual(p.returncode, 0, f"Failed: {err.decode('utf-8')}")

        lines = [line for line in out.decode('utf-8').splitlines() if line.startswith('{')]
        self.assertTrue(len(lines) > 0, "Expected a JSON response line")
        response = json.loads(lines[0])
        self.assertTrue(response.get('success'))
        self.assertEqual(response.get('action'), 'UPDATE_ITEMS')

if __name__ == '__main__':
    unittest.main()
