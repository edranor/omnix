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
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterAltOff
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import omnix.shared.generated.resources.Res
import omnix.shared.generated.resources.search_by_title_or_year
import org.edranor.omnix.domain.query.QueryExpr
import org.edranor.omnix.feature.catalog.domain.formatSortFieldLabel
import org.edranor.omnix.ui.components.removeCascadingFilters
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
 * @param onSaveFilter Optional callback invoked to save the current non-cascading search filter.
 * @param onClose Optional callback invoked when closing or clearing the search bar.
 * @param autoFocus Whether to automatically request keyboard focus when raw text mode is active.
 * @param focusTrigger Monotonic trigger incremented to re-request focus (e.g. repeated Ctrl+F).
 * @param modifier Optional Modifier for positioning and layout.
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
    onSaveFilter: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    autoFocus: Boolean = false,
    focusTrigger: Int = 0,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val textFieldFocusRequester = remember { FocusRequester() }
    val hasSaveableFilter = removeCascadingFilters(searchQuery).isNotBlank()

    LaunchedEffect(autoFocus, searchModeRawText, focusTrigger) {
        if (autoFocus && searchModeRawText) {
            runCatching { textFieldFocusRequester.requestFocus() }
        }
    }

    val trailingIcons: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (searchQuery.isEmpty() && searchModeRawText) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.padding(end = 4.dp),
                ) {
                    Text(
                        text = "Ctrl+F",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
            }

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
                IconButton(
                    onClick = { onSearchModeRawTextChange(!searchModeRawText) },
                    modifier = Modifier.size(28.dp),
                ) {
                    val icon = if (searchModeRawText) Icons.Outlined.ViewAgenda else Icons.Outlined.Edit
                    Icon(
                        imageVector = icon,
                        contentDescription = "Toggle Search Mode",
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            if (onSaveFilter != null && hasSaveableFilter) {
                TooltipBox(
                    positionProvider =
                        TooltipDefaults.rememberTooltipPositionProvider(
                            positioning = TooltipAnchorPosition.Above,
                        ),
                    tooltip = { PlainTooltip { Text("Save filter") } },
                    state = rememberTooltipState(),
                ) {
                    IconButton(
                        onClick = onSaveFilter,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkAdd,
                            contentDescription = "Save filter",
                            modifier = Modifier.size(16.dp),
                        )
                    }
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
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FilterAltOff,
                            contentDescription = "Clear search",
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
                tooltip = { PlainTooltip { Text("Search Builder") } },
                state = rememberTooltipState(),
            ) {
                IconButton(
                    onClick = onShowAdvancedSearch,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = "Search Builder",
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
                    tooltip = { PlainTooltip { Text("Close search bar") } },
                    state = rememberTooltipState(),
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close search bar",
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }

    if (searchModeRawText) {
        Surface(
            modifier = modifier.fillMaxWidth().height(36.dp),
            shape = RoundedCornerShape(8.dp),
            color = if (isFocused) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerLowest,
            border =
                BorderStroke(
                    width = 1.dp,
                    color =
                        if (isFocused) {
                            MaterialTheme.colorScheme.primary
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
                    imageVector = Icons.Outlined.Search,
                    contentDescription = "Search",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier =
                        Modifier
                            .weight(1f)
                            .focusRequester(textFieldFocusRequester)
                            .onFocusChanged { isFocused = it.isFocused },
                    singleLine = true,
                    textStyle =
                        MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    decorationBox = { innerTextField ->
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(Res.string.search_by_title_or_year),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                maxLines = 1,
                            )
                        }
                        innerTextField()
                    },
                )
                trailingIcons()
            }
        }
    } else {
        Surface(
            modifier =
                modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .clickable { onShowAdvancedSearch() },
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(start = 10.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = "Search",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                if (searchChips.isEmpty()) {
                    Text(
                        text = "Click to configure search filters...",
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
                        items(searchChips.size) { index ->
                            when (val item = searchChips[index]) {
                                "OR" -> {
                                    Text(
                                        "OR",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                is QueryExpr.Condition -> {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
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
                                                " ${item.operator} ",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                                            )
                                            val rawValue = item.value
                                            val displayValue =
                                                if (rawValue is Double && rawValue % 1.0 == 0.0) {
                                                    rawValue.toLong().toString()
                                                } else if (rawValue is Float && rawValue % 1.0f == 0.0f) {
                                                    rawValue.toLong().toString()
                                                } else if (rawValue is List<*>) {
                                                    rawValue.joinToString(", ", "(", ")")
                                                } else {
                                                    rawValue.toString()
                                                }
                                            Text(
                                                displayValue,
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                trailingIcons()
            }
        }
    }
}

/**
 * Returns true if the key event represents the global search shortcut (Ctrl+F or Cmd+F).
 */
fun isSearchShortcut(event: KeyEvent): Boolean {
    if (event.type != KeyEventType.KeyDown) {
        return false
    }
    val hasModifier = event.isCtrlPressed || event.isMetaPressed
    return hasModifier && event.key == Key.F
}
