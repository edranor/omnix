@file:Suppress("FunctionName", "ktlint:standard:function-naming")

package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.edranor.timbrix.feature.catalog.domain.ReferenceItemModel
import org.edranor.timbrix.feature.catalog.presentation.CatalogColumn
import org.edranor.timbrix.theme.Dimens
import org.edranor.timbrix.ui.components.PaginationControls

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
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CatalogTableView(
    items: List<ReferenceItemModel>,
    currentPage: Int,
    totalPages: Int,
    visibleColumns: List<org.edranor.timbrix.feature.catalog.presentation.CatalogColumn>,
    columnAlignments: Map<String, org.edranor.timbrix.feature.catalog.presentation.ColumnAlignment>,
    columnWeights: Map<String, Float>,
    columnAbbreviations: Map<String, String> = emptyMap(),
    listState: LazyListState = rememberLazyListState(),
    onNextPage: () -> Unit,
    onPrevPage: () -> Unit,
    variantCache: Map<String, List<ReferenceItemModel>>,
    onLoadMajorVariants: (String) -> Unit,
    onLoadMinorVariants: (String) -> Unit,
    onLoadOverprintVariants: (String) -> Unit,
    tableTitleFieldCount: Int = 0,
    tableRepeatedTitleColumnIds: Set<String> = emptySet(),
    tableShowImages: Boolean = true,
    onImageDropped: ((String, ByteArray) -> Unit)? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    onDeleteReferenceItem: ((String) -> Unit)? = null,
    onViewReferenceItem: ((String) -> Unit)? = null,
) {
    val titleColumns = visibleColumns.take(tableTitleFieldCount)
    val bodyColumns = visibleColumns.filter { it !in titleColumns || tableRepeatedTitleColumnIds.contains(it.id) }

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
    val getTitleForItem: (ReferenceItemModel) -> String? = { item ->
        if (titleColumns.isNotEmpty()) {
            titleColumns.mapNotNull { column ->
                when (column) {
                    is org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.Title -> item.title
                    is org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.Country -> item.displayCountry
                    is org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.SourceRef -> item.sourceRef
                    is org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.CatalogCode -> item.catalogCode
                    is org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.Issued -> item.issueDate
                    is org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.IssueYear -> item.issueYear?.toString()
                    is org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.FaceValue -> item.displayFaceValue
                    is org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.Denomination -> item.displayDenominationName
                    is org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.DynamicDetail -> {
                        item.details[column.jsonKey]?.jsonPrimitive?.contentOrNull
                    }
                    else -> null
                }?.takeIf { it.isNotBlank() }
            }.joinToString(" - ").ifBlank { "Untitled" }
        } else {
            null
        }
    }

    // Group items sequentially to preserve order but group consecutive identical titles
    val groupedItems = mutableListOf<Pair<String?, List<ReferenceItemModel>>>()
    if (items.isNotEmpty()) {
        var currentTitle = getTitleForItem(items.first())
        var currentGroup = mutableListOf<ReferenceItemModel>()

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

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        flingBehavior =
            androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior(
                lazyListState = listState,
                snapPosition = androidx.compose.foundation.gestures.snapping.SnapPosition.Start,
            ),
    ) {
        if (currentPage > 0) {
            item {
                PaginationControls(
                    currentPage = currentPage,
                    totalPages = totalPages,
                    onNext = onNextPage,
                    onPrev = onPrevPage,
                )
            }
        }

        groupedItems.forEach { (titleText, groupItems) ->
            if (titleText != null) {
                item(key = "title_$titleText") {
                    androidx.compose.material3.Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = Dimens.paddingSmall, top = Dimens.paddingMedium, bottom = Dimens.paddingSmall),
                    )
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxSize().padding(bottom = Dimens.paddingMedium),
                    elevation = CardDefaults.cardElevation(Dimens.cardElevation),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Column(modifier = Modifier.padding(Dimens.paddingMedium)) {
                        val defaultCatNames = groupItems.mapNotNull { it.defaultCatalogName }.distinct()
                        val isMixed = defaultCatNames.size > 1
                        val catalogColumn = resolvedColumns.find { it.column == CatalogColumn.CatalogCode }
                        val catalogBaseName = catalogColumn?.customAbbreviation ?: catalogColumn?.column?.displayTitle ?: "Catalog"
                        val catalogHeader =
                            when {
                                defaultCatNames.isEmpty() -> catalogBaseName
                                !isMixed -> "$catalogBaseName (${defaultCatNames.first()})"
                                else -> "$catalogBaseName (*)"
                            }

                        val sourceCodes = groupItems.mapNotNull { it.sourceCode }.distinct()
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
                                groupItems.firstOrNull { it.defaultCatalogName == defaultCatNames.first() }?.defaultCatalogFullName
                            } else {
                                null
                            }

                        val sourceHeaderTooltip =
                            if (!isMixedSource && sourceCodes.isNotEmpty()) {
                                groupItems.firstOrNull { it.sourceCode == sourceCodes.first() }?.sourceFullName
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
                            tableShowImages = tableShowImages,
                        )
                        HorizontalDivider(modifier = Modifier.padding(top = Dimens.paddingSmall))

                        groupItems.forEachIndexed { index, item ->
                            CatalogTableRow(
                                isHeader = false,
                                isMixedCatalog = isMixed,
                                isMixedSource = isMixedSource,
                                item = item,
                                resolvedColumns = resolvedColumns,
                                variantCache = variantCache,
                                onLoadMajorVariants = onLoadMajorVariants,
                                onLoadMinorVariants = onLoadMinorVariants,
                                onLoadOverprintVariants = onLoadOverprintVariants,
                                tableShowImages = tableShowImages,
                                onImageDropped = onImageDropped?.let { callback -> { bytes -> callback(item.id, bytes) } },
                                onLoadImageBlob = onLoadImageBlob,
                                onDelete = onDeleteReferenceItem?.let { callback -> { callback(item.id) } },
                                onView = onViewReferenceItem?.let { callback -> { callback(item.id) } },
                            )
                            if (index < groupItems.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                            }
                        }
                    }
                }
            }
        }

        if (currentPage < totalPages - 1) {
            item {
                PaginationControls(
                    currentPage = currentPage,
                    totalPages = totalPages,
                    onNext = onNextPage,
                    onPrev = onPrevPage,
                )
            }
        }
    }
}
