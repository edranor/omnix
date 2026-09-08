package org.edranor.omnix.feature.catalog.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository

data class CategorySchemaViewState(
    val _unused: Boolean = false,
)

class CategorySchemaViewModel(
    private val categoriesRepository: CategoriesRepository?,
) : ViewModel() {
    sealed interface Intent {
        data class UpdateCategorySchema(
            val categoryId: String,
            val newSchema: List<FieldDefinition>,
        ) : Intent

        data class SaveCategorySchemaAsBlueprint(
            val categoryId: String,
            val newSchema: List<FieldDefinition>,
            val onSuccess: () -> Unit = {},
        ) : Intent
    }

    sealed interface Action {
        data object None : Action
    }

    private val _state = MutableStateFlow(CategorySchemaViewState())
    val state: StateFlow<CategorySchemaViewState> = _state.asStateFlow()

    fun processIntent(intent: Intent) {
        when (intent) {
            is Intent.UpdateCategorySchema -> updateCategorySchema(intent.categoryId, intent.newSchema)
            is Intent.SaveCategorySchemaAsBlueprint -> saveCategorySchemaAsBlueprint(intent.categoryId, intent.newSchema, intent.onSuccess)
        }
    }

    private fun reduce(
        state: CategorySchemaViewState,
        action: Action,
    ): CategorySchemaViewState {
        return state
    }

    private fun updateState(action: Action) {
        _state.update { reduce(it, action) }
    }

    private fun updateCategorySchema(
        categoryId: String,
        newSchema: List<FieldDefinition>,
    ) {
        if (categoriesRepository == null) return
        val category = categoriesRepository.getCategoryById(categoryId) ?: return

        categoriesRepository.updateCategorySchema(
            id = category.id,
            code = category.code,
            name = category.name,
            schema = newSchema,
            defaultCatalogId = category.defaultCatalogId,
        )
    }

    private fun saveCategorySchemaAsBlueprint(
        categoryId: String,
        newSchema: List<FieldDefinition>,
        onSuccess: () -> Unit = {},
    ) {
        if (categoriesRepository == null) return
        val category = categoriesRepository.getCategoryById(categoryId) ?: return

        categoriesRepository.updateCategorySchema(
            id = category.id,
            code = category.code,
            name = category.name,
            schema = newSchema,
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
            item.details.keys.forEach { k ->
                observedKeys.add(k)
            }
        }

        return (observedKeys - declaredKeys).toList().sorted()
    }
}
