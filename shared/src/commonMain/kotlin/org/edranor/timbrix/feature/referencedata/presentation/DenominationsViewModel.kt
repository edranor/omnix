package org.edranor.timbrix.feature.referencedata.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import org.edranor.timbrix.feature.catalog.data.CatalogItemsRepository
import org.edranor.timbrix.feature.referencedata.data.CategoriesRepository
import org.edranor.timbrix.feature.referencedata.data.CountriesRepository
import org.edranor.timbrix.feature.referencedata.domain.DenominationModel

class DenominationsViewModel(
    private val countriesRepository: CountriesRepository,
    private val categoriesRepository: CategoriesRepository,
    private val catalogItemsRepository: CatalogItemsRepository,
) : ViewModel() {
    val denominations =
        countriesRepository.getAllDenominations()
            .catch { e -> _appError.value = "Failed to load denominations: ${e.message}" }

    val countries =
        countriesRepository.getAllCountries()
            .catch { e -> _appError.value = "Failed to load countries: ${e.message}" }

    val categories =
        categoriesRepository.getAllCategories()
            .catch { e -> _appError.value = "Failed to load categories: ${e.message}" }

    private val _editingDenomination = MutableStateFlow<DenominationModel?>(null)
    val editingDenomination: StateFlow<DenominationModel?> = _editingDenomination.asStateFlow()

    private val _editingSymbolDenomination = MutableStateFlow<DenominationModel?>(null)
    val editingSymbolDenomination: StateFlow<DenominationModel?> = _editingSymbolDenomination.asStateFlow()

    private val _appError = MutableStateFlow<String?>(null)
    val appError: StateFlow<String?> = _appError.asStateFlow()

    fun setEditingDenomination(denomination: DenominationModel?) {
        _editingDenomination.value = denomination
    }

    fun setEditingSymbolDenomination(denomination: DenominationModel?) {
        _editingSymbolDenomination.value = denomination
    }

    fun updateDetails(
        denominationId: String,
        symbol: String?,
        displayName: String?,
        isSymbolPrefix: Boolean,
    ) {
        viewModelScope.launch {
            try {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                    countriesRepository.updateDenominationDetails(denominationId, symbol, displayName, isSymbolPrefix)
                }
                _editingSymbolDenomination.value = null
            } catch (e: Exception) {
                _appError.value = "Failed to update details: ${e.message}"
            }
        }
    }

    fun applyRule(
        source: DenominationModel,
        targetDenominationId: String,
        categoryId: String,
        multiplier: Double,
    ) {
        viewModelScope.launch {
            try {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                    // 1. Create the rule for future imports
                    countriesRepository.createDenominationRule(
                        categoryId = categoryId,
                        countryId = source.countryId,
                        importMatchString = source.name,
                        targetDenominationId = targetDenominationId,
                        valueMultiplier = multiplier,
                    )

                    // 2. Retroactively apply to existing items
                    catalogItemsRepository.applyDenominationRuleRetroactively(
                        sourceDenominationId = source.id,
                        targetDenominationId = targetDenominationId,
                        multiplier = multiplier,
                    )
                }

                _editingDenomination.value = null
            } catch (e: Exception) {
                _appError.value = "Failed to apply rule: ${e.message}"
            }
        }
    }

    fun clearError() {
        _appError.value = null
    }
}
