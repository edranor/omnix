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

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import org.edranor.omnix.feature.catalog.domain.ImageRightsStatus

/**
 * Expands collector shorthands (monarchs, UK pre-decimal denominations, country abbreviations)
 * and queries `reference_item_view` with multi-token ranking for EZEntry local autocomplete.
 */
class IntakeQueryTokenizer(
    private val driver: SqlDriver,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    /**
     * Expands shorthand collector tokens into normalized search terms without duplicates.
     */
    fun expandSearchTokens(rawQuery: String): List<String> {
        val cleaned = rawQuery.trim()
        if (cleaned.isEmpty()) return emptyList()

        val rawTokens =
            cleaned.split(Regex("""[\s,;]+"""))
                .map { it.trim() }
                .filter { it.isNotEmpty() }

        val expanded = mutableListOf<String>()
        var i = 0
        while (i < rawTokens.size) {
            val twoWord =
                if (i + 1 < rawTokens.size) {
                    "${rawTokens[i].lowercase()} ${rawTokens[i + 1].lowercase()}"
                } else {
                    null
                }
            if (twoWord != null && TWO_WORD_SHORTHANDS.containsKey(twoWord)) {
                expanded.addAll(TWO_WORD_SHORTHANDS.getValue(twoWord))
                i += 2
                continue
            }

            val token = rawTokens[i]
            val low = token.lowercase()
            val mapped = SINGLE_TOKEN_SHORTHANDS[low]
            if (mapped != null) {
                expanded.addAll(mapped)
            } else {
                expanded.add(token)
            }
            i++
        }

        return expanded.distinctBy { it.lowercase() }
    }

    /**
     * Searches `reference_item_view` for items matching [rawQuery] (with optional [draft] hints)
     * scoped to [categoryId], ranked by field match quality.
     */
    suspend fun searchLocalCatalog(
        rawQuery: String,
        draft: SanitizedIntakeDraft? = null,
        categoryId: String? = null,
        limit: Int = 15,
    ): List<IntakeMatchCandidate> =
        withContext(dispatcher) {
            val tokens = expandSearchTokens(rawQuery).take(6)
            if (tokens.isEmpty() && draft == null) return@withContext emptyList()

            val effectiveTokens = collectEffectiveTokens(tokens, draft)
            if (effectiveTokens.isEmpty()) return@withContext emptyList()

            val (sql, binds) = buildCatalogSearchQuery(tokens, categoryId)
            val rows = mutableListOf<IntakeMatchCandidate>()
            driver.executeQuery(
                identifier = null,
                sql = sql,
                mapper = { cursor ->
                    while (cursor.next().value) {
                        readMatchCandidate(cursor, effectiveTokens, draft)?.let { rows.add(it) }
                    }
                    QueryResult.Value(Unit)
                },
                parameters = binds.size,
                binders = {
                    binds.forEachIndexed { idx, value ->
                        bindString(idx, value)
                    }
                },
            ).value

            rows.sortedByDescending { it.score }.take(limit)
        }

    private fun collectEffectiveTokens(
        tokens: List<String>,
        draft: SanitizedIntakeDraft?,
    ): List<String> =
        buildList {
            addAll(tokens)
            if (draft?.countryName != null && none { it.equals(draft.countryName, ignoreCase = true) }) {
                add(draft.countryName)
            }
            if (draft?.issueYear != null && none { it == draft.issueYear.toString() }) {
                add(draft.issueYear.toString())
            }
            if (draft?.faceValue != null && none { it.equals(draft.faceValue, ignoreCase = true) }) {
                add(draft.faceValue)
            }
        }.distinctBy { it.lowercase() }.take(7)

    private fun buildCatalogSearchQuery(
        tokens: List<String>,
        categoryId: String?,
    ): Pair<String, List<String>> {
        val binds = mutableListOf<String>()
        val whereParts = mutableListOf<String>()

        if (!categoryId.isNullOrBlank()) {
            whereParts.add("category_id = ?")
            binds.add(categoryId)
        }

        val searchableExpr =
            """(
                COALESCE(title, '') || ' ' ||
                COALESCE(country_name, '') || ' ' ||
                COALESCE(country_code, '') || ' ' ||
                COALESCE(CAST(issue_year AS TEXT), '') || ' ' ||
                COALESCE(face_value, '') || ' ' ||
                COALESCE(denomination_name, '') || ' ' ||
                COALESCE(section_name, '') || ' ' ||
                COALESCE(catalog_code, '') || ' ' ||
                COALESCE(all_catalogs_string, '') || ' ' ||
                COALESCE(additional_text, '')
            )"""

        val tokenLikeClauses =
            tokens.map { tok ->
                val escaped = "%${escapeLike(tok)}%"
                binds.add(escaped)
                "$searchableExpr LIKE ? ESCAPE '\\' COLLATE NOCASE"
            }

        if (tokenLikeClauses.isNotEmpty()) {
            whereParts.add("(${tokenLikeClauses.joinToString(" OR ")})")
        }

        val sql =
            """
            SELECT
                id,
                title,
                country_code,
                country_name,
                issue_year,
                face_value,
                face_value_num,
                additional_text,
                catalog_code,
                section_name,
                primary_image_path,
                all_catalogs_string
            FROM reference_item_view
            WHERE ${whereParts.joinToString(" AND ")}
            LIMIT 60
            """.trimIndent()

        return sql to binds
    }

    private fun readMatchCandidate(
        cursor: app.cash.sqldelight.db.SqlCursor,
        effectiveTokens: List<String>,
        draft: SanitizedIntakeDraft?,
    ): IntakeMatchCandidate? {
        val id = cursor.getString(0) ?: return null
        val title = cursor.getString(1)
        val countryCode = cursor.getString(2)
        val countryName = cursor.getString(3)
        val issueYear = cursor.getLong(4)
        val faceValue = cursor.getString(5)
        val faceValueNum = cursor.getDouble(6)
        val additionalText = cursor.getString(7)
        val catalogCode = cursor.getString(8)
        val sectionName = cursor.getString(9)
        val primaryImage = cursor.getString(10)
        val allCatalogs = cursor.getString(11).orEmpty()

        val score =
            scoreCandidate(
                tokens = effectiveTokens,
                draft = draft,
                title = title,
                countryCode = countryCode,
                countryName = countryName,
                issueYear = issueYear,
                faceValue = faceValue,
                additionalText = additionalText,
                catalogCode = catalogCode,
                sectionName = sectionName,
                allCatalogs = allCatalogs,
            )

        return IntakeMatchCandidate(
            id = id,
            source = CatalogSource.LOCAL,
            existingReferenceItemId = id,
            title = title,
            countryCode = countryCode,
            countryName = countryName,
            issueYear = issueYear,
            faceValue = faceValue,
            faceValueNum = faceValueNum,
            additionalText = additionalText,
            catalogCode = catalogCode,
            sectionName = sectionName,
            primaryImageUrl = primaryImage,
            referenceImageRights = ImageRightsStatus.PUBLIC_DOMAIN,
            score = score,
        )
    }

    private fun scoreCandidate(
        tokens: List<String>,
        draft: SanitizedIntakeDraft?,
        title: String?,
        countryCode: String?,
        countryName: String?,
        issueYear: Long?,
        faceValue: String?,
        additionalText: String?,
        catalogCode: String?,
        sectionName: String?,
        allCatalogs: String,
    ): Int {
        var score = 0
        val haystack =
            listOfNotNull(
                title,
                countryCode,
                countryName,
                issueYear?.toString(),
                faceValue,
                additionalText,
                catalogCode,
                sectionName,
                allCatalogs,
            ).joinToString(" ").lowercase()

        for (tok in tokens) {
            val low = tok.lowercase()
            if (haystack.contains(low)) {
                score += 15
            }
            if (catalogCode != null && catalogCode.equals(tok, ignoreCase = true)) {
                score += 45
            }
            if (faceValue != null && faceValue.equals(tok, ignoreCase = true)) {
                score += 25
            }
            if (sectionName != null && sectionName.contains(low, ignoreCase = true)) {
                score += 20
            }
        }

        if (draft != null) {
            if (draft.issueYear != null && issueYear == draft.issueYear) score += 35
            if (draft.countryName != null && countryName?.equals(draft.countryName, ignoreCase = true) == true) score += 25
            if (draft.countryCode != null && countryCode?.equals(draft.countryCode, ignoreCase = true) == true) score += 25
            if (draft.faceValue != null && faceValue?.equals(draft.faceValue, ignoreCase = true) == true) score += 35
            if (draft.catalogNumber != null &&
                (catalogCode?.contains(draft.catalogNumber, ignoreCase = true) == true || allCatalogs.contains(draft.catalogNumber, ignoreCase = true))
            ) {
                score += 50
            }
        }
        return score
    }

    private fun escapeLike(value: String): String =
        value
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_")

    companion object {
        private val TWO_WORD_SHORTHANDS: Map<String, List<String>> =
            mapOf(
                "geo v" to listOf("George V"),
                "geo vi" to listOf("George VI"),
                "ed vii" to listOf("Edward VII"),
                "half crown" to listOf("Half Crown"),
                "2 shillings" to listOf("Florin", "2 Shillings"),
                "two shillings" to listOf("Florin", "Two Shillings"),
            )

        private val SINGLE_TOKEN_SHORTHANDS: Map<String, List<String>> =
            mapOf(
                "gv" to listOf("George V"),
                "g5" to listOf("George V"),
                "gvi" to listOf("George VI"),
                "g6" to listOf("George VI"),
                "eii" to listOf("Elizabeth II"),
                "qe2" to listOf("Elizabeth II"),
                "qeii" to listOf("Elizabeth II"),
                "edvii" to listOf("Edward VII"),
                "ed7" to listOf("Edward VII"),
                "vic" to listOf("Victoria"),
                "vicky" to listOf("Victoria"),
                "2/6" to listOf("Half Crown"),
                "5/-" to listOf("Crown"),
                "2/-" to listOf("Florin"),
                "1/-" to listOf("Shilling"),
                "6d" to listOf("Sixpence", "6d"),
                "3d" to listOf("3d", "Threepence"),
                "1/2d" to listOf("1/2d", "Halfpenny"),
                "1/4d" to listOf("1/4d", "Farthing"),
                "uk" to listOf("United Kingdom"),
                "gb" to listOf("United Kingdom"),
                "usa" to listOf("United States"),
                "us" to listOf("United States"),
            )
    }
}
