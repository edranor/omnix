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
import org.edranor.omnix.feature.catalog.domain.CatalogReference
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel

/**
 * Query strategy for building concise marketplace search queries.
 */
enum class ResearchQueryMode(
    val displayLabel: String,
) {
    /** Concise country + preferred catalog number + cert/state (best precision on eBay/HipStamp/Delcampe). */
    CATALOG_REF("Catalog #"),

    /** Country + issue year + clean title/denomination + cert/state (best when sellers omit catalog numbers). */
    TITLE_YEAR("Title & Year"),
}

/**
 * Structured query context extracted from a Reference or Inventory item for the Smart Comps Launcher.
 */
data class ResearchQueryContext(
    val categoryCode: String? = null,
    val countryName: String? = null,
    val countryShortName: String? = null,
    val issueYear: Int? = null,
    val title: String? = null,
    val catalogCode: String? = null,
    val preferredCatalogCode: String? = null,
    val faceValue: String? = null,
    val marketState: String? = null,
    val certService: String? = null,
    val certGrade: String? = null,
) {
    /** Best catalog identifier to include in queries, preferring the user's configured publisher code. */
    val effectiveCatalogCode: String?
        get() = preferredCatalogCode?.trim()?.ifBlank { null } ?: catalogCode?.trim()?.ifBlank { null }

    companion object {
        /**
         * Builds a [ResearchQueryContext] from a [ReferenceItemModel], extracting a clean publisher-prefixed
         * catalog number (e.g. `SG 462` instead of Colnect `GB 462`) when available.
         */
        fun fromReferenceItem(
            item: ReferenceItemModel,
            marketState: String? = null,
            certService: String? = null,
            certGrade: String? = null,
            preferredCatalogNames: List<String> = emptyList(),
        ): ResearchQueryContext =
            ResearchQueryContext(
                categoryCode = item.categoryName ?: item.categoryCode ?: item.categoryId?.value,
                countryName = item.countryName,
                countryShortName = item.countryShortName,
                issueYear = item.issueYear?.toInt(),
                title = item.title,
                catalogCode = item.catalogCode,
                preferredCatalogCode =
                    ResearchLinkBuilder.resolvePreferredSearchCatalogCode(
                        item = item,
                        preferredCatalogNames = preferredCatalogNames,
                    ),
                faceValue = item.faceValue,
                marketState = marketState,
                certService = certService,
                certGrade = certGrade,
            )
    }
}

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
     * Returns the recommended default [ResearchQueryMode] for [context]:
     * [ResearchQueryMode.CATALOG_REF] when a catalog number is available, else [ResearchQueryMode.TITLE_YEAR].
     */
    fun defaultModeFor(context: ResearchQueryContext): ResearchQueryMode =
        if (context.effectiveCatalogCode != null) {
            ResearchQueryMode.CATALOG_REF
        } else {
            ResearchQueryMode.TITLE_YEAR
        }

    /**
     * Builds resolved research links applicable to [context], ordered by template list.
     * When [mode] is `null`, produces a normalized combined query for backward compatibility.
     */
    fun buildLinks(
        context: ResearchQueryContext,
        templates: List<ResearchLinkTemplate> = DEFAULT_TEMPLATES,
        mode: ResearchQueryMode? = null,
        baseCurrency: String? = null,
    ): List<ResolvedResearchLink> {
        val baseQuery = buildQueryText(context = context, negativeKeywords = emptyList(), mode = mode)
        return buildLinksForQuery(
            queryText = baseQuery,
            categoryCode = context.categoryCode,
            templates = templates,
            baseCurrency = baseCurrency,
        )
    }

    /**
     * Builds resolved research links from an explicit (possibly user-edited) [queryText],
     * applying category filtering, per-template negative keywords, and regional eBay defaults.
     */
    fun buildLinksForQuery(
        queryText: String,
        categoryCode: String? = null,
        templates: List<ResearchLinkTemplate> = DEFAULT_TEMPLATES,
        baseCurrency: String? = null,
    ): List<ResolvedResearchLink> {
        val trimmedBase = queryText.trim()
        if (trimmedBase.isEmpty()) return emptyList()
        val matchingTemplates = filterMatchingTemplates(categoryCode, templates)
        return matchingTemplates.map { tpl ->
            val fullQuery = appendNegativeKeywords(trimmedBase, tpl.negativeKeywords)
            val resolvedTemplate = resolveRegionalUrlTemplate(tpl, baseCurrency)
            ResolvedResearchLink(
                templateId = tpl.id,
                name = tpl.name,
                url = resolvedTemplate.replace("{query}", urlEncode(fullQuery)),
                queryText = fullQuery,
            )
        }
    }

    /**
     * Adjusts the default `ebay.com` URL template to a regional eBay domain (`ebay.co.uk`,
     * `ebay.com.au`, `ebay.ca`) matching [baseCurrency]. User-customized URLs are left untouched.
     */
    fun resolveRegionalUrlTemplate(
        template: ResearchLinkTemplate,
        baseCurrency: String?,
    ): String {
        if (template.id != "ebay_sold") return template.urlTemplate
        if (!template.urlTemplate.startsWith(DEFAULT_EBAY_HOST_PREFIX)) return template.urlTemplate
        val regionalHost =
            when (baseCurrency?.trim()?.uppercase()) {
                "GBP" -> "https://www.ebay.co.uk/sch/i.html"
                "AUD" -> "https://www.ebay.com.au/sch/i.html"
                "CAD" -> "https://www.ebay.ca/sch/i.html"
                else -> return template.urlTemplate
            }
        return regionalHost + template.urlTemplate.removePrefix(DEFAULT_EBAY_HOST_PREFIX)
    }

    /**
     * Composes a concise, deduplicated search string with optional negative keywords (`-lot -reprint ...`).
     */
    fun buildQueryText(
        context: ResearchQueryContext,
        negativeKeywords: List<String> = emptyList(),
        mode: ResearchQueryMode? = null,
    ): String {
        val tokens = mutableListOf<String>()
        val seenLower = mutableSetOf<String>()

        fun addPart(raw: String?) {
            val cleaned = raw?.trim()?.replace(WHITESPACE_REGEX, " ") ?: return
            if (cleaned.isEmpty() || isPlaceholderToken(cleaned)) return
            if (seenLower.add(cleaned.lowercase())) {
                tokens.add(cleaned)
            }
        }

        val effectiveMode =
            if (mode == ResearchQueryMode.CATALOG_REF && context.effectiveCatalogCode == null) {
                ResearchQueryMode.TITLE_YEAR
            } else {
                mode
            }

        addPart(normalizeSearchCountry(context.countryShortName, context.countryName))

        when (effectiveMode) {
            ResearchQueryMode.CATALOG_REF -> {
                addPart(context.effectiveCatalogCode)
            }
            ResearchQueryMode.TITLE_YEAR -> {
                context.issueYear?.takeIf { it > 0 }?.let { addPart(it.toString()) }
                addTitleAndFaceValue(context, seenLower, ::addPart)
            }
            null -> {
                context.issueYear?.takeIf { it > 0 }?.let { addPart(it.toString()) }
                addPart(context.effectiveCatalogCode)
                addTitleAndFaceValue(context, seenLower, ::addPart)
            }
        }

        val hasCert = !context.certService.isNullOrBlank() || !context.certGrade.isNullOrBlank()
        addPart(context.certService)
        addPart(context.certGrade)
        addPart(resolveStateHint(context.marketState, hasCert))

        val positives = tokens.joinToString(" ")
        if (positives.isBlank()) return ""
        return appendNegativeKeywords(positives, negativeKeywords)
    }

    /**
     * Shortens verbose official country names (e.g. `"United Kingdom of Great Britain & Northern Ireland"`)
     * to marketplace-friendly search terms (e.g. `"Great Britain"`).
     */
    fun normalizeSearchCountry(
        countryShortName: String?,
        countryName: String?,
    ): String? {
        val candidate = countryShortName?.trim()?.ifBlank { null } ?: countryName?.trim()?.ifBlank { null } ?: return null
        if (isPlaceholderToken(candidate)) return null
        return COUNTRY_SEARCH_ALIASES[candidate.lowercase()] ?: candidate
    }

    /**
     * Resolves a clean marketplace catalog identifier (e.g. `"SG 462"` instead of Colnect `"GB 462"`)
     * from [item]'s catalog references, prioritizing [preferredCatalogNames].
     */
    fun resolvePreferredSearchCatalogCode(
        item: ReferenceItemModel,
        preferredCatalogNames: List<String> = emptyList(),
    ): String? {
        val validRefs = item.allCatalogs.filter { it.value.isNotBlank() }
        val chosenRef = selectBestCatalogReference(item, validRefs, preferredCatalogNames)
        if (chosenRef != null) {
            val shorthand = resolveCatalogShorthand(chosenRef.code, chosenRef.name)
            return formatCatalogCodeWithShorthand(chosenRef.value, shorthand, item.countryCode)
        }
        val rawCode = item.catalogCode?.trim()?.ifBlank { null } ?: return null
        val defaultShorthand = resolveCatalogShorthand(item.defaultCatalogName, item.defaultCatalogFullName)
        return formatCatalogCodeWithShorthand(rawCode, defaultShorthand, item.countryCode)
    }

    private fun selectBestCatalogReference(
        item: ReferenceItemModel,
        refs: List<CatalogReference>,
        preferredCatalogNames: List<String>,
    ): CatalogReference? {
        if (refs.isEmpty()) return null
        val normalizedPrefs = preferredCatalogNames.map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        if (normalizedPrefs.isNotEmpty()) {
            refs.firstOrNull { ref -> matchesCatalogNames(ref, normalizedPrefs) }?.let { return it }
        }
        val defaultNames =
            listOfNotNull(item.defaultCatalogName, item.defaultCatalogFullName)
                .map { it.trim().lowercase() }
                .filter { it.isNotEmpty() }
        if (defaultNames.isNotEmpty()) {
            refs.firstOrNull { ref -> matchesCatalogNames(ref, defaultNames) }?.let { return it }
        }
        return refs.firstOrNull { ref -> resolveCatalogShorthand(ref.code, ref.name) != null }
    }

    private fun matchesCatalogNames(
        ref: CatalogReference,
        targetNamesLower: List<String>,
    ): Boolean {
        val refCode = ref.code.trim().lowercase()
        val refName = ref.name.trim().lowercase()
        return targetNamesLower.any { target ->
            refCode == target ||
                refName == target ||
                (refName.isNotEmpty() && (refName.contains(target) || target.contains(refName)))
        }
    }

    private fun resolveCatalogShorthand(
        code: String?,
        name: String?,
    ): String? {
        val codeKey = code?.trim()?.lowercase().orEmpty()
        val nameKey = name?.trim()?.lowercase().orEmpty()
        return CATALOG_SHORTHANDS[codeKey]
            ?: CATALOG_SHORTHANDS[nameKey]
            ?: CATALOG_SHORTHANDS.entries.firstOrNull { (key, _) ->
                key.length >= 4 && nameKey.contains(key)
            }?.value
    }

    private fun formatCatalogCodeWithShorthand(
        rawValue: String,
        shorthand: String?,
        countryCode: String?,
    ): String {
        val cleaned = rawValue.trim().replace(WHITESPACE_REGEX, " ")
        if (shorthand.isNullOrBlank()) return cleaned
        val prefixRegex = Regex("^${Regex.escape(shorthand)}(?:[\\s#\\-]|\\d)", RegexOption.IGNORE_CASE)
        if (prefixRegex.containsMatchIn(cleaned)) return cleaned
        val match = COUNTRY_PREFIXED_CODE_REGEX.matchEntire(cleaned)
        if (match != null) {
            val lead = match.groupValues[1]
            val rest = match.groupValues[2]
            val matchesCountry = !countryCode.isNullOrBlank() && lead.equals(countryCode.trim(), ignoreCase = true)
            val matchesSameShorthand = CATALOG_SHORTHANDS[lead.lowercase()] == shorthand
            val isGenericTwoLetterCountryPrefix =
                lead.length == 2 &&
                    lead.all { it.isUpperCase() } &&
                    lead.lowercase() !in CATALOG_SHORTHANDS
            if (matchesCountry || matchesSameShorthand || isGenericTwoLetterCountryPrefix) {
                return "$shorthand $rest"
            }
        }
        return "$shorthand $cleaned"
    }

    private fun addTitleAndFaceValue(
        context: ResearchQueryContext,
        seenLower: Set<String>,
        addPart: (String?) -> Unit,
    ) {
        val rawTitle = context.title?.trim()
        val cleanTitle =
            if (!rawTitle.isNullOrBlank() && !rawTitle.equals("Untitled Item", ignoreCase = true)) {
                rawTitle
                    .replace(TITLE_SEPARATOR_REGEX, " ")
                    .replace(WHITESPACE_REGEX, " ")
                    .trim()
                    .take(60)
            } else {
                null
            }
        val face = context.faceValue?.trim()?.ifBlank { null }
        val faceAlreadyInTitle =
            face != null && cleanTitle != null && cleanTitle.contains(face, ignoreCase = true)

        if (!faceAlreadyInTitle) {
            addPart(face)
        }
        if (cleanTitle != null) {
            val titleLower = cleanTitle.lowercase()
            val alreadyCovered = seenLower.any { it.length >= 4 && titleLower == it }
            if (!alreadyCovered) {
                addPart(cleanTitle)
            }
        }
    }

    private fun resolveStateHint(
        marketState: String?,
        hasCert: Boolean,
    ): String? =
        when (marketState?.trim()?.lowercase()) {
            "mint_unhinged" -> "MNH"
            "mint_hinged" -> "MH"
            "used" -> "Used"
            "on_cover" -> "Cover"
            "unc_raw" -> "UNC"
            "graded_ms_pf" -> if (hasCert) null else "PCGS"
            else -> null
        }

    private fun filterMatchingTemplates(
        categoryCode: String?,
        templates: List<ResearchLinkTemplate>,
    ): List<ResearchLinkTemplate> {
        val normalizedCategory =
            when (val raw = categoryCode?.trim()?.lowercase()?.removePrefix("cat_")) {
                "stp", "stamp" -> "stamps"
                "coin", "cn" -> "coins"
                "bnk", "banknote", "note", "notes" -> "banknotes"
                "med", "medal" -> "medals"
                else -> raw
            }
        return templates.filter { tpl ->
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
    }

    private fun appendNegativeKeywords(
        positives: String,
        negativeKeywords: List<String>,
    ): String {
        val negatives =
            negativeKeywords
                .map { it.trim().removePrefix("-") }
                .filter { it.isNotEmpty() && !positives.contains(it, ignoreCase = true) }
                .distinctBy { it.lowercase() }
                .joinToString(" ") { "-$it" }
        return if (negatives.isNotEmpty()) "$positives $negatives" else positives
    }

    private fun isPlaceholderToken(value: String): Boolean =
        value.equals("Various", ignoreCase = true) ||
            value.equals("Unknown Country", ignoreCase = true) ||
            value.equals("Unknown", ignoreCase = true)

    private const val DEFAULT_EBAY_HOST_PREFIX = "https://www.ebay.com/sch/i.html"
    private val WHITESPACE_REGEX = Regex("\\s+")
    private val TITLE_SEPARATOR_REGEX = Regex("\\s+[-–—/|]\\s+")
    private val COUNTRY_PREFIXED_CODE_REGEX = Regex("^([A-Za-z]{2,3})[\\s-]+([A-Za-z]{0,2}\\d.*)$")

    private val COUNTRY_SEARCH_ALIASES: Map<String, String> =
        mapOf(
            "united kingdom of great britain & northern ireland" to "Great Britain",
            "united kingdom of great britain and northern ireland" to "Great Britain",
            "united kingdom" to "Great Britain",
            "united states of america" to "United States",
            "federal republic of germany" to "Germany",
            "german democratic republic" to "East Germany",
            "people's republic of china" to "China",
            "republic of china" to "Taiwan",
            "russian federation" to "Russia",
            "union of soviet socialist republics" to "USSR",
            "republic of korea" to "South Korea",
            "democratic people's republic of korea" to "North Korea",
            "commonwealth of australia" to "Australia",
            "kingdom of the netherlands" to "Netherlands",
            "swiss confederation" to "Switzerland",
            "french republic" to "France",
            "italian republic" to "Italy",
            "kingdom of spain" to "Spain",
            "republic of south africa" to "South Africa",
            "republic of ireland" to "Ireland",
        )

    private val CATALOG_SHORTHANDS: Map<String, String> =
        mapOf(
            "sg" to "SG",
            "stanley gibbons" to "SG",
            "sn" to "Scott",
            "sc" to "Scott",
            "scott" to "Scott",
            "mi" to "Michel",
            "michel" to "Michel",
            "yt" to "Yvert",
            "yvert" to "Yvert",
            "yvert et tellier" to "Yvert",
            "yvert & tellier" to "Yvert",
            "km" to "KM",
            "krause" to "KM",
            "standard catalog of world coins" to "KM",
            "p" to "Pick",
            "pick" to "Pick",
            "standard catalog of world paper money" to "Pick",
            "sp" to "Spink",
            "spink" to "Spink",
            "afa" to "AFA",
            "fac" to "Facit",
            "facit" to "Facit",
            "un" to "Unificato",
            "unificato" to "Unificato",
            "nv" to "NVPH",
            "nvph" to "NVPH",
            "zum" to "Zumstein",
            "zumstein" to "Zumstein",
            "ank" to "ANK",
            "ed" to "Edifil",
            "edifil" to "Edifil",
            "sas" to "Sassone",
            "sassone" to "Sassone",
            "sak" to "Sakura",
            "sakura" to "Sakura",
            "unitrade" to "Unitrade",
        )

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
