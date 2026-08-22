package org.edranor.omnix.core.domain.tools

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.data.repository.SettingsRepository

class CustomToolsManager(
    private val settingsRepository: SettingsRepository,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    private val _tools = MutableStateFlow<List<CustomTool>>(emptyList())
    val tools: StateFlow<List<CustomTool>> = _tools.asStateFlow()

    init {
        _tools.value = getToolsInternal()
    }

    private fun getToolsInternal(): List<CustomTool> {
        val jsonString = settingsRepository.getSetting("custom_tools_json", "[]")
        return try {
            json.decodeFromString<List<CustomTool>>(jsonString)
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun getTools(): List<CustomTool> {
        return _tools.value
    }

    fun saveTools(tools: List<CustomTool>) {
        val jsonString = json.encodeToString(tools)
        settingsRepository.upsertSetting("custom_tools_json", jsonString)
        _tools.value = tools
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
