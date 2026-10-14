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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.reports.domain.PageModel
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Top app bar for [PageEditorScreen], providing navigation, template operations, and layout triggers.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageEditorTopAppBar(
    pages: List<PageModel>,
    currentPageId: String,
    onBack: () -> Unit,
    onOpenPage: (String) -> Unit,
    onEditTemplate: () -> Unit,
    onReloadTemplate: () -> Unit,
    onOpenPageSetSettings: () -> Unit,
    onOpenPageAttributes: () -> Unit,
    onOpenInAlbumEasy: () -> Unit,
    onGeneratePdf: () -> Unit,
    zoomScale: Float? = null,
    onZoomChange: ((Float?) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    TopAppBar(
        title = { Text("Page Editor") },
        navigationIcon = {
            EditorTooltipIconButton(
                text = "Back to Page Set",
                onClick = onBack,
                icon = Icons.AutoMirrored.Outlined.ArrowBack,
            )
        },
        actions = {
            val currentIndex = pages.indexOfFirst { it.id == currentPageId }
            if (currentIndex > 0) {
                EditorTooltipIconButton(
                    text = "Previous Page",
                    onClick = { onOpenPage(pages[currentIndex - 1].id) },
                    icon = Icons.Outlined.ChevronLeft,
                )
            }
            if (currentIndex != -1 && currentIndex < pages.size - 1) {
                EditorTooltipIconButton(
                    text = "Next Page",
                    onClick = { onOpenPage(pages[currentIndex + 1].id) },
                    icon = Icons.Outlined.ChevronRight,
                )
            }
            if (onZoomChange != null) {
                val currentZoomFactor = zoomScale ?: 1.0f
                val isFit = zoomScale == null

                Row(
                    modifier = Modifier.testTag("top_bar_zoom_controls"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EditorTooltipIconButton(
                        text = "Zoom Out",
                        onClick = {
                            val next = ((ceil(currentZoomFactor * 4f - 0.01f) - 1f) / 4f).coerceIn(0.25f, 3.0f)
                            onZoomChange(next)
                        },
                        icon = Icons.Outlined.Remove,
                    )

                    TextButton(
                        onClick = {
                            if (isFit) {
                                onZoomChange(1.0f)
                            } else {
                                onZoomChange(null)
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        val label = if (isFit) "Fit" else "${(zoomScale * 100).roundToInt()}%"
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    EditorTooltipIconButton(
                        text = "Zoom In",
                        onClick = {
                            val next = ((floor(currentZoomFactor * 4f + 0.01f) + 1f) / 4f).coerceIn(0.25f, 3.0f)
                            onZoomChange(next)
                        },
                        icon = Icons.Outlined.Add,
                    )
                }
            }
            EditorTooltipIconButton(
                text = "Edit Template",
                onClick = onEditTemplate,
                icon = Icons.Outlined.EditNote,
            )
            EditorTooltipIconButton(
                text = "Reload Template",
                onClick = onReloadTemplate,
                icon = Icons.Outlined.Refresh,
            )
            EditorTooltipIconButton(
                text = "Page Set Settings",
                onClick = onOpenPageSetSettings,
                icon = Icons.Outlined.Tune,
            )
            EditorTooltipIconButton(
                text = "Page Attributes",
                onClick = onOpenPageAttributes,
                icon = Icons.Outlined.Description,
            )
            EditorTooltipIconButton(
                text = "Export AlbumEasy (.txt)",
                onClick = onOpenInAlbumEasy,
                icon = Icons.Outlined.AutoStories,
            )
            EditorTooltipIconButton(
                text = "Generate PDF",
                onClick = onGeneratePdf,
                icon = Icons.Outlined.PictureAsPdf,
            )
        },
        modifier =
            modifier.background(
                Brush.horizontalGradient(
                    colors =
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.surfaceVariant,
                        ),
                ),
            ),
        colors =
            TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorTooltipIconButton(
    text: String,
    onClick: () -> Unit,
    icon: ImageVector,
    enabled: Boolean = true,
    tint: Color = LocalContentColor.current,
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
        IconButton(onClick = onClick, enabled = enabled) {
            Icon(imageVector = icon, contentDescription = text, tint = tint)
        }
    }
}
