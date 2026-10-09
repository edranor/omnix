package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterListOff
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.domain.query.SortExpr
import org.edranor.omnix.feature.catalog.domain.formatSortFieldLabel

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
 * @param modifier Optional Modifier for positioning and layout.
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
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }

    val sortTrailingIcons: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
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
                IconButton(
                    onClick = { onSortModeRawTextChange(!sortModeRawText) },
                    modifier = Modifier.size(28.dp),
                ) {
                    val icon = if (sortModeRawText) Icons.Outlined.ViewAgenda else Icons.Outlined.Edit
                    Icon(
                        imageVector = icon,
                        contentDescription = if (sortModeRawText) "Switch to Sort Chips" else "Switch to Direct Text Sort",
                        modifier = Modifier.size(16.dp),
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
                    IconButton(
                        onClick = { onSortQueryChange("") },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FilterListOff,
                            contentDescription = "Clear sort",
                            modifier = Modifier.size(16.dp),
                        )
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
                IconButton(
                    onClick = onShowAdvancedSort,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = "Sort Builder",
                        modifier = Modifier.size(16.dp),
                    )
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
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close sort bar",
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }

    if (sortModeRawText) {
        Surface(
            modifier = modifier.fillMaxWidth().height(36.dp),
            shape = RoundedCornerShape(8.dp),
            color = if (isFocused) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerLowest,
            border =
                BorderStroke(
                    width = 1.dp,
                    color =
                        if (isFocused) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                        },
                ),
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(start = 10.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.SwapVert,
                    contentDescription = "Sort",
                    modifier = Modifier.size(17.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                BasicTextField(
                    value = sortQuery,
                    onValueChange = onSortQueryChange,
                    modifier =
                        Modifier
                            .weight(1f)
                            .onFocusChanged { isFocused = it.isFocused },
                    singleLine = true,
                    textStyle =
                        MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                    decorationBox = { innerTextField ->
                        if (sortQuery.isEmpty()) {
                            Text(
                                text = "Sort by field (e.g. Title ASC, Year DESC)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                maxLines = 1,
                            )
                        }
                        innerTextField()
                    },
                )
                sortTrailingIcons()
            }
        }
    } else {
        Surface(
            modifier =
                modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .clickable { onShowAdvancedSort() },
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(start = 10.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.SwapVert,
                    contentDescription = "Sort",
                    modifier = Modifier.size(17.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                if (sortChips.isEmpty()) {
                    Text(
                        text = "Click to configure sort order...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        items(sortChips.size) { index ->
                            val item = sortChips[index]
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        formatSortFieldLabel(item.field),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        " ${if (item.isAscending) "ASC" else "DESC"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f),
                                    )
                                }
                            }
                        }
                    }
                }
                sortTrailingIcons()
            }
        }
    }
}
