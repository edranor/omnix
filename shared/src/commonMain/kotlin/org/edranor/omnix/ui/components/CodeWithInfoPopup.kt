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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * A composable that displays a primary text element alongside an info icon.
 * When the user hovers over the info icon, a tooltip appears displaying the provided [infoText].
 *
 * @param text The main text to display.
 * @param infoText The text to display inside the tooltip when hovering over the info icon.
 * @param style The typography style applied to the [text].
 * @param color The color applied to the [text].
 * @param modifier The modifier to be applied to the layout.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CodeWithInfoPopup(
    text: String,
    infoText: String,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified,
    modifier: Modifier = Modifier,
    showIcon: Boolean = true,
    wrap: Boolean = false,
    maxLines: Int? = null,
) {
    val tooltipState = rememberTooltipState()
    val scope = rememberCoroutineScope()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val spacingPx = with(density) { org.edranor.omnix.theme.Dimens.tooltipOffset.roundToPx() }

    TooltipBox(
        positionProvider =
            androidx.compose.runtime.remember(spacingPx) {
                RightTooltipPositionProvider(spacing = spacingPx)
            },
        tooltip = {
            androidx.compose.material3.Surface(
                modifier = Modifier.widthIn(max = 400.dp),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                shadowElevation = 4.dp,
            ) {
                Text(
                    text = infoText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    softWrap = true,
                )
            }
        },
        state = tooltipState,
        modifier = modifier,
    ) {
        val interactionSource = remember { MutableInteractionSource() }

        Row(
            verticalAlignment =
                if (wrap || (maxLines != null && maxLines > 1)) {
                    Alignment.Top
                } else {
                    Alignment.CenterVertically
                },
            modifier =
                Modifier
                    .clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.foundation.LocalIndication.current,
                    ) {
                        scope.launch { tooltipState.show() }
                    },
        ) {
            val effectiveMaxLines = maxLines ?: if (wrap) Int.MAX_VALUE else 1
            val effectiveColor =
                if (color != androidx.compose.ui.graphics.Color.Unspecified) {
                    color
                } else if (!showIcon) {
                    MaterialTheme.colorScheme.primary
                } else {
                    androidx.compose.ui.graphics.Color.Unspecified
                }
            Text(
                text = text,
                style = style,
                color = effectiveColor,
                maxLines = effectiveMaxLines,
                overflow = if (wrap && maxLines == null) TextOverflow.Clip else TextOverflow.Ellipsis,
                softWrap = wrap,
                modifier = if (showIcon) Modifier.weight(1f, fill = false) else Modifier,
            )

            if (showIcon) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = "Info",
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
