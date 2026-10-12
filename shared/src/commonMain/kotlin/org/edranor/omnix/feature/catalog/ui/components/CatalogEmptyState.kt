package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.theme.Dimens

/**
 * Renders the loading and empty states for the catalog screen.
 *
 * Displays a loading indicator while the database is opening or items are loading,
 * the CSV import prompt when the database is verified to be completely empty,
 * or search/category filter reset options when no matching items exist in a populated database.
 *
 * @param items The loaded items page, or null if loading.
 * @param searchQuery Current search query string.
 * @param activeCategoryId Currently selected category identifier, if any.
 * @param databaseTotalItems Total items in the database, or null if loading.
 * @param hasActiveFilters Whether cascading filters (country, section, theme, etc.) are active.
 * @param activeThemeName Name of the currently selected theme, if any.
 * @param themeTotalItems Total items in the database for the active theme, if known.
 * @param isThematicMode Whether the catalog is currently in thematic navigation mode.
 * @param onImportRequested Callback invoked when the user clicks the Import CSV button.
 * @param onClearSearchFilters Callback invoked to reset active search or category filters.
 * @param onClearGeographicFilters Optional callback to reset geographic filters while preserving theme.
 */
@Composable
fun CatalogEmptyState(
    items: List<ReferenceItemModel>?,
    searchQuery: String,
    activeCategoryId: String?,
    databaseTotalItems: Long? = null,
    hasActiveFilters: Boolean = false,
    activeThemeName: String? = null,
    themeTotalItems: Long? = null,
    isThematicMode: Boolean = false,
    onImportRequested: () -> Unit,
    onClearSearchFilters: () -> Unit,
    onClearGeographicFilters: (() -> Unit)? = null,
) {
    if (items == null || databaseTotalItems == null) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.padding(bottom = Dimens.paddingMedium),
            )
            Text(
                text = "Loading...",
                style = MaterialTheme.typography.titleLarge,
            )
        }
    } else if (items.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (databaseTotalItems == 0L) {
                Text(
                    text = "No items in the database yet.",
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
            } else if (searchQuery.isNotBlank() || hasActiveFilters) {
                val title =
                    if (searchQuery.isNotBlank()) {
                        "No matching items found."
                    } else if (isThematicMode && activeThemeName == null) {
                        "No thematic items in this category yet."
                    } else {
                        "No items match your active filters."
                    }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = Dimens.paddingMedium),
                )
                val hasThemeScopeCandidates =
                    activeThemeName != null &&
                        (themeTotalItems ?: 0L) > 0L &&
                        onClearGeographicFilters != null
                if (hasThemeScopeCandidates) {
                    Text(
                        text = "There are $themeTotalItems items tagged with \"$activeThemeName\" outside this section.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = Dimens.paddingMedium),
                    )
                    Button(
                        onClick = onClearGeographicFilters,
                        modifier = Modifier.padding(bottom = 8.dp),
                    ) {
                        Text("Show all $themeTotalItems $activeThemeName items")
                    }
                    OutlinedButton(onClick = onClearSearchFilters) {
                        Text("Clear All Filters")
                    }
                } else {
                    Button(onClick = onClearSearchFilters) {
                        Text(if (searchQuery.isNotBlank()) "Clear Search Filters" else "Clear Filters")
                    }
                }
            } else {
                Text(
                    text = if (activeCategoryId != null) "No items in this category yet." else "No matching items found.",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = Dimens.paddingMedium),
                )
                Button(onClick = onClearSearchFilters) {
                    Text("Clear Filters")
                }
            }
        }
    }
}
