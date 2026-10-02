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

class TestBritishNewPenny(unittest.TestCase):
    def run_plugin(self, input_data):
        plugin_path = PLUGIN_DIR / 'british_penny_fix.py'
        p = subprocess.Popen(
            ['python3', str(plugin_path)],
            stdin=subprocess.PIPE,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE
        )
        out, err = p.communicate(json.dumps(input_data).encode('utf-8'))
        self.assertEqual(p.returncode, 0, f"Plugin failed with error: {err.decode('utf-8')}")
        return json.loads(out.decode('utf-8'))

    def test_post_1970_penny(self):
        input_data = [{
            "id": "1",
            "issueYear": 1971,
            "denominationName": "Penny",
            "countryName": "Great Britain"
        }]
        result = self.run_plugin(input_data)
        self.assertTrue(result.get('success'))
        self.assertEqual(result.get('action'), 'UPDATE_ITEMS')
        self.assertIn('1', result.get('bulkUpdates'))
        self.assertEqual(result['bulkUpdates']['1']['denomination_name'], 'British new pence')
        self.assertEqual(result['bulkUpdates']['1']['denomination_symbol'], 'p')

    def test_pre_1971_penny(self):
        input_data = [{
            "id": "2",
            "issueYear": 1970,
            "denominationName": "Penny",
            "countryName": "Great Britain"
        }]
        result = self.run_plugin(input_data)
        self.assertTrue(result.get('success'))
        self.assertIn('2', result.get('bulkUpdates', {}))
        self.assertEqual(result['bulkUpdates']['2']['denomination_name'], 'British penny')
        self.assertEqual(result['bulkUpdates']['2']['denomination_symbol'], 'd')

    def test_missing_year(self):
        input_data = [{
            "id": "3",
            "denominationName": "Penny",
            "countryName": "Great Britain"
        }]
        result = self.run_plugin(input_data)
        self.assertTrue(result.get('success'))
        self.assertNotIn('3', result.get('bulkUpdates', {}))

    def test_denomination_name_variations(self):
        input_data = [
            {
                "id": "5",
                "issueYear": 1937,
                "denominationName": "d - British penny (old)",
                "countryName": "United Kingdom of Great Britain & Northern Ireland"
            },
            {
                "id": "6",
                "issueYear": 1975,
                "denominationName": "p - British penny",
                "countryName": "United Kingdom"
            }
        ]
        result = self.run_plugin(input_data)
        self.assertTrue(result.get('success'))
        self.assertIn('5', result.get('bulkUpdates', {}))
        self.assertEqual(result['bulkUpdates']['5']['denomination_name'], 'British penny')
        self.assertEqual(result['bulkUpdates']['5']['denomination_symbol'], 'd')
        self.assertIn('6', result.get('bulkUpdates', {}))
        self.assertEqual(result['bulkUpdates']['6']['denomination_name'], 'British new pence')
        self.assertEqual(result['bulkUpdates']['6']['denomination_symbol'], 'p')

    def test_transitional_decimal_coins_km911(self):
        input_data = [
            {
                "id": "7",
                "title": "5 Pence (New)",
                "catalogCode": "km911",
                "allCatalogs": [{"code": "WCC", "name": "World Coins", "value": "km911"}],
                "issueYear": 1968,
                "denominationName": "p - British penny",
                "countryName": "United Kingdom of Great Britain & Northern Ireland"
            },
            {
                "id": "8",
                "title": "10 Pence (New)",
                "catalogCode": "km912",
                "allCatalogs": [{"code": "WCC", "name": "World Coins", "value": "km912"}],
                "issueYear": 1968,
                "denominationName": "p - British penny",
                "countryName": "United Kingdom"
            },
            {
                "id": "9",
                "title": "50 Pence (New)",
                "catalogCode": "km913",
                "allCatalogs": [{"code": "WCC", "name": "World Coins", "value": "km913"}],
                "issueYear": 1969,
                "denominationName": "p - British penny",
                "countryName": "United Kingdom"
            }
        ]
        result = self.run_plugin(input_data)
        self.assertTrue(result.get('success'))
        for item_id in ["7", "8", "9"]:
            self.assertIn(item_id, result.get('bulkUpdates', {}))
            self.assertEqual(result['bulkUpdates'][item_id]['denomination_name'], 'British new pence')
            self.assertEqual(result['bulkUpdates'][item_id]['denomination_symbol'], 'p')

    def test_idempotent_when_already_fixed(self):
        input_data = [
            {
                "id": "fixed_1",
                "issueYear": 1937,
                "denominationName": "British penny",
                "denominationSymbol": "d",
                "countryName": "United Kingdom"
            },
            {
                "id": "fixed_2",
                "issueYear": 1975,
                "denominationName": "British new pence",
                "denominationSymbol": "p",
                "countryName": "United Kingdom"
            }
        ]
        result = self.run_plugin(input_data)
        self.assertTrue(result.get('success'))
        bulk = result.get('bulkUpdates', {})
        self.assertEqual(len(bulk), 0, f"Expected 0 updates, got: {bulk}")
        self.assertEqual(result.get('displayMessage'), "All British penny denominations are already up to date.")

if __name__ == '__main__':
    unittest.main()
