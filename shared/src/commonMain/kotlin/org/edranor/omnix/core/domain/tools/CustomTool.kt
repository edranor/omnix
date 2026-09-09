package org.edranor.omnix.core.domain.tools

import kotlinx.serialization.Serializable
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@Serializable
enum class CustomToolType {
    LOCAL_APP,
    WEB_URL,
    LOCAL_PLUGIN,
}

@Serializable
data class CustomTool(
    val id: String,
    val name: String,
    val type: CustomToolType,
    val path: String,
    val arguments: String,
    val showInRowMenu: Boolean = true,
) {
    companion object {
        @OptIn(ExperimentalUuidApi::class)
        fun createNew(): CustomTool {
            return CustomTool(
                id = Uuid.random().toString(),
                name = "New Tool",
                type = CustomToolType.WEB_URL,
                path = "https://www.google.com/search",
                arguments = "?q={title}",
                showInRowMenu = true,
            )
        }
    }
}

@Serializable
data class PluginResponse(
    val success: Boolean? = null,
    val action: String? = null,
    val updates: Map<String, String>? = null,
    val bulkUpdates: Map<String, Map<String, String>>? = null,
    val displayMessage: String? = null,
    val errorMessage: String? = null,
)
