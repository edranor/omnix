package org.edranor.timbrix.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.Flow
import org.edranor.timbrix.presentation.CatalogColumn
import org.edranor.timbrix.shared.domain.CatalogItemModel

@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CatalogCardView(
    items: List<CatalogItemModel>,
    currentPage: Int,
    totalPages: Int,
    visibleColumns: List<CatalogColumn>,
    onNextPage: () -> Unit,
    onPrevPage: () -> Unit,
    onFetchMajorVariants: (String) -> Flow<List<CatalogItemModel>>,
    onFetchMinorVariants: (String) -> Flow<List<CatalogItemModel>>,
    onFetchOverprintVariants: (String) -> Flow<List<CatalogItemModel>>,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(modifier = Modifier.weight(1f)) {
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
                    onFetchMajorVariants = onFetchMajorVariants,
                    onFetchMinorVariants = onFetchMinorVariants,
                    onFetchOverprintVariants = onFetchOverprintVariants,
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
