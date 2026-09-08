package org.edranor.omnix.feature.catalog.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.edranor.omnix.feature.catalog.data.PublishersRepository
import org.edranor.omnix.feature.catalog.domain.PublisherModel

data class PublishersViewState(
    val appError: String? = null,
    val editingCatalog: PublisherModel? = null,
    val deletingCatalog: PublisherModel? = null,
    val isAddingCatalog: Boolean = false,
)

class PublishersViewModel(
    private val repository: PublishersRepository?,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    sealed interface Intent {
        data object ClearError : Intent

        data class SetAddingPublisher(val isAdding: Boolean) : Intent

        data class SetEditingPublisher(val catalog: PublisherModel?) : Intent

        data class AttemptDeletePublisher(val catalog: PublisherModel) : Intent

        data object ConfirmDeletePublisher : Intent

        data object CancelDeletePublisher : Intent

        data class SavePublisher(val code: String, val name: String) : Intent
    }

    sealed interface Action {
        data object ClearError : Action

        data class SetAddingPublisher(val isAdding: Boolean) : Action

        data class SetEditingPublisher(val catalog: PublisherModel?) : Action

        data class SetAppError(val error: String) : Action

        data class SetDeletingPublisher(val catalog: PublisherModel?) : Action
    }

    private val _state = MutableStateFlow(PublishersViewState())
    val state: StateFlow<PublishersViewState> = _state.asStateFlow()

    val catalogs = repository?.getAllPublishers() ?: flowOf(emptyList())

    fun processIntent(intent: Intent) {
        when (intent) {
            is Intent.ClearError -> clearError()
            is Intent.SetAddingPublisher -> setAddingPublisher(intent.isAdding)
            is Intent.SetEditingPublisher -> setEditingPublisher(intent.catalog)
            is Intent.AttemptDeletePublisher -> attemptDeletePublisher(intent.catalog)
            is Intent.ConfirmDeletePublisher -> confirmDeletePublisher()
            is Intent.CancelDeletePublisher -> cancelDeletePublisher()
            is Intent.SavePublisher -> savePublisher(intent.code, intent.name)
        }
    }

    private fun reduce(
        state: PublishersViewState,
        action: Action,
    ): PublishersViewState {
        return when (action) {
            is Action.ClearError -> state.copy(appError = null)
            is Action.SetAddingPublisher -> state.copy(isAddingCatalog = action.isAdding)
            is Action.SetEditingPublisher -> state.copy(editingCatalog = action.catalog)
            is Action.SetAppError -> state.copy(appError = action.error)
            is Action.SetDeletingPublisher -> state.copy(deletingCatalog = action.catalog)
        }
    }

    private fun updateState(action: Action) {
        _state.update { reduce(it, action) }
    }

    private fun clearError() {
        updateState(Action.ClearError)
    }

    private fun setAddingPublisher(isAdding: Boolean) {
        updateState(Action.SetAddingPublisher(isAdding))
    }

    private fun setEditingPublisher(catalog: PublisherModel?) {
        updateState(Action.SetEditingPublisher(catalog))
    }

    private fun attemptDeletePublisher(catalog: PublisherModel) {
        viewModelScope.launch {
            val count = withContext(defaultDispatcher) { repository?.countReferenceItems(catalog.id) ?: 0 }
            if (count > 0) {
                updateState(Action.SetAppError("Cannot delete: This catalog is used by $count item(s)."))
            } else {
                updateState(Action.SetDeletingPublisher(catalog))
            }
        }
    }

    private fun confirmDeletePublisher() {
        _state.value.deletingCatalog?.let { cat ->
            viewModelScope.launch {
                withContext(defaultDispatcher) {
                    repository?.deletePublisher(cat.id)
                }
                updateState(Action.SetDeletingPublisher(null))
            }
        }
    }

    private fun cancelDeletePublisher() {
        updateState(Action.SetDeletingPublisher(null))
    }

    private fun savePublisher(
        code: String,
        name: String,
    ) {
        viewModelScope.launch {
            try {
                withContext(defaultDispatcher) {
                    if (_state.value.isAddingCatalog) {
                        repository?.addPublisher(code, name)
                    } else {
                        _state.value.editingCatalog?.let { cat ->
                            repository?.updatePublisher(cat.id, code, name)
                        }
                    }
                }
                updateState(Action.SetAddingPublisher(false))
                updateState(Action.SetEditingPublisher(null))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateState(Action.SetAppError("Error saving catalog: ${e.message}"))
            }
        }
    }
}
