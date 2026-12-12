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

package org.edranor.omnix.feature.settings.ui

import org.edranor.omnix.core.domain.tools.ToolHook
import kotlin.test.Test
import kotlin.test.assertEquals

class CustomToolsSettingsPanelTest {
    @Test
    fun resolveStandalonePluginDefaultDir_usesCompsDownloadsOnlyForOmcExtractorsAndTrimsBlank() {
        assertEquals(
            "/home/user/Downloads",
            resolveStandalonePluginDefaultDir(
                hook = ToolHook.OMC_EXTRACTOR,
                defaultDir = "/data/imports",
                compsDownloadsDir = " /home/user/Downloads ",
            ),
        )
        assertEquals(
            "/data/imports",
            resolveStandalonePluginDefaultDir(
                hook = ToolHook.OMC_EXTRACTOR,
                defaultDir = " /data/imports ",
                compsDownloadsDir = "   ",
            ),
        )
        assertEquals(
            "/data/imports",
            resolveStandalonePluginDefaultDir(
                hook = ToolHook.MANUAL,
                defaultDir = "/data/imports",
                compsDownloadsDir = "/home/user/Downloads",
            ),
        )
    }
}
