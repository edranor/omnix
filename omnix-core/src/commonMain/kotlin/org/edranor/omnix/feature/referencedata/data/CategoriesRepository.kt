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

@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.referencedata.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.edranor.omnix.core.eventbus.AppEventBus
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.domain.repository.DatabaseSettingsRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CategorySummaryModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

typealias CategoriesRepository = org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository

/**
 * Repository for managing category reference data in the database.
 * Handles CRUD operations for categories like stamps, coins, banknotes, etc.
 */
@OptIn(ExperimentalUuidApi::class)
class CategoriesRepositoryImpl(
    private val database: OmnixDatabase,
    private val categoryGradingDefaultsManager: org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager,
    private val databaseSettingsRepository: DatabaseSettingsRepository? = null,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val settingsRepository: org.edranor.omnix.domain.repository.SettingsRepository? = null,
    private val appEventBus: AppEventBus = org.edranor.omnix.data.repository.DatabaseSettingsEventBus.defaultInstance,
) : CategoriesRepository {
    private val queries = database.collectiblesQueries

    private var overridesCache: org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverrides? = null

    private fun getOverrides(): org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverrides {
        if (overridesCache == null) {
            val manager = org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverridesManager(settingsRepository)
            val allOverrides = manager.getAllOverrides()

            val allCategories = allOverrides.flatMap { it.categories }
            val globalDefault = allOverrides.firstNotNullOfOrNull { it.globalDefaultCatalog }
            val allPublishers = allOverrides.flatMap { it.publishers }.distinctBy { it.code }
            overridesCache =
                org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverrides(
                    globalDefaultCatalog = globalDefault,
                    categories = allCategories,
                    countries = emptyList(),
                    denominations = emptyList(),
                    locations = allOverrides.flatMap { it.locations },
                    publishers = allPublishers,
                )
        }
        return overridesCache!!
    }

    /**
     * Ensures a category exists in the database by its code. If it doesn't exist, it inserts it with a UUID and the default UI schema.
     * Returns the category ID (either existing or newly created).
     */
    override fun ensureCategoryExists(
        code: String,
        name: String,
        defaultCatalogId: String?,
    ): String {
        val existing = getCategoryByCodeOrName(code) ?: getCategoryByCodeOrName(name)
        val overrideCatalog =
            getOverrides().categories.find {
                it.code.equals(code, ignoreCase = true) || it.name.equals(name, ignoreCase = true)
            }?.defaultCatalog
        val finalCatalogId = resolvePublisherId(overrideCatalog ?: defaultCatalogId ?: getOverrides().globalDefaultCatalog)

        if (existing != null) {
            if (existing.defaultCatalogId == null && finalCatalogId != null) {
                queries.updateCategory(
                    existing.code ?: code,
                    existing.name,
                    existing.schemaDefinition,
                    existing.inventorySchemaDefinition,
                    finalCatalogId,
                    existing.id,
                )
            }
            return existing.id
        }

        val customPath = databaseSettingsRepository?.getSetting("default_layouts_location")
        val factorySchema = org.edranor.omnix.feature.catalog.domain.LayoutDefaultsManager().getFactoryLayouts(name, customPath).schemaDefinition ?: "[]"
        val schemaToInsert = factorySchema
        val inventorySchemaToInsert =
            categoryGradingDefaultsManager.getDefaultInventorySchemaJson(
                code,
            )

        val newId = Uuid.random().toString()
        queries.insertCategory(newId, code, name, schemaToInsert, inventorySchemaToInsert, finalCatalogId)

        insertDefaultConditions(newId, code)
        queries.normalizeLocationCategoryId(newId, code, name)

        return newId
    }

    private fun resolvePublisherId(catalogIdOrCode: String?): String? {
        if (catalogIdOrCode.isNullOrBlank()) return null

        queries.getPublisherById(catalogIdOrCode).executeAsOneOrNull()?.let { return it.id }
        queries.getPublisherByCodeOrName(catalogIdOrCode).executeAsOneOrNull()?.let { return it.id }

        val pubOverride = getOverrides().publishers.find { it.code.equals(catalogIdOrCode, true) }
        val pubName = pubOverride?.name ?: catalogIdOrCode
        val pubId = "cat_${catalogIdOrCode.hashCode().toUInt()}"
        val isPricing =
            when {
                pubOverride != null -> if (pubOverride.isPricingCatalog) 1L else 0L
                catalogIdOrCode.equals("Col", ignoreCase = true) || catalogIdOrCode.equals("Colnect", ignoreCase = true) -> 0L
                else -> 1L
            }
        queries.insertPublisher(pubId, catalogIdOrCode, pubName, isPricing)
        return queries.getPublisherByCodeOrName(catalogIdOrCode).executeAsOneOrNull()?.id
    }

    private fun insertDefaultConditions(
        categoryId: String,
        categoryCode: String,
    ) {
        val conditions = categoryGradingDefaultsManager.getDefaultConditions(categoryCode)

        conditions.forEach { condition ->
            queries.insertCondition(condition.code, condition.description, categoryId)
        }
    }

    /**
     * Inserts or updates a category in the database.
     */
    override fun upsertCategory(category: org.edranor.omnix.feature.referencedata.domain.CategoryModel) {
        val existing = category.code?.let { getCategoryByCodeOrName(it) } ?: getCategoryByCodeOrName(category.name)

        val finalId = existing?.id ?: category.id
        val finalCode = category.code ?: existing?.code ?: category.name.lowercase().replace(Regex("[^a-z0-9]"), "_")
        val overrideCatalog = getOverrides().categories.find { cat -> cat.code == finalCode }?.defaultCatalog
        val catalogToUse = overrideCatalog ?: category.defaultCatalogId ?: existing?.defaultCatalogId
        val finalCatalogId = resolvePublisherId(catalogToUse)

        val finalDisplayName = category.displayName ?: existing?.displayName
        queries.upsertCategoryWithDisplayName(
            finalId,
            finalCode,
            category.name,
            category.schemaDefinition,
            category.inventorySchemaDefinition,
            finalCatalogId,
            finalDisplayName,
        )
        val finalEditionYear = category.defaultEditionYear ?: existing?.defaultEditionYear
        queries.updateCategoryDefaultEditionYear(finalEditionYear?.toLong(), finalId)
        if (existing == null) {
            insertDefaultConditions(finalId, finalCode)
        }
    }

    override fun getAllCategories(
        limit: Long,
        offset: Long,
    ): Flow<List<CategoryModel>> {
        return queries.getAllCategories(limit, offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel(categoryGradingDefaultsManager) } }
    }

    override fun addCategory(
        code: String?,
        name: String,
        schemaDefinition: String?,
        defaultCatalogId: String?,
        displayName: String?,
        defaultEditionYear: Int?,
    ) {
        val finalCode = if (code.isNullOrBlank()) name.lowercase().replace(Regex("[^a-z0-9]"), "_") else code
        val existing = getCategoryByCodeOrName(finalCode) ?: getCategoryByCodeOrName(name)
        if (existing != null) return

        val newId = Uuid.random().toString()
        val overrideCatalog = getOverrides().categories.find { it.code == finalCode }?.defaultCatalog
        val finalCatalogId = resolvePublisherId(overrideCatalog ?: defaultCatalogId)
        val factorySchema =
            if (databaseSettingsRepository != null) {
                org.edranor.omnix.feature.catalog.domain.LayoutDefaultsManager().getFactoryLayouts(name).schemaDefinition ?: "[]"
            } else {
                "[]"
            }
        val finalSchema = if (schemaDefinition.isNullOrBlank() || schemaDefinition == "[]") factorySchema else schemaDefinition
        val inventorySchemaToInsert =
            categoryGradingDefaultsManager.getDefaultInventorySchemaJson(
                finalCode,
            )

        queries.insertCategoryWithDisplayName(
            newId,
            finalCode,
            name,
            finalSchema,
            inventorySchemaToInsert,
            finalCatalogId,
            displayName?.takeIf { it.isNotBlank() },
        )
        if (finalCatalogId != null && defaultEditionYear != null) {
            queries.updateCategoryDefaultEditionYear(defaultEditionYear.toLong(), newId)
        }
        insertDefaultConditions(newId, finalCode)
        queries.normalizeLocationCategoryId(newId, finalCode, name)
    }

    override fun updateCategory(
        id: String,
        code: String?,
        name: String,
        schemaDefinition: String?,
        defaultCatalogId: String?,
        inventorySchemaDefinition: String?,
        displayName: String?,
        defaultEditionYear: Int?,
    ) {
        val finalCatalogId = resolvePublisherId(defaultCatalogId)
        val existing = getCategoryById(id)
        val finalCode = code ?: existing?.code ?: name.lowercase().replace(Regex("[^a-z0-9]"), "_")
        val finalSchema = schemaDefinition ?: existing?.schemaDefinition ?: "[]"
        val invSchema = inventorySchemaDefinition ?: existing?.inventorySchemaDefinition ?: "[]"
        val finalDisplayName = displayName ?: existing?.displayName
        queries.updateCategoryWithDisplayName(
            finalCode,
            name,
            finalSchema,
            invSchema,
            finalCatalogId,
            finalDisplayName?.takeIf { it.isNotBlank() },
            id,
        )
        queries.updateCategoryDefaultEditionYear(
            if (finalCatalogId != null) defaultEditionYear?.toLong() else null,
            id,
        )
        appEventBus.notifyCategoryUpdated(id)
    }

    override fun updateCategorySchema(
        id: String,
        code: String?,
        name: String,
        schema: List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>,
        defaultCatalogId: String?,
    ) {
        val schemaStr =
            kotlinx.serialization.json.Json.encodeToString(
                kotlinx.serialization.builtins.ListSerializer(org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer()),
                schema,
            )
        val existing = getCategoryById(id)
        updateCategory(
            id = id,
            code = code,
            name = name,
            schemaDefinition = schemaStr,
            defaultCatalogId = defaultCatalogId,
            defaultEditionYear = existing?.defaultEditionYear,
        )
    }

    override fun updateCategoryInventorySchema(
        id: String,
        code: String?,
        name: String,
        inventorySchema: List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>,
        defaultCatalogId: String?,
    ) {
        val schemaStr =
            kotlinx.serialization.json.Json.encodeToString(
                kotlinx.serialization.builtins.ListSerializer(org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer()),
                inventorySchema,
            )
        val existing = getCategoryById(id)
        updateCategory(
            id = id,
            code = code,
            name = name,
            schemaDefinition = existing?.schemaDefinition,
            defaultCatalogId = defaultCatalogId,
            inventorySchemaDefinition = schemaStr,
            defaultEditionYear = existing?.defaultEditionYear,
        )
    }

    override fun deleteCategory(id: String) {
        queries.transaction {
            queries.deleteInventoryItemFinancialByCategoryId(id)
            queries.deleteInventoryItemLocationQuantityByCategoryId(id)
            queries.deleteInventoryItemStorefrontByCategoryId(id)
            queries.deleteInventoryItemImagesByCategoryId(id)
            queries.deleteInventoryItemCertificationByCategoryId(id)
            queries.deleteInventoryItemsByCategoryId(id)
            queries.deleteCategory(id)
        }
    }

    override fun countCategoryItems(categoryId: String): Long {
        return queries.countCategoryItems(categoryId).executeAsOne()
    }

    override fun getCategoryById(id: String): CategoryModel? {
        return queries.getAllCategories(1000, 0).executeAsList().find { it.id == id }?.toDomainModel(categoryGradingDefaultsManager)
    }

    override fun getCategoryByCode(code: String): CategoryModel? {
        return queries.getCategoryByCode(code).executeAsOneOrNull()?.toDomainModel(categoryGradingDefaultsManager)
    }

    override fun getCategoryByName(name: String): CategoryModel? {
        return queries.getCategoryByName(name).executeAsOneOrNull()?.toDomainModel(categoryGradingDefaultsManager)
    }

    override fun getCategoryByCodeOrName(query: String): CategoryModel? {
        return queries.getCategoryByCodeOrName(query).executeAsOneOrNull()?.toDomainModel(categoryGradingDefaultsManager)
    }

    override fun getAllCategorySummaries(): Flow<List<CategorySummaryModel>> {
        return queries.getAllCategorySummaries()
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel(categoryGradingDefaultsManager) } }
    }

    override fun getCategorySummaryById(id: String): Flow<CategorySummaryModel?> {
        return queries.getCategorySummaryById(id)
            .asFlow()
            .mapToOneOrNull(dispatcher)
            .map { it?.toDomainModel(categoryGradingDefaultsManager) }
    }

    override fun getCategorySummaryByCode(code: String): Flow<CategorySummaryModel?> {
        return queries.getCategorySummaryByCode(code)
            .asFlow()
            .mapToOneOrNull(dispatcher)
            .map { it?.toDomainModel(categoryGradingDefaultsManager) }
    }

    override fun getCategorySummaryByIdSync(id: String): CategorySummaryModel? {
        return queries.getCategorySummaryById(id).executeAsOneOrNull()?.toDomainModel(categoryGradingDefaultsManager)
    }

    override fun getCategorySummaryByCodeSync(code: String): CategorySummaryModel? {
        return queries.getCategorySummaryByCode(code).executeAsOneOrNull()?.toDomainModel(categoryGradingDefaultsManager)
    }
}

/**
 * Factory function creating a [CategoriesRepository] instance.
 */
fun CategoriesRepository(
    database: OmnixDatabase,
    categoryGradingDefaultsManager: org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager,
    databaseSettingsRepository: DatabaseSettingsRepository? = null,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
    settingsRepository: org.edranor.omnix.domain.repository.SettingsRepository? = null,
    appEventBus: AppEventBus = org.edranor.omnix.data.repository.DatabaseSettingsEventBus.defaultInstance,
): CategoriesRepository =
    CategoriesRepositoryImpl(
        database,
        categoryGradingDefaultsManager,
        databaseSettingsRepository,
        dispatcher,
        settingsRepository,
        appEventBus,
    )
