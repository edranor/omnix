@file:Suppress("FunctionName", "ktlint:standard:function-naming")

package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.edranor.timbrix.feature.catalog.domain.CatalogItemModel
import org.edranor.timbrix.feature.catalog.presentation.CatalogColumn
import org.edranor.timbrix.ui.components.PaginationControls

@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CatalogCardView(
    items: List<CatalogItemModel>,
    currentPage: Int,
    totalPages: Int,
    visibleColumns: List<CatalogColumn>,
    onNextPage: () -> Unit,
    onPrevPage: () -> Unit,
    variantCache: Map<String, List<CatalogItemModel>>,
    onLoadMajorVariants: (String) -> Unit,
    onLoadMinorVariants: (String) -> Unit,
    onLoadOverprintVariants: (String) -> Unit,
    cardColumnSpacing: Float,
    cardMaxHeight: Float,
    cardTitleFieldCount: Int,
    cardRepeatedTitleColumnIds: Set<String>,
    listState: LazyListState = rememberLazyListState(),
) {
    Column(modifier = Modifier.fillMaxSize()) {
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
                CatalogItemCard(
                    item = item,
                    visibleColumns = visibleColumns,
                    variantCache = variantCache,
                    onLoadMajorVariants = onLoadMajorVariants,
                    onLoadMinorVariants = onLoadMinorVariants,
                    onLoadOverprintVariants = onLoadOverprintVariants,
                    columnSpacing = cardColumnSpacing,
                    maxHeight = cardMaxHeight,
                    titleFieldCount = cardTitleFieldCount,
                    repeatedTitleColumnIds = cardRepeatedTitleColumnIds,
                )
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
