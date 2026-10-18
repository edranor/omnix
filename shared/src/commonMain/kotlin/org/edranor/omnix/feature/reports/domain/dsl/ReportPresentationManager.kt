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

package org.edranor.omnix.feature.reports.domain.dsl

import omnix.shared.generated.resources.Res
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.core.utils.FileSystemManager

/**
 * Manages discovery and resolution of report presentation assets (themes and HTML shells)
 * using a Two-Tier Resolution Hierarchy:
 *
 * - Tier 1: User Overrides in `Documents/Omnix/Config/Themes/` and `Documents/Omnix/Config/Shells/`
 *           (allows power users to customize designs without compiling/rebuilding the app).
 * - Tier 2: Factory Defaults in `composeResources/files/themes/` and `composeResources/files/reports/shells/`
 *           (bundled out-of-the-box in the application binary).
 */
class ReportPresentationManager(
    private val externalToolsLauncher: ExternalToolsLauncher = ExternalToolsLauncher(),
    private val fileSystemManager: FileSystemManager? = null,
) {
    /**
     * Resolves a [ReportTheme] by ID.
     *
     * 1. Checks `Documents/Omnix/Config/Themes/<themeId>.json`
     * 2. Checks `composeResources/files/themes/<themeId>.json`
     * 3. Falls back to static presets via [ReportTheme.fromId].
     */
    suspend fun resolveTheme(themeId: String): ReportTheme {
        val safeId = themeId.trim().lowercase().replace(' ', '_')

        // Tier 1: User override on filesystem
        try {
            val userThemeDir = getUserThemesDir()
            if (userThemeDir.isNotBlank()) {
                val content = fileSystemManager?.readTextFile(userThemeDir, "$safeId.json")
                if (!content.isNullOrBlank()) {
                    return ReportTheme.fromJson(content)
                }
            }
        } catch (_: Exception) {
            // Ignore filesystem errors and proceed to Tier 2
        }

        // Tier 2: Embedded factory resource
        try {
            val resourceBytes = Res.readBytes("files/themes/$safeId.json")
            val json = resourceBytes.decodeToString()
            return ReportTheme.fromJson(json)
        } catch (_: Exception) {
            // Fall back to built-in static preset
        }

        return ReportTheme.fromId(safeId)
    }

    /**
     * Resolves an HTML/CSS shell template by filename (e.g. `standard_report.html`, `report_base.css`).
     *
     * 1. Checks `Documents/Omnix/Config/Shells/<filename>`
     * 2. Checks `composeResources/files/reports/shells/<filename>`
     * 3. Returns null if not found.
     */
    suspend fun resolveShell(filename: String): String? {
        // Tier 1: User override on filesystem
        try {
            val userShellDir = getUserShellsDir()
            if (userShellDir.isNotBlank()) {
                val content = fileSystemManager?.readTextFile(userShellDir, filename)
                if (!content.isNullOrBlank()) {
                    return content
                }
            }
        } catch (_: Exception) {
            // Ignore filesystem errors and proceed to Tier 2
        }

        // Tier 2: Embedded factory resource
        return try {
            val resourceBytes = Res.readBytes("files/reports/shells/$filename")
            resourceBytes.decodeToString()
        } catch (_: Exception) {
            null
        }
    }

    private fun getUserThemesDir(): String {
        val baseTemplates = externalToolsLauncher.getDefaultTemplatesDir()
        return if (baseTemplates.contains("Config")) {
            baseTemplates.substringBeforeLast("Templates") + "Themes"
        } else {
            ""
        }
    }

    private fun getUserShellsDir(): String {
        val baseTemplates = externalToolsLauncher.getDefaultTemplatesDir()
        return if (baseTemplates.contains("Config")) {
            baseTemplates.substringBeforeLast("Templates") + "Shells"
        } else {
            ""
        }
    }
}
