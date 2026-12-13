#!/usr/bin/env python3
"""
Unit tests for CoinSanitizer engine.
"""

import unittest
from coin_sanitizer import CoinSanitizer


class TestCoinSanitizer(unittest.TestCase):

    def test_clean_text_hygiene(self):
        dirty = "  1902&#039;s &amp; Edward VII – Penny &quot;Specimen&quot;  "
        clean = CoinSanitizer.clean_text_hygiene(dirty)
        self.assertEqual(clean, "1902's & Edward VII - Penny \"Specimen\"")

    def test_fixes_pennyd_typo_in_title(self):
        item = {
            "id": "coin_1",
            "title": "1940 Great Britain pennyd",
            "denominationName": "pennyd",
        }
        cleaned, changes = CoinSanitizer.sanitize_item(item)
        self.assertIsNone(cleaned["title"])
        self.assertEqual(cleaned["denominationName"], "Penny")
        self.assertEqual(cleaned["faceValue"], "1d")
        self.assertEqual(cleaned["faceValueNum"], 1.0)
        self.assertEqual(cleaned["issueYear"], 1940)
        self.assertTrue(len(changes) > 0)

    def test_fixes_halfpennyd_typo(self):
        item = {
            "id": "coin_2",
            "title": "1920 UK halfpennyd uncirculated",
            "denominationName": "halfpennyd",
        }
        cleaned, changes = CoinSanitizer.sanitize_item(item)
        self.assertIsNone(cleaned["title"])
        self.assertEqual(cleaned["denominationName"], "Halfpenny")
        self.assertEqual(cleaned["faceValue"], "½d")
        self.assertEqual(cleaned["faceValueNum"], 0.5)
        self.assertEqual(cleaned["issueYear"], 1920)

    def test_fixes_two_and_six_pre_decimal(self):
        item = {
            "id": "coin_3",
            "title": "1937 George VI 2'6s silver Coronation",
            "denominationName": "",
        }
        cleaned, changes = CoinSanitizer.sanitize_item(item)
        self.assertIsNone(cleaned["title"])
        self.assertEqual(cleaned["additionalText"], "Coronation")
        self.assertEqual(cleaned["denominationName"], "Half Crown")
        self.assertEqual(cleaned["faceValue"], "2/6")
        self.assertEqual(cleaned["faceValueNum"], 30.0)

    def test_drupal_868_brasil_1000_reis(self):
        # Specific regression test for Drupal ID 868 (including Brasil -> Brazil)
        raw_drupal_item = {
            "drupal_nid": 868,
            "sku": "868",
            "title": "BRASIL 1000 REIS 1928 CIRC",
            "country": "BRASIL",
            "year": 1000,
            "issue_date": "1000",
            "issue_date_num": 10000101,
            "denomination": None,
        }
        cleaned, changes = CoinSanitizer.sanitize_item(raw_drupal_item)
        self.assertIsNone(cleaned["title"])
        self.assertEqual(cleaned["country"], "Brazil")
        self.assertEqual(cleaned["countryName"], "Brazil")
        self.assertEqual(cleaned["issueYear"], 1928)
        self.assertEqual(cleaned["year"], 1928)
        self.assertEqual(cleaned["issue_date"], "1928")
        self.assertEqual(cleaned["issue_date_num"], 19280101)
        self.assertEqual(cleaned["denomination"], "Reis")
        self.assertEqual(cleaned["denominationName"], "Reis")
        self.assertEqual(cleaned["faceValue"], "1000 Reis")
        self.assertEqual(cleaned["faceValueNum"], 1000.0)

    def test_brasil_to_brazil_sanitization(self):
        item = {
            "id": "br_1",
            "title": "Brasil 500 Reis 1901 Circulated",
            "countryName": "Brasil",
        }
        cleaned, changes = CoinSanitizer.sanitize_item(item)
        self.assertIsNone(cleaned["title"])
        self.assertEqual(cleaned["countryName"], "Brazil")
        self.assertEqual(cleaned["denominationName"], "Reis")
        self.assertEqual(cleaned["faceValue"], "500 Reis")
        self.assertEqual(cleaned["faceValueNum"], 500.0)
        self.assertEqual(cleaned["issueYear"], 1901)

    def test_commemorative_title_preserved(self):
        item = {
            "title": "UNITED KINGDOM 50 PENCE 1994 D-DAY 50TH ANNIVERSARY CIRC",
            "countryName": "United Kingdom",
            "issueYear": 1994,
        }
        cleaned, changes = CoinSanitizer.sanitize_item(item)
        self.assertIsNone(cleaned["title"])
        self.assertIn("D-DAY 50TH ANNIVERSARY", cleaned["additionalText"])

    def test_world_coins_denomination_and_year(self):
        # 1. 2000 Reis 1939
        it1 = {"title": "BRASIL 2000 REIS 1939 ABFINE", "year": 2000}
        c1, _ = CoinSanitizer.sanitize_item(it1)
        self.assertEqual(c1["issueYear"], 1939)
        self.assertEqual(c1["denominationName"], "Reis")
        self.assertEqual(c1["faceValue"], "2000 Reis")

        # 2. Saudi Arabia with Hijri and Gregorian year in parentheses
        it2 = {"title": "SAUDI ARABIA 4 GHIRSH 1376 (1956)", "year": 1376}
        c2, _ = CoinSanitizer.sanitize_item(it2)
        self.assertEqual(c2["issueYear"], 1956)
        self.assertEqual(c2["denominationName"], "Ghirsh")
        self.assertEqual(c2["faceValue"], "4 Ghirsh")

        # 3. Turkey 1000 Lira
        it3 = {"title": "TURKEY 1000 LIRA 1991 ABVFINE", "year": 1000}
        c3, _ = CoinSanitizer.sanitize_item(it3)
        self.assertEqual(c3["issueYear"], 1991)
        self.assertEqual(c3["denominationName"], "Lira")
        self.assertEqual(c3["faceValue"], "1000 Lira")

        # 4. Decimal British Coin (50 Pence)
        it4 = {"title": "FIFTY PENCE 2000 CIRC"}
        c4, _ = CoinSanitizer.sanitize_item(it4)
        self.assertEqual(c4["issueYear"], 2000)
        self.assertEqual(c4["denominationName"], "Fifty Pence")
        self.assertEqual(c4["faceValue"], "50p")
        self.assertEqual(c4["faceValueNum"], 50.0)

        # 5. Word denomination (Ten Dinars)
        it5 = {"title": "IRAN TEN  DINARS 1318 (1939)"}
        c5, _ = CoinSanitizer.sanitize_item(it5)
        self.assertEqual(c5["issueYear"], 1939)
        self.assertEqual(c5["denominationName"], "Dinars")
        self.assertEqual(c5["faceValue"], "10 Dinars")

    def test_algeria_angola_argentina_aruba_sanitization(self):
        # 1. Algeria 100 Francs 1950 NCIRC -> strips NCIRC, suppresses redundant title to None
        algeria = {
            "drupal_nid": 3355,
            "title": "ALGERIA 100 FRANCS 1950 NCIRC",
            "country": "ALGERIA",
            "denomination": "Francs",
            "year": 1950,
        }
        c_alg, changes_alg = CoinSanitizer.sanitize_item(algeria)
        self.assertIsNone(c_alg["title"])
        self.assertEqual(c_alg["country"], "Algeria")
        self.assertEqual(c_alg["face_value"], "100 Francs")
        self.assertEqual(c_alg["face_value_num"], 100.0)

        # 2. Angola Five Kwanzas 1977 NUNC -> infers Kwanzas, strips NUNC, suppresses redundant title to None
        angola = {
            "drupal_nid": 3671,
            "title": "ANGOLA FIVE KWANZAS 1977 NUNC",
            "country": "ANGOLA",
            "denomination": None,
            "year": 1977,
        }
        c_ang, changes_ang = CoinSanitizer.sanitize_item(angola)
        self.assertIsNone(c_ang["title"])
        self.assertEqual(c_ang["country"], "Angola")
        self.assertEqual(c_ang["denomination"], "Kwanzas")
        self.assertEqual(c_ang["face_value"], "5 Kwanzas")
        self.assertEqual(c_ang["face_value_num"], 5.0)

        # 3. Argentina 2 Centavos 1893 -> suppresses redundant title to None
        argentina = {
            "drupal_nid": 4317,
            "title": "ARGENTINA TWO CENTAVOS 1893 NCIRC",
            "country": "ARGENTINA",
            "denomination": "Centavos",
            "year": 1893,
        }
        c_arg, changes_arg = CoinSanitizer.sanitize_item(argentina)
        self.assertIsNone(c_arg["title"])
        self.assertEqual(c_arg["country"], "Argentina")
        self.assertEqual(c_arg["face_value"], "2 Centavos")
        self.assertEqual(c_arg["face_value_num"], 2.0)

        # 4. Aruba 50 Cents 1994 -> suppresses redundant title to None
        aruba = {
            "drupal_nid": 4902,
            "title": "ARUBA FIFTY CENTS 1994 VFP",
            "country": "ARUBA",
            "denomination": "Cents",
            "year": 1994,
        }
        c_aru, changes_aru = CoinSanitizer.sanitize_item(aruba)
        self.assertIsNone(c_aru["title"])
        self.assertEqual(c_aru["country"], "Aruba")
        self.assertEqual(c_aru["face_value"], "50 Cents")
        self.assertEqual(c_aru["face_value_num"], 50.0)

        # 5. Algeria Half Dinar 1992 UNC (Drupal 3403) -> 1/2 Dinar, 0.5, None title
        dinar_half = {
            "drupal_nid": 3403,
            "title": "ALGERIA HALF DINAR 1992 UNC",
            "country": "ALGERIA",
            "denomination": "Dinar",
            "year": 1992,
        }
        c_dh, changes_dh = CoinSanitizer.sanitize_item(dinar_half)
        self.assertIsNone(c_dh["title"])
        self.assertEqual(c_dh["country"], "Algeria")
        self.assertEqual(c_dh["denomination"], "Dinar")
        self.assertEqual(c_dh["face_value"], "½ Dinar")
        self.assertEqual(c_dh["face_value_num"], 0.5)

        # 6. Argentine 2 Centavos 1893 (Drupal 6700) -> 2 Centavos, None title
        argentine = {
            "drupal_nid": 6700,
            "title": "ARGENTINE TWO CENTAVOS 1893",
            "country": "ARGENTINA",
            "denomination": "Centavos",
            "year": 1893,
        }
        c_arge, changes_arge = CoinSanitizer.sanitize_item(argentine)
        self.assertIsNone(c_arge["title"])
        self.assertEqual(c_arge["country"], "Argentina")
        self.assertEqual(c_arge["face_value"], "2 Centavos")
        self.assertEqual(c_arge["face_value_num"], 2.0)

    def test_australia_halfpence_and_penny_sanitization(self):
        # Australia Halfpence 1932 WORN (Drupal 2314)
        c_hp, _ = CoinSanitizer.sanitize_item({
            "drupal_nid": 2314,
            "title": "AUSTRALIA HALFPENCE 1932 WORN",
            "country": "AUSTRALIA",
            "year": 1932,
        })
        self.assertIsNone(c_hp["title"])
        self.assertEqual(c_hp["country"], "Australia")
        self.assertEqual(c_hp["denomination"], "Halfpenny")
        self.assertEqual(c_hp["face_value"], "½d")
        self.assertEqual(c_hp["face_value_num"], 0.5)

        # Australia 1 Penny 1941 NFINE (Drupal 569)
        c_p41, _ = CoinSanitizer.sanitize_item({
            "drupal_nid": 569,
            "title": "AUSTRALIA ONE PENNY 1941 NFINE",
            "country": "AUSTRALIA",
            "denomination": "Penny",
            "year": 1941,
        })
        self.assertIsNone(c_p41["title"])

    def test_misspelled_denomination_words_and_additional_text_handling(self):
        # 1. GREEK TWO DRACMAI 1959 CIRC -> Greece, 2 Drachmai, year 1959, None title
        greek_item = {
            "drupal_nid": 1700,
            "title": "GREEK TWO DRACMAI 1959 CIRC",
            "country": "GREECE",
            "denomination": None,
            "year": None,
        }
        c_gr, _ = CoinSanitizer.sanitize_item(greek_item)
        self.assertEqual(c_gr["country"], "Greece")
        self.assertEqual(c_gr["denomination"], "Drachmai")
        self.assertEqual(c_gr["face_value"], "2 Drachmai")
        self.assertEqual(c_gr["year"], 1959)
        self.assertIsNone(c_gr["title"])

        # 2. GREECE TWO DRACMAI 1966 -> Greece, 2 Drachmai, year 1966
        greek_66 = {
            "drupal_nid": 10142,
            "title": "GREECE TWO DRACMAI 1966",
            "country": "GREECE",
            "denomination": None,
            "year": 1966,
        }
        c_66, _ = CoinSanitizer.sanitize_item(greek_66)
        self.assertEqual(c_66["denomination"], "Drachmai")
        self.assertEqual(c_66["face_value"], "2 Drachmai")
        self.assertIsNone(c_66["title"])

        # 3. INDIA TWELTH ANNA 1906 -> India, 1/12 Anna, year 1906
        india_item = {
            "drupal_nid": 2001,
            "title": "INDIA TWELTH ANNA 1906",
            "country": "INDIA",
            "denomination": None,
            "year": None,
        }
        c_in, _ = CoinSanitizer.sanitize_item(india_item)
        self.assertEqual(c_in["country"], "India")
        self.assertEqual(c_in["denomination"], "Anna")
        self.assertEqual(c_in["face_value"], "1/12 Anna")
        self.assertEqual(c_in["year"], 1906)
        self.assertIsNone(c_in["title"])

        # 4. POLAND FIFTY GROZSY 1923 -> Poland, 50 Groszy, year 1923
        poland_item = {
            "drupal_nid": 2002,
            "title": "POLAND FIFTY GROZSY 1923",
            "country": "POLAND",
            "denomination": None,
            "year": None,
        }
        c_pl, _ = CoinSanitizer.sanitize_item(poland_item)
        self.assertEqual(c_pl["country"], "Poland")
        self.assertEqual(c_pl["denomination"], "Groszy")
        self.assertEqual(c_pl["face_value"], "50 Groszy")
        self.assertEqual(c_pl["year"], 1923)
        self.assertIsNone(c_pl["title"])

        # Australia 1 Penny 1948 GFPLUS
        c_p48, _ = CoinSanitizer.sanitize_item({
            "title": "AUSTRALIA ONE PENNY 1948 GFPLUS",
            "country": "AUSTRALIA",
            "year": 1948,
        })
        self.assertIsNone(c_p48["title"])
        self.assertEqual(c_p48.get("faceValue") or c_p48.get("face_value"), "1d")

    def test_condition_grades_nice_cir_and_gfplus(self):
        # Cyprus 2 Cents 1983 with NICE CIR
        c_cyp, _ = CoinSanitizer.sanitize_item({
            "title": "CYPRUS TWO CENT 1983 NICE CIR",
            "country": "CYPRUS",
            "year": 1983,
        })
        self.assertIsNone(c_cyp["title"])
        self.assertEqual(c_cyp.get("faceValue") or c_cyp.get("face_value"), "2 Cents")
        self.assertEqual(c_cyp.get("faceValueNum") or c_cyp.get("face_value_num"), 2.0)

    def test_bahamas_fifteen_cents(self):
        c_bah, _ = CoinSanitizer.sanitize_item({
            "title": "BAHAMAS FIFTEEN CENTS 1969",
            "country": "BAHAMAS",
            "year": 1969,
        })
        self.assertIsNone(c_bah["title"])
        self.assertEqual(c_bah.get("country") or c_bah.get("countryName"), "Bahamas")
        self.assertEqual(c_bah.get("denomination") or c_bah.get("denominationName"), "Cents")
        self.assertEqual(c_bah.get("faceValue") or c_bah.get("face_value"), "15 Cents")
        self.assertEqual(c_bah.get("faceValueNum") or c_bah.get("face_value_num"), 15.0)

    def test_bermuda_c_cent_abbreviation(self):
        c_ber, _ = CoinSanitizer.sanitize_item({
            "drupal_nid": 26727,
            "title": "BERMUDA 25C 1973 CIRC",
            "country": "BERMUDA",
            "year": 1973,
        })
        self.assertIsNone(c_ber["title"])
        self.assertEqual(c_ber["country"], "Bermuda")
        self.assertEqual(c_ber["denomination"], "Cents")
        self.assertEqual(c_ber["face_value"], "25 Cents")
        self.assertEqual(c_ber["face_value_num"], 25.0)

    def test_belgium_parenthesized_titles(self):
        # BELGIUM (BELGIQUE)
        c1, _ = CoinSanitizer.sanitize_item({
            "title": "BELGIUM (BELGIQUE) ONE FRANC 1967 NICE CIRC",
            "country": "BELGIUM",
            "year": 1967,
        })
        self.assertIsNone(c1["title"])
        self.assertEqual(c1.get("country") or c1.get("countryName"), "Belgium")
        self.assertEqual(c1.get("faceValue") or c1.get("face_value"), "1 Franc")

        # BELGIUM (BELGIE)
        c2, _ = CoinSanitizer.sanitize_item({
            "title": "BELGIUM (BELGIE) ONE FRANC 1963 GFPLUS",
            "country": "BELGIUM",
            "year": 1963,
        })
        self.assertIsNone(c2["title"])
        self.assertEqual(c2.get("country") or c2.get("countryName"), "Belgium")
        self.assertEqual(c2.get("faceValue") or c2.get("face_value"), "1 Franc")

        # BELGIUM (BELGES) with no space before year
        c3, _ = CoinSanitizer.sanitize_item({
            "title": "BELGIUM (BELGES) ONE CENTIME1902 NFINE",
            "country": "BELGIUM",
            "year": 1902,
        })
        self.assertIsNone(c3["title"])
        self.assertEqual(c3.get("country") or c3.get("countryName"), "Belgium")
        self.assertEqual(c3.get("faceValue") or c3.get("face_value"), "1 Centime")

    def test_vulgar_fractions_normalization(self):
        # 1/2 vulgar fraction: ½
        dirty = "ALGERIA ½ DINAR 1992 UNC"
        clean = CoinSanitizer.clean_text_hygiene(dirty)
        self.assertEqual(clean, "ALGERIA 1/2 DINAR 1992 UNC")

        c, _ = CoinSanitizer.sanitize_item({
            "title": dirty,
            "country": "ALGERIA",
            "year": 1992,
        })
        self.assertIsNone(c["title"])
        self.assertEqual(c.get("faceValue") or c.get("face_value"), "½ Dinar")
        self.assertEqual(c.get("faceValueNum") or c.get("face_value_num"), 0.5)

    def test_recent_user_edge_cases(self):
        # 1. Brazil 100 Reiss
        c1, _ = CoinSanitizer.sanitize_item({
            "title": "BRAZIL 100 REISS 1883 NICE CIRC",
            "country": "Brazil",
            "year": 1883,
        })
        self.assertIsNone(c1["title"])
        self.assertEqual(c1.get("denomination") or c1.get("denominationName"), "Reis")
        self.assertEqual(c1.get("faceValue") or c1.get("face_value"), "100 Reis")
        self.assertEqual(c1.get("faceValueNum") or c1.get("face_value_num"), 100.0)

        # 2. British West Africa Tenth Penny
        c2, _ = CoinSanitizer.sanitize_item({
            "title": "BRITISH WEST AFRICA TENTH PENNY 1928 VFPLUS",
            "country": "BRITISH WEST AFRICA",
            "year": 1928,
        })
        self.assertIsNone(c2["title"])
        self.assertEqual(c2.get("denomination") or c2.get("denominationName"), "One Tenth Penny")
        self.assertEqual(c2.get("faceValue") or c2.get("face_value"), "1/10d")
        self.assertEqual(c2.get("faceValueNum") or c2.get("face_value_num"), 0.1)

        # 3. Central African States Fifty Frabcs
        c3, _ = CoinSanitizer.sanitize_item({
            "title": "CENTRAL AFRICAN STATES FIFTY FRABCS 1996 VFINE",
            "country": "CENTRAL AFRICAN STATES",
            "year": 1996,
        })
        self.assertIsNone(c3["title"])
        self.assertEqual(c3.get("denomination") or c3.get("denominationName"), "Francs")
        self.assertEqual(c3.get("faceValue") or c3.get("face_value"), "50 Francs")
        self.assertEqual(c3.get("faceValueNum") or c3.get("face_value_num"), 50.0)

        # 4. China 2 Fen (China Peoples Rep)
        c4, _ = CoinSanitizer.sanitize_item({
            "title": "CHINA TWO FEN 1987 UNC",
            "country": "CHINA PEOPLES REP",
            "year": 1987,
        })
        self.assertIsNone(c4["title"])
        self.assertEqual(c4.get("denomination") or c4.get("denominationName"), "Fen")
        self.assertEqual(c4.get("faceValue") or c4.get("face_value"), "2 Fen")
        self.assertEqual(c4.get("faceValueNum") or c4.get("face_value_num"), 2.0)

        # 5. Congo Democratic Republic Ten Sengis
        c5, _ = CoinSanitizer.sanitize_item({
            "title": "CONGO DEMOCRATIC REPUBLIC TEN SENGIS 1967 UNC",
            "country": "CONGO DEMOCRATIC REPUBLIC",
            "year": 1967,
        })
        self.assertIsNone(c5["title"])
        self.assertEqual(c5.get("denomination") or c5.get("denominationName"), "Sengis")
        self.assertEqual(c5.get("faceValue") or c5.get("face_value"), "10 Sengis")
        self.assertEqual(c5.get("faceValueNum") or c5.get("face_value_num"), 10.0)

        # 6. Caracao Two & 1/2 Cents / Curacao Two & Half Cents
        c6, _ = CoinSanitizer.sanitize_item({
            "title": "CARACAO TWO & 1/2 CENTS 1948",
            "country": "CARACAO",
            "year": 1948,
        })
        self.assertIsNone(c6["title"])
        self.assertEqual(c6.get("country") or c6.get("countryName"), "Curacao")
        self.assertEqual(c6.get("denomination") or c6.get("denominationName"), "Cents")
        self.assertEqual(c6.get("faceValue") or c6.get("face_value"), "2½ Cents")
        self.assertEqual(c6.get("faceValueNum") or c6.get("face_value_num"), 2.5)

        c7, _ = CoinSanitizer.sanitize_item({
            "title": "CURACAO  TWO & HALF CENTS 1948",
            "country": "CURACAO",
            "year": 1948,
        })
        self.assertIsNone(c7["title"])
        self.assertEqual(c7.get("country") or c7.get("countryName"), "Curacao")
        self.assertEqual(c7.get("faceValue") or c7.get("face_value"), "2½ Cents")
        self.assertEqual(c7.get("faceValueNum") or c7.get("face_value_num"), 2.5)

    def test_idempotent_on_already_clean_item(self):
        clean_item = {
            "id": "coin_clean",
            "countryName": "Great Britain",
            "title": None,
            "denominationName": "Crown",
            "faceValue": "5/-",
            "faceValueNum": 60.0,
            "issueYear": 1953,
        }
        cleaned, changes = CoinSanitizer.sanitize_item(clean_item)
        self.assertEqual(clean_item, cleaned)
        self.assertEqual(changes, [])

    def test_batch_sanitization(self):
        items = [
            {"id": "1", "title": "1910 pennyd"},
            {"id": "2", "countryName": "Great Britain", "title": None, "denominationName": "Crown", "faceValue": "5/-", "faceValueNum": 60.0, "issueYear": 1953},
        ]
        cleaned_items, stats = CoinSanitizer.sanitize_batch(items)
        self.assertEqual(stats["total_items"], 2)
        self.assertEqual(stats["modified_items"], 1)
        self.assertEqual(cleaned_items[0]["denominationName"], "Penny")

    def test_eliminates_coin_sets_cased_items_country_and_maps_to_section(self):
        item = {
            "drupal_nid": 11824,
            "sku": "11824",
            "title": "GB 1965 YEAR SET VFPLUS",
            "country": "COIN SETS / CASED ITEMS",
            "year": 1965,
        }
        cleaned, changes = CoinSanitizer.sanitize_item(item)
        self.assertEqual(cleaned["country"], "Great Britain")
        self.assertEqual(cleaned["section_name"], "Proof & Mint Sets")
        self.assertNotIn("COIN SETS", cleaned["country"])

    def test_eliminates_bulk_lots_country_and_flags_lot(self):
        item = {
            "drupal_nid": 36688,
            "sku": "36688",
            "title": "ELIZ 1964S SHILLINGS X 20 EFPLUS",
            "country": "BULK LOTS",
            "year": 1964,
        }
        cleaned, changes = CoinSanitizer.sanitize_item(item)
        self.assertEqual(cleaned["country"], "Great Britain")
        self.assertEqual(cleaned["section_name"], "Bulk Lots & Accumulations")
        self.assertTrue(cleaned["is_lot"])
        self.assertEqual(cleaned["lot_count"], 20)

    def test_mixed_world_bulk_lot_sets_country_to_none(self):
        item = {
            "drupal_nid": 99999,
            "sku": "99999",
            "title": "ACCUMULATION OF 100 MIXED WORLD COINS",
            "country": "BULK COLLECTIONS",
            "year": None,
        }
        cleaned, changes = CoinSanitizer.sanitize_item(item)
        self.assertIsNone(cleaned["country"])
        self.assertTrue(cleaned["is_lot"])
        self.assertEqual(cleaned["lot_count"], 100)

    def test_title_nulling_for_mintmarks_dual_dates_and_unspaced_years(self):
        # 1. Afghanistan with parenthesized Solar Hijri year
        afghan = {
            "title": "AFGHANISTAN 25 PUL 1952 (1331)",
            "country": "Afghanistan",
            "year": 1952,
            "face_value": "25 Pul",
        }
        c_afg, _ = CoinSanitizer.sanitize_item(afghan)
        self.assertIsNone(c_afg["title"], "Afghanistan dual-date title must be nulled")

        # 2. Austria with attached mintmark A
        austria_a = {
            "title": "AUSTRIA 1 KREUZER 1851A",
            "country": "Austria",
            "year": 1851,
            "face_value": "1 Kreuzer",
        }
        c_at, _ = CoinSanitizer.sanitize_item(austria_a)
        self.assertIsNone(c_at["title"], "Austria 1851A title must be nulled")

        # 3. Austria fractional 5/10 Kreuzer
        austria_frac = {
            "title": "AUSTRIA 5/10 KREUZER 1885",
            "country": "Austria",
            "year": 1885,
            "face_value": "5/10 Kreuzer",
            "face_value_num": 0.5,
        }
        c_at510, _ = CoinSanitizer.sanitize_item(austria_frac)
        self.assertIsNone(c_at510["title"], "Austria 5/10 Kreuzer title must be nulled")

        # 4. British West Africa with attached mintmark H
        bwa = {
            "title": "BRITISH WEST AFRICA HALFPENNY 1937H",
            "country": "British West Africa",
            "year": 1937,
            "face_value": "Halfpenny",
        }
        c_bwa, _ = CoinSanitizer.sanitize_item(bwa)
        self.assertIsNone(c_bwa["title"], "British West Africa 1937H title must be nulled")

        # 5. Cameroun French spelling
        cameroon = {
            "title": "CAMEROUN 100 FRANCS 1968",
            "country": "Cameroon",
            "year": 1968,
            "face_value": "100 Francs",
        }
        c_cam, _ = CoinSanitizer.sanitize_item(cameroon)
        self.assertIsNone(c_cam["title"], "Cameroun title must be nulled")

        # 6. Cayman Islands canonicalization
        cayman = {
            "title": "CAYMEN ISLANDS 1 DOLLAR 1974",
            "country": "CAYMEN ISLANDS",
            "year": 1974,
            "face_value": "1 Dollar",
        }
        c_cay, _ = CoinSanitizer.sanitize_item(cayman)
        self.assertEqual(c_cay["country"], "Cayman Islands")
        self.assertIsNone(c_cay["title"], "Cayman Islands title must be nulled")

        # 7. Ceylon unspaced CENTS1912H
        ceylon = {
            "title": "CEYLON FIVE CENTS1912H",
            "country": "Ceylon",
            "year": 1912,
            "face_value": "5 Cents",
        }
        c_cey, _ = CoinSanitizer.sanitize_item(ceylon)
        self.assertEqual(c_cey["country"], "Ceylon")
        self.assertIsNone(c_cey["title"], "Ceylon unspaced CENTS1912H title must be nulled")

        # 8. Colombia 1912H
        colombia = {
            "title": "COLOMBIA 5 PESO 1912H",
            "country": "Colombia",
            "year": 1912,
            "face_value": "5 Pesos",
        }
        c_col, _ = CoinSanitizer.sanitize_item(colombia)
        self.assertIsNone(c_col["title"], "Colombia 1912H title must be nulled")

        # 9. Congo Demorcratic Republic typo correction
        congo = {
            "title": "CONGO DEMORCRATIC REPUBLIC 10 MAKUTA 1970",
            "country": "CONGO DEMORCRATIC REPUBLIC",
            "year": 1970,
            "face_value": "10 Makuta",
        }
        c_congo, _ = CoinSanitizer.sanitize_item(congo)
        self.assertEqual(c_congo["country"], "Congo Democratic Republic")
        self.assertIsNone(c_congo["title"], "Congo Demorcratic Republic title must be nulled")

        # 10. 20 Halera Czechoslovak denomination
        halera = {
            "title": "20 HALERA 1925",
            "country": "Czechoslovakia",
            "year": 1925,
            "face_value": "20 Haleru",
        }
        c_hal, _ = CoinSanitizer.sanitize_item(halera)
        self.assertIsNone(c_hal["title"], "20 Halera title must be nulled")

        # 11. Czech Socialist Republic
        csr = {
            "title": "CZECH SOCIALIST REPUBLIC 10 HALERU 1975",
            "country": "Czech Republic",
            "year": 1975,
            "face_value": "10 Haleru",
        }
        c_csr, _ = CoinSanitizer.sanitize_item(csr)
        self.assertIsNone(c_csr["title"], "Czech Socialist Republic title must be nulled")

        # 12. Denmark Danish mint master / engraver initials HCN Gj
        denmark = {
            "title": "DENMARK 1 ORE 1925 HCN Gj",
            "country": "Denmark",
            "year": 1925,
            "face_value": "1 Ore",
        }
        c_dk, _ = CoinSanitizer.sanitize_item(denmark)
        self.assertIsNone(c_dk["title"], "Denmark HCN Gj title must be nulled")

        # 13. Dominica distinct from Dominican Republic
        dom = {
            "title": "DOMINICA 1 CENT 1978",
            "country": "DOMINICA",
            "year": 1978,
            "face_value": "1 Cent",
        }
        c_dom, _ = CoinSanitizer.sanitize_item(dom)
        self.assertEqual(c_dom["country"], "Dominica")
        self.assertIsNone(c_dom["title"])

        # 14. Dominican Rep.1 Peso unspaced period and abbreviation
        dom_rep = {
            "title": "DOMINICAN REP.1 PESO 1974",
            "country": "DOMINICAN REPUBLIC",
            "year": 1974,
            "face_value": "1 Peso",
        }
        c_dr, _ = CoinSanitizer.sanitize_item(dom_rep)
        self.assertEqual(c_dr["country"], "Dominican Republic")
        self.assertIsNone(c_dr["title"], "Dominican Rep.1 Peso title must be nulled")

        # 15. East Africa
        ea = {
            "title": "EAST AFRICA 10 CENTS 1936",
            "country": "East Africa",
            "year": 1936,
            "face_value": "10 Cents",
        }
        c_ea, _ = CoinSanitizer.sanitize_item(ea)
        self.assertIsNone(c_ea["title"], "East Africa title must be nulled")

        # 16. British Caribbean Territories in East Caribbean Territories
        bct_in_ect = {
            "title": "BRITISH CARIBBEAN TERRITORIES 25 CENTS 1957",
            "country": "East Caribbean Territories",
            "year": 1957,
            "face_value": "25 Cents",
        }
        c_bct, _ = CoinSanitizer.sanitize_item(bct_in_ect)
        self.assertIsNone(c_bct["title"], "BCT in East Caribbean Territories title must be nulled")

        # 17. East Germany / DDR Pfennig
        eg = {
            "title": "EAST GERMANY 1 PFENNIG 1968",
            "country": "EAST GERMANY",
            "year": 1968,
            "face_value": "1 Pfennig",
        }
        c_eg, _ = CoinSanitizer.sanitize_item(eg)
        self.assertEqual(c_eg["country"], "East Germany")
        self.assertIsNone(c_eg["title"], "East Germany Pfennig title must be nulled")

        ddr = {
            "title": "DDR 1 PFENNIG 1968",
            "country": "EAST GERMANY",
            "year": 1968,
            "face_value": "1 Pfennig",
        }
        c_ddr, _ = CoinSanitizer.sanitize_item(ddr)
        self.assertIsNone(c_ddr["title"], "DDR Pfennig title must be nulled")

        # 18. East India Co. and Egypt Qirsh dual date
        eic = {
            "title": "EAST INDIA CO. 1/4 ANNA 1835",
            "country": "EAST INDIA CO.",
            "year": 1835,
            "face_value": "1/4 Anna",
        }
        c_eic, _ = CoinSanitizer.sanitize_item(eic)
        self.assertEqual(c_eic["country"], "India")
        self.assertIsNone(c_eic["title"], "East India Co. title must be nulled")

        egypt_qirsh = {
            "title": "EGYPT 10 QIRSH 1984/1404",
            "country": "EGYPT",
            "year": 1984,
            "face_value": "10 Qirsh",
        }
        c_eq, _ = CoinSanitizer.sanitize_item(egypt_qirsh)
        self.assertEqual(c_eq["country"], "Egypt")
        self.assertIsNone(c_eq["title"], "Egypt Qirsh dual date title must be nulled")

        # 19. Ethiopia strike dates / dual date ranges (1944/1975, 1944/75, 1944 (1975))
        eth = {
            "title": "ETHIOPIA 25 CENTS 1944/1975",
            "country": "Ethiopia",
            "year": 1944,
            "face_value": "25 Cents",
        }
        c_eth, _ = CoinSanitizer.sanitize_item(eth)
        self.assertEqual(c_eth["country"], "Ethiopia")
        self.assertEqual(c_eth["year"], 1944)
        self.assertIsNone(c_eth["title"], "Ethiopia 1944/1975 title must be nulled")

        eth_restrike = {
            "title": "ETHIOPIA 50 CENTS 1944 (1975)",
            "country": "Ethiopia",
            "year": 1944,
            "face_value": "50 Cents",
        }
        c_eth_r, _ = CoinSanitizer.sanitize_item(eth_restrike)
        self.assertEqual(c_eth_r["year"], 1944)
        self.assertIsNone(c_eth_r["title"], "Ethiopia 1944 (1975) title must be nulled")

        # 20. Falklands and Falkland Islands canonicalization and title nulling
        falk_short = {
            "title": "FALKLANDS 50 PENCE 1982",
            "country": "FALKLANDS",
            "year": 1982,
            "face_value": "50 Pence",
        }
        c_fs, _ = CoinSanitizer.sanitize_item(falk_short)
        self.assertEqual(c_fs["country"], "Falkland Islands")
        self.assertIsNone(c_fs["title"], "Falklands 50 Pence title must be nulled")

        falk_cross = {
            "title": "FALKLANDS 50 PENCE 1982",
            "country": "Falkland Islands",
            "year": 1982,
            "face_value": "50 Pence",
        }
        c_fc, _ = CoinSanitizer.sanitize_item(falk_cross)
        self.assertEqual(c_fc["country"], "Falkland Islands")
        self.assertIsNone(c_fc["title"], "Falklands title under Falkland Islands country must be nulled")

        # 21. Fiji Penny 1942S attached mintmark year extraction and title nulling
        fiji = {
            "title": "FIJI PENNY 1942S",
            "country": "FIJI",
        }
        c_fj, _ = CoinSanitizer.sanitize_item(fiji)
        self.assertEqual(c_fj["country"], "Fiji")
        self.assertEqual(c_fj.get("issueYear"), 1942)
        self.assertIsNone(c_fj["title"], "Fiji Penny 1942S title must be nulled")

        # 22. Polynesia canonicalization to French Polynesia and French entities
        poly = {
            "title": "POLYNESIA 50 FRANCS 1975",
            "country": "POLYNESIA",
            "year": 1975,
            "face_value": "50 Francs",
        }
        c_poly, _ = CoinSanitizer.sanitize_item(poly)
        self.assertEqual(c_poly["country"], "French Polynesia")
        self.assertIsNone(c_poly["title"], "Polynesia title must be nulled")

        fwa = {
            "title": "FRENCH WEST AFRICA 5 FRANCS 1956",
            "country": "FRENCH WEST AFRICA",
            "year": 1956,
            "face_value": "5 Francs",
        }
        c_fwa, _ = CoinSanitizer.sanitize_item(fwa)
        self.assertEqual(c_fwa["country"], "French West Africa")
        self.assertIsNone(c_fwa["title"], "French West Africa title must be nulled")

        # 23. German States / German Empire / Federal Republic Pfennig
        gs = {
            "title": "GERMAN STATES 1 PFENNIG 1850",
            "country": "GERMANY",
            "year": 1850,
            "face_value": "1 Pfennig",
        }
        c_gs, _ = CoinSanitizer.sanitize_item(gs)
        self.assertEqual(c_gs["country"], "Germany")
        self.assertIsNone(c_gs["title"], "German States 1 Pfennig title must be nulled")

        ge = {
            "title": "GERMAN EMPIRE 1 PFENNIG 1890",
            "country": "GERMAN EMPIRE",
            "year": 1890,
            "face_value": "1 Pfennig",
        }
        c_ge, _ = CoinSanitizer.sanitize_item(ge)
        self.assertEqual(c_ge["country"], "Germany")
        self.assertIsNone(c_ge["title"], "German Empire 1 Pfennig title must be nulled")

        # 24. British Monarch reign titles (George V, George VI, Victoria, Edward VII)
        gv = {
            "title": "GEORGE V PENNY 1921",
            "country": "Great Britain",
            "year": 1921,
            "face_value": "1d",
        }
        c_gv, _ = CoinSanitizer.sanitize_item(gv)
        self.assertEqual(c_gv["country"], "Great Britain")
        self.assertIsNone(c_gv["title"], "George V Penny title must be nulled")

        gvi = {
            "title": "GEORGE VI HALFPENNY 1947",
            "country": "Great Britain",
            "year": 1947,
            "face_value": "1/2d",
        }
        c_gvi, _ = CoinSanitizer.sanitize_item(gvi)
        self.assertIsNone(c_gvi["title"], "George VI Halfpenny title must be nulled")

        # 25. Greece 10 Lepta with two-letter mintmark 1869BB
        greece_bb = {
            "title": "GREECE 10 LEPTA 1869BB",
            "country": "GREECE",
            "year": 1869,
            "face_value": "10 Lepta",
        }
        c_gr, _ = CoinSanitizer.sanitize_item(greece_bb)
        self.assertEqual(c_gr["country"], "Greece")
        self.assertIsNone(c_gr["title"], "Greece 10 Lepta 1869BB title must be nulled")

        # 26. Guernsey 8 Doubles under Channel Islands
        guern = {
            "title": "GUERNSEY 8 DOUBLES 1918",
            "country": "CHANNEL ISLANDS",
            "year": 1918,
            "face_value": "8 Doubles",
        }
        c_gn, _ = CoinSanitizer.sanitize_item(guern)
        self.assertEqual(c_gn["country"], "Guernsey")
        self.assertIsNone(c_gn["title"], "Guernsey 8 Doubles title must be nulled")

        # 27. British Honduras -> Honduras
        bh = {
            "title": "BRITISH HONDURAS 25 CENTS 1952",
            "country": "BRITISH HONDURAS",
            "year": 1952,
            "face_value": "25 Cents",
        }
        c_bh, _ = CoinSanitizer.sanitize_item(bh)
        self.assertEqual(c_bh["country"], "Honduras")
        self.assertIsNone(c_bh["title"], "British Honduras title must be nulled")

        # 28. Hungary One Pengo 1941
        hp = {
            "title": "HUNGARY ONE PENGO 1941",
            "country": "HUNGARY",
            "year": 1941,
        }
        c_hp, _ = CoinSanitizer.sanitize_item(hp)
        self.assertEqual(c_hp["country"], "Hungary")
        self.assertEqual(c_hp.get("face_value") or c_hp.get("faceValue"), "1 Pengo")
        self.assertIsNone(c_hp["title"], "Hungary One Pengo title must be nulled")

        # 29. Iceland One Eyrir 1940
        ie = {
            "title": "ICELAND ONE EYRIR 1940",
            "country": "ICELAND",
            "year": 1940,
        }
        c_ie, _ = CoinSanitizer.sanitize_item(ie)
        self.assertEqual(c_ie["country"], "Iceland")
        self.assertEqual(c_ie.get("face_value") or c_ie.get("faceValue"), "1 Eyrir")
        self.assertIsNone(c_ie["title"], "Iceland One Eyrir title must be nulled")

        # 30. Kutch One Dhinglo 1935 under KUTCH
        kd = {
            "title": "KUTCH ONE DHINGLO 1935",
            "country": "KUTCH",
            "year": 1935,
        }
        c_kd, _ = CoinSanitizer.sanitize_item(kd)
        self.assertEqual(c_kd["country"], "India")
        self.assertEqual(c_kd.get("face_value") or c_kd.get("faceValue"), "1 Dhinglo")
        self.assertIsNone(c_kd["title"], "Kutch One Dhinglo title must be nulled")

        # 31. East India Co. 1 Rupee 1840
        eic = {
            "title": "EAST INDIA CO. 1 RUPEE 1840",
            "country": "EAST INDIA CO.",
            "year": 1840,
        }
        c_eic, _ = CoinSanitizer.sanitize_item(eic)
        self.assertEqual(c_eic["country"], "India")
        self.assertEqual(c_eic.get("face_value") or c_eic.get("faceValue"), "1 Rupee")
        self.assertIsNone(c_eic["title"], "East India Co. 1 Rupee title must be nulled")

        # 32. India 1 Anna 1918 misclassified under Indo China
        ind = {
            "title": "INDIA 1 ANNA 1918",
            "country": "INDO CHINA",
            "year": 1918,
        }
        c_ind, _ = CoinSanitizer.sanitize_item(ind)
        self.assertEqual(c_ind["country"], "India")
        self.assertEqual(c_ind.get("face_value") or c_ind.get("faceValue"), "1 Anna")
        self.assertIsNone(c_ind["title"], "India 1 Anna title must be nulled")

        # 33. Indonesia 100 Ruppiah 1978 (typo Ruppiah)
        rup = {
            "title": "INDONESIA 100 RUPPIAH 1978",
            "country": "INDONESIA",
            "year": 1978,
        }
        c_rup, _ = CoinSanitizer.sanitize_item(rup)
        self.assertEqual(c_rup["country"], "Indonesia")
        self.assertEqual(c_rup.get("face_value") or c_rup.get("faceValue"), "100 Rupiah")
        self.assertIsNone(c_rup["title"], "Indonesia 100 Ruppiah title must be nulled")

        # 34. Iran 5 Rials 1344 (1965)
        iran = {
            "title": "IRAN 5 RIALS 1344 (1965)",
            "country": "IRAN",
        }
        c_iran, _ = CoinSanitizer.sanitize_item(iran)
        self.assertEqual(c_iran["country"], "Iran")
        self.assertEqual(c_iran.get("year") or c_iran.get("issueYear"), 1965)
        self.assertEqual(c_iran.get("face_value") or c_iran.get("faceValue"), "5 Rials")
        self.assertIsNone(c_iran["title"], "Iran 5 Rials 1344 (1965) title must be nulled")

        # 35. Ireland Penny 1928 misclassified under Israel
        ire = {
            "title": "IRELAND PENNY 1928",
            "country": "ISRAEL",
            "year": 1928,
        }
        c_ire, _ = CoinSanitizer.sanitize_item(ire)
        self.assertEqual(c_ire["country"], "Ireland")
        self.assertEqual(c_ire.get("face_value") or c_ire.get("faceValue"), "1d")
        self.assertIsNone(c_ire["title"], "Ireland Penny title must be nulled")

        # 36. Italy 500 Lire 1982 and 20 Centesimi 1918
        it1 = {
            "title": "ITALY 500 LIRE 1982",
            "country": "ITALY",
            "year": 1982,
        }
        c_it1, _ = CoinSanitizer.sanitize_item(it1)
        self.assertEqual(c_it1["country"], "Italy")
        self.assertEqual(c_it1.get("face_value") or c_it1.get("faceValue"), "500 Lire")
        self.assertIsNone(c_it1["title"], "Italy 500 Lire title must be nulled")

        it2 = {
            "title": "ITALY 20 CENTESIMI 1918",
            "country": "ITALY",
            "year": 1918,
        }
        c_it2, _ = CoinSanitizer.sanitize_item(it2)
        self.assertEqual(c_it2["country"], "Italy")
        self.assertEqual(c_it2.get("face_value") or c_it2.get("faceValue"), "20 Centesimi")
        self.assertIsNone(c_it2["title"], "Italy 20 Centesimi title must be nulled")

        # 37. Japan 100 Yen 1967 (YR 42)
        jap = {
            "title": "JAPAN 100 YEN 1967 (YR 42)",
            "country": "JAPAN",
        }
        c_jap, _ = CoinSanitizer.sanitize_item(jap)
        self.assertEqual(c_jap["country"], "Japan")
        self.assertEqual(c_jap.get("year") or c_jap.get("issueYear"), 1967)
        self.assertEqual(c_jap.get("face_value") or c_jap.get("faceValue"), "100 Yen")
        self.assertIsNone(c_jap["title"], "Japan 100 Yen title must be nulled")

        # 38. Jersey 1/12 Shilling 1957 under Channel Islands
        jer = {
            "title": "JERSEY 1/12 SHILLING 1957",
            "country": "CHANNEL ISLANDS",
            "year": 1957,
        }
        c_jer, _ = CoinSanitizer.sanitize_item(jer)
        self.assertEqual(c_jer["country"], "Jersey")
        self.assertEqual(c_jer.get("face_value") or c_jer.get("faceValue"), "1/12 Shilling")
        self.assertIsNone(c_jer["title"], "Jersey 1/12 Shilling title must be nulled")

        # 39. Latvia 2 Lati 1925
        lat = {
            "title": "LATVIA 2 LATI 1925",
            "country": "LATVIA",
            "year": 1925,
        }
        c_lat, _ = CoinSanitizer.sanitize_item(lat)
        self.assertEqual(c_lat["country"], "Latvia")
        self.assertEqual(c_lat.get("face_value") or c_lat.get("faceValue"), "2 Lati")
        self.assertIsNone(c_lat["title"], "Latvia 2 Lati title must be nulled")

        # 40. Lithuania 5 Litai 1936
        lit = {
            "title": "LITHUANIA 5 LITAI 1936",
            "country": "LITHUANIA",
            "year": 1936,
        }
        c_lit, _ = CoinSanitizer.sanitize_item(lit)
        self.assertEqual(c_lit["country"], "Lithuania")
        self.assertEqual(c_lit.get("face_value") or c_lit.get("faceValue"), "5 Litai")
        self.assertIsNone(c_lit["title"], "Lithuania 5 Litai title must be nulled")

        # 41. Macedonia 1 Denar 1993
        mac = {
            "title": "MACEDONIA 1 DENAR 1993",
            "country": "MACEDONIA",
            "year": 1993,
        }
        c_mac, _ = CoinSanitizer.sanitize_item(mac)
        self.assertEqual(c_mac["country"], "Macedonia")
        self.assertEqual(c_mac.get("face_value") or c_mac.get("faceValue"), "1 Denar")
        self.assertIsNone(c_mac["title"], "Macedonia 1 Denar title must be nulled")

        # 42. Malay Brit Borneo 10 Cents 1961
        mbb = {
            "title": "MALAY BRIT BORNEO 10 CENTS 1961",
            "country": "MALAY BRIT BORNEO",
            "year": 1961,
        }
        c_mbb, _ = CoinSanitizer.sanitize_item(mbb)
        self.assertEqual(c_mbb["country"], "Malaya & British Borneo")
        self.assertEqual(c_mbb.get("face_value") or c_mbb.get("faceValue"), "10 Cents")
        self.assertIsNone(c_mbb["title"], "Malay Brit Borneo title must be nulled")

        # 43. Maldives 50 Laari 1984
        mld = {
            "title": "MALDIVES 50 LAARI 1984",
            "country": "MALDIVES",
            "year": 1984,
        }
        c_mld, _ = CoinSanitizer.sanitize_item(mld)
        self.assertEqual(c_mld["country"], "Maldives")
        self.assertEqual(c_mld.get("face_value") or c_mld.get("faceValue"), "50 Laari")
        self.assertIsNone(c_mld["title"], "Maldives 50 Laari title must be nulled")

        # 44. Mexico 1 Peso 1978 Mo
        mex = {
            "title": "MEXICO 1 PESO 1978 Mo",
            "country": "MEXICO",
            "year": 1978,
        }
        c_mex, _ = CoinSanitizer.sanitize_item(mex)
        self.assertEqual(c_mex["country"], "Mexico")
        self.assertEqual(c_mex.get("face_value") or c_mex.get("faceValue"), "1 Peso")
        self.assertIsNone(c_mex["title"], "Mexico 1 Peso Mo title must be nulled")

        # 45. Morocco 5 Dirhams 1385 (1965)
        mor = {
            "title": "MOROCCO 5 DIRHAMS 1385 (1965)",
            "country": "MOROCCO",
        }
        c_mor, _ = CoinSanitizer.sanitize_item(mor)
        self.assertEqual(c_mor["country"], "Morocco")
        self.assertEqual(c_mor.get("year") or c_mor.get("issueYear"), 1965)
        self.assertEqual(c_mor.get("face_value") or c_mor.get("faceValue"), "5 Dirhams")
        self.assertIsNone(c_mor["title"], "Morocco 5 Dirhams title must be nulled")

        # 46. Muscat & Oban 5 Baisa 1390 (1970)
        mus = {
            "title": "MUSCAT & OBAN 5 BAISA 1390 (1970)",
            "country": "MUSCAT & OBAN",
        }
        c_mus, _ = CoinSanitizer.sanitize_item(mus)
        self.assertEqual(c_mus["country"], "Muscat & Oman")
        self.assertEqual(c_mus.get("year") or c_mus.get("issueYear"), 1970)
        self.assertEqual(c_mus.get("face_value") or c_mus.get("faceValue"), "5 Baisa")
        self.assertIsNone(c_mus["title"], "Muscat & Oban title must be nulled")

        # 47. Myanmar 50 Pyas 1956
        mya = {
            "title": "MYANMAR 50 PYAS 1956",
            "country": "MYANMAR",
            "year": 1956,
        }
        c_mya, _ = CoinSanitizer.sanitize_item(mya)
        self.assertEqual(c_mya["country"], "Myanmar")
        self.assertEqual(c_mya.get("face_value") or c_mya.get("faceValue"), "50 Pyas")
        self.assertIsNone(c_mya["title"], "Myanmar 50 Pyas title must be nulled")

        # 48. Nepal 1 Rupee 2028 (1971) (Bikram Sambat dual date)
        nep = {
            "title": "NEPAL 1 RUPEE 2028 (1971)",
            "country": "NEPAL",
        }
        c_nep, _ = CoinSanitizer.sanitize_item(nep)
        self.assertEqual(c_nep["country"], "Nepal")
        self.assertEqual(c_nep.get("year") or c_nep.get("issueYear"), 1971)
        self.assertEqual(c_nep.get("face_value") or c_nep.get("faceValue"), "1 Rupee")
        self.assertIsNone(c_nep["title"], "Nepal 1 Rupee title must be nulled")

        # 49. Netherland East Indies 1/2 Cent 1933
        nei = {
            "title": "NETHERLAND EAST INDIES 1/2 CENT 1933",
            "country": "NETHERLAND EAST INDIES",
            "year": 1933,
        }
        c_nei, _ = CoinSanitizer.sanitize_item(nei)
        self.assertEqual(c_nei["country"], "Netherlands East Indies")
        self.assertEqual(c_nei.get("face_value") or c_nei.get("faceValue"), "½ Cent")
        self.assertIsNone(c_nei["title"], "Netherland East Indies title must be nulled")

        # 50. Nicaragua 1 Cordoba 1985
        nic = {
            "title": "NICARAGUA 1 CORDOBA 1985",
            "country": "NICARAGUA",
            "year": 1985,
        }
        c_nic, _ = CoinSanitizer.sanitize_item(nic)
        self.assertEqual(c_nic["country"], "Nicaragua")
        self.assertEqual(c_nic.get("face_value") or c_nic.get("faceValue"), "1 Cordoba")
        self.assertIsNone(c_nic["title"], "Nicaragua 1 Cordoba title must be nulled")

        # 51. North Korea 1 Won 1987
        nk = {
            "title": "NORTH KOREA 1 WON 1987",
            "country": "NORTH KOREA",
            "year": 1987,
        }
        c_nk, _ = CoinSanitizer.sanitize_item(nk)
        self.assertEqual(c_nk["country"], "North Korea")
        self.assertEqual(c_nk.get("face_value") or c_nk.get("faceValue"), "1 Won")
        self.assertIsNone(c_nk["title"], "North Korea 1 Won title must be nulled")

        # 52. Oman 50 Baisa 1395 (1975)
        om = {
            "title": "OMAN 50 BAISA 1395 (1975)",
            "country": "OMAN",
        }
        c_om, _ = CoinSanitizer.sanitize_item(om)
        self.assertEqual(c_om["country"], "Oman")
        self.assertEqual(c_om.get("year") or c_om.get("issueYear"), 1975)
        self.assertEqual(c_om.get("face_value") or c_om.get("faceValue"), "50 Baisa")
        self.assertIsNone(c_om["title"], "Oman 50 Baisa title must be nulled")

        # 53. Pakistan 1 Rupee 1974
        pak = {
            "title": "PAKISTAN 1 RUPEE 1974",
            "country": "PAKISTAN",
            "year": 1974,
        }
        c_pak, _ = CoinSanitizer.sanitize_item(pak)
        self.assertEqual(c_pak["country"], "Pakistan")
        self.assertEqual(c_pak.get("face_value") or c_pak.get("faceValue"), "1 Rupee")
        self.assertIsNone(c_pak["title"], "Pakistan 1 Rupee title must be nulled")

        # 54. Panama Medio Balboa 1968
        pan = {
            "title": "PANAMA MEDIO BALBOA 1968",
            "country": "PANAMA",
            "year": 1968,
        }
        c_pan, _ = CoinSanitizer.sanitize_item(pan)
        self.assertEqual(c_pan["country"], "Panama")
        self.assertEqual(c_pan.get("face_value") or c_pan.get("faceValue"), "½ Balboa")
        self.assertIsNone(c_pan["title"], "Panama Medio Balboa title must be nulled")

        # 55. Peru 1 Sol 1923
        per = {
            "title": "PERU 1 SOL 1923",
            "country": "PERU",
            "year": 1923,
        }
        c_per, _ = CoinSanitizer.sanitize_item(per)
        self.assertEqual(c_per["country"], "Peru")
        self.assertEqual(c_per.get("face_value") or c_per.get("faceValue"), "1 Sol")
        self.assertIsNone(c_per["title"], "Peru 1 Sol title must be nulled")

        # 56. Phillipines 1 Peso 1972 (typo Phillipines)
        phi = {
            "title": "PHILLIPINES 1 PESO 1972",
            "country": "PHILLIPINES",
            "year": 1972,
        }
        c_phi, _ = CoinSanitizer.sanitize_item(phi)
        self.assertEqual(c_phi["country"], "Philippines")
        self.assertEqual(c_phi.get("face_value") or c_phi.get("faceValue"), "1 Peso")
        self.assertIsNone(c_phi["title"], "Phillipines 1 Peso title must be nulled")

        # 57. Poland 20 Zlotych 1974
        pol1 = {
            "title": "POLAND 20 ZLOTYCH 1974",
            "country": "POLAND",
            "year": 1974,
        }
        c_pol1, _ = CoinSanitizer.sanitize_item(pol1)
        self.assertEqual(c_pol1["country"], "Poland")
        self.assertEqual(c_pol1.get("face_value") or c_pol1.get("faceValue"), "20 Zlote")
        self.assertIsNone(c_pol1["title"], "Poland 20 Zlotych title must be nulled")

        # 58. Poland 2 Grosze 1923
        pol2 = {
            "title": "POLAND 2 GROSZE 1923",
            "country": "POLAND",
            "year": 1923,
        }
        c_pol2, _ = CoinSanitizer.sanitize_item(pol2)
        self.assertEqual(c_pol2["country"], "Poland")
        self.assertEqual(c_pol2.get("face_value") or c_pol2.get("faceValue"), "2 Groszy")
        self.assertIsNone(c_pol2["title"], "Poland 2 Grosze title must be nulled")

        # 59. Prussia 1 Silbergroschen 1867 under PRUSSIA
        pru = {
            "title": "PRUSSIA 1 SILBERGROSCHEN 1867",
            "country": "PRUSSIA",
            "year": 1867,
        }
        c_pru, _ = CoinSanitizer.sanitize_item(pru)
        self.assertEqual(c_pru["country"], "Germany")
        self.assertEqual(c_pru.get("face_value") or c_pru.get("faceValue"), "1 Silbergroschen")
        self.assertIsNone(c_pru["title"], "Prussia 1 Silbergroschen title must be nulled")

        # 60. Romania / Rumania (Leu, Lei, Bani)
        rom1 = {
            "title": "ROMANIA 1 LEU 1966",
            "country": "ROMANIA",
            "year": 1966,
        }
        c_rom1, _ = CoinSanitizer.sanitize_item(rom1)
        self.assertEqual(c_rom1["country"], "Romania")
        self.assertEqual(c_rom1.get("face_value") or c_rom1.get("faceValue"), "1 Leu")
        self.assertIsNone(c_rom1["title"], "Romania 1 Leu title must be nulled")

        rom2 = {
            "title": "RUMANIA 5 LEI 1978",
            "country": "RUMANIA",
            "year": 1978,
        }
        c_rom2, _ = CoinSanitizer.sanitize_item(rom2)
        self.assertEqual(c_rom2["country"], "Romania")
        self.assertEqual(c_rom2.get("face_value") or c_rom2.get("faceValue"), "5 Lei")
        self.assertIsNone(c_rom2["title"], "Rumania 5 Lei title must be nulled")

        rom3 = {
            "title": "ROMANIA 25 BANI 1966",
            "country": "ROMANIA",
            "year": 1966,
        }
        c_rom3, _ = CoinSanitizer.sanitize_item(rom3)
        self.assertEqual(c_rom3["country"], "Romania")
        self.assertEqual(c_rom3.get("face_value") or c_rom3.get("faceValue"), "25 Bani")
        self.assertIsNone(c_rom3["title"], "Romania 25 Bani title must be nulled")

        # 61. Samoa & Western Samoa (Tala, Sene)
        ws = {
            "title": "WESTERN SAMOA 1 TALA 1974",
            "country": "WESTERN SAMOA",
            "year": 1974,
        }
        c_ws, _ = CoinSanitizer.sanitize_item(ws)
        self.assertEqual(c_ws["country"], "Samoa")
        self.assertEqual(c_ws.get("face_value") or c_ws.get("faceValue"), "1 Tala")
        self.assertIsNone(c_ws["title"], "Western Samoa 1 Tala title must be nulled")

        sam = {
            "title": "SAMOA 50 SENE 1974",
            "country": "SAMOA",
            "year": 1974,
        }
        c_sam, _ = CoinSanitizer.sanitize_item(sam)
        self.assertEqual(c_sam["country"], "Samoa")
        self.assertEqual(c_sam.get("face_value") or c_sam.get("faceValue"), "50 Sene")
        self.assertIsNone(c_sam["title"], "Samoa 50 Sene title must be nulled")

        # 62. San Marino typo SANMARINO
        sm = {
            "title": "SANMARINO 500 LIRE 1982",
            "country": "SANMARINO",
            "year": 1982,
        }
        c_sm, _ = CoinSanitizer.sanitize_item(sm)
        self.assertEqual(c_sm["country"], "San Marino")
        self.assertEqual(c_sm.get("face_value") or c_sm.get("faceValue"), "500 Lire")
        self.assertIsNone(c_sm["title"], "San Marino title must be nulled")

        # 63. Saudi Arabia dual calendar dates and Halala
        sa1 = {
            "title": "SAUDI ARABIA 1 RIYAL 1397 (1977)",
            "country": "SAUDI ARABIA",
            "year": 1977,
        }
        c_sa1, _ = CoinSanitizer.sanitize_item(sa1)
        self.assertEqual(c_sa1["country"], "Saudi Arabia")
        self.assertEqual(c_sa1["year"], 1977)
        self.assertEqual(c_sa1.get("face_value") or c_sa1.get("faceValue"), "1 Riyal")
        self.assertIsNone(c_sa1["title"], "Saudi Arabia 1 Riyal title must be nulled")

        sa2 = {
            "title": "SAUDI ARABIA 50 HALALA 1397 (1977)",
            "country": "SAUDI ARABIA",
            "year": 1977,
        }
        c_sa2, _ = CoinSanitizer.sanitize_item(sa2)
        self.assertEqual(c_sa2["country"], "Saudi Arabia")
        self.assertEqual(c_sa2.get("face_value") or c_sa2.get("faceValue"), "50 Halala")
        self.assertIsNone(c_sa2["title"], "Saudi Arabia 50 Halala title must be nulled")

        # 64. Sierra Leone
        sl = {
            "title": "SIERRA LEONE 1 LEONE 1987",
            "country": "SIERRA LEONE",
            "year": 1987,
        }
        c_sl, _ = CoinSanitizer.sanitize_item(sl)
        self.assertEqual(c_sl["country"], "Sierra Leone")
        self.assertEqual(c_sl.get("face_value") or c_sl.get("faceValue"), "1 Leone")
        self.assertIsNone(c_sl["title"], "Sierra Leone 1 Leone title must be nulled")

        # 65. Slovakia / SLOAKIA typo
        slo1 = {
            "title": "SLOAKIA 1 KORUNA 1993",
            "country": "SLOAKIA",
            "year": 1993,
        }
        c_slo1, _ = CoinSanitizer.sanitize_item(slo1)
        self.assertEqual(c_slo1["country"], "Slovakia")
        self.assertEqual(c_slo1.get("face_value") or c_slo1.get("faceValue"), "1 Koruna")
        self.assertIsNone(c_slo1["title"], "Slovakia 1 Koruna title must be nulled")

        slo2 = {
            "title": "SLOVAKIA 10 HALIEROV 1993",
            "country": "SLOVAKIA",
            "year": 1993,
        }
        c_slo2, _ = CoinSanitizer.sanitize_item(slo2)
        self.assertEqual(c_slo2["country"], "Slovakia")
        self.assertEqual(c_slo2.get("face_value") or c_slo2.get("faceValue"), "10 Halierov")
        self.assertIsNone(c_slo2["title"], "Slovakia 10 Halierov title must be nulled")

        # 66. Slovenia (Tolar, Stotinov)
        slv1 = {
            "title": "SLOVENIA 1 TOLAR 1993",
            "country": "SLOVENIA",
            "year": 1993,
        }
        c_slv1, _ = CoinSanitizer.sanitize_item(slv1)
        self.assertEqual(c_slv1["country"], "Slovenia")
        self.assertEqual(c_slv1.get("face_value") or c_slv1.get("faceValue"), "1 Tolar")
        self.assertIsNone(c_slv1["title"], "Slovenia 1 Tolar title must be nulled")

        slv2 = {
            "title": "SLOVENIA 50 STOTINOV 1993",
            "country": "SLOVENIA",
            "year": 1993,
        }
        c_slv2, _ = CoinSanitizer.sanitize_item(slv2)
        self.assertEqual(c_slv2["country"], "Slovenia")
        self.assertEqual(c_slv2.get("face_value") or c_slv2.get("faceValue"), "50 Stotinov")
        self.assertIsNone(c_slv2["title"], "Slovenia 50 Stotinov title must be nulled")

        # 67. Solomon Island singular
        sol = {
            "title": "SOLOMON ISLAND 1 DOLLAR 1977",
            "country": "SOLOMON ISLAND",
            "year": 1977,
        }
        c_sol, _ = CoinSanitizer.sanitize_item(sol)
        self.assertEqual(c_sol["country"], "Solomon Islands")
        self.assertEqual(c_sol.get("face_value") or c_sol.get("faceValue"), "1 Dollar")
        self.assertIsNone(c_sol["title"], "Solomon Islands 1 Dollar title must be nulled")

        # 68. South Korea has KOREA .. WON
        kor = {
            "title": "KOREA 100 WON 1974",
            "country": "KOREA",
            "year": 1974,
        }
        c_kor, _ = CoinSanitizer.sanitize_item(kor)
        self.assertEqual(c_kor["country"], "South Korea")
        self.assertEqual(c_kor.get("face_value") or c_kor.get("faceValue"), "100 Won")
        self.assertIsNone(c_kor["title"], "Korea 100 Won title under South Korea must be nulled")

        # 69. Spain star dates and Maravedis
        esp1 = {
            "title": "SPAIN 5 PESETAS 1975 (*78)",
            "country": "SPAIN",
            "year": 1975,
        }
        c_esp1, _ = CoinSanitizer.sanitize_item(esp1)
        self.assertEqual(c_esp1["country"], "Spain")
        self.assertEqual(c_esp1["year"], 1975)
        self.assertEqual(c_esp1.get("face_value") or c_esp1.get("faceValue"), "5 Pesetas")
        self.assertIsNone(c_esp1["title"], "Spain 5 Pesetas 1975 (*78) title must be nulled")

        esp2 = {
            "title": "SPAIN 8 MARAVEDIS 1836",
            "country": "SPAIN",
            "year": 1836,
        }
        c_esp2, _ = CoinSanitizer.sanitize_item(esp2)
        self.assertEqual(c_esp2["country"], "Spain")
        self.assertEqual(c_esp2.get("face_value") or c_esp2.get("faceValue"), "8 Maravedis")
        self.assertIsNone(c_esp2["title"], "Spain 8 Maravedis title must be nulled")

        # 70. St. Helena & Ascension
        sth = {
            "title": "ST HELENA 50 PENCE 1984",
            "country": "ST HELENA",
            "year": 1984,
        }
        c_sth, _ = CoinSanitizer.sanitize_item(sth)
        self.assertEqual(c_sth["country"], "St. Helena & Ascension")
        self.assertEqual(c_sth.get("face_value") or c_sth.get("faceValue"), "50p")
        self.assertIsNone(c_sth["title"], "St Helena 50 Pence title must be nulled")

        # 71. Straits Settlements typo Straight
        strt = {
            "title": "STRAIGHTS SETTLEMENT 1 CENT 1920",
            "country": "STRAIGHTS SETTLEMENT",
            "year": 1920,
        }
        c_strt, _ = CoinSanitizer.sanitize_item(strt)
        self.assertEqual(c_strt["country"], "Straits Settlements")
        self.assertEqual(c_strt.get("face_value") or c_strt.get("faceValue"), "1 Cent")
        self.assertIsNone(c_strt["title"], "Straits Settlements 1 Cent title must be nulled")

        # 72. Suriname spelling Surinam
        sur = {
            "title": "SURINAM 1 GULDEN 1987",
            "country": "SURINAM",
            "year": 1987,
        }
        c_sur, _ = CoinSanitizer.sanitize_item(sur)
        self.assertEqual(c_sur["country"], "Suriname")
        self.assertEqual(c_sur.get("face_value") or c_sur.get("faceValue"), "1 Gulden")
        self.assertIsNone(c_sur["title"], "Suriname 1 Gulden title must be nulled")

        # 73. Syria United Arab Rep and Syrian Arab Republic
        syr1 = {
            "title": "SYRIA UNITED ARAB REP 1 POUND 1971",
            "country": "SYRIA UNITED ARAB REP",
            "year": 1971,
        }
        c_syr1, _ = CoinSanitizer.sanitize_item(syr1)
        self.assertEqual(c_syr1["country"], "Syria")
        self.assertEqual(c_syr1.get("face_value") or c_syr1.get("faceValue"), "1 Pound")
        self.assertIsNone(c_syr1["title"], "Syria United Arab Rep title must be nulled")

        syr2 = {
            "title": "SYRIAN ARAB REPUBLIC 50 PIASTRES 1974",
            "country": "SYRIAN ARAB REPUBLIC",
            "year": 1974,
        }
        c_syr2, _ = CoinSanitizer.sanitize_item(syr2)
        self.assertEqual(c_syr2["country"], "Syria")
        self.assertEqual(c_syr2.get("face_value") or c_syr2.get("faceValue"), "50 Piastres")
        self.assertIsNone(c_syr2["title"], "Syrian Arab Republic title must be nulled")

        # 74. Taiwan and Republic of China with Minguo year
        tai1 = {
            "title": "TAIWAN 1 YUAN 1981 (YR 70)",
            "country": "TAIWAN",
            "year": 1981,
        }
        c_tai1, _ = CoinSanitizer.sanitize_item(tai1)
        self.assertEqual(c_tai1["country"], "Taiwan")
        self.assertEqual(c_tai1["year"], 1981)
        self.assertEqual(c_tai1.get("face_value") or c_tai1.get("faceValue"), "1 Yuan")
        self.assertIsNone(c_tai1["title"], "Taiwan 1 Yuan 1981 (YR 70) title must be nulled")

        tai2 = {
            "title": "REPUBLIC OF CHINA 1 YUAN 1981 (YR 70)",
            "country": "REPUBLIC OF CHINA",
            "year": 1981,
        }
        c_tai2, _ = CoinSanitizer.sanitize_item(tai2)
        self.assertEqual(c_tai2["country"], "Taiwan")
        self.assertEqual(c_tai2["year"], 1981)
        self.assertEqual(c_tai2.get("face_value") or c_tai2.get("faceValue"), "1 Yuan")
        self.assertIsNone(c_tai2["title"], "Republic of China 1 Yuan 1981 (YR 70) title must be nulled")

        # 75. Thailand Buddhist Era BE dates and Siam
        thai1 = {
            "title": "THAILAND 1 BAHT 2520 (1977)",
            "country": "THAILAND",
            "year": 1977,
        }
        c_thai1, _ = CoinSanitizer.sanitize_item(thai1)
        self.assertEqual(c_thai1["country"], "Thailand")
        self.assertEqual(c_thai1["year"], 1977)
        self.assertEqual(c_thai1.get("face_value") or c_thai1.get("faceValue"), "1 Baht")
        self.assertIsNone(c_thai1["title"], "Thailand 1 Baht 2520 (1977) title must be nulled")

        thai2 = {
            "title": "SIAM 1 ATT 1897",
            "country": "SIAM",
            "year": 1897,
        }
        c_thai2, _ = CoinSanitizer.sanitize_item(thai2)
        self.assertEqual(c_thai2["country"], "Thailand")
        self.assertEqual(c_thai2.get("face_value") or c_thai2.get("faceValue"), "1 Att")
        self.assertIsNone(c_thai2["title"], "Siam 1 Att title must be nulled")

        # 76. Tonga (Pa'anga, Seniti)
        ton1 = {
            "title": "TONGA 1 PA'ANGA 1975",
            "country": "TONGA",
            "year": 1975,
        }
        c_ton1, _ = CoinSanitizer.sanitize_item(ton1)
        self.assertEqual(c_ton1["country"], "Tonga")
        self.assertEqual(c_ton1.get("face_value") or c_ton1.get("faceValue"), "1 Pa'anga")
        self.assertIsNone(c_ton1["title"], "Tonga 1 Pa'anga title must be nulled")

        ton2 = {
            "title": "TONGA 50 SENITI 1975",
            "country": "TONGA",
            "year": 1975,
        }
        c_ton2, _ = CoinSanitizer.sanitize_item(ton2)
        self.assertEqual(c_ton2["country"], "Tonga")
        self.assertEqual(c_ton2.get("face_value") or c_ton2.get("faceValue"), "50 Seniti")
        self.assertIsNone(c_ton2["title"], "Tonga 50 Seniti title must be nulled")

        # 77. Turkey (Lira, Kurus)
        tur1 = {
            "title": "TURKEY 1 LIRA 1981",
            "country": "TURKEY",
            "year": 1981,
        }
        c_tur1, _ = CoinSanitizer.sanitize_item(tur1)
        self.assertEqual(c_tur1["country"], "Turkey")
        self.assertEqual(c_tur1.get("face_value") or c_tur1.get("faceValue"), "1 Lira")
        self.assertIsNone(c_tur1["title"], "Turkey 1 Lira title must be nulled")

        tur2 = {
            "title": "TURKEY 50 KURUS 1971",
            "country": "TURKEY",
            "year": 1971,
        }
        c_tur2, _ = CoinSanitizer.sanitize_item(tur2)
        self.assertEqual(c_tur2["country"], "Turkey")
        self.assertEqual(c_tur2.get("face_value") or c_tur2.get("faceValue"), "50 Kurus")
        self.assertIsNone(c_tur2["title"], "Turkey 50 Kurus title must be nulled")

        # 78. United Arab Emirates / United Arab
        uae1 = {
            "title": "UNITED ARAB EMIRATES 1 DIRHAM 1415 (1995)",
            "country": "UNITED ARAB EMIRATES",
            "year": 1995,
        }
        c_uae1, _ = CoinSanitizer.sanitize_item(uae1)
        self.assertEqual(c_uae1["country"], "United Arab Emirates")
        self.assertEqual(c_uae1["year"], 1995)
        self.assertEqual(c_uae1.get("face_value") or c_uae1.get("faceValue"), "1 Dirham")
        self.assertIsNone(c_uae1["title"], "United Arab Emirates 1 Dirham title must be nulled")

        uae2 = {
            "title": "UNITED ARAB 1 DIRHAM 1415 (1995)",
            "country": "UNITED ARAB",
            "year": 1995,
        }
        c_uae2, _ = CoinSanitizer.sanitize_item(uae2)
        self.assertEqual(c_uae2["country"], "United Arab Emirates")
        self.assertEqual(c_uae2["year"], 1995)
        self.assertEqual(c_uae2.get("face_value") or c_uae2.get("faceValue"), "1 Dirham")
        self.assertIsNone(c_uae2["title"], "United Arab 1 Dirham title must be nulled")

        # 79. United States 1 Cent with mintmark letter
        us1 = {
            "title": "UNITED STATES 1 CENT 1943D",
            "country": "UNITED STATES",
        }
        c_us1, _ = CoinSanitizer.sanitize_item(us1)
        self.assertEqual(c_us1["country"], "United States")
        self.assertEqual(c_us1.get("issueYear") or c_us1.get("year"), 1943)
        self.assertEqual(c_us1.get("face_value") or c_us1.get("faceValue"), "1 Cent")
        self.assertIsNone(c_us1["title"], "United States 1 Cent 1943D title must be nulled")

        # 80. USA 1 Dime (sub-denomination Dime -> 10 Cents)
        us2 = {
            "title": "USA 1 DIME 1964",
            "country": "USA",
            "year": 1964,
        }
        c_us2, _ = CoinSanitizer.sanitize_item(us2)
        self.assertEqual(c_us2["country"], "United States")
        self.assertEqual(c_us2.get("face_value") or c_us2.get("faceValue"), "10 Cents")
        self.assertIsNone(c_us2["title"], "USA 1 Dime 1964 title must be nulled")

        # 81. United States 1/4 Dollar
        us3 = {
            "title": "UNITED STATES 1/4 DOLLAR 1964",
            "country": "UNITED STATES",
            "year": 1964,
        }
        c_us3, _ = CoinSanitizer.sanitize_item(us3)
        self.assertEqual(c_us3["country"], "United States")
        self.assertEqual(c_us3.get("face_value") or c_us3.get("faceValue"), "¼ Dollar")
        self.assertIsNone(c_us3["title"], "United States 1/4 Dollar title must be nulled")

        # 82. USA 1 Nickel (sub-denomination Nickel -> 5 Cents)
        us4 = {
            "title": "USA 1 NICKEL 1938",
            "country": "USA",
            "year": 1938,
        }
        c_us4, _ = CoinSanitizer.sanitize_item(us4)
        self.assertEqual(c_us4["country"], "United States")
        self.assertEqual(c_us4.get("face_value") or c_us4.get("faceValue"), "5 Cents")
        self.assertIsNone(c_us4["title"], "USA 1 Nickel 1938 title must be nulled")

        # 83. United States of America full title
        us5 = {
            "title": "UNITED STATES OF AMERICA 1 CENT 1955",
            "country": "UNITED STATES",
            "year": 1955,
        }
        c_us5, _ = CoinSanitizer.sanitize_item(us5)
        self.assertEqual(c_us5["country"], "United States")
        self.assertEqual(c_us5.get("face_value") or c_us5.get("faceValue"), "1 Cent")
        self.assertIsNone(c_us5["title"], "United States of America title must be nulled")

        # 84. Unkown Country (typo) inferring Uruguay
        unk1 = {
            "title": "URUGUAY 1 PESO 1969",
            "country": "Unkown Country",
            "year": 1969,
        }
        c_unk1, _ = CoinSanitizer.sanitize_item(unk1)
        self.assertEqual(c_unk1["country"], "Uruguay")
        self.assertEqual(c_unk1.get("face_value") or c_unk1.get("faceValue"), "1 Peso")
        self.assertIsNone(c_unk1["title"], "Uruguay title under Unkown Country must be nulled")

        # 85. Unkown Country (typo) inferring Venezuela
        unk2 = {
            "title": "VENEZUELA 1 BOLIVAR 1965",
            "country": "Unkown Country",
            "year": 1965,
        }
        c_unk2, _ = CoinSanitizer.sanitize_item(unk2)
        self.assertEqual(c_unk2["country"], "Venezuela")
        self.assertEqual(c_unk2.get("face_value") or c_unk2.get("faceValue"), "1 Bolivar")
        self.assertIsNone(c_unk2["title"], "Venezuela title under Unkown Country must be nulled")

        # 86. Unkown Country (typo) without inferrable country keeps title and corrects country spelling
        unk3 = {
            "title": "UNKNOWN COMMEMORATIVE TOKEN 1980",
            "country": "Unkown Country",
            "year": 1980,
        }
        c_unk3, _ = CoinSanitizer.sanitize_item(unk3)
        self.assertEqual(c_unk3["country"], "Unknown Country")
        self.assertEqual(c_unk3["title"], "UNKNOWN COMMEMORATIVE TOKEN 1980")

        # 87. Uruguay 1 Peso 1969
        uru1 = {
            "title": "URUGUAY 1 PESO 1969",
            "country": "URUGUAY",
            "year": 1969,
        }
        c_uru1, _ = CoinSanitizer.sanitize_item(uru1)
        self.assertEqual(c_uru1["country"], "Uruguay")
        self.assertEqual(c_uru1.get("face_value") or c_uru1.get("faceValue"), "1 Peso")
        self.assertIsNone(c_uru1["title"], "Uruguay 1 Peso title must be nulled")

        # 88. Uruguay 50 Centesimos 1965
        uru2 = {
            "title": "URUGUAY 50 CENTESIMOS 1965",
            "country": "URUGUAY",
            "year": 1965,
        }
        c_uru2, _ = CoinSanitizer.sanitize_item(uru2)
        self.assertEqual(c_uru2["country"], "Uruguay")
        self.assertEqual(c_uru2.get("face_value") or c_uru2.get("faceValue"), "50 Centesimos")
        self.assertIsNone(c_uru2["title"], "Uruguay 50 Centesimos title must be nulled")

        # 89. Venezuela 1 Bolivar 1965
        ven1 = {
            "title": "VENEZUELA 1 BOLIVAR 1965",
            "country": "VENEZUELA",
            "year": 1965,
        }
        c_ven1, _ = CoinSanitizer.sanitize_item(ven1)
        self.assertEqual(c_ven1["country"], "Venezuela")
        self.assertEqual(c_ven1.get("face_value") or c_ven1.get("faceValue"), "1 Bolivar")
        self.assertIsNone(c_ven1["title"], "Venezuela 1 Bolivar title must be nulled")

        # 90. Venezuela 50 Centimos 1965
        ven2 = {
            "title": "VENEZUELA 50 CENTIMOS 1965",
            "country": "VENEZUELA",
            "year": 1965,
        }
        c_ven2, _ = CoinSanitizer.sanitize_item(ven2)
        self.assertEqual(c_ven2["country"], "Venezuela")
        self.assertEqual(c_ven2.get("face_value") or c_ven2.get("faceValue"), "50 Centimos")
        self.assertIsNone(c_ven2["title"], "Venezuela 50 Centimos title must be nulled")

    def test_user_reported_cleansing_issues(self):
        # 1. Afghanistan 25 Pul 1952 (1331) - not null
        afg = {
            "title": "AFGANISTAN 25 PUL 1952 (1331)  CIRC",
            "country": None,
            "year": 1952,
        }
        c_afg, _ = CoinSanitizer.sanitize_item(afg)
        self.assertEqual(c_afg["country"], "Afghanistan")
        self.assertEqual(c_afg.get("face_value") or c_afg.get("faceValue"), "25 Pul")
        self.assertIsNone(c_afg["title"], "Afghanistan title should be None")

        # 2. Australia 1/2 Penny 1914H - facevalue 1/2d not ½d and title null
        aus = {
            "title": "AUSTRALIA HALF PENNY 1914H CIRC",
            "country": "AUSTRALIA",
            "denomination": "Halfpenny",
            "year": 1914,
        }
        c_aus, _ = CoinSanitizer.sanitize_item(aus)
        self.assertEqual(c_aus["country"], "Australia")
        self.assertEqual(c_aus.get("face_value") or c_aus.get("faceValue"), "½d")
        self.assertIsNone(c_aus["title"], "Australia 1/2 Penny title should be None")

        # 3. Austria 1 Kreuzer 1851A
        aut1 = {
            "title": "AUSTRIA ONE KREUZER 1851A CIRC",
            "country": "AUSTRIA",
            "year": 1851,
        }
        c_aut1, _ = CoinSanitizer.sanitize_item(aut1)
        self.assertEqual(c_aut1["country"], "Austria")
        self.assertEqual(c_aut1.get("face_value") or c_aut1.get("faceValue"), "1 Kreuzer")
        self.assertIsNone(c_aut1["title"], "Austria 1 Kreuzer title should be None")

        # 4. Austria Schilling 1946 - no face value - should assume 1 schilling
        aut2 = {
            "title": "AUSTRIA SCHILLING 1946 CIRC",
            "country": "AUSTRIA",
            "year": 1946,
        }
        c_aut2, _ = CoinSanitizer.sanitize_item(aut2)
        self.assertEqual(c_aut2["country"], "Austria")
        self.assertEqual(c_aut2.get("denomination") or c_aut2.get("denominationName"), "Schilling")
        self.assertEqual(c_aut2.get("face_value") or c_aut2.get("faceValue"), "1 Schilling")
        self.assertIsNone(c_aut2["title"], "Austria Schilling title should be None")

        # 5. Austria Two Schillings 1944 / 1946
        aut3 = {
            "title": "AUSTRIA TWO SCHILLINGS 1946 FINE",
            "country": "AUSTRIA",
            "year": 1946,
        }
        c_aut3, _ = CoinSanitizer.sanitize_item(aut3)
        self.assertEqual(c_aut3["country"], "Austria")
        self.assertEqual(c_aut3.get("face_value") or c_aut3.get("faceValue"), "2 Schillings")
        self.assertIsNone(c_aut3["title"], "Austria Two Schillings title should be None")

        # 6. Australia Halfpenny 1952 in Austria (cross-classified country)
        aut_aus = {
            "title": "AUSTRALIA HALFPENNY 1952 NICE CIR",
            "country": "AUSTRIA",
            "year": 1952,
        }
        c_aut_aus, _ = CoinSanitizer.sanitize_item(aut_aus)
        self.assertEqual(c_aut_aus["country"], "Australia", "Country should be corrected to Australia")
        self.assertEqual(c_aut_aus.get("face_value") or c_aut_aus.get("faceValue"), "½d")
        self.assertIsNone(c_aut_aus["title"], "Australia Halfpenny title should be None")

        # 7. Austria Fifty Groschen 1975 in Australia (cross-classified country)
        aus_aut = {
            "title": "AUSTRIA FIFTY GROSCHEN 1975 VFINE",
            "country": "AUSTRALIA",
            "year": 1975,
        }
        c_aus_aut, _ = CoinSanitizer.sanitize_item(aus_aut)
        self.assertEqual(c_aus_aut["country"], "Austria", "Country should be corrected to Austria")
        self.assertEqual(c_aus_aut.get("face_value") or c_aus_aut.get("faceValue"), "50 Groschen")
        self.assertIsNone(c_aus_aut["title"], "Austria Groschen title should be None")

        # 8. Brazil 300 Reis 1938 HOLED - moved to additional_text while title is None
        br_hole = {
            "title": "BRAZIL 300 REISS 1938 HOLED",
            "country": "Brazil",
            "year": 1938,
        }
        c_br_hole, _ = CoinSanitizer.sanitize_item(br_hole)
        self.assertIsNone(c_br_hole["title"], "Title should be None when country + face_value + year exist")
        self.assertEqual(c_br_hole["additional_text"], "HOLED", "Distinguishing qualifier should be moved to additional_text")
        self.assertEqual(c_br_hole.get("face_value") or c_br_hole.get("faceValue"), "300 Reis")

        # 9. Brazil 5 Cruzeiros 1980 VINE
        br_vine = {
            "title": "BRAZIL FIVE CRUZEIROS 1980 VINE",
            "country": "Brazil",
            "year": 1980,
        }
        c_br_vine, _ = CoinSanitizer.sanitize_item(br_vine)
        self.assertEqual(c_br_vine.get("face_value") or c_br_vine.get("faceValue"), "5 Cruzeiros")
        self.assertIsNone(c_br_vine["title"], "Brazil 5 Cruzeiros title should be None")

        # 10. Brazil Ten Cruzados 1988
        br_cruz = {
            "title": "BRAZIL TEN CRUZADOS 1988 UNC",
            "country": "Brazil",
            "year": 1988,
        }
        c_br_cruz, _ = CoinSanitizer.sanitize_item(br_cruz)
        self.assertEqual(c_br_cruz.get("face_value") or c_br_cruz.get("faceValue"), "10 Cruzados")
        self.assertIsNone(c_br_cruz["title"], "Brazil 10 Cruzados title should be None")

        # 11. West African States 100 Franc 1976
        waf = {
            "title": "WEST AFRICAN STATES  100 FRANC  1976",
            "country": "WEST AFRICAN STATES",
            "year": 1976,
        }
        c_waf, _ = CoinSanitizer.sanitize_item(waf)
        self.assertEqual(c_waf["country"], "French West Africa")
        self.assertEqual(c_waf.get("face_value") or c_waf.get("faceValue"), "100 Francs")
        self.assertIsNone(c_waf["title"], "West African States title should be None")

        # 12. Cameroun 10 Francs 1958
        cam = {
            "title": "CAMEROUN 10 FRANCS 1958",
            "country": None,
            "year": 1958,
        }
        c_cam, _ = CoinSanitizer.sanitize_item(cam)
        self.assertEqual(c_cam["country"], "Cameroon")
        self.assertEqual(c_cam.get("face_value") or c_cam.get("faceValue"), "10 Francs")
        self.assertIsNone(c_cam["title"], "Cameroun title should be None")

        # 13. Cayman Islands 1 Cent 1982
        cay = {
            "title": "CAYMAN ISLAND ONE CENT 1982 NFINE",
            "country": "CAYMAN ISLAND",
            "year": 1982,
        }
        c_cay, _ = CoinSanitizer.sanitize_item(cay)
        self.assertEqual(c_cay["country"], "Cayman Islands")
        self.assertEqual(c_cay.get("face_value") or c_cay.get("faceValue"), "1 Cent")
        self.assertIsNone(c_cay["title"], "Cayman title should be None")

        # 14. Ceylon Five Cents 1912H
        cey = {
            "title": "CEYLON FIVE CENTS1912H GFPLUS",
            "country": "CEYLON",
            "year": 1912,
        }
        c_cey, _ = CoinSanitizer.sanitize_item(cey)
        self.assertEqual(c_cey["country"], "Ceylon")
        self.assertEqual(c_cey.get("face_value") or c_cey.get("faceValue"), "5 Cents")
        self.assertIsNone(c_cey["title"], "Ceylon title should be None")

        # 15. Colombia 5 Peso 1912H
        col = {
            "title": "COLOMBIA FIVE PESO 1912H WORN",
            "country": "COLOMBIA",
            "year": 1912,
        }
        c_col, _ = CoinSanitizer.sanitize_item(col)
        self.assertEqual(c_col["country"], "Colombia")
        self.assertEqual(c_col.get("face_value") or c_col.get("faceValue"), "5 Pesos")
        self.assertIsNone(c_col["title"], "Colombia title should be None")

        # 16. Congo Democratic Republic 1 Likuta 1967
        con = {
            "title": "CONGO DEMORCRATIC REPUBLIC ONE LIKUTA 1967 NEFINE",
            "country": "CONGO DEMOCRATIC REPUBLIC",
            "year": 1967,
        }
        c_con, _ = CoinSanitizer.sanitize_item(con)
        self.assertEqual(c_con["country"], "Congo Democratic Republic")
        self.assertEqual(c_con.get("face_value") or c_con.get("faceValue"), "1 Likuta")
        self.assertIsNone(c_con["title"], "Congo Likuta title should be None")

        # 17. Cyprus 5 Mil 1979 NICR CIRC
        cyp_nicr = {
            "title": "CYPRUS FIVE MIL 1979 NICR CIRC",
            "country": "CYPRUS",
            "year": 1979,
        }
        c_cyp1, _ = CoinSanitizer.sanitize_item(cyp_nicr)
        self.assertEqual(c_cyp1["country"], "Cyprus")
        self.assertEqual(c_cyp1.get("face_value") or c_cyp1.get("faceValue"), "5 Mils")
        self.assertIsNone(c_cyp1["title"], "Cyprus NICR title should be None")

        # 18. Cyprus 50 Mils 1980'
        cyp_quote = {
            "title": "CYPRUS 50  MILS 1980'",
            "country": "CYPRUS",
            "year": 1980,
        }
        c_cyp2, _ = CoinSanitizer.sanitize_item(cyp_quote)
        self.assertEqual(c_cyp2["country"], "Cyprus")
        self.assertEqual(c_cyp2.get("face_value") or c_cyp2.get("faceValue"), "50 Mils")
        self.assertIsNone(c_cyp2["title"], "Cyprus trailing quote title should be None")

        # 19. Czech 1 Korun 20058 FINEPLUS
        cze = {
            "title": "CZECH ONE KORUN 20058 FINEPLUS",
            "country": "CZECH REPUBLIC",
            "denomination": "Korun",
            "year": 2008,
        }
        c_cze, _ = CoinSanitizer.sanitize_item(cze)
        self.assertEqual(c_cze["country"], "Czech Republic")
        self.assertEqual(c_cze.get("face_value") or c_cze.get("faceValue"), "1 Korun")
        self.assertIsNone(c_cze["title"], "Czech 20058 title should be None")

    def test_eliz_redundant_titles_and_commemorative_themes(self):
        """Validates that seller shorthand (ELIZ, eliz, ELIZ POUND, etc.) is nulled while commemoratives are extracted."""
        # Redundant shorthand titles that must be set to None
        redundant_cases = [
            ("ELIZ", "2/6", 1964),
            ("eliz", "50p", 2013),
            ("ELIZ COIN", "£1", 1983),
            ("ELIZ POUND", "£2", 2014),
            ("ELIZ POUND COIN", "5/-", 2000),
            ("POUND COIN", "5/-", 2001),
            ("ELIZ £", "£2", 1986),
            ("ELIZ SHILLNGS", "2/-", 1965),
            ("ELIZ NEWPENCE", "5p", 1990),
            ("ELIZ POSS", "2p", 1975),
            ("ELIZ 196", "1/-", 1962),
            ("ELIZ 28642", "2/6", 1956),
            ("ELIZ 31754", "6d", 1961),
            ("ELIZ 8073", "50p", 1973),
            ("1 POUND 2004", "£1", 2004),
            ("ISLE OF MAN POUND 2002", "£1", 2002),
        ]
        for title, fv, yr in redundant_cases:
            item = {
                "title": title,
                "faceValue": fv,
                "issueYear": yr,
                "countryName": "Great Britain",
            }
            cleaned, changes = CoinSanitizer.sanitize_item(item)
            self.assertIsNone(
                cleaned["title"],
                f"Expected title to be nulled for redundant shorthand '{title}', got '{cleaned.get('title')}'",
            )
            self.assertTrue(len(changes) > 0, f"Expected changes recorded for '{title}'")

        # Commemorative and thematic titles that must be extracted/normalized
        theme_cases = [
            ("POUND . PAULS CATHEDERAL", "St. Paul's Cathedral"),
            ("POUND WW1", "WW1 Outbreak"),
            ("ELIZ SCOTTISH", "Scottish Shilling"),
            ("ELIZ BRASS", "Brass 12-Sided"),
            ("ELIZ EEC", "EEC Commemorative"),
            ("ELIZ JUBILLEE X6", "Silver Jubilee (x6)"),
            ("ELIZ TEN PENCES X 10", "Bulk Lot (10 x 10p)"),
            ("ELIZ HALFPENCES X APPROX 200", "Bulk Lot (~200 Halfpennies)"),
        ]
        for raw_title, expected_theme in theme_cases:
            item = {
                "title": raw_title,
                "countryName": "Great Britain",
            }
            cleaned, changes = CoinSanitizer.sanitize_item(item)
            self.assertEqual(
                cleaned["title"],
                expected_theme,
                f"Expected extracted theme '{expected_theme}' for '{raw_title}', got '{cleaned.get('title')}'",
            )
            self.assertTrue(len(changes) > 0, f"Expected changes recorded for '{raw_title}'")

    def test_east_german_demonym_and_pfennigs(self):
        # 1. Pure "EAST GERMAN" title with country and denomination
        item1 = {
            "title": "EAST GERMAN",
            "country": "East Germany",
            "faceValue": "1 Mark",
            "year": 1977,
        }
        c1, _ = CoinSanitizer.sanitize_item(item1)
        self.assertIsNone(c1["title"], f"Expected EAST GERMAN title to be nulled, got {c1['title']}")
        self.assertEqual(c1.get("country") or c1.get("countryName"), "East Germany")

        # 2. "EAST GERMAN TEN PFENNIGS 1968A"
        item2 = {
            "title": "EAST GERMAN TEN PFENNIGS 1968A",
            "country": "East Germany",
            "year": 1968,
        }
        c2, changes = CoinSanitizer.sanitize_item(item2)
        self.assertIsNone(c2["title"], f"Expected title to be nulled, got {c2['title']}")
        self.assertEqual(c2.get("faceValue") or c2.get("face_value"), "10 Pfennig")
        self.assertEqual(c2.get("denomination") or c2.get("denominationName"), "Pfennig")
        self.assertEqual(c2.get("faceValueNum") or c2.get("face_value_num"), 10.0)
        self.assertEqual(c2.get("issueYear") or c2.get("year"), 1968)

        # 3. Country inference from "EAST GERMAN TEN PFENNIGS 1973A" without country
        item3 = {
            "title": "EAST GERMAN TEN PFENNIGS 1973A",
        }
        c3, _ = CoinSanitizer.sanitize_item(item3)
        self.assertEqual(c3.get("country") or c3.get("countryName"), "East Germany")
        self.assertEqual(c3.get("faceValue") or c3.get("face_value"), "10 Pfennig")
        self.assertEqual(c3.get("issueYear") or c3.get("year"), 1973)
        self.assertIsNone(c3["title"])

    def test_drupal_inventory_location_standardized_to_store_coin_stock(self):
        item = {
            "drupal_nid": 21,
            "title": "DENMARK 1 KRONE 1939",
            "status": "FOR_SALE",
            "category": "Coins",
            "country": "DENMARK",
            "denomination": "1 Krone",
            "year": 1939,
            "inventory": {
                "status": "FOR_SALE",
                "location": "Store Stock > World Coins > DENMARK > 1 Krone",
            },
        }
        cleaned, changes = CoinSanitizer.sanitize_item(item)
        self.assertEqual(cleaned["inventory"]["location"], "Store Coin Stock")
        self.assertTrue(any("Store Coin Stock" in ch for ch in changes))

    def test_notes_deduplication_against_derived_title(self):
        # 1. Pure country / native country names in Notes (e.g. BELGIE, BELGIQUE, BELGIQUE TYPE, DES BELGES) -> None
        for note_val in ("BELGIE", "BELGIQUE", "BELGIQUE TYPE", "DES BELGES"):
            bel = {
                "title": "BELGIUM 1 FRANC 1951",
                "country": "Belgium",
                "year": 1951,
                "face_value": "1 Franc",
                "description_clean": note_val,
                "details": {"Notes": note_val},
            }
            c_bel, changes = CoinSanitizer.sanitize_item(bel)
            self.assertIsNone(c_bel["title"])
            self.assertIsNone(c_bel["description_clean"], f"Expected None for note '{note_val}'")
            self.assertNotIn("Notes", c_bel["details"])
            self.assertTrue(len(changes) > 0)

        # 2. Country prefix + theme in Notes ("SPAIN 82 WORLD CUP") when title has "World Cup" -> consolidated into additional_text
        spain_wc = {
            "title": "SPAIN 100 PTAS 1980 WORLD CUP",
            "country": "Spain",
            "year": 1980,
            "description_clean": "SPAIN 82 WORLD CUP",
        }
        c_swc, _ = CoinSanitizer.sanitize_item(spain_wc)
        self.assertEqual(c_swc["face_value"] if "face_value" in c_swc else c_swc["faceValue"], "100 Pesetas")
        self.assertIsNone(c_swc["title"])
        self.assertEqual(c_swc["additional_text"], "World Cup")
        self.assertIsNone(c_swc["description_clean"])

        # 3. Notes duplicating extracted title ("SCOTTISH TYPE", "SCOTTISH TYPE KEY DATE", "LOW MINTAGE SCOTTISH TYPE")
        scot1 = {
            "title": "ELIZ SHILLING 1955 SCOTTISH",
            "country": "Great Britain",
            "year": 1955,
            "face_value": "1/-",
            "description_clean": "SCOTTISH TYPE",
        }
        c_scot1, _ = CoinSanitizer.sanitize_item(scot1)
        self.assertIsNone(c_scot1["title"])
        self.assertEqual(c_scot1["additional_text"], "Scottish")
        self.assertIsNone(c_scot1["description_clean"])

        scot2 = {
            "title": "ELIZ SHILLING 1959 SCOTTISH",
            "country": "Great Britain",
            "year": 1959,
            "face_value": "1/-",
            "description_clean": "SCOTTISH TYPE KEY DATE",
        }
        c_scot2, _ = CoinSanitizer.sanitize_item(scot2)
        self.assertIsNone(c_scot2["title"])
        self.assertEqual(c_scot2["additional_text"], "Scottish - KEY DATE")
        self.assertIsNone(c_scot2["description_clean"])

        scot3 = {
            "title": "ELIZ SHILLING 1961 SCOTTISH",
            "country": "Great Britain",
            "year": 1961,
            "face_value": "1/-",
            "description_clean": "LOW MINTAGE SCOTTISH TYPE",
        }
        c_scot3, _ = CoinSanitizer.sanitize_item(scot3)
        self.assertIsNone(c_scot3["title"])
        self.assertEqual(c_scot3["additional_text"], "Scottish - LOW MINTAGE")
        self.assertIsNone(c_scot3["description_clean"])

        # 4. Multi-line note duplicating title ("UTAH \r\nD MINTMARK" when title has "UTAH")
        utah = {
            "title": "USA QUARTER DOLLAR 2007 UTAH",
            "country": "United States",
            "year": 2007,
            "face_value": "25 Cents",
            "description_clean": "UTAH \r\nD MINTMARK",
        }
        c_utah, _ = CoinSanitizer.sanitize_item(utah)
        self.assertIsNone(c_utah["title"])
        self.assertEqual(c_utah["additional_text"], "UTAH - D MINTMARK")
        self.assertIsNone(c_utah["description_clean"])

        # 5. Redundant parenthesized year in Notes ("NO DATE TYPE (1977)")
        ang = {
            "title": "ANGOLA 5 KWANZAS 1977",
            "country": "Angola",
            "year": 1977,
            "face_value": "5 Kwanzas",
            "description_clean": "NO DATE TYPE (1977)",
        }
        c_ang, _ = CoinSanitizer.sanitize_item(ang)
        self.assertIsNone(c_ang["title"])
        self.assertEqual(c_ang["additional_text"], "NO DATE TYPE")
        self.assertIsNone(c_ang["description_clean"])

        # 6. Redundant condition grade in Notes ("ENGLISH TYPE CIRC", "F  MINTMARK\r\nCIRC", "NVFINE BUT DIRTY/STAINED")
        gb_circ = {
            "title": "GEORGE VI SHILLING 1947",
            "country": "Great Britain",
            "year": 1947,
            "face_value": "1/-",
            "description_clean": "ENGLISH TYPE CIRC",
        }
        c_gbc, _ = CoinSanitizer.sanitize_item(gb_circ)
        self.assertIsNone(c_gbc["title"])
        self.assertEqual(c_gbc["additional_text"], "ENGLISH TYPE")
        self.assertIsNone(c_gbc["description_clean"])

        ger_circ = {
            "title": "GERMANY 10 PFENNIG 1978",
            "country": "Germany",
            "year": 1978,
            "face_value": "10 Pfennig",
            "description_clean": "F  MINTMARK\r\nCIRC",
        }
        c_gerc, _ = CoinSanitizer.sanitize_item(ger_circ)
        self.assertIsNone(c_gerc["title"])
        self.assertEqual(c_gerc["additional_text"], "F MINTMARK")
        self.assertIsNone(c_gerc["description_clean"])

        fic = {
            "title": "FRENCH INDO CHINA 5 CENTS 1939 DIRTY",
            "country": "French Indo China",
            "year": 1939,
            "face_value": "5 Cents",
            "description_clean": "NVFINE BUT DIRTY/STAINED",
        }
        c_fic, _ = CoinSanitizer.sanitize_item(fic)
        self.assertIsNone(c_fic["title"])
        self.assertEqual(c_fic["additional_text"], "DIRTY/STAINED")
        self.assertIsNone(c_fic["description_clean"])

        # 7. Preserve non-redundant notes that mention country in valid context
        aus_dot = {
            "title": "AUSTRALIA PENNY 1952",
            "country": "Australia",
            "year": 1952,
            "face_value": "1d",
            "description_clean": "PERTH MINT\r\n DOT AFTER AUSTRALIA",
        }
        c_aus_dot, _ = CoinSanitizer.sanitize_item(aus_dot)
        self.assertIsNone(c_aus_dot["title"])
        self.assertEqual(c_aus_dot["additional_text"], "PERTH MINT DOT AFTER AUSTRALIA")
        self.assertIsNone(c_aus_dot["description_clean"])

    def test_remaining_fallback_titles_parsed_and_nulled(self):
        # 1. Iran Imperial year 2535 (1976) -> title nulled
        iran = {
            "drupal_nid": 1,
            "title": "IRAN 10 RIALS 2535",
            "country": "Iran",
        }
        c_iran, _ = CoinSanitizer.sanitize_item(iran)
        self.assertEqual(c_iran["country"], "Iran")
        self.assertEqual(c_iran["face_value"], "10 Rials")
        self.assertEqual(c_iran["year"], 1976)
        self.assertIsNone(c_iran["title"])

        # 2. East India Co. Silver Rupee 1835 -> standalone Rupee = 1 Rupee, title nulled
        eic_s = {
            "drupal_nid": 2,
            "title": "EAST INDIA CO. SILVER RUPEE 1835",
            "country": "India",
            "year": 1835,
        }
        c_eics, _ = CoinSanitizer.sanitize_item(eic_s)
        self.assertEqual(c_eics["country"], "India")
        self.assertEqual(c_eics["face_value"], "1 Rupee")
        self.assertEqual(c_eics["year"], 1835)
        self.assertIsNone(c_eics["title"])

        # 3. Thailand Half Pai 18?? -> ½ Pai, title nulled
        thai_pai = {
            "drupal_nid": 3,
            "title": "THAILAND HALF PAI 18??",
            "country": "Thailand",
        }
        c_tp, _ = CoinSanitizer.sanitize_item(thai_pai)
        self.assertEqual(c_tp["country"], "Thailand")
        self.assertEqual(c_tp["face_value"], "½ Pai")
        self.assertIsNone(c_tp["title"])

        # 4. Egypt 40th Qirsh 1327(1913) YR 6 -> 1/40 Qirsh, 1913, title nulled
        eg_40 = {
            "drupal_nid": 4,
            "title": "EGYPT 40TH QIRSH 1327(1913) YR 6",
            "country": "Egypt",
            "year": 1913,
        }
        c_eg40, _ = CoinSanitizer.sanitize_item(eg_40)
        self.assertEqual(c_eg40["country"], "Egypt")
        self.assertEqual(c_eg40["face_value"], "1/40 Qirsh")
        self.assertEqual(c_eg40["year"], 1913)
        self.assertIsNone(c_eg40["title"])

        # 5. Egypt 5 Tenths Qirsh 1293 YR 29 -> ½ Qirsh, 1903, title nulled
        eg_5t = {
            "drupal_nid": 5,
            "title": "EGYPT 5 TENTHS QIRSH 1293 YR 29",
            "country": "Egypt",
        }
        c_eg5t, _ = CoinSanitizer.sanitize_item(eg_5t)
        self.assertEqual(c_eg5t["country"], "Egypt")
        self.assertEqual(c_eg5t["face_value"], "½ Qirsh")
        self.assertEqual(c_eg5t["year"], 1903)
        self.assertIsNone(c_eg5t["title"])

        # 6. Ireland Threepencxe 1928 -> 3d, 1928, title nulled
        ire_3d = {
            "drupal_nid": 6,
            "title": "IRELAND THREEPENCXE 1928",
            "country": "Ireland",
            "year": 1928,
        }
        c_ire, _ = CoinSanitizer.sanitize_item(ire_3d)
        self.assertEqual(c_ire["country"], "Ireland")
        self.assertEqual(c_ire["face_value"], "3d")
        self.assertEqual(c_ire["year"], 1928)
        self.assertIsNone(c_ire["title"])

        # 7. Country-specific shorthand letters: Spain 25P 1992, German 10P 1986F
        sp_25p = {
            "drupal_nid": 7,
            "title": "SPAIN 25P 1992",
            "country": "Spain",
            "denomination": "Twenty Five Pence",
            "year": 1992,
        }
        c_sp, _ = CoinSanitizer.sanitize_item(sp_25p)
        self.assertEqual(c_sp["face_value"], "25 Pesetas")
        self.assertIsNone(c_sp["title"])

        ger_10p = {
            "drupal_nid": 8,
            "title": "GERMAN 10P 1986F",
            "country": "Germany",
            "denomination": "Ten Pence",
            "year": 1986,
        }
        c_ger, _ = CoinSanitizer.sanitize_item(ger_10p)
        self.assertEqual(c_ger["face_value"], "10 Pfennig")
        self.assertIsNone(c_ger["title"])

        # 8. Bulk lot without year keeps fallback title
        bulk = {
            "drupal_nid": 9,
            "title": "Bulk Lot (~200 Halfpennies)",
            "country": "Great Britain",
            "face_value": "½d",
            "is_lot": True,
        }
        c_bulk, _ = CoinSanitizer.sanitize_item(bulk)
        self.assertEqual(c_bulk["title"], "Bulk Lot (~200 Halfpennies)")

    def test_singular_plural_and_typo_denomination_normalization(self):
        """Validates singular/plural and typo normalization for face_value and denomination across countries."""
        # 1. Belgium 10 Franc (from title) -> 10 Francs / Francs
        b1, _ = CoinSanitizer.sanitize_item({
            "title": "BELGIUM 10 FRANC 1974",
            "country": "Belgium",
            "year": 1974,
        })
        self.assertEqual(b1.get("faceValue"), "10 Francs")
        self.assertEqual(b1.get("denominationName"), "Francs")
        self.assertEqual(b1.get("faceValueInscription"), "10 Francs")
        self.assertIsNone(b1.get("title"))

        # 2. Belgium 10 Franc (existing catalog item with title=None) -> 10 Francs / Francs
        b2, _ = CoinSanitizer.sanitize_item({
            "title": None,
            "countryName": "Belgium",
            "faceValue": "10 Franc",
            "denominationName": "Franc",
            "issueYear": 1974,
        })
        self.assertEqual(b2.get("faceValue"), "10 Francs")
        self.assertEqual(b2.get("denominationName"), "Francs")
        self.assertEqual(b2.get("faceValueInscription"), "10 Francs")

        # 3. Belgium 1 Francs -> 1 Franc / Franc
        b3, _ = CoinSanitizer.sanitize_item({
            "title": None,
            "countryName": "Belgium",
            "faceValue": "1 Francs",
            "denominationName": "Francs",
            "issueYear": 1952,
        })
        self.assertEqual(b3.get("faceValue"), "1 Franc")
        self.assertEqual(b3.get("denominationName"), "Franc")

        # 4. Belgium 20 Frank -> 20 Francs / Francs
        b4, _ = CoinSanitizer.sanitize_item({
            "title": None,
            "countryName": "Belgium",
            "faceValue": "20 Frank",
            "denominationName": "Frank",
            "issueYear": 1980,
        })
        self.assertEqual(b4.get("faceValue"), "20 Francs")
        self.assertEqual(b4.get("denominationName"), "Francs")

        # 5. Portugal 2.5 Escudo -> 2½ Escudos / Escudos
        p1, _ = CoinSanitizer.sanitize_item({
            "title": None,
            "countryName": "Portugal",
            "faceValue": "2.5 Escudo",
            "denominationName": "Escudo",
            "issueYear": 1963,
        })
        self.assertEqual(p1.get("faceValue"), "2½ Escudos")
        self.assertEqual(p1.get("denominationName"), "Escudos")

        # 6. Spain 1 Pesata -> 1 Peseta / Peseta
        s1, _ = CoinSanitizer.sanitize_item({
            "title": None,
            "countryName": "Spain",
            "faceValue": "1 Pesata",
            "denominationName": "Pesata",
            "issueYear": 1966,
        })
        self.assertEqual(s1.get("faceValue"), "1 Peseta")
        self.assertEqual(s1.get("denominationName"), "Peseta")

        # 7. US Dime with faceValue "10 Cent" -> faceValue "10 Cents" while preserving denominationName "Dime"
        u1, _ = CoinSanitizer.sanitize_item({
            "title": None,
            "countryName": "United States",
            "faceValue": "10 Cent",
            "denominationName": "Dime",
            "issueYear": 1965,
        })
        self.assertEqual(u1.get("faceValue"), "10 Cents")
        self.assertEqual(u1.get("denominationName") or "Dime", "Dime")

    def test_plugin_event_hook_mode_updates_sqlite_db(self):
        import os
        import sqlite3
        import sys
        import tempfile
        from pathlib import Path

        plugin_dir = Path(__file__).parent.parent / "shared" / "src" / "commonMain" / "composeResources" / "files" / "plugins"
        sys.path.insert(0, str(plugin_dir))
        import coin_sanitizer_plugin

        with tempfile.NamedTemporaryFile(suffix=".db", delete=False) as tmp:
            db_path = tmp.name

        try:
            conn = sqlite3.connect(db_path)
            conn.execute("CREATE TABLE category (id TEXT PRIMARY KEY, name TEXT);")
            conn.execute("CREATE TABLE country (id TEXT PRIMARY KEY, iso_code TEXT, name TEXT);")
            conn.execute("CREATE TABLE country_denomination (id TEXT PRIMARY KEY, country_id TEXT, name TEXT, display_name TEXT);")
            conn.execute(
                """
                CREATE TABLE reference_item (
                    id TEXT PRIMARY KEY,
                    category_id TEXT,
                    country_id TEXT,
                    denomination_id TEXT,
                    title TEXT,
                    issue_year INTEGER,
                    issue_date TEXT,
                    face_value TEXT,
                    face_value_inscription TEXT,
                    additional_text TEXT,
                    details TEXT
                );
                """
            )
            conn.execute("INSERT INTO category VALUES ('cat_coins', 'Coins');")
            conn.execute("INSERT INTO country VALUES ('cnt_be', 'BE', 'Belgium');")
            conn.execute("INSERT INTO country_denomination VALUES ('den_be_franc', 'cnt_be', 'Franc', 'Franc');")
            conn.execute(
                """
                INSERT INTO reference_item (
                    id, category_id, country_id, denomination_id, title,
                    issue_year, issue_date, face_value, face_value_inscription, additional_text, details
                ) VALUES (
                    'ref_be_10f', 'cat_coins', 'cnt_be', 'den_be_franc', 'Belgium 10 Franc 1974',
                    1974, '1974', '10 Franc', '10 Franc', NULL, '{"Derived Title": "Belgium 10 Franc 1974"}'
                );
                """
            )
            conn.commit()
            conn.close()

            rc = coin_sanitizer_plugin.run_event_hook_mode("ref_be_10f", db_path)
            self.assertEqual(rc, 0)

            conn = sqlite3.connect(db_path)
            row = conn.execute(
                """
                SELECT r.title, r.face_value, r.face_value_inscription, d.name, r.details
                FROM reference_item r
                LEFT JOIN country_denomination d ON r.denomination_id = d.id
                WHERE r.id = 'ref_be_10f'
                """
            ).fetchone()
            conn.close()

            self.assertIsNone(row[0])  # Redundant title suppressed
            self.assertEqual(row[1], "10 Francs")
            self.assertEqual(row[2], "10 Francs")
            self.assertEqual(row[3], "Francs")
            self.assertIn("Belgium 10 Francs 1974", row[4])
        finally:
            if os.path.exists(db_path):
                os.remove(db_path)

    def test_clean_migration_file_in_place_atomic(self):
        import json
        import os
        import tempfile
        from pathlib import Path
        import sys

        sys.path.insert(0, str(Path(__file__).parent))
        from clean_migration_json import clean_migration_file

        sample = {
            "format": "omnix_common_v1",
            "version": "1.0",
            "source": "Test",
            "category": "Coins",
            "items": [
                {
                    "sku": "COIN-1",
                    "title": "1940 Great Britain pennyd",
                    "denomination": "pennyd",
                    "country": "Great Britain",
                    "status": "SOLD",
                    "sold_to": "Alice Buyer",
                    "custom_attributes": {
                        "order_id": 42,
                        "buyer": "Alice Buyer",
                        "email": "alice@example.com",
                    },
                    "inventory": {
                        "status": "SOLD",
                        "sold_to": "Alice Buyer",
                        "custom_attributes": {
                            "order_id": 42,
                            "buyer": "Alice Buyer",
                        },
                    },
                }
            ],
        }

        with tempfile.TemporaryDirectory() as tmp_dir:
            tmp_path = os.path.join(tmp_dir, "coins_coins.json")
            with open(tmp_path, "w", encoding="utf-8") as f:
                json.dump(sample, f)

            clean_migration_file(tmp_path, tmp_path)

            leftovers = [name for name in os.listdir(tmp_dir) if ".tmp." in name]
            self.assertEqual(leftovers, [])

            with open(tmp_path, "r", encoding="utf-8") as f:
                cleaned = json.load(f)

            self.assertEqual(cleaned["format"], "omnix_common_v1")
            self.assertEqual(cleaned["header"]["format"], "omnix_common_v1")
            item = cleaned["items"][0]
            self.assertIsNone(item["sold_to"])
            self.assertEqual(item["custom_attributes"], {"order_id": 42})
            self.assertIsNone(item["inventory"]["sold_to"])
            self.assertEqual(item["inventory"]["custom_attributes"], {"order_id": 42})

    def test_clean_migration_file_strips_foreign_category_sections_and_registers_section_countries(self):
        import json
        import os
        import tempfile
        from pathlib import Path
        import sys

        sys.path.insert(0, str(Path(__file__).parent))
        from clean_migration_json import clean_migration_file

        shared_gb_sections = [
            {
                "id": "sec_gb_elizabeth_ii",
                "name": "Elizabeth II",
                "country": "Great Britain",
                "category": "Coins",
                "start_year": 1953,
                "end_year": 2022,
            }
        ]

        stamps_payload = {
            "format": "omnix_common_v1",
            "version": "1.0",
            "source": "Test",
            "category": "Stamps",
            "sections": shared_gb_sections,
            "sets": [
                {
                    "id": "set_coin_foreign",
                    "name": "Half Crowns",
                    "country": "Great Britain",
                    "category": "Coins",
                }
            ],
            "items": [
                {
                    "sku": "STAMP-1",
                    "title": "1975 France Stamp",
                    "country": "France",
                    "category": "Stamps",
                    "status": "FOR_SALE",
                },
                {
                    "sku": "33274",
                    "title": "BAHRAIN O/PRINT 1NP ON ELIZ 5D",
                    "country": "World Stamps",
                    "category": "Stamps",
                    "section_name": "Elizabeth II",
                    "status": "FOR_SALE",
                },
                {
                    "sku": "35263",
                    "title": "TANGANYKA GEORGE V 2 SHILLINGs",
                    "country": "World Stamps",
                    "category": "Stamps",
                    "section_name": "George V",
                    "status": "FOR_SALE",
                },
                {
                    "sku": "33785",
                    "title": "GUERNSEY £5.00 STAMP AND COIN PRESENTATION PACK",
                    "country": "Guernsey",
                    "category": "Stamps",
                    "section_name": "Proof & Mint Sets",
                    "status": "FOR_SALE",
                },
            ],
        }

        coins_payload = {
            "format": "omnix_common_v1",
            "version": "1.0",
            "source": "Test",
            "category": "Coins",
            "sections": shared_gb_sections,
            "items": [
                {
                    "sku": "COIN-CA-1",
                    "title": "1975 10 Cents",
                    "country": "Canada",
                    "category": "Coins",
                    "status": "FOR_SALE",
                },
                {
                    "sku": "COIN-NZ-74",
                    "title": "Xth British Commonwealth Games",
                    "country": "New Zealand",
                    "category": "Coins",
                    "section_name": "Commonwealth",
                    "year": 1974,
                    "status": "FOR_SALE",
                },
                {
                    "sku": "SET-GB-70",
                    "title": "GB 1970 Proof Set",
                    "country": "COIN SETS / CASED ITEMS",
                    "category": "Coins",
                    "year": 1970,
                    "status": "FOR_SALE",
                },
                {
                    "sku": "LOT-WORLD",
                    "title": "WORLD MIXED COINS 1KG",
                    "country": "BULK COLLECTIONS",
                    "category": "Coins",
                    "status": "FOR_SALE",
                },
            ],
        }

        with tempfile.TemporaryDirectory() as tmp_dir:
            stamps_path = os.path.join(tmp_dir, "coins_stamps.json")
            coins_path = os.path.join(tmp_dir, "coins_coins.json")
            with open(stamps_path, "w", encoding="utf-8") as f:
                json.dump(stamps_payload, f)
            with open(coins_path, "w", encoding="utf-8") as f:
                json.dump(coins_payload, f)

            clean_migration_file(stamps_path, stamps_path)
            clean_migration_file(coins_path, coins_path)

            with open(stamps_path, "r", encoding="utf-8") as f:
                cleaned_stamps = json.load(f)
            with open(coins_path, "r", encoding="utf-8") as f:
                cleaned_coins = json.load(f)

            self.assertEqual(cleaned_stamps["sections"], [])
            self.assertEqual(cleaned_stamps["sets"], [])
            self.assertEqual(cleaned_stamps["header"]["sections_count"], 0)
            self.assertEqual(cleaned_stamps["header"]["sets_count"], 0)
            for it in cleaned_stamps["items"]:
                self.assertIsNone(it.get("section_name"))
            stamp_countries = [c["name"] for c in cleaned_stamps["countries"]]
            self.assertEqual(sorted(stamp_countries), ["Bahrain", "France", "Guernsey", "Tanganyika"])

            self.assertEqual(len(cleaned_coins["sections"]), 3)
            self.assertEqual(cleaned_coins["header"]["sections_count"], 3)
            by_name = {s["name"]: s for s in cleaned_coins["sections"]}
            self.assertEqual(by_name["Elizabeth II"]["id"], "sec_gb_elizabeth_ii")
            self.assertEqual(by_name["Proof & Mint Sets"]["country"], None)
            self.assertTrue(by_name["Proof & Mint Sets"]["applies_to_all_countries"])
            self.assertEqual(by_name["Bulk Lots & Accumulations"]["country"], None)
            self.assertTrue(by_name["Bulk Lots & Accumulations"]["applies_to_all_countries"])
            nz_item = next(it for it in cleaned_coins["items"] if it["sku"] == "COIN-NZ-74")
            self.assertIsNone(nz_item["section_name"])
            coin_countries = [c["name"] for c in cleaned_coins["countries"]]
            self.assertIn("Canada", coin_countries)
            self.assertIn("Great Britain", coin_countries)
            self.assertEqual(cleaned_coins["header"]["sets_count"], 2)
            self.assertEqual(len(cleaned_coins["sets"]), 2)
            set_types_by_code = {s["code"]: s["set_type"] for s in cleaned_coins["sets"]}
            self.assertEqual(set_types_by_code.get("SET-GB-70"), "SERIES")
            self.assertEqual(set_types_by_code.get("LOT-WORLD"), "LOT")

    def test_clean_migration_file_skips_unused_circ_and_scrubs_unformatted_pii(self):
        import json
        import os
        import tempfile
        from pathlib import Path
        import sys

        sys.path.insert(0, str(Path(__file__).parent))
        from clean_migration_json import clean_migration_file

        raw_payload = {
            "source": "Coins on a Budget",
            "category": "Stamps",
            "conditions": [{"code": "UNC", "name": "Uncirculated"}],
            "items": [
                {
                    "sku": "STAMP-100",
                    "title": "1980 Penny Black Tribute",
                    "country": "Great Britain",
                    "category": "Stamps",
                    "condition_grade": "UNC",
                    "status": "SOLD",
                    "sold_to": "Jane Doe",
                    "buyer_email": "jane@example.com",
                    "customer_id": 77,
                    "custom_attributes": {
                        "order_id": 42,
                        "billing_address": "1 High Street",
                    },
                }
            ],
        }

        with tempfile.TemporaryDirectory() as tmp_dir:
            src_path = os.path.join(tmp_dir, "raw.json")
            out_path = os.path.join(tmp_dir, "cleaned.json")
            with open(src_path, "w", encoding="utf-8") as f:
                json.dump(raw_payload, f)

            clean_migration_file(src_path, out_path)
            with open(out_path, "r", encoding="utf-8") as f:
                cleaned = json.load(f)

            self.assertEqual([c["code"] for c in cleaned["conditions"]], ["UNC"])
            item = cleaned["items"][0]
            self.assertIsNone(item["sold_to"])
            self.assertNotIn("buyer_email", item)
            self.assertNotIn("customer_id", item)
            self.assertEqual(item["custom_attributes"], {"order_id": 42})

    def test_sanitize_item_strips_non_gb_monarch_and_non_coin_proof_set_sections(self):
        stamp_monarch, _ = CoinSanitizer.sanitize_item({
            "sku": "33274",
            "title": "BAHRAIN O/PRINT 1NP ON ELIZ 5D",
            "category": "Stamps",
            "country": "World Stamps",
            "section_name": "Elizabeth II",
        })
        self.assertIsNone(stamp_monarch["section_name"])

        stamp_proof, _ = CoinSanitizer.sanitize_item({
            "sku": "33785",
            "title": "GUERNSEY £5.00 STAMP AND COIN PRESENTATION PACK",
            "category": "Stamps",
            "country": "Guernsey",
            "section_name": "Proof & Mint Sets",
        })
        self.assertIsNone(stamp_proof["section_name"])

        medal_pseudo, _ = CoinSanitizer.sanitize_item({
            "sku": "18966",
            "title": "royal wedding medallion 1981",
            "category": "Medals_Tokens",
            "country": "COIN SETS / CASED ITEMS",
        })
        self.assertIsNone(medal_pseudo.get("section_name"))

        world_bulk, _ = CoinSanitizer.sanitize_item({
            "sku": "LOT-WORLD",
            "title": "WORLD MIXED COINS 1KG",
            "category": "Coins",
            "country": "BULK COLLECTIONS",
        })
        self.assertEqual(world_bulk["section_name"], "Bulk Lots & Accumulations")

        nz_commonwealth, _ = CoinSanitizer.sanitize_item({
            "sku": "11916",
            "title": "Xth British Commonwealth Games",
            "category": "Coins",
            "country": "New Zealand",
            "section_name": "Commonwealth",
            "year": 1974,
        })
        self.assertIsNone(nz_commonwealth["section_name"])

        gb_elizabeth, _ = CoinSanitizer.sanitize_item({
            "sku": "COIN-GB-75",
            "title": "1975 10 New Pence",
            "category": "Coins",
            "country": "Great Britain",
            "section_name": "Elizabeth II",
            "year": 1975,
        })
        self.assertEqual(gb_elizabeth["section_name"], "Elizabeth II")

    def test_tokens_medallions_pseudo_country_eliminated_and_inferred(self):
        cases = [
            ("33803", "QUEEN ELIZABETH 80TH B/DAY MEDALLION", "Great Britain"),
            ("177", "NURNBURGER TOKEN", "Germany"),
            ("178", "CAMBRIDGE MD USA TOKEN", "United States"),
            ("24471", "FRENCH TELEPHONE TOKEN 1937", "France"),
            ("29655", "GETTONE TOKEN", "Italy"),
            ("32007", "JINLING HOTEL CHINA MEDALLION/TOKEN", "China"),
            ("33281", "ISRAEL TELEPHONE TOKEN", "Israel"),
            ("1924", "NEUE KRONEN ZEITUNG TOKEN", "Austria"),
            ("28903", "TABLE TENNIS MEDAL", None),
        ]
        for sku, title, expected_country in cases:
            cleaned, _ = CoinSanitizer.sanitize_item({
                "sku": sku,
                "title": title,
                "category": "Medals_Tokens",
                "country": "Tokens/ Medallions",
            })
            self.assertEqual(cleaned.get("country"), expected_country, f"Failed for {title}")
            self.assertEqual(cleaned.get("countryName"), expected_country, f"Failed for {title}")

    def test_world_banknotes_pseudo_country_eliminated_and_inferred(self):
        cases = [
            ("35186", "BURMA 1 KYAT", None, "Myanmar"),
            ("35190", "BRAZIL 1000 CRUZADOS OVERPRINTED ONE NEW CRUZADO", None, "Brazil"),
            ("30788", None, "TAJIKSTAN", "Tajikistan"),
            ("30894", "UZBEKISTAN 500 & 200 CYM", None, "Uzbekistan"),
            ("31371", None, "KENYA SHILLINGI CRISP", "Kenya"),
            ("31373", None, "NIGERIA CRISP - HAS A COUPLE OF FOLDS", "Nigeria"),
            ("31382", "BELARUS FIFTY KAHEEK 1992", None, "Belarus"),
            ("31402", "LEBANON 1 livre", None, "Lebanon"),
            ("35197", "MALAYSIA 1 RINGGITT", None, "Malaysia"),
            ("35205", "BANGLEDESH TEN TAKA", None, "Bangladesh"),
            ("35210", None, "BULGARIA - LIGHT CREASES SOME STAINING", "Bulgaria"),
            ("35215", None, "POLAND", "Poland"),
            ("35329", "BIAFRA 1 POUND CRISP AND CLEAN", None, "Biafra"),
            ("35336", "BRITISH ARMED FORCES VOUCHERS CRISP & CLEAN", None, "Great Britain"),
            ("35574", None, "DANSKE BANK NORTHERN IRELAND NOTE", "Great Britain"),
            ("35709", None, "cayman islands x - consecutive numbers", "Cayman Islands"),
            ("30878", "GALT PLAY MONEY X 8", None, None),
            ("35320", "DE LA RUE TEST NOTE CRISP AND CLEAN", None, None),
        ]
        for sku, title, additional_text, expected_country in cases:
            cleaned, _ = CoinSanitizer.sanitize_item({
                "sku": sku,
                "title": title,
                "additional_text": additional_text,
                "category": "Banknotes",
                "country": "World Banknotes",
            })
            self.assertEqual(cleaned.get("country"), expected_country, f"Failed for {sku} ({title or additional_text})")
            self.assertEqual(cleaned.get("countryName"), expected_country, f"Failed for {sku} ({title or additional_text})")

        # Regression: re-sanitizing a titleless item with existing face_value (e.g. '100 Rupees')
        # must NOT downgrade face_value to '1 Rupee' via standalone-unit inference.
        india_100, _ = CoinSanitizer.sanitize_item({
            "drupal_nid": 31422,
            "sku": "31422",
            "title": None,
            "denomination": "Rupees",
            "face_value": "100 Rupees",
            "year": 2007,
            "additional_text": "INDIA CRISP - PIN HOLES CENTER FOLD",
            "category": "Banknotes",
            "country": "World Banknotes",
        })
        self.assertEqual(india_100.get("country"), "India")
        self.assertEqual(india_100.get("face_value"), "100 Rupees")
        self.assertEqual(india_100.get("face_value_num"), 100.0)

    def test_world_stamps_pseudo_country_eliminated_and_inferred(self):
        cases = [
            ("7531", "NETHERLANDS USED STAMP COLLECTION", "Netherlands"),
            ("28440", "PAPUA & NEW GUINEA 5D PART SHEET", "Papua New Guinea"),
            ("28525", "PORTUGAL USED STAMP COLLECTION", "Portugal"),
            ("29069", "ARGENTINA USED STAMP COLLECTION", "Argentina"),
            ("29077", "CZECHOSLOVAKIA MMINT AND USED STAMP", "Czechoslovakia"),
            ("31832", "DENMARK USED STAMP COLLECTION", "Denmark"),
            ("31833", "HUNGARY USED STAMP COLLECTION", "Hungary"),
            ("33274", "BAHRAIN O/PRINT 1NP ON ELIZ 5D", "Bahrain"),
            ("35253", "ZIMBABWE USED STAMPS", "Zimbabwe"),
            ("35254", "ZAMBIA USED STAMPS", "Zambia"),
            ("35260", "NYASALAND STH RHODESIA NTH RHODESIA MINT 6Ds", "Rhodesia & Nyasaland"),
            ("35263", "TANGANYKA GEORGE V 2 SHILLINGs", "Tanganyika"),
            ("35266", "SOUTH WEST AFRICA USED STAMPS", "South West Africa"),
            ("35275", "BECHUANALAND & BOTSWANA STAMPS", "Botswana"),
            ("36820", "KENYA UGANDA TANGANIKA USED", "Kenya, Uganda & Tanganyika"),
            ("36823", "MALTA MINT & USED STAMPS", "Malta"),
            ("36826", "JAMAICA USED STAMP COLLECTION", "Jamaica"),
            ("36836", "YUGOSLAVIA USED STAMP COLLECTION", "Yugoslavia"),
            ("37025", "TUNISIA MINT/USED STAMP COLLECTION", "Tunisia"),
            ("28535", "COINS MEDALS STAMPS ON WORLD STAMP COLLECTION", None),
            ("33759", "FLOWERS AND PLANTS ON WORLD STAMPS", None),
            ("36818", "AIRCRAFT ON USED WORLD STAMPS ##", None),
        ]
        for sku, title, expected_country in cases:
            cleaned, _ = CoinSanitizer.sanitize_item({
                "sku": sku,
                "title": title,
                "category": "Stamps",
                "country": "World Stamps",
            })
            self.assertEqual(cleaned.get("country"), expected_country, f"Failed for {sku} ({title})")
            self.assertEqual(cleaned.get("countryName"), expected_country, f"Failed for {sku} ({title})")

    def test_british_sovereign_family_preserves_sovereign_face_values(self):
        cases = [
            ("1 Sovereign (Elizabeth II)", "1sovereign", "British sovereign", "Sovereign", "£1", 240.0, "Sovereign"),
            ("1/2 Sovereign (Elizabeth II)", "1/2", "British sovereign", "Half Sovereign", "10/-", 120.0, "Half Sovereign"),
            ("½ Sovereign (Elizabeth II)", "½", "British sovereign", "Half Sovereign", "10/-", 120.0, "Half Sovereign"),
            ("Half Sovereign (Elizabeth II)", "1/2", "British sovereign", "Half Sovereign", "10/-", 120.0, "Half Sovereign"),
            ("Elizabeth II", "1/2", "British sovereign", "Half Sovereign", "10/-", 120.0, "Half Sovereign"),
            ("1/4 Sovereign (Elizabeth II)", "1/4", "British sovereign", "Quarter Sovereign", "¼ Sovereign", 60.0, "Quarter Sovereign"),
            ("2 Sovereigns (Elizabeth II)", "2", "British sovereign", "Two Sovereigns", "£2", 480.0, "Two Pounds"),
            ("5 Sovereigns (Elizabeth II)", "5", "British sovereign", "Five Sovereigns", "£5", 1200.0, "Five Pounds"),
        ]
        for title, fv, denom, exp_denom, exp_fv, exp_num, exp_insc in cases:
            cleaned, _ = CoinSanitizer.sanitize_item({
                "title": title,
                "countryName": "Great Britain",
                "faceValue": fv,
                "denominationName": denom,
                "issueYear": 1957,
            })
            self.assertEqual(cleaned.get("denominationName"), exp_denom, f"Denom mismatch for {title}")
            self.assertEqual(cleaned.get("faceValue"), exp_fv, f"Face value mismatch for {title}")
            self.assertEqual(cleaned.get("faceValueNum"), exp_num, f"Face value num mismatch for {title}")
            self.assertEqual(cleaned.get("faceValueInscription"), exp_insc, f"Inscription mismatch for {title}")

    def test_colnect_british_penny_and_shilling_multiples_not_collapsed_to_1d(self):
        cases = [
            ("1/4 Penny (Farthing)", "1/4", "British old penny", 1953, "Farthing", "¼d", 0.25),
            ("1/2 Penny", "1/2", "British old penny", 1953, "Halfpenny", "½d", 0.5),
            ("1 Penny", "1", "British old penny", 1953, "Penny", "1d", 1.0),
            ("2 Pence (Maundy)", "2", "British old penny", 1953, "Twopence", "2d", 2.0),
            ("3 Pence (Elizabeth II)", "3", "British old penny", 1953, "Threepence", "3d", 3.0),
            ("3d (George VI)", "3d", "Penny", 1945, "Threepence", "3d", 3.0),
            ("Elizabeth II", "3", "British old penny", 1953, "Threepence", "3d", 3.0),
            ("4 Pence (Maundy)", "4", "British old penny", 1953, "Fourpence", "4d", 4.0),
            ("6 Pence (Elizabeth II)", "6", "British old penny", 1953, "Sixpence", "6d", 6.0),
            ("1 Shilling", "1", "British shilling", 1953, "Shilling", "1/-", 12.0),
            ("2 Shillings", "2", "British shilling", 1953, "Two Shillings", "2/-", 24.0),
            ("2½ Shillings (Half Crown)", "2.5", "British shilling", 1953, "Half Crown", "2/6", 30.0),
            ("Two Shillings & Sixpence", "2/6", "British shilling", 1953, "Half Crown", "2/6", 30.0),
            ("2s and 6d", "2/6", "British shilling", 1953, "Half Crown", "2/6", 30.0),
            ("5 Shillings (Crown)", "5", "British shilling", 1953, "Crown", "5/-", 60.0),
            ("1/2 New Penny", "1/2", "British new penny", 1971, "Half Penny", "½p", 0.5),
            ("1 New Penny", "1", "British new penny", 1971, "One Penny", "1p", 1.0),
            ("2 New Pence", "2", "British new penny", 1971, "Two Pence", "2p", 2.0),
            ("5 New Pence", "5", "British new penny", 1971, "Five Pence", "5p", 5.0),
            ("10 New Pence", "10", "British new penny", 1971, "Ten Pence", "10p", 10.0),
            ("20 Pence", "20", "British penny", 1982, "Twenty Pence", "20p", 20.0),
            ("50 New Pence", "50", "British new penny", 1971, "Fifty Pence", "50p", 50.0),
            ("1 Pound (Elizabeth II)", "1", "British pound", 1983, "One Pound", "£1", 100.0),
            ("2 Pounds (Elizabeth II)", "2 Pounds", "British pound", 1998, "Two Pounds", "£2", 200.0),
            ("5 Pounds (Elizabeth II)", "5 Pounds", "British pound", 1990, "Five Pounds", "£5", 500.0),
            ("Elizabeth II", "2", "British pound", 1998, "Two Pounds", "£2", 200.0),
            ("Elizabeth II", "5", "British pound", 1990, "Five Pounds", "£5", 500.0),
            (None, "2 Pounds", "Pounds", 1998, "Two Pounds", "£2", 200.0),
            (None, "5 Pounds", "Pounds", 1990, "Five Pounds", "£5", 500.0),
            (None, "1/2 Sovereign", "Sovereign", 1957, "Half Sovereign", "10/-", 120.0),
        ]
        for title, fv, denom, yr, exp_denom, exp_fv, exp_num in cases:
            cleaned, _ = CoinSanitizer.sanitize_item({
                "title": title,
                "countryName": "Great Britain",
                "faceValue": fv,
                "denominationName": denom,
                "issueYear": yr,
            })
            self.assertEqual(cleaned.get("denominationName"), exp_denom, f"Denom mismatch for {title} ({denom})")
            self.assertEqual(cleaned.get("faceValue"), exp_fv, f"Face value mismatch for {title} ({denom})")
            self.assertEqual(cleaned.get("faceValueNum"), exp_num, f"Face value num mismatch for {title} ({denom})")

    def test_distinguishing_parenthetical_moved_cleanly_to_additional_text(self):
        cleaned, _ = CoinSanitizer.sanitize_item({
            "title": "1 Farthing (George VI, Ind: Imp:)",
            "countryName": "Great Britain",
            "faceValue": "1/4",
            "denominationName": "British old penny",
            "issueYear": 1945,
        })
        self.assertIsNone(cleaned.get("title"))
        self.assertEqual(cleaned.get("denominationName"), "Farthing")
        self.assertEqual(cleaned.get("faceValue"), "¼d")
        self.assertEqual(cleaned.get("additional_text"), "Ind: Imp:")

    def test_structured_world_denomination_symbol_preserved_on_sanitize(self):
        # Australian 2c imported via Colnect with structured denomination symbol "c"
        cleaned_2c, _ = CoinSanitizer.sanitize_item({
            "title": "2 Cents (Elizabeth II)",
            "countryName": "Australia",
            "denominationName": "Australian cent",
            "denominationSymbol": "c",
            "faceValue": "2",
            "faceValueNum": 2.0,
            "issueYear": 1966,
        })
        self.assertIsNone(cleaned_2c.get("title"))
        self.assertEqual(cleaned_2c.get("denominationName"), "Australian cent")
        self.assertEqual(cleaned_2c.get("faceValue"), "2")
        self.assertEqual(cleaned_2c.get("faceValueNum"), 2.0)

        # Australian $1 imported via Colnect with structured denomination symbol "$" and multiplier 100
        cleaned_1d, _ = CoinSanitizer.sanitize_item({
            "title": "1 Dollar (Elizabeth II)",
            "countryName": "Australia",
            "denominationName": "Australian dollar",
            "denominationSymbol": "$",
            "faceValue": "1",
            "faceValueNum": 100.0,
            "issueYear": 1984,
        })
        self.assertIsNone(cleaned_1d.get("title"))
        self.assertEqual(cleaned_1d.get("denominationName"), "Australian dollar")
        self.assertEqual(cleaned_1d.get("faceValue"), "1")
        self.assertEqual(cleaned_1d.get("faceValueNum"), 100.0)


if __name__ == "__main__":
    unittest.main()
