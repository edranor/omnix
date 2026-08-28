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
    }

    fun setActiveCategory(categoryId: String?) {
        if (activeCategoryId.value != categoryId) {
            activeCategoryId.value = categoryId
            loadSettingsForCategory()
        }
    }

    private fun loadSettingsForCategory() {
        try {
            val catId = activeCategoryId.value
            val category = catId?.let { categoriesRepository?.getCategoryById(it) }
            val schemaStr = category?.schemaDefinition ?: "[]"

            var schemaAvailable: List<String>? = null
            var schemaDefaultTable: List<String>? = null
            var schemaDynamicAliases = emptyMap<String, List<String>>()

            try {
                val jsonArray = Json.parseToJsonElement(schemaStr).jsonArray
                val fields =
                    jsonParser.decodeFromJsonElement(
                        kotlinx.serialization.builtins.ListSerializer(
                            org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer(),
                        ),
                        jsonArray,
                    )
                schemaAvailable = fields.filter { !it.visibility.ignored && it.type != "spacer" && it.type != "section" }.map { "dyn_" + it.name }
                schemaDefaultTable =
                    fields.filter {
                        it.visibility.in_lists >= 0 && !it.visibility.ignored && it.type != "spacer" && it.type != "section"
                    }.sortedBy { it.visibility.in_lists }.map { "dyn_" + it.name }
                schemaDynamicAliases = fields.associate { it.name to (it.import_aliases ?: emptyList()) }
            } catch (e: Exception) {
                // Ignore parse errors
            }

            var schemaAvailableCols =
                (TableColumn.availableStaticColumns.map { it.id } + (schemaAvailable ?: emptyList()))
                    .distinct().mapNotNull { id ->
                        TableColumn.availableStaticColumns.find { it.id == id }
                            ?: if (id.startsWith("dyn_")) TableColumn.DynamicDetail(id.removePrefix("dyn_"), aliases = schemaDynamicAliases[id.removePrefix("dyn_")] ?: emptyList()) else null
                    }
            if (!schemaAvailableCols.contains(TableColumn.Image)) schemaAvailableCols = listOf(TableColumn.Image) + schemaAvailableCols

            var schemaDefaultCols =
                org.edranor.omnix.feature.catalog.domain.CategoryDefaultsManager(databaseSettingsRepository)
                    .getDefaultsForCategory(category?.name ?: category?.code)
                    .map { it.id }
                    .distinct().mapNotNull { id ->
                        TableColumn.availableStaticColumns.find { it.id == id }
                            ?: if (id.startsWith("dyn_")) TableColumn.DynamicDetail(id.removePrefix("dyn_"), aliases = schemaDynamicAliases[id.removePrefix("dyn_")] ?: emptyList()) else null
                    }
            if (!schemaDefaultCols.contains(TableColumn.Image)) schemaDefaultCols = listOf(TableColumn.Image) + schemaDefaultCols

            val allCols = settingsManager.loadAllColumns(catId, schemaDynamicAliases, schemaAvailableCols)

            val cardSettings = settingsManager.loadCardSettings(catId, allCols, schemaDefaultCols)
            val tableSettings = settingsManager.loadTableSettings(catId, allCols, schemaDefaultCols)
            val detailSettings = settingsManager.loadDetailSettings(catId, category?.name, allCols)
            val editSettings = settingsManager.loadEditSettings(catId, category?.name, allCols)
            val gallerySettings = settingsManager.loadGallerySettings(catId)
            val layoutMode = settingsManager.loadLayoutMode(catId)

            _state.update {
                it.copy(
                    layoutMode = layoutMode,
                    allColumns = allCols,
                    columnAlignments = settingsManager.loadAlignments(catId),
                    columnWeights = settingsManager.loadWeights(catId),
                    cardSettings = cardSettings,
                    tableSettings = tableSettings,
                    detailSettings = detailSettings,
                    gallerySettings = gallerySettings,
                    editSettings = editSettings,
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
                    ignoredKeys = fields.filter { it.visibility.ignored }.map { it.name }.toSet() + fields.flatMap { it.import_aliases ?: emptyList() }.toSet()
                    schemaDynamicAliases = fields.associate { it.name to (it.import_aliases ?: emptyList()) }
                } catch (e: Exception) {
                }

                val dynamicKeys = repo.getDistinctDetailKeys(activeCategoryId.value)
                val newDynamicColumns =
                    dynamicKeys.filter { it !in ignoredKeys }.map {
                        TableColumn.DynamicDetail(it, aliases = schemaDynamicAliases[it] ?: emptyList())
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

                    _state.update {
                        it.copy(
                            allColumns = finalAll,
                            cardSettings = it.cardSettings.copy(visibleColumns = newCardCols),
                            tableSettings = it.tableSettings.copy(visibleColumns = newTableCols),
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

        settingsManager.saveVisibleColumns(activeCategoryId.value, ordered, isTable)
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

        settingsManager.saveAllColumns(activeCategoryId.value, list)
        settingsManager.saveVisibleColumns(activeCategoryId.value, orderedVisible, isTable)
    }

    fun resetToBlueprint() {
        settingsManager.resetCategoryColumns(activeCategoryId.value)
        loadSettingsForCategory()
    }

    fun updateDetailFields(
        general: List<String>,
        specifics: List<String>,
        hidden: List<String>,
    ) {
        _state.update {
            it.copy(detailSettings = it.detailSettings.copy(generalFields = general, specificsFields = specifics, hiddenFields = hidden))
        }
    }

    fun saveDetailFieldsAsDefault() {
        val catId = activeCategoryId.value
        val det = _state.value.detailSettings
        settingsManager.saveSetting(catId, LayoutSettingsManager.SETTING_DETAIL_GENERAL_FIELDS, det.generalFields.joinToString(","))
        settingsManager.saveSetting(catId, LayoutSettingsManager.SETTING_DETAIL_SPECIFICS_FIELDS, det.specificsFields.joinToString(","))
        settingsManager.saveSetting(catId, LayoutSettingsManager.SETTING_DETAIL_HIDDEN_FIELDS, det.hiddenFields.joinToString(","))

        val serialized = det.abbreviations.entries.joinToString(",") { "${it.key}:${it.value}" }
        settingsManager.saveSetting(catId, LayoutSettingsManager.SETTING_DETAIL_COLUMN_ABBREVIATIONS, serialized)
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

        val serialized = currentMap.entries.joinToString(",") { "${it.key}:${it.value.name}" }
        settingsManager.saveSetting(catId, LayoutSettingsManager.SETTING_COLUMN_ALIGNMENTS, serialized, useDatabaseSettings = false)
    }

    fun setColumnWeight(
        column: TableColumn,
        weight: Float,
    ) {
        val catId = activeCategoryId.value
        val currentMap = _state.value.columnWeights.toMutableMap()
        currentMap[column.id] = weight
        _state.update { it.copy(columnWeights = currentMap) }

        val serialized = currentMap.entries.joinToString(",") { "${it.key}:${it.value}" }
        settingsManager.saveSetting(catId, LayoutSettingsManager.SETTING_COLUMN_WEIGHTS, serialized, useDatabaseSettings = false)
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
            settingsManager.saveSetting(catId, LayoutSettingsManager.SETTING_TABLE_COLUMN_ABBREVIATIONS, serialized)
        } else {
            val map = _state.value.cardSettings.abbreviations.toMutableMap()
            if (abbr.isEmpty()) map.remove(column.id) else map[column.id] = abbr
            _state.update { it.copy(cardSettings = it.cardSettings.copy(abbreviations = map)) }
            val serialized = map.entries.joinToString(",") { "${it.key}:${it.value}" }
            settingsManager.saveSetting(catId, LayoutSettingsManager.SETTING_CARD_COLUMN_ABBREVIATIONS, serialized)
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

    fun setCardColumnSpacing(spacing: Float) {
        _state.update { it.copy(cardSettings = it.cardSettings.copy(columnSpacing = spacing)) }
        settingsManager.saveSetting(activeCategoryId.value, LayoutSettingsManager.SETTING_CARD_COLUMN_SPACING, spacing.toString(), false)
    }

    fun setCardImageSpacing(spacing: Float) {
        _state.update { it.copy(cardSettings = it.cardSettings.copy(imageSpacing = spacing)) }
        settingsManager.saveSetting(activeCategoryId.value, LayoutSettingsManager.SETTING_CARD_IMAGE_SPACING, spacing.toString(), false)
    }

    fun setCardImageSize(size: Float) {
        _state.update { it.copy(cardSettings = it.cardSettings.copy(imageSize = size)) }
        settingsManager.saveSetting(activeCategoryId.value, LayoutSettingsManager.SETTING_CARD_IMAGE_SIZE, size.toString(), false)
    }

    fun setCardMaxHeight(height: Float) {
        _state.update { it.copy(cardSettings = it.cardSettings.copy(maxHeight = height)) }
        settingsManager.saveSetting(activeCategoryId.value, LayoutSettingsManager.SETTING_CARD_MAX_HEIGHT, height.toString(), false)
    }

    fun setCardTitleFieldCount(count: Int) {
        _state.update { it.copy(cardSettings = it.cardSettings.copy(titleFieldCount = count)) }
        settingsManager.saveSetting(activeCategoryId.value, LayoutSettingsManager.SETTING_CARD_TITLE_FIELDS, count.toString())
    }

    fun setCardTitleFontSize(size: Float) {
        _state.update { it.copy(cardSettings = it.cardSettings.copy(titleFontSize = size)) }
        settingsManager.saveSetting(activeCategoryId.value, LayoutSettingsManager.SETTING_CARD_TITLE_FONT_SIZE, size.toString(), false)
    }

    fun setCardTitleSpacing(spacing: Float) {
        _state.update { it.copy(cardSettings = it.cardSettings.copy(titleSpacing = spacing)) }
        settingsManager.saveSetting(activeCategoryId.value, LayoutSettingsManager.SETTING_CARD_TITLE_SPACING, spacing.toString(), false)
    }

    fun toggleCardRepeatedTitleColumn(column: TableColumn) {
        val current = _state.value.cardSettings.repeatedTitleColumnIds.toMutableSet()
        if (current.contains(column.id)) current.remove(column.id) else current.add(column.id)
        _state.update { it.copy(cardSettings = it.cardSettings.copy(repeatedTitleColumnIds = current)) }
        settingsManager.saveSetting(
            activeCategoryId.value,
            LayoutSettingsManager.SETTING_CARD_REPEATED_TITLE_COLUMNS,
            current.joinToString(","),
        )
    }

    fun setTableTitleFieldCount(count: Int) {
        _state.update { it.copy(tableSettings = it.tableSettings.copy(titleFieldCount = count)) }
        settingsManager.saveSetting(activeCategoryId.value, LayoutSettingsManager.SETTING_TABLE_TITLE_FIELDS, count.toString())
    }

    fun setTableColumnSpacing(spacing: Float) {
        _state.update { it.copy(tableSettings = it.tableSettings.copy(columnSpacing = spacing)) }
        settingsManager.saveSetting(activeCategoryId.value, LayoutSettingsManager.SETTING_TABLE_COLUMN_SPACING, spacing.toString())
    }

    fun toggleCardShowImages() {
        val newValue = !_state.value.cardSettings.showImages
        _state.update { it.copy(cardSettings = it.cardSettings.copy(showImages = newValue)) }
        settingsManager.saveSetting(activeCategoryId.value, LayoutSettingsManager.SETTING_CARD_SHOW_IMAGES, newValue.toString())
    }

    fun toggleTableRepeatedTitleColumn(column: TableColumn) {
        val current = _state.value.tableSettings.repeatedTitleColumnIds.toMutableSet()
        if (current.contains(column.id)) current.remove(column.id) else current.add(column.id)
        _state.update { it.copy(tableSettings = it.tableSettings.copy(repeatedTitleColumnIds = current)) }
        settingsManager.saveSetting(
            activeCategoryId.value,
            LayoutSettingsManager.SETTING_TABLE_REPEATED_TITLE_COLUMNS,
            current.joinToString(","),
        )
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
            val schemaStr = category.schemaDefinition.takeIf { it.isNotBlank() } ?: "[]"
            val fields =
                try {
                    val jsonArray = Json.parseToJsonElement(schemaStr).jsonArray
                    jsonParser.decodeFromJsonElement(
                        kotlinx.serialization.builtins.ListSerializer(
                            org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer(),
                        ),
                        jsonArray,
                    )
                } catch (e: Exception) {
                    emptyList()
                }

            val currentVisible = if (_state.value.layoutMode == org.edranor.omnix.ui.components.table.LayoutMode.TABLE) _state.value.tableSettings.visibleColumns else _state.value.cardSettings.visibleColumns
            val newFields =
                fields.map { field ->
                    val dynId = "dyn_${field.name}"
                    val inLists = currentVisible.indexOfFirst { it.id == dynId }.let { if (it >= 0) it + 1 else -1 }
                    field.copy(visibility = field.visibility.copy(in_lists = inLists, in_inventory_raw = inLists))
                }

            categoriesRepository.updateCategory(
                id = category.id,
                code = category.code,
                name = category.name,
                schemaDefinition =
                    kotlinx.serialization.json.Json.encodeToString(
                        kotlinx.serialization.builtins.ListSerializer(
                            org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer(),
                        ),
                        newFields,
                    ),
                defaultCatalogId = category.defaultCatalogId,
            )

            val catStr = category.name.lowercase().trim()
            val defaultsManager = org.edranor.omnix.feature.catalog.domain.CategoryDefaultsManager(databaseSettingsRepository)
            val currentConfig = defaultsManager.getConfig()

            val s = _state.value
            val currentCardSettings = s.cardSettings
            val currentGallerySettings = s.gallerySettings

            val newCardBlueprint =
                org.edranor.omnix.feature.catalog.domain.CardBlueprint(
                    columnSpacing = currentCardSettings.columnSpacing,
                    imageSpacing = currentCardSettings.imageSpacing,
                    imageSize = currentCardSettings.imageSize,
                    maxHeight = currentCardSettings.maxHeight,
                    titleFieldCount = currentCardSettings.titleFieldCount,
                    titleFontSize = currentCardSettings.titleFontSize,
                    titleSpacing = currentCardSettings.titleSpacing,
                    showImages = currentCardSettings.showImages,
                )

            val newGalleryBlueprint =
                org.edranor.omnix.feature.catalog.domain.GalleryBlueprint(
                    itemSize = currentGallerySettings.itemSize,
                    captionFieldId = currentGallerySettings.captionFieldId,
                    captionFieldId2 = currentGallerySettings.captionFieldId2,
                    forceSquareAspect = currentGallerySettings.forceSquareAspect,
                    showImages = currentGallerySettings.showImages,
                )

            // Also update the alignments and weights if they exist
            val newAlignments = currentConfig.defaultColumnAlignmentsByCategory.toMutableMap()
            newAlignments[catStr] = s.columnAlignments.mapValues { it.value.name }

            val newWeights = currentConfig.defaultColumnWeightsByCategory.toMutableMap()
            newWeights[catStr] = s.columnWeights

            val newModes = currentConfig.defaultLayoutModeByCategory.toMutableMap()
            newModes[catStr] = s.layoutMode.name

            val newCard = currentConfig.defaultCardSettingsByCategory.toMutableMap()
            newCard[catStr] = newCardBlueprint

            val newGallery = currentConfig.defaultGallerySettingsByCategory.toMutableMap()
            newGallery[catStr] = newGalleryBlueprint

            // Also update the active columns map
            val newColsMap = currentConfig.defaultColumnsByCategory.toMutableMap()
            val visibleCols = if (s.layoutMode == org.edranor.omnix.ui.components.table.LayoutMode.TABLE) s.tableSettings.visibleColumns else s.cardSettings.visibleColumns
            newColsMap[catStr] = visibleCols.map { it.id }

            val newConfig =
                currentConfig.copy(
                    defaultColumnsByCategory = newColsMap,
                    defaultLayoutModeByCategory = newModes,
                    defaultColumnAlignmentsByCategory = newAlignments,
                    defaultColumnWeightsByCategory = newWeights,
                    defaultCardSettingsByCategory = newCard,
                    defaultGallerySettingsByCategory = newGallery,
                )

            defaultsManager.saveConfig(newConfig)

            withContext(Dispatchers.Main) {
                onSuccess()
            }
        }
    }

    fun setGalleryItemSize(size: Float) {
        _state.update { it.copy(gallerySettings = it.gallerySettings.copy(itemSize = size)) }
        settingsManager.saveSetting(activeCategoryId.value, LayoutSettingsManager.SETTING_GALLERY_ITEM_SIZE, size.toString(), false)
    }

    fun setGalleryCaptionFieldId(id: String?) {
        _state.update { it.copy(gallerySettings = it.gallerySettings.copy(captionFieldId = id)) }
        settingsManager.saveSetting(activeCategoryId.value, LayoutSettingsManager.SETTING_GALLERY_CAPTION_FIELD, id ?: "", false)
    }

    fun setGalleryCaptionFieldId2(id: String?) {
        _state.update { it.copy(gallerySettings = it.gallerySettings.copy(captionFieldId2 = id)) }
        settingsManager.saveSetting(activeCategoryId.value, LayoutSettingsManager.SETTING_GALLERY_CAPTION_FIELD2, id ?: "", false)
    }

    fun setGalleryForceSquareAspect(force: Boolean) {
        _state.update { it.copy(gallerySettings = it.gallerySettings.copy(forceSquareAspect = force)) }
        settingsManager.saveSetting(
            activeCategoryId.value,
            LayoutSettingsManager.SETTING_GALLERY_FORCE_SQUARE_ASPECT,
            force.toString(),
            false,
        )
    }

    fun setGalleryShowImages(show: Boolean) {
        _state.update { it.copy(gallerySettings = it.gallerySettings.copy(showImages = show)) }
        settingsManager.saveSetting(activeCategoryId.value, LayoutSettingsManager.SETTING_GALLERY_SHOW_IMAGES, show.toString(), false)
    }

    fun toggleEditField(fieldId: String) {
        val current = _state.value.editSettings.visibleFields
        val updated = if (current.contains(fieldId)) current - fieldId else current + fieldId

        // Ensure they are ordered according to allColumns or simply save the new list
        val ordered =
            _state.value.allColumns.filter { it.id in updated }.map { it.id } +
                updated.filter { id -> _state.value.allColumns.none { col -> col.id == id } }

        _state.update { it.copy(editSettings = it.editSettings.copy(visibleFields = ordered)) }
        settingsManager.saveSetting(
            activeCategoryId.value,
            org.edranor.omnix.ui.components.table.LayoutSettingsManager.SETTING_EDIT_VISIBLE_FIELDS,
            ordered.joinToString(","),
        )
    }
}
