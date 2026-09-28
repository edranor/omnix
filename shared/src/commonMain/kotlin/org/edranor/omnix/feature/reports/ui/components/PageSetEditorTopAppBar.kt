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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import org.edranor.omnix.feature.reports.domain.PageSetModel

/**
 * Top app bar for [PageSetEditorScreen], providing page set actions like settings, PDF generation, and adding pages.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageSetEditorTopAppBar(
    pageSet: PageSetModel?,
    onBack: () -> Unit,
    onOpenPageSetSettings: () -> Unit,
    onGeneratePdf: () -> Unit,
    onAddPage: () -> Unit,
    onExportPageSet: (() -> Unit)? = null,
) {
    TopAppBar(
        title = { Text(pageSet?.name ?: "Loading Page Set...") },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(imageVector = Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
        },
        actions = {
            if (onExportPageSet != null) {
                IconButton(onClick = onExportPageSet) {
                    Icon(imageVector = Icons.Outlined.Download, contentDescription = "Export Page Set")
                }
            }
            IconButton(onClick = onOpenPageSetSettings) {
                Icon(imageVector = Icons.Outlined.Tune, contentDescription = "Page Set Settings")
            }
            IconButton(onClick = onGeneratePdf) {
                Icon(imageVector = Icons.Outlined.PictureAsPdf, contentDescription = "Generate PDF")
            }
            IconButton(onClick = onAddPage) {
                Icon(imageVector = Icons.Outlined.Add, contentDescription = "Add Page")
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
