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

import kotlinx.coroutines.flow.firstOrNull
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository

/**
 * Engine for discovering candidate collectible sets using deterministic heuristics:
 * 1. Series heuristic: groups items sharing `details.Series` with count >= 2.
 * 2. Commemorative release heuristic: groups items with `Emission == 'Commemorative'` released on the same date with count >= 2.
 * 3. Saved Datasets heuristic: groups items matching saved catalog query datasets with count >= 2.
 *
 * @param database Omnix database instance.
 * @param savedDatasetsRepository Optional repository for loading saved dataset filters.
 * @param referenceItemsRepository Optional repository for querying reference items matching dataset queries.
 */
class SetDiscoveryEngine(
    private val database: OmnixDatabase,
    private val savedDatasetsRepository: SavedDatasetsRepository? = null,
    private val referenceItemsRepository: ReferenceItemsRepository? = null,
) {
    private val queries = database.collectiblesQueries

    /**
     * Executes auto-discovery heuristics across the catalog.
     *
     * @param categoryId Optional category ID to restrict discovery to.
     * @param onProgress Optional callback invoked with progress stage messages.
     * @return List of discovered [SuggestedSetCandidate] objects ready for user review.
     */
    suspend fun discoverCandidates(
        categoryId: String? = null,
        onProgress: (suspend (String) -> Unit)? = null,
    ): List<SuggestedSetCandidate> {
        onProgress?.invoke("Loading existing sets...")
        val existingSets =
            if (categoryId != null) {
                queries.getCollectibleSetsByCategory(categoryId).executeAsList()
            } else {
                queries.getAllCollectibleSets().executeAsList()
            }

        val existingSetNames = existingSets.map { it.name.trim().lowercase() }.toSet()
        val existingSetIds = existingSets.map { it.id }.toSet()
        val allSetItemPairs = queries.getAllCollectibleSetItemPairs().executeAsList()
        val existingSetItemSets =
            allSetItemPairs
                .filter { existingSetIds.contains(it.set_id) }
                .groupBy({ it.set_id }, { it.reference_item_id })
                .values
                .map { it.toSet() }

        val candidates = mutableListOf<SuggestedSetCandidate>()
        onProgress?.invoke("Scanning catalog for series...")
        candidates.addAll(discoverSeriesCandidates(categoryId))

        onProgress?.invoke("Analyzing commemorative release dates...")
        candidates.addAll(discoverCommemorativeCandidates(categoryId))

        onProgress?.invoke("Evaluating saved dataset filters...")
        candidates.addAll(discoverDatasetCandidates(categoryId))

        onProgress?.invoke("Deduplicating candidates against existing sets...")
        val filtered = filterDuplicates(candidates, existingSetNames, existingSetItemSets)
        onProgress?.invoke("Found ${filtered.size} candidate sets")
        return filtered
    }

    private fun discoverSeriesCandidates(categoryId: String?): List<SuggestedSetCandidate> {
        val allSeriesItems = queries.getAllSeriesCandidateItems(categoryId).executeAsList()
        val groups =
            allSeriesItems
                .filter { !it.series_name.isNullOrBlank() }
                .groupBy {
                    SeriesCandidateGroupKey(
                        categoryId = it.category_id ?: "",
                        countryId = it.country_id,
                        seriesName = it.series_name!!.trim(),
                    )
                }

        val candidates = mutableListOf<SuggestedSetCandidate>()
        for ((key, items) in groups) {
            if (items.size < 2) continue

            val years = items.mapNotNull { it.issue_year }
            val candidateName = normalizeDiscoveredSetName(key.seriesName)
            candidates.add(
                SuggestedSetCandidate(
                    name = candidateName,
                    categoryId = key.categoryId,
                    countryId = key.countryId,
                    setType = "SERIES",
                    description = "Discovered from catalog series '$candidateName' (${items.size} items)",
                    startYear = years.minOrNull(),
                    endYear = years.maxOrNull(),
                    items =
                        items.map {
                            ReferenceItemCandidate(
                                id = it.id,
                                title = it.title,
                                issueYear = it.issue_year,
                                issueDate = it.issue_date,
                                faceValue = it.face_value,
                                faceValueNum = it.face_value_num,
                                catalogCode = it.catalog_code,
                                denominationSymbol = it.denomination_symbol,
                                denominationIsSymbolPrefix = it.denomination_is_symbol_prefix,
                                primaryImage = it.primary_image_path,
                                images = it.all_images_string.split("|||").filter { img -> img.isNotBlank() },
                            )
                        }.sortedWith(ReferenceItemCandidateComparator),
                ),
            )
        }
        return candidates
    }

    private fun discoverCommemorativeCandidates(categoryId: String?): List<SuggestedSetCandidate> {
        val allCommemItems = queries.getAllCommemorativeCandidateItems(categoryId).executeAsList()
        val groups =
            allCommemItems
                .filter { !it.issue_date.isNullOrBlank() }
                .groupBy {
                    CommemorativeCandidateGroupKey(
                        categoryId = it.category_id ?: "",
                        countryId = it.country_id,
                        issueDate = it.issue_date.trim(),
                        seriesName = it.series_name?.trim()?.takeIf { name -> name.isNotEmpty() },
                    )
                }

        val candidates = mutableListOf<SuggestedSetCandidate>()
        for ((key, items) in groups) {
            if (items.size < 2) continue

            val years = items.mapNotNull { it.issue_year }
            val normalizedSeriesName = key.seriesName?.let { normalizeDiscoveredSetName(it) }
            val candidateName = normalizedSeriesName ?: "Commemorative Issue - ${key.issueDate}"
            val description =
                if (normalizedSeriesName != null) {
                    "Discovered commemorative series '$normalizedSeriesName' (${items.size} items)"
                } else {
                    "Discovered commemorative release on ${key.issueDate} (${items.size} items)"
                }
            candidates.add(
                SuggestedSetCandidate(
                    name = candidateName,
                    categoryId = key.categoryId,
                    countryId = key.countryId,
                    setType = "COMMEMORATIVE",
                    description = description,
                    startYear = years.minOrNull(),
                    endYear = years.maxOrNull(),
                    items =
                        items.map {
                            ReferenceItemCandidate(
                                id = it.id,
                                title = it.title,
                                issueYear = it.issue_year,
                                issueDate = it.issue_date,
                                faceValue = it.face_value,
                                faceValueNum = it.face_value_num,
                                catalogCode = it.catalog_code,
                                denominationSymbol = it.denomination_symbol,
                                denominationIsSymbolPrefix = it.denomination_is_symbol_prefix,
                                primaryImage = it.primary_image_path,
                                images = it.all_images_string.split("|||").filter { img -> img.isNotBlank() },
                            )
                        }.sortedWith(ReferenceItemCandidateComparator),
                ),
            )
        }
        return candidates
    }

    private suspend fun discoverDatasetCandidates(categoryId: String?): List<SuggestedSetCandidate> {
        val savedRepo = savedDatasetsRepository ?: return emptyList()
        val refRepo = referenceItemsRepository ?: return emptyList()
        val candidates = mutableListOf<SuggestedSetCandidate>()

        val datasets =
            if (categoryId != null) {
                savedRepo.getDatasetsByCategory(categoryId)
            } else {
                savedRepo.getAllDatasets()
            }

        for (dataset in datasets) {
            if (dataset.target.equals("INVENTORY", ignoreCase = true)) continue
            val trimmedName = dataset.name.trim()
            if (trimmedName.isEmpty()) continue

            val matchingItems =
                refRepo.searchReferenceItemsPaged(
                    query = dataset.queryString,
                    limit = 10000L,
                    offset = 0L,
                    categoryId = dataset.categoryId.ifBlank { categoryId },
                    sortQuery = dataset.sortQuery,
                ).firstOrNull() ?: emptyList()

            if (matchingItems.size < 2) continue

            val years = matchingItems.mapNotNull { it.issueYear }
            val countryIds = matchingItems.mapNotNull { it.countryId?.value }.distinct()
            val candidateCountryId = if (countryIds.size == 1) countryIds.first() else null

            candidates.add(
                SuggestedSetCandidate(
                    name = trimmedName,
                    categoryId = dataset.categoryId.ifBlank { categoryId ?: "" },
                    countryId = candidateCountryId,
                    setType = "CUSTOM",
                    description = "Discovered from saved dataset '$trimmedName' (${matchingItems.size} items)",
                    startYear = years.minOrNull(),
                    endYear = years.maxOrNull(),
                    items =
                        matchingItems.map { item ->
                            ReferenceItemCandidate(
                                id = item.id,
                                title = item.title,
                                issueYear = item.issueYear,
                                issueDate = item.issueDate,
                                faceValue = item.faceValue,
                                faceValueNum = item.faceValueNum,
                                catalogCode = item.catalogCode,
                                denominationSymbol = item.denominationSymbol,
                                denominationIsSymbolPrefix = if (item.denominationIsSymbolPrefix) 1L else 0L,
                                primaryImage = item.primaryImage,
                                images = item.images,
                            )
                        }.sortedWith(ReferenceItemCandidateComparator),
                ),
            )
        }
        return candidates
    }

    companion object {
        private val COLNECT_TILDE_YEAR_RANGE_REGEX =
            Regex("""(\d{4})\s*~\s*(\d{4}|Today|present)\b""", RegexOption.IGNORE_CASE)

        private val COLNECT_YEAR_RANGE_ORDINAL_REGEX =
            Regex(
                """^(\d{4}\s*[–-]\s*(?:\d{4}|Today|present)\s*[–-]\s*)\d+(?:st|nd|rd|th)\s+""" +
                    """(?!(?:Anniversary|Birthday|Centenary|Century|Congress|Conference|Edition|Exhibition|Festival|Issue|Jubilee|Olympiad|Olympic|Series)\b)""",
                RegexOption.IGNORE_CASE,
            )

        private val COLNECT_SINGLE_YEAR_RULER_ORDINAL_REGEX =
            Regex(
                """^(\d{4}\s*[–-]\s*)\d+(?:st|nd|rd|th)\s+""" +
                    """(?=(?:King|Queen|Emperor|Empress|Prince|Princess|Duke|Grand\s+Duke|Tsar|Czar|Kaiser|Shah|Sultan|Pope|President|Republic|Commonwealth|Protectorate|Regency)\b)""",
                RegexOption.IGNORE_CASE,
            )

        /**
         * Normalizes raw catalog series names into cleaner set names for auto-discovery.
         *
         * Specifically:
         * - Converts Colnect tilde date ranges (`1936~1952`) to hyphenated ranges (`1936-1952`).
         * - Strips Colnect's chronological catalog-sort ordinals after a reign/period year prefix
         *   (e.g., `1936-1952 - 11th King George VI` -> `1936-1952 - King George VI`), while
         *   preserving legitimate ordinals such as `50th Anniversary` or `2nd Issue`.
         *
         * @param rawName Raw series name from catalog metadata.
         * @return Cleaned set name.
         */
        fun normalizeDiscoveredSetName(rawName: String): String {
            var cleaned = rawName.trim()
            if (cleaned.isEmpty()) return cleaned

            cleaned =
                COLNECT_TILDE_YEAR_RANGE_REGEX.replace(cleaned) { match ->
                    "${match.groupValues[1]}-${match.groupValues[2]}"
                }
            cleaned = COLNECT_YEAR_RANGE_ORDINAL_REGEX.replaceFirst(cleaned, "$1")
            cleaned = COLNECT_SINGLE_YEAR_RULER_ORDINAL_REGEX.replaceFirst(cleaned, "$1")
            return cleaned.replace(Regex("""\s{2,}"""), " ").trim()
        }

        /**
         * Pure function filtering duplicate candidates against existing confirmed sets.
         *
         * @param candidates Proposed candidate sets.
         * @param existingSetNames Lowercase names of existing confirmed sets.
         * @param existingSetItemSets Sets of reference item IDs belonging to existing sets.
         * @return Deduplicated list of candidates.
         */
        fun filterDuplicates(
            candidates: List<SuggestedSetCandidate>,
            existingSetNames: Set<String>,
            existingSetItemSets: List<Set<String>>,
        ): List<SuggestedSetCandidate> {
            val result = mutableListOf<SuggestedSetCandidate>()
            val seenSignatures = mutableSetOf<String>()
            val seenBatchItemSets = mutableListOf<Set<String>>()
            val allExistingSetItemIds = existingSetItemSets.flatten().toSet()

            for (candidate in candidates) {
                // Remove items that are already part of existing confirmed sets
                val unassignedItems = candidate.items.filter { !allExistingSetItemIds.contains(it.id) }
                if (unassignedItems.size < 2) continue

                val candidateItemIds = unassignedItems.map { it.id }.toSet()

                // Check if an existing set already has this exact name
                if (existingSetNames.contains(candidate.name.trim().lowercase())) {
                    continue
                }

                // Check if all items in candidate already belong to an existing set
                val alreadyCovered =
                    existingSetItemSets.any { existingItems ->
                        existingItems.containsAll(candidateItemIds)
                    }
                if (alreadyCovered) continue

                // Deduplicate within the candidate batch: avoid suggesting the same items from multiple heuristics
                val alreadyInBatch =
                    seenBatchItemSets.any { batchItems ->
                        batchItems.containsAll(candidateItemIds) || candidateItemIds.containsAll(batchItems)
                    }
                if (alreadyInBatch) continue

                // Deduplicate within the candidate batch itself
                val signature = "${candidate.categoryId}::${candidate.countryId}::${candidate.name.trim().lowercase()}"
                if (!seenSignatures.add(signature)) continue

                seenBatchItemSets.add(candidateItemIds)
                val years = unassignedItems.mapNotNull { it.issueYear }
                result.add(
                    candidate.copy(
                        items = unassignedItems,
                        startYear = years.minOrNull() ?: candidate.startYear,
                        endYear = years.maxOrNull() ?: candidate.endYear,
                        description = updateDescriptionItemCount(candidate.description, unassignedItems.size),
                    ),
                )
            }

            return result
        }

        private fun updateDescriptionItemCount(
            description: String?,
            count: Int,
        ): String? {
            if (description == null) return null
            return description.replace(Regex("\\(\\d+ items\\)"), "($count items)")
        }
    }
}

private data class SeriesCandidateGroupKey(
    val categoryId: String,
    val countryId: String?,
    val seriesName: String,
)

private data class CommemorativeCandidateGroupKey(
    val categoryId: String,
    val countryId: String?,
    val issueDate: String,
    val seriesName: String?,
)
