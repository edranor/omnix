package org.edranor.omnix.ui.components.table

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.edranor.omnix.feature.catalog.domain.LayoutScope
import org.edranor.omnix.feature.catalog.presentation.LayoutIntent

class LayoutStateManager(
    private val state: MutableStateFlow<LayoutState>,
    private val settingsManager: LayoutSettingsManager,
    private val getActiveCategoryId: () -> String?,
    private val getActiveCategoryCode: () -> String? = { null },
    private val listTableScope: LayoutScope,
    private val listCardScope: LayoutScope,
    private val listGalleryScope: LayoutScope,
    private val detailsScope: LayoutScope,
    private val editScope: LayoutScope,
) {
    fun processIntent(intent: LayoutIntent) {
        when (intent) {
            is LayoutIntent.SetLayoutMode -> setLayoutMode(intent.mode)
            is LayoutIntent.ToggleColumn -> toggleColumn(intent.column)
            is LayoutIntent.ReorderColumn -> reorderColumn(intent.fromIndex, intent.toIndex)
            is LayoutIntent.ToggleColumnAlignment -> toggleColumnAlignment(intent.column)
            is LayoutIntent.SetColumnWeight -> setColumnWeight(intent.column, intent.weight)
            is LayoutIntent.SetColumnAbbreviation -> setColumnAbbreviation(intent.column, intent.abbr)
            is LayoutIntent.SetDetailColumnAbbreviation -> setDetailColumnAbbreviation(intent.columnId, intent.abbr)

            is LayoutIntent.SetCardImageBackground ->
                updateCardProperty(
                    "imageBackground",
                    intent.bg,
                ) { it.copy(imageBackground = intent.bg) }
            is LayoutIntent.SetTableImageBackground ->
                updateTableProperty(
                    "imageBackground",
                    intent.bg,
                ) { it.copy(imageBackground = intent.bg) }
            is LayoutIntent.SetGalleryImageBackground ->
                updateGalleryProperty(
                    "imageBackground",
                    intent.bg,
                ) { it.copy(imageBackground = intent.bg) }
            is LayoutIntent.SetDetailImageBackground ->
                updateDetailProperty(
                    "imageBackground",
                    intent.bg,
                ) { it.copy(imageBackground = intent.bg) }

            is LayoutIntent.SetCardColumnSpacing ->
                updateCardProperty(
                    "columnSpacing",
                    intent.spacing,
                ) { it.copy(columnSpacing = intent.spacing) }
            is LayoutIntent.SetCardImageSpacing ->
                updateCardProperty(
                    "imageSpacing",
                    intent.spacing,
                ) { it.copy(imageSpacing = intent.spacing) }
            is LayoutIntent.SetCardImageSize -> updateCardProperty("imageSize", intent.size) { it.copy(imageSize = intent.size) }
            is LayoutIntent.SetCardMaxHeight -> updateCardProperty("maxHeight", intent.height) { it.copy(maxHeight = intent.height) }
            is LayoutIntent.SetCardTitleFieldCount ->
                updateCardProperty(
                    "titleFieldCount",
                    intent.count,
                ) { it.copy(titleFieldCount = intent.count) }
            is LayoutIntent.SetCardTitleFontSize ->
                updateCardProperty(
                    "titleFontSize",
                    intent.size,
                ) { it.copy(titleFontSize = intent.size) }
            is LayoutIntent.SetCardTitleSpacing ->
                updateCardProperty(
                    "titleSpacing",
                    intent.spacing,
                ) { it.copy(titleSpacing = intent.spacing) }
            is LayoutIntent.ToggleCardRepeatedTitleColumn -> toggleCardRepeatedTitleColumn(intent.column)
            is LayoutIntent.ToggleCardShowImages ->
                updateCardProperty("showImages", !state.value.cardSettings.showImages) {
                    it.copy(showImages = !it.showImages)
                }

            is LayoutIntent.SetTableTitleFieldCount ->
                updateTableProperty(
                    "titleFieldCount",
                    intent.count,
                ) { it.copy(titleFieldCount = intent.count) }
            is LayoutIntent.SetTableColumnSpacing ->
                updateTableProperty(
                    "columnSpacing",
                    intent.spacing,
                ) { it.copy(columnSpacing = intent.spacing) }
            is LayoutIntent.ToggleTableRepeatedTitleColumn -> toggleTableRepeatedTitleColumn(intent.column)

            is LayoutIntent.SetGalleryItemSize -> updateGalleryProperty("itemSize", intent.size) { it.copy(itemSize = intent.size) }
            is LayoutIntent.SetGalleryCaptionFieldId ->
                updateGalleryProperty(
                    "captionFieldId",
                    intent.id,
                ) { it.copy(captionFieldId = intent.id) }
            is LayoutIntent.SetGalleryCaptionFieldId2 ->
                updateGalleryProperty(
                    "captionFieldId2",
                    intent.id,
                ) { it.copy(captionFieldId2 = intent.id) }
            is LayoutIntent.SetGalleryForceSquareAspect ->
                updateGalleryProperty("forceSquareAspect", intent.force) {
                    it.copy(forceSquareAspect = intent.force)
                }
            is LayoutIntent.SetGalleryShowImages -> updateGalleryProperty("showImages", intent.show) { it.copy(showImages = intent.show) }
        }
    }

    fun setLayoutMode(mode: LayoutMode) {
        state.update { it.copy(layoutMode = mode) }
        settingsManager.saveLayoutMode(getActiveCategoryId(), mode)
    }

    fun toggleColumn(column: TableColumn) {
        val isTable = state.value.layoutMode == LayoutMode.TABLE
        val currentVisible = if (isTable) state.value.tableSettings.visibleColumns else state.value.cardSettings.visibleColumns
        val ordered = if (currentVisible.contains(column)) currentVisible - column else currentVisible + column

        state.update {
            if (isTable) {
                it.copy(tableSettings = it.tableSettings.copy(visibleColumns = ordered))
            } else {
                it.copy(cardSettings = it.cardSettings.copy(visibleColumns = ordered))
            }
        }

        val scope = if (isTable) listTableScope else listCardScope
        ordered.forEach {
            settingsManager.updateFieldVisibility(getActiveCategoryId(), scope, it.id, true, getActiveCategoryCode())
        }
        state.value.allColumns.filterNot { it in ordered }.forEach {
            settingsManager.updateFieldVisibility(getActiveCategoryId(), scope, it.id, false, getActiveCategoryCode())
        }
        settingsManager.saveFieldOrder(getActiveCategoryId(), scope, ordered.map { it.id }, getActiveCategoryCode())
    }

    fun addSpacer() {
        val spacer = TableColumn.Spacer("spacer_${org.edranor.omnix.core.utils.generateUuidString()}")
        val list = state.value.allColumns.toMutableList()
        list.add(spacer)

        val isTable = state.value.layoutMode == LayoutMode.TABLE
        val currentVisible = if (isTable) state.value.tableSettings.visibleColumns else state.value.cardSettings.visibleColumns
        val newVisible = currentVisible.toMutableList().apply { add(spacer) }

        state.update {
            if (isTable) {
                it.copy(allColumns = list, tableSettings = it.tableSettings.copy(visibleColumns = newVisible))
            } else {
                it.copy(allColumns = list, cardSettings = it.cardSettings.copy(visibleColumns = newVisible))
            }
        }

        val scope = if (isTable) listTableScope else listCardScope
        settingsManager.saveFieldOrder(getActiveCategoryId(), scope, newVisible.map { it.id }, getActiveCategoryCode())
    }

    fun reorderColumn(
        fromIndex: Int,
        toIndex: Int,
    ) {
        val list = state.value.allColumns.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices) return
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)

        val isTable = state.value.layoutMode == LayoutMode.TABLE
        val currentVisible = if (isTable) state.value.tableSettings.visibleColumns else state.value.cardSettings.visibleColumns
        val orderedVisible =
            list.filter {
                it in currentVisible
            } + currentVisible.filterIsInstance<TableColumn.DynamicDetail>().filterNot { it in list }

        state.update {
            if (isTable) {
                it.copy(allColumns = list, tableSettings = it.tableSettings.copy(visibleColumns = orderedVisible))
            } else {
                it.copy(allColumns = list, cardSettings = it.cardSettings.copy(visibleColumns = orderedVisible))
            }
        }

        val scope = if (isTable) listTableScope else listCardScope
        settingsManager.saveFieldOrder(getActiveCategoryId(), scope, list.map { it.id }, getActiveCategoryCode())
    }

    fun toggleColumnAlignment(column: TableColumn) {
        val currentMap = state.value.columnAlignments.toMutableMap()
        val currentAlignment = currentMap[column.id] ?: column.alignment
        val newAlignment =
            when (currentAlignment) {
                ColumnAlignment.Left -> ColumnAlignment.Center
                ColumnAlignment.Center -> ColumnAlignment.Right
                ColumnAlignment.Right -> ColumnAlignment.Left
            }
        currentMap[column.id] = newAlignment
        state.update { it.copy(columnAlignments = currentMap) }
        settingsManager.updateFieldAlignment(getActiveCategoryId(), listTableScope, column.id, newAlignment.name)
        settingsManager.updateFieldAlignment(getActiveCategoryId(), listCardScope, column.id, newAlignment.name)
    }

    fun setColumnWeight(
        column: TableColumn,
        weight: Float,
    ) {
        val currentMap = state.value.columnWeights.toMutableMap()
        currentMap[column.id] = weight
        state.update { it.copy(columnWeights = currentMap) }
        settingsManager.updateFieldWeight(getActiveCategoryId(), listTableScope, column.id, weight)
        settingsManager.updateFieldWeight(getActiveCategoryId(), listCardScope, column.id, weight)
    }

    fun setColumnAbbreviation(
        column: TableColumn,
        abbr: String,
    ) {
        val isTable = state.value.layoutMode == LayoutMode.TABLE
        val scope = if (isTable) listTableScope else listCardScope
        val map =
            if (isTable) {
                state.value.tableSettings.abbreviations.toMutableMap()
            } else {
                state.value.cardSettings.abbreviations.toMutableMap()
            }
        if (abbr.isEmpty()) map.remove(column.id) else map[column.id] = abbr

        state.update {
            if (isTable) {
                it.copy(tableSettings = it.tableSettings.copy(abbreviations = map))
            } else {
                it.copy(cardSettings = it.cardSettings.copy(abbreviations = map))
            }
        }
        val serialized = map.entries.joinToString(",") { "${it.key}:${it.value}" }
        settingsManager.updateLayoutProperty(getActiveCategoryId(), scope, "abbreviations", serialized)
    }

    fun setDetailColumnAbbreviation(
        columnId: String,
        abbr: String,
    ) {
        if (getActiveCategoryId() == null) return
        val map = state.value.detailSettings.abbreviations.toMutableMap()
        if (abbr.isBlank()) map.remove(columnId) else map[columnId] = abbr
        state.update { it.copy(detailSettings = it.detailSettings.copy(abbreviations = map)) }
    }

    fun toggleCardRepeatedTitleColumn(column: TableColumn) {
        val current = state.value.cardSettings.repeatedTitleColumnIds.toMutableSet()
        if (current.contains(column.id)) current.remove(column.id) else current.add(column.id)
        state.update { it.copy(cardSettings = it.cardSettings.copy(repeatedTitleColumnIds = current)) }
    }

    fun toggleTableRepeatedTitleColumn(column: TableColumn) {
        val current = state.value.tableSettings.repeatedTitleColumnIds.toMutableSet()
        if (current.contains(column.id)) current.remove(column.id) else current.add(column.id)
        state.update { it.copy(tableSettings = it.tableSettings.copy(repeatedTitleColumnIds = current)) }
    }

    private inline fun <T> updateCardProperty(
        key: String,
        value: T,
        crossinline updateState: (CardLayoutSettings) -> CardLayoutSettings,
    ) {
        state.update { it.copy(cardSettings = updateState(it.cardSettings)) }
        settingsManager.updateLayoutProperty(getActiveCategoryId(), listCardScope, key, value?.toString())
    }

    private inline fun <T> updateTableProperty(
        key: String,
        value: T,
        crossinline updateState: (TableLayoutSettings) -> TableLayoutSettings,
    ) {
        state.update { it.copy(tableSettings = updateState(it.tableSettings)) }
        settingsManager.updateLayoutProperty(getActiveCategoryId(), listTableScope, key, value?.toString())
    }

    private inline fun <T> updateGalleryProperty(
        key: String,
        value: T,
        crossinline updateState: (GalleryLayoutSettings) -> GalleryLayoutSettings,
    ) {
        state.update { it.copy(gallerySettings = updateState(it.gallerySettings)) }
        settingsManager.updateLayoutProperty(getActiveCategoryId(), listGalleryScope, key, value?.toString())
    }

    private inline fun <T> updateDetailProperty(
        key: String,
        value: T,
        crossinline updateState: (DetailLayoutSettings) -> DetailLayoutSettings,
    ) {
        state.update { it.copy(detailSettings = updateState(it.detailSettings)) }
        settingsManager.updateLayoutProperty(getActiveCategoryId(), detailsScope, key, value?.toString())
    }

    fun setCardColumnSpacing(spacing: Float) = updateCardProperty("columnSpacing", spacing) { it.copy(columnSpacing = spacing) }

    fun setCardImageSpacing(spacing: Float) = updateCardProperty("imageSpacing", spacing) { it.copy(imageSpacing = spacing) }

    fun setCardImageSize(size: Float) = updateCardProperty("imageSize", size) { it.copy(imageSize = size) }

    fun setCardMaxHeight(height: Float) = updateCardProperty("maxHeight", height) { it.copy(maxHeight = height) }

    fun setCardTitleFieldCount(count: Int) = updateCardProperty("titleFieldCount", count) { it.copy(titleFieldCount = count) }

    fun setCardTitleFontSize(size: Float) = updateCardProperty("titleFontSize", size) { it.copy(titleFontSize = size) }

    fun setCardTitleSpacing(spacing: Float) = updateCardProperty("titleSpacing", spacing) { it.copy(titleSpacing = spacing) }

    fun toggleCardShowImages() =
        updateCardProperty(
            "showImages",
            !state.value.cardSettings.showImages,
        ) { it.copy(showImages = !it.showImages) }

    fun setTableTitleFieldCount(count: Int) = updateTableProperty("titleFieldCount", count) { it.copy(titleFieldCount = count) }

    fun setTableColumnSpacing(spacing: Float) = updateTableProperty("columnSpacing", spacing) { it.copy(columnSpacing = spacing) }

    fun setGalleryItemSize(size: Float) = updateGalleryProperty("itemSize", size) { it.copy(itemSize = size) }

    fun setGalleryCaptionFieldId(id: String?) = updateGalleryProperty("captionFieldId", id) { it.copy(captionFieldId = id) }

    fun setGalleryCaptionFieldId2(id: String?) = updateGalleryProperty("captionFieldId2", id) { it.copy(captionFieldId2 = id) }

    fun setGalleryForceSquareAspect(force: Boolean) =
        updateGalleryProperty(
            "forceSquareAspect",
            force,
        ) { it.copy(forceSquareAspect = force) }

    fun setGalleryShowImages(show: Boolean) = updateGalleryProperty("showImages", show) { it.copy(showImages = show) }

    fun resetTableToBlueprint() {
        val catId = getActiveCategoryId()
        settingsManager.resetLayout(catId, listTableScope)
        settingsManager.resetLayout(catId, listCardScope)
        settingsManager.resetLayout(catId, listGalleryScope)
    }

    fun resetDetailToBlueprint() {
        val catId = getActiveCategoryId()
        settingsManager.resetLayout(catId, detailsScope)
    }

    fun resetToBlueprint() {
        resetTableToBlueprint()
        resetDetailToBlueprint()
        settingsManager.resetLayout(getActiveCategoryId(), editScope)
    }

    fun updateDetailFields(layoutElements: List<LayoutNode>) {
        state.update { it.copy(detailSettings = it.detailSettings.copy(layoutElements = layoutElements)) }
    }

    fun saveDetailFieldsAsDefault() {
        val serialized = state.value.detailSettings.abbreviations.entries.joinToString(",") { "${it.key}:${it.value}" }
        settingsManager.updateLayoutProperty(getActiveCategoryId(), detailsScope, "abbreviations", serialized)
    }

    fun updateDetailSettings(settings: DetailLayoutSettings) {
        settingsManager.saveDetailSettings(getActiveCategoryId(), detailsScope, settings, getActiveCategoryCode())
        state.update { it.copy(detailSettings = settings) }
    }

    fun updateEditSettings(layoutElements: List<LayoutNode>) {
        settingsManager.saveEditSettings(getActiveCategoryId(), editScope, layoutElements, getActiveCategoryCode())
        state.update { it.copy(editSettings = it.editSettings.copy(layoutElements = layoutElements)) }
    }
}
