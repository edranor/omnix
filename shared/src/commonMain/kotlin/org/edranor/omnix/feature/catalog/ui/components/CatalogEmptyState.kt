package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.theme.Dimens

@Composable
fun CatalogEmptyState(
    items: List<ReferenceItemModel>?,
    searchQuery: String,
    activeCategoryId: String?,
    databaseTotalItems: Long = 0L,
    onImportRequested: () -> Unit,
    onClearSearchFilters: () -> Unit,
) {
    if (items == null) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.padding(bottom = Dimens.paddingMedium),
            )
            Text(
                text = "Opening database...",
                style = MaterialTheme.typography.titleLarge,
            )
        }
    } else if (items.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (databaseTotalItems == 0L || searchQuery.isBlank()) {
                Text(
                    text = if (databaseTotalItems == 0L || activeCategoryId == null) "No items in the database yet." else "No items in this category yet.",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = Dimens.paddingMedium),
                )
                Button(
                    onClick = onImportRequested,
                    modifier = Modifier.padding(bottom = 16.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                ) {
                    Text("Import CSV", style = MaterialTheme.typography.titleMedium)
                }
            } else {
                Text(
                    text = "No matching items found.",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
                Button(onClick = onClearSearchFilters) {
                    Text("Clear Search Filters")
                }
            }
        }
    }
}
