package org.edranor.omnix.ui.components.table

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.edranor.omnix.feature.catalog.domain.LayoutScope
import org.edranor.omnix.feature.catalog.presentation.LayoutIntent

/**
 * State coordinator for table, card, gallery, detail, and edit layout representations.
 *
 * Manages reactive updates to [LayoutState] and coordinates persisting changes
 * via [LayoutSettingsManager].
 *
 * @property state The mutable state flow containing the current [LayoutState].
 * @property settingsManager The settings manager responsible for persisting layout changes.
 * @property getActiveCategoryId Supplier function returning the active category ID.
 * @property getActiveCategoryCode Supplier function returning the active category code.
 * @property listTableScope The layout scope for table list views.
 * @property listCardScope The layout scope for card list views.
 * @property listGalleryScope The layout scope for gallery list views.
 * @property detailsScope The layout scope for detail views.
 * @property editScope The layout scope for edit views.
 */
@Suppress("TooManyFunctions")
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
    /**
     * Dispatches a [LayoutIntent] to update layout state and persist changes.
     *
     * @param intent The layout intent to process.
     */
    @Suppress("LongMethod")
    fun processIntent(intent: LayoutIntent) {
        when (intent) {
            is LayoutIntent.SetLayoutMode -> setLayoutMode(intent.mode)
            is LayoutIntent.ToggleColumn -> toggleColumn(intent.column)
            is LayoutIntent.ReorderColumn -> reorderColumn(intent.fromIndex, intent.toIndex)
            is LayoutIntent.ToggleColumnAlignment -> toggleColumnAlignment(intent.column)
            is LayoutIntent.SetColumnWeight -> setColumnWeight(intent.column, intent.weight)
            is LayoutIntent.SetColumnAbbreviation -> setColumnAbbreviation(intent.column, intent.abbr)
            is LayoutIntent.SetColumnWrap -> setColumnWrap(intent.column, intent.wrap)
            is LayoutIntent.SetColumnReserveSpace -> setColumnReserveSpace(intent.column, intent.reserveSpace)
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
            is LayoutIntent.SetCardLabelWidth ->
                updateCardProperty(
                    "labelWidth",
                    intent.width,
                ) { it.copy(labelWidth = intent.width) }
            is LayoutIntent.SetCardLabelColumnWidth ->
                updateCardProperty(
                    "labelWidth",
                    intent.width,
                ) { it.copy(labelWidth = intent.width) }
            is LayoutIntent.SetCardColumnWidth ->
                updateCardProperty(
                    "columnWidth",
                    intent.width,
                ) { it.copy(columnWidth = intent.width) }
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
            is LayoutIntent.SetGalleryCaptionFieldId3 ->
                updateGalleryProperty(
                    "captionFieldId3",
                    intent.id,
                ) { it.copy(captionFieldId3 = intent.id) }
            is LayoutIntent.SetGalleryForceSquareAspect ->
                updateGalleryProperty("forceSquareAspect", intent.force) {
                    it.copy(forceSquareAspect = intent.force)
                }
            is LayoutIntent.SetGalleryBreakRowOnShapeChange ->
                updateGalleryProperty("breakRowOnShapeChange", intent.breakRow) {
                    it.copy(breakRowOnShapeChange = intent.breakRow)
                }
            is LayoutIntent.SetGalleryRowSpacing ->
                updateGalleryProperty("rowSpacing", intent.spacing) {
                    it.copy(rowSpacing = intent.spacing)
                }
            is LayoutIntent.SetGalleryColumnSpacing ->
                updateGalleryProperty("columnSpacing", intent.spacing) {
                    it.copy(columnSpacing = intent.spacing)
                }
            is LayoutIntent.SetGalleryShowImages -> updateGalleryProperty("showImages", intent.show) { it.copy(showImages = intent.show) }
        }
    }

    /**
     * Sets the active [LayoutMode] and persists the preference.
     *
     * @param mode The new layout mode.
     */
    fun setLayoutMode(mode: LayoutMode) {
        state.update { it.copy(layoutMode = mode) }
        settingsManager.saveLayoutMode(getActiveCategoryId(), mode)
    }

    /**
     * Toggles visibility of the specified column in the current layout mode and persists changes.
     *
     * @param column The column to toggle.
     */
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

    /**
     * Inserts a new spacer column into the visible column list.
     */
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

    /**
     * Reorders a column from [fromIndex] to [toIndex] and persists the new order.
     *
     * @param fromIndex Original position of the column.
     * @param toIndex Target position of the column.
     */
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

    /**
     * Cycles the alignment of the given column (Left -> Center -> Right -> Left).
     *
     * @param column The column whose alignment is being toggled.
     */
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

    /**
     * Sets the proportional weight for a column in the current layout scopes.
     *
     * @param column The target column.
     * @param weight The new weight value.
     */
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

    /**
     * Sets or removes a custom abbreviation for a column header.
     *
     * @param column The target column.
     * @param abbr The abbreviation string, or empty to remove.
     */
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

    /**
     * Sets whether a column's text content wraps in the card layout.
     *
     * @param column The target column.
     * @param wrap True to enable text wrapping, false for single line with ellipsis.
     */
    fun setColumnWrap(
        column: TableColumn,
        wrap: Boolean,
    ) {
        val currentWraps = state.value.columnWraps.toMutableMap()
        currentWraps[column.id] = wrap
        val cardWraps = state.value.cardSettings.fieldWraps.toMutableMap()
        cardWraps[column.id] = wrap
        state.update {
            it.copy(
                columnWraps = currentWraps,
                cardSettings = it.cardSettings.copy(fieldWraps = cardWraps),
            )
        }
        settingsManager.updateFieldWrap(getActiveCategoryId(), listCardScope, column.id, wrap, getActiveCategoryCode())
    }

    /**
     * Sets whether UI layout space is reserved for a column even when empty in the card layout.
     *
     * @param column The target column.
     * @param reserveSpace True to allocate UI space when blank/null, false otherwise.
     */
    fun setColumnReserveSpace(
        column: TableColumn,
        reserveSpace: Boolean,
    ) {
        val currentReserveSpaces = state.value.columnReserveSpaces.toMutableMap()
        currentReserveSpaces[column.id] = reserveSpace
        val cardReserveSpaces = state.value.cardSettings.fieldReserveSpaces.toMutableMap()
        cardReserveSpaces[column.id] = reserveSpace
        state.update {
            it.copy(
                columnReserveSpaces = currentReserveSpaces,
                cardSettings = it.cardSettings.copy(fieldReserveSpaces = cardReserveSpaces),
            )
        }
        settingsManager.updateFieldReserveSpace(getActiveCategoryId(), listCardScope, column.id, reserveSpace, getActiveCategoryCode())
    }

    /**
     * Sets or removes an abbreviation for a detail field.
     *
     * @param columnId The identifier of the column/field.
     * @param abbr The abbreviation string, or blank to remove.
     */
    fun setDetailColumnAbbreviation(
        columnId: String,
        abbr: String,
    ) {
        if (getActiveCategoryId() == null) return
        val map = state.value.detailSettings.abbreviations.toMutableMap()
        if (abbr.isBlank()) map.remove(columnId) else map[columnId] = abbr
        state.update { it.copy(detailSettings = it.detailSettings.copy(abbreviations = map)) }
    }

    /**
     * Toggles whether a column appears in the repeated title section of cards.
     *
     * @param column The column to toggle.
     */
    fun toggleCardRepeatedTitleColumn(column: TableColumn) {
        val current = state.value.cardSettings.repeatedTitleColumnIds.toMutableSet()
        if (current.contains(column.id)) current.remove(column.id) else current.add(column.id)
        state.update { it.copy(cardSettings = it.cardSettings.copy(repeatedTitleColumnIds = current)) }
    }

    /**
     * Toggles whether a column appears in the repeated title section of table views.
     *
     * @param column The column to toggle.
     */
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

    fun setCardLabelWidth(width: Float) = updateCardProperty("labelWidth", width) { it.copy(labelWidth = width) }

    fun setCardLabelColumnWidth(width: Float) = setCardLabelWidth(width)

    fun setCardColumnWidth(width: Float) = updateCardProperty("columnWidth", width) { it.copy(columnWidth = width) }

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

    /**
     * Sets the field ID to display as the third caption in gallery layout.
     *
     * @param id The field ID or column identifier, or null to disable.
     */
    fun setGalleryCaptionFieldId3(id: String?) = updateGalleryProperty("captionFieldId3", id) { it.copy(captionFieldId3 = id) }

    fun setGalleryForceSquareAspect(force: Boolean) =
        updateGalleryProperty(
            "forceSquareAspect",
            force,
        ) { it.copy(forceSquareAspect = force) }

    /**
     * Sets whether gallery rows should break when item shape changes and rows should be horizontally centered.
     *
     * @param breakRow True to break rows on item shape change and center items.
     */
    fun setGalleryBreakRowOnShapeChange(breakRow: Boolean) =
        updateGalleryProperty(
            "breakRowOnShapeChange",
            breakRow,
        ) { it.copy(breakRowOnShapeChange = breakRow) }

    /**
     * Sets the vertical spacing in dp between rows in gallery layout.
     *
     * @param spacing The vertical row spacing in dp.
     */
    fun setGalleryRowSpacing(spacing: Float) =
        updateGalleryProperty(
            "rowSpacing",
            spacing,
        ) { it.copy(rowSpacing = spacing) }

    /**
     * Sets the horizontal spacing in dp between columns/cards in gallery layout.
     *
     * @param spacing The horizontal column spacing in dp.
     */
    fun setGalleryColumnSpacing(spacing: Float) =
        updateGalleryProperty(
            "columnSpacing",
            spacing,
        ) { it.copy(columnSpacing = spacing) }

    fun setGalleryShowImages(show: Boolean) = updateGalleryProperty("showImages", show) { it.copy(showImages = show) }

    /**
     * Resets table, card, and gallery settings back to their factory blueprint defaults.
     */
    fun resetTableToBlueprint() {
        val catId = getActiveCategoryId()
        val catCode = getActiveCategoryCode()
        val allCols = state.value.allColumns
        settingsManager.resetLayout(catId, listTableScope)
        settingsManager.resetLayout(catId, listCardScope)
        settingsManager.resetLayout(catId, listGalleryScope)
        val tableSettings = settingsManager.loadTableSettings(catId, listTableScope, allCols, catCode)
        val cardSettings = settingsManager.loadCardSettings(catId, listCardScope, allCols, catCode)
        val gallerySettings = settingsManager.loadGallerySettings(catId, listGalleryScope, catCode)
        val columnAlignments = settingsManager.loadAlignments(catId, listTableScope, catCode)
        val columnWeights = settingsManager.loadWeights(catId, listTableScope, catCode)
        val columnWraps = cardSettings.fieldWraps
        val columnReserveSpaces = cardSettings.fieldReserveSpaces
        state.update {
            it.copy(
                tableSettings = tableSettings,
                cardSettings = cardSettings,
                gallerySettings = gallerySettings,
                columnAlignments = columnAlignments,
                columnWeights = columnWeights,
                columnWraps = columnWraps,
                columnReserveSpaces = columnReserveSpaces,
            )
        }
    }

    /**
     * Resets item detail settings back to their factory blueprint defaults.
     */
    fun resetDetailToBlueprint() {
        val catId = getActiveCategoryId()
        val catCode = getActiveCategoryCode()
        val allCols = state.value.allColumns
        settingsManager.resetLayout(catId, detailsScope)
        val detailSettings = settingsManager.loadDetailSettings(catId, detailsScope, allCols, catCode)
        state.update { it.copy(detailSettings = detailSettings) }
    }

    /**
     * Resets item edit form settings back to their factory blueprint defaults.
     */
    fun resetEditToBlueprint() {
        val catId = getActiveCategoryId()
        val catCode = getActiveCategoryCode()
        val allCols = state.value.allColumns
        settingsManager.resetLayout(catId, editScope)
        val editSettings = settingsManager.loadEditSettings(catId, editScope, allCols, catCode)
        state.update { it.copy(editSettings = editSettings) }
    }

    /**
     * Resets all layouts (table, detail, edit) back to blueprint defaults.
     */
    fun resetToBlueprint() {
        resetTableToBlueprint()
        resetDetailToBlueprint()
        resetEditToBlueprint()
    }

    /**
     * Updates the detail fields in the active state.
     *
     * @param layoutElements The list of [LayoutNode] elements for detail view.
     */
    fun updateDetailFields(layoutElements: List<LayoutNode>) {
        state.update { it.copy(detailSettings = it.detailSettings.copy(layoutElements = layoutElements)) }
    }

    /**
     * Persists the detail field abbreviations to settings.
     */
    fun saveDetailFieldsAsDefault() {
        val serialized = state.value.detailSettings.abbreviations.entries.joinToString(",") { "${it.key}:${it.value}" }
        settingsManager.updateLayoutProperty(getActiveCategoryId(), detailsScope, "abbreviations", serialized)
    }

    /**
     * Persists and applies the new [DetailLayoutSettings].
     *
     * @param settings The new detail layout settings.
     */
    fun updateDetailSettings(settings: DetailLayoutSettings) {
        settingsManager.saveDetailSettings(getActiveCategoryId(), detailsScope, settings, getActiveCategoryCode())
        state.update { it.copy(detailSettings = settings) }
    }

    /**
     * Persists and applies the new edit layout elements.
     *
     * @param layoutElements The list of [LayoutNode] elements for the edit view.
     */
    fun updateEditSettings(layoutElements: List<LayoutNode>) {
        settingsManager.saveEditSettings(getActiveCategoryId(), editScope, layoutElements, getActiveCategoryCode())
        state.update { it.copy(editSettings = it.editSettings.copy(layoutElements = layoutElements)) }
    }
}
