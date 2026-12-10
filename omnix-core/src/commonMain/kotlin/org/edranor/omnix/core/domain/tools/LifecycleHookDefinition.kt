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

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.edranor.omnix.core.resources.BundledResources

/**
 * Data-driven metadata defining an available lifecycle trigger hook.
 *
 * @property id The unique identifier matching [ToolHook] enum values.
 * @property name Human-readable display title for UI dropdowns.
 * @property description Explanatory guidance text for the user.
 * @property event Optional name of the underlying [org.edranor.omnix.core.events.OmnixEvent] class.
 */
@Serializable
data class LifecycleHookDefinition(
    val id: String,
    val name: String,
    val description: String,
    val event: String? = null,
)

/**
 * Registry providing data-driven lifecycle hook definitions loaded dynamically from composeResources.
 */
object LifecycleHookRegistry {
    private val json = Json { ignoreUnknownKeys = true }

    private var cachedDefinitions: List<LifecycleHookDefinition>? = null

    /**
     * Loads and returns all available lifecycle hook definitions from composeResources.
     */
    fun getAvailableHooks(): List<LifecycleHookDefinition> {
        cachedDefinitions?.let { return it }

        return try {
            val content =
                runBlocking {
                    BundledResources.readBytes("files/tools/lifecycle_hooks.json").decodeToString()
                }
            val parsed = json.decodeFromString<List<LifecycleHookDefinition>>(content)
            cachedDefinitions = parsed
            parsed
        } catch (e: Exception) {
            fallbackDefinitions()
        }
    }

    /**
     * Resolves the definition matching a given [ToolHook], or null if not found.
     */
    fun getHookDefinition(hook: ToolHook): LifecycleHookDefinition? {
        return getAvailableHooks().firstOrNull { it.id.equals(hook.name, ignoreCase = true) }
    }

    /**
     * Returns the human-readable display name for the given [ToolHook].
     */
    fun getDisplayName(hook: ToolHook): String {
        return getHookDefinition(hook)?.name ?: hook.name
    }

    /**
     * Returns the explanatory description for the given [ToolHook].
     */
    fun getDescription(hook: ToolHook): String? {
        return getHookDefinition(hook)?.description
    }

    private fun fallbackDefinitions(): List<LifecycleHookDefinition> =
        listOf(
            LifecycleHookDefinition(
                "MANUAL",
                "Manual (UI Menu / Toolbar)",
                "Triggered explicitly by the user via row context menu or toolbar action.",
            ),
            LifecycleHookDefinition(
                "ON_IMAGE_CHANGED",
                "On Image Changed",
                "Automatically invoked in the background when catalog reference images change.",
                "ImageChanged",
            ),
            LifecycleHookDefinition(
                "ON_ITEM_IMPORTED",
                "On Item Imported",
                "Automatically invoked when a new catalog reference item is created or imported.",
                "ItemImported",
            ),
            LifecycleHookDefinition(
                "ON_ITEM_UPDATED",
                "On Item Updated",
                "Automatically invoked when a catalog reference item is modified.",
                "ItemUpdated",
            ),
            LifecycleHookDefinition(
                "ON_REPORT_COMPLETED",
                "On Report Completed",
                "Automatically invoked when a report or SSG website bundle completes generation.",
                "ReportCompleted",
            ),
            LifecycleHookDefinition(
                "ON_BACKUP_COMPLETED",
                "On Backup Completed",
                "Automatically invoked when a database backup snapshot is created.",
                "DatabaseBackupCompleted",
            ),
            LifecycleHookDefinition(
                "REPORT_EXPORTER",
                "Report Exporter Plugin",
                "Exports report AST and items into a specialized output format via CLI IPC.",
            ),
            LifecycleHookDefinition(
                "BASELINE_EXTRACTOR",
                "Catalog Baseline Extractor Plugin",
                "Cleans catalog page images and extracts state catalog baselines as CSV or JSON via CLI IPC.",
            ),
            LifecycleHookDefinition(
                "OMC_EXTRACTOR",
                "Market Comps (OMC) Preprocessor Plugin",
                "Preprocesses auction catalogues and results into Omnix Market Comps (.omc.json) feeds via CLI IPC.",
            ),
        )
}
