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
import org.edranor.timbrix.feature.catalog.domain.CatalogItemModel
import org.edranor.timbrix.theme.Dimens
import org.edranor.timbrix.ui.components.PaginationControls

/**
 * A composable that displays a paginated list of catalog items in a tabular format.
 *
 * @param items The list of [CatalogItemModel] to display on the current page.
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
    items: List<CatalogItemModel>,
    currentPage: Int,
    totalPages: Int,
    visibleColumns: List<org.edranor.timbrix.feature.catalog.presentation.CatalogColumn>,
    columnAlignments: Map<String, org.edranor.timbrix.feature.catalog.presentation.ColumnAlignment>,
    columnWeights: Map<String, Float>,
    listState: LazyListState = rememberLazyListState(),
    onNextPage: () -> Unit,
    onPrevPage: () -> Unit,
    variantCache: Map<String, List<CatalogItemModel>>,
    onLoadMajorVariants: (String) -> Unit,
    onLoadMinorVariants: (String) -> Unit,
    onLoadOverprintVariants: (String) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxSize(),
        elevation = CardDefaults.cardElevation(Dimens.cardElevation),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(modifier = Modifier.padding(Dimens.paddingMedium)) {
            val defaultCatNames = items.mapNotNull { it.defaultCatalogName }.distinct()
            val isMixed = defaultCatNames.size > 1
            val catalogHeader =
                when {
                    defaultCatNames.isEmpty() -> "Catalog"
                    !isMixed -> "Catalog(${defaultCatNames.first()})"
                    else -> "Catalog(*)"
                }

            val resolvedColumns =
                androidx.compose.runtime.remember(visibleColumns, columnWeights, columnAlignments) {
                    visibleColumns.map { column ->
                        ResolvedCatalogColumn(
                            column = column,
                            weight = columnWeights[column.id] ?: column.weight,
                            alignment = columnAlignments[column.id] ?: column.alignment,
                        )
                    }
                }

            CatalogTableRow(
                isHeader = true,
                isMixedCatalog = isMixed,
                catalogHeaderOverride = catalogHeader,
                resolvedColumns = resolvedColumns,
            )
            HorizontalDivider(modifier = Modifier.padding(top = Dimens.paddingSmall))
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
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
                items(items) { item ->
                    Column {
                        CatalogTableRow(
                            isHeader = false,
                            isMixedCatalog = isMixed,
                            item = item,
                            resolvedColumns = resolvedColumns,
                            variantCache = variantCache,
                            onLoadMajorVariants = onLoadMajorVariants,
                            onLoadMinorVariants = onLoadMinorVariants,
                            onLoadOverprintVariants = onLoadOverprintVariants,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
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
    }
}
