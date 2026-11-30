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

import kotlin.test.Test
import kotlin.test.assertEquals

class CommandLineUtilsTest {
    @Test
    fun testEmptyAndBlankInput() {
        assertEquals(emptyList(), tokenizeCommandLine(""))
        assertEquals(emptyList(), tokenizeCommandLine("   "))
        assertEquals(emptyList(), tokenizeCommandLine("\t\n  "))
    }

    @Test
    fun testSimpleUnquotedArguments() {
        assertEquals(
            listOf("python3", "script.py", "--verbose"),
            tokenizeCommandLine("python3 script.py --verbose"),
        )
    }

    @Test
    fun testMultipleConsecutiveSpaces() {
        assertEquals(
            listOf("arg1", "arg2", "arg3"),
            tokenizeCommandLine("  arg1   arg2 \t arg3  "),
        )
    }

    @Test
    fun testDoubleQuotedArgumentsWithSpaces() {
        assertEquals(
            listOf("--dir", "My Collection", "--name", "Omnix App"),
            tokenizeCommandLine("--dir \"My Collection\" --name \"Omnix App\""),
        )
    }

    @Test
    fun testSingleQuotedArgumentsWithSpaces() {
        assertEquals(
            listOf("--dir", "My Collection", "--format", "json"),
            tokenizeCommandLine("--dir 'My Collection' --format 'json'"),
        )
    }

    @Test
    fun testMixedQuotes() {
        assertEquals(
            listOf("cmd", "hello 'world'", "nested \"quotes\""),
            tokenizeCommandLine("cmd \"hello 'world'\" 'nested \"quotes\"'"),
        )
    }

    @Test
    fun testEscapedQuotesInsideDoubleQuotes() {
        assertEquals(
            listOf("--message", "He said \"Hello\""),
            tokenizeCommandLine("--message \"He said \\\"Hello\\\"\""),
        )
    }

    @Test
    fun testEscapedSpacesOutsideQuotes() {
        assertEquals(
            listOf("escaped space", "normal"),
            tokenizeCommandLine("escaped\\ space normal"),
        )
    }

    @Test
    fun testEmptyQuotedArguments() {
        assertEquals(
            listOf("--empty", ""),
            tokenizeCommandLine("--empty \"\""),
        )
        assertEquals(
            listOf("--empty", ""),
            tokenizeCommandLine("--empty ''"),
        )
    }

    @Test
    fun testJoinedOptionAndQuotedValue() {
        assertEquals(
            listOf("--path=/home/user/my folder/test"),
            tokenizeCommandLine("--path=\"/home/user/my folder/test\""),
        )
    }

    @Test
    fun testQuotedSpaces() {
        assertEquals(
            listOf("--dir", "   "),
            tokenizeCommandLine("--dir \"   \""),
        )
    }

    @Test
    fun testMultipleEmptyQuotes() {
        assertEquals(
            listOf("", ""),
            tokenizeCommandLine("\"\" \"\""),
        )
    }

    @Test
    fun testUnclosedQuotesGracefulHandling() {
        assertEquals(
            listOf("cmd", "unclosed"),
            tokenizeCommandLine("cmd \"unclosed"),
        )
    }

    @Test
    fun testWindowsPathInDoubleQuotes() {
        assertEquals(
            listOf("plugin.py", "--path", "C:\\Users\\Omnix\\Data"),
            tokenizeCommandLine("plugin.py --path \"C:\\Users\\Omnix\\Data\""),
        )
    }
}
