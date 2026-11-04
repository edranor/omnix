/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.importer

/**
 * Embedded JavaScript runtime script for converting Omnix Catalog Format (OCF)
 * JSON feeds into standard Omnix Native JSON (OmnixExportData schema v2).
 *
 * Note: Must remain in sync with .
 */
object OcfScript {
    val SCRIPT =
        """
        /**
         * Omnix Catalog Format (OCF) to Omnix JSON Import Adapter.
         *
         * Transforms flat, human-readable e-commerce catalog JSON (OCF) into
         * Omnix Native JSON (OmnixExportData schema v2) for ingestion by OmnixJsonImporter.
         */

        if (typeof cleanItem === 'undefined') {
            var cleanItem = function(item) {
                return item;
            };
        }

        function sanitizeValue(inputVal) {
            if (inputVal === null || inputVal === undefined) return '';
            var cleaned = String(inputVal);
            cleaned = cleaned.replace(/&amp;/g, '&').replace(/&quot;/g, '"').replace(/&lt;/g, '<').replace(/&gt;/g, '>');
            cleaned = cleaned.replace(/<br\s*\/?>/gi, ' ');
            cleaned = cleaned.replace(/<[^>]*>/g, '');
            cleaned = cleaned.replace(/\[\/?(b|i|u|url|img|color|size|font|quote|code|list|\*)(=[^\]]+)?\]/gi, '');
            cleaned = cleaned.trim().replace(/^%+/, '');
            cleaned = cleaned.replace(/\s{2,}/g, ' ').trim();
            return cleaned;
        }

        function formatFaceValueUnicode(val) {
            if (!val) return val;
            var s = String(val);
            s = s.replace(/\b(\d+)\s*[-\s]\s*1\/2\b/g, '$1½');
            s = s.replace(/\b(\d+)\s*[-\s]\s*1\/4\b/g, '$1¼');
            s = s.replace(/\b(\d+)\s*[-\s]\s*3\/4\b/g, '$1¾');
            s = s.replace(/\b(\d+)\s*[-\s]\s*1\/3\b/g, '$1⅓');
            s = s.replace(/\b(\d+)\s*[-\s]\s*2\/3\b/g, '$1⅔');
            s = s.replace(/\b(\d+)\s*[-\s]\s*1\/5\b/g, '$1⅕');
            s = s.replace(/\b(\d+)\s*[-\s]\s*2\/5\b/g, '$1⅖');
            s = s.replace(/\b(\d+)\s*[-\s]\s*3\/5\b/g, '$1⅗');
            s = s.replace(/\b(\d+)\s*[-\s]\s*4\/5\b/g, '$1⅘');
            s = s.replace(/\b(\d+)\s*[-\s]\s*1\/6\b/g, '$1⅙');
            s = s.replace(/\b(\d+)\s*[-\s]\s*5\/6\b/g, '$1⅚');
            s = s.replace(/\b(\d+)\s*[-\s]\s*1\/8\b/g, '$1⅛');
            s = s.replace(/\b(\d+)\s*[-\s]\s*3\/8\b/g, '$1⅜');
            s = s.replace(/\b(\d+)\s*[-\s]\s*5\/8\b/g, '$1⅝');
            s = s.replace(/\b(\d+)\s*[-\s]\s*7\/8\b/g, '$1⅞');

            s = s.replace(/\b(?:1\/2|5\/10)\b|(?:1\/2|5\/10)(?=[a-zA-Z])/g, '½');
            s = s.replace(/\b1\/4\b|1\/4(?=[a-zA-Z])/g, '¼');
            s = s.replace(/\b3\/4\b|3\/4(?=[a-zA-Z])/g, '¾');
            s = s.replace(/\b1\/3\b|1\/3(?=[a-zA-Z])/g, '⅓');
            s = s.replace(/\b2\/3\b|2\/3(?=[a-zA-Z])/g, '⅔');
            s = s.replace(/\b1\/5\b|1\/5(?=[a-zA-Z])/g, '⅕');
            s = s.replace(/\b2\/5\b|2\/5(?=[a-zA-Z])/g, '⅖');
            s = s.replace(/\b3\/5\b|3\/5(?=[a-zA-Z])/g, '⅗');
            s = s.replace(/\b4\/5\b|4\/5(?=[a-zA-Z])/g, '⅘');
            s = s.replace(/\b1\/6\b|1\/6(?=[a-zA-Z])/g, '⅙');
            s = s.replace(/\b5\/6\b|5\/6(?=[a-zA-Z])/g, '⅚');
            s = s.replace(/\b1\/8\b|1\/8(?=[a-zA-Z])/g, '⅛');
            s = s.replace(/\b3\/8\b|3\/8(?=[a-zA-Z])/g, '⅜');
            s = s.replace(/\b5\/8\b|5\/8(?=[a-zA-Z])/g, '⅝');
            s = s.replace(/\b7\/8\b|7\/8(?=[a-zA-Z])/g, '⅞');

            return s;
        }

        function md5(string) {
            var hash = 0;
            for (var i = 0; i < string.length; i++) {
                var char = string.charCodeAt(i);
                hash = (hash << 5) - hash + char;
                hash = hash & hash;
            }
            return (hash >>> 0).toString(16).padStart(8, '0');
        }

        function uuidv4() {
            return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, function(c) {
                var r = Math.random() * 16 | 0, v = c === 'x' ? r : (r & 0x3 | 0x8);
                return v.toString(16);
            });
        }

        function normalizeTitleCase(str) {
            if (!str) return '';
            var s = String(str).trim();
            if (s.length === 0) return '';

            // Exception acronyms
            var upper = s.toUpperCase();
            if (upper === 'UK') return 'United Kingdom';
            if (upper === 'USA' || upper === 'U.S.A.') return 'United States';
            if (upper === 'USSR' || upper === 'U.S.S.R.') return 'Soviet Union';
            if (upper === 'UAE' || upper === 'U.A.E.') return 'United Arab Emirates';
            if (upper === 'GREAT BRITAIN') return 'Great Britain';

            // If the string is all uppercase or all lowercase, title-case words
            if (s === upper || s === s.toLowerCase()) {
                return s.toLowerCase().replace(/\b([a-z])/g, function(letter) {
                    return letter.toUpperCase();
                });
            }
            return s;
        }

        function normalizeCategoryName(rawCat) {
            if (!rawCat) return 'Coins';
            var clean = sanitizeValue(rawCat).toLowerCase();
            if (clean.indexOf('coin') !== -1) return 'Coins';
            if (clean.indexOf('banknote') !== -1 || clean.indexOf('note') !== -1 || clean.indexOf('paper money') !== -1) return 'Banknotes';
            if (clean.indexOf('stamp') !== -1) return 'Stamps';
            if (clean.indexOf('medal') !== -1 || clean.indexOf('token') !== -1) return 'Medals & Tokens';
            if (clean.indexOf('comic') !== -1) return 'Comics';
            if (clean.indexOf('postcard') !== -1) return 'Postcards';

            return normalizeTitleCase(rawCat);
        }

        var ISO_COUNTRY_CODES = {
            "AFGHANISTAN": "AF", "AFGANISTAN": "AF", "ALBANIA": "AL", "ALGERIA": "DZ", "ANDORRA": "AD", "ANGOLA": "AO",
            "ARGENTINA": "AR", "ARMENIA": "AM", "ARUBA": "AW", "AUSTRALIA": "AU", "AUSTRIA": "AT",
            "AZERBAIJAN": "AZ", "BAHAMAS": "BS", "BAHRAIN": "BH", "BANGLADESH": "BD", "BARBADOS": "BB",
            "BELARUS": "BY", "BELGIUM": "BE", "BELGIUM CONGO": "CD", "BELIZE": "BZ", "BENIN": "BJ",
            "BERMUDA": "BM", "BHUTAN": "BT", "BOLIVIA": "BO", "BOTSWANA": "BW", "BRASIL": "BR",
            "BRAZIL": "BR", "BRITISH CARIBBEAN TERR": "XC", "BRITISH CARIBBEAN TERR.": "XC",
            "BRITISH CARIBBEAN TERRITORIES": "XC", "BRITISH VIRGIN ISLANDS": "VG", "BRITISH HONDURAS": "HN",
            "BRITISH WEST AFRICA": "XW", "BRUNEI": "BN", "BULGARIA": "BG", "BURKINA FASO": "BF",
            "BURUNDI": "BI", "CAMBODIA": "KH", "CAMEROON": "CM", "CAMEROUN": "CM", "CANADA": "CA", "CAPE VERDE": "CV",
            "CAYMAN ISLAND": "KY", "CAYMAN ISLANDS": "KY", "CAYMEN": "KY", "CAYMEN ISLAND": "KY", "CAYMEN ISLANDS": "KY", "CENTRAL AFRICAN STATES": "XF",
            "CHANNEL ISLANDS": "GG", "CHANNEL ISLAND": "GG", "CHILE": "CL", "CHINA": "CN", "CHINA PEOPLES REP": "CN", "COLOMBIA": "CO",
            "CONGO": "CG", "CONGO DEMOCRATIC REPUBLIC": "CD", "CONGO DEMORCRATIC REPUBLIC": "CD", "COOK ISLAND": "CK", "COOK ISLANDS": "CK",
            "COSTA RICA": "CR", "CROATIA": "HR", "CUBA": "CU", "CURACAO": "CW", "CYPRUS": "CY",
            "CZECH REPUBLIC": "CZ", "CZECH SLOVAK FED REP": "CZ", "CZECH SOCIALIST REPUBLIC": "CZ",
            "CZECHOSLOVAKIA": "CZ", "DENMARK": "DK", "DOMINICA": "DM", "DOMINICAN REP": "DO", "DOMINICAN REP.": "DO", "DOMINICAN REPUBLIC": "DO",
            "EAST AFRICA": "XE", "EAST AFRICA & UGANDA": "XE", "EAST AFRICA PROTECTORATE": "XE", "EAST AFRICA & UGANDA PROTECTORATE": "XE", "EAST AFRICAN": "XE",
            "EAST CARIBBEAN STATES": "XC", "EAST CARIBBEAN TERRITORIES": "XC", "EAST CARRIBEAN TERRITORIES": "XC", "EAST CARIBEAN TERRITORIES": "XC",
            "EAST GERMANY": "DD", "GERMAN DEMOCRATIC REPUBLIC": "DD", "GDR": "DD", "DDR": "DD",
            "EAST INDIA COMPANY": "IN", "EAST INDIA CO": "IN", "EAST INDIA CO.": "IN",
            "ECUADOR": "EC", "EGYPT": "EG", "EL SALVADOR": "SV", "EQUATORIAL AFRICAN STATES": "XF",
            "ERITREA": "ER", "ESTONIA": "EE", "ETHIOPIA": "ET", "FALKLANDS": "FK", "FALKLAND ISLAND": "FK",
            "FALKLAND ISLANDS": "FK", "FIJI": "FJ", "FINLAND": "FI", "FRANCE": "FR",
            "FRENCH EQUATORIAL AFRICA": "XF", "FRENCH INDO CHINA": "VN", "FRENCH INDOCHINA": "VN", "FRENCH COCHIN-CHINA": "VN", "FRENCH OVERSEAS TERR": "FR",
            "FRENCH OVERSEAS TERR.": "FR", "FRENCH POLYNESIA": "PF", "POLYNESIA": "PF", "FRENCH OCEANIA": "PF", "FRENCH SOMALIA": "DJ", "FRENCH SOMALILAND": "DJ",
            "FRENCH GUIANA": "GF", "FRENCH WEST AFRICA": "XW", "GAMBIA": "GM", "GEORGIA": "GE", "GERMANY": "DE", "GERMAN STATES": "DE", "GERMAN EMPIRE": "DE",
            "GHANA": "GH", "GIBRALTAR": "GI", "GIBRALTER": "GI", "GREAT BRITAIN": "GB",
            "UNITED KINGDOM": "GB", "UK": "GB", "ENGLAND": "GB", "GREECE": "GR", "GUATEMALA": "GT",
            "GUERNSEY": "GG", "GUYANA": "GY", "HAITI": "HT", "HONDURAS": "HN", "HONG KONG": "HK",
            "HONGKONG": "HK", "HUNGARY": "HU", "ICELAND": "IS", "INDIA": "IN",
            "INDIA STATES": "IN", "KUTCH": "IN", "CUTCH": "IN", "KUTCH STATE": "IN", "CUTCH STATE": "IN", "INDO CHINA": "VN", "INDONESIA": "ID", "IRAN": "IR",
            "IRAQ": "IQ", "IRELAND": "IE", "EIRE": "IE", "ISLE OF MAN": "IM", "ISRAEL": "IL",
            "ITALY": "IT", "ITALY & STATES": "IT", "JAMAICA": "JM", "JAPAN": "JP", "JERSEY": "JE",
            "JORDAN": "JO", "JORDON": "JO", "KAZAKHSTAN": "KZ", "KENYA": "KE", "KIRIBATI": "KI",
            "KUWAIT": "KW", "LAOS": "LA", "LATVIA": "LV", "LEBANON": "LB", "LESOTHO": "LS",
            "LIBERIA": "LR", "LIBYA": "LY", "LITHUANIA": "LT", "LUXEMBOURG": "LU", "MACAO": "MO",
            "MACEDONIA": "MK", "NORTH MACEDONIA": "MK", "MADAGASCAR": "MG", "MALAGASY": "MG", "MALAWI": "MW",
            "MALAYA": "MY", "MALAYA & BRITISH BORNEO": "MY", "MALAYA BRITISH BORNEO": "MY", "MALAY BRIT BORNEO": "MY", "MALAY BRITISH BORNEO": "MY", "MALAYA BRIT BORNEO": "MY", "MALAYSIA": "MY", "MALDIVES": "MV",
            "MALI": "ML", "MALTA": "MT", "MAURITIUS": "MU", "MEXICO": "MX", "MOLDOVA": "MD",
            "MONACO": "MC", "MONGOLIA": "MN", "MONTENEGRO": "ME", "MOROCCO": "MA",
            "MOZAMBIQUE": "MZ", "MUSCAT & OBAN": "OM", "MUSCAT & OMAN": "OM", "MUSCAT AND OMAN": "OM",
            "MYANMAR": "MM", "BURMA": "MM", "NAMIBIA": "NA", "NEPAL": "NP", "NETHERLANDS": "NL",
            "NETHERLANDS ANTILLES": "AN", "NETHERLANDS EAST INDIES": "ID", "NETHERLAND EAST INDIES": "ID", "DUTCH EAST INDIES": "ID", "NEW CALEDONIA": "NC",
            "NEW HEBRIDES": "VU", "NEW ZEALAND": "NZ", "NEWZEALAND": "NZ", "NEWFOUNDLAND": "CA",
            "NICARAGUA": "NI", "NIGERIA": "NG", "NORTH KOREA": "KP", "DPRK": "KP", "NORWAY": "NO", "NOVA SCOTIA": "CA",
            "OMAN": "OM", "PAKISTAN": "PK", "PALESTINE": "PS", "PANAMA": "PA",
            "PAPUA NEW GUINEA": "PG", "PAPUA & NEW GUINEA": "PG", "PAPUA AND NEW GUINEA": "PG", "PARAGUAY": "PY",
            "PERU": "PE", "PHILIPPINES": "PH", "PHILIPINES": "PH", "PHILLIPINES": "PH", "PITCAIRN ISLAND": "PN",
            "PITCAIRN ISLANDS": "PN", "POLAND": "PL", "PORTUGAL": "PT", "PORTUGUESE INDIA": "IN",
            "PRUSSIA": "DE", "PREUSSEN": "DE", "QATAR": "QA", "REUNION": "RE", "RHODESIA": "ZW",
            "RHODESIA & NYASALAND": "ZW", "ROMANIA": "RO", "RUMANIA": "RO", "ROUMANIA": "RO", "RUSSIA": "RU", "SOVIET UNION": "SU",
            "USSR": "SU", "RWANDA": "RW", "SAMOA": "WS", "WESTERN SAMOA": "WS", "SAN MARINO": "SM", "SANMARINO": "SM", "SAUDI ARABIA": "SA",
            "SERBIA": "RS", "SEYCHELLES": "SC", "SIERRA LEONE": "SL", "SINGAPORE": "SG",
            "SLOVAKIA": "SK", "SLOAKIA": "SK", "SLOVAK REPUBLIC": "SK", "SLOVENIA": "SI", "SOLOMON ISLANDS": "SB", "SOLOMON ISLAND": "SB", "SOMALIA": "SO",
            "SOUTH AFRICA": "ZA", "SOUTH ARABIA": "YE", "SOUTH KOREA": "KR", "KOREA": "KR", "ROK": "KR", "REPUBLIC OF KOREA": "KR", "SOUTHERN RHODESIA": "ZW",
            "SPAIN": "ES", "ESPANA": "ES", "ESPAÑA": "ES", "SRI LANKA": "LK", "CEYLON": "LK", "ST. HELENA & ASCENSION": "SH",
            "ST HELENA": "SH", "ST. HELENA": "SH", "ST HELENA & ASCENSION": "SH", "SAINT HELENA": "SH", "STRAIGHTS SETTLEMENT": "SG",
            "STRAIGHTS SETTLEMENTS": "SG", "STRAITS SETTLEMENT": "SG", "STRAITS SETTLEMENTS": "SG", "SUDAN": "SD",
            "SURINAME": "SR", "SURINAM": "SR", "SWAZILAND": "SZ", "SWEDEN": "SE", "SWITZERLAND": "CH",
            "SYRIA": "SY", "SYRIAN ARAB REPUBLIC": "SY", "SYRIAN ARAB REP": "SY", "SYRIA UNITED ARAB REP": "SY", "SYRIA UNITED ARAB REPUBLIC": "SY", "TAIWAN": "TW", "REPUBLIC OF CHINA": "TW", "ROC": "TW", "TANZANIA": "TZ", "THAILAND": "TH", "SIAM": "TH", "TONGA": "TO",
            "TRINIDAD & TOBAGO": "TT", "TUNISIA": "TN", "TURKEY": "TR", "TURKIYE": "TR", "TÜRKIYE": "TR", "OTTOMAN EMPIRE": "TR", "OTTOMAN": "TR", "TURKS & CAICOS": "TC",
            "TURKS & CAICOS ISLANDS": "TC", "TURKS AND CAICOS": "TC", "TUVALU": "TV",
            "UGANDA": "UG", "UKRAINE": "UA", "UNITED ARAB EMIRATES": "AE", "UAE": "AE", "U.A.E.": "AE", "UNITED ARAB": "AE", "UNITED STATES": "US",
            "UNITED STATES OF AMERICA": "US", "USA": "US", "U.S.A.": "US", "US": "US", "U.S.": "US", "URUGUAY": "UY", "VATICAN": "VA", "VATICAN CITY": "VA", "VENEZUELA": "VE",
            "VIETNAM": "VN", "WEST AFRICAN STATES": "XW", "YEMEN": "YE", "YUGOSLAVIA": "YU",
            "ZAMBIA": "ZM", "ZIMBABWE": "ZW"
        };

        var units = "POISHA|CENTS?|CENTAVOS?|CENTIMES?|CENTIMOS?|DOLLARS?|FRANCS?|MARKS?|PFENNIG(?:E)?|RENTENPFENNIG|KRONER?|KRONA|KRONEN|KROON|ORE|ÖRE|LIRA|LIRE|PES[EA]TAS?|ESCUDOS?|DINAR(?:A|S)?|DRACHMA(?:I|ES)?|PIASTRES?|ROUBLES?|RUBLES?|KOPE[CK]S?|GULDEN|GUILDER|RAPPEN|GROSZ(?:Y)?|KORUN(?:A)?|HALERU|STOTINKI|STOTINKA|LEI|BANI|LEVA|FORINT|FILLER|YEN|YUAN|JIAO|FEN|RUPEES?|RUPIAH|PAISA|ANNAS?|MILS?|MILLIM|FILS|SOLES?|RIALS?|RIYALS?|DIRHAMS?|KURUSH|QIRSH|GHIRSH|PARA|SANTIM(?:I)?|SEN|SENE|LIPA|WON|BAHT|SATANG|ZLOTY|RAND|REIS|R[EÉ]IS|REAL|REAIS|AUSTRAL(?:ES)?|SUCRES?|DONG|PESOS?";
        var numWords = {
            "ONE": "1", "TWO": "2", "THREE": "3", "FOUR": "4", "FIVE": "5",
            "SIX": "6", "SEVEN": "7", "EIGHT": "8", "NINE": "9", "TEN": "10",
            "TWENTY": "20", "TWENTY FIVE": "25", "TWENTY-FIVE": "25", "FIFTY": "50",
            "HUNDRED": "100", "HALF": "1/2"
        };

        function resolveCountryCode(name) {
            if (!name) return null;
            var clean = String(name).trim().replace(/\.+$/, '').toUpperCase();
            return ISO_COUNTRY_CODES[clean] || null;
        }

        function inferDenominationFromTitle(title, countryName, year) {
            if (!title) return null;
            var t = " " + String(title).toUpperCase() + " ";
            t = t.replace(/\b(GEORGE|VICTORIA|EDWARD|ELIZ(?:ABETH)?(?:\s*2ND)?|WILLIAM|ANNE|CHARLES|JAMES|HENRY)(?:\s*(?:1ST|2ND|3RD|4TH|5TH|6TH|7TH|8TH|I|II|III|IV|V|VI|VII|VIII))?\b/g, " ");

            if (/\b(HALF\s*CROWN|HALFCROWN)\b/.test(t)) return "Half Crown";
            if (/\b(DOUBLE\s*FLORIN)\b/.test(t)) return "Double Florin";
            if (/\b(TWO\s*SHILLINGS|TWOSHILLINGS|FLORIN)\b/.test(t)) return "Florin";
            if (/\b(HALF\s*SOVEREIGN)\b/.test(t)) return "Half Sovereign";
            if (/\b(SOVEREIGN)\b/.test(t)) return "Sovereign";
            if (/\b(HALF\s*PENNY|HALFPENNY)\b/.test(t)) return "Halfpenny";
            if (/\b(FARTHING)\b/.test(t)) return "Farthing";
            if (/\b(BRASS\s*THREEPENNY\s*BIT|THREEPENNY\s*BIT|THREEPENCE|3\s*PENCE|3D)\b/.test(t)) return "Threepence";
            if (/\b(SIXPENCE|6\s*PENCE|6D)\b/.test(t)) return "Sixpence";
            if (/\b(SHILLING|1\s*SHILLING|1\/-)\b/.test(t)) return "Shilling";
            if (/\b(CROWN)\b/.test(t)) return "Crown";
            if (/\b(FOURPENCE|GROAT)\b/.test(t)) return "Fourpence";
            if (/\b(TWOPENCE|TWO\s*PENCE|2\s*PENCE|2D)\b/.test(t)) return "Two Pence";
            if (/\b(ONE\s*PENNY|PENNY|1D)\b/.test(t)) return "Penny";

            if (/\b(50\s*PENCE|50P)\b/.test(t)) return "Fifty Pence";
            if (/\b(25\s*PENCE|25P)\b/.test(t)) return "Twenty Five Pence";
            if (/\b(20\s*PENCE|20P)\b/.test(t)) return "Twenty Pence";
            if (/\b(10\s*PENCE|10P)\b/.test(t)) return "Ten Pence";
            if (/\b(5\s*PENCE|5P)\b/.test(t)) return "Five Pence";
            if (/\b(2\s*POUNDS?|£2)\b/.test(t)) return "Two Pounds";
            if (/\b(1\s*POUND|ONE\s*POUND|£1)\b/.test(t)) return "One Pound";
            if (/\b(5\s*POUNDS?|£5)\b/.test(t)) return "Five Pounds";

            var numUnitRegex = new RegExp("\\b([0-9]+(?:\\.[0-9]+)?(?:\\/[0-9]+)?)\\s*(" + units + ")\\b", "i");
            var m = t.match(numUnitRegex);
            if (m) {
                var u = normalizeTitleCase(m[2]);
                if (u.toLowerCase() === 'pesatas') u = 'Pesetas';
                return m[1] + " " + u;
            }

            var wordUnitRegex = new RegExp("\\b(TWENTY\\s*FIVE|ONE|TWO|THREE|FOUR|FIVE|SIX|SEVEN|EIGHT|NINE|TEN|TWENTY|FIFTY|HUNDRED|HALF)\\s*(" + units + ")\\b", "i");
            var wm = t.match(wordUnitRegex);
            if (wm) {
                var nWord = wm[1].replace(/\s+/g, ' ').trim();
                var val = numWords[nWord] || nWord;
                var wu = normalizeTitleCase(wm[2]);
                if (wu.toLowerCase() === 'pesatas') wu = 'Pesetas';
                return val + " " + wu;
            }

            return null;
        }

        function formatDetailKey(key) {
            if (!key) return '';
            return key
                .replace(/_/g, ' ')
                .replace(/\b([a-z])/g, function(l) { return l.toUpperCase(); });
        }

        function isPseudoCountry(str) {
            if (!str) return false;
            var u = str.trim().toUpperCase();
            return u === 'BULK COLLECTIONS' ||
                   u === 'BULK LOTS' ||
                   u === 'COIN SETS / CASED ITEMS' ||
                   u === 'COIN SETS' ||
                   u === 'CASED ITEMS' ||
                   u === 'COIN SETS/CASED ITEMS' ||
                   u.indexOf('BULK COLLECTION') !== -1 ||
                   u.indexOf('BULK LOT') !== -1 ||
                   u.indexOf('COIN SET') !== -1;
        }

        function inferCountryFromText(title, text) {
            var combined = ((title || "") + " " + (text || "")).toUpperCase();

            // Check specific Commonwealth / World countries first
            if (/\b(?:NEW\s*ZEALAND|NZ)\b/.test(combined)) return "New Zealand";
            if (/\b(?:NEW\s*CALEDONIA)\b/.test(combined)) return "New Caledonia";
            if (/\b(?:IRISH|IRELAND|EIRE)\b/.test(combined)) return "Ireland";
            if (/\b(?:GUERNSEY)\b/.test(combined)) return "Guernsey";
            if (/\b(?:GIBRALTAR|GIBRALTER)\b/.test(combined)) return "Gibraltar";
            if (/\b(?:JERSEY)\b/.test(combined)) return "Jersey";
            if (/\b(?:ISLE\s*OF\s*MAN|IOM)\b/.test(combined)) return "Isle of Man";
            if (/\b(?:AUSTRALIA|AUSTRALIAN)\b/.test(combined)) return "Australia";
            if (/\b(?:CANADA|CANADIAN)\b/.test(combined)) return "Canada";
            if (/\b(?:UNITED\s*STATES|USA|U\.S\.A\.|AMERICAN)\b/.test(combined)) return "United States";
            if (/\b(?:SOUTH\s*AFRICA|SUID-AFRIKA)\b/.test(combined)) return "South Africa";
            if (/\b(?:FRANCE|FRENCH)\b/.test(combined)) return "France";
            if (/\b(?:GERMANY|GERMAN|DEUTSCHLAND)\b/.test(combined)) return "Germany";
            if (/\b(?:SPAIN|SPANISH)\b/.test(combined)) return "Spain";
            if (/\b(?:ITALY|ITALIAN)\b/.test(combined)) return "Italy";
            if (/\b(?:SWITZERLAND|SWISS)\b/.test(combined)) return "Switzerland";
            if (/\b(?:NETHERLANDS|DUTCH|HOLLAND)\b/.test(combined)) return "Netherlands";
            if (/\b(?:BELGIUM|BELGIAN)\b/.test(combined)) return "Belgium";
            if (/\b(?:AUSTRIA|AUSTRIAN)\b/.test(combined)) return "Austria";
            if (/\b(?:INDIA|INDIAN)\b/.test(combined)) return "India";
            if (/\b(?:JAPAN|JAPANESE)\b/.test(combined)) return "Japan";

            // British monarch / British denomination / Royal Mint checks
            if (/\b(?:GREAT\s*BRITAIN|UNITED\s*KINGDOM|\bUK\b|\bGB\b|ENGLAND|SCOTTISH|ROYAL\s*MINT|ROYAL\s*WEDDING|CORONATION|DIANA|CHARLES|D\s*DAY\s*LANDING)\b/.test(combined) ||
                /\b(?:ELIZABETH|ELIZ|GEORGE|VICTORIA|EDWARD|WILLIAM|BUNC|DECIMAL\s*COIN\s*SET|PROOF\s*COIN\s*SET|YEAR\s*SET)\b/.test(combined) ||
                /\b(?:HALFCROWN|HALFCROWNS|SHILLING|SHILLINGS|HALFPENNY|HALFPENCE|HALFPENNIES|THREEPENCE|SIXPENCE|CROWN|CROWNS|FARTHING|FARTHINGS|FIFTY\s*PENCE|TEN\s*PENCE|FIVE\s*PENCE|TWO\s*PENCE|ONE\s*PENNY)\b/.test(combined)) {
                return "Great Britain";
            }

            return null;
        }

        function buildBackOfficeData(soldItems) {
            var ordersMap = {};
            var customersMap = {};
            var totalSalesVolume = 0.0;
            var totalSoldItems = soldItems ? soldItems.length : 0;

            for (var i = 0; i < totalSoldItems; i++) {
                var itm = soldItems[i];
                var orderId = itm.orderId;
                var orderKey = (orderId !== null && orderId !== undefined && String(orderId).trim() !== "") ? String(orderId).trim() : "UNASSIGNED";
                var buyer = itm.buyer || itm.soldTo || "Unknown Buyer";
                if (buyer) {
                    buyer = buyer.replace(/\s*\(Order\s*#\d+\)/i, "").trim();
                }
                var email = itm.email || "";
                var price = (typeof itm.soldPrice === "number" && !isNaN(itm.soldPrice)) ? itm.soldPrice : 0.0;
                var currency = itm.currency || "GBP";
                var date = itm.soldDate || null;

                totalSalesVolume += price;

                if (!ordersMap[orderKey]) {
                    var isUnassigned = (orderKey === "UNASSIGNED");
                    ordersMap[orderKey] = {
                        "orderId": isUnassigned ? null : (isNaN(parseInt(orderKey, 10)) ? orderKey : parseInt(orderKey, 10)),
                        "orderReference": isUnassigned ? "UNASSIGNED_DISPOSALS" : ("ORD-" + orderKey),
                        "status": isUnassigned ? "UNASSIGNED" : "COMPLETED",
                        "customerName": isUnassigned ? "Unassigned Legacy Disposals" : buyer,
                        "customerEmail": isUnassigned ? null : (email || null),
                        "orderDate": date,
                        "currency": currency,
                        "totalAmount": 0.0,
                        "itemCount": 0,
                        "items": []
                    };
                }

                var orderEntry = ordersMap[orderKey];
                if (!orderEntry.orderDate && date) {
                    orderEntry.orderDate = date;
                }
                if ((!orderEntry.customerEmail || orderEntry.customerEmail === "") && email && orderKey !== "UNASSIGNED") {
                    orderEntry.customerEmail = email;
                }
                if ((!orderEntry.customerName || orderEntry.customerName === "Unknown Buyer") && buyer && buyer !== "Unknown Buyer" && orderKey !== "UNASSIGNED") {
                    orderEntry.customerName = buyer;
                }

                orderEntry.items.push({
                    "referenceItemId": itm.itemId,
                    "sku": itm.sku,
                    "drupalNid": itm.drupalNid,
                    "title": itm.title,
                    "country": itm.country,
                    "denomination": itm.denomination,
                    "issueYear": itm.issueYear,
                    "conditionGrade": itm.conditionGrade,
                    "soldPrice": price,
                    "currency": currency
                });
                orderEntry.totalAmount = Math.round((orderEntry.totalAmount + price) * 100) / 100;
                orderEntry.itemCount++;

                // Customer aggregation
                var custKey = (email ? email.toLowerCase() : (buyer ? buyer.toLowerCase().trim() : ""));
                if (custKey && custKey !== "unknown buyer" && orderKey !== "UNASSIGNED") {
                    if (!customersMap[custKey]) {
                        customersMap[custKey] = {
                            "id": "cust_" + md5(custKey).substring(0, 8),
                            "name": buyer,
                            "email": email || null,
                            "orderCount": 0,
                            "totalSpend": 0.0,
                            "_ordersSeen": {}
                        };
                    }
                    var custEntry = customersMap[custKey];
                    if (!custEntry._ordersSeen[orderKey]) {
                        custEntry._ordersSeen[orderKey] = true;
                        custEntry.orderCount++;
                    }
                    custEntry.totalSpend = Math.round((custEntry.totalSpend + price) * 100) / 100;
                }
            }

            var ordersList = [];
            for (var ok in ordersMap) {
                if (ordersMap.hasOwnProperty(ok)) {
                    ordersList.push(ordersMap[ok]);
                }
            }

            ordersList.sort(function(a, b) {
                if (a.orderReference === "UNASSIGNED_DISPOSALS") return 1;
                if (b.orderReference === "UNASSIGNED_DISPOSALS") return -1;
                var aId = (typeof a.orderId === 'number') ? a.orderId : 0;
                var bId = (typeof b.orderId === 'number') ? b.orderId : 0;
                return aId - bId;
            });

            var customersList = [];
            for (var ck in customersMap) {
                if (customersMap.hasOwnProperty(ck)) {
                    var cObj = customersMap[ck];
                    delete cObj._ordersSeen;
                    customersList.push(cObj);
                }
            }

            customersList.sort(function(a, b) {
                return b.totalSpend - a.totalSpend || (a.name || "").localeCompare(b.name || "");
            });

            return {
                "source": "Omnix BackOffice Migration",
                "version": "1.0",
                "summary": {
                    "totalSoldItems": totalSoldItems,
                    "totalOrders": ordersList.length,
                    "totalCustomers": customersList.length,
                    "totalSalesVolume": Math.round(totalSalesVolume * 100) / 100,
                    "currency": "GBP"
                },
                "customers": customersList,
                "orders": ordersList
            };
        }

        function processOcfContents(inputStr, options) {
            if (typeof options === 'string') {
                try { options = JSON.parse(options); } catch (e) { options = {}; }
            }
            options = options || {};
            var excludeSoldInventory = (options.excludeSoldInventory !== false);

            var rawData;
            try {
                rawData = JSON.parse(inputStr);
            } catch (e) {
                return JSON.stringify({ error: "Invalid JSON input: " + e.message });
            }

            // Support both wrapped array format [{filename: "...", content: "..."}] and direct OCF JSON / array
            var sourceData = null;
            if (Array.isArray(rawData)) {
                if (rawData.length > 0 && rawData[0].content !== undefined) {
                    try {
                        sourceData = JSON.parse(rawData[0].content);
                    } catch (e2) {
                        return JSON.stringify({ error: "Invalid JSON content in wrapped file: " + e2.message });
                    }
                } else {
                    sourceData = { items: rawData };
                }
            } else if (typeof rawData === 'object' && rawData !== null) {
                sourceData = rawData;
            } else {
                return JSON.stringify({ error: "Unrecognized OCF structure" });
            }

            var rawItems = [];
            if (Array.isArray(sourceData.items)) {
                rawItems = sourceData.items;
            } else if (Array.isArray(sourceData)) {
                rawItems = sourceData;
            }

            var globalCategoryName = "Coins";
            if (sourceData.category) {
                globalCategoryName = normalizeCategoryName(sourceData.category);
            }

            var items = [];
            var sourceId = "src_ocf";
            var sourceName = sourceData.source || "Omnix Catalog Feed";
            if (/drupal/i.test(sourceName)) {
                sourceId = "src_drupal";
            }

            // Parse Countries if provided
            var countriesMap = {};
            if (Array.isArray(sourceData.countries)) {
                for (var cIdx = 0; cIdx < sourceData.countries.length; cIdx++) {
                    var cObj = sourceData.countries[cIdx];
                    if (!cObj || !cObj.name) continue;
                    var cName = normalizeTitleCase(cObj.name);
                    if (cName.toUpperCase() === 'BRASIL') cName = 'Brazil';
                    var cId = cObj.id || ("co_" + md5(cName).substring(0, 8));
                    var cCode = cObj.code ? String(cObj.code).trim().toUpperCase() : (resolveCountryCode(cName) || null);
                    var cDisplay = cObj.displayName || cObj.display_name || cObj.shortName || cObj.short_name || cName;
                    var cShort = cObj.shortName || cObj.short_name || cCode || null;
                    countriesMap[cName.toLowerCase()] = {
                        "id": cId,
                        "name": cName,
                        "code": cCode,
                        "displayName": cDisplay,
                        "shortName": cShort
                    };
                }
            }

            // Parse Sections if provided
            var sections = [];
            var sectionMap = {};
            if (Array.isArray(sourceData.sections)) {
                for (var sIdx = 0; sIdx < sourceData.sections.length; sIdx++) {
                    var s = sourceData.sections[sIdx];
                    if (!s || !s.name) continue;
                    var sCat = normalizeCategoryName(s.category || globalCategoryName);
                    var sCatId = sCat.toLowerCase().replace(/[^a-z0-9]/g, '_');
                    var sCountry = s.country ? normalizeTitleCase(s.country) : null;
                    var sCountryId = sCountry ? ("co_" + md5(sCountry).substring(0, 8)) : null;
                    var secId = s.id || ("sec_" + md5(s.name + "_" + sCatId).substring(0, 8));
                    sectionMap[s.name.toLowerCase()] = secId;

                    var sStartDateNum = s.start_date ? parseInt(s.start_date.replace(/\D/g, ''), 10) : null;
                    var sEndDateNum = s.end_date ? parseInt(s.end_date.replace(/\D/g, ''), 10) : null;
                    var sEffStartDateNum = s.effective_start_date ? parseInt(s.effective_start_date.replace(/\D/g, ''), 10) : null;
                    var sEffEndDateNum = s.effective_end_date ? parseInt(s.effective_end_date.replace(/\D/g, ''), 10) : null;

                    sections.push({
                        "id": secId,
                        "categoryId": sCatId,
                        "countryId": sCountryId,
                        "parentSectionId": s.parent_section_id || null,
                        "name": s.name,
                        "displayName": s.display_name || s.name,
                        "code": s.code || null,
                        "startYear": s.start_year || null,
                        "endYear": s.end_year || null,
                        "startDate": s.start_date || null,
                        "endDate": s.end_date || null,
                        "startDateNum": sStartDateNum,
                        "endDateNum": sEndDateNum,
                        "effectiveStartDate": s.effective_start_date || null,
                        "effectiveEndDate": s.effective_end_date || null,
                        "effectiveStartDateNum": sEffStartDateNum,
                        "effectiveEndDateNum": sEffEndDateNum,
                        "sortOrder": s.sort_order || sIdx,
                        "sectionType": s.section_type || "TEMPORAL",
                        "description": s.description || null
                    });
                }
            }

            function getOrCreateSection(secName, secCountryId, secCountryName, secType, secCode) {
                var lookupKey = (secName + "_" + (secCountryId || "global") + "_" + globalCategoryName).toLowerCase();
                if (sectionMap[lookupKey]) {
                    return sectionMap[lookupKey];
                }
                var targetCat = globalCategoryName;
                var targetCatId = targetCat.toLowerCase().replace(/[^a-z0-9]/g, '_');
                var secId = "sec_" + md5(secName + "_" + (secCountryId || "global") + "_" + targetCatId).substring(0, 8);
                sectionMap[lookupKey] = secId;
                sectionMap[secName.toLowerCase()] = secId;
                sections.push({
                    "id": secId,
                    "categoryId": targetCatId,
                    "countryId": secCountryId || null,
                    "parentSectionId": null,
                    "name": secName,
                    "displayName": secName,
                    "code": secCode || null,
                    "startYear": null,
                    "endYear": null,
                    "startDate": null,
                    "endDate": null,
                    "startDateNum": null,
                    "endDateNum": null,
                    "effectiveStartDate": null,
                    "effectiveEndDate": null,
                    "effectiveStartDateNum": null,
                    "effectiveEndDateNum": null,
                    "sortOrder": sections.length,
                    "sectionType": secType || "SPECIALTY",
                    "description": secName + (secCountryName ? " - " + secCountryName : "")
                });
                return secId;
            }

            // Parse Conditions if provided
            var conditions = [];
            if (Array.isArray(sourceData.conditions)) {
                for (var cIdx = 0; cIdx < sourceData.conditions.length; cIdx++) {
                    var cond = sourceData.conditions[cIdx];
                    if (!cond || !cond.code) continue;
                    var condCat = normalizeCategoryName(cond.category || globalCategoryName);
                    var condCatId = condCat.toLowerCase().replace(/[^a-z0-9]/g, '_');
                    conditions.push({
                        "code": String(cond.code).trim().toUpperCase(),
                        "name": cond.name ? String(cond.name).trim() : null,
                        "description": cond.description ? String(cond.description).trim() : (cond.name ? String(cond.name).trim() : null),
                        "categoryId": condCatId
                    });
                }
            } else if (sourceData.conditions && typeof sourceData.conditions === 'object') {
                for (var catKey in sourceData.conditions) {
                    if (sourceData.conditions.hasOwnProperty(catKey) && Array.isArray(sourceData.conditions[catKey])) {
                        var cList = sourceData.conditions[catKey];
                        var cCat = normalizeCategoryName(catKey);
                        var cCatId = cCat.toLowerCase().replace(/[^a-z0-9]/g, '_');
                        for (var ci = 0; ci < cList.length; ci++) {
                            var cObj = cList[ci];
                            if (!cObj || !cObj.code) continue;
                            conditions.push({
                                "code": String(cObj.code).trim().toUpperCase(),
                                "name": cObj.name ? String(cObj.name).trim() : null,
                                "description": cObj.description ? String(cObj.description).trim() : (cObj.name ? String(cObj.name).trim() : null),
                                "categoryId": cCatId
                            });
                        }
                    }
                }
            }

            // Parse Sets if provided
            var rawSets = Array.isArray(sourceData.sets) ? sourceData.sets : [];
            var skuToItemId = {};
            var itemSetsMap = {};
            var soldItemsCollector = [];

            for (var i = 0; i < rawItems.length; i++) {
                var raw = rawItems[i];
                if (!raw || typeof raw !== 'object') continue;

                var catName = normalizeCategoryName(raw.category || globalCategoryName);
                var catId = catName.toLowerCase().replace(/[^a-z0-9]/g, '_');
                globalCategoryName = catName;

                var rawCountryStr = sanitizeValue(raw.country || "");
                var isPseudo = isPseudoCountry(rawCountryStr);

                var rawTitle = (raw.title !== undefined && raw.title !== null) ? String(raw.title).trim() : "";
                var title = null;
                if (rawTitle.length > 0 && rawTitle.toLowerCase() !== "untitled collectible") {
                    title = sanitizeValue(rawTitle);
                    title = title.replace(/\bBRASIL\b/g, 'BRAZIL').replace(/\bBrasil\b/g, 'Brazil');
                }

                var notes = sanitizeValue(raw.description_clean || raw.description || raw.description_html || "");

                var countryName = null;
                var countryId = null;
                var countryCode = null;

                if (isPseudo) {
                    var inferredCountry = inferCountryFromText(rawTitle, notes);
                    if (inferredCountry) {
                        countryName = normalizeTitleCase(inferredCountry);
                        if (countryName.toUpperCase() === 'BRASIL') countryName = 'Brazil';
                        countryId = "co_" + md5(countryName).substring(0, 8);
                        countryCode = resolveCountryCode(countryName) || null;
                    } else {
                        countryName = null;
                        countryId = null;
                        countryCode = null;
                    }
                } else {
                    countryName = normalizeTitleCase(rawCountryStr || "Unknown Country");
                    if (!countryName) countryName = "Unknown Country";
                    if (countryName.toUpperCase() === 'BRASIL') countryName = 'Brazil';
                    countryId = "co_" + md5(countryName).substring(0, 8);
                    countryCode = raw.country_code ? String(raw.country_code).trim().toUpperCase() : (resolveCountryCode(countryName) || null);
                }

                if (countryName && !countriesMap[countryName.toLowerCase()]) {
                    countriesMap[countryName.toLowerCase()] = {
                        "id": countryId,
                        "name": countryName,
                        "code": countryCode,
                        "displayName": countryName,
                        "shortName": countryCode
                    };
                }

                var year = null;
                var rawYearVal = (raw.issueYear !== undefined && raw.issueYear !== null && raw.issueYear !== '') ? raw.issueYear : raw.year;
                if (rawYearVal !== null && rawYearVal !== undefined && rawYearVal !== '') {
                    var yNum = parseInt(rawYearVal, 10);
                    if (!isNaN(yNum) && yNum >= 1000 && yNum <= 9999) year = yNum;
                }
                if (title) {
                    var parenMatch = title.match(/\b\((1[5-9][0-9]{2}|20[0-2][0-9])\)\b/);
                    if (parenMatch) {
                        year = parseInt(parenMatch[1], 10);
                    } else if (year === null || year < 1500) {
                        var allYearsMatch = title.match(/\b(1[5-9][0-9]{2}|20[0-2][0-9])(?:[a-zA-Z]{1,2})?\b/g);
                        if (allYearsMatch) {
                            for (var ymIdx = allYearsMatch.length - 1; ymIdx >= 0; ymIdx--) {
                                var candY = parseInt(allYearsMatch[ymIdx], 10);
                                var isDenom = new RegExp("\\b" + candY + "\\s*(?:" + units + ")\\b", "i").test(title);
                                if (!isDenom) {
                                    year = candY;
                                    break;
                                }
                            }
                        }
                    }
                }
                if (year === null) {
                    var descText = sanitizeValue(raw.description_clean || raw.description || raw.description_html || "");
                    var descYearMatch = descText.match(/\b(1[0-9]{3}|20[0-2][0-9])\b/);
                    if (descYearMatch) {
                        year = parseInt(descYearMatch[1], 10);
                    }
                }

                var denomName = raw.denomination ? normalizeTitleCase(sanitizeValue(raw.denomination)) : null;
                if (!denomName && (raw.faceValue || raw.face_value)) {
                    denomName = normalizeTitleCase(sanitizeValue(raw.faceValue || raw.face_value));
                }
                if (!denomName && title) {
                    denomName = inferDenominationFromTitle(title, countryName, year);
                }

                var itemFaceValue = formatFaceValueUnicode(sanitizeValue(raw.faceValue || raw.face_value || ""));
                if (!itemFaceValue) {
                    itemFaceValue = formatFaceValueUnicode(denomName);
                }

                var itemFaceValueNum = null;
                if (raw.faceValueNum !== undefined && raw.faceValueNum !== null && raw.faceValueNum !== "") {
                    var parsedFvNum = parseFloat(raw.faceValueNum);
                    if (!isNaN(parsedFvNum)) {
                        itemFaceValueNum = parsedFvNum;
                    }
                } else if (raw.face_value_num !== undefined && raw.face_value_num !== null && raw.face_value_num !== "") {
                    var parsedFvNum = parseFloat(raw.face_value_num);
                    if (!isNaN(parsedFvNum)) {
                        itemFaceValueNum = parsedFvNum;
                    }
                }

                var denomId = (denomName && countryName) ? ("den_" + md5(countryName + "_" + denomName).substring(0, 8)) : null;

                var rawSku = raw.sku ? String(raw.sku) : (raw.drupal_nid ? String(raw.drupal_nid) : (raw.id ? String(raw.id) : null));
                var sku = rawSku ? rawSku.trim() : null;
                var itemId = uuidv4();
                if (sku) {
                    skuToItemId[sku] = itemId;
                }

                var isCoinSet = false;
                var isBulkLot = false;

                var upperRawCountry = rawCountryStr.toUpperCase();
                if (upperRawCountry.indexOf('COIN SETS') !== -1 || upperRawCountry.indexOf('CASED ITEMS') !== -1) {
                    isCoinSet = true;
                } else if (upperRawCountry.indexOf('BULK') !== -1) {
                    isBulkLot = true;
                }

                if (raw.is_lot || (raw.section_name && raw.section_name.toLowerCase().indexOf('bulk') !== -1)) {
                    isBulkLot = true;
                } else if (raw.section_name && (raw.section_name.toLowerCase().indexOf('proof') !== -1 || raw.section_name.toLowerCase().indexOf('set') !== -1)) {
                    isCoinSet = true;
                }

                var resolvedSectionId = null;
                var resolvedSectionName = null;

                if (isCoinSet) {
                    resolvedSectionName = "Proof & Mint Sets";
                    resolvedSectionId = getOrCreateSection("Proof & Mint Sets", countryId, countryName, "SPECIALTY", "PROOF_MINT_SETS");
                } else if (isBulkLot) {
                    if (countryId) {
                        resolvedSectionName = "Bulk Lots & Accumulations";
                        resolvedSectionId = getOrCreateSection("Bulk Lots & Accumulations", countryId, countryName, "SPECIALTY", "BULK_LOTS");
                    }
                } else if (raw.section_name) {
                    resolvedSectionName = raw.section_name;
                    var sKey = (raw.section_name + "_" + (countryId || "global") + "_" + globalCategoryName).toLowerCase();
                    resolvedSectionId = sectionMap[sKey] || sectionMap[raw.section_name.toLowerCase()] ||
                        getOrCreateSection(raw.section_name, countryId, countryName, "TEMPORAL", null);
                }

                // Build Details map (key-value strings)
                var details = {};
                details["Source"] = sourceName;
                if (sku) details["SKU"] = sku;
                if (raw.drupal_nid) details["Drupal NID"] = String(raw.drupal_nid);
                if (resolvedSectionName) details["Section"] = resolvedSectionName;
                if (notes) details["Notes"] = notes;

                var lotExpectedCount = 1;
                if (isBulkLot) {
                    var lotQtyMatch = rawTitle ? rawTitle.match(/\b(?:X\s*(?:APPROX\s*)?|APPROX(?:IMATELY)?\s*|LOT\s*(?:OF\s*)?|OF\s*)(\d+)\b/i) : null;
                    lotExpectedCount = raw.lot_count || (lotQtyMatch ? parseInt(lotQtyMatch[1], 10) : 1);
                    var lotSetId = "lot_" + md5(rawTitle + "_" + (sku || itemId)).substring(0, 8);
                    rawSets.push({
                        "id": lotSetId,
                        "category": globalCategoryName,
                        "country": countryName,
                        "sectionId": resolvedSectionId,
                        "name": rawTitle,
                        "code": sku || null,
                        "set_type": "LOT",
                        "description": notes || "Bulk Lot / Collection",
                        "start_year": year,
                        "end_year": year,
                        "expected_items_count": lotExpectedCount,
                        "items": [sku || itemId]
                    });
                    if (!itemSetsMap[itemId]) itemSetsMap[itemId] = [];
                    itemSetsMap[itemId].push(rawTitle);
                } else if (isCoinSet) {
                    var setQtyMatch = rawTitle ? rawTitle.match(/\b(?:(\d+)\s*COIN|X\s*(\d+))\b/i) : null;
                    var setExpectedCount = setQtyMatch ? parseInt(setQtyMatch[1] || setQtyMatch[2], 10) : null;
                    var coinSetId = "set_" + md5(rawTitle + "_" + (sku || itemId)).substring(0, 8);
                    rawSets.push({
                        "id": coinSetId,
                        "category": globalCategoryName,
                        "country": countryName,
                        "sectionId": resolvedSectionId,
                        "name": rawTitle,
                        "code": sku || null,
                        "set_type": "SERIES",
                        "description": notes || "Proof / Mint Coin Set",
                        "start_year": year,
                        "end_year": year,
                        "expected_items_count": setExpectedCount,
                        "items": [sku || itemId]
                    });
                    if (!itemSetsMap[itemId]) itemSetsMap[itemId] = [];
                    itemSetsMap[itemId].push(rawTitle);
                }

                if (raw.condition_grade) details["Grade"] = sanitizeValue(raw.condition_grade);
                if (raw.status) details["Status"] = String(raw.status).trim();

                var currency = raw.currency ? String(raw.currency).trim().toUpperCase() : "GBP";
                if (raw.sell_price !== null && raw.sell_price !== undefined) {
                    var priceNum = parseFloat(raw.sell_price);
                    if (!isNaN(priceNum)) {
                        details["Price"] = priceNum.toFixed(2) + " " + currency;
                    }
                }

                if (raw.sold_to) details["Sold To"] = sanitizeValue(raw.sold_to);
                if (raw.sold_date) details["Sold Date"] = String(raw.sold_date).trim();
                if (raw.sold_price !== null && raw.sold_price !== undefined) {
                    var soldPriceNum = parseFloat(raw.sold_price);
                    if (!isNaN(soldPriceNum)) {
                        details["Sold Price"] = soldPriceNum.toFixed(2) + " " + currency;
                    }
                }

                // Custom attributes (e.g. order_id, buyer, email, channel)
                if (raw.custom_attributes && typeof raw.custom_attributes === 'object') {
                    for (var attrKey in raw.custom_attributes) {
                        if (raw.custom_attributes.hasOwnProperty(attrKey) && raw.custom_attributes[attrKey] !== null) {
                            var formattedKey = formatDetailKey(attrKey);
                            details[formattedKey] = sanitizeValue(String(raw.custom_attributes[attrKey]));
                        }
                    }
                }

                // Images
                var imageFilenames = [];
                if (Array.isArray(raw.images)) {
                    for (var imgIdx = 0; imgIdx < raw.images.length; imgIdx++) {
                        var imgPath = String(raw.images[imgIdx] || "").trim();
                        if (imgPath) imageFilenames.push(imgPath);
                    }
                }
                if (imageFilenames.length > 0) {
                    details["Images"] = imageFilenames.join("; ");
                }

                // Track set associations if provided on item
                var itemSets = Array.isArray(raw.set_names) ? raw.set_names : (raw.set_name ? [raw.set_name] : []);
                if (itemSets.length > 0) {
                    itemSetsMap[itemId] = itemSets;
                }

                // Determine inventory & financial data
                var invRaw = (raw.inventory && typeof raw.inventory === 'object') ? raw.inventory : {};
                var invStatus = String(invRaw.status || raw.status || "").trim().toUpperCase();
                var invGrade = invRaw.condition_grade || raw.condition_grade || null;
                if (invGrade) invGrade = sanitizeValue(invGrade);

                var invCurrency = String(invRaw.currency || raw.currency || "GBP").trim().toUpperCase();

                var sellPriceVal = invRaw.sell_price !== undefined ? invRaw.sell_price :
                                   (invRaw.asking_price !== undefined ? invRaw.asking_price :
                                   (raw.sell_price !== undefined ? raw.sell_price :
                                   (raw.asking_price !== undefined ? raw.asking_price :
                                   (raw.price !== undefined ? raw.price : null))));
                var invAskingPrice = null;
                if (sellPriceVal !== null && sellPriceVal !== undefined) {
                    var p = parseFloat(sellPriceVal);
                    if (!isNaN(p)) invAskingPrice = p;
                } else if (details["Price"]) {
                    var match = String(details["Price"]).match(/([0-9]+(?:\.[0-9]+)?)/);
                    if (match) {
                        var pMatch = parseFloat(match[1]);
                        if (!isNaN(pMatch)) invAskingPrice = pMatch;
                    }
                }

                var soldPriceVal = invRaw.sold_price !== undefined ? invRaw.sold_price : raw.sold_price;
                var invSoldPrice = null;
                if (soldPriceVal !== null && soldPriceVal !== undefined) {
                    var sp = parseFloat(soldPriceVal);
                    if (!isNaN(sp)) invSoldPrice = sp;
                } else if (invStatus === 'SOLD' && invAskingPrice !== null) {
                    invSoldPrice = invAskingPrice;
                }

                var invSoldDate = invRaw.sold_date || raw.sold_date || null;
                if (invSoldDate) invSoldDate = String(invSoldDate).trim();

                var invSoldTo = invRaw.sold_to || raw.sold_to || null;
                if (invSoldTo) invSoldTo = sanitizeValue(invSoldTo);

                var invCustomAttrs = {};
                var srcAttrs = invRaw.custom_attributes || raw.custom_attributes;
                if (srcAttrs && typeof srcAttrs === 'object') {
                    for (var caKey in srcAttrs) {
                        if (srcAttrs.hasOwnProperty(caKey) && srcAttrs[caKey] !== null) {
                            invCustomAttrs[caKey] = String(srcAttrs[caKey]);
                        }
                    }
                }

                if (isBulkLot) {
                    invCustomAttrs["lot_type"] = "LOT";
                    invCustomAttrs["is_lot"] = "true";
                    if (lotExpectedCount && lotExpectedCount > 1) {
                        invCustomAttrs["lot_item_count"] = String(lotExpectedCount);
                    }
                }

                var invNotes = invRaw.disposition_notes || null;
                if (!invNotes && invCustomAttrs.order_id) {
                    invNotes = "Order #" + invCustomAttrs.order_id;
                }
                if (invNotes) invNotes = sanitizeValue(invNotes);

                var inventoryItemPayload = null;
                var financialPayload = null;

                if (invStatus || invGrade || invAskingPrice !== null || invSoldPrice !== null) {
                    var normalizedStatus = "OWNED";
                    if (invStatus === "SOLD") normalizedStatus = "SOLD";
                    else if (invStatus === "FOR_SALE") {
                        if (invAskingPrice !== null && invAskingPrice > 0) {
                            normalizedStatus = "FOR_SALE";
                        } else {
                            normalizedStatus = "OWNED";
                        }
                    }
                    else if (invStatus === "WANTED") normalizedStatus = "WANTED";
                    else if (invStatus === "IN_TRANSIT") normalizedStatus = "IN_TRANSIT";
                    else if (invStatus === "TRADED") normalizedStatus = "TRADED";
                    else if (invStatus === "DISPOSAL") normalizedStatus = "DISPOSAL";

                    inventoryItemPayload = {
                        "status": normalizedStatus,
                        "conditionGrade": invGrade,
                        "location": invRaw.location || null,
                        "quantity": invRaw.quantity ? parseInt(invRaw.quantity, 10) : 1,
                        "acquisitionDate": invRaw.acquisition_date || null,
                        "acquiredFrom": invRaw.acquired_from || null,
                        "soldDate": invSoldDate,
                        "soldTo": invSoldTo,
                        "dispositionNotes": invNotes,
                        "customAttributes": Object.keys(invCustomAttrs).length > 0 ? invCustomAttrs : null
                    };

                    financialPayload = {
                        "purchasePrice": null,
                        "askingPrice": invAskingPrice,
                        "soldPrice": invSoldPrice,
                        "currency": invCurrency
                    };
                }

                var itemIssueDate = raw.issue_date ? String(raw.issue_date).trim() : (year ? String(year) : null);
                var itemIssueDateNum = null;
                if (raw.issue_date_num !== null && raw.issue_date_num !== undefined) {
                    var idn = parseInt(raw.issue_date_num, 10);
                    if (!isNaN(idn) && idn >= 10000101 && idn <= 99991231) itemIssueDateNum = idn;
                }
                if (itemIssueDateNum === null && year !== null) {
                    itemIssueDateNum = year * 10000 + 101;
                }

                var finalTitle = title;
                if (finalTitle) {
                    var ftLower = finalTitle.toLowerCase().trim();
                    var defaultWithYear = (countryName + " " + (denomName || "") + " " + (year || "")).replace(/\s+/g, ' ').trim().toLowerCase();
                    var defaultNoYear = (countryName + " " + (denomName || "")).replace(/\s+/g, ' ').trim().toLowerCase();
                    var defaultWithYearFv = (countryName + " " + (itemFaceValue || "") + " " + (year || "")).replace(/\s+/g, ' ').trim().toLowerCase();
                    var defaultNoYearFv = (countryName + " " + (itemFaceValue || "")).replace(/\s+/g, ' ').trim().toLowerCase();
                    if (ftLower === defaultWithYear || ftLower === defaultNoYear || ftLower === defaultWithYearFv || ftLower === defaultNoYearFv) {
                        finalTitle = null;
                    }
                }

                if (invStatus === "SOLD") {
                    var soldItemTitle = finalTitle || rawTitle || ((countryName ? countryName + " " : "") + (denomName || "") + (year ? " " + year : "")).trim();
                    var soldOrderId = (raw.custom_attributes && raw.custom_attributes.order_id !== undefined) ? raw.custom_attributes.order_id : (invCustomAttrs.order_id || null);
                    var soldBuyer = (raw.custom_attributes && raw.custom_attributes.buyer) ? raw.custom_attributes.buyer : (invCustomAttrs.buyer || invSoldTo || null);
                    var soldEmail = (raw.custom_attributes && raw.custom_attributes.email) ? raw.custom_attributes.email : (invCustomAttrs.email || null);
                    var soldChannel = (raw.custom_attributes && raw.custom_attributes.channel) ? raw.custom_attributes.channel : (invCustomAttrs.channel || "Legacy Store");

                    soldItemsCollector.push({
                        "itemId": itemId,
                        "sku": sku,
                        "drupalNid": raw.drupal_nid || null,
                        "title": soldItemTitle,
                        "country": countryName,
                        "countryCode": countryCode,
                        "denomination": denomName,
                        "issueYear": year,
                        "conditionGrade": invGrade,
                        "soldPrice": invSoldPrice,
                        "askingPrice": invAskingPrice,
                        "currency": invCurrency,
                        "soldDate": invSoldDate,
                        "soldTo": invSoldTo,
                        "orderId": soldOrderId,
                        "buyer": soldBuyer,
                        "email": soldEmail,
                        "channel": soldChannel,
                        "notes": invNotes
                    });

                    if (excludeSoldInventory) {
                        inventoryItemPayload = null;
                        financialPayload = null;
                    }
                }

                var exportItem = {
                    "item": {
                        "id": itemId,
                        "categoryId": catId,
                        "categoryCode": catId,
                        "categoryName": catName,
                        "countryId": countryId,
                        "countryName": countryName,
                        "countryCode": countryCode,
                        "countryShortName": countryCode,
                        "sectionId": resolvedSectionId,
                        "sectionName": resolvedSectionName,
                        "sectionDisplayName": resolvedSectionName,
                        "title": finalTitle,
                        "issueYear": year,
                        "issueDate": itemIssueDate,
                        "issueDateNum": itemIssueDateNum,
                        "faceValue": itemFaceValue,
                        "faceValueNum": itemFaceValueNum,
                        "denominationId": denomId,
                        "denominationName": denomName,
                        "denominationSymbol": null,
                        "denominationDisplayName": denomName,
                        "denominationIsSymbolPrefix": false,
                        "sourceId": sourceId,
                        "sourceRef": sku,
                        "majorVariantRootSourceId": null,
                        "majorVariantRootSourceRef": null,
                        "minorVariantRootSourceId": null,
                        "minorVariantRootSourceRef": null,
                        "overprintRootSourceId": null,
                        "overprintRootSourceRef": null,
                        "catalogCode": null,
                        "defaultCatalogName": null,
                        "allCatalogs": [],
                        "primaryImage": imageFilenames.length > 0 ? imageFilenames[0] : null,
                        "images": imageFilenames,
                        "details": details
                    },
                    "exportCategory": null,
                    "country": countryId ? {
                        "id": countryId,
                        "name": countryName,
                        "code": countryCode,
                        "displayName": countryName,
                        "shortName": countryCode
                    } : null,
                    "denomination": (denomName && countryId) ? {
                        "id": denomId,
                        "countryId": countryId,
                        "name": denomName,
                        "symbol": null,
                        "displayName": denomName,
                        "isSymbolPrefix": false,
                        "baseMultiplier": 1.0
                    } : null,
                    "source": {
                        "id": sourceId,
                        "name": sourceName,
                        "code": sourceId.replace(/^src_/, '')
                    },
                    "inventoryItem": inventoryItemPayload,
                    "financial": financialPayload
                };

                var processed = (typeof cleanItem === 'function') ? cleanItem(exportItem) : exportItem;
                if (processed) {
                    items.push(processed);
                }
            }

            // Build Sets with member links
            var sets = [];
            var seenSetIds = {};
            for (var setIdx = 0; setIdx < rawSets.length; setIdx++) {
                var setObj = rawSets[setIdx];
                if (!setObj || !setObj.name) continue;
                var setCat = normalizeCategoryName(setObj.category || globalCategoryName);
                var setCatId = setCat.toLowerCase().replace(/[^a-z0-9]/g, '_');
                var setCountry = setObj.country ? normalizeTitleCase(setObj.country) : null;
                var setCountryId = setCountry ? ("co_" + md5(setCountry).substring(0, 8)) : null;
                var setId = setObj.id || ("set_" + md5(setObj.name + "_" + (setCountryId || "global") + "_" + setCatId).substring(0, 8));
                if (seenSetIds[setId]) continue;
                seenSetIds[setId] = true;

                var memberItemIds = [];
                var memberSkus = setObj.member_skus || setObj.items || [];
                for (var mIdx = 0; mIdx < memberSkus.length; mIdx++) {
                    var mSku = String(memberSkus[mIdx]);
                    var targetId = skuToItemId[mSku] || skuToItemId[mSku.trim()] || (mSku.length === 36 ? mSku : null);
                    if (targetId) {
                        memberItemIds.push({
                            "referenceItemId": targetId,
                            "sequenceOrder": mIdx
                        });
                    }
                }

                // Also check reverse item-to-set map
                for (var itmId in itemSetsMap) {
                    var setNamesList = itemSetsMap[itmId];
                    for (var sn = 0; sn < setNamesList.length; sn++) {
                        if (setNamesList[sn].toLowerCase() === setObj.name.toLowerCase()) {
                            var alreadyIn = false;
                            for (var mi = 0; mi < memberItemIds.length; mi++) {
                                if (memberItemIds[mi].referenceItemId === itmId) {
                                    alreadyIn = true;
                                    break;
                                }
                            }
                            if (!alreadyIn) {
                                memberItemIds.push({
                                    "referenceItemId": itmId,
                                    "sequenceOrder": memberItemIds.length
                                });
                            }
                        }
                    }
                }

                sets.push({
                    "id": setId,
                    "categoryId": setCatId,
                    "countryId": setCountryId,
                    "sectionId": setObj.sectionId || setObj.section_id || null,
                    "parentSetId": null,
                    "name": setObj.name,
                    "code": setObj.code || null,
                    "setType": setObj.set_type || setObj.setType || "SERIES",
                    "description": setObj.description || null,
                    "startYear": setObj.start_year || setObj.startYear || null,
                    "endYear": setObj.end_year || setObj.endYear || null,
                    "expectedItemsCount": setObj.expected_items_count || setObj.expectedItemsCount || (memberItemIds.length > 0 ? memberItemIds.length : null),
                    "isAutoDiscovered": false,
                    "memberItemIds": memberItemIds
                });
            }

            var activeCount = 0;
            for (var itmI = 0; itmI < items.length; itmI++) {
                if (items[itmI].inventoryItem !== null) activeCount++;
            }

            var countriesList = [];
            for (var cKey in countriesMap) {
                if (countriesMap.hasOwnProperty(cKey)) {
                    countriesList.push(countriesMap[cKey]);
                }
            }
            countriesList.sort(function(a, b) {
                return a.name.localeCompare(b.name);
            });

            var headerObj = {
                "source": sourceName,
                "category": globalCategoryName,
                "version": "1.0",
                "exportedAt": new Date().toISOString(),
                "totalItems": items.length,
                "activeItems": activeCount,
                "soldItems": soldItemsCollector.length,
                "countriesCount": countriesList.length,
                "sectionsCount": sections.length,
                "setsCount": sets.length,
                "conditionsCount": conditions.length
            };

            var outputData = {
                "source": "Omnix",
                "version": "1.0",
                "dbSchemaVersion": 2,
                "categoryName": globalCategoryName,
                "header": headerObj,
                "totalItems": items.length,
                "countries": countriesList.length > 0 ? countriesList : null,
                "items": items,
                "sections": sections.length > 0 ? sections : null,
                "sets": sets.length > 0 ? sets : null,
                "conditions": conditions.length > 0 ? conditions : null
            };

            var backOfficeData = buildBackOfficeData(soldItemsCollector);

            if (typeof options.onBackOfficeExport === 'function') {
                options.onBackOfficeExport(backOfficeData);
            }
            if (options.backOfficeCollector && typeof options.backOfficeCollector === 'object') {
                options.backOfficeCollector.data = backOfficeData;
            }
            processOcfContents.lastBackOfficeData = backOfficeData;

            if (options.returnBackOffice === true) {
                return JSON.stringify({
                    "catalog": outputData,
                    "backOffice": backOfficeData
                });
            }

            return JSON.stringify(outputData);
        }

        // Aliases for entry points
        if (typeof processCatalogContents === 'undefined') {
            var processCatalogContents = processOcfContents;
        }
        """.trimIndent()
}
