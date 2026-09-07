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

@file:Suppress("ktlint:standard:max-line-length")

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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.ui.components.table.ColumnAlignment
import org.edranor.omnix.ui.components.table.LayoutSettingsManager
import org.edranor.omnix.ui.components.table.LayoutState
import org.edranor.omnix.ui.components.table.TableColumn

@Suppress("TooManyFunctions")
class CatalogLayoutViewModel(
    private val settingsRepository: SettingsRepository?,
    private val databaseSettingsRepository: DatabaseSettingsRepository?,
    private val repository: ReferenceItemsRepository?,
    private val categoriesRepository: CategoriesRepository?,
    private val coreSchemaManager: org.edranor.omnix.feature.catalog.domain.CoreSchemaManager? = null,
) : ViewModel() {

    private val settingsManager = LayoutSettingsManager(settingsRepository, databaseSettingsRepository)

    private val activeCategoryId = MutableStateFlow<String?>(null)

    private val _state = MutableStateFlow(LayoutState())
    val state: StateFlow<LayoutState> = _state.asStateFlow()

    init {
        loadSettingsForCategory()
        viewModelScope.launch {
            org.edranor.omnix.data.repository.DatabaseSettingsEventBus.importEvents.collect {
                loadSettingsForCategory()
            }
        }
        viewModelScope.launch {
            org.edranor.omnix.data.repository.DatabaseSettingsEventBus.categoryEvents.collect { categoryId ->
                if (categoryId == activeCategoryId.value) {
                    loadSettingsForCategory()
                }
            }
        }
    }

    fun setActiveCategory(categoryId: String?) {
        if (activeCategoryId.value != categoryId) {
            activeCategoryId.value = categoryId
            loadSettingsForCategory()
        }
    }

    @Suppress("LongMethod")
    fun reloadLayout() {
        loadSettingsForCategory()
    }

    @Suppress("LongMethod")
    private fun loadSettingsForCategory() {
        try {
            val catId = activeCategoryId.value
            val category = catId?.let { categoriesRepository?.getCategoryById(it) }
            val schemaStr = category?.schemaDefinition ?: "[]"

            var schemaAvailable: List<String>? = null
            var schemaDefaultTable: List<String>? = null
            var schemaDynamicAliases = emptyMap<String, List<String>>()
            var schemaLabels = emptyMap<String, String>()
            var defaultImageBackground = "white"

            try {
                val fields = coreSchemaManager?.parseSchema(schemaStr) ?: emptyList()
                schemaAvailable = fields.filter { !it.ignored && true }.map { it.name }
                schemaDefaultTable =
                    fields.filter {
                        !it.ignored && true
                    }.map { it.name }
                schemaDynamicAliases = fields.associate { it.name to (it.import_aliases ?: emptyList()) }
                schemaLabels = fields.associate { it.name to (it.label ?: it.name) }

                val imageFields =
                    fields.filter {
                        it.name.equals("image", ignoreCase = true) || it.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE
                    }
            } catch (e: Exception) {
                // Ignore parse errors
            }

            var schemaAvailableCols =
                (TableColumn.availableStaticColumns.map { it.id } + (schemaAvailable ?: emptyList()))
                    .distinct().mapNotNull { id ->
                        val staticCol = TableColumn.availableStaticColumns.find { it.id == id }
                        if (staticCol != null) {
                            staticCol
                        } else {
                            val dynName = id
                            if (TableColumn.availableStaticColumns.any { it.internalName.equals(dynName, ignoreCase = true) }) {
                                null
                            } else {
                                TableColumn.DynamicDetail(
                                    dynName,
                                    aliases = schemaDynamicAliases[dynName] ?: emptyList(),
                                    label = schemaLabels[dynName] ?: dynName,
                                )
                            }
                        }
                    }
            if (schemaAvailableCols.none {
                    it.internalName == "image"
                }
            ) {
                schemaAvailableCols = listOfNotNull(TableColumn.availableStaticColumns.find { it.internalName == "image" }) + schemaAvailableCols
            }

            var schemaDefaultCols =
                emptyList<String>() // Replaced CategoryDefaultsManager
                    .distinct().mapNotNull { id ->
                        val staticCol = TableColumn.availableStaticColumns.find { it.id == id }
                        if (staticCol != null) {
                            staticCol
                        } else {
                            val dynName = id
                            if (TableColumn.availableStaticColumns.any { it.internalName.equals(dynName, ignoreCase = true) }) {
                                null
                            } else {
                                TableColumn.DynamicDetail(
                                    dynName,
                                    aliases = schemaDynamicAliases[dynName] ?: emptyList(),
                                    label = schemaLabels[dynName] ?: dynName,
                                )
                            }
                        }
                    }
            if (schemaDefaultCols.none {
                    it.internalName == "image"
                }
            ) {
                schemaDefaultCols = listOfNotNull(TableColumn.availableStaticColumns.find { it.internalName == "image" }) + schemaDefaultCols
            }

            val allCols = schemaAvailableCols // We use schema available cols as all cols directly now

            val cardSettings =
                settingsManager.loadCardSettings(
                    catId,
                    org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_CARD,
                    allCols,
                    activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it)?.code },
                )
            val tableSettings =
                settingsManager.loadTableSettings(
                    catId,
                    org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_TABLE,
                    allCols,
                    activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it)?.code },
                )
            val detailSettings =
                settingsManager.loadDetailSettings(
                    catId,
                    org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_DETAILS,
                    allCols,
                    activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it)?.code },
                )
            val editSettings =
                settingsManager.loadEditSettings(
                    catId,
                    org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_EDIT,
                    allCols,
                    activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it)?.code },
                )
            val gallerySettings =
                settingsManager.loadGallerySettings(
                    catId,
                    org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_GALLERY,
                )
            val layoutMode = settingsManager.loadLayoutMode(catId)

            _state.update {
                it.copy(
                    layoutMode = layoutMode,
                    allColumns = allCols,
                    columnAlignments =
                        settingsManager.loadAlignments(
                            catId,
                            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_TABLE,
                        ),
                    columnWeights =
                        settingsManager.loadWeights(
                            catId,
                            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_TABLE,
                        ),
                    cardSettings = cardSettings,
                    tableSettings = tableSettings,
                    detailSettings = detailSettings,
                    gallerySettings = gallerySettings,
                    editSettings = editSettings,
                    defaultImageBackground = defaultImageBackground,
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // Ignore
        }
    }

    fun discoverDynamicFields(onComplete: (total: Int, new: Int) -> Unit = { _, _ -> }) {
        repository?.let { repo ->
            viewModelScope.launch {
                _state.update { it.copy(isDiscoveringFields = true) }

                var ignoredKeys = emptySet<String>()
                var schemaDynamicAliases = emptyMap<String, List<String>>()
                var schemaLabels = emptyMap<String, String>()
                try {
                    val category = activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it) }
                    val schemaStr = category?.schemaDefinition ?: "[]"
                    val fields = coreSchemaManager?.parseSchema(schemaStr) ?: emptyList()
                    ignoredKeys = fields.filter { it.ignored }.map { it.name }.toSet() + fields.flatMap { it.import_aliases ?: emptyList() }.toSet()
                    schemaDynamicAliases = fields.associate { it.name to (it.import_aliases ?: emptyList()) }
                    schemaLabels = fields.associate { it.name to (it.label ?: it.name) }
                } catch (e: Exception) {
                }

                val dynamicKeys = repo.getDistinctDetailKeys(activeCategoryId.value)
                val newDynamicColumns =
                    dynamicKeys.filter { it !in ignoredKeys }.map {
                        TableColumn.DynamicDetail(it, aliases = schemaDynamicAliases[it] ?: emptyList(), label = schemaLabels[it] ?: it)
                    }

                val currentAll = _state.value.allColumns
                val updatedAll =
                    currentAll.map { existingCol ->
                        if (existingCol is TableColumn.DynamicDetail) newDynamicColumns.find { it.id == existingCol.id } ?: existingCol else existingCol
                    }

                val unseenDynamic = newDynamicColumns.filterNot { updatedAll.contains(it) }
                val unseenStatic =
                    TableColumn.availableStaticColumns.filterNot {
                        updatedAll.contains(
                            it,
                        )
                    }

                if (unseenDynamic.isNotEmpty() || unseenStatic.isNotEmpty() || currentAll != updatedAll) {
                    val finalAll = (updatedAll + unseenStatic + unseenDynamic).distinctBy { it.id }.distinctBy { it.displayTitle }

                    val newCardCols = _state.value.cardSettings.visibleColumns.mapNotNull { col -> finalAll.find { it.id == col.id } }
                    val newTableCols = _state.value.tableSettings.visibleColumns.mapNotNull { col -> finalAll.find { it.id == col.id } }
                    val newEditSettings =
                        settingsManager.loadEditSettings(
                            activeCategoryId.value,
                            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_EDIT,
                            finalAll,
                        )
                    val newDetailSettings =
                        settingsManager.loadDetailSettings(
                            activeCategoryId.value,
                            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_DETAILS,
                            finalAll,
                        )

                    _state.update {
                        it.copy(
                            allColumns = finalAll,
                            cardSettings = it.cardSettings.copy(visibleColumns = newCardCols),
                            tableSettings = it.tableSettings.copy(visibleColumns = newTableCols),
                            editSettings = newEditSettings,
                            detailSettings = newDetailSettings,
                        )
                    }
                }
                _state.update { it.copy(isDiscoveringFields = false) }
                onComplete(dynamicKeys.size, unseenDynamic.size)
            }
        }
    }

    val layoutManager = org.edranor.omnix.ui.components.table.LayoutStateManager(
        state = _state,
        settingsManager = settingsManager,
        getActiveCategoryId = { activeCategoryId.value },
        getActiveCategoryCode = { activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it)?.code } },
        listTableScope = org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_TABLE,
        listCardScope = org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_CARD,
        listGalleryScope = org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_GALLERY,
        detailsScope = org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_DETAILS,
        editScope = org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_EDIT
    )

    fun processIntent(intent: LayoutIntent) {
        layoutManager.processIntent(intent)
    }

    fun saveCurrentLayoutAsDefault(
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        val catId = activeCategoryId.value
        if (catId == null) {
            onError("Cannot save default layout for All Categories")
            return
        }
        viewModelScope.launch(Dispatchers.Default) {
            val category = categoriesRepository?.getCategoryById(catId) ?: return@launch

            // Build new layout blueprints from current state
            val s = _state.value

            val defaultsManager = org.edranor.omnix.feature.catalog.domain.LayoutDefaultsManager()

            // For now, we just export empty as the prompt implies we shouldn't worry about legacy saving formats
            // Actually, wait, let's collect the blueprints from settingsManager and export them

            val tableLayout = settingsManager.loadLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_TABLE)
            val cardLayout = settingsManager.loadLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_CARD)
            val galleryLayout = settingsManager.loadLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_GALLERY)
            val detailLayout = settingsManager.loadLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_DETAILS)
            val editLayout = settingsManager.loadLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_EDIT)

            val invTableLayout =
                settingsManager.loadLayout(
                    catId,
                    org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_LIST_TABLE,
                    activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it)?.code },
                )
            val invCardLayout = settingsManager.loadLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_LIST_CARD)
            val invGalleryLayout =
                settingsManager.loadLayout(
                    catId,
                    org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_LIST_GALLERY,
                )
            val invDetailLayout = settingsManager.loadLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_DETAILS)
            val invEditLayout = settingsManager.loadLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_EDIT)

            val layouts =
                org.edranor.omnix.feature.catalog.domain.CategoryLayouts(
                    layouts = listOf(tableLayout, cardLayout, galleryLayout, detailLayout, editLayout, invTableLayout, invCardLayout, invGalleryLayout, invDetailLayout, invEditLayout),
                    schemaDefinition = category.schemaDefinition,
                )

            val customPath = settingsRepository?.defaultLayoutsLocation?.value
            defaultsManager.exportLayouts(category.name, layouts, customPath)

            withContext(Dispatchers.Main) {
                onSuccess()
            }
        }
    }
}
