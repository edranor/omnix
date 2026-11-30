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

import org.junit.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProcessRegistryTest {
    @Test
    fun testRegisterAndTerminateAll() {
        val isWindows = System.getProperty("os.name").lowercase().contains("windows")
        val command =
            if (isWindows) {
                listOf("ping", "-n", "60", "127.0.0.1")
            } else {
                listOf("sleep", "60")
            }

        val process = ProcessBuilder(command).start()
        ProcessRegistry.register(process)

        assertTrue(process.isAlive, "Spawned process should be alive")
        assertTrue(
            ProcessRegistry.getActiveProcesses().contains(process),
            "Process should be registered in ProcessRegistry",
        )

        ProcessRegistry.terminateAll(gracePeriodMs = 500L)

        assertFalse(process.isAlive, "Process should be terminated after terminateAll")
        assertFalse(
            ProcessRegistry.getActiveProcesses().contains(process),
            "Terminated process should not be in active set",
        )
    }

    @Test
    fun testAutoUnregisterOnNaturalExit() {
        val isWindows = System.getProperty("os.name").lowercase().contains("windows")
        val command =
            if (isWindows) {
                listOf("cmd.exe", "/c", "echo done")
            } else {
                listOf("echo", "done")
            }

        val process = ProcessBuilder(command).start()
        ProcessRegistry.register(process)
        process.waitFor()

        Thread.sleep(100)

        assertFalse(
            ProcessRegistry.getActiveProcesses().contains(process),
            "Completed process should auto-unregister",
        )
    }
}
