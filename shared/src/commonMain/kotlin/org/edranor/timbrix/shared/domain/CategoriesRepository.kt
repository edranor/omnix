package org.edranor.timbrix.shared.domain

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.edranor.timbrix.shared.db.TimbrixDatabase

class CategoriesRepository(
    private val database: TimbrixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val queries = database.collectiblesQueries

    fun ensureCategoryExists(
        id: String,
        name: String,
    ) {
        queries.insertCategory(id, name, "{}", "{}")
    }

    fun getAllCategories(): Flow<List<CategoryModel>> {
        return queries.getAllCategories()
            .asFlow()
            .mapToList(dispatcher)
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
}
