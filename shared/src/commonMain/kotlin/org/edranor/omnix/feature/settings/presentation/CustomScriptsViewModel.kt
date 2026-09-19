package org.edranor.omnix.feature.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.settings.domain.CustomScriptModel
import org.edranor.omnix.importer.CustomScriptRepository

/**
 * UI state representing the list of user-configured custom JavaScript import scripts.
 *
 * @property scripts The collection of active custom scripts.
 */
data class CustomScriptsViewState(
    val scripts: List<CustomScriptModel> = emptyList(),
)

/**
 * User intents and operations supported by the custom scripts management panel.
 */
sealed interface CustomScriptsIntent {
    data class AddScript(val name: String, val content: String) : CustomScriptsIntent

    data class UpdateScript(val id: Long, val name: String, val content: String) : CustomScriptsIntent

    data class RemoveScript(val id: Long) : CustomScriptsIntent

    object LoadScripts : CustomScriptsIntent
}

/**
 * ViewModel managing the lifecycle, retrieval, and modification of custom JavaScript import scripts.
 *
 * @param repository Persistence repository for user scripts.
 */
class CustomScriptsViewModel(
    private val repository: CustomScriptRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(CustomScriptsViewState())
    val state: StateFlow<CustomScriptsViewState> = _state.asStateFlow()

    init {
        loadScripts()
    }

    private fun loadScripts() {
        viewModelScope.launch {
            val scripts = repository.getAllScripts()
            _state.update { it.copy(scripts = scripts) }
        }
    }

    /**
     * Processes user intents targeting custom script CRUD operations.
     *
     * @param intent The [CustomScriptsIntent] to execute.
     */
    fun processIntent(intent: CustomScriptsIntent) {
        when (intent) {
            is CustomScriptsIntent.AddScript -> {
                repository.addScript(intent.name, intent.content)
                loadScripts()
            }
            is CustomScriptsIntent.UpdateScript -> {
                repository.updateScript(intent.id, intent.name, intent.content)
                loadScripts()
            }
            is CustomScriptsIntent.RemoveScript -> {
                repository.deleteScript(intent.id)
                loadScripts()
            }
            CustomScriptsIntent.LoadScripts -> loadScripts()
        }
    }
}
