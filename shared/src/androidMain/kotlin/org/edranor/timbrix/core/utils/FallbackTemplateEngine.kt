package org.edranor.timbrix.core.utils

class FallbackTemplateEngine : TemplateEngine {
    override fun render(
        templateContent: String,
        context: Map<String, Any?>,
    ): String {
        return templateContent // Just return as is on mobile (or implement basic replace)
    }
}
