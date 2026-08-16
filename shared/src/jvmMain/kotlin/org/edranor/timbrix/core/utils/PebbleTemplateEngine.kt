package org.edranor.timbrix.core.utils

import io.pebbletemplates.pebble.PebbleEngine
import io.pebbletemplates.pebble.loader.StringLoader
import java.io.StringWriter

class PebbleTemplateEngine : TemplateEngine {
    private val engine =
        PebbleEngine.Builder()
            .loader(StringLoader())
            .strictVariables(false)
            .build()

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
            e.printStackTrace()
            "Error rendering template: ${e.message}\n\n$templateContent"
        }
    }
}
