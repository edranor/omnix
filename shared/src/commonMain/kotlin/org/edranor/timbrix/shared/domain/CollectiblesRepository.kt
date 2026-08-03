package org.edranor.timbrix.shared.domain

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.edranor.timbrix.shared.db.TimbrixDatabase

/**
 * The Repository hides the raw SQLDelight queries from the rest of your application.
 * Your UI layers will interact strictly with this class and the pure Kotlin domain models.
 */
class CollectiblesRepository(private val database: TimbrixDatabase) {
    private val queries = database.collectiblesQueries

    fun getCatalogItemsPaged(
        limit: Long,
        offset: Long,
    ): Flow<List<CatalogItemModel>> {
        return queries.getCatalogItemsPaged(limit, offset)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun getAllCatalogItems(): Flow<List<CatalogItemModel>> {
        return queries.getAllCatalogItems()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun searchCatalogItemsPaged(
        query: String,
        limit: Long,
        offset: Long,
    ): Flow<List<CatalogItemModel>> {
        return queries.searchCatalogItemsPaged(query, limit, offset)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun getCatalogItemsCount(): Flow<Long> {
        return queries.getCatalogItemsCount()
            .asFlow()
            .mapToOne(Dispatchers.Default)
    }

    fun searchCatalogItemsCount(query: String): Flow<Long> {
        return queries.searchCatalogItemsCount(query)
            .asFlow()
            .mapToOne(Dispatchers.Default)
    }

    /**
     * Retrieves a single catalog item by its ID.
     */
    fun getCatalogItemById(id: String): Flow<CatalogItemModel?> {
        return queries.getCatalogItemById(id)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list -> list.firstOrNull()?.toDomainModel() }
    }

    fun getMinorVariants(rootColnectId: String): Flow<List<CatalogItemModel>> {
        return queries.getMinorVariants(rootColnectId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun getMajorVariants(rootColnectId: String): Flow<List<CatalogItemModel>> {
        return queries.getMajorVariants(rootColnectId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun getOverprintVariants(rootColnectId: String): Flow<List<CatalogItemModel>> {
        return queries.getOverprintVariants(rootColnectId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list -> list.map { it.toDomainModel() } }
    }

    /**
     * Retrieves a single catalog item by its ID.
     */
    fun getPhysicalItemsForCatalogItem(catalogItemId: String): Flow<List<org.edranor.timbrix.shared.db.Physical_item>> {
        return queries.getPhysicalItemsForCatalogItem(catalogItemId)
            .asFlow()
            .mapToList(Dispatchers.Default)
    }

    /**
     * Inserts a category schema if it doesn't already exist.
     */
    fun ensureCategoryExists(
        id: String,
        name: String,
    ) {
        queries.insertCategory(id, name, "{}", "{}")
    }

    /**
     * Gets a country by name, creating it if it doesn't exist.
     */
    fun getOrCreateCountry(name: String): String {
        val existing = queries.getCountryByName(name).executeAsOneOrNull()
        if (existing != null) {
            return existing.id
        }

        val newId = "co_${name.hashCode().toUInt()}"
        queries.insertCountry(newId, name, null, null, null)
        return newId
    }

    // --- Country CRUD ---

    fun getAllCountries(): Flow<List<CountryModel>> {
        return queries.getAllCountries()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun addCountry(
        name: String,
        code: String?,
        shortName: String?,
        defaultCatalogId: String? = null,
    ) {
        val newId = "co_${name.hashCode().toUInt()}"
        queries.insertCountry(newId, name, code, shortName, defaultCatalogId)
    }

    fun updateCountry(
        id: String,
        name: String,
        code: String?,
        shortName: String?,
        defaultCatalogId: String? = null,
    ) {
        queries.updateCountry(name, code, shortName, defaultCatalogId, id)
    }

    fun deleteCountry(id: String) {
        queries.deleteCountry(id)
    }

    fun countCountryItems(countryId: String): Long {
        return queries.countCountryItems(countryId).executeAsOne()
    }

    // --- Category CRUD ---

    fun getAllCategories(): Flow<List<CategoryModel>> {
        return queries.getAllCategories()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun addCategory(
        name: String,
        uiSchema: String? = null,
        validationSchema: String? = null,
    ) {
        val newId = "cat_${name.hashCode().toUInt()}"
        queries.insertCategory(newId, name, uiSchema ?: "{}", validationSchema ?: "{}")
    }

    fun updateCategory(
        id: String,
        name: String,
        uiSchema: String?,
        validationSchema: String?,
    ) {
        queries.updateCategory(name, uiSchema ?: "{}", validationSchema ?: "{}", id)
    }

    fun deleteCategory(id: String) {
        queries.deleteCategory(id)
    }

    fun countCategoryItems(categoryId: String): Long {
        return queries.countCategoryItems(categoryId).executeAsOne()
    }

    // --- Condition CRUD ---

    fun getAllConditions(): Flow<List<ConditionModel>> {
        return queries.getAllConditions()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun addCondition(
        code: String,
        description: String?,
    ) {
        queries.insertCondition(code, description)
    }

    fun updateCondition(
        id: Long,
        code: String,
        description: String?,
    ) {
        queries.updateCondition(code, description, id)
    }

    fun deleteCondition(id: Long) {
        queries.deleteCondition(id)
    }

    fun countConditionItems(conditionId: Long): Long {
        return queries.countConditionItems(conditionId).executeAsOne()
    }

    /**
     * Inserts a new catalog item.
     * The `details` JsonObject is automatically serialized into a String for SQLite.
     */
    fun insertCatalogItem(item: CatalogItemModel) {
        queries.insertCatalogItem(
            id = item.id,
            category_id = item.categoryId,
            country_id = item.countryId,
            title = item.title,
            issue_year = item.issueYear,
            issue_date = item.issueDate,
            face_value = item.faceValue,
            colnect_id = item.colnectId,
            major_variant_root_colnect_id = item.majorVariantRootColnectId,
            minor_variant_root_colnect_id = item.minorVariantRootColnectId,
            overprint_root_colnect_id = item.overprintRootColnectId,
            // Kotlinx Serialization implicitly converts JsonObject to string
            details = item.details.toString(),
        )
    }

    /**
     * Gets a catalog by code, creating it if it doesn't exist, and returns its surrogate ID.
     */
    fun getOrCreateCatalog(
        code: String,
        name: String,
    ): String {
        val existing = queries.getCatalogByCode(code).executeAsOneOrNull()
        if (existing != null) {
            return existing.id
        }
        val newId = "cat_${code.hashCode().toUInt()}"
        queries.insertCatalog(newId, code, name, 0L)
        return newId
    }

    // --- Catalog CRUD ---

    fun getAllCatalogs(): Flow<List<CatalogModel>> {
        return queries.getAllCatalogs()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun addCatalog(
        code: String,
        name: String,
    ) {
        val newId = "cat_${code.hashCode().toUInt()}"
        queries.insertCatalog(newId, code, name, 0L)
    }

    fun updateCatalog(
        id: String,
        code: String,
        name: String,
    ) {
        queries.updateCatalog(code, name, id)
    }

    fun setCatalogAsSystemDefault(id: String) {
        queries.setCatalogAsDefault(id)
    }

    fun deleteCatalog(id: String) {
        queries.deleteCatalog(id)
    }

    fun countCatalogItems(catalogId: String): Long {
        return queries.countCatalogItems(catalogId).executeAsOne()
    }

    /**
     * Inserts a catalog code mapping for an item.
     */
    fun insertCatalogCode(
        itemId: String,
        catalogId: String,
        codeValue: String,
    ) {
        queries.insertCatalogCode(itemId, catalogId, codeValue)
    }

    /**
     * Executes a block of code within a database transaction.
     * This is critical for bulk imports to ensure performance and single UI updates.
     */
    fun transaction(block: () -> Unit) {
        database.transaction {
            block()
        }
    }
}
