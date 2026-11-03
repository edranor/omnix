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

@file:Suppress("FunctionName", "ktlint:standard:function-naming", "ktlint:standard:max-line-length")

package org.edranor.omnix.ui.components.table

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.OmnixVerticalScrollbar
import org.edranor.omnix.ui.components.pageUpDownScroll

/**
 * A composable that displays a paginated list of catalog items in a tabular format.
 *
 * @param items The list of [ReferenceItemModel] to display.
 * @param visibleColumns The list of [TableColumn] defining which properties are visible.
 * @param columnAlignments A map defining text alignments for each column.
 * @param columnWeights A map defining the layout weight (width) for each column.
 * @param columnAbbreviations A map defining short header abbreviations for each column.
 * @param listState The [LazyListState] used for scroll position.
 * @param onNextPage Callback invoked to load the next page of items.
 * @param variantCache Cache containing loaded variants.
 * @param onLoadMajorVariants Callback to load major variants.
 * @param onLoadMinorVariants Callback to load minor variants.
 * @param onLoadOverprintVariants Callback to load overprint variants.
 * @param tableTitleFieldCount Number of fields to show in the table title.
 * @param tableRepeatedTitleColumnIds Set of column IDs repeated in the table body.
 * @param onImageDropped Callback invoked when an image file is dropped.
 * @param onLoadImageBlob Callback to fetch image blob data.
 * @param onDeleteReferenceItem Callback invoked to delete an item.
 * @param onViewReferenceItem Callback invoked to view an item.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming", "OutdatedDocumentation")
@Composable
fun <T : org.edranor.omnix.feature.catalog.domain.TableRowData> DataTableView(
    items: List<T>,
    visibleColumns: List<org.edranor.omnix.ui.components.table.TableColumn>,
    columnAlignments: Map<String, org.edranor.omnix.ui.components.table.ColumnAlignment>,
    columnWeights: Map<String, Float>,
    columnAbbreviations: Map<String, String> = emptyMap(),
    listState: LazyListState = rememberLazyListState(),
    onNextPage: () -> Unit,
    variantCache: Map<String, List<ReferenceItemModel>>,
    onLoadMajorVariants: (sourceId: String, sourceRef: String) -> Unit,
    onLoadMinorVariants: (sourceId: String, sourceRef: String) -> Unit,
    onLoadOverprintVariants: (sourceId: String, sourceRef: String) -> Unit,
    tableTitleFieldCount: Int = 0,
    tableRepeatedTitleColumnIds: Set<String> = emptySet(),
    tableColumnSpacing: Float = 16f,
    onImageDropped: ((String, ByteArray) -> Unit)? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    imageBackground: String = "white",
    onDeleteReferenceItem: ((String) -> Unit)? = null,
    onViewReferenceItem: ((String) -> Unit)? = null,
    onAddToInventory: ((String) -> Unit)? = null,
    onAddToWishlist: ((String) -> Unit)? = null,
    onAddToAlbum: ((String) -> Unit)? = null,
    onAddToSet: ((String) -> Unit)? = null,
    onRemoveFromSet: ((String) -> Unit)? = null,
    onAddToTheme: ((String) -> Unit)? = null,
    onRemoveFromTheme: ((String) -> Unit)? = null,
    removeFromSetText: String = "Remove from Set",
    removeFromThemeText: String = "Remove from Theme",
    onExcludeFromView: ((String) -> Unit)? = null,
    onPublishToStorefront: ((String) -> Unit)? = null,
    tools: List<org.edranor.omnix.core.domain.tools.CustomTool> = emptyList(),
    onExecuteTool: (
        (
            org.edranor.omnix.core.domain.tools.CustomTool,
            org.edranor.omnix.feature.catalog.domain.ReferenceItemModel,
        ) -> Unit
    )? = null,
    modifier: Modifier = Modifier,
    autoFocus: Boolean = true,
) {
    val titleColumns = visibleColumns.take(tableTitleFieldCount)
    val bodyColumns = visibleColumns.filter { it !in titleColumns || tableRepeatedTitleColumnIds.contains(it.id) }

    LaunchedEffect(listState, items.size) {
        androidx.compose.runtime.snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
            .collect { lastVisibleIndex ->
                if (lastVisibleIndex != null && lastVisibleIndex >= items.size - 5 && items.isNotEmpty()) {
                    onNextPage()
                }
            }
    }

    val resolvedColumns =
        androidx.compose.runtime.remember(bodyColumns, columnWeights, columnAlignments, columnAbbreviations) {
            bodyColumns.map { column ->
                ResolvedTableColumn(
                    column = column,
                    weight = columnWeights[column.id] ?: column.weight,
                    alignment = columnAlignments[column.id] ?: column.alignment,
                    customAbbreviation = columnAbbreviations[column.id],
                )
            }
        }

    // Helper to get title for an item
    val getTitleForItem: (T) -> String? = { item ->
        val refItem = item.referenceItem
        if (titleColumns.isNotEmpty()) {
            titleColumns.mapNotNull { column ->
                if (column is org.edranor.omnix.ui.components.table.TableColumn.DynamicDetail) {
                    refItem?.details?.get(column.jsonKey)
                        ?: column.aliases.firstNotNullOfOrNull { refItem?.details?.get(it) }
                } else if (((column as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: column.internalName) == "title") {
                    refItem?.title
                } else {
                    refItem?.let {
                        org.edranor.omnix.feature.catalog.domain.CoreFieldResolver.getReferenceValue(
                            it,
                            (column as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: column.internalName,
                        )
                    }
                }
            }.joinToString(" - ").ifBlank { "Untitled" }
        } else {
            null
        }
    }

    // Group items sequentially to preserve order but group consecutive identical titles
    val groupedItems = mutableListOf<Pair<String?, List<T>>>()
    if (items.isNotEmpty()) {
        var currentTitle = getTitleForItem(items.first())
        var currentGroup = mutableListOf<T>()

        for (item in items) {
            val title = getTitleForItem(item)
            if (title == currentTitle) {
                currentGroup.add(item)
            } else {
                groupedItems.add(currentTitle to currentGroup)
                currentTitle = title
                currentGroup = mutableListOf(item)
            }
        }
        if (currentGroup.isNotEmpty()) {
            groupedItems.add(currentTitle to currentGroup)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        var lightboxItemIndex by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Int?>(null) }
        Surface(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
            ) {
                val defaultCatNames = items.mapNotNull { it.referenceItem?.defaultCatalogName }.distinct()
                val isMixed = defaultCatNames.size > 1
                val catalogColumn =
                    resolvedColumns.find {
                        ((it.column as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: it.column.internalName) == "catalog_code"
                    }
                val catalogBaseName = catalogColumn?.customAbbreviation ?: catalogColumn?.column?.displayTitle ?: "Cat. No"
                val catalogHeader =
                    when {
                        defaultCatNames.isEmpty() -> catalogBaseName
                        !isMixed -> "$catalogBaseName (${defaultCatNames.first()})"
                        else -> "$catalogBaseName (*)"
                    }

                val sourceCodes = items.mapNotNull { it.referenceItem?.sourceCode }.distinct()
                val isMixedSource = sourceCodes.size > 1
                val sourceColumn =
                    resolvedColumns.find {
                        ((it.column as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: it.column.internalName) == "source_ref"
                    }
                val sourceBaseName = sourceColumn?.customAbbreviation ?: sourceColumn?.column?.displayTitle ?: "Source Ref"
                val sourceHeader =
                    when {
                        sourceCodes.isEmpty() -> sourceBaseName
                        !isMixedSource -> "$sourceBaseName (${sourceCodes.first()})"
                        else -> "$sourceBaseName (*)"
                    }

                val catalogHeaderTooltip =
                    if (!isMixed && defaultCatNames.isNotEmpty()) {
                        items.firstOrNull { it.referenceItem?.defaultCatalogName == defaultCatNames.first() }?.referenceItem?.defaultCatalogFullName
                    } else {
                        null
                    }

                val sourceHeaderTooltip =
                    if (!isMixedSource && sourceCodes.isNotEmpty()) {
                        items.firstOrNull { it.referenceItem?.sourceCode == sourceCodes.first() }?.referenceItem?.sourceFullName
                    } else {
                        null
                    }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth().height(38.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(
                                    start = Dimens.paddingMedium,
                                    end = Dimens.paddingMedium,
                                ),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        DataTableRow(
                            isHeader = true,
                            isMixedCatalog = isMixed,
                            catalogHeaderOverride = catalogHeader,
                            catalogHeaderTooltip = catalogHeaderTooltip,
                            isMixedSource = isMixedSource,
                            sourceHeaderOverride = sourceHeader,
                            sourceHeaderTooltip = sourceHeaderTooltip,
                            resolvedColumns = resolvedColumns,
                            columnSpacing = tableColumnSpacing,
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                ) {
                    LazyColumn(
                        state = listState,
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .pageUpDownScroll(listState, autoFocus = autoFocus),
                        contentPadding =
                            PaddingValues(
                                start = Dimens.paddingMedium,
                                end = Dimens.paddingMedium,
                                top = Dimens.paddingSmall,
                                bottom = Dimens.paddingSmall,
                            ),
                    ) {
                        groupedItems.forEachIndexed { groupIndex, (titleText, groupItems) ->
                            if (titleText != null) {
                                item(key = "title_${titleText}_$groupIndex") {
                                    androidx.compose.material3.Text(
                                        text = titleText,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier =
                                            Modifier.padding(
                                                start = Dimens.paddingSmall,
                                                top = Dimens.paddingMedium,
                                                bottom = Dimens.paddingSmall,
                                            ),
                                    )
                                }
                            }

                            itemsIndexed(
                                items = groupItems,
                                key = { _, item -> item.id },
                            ) { index, item ->
                                DataTableRow(
                                    isHeader = false,
                                    isMixedCatalog = isMixed,
                                    isMixedSource = isMixedSource,
                                    item = item,
                                    resolvedColumns = resolvedColumns,
                                    columnSpacing = tableColumnSpacing,
                                    variantCache = variantCache,
                                    onLoadMajorVariants = onLoadMajorVariants,
                                    onLoadMinorVariants = onLoadMinorVariants,
                                    onLoadOverprintVariants = onLoadOverprintVariants,
                                    onImageDropped = onImageDropped?.let { callback -> { bytes -> callback(item.id, bytes) } },
                                    onLoadImageBlob = onLoadImageBlob,
                                    imageBackground = imageBackground,
                                    onDelete = onDeleteReferenceItem?.let { callback -> { callback(item.id) } },
                                    onView = onViewReferenceItem?.let { callback -> { callback(item.id) } },
                                    onAddToInventory = onAddToInventory?.let { { it(item.id) } },
                                    onAddToWishlist = onAddToWishlist?.let { { it(item.id) } },
                                    onAddToAlbum = onAddToAlbum?.let { { it(item.id) } },
                                    onAddToSet = onAddToSet?.let { { it(item.id) } },
                                    onRemoveFromSet = onRemoveFromSet?.let { { it(item.id) } },
                                    onAddToTheme = onAddToTheme?.let { { it(item.id) } },
                                    onRemoveFromTheme = onRemoveFromTheme?.let { { it(item.id) } },
                                    removeFromSetText = removeFromSetText,
                                    removeFromThemeText = removeFromThemeText,
                                    onExcludeFromView = onExcludeFromView?.let { callback -> { callback(item.id) } },
                                    onPublishToStorefront = onPublishToStorefront?.let { callback -> { callback(item.id) } },
                                    tools = tools,
                                    onExecuteTool = { tool -> item.referenceItem?.let { ref -> onExecuteTool?.invoke(tool, ref) } },
                                    onImageClick = { lightboxItemIndex = items.indexOf(item) },
                                    modifier = Modifier.animateItem(),
                                )
                                if (index < groupItems.lastIndex || groupIndex < groupedItems.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                                }
                            }
                        }
                    }

                    OmnixVerticalScrollbar(
                        listState = listState,
                        modifier =
                            Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                                .padding(top = Dimens.paddingSmall),
                    )
                }
            }
        }

        if (lightboxItemIndex != null) {
            org.edranor.omnix.feature.catalog.ui.CatalogLightbox(
                items = items,
                initialItemIndex = lightboxItemIndex!!,
                onDismissRequest = { lightboxItemIndex = null },
                onNextPage = onNextPage,
                onLoadImageBlob = onLoadImageBlob,
                lightboxBackgroundColor = org.edranor.omnix.feature.catalog.ui.parseImageBackground(imageBackground),
            )
        }
    }
}
