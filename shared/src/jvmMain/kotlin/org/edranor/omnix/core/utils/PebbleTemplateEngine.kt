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

import io.pebbletemplates.pebble.PebbleEngine
import io.pebbletemplates.pebble.loader.StringLoader
import java.io.StringWriter

/**
 * Template engine implementation powered by Pebble for JVM/Desktop environments.
 */
class PebbleTemplateEngine : TemplateEngine {
    private val engine =
        PebbleEngine.Builder()
            .loader(StringLoader())
            .strictVariables(false)
            .autoEscaping(false)
            .build()

    /**
     * Renders a Pebble template string using the supplied context attributes.
     *
     * @param templateContent The template source string.
     * @param context Mapping of variable names to their corresponding values.
     * @return The evaluated output string, or an error message if rendering fails.
     */
    override fun render(
        templateContent: String,
        context: Map<String, Any?>,
    ): String {
        return try {
            val compiledTemplate = engine.getTemplate(templateContent)
            val writer = StringWriter()
            compiledTemplate.evaluate(writer, context)
            writer.toString()
        } catch (e: Exception) {
            org.edranor.omnix.core.logging.OmnixLogger.e("PebbleTemplateEngine", "Error rendering template", e)
            "Error rendering template: ${e.message}\n\n$templateContent"
        }
    }
}
