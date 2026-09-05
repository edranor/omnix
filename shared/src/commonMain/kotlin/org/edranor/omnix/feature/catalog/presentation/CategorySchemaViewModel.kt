package org.edranor.omnix.feature.catalog.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository

class CategorySchemaViewModel(
    private val categoriesRepository: CategoriesRepository?,
) : ViewModel() {
    fun updateCategorySchema(
        categoryId: String,
        newSchema: List<FieldDefinition>,
    ) {
        if (categoriesRepository == null) return
        val category = categoriesRepository.getCategoryById(categoryId) ?: return

        val newSchemaStr =
            Json.encodeToString(
                kotlinx.serialization.builtins.ListSerializer(FieldDefinition.serializer()),
                newSchema,
            )

        categoriesRepository.updateCategory(
            id = category.id,
            code = category.code,
            name = category.name,
            schemaDefinition = newSchemaStr,
            defaultCatalogId = category.defaultCatalogId,
        )
    }

    fun saveCategorySchemaAsBlueprint(
        categoryId: String,
        newSchema: List<FieldDefinition>,
        onSuccess: () -> Unit = {},
    ) {
        if (categoriesRepository == null) return
        val category = categoriesRepository.getCategoryById(categoryId) ?: return

        val newSchemaStr =
            Json.encodeToString(
                kotlinx.serialization.builtins.ListSerializer(FieldDefinition.serializer()),
                newSchema,
            )

        categoriesRepository.updateCategory(
            id = category.id,
            code = category.code,
            name = category.name,
            schemaDefinition = newSchemaStr,
            defaultCatalogId = category.defaultCatalogId,
        )

        viewModelScope.launch(Dispatchers.Default) {
            delay(100)
            onSuccess()
        }
    }

    fun getOrphanKeys(
        items: List<ReferenceItemModel>,
        schemaFields: List<FieldDefinition>,
    ): List<String> {
        val declaredKeys = schemaFields.map { it.name }.toSet()
        val observedKeys = mutableSetOf<String>()

        items.forEach { item ->
            item.details.jsonObject.keys.forEach { k ->
                observedKeys.add(k)
            }
        }

        return (observedKeys - declaredKeys).toList().sorted()
    }
}
