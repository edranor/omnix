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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.ui.components.TooltipIconButton

/**
 * Top app bar for [PageSetListScreen], providing actions to create/import page sets, manage templates, or go back.
 *
 * @param onManageTemplates Callback invoked when navigating to template management.
 * @param onBack Callback invoked when navigating back.
 * @param onOpenDrawer Optional callback to open navigation drawer.
 * @param backLabel Label text for the back navigation button.
 * @param onImportPageSet Optional callback to trigger page set file import.
 * @param onCreatePageSet Optional callback to open the new page set dialog.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageSetTopAppBar(
    onManageTemplates: () -> Unit,
    onBack: () -> Unit,
    onOpenDrawer: (() -> Unit)? = null,
    backLabel: String = "Back",
    onImportPageSet: (() -> Unit)? = null,
    onCreatePageSet: (() -> Unit)? = null,
) {
    TopAppBar(
        title = { Text("Page Sets") },
        navigationIcon = {
            if (onOpenDrawer != null) {
                TooltipIconButton(
                    text = "Main Menu",
                    onClick = onOpenDrawer,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Menu,
                        contentDescription = "Main Menu",
                    )
                }
            } else {
                TooltipIconButton(
                    text = backLabel,
                    onClick = onBack,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = backLabel,
                    )
                }
            }
        },
        actions = {
            if (onImportPageSet != null) {
                TooltipIconButton(
                    text = "Import Page Set",
                    onClick = onImportPageSet,
                ) {
                    Icon(imageVector = Icons.Outlined.Upload, contentDescription = "Import Page Set")
                }
            }
            TooltipIconButton(
                text = "Manage Templates",
                onClick = onManageTemplates,
            ) {
                Icon(imageVector = Icons.Outlined.Description, contentDescription = "Manage Templates")
            }
            if (onCreatePageSet != null) {
                Spacer(modifier = Modifier.width(4.dp))
                FilledTonalButton(
                    onClick = onCreatePageSet,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(36.dp).padding(end = 8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "New Page Set",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        },
        modifier =
            Modifier.background(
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
