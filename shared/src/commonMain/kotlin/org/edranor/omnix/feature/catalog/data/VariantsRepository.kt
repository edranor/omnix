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
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.VariantNormalizer
import org.edranor.omnix.feature.catalog.domain.repository.VariantsRepository
import org.edranor.omnix.feature.catalog.domain.toDomainModel
import org.edranor.omnix.importer.ColnectVariantNormalizer

typealias VariantsRepository = org.edranor.omnix.feature.catalog.domain.repository.VariantsRepository

/**
 * Repository implementation for managing collectible variant relationships.
 */
class VariantsRepositoryImpl(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val normalizer: VariantNormalizer = ColnectVariantNormalizer(),
) : VariantsRepository {
    private val queries = database.collectiblesQueries

    override fun getMajorVariants(
        sourceId: String,
        sourceRef: String,
    ): Flow<List<ReferenceItemModel>> {
        return queries.getMajorVariants(
            rootDataSourceId = sourceId,
            rootDataSourceItemId = sourceRef,
            limit = 100,
            offset = 0,
        )
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override fun getMinorVariants(
        sourceId: String,
        sourceRef: String,
    ): Flow<List<ReferenceItemModel>> {
        return queries.getMinorVariants(
            rootDataSourceId = sourceId,
            rootDataSourceItemId = sourceRef,
            limit = 100,
            offset = 0,
        )
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override fun getOverprintVariants(
        sourceId: String,
        sourceRef: String,
    ): Flow<List<ReferenceItemModel>> {
        return queries.getOverprintVariants(
            rootDataSourceId = sourceId,
            rootDataSourceItemId = sourceRef,
            limit = 100,
            offset = 0,
        )
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override suspend fun normalizeMinorVariantRoots() =
        withContext(dispatcher) {
            queries.transaction {
                val allItems = queries.getAllReferenceItems(9999999, 0).executeAsList()
                val updates = normalizer.computeMinorVariantUpdates(allItems)
                for (update in updates) {
                    val rootRef = update.rootDataSourceItemId
                    if (!rootRef.isNullOrBlank()) {
                        queries.insertReferenceItemVariant(
                            reference_item_id = update.referenceItemId,
                            variant_type = update.variantType,
                            root_data_source_id = update.rootDataSourceId,
                            root_data_source_item_id = rootRef,
                        )
                    } else {
                        queries.deleteReferenceItemVariantByType(
                            reference_item_id = update.referenceItemId,
                            variant_type = update.variantType,
                        )
                    }
                }
            }
        }

    override fun insertVariant(
        referenceItemId: String,
        variantType: String,
        rootDataSourceId: String?,
        rootDataSourceItemId: String,
    ) {
        queries.insertReferenceItemVariant(
            reference_item_id = referenceItemId,
            variant_type = variantType,
            root_data_source_id = rootDataSourceId,
            root_data_source_item_id = rootDataSourceItemId,
        )
    }

    override fun deleteVariantsForItem(referenceItemId: String) {
        queries.deleteReferenceItemVariants(referenceItemId)
    }

    override fun deleteVariantByType(
        referenceItemId: String,
        variantType: String,
    ) {
        queries.deleteReferenceItemVariantByType(
            reference_item_id = referenceItemId,
            variant_type = variantType,
        )
    }
}

/**
 * Factory function for creating a [VariantsRepository] instance.
 */
fun VariantsRepository(
    database: OmnixDatabase,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
    normalizer: VariantNormalizer = ColnectVariantNormalizer(),
): VariantsRepository = VariantsRepositoryImpl(database, dispatcher, normalizer)
