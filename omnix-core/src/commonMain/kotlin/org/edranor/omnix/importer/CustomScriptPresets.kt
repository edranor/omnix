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
 * Built-in preset scripts for the Custom Importers settings panel and QuickJS CSV importer.
 */
object CustomScriptPresets {
    /**
     * Preset template metadata and script content.
     */
    data class Preset(
        val name: String,
        val description: String,
        val scriptContent: String,
    )

    /**
     * British Pre-Decimal Stamps (£ s. d. Normalizer) preset.
     */
    val GB_STAMPS_PRE_DECIMAL =
        Preset(
            name = "British Pre-Decimal Stamps (£ s. d. Normalizer)",
            description = "Normalizes stamp face values (2'6s -> 2/6, 10s -> 10/-, 1/2d) and computes numeric pence (faceValueNum) for accurate sorting.",
            scriptContent =
                """
                /**
                 * Omnix Importer Cleansing Hook: British Pre-Decimal Stamps (£ s. d. Normalizer)
                 *
                 * Normalizes British pre-decimal stamp face values and calculates numeric pence
                 * (faceValueNum) so stamps sort accurately by monetary value across all views.
                 *
                 * Formats handled:
                 * - Pence: 1d, 6d, 1/2d, 1 1/2d, 2 1/2d -> calculates numeric pence (e.g. 1/2d -> 0.5)
                 * - Shillings: 10s, 10/- -> formats as 10/- and calculates 120.0 pence
                 * - Shillings & Pence: 2/6, 2'6, 2'6s, 2/6d -> formats as 2/6 and calculates 30.0 pence
                 * - Pounds: £1, £5, £1/10/- -> calculates 240.0, 1200.0, 360.0 pence
                 */
                function cleanItem(entry) {
                    var it = (entry && entry.item) ? entry.item : entry;
                    if (!it || !it.faceValue) {
                        return entry;
                    }

                    var fv = String(it.faceValue).trim();
                    if (!fv) {
                        return entry;
                    }

                    // 1. Normalize typography & apostrophes (e.g. 2'6 -> 2/6)
                    var clean = fv.replace(/['’‘´]/g, '/');

                    var pence = null;
                    var canonicalFaceValue = clean;

                    // Match Pounds: £1, £5
                    var m = clean.match(/^£(\d+(?:\.\d+)?)$/);
                    if (m) {
                        pence = parseFloat(m[1]) * 240.0;
                        canonicalFaceValue = '£' + m[1];
                    }

                    // Match Pounds, Shillings & Pence: £1/10/-, £1/10/6
                    if (pence === null) {
                        m = clean.match(/^£(\d+)\/(\d+)(?:\/(\d+(?:\.\d+)?))?[sd]?$/i);
                        if (m) {
                            var pounds = parseFloat(m[1]);
                            var shillings = parseFloat(m[2]);
                            var p = m[3] ? parseFloat(m[3]) : 0.0;
                            pence = (pounds * 240.0) + (shillings * 12.0) + p;
                            canonicalFaceValue = p > 0 ? ('£' + m[1] + '/' + m[2] + '/' + m[3]) : ('£' + m[1] + '/' + m[2] + '/-');
                        }
                    }

                    // Match Fractional Pence: 1/2d, 1/4d, 3/4d, 1 1/2d, 2 1/2d, ½d, ¼d, ¾d
                    var fracMatch = clean.match(/^(\d+)\s+([13]\/[24])d?$/i);
                    if (fracMatch) {
                        var whole = parseFloat(fracMatch[1]);
                        var frac = fracMatch[2] === '1/2' ? 0.5 : (fracMatch[2] === '1/4' ? 0.25 : 0.75);
                        pence = whole + frac;
                        canonicalFaceValue = fracMatch[1] + ' ' + fracMatch[2] + 'd';
                    } else if (clean.match(/^1\/2d?$/i) || clean.match(/^½d?$/i)) {
                        pence = 0.5;
                        canonicalFaceValue = '1/2d';
                    } else if (clean.match(/^1\/4d?$/i) || clean.match(/^¼d?$/i)) {
                        pence = 0.25;
                        canonicalFaceValue = '1/4d';
                    } else if (clean.match(/^3\/4d?$/i) || clean.match(/^¾d?$/i)) {
                        pence = 0.75;
                        canonicalFaceValue = '3/4d';
                    }

                    // Match Shillings & Pence: 2/6, 2'6s, 2/6s, 2/6d
                    if (pence === null) {
                        m = clean.match(/^(\d+)\/(\d+(?:\.\d+)?)[sd]?$/i);
                        if (m) {
                            var shillings = parseFloat(m[1]);
                            var p = parseFloat(m[2]);
                            pence = (shillings * 12.0) + p;
                            canonicalFaceValue = m[1] + '/' + m[2];
                        }
                    }

                    // Match Whole Shillings: 10/-, 10s
                    if (pence === null) {
                        m = clean.match(/^(\d+)(?:\/-|[sS])$/);
                        if (m) {
                            pence = parseFloat(m[1]) * 12.0;
                            canonicalFaceValue = m[1] + '/-';
                        }
                    }

                    // Match Pence: 1d, 6d, 5p
                    if (pence === null) {
                        var penceMatch = clean.match(/^(\d+(?:\.\d+)?)[dp]?$/i);
                        if (penceMatch) {
                            var isDecimalYear = it.issueYear && it.issueYear >= 1971;
                            pence = parseFloat(penceMatch[1]);
                            canonicalFaceValue = penceMatch[1] + (isDecimalYear ? 'p' : 'd');
                        }
                    }

                    it.faceValue = canonicalFaceValue;
                    if (pence !== null) {
                        it.faceValueNum = pence;
                    }

                    // Disambiguate pre-decimal (d) vs decimal (p) British pennies based on year
                    if (entry && entry.denomination) {
                        var denomName = (entry.denomination.name || '').toLowerCase();
                        var title = (it.title || '').toLowerCase();
                        var isPenny = denomName.indexOf('penn') !== -1 || denomName.indexOf('pence') !== -1 || denomName === 'd' || denomName === 'p' || title.indexOf('penny') !== -1 || title.indexOf('pence') !== -1;
                        
                        var year = it.issueYear;
                        if (isPenny && year) {
                            var isNewDecimal = year >= 1971;
                            entry.denomination.name = isNewDecimal ? "British new pence" : "British penny";
                            entry.denomination.symbol = isNewDecimal ? "p" : "d";
                            entry.denomination.displayName = isNewDecimal ? "New Pence" : "Penny";
                        }
                    }

                    return entry;
                }
                """.trimIndent(),
        )

    /**
     * British Coins (Pre/Post-Decimal Normalizer) preset.
     */
    val GB_COINS_CLEANER =
        Preset(
            name = "British Coins (Pre/Post-Decimal Normalizer)",
            description = "Disambiguates British penny denominations, handles transitional decimal issues (1968 5p/10p KM#911/912), and calculates numeric pence for traditional coins.",
            scriptContent =
                """
                /**
                 * Omnix Importer Cleansing Hook: British Coins (Pre/Post-Decimal Normalizer)
                 *
                 * Disambiguates British penny denominations into "British penny" (d) vs
                 * "British new pence" (p), identifies transitional decimal coins (e.g. 1968 5p/10p KM#911/912,
                 * 1969 50p KM#913), and calculates numeric pence (faceValueNum) for traditional coin denominations.
                 */
                function cleanItem(entry) {
                    var it = (entry && entry.item) ? entry.item : entry;
                    if (!it) {
                        return entry;
                    }

                    var year = it.issueYear ? parseInt(it.issueYear, 10) : null;
                    var title = (it.title || '').toLowerCase();
                    var denomName = (entry.denomination && entry.denomination.name) ? entry.denomination.name.toLowerCase() : '';
                    var faceVal = (it.faceValue || '').toLowerCase().trim();

                    // 1. Gather catalog codes (e.g. KM#911, KM#912, KM#913)
                    var catCodes = [(it.catalogCode || '').toLowerCase()];
                    if (it.allCatalogs && Array.isArray(it.allCatalogs)) {
                        for (var i = 0; i < it.allCatalogs.length; i++) {
                            var cat = it.allCatalogs[i];
                            var codeVal = (cat && (cat.value || cat.code)) ? String(cat.value || cat.code).toLowerCase() : '';
                            if (codeVal) catCodes.push(codeVal);
                        }
                    }

                    // 2. Detect transitional decimal coins issued before Decimal Day 1971
                    var isNewDecimal = false;
                    if (year && year >= 1971) {
                        isNewDecimal = true;
                    } else if (title.indexOf('(new)') !== -1 || title.indexOf('new pence') !== -1 || title.indexOf('new penny') !== -1) {
                        isNewDecimal = true;
                    } else if (title.indexOf('5 pence') !== -1 || title.indexOf('10 pence') !== -1 || title.indexOf('50 pence') !== -1) {
                        isNewDecimal = true;
                    } else {
                        var transitionalKm = ["km911", "km912", "km913", "km#911", "km# 911", "km#912", "km# 912", "km#913", "km# 913"];
                        for (var j = 0; j < transitionalKm.length; j++) {
                            if (catCodes.indexOf(transitionalKm[j]) !== -1) {
                                isNewDecimal = true;
                                break;
                            }
                        }
                    }

                    // 3. Disambiguate British penny / pence denomination
                    var isPenny = denomName.indexOf('penny') !== -1 || denomName.indexOf('pence') !== -1 || denomName === 'd' || denomName === 'p' ||
                                  title.indexOf('penny') !== -1 || title.indexOf('pence') !== -1 || faceVal.indexOf('penny') !== -1 || faceVal.indexOf('pence') !== -1;

                    if (isPenny && entry.denomination) {
                        entry.denomination.name = isNewDecimal ? "British new pence" : "British penny";
                        entry.denomination.symbol = isNewDecimal ? "p" : "d";
                        entry.denomination.displayName = isNewDecimal ? "New Pence" : "Penny";
                    }

                    // 4. Calculate numeric pence (faceValueNum) for traditional British coin denominations
                    var namedCoinPence = {
                        "farthing": 0.25,
                        "halfpenny": 0.5,
                        "half penny": 0.5,
                        "1/2 penny": 0.5,
                        "penny": 1.0,
                        "one penny": 1.0,
                        "1 penny": 1.0,
                        "threepence": 3.0,
                        "three pence": 3.0,
                        "3 pence": 3.0,
                        "3d": 3.0,
                        "sixpence": 6.0,
                        "six pence": 6.0,
                        "6 pence": 6.0,
                        "6d": 6.0,
                        "shilling": 12.0,
                        "one shilling": 12.0,
                        "1 shilling": 12.0,
                        "1/-": 12.0,
                        "florin": 24.0,
                        "two shillings": 24.0,
                        "2 shillings": 24.0,
                        "2/-": 24.0,
                        "half crown": 30.0,
                        "half-crown": 30.0,
                        "2/6": 30.0,
                        "crown": 60.0,
                        "5/-": 60.0,
                        "half sovereign": 120.0,
                        "10/-": 120.0,
                        "sovereign": 240.0,
                        "one pound": 240.0,
                        "£1": 240.0
                    };

                    var lookupKey = faceVal || denomName;
                    if (namedCoinPence.hasOwnProperty(lookupKey)) {
                        it.faceValueNum = namedCoinPence[lookupKey];
                    } else if (isPenny) {
                        var numMatch = (it.faceValue || '').match(/^(\d+(?:\.\d+)?)/);
                        if (numMatch) {
                            it.faceValueNum = parseFloat(numMatch[1]);
                        }
                    }

                    return entry;
                }
                """.trimIndent(),
        )

    val ALL_PRESETS = listOf(GB_STAMPS_PRE_DECIMAL, GB_COINS_CLEANER)
}
