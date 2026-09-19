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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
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

/**
 * Top app bar for [PageSetListScreen], providing actions to manage templates, create page sets, or go back.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageSetTopAppBar(
    onManageTemplates: () -> Unit,
    onCreatePageSet: () -> Unit,
    onBack: () -> Unit,
) {
    TopAppBar(
        title = { Text("Page Sets") },
        actions = {
            IconButton(onClick = onManageTemplates) {
                Icon(imageVector = Icons.Outlined.Description, contentDescription = "Manage Templates")
            }
            IconButton(onClick = onCreatePageSet) {
                Icon(imageVector = Icons.Outlined.Add, contentDescription = "New Page Set")
            }
            IconButton(onClick = onBack) {
                Icon(imageVector = Icons.Outlined.Close, contentDescription = "Close")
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
