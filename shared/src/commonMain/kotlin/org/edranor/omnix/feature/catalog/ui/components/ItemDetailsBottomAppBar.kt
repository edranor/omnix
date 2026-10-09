package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Storage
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
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        androidx.compose.foundation.layout.Column {
            androidx.compose.material3.HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .padding(horizontal = 16.dp),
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

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Storage,
                                contentDescription = "Database",
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Database:$activeDatabaseName",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                    if (breadcrumbs.isNotEmpty()) {
                        VerticalDivider(
                            modifier = Modifier.height(14.dp).padding(horizontal = 8.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        )
                        Text(
                            text = breadcrumbs.joinToString(" › "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Center (Navigation / Running tool status)
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (runningToolName != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 1.5.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Running $runningToolName...",
                                style = MaterialTheme.typography.labelSmall,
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
                                modifier = Modifier.size(24.dp),
                            ) {
                                Icon(Icons.Outlined.ChevronLeft, "Previous", modifier = Modifier.size(16.dp))
                            }
                            Text(
                                "${navState.currentIndex + 1} of ${formatItemCount(navState.total.toLong())}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            )
                            IconButton(
                                onClick = onNext,
                                enabled = navState.currentIndex < navState.total - 1,
                                modifier = Modifier.size(24.dp),
                            ) {
                                Icon(Icons.Outlined.ChevronRight, "Next", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // RHS
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val itemWord = if (databaseTotalItems == 1L) "item" else "items"
                    val formattedTotal = formatItemCount(databaseTotalItems)
                    val formattedFiltered = formatItemCount(totalCount)
                    Text(
                        text =
                            if (searchQuery.isNotBlank() || !currentDatasetName.isNullOrBlank()) {
                                "$formattedFiltered of $formattedTotal $itemWord"
                            } else {
                                "Total: $formattedTotal"
                            },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
