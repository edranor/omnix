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

package org.edranor.omnix.feature.catalog.domain

/**
 * Normalizes and formats collectible face values across catalogs, sets, and reports.
 *
 * Implements standard British pre-decimal denomination formatting:
 * - Pence only: 1d, 2d, 6d, ½d
 * - Shillings and pence: 2/6, 1/2, 10/6 (normalizing Colnect apostrophes and erroneous 's' suffixes)
 * - Whole shillings: 10/-, 1/-, 2/- (solidus and dash representing zero pence)
 * - Pounds: £1, £5, £1/10/-
 */
object FaceValueFormatter {
    private val APOSTROPHE_REGEX = Regex("['’‘´]")

    // Matches fractional pence like 1/2d, 1 1/2d, 2 1/2d, 1/4d, 3/4d
    private val FRACTIONAL_PENCE_REGEX = Regex("""^(\d+\s+)?([13]/[24])d$""", RegexOption.IGNORE_CASE)

    // Matches shillings & pence like 2/6, 2/6s, 2/6d, 10/6, 5/7½
    private val SHILLING_PENCE_REGEX = Regex("""^£?(\d+)/(\d+(?:[½¼¾]|\.\d+|/\d+)?)([sSdD]?)$""")

    // Matches whole shillings ending with a dash, e.g. 2/-, 10/-
    private val SHILLING_EVEN_DASH_REGEX = Regex("""^£?(\d+)/-$""")

    // Matches whole shillings with suffix s, e.g. 2s, 10s
    private val WHOLE_SHILLING_REGEX = Regex("""^(\d+)[sS]$""")

    /**
     * Returns true when the given denomination symbol, name, or display name represents shillings.
     */
    fun isShillingDenomination(
        denominationSymbol: String?,
        denominationName: String? = null,
        denominationDisplayName: String? = null,
    ): Boolean =
        denominationSymbol?.trim()?.equals("s", ignoreCase = true) == true ||
            denominationName?.contains("shilling", ignoreCase = true) == true ||
            denominationDisplayName?.contains("shilling", ignoreCase = true) == true

    /**
     * Returns true when [faceValue] matches pre-decimal shilling/pence notation (e.g. "1/6", "2'6", "2/6s").
     */
    fun isShillingPenceNotation(faceValue: String?): Boolean {
        if (faceValue.isNullOrBlank()) return false
        val normalized = faceValue.trim().replace(APOSTROPHE_REGEX, "/")
        return SHILLING_PENCE_REGEX.matches(normalized)
    }

    private val PRE_DECIMAL_DENOM_NAME_REGEX =
        Regex(
            """^(?:Sixpence|Threepence|Penny|Pennies|Halfpenny|Farthing|Shilling|Florin|Crown|Double Florin|Groat|Fourpence)$""",
            RegexOption.IGNORE_CASE,
        )

    private val GB_INSCRIPTIONS: Map<String, String> =
        mapOf(
            "¼ farthing" to "Quarter Farthing",
            "1/4 farthing" to "Quarter Farthing",
            "quarter farthing" to "Quarter Farthing",
            "⅓ farthing" to "Third Farthing",
            "1/3 farthing" to "Third Farthing",
            "third farthing" to "Third Farthing",
            "½ farthing" to "Half Farthing",
            "1/2 farthing" to "Half Farthing",
            "half farthing" to "Half Farthing",
            "1 farthing" to "One Farthing",
            "farthing" to "One Farthing",
            "1/4d" to "One Farthing",
            "¼d" to "One Farthing",
            "1/10d" to "One Tenth Penny",
            "one tenth penny" to "One Tenth Penny",
            "½d" to "Half Penny",
            "1/2d" to "Half Penny",
            "halfpenny" to "Half Penny",
            "half penny" to "Half Penny",
            "1d" to "One Penny",
            "penny" to "One Penny",
            "2d" to "Twopence",
            "twopence" to "Twopence",
            "3d" to "Threepence",
            "threepence" to "Threepence",
            "4d" to "Fourpence",
            "fourpence" to "Fourpence",
            "groat" to "Fourpence",
            "6d" to "Sixpence",
            "sixpence" to "Sixpence",
            "¼ crown" to "Quarter Crown",
            "1/4 crown" to "Quarter Crown",
            "quarter crown" to "Quarter Crown",
            "1/-" to "One Shilling",
            "1 shilling" to "One Shilling",
            "shilling" to "One Shilling",
            "2/-" to "Two Shillings",
            "2 shillings" to "Two Shillings",
            "two shillings" to "Two Shillings",
            "florin" to "Two Shillings",
            "2/6" to "Half Crown",
            "half crown" to "Half Crown",
            "4/-" to "Double Florin",
            "double florin" to "Double Florin",
            "5/-" to "Five Shillings",
            "5 shillings" to "Five Shillings",
            "five shillings" to "Five Shillings",
            "crown" to "Five Shillings",
            "1 crown" to "Five Shillings",
            "10/-" to "Half Sovereign",
            "half sovereign" to "Half Sovereign",
            "½p" to "Half Penny",
            "1/2p" to "Half Penny",
            "1p" to "One Penny",
            "2p" to "Two Pence",
            "5p" to "Five Pence",
            "10p" to "Ten Pence",
            "20p" to "Twenty Pence",
            "25p" to "Twenty Five Pence",
            "50p" to "Fifty Pence",
            "£1" to "One Pound",
            "1 pound" to "One Pound",
            "one pound" to "One Pound",
            "£2" to "Two Pounds",
            "2 pounds" to "Two Pounds",
            "two pounds" to "Two Pounds",
            "£5" to "Five Pounds",
            "5 pounds" to "Five Pounds",
            "five pounds" to "Five Pounds",
        )

    /**
     * Resolves a human-readable face value inscription (e.g., expanding British pre-decimal/decimal
     * shorthand such as "1/-" -> "One Shilling", "2/6" -> "Half Crown", "1d" -> "One Penny",
     * or returning the formatted face value such as "10 Baht" for world coins).
     */
    fun formatFaceValueInscription(
        faceValue: String?,
        denominationName: String? = null,
        denominationDisplayName: String? = null,
        denominationSymbol: String? = null,
        denominationIsSymbolPrefix: Boolean = false,
        details: Map<String, String> = emptyMap(),
    ): String? {
        val rawFv = faceValue?.trim().orEmpty()
        val rawDenom = (denominationDisplayName?.takeIf { it.isNotBlank() } ?: denominationName)?.trim().orEmpty()

        if (rawFv.isEmpty() && rawDenom.isEmpty()) return null

        if (rawDenom.equals("Sovereign", ignoreCase = true)) {
            return "Sovereign"
        }

        if (rawFv.isNotEmpty()) {
            GB_INSCRIPTIONS[rawFv.lowercase()]?.let { return it }
        }
        if (rawDenom.isNotEmpty()) {
            GB_INSCRIPTIONS[rawDenom.lowercase()]?.let { return it }
        }

        val displayFv =
            formatDisplayFaceValue(
                faceValue = faceValue,
                denominationSymbol = denominationSymbol,
                denominationIsSymbolPrefix = denominationIsSymbolPrefix,
                denominationDisplayName = denominationDisplayName,
                denominationName = denominationName,
                details = details,
            )
        return displayFv.takeIf { it.isNotBlank() && !it.equals("Unknown", ignoreCase = true) }
    }

    fun formatDisplayFaceValue(
        faceValue: String?,
        denominationSymbol: String?,
        denominationIsSymbolPrefix: Boolean,
        denominationDisplayName: String? = null,
        denominationName: String? = null,
        details: Map<String, String> = emptyMap(),
    ): String {
        val fv = faceValue?.trim() ?: ""
        val hasExplicitPrefix = details.containsKey("_override_currency_prefix")
        val hasExplicitSuffix = details.containsKey("_override_currency_suffix")

        val explicitPrefix = details["_override_currency_prefix"] ?: ""
        val explicitSuffix = details["_override_currency_suffix"] ?: ""

        val sym = denominationSymbol?.trim() ?: denominationDisplayName?.trim() ?: denominationName?.trim() ?: ""
        val isShilling = isShillingDenomination(denominationSymbol, denominationName, denominationDisplayName)

        val isPenny =
            denominationSymbol?.trim()?.equals("d", ignoreCase = true) == true ||
                denominationName?.contains("penn", ignoreCase = true) == true ||
                denominationName?.contains("pence", ignoreCase = true) == true ||
                denominationDisplayName?.contains("penn", ignoreCase = true) == true ||
                denominationDisplayName?.contains("pence", ignoreCase = true) == true

        // Explicit overrides take highest precedence if specified
        if (hasExplicitPrefix || hasExplicitSuffix) {
            val clean = fv.replace(APOSTROPHE_REGEX, "/")
            val formattedPrefix = if (explicitPrefix.isNotBlank() && clean.startsWith(explicitPrefix)) "" else explicitPrefix
            val formattedSuffix = if (explicitSuffix.isNotBlank() && clean.endsWith(explicitSuffix)) "" else explicitSuffix
            return "$formattedPrefix$clean$formattedSuffix"
        }

        if (fv.isBlank()) {
            return sym.ifBlank { "Unknown" }
        }

        // Fractional pence like 1/2d, 2 1/2d, 1/4d, 3/4d
        if (FRACTIONAL_PENCE_REGEX.matches(fv)) {
            return fv
        }

        // Normalize irregular apostrophe notation (e.g. 2'6 -> 2/6, 2'6s -> 2/6)
        var cleanFv = fv.replace(APOSTROPHE_REGEX, "/")

        // British pre-decimal convention: 1d | 2/6 | 10/- | £1
        // 1. Shillings and pence: e.g. 2/6, 2'6, 2/6s, 2/6d, 10/6
        if (cleanFv == "1/2" && isPenny) {
            return "1/2d"
        }

        val shillingPenceMatch = SHILLING_PENCE_REGEX.matchEntire(cleanFv)
        if (shillingPenceMatch != null) {
            val shillings = shillingPenceMatch.groupValues[1]
            val pence = shillingPenceMatch.groupValues[2]
            val suffix = shillingPenceMatch.groupValues[3]

            if (isPenny && suffix.equals("d", ignoreCase = true)) {
                return "$shillings/${pence}d"
            }
            if (isPenny && !isShilling && suffix.isEmpty() && denominationSymbol == "d") {
                return "$shillings/${pence}d"
            }
            // For British shilling denomination or general pre-decimal notation,
            // shillings and pence is cleanly formatted as "2/6" without suffix
            return "$shillings/$pence"
        }

        // 2. Whole shillings: 10/-, 1/-, 2/-
        if (SHILLING_EVEN_DASH_REGEX.matches(cleanFv)) {
            return cleanFv
        }
        if (isShilling) {
            val wholeSMatch = Regex("""^(\d+)[sS]?$""").matchEntire(cleanFv)
            if (wholeSMatch != null) {
                return "${wholeSMatch.groupValues[1]}/-"
            }
        } else {
            val wholeSMatch =
                WHOLE_SHILLING_REGEX.matchEntire(cleanFv)
            if (wholeSMatch != null) {
                return "${wholeSMatch.groupValues[1]}/-"
            }
        }

        // 3. Pence: 1d, 2d, 6d
        if (isPenny) {
            if (cleanFv.endsWith("d", ignoreCase = true)) {
                return cleanFv
            }
            return "${cleanFv}d"
        }

        // 3b. Already-prefixed currency values (e.g. £1, £5, $1, €2) should not have a conflicting
        // denomination symbol appended or prepended (e.g. "£1" + "sovereign" -> "£1", not "£1sovereign").
        if (cleanFv.firstOrNull() in setOf('£', '$', '€', '¥')) {
            return cleanFv
        }

        // 4. General denomination symbol formatting
        val s = denominationSymbol?.trim()
        if (!s.isNullOrBlank()) {
            if (cleanFv.any { it.isLetter() } && !cleanFv.equals(s, ignoreCase = true)) {
                return cleanFv
            }
            return if (denominationIsSymbolPrefix) {
                if (cleanFv.startsWith(s)) cleanFv else "$s$cleanFv"
            } else {
                if (cleanFv.endsWith(s, ignoreCase = true)) cleanFv else "$cleanFv$s"
            }
        }

        if (sym.isNotBlank()) {
            if (PRE_DECIMAL_DENOM_NAME_REGEX.matches(sym) && (cleanFv.endsWith("d", ignoreCase = true) || cleanFv.contains("/"))) {
                return cleanFv
            }
            return if (
                cleanFv.startsWith(sym, ignoreCase = true) ||
                cleanFv.endsWith(sym, ignoreCase = true) ||
                cleanFv.any { it.isLetter() }
            ) {
                cleanFv
            } else {
                "$cleanFv $sym".trim()
            }
        }

        return cleanFv
    }

    /**
     * Parses a raw or formatted face value string into its numeric face value multiplier,
     * correctly handling British pre-decimal (£ s. d.) denominations and fractional values.
     *
     * E.g.
     * - "2/6" under British shilling (baseMultiplier = 12.0) -> 30.0
     * - "10/-" under British shilling -> 120.0
     * - "1/2d" under British penny (baseMultiplier = 1.0) -> 0.5
     * - "£1" under British pound (baseMultiplier = 240.0) -> 240.0
     * - "5" under general denomination (baseMultiplier = 1.0) -> 5.0
     */
    fun parseFaceValueNum(
        faceValue: String?,
        denominationSymbol: String?,
        denominationDisplayName: String? = null,
        denominationName: String? = null,
        baseMultiplier: Double = 1.0,
    ): Double? {
        if (faceValue.isNullOrBlank()) return null
        val clean = faceValue.trim().replace(APOSTROPHE_REGEX, "/")

        val isShilling =
            isShillingDenomination(denominationSymbol, denominationName, denominationDisplayName) ||
                baseMultiplier == 12.0

        val isPenny =
            denominationSymbol?.trim()?.equals("d", ignoreCase = true) == true ||
                denominationName?.contains("penn", ignoreCase = true) == true ||
                denominationName?.contains("pence", ignoreCase = true) == true ||
                denominationDisplayName?.contains("penn", ignoreCase = true) == true ||
                denominationDisplayName?.contains("pence", ignoreCase = true) == true

        // 1. Whole shillings with dash (e.g. 10/-, 2/-)
        val dashMatch = SHILLING_EVEN_DASH_REGEX.matchEntire(clean)
        if (dashMatch != null) {
            val shillings = dashMatch.groupValues[1].toDoubleOrNull() ?: return null
            val mult = if (isShilling) baseMultiplier else 12.0
            return shillings * mult
        }

        // 2. Whole shillings with 's' suffix (e.g. 10s, 2s)
        val sMatch = WHOLE_SHILLING_REGEX.matchEntire(clean)
        if (sMatch != null) {
            val shillings = sMatch.groupValues[1].toDoubleOrNull() ?: return null
            val mult = if (isShilling) baseMultiplier else 12.0
            return shillings * mult
        }

        // 3. Fractional pence like 1/2d, 1 1/2d, 2 1/2d, 1/4d, 3/4d
        if (FRACTIONAL_PENCE_REGEX.matches(clean)) {
            val numPart = clean.removeSuffix("d").removeSuffix("D").trim()
            val dbl = org.edranor.omnix.domain.utils.FractionalMath.parseToDouble(numPart) ?: return null
            val mult = if (isPenny) baseMultiplier else 1.0
            return dbl * mult
        }

        // 4. Shillings and pence: e.g. 2/6, 2'6, 2/6s, 2/6d, 10/6, 1/2 (when isShilling)
        val spMatch = SHILLING_PENCE_REGEX.matchEntire(clean)
        if (spMatch != null) {
            val shillingsStr = spMatch.groupValues[1]
            val penceStr = spMatch.groupValues[2]
            val suffix = spMatch.groupValues[3]

            // If it's a penny denomination and clean is "1/2" without 's', it's halfpenny (0.5), not 1s 2d
            if (isPenny && shillingsStr == "1" && penceStr == "2" && suffix.isEmpty()) {
                return 0.5 * baseMultiplier
            }

            // Treat as shillings & pence if under shilling denom, has explicit s/d suffix, or pence > 4
            // (since no stamp/coin fraction is 2/6, 3/6, 10/6, etc.)
            val isExplicitShillingOrPence =
                isShilling ||
                    suffix.isNotBlank() ||
                    (shillingsStr.toIntOrNull() != null && (penceStr.toDoubleOrNull() ?: 0.0) > 4.0)

            if (isExplicitShillingOrPence) {
                val shillings = shillingsStr.toDoubleOrNull() ?: return null
                val penceVal = org.edranor.omnix.domain.utils.FractionalMath.parseToDouble(penceStr) ?: return null
                return if (isShilling && baseMultiplier == 12.0) {
                    (shillings * 12.0) + penceVal
                } else if (isShilling) {
                    (shillings + (penceVal / 12.0)) * baseMultiplier
                } else {
                    (shillings * 12.0) + penceVal
                }
            }
        }

        // 5. Plain pence with 'd' suffix: e.g. "6d", "1d"
        if (clean.endsWith("d", ignoreCase = true)) {
            val numPart = clean.dropLast(1).trim()
            val dbl = org.edranor.omnix.domain.utils.FractionalMath.parseToDouble(numPart)
            if (dbl != null) {
                val mult = if (isPenny) baseMultiplier else 1.0
                return dbl * mult
            }
        }

        // 6. Pound with '£' prefix: e.g. "£1", "£5"
        if (clean.startsWith("£")) {
            val numPart = clean.removePrefix("£").trim()
            val dbl = org.edranor.omnix.domain.utils.FractionalMath.parseToDouble(numPart)
            if (dbl != null) {
                return dbl * baseMultiplier
            }
        }

        // 7. General fallback: parse double with FractionalMath and multiply by baseMultiplier
        val generalVal =
            org.edranor.omnix.domain.utils.FractionalMath.parseToDouble(clean)
                ?: org.edranor.omnix.domain.utils.FractionalMath.extractRawFaceValue(clean)?.let {
                    org.edranor.omnix.domain.utils.FractionalMath.parseToDouble(it)
                }
        return generalVal?.times(baseMultiplier)
    }
}
