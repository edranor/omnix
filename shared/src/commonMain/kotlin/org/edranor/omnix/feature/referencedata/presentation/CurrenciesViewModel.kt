/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.feature.referencedata.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.referencedata.data.ExchangeRateService
import org.edranor.omnix.feature.referencedata.domain.CurrencyModel
import org.edranor.omnix.feature.referencedata.domain.repository.CurrenciesRepository

/**
 * UI state for reference data currency management.
 *
 * @property appError Error message to display in a dialog, if any.
 * @property editingCurrency Currency model currently being edited, or null.
 * @property deletingCurrency Currency model pending deletion, or null.
 * @property isAddingCurrency Whether the add currency dialog is visible.
 * @property isUpdatingRates Whether online rate updating is in progress.
 * @property ratesUpdateMessage Notification message after updating exchange rates.
 */
data class CurrenciesViewState(
    val appError: String? = null,
    val editingCurrency: CurrencyModel? = null,
    val deletingCurrency: CurrencyModel? = null,
    val isAddingCurrency: Boolean = false,
    val isUpdatingRates: Boolean = false,
    val ratesUpdateMessage: String? = null,
)

/**
 * ViewModel responsible for managing currencies and exchange rates in reference data.
 *
 * @param repository Repository for currency rates.
 * @param defaultDispatcher Coroutine dispatcher for background tasks.
 * @param exchangeRateService Service for fetching online exchange rates and parsing with QuickJS.
 */
class CurrenciesViewModel(
    private val repository: CurrenciesRepository,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val exchangeRateService: ExchangeRateService? = null,
) : ViewModel() {
    /**
     * User intents supported by [CurrenciesViewModel].
     */
    sealed interface Intent {
        /** Clears any error message currently displayed. */
        data object ClearError : Intent

        /** Sets whether the add currency dialog is visible. */
        data class SetAddingCurrency(val isAdding: Boolean) : Intent

        /** Sets the currency model being edited in the dialog. */
        data class SetEditingCurrency(val currency: CurrencyModel?) : Intent

        /** Stages a currency for deletion, prompting confirmation. */
        data class AttemptDeleteCurrency(val currency: CurrencyModel) : Intent

        /** Confirms and executes deletion of the staged currency. */
        data object ConfirmDeleteCurrency : Intent

        /** Cancels the pending currency deletion. */
        data object CancelDeleteCurrency : Intent

        /** Triggers updating exchange rates online using ExchangeRateService. */
        data object UpdateRatesOnline : Intent

        /** Clears the rates update notification message. */
        data object ClearRatesUpdateMessage : Intent

        /** Saves or updates a currency rate. */
        data class SaveCurrency(
            val code: String,
            val name: String,
            val symbol: String?,
            val rateToBase: Double,
            val isBase: Boolean,
        ) : Intent
    }

    private sealed interface Action {
        data object ClearError : Action

        data class SetAddingCurrency(val isAdding: Boolean) : Action

        data class SetEditingCurrency(val currency: CurrencyModel?) : Action

        data class SetDeletingCurrency(val currency: CurrencyModel?) : Action

        data class SetAppError(val error: String) : Action
    }

    private val _state = MutableStateFlow(CurrenciesViewState())

    /**
     * Observable flow of the currency management UI state.
     */
    val state: StateFlow<CurrenciesViewState> = _state.asStateFlow()

    /**
     * Observable flow of all currencies ordered by base status and code.
     */
    val currencies: Flow<List<CurrencyModel>> = repository.getAllCurrencies()

    /**
     * Dispatches an [Intent] to update state or perform repository operations.
     */
    fun processIntent(intent: Intent) {
        when (intent) {
            is Intent.ClearError -> _state.update { reduce(it, Action.ClearError) }
            is Intent.SetAddingCurrency -> _state.update { reduce(it, Action.SetAddingCurrency(intent.isAdding)) }
            is Intent.SetEditingCurrency -> _state.update { reduce(it, Action.SetEditingCurrency(intent.currency)) }
            is Intent.AttemptDeleteCurrency -> _state.update { reduce(it, Action.SetDeletingCurrency(intent.currency)) }
            is Intent.CancelDeleteCurrency -> _state.update { reduce(it, Action.SetDeletingCurrency(null)) }
            is Intent.ConfirmDeleteCurrency -> confirmDelete()
            is Intent.SaveCurrency -> saveCurrency(intent)
            is Intent.UpdateRatesOnline -> updateRatesOnline()
            is Intent.ClearRatesUpdateMessage -> _state.update { it.copy(ratesUpdateMessage = null) }
        }
    }

    private fun updateRatesOnline() {
        if (exchangeRateService == null) return
        viewModelScope.launch(defaultDispatcher) {
            _state.update { it.copy(isUpdatingRates = true, ratesUpdateMessage = null) }
            try {
                val allCurrencies = repository.getAllCurrencies().first()
                val baseCurrency = allCurrencies.firstOrNull { it.isBase }?.code ?: "USD"
                val result = exchangeRateService.fetchRates(baseCurrency)
                if (result.isSuccess) {
                    val fetchResult = result.getOrThrow()
                    val count = repository.updateExchangeRates(fetchResult.rates)
                    val fallbackNote = if (fetchResult.isFallback) " (via fallback source)" else ""
                    _state.update {
                        it.copy(
                            isUpdatingRates = false,
                            ratesUpdateMessage = "Updated $count exchange rates against $baseCurrency$fallbackNote",
                        )
                    }
                } else {
                    _state.update {
                        it.copy(
                            isUpdatingRates = false,
                            appError = result.exceptionOrNull()?.message ?: "Failed to update exchange rates",
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isUpdatingRates = false,
                        appError = e.message ?: "Failed to update exchange rates",
                    )
                }
            }
        }
    }

    private fun reduce(
        state: CurrenciesViewState,
        action: Action,
    ): CurrenciesViewState {
        return when (action) {
            is Action.ClearError -> state.copy(appError = null)
            is Action.SetAddingCurrency -> state.copy(isAddingCurrency = action.isAdding)
            is Action.SetEditingCurrency -> state.copy(editingCurrency = action.currency)
            is Action.SetDeletingCurrency -> state.copy(deletingCurrency = action.currency)
            is Action.SetAppError -> state.copy(appError = action.error)
        }
    }

    private fun confirmDelete() {
        val target = _state.value.deletingCurrency ?: return
        viewModelScope.launch(defaultDispatcher) {
            val result = repository.deleteCurrency(target.code)
            result.fold(
                onSuccess = {
                    _state.update { reduce(it, Action.SetDeletingCurrency(null)) }
                },
                onFailure = { error ->
                    _state.update {
                        reduce(
                            reduce(it, Action.SetDeletingCurrency(null)),
                            Action.SetAppError(error.message ?: "Failed to delete currency"),
                        )
                    }
                },
            )
        }
    }

    private fun saveCurrency(intent: Intent.SaveCurrency) {
        val trimmedCode = intent.code.trim().uppercase()
        val trimmedName = intent.name.trim()

        if (trimmedCode.length != 3) {
            _state.update { reduce(it, Action.SetAppError("Currency code must be exactly 3 letters")) }
            return
        }
        if (trimmedName.isBlank()) {
            _state.update { reduce(it, Action.SetAppError("Currency name cannot be empty")) }
            return
        }
        if (intent.rateToBase <= 0.0 || intent.rateToBase.isNaN() || intent.rateToBase.isInfinite()) {
            _state.update { reduce(it, Action.SetAppError("Rate to base must be greater than zero")) }
            return
        }

        val editing = _state.value.editingCurrency
        if (editing?.isBase == true && !intent.isBase) {
            _state.update { reduce(it, Action.SetAppError("Cannot unset base currency. Designate another currency as base instead.")) }
            return
        }

        val oldCode = editing?.code

        viewModelScope.launch(defaultDispatcher) {
            try {
                repository.upsertCurrency(
                    CurrencyModel(
                        code = trimmedCode,
                        name = trimmedName,
                        symbol = intent.symbol?.trim()?.takeIf { it.isNotBlank() },
                        rateToBase = if (intent.isBase || (editing?.isBase == true)) 1.0 else intent.rateToBase,
                        isBase = intent.isBase || (editing?.isBase == true),
                    ),
                    oldCode = oldCode,
                )
                _state.update {
                    reduce(
                        reduce(it, Action.SetEditingCurrency(null)),
                        Action.SetAddingCurrency(false),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { reduce(it, Action.SetAppError(e.message ?: "Failed to save currency")) }
            }
        }
    }
}
