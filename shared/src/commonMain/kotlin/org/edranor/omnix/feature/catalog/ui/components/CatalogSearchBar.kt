package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterAltOff
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import omnix.shared.generated.resources.Res
import omnix.shared.generated.resources.search_by_title_or_year
import org.edranor.omnix.domain.query.QueryExpr
import org.edranor.omnix.feature.catalog.domain.formatSortFieldLabel
import org.edranor.omnix.theme.Dimens
import org.jetbrains.compose.resources.stringResource

/**
 * Search bar component for catalog items supporting both raw query text and visual chips.
 *
 * @param searchQuery The current text query entered in the search bar.
 * @param searchChips The list of active query filters displayed as visual chips.
 * @param searchModeRawText Whether raw text search mode is active.
 * @param onSearchModeRawTextChange Callback invoked when toggling between raw text and visual search.
 * @param onSearchQueryChange Callback invoked when the search query text changes.
 * @param onShowAdvancedSearch Callback invoked to display the advanced search builder dialog.
 * @param onClose Optional callback invoked when closing or clearing the search bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogSearchBar(
    searchQuery: String,
    searchChips: List<Any>,
    searchModeRawText: Boolean,
    onSearchModeRawTextChange: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onShowAdvancedSearch: () -> Unit,
    onClose: (() -> Unit)? = null,
) {
    val trailingIcons: @Composable () -> Unit = {
        Row {
            TooltipBox(
                positionProvider =
                    TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = TooltipAnchorPosition.Above,
                    ),
                tooltip = {
                    PlainTooltip {
                        Text(if (searchModeRawText) "Switch to Filter Chips" else "Switch to Direct Text Search")
                    }
                },
                state = rememberTooltipState(),
            ) {
                IconButton(onClick = { onSearchModeRawTextChange(!searchModeRawText) }) {
                    val icon = if (searchModeRawText) Icons.Outlined.ViewAgenda else Icons.Outlined.Edit
                    Icon(
                        imageVector = icon,
                        contentDescription = "Toggle Search Mode",
                    )
                }
            }

            if (searchQuery.isNotEmpty()) {
                TooltipBox(
                    positionProvider =
                        TooltipDefaults.rememberTooltipPositionProvider(
                            positioning = TooltipAnchorPosition.Above,
                        ),
                    tooltip = { PlainTooltip { Text("Clear search") } },
                    state = rememberTooltipState(),
                ) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(imageVector = Icons.Outlined.FilterAltOff, contentDescription = "Clear search")
                    }
                }
            }
            TooltipBox(
                positionProvider =
                    TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = TooltipAnchorPosition.Above,
                    ),
                tooltip = { PlainTooltip { Text("Search Builder") } },
                state = rememberTooltipState(),
            ) {
                IconButton(onClick = onShowAdvancedSearch) {
                    Icon(imageVector = Icons.Outlined.Tune, contentDescription = "Search Builder")
                }
            }
            if (onClose != null) {
                TooltipBox(
                    positionProvider =
                        TooltipDefaults.rememberTooltipPositionProvider(
                            positioning = TooltipAnchorPosition.Above,
                        ),
                    tooltip = { PlainTooltip { Text("Close search bar") } },
                    state = rememberTooltipState(),
                ) {
                    IconButton(onClick = onClose) {
                        Icon(imageVector = Icons.Outlined.Close, contentDescription = "Close search bar")
                    }
                }
            }
        }
    }

    if (searchModeRawText) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
            placeholder = { Text(stringResource(Res.string.search_by_title_or_year)) },
            singleLine = true,
            trailingIcon = trailingIcons,
        )
    } else {
        OutlinedTextField(
            value = "",
            onValueChange = {},
            modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall).clickable { onShowAdvancedSearch() },
            readOnly = true,
            enabled = false,
            colors =
                OutlinedTextFieldDefaults.colors(
                    disabledBorderColor = MaterialTheme.colorScheme.outline,
                    disabledTextColor = MaterialTheme.colorScheme.onSurface,
                    disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            placeholder = {
                if (searchChips.isEmpty()) {
                    Text("Click to configure search filters...")
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        items(searchChips.size) { index ->
                            when (val item = searchChips[index]) {
                                "OR" -> {
                                    Text(
                                        "OR",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                is QueryExpr.Condition -> {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(formatSortFieldLabel(item.field), fontWeight = FontWeight.Bold)
                                            Text(
                                                " ${item.operator} ",
                                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                                            )
                                            val displayValue =
                                                if (item.value is Double && item.value % 1.0 == 0.0) {
                                                    item.value.toLong().toString()
                                                } else if (item.value is Float && item.value % 1.0f == 0.0f) {
                                                    item.value.toLong().toString()
                                                } else if (item.value is List<*>) {
                                                    item.value.joinToString(", ", "(", ")")
                                                } else {
                                                    item.value.toString()
                                                }
                                            Text(displayValue)
                                        }
                                    }
                                }
                                is QueryExpr.TextSearch -> {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Search,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("\"${item.query}\"")
                                        }
                                    }
                                }
                                else -> {
                                    AssistChip(
                                        onClick = onShowAdvancedSearch,
                                        label = { Text(item.toString()) },
                                    )
                                }
                            }
                        }
                    }
                }
            },
            trailingIcon = trailingIcons,
        )
    }
}
