package org.edranor.omnix.feature.settings.presentation

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolsManager

class CustomToolsViewModel(
    private val manager: CustomToolsManager
) : ViewModel() {
    
    private val _tools = MutableStateFlow<List<CustomTool>>(emptyList())
    val tools: StateFlow<List<CustomTool>> = _tools.asStateFlow()

    init {
        loadTools()
    }

    private fun loadTools() {
        _tools.value = manager.getTools()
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
