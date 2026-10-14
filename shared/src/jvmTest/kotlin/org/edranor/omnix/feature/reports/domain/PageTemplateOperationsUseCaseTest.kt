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

import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.core.utils.BuiltInTemplates
import org.edranor.omnix.core.utils.DefaultFileSystemManager
import org.edranor.omnix.core.utils.DefaultPlatformProcessLauncher
import org.edranor.omnix.core.utils.DefaultTemplateManager
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.data.repository.SettingsRepository
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PageTemplateOperationsUseCaseTest {
    private lateinit var tempDir: File
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var useCase: PageTemplateOperationsUseCase

    @BeforeTest
    fun setUp() {
        tempDir = File.createTempFile("omnix_tpl_test_", "_dir")
        tempDir.delete()
        tempDir.mkdirs()

        val settings = MapSettings()
        settingsRepository = SettingsRepository(settings)
        val launcher = ExternalToolsLauncher()
        useCase =
            PageTemplateOperationsUseCase(
                settingsRepository = settingsRepository,
                fileSystemManager = DefaultFileSystemManager(launcher),
                templateManager = DefaultTemplateManager(launcher),
                processLauncher = DefaultPlatformProcessLauncher(launcher),
            )
    }

    @AfterTest
    fun tearDown() {
        tempDir.deleteRecursively()
    }

    @Test
    fun testGetActiveTemplateFilename_fallbackHierarchy() {
        val pageSet = PageSetModel(id = "ps1", name = "Test PS", templateFilename = "ps_tpl.jinja")
        val page = PageModel(id = "p1", pageSetId = "ps1", sequence = 1, name = "Page 1", templateFilename = "p_tpl.jinja")

        assertEquals("p_tpl.jinja", useCase.getActiveTemplateFilename(page, pageSet))

        val pageNoTpl = page.copy(templateFilename = null)
        assertEquals("ps_tpl.jinja", useCase.getActiveTemplateFilename(pageNoTpl, pageSet))

        val pageSetNoTpl = pageSet.copy(templateFilename = null)
        assertEquals(BuiltInTemplates.DEFAULT_TEMPLATE_NAME, useCase.getActiveTemplateFilename(pageNoTpl, pageSetNoTpl))
    }

    @Test
    fun testTemplateOperations_loadAndSave() =
        runTest {
            settingsRepository.updateTemplatesLocation(tempDir.absolutePath)

            val pageSet = PageSetModel(id = "ps1", name = "Test PS")
            val page = PageModel(id = "p1", pageSetId = "ps1", sequence = 1, name = "Page 1")

            val initialContent = useCase.loadTemplateContent(page, pageSet)
            assertTrue(initialContent.contains("album title=page_set.name"))

            val updatedContent = "CUSTOM_TEMPLATE_RENDER"
            val saved = useCase.saveTemplateContent(page, pageSet, updatedContent)
            assertTrue(saved)

            val reloaded = useCase.loadTemplateContent(page, pageSet)
            assertEquals(updatedContent, reloaded)
        }

    @Test
    fun testLaunchExternalEditor_returnsPathAndLaunches() =
        runTest {
            settingsRepository.updateTemplatesLocation(tempDir.absolutePath)
            val pageSet = PageSetModel(id = "ps1", name = "Test PS")
            val page = PageModel(id = "p1", pageSetId = "ps1", sequence = 1, name = "Page 1")

            val (launched, fullPath) = useCase.launchExternalEditor(page, pageSet)
            assertTrue(launched)
            assertTrue(fullPath.endsWith(BuiltInTemplates.DEFAULT_TEMPLATE_NAME))
        }
}
