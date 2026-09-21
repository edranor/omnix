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
class ImportOverridesViewModel(
    private val settingsRepository: org.edranor.omnix.domain.repository.SettingsRepository? = null,
) : ViewModel() {
    private val manager = ReferenceDataOverridesManager(settingsRepository)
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
        data class SetAvailableFiles(val files: List<String>) : Action

        /** Sets the currently active/selected override file in state. */
        data class SetSelectedFile(val filename: String) : Action

        /** Sets the current override rules in state. */
        data class SetCurrentOverrides(val overrides: ReferenceDataOverrides) : Action

        /** Refreshes the list of files from disk. */
        data object RefreshFileList : Action

        /** Selects a specific file to edit. */
        data class SelectFile(val filename: String) : Action

        /** Creates and switches to a new override file. */
        data class CreateNewFile(val prefix: String) : Action

        /** Applies an update function to current overrides. */
        data class UpdateOverrides(val updater: (ReferenceDataOverrides) -> ReferenceDataOverrides) : Action

        /** Persists current overrides to disk. */
        data object SaveCurrent : Action
    }

    private fun reduce(
        state: ImportOverridesViewState,
        action: Action,
    ): ImportOverridesViewState {
        return when (action) {
            is Action.SetAvailableFiles -> state.copy(availableFiles = action.files)
            is Action.SetSelectedFile -> state.copy(selectedFile = action.filename)
            is Action.SetCurrentOverrides -> state.copy(currentOverrides = action.overrides)
            else -> state
        }
    }

    init {
        processIntent(Action.RefreshFileList)
    }

    /**
     * Dispatches user actions to perform business operations or update state.
     *
     * @param action The [Action] to process.
     */
    fun processIntent(action: Action) {
        when (action) {
            is Action.RefreshFileList -> {
                viewModelScope.launch {
                    val configured = settingsRepository?.referenceDataLocation?.value
                    val dir = if (!configured.isNullOrBlank()) configured else launcher.getReferenceDataDir()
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
}
