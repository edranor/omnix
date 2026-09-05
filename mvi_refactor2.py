import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CatalogLayoutViewModel.kt"
with open(filepath, "r") as f:
    content = f.read()

helpers = """
    fun processIntent(intent: LayoutIntent) {
        when (intent) {
            is LayoutIntent.SetLayoutMode -> setLayoutMode(intent.mode)
            is LayoutIntent.ToggleColumn -> toggleColumn(intent.column)
            is LayoutIntent.ReorderColumn -> reorderColumn(intent.fromIndex, intent.toIndex)
            is LayoutIntent.ToggleColumnAlignment -> toggleColumnAlignment(intent.column)
            is LayoutIntent.SetColumnWeight -> setColumnWeight(intent.columnId, intent.weight)
            is LayoutIntent.SetColumnAbbreviation -> setColumnAbbreviation(intent.column, intent.abbr)
            is LayoutIntent.SetDetailColumnAbbreviation -> setDetailColumnAbbreviation(intent.columnId, intent.abbr)
            
            is LayoutIntent.SetCardImageBackground -> updateCardProperty("imageBackground", intent.bg) { it.copy(imageBackground = intent.bg) }
            is LayoutIntent.SetTableImageBackground -> updateTableProperty("imageBackground", intent.bg) { it.copy(imageBackground = intent.bg) }
            is LayoutIntent.SetGalleryImageBackground -> updateGalleryProperty("imageBackground", intent.bg) { it.copy(imageBackground = intent.bg) }
            is LayoutIntent.SetDetailImageBackground -> updateDetailProperty("imageBackground", intent.bg) { it.copy(imageBackground = intent.bg) }
            
            is LayoutIntent.SetCardColumnSpacing -> updateCardProperty("columnSpacing", intent.spacing) { it.copy(columnSpacing = intent.spacing) }
            is LayoutIntent.SetCardImageSpacing -> updateCardProperty("imageSpacing", intent.spacing) { it.copy(imageSpacing = intent.spacing) }
            is LayoutIntent.SetCardImageSize -> updateCardProperty("imageSize", intent.spacing) { it.copy(imageSize = intent.spacing) }
            is LayoutIntent.SetCardMaxHeight -> updateCardProperty("maxHeight", intent.height) { it.copy(maxHeight = intent.height) }
            is LayoutIntent.SetCardTitleFieldCount -> updateCardProperty("titleFieldCount", intent.count) { it.copy(titleFieldCount = intent.count) }
            is LayoutIntent.SetCardTitleFontSize -> updateCardProperty("titleFontSize", intent.size) { it.copy(titleFontSize = intent.size) }
            is LayoutIntent.SetCardTitleSpacing -> updateCardProperty("titleSpacing", intent.spacing) { it.copy(titleSpacing = intent.spacing) }
            is LayoutIntent.ToggleCardRepeatedTitleColumn -> toggleCardRepeatedTitleColumn(intent.column)
            is LayoutIntent.ToggleCardShowImages -> updateCardProperty("showImages", !_state.value.cardSettings.showImages) { it.copy(showImages = !it.showImages) }
            
            is LayoutIntent.SetTableTitleFieldCount -> updateTableProperty("titleFieldCount", intent.count) { it.copy(titleFieldCount = intent.count) }
            is LayoutIntent.SetTableColumnSpacing -> updateTableProperty("columnSpacing", intent.spacing) { it.copy(columnSpacing = intent.spacing) }
            is LayoutIntent.ToggleTableRepeatedTitleColumn -> toggleTableRepeatedTitleColumn(intent.column)
            
            is LayoutIntent.SetGalleryItemSize -> updateGalleryProperty("itemSize", intent.size) { it.copy(itemSize = intent.size) }
            is LayoutIntent.SetGalleryCaptionFieldId -> updateGalleryProperty("captionFieldId", intent.id) { it.copy(captionFieldId = intent.id) }
            is LayoutIntent.SetGalleryCaptionFieldId2 -> updateGalleryProperty("captionFieldId2", intent.id) { it.copy(captionFieldId2 = intent.id) }
            is LayoutIntent.SetGalleryForceSquareAspect -> updateGalleryProperty("forceSquareAspect", intent.force) { it.copy(forceSquareAspect = intent.force) }
            is LayoutIntent.SetGalleryShowImages -> updateGalleryProperty("showImages", intent.show) { it.copy(showImages = intent.show) }
        }
    }

    private inline fun <T> updateCardProperty(key: String, value: T, crossinline updateState: (org.edranor.omnix.ui.components.table.CardLayoutSettings) -> org.edranor.omnix.ui.components.table.CardLayoutSettings) {
        _state.update { it.copy(cardSettings = updateState(it.cardSettings)) }
        settingsManager.updateLayoutProperty(activeCategoryId.value, org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_CARD, key, value?.toString())
    }

    private inline fun <T> updateTableProperty(key: String, value: T, crossinline updateState: (org.edranor.omnix.ui.components.table.TableLayoutSettings) -> org.edranor.omnix.ui.components.table.TableLayoutSettings) {
        _state.update { it.copy(tableSettings = updateState(it.tableSettings)) }
        settingsManager.updateLayoutProperty(activeCategoryId.value, org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_TABLE, key, value?.toString())
    }

    private inline fun <T> updateGalleryProperty(key: String, value: T, crossinline updateState: (org.edranor.omnix.ui.components.table.GalleryLayoutSettings) -> org.edranor.omnix.ui.components.table.GalleryLayoutSettings) {
        _state.update { it.copy(gallerySettings = updateState(it.gallerySettings)) }
        settingsManager.updateLayoutProperty(activeCategoryId.value, org.edranor.omnix.feature.catalog.domain.LayoutScope.GALLERY, key, value?.toString())
    }

    private inline fun <T> updateDetailProperty(key: String, value: T, crossinline updateState: (org.edranor.omnix.ui.components.table.DetailLayoutSettings) -> org.edranor.omnix.ui.components.table.DetailLayoutSettings) {
        _state.update { it.copy(detailSettings = updateState(it.detailSettings)) }
        settingsManager.updateLayoutProperty(activeCategoryId.value, org.edranor.omnix.feature.catalog.domain.LayoutScope.ITEM_DETAIL, key, value?.toString())
    }
"""

with open(filepath, "r") as f:
    lines = f.readlines()

out = []
skip = False
for i, line in enumerate(lines):
    if "fun setCardImageBackground(" in line:
        skip = True
        out.append(helpers)
    elif "fun toggleEditField(" in line:
        skip = False
    
    if not skip:
        out.append(line)

with open(filepath, "w") as f:
    f.write("".join(out))

print("Modified CatalogLayoutViewModel")
