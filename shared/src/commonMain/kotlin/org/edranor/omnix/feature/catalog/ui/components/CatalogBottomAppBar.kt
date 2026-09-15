package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.theme.Dimens

/**
 * Bottom app bar for the catalog screen, displaying total item counts and tool status.
 *
 * @param savedDatasets List of saved user datasets.
 * @param searchQuery Current active search query.
 * @param categories Available categories.
 * @param activeCategoryId ID of the currently active category.
 * @param activeDatabaseName Name of the active database.
 * @param totalCount Number of items matching current filters.
 * @param databaseTotalItems Total number of items in the database.
 * @param runningToolName Optional name of the currently running tool.
 */
@Composable
fun CatalogBottomAppBar(
    savedDatasets: List<SavedDatasetModel>,
    searchQuery: String,
    categories: List<CategoryModel>,
    activeCategoryId: String?,
    activeDatabaseName: String,
    totalCount: Long,
    databaseTotalItems: Long,
    runningToolName: String? = null,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).padding(horizontal = Dimens.paddingMedium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val currentDataset = savedDatasets.find { it.queryString == searchQuery && searchQuery.isNotEmpty() }
            val activeCat = categories.find { it.id == activeCategoryId }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                val leftText =
                    buildString {
                        append("Data: $activeDatabaseName")
                        if (activeCat != null) {
                            append(" | ${activeCat.name}")
                        }
                        if (currentDataset != null) {
                            append(" | ${currentDataset.name}")
                        }
                    }
                Text(
                    text = leftText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (runningToolName != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Running $runningToolName...",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                Text(
                    text =
                        if (searchQuery.isNotBlank() || currentDataset != null) {
                            "Dataset: $totalCount  Total: $databaseTotalItems"
                        } else {
                            "Total: $databaseTotalItems"
                        },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
