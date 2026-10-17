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
import kotlin.test.assertFalse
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
    fun testListTemplates_includesDefaultTemplateWhenDiskIsEmpty() =
        runTest {
            settingsRepository.updateTemplatesLocation(tempDir.absolutePath)
            val list = useCase.listTemplates()
            assertTrue(list.contains(BuiltInTemplates.DEFAULT_TEMPLATE_NAME))
        }

    @Test
    fun testTemplateOperations_loadAndSave() =
        runTest {
            settingsRepository.updateTemplatesLocation(tempDir.absolutePath)

            val pageSet = PageSetModel(id = "ps1", name = "Test PS")
            val page = PageModel(id = "p1", pageSetId = "ps1", sequence = 1, name = "Page 1")

            val defaultFile = File(tempDir, BuiltInTemplates.DEFAULT_TEMPLATE_NAME)
            assertFalse(defaultFile.exists(), "default.omnix should not be created on disk when loading initial content")

            val initialContent = useCase.loadTemplateContent(page, pageSet)
            assertTrue(initialContent.contains("album title=page_set.name"))
            assertFalse(defaultFile.exists(), "default.omnix should still not exist on disk after reading internal template")

            val updatedContent = "CUSTOM_TEMPLATE_RENDER"
            val saved = useCase.saveTemplateContent(page, pageSet, updatedContent)
            assertTrue(saved)
            assertFalse(defaultFile.exists(), "default.omnix must NEVER be created on disk")
            val copyFile = File(tempDir, "default-copy-1.omnix")
            assertTrue(copyFile.exists(), "default-copy-1.omnix should be created on disk after saving default template")
            assertEquals(updatedContent, copyFile.readText())

            // Saving a custom template writes directly to that custom template file
            val customPage = page.copy(templateFilename = "custom.omnix")
            val customSaved = useCase.saveTemplateContent(customPage, pageSet, "CUSTOM_CONTENT")
            assertTrue(customSaved)
            val customFile = File(tempDir, "custom.omnix")
            assertTrue(customFile.exists())
            assertEquals("CUSTOM_CONTENT", useCase.loadTemplateContent(customPage, pageSet))
        }

    @Test
    fun testLaunchExternalEditor_createsOnDemandAndLaunches() =
        runTest {
            settingsRepository.updateTemplatesLocation(tempDir.absolutePath)
            val pageSet = PageSetModel(id = "ps1", name = "Test PS")
            val page = PageModel(id = "p1", pageSetId = "ps1", sequence = 1, name = "Page 1")

            val defaultFile = File(tempDir, BuiltInTemplates.DEFAULT_TEMPLATE_NAME)
            assertFalse(defaultFile.exists(), "default.omnix should not exist initially")

            val (launched, fullPath) = useCase.launchExternalEditor(page, pageSet)
            assertTrue(launched)
            assertTrue(fullPath.endsWith("default-copy-1.omnix"))
            assertFalse(defaultFile.exists(), "default.omnix must never be written to disk on launch")
            val copy1 = File(tempDir, "default-copy-1.omnix")
            assertTrue(copy1.exists(), "default-copy-1.omnix should be written to disk on demand before editor launch")
        }

    @Test
    fun testGetNextCopyFilename_incrementsAndStripsExistingCopySuffixes() {
        val dir = tempDir.absolutePath
        assertEquals("default-copy-1.omnix", useCase.getNextCopyFilename(dir, "default.omnix"))

        File(tempDir, "default-copy-1.omnix").writeText("content")
        assertEquals("default-copy-2.omnix", useCase.getNextCopyFilename(dir, "default.omnix"))
        assertEquals("default-copy-2.omnix", useCase.getNextCopyFilename(dir, "default-copy-1.omnix"))
    }
}
