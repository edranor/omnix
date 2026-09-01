package org.edranor.omnix.feature.catalog.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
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

class BlueprintManagerViewModel(
    private val categoriesRepository: CategoriesRepository?,
    private val settingsRepository: SettingsRepository?,
    private val databaseSettingsRepository: DatabaseSettingsRepository?,
) : ViewModel() {
    private val settingsManager = LayoutSettingsManager(settingsRepository, databaseSettingsRepository)
    private val defaultsManager = LayoutDefaultsManager()
    private val launcher = ExternalToolsLauncher()

    val categories: StateFlow<List<CategoryModel>> =
        categoriesRepository?.getAllCategories()?.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
            ?: MutableStateFlow(emptyList())

    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    val selectedCategoryId = _selectedCategoryId.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage = _statusMessage.asStateFlow()

    fun selectCategory(id: String?) {
        _selectedCategoryId.value = id
        _statusMessage.value = null
    }

    fun clearStatus() {
        _statusMessage.value = null
    }

    fun exportBlueprint(
        categoryId: String,
        selection: BlueprintConfigSelection,
    ) {
        viewModelScope.launch(Dispatchers.Default) {
            val category = categoriesRepository?.getCategoryById(categoryId)
            if (category == null) {
                _statusMessage.value = "Category not found."
                return@launch
            }

            val layouts = mutableListOf<LayoutBlueprint>()

            if (selection.includeTableLayout) layouts.add(settingsManager.loadLayout(categoryId, LayoutScope.CATALOG_LIST_TABLE))
            if (selection.includeCardLayout) layouts.add(settingsManager.loadLayout(categoryId, LayoutScope.CATALOG_LIST_CARD))
            if (selection.includeGalleryLayout) layouts.add(settingsManager.loadLayout(categoryId, LayoutScope.CATALOG_LIST_GALLERY))
            if (selection.includeDetailLayout) layouts.add(settingsManager.loadLayout(categoryId, LayoutScope.CATALOG_DETAILS))
            if (selection.includeEditLayout) layouts.add(settingsManager.loadLayout(categoryId, LayoutScope.CATALOG_EDIT))

            if (selection.includeInventoryTableLayout) {
                layouts.add(
                    settingsManager.loadLayout(categoryId, LayoutScope.INVENTORY_LIST_TABLE, category.code),
                )
            }
            if (selection.includeInventoryCardLayout) layouts.add(settingsManager.loadLayout(categoryId, LayoutScope.INVENTORY_LIST_CARD))
            if (selection.includeInventoryGalleryLayout) {
                layouts.add(
                    settingsManager.loadLayout(categoryId, LayoutScope.INVENTORY_LIST_GALLERY),
                )
            }
            if (selection.includeInventoryDetailLayout) layouts.add(settingsManager.loadLayout(categoryId, LayoutScope.INVENTORY_DETAILS))
            if (selection.includeInventoryEditLayout) layouts.add(settingsManager.loadLayout(categoryId, LayoutScope.INVENTORY_EDIT))

            val schemaDef = if (selection.includeSchema) category.schemaDefinition else null

            val categoryLayouts =
                CategoryLayouts(
                    layouts = layouts,
                    formLayoutTemplate = schemaDef,
                )

            try {
                val customPath = settingsRepository?.defaultLayoutsLocation?.value
                defaultsManager.exportLayouts(category.name, categoryLayouts, customPath)
                _statusMessage.value = "Successfully exported blueprints for ${category.name}."
            } catch (e: Exception) {
                _statusMessage.value = "Export failed: ${e.message}"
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
        viewModelScope.launch(Dispatchers.Default) {
            val category = categoriesRepository?.getCategoryById(categoryId) ?: return@launch

            if (selection.includeSchema && !layouts.formLayoutTemplate.isNullOrBlank()) {
                categoriesRepository.updateCategory(
                    id = category.id,
                    code = category.code,
                    name = category.name,
                    schemaDefinition = layouts.formLayoutTemplate,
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

            _statusMessage.value = "Successfully imported selected blueprints for ${category.name}."
        }
    }
}
