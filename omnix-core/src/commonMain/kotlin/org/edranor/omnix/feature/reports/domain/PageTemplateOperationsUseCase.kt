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
     * Resolves the active templates directory.
     */
    suspend fun resolveTemplatesDir(): String {
        val templatesLoc = settingsRepository.templatesLocation.first()
        if (templatesLoc.isNotBlank()) {
            return templatesLoc
        }
        return fileSystemManager.getDefaultTemplatesDir()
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
     * The built-in default template is always included.
     */
    suspend fun listTemplates(): List<String> {
        val dir = resolveTemplatesDir()
        val diskTemplates = fileSystemManager.listTemplates(dir)
        return if (diskTemplates.contains(BuiltInTemplates.DEFAULT_TEMPLATE_NAME)) {
            diskTemplates
        } else {
            listOf(BuiltInTemplates.DEFAULT_TEMPLATE_NAME) + diskTemplates
        }
    }

    /**
     * Reads the content of the active template for the page or page set.
     * Falls back to the internal factory default without writing to disk if default.omnix is not on disk.
     */
    suspend fun loadTemplateContent(
        page: PageModel?,
        pageSet: PageSetModel?,
    ): String {
        val dir = resolveTemplatesDir()
        val filename = getActiveTemplateFilename(page, pageSet)
        val content = fileSystemManager.readTextFile(dir, filename)
        if (content != null) {
            return content
        }
        if (filename == BuiltInTemplates.DEFAULT_TEMPLATE_NAME) {
            return BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE
        }
        return ""
    }

    /**
     * Resolves the next available copy filename for a template in the directory.
     * Prevents accumulation like 'default-copy-1-copy-1.omnix' by stripping existing copy suffixes.
     */
    fun getNextCopyFilename(
        directoryPath: String,
        templateName: String,
    ): String {
        val extension = if (templateName.endsWith(".jinja")) ".jinja" else ".omnix"
        val baseName =
            templateName
                .removeSuffix(".omnix")
                .removeSuffix(".jinja")
                .replace(Regex("-copy-\\d+$"), "")
        var index = 1
        while (true) {
            val candidate = "$baseName-copy-$index$extension"
            if (!fileSystemManager.fileExists(directoryPath, candidate)) {
                return candidate
            }
            index++
        }
    }

    /**
     * Writes updated template content to disk.
     * Never writes to default.omnix; if saving the default template, creates a copy instead.
     */
    suspend fun saveTemplateContent(
        page: PageModel?,
        pageSet: PageSetModel?,
        content: String,
    ): Boolean {
        val dir = resolveTemplatesDir()
        val filename = getActiveTemplateFilename(page, pageSet)
        val targetFilename =
            if (filename == BuiltInTemplates.DEFAULT_TEMPLATE_NAME) {
                getNextCopyFilename(dir, filename)
            } else {
                filename
            }
        return fileSystemManager.writeTextFile(dir, targetFilename, content)
    }

    /**
     * Launches the configured external text editor on the active template.
     * If the active template is default.omnix, creates a copy on disk and opens the copy.
     */
    suspend fun launchExternalEditor(
        page: PageModel?,
        pageSet: PageSetModel?,
    ): Pair<Boolean, String> {
        val editorPath = settingsRepository.textEditorPath.first()
        val dir = resolveTemplatesDir()
        val filename = getActiveTemplateFilename(page, pageSet)
        val targetFilename =
            if (filename == BuiltInTemplates.DEFAULT_TEMPLATE_NAME) {
                val copyName = getNextCopyFilename(dir, filename)
                fileSystemManager.writeTextFile(dir, copyName, BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE)
                copyName
            } else {
                if (fileSystemManager.readTextFile(dir, filename) == null) {
                    templateManager.createDefaultTemplate(dir, filename)
                }
                filename
            }
        val separator = if (dir.endsWith("/") || dir.endsWith("\\")) "" else "/"
        val fullPath = "$dir$separator$targetFilename"
        val launched = processLauncher.launchTextEditor(editorPath, fullPath)
        return Pair(launched, fullPath)
    }
}
