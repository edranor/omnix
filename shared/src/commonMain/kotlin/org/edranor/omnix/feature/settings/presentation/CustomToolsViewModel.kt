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

data class CustomToolsViewState(
    val tools: List<CustomTool> = emptyList(),
)

sealed interface CustomToolsIntent {
    data class AddTool(val tool: CustomTool) : CustomToolsIntent

    data class UpdateTool(val tool: CustomTool) : CustomToolsIntent

    data class RemoveTool(val id: String) : CustomToolsIntent
}

sealed interface CustomToolsAction {
    data class ToolsLoaded(val tools: List<CustomTool>) : CustomToolsAction
}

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
