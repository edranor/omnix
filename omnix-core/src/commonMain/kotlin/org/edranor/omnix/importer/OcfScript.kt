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
 * Embedded JavaScript runtime script for converting Omnix Common Format (OCF)
 * JSON feeds into standard Omnix Native JSON (OmnixExportData schema v2).
 *
 * Note: Must remain in sync with tools/ocf_to_omnix.js.
 */
object OcfScript {
    val SCRIPT =
        """
        /**
         * Omnix Common Format (OCF) to Omnix JSON Import Adapter.
         *
         * Transforms flat, human-readable commerce & catalog JSON (OCF) into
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

        function isPiiKey(key) {
            if (!key) return false;
            var k = String(key).trim().toLowerCase().replace(/[\s\-]+/g, '_');
            return k === 'sold_to' ||
                k === 'buyer' ||
                k === 'buyer_name' ||
                k === 'buyer_email' ||
                k === 'buyer_phone' ||
                k === 'buyer_address' ||
                k === 'customer' ||
                k === 'customer_name' ||
                k === 'customer_id' ||
                k === 'customer_email' ||
                k === 'customer_phone' ||
                k === 'customer_address' ||
                k === 'contact_name' ||
                k === 'contact_email' ||
                k === 'contact_phone' ||
                k === 'email' ||
                k === 'e_mail' ||
                k === 'phone' ||
                k === 'phone_number' ||
                k === 'telephone' ||
                k === 'mobile' ||
                k === 'address' ||
                k === 'street_address' ||
                k === 'shipping_address' ||
                k === 'shipping_name' ||
                k === 'billing_address' ||
                k === 'billing_name' ||
                k === 'delivery_address' ||
                k === 'delivery_name' ||
                k === 'recipient' ||
                k === 'recipient_name' ||
                k === 'postcode' ||
                k === 'postal_code' ||
                k === 'zip' ||
                k === 'zip_code' ||
                k === 'user_id' ||
                k === 'uid';
        }

        function isShillingDenomination(denomName) {
            if (!denomName) return false;
            var d = String(denomName).trim().toLowerCase();
            return d === 's' || d.indexOf('shilling') !== -1;
        }

        function formatFaceValueUnicode(val, denomName) {
            if (!val) return val;
            var s = String(val);
            if (isShillingDenomination(denomName) && /^£?\d+\/\d+(?:[½¼¾]|\.\d+)?[sSdD]?$/.test(s.trim())) {
                return s.trim();
            }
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
            s = s.replace(/\b([1-9]\d*)[.,]5\b(?=\s+[A-Za-z])/g, '$1½');
            s = s.replace(/\b0[.,]5\b(?=\s+[A-Za-z])/g, '½');

            return s;
        }

        var SINGULAR_PLURAL_UNITS = [
            ['Franc', 'Francs'],
            ['Cent', 'Cents'],
            ['Centime', 'Centimes'],
            ['Centavo', 'Centavos'],
            ['Centesimo', 'Centesimos'],
            ['Centimo', 'Centimos'],
            ['Sentimo', 'Sentimos'],
            ['Dollar', 'Dollars'],
            ['Peso', 'Pesos'],
            ['New Peso', 'New Pesos'],
            ['Peseta', 'Pesetas'],
            ['Escudo', 'Escudos'],
            ['Rupee', 'Rupees'],
            ['Anna', 'Annas'],
            ['Mil', 'Mils'],
            ['Millieme', 'Milliemes'],
            ['Piastre', 'Piastres'],
            ['Rouble', 'Roubles'],
            ['Kopeck', 'Kopecks'],
            ['Sol', 'Soles'],
            ['New Sol', 'New Soles'],
            ['Bolivar', 'Bolivares'],
            ['Cruzeiro', 'Cruzeiros'],
            ['Cruzado', 'Cruzados'],
            ['Sucre', 'Sucres'],
            ['Colon', 'Colones'],
            ['Cordoba', 'Cordobas'],
            ['Leone', 'Leones'],
            ['Butut', 'Bututs'],
            ['Double', 'Doubles'],
            ['Pound', 'Pounds'],
            ['Schilling', 'Schillings'],
            ['Mark', 'Marks'],
            ['Dirham', 'Dirhams'],
            ['Rial', 'Rials'],
            ['Riyal', 'Riyals'],
            ['Afghani', 'Afghanis'],
            ['Kwanza', 'Kwanzas'],
            ['Austral', 'Australes'],
            ['Guarani', 'Guaranies'],
            ['Drachma', 'Drachmai'],
            ['Markka', 'Markkaa'],
            ['Penni', 'Pennia'],
            ['Tolar', 'Tolarjev'],
            ['Lev', 'Leva'],
            ['Stotinka', 'Stotinki'],
            ['Leu', 'Lei'],
            ['Kopiyka', 'Kopiyok'],
            ['Agora', 'Agorot'],
            ['New Agora', 'New Agorot'],
            ['Pruta', 'Prutot'],
            ['Sheqel', 'Sheqalim'],
            ['New Sheqel', 'New Sheqalim'],
            ['Balboa', 'Balboas'],
            ['Cuartillo', 'Cuartillos'],
            ['Dinero', 'Dineros'],
            ['Kyat', 'Kyats'],
            ['Mohar', 'Mohars'],
            ['Dam', 'Dams'],
            ['Suka', 'Sukas'],
            ['Duit', 'Duiten'],
            ['Inti', 'Intis'],
            ['Mazuna', 'Mazunas'],
            ['Sengi', 'Sengis'],
            ['Kori', 'Koris'],
            ['Kuna', 'Kune'],
            ['Ban', 'Bani'],
            ['Eyrir', 'Aurar'],
            ['Lats', 'Lati'],
            ['Santims', 'Santimi'],
            ['Litas', 'Litai'],
            ['Centas', 'Centai']
        ];

        function parseNumericQuantity(rawVal) {
            if (!rawVal) return null;
            var s = String(rawVal).trim()
                .replace(/½/g, ' 1/2').replace(/¼/g, ' 1/4').replace(/¾/g, ' 3/4')
                .replace(/⅓/g, ' 1/3').replace(/⅔/g, ' 2/3').replace(/⅕/g, ' 1/5')
                .replace(/⅖/g, ' 2/5').replace(/⅗/g, ' 3/5').replace(/⅘/g, ' 4/5')
                .replace(/⅙/g, ' 1/6').replace(/⅚/g, ' 5/6').replace(/⅛/g, ' 1/8')
                .replace(/⅜/g, ' 3/8').replace(/⅝/g, ' 5/8').replace(/⅞/g, ' 7/8')
                .replace(/\s+/g, ' ').trim();
            if (s.indexOf('/') !== -1) {
                var parts = s.split(' ');
                if (parts.length === 2) {
                    var whole = parseFloat(parts[0]);
                    var frac = parts[1].split('/');
                    var n = parseFloat(frac[0]), d = parseFloat(frac[1]);
                    if (!isNaN(whole) && !isNaN(n) && !isNaN(d) && d !== 0) return whole + (n / d);
                } else {
                    var fracOnly = s.replace(/\s+/g, '').split('/');
                    var n2 = parseFloat(fracOnly[0]), d2 = parseFloat(fracOnly[1]);
                    if (!isNaN(n2) && !isNaN(d2) && d2 !== 0) return n2 / d2;
                }
                return null;
            }
            var f = parseFloat(s.replace(',', '.'));
            return isNaN(f) ? null : f;
        }

        function normalizeCurrencyUnitForQuantity(unitStr, quantity, countryName) {
            if (!unitStr) return '';
            var u = normalizeTitleCase(String(unitStr).replace(/\s+/g, ' ').trim());
            var uLow = u.toLowerCase();
            var cLow = String(countryName || '').toLowerCase();
            var hasQty = (typeof quantity === 'number' && !isNaN(quantity));
            var isPlural = hasQty ? (quantity > 1.0) : null;

            function pick(sing, plur, defPlur) {
                if (isPlural === null) return defPlur ? plur : sing;
                return isPlural ? plur : sing;
            }

            if (/^(pesatas?|ptas?|peatas|pesats|pestas|pesetas?)$/.test(uLow)) {
                return pick('Peseta', 'Pesetas', uLow.charAt(uLow.length - 1) === 's' || uLow === 'pta');
            }
            if (/^(frabcs?|frncs?|franks?|franken|francs?)$/.test(uLow)) {
                return pick('Franc', 'Francs', uLow.charAt(uLow.length - 1) === 's' || uLow === 'franken');
            }
            if (/^(ringit|ringitt|ringgits?)$/.test(uLow)) return 'Ringgit';
            if (/^(reichpfennig|reichspfennig(?:e|s)?)$/.test(uLow)) return 'Reichspfennig';
            if (/^(rentenpfennig(?:e|s)?|renten pfennig)$/.test(uLow)) return 'Rentenpfennig';
            if (/^(pfennig(?:e|s)?)$/.test(uLow)) return 'Pfennig';
            if (/^(shillingi|shilingi)$/.test(uLow)) return 'Shilingi';
            if (/^(halalas?)$/.test(uLow)) return 'Halala';
            if (/^(millienes?|miliemes?|milliemes?)$/.test(uLow)) {
                return pick('Millieme', 'Milliemes', uLow.charAt(uLow.length - 1) === 's');
            }
            if (/^(cent[eié]simos?|cent[ei]simi)$/.test(uLow)) {
                if (cLow.indexOf('ital') !== -1 || uLow.charAt(uLow.length - 1) === 'i') {
                    return pick('Centesimo', 'Centesimi', uLow.charAt(uLow.length - 1) === 'i');
                }
                return pick('Centesimo', 'Centesimos', uLow.charAt(uLow.length - 1) === 's');
            }
            if (/^(c[eé]ntimos?)$/.test(uLow)) {
                return pick('Centimo', 'Centimos', uLow.charAt(uLow.length - 1) === 's');
            }
            if (/^(dirhems?|dirhams?)$/.test(uLow)) {
                return pick('Dirham', 'Dirhams', uLow.charAt(uLow.length - 1) === 's');
            }
            if (/^(rubles?|roubles?)$/.test(uLow)) {
                return pick('Rouble', 'Roubles', uLow.charAt(uLow.length - 1) === 's');
            }
            if (/^(fils?)$/.test(uLow)) {
                return (isPlural === true || uLow === 'fils') ? 'Fils' : 'Fil';
            }
            if (/^(dinars?|dinara)$/.test(uLow)) {
                if (cLow.indexOf('yugoslav') !== -1 || uLow === 'dinara') {
                    return pick('Dinar', 'Dinara', uLow !== 'dinar');
                }
                return pick('Dinar', 'Dinars', uLow === 'dinars');
            }
            if (/^(krone|kroner)$/.test(uLow)) {
                return pick('Krone', 'Kroner', uLow === 'kroner');
            }
            if (/^(krona|kronor|kronur)$/.test(uLow)) {
                if (cLow.indexOf('iceland') !== -1 || uLow === 'kronur') {
                    return pick('Krona', 'Kronur', uLow === 'kronur');
                }
                return pick('Krona', 'Kronor', uLow === 'kronor');
            }

            for (var i = 0; i < SINGULAR_PLURAL_UNITS.length; i++) {
                var pair = SINGULAR_PLURAL_UNITS[i];
                if (uLow === pair[0].toLowerCase()) return pick(pair[0], pair[1], false);
                if (uLow === pair[1].toLowerCase()) return pick(pair[0], pair[1], true);
            }
            return u;
        }

        function normalizeFaceValueString(rawFv, countryName, denomName) {
            if (!rawFv) return rawFv;
            var s = formatFaceValueUnicode(String(rawFv).trim(), denomName);
            var m = s.match(/^(\d+\s+\d+\/\d+|\d+\/\d+|\d+(?:[½¼¾⅓⅔⅕⅖⅗⅘⅙⅚⅛⅜⅝⅞]|[.,]\d+)?|[½¼¾⅓⅔⅕⅖⅗⅘⅙⅚⅛⅜⅝⅞])\s+([A-Za-z][A-Za-z\s']*)$/);
            if (m) {
                var qty = parseNumericQuantity(m[1]);
                var normUnit = normalizeCurrencyUnitForQuantity(m[2], qty, countryName);
                return formatFaceValueUnicode(m[1] + ' ' + normUnit);
            }
            return s;
        }

        var GB_INSCRIPTIONS = {
            '¼ farthing': 'Quarter Farthing',
            '1/4 farthing': 'Quarter Farthing',
            'quarter farthing': 'Quarter Farthing',
            '⅓ farthing': 'Third Farthing',
            '1/3 farthing': 'Third Farthing',
            'third farthing': 'Third Farthing',
            '½ farthing': 'Half Farthing',
            '1/2 farthing': 'Half Farthing',
            'half farthing': 'Half Farthing',
            '1 farthing': 'One Farthing',
            'farthing': 'One Farthing',
            '1/4d': 'One Farthing',
            '¼d': 'One Farthing',
            '1/10d': 'One Tenth Penny',
            'one tenth penny': 'One Tenth Penny',
            '½d': 'Half Penny',
            '1/2d': 'Half Penny',
            'halfpenny': 'Half Penny',
            'half penny': 'Half Penny',
            '1d': 'One Penny',
            'penny': 'One Penny',
            '2d': 'Twopence',
            'twopence': 'Twopence',
            '3d': 'Threepence',
            'threepence': 'Threepence',
            '4d': 'Fourpence',
            'fourpence': 'Fourpence',
            'groat': 'Fourpence',
            '6d': 'Sixpence',
            'sixpence': 'Sixpence',
            '¼ crown': 'Quarter Crown',
            '1/4 crown': 'Quarter Crown',
            'quarter crown': 'Quarter Crown',
            '1/-': 'One Shilling',
            '1 shilling': 'One Shilling',
            'shilling': 'One Shilling',
            '2/-': 'Two Shillings',
            '2 shillings': 'Two Shillings',
            'two shillings': 'Two Shillings',
            'florin': 'Two Shillings',
            '2/6': 'Half Crown',
            'half crown': 'Half Crown',
            '4/-': 'Double Florin',
            'double florin': 'Double Florin',
            '5/-': 'Five Shillings',
            '5 shillings': 'Five Shillings',
            'five shillings': 'Five Shillings',
            'crown': 'Five Shillings',
            '1 crown': 'Five Shillings',
            '10/-': 'Half Sovereign',
            'half sovereign': 'Half Sovereign',
            '½p': 'Half Penny',
            '1/2p': 'Half Penny',
            '1p': 'One Penny',
            '2p': 'Two Pence',
            '5p': 'Five Pence',
            '10p': 'Ten Pence',
            '20p': 'Twenty Pence',
            '25p': 'Twenty Five Pence',
            '50p': 'Fifty Pence',
            '£1': 'One Pound',
            '1 pound': 'One Pound',
            'one pound': 'One Pound',
            '£2': 'Two Pounds',
            '2 pounds': 'Two Pounds',
            'two pounds': 'Two Pounds',
            '£5': 'Five Pounds',
            '5 pounds': 'Five Pounds',
            'five pounds': 'Five Pounds'
        };

        function formatFaceValueInscription(faceValue, denomName, categoryId) {
            var fv = faceValue ? String(faceValue).trim() : '';
            var den = denomName ? String(denomName).trim() : '';
            if (!fv && !den) return null;
            var isCoins = !categoryId || categoryId === 'coins';
            if (isCoins) {
                if (den.toLowerCase() === 'sovereign') return 'Sovereign';
                if (fv && GB_INSCRIPTIONS[fv.toLowerCase()]) {
                    return GB_INSCRIPTIONS[fv.toLowerCase()];
                }
                if (den && GB_INSCRIPTIONS[den.toLowerCase()]) {
                    return GB_INSCRIPTIONS[den.toLowerCase()];
                }
            }
            return fv || den || null;
        }

        function normalizePreDecimalFaceValue(rawVal) {
            if (!rawVal) return '';
            var s = String(rawVal).replace(/\*/g, ' x ').replace(/\+/g, ' + ').trim();
            if (/['’‘´]/.test(s)) {
                s = s.replace(/['’‘´]/g, '/');
                s = s.replace(/^£?(\d+)\/(\d+(?:[½¼¾]|\.\d+|\/\d+)?)[sSdD]?$/, '$1/$2');
            } else {
                s = s.replace(/^£?(\d+)\/(\d+(?:[½¼¾]|\.\d+|\/\d+)?)[sS]$/, '$1/$2');
            }
            return s.trim();
        }

        function parseCatalogCode(rawVal) {
            if (!rawVal) return { prefix: null, number: null, suffix: null };
            var trimmed = String(rawVal).trim();
            var match = trimmed.match(/^(.*?)(\d+(?:\.\d+)?)(.*)$/);
            if (!match) {
                return { prefix: trimmed, number: null, suffix: null };
            }
            var prefix = match[1].trim() || null;
            var number = parseFloat(match[2]);
            var suffix = match[3].trim() || null;
            return {
                prefix: prefix,
                number: isNaN(number) ? null : number,
                suffix: suffix
            };
        }

        function parseCatalogCodesList(raw) {
            var allCatalogs = [];
            if (!raw) return allCatalogs;
            var rawInput = raw.allCatalogs || raw.all_catalogs || raw.catalog_codes || raw.catalogCodes || raw.catalog_code || raw.catalogCode;
            if (!rawInput) return allCatalogs;

            if (Array.isArray(rawInput)) {
                for (var i = 0; i < rawInput.length; i++) {
                    var entry = rawInput[i];
                    if (!entry) continue;
                    if (typeof entry === 'string') {
                        var parts = entry.split(':');
                        if (parts.length === 2) {
                            var pub = parts[0].trim();
                            var val = parts[1].trim();
                            var parsed = parseCatalogCode(val);
                            allCatalogs.push({
                                "code": pub,
                                "name": pub,
                                "value": val,
                                "prefix": parsed.prefix,
                                "number": parsed.number,
                                "suffix": parsed.suffix
                            });
                        }
                    } else if (typeof entry === 'object') {
                        var cCode = String(entry.code || entry.publisher || entry.name || '').trim();
                        var cName = String(entry.name || entry.publisher || cCode).trim();
                        var cVal = String(entry.value !== undefined ? entry.value : (entry.catalog_code || '')).trim();
                        if (cCode && cVal) {
                            var pObj = (entry.prefix !== undefined || entry.number !== undefined || entry.suffix !== undefined)
                                ? { prefix: entry.prefix || null, number: entry.number !== undefined ? entry.number : null, suffix: entry.suffix || null }
                                : parseCatalogCode(cVal);
                            allCatalogs.push({
                                "code": cCode,
                                "name": cName,
                                "value": cVal,
                                "prefix": pObj.prefix,
                                "number": pObj.number,
                                "suffix": pObj.suffix
                            });
                        }
                    }
                }
            } else if (typeof rawInput === 'string' && rawInput.trim()) {
                var pairs = rawInput.split(',');
                for (var j = 0; j < pairs.length; j++) {
                    var pairParts = pairs[j].split(':');
                    if (pairParts.length === 2) {
                        var pCode = pairParts[0].trim();
                        var pVal = pairParts[1].trim();
                        if (pCode && pVal) {
                            var parsedStr = parseCatalogCode(pVal);
                            allCatalogs.push({
                                "code": pCode,
                                "name": pCode,
                                "value": pVal,
                                "prefix": parsedStr.prefix,
                                "number": parsedStr.number,
                                "suffix": parsedStr.suffix
                            });
                        }
                    }
                }
            }
            return allCatalogs;
        }

        function firstNonBlank() {
            for (var i = 0; i < arguments.length; i++) {
                var val = arguments[i];
                if (val !== undefined && val !== null) {
                    var trimmed = String(val).trim();
                    if (trimmed !== "") return trimmed;
                }
            }
            return null;
        }

        function parseIsoDateToNum(dateStr) {
            if (dateStr === null || dateStr === undefined) return null;
            var clean = String(dateStr).trim();
            if (!clean) return null;
            var isoMatch = clean.match(/^(\d{4})-(\d{2})-(\d{2})$/);
            if (!isoMatch) return null;
            var y = parseInt(isoMatch[1], 10);
            var m = parseInt(isoMatch[2], 10);
            var d = parseInt(isoMatch[3], 10);
            if (y < 1000 || y > 9999 || m < 1 || m > 12 || d < 1) return null;
            var isLeap = (y % 4 === 0 && (y % 100 !== 0 || y % 400 === 0));
            var maxDays = [31, isLeap ? 29 : 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31][m - 1];
            if (d > maxDays) return null;
            return y * 10000 + m * 100 + d;
        }

        function parseStrictYearInt(val) {
            if (val === null || val === undefined || val === '') return null;
            if (typeof val === 'boolean') return NaN;
            if (typeof val === 'number') {
                return (isFinite(val) && Math.floor(val) === val) ? val : NaN;
            }
            var s = String(val).trim();
            if (!/^\d+$/.test(s)) return NaN;
            return parseInt(s, 10);
        }

        function parseDateToNum(dateStr) {
            if (!dateStr) return null;
            var clean = String(dateStr).trim();
            if (!clean) return null;

            var isoMatch = clean.match(/^(\d{4})-(\d{1,2})-(\d{1,2})/);
            if (isoMatch) {
                var y = parseInt(isoMatch[1], 10);
                var m = parseInt(isoMatch[2], 10);
                var d = parseInt(isoMatch[3], 10);
                if (y >= 1000 && y <= 9999) return y * 10000 + m * 100 + d;
            }

            var ymMatch = clean.match(/^(\d{4})-(\d{1,2})$/);
            if (ymMatch) {
                var y2 = parseInt(ymMatch[1], 10);
                var m2 = parseInt(ymMatch[2], 10);
                if (y2 >= 1000 && y2 <= 9999) return y2 * 10000 + m2 * 100 + 1;
            }

            var euroMatch = clean.match(/^(\d{1,2})[\/\.](\d{1,2})[\/\.](\d{4})/);
            if (euroMatch) {
                var d3 = parseInt(euroMatch[1], 10);
                var m3 = parseInt(euroMatch[2], 10);
                var y3 = parseInt(euroMatch[3], 10);
                if (y3 >= 1000 && y3 <= 9999) return y3 * 10000 + m3 * 100 + d3;
            }

            var yearMatch = clean.match(/\b(\d{4})\b/);
            if (yearMatch) {
                var y4 = parseInt(yearMatch[1], 10);
                if (y4 >= 1000 && y4 <= 9999) return y4 * 10000 + 101;
            }
            return null;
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

        function resolveCountryCode(name) {
            if (!name) return null;
            var clean = String(name).trim().replace(/\.+$/, '').toUpperCase();
            return ISO_COUNTRY_CODES[clean] || null;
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
                   u === 'TOKENS/MEDALLIONS' ||
                   u === 'TOKENS/ MEDALLIONS' ||
                   u === 'TOKENS / MEDALLIONS' ||
                   u === 'TOKENS & MEDALLIONS' ||
                   u === 'TOKENS AND MEDALLIONS' ||
                   u === 'MEDALS & TOKENS' ||
                   u === 'MEDALS AND TOKENS' ||
                   u === 'MEDALS/TOKENS' ||
                   u === 'MEDALS / TOKENS' ||
                   u === 'MEDALS/ TOKENS' ||
                   u === 'TOKENS' ||
                   u === 'MEDALLIONS' ||
                   u === 'WORLD BANKNOTES' ||
                   u === 'WORLD BANKNOTE' ||
                   u === 'BANKNOTES' ||
                   u === 'BANKNOTE' ||
                   u === 'WORLD STAMPS' ||
                   u === 'WORLD STAMP' ||
                   u === 'STAMPS' ||
                   u === 'STAMP' ||
                   u.indexOf('BULK COLLECTION') !== -1 ||
                   u.indexOf('BULK LOT') !== -1 ||
                   u.indexOf('COIN SET') !== -1;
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
                "format": "omnix_common_v1",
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
            var excludeSoldInventory = (options.excludeSoldInventory === true);

            function failValidation(errList) {
                var summary = "OCF validation failed (" + errList.length + " error(s)): " + errList.slice(0, 10).join("; ");
                return JSON.stringify({ error: summary, errors: errList });
            }

            var rawData;
            try {
                rawData = JSON.parse(inputStr);
            } catch (e) {
                return failValidation(["Invalid JSON input: " + e.message]);
            }

            // Support wrapped array format [{filename: "...", content: "..."}] and direct OCF JSON object
            var sourceData = null;
            if (Array.isArray(rawData)) {
                if (rawData.length > 0 && rawData[0] && typeof rawData[0] === 'object' && rawData[0].content !== undefined) {
                    try {
                        sourceData = JSON.parse(rawData[0].content);
                    } catch (e2) {
                        return failValidation(["Invalid JSON content in wrapped file: " + e2.message]);
                    }
                } else {
                    return failValidation(["OCF root must be a JSON object with 'format' and 'items'"]);
                }
            } else if (typeof rawData === 'object' && rawData !== null) {
                sourceData = rawData;
            } else {
                return failValidation(["Unrecognized OCF structure"]);
            }

            var validationErrors = [];
            if (!sourceData || typeof sourceData !== 'object' || Array.isArray(sourceData)) {
                return failValidation(["OCF root must be a JSON object"]);
            }
            if (sourceData.dbSchemaVersion !== undefined) {
                validationErrors.push("Native Omnix archive ('dbSchemaVersion') cannot be imported as OCF");
            }

            var ocfFormat = sourceData.format || (sourceData.header && typeof sourceData.header === 'object' ? sourceData.header.format : null) || null;
            if (ocfFormat !== "omnix_common_v1" && ocfFormat !== "omnix_catalog_v1") {
                validationErrors.push("Unsupported or missing OCF format '" + (ocfFormat || "") + "' (expected 'omnix_common_v1' or 'omnix_catalog_v1')");
            }

            var hasCommerceArrays = Array.isArray(sourceData.customers) || Array.isArray(sourceData.orders);
            var allowMissingItems = Boolean(options.returnBackOffice === true && hasCommerceArrays);
            var rawItems = [];
            if (Array.isArray(sourceData.items)) {
                rawItems = sourceData.items;
            } else if (!allowMissingItems) {
                if (hasCommerceArrays) {
                    validationErrors.push("OCF file contains commerce records only (no 'items' array); import in Omnix BackOffice");
                } else {
                    validationErrors.push("Missing or invalid 'items' array in OCF payload");
                }
            }

            var rootCatRaw = (sourceData.category && String(sourceData.category).trim()) ||
                (sourceData.header && typeof sourceData.header === 'object' && sourceData.header.category && String(sourceData.header.category).trim()) ||
                null;
            var rootCategoryName = rootCatRaw ? normalizeCategoryName(rootCatRaw) : null;
            var feedCategoryName = rootCategoryName;

            var allowedCategorySlugs = {};
            var hasExplicitFeedCategories = false;
            if (rootCategoryName) {
                allowedCategorySlugs[rootCategoryName.toLowerCase().replace(/[^a-z0-9]/g, '_')] = true;
                hasExplicitFeedCategories = true;
            }
            if (!rootCategoryName && rawItems.length === 0 && !allowMissingItems) {
                validationErrors.push("Missing required root 'category'");
            }
            for (var catScanIdx = 0; catScanIdx < rawItems.length; catScanIdx++) {
                var scanItem = rawItems[catScanIdx];
                if (!scanItem || typeof scanItem !== 'object' || Array.isArray(scanItem)) continue;
                var itemCatRaw = scanItem.category ? String(scanItem.category).trim() : "";
                if (!rootCategoryName && !itemCatRaw) {
                    validationErrors.push("Item[" + catScanIdx + "]: missing required 'category' when root 'category' is omitted");
                    continue;
                }
                var scanCat = itemCatRaw ? normalizeCategoryName(itemCatRaw) : rootCategoryName;
                if (scanCat) {
                    if (!feedCategoryName) feedCategoryName = scanCat;
                    allowedCategorySlugs[scanCat.toLowerCase().replace(/[^a-z0-9]/g, '_')] = true;
                    hasExplicitFeedCategories = true;
                }
            }
            if (!feedCategoryName) {
                feedCategoryName = "Coins";
            }
            function isCategoryAllowedInFeed(rawEntityCat) {
                if (!hasExplicitFeedCategories || !rawEntityCat) return true;
                var normCat = normalizeCategoryName(rawEntityCat);
                var normSlug = normCat.toLowerCase().replace(/[^a-z0-9]/g, '_');
                return Boolean(allowedCategorySlugs[normSlug]);
            }

            // Header count consistency checks
            if (Array.isArray(sourceData.items)) {
                if (sourceData.total_items !== undefined && sourceData.total_items !== null) {
                    if (Number(sourceData.total_items) !== rawItems.length) {
                        validationErrors.push("Root total_items (" + sourceData.total_items + ") does not match items length (" + rawItems.length + ")");
                    }
                }
                if (sourceData.header && typeof sourceData.header === 'object') {
                    if (sourceData.header.total_items !== undefined && sourceData.header.total_items !== null &&
                        Number(sourceData.header.total_items) !== rawItems.length) {
                        validationErrors.push("Header total_items (" + sourceData.header.total_items + ") does not match items length (" + rawItems.length + ")");
                    }
                    if (sourceData.header.sections_count !== undefined && sourceData.header.sections_count !== null &&
                        Array.isArray(sourceData.sections) && Number(sourceData.header.sections_count) !== sourceData.sections.length) {
                        validationErrors.push("Header sections_count (" + sourceData.header.sections_count + ") does not match sections length (" + sourceData.sections.length + ")");
                    }
                    if (sourceData.header.sets_count !== undefined && sourceData.header.sets_count !== null &&
                        Array.isArray(sourceData.sets) && Number(sourceData.header.sets_count) !== sourceData.sets.length) {
                        validationErrors.push("Header sets_count (" + sourceData.header.sets_count + ") does not match sets length (" + sourceData.sets.length + ")");
                    }
                    if (sourceData.header.conditions_count !== undefined && sourceData.header.conditions_count !== null &&
                        Array.isArray(sourceData.conditions) && Number(sourceData.header.conditions_count) !== sourceData.conditions.length) {
                        validationErrors.push("Header conditions_count (" + sourceData.header.conditions_count + ") does not match conditions length (" + sourceData.conditions.length + ")");
                    }
                }
            }

            // Validate Countries if provided
            var countriesMap = {};
            var seenCountryIds = {};
            if (sourceData.countries !== undefined && sourceData.countries !== null) {
                if (!Array.isArray(sourceData.countries)) {
                    validationErrors.push("'countries' must be an array");
                } else {
                    for (var vcIdx = 0; vcIdx < sourceData.countries.length; vcIdx++) {
                        var cObj = sourceData.countries[vcIdx];
                        if (!cObj || typeof cObj !== 'object' || Array.isArray(cObj)) {
                            validationErrors.push("Country[" + vcIdx + "]: must be an object");
                            continue;
                        }
                        var cRawName = (cObj.name !== undefined && cObj.name !== null) ? String(cObj.name).trim() : "";
                        if (!cRawName) {
                            validationErrors.push("Country[" + vcIdx + "]: missing required 'name'");
                            continue;
                        }
                        if (isPseudoCountry(cRawName)) {
                            validationErrors.push("Country[" + vcIdx + "]: pseudo-country '" + cRawName + "' is not allowed in OCF");
                            continue;
                        }
                        var cName = normalizeTitleCase(cRawName);
                        var cId = cObj.id ? String(cObj.id).trim() : ("co_" + md5(cName).substring(0, 8));
                        if (cObj.id) {
                            if (seenCountryIds[cId]) {
                                validationErrors.push("Country[" + vcIdx + "]: duplicate country id '" + cId + "'");
                            }
                            seenCountryIds[cId] = true;
                        }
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
            }

            function peekCountryMeta(rawCountryStr, isRef) {
                if (!rawCountryStr) return null;
                var cleanCountry = sanitizeValue(String(rawCountryStr));
                if (!cleanCountry || isPseudoCountry(cleanCountry)) return null;
                var cName = isRef ? cleanCountry : normalizeTitleCase(cleanCountry);
                var cKey = cName.toLowerCase();
                var existing = countriesMap[cKey];
                if (existing) {
                    return { "id": existing.id, "name": existing.name };
                }
                return { "id": "co_" + md5(cName).substring(0, 8), "name": cName };
            }

            // Validate Sections if provided
            var VALID_SECTION_TYPES = { "TEMPORAL": true, "SPECIALTY": true, "THEMATIC": true, "GEOGRAPHIC": true, "CUSTOM": true };
            var declaredSectionIds = {};
            var declaredSectionMetaById = {};
            var declaredSectionsByLookup = {};
            if (sourceData.sections !== undefined && sourceData.sections !== null) {
                if (!Array.isArray(sourceData.sections)) {
                    validationErrors.push("'sections' must be an array");
                } else {
                    for (var vsIdx = 0; vsIdx < sourceData.sections.length; vsIdx++) {
                        var sec = sourceData.sections[vsIdx];
                        if (!sec || typeof sec !== 'object' || Array.isArray(sec)) {
                            validationErrors.push("Section[" + vsIdx + "]: must be an object");
                            continue;
                        }
                        var sNameVal = (sec.name !== undefined && sec.name !== null) ? String(sec.name).trim() : "";
                        if (!sNameVal) {
                            validationErrors.push("Section[" + vsIdx + "]: missing required 'name'");
                            continue;
                        }
                        var sIdExplicit = (sec.id !== undefined && sec.id !== null) ? String(sec.id).trim() : "";
                        if (ocfFormat === "omnix_common_v1" && !sIdExplicit) {
                            validationErrors.push("Section[" + vsIdx + "] ('" + sNameVal + "'): missing required 'id' for omnix_common_v1");
                        }
                        if (sec.category && !isCategoryAllowedInFeed(sec.category)) {
                            validationErrors.push("Section '" + sNameVal + "' has foreign category '" + sec.category + "'");
                        }
                        var sCatVal = normalizeCategoryName(sec.category || feedCategoryName);
                        var sCatIdVal = sCatVal.toLowerCase().replace(/[^a-z0-9]/g, '_');

                        var sRawCountry = (sec.country !== undefined && sec.country !== null) ? String(sec.country).trim() : "";
                        if (sRawCountry && isPseudoCountry(sRawCountry)) {
                            validationErrors.push("Section '" + sNameVal + "' has pseudo-country '" + sRawCountry + "'");
                        }
                        var sCountryMeta = sRawCountry ? peekCountryMeta(sRawCountry, false) : null;
                        var sCountryIdVal = (sec.country_id !== undefined && sec.country_id !== null && String(sec.country_id).trim() !== "")
                            ? String(sec.country_id).trim()
                            : ((sec.countryId !== undefined && sec.countryId !== null && String(sec.countryId).trim() !== "")
                                ? String(sec.countryId).trim()
                                : (sCountryMeta ? sCountryMeta.id : null));
                        var sCountryGroupIdVal = (sec.country_group_id !== undefined && sec.country_group_id !== null && String(sec.country_group_id).trim() !== "")
                            ? String(sec.country_group_id).trim()
                            : ((sec.countryGroupId !== undefined && sec.countryGroupId !== null && String(sec.countryGroupId).trim() !== "")
                                ? String(sec.countryGroupId).trim()
                                : null);
                        var sAppliesToAllVal = (sec.appliesToAllCountries !== undefined)
                            ? Boolean(sec.appliesToAllCountries)
                            : ((sec.applies_to_all_countries !== undefined)
                                ? Boolean(sec.applies_to_all_countries)
                                : (!sCountryIdVal && !sCountryGroupIdVal));
                        if (sAppliesToAllVal) {
                            sCountryIdVal = null;
                            sCountryGroupIdVal = null;
                        } else if (sCountryIdVal) {
                            sCountryGroupIdVal = null;
                        }

                        var sScopeTagVal = sCountryIdVal || sCountryGroupIdVal || (sAppliesToAllVal ? "global" : "unassigned");
                        var secIdVal = sIdExplicit || ("sec_" + md5(sNameVal + "_" + sScopeTagVal + "_" + sCatIdVal).substring(0, 8));
                        if (declaredSectionIds[secIdVal]) {
                            validationErrors.push("Section[" + vsIdx + "]: duplicate section id '" + secIdVal + "'");
                        }
                        declaredSectionIds[secIdVal] = true;
                        declaredSectionMetaById[secIdVal] = {
                            id: secIdVal,
                            name: sNameVal,
                            catId: sCatIdVal,
                            countryId: sCountryIdVal,
                            countryGroupId: sCountryGroupIdVal,
                            appliesToAllCountries: sAppliesToAllVal
                        };
                        declaredSectionsByLookup[(sNameVal + "_" + sScopeTagVal + "_" + sCatIdVal).toLowerCase()] = secIdVal;

                        var secTypeRaw = (sec.section_type !== undefined && sec.section_type !== null)
                            ? String(sec.section_type).trim()
                            : ((sec.sectionType !== undefined && sec.sectionType !== null) ? String(sec.sectionType).trim() : null);
                        if (secTypeRaw && !VALID_SECTION_TYPES[secTypeRaw]) {
                            validationErrors.push("Section '" + sNameVal + "': invalid section_type '" + secTypeRaw + "'");
                        }

                        var vStartYr = (sec.start_year !== undefined && sec.start_year !== null && sec.start_year !== "") ? sec.start_year
                            : ((sec.startYear !== undefined && sec.startYear !== null && sec.startYear !== "") ? sec.startYear : null);
                        var vEndYr = (sec.end_year !== undefined && sec.end_year !== null && sec.end_year !== "") ? sec.end_year
                            : ((sec.endYear !== undefined && sec.endYear !== null && sec.endYear !== "") ? sec.endYear : null);
                        var pStartYr = parseStrictYearInt(vStartYr);
                        var pEndYr = parseStrictYearInt(vEndYr);
                        if (vStartYr !== null && (isNaN(pStartYr) || pStartYr < 1000 || pStartYr > 9999)) {
                            validationErrors.push("Section '" + sNameVal + "': invalid start_year '" + vStartYr + "'");
                        }
                        if (vEndYr !== null && (isNaN(pEndYr) || pEndYr < 1000 || pEndYr > 9999)) {
                            validationErrors.push("Section '" + sNameVal + "': invalid end_year '" + vEndYr + "'");
                        }
                        if (pStartYr !== null && pEndYr !== null && !isNaN(pStartYr) && !isNaN(pEndYr) && pStartYr > pEndYr) {
                            validationErrors.push("Section '" + sNameVal + "': start_year (" + pStartYr + ") exceeds end_year (" + pEndYr + ")");
                        }

                        var sdRaw = (sec.start_date !== undefined && sec.start_date !== null) ? sec.start_date : sec.startDate;
                        var edRaw = (sec.end_date !== undefined && sec.end_date !== null) ? sec.end_date : sec.endDate;
                        var esdRaw = (sec.effective_start_date !== undefined && sec.effective_start_date !== null) ? sec.effective_start_date : sec.effectiveStartDate;
                        var eedRaw = (sec.effective_end_date !== undefined && sec.effective_end_date !== null) ? sec.effective_end_date : sec.effectiveEndDate;

                        var sdNumParsed = (sdRaw !== undefined && sdRaw !== null && String(sdRaw).trim() !== "") ? parseIsoDateToNum(sdRaw) : null;
                        if (sdRaw !== undefined && sdRaw !== null && String(sdRaw).trim() !== "" && sdNumParsed === null) {
                            validationErrors.push("Section '" + sNameVal + "': invalid start_date '" + sdRaw + "' (expected YYYY-MM-DD)");
                        }
                        var edNumParsed = (edRaw !== undefined && edRaw !== null && String(edRaw).trim() !== "") ? parseIsoDateToNum(edRaw) : null;
                        if (edRaw !== undefined && edRaw !== null && String(edRaw).trim() !== "" && edNumParsed === null) {
                            validationErrors.push("Section '" + sNameVal + "': invalid end_date '" + edRaw + "' (expected YYYY-MM-DD)");
                        }
                        if (sdNumParsed !== null && edNumParsed !== null && sdNumParsed > edNumParsed) {
                            validationErrors.push("Section '" + sNameVal + "': start_date (" + sdRaw + ") exceeds end_date (" + edRaw + ")");
                        }

                        var esdNumParsed = (esdRaw !== undefined && esdRaw !== null && String(esdRaw).trim() !== "") ? parseIsoDateToNum(esdRaw) : null;
                        if (esdRaw !== undefined && esdRaw !== null && String(esdRaw).trim() !== "" && esdNumParsed === null) {
                            validationErrors.push("Section '" + sNameVal + "': invalid effective_start_date '" + esdRaw + "' (expected YYYY-MM-DD)");
                        }
                        var eedNumParsed = (eedRaw !== undefined && eedRaw !== null && String(eedRaw).trim() !== "") ? parseIsoDateToNum(eedRaw) : null;
                        if (eedRaw !== undefined && eedRaw !== null && String(eedRaw).trim() !== "" && eedNumParsed === null) {
                            validationErrors.push("Section '" + sNameVal + "': invalid effective_end_date '" + eedRaw + "' (expected YYYY-MM-DD)");
                        }
                        if (esdNumParsed !== null && eedNumParsed !== null && esdNumParsed > eedNumParsed) {
                            validationErrors.push("Section '" + sNameVal + "': effective_start_date (" + esdRaw + ") exceeds effective_end_date (" + eedRaw + ")");
                        }

                        var dateNumFields = [
                            ['start_date_num', sec.start_date_num !== undefined ? sec.start_date_num : sec.startDateNum],
                            ['end_date_num', sec.end_date_num !== undefined ? sec.end_date_num : sec.endDateNum],
                            ['effective_start_date_num', sec.effective_start_date_num !== undefined ? sec.effective_start_date_num : sec.effectiveStartDateNum],
                            ['effective_end_date_num', sec.effective_end_date_num !== undefined ? sec.effective_end_date_num : sec.effectiveEndDateNum]
                        ];
                        for (var dnfIdx = 0; dnfIdx < dateNumFields.length; dnfIdx++) {
                            var dnVal = dateNumFields[dnfIdx][1];
                            if (dnVal !== undefined && dnVal !== null && dnVal !== "") {
                                var dnInt = Number(dnVal);
                                if (typeof dnVal === 'boolean' || isNaN(dnInt) || Math.floor(dnInt) !== dnInt || dnInt < 10000101 || dnInt > 99991231) {
                                    validationErrors.push("Section '" + sNameVal + "': invalid " + dateNumFields[dnfIdx][0] + " '" + dnVal + "'");
                                }
                            }
                        }
                    }
                    // Validate parent_section_id references
                    for (var pSecIdx = 0; pSecIdx < sourceData.sections.length; pSecIdx++) {
                        var pSec = sourceData.sections[pSecIdx];
                        if (!pSec || typeof pSec !== 'object') continue;
                        var parentSecRef = pSec.parent_section_id || pSec.parentSectionId || null;
                        if (parentSecRef && !declaredSectionIds[String(parentSecRef).trim()]) {
                            validationErrors.push("Section '" + (pSec.name || pSecIdx) + "': parent_section_id '" + parentSecRef + "' not declared in sections[]");
                        }
                    }
                }
            }

            // Validate Conditions if provided
            var seenConditionKeys = {};
            if (sourceData.conditions !== undefined && sourceData.conditions !== null) {
                if (Array.isArray(sourceData.conditions)) {
                    for (var vcndIdx = 0; vcndIdx < sourceData.conditions.length; vcndIdx++) {
                        var vCond = sourceData.conditions[vcndIdx];
                        if (!vCond || typeof vCond !== 'object' || Array.isArray(vCond)) {
                            validationErrors.push("Condition[" + vcndIdx + "]: must be an object");
                            continue;
                        }
                        var vCode = (vCond.code !== undefined && vCond.code !== null) ? String(vCond.code).trim().toUpperCase() : "";
                        if (!vCode) {
                            validationErrors.push("Condition[" + vcndIdx + "]: missing required 'code'");
                            continue;
                        }
                        var vCondCat = normalizeCategoryName(vCond.category || feedCategoryName);
                        var vCondCatId = vCondCat.toLowerCase().replace(/[^a-z0-9]/g, '_');
                        var vCondKey = vCondCatId + "::" + vCode;
                        if (seenConditionKeys[vCondKey]) {
                            validationErrors.push("Condition[" + vcndIdx + "]: duplicate condition code '" + vCode + "' for category '" + vCondCat + "'");
                        }
                        seenConditionKeys[vCondKey] = true;
                    }
                } else if (typeof sourceData.conditions === 'object') {
                    for (var vCatKey in sourceData.conditions) {
                        if (sourceData.conditions.hasOwnProperty(vCatKey)) {
                            var vcList = sourceData.conditions[vCatKey];
                            if (!Array.isArray(vcList)) {
                                validationErrors.push("Condition group '" + vCatKey + "' must be an array");
                                continue;
                            }
                            var vGrpCatId = normalizeCategoryName(vCatKey).toLowerCase().replace(/[^a-z0-9]/g, '_');
                            for (var vci = 0; vci < vcList.length; vci++) {
                                var vcObj = vcList[vci];
                                if (!vcObj || typeof vcObj !== 'object' || !vcObj.code || !String(vcObj.code).trim()) {
                                    validationErrors.push("Condition[" + vCatKey + "][" + vci + "]: missing required 'code'");
                                    continue;
                                }
                                var vGrpKey = vGrpCatId + "::" + String(vcObj.code).trim().toUpperCase();
                                if (seenConditionKeys[vGrpKey]) {
                                    validationErrors.push("Condition[" + vCatKey + "][" + vci + "]: duplicate code '" + vcObj.code + "'");
                                }
                                seenConditionKeys[vGrpKey] = true;
                            }
                        }
                    }
                } else {
                    validationErrors.push("'conditions' must be an array or category-keyed object");
                }
            }

            // Validate Items and track identifiers
            var VALID_STATUSES = {
                "OWNED": true, "FOR_SALE": true, "FOR_SALE_INVALID": true,
                "FOR_SALE_VALIDATION": true, "SOLD": true, "WANTED": true,
                "IN_TRANSIT": true, "TRADED": true, "DISPOSAL": true
            };
            var seenItemRefs = {};
            var requestedItemSetNames = [];
            for (var viIdx = 0; viIdx < rawItems.length; viIdx++) {
                var vItem = rawItems[viIdx];
                if (!vItem || typeof vItem !== 'object' || Array.isArray(vItem)) {
                    validationErrors.push("Item[" + viIdx + "]: must be an object");
                    continue;
                }
                if (typeof vItem.sku === 'string' && (vItem.sku !== vItem.sku.trim() || vItem.sku.trim() === '')) {
                    validationErrors.push("Item[" + viIdx + "]: 'sku' must not be blank or contain leading/trailing whitespace");
                }
                var idCand = "";
                if (vItem.sku !== undefined && vItem.sku !== null && String(vItem.sku).trim() !== '') {
                    idCand = String(vItem.sku).trim();
                } else if (vItem.source_ref !== undefined && vItem.source_ref !== null && String(vItem.source_ref).trim() !== '') {
                    idCand = String(vItem.source_ref).trim();
                } else if (vItem.sourceRef !== undefined && vItem.sourceRef !== null && String(vItem.sourceRef).trim() !== '') {
                    idCand = String(vItem.sourceRef).trim();
                } else if (vItem.drupal_nid !== undefined && vItem.drupal_nid !== null && String(vItem.drupal_nid).trim() !== '') {
                    idCand = String(vItem.drupal_nid).trim();
                } else if (vItem.id !== undefined && vItem.id !== null && String(vItem.id).trim() !== '') {
                    idCand = String(vItem.id).trim();
                }

                var vSrcIdCheck = vItem.source_id || vItem.sourceId || sourceData.source_id || sourceData.sourceId || "";
                var isColnectCatRefOnly = (!idCand && vSrcIdCheck === "src_colnect" && vItem.catalog_codes && String(vItem.catalog_codes).trim() !== "");
                var itemLabel = "Item[" + viIdx + "]" + (idCand ? (" (" + idCand + ")") : "");

                if (!idCand && !isColnectCatRefOnly) {
                    validationErrors.push(itemLabel + ": missing required item identifier ('sku', 'source_ref', 'drupal_nid', or 'id')");
                } else if (idCand) {
                    if (seenItemRefs[idCand]) {
                        validationErrors.push(itemLabel + ": duplicate item identifier '" + idCand + "'");
                    }
                    seenItemRefs[idCand] = true;
                    if (vItem.source_ref !== undefined && vItem.source_ref !== null && String(vItem.source_ref).trim() !== '') {
                        seenItemRefs[String(vItem.source_ref).trim()] = true;
                    }
                    if (vItem.sourceRef !== undefined && vItem.sourceRef !== null && String(vItem.sourceRef).trim() !== '') {
                        seenItemRefs[String(vItem.sourceRef).trim()] = true;
                    }
                }

                var vCountryStr = null;
                if (vItem.country !== undefined && vItem.country !== null) {
                    if (typeof vItem.country !== 'string' || vItem.country.trim() === '') {
                        validationErrors.push(itemLabel + ": 'country' must be a non-empty string or null");
                    } else {
                        vCountryStr = vItem.country.trim();
                        if (isPseudoCountry(vCountryStr)) {
                            validationErrors.push(itemLabel + ": un-sanitized pseudo-country '" + vCountryStr + "' is not allowed in OCF");
                        }
                    }
                }

                var vRawYr = (vItem.issueYear !== undefined && vItem.issueYear !== null) ? vItem.issueYear : vItem.year;
                var hasValidYr = false;
                if (vRawYr !== undefined && vRawYr !== null && vRawYr !== "") {
                    var parsedYrInt = parseStrictYearInt(vRawYr);
                    if (isNaN(parsedYrInt) || parsedYrInt < 1000 || parsedYrInt > 9999) {
                        validationErrors.push(itemLabel + ": invalid year '" + vRawYr + "' (must be integer 1000..9999)");
                    } else {
                        hasValidYr = true;
                    }
                }
                if (!hasValidYr && vItem.issue_date !== undefined && vItem.issue_date !== null && String(vItem.issue_date).trim() !== "") {
                    if (parseDateToNum(vItem.issue_date) !== null) {
                        hasValidYr = true;
                    }
                }
                if (vItem.issue_date_num !== undefined && vItem.issue_date_num !== null && vItem.issue_date_num !== "") {
                    var vIdn = Number(vItem.issue_date_num);
                    if (typeof vItem.issue_date_num === 'boolean' || isNaN(vIdn) || Math.floor(vIdn) !== vIdn || vIdn < 10000101 || vIdn > 99991231) {
                        validationErrors.push(itemLabel + ": invalid issue_date_num '" + vItem.issue_date_num + "'");
                    }
                }

                var hasTitleId = Boolean(vItem.title !== undefined && vItem.title !== null && String(vItem.title).trim() !== "");
                var hasSubjectId = Boolean(vItem.subject !== undefined && vItem.subject !== null && String(vItem.subject).trim() !== "");
                var hasDenomId = Boolean((vItem.denomination && String(vItem.denomination).trim() !== "") || (vItem.denominationName && String(vItem.denominationName).trim() !== ""));
                var hasFvId = Boolean((vItem.face_value && String(vItem.face_value).trim() !== "") || (vItem.faceValue && String(vItem.faceValue).trim() !== ""));
                var hasCountryYearId = Boolean(vCountryStr && !isPseudoCountry(vCountryStr) && hasValidYr);
                if (!hasTitleId && !hasSubjectId && !hasDenomId && !hasFvId && !hasCountryYearId) {
                    validationErrors.push(itemLabel + ": unidentifiable item (requires 'title', 'subject', 'denomination', 'face_value', or 'country' with a valid year)");
                }

                if (vItem.inventory !== undefined && vItem.inventory !== null && (typeof vItem.inventory !== 'object' || Array.isArray(vItem.inventory))) {
                    validationErrors.push(itemLabel + ": 'inventory' must be an object");
                }
                var vInvObj = (vItem.inventory && typeof vItem.inventory === 'object' && !Array.isArray(vItem.inventory)) ? vItem.inventory : {};
                if (vItem.status !== undefined && vItem.status !== null && String(vItem.status).trim() !== "") {
                    var vStTop = String(vItem.status).trim().toUpperCase();
                    if (!VALID_STATUSES[vStTop]) {
                        validationErrors.push(itemLabel + ": invalid status '" + vItem.status + "'");
                    }
                }
                if (vInvObj.status !== undefined && vInvObj.status !== null && String(vInvObj.status).trim() !== "") {
                    var vStInv = String(vInvObj.status).trim().toUpperCase();
                    if (!VALID_STATUSES[vStInv]) {
                        validationErrors.push(itemLabel + ": invalid inventory.status '" + vInvObj.status + "'");
                    }
                }
                if (vInvObj.quantity !== undefined && vInvObj.quantity !== null) {
                    var vQty = Number(vInvObj.quantity);
                    if (typeof vInvObj.quantity === 'boolean' || isNaN(vQty) || !isFinite(vQty) || Math.floor(vQty) !== vQty || vQty < 1) {
                        validationErrors.push(itemLabel + ": invalid inventory.quantity '" + vInvObj.quantity + "' (must be integer >= 1)");
                    }
                }

                var numericChecks = [
                    ['sell_price', vItem.sell_price],
                    ['asking_price', vItem.asking_price],
                    ['price', vItem.price],
                    ['purchase_price', vItem.purchase_price],
                    ['sold_price', vItem.sold_price],
                    ['face_value_num', vItem.face_value_num !== undefined ? vItem.face_value_num : vItem.faceValueNum],
                    ['inventory.sell_price', vInvObj.sell_price],
                    ['inventory.asking_price', vInvObj.asking_price],
                    ['inventory.purchase_price', vInvObj.purchase_price],
                    ['inventory.sold_price', vInvObj.sold_price]
                ];
                for (var ncIdx = 0; ncIdx < numericChecks.length; ncIdx++) {
                    var ncName = numericChecks[ncIdx][0];
                    var ncVal = numericChecks[ncIdx][1];
                    if (ncVal !== undefined && ncVal !== null && ncVal !== "") {
                        var ncNum = Number(ncVal);
                        if (typeof ncVal === 'boolean' || isNaN(ncNum) || !isFinite(ncNum) || ncNum < 0) {
                            validationErrors.push(itemLabel + ": invalid non-negative number for '" + ncName + "' ('" + ncVal + "')");
                        }
                    }
                }

                var vSoldDate = firstNonBlank(vInvObj.sold_date, vItem.sold_date);
                if (vSoldDate !== null && parseIsoDateToNum(vSoldDate) === null) {
                    validationErrors.push(itemLabel + ": invalid sold_date '" + vSoldDate + "' (expected YYYY-MM-DD)");
                }
                var vAcqDate = firstNonBlank(vInvObj.acquisition_date, vItem.acquisition_date);
                if (vAcqDate !== null && parseIsoDateToNum(vAcqDate) === null) {
                    validationErrors.push(itemLabel + ": invalid acquisition_date '" + vAcqDate + "' (expected YYYY-MM-DD)");
                }

                var vItemCatName = normalizeCategoryName(vItem.category || feedCategoryName);
                var vItemCatId = vItemCatName.toLowerCase().replace(/[^a-z0-9]/g, '_');
                var vIsRef = Boolean(sourceData.preserve_titles || vItem.preserve_title || vSrcIdCheck === "src_colnect");
                var vCountryMeta = vCountryStr ? peekCountryMeta(vCountryStr, vIsRef) : null;
                var vCountryId = vCountryMeta ? vCountryMeta.id : null;

                var vSecIdRef = (vItem.section_id !== undefined && vItem.section_id !== null && String(vItem.section_id).trim() !== "")
                    ? String(vItem.section_id).trim()
                    : ((vItem.sectionId !== undefined && vItem.sectionId !== null && String(vItem.sectionId).trim() !== "") ? String(vItem.sectionId).trim() : null);
                var vSecNameRef = (vItem.section_name !== undefined && vItem.section_name !== null && String(vItem.section_name).trim() !== "")
                    ? String(vItem.section_name).trim()
                    : ((vItem.sectionName !== undefined && vItem.sectionName !== null && String(vItem.sectionName).trim() !== "") ? String(vItem.sectionName).trim() : null);

                if (vSecIdRef && !declaredSectionIds[vSecIdRef]) {
                    validationErrors.push(itemLabel + ": section_id '" + vSecIdRef + "' not declared in sections[]");
                }
                if (vSecNameRef) {
                    var lkCountry = vCountryId ? (vSecNameRef + "_" + vCountryId + "_" + vItemCatId).toLowerCase() : null;
                    var lkGlobal = (vSecNameRef + "_global_" + vItemCatId).toLowerCase();
                    if (!(lkCountry && declaredSectionsByLookup[lkCountry]) && !declaredSectionsByLookup[lkGlobal]) {
                        validationErrors.push(itemLabel + ": section_name '" + vSecNameRef + "' is not declared in sections[] for category '" + vItemCatName + "'" + (vCountryMeta ? (" / country '" + vCountryMeta.name + "'") : ""));
                    }
                }

                if (Array.isArray(vItem.set_names)) {
                    for (var snIdx = 0; snIdx < vItem.set_names.length; snIdx++) {
                        if (vItem.set_names[snIdx] && String(vItem.set_names[snIdx]).trim()) {
                            requestedItemSetNames.push({ label: itemLabel, name: String(vItem.set_names[snIdx]).trim() });
                        }
                    }
                } else if (vItem.set_name && String(vItem.set_name).trim()) {
                    requestedItemSetNames.push({ label: itemLabel, name: String(vItem.set_name).trim() });
                }
            }

            // Validate Sets if provided
            var VALID_SET_TYPES = { "SERIES": true, "TYPE": true, "COMMEMORATIVE": true, "YEAR": true, "LOT": true, "CUSTOM": true };
            var declaredSetNames = {};
            var seenSetIdsValidation = {};
            if (sourceData.sets !== undefined && sourceData.sets !== null) {
                if (!Array.isArray(sourceData.sets)) {
                    validationErrors.push("'sets' must be an array");
                } else {
                    for (var vsSetIdx = 0; vsSetIdx < sourceData.sets.length; vsSetIdx++) {
                        var vSet = sourceData.sets[vsSetIdx];
                        if (!vSet || typeof vSet !== 'object' || Array.isArray(vSet)) {
                            validationErrors.push("Set[" + vsSetIdx + "]: must be an object");
                            continue;
                        }
                        var vSetName = (vSet.name !== undefined && vSet.name !== null) ? String(vSet.name).trim() : "";
                        if (!vSetName) {
                            validationErrors.push("Set[" + vsSetIdx + "]: missing required 'name'");
                            continue;
                        }
                        declaredSetNames[vSetName.toLowerCase()] = true;

                        if (vSet.category && !isCategoryAllowedInFeed(vSet.category)) {
                            validationErrors.push("Set '" + vSetName + "' has foreign category '" + vSet.category + "'");
                        }
                        var vSetCatId = normalizeCategoryName(vSet.category || feedCategoryName).toLowerCase().replace(/[^a-z0-9]/g, '_');
                        var vSetRawCountry = (vSet.country !== undefined && vSet.country !== null) ? String(vSet.country).trim() : "";
                        if (vSetRawCountry && isPseudoCountry(vSetRawCountry)) {
                            validationErrors.push("Set '" + vSetName + "' has pseudo-country '" + vSetRawCountry + "'");
                        }
                        var vSetCountryMeta = vSetRawCountry ? peekCountryMeta(vSetRawCountry, false) : null;
                        var vSetCountryId = vSet.countryId || vSet.country_id || (vSetCountryMeta ? vSetCountryMeta.id : null);
                        var vSetId = (vSet.id !== undefined && vSet.id !== null && String(vSet.id).trim() !== "")
                            ? String(vSet.id).trim()
                            : ("set_" + md5(vSetName + "_" + (vSetCountryId || "global") + "_" + vSetCatId).substring(0, 8));
                        if (seenSetIdsValidation[vSetId]) {
                            validationErrors.push("Set '" + vSetName + "': duplicate set id '" + vSetId + "'");
                        }
                        seenSetIdsValidation[vSetId] = true;

                        var vSetType = vSet.set_type || vSet.setType || null;
                        if (vSetType && !VALID_SET_TYPES[String(vSetType).trim()]) {
                            validationErrors.push("Set '" + vSetName + "': invalid set_type '" + vSetType + "'");
                        }
                        var vSetSecId = vSet.section_id || vSet.sectionId || null;
                        if (vSetSecId && !declaredSectionIds[String(vSetSecId).trim()]) {
                            validationErrors.push("Set '" + vSetName + "': section_id '" + vSetSecId + "' not declared in sections[]");
                        }

                        var vSetSY = (vSet.start_year !== undefined && vSet.start_year !== null && vSet.start_year !== "") ? vSet.start_year : vSet.startYear;
                        var vSetEY = (vSet.end_year !== undefined && vSet.end_year !== null && vSet.end_year !== "") ? vSet.end_year : vSet.endYear;
                        var pSetSY = parseStrictYearInt(vSetSY);
                        var pSetEY = parseStrictYearInt(vSetEY);
                        if (vSetSY !== undefined && vSetSY !== null && vSetSY !== "" && (isNaN(pSetSY) || pSetSY < 1000 || pSetSY > 9999)) {
                            validationErrors.push("Set '" + vSetName + "': invalid start_year '" + vSetSY + "'");
                        }
                        if (vSetEY !== undefined && vSetEY !== null && vSetEY !== "" && (isNaN(pSetEY) || pSetEY < 1000 || pSetEY > 9999)) {
                            validationErrors.push("Set '" + vSetName + "': invalid end_year '" + vSetEY + "'");
                        }
                        if (pSetSY !== null && pSetEY !== null && !isNaN(pSetSY) && !isNaN(pSetEY) && pSetSY > pSetEY) {
                            validationErrors.push("Set '" + vSetName + "': start_year (" + pSetSY + ") exceeds end_year (" + pSetEY + ")");
                        }

                        var rawMembers = vSet.member_skus !== undefined ? vSet.member_skus : vSet.items;
                        if (rawMembers !== undefined && rawMembers !== null) {
                            if (!Array.isArray(rawMembers)) {
                                validationErrors.push("Set '" + vSetName + "': member_skus/items must be an array");
                            } else {
                                for (var vmIdx = 0; vmIdx < rawMembers.length; vmIdx++) {
                                    var mSkuStr = String(rawMembers[vmIdx] || "").trim();
                                    if (!mSkuStr || !seenItemRefs[mSkuStr]) {
                                        validationErrors.push("Set '" + vSetName + "': member_skus references unknown item SKU '" + mSkuStr + "'");
                                    }
                                }
                            }
                        }
                    }
                }
            }

            for (var reqSetIdx = 0; reqSetIdx < requestedItemSetNames.length; reqSetIdx++) {
                var reqSetEntry = requestedItemSetNames[reqSetIdx];
                if (!declaredSetNames[reqSetEntry.name.toLowerCase()]) {
                    validationErrors.push(reqSetEntry.label + ": set_name '" + reqSetEntry.name + "' not declared in sets[]");
                }
            }

            if (validationErrors.length > 0) {
                return failValidation(validationErrors);
            }

            // --- Validation passed: perform faithful 1:1 transformation ---
            var globalCategoryName = feedCategoryName;
            var items = [];
            var sourceName = sourceData.source || "Omnix Catalog Feed";
            var sourceId = sourceData.source_id || sourceData.sourceId || "src_ocf";
            if (!sourceData.source_id && !sourceData.sourceId) {
                if (/drupal/i.test(sourceName)) {
                    sourceId = "src_drupal";
                } else if (/colnect/i.test(sourceName)) {
                    sourceId = "src_colnect";
                }
            }

            function ensureCountryRegistered(rawCountryName, explicitCode, isRef) {
                if (!rawCountryName) return null;
                var cleanCountry = sanitizeValue(String(rawCountryName));
                if (!cleanCountry || isPseudoCountry(cleanCountry)) return null;
                var cName = isRef ? cleanCountry : normalizeTitleCase(cleanCountry);
                var cKey = cName.toLowerCase();
                if (!countriesMap[cKey]) {
                    var cId = "co_" + md5(cName).substring(0, 8);
                    var cCode = explicitCode ? String(explicitCode).trim().toUpperCase() : (isRef ? null : (resolveCountryCode(cName) || null));
                    countriesMap[cKey] = {
                        "id": cId,
                        "name": cName,
                        "code": cCode,
                        "displayName": cName,
                        "shortName": cCode
                    };
                }
                return {
                    "id": countriesMap[cKey].id,
                    "name": countriesMap[cKey].name,
                    "code": countriesMap[cKey].code,
                    "displayName": countriesMap[cKey].displayName,
                    "shortName": countriesMap[cKey].shortName
                };
            }

            // Map declared Sections faithfully
            var sections = [];
            var sectionMap = {};
            if (Array.isArray(sourceData.sections)) {
                for (var sIdx = 0; sIdx < sourceData.sections.length; sIdx++) {
                    var s = sourceData.sections[sIdx];
                    var sCat = normalizeCategoryName(s.category || globalCategoryName);
                    var sCatId = sCat.toLowerCase().replace(/[^a-z0-9]/g, '_');
                    var regSectionCountry = s.country ? ensureCountryRegistered(s.country, s.country_code || s.countryCode, false) : null;
                    var sCountryId = s.country_id || s.countryId || (regSectionCountry ? regSectionCountry.id : null);
                    var sCountryGroupId = s.country_group_id || s.countryGroupId || null;
                    var sAppliesToAll = (s.appliesToAllCountries !== undefined) ? Boolean(s.appliesToAllCountries) :
                        ((s.applies_to_all_countries !== undefined) ? Boolean(s.applies_to_all_countries) : (!sCountryId && !sCountryGroupId));
                    if (sAppliesToAll) {
                        sCountryId = null;
                        sCountryGroupId = null;
                    } else if (sCountryId) {
                        sCountryGroupId = null;
                    }
                    var sScopeTag = sCountryId || sCountryGroupId || (sAppliesToAll ? "global" : "unassigned");
                    var secId = s.id ? String(s.id).trim() : ("sec_" + md5(s.name + "_" + sScopeTag + "_" + sCatId).substring(0, 8));
                    var sLookupKey = (String(s.name).trim() + "_" + sScopeTag + "_" + sCatId).toLowerCase();
                    sectionMap[sLookupKey] = secId;

                    var sStartDateStr = s.start_date || s.startDate || null;
                    var sEndDateStr = s.end_date || s.endDate || null;
                    var sEffStartDateStr = s.effective_start_date || s.effectiveStartDate || null;
                    var sEffEndDateStr = s.effective_end_date || s.effectiveEndDate || null;
                    var sStartDateNum = sStartDateStr ? parseIsoDateToNum(sStartDateStr) :
                        ((s.startDateNum !== undefined && s.startDateNum !== null) ? s.startDateNum : ((s.start_date_num !== undefined && s.start_date_num !== null) ? s.start_date_num : null));
                    var sEndDateNum = sEndDateStr ? parseIsoDateToNum(sEndDateStr) :
                        ((s.endDateNum !== undefined && s.endDateNum !== null) ? s.endDateNum : ((s.end_date_num !== undefined && s.end_date_num !== null) ? s.end_date_num : null));
                    var sEffStartDateNum = sEffStartDateStr ? parseIsoDateToNum(sEffStartDateStr) :
                        ((s.effectiveStartDateNum !== undefined && s.effectiveStartDateNum !== null) ? s.effectiveStartDateNum : ((s.effective_start_date_num !== undefined && s.effective_start_date_num !== null) ? s.effective_start_date_num : null));
                    var sEffEndDateNum = sEffEndDateStr ? parseIsoDateToNum(sEffEndDateStr) :
                        ((s.effectiveEndDateNum !== undefined && s.effectiveEndDateNum !== null) ? s.effectiveEndDateNum : ((s.effective_end_date_num !== undefined && s.effective_end_date_num !== null) ? s.effective_end_date_num : null));
                    var sStartYear = (s.start_year !== undefined && s.start_year !== null) ? s.start_year :
                        ((s.startYear !== undefined && s.startYear !== null) ? s.startYear : null);
                    var sEndYear = (s.end_year !== undefined && s.end_year !== null) ? s.end_year :
                        ((s.endYear !== undefined && s.endYear !== null) ? s.endYear : null);
                    var sSortOrder = (s.sort_order !== undefined && s.sort_order !== null) ? s.sort_order :
                        ((s.sortOrder !== undefined && s.sortOrder !== null) ? s.sortOrder : sIdx);

                    sections.push({
                        "id": secId,
                        "categoryId": sCatId,
                        "countryId": sCountryId,
                        "countryGroupId": sCountryGroupId,
                        "appliesToAllCountries": sAppliesToAll,
                        "parentSectionId": s.parent_section_id || s.parentSectionId || null,
                        "name": String(s.name).trim(),
                        "displayName": s.display_name || s.displayName || String(s.name).trim(),
                        "code": s.code || null,
                        "startYear": sStartYear,
                        "endYear": sEndYear,
                        "startDate": sStartDateStr,
                        "endDate": sEndDateStr,
                        "startDateNum": sStartDateNum,
                        "endDateNum": sEndDateNum,
                        "effectiveStartDate": sEffStartDateStr,
                        "effectiveEndDate": sEffEndDateStr,
                        "effectiveStartDateNum": sEffStartDateNum,
                        "effectiveEndDateNum": sEffEndDateNum,
                        "sortOrder": sSortOrder,
                        "sectionType": s.section_type || s.sectionType || "TEMPORAL",
                        "description": s.description || null
                    });
                }
            }

            // Parse Conditions faithfully without injecting undeclared grades
            var conditions = [];
            if (Array.isArray(sourceData.conditions)) {
                for (var cIdx = 0; cIdx < sourceData.conditions.length; cIdx++) {
                    var cond = sourceData.conditions[cIdx];
                    var condCat = normalizeCategoryName(cond.category || globalCategoryName);
                    var condCatId = condCat.toLowerCase().replace(/[^a-z0-9]/g, '_');
                    var condName = cond.name ? String(cond.name).trim() : null;
                    var condDesc = condName || (cond.description ? String(cond.description).trim() : null);
                    conditions.push({
                        "code": String(cond.code).trim().toUpperCase(),
                        "name": condName,
                        "description": condDesc,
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
                            var cObjName = cObj.name ? String(cObj.name).trim() : null;
                            var cObjDesc = cObjName || (cObj.description ? String(cObj.description).trim() : null);
                            conditions.push({
                                "code": String(cObj.code).trim().toUpperCase(),
                                "name": cObjName,
                                "description": cObjDesc,
                                "categoryId": cCatId
                            });
                        }
                    }
                }
            }

            var rawSets = Array.isArray(sourceData.sets) ? sourceData.sets : [];
            var skuToItemId = {};
            var itemSetsMap = {};
            var soldItemsCollector = [];

            var includeVariants = !(options && options.includeVariants === false);
            var effectiveItems = rawItems;
            if (!includeVariants) {
                effectiveItems = [];
                var seenByGroupId = {};
                for (var vfIdx = 0; vfIdx < rawItems.length; vfIdx++) {
                    var vfItem = rawItems[vfIdx];
                    if (!vfItem || typeof vfItem !== 'object') continue;
                    var vfMinorRaw = vfItem.minor_variant_ref || vfItem.minorVariantRef || vfItem.minor_variant_root_source_ref || vfItem.minorVariantRootSourceRef || "";
                    var vfMinor = String(vfMinorRaw).trim();
                    var vfSourceRaw = vfItem.source_ref || vfItem.sourceRef || vfItem.sku || vfItem.id || "";
                    var vfSource = String(vfSourceRaw).trim();
                    var vfGroupRaw = (vfItem.details && typeof vfItem.details === 'object')
                        ? (vfItem.details.ColnectGroupId || vfItem.details.colnectGroupId || "")
                        : "";
                    var vfGroup = String(vfGroupRaw).trim();
                    var vfSelfId = vfGroup || vfSource;
                    if (vfMinor && (!vfSelfId || vfMinor !== vfSelfId)) {
                        continue;
                    }
                    if (vfGroup) {
                        var vfNoteRaw = (vfItem.details && typeof vfItem.details === 'object')
                            ? (vfItem.details["Variant Note"] || vfItem.details.variantNote || "")
                            : "";
                        var vfIsProof = /\bproof\b/i.test(String(vfNoteRaw));
                        if (seenByGroupId[vfGroup]) {
                            var vfPrev = seenByGroupId[vfGroup];
                            if (vfPrev.isProof && !vfIsProof) {
                                effectiveItems[vfPrev.index] = vfItem;
                                vfPrev.isProof = false;
                            }
                            continue;
                        }
                        seenByGroupId[vfGroup] = { index: effectiveItems.length, isProof: vfIsProof };
                    }
                    effectiveItems.push(vfItem);
                }
            }

            for (var i = 0; i < effectiveItems.length; i++) {
                var raw = effectiveItems[i];
                var catName = normalizeCategoryName(raw.category || globalCategoryName);
                var catId = catName.toLowerCase().replace(/[^a-z0-9]/g, '_');

                var itemSourceId = raw.source_id || raw.sourceId || sourceId;
                var itemSourceName = raw.source_name || raw.source || sourceName;
                var isReferenceCatalog = Boolean(
                    sourceData.preserve_titles ||
                    raw.preserve_title ||
                    itemSourceId === "src_colnect"
                );

                var rawTitle = (raw.title !== undefined && raw.title !== null) ? String(raw.title).trim() : "";
                var title = rawTitle.length > 0 ? sanitizeValue(rawTitle) : null;
                var rawSubjectVal = (raw.subject !== undefined && raw.subject !== null) ? raw.subject :
                                    ((raw.Subject !== undefined && raw.Subject !== null) ? raw.Subject :
                                    (raw.details && typeof raw.details === "object" ? (raw.details.Subject || raw.details.subject || "") : ""));
                var rawSubject = sanitizeValue(rawSubjectVal);
                var itemSubject = rawSubject.length > 0 ? rawSubject : null;

                var rawAdditionalText = sanitizeValue(raw.additional_text || raw.additionalText || "");
                var notes = sanitizeValue(raw.description_clean || raw.description || "");
                var itemAdditionalText = rawAdditionalText ? rawAdditionalText : (notes ? notes : null);

                var countryName = null;
                var countryId = null;
                var countryCode = null;
                var countryDisplayName = null;
                var countryShortName = null;

                if (raw.country !== undefined && raw.country !== null && String(raw.country).trim() !== "") {
                    var regCountry = ensureCountryRegistered(raw.country, raw.country_code || raw.countryCode, isReferenceCatalog);
                    if (regCountry) {
                        countryName = regCountry.name;
                        countryId = regCountry.id;
                        countryCode = raw.country_code ? String(raw.country_code).trim().toUpperCase() : regCountry.code;
                        countryDisplayName = isReferenceCatalog ? (raw.country_display_name || null) : countryName;
                        countryShortName = isReferenceCatalog ? (raw.country_short_name || null) : countryCode;
                        if (countryCode && !countriesMap[countryName.toLowerCase()].code) {
                            countriesMap[countryName.toLowerCase()].code = countryCode;
                            countriesMap[countryName.toLowerCase()].shortName = countryCode;
                        }
                    }
                }

                var year = null;
                var rawYearVal = (raw.issueYear !== undefined && raw.issueYear !== null && raw.issueYear !== '') ? raw.issueYear : raw.year;
                if (rawYearVal !== null && rawYearVal !== undefined && rawYearVal !== '') {
                    var yNum = parseStrictYearInt(rawYearVal);
                    if (!isNaN(yNum) && yNum >= 1000 && yNum <= 9999) year = yNum;
                }
                if (year === null && raw.issue_date) {
                    var idYearMatch = String(raw.issue_date).match(/\b(\d{4})\b/);
                    if (idYearMatch) {
                        var idY = parseInt(idYearMatch[1], 10);
                        if (!isNaN(idY) && idY >= 1000 && idY <= 9999) year = idY;
                    }
                }

                var denomName = null;
                var itemFaceValue = null;
                var rawDenomVal = (raw.denomination !== undefined && raw.denomination !== null) ? raw.denomination :
                                  ((raw.denominationName !== undefined && raw.denominationName !== null) ? raw.denominationName : null);
                var rawFvVal = (raw.faceValue !== undefined && raw.faceValue !== null) ? raw.faceValue :
                               ((raw.face_value !== undefined && raw.face_value !== null) ? raw.face_value : null);

                if (isReferenceCatalog) {
                    denomName = rawDenomVal ? sanitizeValue(rawDenomVal) : null;
                    var cleanFvRef = normalizePreDecimalFaceValue(sanitizeValue(rawFvVal || ""));
                    itemFaceValue = cleanFvRef ? formatFaceValueUnicode(cleanFvRef, denomName) : null;
                } else {
                    denomName = rawDenomVal ? normalizeTitleCase(sanitizeValue(rawDenomVal)) : null;
                    var cleanFv = normalizePreDecimalFaceValue(sanitizeValue(rawFvVal || ""));
                    itemFaceValue = cleanFv ? normalizeFaceValueString(cleanFv, countryName, denomName) : null;
                    if (!itemFaceValue && denomName) {
                        itemFaceValue = normalizeFaceValueString(normalizePreDecimalFaceValue(denomName), countryName, denomName);
                    }
                }

                var rawInscription = sanitizeValue(raw.faceValueInscription || raw.face_value_inscription || "");
                var itemFaceValueInscription = rawInscription ? rawInscription : formatFaceValueInscription(itemFaceValue, denomName, catId);

                var itemFaceValueNum = null;
                if (raw.faceValueNum !== undefined && raw.faceValueNum !== null && raw.faceValueNum !== "") {
                    var parsedFvNum = parseFloat(raw.faceValueNum);
                    if (!isNaN(parsedFvNum)) {
                        itemFaceValueNum = parsedFvNum;
                    }
                } else if (raw.face_value_num !== undefined && raw.face_value_num !== null && raw.face_value_num !== "") {
                    var parsedFvNum2 = parseFloat(raw.face_value_num);
                    if (!isNaN(parsedFvNum2)) {
                        itemFaceValueNum = parsedFvNum2;
                    }
                }

                var denomId = (denomName && countryName) ? ("den_" + md5(countryName + "_" + denomName).substring(0, 8)) : null;

                var rawSku = raw.sku !== undefined && raw.sku !== null ? String(raw.sku) :
                             (raw.drupal_nid !== undefined && raw.drupal_nid !== null ? String(raw.drupal_nid) :
                             (raw.id !== undefined && raw.id !== null ? String(raw.id) : null));
                var sku = rawSku ? rawSku.trim() : null;
                var itemSourceRef = (raw.source_ref !== undefined && raw.source_ref !== null) ? String(raw.source_ref).trim() :
                                    ((raw.sourceRef !== undefined && raw.sourceRef !== null) ? String(raw.sourceRef).trim() : sku);
                var itemId = uuidv4();
                if (sku) {
                    skuToItemId[sku] = itemId;
                }
                if (itemSourceRef) {
                    skuToItemId[itemSourceRef] = itemId;
                }

                // Resolve Section strictly from declared sections[]
                var resolvedSectionId = null;
                var resolvedSectionName = null;
                var explicitSecId = (raw.section_id !== undefined && raw.section_id !== null && String(raw.section_id).trim() !== "")
                    ? String(raw.section_id).trim()
                    : ((raw.sectionId !== undefined && raw.sectionId !== null && String(raw.sectionId).trim() !== "") ? String(raw.sectionId).trim() : null);
                var rawSecName = sanitizeValue(raw.section_name || raw.sectionName || "");

                if (explicitSecId && declaredSectionMetaById[explicitSecId]) {
                    resolvedSectionId = explicitSecId;
                    resolvedSectionName = declaredSectionMetaById[explicitSecId].name;
                } else if (rawSecName) {
                    var sKeyCountry = countryId ? (rawSecName + "_" + countryId + "_" + catId).toLowerCase() : null;
                    var sKeyGlobal = (rawSecName + "_global_" + catId).toLowerCase();
                    resolvedSectionId = (sKeyCountry && sectionMap[sKeyCountry]) || sectionMap[sKeyGlobal] || null;
                    if (resolvedSectionId && declaredSectionMetaById[resolvedSectionId]) {
                        resolvedSectionName = declaredSectionMetaById[resolvedSectionId].name;
                    } else {
                        resolvedSectionName = rawSecName;
                    }
                }

                var isSpecialtyOrLot = Boolean(
                    raw.is_lot ||
                    resolvedSectionName === "Proof & Mint Sets" ||
                    resolvedSectionName === "Bulk Lots & Accumulations"
                );

                // Build Details map (key-value strings) — buyer PII keys are stripped
                var details = {};
                details["Source"] = itemSourceName;
                if (sku) details["SKU"] = sku;
                if (raw.drupal_nid) details["Drupal NID"] = String(raw.drupal_nid);
                if (resolvedSectionName) details["Section"] = resolvedSectionName;
                if (raw.details && typeof raw.details === 'object') {
                    for (var detKey in raw.details) {
                        if (raw.details.hasOwnProperty(detKey) && raw.details[detKey] !== null && raw.details[detKey] !== undefined) {
                            if (isPiiKey(detKey)) continue;
                            var cleanDetVal = sanitizeValue(raw.details[detKey]);
                            if (cleanDetVal) {
                                details[detKey] = cleanDetVal;
                            }
                        }
                    }
                }
                delete details["Notes"];
                delete details["Subject"];
                delete details["subject"];

                if (raw.condition_grade) details["Grade"] = sanitizeValue(raw.condition_grade);
                if (raw.status) details["Status"] = String(raw.status).trim();

                var currency = raw.currency ? String(raw.currency).trim().toUpperCase() : "GBP";
                if (raw.sell_price !== null && raw.sell_price !== undefined) {
                    var priceNum = parseFloat(raw.sell_price);
                    if (!isNaN(priceNum)) {
                        details["Price"] = priceNum.toFixed(2) + " " + currency;
                    }
                }

                if (raw.sold_date) details["Sold Date"] = String(raw.sold_date).trim();
                if (raw.sold_price !== null && raw.sold_price !== undefined) {
                    var soldPriceNum = parseFloat(raw.sold_price);
                    if (!isNaN(soldPriceNum)) {
                        details["Sold Price"] = soldPriceNum.toFixed(2) + " " + currency;
                    }
                }

                if (raw.custom_attributes && typeof raw.custom_attributes === 'object') {
                    for (var attrKey in raw.custom_attributes) {
                        if (raw.custom_attributes.hasOwnProperty(attrKey) && raw.custom_attributes[attrKey] !== null) {
                            if (isPiiKey(attrKey)) continue;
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

                var invSoldDate = firstNonBlank(invRaw.sold_date, raw.sold_date);

                var invSoldTo = invRaw.sold_to || raw.sold_to || null;
                if (invSoldTo) invSoldTo = sanitizeValue(invSoldTo);

                var invCustomAttrs = {};
                var srcAttrs = invRaw.custom_attributes || raw.custom_attributes;
                if (srcAttrs && typeof srcAttrs === 'object') {
                    for (var caKey in srcAttrs) {
                        if (srcAttrs.hasOwnProperty(caKey) && srcAttrs[caKey] !== null) {
                            if (isPiiKey(caKey)) continue;
                            invCustomAttrs[caKey] = String(srcAttrs[caKey]);
                        }
                    }
                }

                if (raw.is_lot === true) {
                    invCustomAttrs["lot_type"] = "LOT";
                    invCustomAttrs["is_lot"] = "true";
                    if (raw.lot_count && Number(raw.lot_count) > 1) {
                        invCustomAttrs["lot_item_count"] = String(raw.lot_count);
                    }
                }

                var invNotes = invRaw.disposition_notes || null;
                var rawOrderRef = invCustomAttrs.order_id || invRaw.order_id || raw.order_id || raw.order_number || null;
                if (!invNotes && rawOrderRef) {
                    invNotes = "Order #" + rawOrderRef;
                }
                if (invNotes) invNotes = sanitizeValue(invNotes);

                var inventoryItemPayload = null;
                var financialPayload = null;
                var storefrontPayload = null;

                if (invStatus || invGrade || invAskingPrice !== null || invSoldPrice !== null) {
                    var normalizedStatus = invStatus || "OWNED";
                    if (invStatus === "FOR_SALE" || invStatus === "FOR_SALE_INVALID" || invStatus === "FOR_SALE_VALIDATION") {
                        if (isReferenceCatalog && invStatus === "FOR_SALE" && (invAskingPrice === null || invAskingPrice > 0)) {
                            normalizedStatus = "FOR_SALE";
                        } else if (invAskingPrice !== null && invAskingPrice > 0) {
                            var hasImage = !Array.isArray(raw.images) || imageFilenames.length > 0;
                            var hasCountry = Boolean(countryName || isSpecialtyOrLot);
                            var hasDenomOrTitle = Boolean(itemFaceValue || denomName || title);
                            var hasYearOrSet = Boolean(year !== null || isSpecialtyOrLot);
                            if (invStatus === "FOR_SALE_INVALID" || invStatus === "FOR_SALE_VALIDATION" || !hasImage || !hasCountry || !hasDenomOrTitle || !hasYearOrSet) {
                                normalizedStatus = "FOR_SALE_INVALID";
                            } else {
                                normalizedStatus = "FOR_SALE";
                            }
                        } else {
                            normalizedStatus = "OWNED";
                        }
                    }

                    var invLocation = invRaw.location || raw.location || null;
                    if (invLocation) {
                        invLocation = String(invLocation).trim();
                    }
                    if (normalizedStatus === "SOLD") {
                        invLocation = null;
                    }

                    var invQty = (invRaw.quantity !== undefined && invRaw.quantity !== null) ? parseInt(invRaw.quantity, 10) : 1;
                    if (invQty > 1 && !invCustomAttrs["quantity"]) {
                        invCustomAttrs["quantity"] = String(invQty);
                    }

                    inventoryItemPayload = {
                        "status": normalizedStatus,
                        "conditionGrade": invGrade,
                        "location": invLocation,
                        "quantity": invQty,
                        "acquisitionDate": firstNonBlank(invRaw.acquisition_date, raw.acquisition_date),
                        "acquiredFrom": firstNonBlank(invRaw.acquired_from, raw.acquired_from),
                        "soldDate": invSoldDate,
                        "soldTo": null,
                        "dispositionNotes": invNotes,
                        "customAttributes": Object.keys(invCustomAttrs).length > 0 ? invCustomAttrs : null
                    };

                    var invPurchasePrice = null;
                    var rawPurchasePriceVal = invRaw.purchase_price !== undefined ? invRaw.purchase_price : raw.purchase_price;
                    if (rawPurchasePriceVal !== null && rawPurchasePriceVal !== undefined) {
                        var pp = parseFloat(rawPurchasePriceVal);
                        if (!isNaN(pp)) invPurchasePrice = pp;
                    }

                    financialPayload = {
                        "purchasePrice": invPurchasePrice,
                        "askingPrice": invAskingPrice,
                        "soldPrice": invSoldPrice,
                        "currency": invCurrency
                    };

                    if (normalizedStatus === "SOLD") {
                        var rawSfObj = (raw.storefront && typeof raw.storefront === 'object') ? raw.storefront : {};
                        var sfSku = firstNonBlank(sku, rawSfObj.sku);
                        var sfListingId = firstNonBlank(
                            rawSfObj.storefront_listing_id,
                            rawSfObj.storefrontListingId,
                            rawSfObj.listing_id,
                            rawSfObj.listingId,
                            raw.storefront_listing_id,
                            raw.storefrontListingId,
                            raw.listing_id,
                            raw.listingId,
                            invRaw.listing_id,
                            invRaw.listingId,
                            raw.drupal_nid
                        );
                        var sfTargetChannel = firstNonBlank(
                            rawSfObj.target_channel,
                            rawSfObj.targetChannel,
                            raw.target_channel,
                            raw.targetChannel
                        );
                        var sfExternalListingId = firstNonBlank(
                            rawSfObj.external_listing_id,
                            rawSfObj.externalListingId,
                            raw.external_listing_id,
                            raw.externalListingId
                        );
                        var sfAskingPrice = (invAskingPrice !== null && invAskingPrice > 0)
                            ? invAskingPrice
                            : (invSoldPrice !== null ? invSoldPrice : invAskingPrice);
                        if (sfSku || sfListingId) {
                            storefrontPayload = {
                                "sku": sfSku,
                                "storefrontListingId": sfListingId,
                                "targetChannel": sfTargetChannel ? sfTargetChannel.toUpperCase() : "DIRECT",
                                "externalListingId": sfExternalListingId,
                                "listingStatus": "SOLD",
                                "askingPrice": sfAskingPrice,
                                "currency": invCurrency
                            };
                        }
                    }
                }

                var itemIssueDate = (raw.issue_date !== undefined && raw.issue_date !== null && String(raw.issue_date).trim() !== "")
                    ? String(raw.issue_date).trim()
                    : (year ? String(year) : null);
                var itemIssueDateNum = null;
                if (raw.issue_date_num !== null && raw.issue_date_num !== undefined && raw.issue_date_num !== "") {
                    var idn = parseInt(raw.issue_date_num, 10);
                    if (!isNaN(idn) && idn >= 10000101 && idn <= 99991231) itemIssueDateNum = idn;
                }
                if (itemIssueDateNum === null && raw.issue_date) {
                    itemIssueDateNum = parseDateToNum(raw.issue_date);
                }
                if (itemIssueDateNum === null && year !== null) {
                    itemIssueDateNum = year * 10000 + 101;
                }

                var finalTitle = title;

                if (invStatus === "SOLD") {
                    var soldItemTitle = finalTitle || ((countryName ? countryName + " " : "") + (denomName || "") + (year ? " " + year : "")).trim();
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
                        storefrontPayload = null;
                    }
                }

                var majorRef = raw.major_variant_ref || raw.majorVariantRootSourceRef || null;
                var minorRef = raw.minor_variant_ref || raw.minorVariantRootSourceRef || null;
                var overprintRef = raw.overprint_variant_ref || raw.overprintRootSourceRef || null;
                var allCatalogs = parseCatalogCodesList(raw);

                var exportItem = {
                    "item": {
                        "id": itemId,
                        "categoryId": catId,
                        "categoryCode": catId,
                        "categoryName": catName,
                        "countryId": isReferenceCatalog ? null : countryId,
                        "countryName": countryName,
                        "countryCode": countryCode,
                        "countryShortName": isReferenceCatalog ? null : countryShortName,
                        "sectionId": resolvedSectionId,
                        "sectionName": resolvedSectionName,
                        "sectionDisplayName": resolvedSectionName,
                        "title": finalTitle,
                        "subject": itemSubject,
                        "issueYear": year,
                        "issueDate": itemIssueDate,
                        "issueDateNum": itemIssueDateNum,
                        "faceValue": itemFaceValue,
                        "faceValueNum": itemFaceValueNum,
                        "faceValueInscription": itemFaceValueInscription,
                        "additionalText": itemAdditionalText,
                        "denominationId": isReferenceCatalog ? null : denomId,
                        "denominationName": isReferenceCatalog ? null : denomName,
                        "denominationSymbol": null,
                        "denominationDisplayName": isReferenceCatalog ? null : denomName,
                        "denominationIsSymbolPrefix": false,
                        "sourceId": itemSourceId,
                        "sourceRef": itemSourceRef,
                        "majorVariantRootSourceId": majorRef ? itemSourceId : null,
                        "majorVariantRootSourceRef": majorRef,
                        "minorVariantRootSourceId": minorRef ? itemSourceId : null,
                        "minorVariantRootSourceRef": minorRef,
                        "overprintRootSourceId": overprintRef ? itemSourceId : null,
                        "overprintRootSourceRef": overprintRef,
                        "catalogCode": null,
                        "defaultCatalogName": null,
                        "allCatalogs": allCatalogs,
                        "primaryImage": imageFilenames.length > 0 ? imageFilenames[0] : null,
                        "images": imageFilenames,
                        "details": details
                    },
                    "exportCategory": null,
                    "country": countryId ? {
                        "id": countryId,
                        "name": countryName,
                        "code": countryCode,
                        "displayName": countryDisplayName,
                        "shortName": countryShortName
                    } : null,
                    "denomination": (denomName && countryId) ? {
                        "id": denomId,
                        "countryId": countryId,
                        "name": denomName,
                        "symbol": null,
                        "displayName": isReferenceCatalog ? null : denomName,
                        "isSymbolPrefix": false,
                        "baseMultiplier": 1.0
                    } : null,
                    "source": {
                        "id": itemSourceId,
                        "name": itemSourceName,
                        "code": itemSourceId.replace(/^src_/, '')
                    },
                    "inventoryItem": inventoryItemPayload,
                    "financial": financialPayload,
                    "storefront": storefrontPayload
                };

                var processed = (typeof cleanItem === 'function') ? cleanItem(exportItem) : exportItem;
                if (processed) {
                    if (processed.item) {
                        var postDenom = (processed.denomination && (processed.denomination.name || processed.denomination.symbol))
                            ? (processed.denomination.name || processed.denomination.symbol)
                            : processed.item.denominationName;
                        if (processed.item.faceValue) {
                            processed.item.faceValue = formatFaceValueUnicode(processed.item.faceValue, postDenom);
                        }
                        if (!rawInscription) {
                            processed.item.faceValueInscription = formatFaceValueInscription(processed.item.faceValue, postDenom, catId);
                        }
                    }
                    items.push(processed);
                }
            }

            // Build Sets faithfully with validated member links
            var sets = [];
            var seenSetIds = {};
            for (var setIdx = 0; setIdx < rawSets.length; setIdx++) {
                var setObj = rawSets[setIdx];
                var setCat = normalizeCategoryName(setObj.category || globalCategoryName);
                var setCatId = setCat.toLowerCase().replace(/[^a-z0-9]/g, '_');
                var regSetCountry = setObj.country ? ensureCountryRegistered(setObj.country, setObj.country_code || setObj.countryCode, false) : null;
                var setCountryId = setObj.countryId || setObj.country_id || (regSetCountry ? regSetCountry.id : null);
                var setId = setObj.id ? String(setObj.id).trim() : ("set_" + md5(setObj.name + "_" + (setCountryId || "global") + "_" + setCatId).substring(0, 8));
                if (seenSetIds[setId]) continue;
                seenSetIds[setId] = true;

                var memberItemIds = [];
                var memberSkus = setObj.member_skus || setObj.items || [];
                for (var mIdx = 0; mIdx < memberSkus.length; mIdx++) {
                    var mSku = String(memberSkus[mIdx]).trim();
                    var targetId = skuToItemId[mSku] || (mSku.length === 36 ? mSku : null);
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
                    "name": String(setObj.name).trim(),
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
                if (items[itmI].inventoryItem !== null && items[itmI].inventoryItem.status !== "SOLD") activeCount++;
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

            var declaredTotalItems = !includeVariants
                ? items.length
                : ((sourceData.header && sourceData.header.total_items !== undefined && sourceData.header.total_items !== null)
                    ? Number(sourceData.header.total_items)
                    : ((sourceData.total_items !== undefined && sourceData.total_items !== null) ? Number(sourceData.total_items) : items.length));

            var explicitDefaultCatalogs = (sourceData.default_catalogs && typeof sourceData.default_catalogs === 'object' && !Array.isArray(sourceData.default_catalogs))
                ? sourceData.default_catalogs
                : ((sourceData.defaultCatalogs && typeof sourceData.defaultCatalogs === 'object' && !Array.isArray(sourceData.defaultCatalogs)) ? sourceData.defaultCatalogs : null);

            var headerObj = {
                "source": sourceName,
                "category": globalCategoryName,
                "version": "1.0",
                "exportedAt": new Date().toISOString(),
                "totalItems": declaredTotalItems,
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
                "totalItems": declaredTotalItems,
                "countries": countriesList.length > 0 ? countriesList : null,
                "items": items,
                "sections": sections.length > 0 ? sections : null,
                "sets": sets.length > 0 ? sets : null,
                "conditions": conditions.length > 0 ? conditions : null,
                "defaultCatalogs": explicitDefaultCatalogs
            };

            var explicitCustomers = Array.isArray(sourceData.customers) ? sourceData.customers : [];
            var explicitOrders = Array.isArray(sourceData.orders) ? sourceData.orders : [];
            var hasExplicitCommerce = explicitCustomers.length > 0 || explicitOrders.length > 0;
            var backOfficeData;
            if (hasExplicitCommerce) {
                var fallbackVolume = 0.0;
                var fallbackSoldCount = 0;
                for (var eoIdx = 0; eoIdx < explicitOrders.length; eoIdx++) {
                    var eo = explicitOrders[eoIdx];
                    if (eo && typeof eo.totalAmount === "number" && !isNaN(eo.totalAmount)) {
                        var eoStatus = String(eo.status || "").toUpperCase();
                        if (!eoStatus || eoStatus === "PAID" || eoStatus === "DISPATCHED" || eoStatus === "COMPLETED" || eoStatus === "PAID_SOLD") {
                            fallbackVolume += eo.totalAmount;
                            fallbackSoldCount += Array.isArray(eo.items) ? eo.items.length : 0;
                        }
                    }
                }
                backOfficeData = {
                    "format": "omnix_common_v1",
                    "source": sourceData.source || "Omnix BackOffice Migration",
                    "version": sourceData.version || "1.0",
                    "exportedAt": sourceData.exportedAt || sourceData.exported_at || new Date().toISOString(),
                    "summary": (sourceData.summary && typeof sourceData.summary === "object") ? sourceData.summary : {
                        "totalSoldItems": fallbackSoldCount > 0 ? fallbackSoldCount : soldItemsCollector.length,
                        "totalOrders": explicitOrders.length,
                        "totalCustomers": explicitCustomers.length,
                        "totalSalesVolume": Math.round(fallbackVolume * 100) / 100,
                        "currency": "GBP"
                    },
                    "customers": explicitCustomers,
                    "orders": explicitOrders
                };
                if (sourceData.pages && typeof sourceData.pages === "object") {
                    backOfficeData.pages = sourceData.pages;
                }
            } else {
                backOfficeData = buildBackOfficeData(soldItemsCollector);
                if (sourceData.pages && typeof sourceData.pages === "object") {
                    backOfficeData.pages = sourceData.pages;
                }
            }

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
