package org.edranor.omnix.core.domain.tools

import kotlinx.serialization.Serializable
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@Serializable
enum class CustomToolType {
    LOCAL_APP,
    WEB_URL,
    LOCAL_PLUGIN
}

@Serializable
data class CustomTool(
    val id: String,
    val name: String,
    val type: CustomToolType,
    val path: String, // Executable path or Base URL
    val arguments: String // e.g. "-i {image_path}" or "?q={catalog_code}"
) {
    companion object {
        @OptIn(ExperimentalUuidApi::class)
        fun createNew(): CustomTool {
            return CustomTool(
                id = Uuid.random().toString(),
                name = "New Tool",
                type = CustomToolType.WEB_URL,
                path = "https://www.google.com/search",
                arguments = "?q={title}"
            )
        }
    }
}

@Serializable
data class PluginResponse(
    val action: String? = null,
    val updates: Map<String, String>? = null,
    val message: String? = null
)
