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

package org.edranor.omnix.feature.valuation.presentation

import org.edranor.omnix.feature.valuation.ui.suggestOmcOutputPath
import kotlin.test.Test
import kotlin.test.assertEquals

class OmcExtractorRunnerTest {
    @Test
    fun testExtractJsonObjectPayload_stripsLeadingWarnings() {
        val raw = "Warning: font substitution\n{\"status\":\"ok\",\"omc_json\":\"{}\",\"warnings\":[]}\n"
        assertEquals("""{"status":"ok","omc_json":"{}","warnings":[]}""", extractJsonObjectPayload(raw))
    }

    @Test
    fun testSuggestOmcOutputPath_stripsCatalogueSuffixAndKeepsDir() {
        assertEquals(
            "/home/user/UPA103/UPA103.omc.json",
            suggestOmcOutputPath("/home/user/UPA103/UPA103-Catalogue.pdf"),
        )
        assertEquals(
            "auction104.omc.json",
            suggestOmcOutputPath("auction104.PDF"),
        )
    }
}
