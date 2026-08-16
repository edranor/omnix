package org.edranor.timbrix.core.utils

/**
 * Multiplatform template engine interface.
 * Implemented on JVM using Pebble.
 */
interface TemplateEngine {
    fun render(
        templateContent: String,
        context: Map<String, Any?>,
    ): String
}
