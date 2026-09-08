package org.edranor.omnix.feature.referencedata.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.data.*
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.CountriesRepository
import org.edranor.omnix.feature.referencedata.domain.DenominationModel

data class DenominationsViewState(
    val appError: String? = null,
    val editingDenomination: DenominationModel? = null,
    val editingSymbolDenomination: DenominationModel? = null,
)

/**
 * ViewModel responsible for managing denominations in the reference data section.
 * It provides state flows for denominations, countries, and categories, and
 * manages UI states for editing denomination details and applying conversion rules.
 */
class DenominationsViewModel(
    private val countriesRepository: CountriesRepository,
    private val categoriesRepository: CategoriesRepository,
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val defaultDispatcher: kotlinx.coroutines.CoroutineDispatcher = kotlinx.coroutines.Dispatchers.Default,
) : ViewModel() {
    sealed interface Intent {
        data object ClearError : Intent

        data class SetEditingDenomination(val denomination: DenominationModel?) : Intent

        data class SetEditingSymbolDenomination(val denomination: DenominationModel?) : Intent

        data class UpdateDetails(
            val denominationId: String,
            val symbol: String?,
            val displayName: String?,
            val isSymbolPrefix: Boolean,
            val baseMultiplier: Double,
        ) : Intent

        data class ApplyRule(
            val source: DenominationModel,
            val targetDenominationId: String,
            val categoryId: String,
            val multiplier: Double,
            val asFraction: Boolean,
        ) : Intent
    }

    sealed interface Action {
        data object ClearError : Action

        data class SetEditingDenomination(val denomination: DenominationModel?) : Action

        data class SetEditingSymbolDenomination(val denomination: DenominationModel?) : Action

        data class SetAppError(val error: String) : Action
    }

    private val _state = MutableStateFlow(DenominationsViewState())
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
