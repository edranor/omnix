package org.edranor.omnix.feature.referencedata.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverrides
import org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverridesManager

data class ImportOverridesViewState(
    val availableFiles: List<String> = emptyList(),
    val selectedFile: String? = null,
    val currentOverrides: ReferenceDataOverrides = ReferenceDataOverrides(),
)

class ImportOverridesViewModel : ViewModel() {
    private val manager = ReferenceDataOverridesManager()
    private val launcher = ExternalToolsLauncher()

    private val _state = MutableStateFlow(ImportOverridesViewState())
    val state: StateFlow<ImportOverridesViewState> = _state.asStateFlow()

    sealed interface Action {
        data class SetAvailableFiles(val availableFiles: List<String>) : Action

        data class SetSelectedFile(val selectedFile: String?) : Action

        data class SetCurrentOverrides(val currentOverrides: ReferenceDataOverrides) : Action

        object RefreshFileList : Action

        data class SelectFile(val filename: String) : Action

        data class CreateNewFile(val prefix: String) : Action

        data class UpdateOverrides(val updater: (ReferenceDataOverrides) -> ReferenceDataOverrides) : Action

        object SaveCurrent : Action
    }

    init {
        processIntent(Action.RefreshFileList)
    }

    fun processIntent(action: Action) {
        when (action) {
            is Action.RefreshFileList -> {
                viewModelScope.launch {
                    val dir = launcher.getLayoutsDir()
                    val files = launcher.listJsonFiles(dir).filter { it.endsWith("_reference_data.json") }
                    _state.update { reduce(it, Action.SetAvailableFiles(files)) }
                    if (files.isNotEmpty() && _state.value.selectedFile == null) {
                        processIntent(Action.SelectFile(files.first()))
                    }
                }
            }
            is Action.SelectFile -> {
                _state.update { reduce(it, Action.SetSelectedFile(action.filename)) }
                viewModelScope.launch {
                    val data = manager.getOverrides(action.filename)
                    _state.update { reduce(it, Action.SetCurrentOverrides(data)) }
                }
            }
            is Action.CreateNewFile -> {
                val filename = "${action.prefix}_reference_data.json"
                _state.update { reduce(it, Action.SetSelectedFile(filename)) }
                _state.update { reduce(it, Action.SetCurrentOverrides(ReferenceDataOverrides())) }
                processIntent(Action.SaveCurrent)
                processIntent(Action.RefreshFileList)
            }
            is Action.UpdateOverrides -> {
                _state.update { reduce(it, Action.SetCurrentOverrides(action.updater(it.currentOverrides))) }
            }
            is Action.SaveCurrent -> {
                val filename = _state.value.selectedFile ?: return
                viewModelScope.launch {
                    manager.saveOverrides(_state.value.currentOverrides, filename)
                }
            }
            else -> {
                _state.update { reduce(it, action) }
            }
        }
    }

    private fun reduce(
        state: ImportOverridesViewState,
        action: Action,
    ): ImportOverridesViewState {
        return when (action) {
            is Action.SetAvailableFiles -> state.copy(availableFiles = action.availableFiles)
            is Action.SetSelectedFile -> state.copy(selectedFile = action.selectedFile)
            is Action.SetCurrentOverrides -> state.copy(currentOverrides = action.currentOverrides)
            else -> state
        }
    }
}
