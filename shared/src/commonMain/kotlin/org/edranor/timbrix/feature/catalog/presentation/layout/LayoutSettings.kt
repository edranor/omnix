package org.edranor.timbrix.feature.catalog.presentation.layout

import org.edranor.timbrix.feature.catalog.presentation.CatalogColumn
import org.edranor.timbrix.feature.catalog.presentation.ColumnAlignment

data class CardLayoutSettings(
    val visibleColumns: List<CatalogColumn>,
    val columnSpacing: Float,
    val imageSpacing: Float,
    val imageSize: Float,
    val maxHeight: Float,
    val titleFieldCount: Int,
    val titleFontSize: Float,
    val titleSpacing: Float,
    val showImages: Boolean,
    val repeatedTitleColumnIds: Set<String>,
    val abbreviations: Map<String, String>,
)

data class TableLayoutSettings(
    val visibleColumns: List<CatalogColumn>,
    val columnSpacing: Float,
    val titleFieldCount: Int,
    val repeatedTitleColumnIds: Set<String>,
    val abbreviations: Map<String, String>,
)

data class DetailLayoutSettings(
    val generalFields: List<String>,
    val specificsFields: List<String>,
    val hiddenFields: List<String>,
    val abbreviations: Map<String, String>,
)

data class LayoutState(
    val isTableView: Boolean = true,
    val allColumns: List<CatalogColumn> = emptyList(),
    val columnAlignments: Map<String, ColumnAlignment> = emptyMap(),
    val columnWeights: Map<String, Float> = emptyMap(),
    val cardSettings: CardLayoutSettings = CardLayoutSettings(emptyList(), 32f, 16f, 120f, 120f, 1, 16f, 8f, true, emptySet(), emptyMap()),
    val tableSettings: TableLayoutSettings = TableLayoutSettings(emptyList(), 16f, 0, emptySet(), emptyMap()),
    val detailSettings: DetailLayoutSettings = DetailLayoutSettings(emptyList(), emptyList(), emptyList(), emptyMap()),
    val isDiscoveringFields: Boolean = false,
)
