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

package org.edranor.omnix.util

import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FileReaderTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun testReadFileContentSuccess() {
        val file = tempFolder.newFile("script.js")
        file.writeText("console.log('hello world');")

        val result = FileReader.readFileContent(file.absolutePath)
        assertEquals("console.log('hello world');", result)
    }

    @Test
    fun testReadFileContentWithSurroundingQuotesAndWhitespace() {
        val file = tempFolder.newFile("quoted_script.js")
        file.writeText("function test() { return 42; }")

        val doubleQuoted = "  \"${file.absolutePath}\"  "
        assertEquals("function test() { return 42; }", FileReader.readFileContent(doubleQuoted))

        val singleQuoted = " '${file.absolutePath}' "
        assertEquals("function test() { return 42; }", FileReader.readFileContent(singleQuoted))
    }

    @Test
    fun testReadFileContentTildeExpansion() {
        val userHome = System.getProperty("user.home")
        val testFile = File(userHome, ".omnix_test_reader_${System.currentTimeMillis()}.tmp")
        try {
            testFile.writeText("tilde content")
            val tildePath = "~/" + testFile.name
            val result = FileReader.readFileContent(tildePath)
            assertEquals("tilde content", result)
        } finally {
            if (testFile.exists()) {
                testFile.delete()
            }
        }
    }

    @Test
    fun testReadFileContentNonExistentFile() {
        val nonExistentPath = File(tempFolder.root, "does_not_exist.js").absolutePath
        val result = FileReader.readFileContent(nonExistentPath)
        assertTrue(result.startsWith("Error reading file:"), "Expected error message but got: $result")
    }

    @Test
    fun testReadFileContentEmptyFile() {
        val file = tempFolder.newFile("empty.js")
        val result = FileReader.readFileContent(file.absolutePath)
        assertEquals("", result)
    }
}
