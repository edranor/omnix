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

package org.edranor.omnix.feature.reports.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.TextFormat
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import org.edranor.omnix.theme.Dimens

/**
 * Vertical tool palette for the page editor providing 1-click access to insert catalog items,
 * text, paragraphs, images, and instant layout spacers/breaks.
 */
@Composable
fun PageEditorToolPalette(
    onAddCatalogItem: () -> Unit,
    onAddTextArea: () -> Unit,
    onAddParagraph: () -> Unit,
    onAddImage: () -> Unit,
    onAddHorizontalSpacer: () -> Unit,
    onAddVerticalSpacer: () -> Unit,
    onAddLineBreak: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxHeight()) {
        Surface(
            modifier = Modifier.width(52.dp).fillMaxHeight(),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            tonalElevation = 1.dp,
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = Dimens.paddingMedium, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // Content Elements
                PaletteToolButton(
                    text = "Add Catalog Item",
                    onClick = onAddCatalogItem,
                    icon = Icons.Outlined.PostAdd,
                )
                PaletteToolButton(
                    text = "Add Text Area",
                    onClick = onAddTextArea,
                    icon = Icons.Outlined.TextFormat,
                )
                PaletteToolButton(
                    text = "Add Paragraph",
                    onClick = onAddParagraph,
                    icon = Icons.AutoMirrored.Outlined.Notes,
                )
                PaletteToolButton(
                    text = "Add Image",
                    onClick = onAddImage,
                    icon = Icons.Outlined.Image,
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )

                // Layout / Structure Elements (Instant Add)
                PaletteToolButton(
                    text = "Add Horizontal Spacer (10mm)",
                    onClick = onAddHorizontalSpacer,
                    icon = Icons.AutoMirrored.Outlined.ArrowForward,
                )
                PaletteToolButton(
                    text = "Add Vertical Spacer (10mm)",
                    onClick = onAddVerticalSpacer,
                    icon = Icons.Outlined.SwapVert,
                )
                PaletteToolButton(
                    text = "Add Line Break (New Row)",
                    onClick = onAddLineBreak,
                    icon = Icons.Outlined.ArrowDownward,
                )
            }
        }
        Box(
            modifier =
                Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.outlineVariant),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PaletteToolButton(
    text: String,
    onClick: () -> Unit,
    icon: ImageVector,
    enabled: Boolean = true,
) {
    TooltipBox(
        positionProvider =
            TooltipDefaults.rememberTooltipPositionProvider(
                positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
            ),
        tooltip = {
            PlainTooltip {
                Text(text)
            }
        },
        state = rememberTooltipState(),
    ) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
