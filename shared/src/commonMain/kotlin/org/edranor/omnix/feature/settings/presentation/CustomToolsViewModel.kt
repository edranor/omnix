package org.edranor.omnix.feature.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.core.domain.tools.BuiltInPluginDefinition
import org.edranor.omnix.core.domain.tools.BundledPluginsManager
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolType
import org.edranor.omnix.core.domain.tools.CustomToolsManager

/**
 * UI state for the custom tools configuration panel.
 *
 * @property tools Active list of configured external tools.
 * @property availableBuiltInPlugins Available core plugins bundled in Compose resources.
 * @property extractionMessage User feedback message after plugin extraction or restore.
 */
data class CustomToolsViewState(
    val tools: List<CustomTool> = emptyList(),
    val availableBuiltInPlugins: List<BuiltInPluginDefinition> = emptyList(),
    val extractionMessage: String? = null,
)

/**
 * User intents for adding, modifying, or removing external custom tools.
 */
sealed interface CustomToolsIntent {
    /** Intent to add a new custom tool. */
    data class AddTool(val tool: CustomTool) : CustomToolsIntent

    /** Intent to update an existing custom tool. */
    data class UpdateTool(val tool: CustomTool) : CustomToolsIntent

    /** Intent to remove a custom tool by identifier. */
    data class RemoveTool(val id: String) : CustomToolsIntent

    /** Intent to install a built-in plugin definition. */
    data class InstallBuiltInPlugin(val plugin: BuiltInPluginDefinition) : CustomToolsIntent

    /** Intent to extract bundled plugins, optionally overwriting existing files. */
    data class ExtractPlugins(val overwrite: Boolean = false) : CustomToolsIntent

    /** Intent to clear the current plugin extraction notification message. */
    data object ClearExtractionMessage : CustomToolsIntent
}

/**
 * Internal actions representing data updates for the custom tools panel.
 */
sealed interface CustomToolsAction {
    data class ToolsLoaded(val tools: List<CustomTool>) : CustomToolsAction
}

/**
 * ViewModel managing custom tool configurations and external tool launches.
 *
 * @param manager Domain manager handling custom tool persistence and execution.
 * @param bundledPluginsManager Optional manager for extracting and configuring built-in plugins.
 */
class CustomToolsViewModel(
    private val manager: CustomToolsManager,
    private val bundledPluginsManager: BundledPluginsManager? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(CustomToolsViewState())
    val state: StateFlow<CustomToolsViewState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            manager.tools.collect { tools ->
                _state.update { reduce(it, CustomToolsAction.ToolsLoaded(tools)) }
            }
        }

        bundledPluginsManager?.let { bundled ->
            viewModelScope.launch {
                val available = bundled.getAvailablePlugins()
                _state.update { it.copy(availableBuiltInPlugins = available) }
                // Automatically ensure plugins are extracted to disk on launch if missing
                bundled.extractPlugins(overwrite = false)
            }
        }
    }

    /**
     * Dispatches user intents to add, modify, or delete custom tools.
     *
     * @param intent The [CustomToolsIntent] to perform.
     */
    fun processIntent(intent: CustomToolsIntent) {
        when (intent) {
            is CustomToolsIntent.AddTool -> manager.addTool(intent.tool)
            is CustomToolsIntent.UpdateTool -> manager.updateTool(intent.tool)
            is CustomToolsIntent.RemoveTool -> manager.removeTool(intent.id)
            is CustomToolsIntent.InstallBuiltInPlugin -> {
                val tool =
                    bundledPluginsManager?.createCustomTool(intent.plugin)
                        ?: CustomTool(
                            id = intent.plugin.id,
                            name = intent.plugin.name,
                            type = CustomToolType.LOCAL_PLUGIN,
                            path = intent.plugin.executable,
                            arguments = intent.plugin.arguments,
                            showInRowMenu = intent.plugin.showInRowMenu,
                            showInTableContext = intent.plugin.showInTableContext,
                            showInDetailContext = intent.plugin.showInDetailContext,
                            hook = intent.plugin.hook,
                        )
                manager.addTool(tool)
            }
            is CustomToolsIntent.ExtractPlugins -> {
                viewModelScope.launch {
                    val count = bundledPluginsManager?.extractPlugins(intent.overwrite) ?: 0
                    val msg =
                        if (intent.overwrite) {
                            "Restored $count plugin file(s) to factory defaults."
                        } else {
                            "Extracted $count missing plugin file(s) to plugins directory."
                        }
                    _state.update { it.copy(extractionMessage = msg) }
                }
            }
            is CustomToolsIntent.ClearExtractionMessage -> {
                _state.update { it.copy(extractionMessage = null) }
            }
        }
    }

    private fun reduce(
        state: CustomToolsViewState,
        action: CustomToolsAction,
    ): CustomToolsViewState {
        return when (action) {
            is CustomToolsAction.ToolsLoaded -> state.copy(tools = action.tools)
        }
    }
}
