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
) : ViewModel() {
    private val jsonParser = Json { ignoreUnknownKeys = true }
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
                val jsonArray = Json.parseToJsonElement(schemaStr).jsonArray
                val fields =
                    jsonParser.decodeFromJsonElement(
                        kotlinx.serialization.builtins.ListSerializer(
                            org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer(),
                        ),
                        jsonArray,
                    )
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
                    val jsonArray = Json.parseToJsonElement(schemaStr).jsonArray
                    val fields =
                        jsonParser.decodeFromJsonElement(
                            kotlinx.serialization.builtins.ListSerializer(
                                org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer(),
                            ),
                            jsonArray,
                        )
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

    fun setLayoutMode(mode: org.edranor.omnix.ui.components.table.LayoutMode) {
        _state.update { it.copy(layoutMode = mode) }
        settingsManager.saveLayoutMode(activeCategoryId.value, mode)
    }

    fun toggleColumn(column: TableColumn) {
        val isTable = _state.value.layoutMode == org.edranor.omnix.ui.components.table.LayoutMode.TABLE
        val currentVisible = if (isTable) _state.value.tableSettings.visibleColumns else _state.value.cardSettings.visibleColumns
        val updated = if (currentVisible.contains(column)) currentVisible - column else currentVisible + column
        val ordered =
            _state.value.allColumns.filter {
                it in updated
            } + updated.filterIsInstance<TableColumn.DynamicDetail>().filterNot { it in _state.value.allColumns }

        _state.update {
            if (isTable) {
                it.copy(tableSettings = it.tableSettings.copy(visibleColumns = ordered))
            } else {
                it.copy(cardSettings = it.cardSettings.copy(visibleColumns = ordered))
            }
        }

        if (isTable) {
            ordered.forEach {
                settingsManager.updateFieldVisibility(
                    activeCategoryId.value,
                    org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_TABLE,
                    it.id,
                    true,
                    activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it)?.code },
                )
            }
            _state.value.allColumns.filterNot {
                it in ordered
            }.forEach {
                settingsManager.updateFieldVisibility(
                    activeCategoryId.value,
                    org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_TABLE,
                    it.id,
                    false,
                    activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it)?.code },
                )
            }
        } else {
            ordered.forEach {
                settingsManager.updateFieldVisibility(
                    activeCategoryId.value,
                    org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_CARD,
                    it.id,
                    true,
                    activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it)?.code },
                )
            }
            _state.value.allColumns.filterNot {
                it in ordered
            }.forEach {
                settingsManager.updateFieldVisibility(
                    activeCategoryId.value,
                    org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_CARD,
                    it.id,
                    false,
                    activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it)?.code },
                )
            }
        }
    }

    fun reorderColumn(
        fromIndex: Int,
        toIndex: Int,
    ) {
        val list = _state.value.allColumns.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices) return
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)

        val isTable = _state.value.layoutMode == org.edranor.omnix.ui.components.table.LayoutMode.TABLE
        val currentVisible = if (isTable) _state.value.tableSettings.visibleColumns else _state.value.cardSettings.visibleColumns
        val orderedVisible =
            list.filter {
                it in currentVisible
            } + currentVisible.filterIsInstance<TableColumn.DynamicDetail>().filterNot { it in list }

        _state.update {
            if (isTable) {
                it.copy(allColumns = list, tableSettings = it.tableSettings.copy(visibleColumns = orderedVisible))
            } else {
                it.copy(allColumns = list, cardSettings = it.cardSettings.copy(visibleColumns = orderedVisible))
            }
        }

        val scope = if (isTable) org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_TABLE else org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_CARD
        settingsManager.saveFieldOrder(
            activeCategoryId.value,
            scope,
            list.map { it.id },
            activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it)?.code },
        )
    }

    fun resetTableToBlueprint() {
        val catId = activeCategoryId.value
        settingsManager.resetLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_TABLE)
        settingsManager.resetLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_CARD)
        settingsManager.resetLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_GALLERY)
        loadSettingsForCategory()
    }

    fun resetDetailToBlueprint() {
        val catId = activeCategoryId.value
        settingsManager.resetLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_DETAILS)
        loadSettingsForCategory()
    }

    fun updateDetailFields(layoutElements: List<org.edranor.omnix.ui.components.table.LayoutNode>) {
        _state.update {
            it.copy(detailSettings = it.detailSettings.copy(layoutElements = layoutElements))
        }
    }

    fun saveDetailFieldsAsDefault() {
        val catId = activeCategoryId.value
        val det = _state.value.detailSettings
        // removed saveSetting fallback)
        // removed saveSetting fallback)
        // removed saveSetting fallback)

        val serialized = det.abbreviations.entries.joinToString(",") { "${it.key}:${it.value}" }
        settingsManager.updateLayoutProperty(
            activeCategoryId.value,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_DETAILS,
            "abbreviations",
            serialized,
        )
    }

    fun toggleColumnAlignment(column: TableColumn) {
        val catId = activeCategoryId.value
        val currentMap = _state.value.columnAlignments.toMutableMap()
        val currentAlignment = currentMap[column.id] ?: column.alignment
        val newAlignment =
            when (currentAlignment) {
                ColumnAlignment.Left -> ColumnAlignment.Center
                ColumnAlignment.Center -> ColumnAlignment.Right
                ColumnAlignment.Right -> ColumnAlignment.Left
            }
        currentMap[column.id] = newAlignment

        _state.update { it.copy(columnAlignments = currentMap) }

        settingsManager.updateFieldAlignment(
            catId,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_TABLE,
            column.id,
            newAlignment.name,
        )
        settingsManager.updateFieldAlignment(
            catId,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_CARD,
            column.id,
            newAlignment.name,
        )
    }

    fun setColumnWeight(
        column: TableColumn,
        weight: Float,
    ) {
        val catId = activeCategoryId.value
        val currentMap = _state.value.columnWeights.toMutableMap()
        currentMap[column.id] = weight
        _state.update { it.copy(columnWeights = currentMap) }

        settingsManager.updateFieldWeight(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_TABLE, column.id, weight)
        settingsManager.updateFieldWeight(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_CARD, column.id, weight)
    }

    fun setColumnAbbreviation(
        column: TableColumn,
        abbr: String,
    ) {
        val catId = activeCategoryId.value
        val isTable = _state.value.layoutMode == org.edranor.omnix.ui.components.table.LayoutMode.TABLE
        if (isTable) {
            val map = _state.value.tableSettings.abbreviations.toMutableMap()
            if (abbr.isEmpty()) map.remove(column.id) else map[column.id] = abbr
            _state.update { it.copy(tableSettings = it.tableSettings.copy(abbreviations = map)) }
            val serialized = map.entries.joinToString(",") { "${it.key}:${it.value}" }
            settingsManager.updateLayoutProperty(
                activeCategoryId.value,
                org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_TABLE,
                "abbreviations",
                serialized,
            )
        } else {
            val map = _state.value.cardSettings.abbreviations.toMutableMap()
            if (abbr.isEmpty()) map.remove(column.id) else map[column.id] = abbr
            _state.update { it.copy(cardSettings = it.cardSettings.copy(abbreviations = map)) }
            val serialized = map.entries.joinToString(",") { "${it.key}:${it.value}" }
            settingsManager.updateLayoutProperty(
                activeCategoryId.value,
                org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_CARD,
                "abbreviations",
                serialized,
            )
        }
    }

    fun setDetailColumnAbbreviation(
        columnId: String,
        abbr: String,
    ) {
        val catId = activeCategoryId.value
        if (catId == null) return
        val map = _state.value.detailSettings.abbreviations.toMutableMap()
        if (abbr.isBlank()) map.remove(columnId) else map[columnId] = abbr
        _state.update { it.copy(detailSettings = it.detailSettings.copy(abbreviations = map)) }
    }

    fun setCardImageBackground(bg: String?) {
        _state.update { it.copy(cardSettings = it.cardSettings.copy(imageBackground = bg)) }
        settingsManager.updateLayoutProperty(
            activeCategoryId.value,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_CARD,
            "imageBackground",
            bg,
        )
    }

    fun setTableImageBackground(bg: String?) {
        _state.update { it.copy(tableSettings = it.tableSettings.copy(imageBackground = bg)) }
        settingsManager.updateLayoutProperty(
            activeCategoryId.value,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_TABLE,
            "imageBackground",
            bg,
        )
    }

    fun setGalleryImageBackground(bg: String?) {
        _state.update { it.copy(gallerySettings = it.gallerySettings.copy(imageBackground = bg)) }
        settingsManager.updateLayoutProperty(
            activeCategoryId.value,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_GALLERY,
            "imageBackground",
            bg,
        )
    }

    fun setDetailImageBackground(bg: String?) {
        _state.update { it.copy(detailSettings = it.detailSettings.copy(imageBackground = bg)) }
        settingsManager.updateLayoutProperty(
            activeCategoryId.value,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_DETAILS,
            "imageBackground",
            bg,
        )
    }

    fun setCardColumnSpacing(spacing: Float) {
        _state.update { it.copy(cardSettings = it.cardSettings.copy(columnSpacing = spacing)) }
        settingsManager.updateLayoutProperty(
            activeCategoryId.value,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_CARD,
            "columnSpacing",
            spacing.toString(),
        )
    }

    fun setCardImageSpacing(spacing: Float) {
        _state.update { it.copy(cardSettings = it.cardSettings.copy(imageSpacing = spacing)) }
        settingsManager.updateLayoutProperty(
            activeCategoryId.value,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_CARD,
            "imageSpacing",
            spacing.toString(),
        )
    }

    fun setCardImageSize(size: Float) {
        _state.update { it.copy(cardSettings = it.cardSettings.copy(imageSize = size)) }
        settingsManager.updateLayoutProperty(
            activeCategoryId.value,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_CARD,
            "imageSize",
            size.toString(),
        )
    }

    fun setCardMaxHeight(height: Float) {
        _state.update { it.copy(cardSettings = it.cardSettings.copy(maxHeight = height)) }
        settingsManager.updateLayoutProperty(
            activeCategoryId.value,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_CARD,
            "maxHeight",
            height.toString(),
        )
    }

    fun setCardTitleFieldCount(count: Int) {
        _state.update { it.copy(cardSettings = it.cardSettings.copy(titleFieldCount = count)) }
        settingsManager.updateLayoutProperty(
            activeCategoryId.value,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_CARD,
            "titleFieldCount",
            count.toString(),
        )
    }

    fun setCardTitleFontSize(size: Float) {
        _state.update { it.copy(cardSettings = it.cardSettings.copy(titleFontSize = size)) }
        settingsManager.updateLayoutProperty(
            activeCategoryId.value,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_CARD,
            "titleFontSize",
            size.toString(),
        )
    }

    fun setCardTitleSpacing(spacing: Float) {
        _state.update { it.copy(cardSettings = it.cardSettings.copy(titleSpacing = spacing)) }
        settingsManager.updateLayoutProperty(
            activeCategoryId.value,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_CARD,
            "titleSpacing",
            spacing.toString(),
        )
    }

    fun toggleCardRepeatedTitleColumn(column: TableColumn) {
        val current = _state.value.cardSettings.repeatedTitleColumnIds.toMutableSet()
        if (current.contains(column.id)) current.remove(column.id) else current.add(column.id)
        _state.update { it.copy(cardSettings = it.cardSettings.copy(repeatedTitleColumnIds = current)) }
        // removed saveSetting fallback
    }

    fun setTableTitleFieldCount(count: Int) {
        _state.update { it.copy(tableSettings = it.tableSettings.copy(titleFieldCount = count)) }
        settingsManager.updateLayoutProperty(
            activeCategoryId.value,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_TABLE,
            "titleFieldCount",
            count.toString(),
        )
    }

    fun setTableColumnSpacing(spacing: Float) {
        _state.update { it.copy(tableSettings = it.tableSettings.copy(columnSpacing = spacing)) }
        settingsManager.updateLayoutProperty(
            activeCategoryId.value,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_TABLE,
            "columnSpacing",
            spacing.toString(),
        )
    }

    fun toggleCardShowImages() {
        val newValue = !_state.value.cardSettings.showImages
        _state.update { it.copy(cardSettings = it.cardSettings.copy(showImages = newValue)) }
        settingsManager.updateLayoutProperty(
            activeCategoryId.value,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_CARD,
            "showImages",
            newValue.toString(),
        )
    }

    fun toggleTableRepeatedTitleColumn(column: TableColumn) {
        val current = _state.value.tableSettings.repeatedTitleColumnIds.toMutableSet()
        if (current.contains(column.id)) current.remove(column.id) else current.add(column.id)
        _state.update { it.copy(tableSettings = it.tableSettings.copy(repeatedTitleColumnIds = current)) }
        // removed saveSetting fallback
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

    fun setGalleryItemSize(size: Float) {
        _state.update { it.copy(gallerySettings = it.gallerySettings.copy(itemSize = size)) }
        settingsManager.updateLayoutProperty(
            activeCategoryId.value,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_GALLERY,
            "itemSize",
            size.toString(),
        )
    }

    fun setGalleryCaptionFieldId(id: String?) {
        _state.update { it.copy(gallerySettings = it.gallerySettings.copy(captionFieldId = id)) }
        settingsManager.updateLayoutProperty(
            activeCategoryId.value,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_GALLERY,
            "captionFieldId",
            id ?: "",
        )
    }

    fun setGalleryCaptionFieldId2(id: String?) {
        _state.update { it.copy(gallerySettings = it.gallerySettings.copy(captionFieldId2 = id)) }
        settingsManager.updateLayoutProperty(
            activeCategoryId.value,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_GALLERY,
            "captionFieldId2",
            id ?: "",
        )
    }

    fun setGalleryForceSquareAspect(force: Boolean) {
        _state.update { it.copy(gallerySettings = it.gallerySettings.copy(forceSquareAspect = force)) }
        settingsManager.updateLayoutProperty(
            activeCategoryId.value,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_GALLERY,
            "forceSquareAspect",
            force.toString(),
        )
    }

    fun setGalleryShowImages(show: Boolean) {
        _state.update { it.copy(gallerySettings = it.gallerySettings.copy(showImages = show)) }
        settingsManager.updateLayoutProperty(
            activeCategoryId.value,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_GALLERY,
            "showImages",
            show.toString(),
        )
    }

    fun toggleEditField(fieldId: String) {
        // Obsolete
    }

    fun updateDetailSettings(settings: org.edranor.omnix.ui.components.table.DetailLayoutSettings) {
        val catId = activeCategoryId.value
        val cat = catId?.let { categoriesRepository?.getCategoryById(it)?.code }
        settingsManager.saveDetailSettings(
            catId,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_DETAILS,
            settings,
            cat,
        )
        _state.update {
            it.copy(detailSettings = settings)
        }
    }

    fun updateEditSettings(layoutElements: List<org.edranor.omnix.ui.components.table.LayoutNode>) {
        val catId = activeCategoryId.value
        val cat = catId?.let { categoriesRepository?.getCategoryById(it)?.code }
        settingsManager.saveEditSettings(
            catId,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_EDIT,
            layoutElements,
            cat,
        )
        _state.update {
            it.copy(editSettings = it.editSettings.copy(layoutElements = layoutElements))
        }
    }
}
