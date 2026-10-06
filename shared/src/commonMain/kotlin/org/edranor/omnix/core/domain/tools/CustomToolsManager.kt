package org.edranor.omnix.core.domain.tools

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.domain.repository.SettingsRepository

/**
 * Manages loading, persisting, and mutating user-defined [CustomTool] definitions stored in application settings.
 *
 * @param settingsRepository Repository for retrieving and persisting serialized tool preferences.
 * @param json JSON serializer instance.
 */
class CustomToolsManager(
    private val settingsRepository: SettingsRepository,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    private val _tools = MutableStateFlow<List<CustomTool>>(emptyList())

    /**
     * An observable [StateFlow] emitting the current list of configured tools.
     */
    val tools: StateFlow<List<CustomTool>> = _tools.asStateFlow()

    init {
        _tools.value = getToolsInternal()
    }

    private fun getToolsInternal(): List<CustomTool> {
        val jsonString = settingsRepository.getSetting("custom_tools_json", "[]")
        val list =
            try {
                json.decodeFromString<List<CustomTool>>(jsonString)
            } catch (_: Exception) {
                emptyList()
            }

        val migratedKey = "custom_tools_capture_image_row_menu_migrated"
        if (list.isNotEmpty() && settingsRepository.getSetting(migratedKey, "false") != "true") {
            var changed = false
            val updated =
                list.map { tool ->
                    if ((tool.id == "builtin_mobile_bridge" || tool.arguments.contains("capture_image.py")) && tool.showInRowMenu) {
                        changed = true
                        tool.copy(showInRowMenu = false)
                    } else {
                        tool
                    }
                }
            if (changed) {
                saveTools(updated)
            }
            settingsRepository.upsertSetting(migratedKey, "true")
            return updated
        }

        val contextMigratedKey = "custom_tools_visibility_contexts_migrated_v1"
        if (list.isNotEmpty() && settingsRepository.getSetting(contextMigratedKey, "false") != "true") {
            var changed = false
            val updated =
                list.map { tool ->
                    if (tool.id == "builtin_mobile_bridge" || tool.arguments.contains("capture_image.py")) {
                        changed = true
                        tool.copy(showInRowMenu = false, showInTableContext = true, showInDetailContext = false)
                    } else if (tool.id == "builtin_image_indexer") {
                        changed = true
                        tool.copy(showInRowMenu = false, showInTableContext = false, showInDetailContext = false)
                    } else if (tool.id in
                        listOf(
                            "builtin_british_penny_fix",
                            "builtin_pre_decimal_converter",
                            "builtin_image_search",
                            "builtin_gemini_search",
                            "builtin_sample_plugin",
                        )
                    ) {
                        changed = true
                        tool.copy(showInTableContext = true)
                    } else {
                        tool
                    }
                }
            if (changed) {
                saveTools(updated)
            }
            settingsRepository.upsertSetting(contextMigratedKey, "true")
            return updated
        }
        return list
    }

    /**
     * Returns the current snapshot list of configured tools.
     *
     * @return List of [CustomTool] instances currently loaded.
     */
    fun getTools(): List<CustomTool> {
        return _tools.value
    }

    /**
     * Persists the given list of tools into application settings and updates state.
     *
     * @param tools The list of tools to save.
     */
    fun saveTools(tools: List<CustomTool>) {
        val jsonString = json.encodeToString(tools)
        settingsRepository.upsertSetting("custom_tools_json", jsonString)
        _tools.value = tools
    }

    /**
     * Appends a new tool to the existing configuration and persists the change.
     *
     * @param tool The [CustomTool] to add.
     */
    fun addTool(tool: CustomTool) {
        val current = getTools().toMutableList()
        current.add(tool)
        saveTools(current)
    }

    /**
     * Updates an existing tool definition matching by its unique identifier.
     *
     * @param tool The updated [CustomTool] definition.
     */
    fun updateTool(tool: CustomTool) {
        val current = getTools().toMutableList()
        val index = current.indexOfFirst { it.id == tool.id }
        if (index != -1) {
            current[index] = tool
            saveTools(current)
        }
    }

    /**
     * Removes a tool definition matching the given unique identifier.
     *
     * @param id Unique identifier of the tool to remove.
     */
    fun removeTool(id: String) {
        val current = getTools().toMutableList()
        current.removeAll { it.id == id }
        saveTools(current)
    }
}
