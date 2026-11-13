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

package org.edranor.omnix.feature.inventory.domain.ezentry

import org.edranor.omnix.feature.catalog.domain.ImageRightsStatus

/**
 * Offline British coin concordance resolver ported from `tools/enrich_catalog.py`.
 * Infers Spink, KM, monarch era, composition, weight, diameter, edge, and shape for GB pre-decimal coins
 * in zero latency with no external network requests.
 */
class BritishCoinConcordanceResolver : CollectibleReferenceResolver {
    override val resolverId: String = "british_concordance"

    internal data class ConcordanceEntry(
        val id: String,
        val denomination: String,
        val denomRegex: Regex,
        val minYear: Int,
        val maxYear: Int,
        val monarch: String,
        val spink: String? = null,
        val km: String? = null,
        val kmPrefix: String? = null,
        val composition: String,
        val weightG: Double,
        val diameterMm: Double,
        val edge: String,
        val shape: String,
        val faceValueNum: Double,
    )

    override suspend fun search(
        draft: SanitizedIntakeDraft,
        categoryCode: String,
    ): List<IntakeMatchCandidate> {
        val catLow = categoryCode.lowercase()
        if (catLow.isNotBlank() && !catLow.contains("coin")) return emptyList()

        // Only match when country is GB/United Kingdom or unspecified with explicit UK denomination
        if (draft.countryCode != null && draft.countryCode != "GB") return emptyList()

        val denomSource =
            listOfNotNull(draft.faceValue, draft.rawInput)
                .joinToString(" ")
        val year = draft.issueYear?.toInt()

        val matches =
            ENTRIES.filter { entry ->
                entry.denomRegex.containsMatchIn(denomSource) &&
                    (year == null || (year in entry.minYear..entry.maxYear))
            }

        return matches.mapIndexed { index, entry ->
            val pubs =
                buildList {
                    entry.km?.let { add("KM" to it) }
                    entry.kmPrefix?.takeIf { entry.km == null }?.let { add("KM" to it) }
                    entry.spink?.let { add("S" to it) }
                }
            IntakeMatchCandidate(
                id = entry.id,
                source = CatalogSource.OFFLINE_CONCORDANCE,
                title = null,
                countryCode = "GB",
                countryName = "United Kingdom",
                issueYear = draft.issueYear,
                faceValue = entry.denomination,
                faceValueNum = entry.faceValueNum,
                additionalText = entry.monarch,
                catalogCode = entry.spink ?: entry.km ?: entry.kmPrefix,
                publisherCodes = pubs,
                sectionName = entry.monarch,
                composition = entry.composition,
                weightG = entry.weightG,
                diameterMm = entry.diameterMm,
                edge = entry.edge,
                shape = entry.shape,
                referenceImageRights = ImageRightsStatus.PUBLIC_DOMAIN,
                score = 120 - index,
            )
        }
    }

    companion object {
        private val ENTRIES =
            listOf(
                // Half Crowns
                ConcordanceEntry(
                    "gb_hc_1954", "Half Crown",
                    Regex(
                        """half\s*-?\s*crown|2/6""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1954, 1970, "Elizabeth II", "S.4147", "KM# 907", null, "Cupro-Nickel (75% Cu, 25% Ni)", 14.14, 32.3, "Milled / Reeded", "Round", 2.5,
                ),
                ConcordanceEntry(
                    "gb_hc_1953", "Half Crown",
                    Regex(
                        """half\s*-?\s*crown|2/6""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1953, 1953, "Elizabeth II (Coronation)", "S.4145", "KM# 893", null, "Cupro-Nickel (75% Cu, 25% Ni)", 14.14, 32.3, "Milled / Reeded", "Round", 2.5,
                ),
                ConcordanceEntry(
                    "gb_hc_1949", "Half Crown",
                    Regex(
                        """half\s*-?\s*crown|2/6""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1949, 1952, "George VI (Without IND IMP)", "S.4113", "KM# 879", null, "Cupro-Nickel (75% Cu, 25% Ni)", 14.14, 32.3, "Milled / Reeded", "Round", 2.5,
                ),
                ConcordanceEntry(
                    "gb_hc_1947", "Half Crown",
                    Regex(
                        """half\s*-?\s*crown|2/6""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1947, 1948, "George VI (With IND IMP)", "S.4106", "KM# 866", null, "Cupro-Nickel (75% Cu, 25% Ni)", 14.14, 32.3, "Milled / Reeded", "Round", 2.5,
                ),
                ConcordanceEntry(
                    "gb_hc_1937", "Half Crown",
                    Regex(
                        """half\s*-?\s*crown|2/6""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1937, 1946, "George VI", "S.4080", "KM# 856", null, "Silver (.500 Silver, 50% Cu)", 14.14, 32.3, "Milled / Reeded", "Round", 2.5,
                ),
                ConcordanceEntry(
                    "gb_hc_1927", "Half Crown",
                    Regex(
                        """half\s*-?\s*crown|2/6""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1927, 1936, "George V", "S.4037", "KM# 835", null, "Silver (.500 Silver, 50% Cu)", 14.14, 32.3, "Milled / Reeded", "Round", 2.5,
                ),
                ConcordanceEntry(
                    "gb_hc_1920", "Half Crown",
                    Regex(
                        """half\s*-?\s*crown|2/6""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1920, 1926, "George V", "S.4021", "KM# 818.2", null, "Silver (.500 Silver, 50% Cu)", 14.14, 32.3, "Milled / Reeded", "Round", 2.5,
                ),
                ConcordanceEntry(
                    "gb_hc_1911", "Half Crown",
                    Regex(
                        """half\s*-?\s*crown|2/6""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1911, 1919, "George V", "S.4011", "KM# 818.1", null, "Sterling Silver (.925 Silver)", 14.14, 32.3, "Milled / Reeded", "Round", 2.5,
                ),
                ConcordanceEntry(
                    "gb_hc_1902", "Half Crown",
                    Regex(
                        """half\s*-?\s*crown|2/6""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1902, 1910, "Edward VII", "S.3980", "KM# 801", null, "Sterling Silver (.925 Silver)", 14.14, 32.3, "Milled / Reeded", "Round", 2.5,
                ),
                ConcordanceEntry(
                    "gb_hc_1893", "Half Crown",
                    Regex(
                        """half\s*-?\s*crown|2/6""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1893, 1901, "Victoria (Old Head)", "S.3938", "KM# 777", null, "Sterling Silver (.925 Silver)", 14.14, 32.3, "Milled / Reeded", "Round", 2.5,
                ),
                ConcordanceEntry(
                    "gb_hc_1887", "Half Crown",
                    Regex(
                        """half\s*-?\s*crown|2/6""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1887, 1892, "Victoria (Jubilee Head)", "S.3924", "KM# 764", null, "Sterling Silver (.925 Silver)", 14.14, 32.3, "Milled / Reeded", "Round", 2.5,
                ),
                // Florins
                ConcordanceEntry(
                    "gb_fl_1947", "Florin",
                    Regex(
                        """florin|two\s*shilling|2\s*shilling|2/-""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1947, 1967, "George VI / Elizabeth II", null, null, "KM# 878", "Cupro-Nickel (75% Cu, 25% Ni)", 11.31, 28.5, "Milled / Reeded", "Round", 2.0,
                ),
                ConcordanceEntry(
                    "gb_fl_1937", "Florin",
                    Regex(
                        """florin|two\s*shilling|2\s*shilling|2/-""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1937, 1946, "George VI", "S.4081", "KM# 855", null, "Silver (.500 Silver, 50% Cu)", 11.31, 28.5, "Milled / Reeded", "Round", 2.0,
                ),
                ConcordanceEntry(
                    "gb_fl_1927", "Florin",
                    Regex(
                        """florin|two\s*shilling|2\s*shilling|2/-""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1927, 1936, "George V", "S.4038", "KM# 834", null, "Silver (.500 Silver, 50% Cu)", 11.31, 28.5, "Milled / Reeded", "Round", 2.0,
                ),
                ConcordanceEntry(
                    "gb_fl_1920", "Florin",
                    Regex(
                        """florin|two\s*shilling|2\s*shilling|2/-""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1920, 1926, "George V", "S.4022", "KM# 817.2", null, "Silver (.500 Silver, 50% Cu)", 11.31, 28.5, "Milled / Reeded", "Round", 2.0,
                ),
                ConcordanceEntry(
                    "gb_fl_1911", "Florin",
                    Regex(
                        """florin|two\s*shilling|2\s*shilling|2/-""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1911, 1919, "George V", "S.4012", "KM# 817.1", null, "Sterling Silver (.925 Silver)", 11.31, 28.5, "Milled / Reeded", "Round", 2.0,
                ),
                ConcordanceEntry(
                    "gb_fl_1887", "Florin",
                    Regex(
                        """florin|two\s*shilling|2\s*shilling|2/-""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1887, 1892, "Victoria (Jubilee Head)", "S.3925", "KM# 762", null, "Sterling Silver (.925 Silver)", 11.31, 28.5, "Milled / Reeded", "Round", 2.0,
                ),
                // Shillings
                ConcordanceEntry(
                    "gb_sh_1947", "Shilling",
                    Regex(
                        """\bshilling\b|1/-""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1947, 1966, "George VI / Elizabeth II", null, null, null, "Cupro-Nickel (75% Cu, 25% Ni)", 5.66, 23.5, "Milled / Reeded", "Round", 1.0,
                ),
                ConcordanceEntry(
                    "gb_sh_1937", "Shilling",
                    Regex(
                        """\bshilling\b|1/-""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1937, 1946, "George VI", null, null, null, "Silver (.500 Silver, 50% Cu)", 5.66, 23.5, "Milled / Reeded", "Round", 1.0,
                ),
                ConcordanceEntry(
                    "gb_sh_1920", "Shilling",
                    Regex(
                        """\bshilling\b|1/-""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1920, 1936, "George V", null, null, null, "Silver (.500 Silver, 50% Cu)", 5.66, 23.5, "Milled / Reeded", "Round", 1.0,
                ),
                ConcordanceEntry(
                    "gb_sh_1887", "Shilling",
                    Regex(
                        """\bshilling\b|1/-""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1887, 1919, "Victoria / Edward VII / George V", null, null, null, "Sterling Silver (.925 Silver)", 5.66, 23.5, "Milled / Reeded", "Round", 1.0,
                ),
                // Sixpences
                ConcordanceEntry(
                    "gb_6d_1947", "Sixpence",
                    Regex(
                        """sixpence|\b6d\b""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1947, 1970, "George VI / Elizabeth II", null, null, null, "Cupro-Nickel (75% Cu, 25% Ni)", 2.83, 19.3, "Milled / Reeded", "Round", 6.0,
                ),
                ConcordanceEntry(
                    "gb_6d_1937", "Sixpence",
                    Regex(
                        """sixpence|\b6d\b""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1937, 1946, "George VI", "S.4084", "KM# 852", null, "Silver (.500 Silver, 50% Cu)", 2.83, 19.3, "Milled / Reeded", "Round", 6.0,
                ),
                ConcordanceEntry(
                    "gb_6d_1920", "Sixpence",
                    Regex(
                        """sixpence|\b6d\b""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1920, 1936, "George V", null, null, null, "Silver (.500 Silver, 50% Cu)", 2.83, 19.3, "Milled / Reeded", "Round", 6.0,
                ),
                ConcordanceEntry(
                    "gb_6d_1887", "Sixpence",
                    Regex(
                        """sixpence|\b6d\b""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1887, 1919, "Victoria / Edward VII / George V", null, null, null, "Sterling Silver (.925 Silver)", 2.83, 19.3, "Milled / Reeded", "Round", 6.0,
                ),
                // Bronze Pennies
                ConcordanceEntry(
                    "gb_1d_1937", "1d",
                    Regex(
                        """\b(penny|1d)\b""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1937, 1952, "George VI", "S.4114", "KM# 845", null, "Bronze (95.5% Cu, 3% Sn, 1.5% Zn)", 9.45, 30.8, "Plain", "Round", 1.0,
                ),
                ConcordanceEntry(
                    "gb_1d_1911", "1d",
                    Regex(
                        """\b(penny|1d)\b""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1911, 1936, "George V", "S.4051", "KM# 810", null, "Bronze (95% Cu, 4% Sn, 1% Zn)", 9.45, 30.8, "Plain", "Round", 1.0,
                ),
                ConcordanceEntry(
                    "gb_1d_1902", "1d",
                    Regex(
                        """\b(penny|1d)\b""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1902, 1910, "Edward VII", "S.3990", "KM# 794.2", null, "Bronze", 9.45, 30.8, "Plain", "Round", 1.0,
                ),
                ConcordanceEntry(
                    "gb_1d_1860", "1d",
                    Regex(
                        """\b(penny|1d)\b""",
                        RegexOption.IGNORE_CASE,
                    ),
                    1860, 1901, "Victoria", null, null, null, "Bronze", 9.45, 30.8, "Plain", "Round", 1.0,
                ),
            )
    }
}
