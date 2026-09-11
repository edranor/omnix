package org.edranor.omnix.feature.catalog.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.CategoryLayouts
import org.edranor.omnix.feature.catalog.domain.LayoutBlueprint
import org.edranor.omnix.feature.catalog.domain.LayoutDefaultsManager
import org.edranor.omnix.feature.catalog.domain.LayoutScope
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.ui.components.table.LayoutSettingsManager

data class BlueprintConfigSelection(
    val includeSchema: Boolean = true,
    val includeTableLayout: Boolean = true,
    val includeCardLayout: Boolean = true,
    val includeGalleryLayout: Boolean = true,
    val includeDetailLayout: Boolean = true,
    val includeEditLayout: Boolean = true,
    val includeInventoryTableLayout: Boolean = true,
    val includeInventoryCardLayout: Boolean = true,
    val includeInventoryGalleryLayout: Boolean = true,
    val includeInventoryDetailLayout: Boolean = true,
    val includeInventoryEditLayout: Boolean = true,
)

data class BlueprintManagerViewState(
    val categories: List<CategoryModel> = emptyList(),
    val selectedCategoryId: String? = null,
    val statusMessage: String? = null,
)

sealed interface BlueprintManagerIntent {
    data class SelectCategory(val id: String?) : BlueprintManagerIntent

    object ClearStatus : BlueprintManagerIntent

    data class ExportBlueprint(val categoryId: String, val selection: BlueprintConfigSelection) : BlueprintManagerIntent

    data class ApplyBlueprintImport(val categoryId: String, val layouts: CategoryLayouts, val selection: BlueprintConfigSelection) : BlueprintManagerIntent

    data class CategoriesUpdated(val categories: List<CategoryModel>) : BlueprintManagerIntent
}

sealed interface BlueprintManagerAction {
    data class UpdateCategories(val categories: List<CategoryModel>) : BlueprintManagerAction

    data class CategorySelected(val id: String?) : BlueprintManagerAction

    object StatusCleared : BlueprintManagerAction

    data class StatusUpdated(val message: String?) : BlueprintManagerAction
}

class BlueprintManagerViewModel(
    private val categoriesRepository: CategoriesRepository?,
    private val settingsRepository: SettingsRepository?,
    private val databaseSettingsRepository: DatabaseSettingsRepository?,
) : ViewModel() {
    private val settingsManager = LayoutSettingsManager(settingsRepository, databaseSettingsRepository)
    private val defaultsManager = LayoutDefaultsManager()
    private val launcher = ExternalToolsLauncher()

    private val _state = MutableStateFlow(BlueprintManagerViewState())
    val state: StateFlow<BlueprintManagerViewState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            categoriesRepository?.getAllCategories()?.collect { cats ->
                processIntent(BlueprintManagerIntent.CategoriesUpdated(cats))
            }
        }
    }

    fun processIntent(intent: BlueprintManagerIntent) {
        when (intent) {
            is BlueprintManagerIntent.CategoriesUpdated -> reduce(BlueprintManagerAction.UpdateCategories(intent.categories))
            is BlueprintManagerIntent.SelectCategory -> reduce(BlueprintManagerAction.CategorySelected(intent.id))
            is BlueprintManagerIntent.ClearStatus -> reduce(BlueprintManagerAction.StatusCleared)
            is BlueprintManagerIntent.ExportBlueprint -> handleExportBlueprint(intent.categoryId, intent.selection)
            is BlueprintManagerIntent.ApplyBlueprintImport ->
                handleApplyBlueprintImport(
                    intent.categoryId,
                    intent.layouts,
                    intent.selection,
                )
        }
    }

    private fun reduce(action: BlueprintManagerAction) {
        _state.update { currentState ->
            when (action) {
                is BlueprintManagerAction.UpdateCategories -> currentState.copy(categories = action.categories)
                is BlueprintManagerAction.CategorySelected -> currentState.copy(selectedCategoryId = action.id, statusMessage = null)
                is BlueprintManagerAction.StatusCleared -> currentState.copy(statusMessage = null)
                is BlueprintManagerAction.StatusUpdated -> currentState.copy(statusMessage = action.message)
            }
        }
    }

    fun selectCategory(id: String?) {
        processIntent(BlueprintManagerIntent.SelectCategory(id))
    }

    fun clearStatus() {
        processIntent(BlueprintManagerIntent.ClearStatus)
    }

    fun exportBlueprint(
        categoryId: String,
        selection: BlueprintConfigSelection,
    ) {
        processIntent(BlueprintManagerIntent.ExportBlueprint(categoryId, selection))
    }

    private fun handleExportBlueprint(
        categoryId: String,
        selection: BlueprintConfigSelection,
    ) {
        viewModelScope.launch(Dispatchers.Default) {
            val category = _state.value.categories.find { it.id == categoryId }
            if (category == null) {
                reduce(BlueprintManagerAction.StatusUpdated("Category not found."))
                return@launch
            }

            val layouts = mutableListOf<LayoutBlueprint>()

            if (selection.includeTableLayout) {
                layouts.add(
                    settingsManager.loadLayout(categoryId, LayoutScope.CATALOG_LIST_TABLE, category.code),
                )
            }
            if (selection.includeCardLayout) {
                layouts.add(
                    settingsManager.loadLayout(categoryId, LayoutScope.CATALOG_LIST_CARD, category.code),
                )
            }
            if (selection.includeGalleryLayout) {
                layouts.add(
                    settingsManager.loadLayout(categoryId, LayoutScope.CATALOG_LIST_GALLERY, category.code),
                )
            }
            if (selection.includeDetailLayout) {
                layouts.add(
                    settingsManager.loadLayout(categoryId, LayoutScope.CATALOG_DETAILS, category.code),
                )
            }
            if (selection.includeEditLayout) layouts.add(settingsManager.loadLayout(categoryId, LayoutScope.CATALOG_EDIT, category.code))

            if (selection.includeInventoryTableLayout) {
                layouts.add(
                    settingsManager.loadLayout(categoryId, LayoutScope.INVENTORY_LIST_TABLE, category.code),
                )
            }
            if (selection.includeInventoryCardLayout) {
                layouts.add(
                    settingsManager.loadLayout(categoryId, LayoutScope.INVENTORY_LIST_CARD, category.code),
                )
            }
            if (selection.includeInventoryGalleryLayout) {
                layouts.add(
                    settingsManager.loadLayout(categoryId, LayoutScope.INVENTORY_LIST_GALLERY, category.code),
                )
            }
            if (selection.includeInventoryDetailLayout) {
                layouts.add(
                    settingsManager.loadLayout(categoryId, LayoutScope.INVENTORY_DETAILS, category.code),
                )
            }
            if (selection.includeInventoryEditLayout) {
                layouts.add(
                    settingsManager.loadLayout(categoryId, LayoutScope.INVENTORY_EDIT, category.code),
                )
            }

            val schemaDef = if (selection.includeSchema) category.schemaDefinition else null

            val exportedLayouts = layouts.map { it.copy(categoryId = null) }
            val categoryLayouts =
                CategoryLayouts(
                    layouts = exportedLayouts,
                    schemaDefinition = schemaDef,
                )

            try {
                val customPath = settingsRepository?.defaultLayoutsLocation?.value
                defaultsManager.exportLayouts(category.name, categoryLayouts, customPath)
                reduce(BlueprintManagerAction.StatusUpdated("Successfully exported blueprints for ${category.name}."))
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                reduce(BlueprintManagerAction.StatusUpdated("Export failed: ${e.message}"))
            }
        }
    }

    suspend fun parseBlueprintFile(categoryName: String): CategoryLayouts? {
        return withContext(Dispatchers.Default) {
            try {
                val customPath = settingsRepository?.defaultLayoutsLocation?.value
                val transferDir = if (customPath.isNullOrBlank()) launcher.getLayoutsDir() else customPath
                val fileName = "${categoryName.lowercase().trim()}_layouts.json"
                val externalJson = launcher.readTextFile(transferDir, fileName)
                if (externalJson.isNullOrBlank()) {
                    return@withContext null
                }
                kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.decodeFromString<CategoryLayouts>(externalJson)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }

    fun applyBlueprintImport(
        categoryId: String,
        layouts: CategoryLayouts,
        selection: BlueprintConfigSelection,
    ) {
        processIntent(BlueprintManagerIntent.ApplyBlueprintImport(categoryId, layouts, selection))
    }

    private fun handleApplyBlueprintImport(
        categoryId: String,
        layouts: CategoryLayouts,
        selection: BlueprintConfigSelection,
    ) {
        viewModelScope.launch(Dispatchers.Default) {
            val category = _state.value.categories.find { it.id == categoryId } ?: return@launch

            if (selection.includeSchema && !layouts.schemaDefinition.isNullOrBlank()) {
                categoriesRepository?.updateCategory(
                    id = category.id,
                    code = category.code,
                    name = category.name,
                    schemaDefinition = layouts.schemaDefinition,
                    defaultCatalogId = category.defaultCatalogId,
                )
            }

            // For layouts, we save each one that is both selected and present in the imported file
            val applyLayout = { scope: LayoutScope ->
                val layout = layouts.layouts.find { it.scope == scope }
                if (layout != null) {
                    settingsManager.saveLayout(layout.copy(categoryId = categoryId))
                }
            }

            if (selection.includeTableLayout) applyLayout(LayoutScope.CATALOG_LIST_TABLE)
            if (selection.includeCardLayout) applyLayout(LayoutScope.CATALOG_LIST_CARD)
            if (selection.includeGalleryLayout) applyLayout(LayoutScope.CATALOG_LIST_GALLERY)
            if (selection.includeDetailLayout) applyLayout(LayoutScope.CATALOG_DETAILS)
            if (selection.includeEditLayout) applyLayout(LayoutScope.CATALOG_EDIT)

            if (selection.includeInventoryTableLayout) applyLayout(LayoutScope.INVENTORY_LIST_TABLE)
            if (selection.includeInventoryCardLayout) applyLayout(LayoutScope.INVENTORY_LIST_CARD)
            if (selection.includeInventoryGalleryLayout) applyLayout(LayoutScope.INVENTORY_LIST_GALLERY)
            if (selection.includeInventoryDetailLayout) applyLayout(LayoutScope.INVENTORY_DETAILS)
            if (selection.includeInventoryEditLayout) applyLayout(LayoutScope.INVENTORY_EDIT)

            reduce(BlueprintManagerAction.StatusUpdated("Successfully imported selected blueprints for ${category.name}."))
        }
    }
}
