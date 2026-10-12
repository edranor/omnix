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

/**
 * Builds the standalone responsive HTML5/CSS/JavaScript mobile camera capture page
 * served by [JvmEmbeddedApiServer] at `/camera`.
 *
 * The page template is loaded from `composeResources/files/web/camera.html`.
 * Uses native HTML file capture (accept="image" with capture="environment") which operates
 * 100% reliably over local HTTP without requiring SSL certificates or WebRTC handshake.
 */
internal object CameraWebPage {
    private val templateHtml: String by lazy {
        loadTemplate()
    }

    private fun loadTemplate(): String {
        val resourcePath = "composeResources/omnix.shared.generated.resources/files/web/camera.html"
        val stream =
            CameraWebPage::class.java.classLoader.getResourceAsStream(resourcePath)
                ?: CameraWebPage::class.java.getResourceAsStream("/$resourcePath")
                ?: error("Camera web page template could not be loaded from classpath: $resourcePath")
        return stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    fun generateHtml(
        initialItemId: String,
        initialMode: String = "clip",
    ): String {
        val sanitizedItemId = initialItemId.replace("\"", "\\\"").replace("<", "").replace(">", "")
        val sanitizedMode = initialMode.replace("\"", "\\\"").replace("<", "").replace(">", "")
        return templateHtml
            .replace("{{TARGET_ITEM_ID}}", sanitizedItemId)
            .replace("{{CURRENT_MODE}}", sanitizedMode)
    }
}
