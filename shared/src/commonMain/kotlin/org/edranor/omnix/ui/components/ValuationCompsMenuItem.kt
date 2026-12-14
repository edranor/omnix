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

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolType

const val VALUATION_COMPS_MENU_LABEL = "Valuation Assistant (Sold Prices)"

/**
 * Shared dropdown menu item for jumping to the Valuation Assistant (Comparable Sales & OMC) workflow
 * from top app bars. Renders nothing when [onOpenValuationComps] is null.
 */
@Composable
fun ValuationCompsMenuItem(
    onOpenValuationComps: (() -> Unit)?,
    onDismissMenu: () -> Unit,
    showLeadingDivider: Boolean = true,
) {
    if (onOpenValuationComps == null) return
    if (showLeadingDivider) {
        HorizontalDivider()
    }
    DropdownMenuItem(
        text = { Text(VALUATION_COMPS_MENU_LABEL) },
        leadingIcon = {
            Icon(
                Icons.AutoMirrored.Outlined.ShowChart,
                contentDescription = VALUATION_COMPS_MENU_LABEL,
            )
        },
        onClick = {
            onDismissMenu()
            onOpenValuationComps()
        },
    )
}

/**
 * Shared overflow-menu section that lists installed table-context local plugins under a subtle
 * "PLUGINS" label. Renders nothing when no eligible plugins are installed so beginners aren't
 * shown empty plugin chrome.
 */
@Composable
fun OverflowPluginsMenuSection(
    tools: List<CustomTool>,
    onDismissMenu: () -> Unit,
    onExecuteTool: (CustomTool) -> Unit,
    activeCategoryHints: List<String> = emptyList(),
) {
    val localPlugins =
        tools.filter {
            it.type == CustomToolType.LOCAL_PLUGIN &&
                it.supportsItemContext &&
                it.showInTableContext &&
                (activeCategoryHints.isEmpty() || it.appliesToCategory(*activeCategoryHints.toTypedArray()))
        }
    if (localPlugins.isEmpty()) return

    HorizontalDivider()
    Text(
        text = "PLUGINS",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
    )
    localPlugins.forEach { tool ->
        DropdownMenuItem(
            text = { Text(tool.name) },
            leadingIcon = {
                Icon(
                    Icons.Outlined.DisplaySettings,
                    contentDescription = tool.name,
                )
            },
            trailingIcon =
                tool.shortcut?.takeIf { it.isNotBlank() }?.let { shortcut ->
                    {
                        Text(
                            text = shortcut,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            onClick = {
                onDismissMenu()
                onExecuteTool(tool)
            },
        )
    }
}
