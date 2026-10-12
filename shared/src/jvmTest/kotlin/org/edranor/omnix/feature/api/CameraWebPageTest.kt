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

package org.edranor.omnix.feature.api

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CameraWebPageTest {
    @Test
    fun testGenerateHtmlLoadsFromTemplateAndSubstitutesVariables() {
        val html =
            CameraWebPage.generateHtml(
                initialItemId = "item-12345",
                initialMode = "identify",
            )

        assertTrue(html.isNotEmpty())
        assertTrue(html.contains("<!DOCTYPE html>"))
        assertTrue(html.contains("Omnix Mobile Camera"))
        assertTrue(html.contains("""let targetItemId = "item-12345";"""))
        assertTrue(html.contains("""const currentMode = urlParams.get('mode') || "identify";"""))

        // Ensure no unreplaced placeholders remain
        assertFalse(html.contains("{{TARGET_ITEM_ID}}"))
        assertFalse(html.contains("{{CURRENT_MODE}}"))
    }

    @Test
    fun testGenerateHtmlSanitizesInputValues() {
        val maliciousId = """item"<script>alert(1)</script>"""
        val maliciousMode = """mode">"""
        val html = CameraWebPage.generateHtml(maliciousId, maliciousMode)

        assertFalse(html.contains("<script>alert(1)</script>"))
        assertTrue(html.contains("""item\"scriptalert(1)/script"""))
    }
}
