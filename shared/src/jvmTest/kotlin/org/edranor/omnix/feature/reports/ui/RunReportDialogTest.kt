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

package org.edranor.omnix.feature.reports.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class RunReportDialogTest {
    @Test
    fun `formats in-memory output unchanged`() {
        assertEquals("In-memory output", formatDisplayReportPath("In-memory output"))
        assertEquals("", formatDisplayReportPath(""))
    }

    @Test
    fun `formats iOS sandbox documents path to user-friendly Omnix prefix`() {
        val iosSandboxPath = "/var/mobile/Containers/Data/Application/12345678-ABCD-1234-ABCD-1234567890AB/Documents/Data/Generated/wantlist.json"
        assertEquals("Omnix/Data/Generated/wantlist.json", formatDisplayReportPath(iosSandboxPath))

        val iosSandboxPrivatePath = "/private/var/mobile/Containers/Data/Application/UUID/Documents/Reports/report.pdf"
        assertEquals("Omnix/Reports/report.pdf", formatDisplayReportPath(iosSandboxPrivatePath))

        val documentsOnly = "/var/mobile/Containers/Data/Application/UUID/Documents"
        assertEquals("Omnix", formatDisplayReportPath(documentsOnly))

        val documentsSlash = "/var/mobile/Containers/Data/Application/UUID/Documents/"
        assertEquals("Omnix", formatDisplayReportPath(documentsSlash))
    }

    @Test
    fun `leaves standard filesystem paths intact if not inside Documents container`() {
        val desktopPath = "/Users/robert/Desktop/wantlist.json"
        assertEquals("/Users/robert/Desktop/wantlist.json", formatDisplayReportPath(desktopPath))
    }
}
