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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.data.*
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.CountriesRepository
import org.edranor.omnix.feature.referencedata.domain.DenominationModel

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
    /** Flow of all denominations across all countries. */
    val denominations =
        countriesRepository.getAllDenominations()
            .catch { e -> _appError.value = "Failed to load denominations: ${e.message}" }

    /** Flow of all countries available in the repository. */
    val countries =
        countriesRepository.getAllCountries()
            .catch { e -> _appError.value = "Failed to load countries: ${e.message}" }

    /** Flow of all categories available in the repository. */
    val categories =
        categoriesRepository.getAllCategories()
            .catch { e -> _appError.value = "Failed to load categories: ${e.message}" }

    private val _editingDenomination = MutableStateFlow<DenominationModel?>(null)

    /** StateFlow holding the denomination currently being edited for rule application, or null if none. */
    val editingDenomination: StateFlow<DenominationModel?> = _editingDenomination.asStateFlow()

    private val _editingSymbolDenomination = MutableStateFlow<DenominationModel?>(null)

    /** StateFlow holding the denomination currently having its symbol or display name edited, or null if none. */
    val editingSymbolDenomination: StateFlow<DenominationModel?> = _editingSymbolDenomination.asStateFlow()

    private val _appError = MutableStateFlow<String?>(null)

    /** StateFlow containing the current application error message, or null if no error. */
    val appError: StateFlow<String?> = _appError.asStateFlow()

    /** Sets the denomination that is currently being edited for rule application. */
    fun setEditingDenomination(denomination: DenominationModel?) {
        _editingDenomination.value = denomination
    }

    /** Sets the denomination that is currently having its symbol or display name edited. */
    fun setEditingSymbolDenomination(denomination: DenominationModel?) {
        _editingSymbolDenomination.value = denomination
    }

    /**
     * Updates the symbol, display name, and symbol prefix setting for a specific denomination.
     *
     * @param denominationId The ID of the denomination to update.
     * @param symbol The new symbol for the denomination.
     * @param displayName The new display name for the denomination.
     * @param isSymbolPrefix Whether the symbol should be prefixed to the value.
     */
    fun updateDetails(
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
                _editingSymbolDenomination.value = null
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _appError.value = "Failed to update details: ${e.message}"
            }
        }
    }

    /**
     * Applies a conversion rule for a denomination. Creates a rule for future imports
     * and retroactively applies it to existing catalog items.
     *
     * @param source The source denomination being converted from.
     * @param targetDenominationId The ID of the target denomination to convert to.
     * @param categoryId The ID of the category this rule applies to.
     * @param multiplier The value multiplier used for the conversion.
     */
    fun applyRule(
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

                _editingDenomination.value = null
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _appError.value = "Failed to apply rule: ${e.message}"
            }
        }
    }

    /** Clears the current application error. */
    fun clearError() {
        _appError.value = null
    }
}
