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

package org.edranor.omnix

import java.io.File
import java.io.IOException
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppOrchestratorDirectorySelectionTest {
    @Test
    fun closingFirstNativePickerReturnsNullWithoutCallingNextNativeOrSwingFallback() {
        var secondPickerCalled = false
        var swingFallbackCalled = false

        val selected =
            selectDirectoryWithNativeFallback(
                nativePickers =
                    listOf(
                        {
                            pickDirectoryWithCommand(
                                command = listOf("zenity", "--file-selection", "--directory"),
                                runCommand = { ProcessCommandResult(exitCode = 1, output = "") },
                                directoryExists = { true },
                            )
                        },
                        {
                            secondPickerCalled = true
                            NativeDirectoryPickResult.Selected("/should/not/run")
                        },
                    ),
                fallbackPicker = {
                    swingFallbackCalled = true
                    "/swing/fallback"
                },
            )

        assertNull(selected)
        assertFalse(secondPickerCalled, "Second native picker should not run after user cancels first picker")
        assertFalse(swingFallbackCalled, "Swing JFileChooser fallback should not open after user cancels native picker")
    }

    @Test
    fun unavailableFirstNativePickerFallsThroughToSecondAndRespectsCancel() {
        var swingFallbackCalled = false

        val selected =
            selectDirectoryWithNativeFallback(
                nativePickers =
                    listOf(
                        {
                            pickDirectoryWithCommand(
                                command = listOf("zenity", "--file-selection", "--directory"),
                                runCommand = { throw IOException("zenity: not found") },
                                directoryExists = { true },
                            )
                        },
                        {
                            pickDirectoryWithCommand(
                                command = listOf("kdialog", "--getexistingdirectory"),
                                runCommand = { ProcessCommandResult(exitCode = 1, output = "") },
                                directoryExists = { true },
                            )
                        },
                    ),
                fallbackPicker = {
                    swingFallbackCalled = true
                    "/swing/fallback"
                },
            )

        assertNull(selected)
        assertFalse(swingFallbackCalled, "Swing JFileChooser fallback should not open after user cancels kdialog")
    }

    @Test
    fun fallsBackToSwingOnlyWhenAllNativePickersAreUnavailable() {
        var swingFallbackCalled = false

        val selected =
            selectDirectoryWithNativeFallback(
                nativePickers =
                    listOf(
                        {
                            pickDirectoryWithCommand(
                                command = listOf("zenity", "--file-selection", "--directory"),
                                runCommand = { throw IOException("zenity: not found") },
                            )
                        },
                        {
                            pickDirectoryWithCommand(
                                command = listOf("kdialog", "--getexistingdirectory"),
                                runCommand = { throw IOException("kdialog: not found") },
                            )
                        },
                    ),
                fallbackPicker = {
                    swingFallbackCalled = true
                    "/chosen/via/swing"
                },
            )

        assertTrue(swingFallbackCalled)
        assertEquals("/chosen/via/swing", selected)
    }

    @Test
    fun returnsSelectedDirectoryFromNativePickerWithoutFallback() {
        var swingFallbackCalled = false

        val selected =
            selectDirectoryWithNativeFallback(
                nativePickers =
                    listOf(
                        {
                            pickDirectoryWithCommand(
                                command = listOf("zenity", "--file-selection", "--directory"),
                                runCommand = { ProcessCommandResult(exitCode = 0, output = "/tmp/backups\n") },
                                directoryExists = { it == "/tmp/backups" },
                            )
                        },
                    ),
                fallbackPicker = {
                    swingFallbackCalled = true
                    "/swing/fallback"
                },
            )

        assertEquals("/tmp/backups", selected)
        assertFalse(swingFallbackCalled)
    }

    @Test
    fun relativeDefaultPathResolvesAgainstHomeDirNotWorkingDir() {
        val fakeHome = Files.createTempDirectory("omnix_home_test").toFile()
        try {
            val databasesDir = File(fakeHome, "Documents/Omnix/Data/Databases").apply { mkdirs() }

            val resolved = resolveInitialDirectory("Documents/Omnix/Data/Databases", fakeHome.absolutePath)

            assertEquals(databasesDir.absolutePath, resolved)
        } finally {
            fakeHome.deleteRecursively()
        }
    }

    @Test
    fun missingNestedDefaultPathWalksUpToDeepestExistingDirectory() {
        val fakeHome = Files.createTempDirectory("omnix_home_missing_test").toFile()
        try {
            val documentsDir = File(fakeHome, "Documents").apply { mkdirs() }

            val resolved = resolveInitialDirectory("Documents/Omnix/Data/Databases", fakeHome.absolutePath)

            assertEquals(documentsDir.absolutePath, resolved)
        } finally {
            fakeHome.deleteRecursively()
        }
    }

    @Test
    fun missingAbsolutePathFallsBackToHomeDirInsteadOfNonExistentPath() {
        val fakeHome = Files.createTempDirectory("omnix_home_fallback_test").toFile()
        try {
            val resolved = resolveInitialDirectory("/definitely_nonexistent_omnix_root/a/b", fakeHome.absolutePath)

            assertEquals(fakeHome.absolutePath, resolved)
        } finally {
            fakeHome.deleteRecursively()
        }
    }
}
