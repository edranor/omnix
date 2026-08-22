package org.edranor.omnix.core.domain.tools

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.data.repository.SettingsRepository

class CustomToolsManager(
    private val settingsRepository: SettingsRepository,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    fun getTools(): List<CustomTool> {
        val jsonString = settingsRepository.getSetting("custom_tools_json", "[]")
        return try {
            json.decodeFromString<List<CustomTool>>(jsonString)
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveTools(tools: List<CustomTool>) {
        val jsonString = json.encodeToString(tools)
        settingsRepository.upsertSetting("custom_tools_json", jsonString)
    }

    fun addTool(tool: CustomTool) {
        val current = getTools().toMutableList()
        current.add(tool)
        saveTools(current)
    }

    fun updateTool(tool: CustomTool) {
        val current = getTools().toMutableList()
        val index = current.indexOfFirst { it.id == tool.id }
        if (index != -1) {
            current[index] = tool
            saveTools(current)
        }
    }

    fun removeTool(id: String) {
        val current = getTools().toMutableList()
        current.removeAll { it.id == id }
        saveTools(current)
    }
}
