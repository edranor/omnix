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
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemImageModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetViewModel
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
     * Returns a flow emitting the total count of reference items for a category.
     *
     * @param categoryId Optional category ID filter.
     * @return Flow emitting item count.
     */
    fun getReferenceItemsCount(categoryId: String? = null): Flow<Long>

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
     * Observes all distinct tags present across reference items.
     *
     * @return Flow emitting list of tag strings.
     */
    fun getAllTags(): Flow<List<String>>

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
        title: String,
        issueYear: Long?,
        issueDate: String?,
        issueDateNum: Long?,
        faceValue: String?,
        faceValueNum: Double? = null,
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
    )

    /**
     * Inserts a new reference item.
     *
     * @param item The reference item model to insert.
     */
    fun insertReferenceItem(item: ReferenceItemModel)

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
     * Observes major variants of an item identified by source ID and reference.
     *
     * @param sourceId Data source ID.
     * @param sourceRef Item reference in the data source.
     * @return Flow emitting list of variant [ReferenceItemModel].
     */
    fun getMajorVariants(
        sourceId: String,
        sourceRef: String,
    ): Flow<List<ReferenceItemModel>>

    /**
     * Observes minor variants of an item identified by source ID and reference.
     *
     * @param sourceId Data source ID.
     * @param sourceRef Item reference in the data source.
     * @return Flow emitting list of variant [ReferenceItemModel].
     */
    fun getMinorVariants(
        sourceId: String,
        sourceRef: String,
    ): Flow<List<ReferenceItemModel>>

    /**
     * Observes overprint variants of an item identified by source ID and reference.
     *
     * @param sourceId Data source ID.
     * @param sourceRef Item reference in the data source.
     * @return Flow emitting list of variant [ReferenceItemModel].
     */
    fun getOverprintVariants(
        sourceId: String,
        sourceRef: String,
    ): Flow<List<ReferenceItemModel>>

    /**
     * Sets an image as the primary image for a reference item.
     *
     * @param itemId The reference item ID.
     * @param imageId The image record ID.
     */
    suspend fun setPrimaryImage(
        itemId: String,
        imageId: String,
    )

    /**
     * Retrieves binary image data for an image record ID.
     *
     * @param id The image record ID.
     * @return Raw image byte array, or null if not found.
     */
    suspend fun getImageBlob(id: String): ByteArray?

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
     * Observes saved datasets (saved search filters) for a category.
     *
     * @param categoryId Category ID.
     * @param targets Optional target scopes to filter.
     * @return Flow emitting list of [SavedDatasetModel].
     */
    fun getSavedDatasets(
        categoryId: String,
        targets: List<String>? = null,
    ): Flow<List<SavedDatasetModel>>

    /**
     * Observes all saved dataset views across all categories.
     *
     * @return Flow emitting list of [SavedDatasetViewModel].
     */
    fun getAllSavedDatasetViews(): Flow<List<SavedDatasetViewModel>>

    /**
     * Observes saved dataset views for a specific category.
     *
     * @param categoryId Category ID.
     * @param targets Optional target scopes to filter.
     * @return Flow emitting list of [SavedDatasetViewModel].
     */
    fun getSavedDatasetViews(
        categoryId: String,
        targets: List<String>? = null,
    ): Flow<List<SavedDatasetViewModel>>

    /**
     * Creates and saves a new dataset filter.
     *
     * @param categoryId Category ID.
     * @param name Dataset name.
     * @param queryString Search query expression.
     * @param sortQuery Optional sort expression.
     */
    suspend fun saveDataset(
        categoryId: String,
        name: String,
        queryString: String,
        sortQuery: String?,
    )

    /**
     * Deletes a saved dataset filter by ID.
     *
     * @param id The dataset ID.
     */
    suspend fun deleteDataset(id: String)

    /**
     * Updates an existing saved dataset filter.
     *
     * @param id The dataset ID.
     * @param newQueryString Updated search query.
     * @param newSortQuery Optional updated sort query.
     */
    suspend fun updateDataset(
        id: String,
        newQueryString: String,
        newSortQuery: String?,
    )

    /**
     * Renames a saved dataset filter.
     *
     * @param id The dataset ID.
     * @param newName The new name.
     */
    suspend fun renameDataset(
        id: String,
        newName: String,
    )

    /**
     * Retrieves all reference item image records across the database.
     *
     * @return List of [ReferenceItemImageModel].
     */
    suspend fun getAllReferenceItemImages(): List<ReferenceItemImageModel>

    /**
     * Updates an existing reference item image's filename and binary content.
     *
     * @param id The image record ID.
     * @param originalFilename Optional original filename.
     * @param imageData Optional binary image byte array.
     */
    suspend fun updateReferenceItemImage(
        id: String,
        originalFilename: String?,
        imageData: ByteArray?,
    )

    /**
     * Inserts a new image record attached to a reference item.
     *
     * @param itemId The reference item ID.
     * @param imageData Raw image bytes.
     * @param originalFilename Optional source filename.
     * @param imageId Optional explicit UUID for the image record.
     * @param isPrimary Whether this is the primary image.
     * @param isAltImage Flag indicating alternate image variant.
     * @param sortOrder Display order index.
     * @return Generated or provided image record ID.
     */
    @Suppress("LongParameterList")
    fun insertImage(
        itemId: String,
        imageData: ByteArray?,
        originalFilename: String? = null,
        imageId: String? = null,
        isPrimary: Boolean = true,
        isAltImage: Long = 0L,
        sortOrder: Long = 0,
    ): String

    /**
     * Updates the sort display order of an image.
     *
     * @param imageId The image record ID.
     * @param sortOrder New sort order value.
     */
    fun updateImageSortOrder(
        imageId: String,
        sortOrder: Long,
    )

    /**
     * Observes all images associated with a given reference item.
     *
     * @param referenceItemId The reference item ID.
     * @return Flow emitting list of [ReferenceItemImageModel].
     */
    fun getImagesForReferenceItem(referenceItemId: String): Flow<List<ReferenceItemImageModel>>

    /**
     * Sets whether an image is considered an alternate image variant.
     *
     * @param imageId The image ID.
     * @param isAltImage True if alternate image, false otherwise.
     */
    suspend fun setAltImage(
        imageId: String,
        isAltImage: Boolean,
    )

    /**
     * Deletes a reference item image record.
     *
     * @param id Image record ID to delete.
     */
    suspend fun deleteReferenceItemImage(id: String)

    /**
     * Promotes an image to primary for the specified reference item.
     *
     * @param referenceItemId The reference item ID.
     * @param imageId The image ID to make primary.
     */
    suspend fun setReferenceItemImagePrimary(
        referenceItemId: String,
        imageId: String,
    )

    /**
     * Normalizes minor variant root references across reference item records.
     */
    suspend fun normalizeMinorVariantRoots()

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
     * @return Denomination ID.
     */
    suspend fun getOrCreateDenominationId(
        denom: String,
        countryId: String,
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
     * @return List of data source entities.
     */
    fun getAllDataSources(): List<org.edranor.omnix.database.Data_source>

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
}
