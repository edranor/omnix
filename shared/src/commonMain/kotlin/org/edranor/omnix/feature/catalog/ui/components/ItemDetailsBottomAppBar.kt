package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.presentation.NavigationState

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
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                val leftText =
                    buildString {
                        append("Data: $activeDatabaseName")
                        if (activeCategoryName != null) append(" | $activeCategoryName")
                        if (currentDatasetName != null) append(" | $currentDatasetName")
                    }
                Text(
                    text = leftText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            // Center (Navigation)
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (navState.total > 1 && navState.currentIndex >= 0) {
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
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                Text(
                    text =
                        if (searchQuery.isNotBlank() || currentDatasetName != null) {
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
