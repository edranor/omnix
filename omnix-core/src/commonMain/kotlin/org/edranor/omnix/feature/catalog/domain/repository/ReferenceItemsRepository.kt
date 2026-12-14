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

package org.edranor.omnix.feature.catalog.domain.repository

import kotlinx.coroutines.flow.Flow
import org.edranor.omnix.feature.catalog.domain.CatalogReference
import org.edranor.omnix.feature.catalog.domain.DataSourceModel
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.inventory.domain.InventorySummaryModel

/**
 * Domain interface for managing collectible reference items.
 */
@Suppress("TooManyFunctions")
interface ReferenceItemsRepository {
    /**
     * Retrieves a paged list of reference items.
     *
     * @param limit Maximum number of records.
     * @param offset Starting offset.
     * @param categoryId Optional category ID filter.
     * @return Flow emitting list of [ReferenceItemModel].
     */
    fun getReferenceItemsPaged(
        limit: Long,
        offset: Long,
        categoryId: String? = null,
    ): Flow<List<ReferenceItemModel>>

    /**
     * Retrieves all reference items with simple pagination.
     *
     * @param limit Maximum number of records.
     * @param offset Starting offset.
     * @return Flow emitting list of [ReferenceItemModel].
     */
    fun getAllReferenceItems(
        limit: Long = 1000,
        offset: Long = 0,
    ): Flow<List<ReferenceItemModel>>

    /**
     * Searches reference items by query with pagination and optional sorting.
     *
     * @param query Search query string.
     * @param limit Maximum number of records.
     * @param offset Starting offset.
     * @param categoryId Optional category ID filter.
     * @param sortQuery Optional sort query string.
     * @return Flow emitting matching [ReferenceItemModel] list.
     */
    fun searchReferenceItemsPaged(
        query: String,
        limit: Long,
        offset: Long,
        categoryId: String? = null,
        sortQuery: String? = null,
    ): Flow<List<ReferenceItemModel>>

    /**
     * Searches reference items by query with optional sorting and category filter,
     * returning only the matching item IDs.
     *
     * @param query Search query string.
     * @param categoryId Optional category ID filter.
     * @param sortQuery Optional sort query string.
     * @return Flow emitting matching item IDs in order.
     */
    fun searchReferenceItemIds(
        query: String,
        categoryId: String? = null,
        sortQuery: String? = null,
    ): Flow<List<String>>

    /**
     * Returns a flow emitting the total count of reference items for a category.
     *
     * @param categoryId Optional category ID filter.
     * @return Flow emitting item count.
     */
    fun getReferenceItemsCount(categoryId: String? = null): Flow<Long>

    /**
     * Returns a flow emitting reference item counts grouped by country ID (or null for unassigned).
     *
     * @param categoryId Optional category ID filter.
     * @return Flow emitting a map of country ID to item count.
     */
    fun getItemCountsByCountry(categoryId: String? = null): Flow<Map<String?, Long>>

    /**
     * Returns a flow emitting reference item counts grouped by section ID.
     *
     * @param categoryId Optional category ID filter.
     * @return Flow emitting a map of section ID to item count.
     */
    fun getItemCountsBySection(categoryId: String? = null): Flow<Map<String, Long>>

    /**
     * Retrieves reference item counts grouped by country ID and section ID.
     *
     * @param categoryId Optional category ID filter.
     * @return Flow emitting a map where the key is Pair(countryId, sectionId) and value is item count.
     */
    fun getItemCountsByCountryAndSection(categoryId: String? = null): Flow<Map<Pair<String?, String>, Long>>

    /**
     * Returns a flow emitting the matching item count for a search query.
     *
     * @param query Search query string.
     * @param categoryId Optional category ID filter.
     * @return Flow emitting matching count.
     */
    fun searchReferenceItemsCount(
        query: String,
        categoryId: String? = null,
    ): Flow<Long>

    /**
     * Observes a reference item by its unique ID.
     *
     * @param id The reference item ID.
     * @return Flow emitting [ReferenceItemModel] or null if not found.
     */
    fun getReferenceItemById(id: String): Flow<ReferenceItemModel?>

    /**
     * Retrieves a reference item synchronously by its unique ID.
     *
     * @param id The reference item ID.
     * @return [ReferenceItemModel] or null if not found.
     */
    fun getReferenceItemByIdSync(id: String): ReferenceItemModel?

    /**
     * Observes a list of reference items by their unique IDs.
     *
     * @param ids The list of reference item IDs.
     * @return Flow emitting list of [ReferenceItemModel].
     */
    fun getReferenceItemsByIds(ids: List<String>): Flow<List<ReferenceItemModel>>

    /**
     * Looks up a reference item ID by external data source ID and external reference.
     *
     * @param sourceId The data source identifier.
     * @param sourceRef The item reference identifier in the source.
     * @return Reference item ID or null if not found.
     */
    fun getReferenceItemIdBySource(
        sourceId: String,
        sourceRef: String,
    ): String?

    /**
     * Finds reference item IDs that reference the given image filename in their details or images.
     *
     * @param fileName The image filename to search for.
     * @return List of matching reference item IDs.
     */
    fun findReferenceItemIdsByImageFilename(fileName: String): List<String>

    /**
     * Finds reference item IDs that match the given data source item ID (e.g. SKU).
     *
     * @param sourceRef The SKU or source item ID.
     * @return List of matching reference item IDs.
     */
    fun getReferenceItemIdsByDataSourceItemId(sourceRef: String): List<String>

    /**
     * Lightweight projection of reference items for building an in-memory bulk image matching index.
     */
    fun getReferenceItemsForBulkImageIndex(): List<org.edranor.omnix.feature.catalog.domain.BulkImageReferenceRow>? = null

    /**
     * Looks up a reference item ID by publisher code or name and code value.
     *
     * @param publisherCode The publisher code or name.
     * @param codeValue The catalog number or code value.
     * @param countryCode Optional country ISO code.
     * @param countryName Optional country display name.
     * @param categoryCode Optional category schema code or name.
     * @return Reference item ID or null if not found.
     */
    fun getReferenceItemIdByPublisherCode(
        publisherCode: String,
        codeValue: String,
        countryCode: String? = null,
        countryName: String? = null,
        categoryCode: String? = null,
    ): String?

    /**
     * Looks up a reference item ID by natural attributes (Country, Year, Title, Category).
     *
     * @param countryCode Optional country ISO code.
     * @param countryName Optional country display name.
     * @param issueYear Optional issue year.
     * @param title Collectible item title.
     * @param categoryCode Optional category schema code or name.
     * @param faceValue Optional raw or display face value (e.g. "1d", "½", "10 c").
     * @param faceValueNum Optional numeric face value (e.g. 0.5, 1.0, 10.0).
     * @return Reference item ID or null if not found.
     */
    fun getReferenceItemIdByNaturalKey(
        countryCode: String?,
        countryName: String?,
        issueYear: Long?,
        title: String? = null,
        categoryCode: String? = null,
        faceValue: String? = null,
        faceValueNum: Double? = null,
    ): String?

    /**
     * Resolves an existing reference item for EZEntry quick-add using natural identity fields,
     * including [additionalText] so distinct varieties/types remain separate and treating null/blank
     * titles consistently.
     *
     * @param countryCode Optional ISO country code.
     * @param countryName Optional country display name.
     * @param issueYear Optional issue year.
     * @param title Optional item title.
     * @param subject Optional item subject or depiction.
     * @param additionalText Optional variety/residual differentiator.
     * @param categoryCode Optional category schema code or name.
     * @param faceValue Optional display face value.
     * @param faceValueNum Optional numeric face value.
     * @return Matching reference item ID or null if not found.
     */
    fun findEzEntryReferenceItemId(
        countryCode: String?,
        countryName: String?,
        issueYear: Long?,
        title: String? = null,
        subject: String? = null,
        additionalText: String? = null,
        categoryCode: String? = null,
        faceValue: String? = null,
        faceValueNum: Double? = null,
    ): String? =
        getReferenceItemIdByNaturalKey(
            countryCode = countryCode,
            countryName = countryName,
            issueYear = issueYear,
            title = title,
            categoryCode = categoryCode,
            faceValue = faceValue,
            faceValueNum = faceValueNum,
        )

    /**
     * Returns all distinct detail JSON keys present in the database.
     *
     * @param categoryId Optional category ID filter.
     * @return List of distinct key names.
     */
    suspend fun getDistinctDetailKeys(categoryId: String? = null): List<String>

    /**
     * Returns distinct detail values for a specific detail key.
     *
     * @param key The detail field key name.
     * @param categoryId Optional category ID filter.
     * @return List of distinct value strings.
     */
    suspend fun getDistinctDetailValues(
        key: String,
        categoryId: String? = null,
    ): List<String>

    /**
     * Deletes a reference item by its ID.
     *
     * @param id Reference item ID to delete.
     */
    fun deleteReferenceItem(id: String)

    /**
     * Batch deletes reference items by their IDs.
     *
     * @param ids List of reference item IDs to delete.
     */
    fun deleteReferenceItems(ids: List<String>)

    /**
     * Retrieves autocomplete suggestions for a field and prefix query.
     *
     * @param field Field name to query.
     * @param query Prefix query string.
     * @param categoryId Optional category ID filter.
     * @return List of suggestion strings.
     */
    suspend fun getFieldSuggestions(
        field: String,
        query: String,
        categoryId: String?,
    ): List<String>

    /**
     * Deletes a category and all associated items.
     *
     * @param id Category ID to delete.
     */
    fun deleteCategory(id: String)

    /**
     * Updates an existing reference item with new core and dynamic details.
     */
    @Suppress("LongParameterList")
    suspend fun updateReferenceItem(
        id: String,
        title: String?,
        subject: String? = null,
        issueYear: Long?,
        issueDate: String?,
        issueDateNum: Long?,
        faceValue: String?,
        faceValueNum: Double? = null,
        faceValueInscription: String? = null,
        additionalText: String? = null,
        denominationId: String?,
        detailsJson: String,
        majorVariantRootSourceId: String? = null,
        majorVariantRootSourceRef: String? = null,
        minorVariantRootSourceId: String? = null,
        minorVariantRootSourceRef: String? = null,
        overprintRootSourceId: String? = null,
        overprintRootSourceRef: String? = null,
        catalogs: List<CatalogReference>? = null,
        countryId: String? = null,
        updateVariants: Boolean = true,
        sectionId: String? = null,
        updateSection: Boolean = false,
    )

    /**
     * Inserts a new reference item.
     *
     * @param item The reference item model to insert.
     */
    fun insertReferenceItem(item: ReferenceItemModel)

    /**
     * Updates the catalog section for a reference item.
     *
     * @param itemId Unique identifier of the reference item.
     * @param sectionId Target catalog section ID, or null to unassign.
     */
    fun updateReferenceItemSection(
        itemId: String,
        sectionId: String?,
    )

    /**
     * Resolves the matching catalog section ID for an item based on its category, country, and issue date/year.
     *
     * @param categoryId Category identifier.
     * @param countryId Optional country identifier.
     * @param issueDateNum Optional numerical issue date (e.g. YYYYMMDD).
     * @param issueYear Optional issue year.
     * @return Matching catalog section ID, or null if no section encompasses this temporal range.
     */
    fun resolveSectionId(
        categoryId: String,
        countryId: String?,
        issueDateNum: Long?,
        issueYear: Long?,
    ): String?

    /**
     * Looks up a catalog section ID by name or display name within a category and optional country.
     *
     * @param name Name or display name of the section.
     * @param categoryId Category identifier.
     * @param countryId Optional country identifier.
     * @return Catalog section ID, or null if not found.
     */
    fun getSectionIdByName(
        name: String,
        categoryId: String,
        countryId: String? = null,
    ): String?

    /**
     * Backfills missing catalog section IDs for reference items matching temporal sections.
     *
     * @param categoryId Optional category ID filter. When null, backfills all categories.
     */
    suspend fun backfillSectionIds(categoryId: String? = null)

    /**
     * Retrieves all dynamic detail field keys present in items belonging to the specified category.
     *
     * @param categoryId Category ID to inspect.
     * @return Set of unique dynamic field keys.
     */
    fun getDynamicKeysForCategory(categoryId: String): Set<String>

    /**
     * Executes a database transaction block.
     *
     * @param block The transactional lambda.
     */
    fun transaction(block: () -> Unit)

    /**
     * Observes inventory summaries for a specific reference item across user holdings.
     *
     * @param referenceItemId Reference item ID.
     * @return Flow emitting list of [InventorySummaryModel].
     */
    fun getInventorySummaryForReferenceItem(referenceItemId: String): Flow<List<InventorySummaryModel>>

    /**
     * Reapplies dynamic schema definition to all items in a category.
     *
     * @param categoryId Category ID.
     * @param schema The field definitions to apply.
     */
    suspend fun reapplySchemaToCategory(
        categoryId: String,
        schema: List<FieldDefinition>,
    )

    /**
     * Retroactively applies denomination rules across existing reference items.
     *
     * @param sourceDenominationId Original denomination ID.
     * @param targetDenominationId Target denomination ID.
     * @param multiplier Numeric conversion factor.
     * @param asFraction Whether to format converted value as fractional.
     */
    fun applyDenominationRuleRetroactively(
        sourceDenominationId: String,
        targetDenominationId: String,
        multiplier: Double,
        asFraction: Boolean,
    )

    /**
     * Retrieves all distinct denomination names across all countries.
     *
     * @return List of denomination strings.
     */
    suspend fun getAllDenominations(): List<String>

    /**
     * Retrieves distinct denomination values for a country ID.
     *
     * @param countryId Country ID.
     * @return List of denomination strings.
     */
    suspend fun getDenominationsByCountryId(countryId: String): List<String>

    /**
     * Gets or creates a denomination record for a country.
     *
     * @param denom Denomination string.
     * @param countryId Country ID.
     * @param symbol Optional symbol for the denomination.
     * @return Denomination ID.
     */
    suspend fun getOrCreateDenominationId(
        denom: String,
        countryId: String,
        symbol: String? = null,
    ): String

    /**
     * Ensures a data source record exists with the given ID and name.
     *
     * @param id Unique data source ID.
     * @param name Display name.
     * @param code Optional short code.
     */
    fun ensureDataSourceExists(
        id: String,
        name: String,
        code: String? = null,
    )

    /**
     * Retrieves all configured data sources.
     *
     * @return List of [DataSourceModel] entities.
     */
    fun getAllDataSources(): List<DataSourceModel>

    /**
     * Retrieves all external source item IDs associated with a specific data source.
     *
     * @param sourceId The data source ID.
     * @return List of external item ID strings.
     */
    fun getAllDataSourceItemIdsForDataSource(sourceId: String): List<String>

    /**
     * Retrieves all publishers.
     *
     * @return List of [PublisherModel] instances.
     */
    suspend fun getAllPublishers(): List<org.edranor.omnix.feature.catalog.domain.PublisherModel>

    /**
     * Retrieves all countries.
     *
     * @return List of [CountryModel] instances.
     */
    suspend fun getAllCountries(): List<org.edranor.omnix.feature.referencedata.domain.CountryModel>

    /**
     * Gets or creates a country ID matching the given country name.
     *
     * @param name Country name.
     * @return Country record ID.
     */
    fun getOrCreateCountryId(name: String): String

    /**
     * Inserts a publisher catalog code reference for an item.
     *
     * @param itemId Reference item ID.
     * @param catalogId Publisher catalog ID.
     * @param code Catalog code string.
     */
    fun insertPublisherCode(
        itemId: String,
        catalogId: String,
        code: String,
    )

    /**
     * Deletes all publisher codes associated with a reference item.
     *
     * @param itemId Reference item ID.
     */
    fun deletePublisherCodesForItem(itemId: String)

    /**
     * Deletes a specific publisher code for an item.
     *
     * @param itemId Reference item ID.
     * @param publisherId Publisher catalog ID.
     */
    fun deletePublisherCode(
        itemId: String,
        publisherId: String,
    )

    /**
     * Infers field schema keys present in the data for a given category.
     *
     * @param categoryId Category ID.
     * @return List of discovered schema field keys.
     */
    fun inferSchemaKeysFromData(categoryId: String): List<String>

    /**
     * Reapplies transformation rules across reference items.
     *
     * @param rules List of [TransformationRule] to re-execute.
     */
    suspend fun reapplyFormattingRules(rules: List<org.edranor.omnix.feature.catalog.domain.TransformationRule> = emptyList())

    /**
     * Designates the base currency in the database.
     *
     * @param currencyCode 3-letter currency code (e.g. "GBP", "USD").
     */
    suspend fun setBaseCurrency(currencyCode: String)
}
