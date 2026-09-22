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

package org.edranor.omnix.feature.reports.domain

import kotlinx.coroutines.flow.first
import org.edranor.omnix.core.utils.BuiltInTemplates
import org.edranor.omnix.core.utils.DefaultFileSystemManager
import org.edranor.omnix.core.utils.DefaultPlatformProcessLauncher
import org.edranor.omnix.core.utils.DefaultTemplateManager
import org.edranor.omnix.core.utils.FileSystemManager
import org.edranor.omnix.core.utils.PlatformProcessLauncher
import org.edranor.omnix.core.utils.TemplateManager
import org.edranor.omnix.domain.repository.SettingsRepository

/**
 * Use case encapsulating template directory resolution, reading, writing, and external editing.
 */
class PageTemplateOperationsUseCase(
    private val settingsRepository: SettingsRepository,
    private val fileSystemManager: FileSystemManager = DefaultFileSystemManager(),
    private val templateManager: TemplateManager = DefaultTemplateManager(),
    private val processLauncher: PlatformProcessLauncher = DefaultPlatformProcessLauncher(),
) {
    /**
     * Resolves the active templates directory, ensuring the default template is present.
     */
    suspend fun resolveTemplatesDir(): String {
        var templatesLoc = settingsRepository.templatesLocation.first()
        if (templatesLoc.isBlank()) {
            templatesLoc = fileSystemManager.getDefaultTemplatesDir()
        }
        if (templatesLoc.isNotBlank()) {
            templateManager.ensureDefaultTemplateExists(templatesLoc)
        }
        return templatesLoc
    }

    /**
     * Resolves the template file name for the given page or page set.
     */
    fun getActiveTemplateFilename(
        page: PageModel?,
        pageSet: PageSetModel?,
    ): String {
        return page?.templateFilename?.takeIf { it.isNotBlank() }
            ?: pageSet?.templateFilename?.takeIf { it.isNotBlank() }
            ?: BuiltInTemplates.DEFAULT_TEMPLATE_NAME
    }

    /**
     * Lists available template file names in the templates directory.
     */
    suspend fun listTemplates(): List<String> {
        val dir = resolveTemplatesDir()
        return fileSystemManager.listTemplates(dir)
    }

    /**
     * Reads the content of the active template for the page or page set.
     */
    suspend fun loadTemplateContent(
        page: PageModel?,
        pageSet: PageSetModel?,
    ): String {
        val dir = resolveTemplatesDir()
        val filename = getActiveTemplateFilename(page, pageSet)
        var content = fileSystemManager.readTextFile(dir, filename)
        if (content == null) {
            templateManager.createDefaultTemplate(dir, filename)
            content = fileSystemManager.readTextFile(dir, filename)
        }
        return content ?: ""
    }

    /**
     * Writes updated template content to disk.
     */
    suspend fun saveTemplateContent(
        page: PageModel?,
        pageSet: PageSetModel?,
        content: String,
    ): Boolean {
        val dir = resolveTemplatesDir()
        val filename = getActiveTemplateFilename(page, pageSet)
        return fileSystemManager.writeTextFile(dir, filename, content)
    }

    /**
     * Launches the configured external text editor on the active template.
     */
    suspend fun launchExternalEditor(
        page: PageModel?,
        pageSet: PageSetModel?,
    ): Pair<Boolean, String> {
        val editorPath = settingsRepository.textEditorPath.first()
        val dir = resolveTemplatesDir()
        val filename = getActiveTemplateFilename(page, pageSet)
        if (fileSystemManager.readTextFile(dir, filename) == null) {
            templateManager.createDefaultTemplate(dir, filename)
        }
        val separator = if (dir.endsWith("/") || dir.endsWith("\\")) "" else "/"
        val fullPath = "$dir$separator$filename"
        val launched = processLauncher.launchTextEditor(editorPath, fullPath)
        return Pair(launched, fullPath)
    }
}
