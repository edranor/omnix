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

import kotlinx.serialization.builtins.ListSerializer
import org.edranor.omnix.core.serialization.AppJson
import org.edranor.omnix.domain.repository.SettingsRepository

/**
 * Structured query context extracted from a Reference or Inventory item for the Smart Comps Launcher.
 */
data class ResearchQueryContext(
    val categoryCode: String? = null,
    val countryName: String? = null,
    val issueYear: Int? = null,
    val title: String? = null,
    val catalogCode: String? = null,
    val faceValue: String? = null,
    val marketState: String? = null,
    val certService: String? = null,
    val certGrade: String? = null,
)

/**
 * Generates clean, pre-filtered marketplace research URLs ("Smart Comps Launcher")
 * without scraping or external API dependencies.
 */
object ResearchLinkBuilder {
    const val KEY_RESEARCH_LINK_TEMPLATES = "valuation_research_link_templates"

    val DEFAULT_TEMPLATES: List<ResearchLinkTemplate> =
        listOf(
            ResearchLinkTemplate(
                id = "ebay_sold",
                name = "eBay Sold",
                urlTemplate = "https://www.ebay.com/sch/i.html?_nkw={query}&LH_Sold=1&LH_Complete=1",
                categories = emptyList(),
            ),
            ResearchLinkTemplate(
                id = "hipstamp",
                name = "HipStamp",
                urlTemplate = "https://www.hipstamp.com/search?keywords={query}",
                categories = listOf("stamps", "postal_history", "covers"),
                negativeKeywords = emptyList(),
            ),
            ResearchLinkTemplate(
                id = "delcampe",
                name = "Delcampe",
                urlTemplate = "https://www.delcampe.net/en_GB/collectables/search?term={query}&is_searchable_in_descriptions=0",
                categories = emptyList(),
                negativeKeywords = emptyList(),
            ),
            ResearchLinkTemplate(
                id = "coinarchives",
                name = "CoinArchives",
                urlTemplate = "https://www.coinarchives.com/w/results.php?search={query}",
                categories = listOf("coins", "medals", "exonumia"),
                negativeKeywords = emptyList(),
            ),
            ResearchLinkTemplate(
                id = "heritage",
                name = "Heritage Auctions",
                urlTemplate = "https://www.ha.com/c/search-results.zx?Ntt={query}&ic4=ArchiveTab-071515",
                categories = listOf("coins", "banknotes", "stamps", "medals"),
                negativeKeywords = emptyList(),
            ),
            ResearchLinkTemplate(
                id = "numista",
                name = "Numista",
                urlTemplate = "https://en.numista.com/catalogue/index.php?r={query}",
                categories = listOf("coins", "banknotes", "exonumia"),
                negativeKeywords = emptyList(),
            ),
        )

    /** Encodes [templates] as JSON for persistence in app settings. */
    fun encodeTemplates(templates: List<ResearchLinkTemplate>): String =
        AppJson.encodeToString(ListSerializer(ResearchLinkTemplate.serializer()), templates)

    /** Decodes persisted templates JSON, falling back to [DEFAULT_TEMPLATES] when blank or invalid. */
    fun decodeTemplatesOrDefault(raw: String?): List<ResearchLinkTemplate> {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return DEFAULT_TEMPLATES
        return runCatching {
            AppJson.decodeFromString(ListSerializer(ResearchLinkTemplate.serializer()), trimmed)
        }.getOrNull()?.takeIf { it.isNotEmpty() } ?: DEFAULT_TEMPLATES
    }

    /** Loads the configured research link templates from [settingsRepository], falling back to [DEFAULT_TEMPLATES]. */
    fun loadTemplates(settingsRepository: SettingsRepository?): List<ResearchLinkTemplate> =
        decodeTemplatesOrDefault(settingsRepository?.getSetting(KEY_RESEARCH_LINK_TEMPLATES))

    /** Persists custom [templates] in [settingsRepository]. */
    fun saveTemplates(
        settingsRepository: SettingsRepository?,
        templates: List<ResearchLinkTemplate>,
    ) {
        settingsRepository?.upsertSetting(KEY_RESEARCH_LINK_TEMPLATES, encodeTemplates(templates))
    }

    /** Clears custom templates in [settingsRepository] so [DEFAULT_TEMPLATES] are restored. */
    fun resetTemplates(settingsRepository: SettingsRepository?) {
        settingsRepository?.upsertSetting(KEY_RESEARCH_LINK_TEMPLATES, "")
    }

    /**
     * Builds resolved research links applicable to [context], ordered by template list.
     */
    fun buildLinks(
        context: ResearchQueryContext,
        templates: List<ResearchLinkTemplate> = DEFAULT_TEMPLATES,
    ): List<ResolvedResearchLink> {
        val normalizedCategory =
            when (val raw = context.categoryCode?.trim()?.lowercase()?.removePrefix("cat_")) {
                "stp", "stamp" -> "stamps"
                "coin", "cn" -> "coins"
                "bnk", "banknote", "note", "notes" -> "banknotes"
                "med", "medal" -> "medals"
                else -> raw
            }
        val matchingTemplates =
            templates.filter { tpl ->
                tpl.enabled &&
                    (
                        tpl.categories.isEmpty() ||
                            normalizedCategory.isNullOrBlank() ||
                            tpl.categories.any { cat ->
                                val c = cat.lowercase()
                                normalizedCategory == c || normalizedCategory.contains(c)
                            }
                    )
            }

        return matchingTemplates.mapNotNull { tpl ->
            val queryText = buildQueryText(context, tpl.negativeKeywords)
            if (queryText.isBlank()) return@mapNotNull null
            val encoded = urlEncode(queryText)
            ResolvedResearchLink(
                templateId = tpl.id,
                name = tpl.name,
                url = tpl.urlTemplate.replace("{query}", encoded),
                queryText = queryText,
            )
        }
    }

    /**
     * Composes a concise, deduplicated search string with optional negative keywords (`-lot -reprint ...`).
     */
    fun buildQueryText(
        context: ResearchQueryContext,
        negativeKeywords: List<String> = emptyList(),
    ): String {
        val tokens = mutableListOf<String>()
        val seenLower = mutableSetOf<String>()

        fun addPart(raw: String?) {
            val cleaned = raw?.trim()?.replace(Regex("\\s+"), " ") ?: return
            if (cleaned.isEmpty()) return
            if (cleaned.equals("Various", ignoreCase = true) || cleaned.equals("Unknown Country", ignoreCase = true)) {
                return
            }
            val lower = cleaned.lowercase()
            if (seenLower.add(lower)) {
                tokens.add(cleaned)
            }
        }

        addPart(context.countryName)
        context.issueYear?.takeIf { it > 0 }?.let { addPart(it.toString()) }
        addPart(context.catalogCode)
        addPart(context.faceValue)

        // Include title only if it adds information beyond country/year/catalogCode
        val title = context.title?.trim()
        if (!title.isNullOrBlank() && !title.equals("Untitled Item", ignoreCase = true)) {
            val titleLower = title.lowercase()
            val alreadyCovered = seenLower.any { it.length >= 4 && titleLower == it }
            if (!alreadyCovered) {
                addPart(title.take(60))
            }
        }

        val hasCert = !context.certService.isNullOrBlank() || !context.certGrade.isNullOrBlank()
        addPart(context.certService)
        addPart(context.certGrade)

        context.marketState?.let { state ->
            val stateHint =
                when (state.trim().lowercase()) {
                    "mint_unhinged" -> "MNH"
                    "mint_hinged" -> "MH"
                    "used" -> "Used"
                    "on_cover" -> "Cover"
                    "unc_raw" -> "UNC"
                    "graded_ms_pf" -> if (hasCert) null else "PCGS"
                    else -> null
                }
            addPart(stateHint)
        }

        val positives = tokens.joinToString(" ")
        if (positives.isBlank()) return ""

        val negatives =
            negativeKeywords
                .map { it.trim().removePrefix("-") }
                .filter { it.isNotEmpty() && !positives.contains(it, ignoreCase = true) }
                .distinctBy { it.lowercase() }
                .joinToString(" ") { "-$it" }

        return if (negatives.isNotEmpty()) "$positives $negatives" else positives
    }

    /**
     * Pure Kotlin RFC-3986 percent-encoding for multiplatform query parameters.
     */
    internal fun urlEncode(value: String): String {
        val sb = StringBuilder(value.length * 2)
        for (byte in value.encodeToByteArray()) {
            val c = byte.toInt() and 0xFF
            when {
                c in 'A'.code..'Z'.code ||
                    c in 'a'.code..'z'.code ||
                    c in '0'.code..'9'.code ||
                    c == '-'.code || c == '_'.code || c == '.'.code || c == '~'.code -> {
                    sb.append(c.toChar())
                }
                c == ' '.code -> sb.append("%20")
                else -> {
                    val hex = c.toString(16).uppercase().padStart(2, '0')
                    sb.append('%').append(hex)
                }
            }
        }
        return sb.toString()
    }
}
