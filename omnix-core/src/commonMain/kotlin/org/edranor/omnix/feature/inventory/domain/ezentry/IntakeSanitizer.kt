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

import kotlin.math.roundToLong

/**
 * Structured representation extracted from a free-text quick-add query in Omnix EZEntry.
 *
 * @property rawInput The original text typed by the collector.
 * @property countryCode Optional normalized ISO-2 country code (e.g., `"GB"`, `"US"`).
 * @property countryName Optional normalized country display name (e.g., `"United Kingdom"`).
 * @property issueYear Optional normalized Gregorian numeric year (negative for BC).
 * @property yearDisplay Optional formatted calendar string (e.g., `"BE 2515 (1972)"`, `"1972*"`, `"44 BC"`).
 * @property faceValue Optional normalized face value string (e.g., `"Half Crown"`, `"25 Cents"`).
 * @property faceValueNum Optional numeric face value (e.g., `2.5`, `25.0`).
 * @property currency Optional currency unit label.
 * @property title Thematic/commemorative title ONLY when genuinely present; null when redundant.
 * @property additionalText Variety, mintmark, strike type, or monarch context separating duplicates.
 * @property catalogNumber Extracted catalog number (e.g., `"KM# 856"`, `"S.4080"`).
 * @property catalogPublisher Extracted publisher code (e.g., `"KM"`, `"S"`, `"N"`, `"Y"`, `"Mi"`, `"Sc"`).
 * @property conditionCode Extracted condition grade code (e.g., `"VF"`, `"UNC"`, `"MNH"`).
 * @property residualText Unmatched tokens remaining after subtraction.
 * @property warnings Validation warnings (e.g., unrecognized grade or ambiguous year).
 */
data class SanitizedIntakeDraft(
    val rawInput: String,
    val countryCode: String? = null,
    val countryName: String? = null,
    val issueYear: Long? = null,
    val yearDisplay: String? = null,
    val faceValue: String? = null,
    val faceValueNum: Double? = null,
    val currency: String? = null,
    val title: String? = null,
    val additionalText: String? = null,
    val catalogNumber: String? = null,
    val catalogPublisher: String? = null,
    val conditionCode: String? = null,
    val residualText: String? = null,
    val warnings: List<String> = emptyList(),
)

/**
 * Pure Kotlin parser that converts a rapid-entry string into a normalized [SanitizedIntakeDraft].
 */
interface IntakeSanitizer {
    /**
     * Parses [raw] into normalized country, year, denomination, title, variety, catalog code, and grade fields.
     */
    fun sanitize(raw: String): SanitizedIntakeDraft
}

/**
 * Shared parsing utilities used by coin, stamp, and general intake sanitizers.
 */
internal object IntakeSanitizerHelpers {
    private data class CountryAlias(
        val regex: Regex,
        val code: String,
        val name: String,
    )

    private val countryAliases =
        listOf(
            CountryAlias(
                Regex("""\b(united\s+kingdom|great\s+britain|britain|england|u\.?k\.?|gb)\b""", RegexOption.IGNORE_CASE),
                "GB",
                "United Kingdom",
            ),
            CountryAlias(
                Regex("""\b(united\s+states(?:\s+of\s+america)?|u\.?s\.?a\.?|u\.s\.|us|america)\b""", RegexOption.IGNORE_CASE),
                "US",
                "United States",
            ),
            CountryAlias(
                Regex("""\b(germany|deutschland|federal\s+republic\s+of\s+germany|third\s+reich|brd|ddr)\b""", RegexOption.IGNORE_CASE),
                "DE",
                "Germany",
            ),
            CountryAlias(Regex("""\b(france|french\s+republic|republique\s+francaise)\b""", RegexOption.IGNORE_CASE), "FR", "France"),
            CountryAlias(Regex("""\b(canada)\b""", RegexOption.IGNORE_CASE), "CA", "Canada"),
            CountryAlias(Regex("""\b(australia|commonwealth\s+of\s+australia)\b""", RegexOption.IGNORE_CASE), "AU", "Australia"),
            CountryAlias(Regex("""\b(new\s+zealand|nz)\b""", RegexOption.IGNORE_CASE), "NZ", "New Zealand"),
            CountryAlias(Regex("""\b(ireland|eire)\b""", RegexOption.IGNORE_CASE), "IE", "Ireland"),
            CountryAlias(Regex("""\b(thailand|siam)\b""", RegexOption.IGNORE_CASE), "TH", "Thailand"),
            CountryAlias(Regex("""\b(japan|nippon)\b""", RegexOption.IGNORE_CASE), "JP", "Japan"),
            CountryAlias(Regex("""\b(china|peoples?\s+republic\s+of\s+china|prc)\b""", RegexOption.IGNORE_CASE), "CN", "China"),
            CountryAlias(Regex("""\b(taiwan|republic\s+of\s+china)\b""", RegexOption.IGNORE_CASE), "TW", "Taiwan"),
            CountryAlias(Regex("""\b(india|british\s+india)\b""", RegexOption.IGNORE_CASE), "IN", "India"),
            CountryAlias(Regex("""\b(russia|soviet\s+union|ussr|cccp)\b""", RegexOption.IGNORE_CASE), "RU", "Russia"),
            CountryAlias(Regex("""\b(spain|espana)\b""", RegexOption.IGNORE_CASE), "ES", "Spain"),
            CountryAlias(Regex("""\b(italy|italia)\b""", RegexOption.IGNORE_CASE), "IT", "Italy"),
            CountryAlias(Regex("""\b(austria|osterreich)\b""", RegexOption.IGNORE_CASE), "AT", "Austria"),
            CountryAlias(Regex("""\b(switzerland|helvetia|schweiz)\b""", RegexOption.IGNORE_CASE), "CH", "Switzerland"),
            CountryAlias(Regex("""\b(netherlands|holland)\b""", RegexOption.IGNORE_CASE), "NL", "Netherlands"),
            CountryAlias(Regex("""\b(belgium|belgique)\b""", RegexOption.IGNORE_CASE), "BE", "Belgium"),
            CountryAlias(Regex("""\b(poland|polska)\b""", RegexOption.IGNORE_CASE), "PL", "Poland"),
            CountryAlias(Regex("""\b(greece|hellas)\b""", RegexOption.IGNORE_CASE), "GR", "Greece"),
            CountryAlias(Regex("""\b(portugal)\b""", RegexOption.IGNORE_CASE), "PT", "Portugal"),
            CountryAlias(Regex("""\b(sweden|sverige)\b""", RegexOption.IGNORE_CASE), "SE", "Sweden"),
            CountryAlias(Regex("""\b(norway|norge)\b""", RegexOption.IGNORE_CASE), "NO", "Norway"),
            CountryAlias(Regex("""\b(denmark|danmark)\b""", RegexOption.IGNORE_CASE), "DK", "Denmark"),
            CountryAlias(Regex("""\b(finland|suomi)\b""", RegexOption.IGNORE_CASE), "FI", "Finland"),
            CountryAlias(Regex("""\b(mexico)\b""", RegexOption.IGNORE_CASE), "MX", "Mexico"),
            CountryAlias(Regex("""\b(brazil|brasil)\b""", RegexOption.IGNORE_CASE), "BR", "Brazil"),
            CountryAlias(Regex("""\b(south\s+africa)\b""", RegexOption.IGNORE_CASE), "ZA", "South Africa"),
            CountryAlias(Regex("""\b(egypt)\b""", RegexOption.IGNORE_CASE), "EG", "Egypt"),
            CountryAlias(Regex("""\b(turkey|turkiye)\b""", RegexOption.IGNORE_CASE), "TR", "Turkey"),
            CountryAlias(Regex("""\b(iran|persia)\b""", RegexOption.IGNORE_CASE), "IR", "Iran"),
            CountryAlias(Regex("""\b(israel)\b""", RegexOption.IGNORE_CASE), "IL", "Israel"),
            CountryAlias(Regex("""\b(south\s+korea|korea)\b""", RegexOption.IGNORE_CASE), "KR", "South Korea"),
            CountryAlias(Regex("""\b(hong\s+kong)\b""", RegexOption.IGNORE_CASE), "HK", "Hong Kong"),
            CountryAlias(Regex("""\b(singapore)\b""", RegexOption.IGNORE_CASE), "SG", "Singapore"),
            CountryAlias(Regex("""\b(romania)\b""", RegexOption.IGNORE_CASE), "RO", "Romania"),
            CountryAlias(Regex("""\b(hungary)\b""", RegexOption.IGNORE_CASE), "HU", "Hungary"),
            CountryAlias(Regex("""\b(czechoslovakia|czech\s+republic|czechia)\b""", RegexOption.IGNORE_CASE), "CZ", "Czechia"),
            CountryAlias(Regex("""\b(argentina)\b""", RegexOption.IGNORE_CASE), "AR", "Argentina"),
            CountryAlias(Regex("""\b(chile)\b""", RegexOption.IGNORE_CASE), "CL", "Chile"),
            CountryAlias(Regex("""\b(peru)\b""", RegexOption.IGNORE_CASE), "PE", "Peru"),
            CountryAlias(Regex("""\b(colombia)\b""", RegexOption.IGNORE_CASE), "CO", "Colombia"),
            CountryAlias(Regex("""\b(vatican(?:\s+city)?)\b""", RegexOption.IGNORE_CASE), "VA", "Vatican City"),
            CountryAlias(Regex("""\b(monaco)\b""", RegexOption.IGNORE_CASE), "MC", "Monaco"),
        )

    private val catalogRegex =
        Regex(
            """\b(KM|Y|N|S|Spink|Mi|Michel|Sc|Scott|SG|Yt)\.?#?\s*([A-Za-z]*\d+[A-Za-z0-9./-]*)\b""",
            RegexOption.IGNORE_CASE,
        )

    data class ExtractedCatalog(
        val publisher: String?,
        val code: String?,
        val remaining: String,
    )

    data class ExtractedYear(
        val issueYear: Long?,
        val yearDisplay: String?,
        val remaining: String,
        val inferredCountry: Pair<String, String>? = null,
    )

    fun extractCatalogCode(text: String): ExtractedCatalog {
        val match = catalogRegex.find(text) ?: return ExtractedCatalog(null, null, text)
        val rawPub = match.groupValues[1].uppercase()
        val pub =
            when (rawPub) {
                "SPINK", "S" -> "S"
                "MICHEL", "MI" -> "Mi"
                "SCOTT", "SC" -> "Sc"
                "YT" -> "Yt"
                "SG" -> "SG"
                else -> rawPub
            }
        val num = match.groupValues[2].trim()
        val formatted =
            when (pub) {
                "S" -> "S.$num"
                "KM", "Y", "N" -> "$pub# $num"
                else -> "$pub $num"
            }
        val remaining = (text.removeRange(match.range)).collapseSpaces()
        return ExtractedCatalog(pub, formatted, remaining)
    }

    fun extractCountry(text: String): Triple<String?, String?, String> {
        for (alias in countryAliases) {
            val m = alias.regex.find(text)
            if (m != null) {
                val remaining = text.removeRange(m.range).collapseSpaces()
                return Triple(alias.code, alias.name, remaining)
            }
        }
        return Triple(null, null, text)
    }

    fun extractYear(text: String): ExtractedYear {
        // Thai Buddhist Era: BE 2515 -> 1972 AD
        Regex("""\bBE\s*(\d{4})\b""", RegexOption.IGNORE_CASE).find(text)?.let { m ->
            val beYear = m.groupValues[1].toLongOrNull()
            if (beYear != null) {
                val ad = beYear - 543L
                return ExtractedYear(
                    issueYear = ad,
                    yearDisplay = "BE $beYear ($ad)",
                    remaining = text.removeRange(m.range).collapseSpaces(),
                    inferredCountry = "TH" to "Thailand",
                )
            }
        }

        // Islamic Hijri: AH 1400 -> ~1980 AD
        Regex("""\bAH\s*(\d{3,4})\b""", RegexOption.IGNORE_CASE).find(text)?.let { m ->
            val ahYear = m.groupValues[1].toLongOrNull()
            if (ahYear != null) {
                val ad = (ahYear * 0.970224 + 621.5774).roundToLong()
                return ExtractedYear(
                    issueYear = ad,
                    yearDisplay = "AH $ahYear ($ad)",
                    remaining = text.removeRange(m.range).collapseSpaces(),
                )
            }
        }

        // Solar Hijri: SH 1350 -> 1971 AD
        Regex("""\bSH\s*(\d{3,4})\b""", RegexOption.IGNORE_CASE).find(text)?.let { m ->
            val shYear = m.groupValues[1].toLongOrNull()
            if (shYear != null) {
                val ad = shYear + 621L
                return ExtractedYear(
                    issueYear = ad,
                    yearDisplay = "SH $shYear ($ad)",
                    remaining = text.removeRange(m.range).collapseSpaces(),
                )
            }
        }

        // ROC / Minguo: ROC 65 -> 1976 AD
        Regex("""\b(?:ROC|Minguo)\s*(\d{1,3})\b""", RegexOption.IGNORE_CASE).find(text)?.let { m ->
            val roc = m.groupValues[1].toLongOrNull()
            if (roc != null) {
                val ad = roc + 1911L
                return ExtractedYear(
                    issueYear = ad,
                    yearDisplay = "ROC $roc ($ad)",
                    remaining = text.removeRange(m.range).collapseSpaces(),
                    inferredCountry = "TW" to "Taiwan",
                )
            }
        }

        // BC / BCE ancient dates
        Regex("""\b(\d{1,4})\s*B\.?C\.?E?\.?\b""", RegexOption.IGNORE_CASE).find(text)?.let { m ->
            val yr = m.groupValues[1].toLongOrNull()
            if (yr != null && yr > 0) {
                return ExtractedYear(
                    issueYear = -yr,
                    yearDisplay = "$yr BC",
                    remaining = text.removeRange(m.range).collapseSpaces(),
                )
            }
        }

        // Non-date
        Regex("""\b(ND|N\.D\.)\b""", RegexOption.IGNORE_CASE).find(text)?.let { m ->
            return ExtractedYear(
                issueYear = null,
                yearDisplay = "ND",
                remaining = text.removeRange(m.range).collapseSpaces(),
            )
        }

        // Starred mint-set / proof year: 2012*
        Regex("""\b(1[4-9]\d{2}|20[0-2]\d)\*""").find(text)?.let { m ->
            val yr = m.groupValues[1].toLongOrNull()
            if (yr != null) {
                return ExtractedYear(
                    issueYear = yr,
                    yearDisplay = "$yr*",
                    remaining = text.removeRange(m.range).collapseSpaces(),
                )
            }
        }

        // Standard 4-digit Gregorian year (1400..2029)
        Regex("""\b(1[4-9]\d{2}|20[0-2]\d)\b""").find(text)?.let { m ->
            val yr = m.groupValues[1].toLongOrNull()
            if (yr != null) {
                return ExtractedYear(
                    issueYear = yr,
                    yearDisplay = "$yr",
                    remaining = text.removeRange(m.range).collapseSpaces(),
                )
            }
        }

        return ExtractedYear(null, null, text)
    }

    fun parseNumericAmount(token: String): Double? {
        val cleaned = token.trim().replace("½", ".5").replace("¼", ".25").replace("¾", ".75")
        if (cleaned.contains("/")) {
            val parts = cleaned.split("/", limit = 2)
            val a = parts[0].trim().toDoubleOrNull()
            val b = parts[1].trim().toDoubleOrNull()
            if (a != null && b != null && b != 0.0) return a / b
        }
        return cleaned.toDoubleOrNull()
    }

    internal fun String.collapseSpaces(): String = trim().replace(Regex("""\s+"""), " ")
}

/**
 * Coin & numismatic rapid-intake sanitizer ported from `tools/coin_sanitizer.py`.
 */
class CoinIntakeSanitizer : IntakeSanitizer {
    private data class DenomRule(
        val regex: Regex,
        val unitLabel: String,
        val pluralLabel: String? = null,
        val fixedFaceValue: String? = null,
        val fixedNum: Double? = null,
        val impliedCountry: Pair<String, String>? = null,
        val currency: String? = null,
    )

    private val gradeRegex =
        Regex(
            """(?:^|[\s,/|])((?:PR|PF|MS|AU)\s?-?\s?(?:6\d|70|[45]\d)|UNC|BU|Gem\s*BU|Proof-?like|XF|EF|VF|VG|F(?=\s|$|,)|G(?=\s|$|,))(?=$|[\s,/|])""",
            RegexOption.IGNORE_CASE,
        )

    private val britishRules =
        listOf(
            DenomRule(
                Regex("""\bhalf\s*-?\s*sovereigns?\b""", RegexOption.IGNORE_CASE),
                "Half Sovereign",
                fixedFaceValue = "Half Sovereign",
                fixedNum = 0.5,
                impliedCountry = "GB" to "United Kingdom",
                currency = "Pound Sterling",
            ),
            DenomRule(
                Regex("""\bsovereigns?\b""", RegexOption.IGNORE_CASE),
                "Sovereign",
                fixedFaceValue = "Sovereign",
                fixedNum = 1.0,
                impliedCountry = "GB" to "United Kingdom",
                currency = "Pound Sterling",
            ),
            DenomRule(
                Regex("""\bhalf\s*-?\s*crowns?\b|\b2/6\b""", RegexOption.IGNORE_CASE),
                "Half Crown",
                fixedFaceValue = "Half Crown",
                fixedNum = 2.5,
                impliedCountry = "GB" to "United Kingdom",
                currency = "Pound Sterling",
            ),
            DenomRule(
                Regex("""\bcrowns?\b|\b(?:5/-|five\s+shillings?)\b""", RegexOption.IGNORE_CASE),
                "Crown",
                fixedFaceValue = "Crown",
                fixedNum = 5.0,
                impliedCountry = "GB" to "United Kingdom",
                currency = "Pound Sterling",
            ),
            DenomRule(
                Regex("""\bflorins?\b|\b2/-\b|\btwo\s+shillings?\b|\b2\s+shillings?\b""", RegexOption.IGNORE_CASE),
                "Florin",
                fixedFaceValue = "Florin",
                fixedNum = 2.0,
                impliedCountry = "GB" to "United Kingdom",
                currency = "Pound Sterling",
            ),
            DenomRule(
                Regex("""\b1/-\b|\b(one|1)\s+shilling\b|\bshilling\b""", RegexOption.IGNORE_CASE),
                "Shilling",
                fixedFaceValue = "Shilling",
                fixedNum = 1.0,
                impliedCountry = "GB" to "United Kingdom",
                currency = "Pound Sterling",
            ),
            DenomRule(
                Regex("""\bsixpence\b|\b6d\b""", RegexOption.IGNORE_CASE),
                "Sixpence",
                fixedFaceValue = "Sixpence",
                fixedNum = 6.0,
                impliedCountry = "GB" to "United Kingdom",
                currency = "Pound Sterling",
            ),
            DenomRule(
                Regex("""\bthreepence\b|\b3d\b|\b3\s+pence\b""", RegexOption.IGNORE_CASE),
                "3d",
                fixedFaceValue = "3d",
                fixedNum = 3.0,
                impliedCountry = "GB" to "United Kingdom",
                currency = "Pound Sterling",
            ),
            DenomRule(
                Regex("""\bhalf\s*-?\s*penn(?:y|ies)\b|\bha'?penny\b|\b(?:1/2|½)d\b""", RegexOption.IGNORE_CASE),
                "1/2d",
                fixedFaceValue = "1/2d",
                fixedNum = 0.5,
                impliedCountry = "GB" to "United Kingdom",
                currency = "Pound Sterling",
            ),
            DenomRule(
                Regex("""\bfarthings?\b|\b(?:1/4|¼)d\b""", RegexOption.IGNORE_CASE),
                "1/4d",
                fixedFaceValue = "1/4d",
                fixedNum = 0.25,
                impliedCountry = "GB" to "United Kingdom",
                currency = "Pound Sterling",
            ),
            DenomRule(
                Regex("""\b(?:two\s+pence|twopence|2d)\b""", RegexOption.IGNORE_CASE),
                "2d",
                fixedFaceValue = "2d",
                fixedNum = 2.0,
                impliedCountry = "GB" to "United Kingdom",
                currency = "Pound Sterling",
            ),
            DenomRule(
                Regex("""\b1d\b|\bone\s+penny\b|\b1\s+penny\b|\bpenny\b""", RegexOption.IGNORE_CASE),
                "1d",
                fixedFaceValue = "1d",
                fixedNum = 1.0,
                impliedCountry = "GB" to "United Kingdom",
                currency = "Pound Sterling",
            ),
            DenomRule(
                Regex("""\bdouble\s+florin\b""", RegexOption.IGNORE_CASE),
                "Double Florin",
                fixedFaceValue = "Double Florin",
                fixedNum = 4.0,
                impliedCountry = "GB" to "United Kingdom",
                currency = "Pound Sterling",
            ),
        )

    private val worldCurrencyUnits: Map<String, Pair<String, String>> =
        mapOf(
            "cent" to ("Cent" to "Cents"),
            "cents" to ("Cent" to "Cents"),
            "ct" to ("Cent" to "Cents"),
            "cts" to ("Cent" to "Cents"),
            "centime" to ("Centime" to "Centimes"),
            "centimes" to ("Centime" to "Centimes"),
            "centimo" to ("Céntimo" to "Céntimos"),
            "centimos" to ("Céntimo" to "Céntimos"),
            "centavo" to ("Centavo" to "Centavos"),
            "centavos" to ("Centavo" to "Centavos"),
            "penny" to ("Penny" to "Pence"),
            "pence" to ("Penny" to "Pence"),
            "pfennig" to ("Pfennig" to "Pfennig"),
            "pfennige" to ("Pfennig" to "Pfennig"),
            "pf" to ("Pfennig" to "Pfennig"),
            "reichspfennig" to ("Reichspfennig" to "Reichspfennig"),
            "mark" to ("Mark" to "Mark"),
            "deutschmark" to ("Deutsche Mark" to "Deutsche Mark"),
            "reichsmark" to ("Reichsmark" to "Reichsmark"),
            "dm" to ("Deutsche Mark" to "Deutsche Mark"),
            "franc" to ("Franc" to "Francs"),
            "francs" to ("Franc" to "Francs"),
            "lira" to ("Lira" to "Lire"),
            "lire" to ("Lira" to "Lire"),
            "peso" to ("Peso" to "Pesos"),
            "pesos" to ("Peso" to "Pesos"),
            "peseta" to ("Peseta" to "Pesetas"),
            "pesetas" to ("Peseta" to "Pesetas"),
            "dollar" to ("Dollar" to "Dollars"),
            "dollars" to ("Dollar" to "Dollars"),
            "euro" to ("Euro" to "Euros"),
            "euros" to ("Euro" to "Euros"),
            "pound" to ("Pound" to "Pounds"),
            "pounds" to ("Pound" to "Pounds"),
            "yen" to ("Yen" to "Yen"),
            "sen" to ("Sen" to "Sen"),
            "won" to ("Won" to "Won"),
            "yuan" to ("Yuan" to "Yuan"),
            "rupee" to ("Rupee" to "Rupees"),
            "rupees" to ("Rupee" to "Rupees"),
            "anna" to ("Anna" to "Annas"),
            "annas" to ("Anna" to "Annas"),
            "paise" to ("Paisa" to "Paise"),
            "paisa" to ("Paisa" to "Paise"),
            "ruble" to ("Ruble" to "Rubles"),
            "rubles" to ("Ruble" to "Rubles"),
            "rouble" to ("Rouble" to "Roubles"),
            "roubles" to ("Rouble" to "Roubles"),
            "kopeck" to ("Kopeck" to "Kopecks"),
            "kopecks" to ("Kopeck" to "Kopecks"),
            "kopek" to ("Kopek" to "Kopeks"),
            "kopeks" to ("Kopek" to "Kopeks"),
            "krona" to ("Krona" to "Kronor"),
            "kronor" to ("Krona" to "Kronor"),
            "krone" to ("Krone" to "Kroner"),
            "kroner" to ("Krone" to "Kroner"),
            "kronen" to ("Krone" to "Kronen"),
            "ore" to ("Øre" to "Øre"),
            "øre" to ("Øre" to "Øre"),
            "baht" to ("Baht" to "Baht"),
            "satang" to ("Satang" to "Satang"),
            "zloty" to ("Zloty" to "Zlotych"),
            "zlotych" to ("Zloty" to "Zlotych"),
            "grosz" to ("Grosz" to "Groszy"),
            "groszy" to ("Grosz" to "Groszy"),
            "heller" to ("Heller" to "Heller"),
            "filler" to ("Fillér" to "Fillér"),
            "forint" to ("Forint" to "Forint"),
            "koruna" to ("Koruna" to "Korun"),
            "haleru" to ("Haléřů" to "Haléřů"),
            "drachma" to ("Drachma" to "Drachmai"),
            "drachmai" to ("Drachma" to "Drachmai"),
            "lepton" to ("Lepton" to "Lepta"),
            "lepta" to ("Lepton" to "Lepta"),
            "piastre" to ("Piastre" to "Piastres"),
            "piastres" to ("Piastre" to "Piastres"),
            "para" to ("Para" to "Para"),
            "dirham" to ("Dirham" to "Dirhams"),
            "dirhams" to ("Dirham" to "Dirhams"),
            "fils" to ("Fils" to "Fils"),
            "dinar" to ("Dinar" to "Dinars"),
            "dinars" to ("Dinar" to "Dinars"),
            "real" to ("Real" to "Reais"),
            "reais" to ("Real" to "Reais"),
            "reis" to ("Réis" to "Réis"),
            "escudo" to ("Escudo" to "Escudos"),
            "escudos" to ("Escudo" to "Escudos"),
            "guilder" to ("Guilder" to "Guilders"),
            "gulden" to ("Gulden" to "Gulden"),
            "rappen" to ("Rappen" to "Rappen"),
            "batzen" to ("Batzen" to "Batzen"),
            "groschen" to ("Groschen" to "Groschen"),
            "kreuzer" to ("Kreuzer" to "Kreuzer"),
            "thaler" to ("Thaler" to "Thaler"),
            "leu" to ("Leu" to "Lei"),
            "lei" to ("Leu" to "Lei"),
            "ban" to ("Ban" to "Bani"),
            "bani" to ("Ban" to "Bani"),
            "rand" to ("Rand" to "Rand"),
            "crown" to ("Crown" to "Crowns"),
            "crowns" to ("Crown" to "Crowns"),
            "noble" to ("Noble" to "Nobles"),
        )

    private val numericCurrencyRegex =
        Regex(
            """\b(\d+(?:[./]\d+)?|[½¼¾])\s*(${worldCurrencyUnits.keys.sortedByDescending { it.length }.joinToString(
                "|",
            ) { Regex.escape(it) }})\b""",
            RegexOption.IGNORE_CASE,
        )

    private val symbolCurrencyRegex =
        Regex("""(?:(£|\$|€|¥)\s*(\d+(?:\.\d+)?)|(\d+)\s*(¢|p)\b)""", RegexOption.IGNORE_CASE)

    private val varietyKeywords =
        Regex(
            """\b(proof|piedfort|specimen|pattern|matte|cameo|deep\s+cameo|large\s+date|small\s+date|wide\s+rim|close\s+am|wide\s+am|type\s+i+|overdate|no\s+mint|with\s+ind\s+imp|without\s+ind\s+imp|old\s+head|jubilee\s+head|young\s+head|bun\s+head|veiled\s+head|victoria|edward\s+vii|george\s+v|george\s+vi|elizabeth\s+ii|charles\s+iii|error|doubled\s+die|cleaned|toned)\b""",
            RegexOption.IGNORE_CASE,
        )

    private val commemorativeKeywords =
        Regex(
            """\b(coronation|silver\s+jubilee|golden\s+jubilee|diamond\s+jubilee|platinum\s+jubilee|jubilee|centenary|bicentennial|tercentenary|anniversary|olympic|olympics|world\s+cup|wedding|d-day|normandy|memorial|peace|morgan|standing\s+liberty|mercury|buffalo|wheat|kennedy|lincoln|eisenhower|sacagawea|statehood|quarter\s+eagle|commemorative|expo|treaty|victory|independence|festival\s+of\s+britain)\b""",
            RegexOption.IGNORE_CASE,
        )

    private val mintmarkTokenRegex = Regex("""^(P|D|S|O|CC|W|M|A|B|C|E|F|G|H|J|K|L|MM|Kn|Heaton|Royal\s+Mint)$""")

    private data class DenominationExtraction(
        val faceValue: String? = null,
        val faceValueNum: Double? = null,
        val currency: String? = null,
        val impliedCountryCode: String? = null,
        val impliedCountryName: String? = null,
        val remaining: String,
    )

    override fun sanitize(raw: String): SanitizedIntakeDraft {
        val original = raw.trim()
        if (original.isEmpty()) return SanitizedIntakeDraft(rawInput = "")

        val warnings = mutableListOf<String>()
        val normalized = original.replace(Regex("""[;|]+"""), " ").trim()
        val catalog = IntakeSanitizerHelpers.extractCatalogCode(normalized)
        val (conditionCode, afterGrade) = extractConditionGrade(catalog.remaining)
        val (countryCode0, countryName0, afterCountry) = IntakeSanitizerHelpers.extractCountry(afterGrade)
        val yearRes = IntakeSanitizerHelpers.extractYear(afterCountry)

        var countryCode = countryCode0 ?: yearRes.inferredCountry?.first
        var countryName = countryName0 ?: yearRes.inferredCountry?.second

        val denom = extractDenomination(yearRes.remaining, countryCode)
        if (countryCode == null && denom.impliedCountryCode != null) {
            countryCode = denom.impliedCountryCode
            countryName = denom.impliedCountryName
        }

        val residualCleaned =
            denom.remaining
                .replace(Regex("""^[,\-/:.\s]+|[,\-/:.\s]+$"""), "")
                .let { with(IntakeSanitizerHelpers) { it.collapseSpaces() } }

        val (rawTitle, additionalText) = classifyResiduals(residualCleaned)
        val title = rawTitle?.takeUnless { isRedundantTitle(it, countryName, yearRes.issueYear, denom.faceValue) }

        if (isMissingCoreCoinFields(denom.faceValue, yearRes.issueYear, catalog.code, original.length)) {
            warnings.add("Could not identify face value or issue year")
        }

        return SanitizedIntakeDraft(
            rawInput = original,
            countryCode = countryCode,
            countryName = countryName,
            issueYear = yearRes.issueYear,
            yearDisplay = yearRes.yearDisplay,
            faceValue = denom.faceValue,
            faceValueNum = denom.faceValueNum,
            currency = denom.currency,
            title = title,
            additionalText = additionalText,
            catalogNumber = catalog.code,
            catalogPublisher = catalog.publisher,
            conditionCode = conditionCode,
            residualText = residualCleaned.takeIf { it.isNotEmpty() },
            warnings = warnings,
        )
    }

    private fun extractConditionGrade(text: String): Pair<String?, String> {
        val match = gradeRegex.find(text) ?: return null to text
        val code = match.groupValues[1].trim().replace(Regex("""\s+"""), "").uppercase()
        val remaining = text.removeRange(match.range).let { with(IntakeSanitizerHelpers) { it.collapseSpaces() } }
        return code to remaining
    }

    private fun extractDenomination(
        text: String,
        countryCode: String?,
    ): DenominationExtraction {
        tryExtractBritishRule(text, countryCode)?.let { return it }
        tryExtractNumericWorldUnit(text)?.let { return it }
        tryExtractSymbolCurrency(text)?.let { return it }
        return DenominationExtraction(remaining = text)
    }

    private fun tryExtractBritishRule(
        text: String,
        countryCode: String?,
    ): DenominationExtraction? {
        val explicitPreDecimalLabels = setOf("Half Crown", "Florin", "Sixpence", "3d", "1/2d", "1/4d", "Sovereign", "Half Sovereign")
        for (rule in britishRules) {
            val applies = countryCode == null || countryCode == "GB" || rule.unitLabel in explicitPreDecimalLabels
            if (!applies) continue
            val match = rule.regex.find(text) ?: continue
            val remaining = text.removeRange(match.range).let { with(IntakeSanitizerHelpers) { it.collapseSpaces() } }
            return DenominationExtraction(
                faceValue = rule.fixedFaceValue ?: rule.unitLabel,
                faceValueNum = rule.fixedNum,
                currency = rule.currency,
                impliedCountryCode = rule.impliedCountry?.first,
                impliedCountryName = rule.impliedCountry?.second,
                remaining = remaining,
            )
        }
        return null
    }

    private fun tryExtractNumericWorldUnit(text: String): DenominationExtraction? {
        val match = numericCurrencyRegex.find(text) ?: return null
        val rawNum = match.groupValues[1]
        val rawUnit = match.groupValues[2].lowercase()
        val num = IntakeSanitizerHelpers.parseNumericAmount(rawNum) ?: return null
        val pair = worldCurrencyUnits[rawUnit] ?: return null

        val unitStr = if (num == 1.0) pair.first else pair.second
        val displayNum = formatFractionDisplayNum(rawNum, num)
        val remaining = text.removeRange(match.range).let { with(IntakeSanitizerHelpers) { it.collapseSpaces() } }
        return DenominationExtraction(
            faceValue = "$displayNum $unitStr",
            faceValueNum = num,
            currency = pair.first,
            remaining = remaining,
        )
    }

    private fun formatFractionDisplayNum(
        rawNum: String,
        num: Double,
    ): String =
        when {
            rawNum == "½" -> "1/2"
            rawNum == "¼" -> "1/4"
            rawNum == "¾" -> "3/4"
            num % 1.0 == 0.0 -> num.toLong().toString()
            else -> rawNum
        }

    private fun tryExtractSymbolCurrency(text: String): DenominationExtraction? {
        val match = symbolCurrencyRegex.find(text) ?: return null
        val remaining = text.removeRange(match.range).let { with(IntakeSanitizerHelpers) { it.collapseSpaces() } }
        if (match.groupValues[1].isNotEmpty()) {
            val sym = match.groupValues[1]
            val numStr = match.groupValues[2]
            val num = numStr.toDoubleOrNull() ?: return null
            val currency =
                when (sym) {
                    "£" -> "Pound"
                    "$" -> "Dollar"
                    "€" -> "Euro"
                    "¥" -> "Yen"
                    else -> null
                }
            return DenominationExtraction("$sym$numStr", num, currency, remaining = remaining)
        }
        if (match.groupValues[3].isNotEmpty()) {
            val numStr = match.groupValues[3]
            val sym = match.groupValues[4].lowercase()
            val num = numStr.toDoubleOrNull() ?: return null
            val faceValue = if (sym == "¢") "$numStr Cents" else "${numStr}p"
            val currency = if (sym == "¢") "Cent" else "Pound Sterling"
            return DenominationExtraction(faceValue, num, currency, remaining = remaining)
        }
        return null
    }

    private fun classifyResiduals(residualCleaned: String): Pair<String?, String?> {
        if (residualCleaned.isEmpty()) return null to null

        val varietyParts = mutableListOf<String>()
        varietyKeywords.findAll(residualCleaned).forEach { varietyParts.add(it.value.trim()) }

        val remainingForTitle =
            varietyKeywords.replace(residualCleaned, " ")
                .replace(Regex("""[()]+"""), " ")
                .let { with(IntakeSanitizerHelpers) { it.collapseSpaces() } }

        val titleTokens = mutableListOf<String>()
        for (tok in remainingForTitle.split(" ").filter { it.isNotBlank() }) {
            val cleanTok = tok.trim(',', '.', '-', '/')
            if (cleanTok.isEmpty()) continue
            if (mintmarkTokenRegex.matches(cleanTok)) {
                varietyParts.add(cleanTok)
            } else {
                titleTokens.add(tok)
            }
        }

        val candidateTitle =
            titleTokens.joinToString(" ")
                .replace(Regex("""^[,\-/:.\s]+|[,\-/:.\s]+$"""), "")
                .let { with(IntakeSanitizerHelpers) { it.collapseSpaces() } }

        var title: String? = null
        if (candidateTitle.isNotEmpty()) {
            val hasCommem = commemorativeKeywords.containsMatchIn(candidateTitle)
            if (hasCommem || titleTokens.size >= 2) {
                title = candidateTitle
            } else {
                varietyParts.add(candidateTitle)
            }
        }

        val additionalText = varietyParts.distinct().joinToString(", ").takeIf { it.isNotEmpty() }
        return title to additionalText
    }

    private fun isMissingCoreCoinFields(
        faceValue: String?,
        issueYear: Long?,
        catalogCode: String?,
        rawLength: Int,
    ): Boolean = faceValue == null && issueYear == null && catalogCode == null && rawLength >= 3

    private fun isRedundantTitle(
        candidate: String,
        countryName: String?,
        issueYear: Long?,
        faceValue: String?,
    ): Boolean {
        var stripped = candidate.lowercase()
        countryName?.lowercase()?.let { stripped = stripped.replace(it, "") }
        issueYear?.toString()?.let { stripped = stripped.replace(it, "") }
        faceValue?.lowercase()?.let { stripped = stripped.replace(it, "") }
        return stripped.replace(Regex("""[\s,.\-/]+"""), "").isEmpty()
    }
}

/**
 * Stamp/philatelic rapid-intake sanitizer preserving face values (`5p`, `10c`, `1 Fr`),
 * Mi/Sc/SG/Yt catalog codes, philatelic gum grades (`MNH`, `MH`, `MLH`, `Used`, `CTO`), and subjects.
 */
class StampIntakeSanitizer : IntakeSanitizer {
    private val stampGradeRegex =
        Regex("""(?:^|[\s,/|])(MNH|MH|MLH|MVLH|Mint\s+NH|CTO|Used|OG|NG)(?=$|[\s,/|])""", RegexOption.IGNORE_CASE)

    private val stampFaceRegex =
        Regex("""\b(\d+(?:\.\d+)?|½|¼)\s*(p|d|c|ct|cts|pf|fr|f|kr|r|s)\b""", RegexOption.IGNORE_CASE)

    override fun sanitize(raw: String): SanitizedIntakeDraft {
        val original = raw.trim()
        if (original.isEmpty()) return SanitizedIntakeDraft(rawInput = "")

        var working = original.replace(Regex("""[;|]+"""), " ").trim()

        val catalog = IntakeSanitizerHelpers.extractCatalogCode(working)
        working = catalog.remaining

        var conditionCode: String? = null
        stampGradeRegex.find(working)?.let { gm ->
            conditionCode = gm.groupValues[1].trim().uppercase()
            working = working.removeRange(gm.range).let { with(IntakeSanitizerHelpers) { it.collapseSpaces() } }
        }

        val (countryCode, countryName, afterCountry) = IntakeSanitizerHelpers.extractCountry(working)
        working = afterCountry

        val yearRes = IntakeSanitizerHelpers.extractYear(working)
        working = yearRes.remaining

        var faceValue: String? = null
        var faceValueNum: Double? = null
        stampFaceRegex.find(working)?.let { m ->
            val numStr = m.groupValues[1]
            val unit = m.groupValues[2]
            faceValue = "$numStr$unit"
            faceValueNum = IntakeSanitizerHelpers.parseNumericAmount(numStr)
            working = working.removeRange(m.range).let { with(IntakeSanitizerHelpers) { it.collapseSpaces() } }
        }

        val residual =
            working.replace(Regex("""^[,\-/:.\s]+|[,\-/:.\s]+$"""), "")
                .let { with(IntakeSanitizerHelpers) { it.collapseSpaces() } }

        return SanitizedIntakeDraft(
            rawInput = original,
            countryCode = countryCode,
            countryName = countryName,
            issueYear = yearRes.issueYear,
            yearDisplay = yearRes.yearDisplay,
            faceValue = faceValue,
            faceValueNum = faceValueNum,
            title = residual.takeIf { it.isNotEmpty() },
            catalogNumber = catalog.code,
            catalogPublisher = catalog.publisher,
            conditionCode = conditionCode,
            residualText = residual.takeIf { it.isNotEmpty() },
        )
    }
}

/**
 * General fallback intake sanitizer for banknotes, medals, tokens, and custom categories.
 */
class GeneralIntakeSanitizer : IntakeSanitizer {
    private val generalGradeRegex =
        Regex("""(?:^|[\s,/|])(UNC|AU|XF|EF|VF|VG|F|G|New|Mint|Used|Damaged)(?=$|[\s,/|])""", RegexOption.IGNORE_CASE)

    override fun sanitize(raw: String): SanitizedIntakeDraft {
        val original = raw.trim()
        if (original.isEmpty()) return SanitizedIntakeDraft(rawInput = "")

        var working = original.replace(Regex("""[;|]+"""), " ").trim()
        val catalog = IntakeSanitizerHelpers.extractCatalogCode(working)
        working = catalog.remaining

        var conditionCode: String? = null
        generalGradeRegex.find(working)?.let { gm ->
            conditionCode = gm.groupValues[1].trim().uppercase()
            working = working.removeRange(gm.range).let { with(IntakeSanitizerHelpers) { it.collapseSpaces() } }
        }

        val (countryCode, countryName, afterCountry) = IntakeSanitizerHelpers.extractCountry(working)
        working = afterCountry

        val yearRes = IntakeSanitizerHelpers.extractYear(working)
        working = yearRes.remaining

        val residual =
            working.replace(Regex("""^[,\-/:.\s]+|[,\-/:.\s]+$"""), "")
                .let { with(IntakeSanitizerHelpers) { it.collapseSpaces() } }

        return SanitizedIntakeDraft(
            rawInput = original,
            countryCode = countryCode,
            countryName = countryName,
            issueYear = yearRes.issueYear,
            yearDisplay = yearRes.yearDisplay,
            title = residual.takeIf { it.isNotEmpty() },
            catalogNumber = catalog.code,
            catalogPublisher = catalog.publisher,
            conditionCode = conditionCode,
            residualText = residual.takeIf { it.isNotEmpty() },
        )
    }
}

/**
 * Selects the appropriate [IntakeSanitizer] implementation based on category code or name.
 */
object IntakeSanitizerRegistry {
    private val coinSanitizer = CoinIntakeSanitizer()
    private val stampSanitizer = StampIntakeSanitizer()
    private val generalSanitizer = GeneralIntakeSanitizer()

    /**
     * Returns a category-appropriate [IntakeSanitizer].
     */
    fun forCategory(categoryCodeOrName: String?): IntakeSanitizer {
        val norm = categoryCodeOrName?.trim()?.lowercase().orEmpty()
        return when {
            norm.contains("coin") || norm == "numismatics" -> coinSanitizer
            norm.contains("stamp") || norm == "philately" -> stampSanitizer
            else -> generalSanitizer
        }
    }
}
