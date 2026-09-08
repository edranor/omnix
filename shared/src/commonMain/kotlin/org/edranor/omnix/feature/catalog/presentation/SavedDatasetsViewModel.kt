package org.edranor.omnix.feature.catalog.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.data.deleteDataset
import org.edranor.omnix.feature.catalog.data.getSavedDatasets
import org.edranor.omnix.feature.catalog.data.renameDataset
import org.edranor.omnix.feature.catalog.data.saveDataset
import org.edranor.omnix.feature.catalog.data.updateDataset
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel

data class SavedDatasetsViewState(
    val activeCategoryId: String? = null,
)

class SavedDatasetsViewModel(
    private val repository: ReferenceItemsRepository?,
) : ViewModel() {
    sealed interface Intent {
        data class SetActiveCategory(val categoryId: String?) : Intent

        data class SaveDataset(val name: String, val query: String, val sortQuery: String? = null) : Intent

        data class DeleteDataset(val id: String) : Intent

        data class UpdateDataset(val id: String, val query: String, val sortQuery: String? = null) : Intent

        data class RenameDataset(val id: String, val newName: String) : Intent
    }

    sealed interface Action {
        data class SetActiveCategory(val categoryId: String?) : Action
    }

    private val _state = MutableStateFlow(SavedDatasetsViewState())
    val state: StateFlow<SavedDatasetsViewState> = _state.asStateFlow()

    fun processIntent(intent: Intent) {
        when (intent) {
            is Intent.SetActiveCategory -> setActiveCategory(intent.categoryId)
            is Intent.SaveDataset -> saveDataset(intent.name, intent.query, intent.sortQuery)
            is Intent.DeleteDataset -> deleteDataset(intent.id)
            is Intent.UpdateDataset -> updateDataset(intent.id, intent.query, intent.sortQuery)
            is Intent.RenameDataset -> renameDataset(intent.id, intent.newName)
        }
    }

    private fun reduce(
        state: SavedDatasetsViewState,
        action: Action,
    ): SavedDatasetsViewState {
        return when (action) {
            is Action.SetActiveCategory -> state.copy(activeCategoryId = action.categoryId)
        }
    }

    private fun updateState(action: Action) {
        _state.update { reduce(it, action) }
    }

    private fun setActiveCategory(categoryId: String?) {
        updateState(Action.SetActiveCategory(categoryId))
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val savedDatasets: StateFlow<List<SavedDatasetModel>> =
        _state.flatMapLatest { state ->
            val categoryId = state.activeCategoryId
            if (categoryId != null && repository != null) {
                repository.getSavedDatasets(categoryId, listOf("CATALOG"))
            } else {
                flowOf(emptyList())
            }
        }.stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000), emptyList())

    private fun saveDataset(
        name: String,
        query: String,
        sortQuery: String? = null,
    ) {
        val categoryId = _state.value.activeCategoryId ?: return
        if (repository == null) return
        viewModelScope.launch {
            repository.saveDataset(categoryId, name, query, sortQuery)
        }
    }

    private fun deleteDataset(id: String) {
        if (repository == null) return
        viewModelScope.launch {
            repository.deleteDataset(id)
        }
    }

    private fun updateDataset(
        id: String,
        query: String,
        sortQuery: String? = null,
    ) {
        if (repository == null) return
        viewModelScope.launch {
            repository.updateDataset(id, query, sortQuery)
        }
    }

    private fun renameDataset(
        id: String,
        newName: String,
    ) {
        if (repository == null) return
        viewModelScope.launch {
            repository.renameDataset(id, newName)
        }
    }
}
