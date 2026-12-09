package org.edranor.omnix.feature.catalog.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository

/**
 * UI state for publisher/catalog management.
 *
 * @property appError Feedback error message to display to the user, if any.
 * @property editingCatalog Publisher currently opened in the edit dialog, or null.
 * @property deletingCatalog Publisher pending deletion confirmation, or null.
 * @property isAddingCatalog Whether the add new publisher dialog is open.
 */
data class PublishersViewState(
    val appError: String? = null,
    val editingCatalog: PublisherModel? = null,
    val deletingCatalog: PublisherModel? = null,
    val isAddingCatalog: Boolean = false,
)

/**
 * ViewModel managing catalog publisher entities (adding, editing, deleting, and validating dependencies).
 *
 * @param repository Repository for querying and persisting publisher entities.
 * @param defaultDispatcher Coroutine dispatcher used for background operations.
 */
class PublishersViewModel(
    private val repository: PublishersRepository,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    /**
     * User intents supported by [PublishersViewModel].
     */
    sealed interface Intent {
        /** Clears the current application error message. */
        data object ClearError : Intent

        /** Sets whether the add publisher dialog is displayed. */
        data class SetAddingPublisher(val isAdding: Boolean) : Intent

        /** Sets the publisher being edited, or null to close the dialog. */
        data class SetEditingPublisher(val catalog: PublisherModel?) : Intent

        /** Initiates deletion of a publisher, verifying whether items reference it. */
        data class AttemptDeletePublisher(val catalog: PublisherModel) : Intent

        /** Confirms and executes the deletion of the currently pending publisher. */
        data object ConfirmDeletePublisher : Intent

        /** Cancels the pending publisher deletion. */
        data object CancelDeletePublisher : Intent

        /** Saves a new or updated publisher with the specified code, name, pricing flag, and optional edition year. */
        data class SavePublisher(
            val code: String,
            val name: String,
            val isPricingCatalog: Boolean = true,
            val defaultEditionYear: Int? = null,
        ) : Intent
    }

    /**
     * Internal actions for state reductions within [PublishersViewModel].
     */
    sealed interface Action {
        /** Clears the error message in state. */
        data object ClearError : Action

        /** Updates the adding publisher state. */
        data class SetAddingPublisher(val isAdding: Boolean) : Action

        /** Updates the editing publisher in state. */
        data class SetEditingPublisher(val catalog: PublisherModel?) : Action

        /** Sets an error message in state. */
        data class SetAppError(val error: String) : Action

        /** Sets the publisher to delete in state. */
        data class SetDeletingPublisher(val catalog: PublisherModel?) : Action
    }

    private val _state = MutableStateFlow(PublishersViewState())

    /**
     * Observable state flow representing current UI state.
     */
    val state: StateFlow<PublishersViewState> = _state.asStateFlow()

    /**
     * Flow of all available publishers/catalogs from the repository.
     */
    val catalogs = repository.getAllPublishers()

    /**
     * Processes a [PublishersViewModel.Intent] to trigger state mutations or database operations.
     *
     * @param intent The intent to execute.
     */
    fun processIntent(intent: Intent) {
        when (intent) {
            is Intent.ClearError -> clearError()
            is Intent.SetAddingPublisher -> setAddingPublisher(intent.isAdding)
            is Intent.SetEditingPublisher -> setEditingPublisher(intent.catalog)
            is Intent.AttemptDeletePublisher -> attemptDeletePublisher(intent.catalog)
            is Intent.ConfirmDeletePublisher -> confirmDeletePublisher()
            is Intent.CancelDeletePublisher -> cancelDeletePublisher()
            is Intent.SavePublisher ->
                savePublisher(intent.code, intent.name, intent.isPricingCatalog, intent.defaultEditionYear)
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
            val count = withContext(defaultDispatcher) { repository.countReferenceItems(catalog.id) }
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
                    repository.deletePublisher(cat.id)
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
        isPricingCatalog: Boolean,
        defaultEditionYear: Int?,
    ) {
        viewModelScope.launch {
            try {
                withContext(defaultDispatcher) {
                    if (_state.value.isAddingCatalog) {
                        repository.addPublisher(code, name, isPricingCatalog, defaultEditionYear)
                    } else {
                        _state.value.editingCatalog?.let { cat ->
                            repository.updatePublisher(cat.id, code, name, isPricingCatalog, defaultEditionYear)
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
