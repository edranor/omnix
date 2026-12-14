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

package org.edranor.omnix.core.domain.tools

import kotlinx.serialization.Serializable

/**
 * Definition of a core built-in plugin bundled inside application Compose resources.
 *
 * @property id Unique identifier for the built-in plugin.
 * @property name Human-readable display name of the plugin.
 * @property description Detailed explanation of what the plugin does and its dependencies.
 * @property executable Default interpreter or executable (e.g. "python3").
 * @property arguments Default command line argument template.
 * @property hook Default lifecycle hook.
 * @property outputExtension Optional file extension produced by this plugin if acting as a report exporter.
 * @property showInRowMenu Whether the tool should appear in catalog row context menus.
 * @property showInTableContext Whether the tool should appear in table/list action menus.
 * @property showInDetailContext Whether the tool should appear in item detail extension menus.
 * @property files List of file paths relative to `composeResources/files/plugins/`.
 * @property inputFields Optional declarative input schema for standalone/preprocessor plugin execution.
 * @property categories Optional list of category codes/names this plugin applies to (empty = all categories).
 */
@OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
@Serializable
data class BuiltInPluginDefinition(
    val id: String,
    val name: String,
    val description: String,
    val executable: String = "python3",
    val arguments: String,
    val hook: ToolHook = ToolHook.MANUAL,
    val outputExtension: String? = null,
    @kotlinx.serialization.json.JsonNames("showInRowContext")
    val showInRowMenu: Boolean = true,
    @kotlinx.serialization.json.JsonNames("showInTableMenu", "showInTableListContext")
    val showInTableContext: Boolean = false,
    @kotlinx.serialization.json.JsonNames("showInDetailsMenu", "showInDetailMenu")
    val showInDetailContext: Boolean = true,
    val files: List<String> = emptyList(),
    val inputFields: List<PluginInputField> = emptyList(),
    val categories: List<String> = emptyList(),
) {
    /** Alias for [showInRowMenu] matching row context terminology. */
    val showInRowContext: Boolean get() = showInRowMenu

    /** True if this tool serves as a report format exporter plugin. */
    val isReportExporter: Boolean get() = hook == ToolHook.REPORT_EXPORTER || !outputExtension.isNullOrBlank()
}
