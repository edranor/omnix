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

package org.edranor.omnix.feature.valuation.domain

/**
 * Pure domain resolver mapping condition grades and third-party slab certifications
 * to canonical discrete market states and matching certified comp grade labels.
 */
object MarketStateResolver {
    private val CONDITION_TOKEN_SPLIT_REGEX = Regex("[\\s\\-_,/()]+")
    private val GRADE_NORMALIZE_REGEX = Regex("[\\s\\-_.]+")
    private val SLAB_GRADING_SERVICES =
        setOf("pcgs", "ngc", "pmg", "anacs", "icg", "psa", "bgs", "cgc", "sgc", "cac")
    private val PHILATELIC_STATES =
        setOf("used", "cto", "mint_no_gum", "mint_hinged", "mint_unhinged", "on_cover")

    /**
     * Resolves a specimen's canonical discrete market state:
     * 1. Uses [explicitMarketState] when configured on the condition grade.
     * 2. If [certService] is a recognized third-party slab grading service (`PCGS`, `NGC`, `PMG`,
     *    `ANACS`, `ICG`, `PSA`, `BGS`, `CGC`, `SGC`, `CAC`) and the condition does not indicate a
     *    philatelic stamp state (`used`, `mint_unhinged`, `mint_hinged`, etc.), resolves to `graded_ms_pf`.
     * 3. Falls back to [inferMarketStateFromCondition] using [conditionCode] and optional [conditionDescription].
     */
    fun resolveMarketState(
        explicitMarketState: String? = null,
        conditionCode: String? = null,
        conditionDescription: String? = null,
        certService: String? = null,
        certGrade: String? = null,
    ): String? {
        val explicit = explicitMarketState?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        if (explicit != null) return explicit
        val inferred = inferMarketStateFromCondition(conditionCode, conditionDescription)
        if (isSlabGradingService(certService) && inferred !in PHILATELIC_STATES) {
            return "graded_ms_pf"
        }
        if (inferred != null) return inferred
        if (!certGrade.isNullOrBlank()) {
            return inferMarketStateFromCondition(certGrade, null)
        }
        return null
    }

    /** Returns `true` when [certService] matches a recognized third-party slab grading service. */
    fun isSlabGradingService(certService: String?): Boolean = extractSlabServiceTokens(certService).isNotEmpty()

    /**
     * Formats a concise certified grade label (e.g., `"PCGS MS-65"`) without duplicating the
     * service prefix when [certGrade] already starts with [certService] or its slab token.
     */
    fun formatCertifiedGradeLabel(
        certService: String?,
        certGrade: String?,
    ): String? {
        val cleanGrade = certGrade?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val cleanService = certService?.trim()?.takeIf { it.isNotEmpty() } ?: return cleanGrade
        val lowerGrade = cleanGrade.lowercase()
        val lowerService = cleanService.lowercase()
        if (lowerGrade.startsWith(lowerService)) return cleanGrade
        val serviceTokens = extractSlabServiceTokens(cleanService)
        if (serviceTokens.any { lowerGrade.startsWith(it) }) return cleanGrade
        return "$cleanService $cleanGrade"
    }

    /**
     * Returns `true` when a logged comp's [compGradeLabel] matches a specimen's [certGrade]
     * (normalizing spacing/punctuation such as `MS-65` vs `MS 65` vs `MS65`) and does not
     * contradict [certService] with a different slabbing company.
     */
    fun matchesCertifiedGrade(
        compGradeLabel: String?,
        certGrade: String,
        certService: String? = null,
    ): Boolean {
        val labelRaw = compGradeLabel?.trim()?.takeIf { it.isNotEmpty() } ?: return false
        val targetService = certService?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        val targetServiceTokens = extractSlabServiceTokens(certService)
        val strippedGrade = stripLeadingServicePrefix(certGrade, targetService, targetServiceTokens)
        val normCertGrade = normalizeGradeToken(strippedGrade).ifEmpty { normalizeGradeToken(certGrade) }
        if (normCertGrade.isEmpty()) return false
        val normLabel = normalizeGradeToken(labelRaw)

        if (targetService != null) {
            val mentionedServices = extractSlabServiceTokens(labelRaw)
            val allowedServices = targetServiceTokens.ifEmpty { setOf(targetService) }
            if (mentionedServices.isNotEmpty() && mentionedServices.none { it in allowedServices }) {
                return false
            }
        }

        val idx = normLabel.indexOf(normCertGrade)
        if (idx < 0) return false
        val endIdx = idx + normCertGrade.length
        if (idx > 0 && normCertGrade.first().isDigit() && normLabel[idx - 1].isDigit()) return false
        if (endIdx < normLabel.length && normCertGrade.last().isDigit() && normLabel[endIdx].isDigit()) {
            return false
        }
        return true
    }

    /**
     * Maps a specimen's condition code/description to a canonical discrete market state when possible.
     * Checks exact matches first, then token/phrase matches on [conditionCode] and [conditionDescription].
     */
    fun inferMarketStateFromCondition(
        conditionCode: String?,
        conditionDescription: String? = null,
    ): String? {
        if (!conditionCode.isNullOrBlank()) {
            val lower = conditionCode.trim().lowercase()
            matchExactConditionCode(lower)?.let { return it }
            matchConditionTokensOrPhrases(lower)?.let { return it }
        }
        if (!conditionDescription.isNullOrBlank()) {
            matchConditionTokensOrPhrases(conditionDescription.trim().lowercase())?.let { return it }
        }
        return null
    }

    private fun extractSlabServiceTokens(raw: String?): Set<String> {
        val norm = raw?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return emptySet()
        return norm
            .split(CONDITION_TOKEN_SPLIT_REGEX)
            .filter { it in SLAB_GRADING_SERVICES }
            .toSet()
    }

    private fun stripLeadingServicePrefix(
        certGrade: String,
        targetService: String?,
        targetServiceTokens: Set<String>,
    ): String {
        val trimmed = certGrade.trim()
        val lower = trimmed.lowercase()
        if (targetService != null && lower.startsWith(targetService)) {
            return trimmed.drop(targetService.length).trim()
        }
        val matchingToken = targetServiceTokens.firstOrNull { lower.startsWith(it) }
        return if (matchingToken != null) trimmed.drop(matchingToken.length).trim() else trimmed
    }

    private fun normalizeGradeToken(raw: String): String = raw.trim().lowercase().replace(GRADE_NORMALIZE_REGEX, "")

    private fun matchExactConditionCode(lower: String): String? =
        when {
            lower in setOf("mnh", "um", "u/m", "mint never hinged", "mint unhinged", "n.h.", "postfrisch", "**") -> "mint_unhinged"
            lower in setOf("mh", "mlh", "vlh", "mint hinged", "mint lightly hinged", "mint", "*") -> "mint_hinged"
            lower in setOf("mng", "mint no gum", "ng") -> "mint_no_gum"
            lower == "cto" -> "cto"
            lower == "fdc" -> "on_cover"
            lower in setOf("u", "fu", "vfu", "gu", "used") -> "used"
            lower in setOf("unc", "bu", "ms", "pf", "proof") -> "unc_raw"
            lower in setOf("xf", "ef", "au") -> "xf_au"
            lower in setOf("f", "vf", "fine", "very fine") -> "f_vf"
            lower in setOf("p", "g", "vg", "poor", "good", "very good") -> "g_vg"
            else -> null
        }

    @Suppress("CyclomaticComplexMethod")
    private fun matchConditionTokensOrPhrases(lower: String): String? {
        val tokens = lower.split(CONDITION_TOKEN_SPLIT_REGEX).filter { it.isNotEmpty() }.toSet()
        return when {
            "mnh" in tokens ||
                "um" in tokens ||
                "u/m" in lower ||
                "n.h." in lower ||
                "never hinged" in lower ||
                "unhinged" in lower ||
                "postfrisch" in tokens ||
                "**" in lower -> "mint_unhinged"
            "mng" in tokens || "no gum" in lower || "without gum" in lower || "ng" in tokens -> "mint_no_gum"
            "mh" in tokens || "mlh" in tokens || "vlh" in tokens || "hinged" in lower -> "mint_hinged"
            "cto" in tokens -> "cto"
            "cover" in lower || "fdc" in tokens -> "on_cover"
            "used" in tokens || "fu" in tokens || "vfu" in tokens || "gu" in tokens || "cancelled" in tokens || "canceled" in tokens -> "used"
            tokens.any { it in SLAB_GRADING_SERVICES } -> "graded_ms_pf"
            "unc" in tokens ||
                "uncirculated" in tokens ||
                "bu" in tokens ||
                "proof" in tokens ||
                "pf" in tokens ||
                "ms" in tokens ||
                tokens.any { it.startsWith("ms") && it.drop(2).toIntOrNull() != null } ||
                tokens.any { (it.startsWith("pf") || it.startsWith("pr")) && it.drop(2).toIntOrNull() != null } -> "unc_raw"
            "xf" in tokens || "ef" in tokens || "au" in tokens || "extremely fine" in lower || "about uncirculated" in lower -> "xf_au"
            "vf" in tokens || "very fine" in lower || "fine" in tokens -> "f_vf"
            "vg" in tokens || "very good" in lower || "good" in tokens || "poor" in tokens -> "g_vg"
            "mint" in tokens -> "mint_hinged"
            else -> null
        }
    }
}
