package org.edranor.timbrix.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import org.edranor.timbrix.presentation.CatalogViewModel
import org.edranor.timbrix.shared.domain.CollectiblesRepository
import org.edranor.timbrix.theme.Dimens
import org.edranor.timbrix.ui.components.CatalogItemCard
import org.edranor.timbrix.ui.components.CatalogTableRow
import org.edranor.timbrix.ui.components.PaginationControls

/**
 * The main screen for displaying the catalog of collectibles.
 *
 * It supports switching between a table view and a card view, searching,
 * and pagination. It connects to the [CatalogViewModel] to manage its state.
 *
 * @param repository The repository for accessing collectibles data.
 * @param onOpenDrawer Callback invoked to open the navigation drawer.
 * @param viewModel The ViewModel providing state for this screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CatalogScreen(
    repository: CollectiblesRepository?,
    onOpenDrawer: () -> Unit,
    viewModel: CatalogViewModel = viewModel { CatalogViewModel(repository) },
) {
    val isTableView by viewModel.isTableView.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val currentPage by viewModel.currentPage.collectAsState()
    val items by viewModel.items.collectAsState(initial = emptyList())
    val totalItems by viewModel.totalItems.collectAsState(initial = 0L)

    val pageSize = viewModel.pageSize
    val totalPages = if (totalItems == 0L) 1 else ((totalItems + pageSize - 1) / pageSize).toInt()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Catalog") },
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer) {
                        Text("☰", style = MaterialTheme.typography.titleLarge)
                    }
                },
                actions = {
                    TextButton(onClick = { viewModel.setTableView(!isTableView) }) {
                        Text(
                            if (isTableView) "Switch to Cards" else "Switch to Table",
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
            )
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(Dimens.paddingMedium),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
                placeholder = { Text("Search by title or year...") },
                singleLine = true,
            )

            if (items.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    val message =
                        if (searchQuery.isBlank()) {
                            "No items in the database yet.\nUse the Importer to add some!"
                        } else {
                            "No matching items found."
                        }
                    Text(
                        text = message,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            } else {
                if (isTableView) {
                    Card(
                        modifier = Modifier.fillMaxSize(),
                        elevation = CardDefaults.cardElevation(Dimens.cardElevation),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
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

                            CatalogTableRow(
                                country = "Country",
                                catalog = catalogHeader,
                                year = "Issued",
                                title = "Title",
                                value = "FV",
                                colnectNo = "Colnect",
                                isHeader = true,
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))
                            LazyColumn(modifier = Modifier.weight(1f)) {
                                if (currentPage > 0) {
                                    item {
                                        PaginationControls(
                                            currentPage = currentPage,
                                            totalPages = totalPages,
                                            onNext = { if (currentPage < totalPages - 1) viewModel.setPage(currentPage + 1) },
                                            onPrev = { if (currentPage > 0) viewModel.setPage(currentPage - 1) },
                                        )
                                    }
                                }
                                items(items) { item ->
                                    val displayCat =
                                        if (isMixed && item.defaultCatalogName != null) {
                                            "${item.defaultCatalogName} ${item.catalogCode ?: "-"}"
                                        } else {
                                            item.catalogCode ?: "-"
                                        }
                                    CatalogTableRow(
                                        country = item.displayCountry ?: "-",
                                        catalog = displayCat,
                                        year = item.issueDate ?: item.issueYear?.toString() ?: "Unknown",
                                        title = item.title,
                                        value = item.faceValue ?: "N/A",
                                        colnectNo = item.colnectId ?: "-",
                                        isHeader = false,
                                        item = item,
                                        onFetchMajorVariants = viewModel::getMajorVariants,
                                        onFetchMinorVariants = viewModel::getMinorVariants,
                                        onFetchOverprintVariants = viewModel::getOverprintVariants,
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                                }
                                if (currentPage < totalPages - 1) {
                                    item {
                                        PaginationControls(
                                            currentPage = currentPage,
                                            totalPages = totalPages,
                                            onNext = { if (currentPage < totalPages - 1) viewModel.setPage(currentPage + 1) },
                                            onPrev = { if (currentPage > 0) viewModel.setPage(currentPage - 1) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            if (currentPage > 0) {
                                item {
                                    PaginationControls(
                                        currentPage = currentPage,
                                        totalPages = totalPages,
                                        onNext = { if (currentPage < totalPages - 1) viewModel.setPage(currentPage + 1) },
                                        onPrev = { if (currentPage > 0) viewModel.setPage(currentPage - 1) },
                                    )
                                }
                            }
                            items(items) { item ->
                                CatalogItemCard(
                                    item = item,
                                    onFetchMajorVariants = viewModel::getMajorVariants,
                                    onFetchMinorVariants = viewModel::getMinorVariants,
                                    onFetchOverprintVariants = viewModel::getOverprintVariants,
                                )
                            }
                            if (currentPage < totalPages - 1) {
                                item {
                                    PaginationControls(
                                        currentPage = currentPage,
                                        totalPages = totalPages,
                                        onNext = { if (currentPage < totalPages - 1) viewModel.setPage(currentPage + 1) },
                                        onPrev = { if (currentPage > 0) viewModel.setPage(currentPage - 1) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
