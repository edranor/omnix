package org.edranor.omnix.feature.referencedata.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.ConditionsRepository

/**
 * UI state for reference data conditions management.
 *
 * @property appError Error message to display, if any.
 * @property editingCondition Condition model being edited in the dialog, or null.
 * @property deletingCondition Condition model pending deletion, or null.
 * @property isAddingCondition Whether the add condition dialog is visible.
 */
data class ConditionsViewState(
    val appError: String? = null,
    val editingCondition: ConditionModel? = null,
    val deletingCondition: ConditionModel? = null,
    val isAddingCondition: Boolean = false,
)

/**
 * ViewModel responsible for managing conditions in the reference data section.
 * It provides the state flow for the list of conditions and manages
 * the UI state for adding, editing, and deleting condition entries.
 *
 * @param repository Repository for condition entities.
 * @param categoriesRepository Repository for category entities.
 * @param defaultDispatcher Coroutine dispatcher for background operations.
 */
class ConditionsViewModel(
    private val repository: ConditionsRepository,
    private val categoriesRepository: CategoriesRepository,
    private val defaultDispatcher: kotlinx.coroutines.CoroutineDispatcher = kotlinx.coroutines.Dispatchers.Default,
) : ViewModel() {
    /**
     * User intents supported by [ConditionsViewModel].
     */
    sealed interface Intent {
        /** Clears the error message. */
        data object ClearError : Intent

        /** Sets whether the add condition dialog is open. */
        data class SetAddingCondition(val isAdding: Boolean) : Intent

        /** Sets the condition being edited. */
        data class SetEditingCondition(val condition: ConditionModel?) : Intent

        /** Initiates condition deletion, checking for referenced inventory items. */
        data class AttemptDeleteCondition(val condition: ConditionModel) : Intent

        /** Confirms and executes condition deletion. */
        data object ConfirmDeleteCondition : Intent

        /** Cancels pending condition deletion. */
        data object CancelDeleteCondition : Intent

        /** Saves a condition's code, description, category association, valuation quality multiplier, and market state. */
        data class SaveCondition(
            val code: String,
            val description: String,
            val categoryId: String?,
            val valueMultiplier: Double = ConditionModel.DEFAULT_VALUE_MULTIPLIER,
            val marketState: String? = null,
        ) : Intent
    }

    /**
     * Internal actions for state reductions within [ConditionsViewModel].
     */
    sealed interface Action {
        /** Clears the error in state. */
        data object ClearError : Action

        /** Updates the adding condition flag in state. */
        data class SetAddingCondition(val isAdding: Boolean) : Action

        /** Updates the condition being edited in state. */
        data class SetEditingCondition(val condition: ConditionModel?) : Action

        /** Sets the error message in state. */
        data class SetAppError(val error: String) : Action

        /** Sets the condition to delete in state. */
        data class SetDeletingCondition(val condition: ConditionModel?) : Action
    }

    private val _state = MutableStateFlow(ConditionsViewState())

    /**
     * Observable flow of the condition management UI state.
     */
    val state: StateFlow<ConditionsViewState> = _state.asStateFlow()

    /** Flow of all conditions available in the repository. */
    val conditions = repository.getAllConditions()

    /** Flow of all categories available for associating with conditions. */
    val categories = categoriesRepository.getAllCategories()

    /**
     * Processes a [ConditionsViewModel.Intent] to execute condition operations.
     *
     * @param intent The intent to execute.
     */
    fun processIntent(intent: Intent) {
        when (intent) {
            is Intent.ClearError -> clearError()
            is Intent.SetAddingCondition -> setAddingCondition(intent.isAdding)
            is Intent.SetEditingCondition -> setEditingCondition(intent.condition)
            is Intent.AttemptDeleteCondition -> attemptDeleteCondition(intent.condition)
            is Intent.ConfirmDeleteCondition -> confirmDeleteCondition()
            is Intent.CancelDeleteCondition -> cancelDeleteCondition()
            is Intent.SaveCondition ->
                saveCondition(
                    intent.code,
                    intent.description,
                    intent.categoryId,
                    intent.valueMultiplier,
                    intent.marketState,
                )
        }
    }

    private fun reduce(
        state: ConditionsViewState,
        action: Action,
    ): ConditionsViewState {
        return when (action) {
            is Action.ClearError -> state.copy(appError = null)
            is Action.SetAddingCondition -> state.copy(isAddingCondition = action.isAdding)
            is Action.SetEditingCondition -> state.copy(editingCondition = action.condition)
            is Action.SetAppError -> state.copy(appError = action.error)
            is Action.SetDeletingCondition -> state.copy(deletingCondition = action.condition)
        }
    }

    private fun updateState(action: Action) {
        _state.update { reduce(it, action) }
    }

    /** Clears the current application error. */
    private fun clearError() {
        updateState(Action.ClearError)
    }

    /** Sets the state for whether a new condition is being added. */
    private fun setAddingCondition(isAdding: Boolean) {
        updateState(Action.SetAddingCondition(isAdding))
    }

    /** Sets the condition that is currently being edited. */
    private fun setEditingCondition(condition: ConditionModel?) {
        updateState(Action.SetEditingCondition(condition))
    }

    /**
     * Attempts to delete a condition by first checking if it is assigned to any items.
     * If it is used, an error is set; otherwise, it marks the condition for deletion confirmation.
     */
    private fun attemptDeleteCondition(condition: ConditionModel) {
        viewModelScope.launch {
            val count = withContext(defaultDispatcher) { repository.countConditionItems(condition.id) }
            if (count > 0) {
                updateState(Action.SetAppError("Cannot delete: This condition is used by $count item(s)."))
            } else {
                updateState(Action.SetDeletingCondition(condition))
            }
        }
    }

    /** Confirms the deletion of the currently marked condition and removes it from the repository. */
    private fun confirmDeleteCondition() {
        _state.value.deletingCondition?.let { condition ->
            viewModelScope.launch {
                withContext(defaultDispatcher) {
                    repository.deleteCondition(condition.id)
                }
                updateState(Action.SetDeletingCondition(null))
            }
        }
    }

    /** Cancels the deletion process for the currently marked condition. */
    private fun cancelDeleteCondition() {
        updateState(Action.SetDeletingCondition(null))
    }

    /**
     * Saves the current condition being added or edited.
     *
     * @param code The code of the condition.
     * @param description The description of the condition.
     * @param categoryId The ID of the category this condition belongs to.
     * @param valueMultiplier Quality multiplier applied to catalog-based valuations.
     * @param marketState Optional explicit market state code (`null` for auto-inference).
     */
    private fun saveCondition(
        code: String,
        description: String,
        categoryId: String?,
        valueMultiplier: Double = ConditionModel.DEFAULT_VALUE_MULTIPLIER,
        marketState: String? = null,
    ) {
        viewModelScope.launch {
            try {
                val safeMult = valueMultiplier.coerceAtLeast(0.0)
                val normalizedState = marketState?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
                withContext(defaultDispatcher) {
                    if (_state.value.isAddingCondition) {
                        repository.addCondition(
                            code,
                            description.takeIf { it.isNotBlank() },
                            categoryId,
                            safeMult,
                            normalizedState,
                        )
                    } else {
                        _state.value.editingCondition?.let { condition ->
                            repository.updateCondition(
                                condition.id,
                                code,
                                description.takeIf { it.isNotBlank() },
                                categoryId,
                                safeMult,
                                normalizedState,
                            )
                        }
                    }
                }
                updateState(Action.SetAddingCondition(false))
                updateState(Action.SetEditingCondition(null))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateState(Action.SetAppError("Error saving condition: ${e.message}"))
            }
        }
    }
}
