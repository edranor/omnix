package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterListOff
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.domain.query.SortExpr
import org.edranor.omnix.feature.catalog.domain.formatSortFieldLabel
import org.edranor.omnix.theme.Dimens

/**
 * Sort bar component for catalog items supporting both raw query text and visual sort chips.
 *
 * @param sortQuery The current text query entered in the sort bar.
 * @param sortChips The list of active sort criteria displayed as visual chips.
 * @param sortModeRawText Whether raw text sort mode is active.
 * @param onSortModeRawTextChange Callback invoked when toggling between raw text and visual sort.
 * @param onSortQueryChange Callback invoked when the sort query text changes.
 * @param onShowAdvancedSort Callback invoked to display the advanced sort builder dialog.
 * @param onClose Optional callback invoked when closing or clearing the sort bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogSortBar(
    sortQuery: String,
    sortChips: List<SortExpr>,
    sortModeRawText: Boolean,
    onSortModeRawTextChange: (Boolean) -> Unit,
    onSortQueryChange: (String) -> Unit,
    onShowAdvancedSort: () -> Unit,
    onClose: (() -> Unit)? = null,
) {
    val sortTrailingIcons: @Composable () -> Unit = {
        Row {
            TooltipBox(
                positionProvider =
                    TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = TooltipAnchorPosition.Above,
                    ),
                tooltip = {
                    PlainTooltip {
                        Text(if (sortModeRawText) "Switch to Sort Chips" else "Switch to Direct Text Sort")
                    }
                },
                state = rememberTooltipState(),
            ) {
                IconButton(onClick = { onSortModeRawTextChange(!sortModeRawText) }) {
                    val icon = if (sortModeRawText) Icons.Outlined.ViewAgenda else Icons.Outlined.Edit
                    Icon(
                        imageVector = icon,
                        contentDescription = if (sortModeRawText) "Switch to Sort Chips" else "Switch to Direct Text Sort",
                    )
                }
            }

            if (sortQuery.isNotEmpty()) {
                TooltipBox(
                    positionProvider =
                        TooltipDefaults.rememberTooltipPositionProvider(
                            positioning = TooltipAnchorPosition.Above,
                        ),
                    tooltip = { PlainTooltip { Text("Clear sort") } },
                    state = rememberTooltipState(),
                ) {
                    IconButton(onClick = { onSortQueryChange("") }) {
                        Icon(imageVector = Icons.Outlined.FilterListOff, contentDescription = "Clear sort")
                    }
                }
            }
            TooltipBox(
                positionProvider =
                    TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = TooltipAnchorPosition.Above,
                    ),
                tooltip = { PlainTooltip { Text("Sort Builder") } },
                state = rememberTooltipState(),
            ) {
                IconButton(onClick = onShowAdvancedSort) {
                    Icon(imageVector = Icons.Outlined.Tune, contentDescription = "Sort Builder")
                }
            }
            if (onClose != null) {
                TooltipBox(
                    positionProvider =
                        TooltipDefaults.rememberTooltipPositionProvider(
                            positioning = TooltipAnchorPosition.Above,
                        ),
                    tooltip = { PlainTooltip { Text("Close sort bar") } },
                    state = rememberTooltipState(),
                ) {
                    IconButton(onClick = onClose) {
                        Icon(imageVector = Icons.Outlined.Close, contentDescription = "Close sort bar")
                    }
                }
            }
        }
    }

    if (sortModeRawText) {
        OutlinedTextField(
            value = sortQuery,
            onValueChange = onSortQueryChange,
            modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
            placeholder = { Text("Sort by field (e.g. Title ASC, Year DESC)") },
            singleLine = true,
            trailingIcon = sortTrailingIcons,
        )
    } else {
        OutlinedTextField(
            value = "",
            onValueChange = {},
            modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall).clickable { onShowAdvancedSort() },
            readOnly = true,
            enabled = false,
            colors =
                OutlinedTextFieldDefaults.colors(
                    disabledBorderColor = MaterialTheme.colorScheme.outline,
                    disabledTextColor = MaterialTheme.colorScheme.onSurface,
                    disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            placeholder = {
                if (sortChips.isEmpty()) {
                    Text("Click to configure sort order...")
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        items(sortChips.size) { index ->
                            val item = sortChips[index]
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(formatSortFieldLabel(item.field), fontWeight = FontWeight.Bold)
                                    Text(
                                        " ${if (item.isAscending) "ASC" else "DESC"} ",
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.7f),
                                    )
                                }
                            }
                        }
                    }
                }
            },
            trailingIcon = sortTrailingIcons,
        )
    }
}
