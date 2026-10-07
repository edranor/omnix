package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.presentation.NavigationState

/**
 * Bottom app bar for the item details screen, providing navigation and item count information.
 *
 * @param activeDatabaseName The name of the active database.
 * @param activeCategoryName The name of the currently active category.
 * @param currentDatasetName The name of the currently selected dataset.
 * @param navState The state of navigation.
 * @param totalCount The total number of items in the current filtered set.
 * @param databaseTotalItems The total number of items in the active database.
 * @param searchQuery The current search query string.
 * @param onPrevious Callback invoked to navigate to the previous item.
 * @param onNext Callback invoked to navigate to the next item.
 * @param runningToolName Optional name of the currently running tool.
 * @param activeSetName Optional name of the currently active set.
 * @param hasMultipleCategories Whether the database contains multiple categories.
 */
@Composable
fun ItemDetailsBottomAppBar(
    activeDatabaseName: String,
    activeCategoryName: String?,
    currentDatasetName: String?,
    navState: NavigationState,
    totalCount: Long,
    databaseTotalItems: Long,
    searchQuery: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    runningToolName: String? = null,
    activeSetName: String? = null,
    hasMultipleCategories: Boolean = true,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // LHS
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val breadcrumbs = mutableListOf<String>()
                if (!activeCategoryName.isNullOrBlank() && hasMultipleCategories) breadcrumbs.add(activeCategoryName)
                if (!activeSetName.isNullOrBlank()) breadcrumbs.add(activeSetName)
                if (!currentDatasetName.isNullOrBlank()) breadcrumbs.add(currentDatasetName)

                Text(
                    text = "Database:$activeDatabaseName",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                )
                if (breadcrumbs.isNotEmpty()) {
                    VerticalDivider(
                        modifier = Modifier.height(16.dp).padding(horizontal = 8.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    )
                    Text(
                        text = breadcrumbs.joinToString(" › "),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    VerticalDivider(
                        modifier = Modifier.height(16.dp).padding(horizontal = 8.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    )
                }
            }

            // Center (Navigation / Running tool status)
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
                } else if (navState.total >= 1 && navState.currentIndex >= 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onPrevious,
                            enabled = navState.currentIndex > 0,
                        ) {
                            Icon(Icons.Outlined.ChevronLeft, "Previous")
                        }
                        Text(
                            "${navState.currentIndex + 1} of ${navState.total}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        IconButton(
                            onClick = onNext,
                            enabled = navState.currentIndex < navState.total - 1,
                        ) {
                            Icon(Icons.Outlined.ChevronRight, "Next")
                        }
                    }
                }
            }

            // RHS
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VerticalDivider(
                    modifier = Modifier.height(16.dp).padding(horizontal = 8.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                )
                val itemWord = if (databaseTotalItems == 1L) "item" else "items"
                Text(
                    text =
                        if (searchQuery.isNotBlank() || !currentDatasetName.isNullOrBlank()) {
                            "$totalCount of $databaseTotalItems $itemWord"
                        } else {
                            "Total: $databaseTotalItems"
                        },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
