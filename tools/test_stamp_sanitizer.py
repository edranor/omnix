#!/usr/bin/env python3
"""
Unit tests for StampSanitizer engine and stamp_sanitizer_plugin IPC / SQLite hook modes.
"""

import json
import sqlite3
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

PLUGINS_DIR = (
    Path(__file__).resolve().parent.parent
    / "shared"
    / "src"
    / "commonMain"
    / "composeResources"
    / "files"
    / "plugins"
)
sys.path.insert(0, str(PLUGINS_DIR))

from stamp_sanitizer import StampSanitizer  # noqa: E402


class TestStampSanitizer(unittest.TestCase):
    def test_clears_series_redundant_definitive_title_and_normalizes_details(self):
        item = {
            "id": "st_1",
            "title": "King George VI - 1/2d",
            "countryName": "Great Britain",
            "issueYear": 1937,
            "faceValue": "1/2d",
            "details": {
                "Series": "King George VI - Definitives",
                "Emission": "Definitive",
                "Perforation": "comb<i> 15 x 14 1/2</i>",
                "Colors": "Green,Yellow , green",
                "Themes": "Royalty,Kings,royalty",
            },
        }
        cleaned, changes = StampSanitizer.sanitize_item(item)
        self.assertIsNone(cleaned["title"])
        self.assertIsNone(cleaned.get("subject"))
        self.assertEqual(cleaned["faceValue"], "½d")
        self.assertEqual(cleaned["details"]["Perforation"], "Comb 15 × 14½")
        self.assertEqual(cleaned["details"]["Colors"], "Green, Yellow")
        self.assertEqual(cleaned["details"]["Themes"], "Royalty, Kings")
        self.assertTrue(len(changes) >= 4)

    def test_infers_emission_and_clears_postage_due_title(self):
        item = {
            "id": "st_2",
            "title": "Postage Due",
            "countryName": "Great Britain",
            "issueYear": 1938,
            "faceValue": "2'6s",
            "details": {
                "Series": "Postage Dues",
                "Perforation": "imperf.",
            },
        }
        cleaned, changes = StampSanitizer.sanitize_item(item)
        self.assertIsNone(cleaned["title"])
        self.assertIsNone(cleaned.get("subject"))
        self.assertEqual(cleaned["faceValue"], "2/6")
        self.assertEqual(cleaned["details"]["Emission"], "Postage Due")
        self.assertEqual(cleaned["details"]["Perforation"], "Imperforate")
        self.assertTrue(changes)

    def test_routes_distinct_depiction_to_subject_and_preserves_year_in_subject(self):
        fly_item = {
            "id": "st_3",
            "title": "Fly Agaric - 10p",
            "countryName": "Great Britain",
            "issueYear": 1978,
            "faceValue": "10p",
            "details": {"Series": "Mushrooms"},
        }
        cleaned_fly, _ = StampSanitizer.sanitize_item(fly_item)
        self.assertIsNone(cleaned_fly["title"])
        self.assertEqual(cleaned_fly["subject"], "Fly Agaric")

        world_cup = {
            "id": "st_4",
            "title": "World Cup - 1966",
            "countryName": "Great Britain",
            "issueYear": 1966,
            "faceValue": "4d",
            "details": {"Series": "Sports"},
        }
        cleaned_wc, _ = StampSanitizer.sanitize_item(world_cup)
        self.assertIsNone(cleaned_wc["title"])
        self.assertEqual(cleaned_wc["subject"], "World Cup - 1966")

    def test_strips_leaked_grades_catalog_codes_and_extracts_variety_parentheticals(self):
        item = {
            "id": "st_5",
            "title": "Great Britain 1953 2½d Coronation (Sideways Watermark) MNH SG 519",
            "countryName": "Great Britain",
            "issueYear": 1953,
            "faceValue": "2 1/2d",
            "additionalText": None,
            "details": {"Series": "Coronation 1953"},
        }
        cleaned, changes = StampSanitizer.sanitize_item(item)
        self.assertIsNone(cleaned["title"])
        self.assertEqual(cleaned["faceValue"], "2½d")
        self.assertEqual(cleaned["subject"], "Coronation")
        self.assertEqual(cleaned["additionalText"], "Sideways Watermark")
        self.assertTrue(changes)

    def test_preserves_iconic_title_override(self):
        item = {
            "id": "st_6",
            "title": "  Penny Black  ",
            "countryName": "Great Britain",
            "issueYear": 1840,
            "faceValue": "1d",
            "details": {},
        }
        cleaned, changes = StampSanitizer.sanitize_item(item)
        self.assertEqual(cleaned["title"], "Penny Black")
        self.assertTrue(changes)

    def test_promotes_legacy_details_subject_and_deduplicates(self):
        item = {
            "id": "st_7",
            "title": None,
            "subject": None,
            "issueYear": 1982,
            "faceValue": "15p",
            "details": {"Subject": "HMS Victory", "Watermark": "<i>  </i>"},
        }
        cleaned, changes = StampSanitizer.sanitize_item(item)
        self.assertEqual(cleaned["subject"], "HMS Victory")
        self.assertNotIn("Subject", cleaned["details"])
        self.assertNotIn("Watermark", cleaned["details"])
        self.assertTrue(changes)

    def test_cleans_existing_subject_varieties_and_leaked_grades(self):
        item = {
            "id": "st_8",
            "title": None,
            "subject": "Fly Agaric (Phosphor) MNH - 10p",
            "issueYear": 1978,
            "faceValue": "10p",
            "additionalText": None,
            "details": {},
        }
        cleaned, changes = StampSanitizer.sanitize_item(item)
        self.assertEqual(cleaned["subject"], "Fly Agaric")
        self.assertEqual(cleaned["additionalText"], "Phosphor")
        self.assertTrue(changes)

    def test_routes_overprint_and_surcharge_text_to_additional_text_not_subject(self):
        # Case 1: coming from title
        from_title = {
            "id": "ck_c9a_1",
            "title": "Overprint black on New Zealand stamp",
            "subject": None,
            "countryName": "Cook Islands",
            "issueYear": 1932,
            "faceValue": "2d",
            "additionalText": None,
            "details": {},
        }
        cleaned1, changes1 = StampSanitizer.sanitize_item(from_title)
        self.assertIsNone(cleaned1["title"])
        self.assertIsNone(cleaned1.get("subject"))
        self.assertEqual(cleaned1["additionalText"], "Overprint black on New Zealand stamp")
        self.assertTrue(changes1)

        # Case 2: already sitting in subject (retroactive re-sanitization)
        from_subject = {
            "id": "ck_c9a_2",
            "title": None,
            "subject": "Overprint black on New Zealand stamp",
            "countryName": "Cook Islands",
            "issueYear": 1932,
            "faceValue": "2d",
            "additionalText": None,
            "details": {},
        }
        cleaned2, changes2 = StampSanitizer.sanitize_item(from_subject)
        self.assertIsNone(cleaned2["subject"])
        self.assertEqual(cleaned2["additionalText"], "Overprint black on New Zealand stamp")
        self.assertTrue(changes2)

    def test_real_gb_stamp_examples_from_colnect(self):
        # GB D26 / D32: "To Pay" -> Postage Due emission, subject=None
        d26, _ = StampSanitizer.sanitize_item({
            "id": "gb_d26",
            "title": None,
            "subject": "To Pay",
            "issueYear": 1937,
            "faceValue": "1d",
            "details": {},
        })
        self.assertIsNone(d26["subject"])
        self.assertEqual(d26["details"]["Emission"], "Postage Due")

        # GB 463wi: "King George VI - Inverted Watermark" -> subject=None, additionalText="Inverted Watermark"
        wi, _ = StampSanitizer.sanitize_item({
            "id": "gb_463wi",
            "title": None,
            "subject": "King George VI - Inverted Watermark",
            "sectionName": "George VI",
            "issueYear": 1937,
            "faceValue": "1d",
            "details": {"Series": "King George VI - Definitives"},
        })
        self.assertIsNone(wi["subject"])
        self.assertEqual(wi["additionalText"], "Inverted Watermark")

        # GB 482a: "Half on Cover" -> subject=None, additionalText="Half on Cover"
        bisect, _ = StampSanitizer.sanitize_item({
            "id": "gb_482a",
            "title": None,
            "subject": "Half on Cover",
            "issueYear": 1940,
            "faceValue": "2d",
            "details": {},
        })
        self.assertIsNone(bisect["subject"])
        self.assertEqual(bisect["additionalText"], "Half on Cover")

        # GB C1 & C2: leading face value stripped, pictorial subject preserved
        c1, _ = StampSanitizer.sanitize_item({
            "id": "gb_c1",
            "title": None,
            "subject": "1d - Gathering Vraic (seaweed)",
            "issueYear": 1948,
            "faceValue": "1d",
            "details": {},
        })
        self.assertEqual(c1["subject"], "Gathering Vraic (seaweed)")

        c2, _ = StampSanitizer.sanitize_item({
            "id": "gb_c2",
            "title": None,
            "subject": "2 1/2d - Islanders gathering Vraic (seaweed)",
            "issueYear": 1948,
            "faceValue": "2½d",
            "details": {},
        })
        self.assertEqual(c2["subject"], "Islanders gathering Vraic (seaweed)")

        # SG GB 509: "King George VI - HMS Victory" -> subject="HMS Victory"
        sg509, _ = StampSanitizer.sanitize_item({
            "id": "gb_509",
            "title": None,
            "subject": "King George VI - HMS Victory",
            "sectionName": "George VI",
            "issueYear": 1951,
            "faceValue": "2/6",
            "details": {"Series": "Festival of Britain"},
        })
        self.assertEqual(sg509["subject"], "HMS Victory")

        # SG GB E1: "King George VI" in George VI section -> subject=None
        e1, _ = StampSanitizer.sanitize_item({
            "id": "gb_e1",
            "title": None,
            "subject": "King George VI",
            "sectionName": "George VI",
            "issueYear": 1937,
            "faceValue": "2½d",
            "details": {},
        })
        self.assertIsNone(e1["subject"])

        # GB 517: "Queen Elizabeth II - 1 1/2d Predecimal Wilding" -> subject="Wilding" (or None if Series ends with Wilding)
        gb517, _ = StampSanitizer.sanitize_item({
            "id": "gb_517",
            "title": None,
            "subject": "Queen Elizabeth II - 1 1/2d Predecimal Wilding",
            "sectionName": "Elizabeth II",
            "issueYear": 1952,
            "faceValue": "1½d",
            "details": {"Series": "Definitives"},
        })
        self.assertEqual(gb517["subject"], "Wilding")

        gb517_wilding_series, _ = StampSanitizer.sanitize_item({
            "id": "gb_517_ser",
            "title": None,
            "subject": "Queen Elizabeth II - 1 1/2d Predecimal Wilding",
            "sectionName": "Elizabeth II",
            "issueYear": 1952,
            "faceValue": "1½d",
            "details": {"Series": "Queen Elizabeth II - Predecimal Wilding"},
        })
        self.assertIsNone(gb517_wilding_series["subject"])

        # VC 338: stray space inside parentheses cleaned
        vc338, _ = StampSanitizer.sanitize_item({
            "id": "vc_338",
            "title": None,
            "subject": "Lobster Claw (Heliconia rostrata )",
            "issueYear": 1972,
            "faceValue": "30",
            "details": {"Series": "Flowers of S. Vicent"},
        })
        self.assertEqual(vc338["subject"], "Lobster Claw (Heliconia rostrata)")

        # GB 640p: compound hyphenated word + parenthetical variety must NOT split at "19th-century"
        gb640p, _ = StampSanitizer.sanitize_item({
            "id": "gb_640p",
            "title": "19th-century Lifeboats (phosphor)",
            "subject": None,
            "issueYear": 1963,
            "faceValue": "4d",
            "additionalText": None,
            "details": {"Series": "International Lifeboat Conference"},
        })
        self.assertIsNone(gb640p["title"])
        self.assertEqual(gb640p["subject"], "19th-century Lifeboats")
        self.assertEqual(gb640p["additionalText"], "phosphor")

    def test_variety_keywords_avoid_pictorial_false_positives(self):
        pictorial_cases = [
            "Australian Flora - Blue Gum",
            "Art - Woodblock Print",
            "Sports - Perfect 10",
            "WWII - Soldier 1945",
        ]
        for idx, text in enumerate(pictorial_cases):
            cleaned, _ = StampSanitizer.sanitize_item({
                "id": f"fp_{idx}",
                "title": text,
                "subject": None,
                "issueYear": 1975,
                "faceValue": "10p",
                "additionalText": None,
                "details": {},
            })
            self.assertIsNone(cleaned["title"], msg=text)
            self.assertEqual(cleaned["subject"], text, msg=text)
            self.assertIsNone(cleaned.get("additionalText"), msg=text)

        # Positive cases still route real varieties to additionalText
        orig_gum, _ = StampSanitizer.sanitize_item({
            "id": "pos_gum",
            "title": None,
            "subject": "Queen Elizabeth II (Original Gum)",
            "sectionName": "Elizabeth II",
            "issueYear": 1953,
            "faceValue": "2d",
            "additionalText": None,
            "details": {},
        })
        self.assertIsNone(orig_gum["subject"])
        self.assertEqual(orig_gum["additionalText"], "Original Gum")

        blk4, _ = StampSanitizer.sanitize_item({
            "id": "pos_blk",
            "title": None,
            "subject": "Penny Red - Block of 4",
            "issueYear": 1841,
            "faceValue": "1d",
            "additionalText": None,
            "details": {},
        })
        self.assertEqual(blk4["subject"], "Penny Red")
        self.assertEqual(blk4["additionalText"], "Block of 4")

    def test_existing_subject_strips_redundant_prefix_and_clears_pure_face_value(self):
        pure_fv, changes_fv = StampSanitizer.sanitize_item({
            "id": "subj_fv",
            "title": None,
            "subject": "1/2d",
            "countryName": "Great Britain",
            "issueYear": 1937,
            "faceValue": "½d",
            "details": {},
        })
        self.assertIsNone(pure_fv["subject"])
        self.assertTrue(changes_fv)

        prefixed, changes_pref = StampSanitizer.sanitize_item({
            "id": "subj_pref",
            "title": None,
            "subject": "Great Britain 1953 2½d Coronation",
            "countryName": "Great Britain",
            "issueYear": 1953,
            "faceValue": "2½d",
            "details": {"Series": "Coronation 1953"},
        })
        self.assertEqual(prefixed["subject"], "Coronation")
        self.assertTrue(changes_pref)

    def test_plugin_ipc_batch_mode_and_skips_coins(self):
        plugin_script = PLUGINS_DIR / "stamp_sanitizer_plugin.py"
        payload = {
            "items": [
                {
                    "id": "st_ipc_1",
                    "categoryName": "Stamps",
                    "title": "Fly Agaric - 10p",
                    "countryName": "Great Britain",
                    "issueYear": 1978,
                    "faceValue": "10p",
                    "details": {"Series": "Mushrooms", "Perforation": "14x14"},
                },
                {
                    "id": "coin_ipc_1",
                    "categoryName": "Coins",
                    "title": "1920 UK Half Crown",
                    "countryName": "Great Britain",
                    "issueYear": 1920,
                    "faceValue": "2/6",
                    "details": {},
                },
            ]
        }
        proc = subprocess.run(
            [sys.executable, str(plugin_script)],
            input=json.dumps(payload),
            text=True,
            capture_output=True,
            check=True,
        )
        res = json.loads(proc.stdout)
        self.assertTrue(res["success"])
        self.assertEqual(res["action"], "UPDATE_ITEMS")
        self.assertIn("st_ipc_1", res["bulkUpdates"])
        self.assertNotIn("coin_ipc_1", res["bulkUpdates"])
        upd = res["bulkUpdates"]["st_ipc_1"]
        self.assertEqual(upd["title"], "")
        self.assertEqual(upd["subject"], "Fly Agaric")
        self.assertEqual(upd["Perforation"], "14 × 14")

    def test_coin_sanitizer_plugin_ipc_skips_stamps(self):
        plugin_script = PLUGINS_DIR / "coin_sanitizer_plugin.py"
        payload = {
            "items": [
                {
                    "id": "st_ipc_skip",
                    "categoryName": "Stamps",
                    "title": "1940 Great Britain pennyd",
                    "countryName": "Great Britain",
                    "issueYear": 1940,
                    "faceValue": "1d",
                    "details": {},
                },
                {
                    "id": "coin_ipc_ok",
                    "categoryName": "Coins",
                    "title": "1940 Great Britain pennyd",
                    "denominationName": "pennyd",
                    "details": {},
                },
            ]
        }
        proc = subprocess.run(
            [sys.executable, str(plugin_script)],
            input=json.dumps(payload),
            text=True,
            capture_output=True,
            check=True,
        )
        res = json.loads(proc.stdout)
        self.assertTrue(res["success"])
        self.assertNotIn("st_ipc_skip", res["bulkUpdates"])
        self.assertIn("coin_ipc_ok", res["bulkUpdates"])

    def test_plugin_sqlite_hook_mode_updates_stamp_row(self):
        plugin_script = PLUGINS_DIR / "stamp_sanitizer_plugin.py"
        with tempfile.TemporaryDirectory() as tmpdir:
            db_path = Path(tmpdir) / "test_stamps.db"
            conn = sqlite3.connect(str(db_path))
            conn.execute("CREATE TABLE category_schema (id TEXT PRIMARY KEY, name TEXT)")
            conn.execute("CREATE TABLE country (id TEXT PRIMARY KEY, name TEXT)")
            conn.execute(
                """
                CREATE TABLE reference_item (
                    id TEXT PRIMARY KEY,
                    category_id TEXT,
                    country_id TEXT,
                    title TEXT,
                    subject TEXT,
                    issue_year INTEGER,
                    face_value TEXT,
                    additional_text TEXT,
                    details TEXT
                )
                """
            )
            conn.execute("INSERT INTO category_schema VALUES ('cat_stamps', 'Stamps')")
            conn.execute("INSERT INTO country VALUES ('cnt_gb', 'Great Britain')")
            conn.execute(
                """
                INSERT INTO reference_item VALUES (
                    'st_hook_1', 'cat_stamps', 'cnt_gb',
                    'Fly Agaric (Phosphor) MNH - 10p', NULL, 1978, '10p', NULL,
                    '{"Series": "Mushrooms", "Perforation": "comb 15 x 14"}'
                )
                """
            )
            conn.commit()
            conn.close()

            proc = subprocess.run(
                [sys.executable, str(plugin_script), "st_hook_1", str(db_path)],
                text=True,
                capture_output=True,
                check=True,
            )
            res = json.loads(proc.stdout)
            self.assertTrue(res["success"])

            conn = sqlite3.connect(str(db_path))
            row = conn.execute(
                "SELECT title, subject, additional_text, details FROM reference_item WHERE id = 'st_hook_1'"
            ).fetchone()
            conn.close()
            self.assertIsNone(row[0])
            self.assertEqual(row[1], "Fly Agaric")
            self.assertEqual(row[2], "Phosphor")
            details = json.loads(row[3])
            self.assertEqual(details["Perforation"], "Comb 15 × 14")

    def test_shilling_pence_vulgar_fraction_recovery_and_preservation(self):
        # Corrupted Unicode vulgar fractions under British shilling recover cleanly to slash notation
        gb794, changes = StampSanitizer.sanitize_item({
            "id": "gb_794",
            "title": None,
            "subject": "Concorde",
            "issueYear": 1969,
            "faceValue": "⅙",
            "faceValueNum": 2.0,
            "faceValueInscription": "⅙s",
            "denominationSymbol": "s",
            "denominationName": "s - British shilling",
            "details": {},
        })
        self.assertEqual(gb794["faceValue"], "1/6")
        self.assertEqual(gb794["faceValueNum"], 18.0)
        self.assertEqual(gb794["faceValueInscription"], "1/6")
        self.assertTrue(changes)

        # Other shilling/pence corrupted fractions also recover accurately
        for bad_fv, expected_fv, expected_pence in [
            ("⅙s", "1/6", 18.0),
            ("⅓", "1/3", 15.0),
            ("¼", "1/4", 16.0),
            ("¾", "3/4", 40.0),
            ("⅚", "5/6", 66.0),
        ]:
            cleaned, _ = StampSanitizer.sanitize_item({
                "id": f"sh_{expected_fv}",
                "issueYear": 1965,
                "faceValue": bad_fv,
                "faceValueNum": 1.0,
                "denominationSymbol": "s",
                "denominationName": "s - British shilling",
                "details": {},
            })
            self.assertEqual(cleaned["faceValue"], expected_fv)
            self.assertEqual(cleaned["faceValueNum"], expected_pence)

        # Valid shilling/pence slash values (1/4, 3/4, 1/2, 1/6, 1/3) must NOT be converted to Unicode fractions
        for valid_fv in ("1/2", "1/3", "1/4", "1/6", "3/4", "2/6"):
            out = StampSanitizer.normalize_face_value(
                valid_fv,
                denomination_symbol="s",
                denomination_name="s - British shilling",
            )
            self.assertEqual(out, valid_fv)

        # Penny fractions still convert to Unicode fractions as before
        self.assertEqual(
            StampSanitizer.normalize_face_value("1/2", denomination_symbol="d", denomination_name="d - British penny"),
            "½",
        )
        self.assertEqual(
            StampSanitizer.normalize_face_value("2 1/2d", denomination_symbol="d", denomination_name="d - British penny"),
            "2½d",
        )

    def test_plugin_ipc_and_hook_repair_shilling_vulgar_fraction(self):
        plugin_script = PLUGINS_DIR / "stamp_sanitizer_plugin.py"

        # 1. IPC batch mode emits face_value, face_value_num, and face_value_inscription
        payload = {
            "items": [
                {
                    "id": "gb_786",
                    "categoryName": "Stamps",
                    "issueYear": 1969,
                    "faceValue": "⅙",
                    "faceValueNum": 2.0,
                    "faceValueInscription": "⅙s",
                    "denominationSymbol": "s",
                    "denominationName": "s - British shilling",
                    "details": {},
                }
            ]
        }
        proc = subprocess.run(
            [sys.executable, str(plugin_script)],
            input=json.dumps(payload),
            text=True,
            capture_output=True,
            check=True,
        )
        res = json.loads(proc.stdout)
        self.assertTrue(res["success"])
        upd = res["bulkUpdates"]["gb_786"]
        self.assertEqual(upd["face_value"], "1/6")
        self.assertEqual(upd["face_value_num"], "18.0")
        self.assertEqual(upd["face_value_inscription"], "1/6")

        # 2. SQLite event hook mode repairs face_value, face_value_num, and face_value_inscription in DB
        with tempfile.TemporaryDirectory() as tmpdir:
            db_path = Path(tmpdir) / "test_shilling.db"
            conn = sqlite3.connect(str(db_path))
            conn.execute("CREATE TABLE category_schema (id TEXT PRIMARY KEY, name TEXT)")
            conn.execute("CREATE TABLE country (id TEXT PRIMARY KEY, name TEXT)")
            conn.execute("CREATE TABLE denomination (id TEXT PRIMARY KEY, name TEXT, symbol TEXT, display_name TEXT)")
            conn.execute(
                """
                CREATE TABLE reference_item (
                    id TEXT PRIMARY KEY,
                    category_id TEXT,
                    country_id TEXT,
                    denomination_id TEXT,
                    title TEXT,
                    subject TEXT,
                    issue_year INTEGER,
                    face_value TEXT,
                    face_value_num REAL,
                    face_value_inscription TEXT,
                    additional_text TEXT,
                    details TEXT
                )
                """
            )
            conn.execute("INSERT INTO category_schema VALUES ('cat_stamps', 'Stamps')")
            conn.execute("INSERT INTO country VALUES ('cnt_gb', 'Great Britain')")
            conn.execute("INSERT INTO denomination VALUES ('den_s', 's - British shilling', 's', 'shilling')")
            conn.execute(
                """
                INSERT INTO reference_item VALUES (
                    'gb_794', 'cat_stamps', 'cnt_gb', 'den_s',
                    NULL, 'Concorde', 1969, '⅙', 2.0, '⅙s', NULL, '{}'
                )
                """
            )
            conn.commit()
            conn.close()

            proc2 = subprocess.run(
                [sys.executable, str(plugin_script), "gb_794", str(db_path)],
                text=True,
                capture_output=True,
                check=True,
            )
            res2 = json.loads(proc2.stdout)
            self.assertTrue(res2["success"])

            conn = sqlite3.connect(str(db_path))
            row = conn.execute(
                "SELECT face_value, face_value_num, face_value_inscription FROM reference_item WHERE id = 'gb_794'"
            ).fetchone()
            conn.close()
            self.assertEqual(row[0], "1/6")
            self.assertEqual(row[1], 18.0)
            self.assertEqual(row[2], "1/6")


if __name__ == "__main__":
    unittest.main()
