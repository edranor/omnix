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

package org.edranor.omnix.core.utils

import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DecoupledExternalToolsTest {
    private lateinit var tempDir: File
    private lateinit var fileSystemManager: FileSystemManager
    private lateinit var templateManager: TemplateManager
    private lateinit var processLauncher: PlatformProcessLauncher

    @BeforeTest
    fun setUp() {
        tempDir = File.createTempFile("omnix_test_", "_dir")
        tempDir.delete()
        tempDir.mkdirs()

        val launcher = ExternalToolsLauncher()
        fileSystemManager = DefaultFileSystemManager(launcher)
        templateManager = DefaultTemplateManager(launcher)
        processLauncher = DefaultPlatformProcessLauncher(launcher)
    }

    @AfterTest
    fun tearDown() {
        tempDir.deleteRecursively()
    }

    @Test
    fun testFileSystemManager_readWriteDelete() {
        val filename = "test.txt"
        val content = "Hello Decoupled Filesystem!"

        val writeSuccess = fileSystemManager.writeTextFile(tempDir.absolutePath, filename, content)
        assertTrue(writeSuccess)

        val readContent = fileSystemManager.readTextFile(tempDir.absolutePath, filename)
        assertEquals(content, readContent)

        val deleteSuccess = fileSystemManager.deleteFile(tempDir.absolutePath, filename)
        assertTrue(deleteSuccess)
    }

    @Test
    fun testFileSystemManager_writeBinaryFile() {
        val filename = "test.bin"
        val bytes = byteArrayOf(0x00, 0x01, 0x02, 0xFF.toByte(), 0xFE.toByte())

        val writeSuccess = fileSystemManager.writeBinaryFile(tempDir.absolutePath, filename, bytes)
        assertTrue(writeSuccess)

        val writtenFile = File(tempDir, filename)
        assertTrue(writtenFile.exists())
        val readBytes = writtenFile.readBytes()
        assertTrue(bytes.contentEquals(readBytes))

        val deleteSuccess = fileSystemManager.deleteFile(tempDir.absolutePath, filename)
        assertTrue(deleteSuccess)
    }

    @Test
    fun testFileSystemManager_directories() {
        assertNotNull(fileSystemManager.getImportDir())
        assertNotNull(fileSystemManager.getExportDir())
        assertNotNull(fileSystemManager.getLayoutsDir())
        assertNotNull(fileSystemManager.getReferenceDataDir())
        assertNotNull(fileSystemManager.getDefaultTemplatesDir())
        assertNotNull(fileSystemManager.getDefaultPluginsDir())
        assertNotNull(fileSystemManager.getGeneratedReportsDir())
    }

    @Test
    fun testTemplateManager_createAndResetTemplate() {
        val filename = "custom.jinja"
        val customContent = "CUSTOM TEMPLATE CONTENT"

        val created = templateManager.createTemplate(tempDir.absolutePath, filename, customContent)
        assertTrue(created)

        val readBack = fileSystemManager.readTextFile(tempDir.absolutePath, filename)
        assertEquals(customContent, readBack)

        val defaultCreated = templateManager.ensureDefaultTemplateExists(tempDir.absolutePath)
        assertTrue(defaultCreated)

        val reset = templateManager.resetDefaultTemplate(tempDir.absolutePath)
        assertTrue(reset)
    }

    @Test
    fun testPlatformProcessLauncher_launchUrlInTestEnvironment() {
        val launched = processLauncher.launchUrl("https://example.com")
        assertTrue(launched)
    }

    @Test
    fun testBuiltInTemplates_factoryDefaultNotEmpty() {
        assertEquals("default.omnix", BuiltInTemplates.DEFAULT_TEMPLATE_NAME)
        assertTrue(BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE.contains("album title=page_set.name"))
        assertTrue(BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE.contains("page ...p"))
    }
}
