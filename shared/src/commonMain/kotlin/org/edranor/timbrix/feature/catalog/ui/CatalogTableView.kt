@file:Suppress("FunctionName", "ktlint:standard:function-naming", "ktlint:standard:max-line-length")

package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.edranor.timbrix.feature.catalog.domain.ReferenceItemModel
import org.edranor.timbrix.feature.catalog.presentation.CatalogColumn
import org.edranor.timbrix.theme.Dimens

/**
 * A composable that displays a paginated list of catalog items in a tabular format.
 *
 * @param items The list of [ReferenceItemModel] to display on the current page.
 * @param currentPage The current zero-based page index.
 * @param totalPages The total number of pages available.
 * @param visibleColumns The list of columns configured to be visible.
 * @param columnAlignments A map defining the alignment for each column ID.
 * @param columnWeights A map defining the weight for each column ID.
 * @param listState The state object to be used to control or observe the list's state.
 * @param onNextPage Callback invoked to navigate to the next page.
 * @param onPrevPage Callback invoked to navigate to the previous page.
 * @param variantCache Cache containing loaded variants.
 * @param onLoadMajorVariants Callback to load major variants.
 * @param onLoadMinorVariants Callback to load minor variants.
 * @param onLoadOverprintVariants Callback to load overprint variants.
 * @param columnAbbreviations Map of custom column abbreviations.
 * @param tableTitleFieldCount Number of fields to show in the table title.
 * @param tableRepeatedTitleColumnIds Set of column IDs repeated in the table body.
 * @param onImageDropped Callback invoked when an image file is dropped.
 * @param onLoadImageBlob Callback to fetch image blob data.
 * @param onDeleteReferenceItem Callback invoked to delete an item.
 * @param onViewReferenceItem Callback invoked to view an item.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun <T : org.edranor.timbrix.feature.catalog.domain.TableRowData> CatalogTableView(
    items: List<T>,
    visibleColumns: List<org.edranor.timbrix.feature.catalog.presentation.CatalogColumn>,
    columnAlignments: Map<String, org.edranor.timbrix.feature.catalog.presentation.ColumnAlignment>,
    columnWeights: Map<String, Float>,
    columnAbbreviations: Map<String, String> = emptyMap(),
    listState: LazyListState = rememberLazyListState(),
    onNextPage: () -> Unit,
    variantCache: Map<String, List<ReferenceItemModel>>,
    onLoadMajorVariants: (String, String) -> Unit,
    onLoadMinorVariants: (String, String) -> Unit,
    onLoadOverprintVariants: (String, String) -> Unit,
    tableTitleFieldCount: Int = 0,
    tableRepeatedTitleColumnIds: Set<String> = emptySet(),
    tableColumnSpacing: Float = 16f,
    onImageDropped: ((String, ByteArray) -> Unit)? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    onDeleteReferenceItem: ((String) -> Unit)? = null,
    onViewReferenceItem: ((String) -> Unit)? = null,
    onAddToInventory: ((String) -> Unit)? = null,
    onAddToWishlist: ((String) -> Unit)? = null,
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
                ResolvedCatalogColumn(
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
                when (column) {
                    is org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.Title -> refItem?.title
                    is org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.Country -> refItem?.displayCountry
                    is org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.SourceRef -> refItem?.sourceRef
                    is org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.CatalogCode -> refItem?.catalogCode
                    is org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.Issued -> refItem?.issueDate
                    is org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.IssueYear -> refItem?.issueYear?.toString()
                    is org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.FaceValue -> refItem?.displayFaceValue
                    is org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.Denomination -> refItem?.displayDenominationName
                    is org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.Category ->
                        refItem?.categoryId?.removePrefix(
                            "cat_",
                        )?.replaceFirstChar {
                            if (it.isLowerCase()) it.titlecase() else it.toString()
                        }
                    is org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.DataSource -> refItem?.sourceFullName ?: refItem?.sourceId
                    is org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.Publisher -> refItem?.defaultCatalogFullName ?: refItem?.defaultCatalogName
                    is org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.MajorVariant -> refItem?.majorVariantRootSourceRef
                    is org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.MinorVariant -> refItem?.minorVariantRootSourceRef
                    is org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.Overprint -> refItem?.overprintRootSourceRef
                    is org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.DynamicDetail -> {
                        refItem?.details?.get(column.jsonKey)?.jsonPrimitive?.contentOrNull
                            ?: column.aliases.firstNotNullOfOrNull { refItem?.details?.get(it)?.jsonPrimitive?.contentOrNull }
                    }
                    else -> null
                }?.takeIf { it.isNotBlank() }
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
        Card(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            elevation = CardDefaults.cardElevation(Dimens.cardElevation),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Column(modifier = Modifier.padding(Dimens.paddingMedium)) {
                val defaultCatNames = items.mapNotNull { it.referenceItem?.defaultCatalogName }.distinct()
                val isMixed = defaultCatNames.size > 1
                val catalogColumn = resolvedColumns.find { it.column == CatalogColumn.CatalogCode }
                val catalogBaseName = catalogColumn?.customAbbreviation ?: catalogColumn?.column?.displayTitle ?: "Catalog"
                val catalogHeader =
                    when {
                        defaultCatNames.isEmpty() -> catalogBaseName
                        !isMixed -> "$catalogBaseName (${defaultCatNames.first()})"
                        else -> "$catalogBaseName (*)"
                    }

                val sourceCodes = items.mapNotNull { it.referenceItem?.sourceCode }.distinct()
                val isMixedSource = sourceCodes.size > 1
                val sourceColumn = resolvedColumns.find { it.column == CatalogColumn.SourceRef }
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

                CatalogTableRow(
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
                HorizontalDivider(modifier = Modifier.padding(top = Dimens.paddingSmall))

                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(top = Dimens.paddingSmall),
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
                            CatalogTableRow(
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
                                onDelete = onDeleteReferenceItem?.let { callback -> { callback(item.id) } },
                                onView = onViewReferenceItem?.let { callback -> { callback(item.id) } },
                                onAddToInventory = onAddToInventory?.let { callback -> { callback(item.id) } },
                                onAddToWishlist = onAddToWishlist?.let { callback -> { callback(item.id) } },
                            )
                            if (index < groupItems.lastIndex || groupIndex < groupedItems.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                            }
                        }
                    }
                }
            }
        }
    }
}
