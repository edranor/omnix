package org.edranor.omnix.feature.referencedata.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.referencedata.domain.DenominationModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository

/**
 * UI state for reference data denominations management.
 *
 * @property appError Error feedback message, if any.
 * @property editingDenomination Denomination currently open in the rule/details editor dialog.
 * @property editingSymbolDenomination Denomination currently open in the symbol editing dialog.
 */
data class DenominationsViewState(
    val appError: String? = null,
    val editingDenomination: DenominationModel? = null,
    val editingSymbolDenomination: DenominationModel? = null,
)

/**
 * ViewModel responsible for managing denominations in the reference data section.
 * It provides state flows for denominations, countries, and categories, and
 * manages UI states for editing denomination details and applying conversion rules.
 *
 * @param countriesRepository Repository for querying and updating countries and denominations.
 * @param categoriesRepository Repository for category management.
 * @param referenceItemsRepository Repository for reference catalog items.
 * @param defaultDispatcher Coroutine dispatcher for background operations.
 */
class DenominationsViewModel(
    private val countriesRepository: CountriesRepository,
    private val categoriesRepository: CategoriesRepository,
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val defaultDispatcher: kotlinx.coroutines.CoroutineDispatcher = kotlinx.coroutines.Dispatchers.Default,
) : ViewModel() {
    /**
     * User intents supported by [DenominationsViewModel].
     */
    sealed interface Intent {
        /** Clears the active error message. */
        data object ClearError : Intent

        /** Sets the denomination being edited. */
        data class SetEditingDenomination(val denomination: DenominationModel?) : Intent

        /** Sets the denomination whose symbol is being edited. */
        data class SetEditingSymbolDenomination(val denomination: DenominationModel?) : Intent

        /** Updates denomination symbol, display name, prefix formatting, and base multiplier. */
        data class UpdateDetails(
            val denominationId: String,
            val symbol: String?,
            val displayName: String?,
            val isSymbolPrefix: Boolean,
            val baseMultiplier: Double,
        ) : Intent

        /** Applies a denomination conversion rule across catalog items of a category. */
        data class ApplyRule(
            val source: DenominationModel,
            val targetDenominationId: String,
            val categoryId: String,
            val multiplier: Double,
            val asFraction: Boolean,
        ) : Intent
    }

    /**
     * Internal actions for state reductions within [DenominationsViewModel].
     */
    sealed interface Action {
        /** Clears the error in state. */
        data object ClearError : Action

        /** Updates the denomination being edited in state. */
        data class SetEditingDenomination(val denomination: DenominationModel?) : Action

        /** Updates the denomination symbol being edited in state. */
        data class SetEditingSymbolDenomination(val denomination: DenominationModel?) : Action

        /** Sets the error message in state. */
        data class SetAppError(val error: String) : Action
    }

    private val _state = MutableStateFlow(DenominationsViewState())

    /**
     * Observable state flow representing current denominations view state.
     */
    val state: StateFlow<DenominationsViewState> = _state.asStateFlow()

    /** Flow of all denominations across all countries. */
    val denominations =
        countriesRepository.getAllDenominations()
            .catch { e -> updateState(Action.SetAppError("Failed to load denominations: ${e.message}")) }

    /** Flow of all countries available in the repository. */
    val countries =
        countriesRepository.getAllCountries()
            .catch { e -> updateState(Action.SetAppError("Failed to load countries: ${e.message}")) }

    /** Flow of all categories available in the repository. */
    val categories =
        categoriesRepository.getAllCategories()
            .catch { e -> updateState(Action.SetAppError("Failed to load categories: ${e.message}")) }

    /**
     * Processes a [DenominationsViewModel.Intent] to execute denomination updates or rules.
     *
     * @param intent The intent to execute.
     */
    fun processIntent(intent: Intent) {
        when (intent) {
            is Intent.ClearError -> clearError()
            is Intent.SetEditingDenomination -> setEditingDenomination(intent.denomination)
            is Intent.SetEditingSymbolDenomination -> setEditingSymbolDenomination(intent.denomination)
            is Intent.UpdateDetails ->
                updateDetails(
                    intent.denominationId,
                    intent.symbol,
                    intent.displayName,
                    intent.isSymbolPrefix,
                    intent.baseMultiplier,
                )
            is Intent.ApplyRule ->
                applyRule(
                    intent.source,
                    intent.targetDenominationId,
                    intent.categoryId,
                    intent.multiplier,
                    intent.asFraction,
                )
        }
    }

    private fun reduce(
        state: DenominationsViewState,
        action: Action,
    ): DenominationsViewState {
        return when (action) {
            is Action.ClearError -> state.copy(appError = null)
            is Action.SetEditingDenomination -> state.copy(editingDenomination = action.denomination)
            is Action.SetEditingSymbolDenomination -> state.copy(editingSymbolDenomination = action.denomination)
            is Action.SetAppError -> state.copy(appError = action.error)
        }
    }

    private fun updateState(action: Action) {
        _state.update { reduce(it, action) }
    }

    private fun setEditingDenomination(denomination: DenominationModel?) {
        updateState(Action.SetEditingDenomination(denomination))
    }

    private fun setEditingSymbolDenomination(denomination: DenominationModel?) {
        updateState(Action.SetEditingSymbolDenomination(denomination))
    }

    private fun updateDetails(
        denominationId: String,
        symbol: String?,
        displayName: String?,
        isSymbolPrefix: Boolean,
        baseMultiplier: Double,
    ) {
        viewModelScope.launch {
            try {
                kotlinx.coroutines.withContext(defaultDispatcher) {
                    countriesRepository.updateDenominationDetails(denominationId, symbol, displayName, isSymbolPrefix, baseMultiplier)
                }
                updateState(Action.SetEditingSymbolDenomination(null))
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                updateState(Action.SetAppError("Failed to update details: ${e.message}"))
            }
        }
    }

    private fun applyRule(
        source: DenominationModel,
        targetDenominationId: String,
        categoryId: String,
        multiplier: Double,
        asFraction: Boolean,
    ) {
        viewModelScope.launch {
            try {
                kotlinx.coroutines.withContext(defaultDispatcher) {
                    // 1. Create the rule for future imports
                    countriesRepository.createDenominationRule(
                        categoryId = categoryId,
                        countryId = source.countryId,
                        importMatchString = source.name,
                        targetDenominationId = targetDenominationId,
                        valueMultiplier = multiplier,
                        asFraction = asFraction,
                    )

                    // 2. Retroactively apply to existing items
                    referenceItemsRepository.applyDenominationRuleRetroactively(
                        sourceDenominationId = source.id,
                        targetDenominationId = targetDenominationId,
                        multiplier = multiplier,
                        asFraction = asFraction,
                    )
                }

                updateState(Action.SetEditingDenomination(null))
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                updateState(Action.SetAppError("Failed to apply rule: ${e.message}"))
            }
        }
    }

    private fun clearError() {
        updateState(Action.ClearError)
    }
}
