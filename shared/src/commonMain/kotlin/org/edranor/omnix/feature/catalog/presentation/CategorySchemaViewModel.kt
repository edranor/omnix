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
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository

/**
 * UI state for the category schema view model.
 *
 * @property _unused Internal placeholder for future state extensions.
 */
data class CategorySchemaViewState(
    val _unused: Boolean = false,
)

/**
 * ViewModel managing category schema updates and discovering orphan custom attribute keys.
 *
 * @param categoriesRepository Repository providing access to category definitions.
 */
class CategorySchemaViewModel(
    private val categoriesRepository: CategoriesRepository?,
) : ViewModel() {
    /**
     * User intents supported by [CategorySchemaViewModel].
     */
    sealed interface Intent {
        /**
         * Updates the schema definitions of a category.
         *
         * @property categoryId Unique identifier of the category to update.
         * @property newSchema List of new field definitions.
         */
        data class UpdateCategorySchema(
            val categoryId: String,
            val newSchema: List<FieldDefinition>,
        ) : Intent

        /**
         * Saves the schema definitions of a category as a blueprint and triggers a callback.
         *
         * @property categoryId Unique identifier of the category to update.
         * @property newSchema List of new field definitions.
         * @property onSuccess Callback triggered once saving completes.
         */
        data class SaveCategorySchemaAsBlueprint(
            val categoryId: String,
            val newSchema: List<FieldDefinition>,
            val onSuccess: () -> Unit = {},
        ) : Intent
    }

    /**
     * Internal actions for state reductions within [CategorySchemaViewModel].
     */
    sealed interface Action {
        /** No-op action. */
        data object None : Action
    }

    private val _state = MutableStateFlow(CategorySchemaViewState())

    /**
     * Observable state flow representing current schema view state.
     */
    val state: StateFlow<CategorySchemaViewState> = _state.asStateFlow()

    /**
     * Processes an [Intent] to perform category schema operations.
     *
     * @param intent The intent to execute.
     */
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

    /**
     * Identifies custom attribute keys present in items that are not defined in the schema fields.
     *
     * @param items List of reference items to inspect.
     * @param schemaFields The declared schema field definitions.
     * @return Sorted list of distinct undeclared key names found in item details.
     */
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
