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

package org.edranor.omnix.feature.catalog.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository

/**
 * UI state for selecting or creating a collectible set to add catalog items into.
 *
 * @property availableSets Existing collectible sets available in the current category.
 * @property selectedSetId Identifier of the selected existing set, if any.
 * @property isCreatingNewSet Whether the user toggled the option to create a new set on the fly.
 * @property replaceExistingItems Whether to replace all existing items in the selected set instead of appending.
 * @property newSetName Name for the new set to create.
 * @property newSetSeries Optional series/theme description for the new set.
 * @property newSetExpectedCount Optional total expected item count for completeness tracking.
 * @property isLoading Whether set operations or initial data loading is in progress.
 * @property errorMessage Optional error message describing a failed operation.
 */
data class AddToSetViewState(
    val availableSets: List<CollectibleSetModel> = emptyList(),
    val selectedSetId: String? = null,
    val isCreatingNewSet: Boolean = false,
    val replaceExistingItems: Boolean = false,
    val newSetName: String = "",
    val newSetSeries: String = "",
    val newSetExpectedCount: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

/**
 * ViewModel managing the state and operations for adding one or multiple reference items to a set.
 */
class AddToSetViewModel(
    private val setRepository: CollectibleSetRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(AddToSetViewState())
    private var loadSetsJob: Job? = null

    /**
     * Observes the current UI state.
     */
    val state: StateFlow<AddToSetViewState> = _state.asStateFlow()

    /**
     * Loads available sets for the given category, or all sets if no category is specified.
     *
     * @param categoryId Optional category identifier to filter sets by.
     * @param initialSetId Optional set identifier to pre-select.
     */
    fun loadSets(
        categoryId: String?,
        initialSetId: String? = null,
    ) {
        loadSetsJob?.cancel()
        loadSetsJob =
            viewModelScope.launch {
                _state.update { it.copy(isLoading = true, errorMessage = null) }
                val flow =
                    if (!categoryId.isNullOrBlank()) {
                        setRepository.getSetsByCategory(categoryId)
                    } else {
                        setRepository.getAllSets()
                    }
                flow.collect { sets ->
                    _state.update { current ->
                        val selected =
                            initialSetId?.takeIf { id -> sets.any { it.id == id } }
                                ?: current.selectedSetId?.takeIf { id -> sets.any { it.id == id } }
                                ?: sets.firstOrNull()?.id
                        current.copy(
                            availableSets = sets,
                            selectedSetId = selected,
                            isCreatingNewSet = sets.isEmpty() || current.isCreatingNewSet,
                            isLoading = false,
                        )
                    }
                }
            }
    }

    /**
     * Selects an existing set by its ID.
     *
     * @param setId Identifier of the target set.
     */
    fun selectSet(setId: String) {
        _state.update { it.copy(selectedSetId = setId, errorMessage = null) }
    }

    /**
     * Toggles whether to replace all existing items in the selected set instead of appending.
     *
     * @param replace True to replace existing items, false to append.
     */
    fun setReplaceExistingItems(replace: Boolean) {
        _state.update { it.copy(replaceExistingItems = replace, errorMessage = null) }
    }

    /**
     * Toggles between selecting an existing set and creating a new set.
     *
     * @param creatingNew True to create a new set, false to select an existing one.
     */
    fun setCreatingNewSet(creatingNew: Boolean) {
        _state.update { it.copy(isCreatingNewSet = creatingNew, errorMessage = null) }
    }

    /**
     * Updates the name field for the new set.
     *
     * @param name New set name input.
     */
    fun setNewSetName(name: String) {
        _state.update { it.copy(newSetName = name, errorMessage = null) }
    }

    /**
     * Updates the optional series/theme field for the new set.
     *
     * @param series Series or theme name.
     */
    fun setNewSetSeries(series: String) {
        _state.update { it.copy(newSetSeries = series, errorMessage = null) }
    }

    /**
     * Updates the optional expected count field for the new set.
     *
     * @param count String representation of expected item count.
     */
    fun setNewSetExpectedCount(count: String) {
        _state.update { it.copy(newSetExpectedCount = count, errorMessage = null) }
    }

    /**
     * Adds the specified items to the chosen set (or newly created set).
     *
     * @param itemIds List of reference item IDs to associate with the set.
     * @param categoryId Category ID for newly created sets.
     * @param countryId Optional country ID for newly created sets.
     * @param sectionId Optional catalog section ID for newly created sets.
     * @param onSuccess Callback receiving the name of the set the items were added to.
     * @param onError Callback receiving error descriptions upon failure.
     */
    fun addItemsToSet(
        itemIds: List<String>,
        categoryId: String?,
        countryId: String? = null,
        sectionId: String? = null,
        onSuccess: (setName: String) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (itemIds.isEmpty()) {
            onError("No items selected to add to set")
            return
        }

        viewModelScope.launch {
            try {
                val currentState = _state.value
                val targetSetName: String
                val targetSetId: String

                if (currentState.isCreatingNewSet) {
                    val trimmedName = currentState.newSetName.trim()
                    if (trimmedName.isBlank()) {
                        _state.update { it.copy(errorMessage = "Set name cannot be empty") }
                        onError("Set name cannot be empty")
                        return@launch
                    }

                    val effectiveCountryId = countryId?.takeIf { it.isNotBlank() }
                    val effectiveSectionId = sectionId?.takeIf { it.isNotBlank() }
                    val newSet =
                        CollectibleSetModel(
                            id = generateUuidString(),
                            categoryId = categoryId ?: "",
                            countryId = effectiveCountryId,
                            sectionId = effectiveSectionId,
                            name = trimmedName,
                            description = currentState.newSetSeries.trim().ifBlank { null },
                            expectedItemsCount = currentState.newSetExpectedCount.trim().toLongOrNull(),
                            isAutoDiscovered = false,
                        )
                    targetSetId = setRepository.saveSet(newSet)
                    targetSetName = newSet.name
                    setRepository.setItems(targetSetId, itemIds)
                    if (effectiveSectionId != null) {
                        setRepository.assignSectionToSetItems(targetSetId, effectiveSectionId)
                    }
                } else {
                    val existing = currentState.availableSets.find { it.id == currentState.selectedSetId }
                    if (existing == null) {
                        _state.update { it.copy(errorMessage = "Please select a set") }
                        onError("Please select a set")
                        return@launch
                    }
                    targetSetId = existing.id
                    targetSetName = existing.name

                    if (currentState.replaceExistingItems) {
                        setRepository.setItems(targetSetId, itemIds)
                    } else {
                        itemIds.forEach { itemId ->
                            setRepository.addItemToSet(targetSetId, itemId)
                        }
                    }
                }

                _state.update {
                    it.copy(
                        selectedSetId = targetSetId,
                        isCreatingNewSet = false,
                        replaceExistingItems = false,
                        newSetName = "",
                        newSetSeries = "",
                        newSetExpectedCount = "",
                        errorMessage = null,
                    )
                }
                onSuccess(targetSetName)
            } catch (e: Exception) {
                val msg = e.message ?: "Failed to add items to set"
                _state.update { it.copy(errorMessage = msg) }
                onError(msg)
            }
        }
    }
}
