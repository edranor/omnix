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
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.domain.repository.DatabaseSettingsRepository
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.CategoryLayouts
import org.edranor.omnix.feature.catalog.domain.LayoutBlueprint
import org.edranor.omnix.feature.catalog.domain.LayoutDefaultsManager
import org.edranor.omnix.feature.catalog.domain.LayoutScope
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.ui.components.table.LayoutSettingsManager

/**
 * Configuration options specifying which schema and layout components to include during
 * blueprint export or import operations.
 *
 * @property includeSchema Whether to include the category schema definition.
 * @property includeTableLayout Whether to include the catalog table layout.
 * @property includeCardLayout Whether to include the catalog card layout.
 * @property includeGalleryLayout Whether to include the catalog gallery layout.
 * @property includeDetailLayout Whether to include the catalog detail view layout.
 * @property includeEditLayout Whether to include the catalog edit form layout.
 * @property includeInventoryTableLayout Whether to include the inventory table layout.
 * @property includeInventoryCardLayout Whether to include the inventory card layout.
 * @property includeInventoryGalleryLayout Whether to include the inventory gallery layout.
 * @property includeInventoryDetailLayout Whether to include the inventory detail view layout.
 * @property includeInventoryEditLayout Whether to include the inventory edit form layout.
 */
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

/**
 * UI state for the blueprint manager screen.
 *
 * @property categories All available categories.
 * @property selectedCategoryId The ID of the currently selected category, or null if none is selected.
 * @property statusMessage Optional status or error feedback message displayed to the user.
 */
data class BlueprintManagerViewState(
    val categories: List<CategoryModel> = emptyList(),
    val selectedCategoryId: String? = null,
    val statusMessage: String? = null,
)

/**
 * Sealed interface representing user intents for blueprint import and export management.
 */
sealed interface BlueprintManagerIntent {
    /** Selects a category by its ID. */
    data class SelectCategory(val id: String?) : BlueprintManagerIntent

    /** Clears the current status message. */
    object ClearStatus : BlueprintManagerIntent

    /** Exports layout blueprints for the given category with the specified selection options. */
    data class ExportBlueprint(val categoryId: String, val selection: BlueprintConfigSelection) : BlueprintManagerIntent

    /** Imports and applies layout blueprints for the given category with the specified selection options. */
    data class ApplyBlueprintImport(
        val categoryId: String,
        val layouts: CategoryLayouts,
        val selection: BlueprintConfigSelection,
    ) : BlueprintManagerIntent

    /** Updates the list of available categories. */
    data class CategoriesUpdated(val categories: List<CategoryModel>) : BlueprintManagerIntent
}

/**
 * Sealed interface representing state mutations within [BlueprintManagerViewModel].
 */
sealed interface BlueprintManagerAction {
    /** Updates the list of categories in state. */
    data class UpdateCategories(val categories: List<CategoryModel>) : BlueprintManagerAction

    /** Updates the selected category ID in state. */
    data class CategorySelected(val id: String?) : BlueprintManagerAction

    /** Clears the active status message. */
    object StatusCleared : BlueprintManagerAction

    /** Updates the status message in state. */
    data class StatusUpdated(val message: String?) : BlueprintManagerAction
}

/**
 * ViewModel managing the import and export of category layout blueprints and schema definitions.
 *
 * @param categoriesRepository Repository for category management.
 * @param settingsRepository Repository for global application settings.
 * @param databaseSettingsRepository Repository for database-backed settings.
 */
class BlueprintManagerViewModel(
    private val categoriesRepository: CategoriesRepository,
    private val settingsRepository: SettingsRepository,
    private val databaseSettingsRepository: DatabaseSettingsRepository,
) : ViewModel() {
    private val settingsManager = LayoutSettingsManager(settingsRepository, databaseSettingsRepository)
    private val defaultsManager = LayoutDefaultsManager()
    private val launcher = ExternalToolsLauncher()

    private val _state = MutableStateFlow(BlueprintManagerViewState())

    /**
     * Flow of the current blueprint manager UI state.
     */
    val state: StateFlow<BlueprintManagerViewState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            categoriesRepository.getAllCategories().collect { cats ->
                processIntent(BlueprintManagerIntent.CategoriesUpdated(cats))
            }
        }
    }

    /**
     * Processes a [BlueprintManagerIntent] to mutate state or trigger blueprint operations.
     *
     * @param intent The intent to process.
     */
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

    /**
     * Selects a category by its identifier.
     *
     * @param id The category ID to select, or null to clear selection.
     */
    fun selectCategory(id: String?) {
        processIntent(BlueprintManagerIntent.SelectCategory(id))
    }

    /**
     * Clears the current status message.
     */
    fun clearStatus() {
        processIntent(BlueprintManagerIntent.ClearStatus)
    }

    /**
     * Exports layouts and schemas for the specified category based on the config selection.
     *
     * @param categoryId The category ID whose layouts are being exported.
     * @param selection The configuration options specifying what to export.
     */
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

    /**
     * Reads and parses an external blueprint JSON file for the given category name.
     *
     * @param categoryName The display name of the category to find a layout file for.
     * @return The parsed [CategoryLayouts] or null if not found or invalid.
     */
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
                OmnixLogger.e("BlueprintManagerViewModel", "Failed to load external layouts: ${e.message}", e)
                null
            }
        }
    }

    /**
     * Imports the specified layout blueprints and optional schema into the given category.
     *
     * @param categoryId The ID of the category being updated.
     * @param layouts The imported layouts and schema container.
     * @param selection Which layouts and schema components to apply.
     */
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
                categoriesRepository.updateCategory(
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
