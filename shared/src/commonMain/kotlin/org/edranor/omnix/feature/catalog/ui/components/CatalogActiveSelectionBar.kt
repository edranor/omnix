package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Bar displaying chips for currently active navigational scope selections
 * (Country, Group, Section, Set, Theme) and active search/query filters,
 * allowing individual dismissal or clearing all at once.
 */
@Composable
fun CatalogActiveSelectionBar(
    countryName: String? = null,
    countryGroupName: String? = null,
    sectionName: String? = null,
    setName: String? = null,
    themeName: String? = null,
    filterName: String? = null,
    onClearCountry: () -> Unit,
    onClearCountryGroup: () -> Unit,
    onClearSection: () -> Unit,
    onClearSet: () -> Unit,
    onClearTheme: () -> Unit,
    onClearFilter: () -> Unit = {},
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeSelectionCount =
        (if (countryName != null) 1 else 0) +
            (if (countryGroupName != null) 1 else 0) +
            (if (sectionName != null) 1 else 0) +
            (if (setName != null) 1 else 0) +
            (if (themeName != null) 1 else 0)
    val hasFilter = filterName != null
    val totalActiveCount = activeSelectionCount + (if (hasFilter) 1 else 0)

    if (totalActiveCount == 0) return

    LazyRow(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item(key = "selection_header") {
            val headerText =
                when {
                    activeSelectionCount > 0 && hasFilter -> "Active:"
                    hasFilter -> "Filter:"
                    else -> "Selection:"
                }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Layers,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = headerText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (countryName != null) {
            item(key = "country_chip") {
                ActiveSelectionChip(
                    label = "Country: $countryName",
                    onDismiss = onClearCountry,
                )
            }
        }

        if (countryGroupName != null) {
            item(key = "group_chip") {
                ActiveSelectionChip(
                    label = "Group: $countryGroupName",
                    onDismiss = onClearCountryGroup,
                )
            }
        }

        if (sectionName != null) {
            item(key = "section_chip") {
                ActiveSelectionChip(
                    label = "Section: $sectionName",
                    onDismiss = onClearSection,
                )
            }
        }

        if (setName != null) {
            item(key = "set_chip") {
                ActiveSelectionChip(
                    label = "Set: $setName",
                    onDismiss = onClearSet,
                )
            }
        }

        if (themeName != null) {
            item(key = "theme_chip") {
                ActiveSelectionChip(
                    label = "Theme: $themeName",
                    onDismiss = onClearTheme,
                )
            }
        }

        if (filterName != null) {
            item(key = "filter_chip") {
                ActiveSelectionChip(
                    label = "Filter: $filterName",
                    onDismiss = onClearFilter,
                )
            }
        }

        if (totalActiveCount > 1) {
            item(key = "clear_all_btn") {
                TextButton(
                    onClick = onClearAll,
                    modifier = Modifier.padding(start = 4.dp),
                ) {
                    Text(
                        text = "Clear All",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveSelectionChip(
    label: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
            )
            Surface(
                modifier =
                    Modifier
                        .size(16.dp)
                        .clickable(onClick = onDismiss),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.15f),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Remove $label",
                    modifier = Modifier.size(12.dp).padding(2.dp),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}
