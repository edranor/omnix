package org.edranor.omnix.feature.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolsManager

class CustomToolsViewModel(
    private val manager: CustomToolsManager,
) : ViewModel() {
    private val _tools = MutableStateFlow<List<CustomTool>>(emptyList())
    val tools: StateFlow<List<CustomTool>> = _tools.asStateFlow()

    init {
        viewModelScope.launch {
            manager.tools.collect {
                _tools.value = it
            }
        }
    }

    private fun loadTools() {
        // Handled by init block collection
    }

    fun addTool(tool: CustomTool) {
        manager.addTool(tool)
        loadTools()
    }

    fun updateTool(tool: CustomTool) {
        manager.updateTool(tool)
        loadTools()
    }

    fun removeTool(id: String) {
        manager.removeTool(id)
        loadTools()
    }
}
