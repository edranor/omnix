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

package org.edranor.omnix.feature.catalog.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.database.Theme
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.ThemeInventoryMetrics
import org.edranor.omnix.feature.catalog.domain.ThemeModel
import org.edranor.omnix.feature.catalog.domain.repository.ThemeRepository
import org.edranor.omnix.feature.inventory.data.toDomainModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus

/**
 * SQLDelight implementation of [ThemeRepository] managing themes, item-theme relations, and thematic metrics.
 */
class ThemeRepositoryImpl(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ThemeRepository {
    private val queries = database.collectiblesQueries

    override fun getAllThemesFlow(): Flow<List<ThemeModel>> =
        queries.getAllThemes()
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }

    override suspend fun getAllThemes(): List<ThemeModel> =
        withContext(dispatcher) {
            queries.getAllThemes().executeAsList().map { it.toDomainModel() }
        }

    override suspend fun getThemeById(id: String): ThemeModel? =
        withContext(dispatcher) {
            queries.getThemeById(id).executeAsOneOrNull()?.toDomainModel()
        }

    override suspend fun insertTheme(theme: ThemeModel): Unit =
        withContext(dispatcher) {
            queries.insertTheme(
                id = theme.id,
                name = theme.name,
                parent_theme_id = theme.parentThemeId,
                description = theme.description,
                created_at = theme.createdAt,
            )
        }

    override suspend fun updateTheme(theme: ThemeModel): Unit =
        withContext(dispatcher) {
            queries.updateTheme(
                id = theme.id,
                name = theme.name,
                parent_theme_id = theme.parentThemeId,
                description = theme.description,
            )
        }

    override suspend fun deleteTheme(id: String): Unit =
        withContext(dispatcher) {
            database.transaction {
                queries.deleteReferenceItemThemesByThemeId(id)
                queries.deleteTheme(id)
            }
        }

    override suspend fun getThemesForReferenceItem(referenceItemId: String): List<ThemeModel> =
        withContext(dispatcher) {
            queries.getThemesForReferenceItem(referenceItemId).executeAsList().map { it.toDomainModel() }
        }

    override fun getThemesForReferenceItemFlow(referenceItemId: String): Flow<List<ThemeModel>> =
        queries.getThemesForReferenceItem(referenceItemId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }

    override suspend fun addItemsToTheme(
        themeId: String,
        referenceItemIds: List<String>,
    ): Unit =
        withContext(dispatcher) {
            database.transaction {
                for (itemId in referenceItemIds) {
                    queries.insertReferenceItemTheme(itemId, themeId)
                }
            }
        }

    override suspend fun removeItemFromTheme(
        themeId: String,
        referenceItemId: String,
    ): Unit =
        withContext(dispatcher) {
            queries.deleteReferenceItemTheme(referenceItemId, themeId)
        }

    override suspend fun removeThemesFromItem(referenceItemId: String): Unit =
        withContext(dispatcher) {
            queries.deleteThemesForReferenceItem(referenceItemId)
        }

    override suspend fun getReferenceItemsForTheme(themeId: String): List<ReferenceItemModel> =
        withContext(dispatcher) {
            val themeIds = getDescendantThemeIds(themeId)
            queries.getReferenceItemsForTheme(themeIds).executeAsList().map { it.toDomainModel() }
        }

    override suspend fun getMissingReferenceItemsForTheme(themeId: String): List<ReferenceItemModel> =
        withContext(dispatcher) {
            val themeIds = getDescendantThemeIds(themeId)
            queries.getMissingReferenceItemsForTheme(themeIds).executeAsList().map { it.toDomainModel() }
        }

    override suspend fun getInventoryCountsByTheme(): Map<String, ThemeInventoryMetrics> =
        withContext(dispatcher) {
            val allThemes = queries.getAllThemes().executeAsList()
            val raw =
                queries.getInventoryCountsByTheme().executeAsList().associate { row ->
                    row.theme_id to
                        ThemeInventoryMetrics(
                            themeId = row.theme_id,
                            totalCatalogItems = row.total_catalog_items,
                            ownedDistinctItems = row.owned_distinct_items,
                            ownedCopyCount = row.owned_copy_count,
                            wantedCopyCount = row.wanted_copy_count,
                            totalOwnedValue = (row.total_owned_value as? Double) ?: ((row.total_owned_value as? Number)?.toDouble() ?: 0.0),
                            totalCost = (row.total_cost as? Double) ?: ((row.total_cost as? Number)?.toDouble() ?: 0.0),
                        )
                }
            rollupMetrics(raw, allThemes)
        }

    override fun getInventoryCountsByThemeFlow(): Flow<Map<String, ThemeInventoryMetrics>> =
        queries.getInventoryCountsByTheme()
            .asFlow()
            .mapToList(dispatcher)
            .map { list ->
                val allThemes = queries.getAllThemes().executeAsList()
                val raw =
                    list.associate { row ->
                        row.theme_id to
                            ThemeInventoryMetrics(
                                themeId = row.theme_id,
                                totalCatalogItems = row.total_catalog_items,
                                ownedDistinctItems = row.owned_distinct_items,
                                ownedCopyCount = row.owned_copy_count,
                                wantedCopyCount = row.wanted_copy_count,
                                totalOwnedValue = (row.total_owned_value as? Double) ?: ((row.total_owned_value as? Number)?.toDouble() ?: 0.0),
                                totalCost = (row.total_cost as? Double) ?: ((row.total_cost as? Number)?.toDouble() ?: 0.0),
                            )
                    }
                rollupMetrics(raw, allThemes)
            }

    override suspend fun getInventoryItemsForTheme(
        themeId: String,
        status: InventoryStatus?,
    ): List<InventoryItemModel> =
        withContext(dispatcher) {
            val themeIds = getDescendantThemeIds(themeId)
            queries.getInventoryItemsForTheme(
                themeIds = themeIds,
                status = status?.name,
            ).executeAsList().map { it.toDomainModel() }
        }

    private fun getDescendantThemeIds(themeId: String): List<String> {
        val all = queries.getAllThemes().executeAsList()
        val byParent = all.groupBy { it.parent_theme_id }
        val result = mutableSetOf<String>()
        val queue = ArrayDeque<String>()
        queue.add(themeId)
        result.add(themeId)
        while (queue.isNotEmpty()) {
            val curr = queue.removeFirst()
            byParent[curr].orEmpty().forEach { child ->
                if (result.add(child.id)) {
                    queue.add(child.id)
                }
            }
        }
        return result.toList()
    }

    private fun rollupMetrics(
        rawMetrics: Map<String, ThemeInventoryMetrics>,
        allThemes: List<Theme>,
    ): Map<String, ThemeInventoryMetrics> {
        val byParent = allThemes.groupBy { it.parent_theme_id }

        fun getDescendants(themeId: String): Set<String> {
            val result = mutableSetOf<String>()
            val queue = ArrayDeque<String>()
            queue.add(themeId)
            while (queue.isNotEmpty()) {
                val curr = queue.removeFirst()
                byParent[curr].orEmpty().forEach { child ->
                    if (result.add(child.id)) {
                        queue.add(child.id)
                    }
                }
            }
            return result
        }

        return allThemes.associate { theme ->
            val descendants = getDescendants(theme.id)
            if (descendants.isEmpty()) {
                val m = rawMetrics[theme.id] ?: ThemeInventoryMetrics(themeId = theme.id)
                theme.id to m
            } else {
                val allScopeIds = (descendants + theme.id).toList()
                val distinctRefItems = queries.getReferenceItemIdsForTheme(allScopeIds).executeAsList()
                val invItems = queries.getInventoryItemsForTheme(allScopeIds, null).executeAsList()
                val ownedInv = invItems.filter { it.status == "OWNED" }
                val wantedInv = invItems.filter { it.status == "WANTED" }
                val totalOwnedVal = ownedInv.mapNotNull { it.current_value }.sum()
                val totalCostVal = ownedInv.mapNotNull { it.purchase_price }.sum()
                val ownedDistinctCount = ownedInv.map { it.reference_item_id }.distinct().size.toLong()

                theme.id to
                    ThemeInventoryMetrics(
                        themeId = theme.id,
                        totalCatalogItems = distinctRefItems.size.toLong(),
                        ownedDistinctItems = ownedDistinctCount,
                        ownedCopyCount = ownedInv.size.toLong(),
                        wantedCopyCount = wantedInv.size.toLong(),
                        totalOwnedValue = totalOwnedVal,
                        totalCost = totalCostVal,
                    )
            }
        }
    }

    private fun Theme.toDomainModel(): ThemeModel =
        ThemeModel(
            id = id,
            name = name,
            parentThemeId = parent_theme_id,
            description = description,
            createdAt = created_at,
        )
}
