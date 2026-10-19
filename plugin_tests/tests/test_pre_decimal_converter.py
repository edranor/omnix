import unittest
import json
import subprocess
import os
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

class TestPreDecimalConverter(unittest.TestCase):
    def run_plugin(self, input_data):
        plugin_path = PLUGIN_DIR / 'pre_decimal_converter.py'
        p = subprocess.Popen(
            ['python3', str(plugin_path)],
            stdin=subprocess.PIPE,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE
        )
        out, err = p.communicate(json.dumps(input_data).encode('utf-8'))
        self.assertEqual(p.returncode, 0, f"Plugin failed with error: {err.decode('utf-8')}")
        return json.loads(out.decode('utf-8'))

    def test_convert_pre_decimal_unconverted(self):
        input_data = [
            {"id": "1", "faceValue": "2/6", "faceValueNum": None, "details": {}},
            {"id": "2", "faceValue": "1d", "faceValueNum": None, "details": {}},
            {"id": "3", "faceValue": "1/2d", "faceValueNum": None, "details": {}},
            {"id": "4", "faceValue": "£1/5/-", "faceValueNum": None, "details": {}}
        ]
        result = self.run_plugin(input_data)
        self.assertTrue(result.get("success"))
        self.assertEqual(result.get("action"), "UPDATE_ITEMS")
        bulk = result.get("bulkUpdates", {})
        self.assertEqual(len(bulk), 4)
        self.assertEqual(bulk["1"]["face_value_num"], "30.0")
        self.assertEqual(bulk["1"]["_override_currency_suffix"], "")
        self.assertEqual(bulk["2"]["face_value_num"], "1.0")
        self.assertEqual(bulk["3"]["face_value_num"], "0.5")
        self.assertEqual(bulk["4"]["face_value_num"], "300.0")
        self.assertIn("Successfully converted and formatted 4 pre-decimal items", result.get("displayMessage", ""))

    def test_idempotent_when_already_converted(self):
        """When running on items that already have converted faceValueNum and overrides, 0 items should be updated."""
        input_data = [
            {
                "id": "1",
                "faceValue": "2/6",
                "faceValueNum": 30.0,
                "details": {
                    "_override_currency_prefix": "",
                    "_override_currency_suffix": ""
                }
            },
            {
                "id": "2",
                "faceValue": "1d",
                "faceValueNum": 1.0,
                "details": {
                    "_override_currency_prefix": "",
                    "_override_currency_suffix": ""
                }
            },
            {
                "id": "3",
                "faceValue": "1/2d",
                "faceValueNum": 0.5,
                "details": {
                    "_override_currency_prefix": "",
                    "_override_currency_suffix": ""
                }
            }
        ]
        result = self.run_plugin(input_data)
        self.assertTrue(result.get("success"))
        self.assertEqual(result.get("action"), "UPDATE_ITEMS")
        bulk = result.get("bulkUpdates", {})
        self.assertEqual(len(bulk), 0, f"Expected 0 updates on second run, but got: {bulk}")
        self.assertEqual(result.get("displayMessage"), "All pre-decimal items are already up to date.")

    def test_partial_mixed_batch(self):
        """Only unconverted items should be returned in bulkUpdates."""
        input_data = [
            {
                "id": "already_done",
                "faceValue": "1d",
                "faceValueNum": 1.0,
                "details": {
                    "_override_currency_prefix": "",
                    "_override_currency_suffix": ""
                }
            },
            {
                "id": "needs_update",
                "faceValue": "3d",
                "faceValueNum": None,
                "details": {}
            }
        ]
        result = self.run_plugin(input_data)
        self.assertTrue(result.get("success"))
        bulk = result.get("bulkUpdates", {})
        self.assertEqual(len(bulk), 1)
        self.assertIn("needs_update", bulk)
        self.assertNotIn("already_done", bulk)
        self.assertEqual(bulk["needs_update"]["face_value_num"], "3.0")
        self.assertIn("Successfully converted and formatted 1 pre-decimal items", result.get("displayMessage", ""))

    def test_non_pre_decimal_items(self):
        input_data = [
            {"id": "dec_1", "faceValue": "50c", "faceValueNum": 50.0, "details": {}},
            {"id": "dec_2", "faceValue": "10.00", "faceValueNum": 10.0, "details": {}}
        ]
        result = self.run_plugin(input_data)
        self.assertTrue(result.get("success"))
        bulk = result.get("bulkUpdates", {})
        self.assertEqual(len(bulk), 0)
        self.assertEqual(result.get("displayMessage"), "No pre-decimal items found to convert.")

if __name__ == '__main__':
    unittest.main()
