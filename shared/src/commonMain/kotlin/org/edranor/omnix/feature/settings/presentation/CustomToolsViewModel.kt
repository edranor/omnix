package org.edranor.omnix.feature.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolsManager

/**
 * UI state for the custom tools configuration panel.
 *
 * @property tools Active list of configured external tools.
 */
data class CustomToolsViewState(
    val tools: List<CustomTool> = emptyList(),
)

/**
 * User intents for adding, modifying, or removing external custom tools.
 */
sealed interface CustomToolsIntent {
    data class AddTool(val tool: CustomTool) : CustomToolsIntent

    data class UpdateTool(val tool: CustomTool) : CustomToolsIntent

    data class RemoveTool(val id: String) : CustomToolsIntent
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
 */
class CustomToolsViewModel(
    private val manager: CustomToolsManager,
) : ViewModel() {
    private val _state = MutableStateFlow(CustomToolsViewState())
    val state: StateFlow<CustomToolsViewState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            manager.tools.collect { tools ->
                _state.update { reduce(it, CustomToolsAction.ToolsLoaded(tools)) }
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
