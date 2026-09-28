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
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ViewQuilt
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import org.edranor.omnix.feature.reports.domain.PageModel

/**
 * Top app bar for [PageEditorScreen], providing navigation, template operations, layout triggers, and element creation menus.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageEditorTopAppBar(
    pages: List<PageModel>,
    currentPageId: String,
    onBack: () -> Unit,
    onOpenPage: (String) -> Unit,
    onEditTemplateExternal: () -> Unit,
    onEditTemplateInternal: () -> Unit,
    onReloadTemplate: () -> Unit,
    onOpenPageSetSettings: () -> Unit,
    onOpenPageAttributes: () -> Unit,
    onOpenInAlbumEasy: () -> Unit,
    onGeneratePdf: () -> Unit,
    onApplyAutoLayout: () -> Unit,
    onAddCatalogItem: () -> Unit,
    onAddTextArea: () -> Unit,
    onAddParagraph: () -> Unit = {},
    onAddImage: () -> Unit = {},
    onAddHorizontalSpacer: () -> Unit,
    onAddVerticalSpacer: () -> Unit,
    onAddLineBreak: () -> Unit,
    progressModeEnabled: Boolean = false,
    showSpecimenPhotos: Boolean = false,
    onToggleProgressMode: () -> Unit = {},
    onToggleShowSpecimenPhotos: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var showAddMenu by remember { mutableStateOf(false) }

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
            EditorTooltipIconButton(
                text = "Edit Template (External)",
                onClick = onEditTemplateExternal,
                icon = Icons.Outlined.Edit,
            )
            EditorTooltipIconButton(
                text = "Edit Template (Internal)",
                onClick = onEditTemplateInternal,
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
                text = "Open in AlbumEasy",
                onClick = onOpenInAlbumEasy,
                icon = Icons.Outlined.AutoStories,
            )
            EditorTooltipIconButton(
                text = "Generate PDF",
                onClick = onGeneratePdf,
                icon = Icons.Outlined.PictureAsPdf,
            )
            EditorTooltipIconButton(
                text = if (progressModeEnabled) "Hide Progress Mode" else "Show Progress Mode",
                onClick = onToggleProgressMode,
                icon = Icons.Outlined.Checklist,
                tint = if (progressModeEnabled) MaterialTheme.colorScheme.primary else LocalContentColor.current,
            )
            if (onToggleShowSpecimenPhotos != null) {
                EditorTooltipIconButton(
                    text = if (showSpecimenPhotos) "Display Reference Images" else "Display Specimen Photos",
                    onClick = onToggleShowSpecimenPhotos,
                    icon = Icons.Outlined.PhotoCamera,
                    tint = if (showSpecimenPhotos) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                )
            }
            EditorTooltipIconButton(
                text = "Auto-Layout",
                onClick = onApplyAutoLayout,
                icon = Icons.AutoMirrored.Outlined.ViewQuilt,
            )
            Box {
                EditorTooltipIconButton(
                    text = "Add Element",
                    onClick = { showAddMenu = true },
                    icon = Icons.Outlined.PostAdd,
                )
                DropdownMenu(
                    expanded = showAddMenu,
                    onDismissRequest = { showAddMenu = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Add Catalog Item") },
                        onClick = {
                            showAddMenu = false
                            onAddCatalogItem()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Add Text Area") },
                        onClick = {
                            showAddMenu = false
                            onAddTextArea()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Add Paragraph") },
                        onClick = {
                            showAddMenu = false
                            onAddParagraph()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Add Image") },
                        onClick = {
                            showAddMenu = false
                            onAddImage()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Add Horizontal Spacer") },
                        onClick = {
                            showAddMenu = false
                            onAddHorizontalSpacer()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Add Vertical Spacer") },
                        onClick = {
                            showAddMenu = false
                            onAddVerticalSpacer()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Add Line Break") },
                        onClick = {
                            showAddMenu = false
                            onAddLineBreak()
                        },
                    )
                }
            }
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
