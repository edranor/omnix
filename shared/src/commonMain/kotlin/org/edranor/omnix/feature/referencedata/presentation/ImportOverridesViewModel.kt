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

/**
 * UI state for reference data import overrides screen.
 *
 * @property availableFiles List of available `*_reference_data.json` override file names.
 * @property selectedFile Currently selected override file name, or null.
 * @property currentOverrides Current reference data override contents loaded into memory.
 */
data class ImportOverridesViewState(
    val availableFiles: List<String> = emptyList(),
    val selectedFile: String? = null,
    val currentOverrides: ReferenceDataOverrides = ReferenceDataOverrides(),
)

/**
 * ViewModel managing reference data import override files on disk.
 */
class ImportOverridesViewModel : ViewModel() {
    private val manager = ReferenceDataOverridesManager()
    private val launcher = ExternalToolsLauncher()

    private val _state = MutableStateFlow(ImportOverridesViewState())

    /**
     * Observable state flow representing current import overrides view state.
     */
    val state: StateFlow<ImportOverridesViewState> = _state.asStateFlow()

    /**
     * Actions supported by [ImportOverridesViewModel].
     */
    sealed interface Action {
        /** Updates the list of available override files in state. */
        data class SetAvailableFiles(val availableFiles: List<String>) : Action

        /** Sets the currently selected file in state. */
        data class SetSelectedFile(val selectedFile: String?) : Action

        /** Sets the current loaded override contents in state. */
        data class SetCurrentOverrides(val currentOverrides: ReferenceDataOverrides) : Action

        /** Refreshes the list of files from the disk layouts directory. */
        object RefreshFileList : Action

        /** Selects a file and loads its contents into memory. */
        data class SelectFile(val filename: String) : Action

        /** Creates a new override JSON file with the given prefix. */
        data class CreateNewFile(val prefix: String) : Action

        /** Applies an in-memory mutation to the current override model. */
        data class UpdateOverrides(val updater: (ReferenceDataOverrides) -> ReferenceDataOverrides) : Action

        /** Writes the currently loaded overrides to disk. */
        object SaveCurrent : Action
    }

    init {
        processIntent(Action.RefreshFileList)
    }

    /**
     * Processes an [Action] to update state or perform file operations.
     *
     * @param action The action to execute.
     */
    fun processIntent(action: Action) {
        when (action) {
            is Action.RefreshFileList -> {
                viewModelScope.launch {
                    val dir = launcher.getLayoutsDir()
                    val files = launcher.listJsonFiles(dir).filter { it.endsWith("_reference_data.json") }
                    val defaultFiles =
                        listOf(
                            "reference_data.json",
                            "colnect_reference_data.json",
                        )
                    val combinedFiles = (files + defaultFiles).distinct().sorted()
                    _state.update { reduce(it, Action.SetAvailableFiles(combinedFiles)) }
                    if (combinedFiles.isNotEmpty() && _state.value.selectedFile == null) {
                        processIntent(Action.SelectFile(combinedFiles.first()))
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
