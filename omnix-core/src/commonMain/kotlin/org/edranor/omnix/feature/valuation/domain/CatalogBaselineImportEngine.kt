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

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import kotlin.math.abs

/**
 * Default context applied to imported CSV/JSON rows when optional columns/fields are omitted.
 */
data class BaselineImportOptions(
    val categoryId: String? = null,
    val countryId: String? = null,
    val publisherId: String? = null,
    val publisherName: String? = null,
    val publisherCode: String? = null,
    val defaultCatalogSource: String = "Catalog",
    val defaultEditionYear: Int? = null,
    val defaultCurrencyCode: String = "USD",
    val defaultMintMarketState: String = "mint_unhinged",
)

/**
 * A single normalized baseline row parsed from CSV or JSON before matching against Omnix items.
 */
data class ParsedBaselineRow(
    val lineNumber: Int,
    val rawCatalogCode: String,
    val countryHint: String? = null,
    val marketState: String,
    val catalogValue: Double,
    val currencyCode: String,
    val catalogSource: String,
    val editionYear: Int? = null,
)

/**
 * Outcome of parsing a CSV or JSON baseline payload.
 */
data class BaselineParseResult(
    val rows: List<ParsedBaselineRow>,
    val warnings: List<String> = emptyList(),
)

/** Match status for a single imported baseline row. */
enum class BaselineImportRowStatus {
    NEW,
    UPDATE,
    UNCHANGED,
}

/**
 * A matched baseline ready for selective user approval in the pre-flight import preview.
 */
data class BaselineImportPreviewRow(
    val rowKey: String,
    val referenceItemId: String,
    val title: String,
    val matchedCatalogCode: String,
    val rawCatalogCode: String,
    val marketState: String,
    val oldValue: Double?,
    val newValue: Double,
    val currencyCode: String,
    val catalogSource: String,
    val editionYear: Int?,
    val status: BaselineImportRowStatus,
)

/**
 * A parsed baseline row that could not be unambiguously matched to a catalog item.
 */
data class UnmatchedBaselineRow(
    val lineNumber: Int,
    val rawCatalogCode: String,
    val marketState: String,
    val value: Double,
    val currencyCode: String,
    val reason: String,
)

/**
 * Full pre-flight preview produced by [CatalogBaselineImportEngine.buildPreview].
 */
data class CatalogBaselineImportPreview(
    val matchedRows: List<BaselineImportPreviewRow>,
    val unmatchedRows: List<UnmatchedBaselineRow>,
    val parseWarnings: List<String> = emptyList(),
) {
    val newCount: Int get() = matchedRows.count { it.status == BaselineImportRowStatus.NEW }
    val updateCount: Int get() = matchedRows.count { it.status == BaselineImportRowStatus.UPDATE }
    val unchangedCount: Int get() = matchedRows.count { it.status == BaselineImportRowStatus.UNCHANGED }
}

/**
 * Pure Kotlin domain engine for importing State Catalog Baselines from CSV or JSON files.
 *
 * Supports both:
 * - **Long format**: one `(catalog_code, market_state, catalog_value)` entry per row
 * - **Wide format**: catalog-page style columns such as `catalog_code,mint,used` or
 *   `catalog_code,mnh,mh,used`
 */
object CatalogBaselineImportEngine {
    private val lenientJson =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        }
    private val CODE_STRIP_REGEX = Regex("[\\s\\-#]+")
    private val SUFFIX_DOT_REGEX = Regex("(?<=\\d)\\.(?=[a-z])")
    private val HEADER_SEP_REGEX = Regex("[\\s\\-]+")

    private val CODE_KEYS = setOf("catalog_code", "catalogcode", "code", "sg", "sg_number", "number", "cat_no", "catno")
    private val COUNTRY_KEYS = setOf("country", "country_name", "country_code")
    private val STATE_KEYS = setOf("market_state", "marketstate", "state", "condition", "grade")
    private val VALUE_KEYS = setOf("catalog_value", "catalogvalue", "value", "price", "amount")
    private val CURRENCY_KEYS = setOf("currency", "currency_code", "currencycode")
    private val SOURCE_KEYS = setOf("catalog_source", "catalogsource", "source", "catalog", "publisher")
    private val YEAR_KEYS = setOf("edition_year", "editionyear", "year", "edition")

    private val WIDE_STATE_ALIASES: Map<String, String> =
        mapOf(
            "mint" to "__MINT__",
            "m" to "__MINT__",
            "mnh" to "mint_unhinged",
            "um" to "mint_unhinged",
            "unmounted" to "mint_unhinged",
            "unmounted_mint" to "mint_unhinged",
            "mint_unhinged" to "mint_unhinged",
            "mint_never_hinged" to "mint_unhinged",
            "mh" to "mint_hinged",
            "mm" to "mint_hinged",
            "mounted" to "mint_hinged",
            "mounted_mint" to "mint_hinged",
            "mint_hinged" to "mint_hinged",
            "used" to "used",
            "u" to "used",
            "fu" to "used",
            "fine_used" to "used",
            "cto" to "cto",
            "cover" to "on_cover",
            "on_cover" to "on_cover",
            "fdc" to "fdc",
            "unc" to "unc",
            "uncirculated" to "unc",
            "bu" to "unc",
            "proof" to "proof",
            "ef" to "ef",
            "xf" to "ef",
            "vf" to "vf",
            "fine" to "fine",
            "vg" to "vg",
            "good" to "good",
        )

    private val CURRENCY_SYMBOL_MAP: Map<Char, String> =
        mapOf(
            '£' to "GBP",
            '$' to "USD",
            '€' to "EUR",
            '¥' to "JPY",
        )

    /** Auto-detects JSON vs. CSV and parses [rawContent] into normalized [ParsedBaselineRow]s. */
    fun parseAuto(
        rawContent: String,
        options: BaselineImportOptions = BaselineImportOptions(),
    ): BaselineParseResult {
        val trimmed = rawContent.trimStart('\uFEFF').trim()
        if (trimmed.isEmpty()) {
            return BaselineParseResult(emptyList(), listOf("Input is empty."))
        }
        return if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            parseJson(trimmed, options)
        } else {
            parseCsv(trimmed, options)
        }
    }

    /** Parses a CSV string (supporting RFC-4180 quotes, long format, and wide catalog-page format). */
    fun parseCsv(
        rawCsv: String,
        options: BaselineImportOptions = BaselineImportOptions(),
    ): BaselineParseResult {
        val cleaned = rawCsv.trimStart('\uFEFF')
        val logicalLines = splitCsvLines(cleaned)
        if (logicalLines.isEmpty()) return BaselineParseResult(emptyList(), listOf("CSV contains no rows."))

        val headers = parseCsvRow(logicalLines.first()).map(::normalizeHeader)
        val codeIdx = headers.indexOfFirst { it in CODE_KEYS }
        if (codeIdx < 0) {
            return BaselineParseResult(
                emptyList(),
                listOf("Missing required catalog code column (e.g. 'catalog_code', 'code', or 'sg')."),
            )
        }

        val stateIdx = headers.indexOfFirst { it in STATE_KEYS }
        val valueIdx = headers.indexOfFirst { it in VALUE_KEYS }
        val countryIdx = headers.indexOfFirst { it in COUNTRY_KEYS }
        val currencyIdx = headers.indexOfFirst { it in CURRENCY_KEYS }
        val sourceIdx = headers.indexOfFirst { it in SOURCE_KEYS }
        val yearIdx = headers.indexOfFirst { it in YEAR_KEYS }
        val wideColumns =
            headers.mapIndexedNotNull { idx, h ->
                resolveWideStateHeader(h, options.defaultMintMarketState)?.let { idx to it }
            }

        if ((stateIdx < 0 || valueIdx < 0) && wideColumns.isEmpty()) {
            return BaselineParseResult(
                emptyList(),
                listOf("CSV must include either 'market_state' + 'catalog_value' columns or price columns like 'mint' / 'used'."),
            )
        }

        val rows = mutableListOf<ParsedBaselineRow>()
        val warnings = mutableListOf<String>()

        for (i in 1 until logicalLines.size) {
            val line = logicalLines[i]
            if (line.isBlank()) continue
            parseCsvDataLine(
                lineNum = i + 1,
                cells = parseCsvRow(line),
                columns =
                    CsvColumnLayout(
                        codeIdx = codeIdx,
                        stateIdx = stateIdx,
                        valueIdx = valueIdx,
                        countryIdx = countryIdx,
                        currencyIdx = currencyIdx,
                        sourceIdx = sourceIdx,
                        yearIdx = yearIdx,
                        wideColumns = wideColumns,
                    ),
                options = options,
                rows = rows,
                warnings = warnings,
            )
        }

        return BaselineParseResult(rows = rows, warnings = warnings)
    }

    private data class CsvColumnLayout(
        val codeIdx: Int,
        val stateIdx: Int,
        val valueIdx: Int,
        val countryIdx: Int,
        val currencyIdx: Int,
        val sourceIdx: Int,
        val yearIdx: Int,
        val wideColumns: List<Pair<Int, String>>,
    )

    private fun parseCsvDataLine(
        lineNum: Int,
        cells: List<String>,
        columns: CsvColumnLayout,
        options: BaselineImportOptions,
        rows: MutableList<ParsedBaselineRow>,
        warnings: MutableList<String>,
    ) {
        val rawCode = cells.getOrNull(columns.codeIdx)?.trim().orEmpty()
        if (rawCode.isEmpty()) return

        val countryHint = columns.countryIdx.takeIf { it >= 0 }?.let { cells.getOrNull(it)?.trim()?.ifBlank { null } }
        val explicitCurrency =
            columns.currencyIdx.takeIf { it >= 0 }?.let { cells.getOrNull(it)?.trim()?.uppercase()?.ifBlank { null } }
        val rawSource =
            columns.sourceIdx.takeIf { it >= 0 }?.let { cells.getOrNull(it)?.trim()?.ifBlank { null } }
                ?: options.defaultCatalogSource
        val year =
            columns.yearIdx.takeIf { it >= 0 }?.let { cells.getOrNull(it)?.trim()?.toIntOrNull() }
                ?: options.defaultEditionYear
        val ctx =
            ParsedRowContext(
                lineNum = lineNum,
                rawCode = rawCode,
                countryHint = countryHint,
                explicitCurrency = explicitCurrency,
                defaultCurrency = options.defaultCurrencyCode,
                source = formatSourceWithOptionalYear(rawSource, year),
                editionYear = year,
            )

        if (columns.stateIdx >= 0 && columns.valueIdx >= 0) {
            val rawState = cells.getOrNull(columns.stateIdx)?.trim().orEmpty()
            val rawVal = cells.getOrNull(columns.valueIdx)?.trim().orEmpty()
            appendParsedPriceRow(
                rows = rows,
                warnings = warnings,
                ctx = ctx,
                marketState = normalizeMarketState(rawState, options.defaultMintMarketState),
                rawPrice = rawVal,
            )
            return
        }

        for ((colIdx, marketState) in columns.wideColumns) {
            val rawVal = cells.getOrNull(colIdx)?.trim().orEmpty()
            if (isBlankOrDash(rawVal)) continue
            appendParsedPriceRow(
                rows = rows,
                warnings = warnings,
                ctx = ctx,
                marketState = marketState,
                rawPrice = rawVal,
            )
        }
    }

    private fun formatSourceWithOptionalYear(
        source: String,
        editionYear: Int?,
    ): String {
        val clean = source.trim()
        if (editionYear == null) return clean
        return if (clean.contains(editionYear.toString())) clean else "$clean $editionYear"
    }

    /** Parses a JSON array or wrapper object into normalized [ParsedBaselineRow]s. */
    fun parseJson(
        rawJson: String,
        options: BaselineImportOptions = BaselineImportOptions(),
    ): BaselineParseResult {
        val root =
            runCatching { lenientJson.parseToJsonElement(rawJson) }.getOrElse { err ->
                return BaselineParseResult(emptyList(), listOf("Invalid JSON: ${err.message ?: "Parse error"}"))
            }

        var effectiveOptions = options
        var rootCountry: String? = null
        val arrayElement: JsonArray =
            when (root) {
                is JsonArray -> root
                is JsonObject -> {
                    val lower = root.entries.associate { normalizeHeader(it.key) to it.value }
                    val wrapperSource = firstString(lower, SOURCE_KEYS)
                    val wrapperCurrency = firstString(lower, CURRENCY_KEYS)?.uppercase()
                    val wrapperYear = firstString(lower, YEAR_KEYS)?.toIntOrNull()
                    rootCountry = firstString(lower, COUNTRY_KEYS)
                    effectiveOptions =
                        options.copy(
                            defaultCatalogSource = wrapperSource ?: options.defaultCatalogSource,
                            defaultCurrencyCode = wrapperCurrency ?: options.defaultCurrencyCode,
                            defaultEditionYear = wrapperYear ?: options.defaultEditionYear,
                        )
                    val nested =
                        root["baselines"] ?: root["items"] ?: root["rows"] ?: root["prices"]
                    nested as? JsonArray
                        ?: return BaselineParseResult(
                            emptyList(),
                            listOf("JSON object must contain a 'baselines', 'items', or 'rows' array."),
                        )
                }
                else -> return BaselineParseResult(emptyList(), listOf("JSON root must be an array or object."))
            }

        val rows = mutableListOf<ParsedBaselineRow>()
        val warnings = mutableListOf<String>()

        arrayElement.forEachIndexed { idx, elem ->
            val lineNum = idx + 1
            val obj = elem as? JsonObject
            if (obj == null) {
                warnings.add("Entry #$lineNum is not a JSON object and was skipped.")
                return@forEachIndexed
            }
            val lower = obj.entries.associate { normalizeHeader(it.key) to it.value }
            val rawCode = firstString(lower, CODE_KEYS).orEmpty()
            if (rawCode.isBlank()) return@forEachIndexed

            val countryHint = firstString(lower, COUNTRY_KEYS) ?: rootCountry
            val explicitCurrency = firstString(lower, CURRENCY_KEYS)?.uppercase()
            val rawSource = firstString(lower, SOURCE_KEYS) ?: effectiveOptions.defaultCatalogSource
            val year = firstString(lower, YEAR_KEYS)?.toIntOrNull() ?: effectiveOptions.defaultEditionYear
            val source = formatSourceWithOptionalYear(rawSource, year)

            val rawState = firstString(lower, STATE_KEYS)
            val rawVal = firstString(lower, VALUE_KEYS)
            val ctx =
                ParsedRowContext(
                    lineNum = lineNum,
                    rawCode = rawCode,
                    countryHint = countryHint,
                    explicitCurrency = explicitCurrency,
                    defaultCurrency = effectiveOptions.defaultCurrencyCode,
                    source = source,
                    editionYear = year,
                )
            if (rawState != null && rawVal != null) {
                appendParsedPriceRow(
                    rows = rows,
                    warnings = warnings,
                    ctx = ctx,
                    marketState = normalizeMarketState(rawState, effectiveOptions.defaultMintMarketState),
                    rawPrice = rawVal,
                )
            } else {
                for ((key, valueElem) in lower) {
                    val state = resolveWideStateHeader(key, effectiveOptions.defaultMintMarketState) ?: continue
                    val priceStr = primitiveString(valueElem).orEmpty()
                    if (isBlankOrDash(priceStr)) continue
                    appendParsedPriceRow(
                        rows = rows,
                        warnings = warnings,
                        ctx = ctx,
                        marketState = state,
                        rawPrice = priceStr,
                    )
                }
            }
        }

        return BaselineParseResult(rows = rows, warnings = warnings)
    }

    /**
     * Matches [parseResult] rows against [referenceItems] and computes a pre-flight diff against
     * [baselinesByRefId].
     */
    fun buildPreview(
        parseResult: BaselineParseResult,
        referenceItems: List<ReferenceItemModel>,
        baselinesByRefId: Map<String, List<CatalogBaselineModel>>,
        options: BaselineImportOptions = BaselineImportOptions(),
    ): CatalogBaselineImportPreview {
        val scopedRefs =
            referenceItems.filter { ref ->
                (options.categoryId.isNullOrBlank() || ref.categoryId?.value == options.categoryId) &&
                    (options.countryId.isNullOrBlank() || ref.countryId?.value == options.countryId)
            }
        val refIndex = buildReferenceIndex(scopedRefs, options.publisherId, options.publisherName, options.publisherCode)

        val matched = mutableListOf<BaselineImportPreviewRow>()
        val unmatched = mutableListOf<UnmatchedBaselineRow>()

        for (row in parseResult.rows) {
            val candidates = refIndex.findMatches(row.rawCatalogCode, row.countryHint)
            when {
                candidates.isEmpty() -> {
                    unmatched.add(
                        UnmatchedBaselineRow(
                            lineNumber = row.lineNumber,
                            rawCatalogCode = row.rawCatalogCode,
                            marketState = row.marketState,
                            value = row.catalogValue,
                            currencyCode = row.currencyCode,
                            reason = refIndex.unmatchedReason(row.rawCatalogCode, row.countryHint),
                        ),
                    )
                }
                candidates.size > 1 -> {
                    unmatched.add(
                        UnmatchedBaselineRow(
                            lineNumber = row.lineNumber,
                            rawCatalogCode = row.rawCatalogCode,
                            marketState = row.marketState,
                            value = row.catalogValue,
                            currencyCode = row.currencyCode,
                            reason = "Ambiguous (matches ${candidates.size} items; narrow Country/Category)",
                        ),
                    )
                }
                else -> {
                    val ref = candidates.first()
                    val existing =
                        baselinesByRefId[ref.id].orEmpty().firstOrNull { b ->
                            b.marketState.equals(row.marketState, ignoreCase = true) &&
                                b.catalogSource.equals(row.catalogSource, ignoreCase = true)
                        }
                    val status =
                        when {
                            existing == null -> BaselineImportRowStatus.NEW
                            abs(existing.catalogValue - row.catalogValue) < 0.0005 &&
                                existing.currencyCode.equals(row.currencyCode, ignoreCase = true) ->
                                BaselineImportRowStatus.UNCHANGED
                            else -> BaselineImportRowStatus.UPDATE
                        }
                    val rowKey = "${ref.id}|${row.marketState}|${row.catalogSource}|${row.editionYear ?: ""}"
                    matched.add(
                        BaselineImportPreviewRow(
                            rowKey = rowKey,
                            referenceItemId = ref.id,
                            title = ref.displayTitle.ifBlank { ref.title ?: "Untitled Item" },
                            matchedCatalogCode =
                                refIndex.matchedDisplayCode(ref, row.rawCatalogCode)
                                    ?: ref.catalogCode
                                    ?: ref.allCatalogs.firstOrNull()?.value
                                    ?: row.rawCatalogCode,
                            rawCatalogCode = row.rawCatalogCode,
                            marketState = row.marketState,
                            oldValue = existing?.catalogValue,
                            newValue = row.catalogValue,
                            currencyCode = row.currencyCode,
                            catalogSource = row.catalogSource,
                            editionYear = row.editionYear,
                            status = status,
                        ),
                    )
                }
            }
        }

        // Deduplicate by rowKey keeping the last occurrence (consistent with upsert semantics)
        val dedupedMatched = matched.associateBy { it.rowKey }.values.toList()

        return CatalogBaselineImportPreview(
            matchedRows = dedupedMatched,
            unmatchedRows = unmatched,
            parseWarnings = parseResult.warnings,
        )
    }

    /**
     * Parses a catalog price string such as `"0.40"`, `"£1,200.50"`, `"$12.50"`, or `"10p"` into
     * `(numericAmount, inferredCurrencyOrNull)`. Returns `null` for blanks, dashes, or invalid text.
     */
    fun parsePriceToken(raw: String): Pair<Double, String?>? {
        val trimmed = raw.trim()
        if (isBlankOrDash(trimmed)) return null

        var inferredCurrency: String? = null
        var body = trimmed.replace(",", "")

        // Handle British pence suffix like "10p" or "25p"
        if (body.endsWith("p", ignoreCase = true) && !body.startsWith("£")) {
            val penceNum = body.dropLast(1).trim().toDoubleOrNull()
            if (penceNum != null && penceNum >= 0.0) {
                return (penceNum / 100.0) to "GBP"
            }
        }

        val firstChar = body.firstOrNull()
        if (firstChar != null && firstChar in CURRENCY_SYMBOL_MAP) {
            inferredCurrency = CURRENCY_SYMBOL_MAP[firstChar]
            body = body.drop(1).trim()
        }

        val value = body.toDoubleOrNull() ?: return null
        if (value < 0.0) return null
        return value to inferredCurrency
    }

    /** Normalizes a catalog code for tolerant matching (lowercase, stripped spaces/hyphens/#/variety dots). */
    internal fun normalizeCatalogCode(code: String): String =
        code
            .trim()
            .lowercase()
            .replace(CODE_STRIP_REGEX, "")
            .replace(SUFFIX_DOT_REGEX, "")
            .trimEnd('.')

    /** Extracts the trailing numeric+suffix core from a prefixed code (e.g. `"SG 465a"` -> `"465a"`). */
    internal fun extractNumericCore(normalizedCode: String): String? {
        val idx = normalizedCode.indexOfFirst { it.isDigit() }
        return if (idx >= 0) normalizedCode.substring(idx) else null
    }

    private class ReferenceLookupIndex(
        private val strictPublisher: Boolean,
        private val publisherLabel: String?,
        private val publisherExactIndex: Map<String, List<ReferenceItemModel>>,
        private val publisherCoreIndex: Map<String, List<ReferenceItemModel>>,
        private val publisherCodesByRefId: Map<String, List<String>>,
        private val anyExactIndex: Map<String, List<ReferenceItemModel>>,
        private val anyCoreIndex: Map<String, List<ReferenceItemModel>>,
    ) {
        fun findMatches(
            rawCode: String,
            countryHint: String?,
        ): List<ReferenceItemModel> {
            val normInput = normalizeCatalogCode(rawCode)
            if (normInput.isEmpty()) return emptyList()
            val inputCore = extractNumericCore(normInput)

            val pubExact = filterByCountryHint(publisherExactIndex[normInput].orEmpty(), countryHint)
            if (pubExact.isNotEmpty()) return pubExact

            if (inputCore != null) {
                val pubCore = filterByCountryHint(publisherCoreIndex[inputCore].orEmpty(), countryHint)
                if (pubCore.isNotEmpty()) return pubCore
            }

            if (strictPublisher) return emptyList()

            return findAnyPublisherMatches(normInput, inputCore, countryHint)
        }

        fun unmatchedReason(
            rawCode: String,
            countryHint: String?,
        ): String {
            if (!strictPublisher) return "No matching catalog item"
            val label = publisherLabel ?: "selected publisher"
            val normInput = normalizeCatalogCode(rawCode)
            val inputCore = extractNumericCore(normInput)
            val existsUnderOther =
                normInput.isNotEmpty() && findAnyPublisherMatches(normInput, inputCore, countryHint).isNotEmpty()
            return if (existsUnderOther) {
                "No $label match (code exists under another publisher)"
            } else {
                "No matching $label catalog item"
            }
        }

        fun matchedDisplayCode(
            ref: ReferenceItemModel,
            rawCode: String,
        ): String? {
            if (!strictPublisher) return null
            val codes = publisherCodesByRefId[ref.id].orEmpty()
            if (codes.isEmpty()) return null
            val normInput = normalizeCatalogCode(rawCode)
            val inputCore = extractNumericCore(normInput)
            return codes.firstOrNull { normalizeCatalogCode(it) == normInput }
                ?: inputCore?.let { core -> codes.firstOrNull { extractNumericCore(normalizeCatalogCode(it)) == core } }
                ?: codes.first()
        }

        private fun findAnyPublisherMatches(
            normInput: String,
            inputCore: String?,
            countryHint: String?,
        ): List<ReferenceItemModel> {
            val anyExact = filterByCountryHint(anyExactIndex[normInput].orEmpty(), countryHint)
            if (anyExact.isNotEmpty()) return anyExact

            if (inputCore != null) {
                return filterByCountryHint(anyCoreIndex[inputCore].orEmpty(), countryHint)
            }
            return emptyList()
        }

        private fun filterByCountryHint(
            candidates: List<ReferenceItemModel>,
            countryHint: String?,
        ): List<ReferenceItemModel> {
            if (candidates.size <= 1 || countryHint.isNullOrBlank()) return candidates
            val hintLower = countryHint.trim().lowercase()
            val byCountry =
                candidates.filter { ref ->
                    ref.countryName?.lowercase() == hintLower ||
                        ref.countryShortName?.lowercase() == hintLower ||
                        ref.displayCountry?.lowercase() == hintLower
                }
            return byCountry.ifEmpty { candidates }
        }
    }

    private fun buildReferenceIndex(
        scopedRefs: List<ReferenceItemModel>,
        publisherId: String?,
        publisherName: String?,
        publisherCode: String?,
    ): ReferenceLookupIndex {
        val pubIdNorm = publisherId?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        val pubCodeNorm = publisherCode?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        val pubNameNorm = publisherName?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        val strictPublisher = pubIdNorm != null || pubCodeNorm != null || pubNameNorm != null
        val publisherLabel =
            publisherName?.trim()?.takeIf { it.isNotEmpty() }
                ?: publisherCode?.trim()?.takeIf { it.isNotEmpty() }
        val pubExactMap = mutableMapOf<String, MutableList<ReferenceItemModel>>()
        val pubCoreMap = mutableMapOf<String, MutableList<ReferenceItemModel>>()
        val pubCodesByRefId = mutableMapOf<String, List<String>>()
        val anyExactMap = mutableMapOf<String, MutableList<ReferenceItemModel>>()
        val anyCoreMap = mutableMapOf<String, MutableList<ReferenceItemModel>>()

        for (ref in scopedRefs) {
            val publisherCodes =
                resolveStrictPublisherCodes(ref, pubIdNorm, pubNameNorm, pubCodeNorm)
            if (publisherCodes.isNotEmpty()) {
                pubCodesByRefId[ref.id] = publisherCodes
                indexCodesForRef(ref, publisherCodes, pubExactMap, pubCoreMap)
            }

            val allCodes =
                buildSet {
                    ref.allCatalogs.forEach { add(it.value) }
                    ref.catalogCode?.let(::add)
                }
            indexCodesForRef(ref, allCodes, anyExactMap, anyCoreMap)
        }
        return ReferenceLookupIndex(
            strictPublisher = strictPublisher,
            publisherLabel = publisherLabel,
            publisherExactIndex = pubExactMap,
            publisherCoreIndex = pubCoreMap,
            publisherCodesByRefId = pubCodesByRefId,
            anyExactIndex = anyExactMap,
            anyCoreIndex = anyCoreMap,
        )
    }

    private fun indexCodesForRef(
        ref: ReferenceItemModel,
        rawCodes: Collection<String>,
        exactMap: MutableMap<String, MutableList<ReferenceItemModel>>,
        coreMap: MutableMap<String, MutableList<ReferenceItemModel>>,
    ) {
        val seenExact = mutableSetOf<String>()
        val seenCore = mutableSetOf<String>()
        for (raw in rawCodes) {
            val norm = normalizeCatalogCode(raw)
            if (norm.isNotEmpty() && seenExact.add(norm)) {
                exactMap.getOrPut(norm) { mutableListOf() }.add(ref)
            }
            val core = extractNumericCore(norm)
            if (core != null && seenCore.add(core)) {
                coreMap.getOrPut(core) { mutableListOf() }.add(ref)
            }
        }
    }

    private data class ParsedRowContext(
        val lineNum: Int,
        val rawCode: String,
        val countryHint: String?,
        val explicitCurrency: String?,
        val defaultCurrency: String,
        val source: String,
        val editionYear: Int?,
    )

    private fun appendParsedPriceRow(
        rows: MutableList<ParsedBaselineRow>,
        warnings: MutableList<String>,
        ctx: ParsedRowContext,
        marketState: String,
        rawPrice: String,
    ) {
        if (isBlankOrDash(rawPrice)) return
        val parsed = parsePriceToken(rawPrice)
        if (parsed == null) {
            warnings.add("Line ${ctx.lineNum} (${ctx.rawCode} / $marketState): could not parse price '$rawPrice'.")
            return
        }
        val (amount, inferredCurrency) = parsed
        val resolvedCurrency = (ctx.explicitCurrency ?: inferredCurrency ?: ctx.defaultCurrency).uppercase()
        rows.add(
            ParsedBaselineRow(
                lineNumber = ctx.lineNum,
                rawCatalogCode = ctx.rawCode,
                countryHint = ctx.countryHint,
                marketState = marketState,
                catalogValue = amount,
                currencyCode = resolvedCurrency,
                catalogSource = ctx.source,
                editionYear = ctx.editionYear,
            ),
        )
    }

    private fun resolveWideStateHeader(
        normalizedHeader: String,
        defaultMintState: String,
    ): String? {
        val mapped = WIDE_STATE_ALIASES[normalizedHeader] ?: return null
        return if (mapped == "__MINT__") defaultMintState else mapped
    }

    private fun normalizeMarketState(
        rawState: String,
        defaultMintState: String,
    ): String {
        val norm = normalizeHeader(rawState)
        val mapped = WIDE_STATE_ALIASES[norm]
        return when {
            mapped == "__MINT__" -> defaultMintState
            mapped != null -> mapped
            norm.isNotEmpty() -> norm
            else -> ValuationTriageEngine.DEFAULT_MARKET_STATE
        }
    }

    private fun normalizeHeader(raw: String): String = raw.trim().lowercase().replace(HEADER_SEP_REGEX, "_")

    private fun isBlankOrDash(raw: String): Boolean {
        val t = raw.trim()
        return t.isEmpty() || t == "-" || t == "—" || t == "–" || t.equals("n/a", ignoreCase = true)
    }

    private fun firstString(
        obj: Map<String, JsonElement>,
        keys: Set<String>,
    ): String? {
        for (k in keys) {
            val v = primitiveString(obj[k])
            if (!v.isNullOrBlank()) return v.trim()
        }
        return null
    }

    private fun primitiveString(elem: JsonElement?): String? = (elem as? JsonPrimitive)?.contentOrNull?.takeIf { it != "null" }

    private fun splitCsvLines(content: String): List<String> =
        content.replace("\r\n", "\n").replace("\r", "\n").split("\n").filter { it.isNotBlank() }

    private fun parseCsvRow(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString())
        return result
    }
}

private val PUBLISHER_CODE_PREFIX_REGEX = Regex("^([A-Za-z]+)\\s*\\.?\\s*(\\d.*)$")

private fun resolveStrictPublisherCodes(
    ref: ReferenceItemModel,
    publisherIdNorm: String?,
    publisherNameNorm: String?,
    publisherCodeNorm: String?,
): List<String> {
    if (publisherIdNorm == null && publisherCodeNorm == null && publisherNameNorm == null) return emptyList()
    val fromAllCatalogs =
        ref.allCatalogs
            .filter { c ->
                (publisherIdNorm != null && c.code.equals(publisherIdNorm, ignoreCase = true)) ||
                    (publisherCodeNorm != null && c.code.equals(publisherCodeNorm, ignoreCase = true)) ||
                    (publisherNameNorm != null && c.name.equals(publisherNameNorm, ignoreCase = true))
            }.map { it.value }
    if (fromAllCatalogs.isNotEmpty()) return fromAllCatalogs

    // Only fall back to primary catalogCode when the item has no structured allCatalogs list
    // AND the primary catalogCode is explicitly attributed to the selected publisher.
    if (ref.allCatalogs.isNotEmpty()) return emptyList()
    val primaryCode = ref.catalogCode?.trim()?.takeIf { it.isNotEmpty() } ?: return emptyList()
    val defaultMatches =
        (publisherCodeNorm != null && ref.defaultCatalogName.equals(publisherCodeNorm, ignoreCase = true)) ||
            (publisherNameNorm != null && ref.defaultCatalogName.equals(publisherNameNorm, ignoreCase = true)) ||
            (publisherNameNorm != null && ref.defaultCatalogFullName.equals(publisherNameNorm, ignoreCase = true)) ||
            (publisherCodeNorm != null && ref.defaultCatalogFullName.equals(publisherCodeNorm, ignoreCase = true))
    val prefixMatches = publisherCodeNorm != null && hasExplicitPublisherPrefix(primaryCode, publisherCodeNorm)
    return if (defaultMatches || prefixMatches) listOf(primaryCode) else emptyList()
}

private fun hasExplicitPublisherPrefix(
    rawCode: String,
    publisherCodeNorm: String,
): Boolean {
    val trimmed = rawCode.trim()
    val prefixMatch = PUBLISHER_CODE_PREFIX_REGEX.matchEntire(trimmed)
    if (prefixMatch != null) {
        return prefixMatch.groupValues[1].equals(publisherCodeNorm, ignoreCase = true)
    }
    val spaceIdx = trimmed.indexOf(' ')
    if (spaceIdx > 0) {
        return trimmed.substring(0, spaceIdx).trimEnd('.').equals(publisherCodeNorm, ignoreCase = true)
    }
    return false
}
