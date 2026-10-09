package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import omnix.shared.generated.resources.*
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.table.ColumnAlignment
import org.edranor.omnix.ui.components.table.TableColumn
import org.jetbrains.compose.resources.stringResource

/**
 * A composable representing a single column setting row within the [ColumnSettingsPanel].
 *
 * @param column The column being configured.
 * @param isChecked Whether the column is currently visible.
 * @param isTitleField Whether the column is currently part of the title (for card views).
 * @param isRepeatedInBody Whether the column is repeated in the body even if it is a title field.
 * @param weight The current weight of the column (for table layouts).
 * @param align The current alignment of the column (for table layouts).
 * @param abbreviation The current abbreviation text.
 * @param wrap Whether the field's text content wraps onto multiple lines (for card layouts).
 * @param reserveSpace Whether UI space is allocated for the field even if blank (for card layouts).
 * @param isCardLayout Whether the current layout mode is card layout.
 * @param isDragging Whether this row is currently being dragged for reordering.
 * @param showAdvancedSettings Whether to show advanced table settings (alignment, weight).
 * @param dragHandleModifier The modifier to apply to the drag handle icon.
 * @param onColumnToggle Callback invoked when the column's visibility is toggled.
 * @param onToggleRepeatInBody Callback invoked when the repeat-in-body setting is toggled.
 * @param onColumnWeightChange Callback invoked when the column's weight is changed.
 * @param onColumnAlignmentToggle Callback invoked when the column's alignment is toggled.
 * @param onAbbreviationChange Callback invoked when the abbreviation is changed.
 * @param onWrapChange Callback invoked when the wrap setting is changed.
 * @param onReserveSpaceChange Callback invoked when the reserve-space setting is changed.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun ColumnSettingsRow(
    column: TableColumn,
    isChecked: Boolean,
    isTitleField: Boolean,
    isRepeatedInBody: Boolean,
    weight: Float,
    align: ColumnAlignment,
    abbreviation: String?,
    wrap: Boolean = false,
    reserveSpace: Boolean = false,
    isCardLayout: Boolean = false,
    isDragging: Boolean,
    showAdvancedSettings: Boolean,
    dragHandleModifier: Modifier,
    onColumnToggle: (TableColumn) -> Unit,
    onToggleRepeatInBody: (TableColumn) -> Unit,
    onColumnWeightChange: (TableColumn, Float) -> Unit,
    onColumnAlignmentToggle: (TableColumn) -> Unit,
    onAbbreviationChange: (TableColumn, String) -> Unit,
    onWrapChange: (TableColumn, Boolean) -> Unit = { _, _ -> },
    onReserveSpaceChange: (TableColumn, Boolean) -> Unit = { _, _ -> },
) {
    var isExpanded by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val bringIntoViewRequester = androidx.compose.runtime.remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()

    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp)
                .bringIntoViewRequester(bringIntoViewRequester),
        shape = RoundedCornerShape(6.dp),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        elevation =
            CardDefaults.cardElevation(
                defaultElevation = if (isDragging) 6.dp else 0.dp,
            ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            isExpanded = !isExpanded
                            if (isExpanded) {
                                coroutineScope.launch {
                                    kotlinx.coroutines.delay(200) // Wait for AnimatedVisibility
                                    bringIntoViewRequester.bringIntoView()
                                }
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.DragIndicator,
                    contentDescription = "Drag to reorder",
                    modifier = dragHandleModifier.padding(end = 6.dp).size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                )
                Text(
                    text = column.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (isChecked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                TooltipIconButton(
                    text = "Remove Field",
                    onClick = { onColumnToggle(column) },
                    modifier = Modifier.padding(end = 2.dp).size(28.dp),
                ) {
                    Icon(
                        Icons.Outlined.RemoveCircleOutline,
                        contentDescription = "Remove Field",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }
                IconButton(
                    onClick = {
                        isExpanded = !isExpanded
                        if (isExpanded) {
                            coroutineScope.launch {
                                kotlinx.coroutines.delay(200)
                                bringIntoViewRequester.bringIntoView()
                            }
                        }
                    },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = "Expand",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = isExpanded,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().alpha(if (isChecked) 1f else 0.5f),
                ) {
                    HorizontalDivider(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    )

                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = 12.dp,
                                    end = 12.dp,
                                    top = 6.dp,
                                    bottom = 8.dp,
                                ),
                    ) {
                        // Label Override Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Label: ",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(52.dp),
                            )
                            androidx.compose.foundation.text.BasicTextField(
                                value = abbreviation ?: "",
                                onValueChange = { onAbbreviationChange(column, it) },
                                textStyle = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface),
                                singleLine = true,
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .background(
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            RoundedCornerShape(4.dp),
                                        )
                                        .padding(horizontal = Dimens.paddingExtraSmall, vertical = 6.dp),
                                decorationBox = { innerTextField ->
                                    if (abbreviation.isNullOrEmpty()) {
                                        Text(
                                            text = column.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                        )
                                    }
                                    innerTextField()
                                },
                            )
                        }

                        if (isCardLayout) {
                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable { onWrapChange(column, !wrap) },
                                ) {
                                    Checkbox(
                                        checked = wrap,
                                        onCheckedChange = { onWrapChange(column, it) },
                                    )
                                    Text(
                                        text = "Wrap",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable { onReserveSpaceChange(column, !reserveSpace) },
                                ) {
                                    Checkbox(
                                        checked = reserveSpace,
                                        onCheckedChange = { onReserveSpaceChange(column, it) },
                                    )
                                    Text(
                                        text = "Reserve Space",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }

                                if (isTitleField) {
                                    TooltipIconButton(
                                        text = stringResource(Res.string.repeat_field_in_body_layout),
                                        onClick = { onToggleRepeatInBody(column) },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = "Repeat in body",
                                            modifier = Modifier.size(18.dp),
                                            tint =
                                                if (isRepeatedInBody) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                                        alpha = 0.35f,
                                                    )
                                                },
                                        )
                                    }
                                }
                            }
                        }

                        if (showAdvancedSettings) {
                            Spacer(modifier = Modifier.height(6.dp))

                            // Alignment and Body Repeat Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Align: ",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(52.dp),
                                    )
                                    IconButton(onClick = { onColumnAlignmentToggle(column) }, modifier = Modifier.size(28.dp)) {
                                        when (align) {
                                            ColumnAlignment.Center ->
                                                Icon(
                                                    Icons.Outlined.FormatAlignCenter,
                                                    "Center",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            ColumnAlignment.Right ->
                                                Icon(
                                                    Icons.AutoMirrored.Filled.FormatAlignRight,
                                                    "Right",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            else ->
                                                Icon(
                                                    Icons.AutoMirrored.Filled.FormatAlignLeft,
                                                    "Left",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                        }
                                    }
                                }

                                if (isTitleField) {
                                    TooltipIconButton(
                                        text = stringResource(Res.string.repeat_field_in_body_layout),
                                        onClick = { onToggleRepeatInBody(column) },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = "Repeat in body",
                                            modifier = Modifier.size(18.dp),
                                            tint =
                                                if (isRepeatedInBody) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                                        alpha = 0.35f,
                                                    )
                                                },
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Width Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Width: ",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(52.dp),
                                )
                                androidx.compose.material3.Slider(
                                    value = weight,
                                    onValueChange = { onColumnWeightChange(column, it) },
                                    valueRange = 0.2f..3.0f,
                                    modifier = Modifier.weight(1f).height(Dimens.sliderHeight),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
