/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.ViewModule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.edranor.omnix.ui.components.table.LayoutMode

/**
 * Connected segmented button group for switching between presentation modes (Table, Card, Gallery).
 *
 * @param selectedMode The currently active layout mode.
 * @param onSelectMode Callback invoked when a layout mode button is clicked.
 * @param modifier Modifier applied to the outer container.
 * @param enabled Whether the segmented control is interactive.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewSwitcherSegmentedControl(
    selectedMode: LayoutMode,
    onSelectMode: (LayoutMode) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val items =
        listOf(
            Triple(LayoutMode.TABLE, Icons.AutoMirrored.Filled.ViewList, "Table View"),
            Triple(LayoutMode.CARD, Icons.Outlined.ViewAgenda, "Card View"),
            Triple(LayoutMode.GALLERY, Icons.Outlined.ViewModule, "Gallery View"),
        )

    val outerShape = RoundedCornerShape(8.dp)
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

    Row(
        modifier =
            modifier
                .height(32.dp)
                .clip(outerShape)
                .border(BorderStroke(1.dp, borderColor), outerShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLow),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { index, (mode, icon, label) ->
            val isSelected = selectedMode == mode
            val isFirst = index == 0
            val isLast = index == items.lastIndex

            val segmentShape =
                when {
                    isFirst -> RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp)
                    isLast -> RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp)
                    else -> RoundedCornerShape(0.dp)
                }

            val bgColor =
                if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    androidx.compose.ui.graphics.Color.Transparent
                }

            val contentColor =
                when {
                    !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }

            TooltipBox(
                positionProvider =
                    TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = TooltipAnchorPosition.Above,
                    ),
                tooltip = { PlainTooltip { androidx.compose.material3.Text(label) } },
                state = rememberDelayedTooltipState(),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(width = 34.dp, height = 32.dp)
                            .clip(segmentShape)
                            .background(bgColor)
                            .clickable(
                                enabled = enabled,
                                role = Role.RadioButton,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(),
                                onClick = { onSelectMode(mode) },
                            ).semantics {
                                this.contentDescription = label
                                this.role = Role.RadioButton
                            },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = contentColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Divider between segments unless it's the last item
            if (!isLast) {
                Box(
                    modifier =
                        Modifier
                            .size(width = 1.dp, height = 18.dp)
                            .background(borderColor),
                )
            }
        }
    }
}
