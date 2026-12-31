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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetItemModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetValuationModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.domain.SectionResolutionEngine
import org.edranor.omnix.feature.catalog.domain.SetCompletenessEvaluator
import org.edranor.omnix.feature.catalog.domain.SetCompletenessResult
import org.edranor.omnix.feature.catalog.domain.SetValuationEngine
import org.edranor.omnix.feature.catalog.domain.SuggestedSetCandidate
import org.edranor.omnix.feature.catalog.domain.repository.CatalogSectionRepository
import org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
import org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryLotModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.inventory.domain.LotAllocationResult
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.referencedata.domain.CurrencyModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.ConditionsRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountryGroupRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CurrenciesRepository

/**
 * UI state for collectible sets and grouped valuation management.
 */
data class SetsViewState(
    val selectedCategoryId: String? = null,
    val selectedCountryId: String? = null,
    val selectedCountryGroupId: String? = null,
    val selectedSectionId: String? = null,
    val catalogSections: List<CatalogSectionModel> = emptyList(),
    val allSections: List<CatalogSectionModel> = emptyList(),
    val sets: List<SetCompletenessResult> = emptyList(),
    val allSets: List<SetCompletenessResult> = emptyList(),
    val setsBySection: Map<CatalogSectionModel?, List<SetCompletenessResult>> = emptyMap(),
    val categories: List<CategoryModel> = emptyList(),
    val countries: List<CountryModel> = emptyList(),
    val isLoading: Boolean = false,
    val appError: String? = null,
    val discoveryQueue: List<SuggestedSetCandidate> = emptyList(),
    val isDiscoveryQueueOpen: Boolean = false,
    val isRunningDiscovery: Boolean = false,
    val discoveryProgressMessage: String? = null,
    val selectedSet: CollectibleSetModel? = null,
    val selectedSetItems: List<CollectibleSetItemModel> = emptyList(),
    val selectedSetValuations: List<CollectibleSetValuationModel> = emptyList(),
    val allocatedValues: Map<String, Double> = emptyMap(),
    val isEditingSet: Boolean = false,
    val editingSet: CollectibleSetModel? = null,
    val isAddingValuation: Boolean = false,
    val savedDatasets: List<SavedDatasetModel> = emptyList(),
    val isAddFromDatasetDialogOpen: Boolean = false,
    val isAddItemsDialogOpen: Boolean = false,
    val candidateItems: List<ReferenceItemModel> = emptyList(),
    val isLoadingCandidates: Boolean = false,
    val statusMessage: String? = null,
    val baseCurrency: String = "USD",
    val currencies: List<CurrencyModel> = emptyList(),
    val countryGroups: List<CountryGroupModel> = emptyList(),
)

/**
 * ViewModel managing collectible set cataloging, auto-discovery review queue,
 * completeness calculation, and pro-rata set valuation distributions.
 *
 * @param setRepository Repository for collectible sets.
 * @param categoriesRepository Repository for category entities.
 * @param countriesRepository Repository for country entities.
 * @param savedDatasetsRepository Optional repository for saved datasets.
 * @param referenceItemsRepository Optional repository for reference items.
 * @param currenciesRepository Optional repository for currencies.
 * @param imageRepository Optional repository for item images.
 * @param catalogSectionRepository Optional repository for catalog sections.
 * @param sectionResolutionEngine Engine for resolving sections for collectible sets.
 * @param countryGroupRepository Optional repository for country groups.
 * @param inventoryRepository Optional repository for physical inventory items and lots.
 * @param conditionsRepository Optional repository for condition grades.
 * @param defaultDispatcher Coroutine dispatcher for background queries.
 */
@Suppress("LargeClass")
class SetsViewModel(
    private val setRepository: CollectibleSetRepository,
    private val categoriesRepository: CategoriesRepository,
    private val countriesRepository: CountriesRepository,
    private val savedDatasetsRepository: SavedDatasetsRepository? = null,
    private val referenceItemsRepository: ReferenceItemsRepository? = null,
    private val currenciesRepository: CurrenciesRepository? = null,
    private val imageRepository: ImageRepository? = null,
    private val catalogSectionRepository: CatalogSectionRepository? = null,
    private val sectionResolutionEngine: SectionResolutionEngine = SectionResolutionEngine(),
    private val countryGroupRepository: CountryGroupRepository? = null,
    private val inventoryRepository: InventoryRepository? = null,
    private val conditionsRepository: ConditionsRepository? = null,
    private val settingsRepository: SettingsRepository? = null,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    /**
     * User actions supported by [SetsViewModel].
     */
    sealed interface Intent {
        /** Acquire a set or lot with pro-rata cost basis allocation. */
        data class AcquireSet(
            val lot: InventoryLotModel,
            val itemAllocations: List<LotAllocationResult>,
            val locationId: String?,
            val conditionId: Long?,
            val quantity: Int = 1,
            val onSuccess: (String) -> Unit = {},
            val onError: (String) -> Unit = {},
        ) : Intent

        /** Select category to filter sets by, or null for all categories. */
        data class SelectCategory(val categoryId: String?) : Intent

        /** Select country to filter sets by, or null for all countries. */
        data class SelectCountry(val country: CountryModel?) : Intent

        /** Select country group to filter sets by, or null for all country groups. */
        data class SelectCountryGroup(val countryGroup: CountryGroupModel?) : Intent

        /** Select catalog section to filter sets by, or null for all sections. */
        data class SelectSection(val section: CatalogSectionModel?) : Intent

        /** Select country and catalog section atomically to filter sets by. */
        data class SelectCountryAndSection(val country: CountryModel?, val section: CatalogSectionModel?) : Intent

        /** Persist a new or modified catalog section. */
        data class SaveSection(val section: CatalogSectionModel) : Intent

        /** Delete a catalog section by its ID. */
        data class DeleteSection(val sectionId: String) : Intent

        /** Select a specific set by ID to view details, or null to deselect. */
        data class SelectSet(val setId: String?) : Intent

        /** Trigger background heuristic set discovery. */
        data object RunDiscovery : Intent

        /** Close the auto-discovery candidate review queue dialog. */
        data object CloseDiscoveryQueue : Intent

        /** Confirm and accept an auto-discovered candidate set into the confirmed catalog. */
        data class ConfirmCandidate(val candidate: SuggestedSetCandidate, val itemIds: List<String>) : Intent

        /** Confirm and accept all auto-discovered candidate sets currently in the review queue. */
        data object ConfirmAllCandidates : Intent

        /** Dismiss and reject an auto-discovered candidate set. */
        data class DismissCandidate(val candidate: SuggestedSetCandidate) : Intent

        /** Open the create/edit set dialog with existing set data, or null to create a new set. */
        data class SetEditingSet(val set: CollectibleSetModel?) : Intent

        /** Persist a new or modified collectible set. */
        data class SaveSet(
            val set: CollectibleSetModel,
            val itemIds: List<String>? = null,
            val openMembers: Boolean = false,
        ) : Intent

        /** Delete a collectible set and associated member mappings/valuations. */
        data class DeleteSet(val id: String) : Intent

        /** Toggle the add valuation dialog visibility. */
        data class SetAddingValuation(val isAdding: Boolean) : Intent

        /** Persist a set valuation and optionally publish pro-rata distributions to price history. */
        data class SaveValuation(
            val valuation: CollectibleSetValuationModel,
            val publishToPriceHistory: Boolean = false,
        ) : Intent

        /** Delete a specific set valuation record. */
        data class DeleteValuation(val id: String) : Intent

        /** Add a reference item to a set. */
        data class AddItemToSet(val setId: String, val referenceItemId: String) : Intent

        /** Remove a reference item from a set. */
        data class RemoveItemFromSet(val setId: String, val referenceItemId: String) : Intent

        /** Dismiss the current error banner. */
        data object ClearError : Intent

        /** Persist distributed set valuations to reference item price history. */
        data class ApplyAllocatedValuationsToPriceHistory(val setId: String) : Intent

        /** Toggle the add from dataset dialog visibility. */
        data class SetAddingFromDataset(val isOpen: Boolean) : Intent

        /** Add reference items matching a saved dataset to the specified set. */
        data class AddItemsFromDataset(val setId: String, val dataset: SavedDatasetModel) : Intent

        /** Toggle the unified item picker dialog visibility. */
        data class SetAddingItems(val isOpen: Boolean) : Intent

        /** Search or filter candidate items for the item picker. */
        data class LoadCandidateItems(
            val categoryId: String?,
            val filterQuery: String? = null,
            val sortQuery: String? = null,
        ) : Intent

        /** Add multiple reference items to a set. */
        data class AddItemsToSet(val setId: String, val referenceItemIds: List<String>) : Intent

        /** Merge two collectible sets into one. */
        data class MergeSets(
            val targetSetId: String,
            val sourceSetId: String,
            val preserveTargetMetadata: Boolean = true,
        ) : Intent

        /** Dismiss the current status message dialog. */
        data object ClearStatusMessage : Intent

        /** Force reload collectible sets and their evaluations. */
        data object Refresh : Intent
    }

    private val _state = MutableStateFlow(SetsViewState())
    val state: StateFlow<SetsViewState> = _state.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val locations: Flow<List<LocationModel>> =
        _state.map { it.selectedCategoryId }.distinctUntilChanged().flatMapLatest { catId ->
            if (catId.isNullOrBlank()) {
                inventoryRepository?.getAllLocationViews() ?: flowOf(emptyList())
            } else {
                inventoryRepository?.getLocationViewsByCategoryId(catId) ?: flowOf(emptyList())
            }
        }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val conditions: Flow<List<ConditionModel>> =
        _state.map { it.selectedCategoryId }.distinctUntilChanged().flatMapLatest { catId ->
            conditionsRepository?.getAllConditions(-1, 0)?.map { list ->
                if (catId.isNullOrBlank()) list else list.filter { it.categoryId == null || it.categoryId == catId }
            } ?: flowOf(emptyList())
        }

    /**
     * Directly retrieves member items for a collectible set.
     */
    suspend fun getSetItemsDirect(setId: String): List<CollectibleSetItemModel> {
        return setRepository.getSetItems(setId).firstOrNull() ?: emptyList()
    }

    private var loadSetsJob: Job? = null
    private var observeSelectedSetJob: Job? = null
    private var loadCandidatesJob: Job? = null

    init {
        loadMetadata()
        loadSets(null)
        observeSections(null, null)
        loadAllSections()
    }

    private var observeSectionsJob: Job? = null
    private var loadAllSectionsJob: Job? = null

    private fun loadAllSections() {
        loadAllSectionsJob?.cancel()
        loadAllSectionsJob =
            viewModelScope.launch(defaultDispatcher) {
                try {
                    catalogSectionRepository?.getAllSections()?.collect { sections ->
                        _state.update { current ->
                            val (filtered, grouped) =
                                filterAndGroupSets(
                                    allEvaluated = current.allSets,
                                    countryId = current.selectedCountryId,
                                    groupId = current.selectedCountryGroupId,
                                    sectionId = current.selectedSectionId,
                                    sections = current.catalogSections,
                                    countryGroups = current.countryGroups,
                                    allSectionsOverride = sections,
                                )
                            current.copy(
                                allSections = sections,
                                sets = filtered,
                                setsBySection = grouped,
                            )
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Non-critical metadata
                }
            }
    }

    private fun observeSections(
        categoryId: String?,
        countryId: String?,
        groupId: String? = null,
    ) {
        observeSectionsJob?.cancel()
        observeSectionsJob =
            viewModelScope.launch(defaultDispatcher) {
                val flow =
                    when {
                        countryId == UNIVERSAL_COUNTRY_ID ->
                            flowOf(emptyList())
                        countryId != null && categoryId != null ->
                            catalogSectionRepository?.getSectionsByCountryAndCategory(countryId, categoryId)
                        groupId != null && categoryId != null ->
                            catalogSectionRepository?.getSectionsByCountryGroupAndCategory(groupId, categoryId)
                        categoryId != null ->
                            catalogSectionRepository?.getSectionsByCategory(categoryId)
                        else ->
                            catalogSectionRepository?.getAllSections()
                    } ?: flowOf(emptyList())

                flow.collect { sections ->
                    _state.update { current ->
                        val (filtered, grouped) =
                            filterAndGroupSets(
                                current.allSets,
                                current.selectedCountryId,
                                current.selectedCountryGroupId,
                                current.selectedSectionId,
                                sections,
                            )
                        current.copy(
                            catalogSections = sections,
                            sets = filtered,
                            setsBySection = grouped,
                        )
                    }
                    val currentSectionId = _state.value.selectedSectionId
                    if (currentSectionId != null &&
                        sections.none { it.id == currentSectionId } &&
                        _state.value.allSections.none { it.id == currentSectionId }
                    ) {
                        handleSelectSection(null)
                    }
                }
            }
    }

    private fun filterAndGroupSets(
        allEvaluated: List<SetCompletenessResult>,
        countryId: String?,
        groupId: String?,
        sectionId: String?,
        sections: List<CatalogSectionModel>,
        countryGroups: List<CountryGroupModel> = _state.value.countryGroups,
        allSectionsOverride: List<CatalogSectionModel> = _state.value.allSections,
    ): Pair<List<SetCompletenessResult>, Map<CatalogSectionModel?, List<SetCompletenessResult>>> {
        val effectiveSections =
            if (allSectionsOverride.isNotEmpty()) {
                allSectionsOverride
            } else {
                sections
            }
        var filtered = allEvaluated
        if (countryId != null) {
            filtered = filtered.filter { setMatchesCountry(it.set, countryId, effectiveSections, countryGroups) }
        } else if (groupId != null) {
            val group = countryGroups.find { it.id == groupId }
            val memberIds = group?.memberCountryIds?.toSet() ?: emptySet()
            filtered = filtered.filter { setMatchesGroup(it.set, groupId, memberIds, effectiveSections, countryGroups) }
        }
        if (sectionId != null) {
            filtered =
                filtered.filter { result ->
                    val resolved = sectionResolutionEngine.resolveSectionForSet(result.set, effectiveSections, countryGroups)
                    resolved?.id == sectionId || result.set.sectionId == sectionId
                }
        }

        val grouped =
            if ((countryId != null || groupId != null) && sectionId == null) {
                val rawGrouped =
                    filtered.groupBy { result ->
                        sectionResolutionEngine.resolveSectionForSet(result.set, effectiveSections, countryGroups)
                    }
                val sortedGrouped = LinkedHashMap<CatalogSectionModel?, List<SetCompletenessResult>>()
                for (sec in sections) {
                    val list = rawGrouped[sec]
                    if (!list.isNullOrEmpty()) {
                        sortedGrouped[sec] = list
                    }
                }
                // Preserve sets explicitly linked to unassigned or extra sections not in the country-scoped list
                rawGrouped.keys
                    .filterNotNull()
                    .filter { it !in sortedGrouped }
                    .sortedWith(org.edranor.omnix.feature.catalog.domain.SectionDateUtils.SECTION_COMPARATOR)
                    .forEach { sec ->
                        val list = rawGrouped[sec]
                        if (!list.isNullOrEmpty()) {
                            sortedGrouped[sec] = list
                        }
                    }
                val unassigned = rawGrouped[null]
                if (!unassigned.isNullOrEmpty()) {
                    sortedGrouped[null] = unassigned
                }
                sortedGrouped
            } else {
                emptyMap()
            }

        return Pair(filtered, grouped)
    }

    private fun setMatchesCountry(
        set: CollectibleSetModel,
        countryId: String,
        effectiveSections: List<CatalogSectionModel>,
        countryGroups: List<CountryGroupModel>,
    ): Boolean {
        if (countryId == UNIVERSAL_COUNTRY_ID) {
            if (set.countryId != null) return false
            val resolvedSection = sectionResolutionEngine.resolveSectionForSet(set, effectiveSections, countryGroups)
            return resolvedSection == null || (resolvedSection.countryId == null && resolvedSection.effectiveCountryGroupId == null)
        }
        if (set.countryId == countryId) return true
        if (set.countryId == null) {
            val hasDirectSection =
                set.sectionId != null &&
                    effectiveSections.any { s ->
                        s.id == set.sectionId && s.countryId == countryId
                    }
            if (hasDirectSection) return true
            val resolvedSection = sectionResolutionEngine.resolveSectionForSet(set, effectiveSections, countryGroups)
            return resolvedSection != null && resolvedSection.countryId == countryId
        }
        return false
    }

    private fun setMatchesGroup(
        set: CollectibleSetModel,
        groupId: String,
        memberIds: Set<String>,
        effectiveSections: List<CatalogSectionModel>,
        countryGroups: List<CountryGroupModel>,
    ): Boolean {
        if (set.countryId in memberIds) return true
        if (set.countryId == null) {
            val hasDirectSection =
                set.sectionId != null &&
                    effectiveSections.any { s ->
                        s.id == set.sectionId && (s.effectiveCountryGroupId == groupId || s.countryId in memberIds)
                    }
            if (hasDirectSection) return true
            val resolvedSection = sectionResolutionEngine.resolveSectionForSet(set, effectiveSections, countryGroups)
            return resolvedSection != null && (resolvedSection.effectiveCountryGroupId == groupId || resolvedSection.countryId in memberIds)
        }
        return false
    }

    private fun handleSelectCategory(categoryId: String?) {
        _state.update {
            it.copy(
                selectedCategoryId = categoryId,
                selectedCountryId = null,
                selectedCountryGroupId = null,
                selectedSectionId = null,
                selectedSet = null,
            )
        }
        loadSets(categoryId)
        observeSections(categoryId, null, null)
    }

    private fun handleSelectCountry(country: CountryModel?) {
        val newCountryId = country?.id
        _state.update { current ->
            val (filtered, grouped) =
                filterAndGroupSets(
                    current.allSets,
                    newCountryId,
                    null,
                    null,
                    current.catalogSections,
                )
            current.copy(
                selectedCountryId = newCountryId,
                selectedCountryGroupId = null,
                selectedSectionId = null,
                sets = filtered,
                setsBySection = grouped,
            )
        }
        observeSections(_state.value.selectedCategoryId, newCountryId, null)
    }

    private fun handleSelectCountryGroup(countryGroup: CountryGroupModel?) {
        val newGroupId = countryGroup?.id
        _state.update { current ->
            val updatedGroups =
                if (countryGroup != null && current.countryGroups.none { it.id == countryGroup.id }) {
                    current.countryGroups + countryGroup
                } else {
                    current.countryGroups
                }
            val (filtered, grouped) =
                filterAndGroupSets(
                    current.allSets,
                    null,
                    newGroupId,
                    null,
                    current.catalogSections,
                    updatedGroups,
                )
            current.copy(
                countryGroups = updatedGroups,
                selectedCountryId = null,
                selectedCountryGroupId = newGroupId,
                selectedSectionId = null,
                sets = filtered,
                setsBySection = grouped,
            )
        }
        observeSections(_state.value.selectedCategoryId, null, newGroupId)
    }

    private fun handleSelectSection(section: CatalogSectionModel?) {
        val newSectionId = section?.id
        _state.update { current ->
            val (filtered, grouped) =
                filterAndGroupSets(
                    current.allSets,
                    current.selectedCountryId,
                    current.selectedCountryGroupId,
                    newSectionId,
                    current.catalogSections,
                )
            current.copy(
                selectedSectionId = newSectionId,
                sets = filtered,
                setsBySection = grouped,
            )
        }
    }

    private fun handleSelectCountryAndSection(
        country: CountryModel?,
        section: CatalogSectionModel?,
    ) {
        val newCountryId = country?.id
        val newSectionId = section?.id
        _state.update { current ->
            val (filtered, grouped) =
                filterAndGroupSets(
                    current.allSets,
                    newCountryId,
                    null,
                    newSectionId,
                    current.catalogSections,
                )
            current.copy(
                selectedCountryId = newCountryId,
                selectedCountryGroupId = null,
                selectedSectionId = newSectionId,
                sets = filtered,
                setsBySection = grouped,
            )
        }
        observeSections(_state.value.selectedCategoryId, newCountryId, null)
    }

    private fun handleSaveSection(section: CatalogSectionModel) {
        viewModelScope.launch {
            try {
                val repo = catalogSectionRepository ?: return@launch
                val savedId = repo.saveSection(section)
                val savedSection = section.copy(id = savedId)
                handleSelectSection(savedSection)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                OmnixLogger.e("SetsViewModel", "Failed to save section '${section.name}': ${e.message}", e)
                _state.update { it.copy(appError = "Failed to save section: ${e.message}") }
            }
        }
    }

    private fun handleDeleteSection(sectionId: String) {
        viewModelScope.launch {
            try {
                val repo = catalogSectionRepository ?: return@launch
                repo.deleteSection(sectionId)
                if (_state.value.selectedSectionId == sectionId) {
                    handleSelectSection(null)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                OmnixLogger.e("SetsViewModel", "Failed to delete section '$sectionId': ${e.message}", e)
                _state.update { it.copy(appError = "Failed to delete section: ${e.message}") }
            }
        }
    }

    /**
     * Sets the active country filter, resetting section selection.
     */
    fun selectCountry(country: CountryModel?) = onIntent(Intent.SelectCountry(country))

    /**
     * Sets the active country group filter, resetting section selection.
     */
    fun selectCountryGroup(countryGroup: CountryGroupModel?) = onIntent(Intent.SelectCountryGroup(countryGroup))

    /**
     * Sets the active catalog section filter.
     */
    fun selectSection(section: CatalogSectionModel?) = onIntent(Intent.SelectSection(section))

    /**
     * Sets the active country and catalog section atomically.
     */
    fun selectCountryAndSection(
        country: CountryModel?,
        section: CatalogSectionModel?,
    ) = onIntent(Intent.SelectCountryAndSection(country, section))

    /**
     * Persists a catalog section and selects it.
     */
    fun saveSection(section: CatalogSectionModel) = onIntent(Intent.SaveSection(section))

    /**
     * Creates a new country group and persists a catalog section scoped to it.
     */
    fun saveSectionWithNewGroup(
        section: CatalogSectionModel,
        groupName: String,
        memberCountryIds: List<String>,
    ) {
        viewModelScope.launch {
            try {
                val repo = catalogSectionRepository ?: return@launch
                val groupRepo = countryGroupRepository
                if (groupRepo == null) {
                    val savedId = repo.saveSection(section.copy(countryIds = memberCountryIds))
                    handleSelectSection(section.copy(id = savedId))
                    return@launch
                }
                val newGroupId =
                    groupRepo.saveGroup(
                        CountryGroupModel(
                            id = "",
                            name = groupName.trim(),
                            memberCountryIds = memberCountryIds.distinct().sorted(),
                        ),
                    )
                val scopedSection =
                    section.copy(
                        countryId = null,
                        countryGroupId = newGroupId,
                        appliesToAllCountries = false,
                        countryIds = emptyList(),
                        countryGroupIds = listOf(newGroupId),
                    )
                val savedId = repo.saveSection(scopedSection)
                handleSelectSection(scopedSection.copy(id = savedId))
            } catch (ce: kotlin.coroutines.cancellation.CancellationException) {
                throw ce
            } catch (e: Exception) {
                OmnixLogger.e("SetsViewModel", "Failed to save section with new group '$groupName': ${e.message}", e)
            }
        }
    }

    /**
     * Deletes a catalog section by its ID.
     */
    fun deleteSection(sectionId: String) = onIntent(Intent.DeleteSection(sectionId))

    /**
     * Sets the active category filter, resetting country and section selections.
     */
    fun selectCategory(categoryId: String?) = onIntent(Intent.SelectCategory(categoryId))

    private fun loadMetadata() {
        loadCategories()
        loadCountriesAndGroups()
        loadSavedDatasets()
        loadCurrencies()
    }

    private fun loadCountriesAndGroups() {
        viewModelScope.launch(defaultDispatcher) {
            try {
                combine(
                    countriesRepository.getAllCountries(),
                    countryGroupRepository?.getAllGroups() ?: flowOf(emptyList()),
                ) { countries, groups ->
                    Pair(countries, groups)
                }.collect { (countries, groups) ->
                    _state.update { current ->
                        val activeGroupId =
                            current.selectedCountryGroupId?.takeIf { gId -> groups.any { it.id == gId } }
                        val (filtered, grouped) =
                            filterAndGroupSets(
                                allEvaluated = current.allSets,
                                countryId = current.selectedCountryId,
                                groupId = activeGroupId,
                                sectionId = current.selectedSectionId,
                                sections = current.catalogSections,
                                countryGroups = groups,
                                allSectionsOverride = current.allSections,
                            )
                        current.copy(
                            countries = countries,
                            countryGroups = groups,
                            selectedCountryGroupId = activeGroupId,
                            sets = filtered,
                            setsBySection = grouped,
                        )
                    }
                    val total = countries.size + groups.size
                    if (total <= 1) {
                        if (_state.value.selectedCountryId != null || _state.value.selectedCountryGroupId != null) {
                            handleSelectCountry(null)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(appError = "Failed to load countries: ${e.message}") }
            }
        }
    }

    private fun loadCurrencies() {
        currenciesRepository?.let { repo ->
            viewModelScope.launch(defaultDispatcher) {
                try {
                    repo.getAllCurrencies().collect { currList ->
                        val base =
                            currList.firstOrNull { it.isBase }?.code
                                ?: currList.firstOrNull()?.code
                                ?: "USD"
                        _state.update { it.copy(baseCurrency = base, currencies = currList) }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Non-critical metadata
                }
            }
        }
    }

    private fun loadCategories() {
        viewModelScope.launch(defaultDispatcher) {
            try {
                categoriesRepository.getAllCategories().collect { cats ->
                    _state.update { it.copy(categories = cats) }
                    val currentCat = _state.value.selectedCategoryId
                    if (cats.size == 1) {
                        val singleCat = cats.first().id
                        if (currentCat != singleCat) {
                            handleSelectCategory(singleCat)
                        }
                    } else if (cats.isEmpty()) {
                        if (currentCat != null) {
                            handleSelectCategory(null)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(appError = "Failed to load categories: ${e.message}") }
            }
        }
    }

    private fun loadSavedDatasets() {
        savedDatasetsRepository?.let { repo ->
            viewModelScope.launch(defaultDispatcher) {
                try {
                    val datasets = repo.getAllDatasets()
                    _state.update { it.copy(savedDatasets = datasets) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Non-critical metadata
                }
            }
        }
    }

    /**
     * Dispatches user intents to handle UI interactions and state updates.
     *
     * @param intent The user intent to process.
     */
    fun onIntent(intent: Intent) {
        when (intent) {
            is Intent.SelectCategory -> handleSelectCategory(intent.categoryId)
            is Intent.SelectCountry -> handleSelectCountry(intent.country)
            is Intent.SelectCountryGroup -> handleSelectCountryGroup(intent.countryGroup)
            is Intent.SelectSection -> handleSelectSection(intent.section)
            is Intent.SelectCountryAndSection -> handleSelectCountryAndSection(intent.country, intent.section)
            is Intent.SaveSection -> handleSaveSection(intent.section)
            is Intent.DeleteSection -> handleDeleteSection(intent.sectionId)
            is Intent.SelectSet -> selectSet(intent.setId)
            is Intent.RunDiscovery -> runDiscovery()
            is Intent.CloseDiscoveryQueue -> _state.update { it.copy(isDiscoveryQueueOpen = false) }
            is Intent.ConfirmCandidate -> confirmCandidate(intent.candidate, intent.itemIds)
            is Intent.ConfirmAllCandidates -> confirmAllCandidates()
            is Intent.DismissCandidate -> dismissCandidate(intent.candidate)
            is Intent.SetEditingSet -> _state.update { it.copy(isEditingSet = intent.set != null, editingSet = intent.set) }
            is Intent.SaveSet -> saveSet(intent.set, intent.itemIds, intent.openMembers)
            is Intent.DeleteSet -> deleteSet(intent.id)
            is Intent.SetAddingValuation -> _state.update { it.copy(isAddingValuation = intent.isAdding) }
            is Intent.SaveValuation -> saveValuation(intent.valuation, intent.publishToPriceHistory)
            is Intent.DeleteValuation -> deleteValuation(intent.id)
            is Intent.AddItemToSet -> addItemToSet(intent.setId, intent.referenceItemId)
            is Intent.RemoveItemFromSet -> removeItemFromSet(intent.setId, intent.referenceItemId)
            is Intent.ClearError -> _state.update { it.copy(appError = null) }
            is Intent.ApplyAllocatedValuationsToPriceHistory -> applyAllocatedValuations(intent.setId)
            is Intent.SetAddingFromDataset -> {
                if (intent.isOpen) {
                    loadDatasets()
                }
                _state.update { it.copy(isAddFromDatasetDialogOpen = intent.isOpen) }
            }
            is Intent.AddItemsFromDataset -> addItemsFromDataset(intent.setId, intent.dataset)
            is Intent.SetAddingItems -> {
                if (intent.isOpen) {
                    loadDatasets()
                    loadCandidateItems(_state.value.selectedSet?.categoryId)
                }
                _state.update { it.copy(isAddItemsDialogOpen = intent.isOpen) }
            }
            is Intent.LoadCandidateItems -> {
                loadCandidateItems(intent.categoryId, intent.filterQuery, intent.sortQuery)
            }
            is Intent.AddItemsToSet -> addItemsToSet(intent.setId, intent.referenceItemIds)
            is Intent.MergeSets -> mergeSets(intent.targetSetId, intent.sourceSetId, intent.preserveTargetMetadata)
            is Intent.ClearStatusMessage -> _state.update { it.copy(statusMessage = null) }
            is Intent.Refresh -> loadSets(_state.value.selectedCategoryId)
            is Intent.AcquireSet -> {
                acquireSet(
                    lot = intent.lot,
                    itemAllocations = intent.itemAllocations,
                    locationId = intent.locationId,
                    conditionId = intent.conditionId,
                    quantity = intent.quantity,
                    onSuccess = intent.onSuccess,
                    onError = intent.onError,
                )
            }
        }
    }

    /**
     * Executes bulk set acquisition by inserting an [InventoryLotModel] and creating corresponding
     * physical [InventoryItemModel] entries with pro-rata allocated costs and fees.
     */
    fun acquireSet(
        lot: InventoryLotModel,
        itemAllocations: List<LotAllocationResult>,
        locationId: String?,
        conditionId: Long?,
        quantity: Int = 1,
        onSuccess: (String) -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        viewModelScope.launch(defaultDispatcher) {
            val invRepo = inventoryRepository
            if (invRepo == null) {
                onError("Inventory repository is unavailable")
                return@launch
            }
            try {
                invRepo.insertInventoryLot(lot)
                val newItems =
                    itemAllocations.map { alloc ->
                        InventoryItemModel(
                            id = "inv_" + generateUuidString(),
                            lotId = lot.id,
                            referenceItemId = alloc.itemId,
                            status = InventoryStatus.OWNED,
                            conditionId = conditionId,
                            customAttributes = "{}",
                            locationQuantities =
                                if (!locationId.isNullOrBlank()) {
                                    listOf(
                                        InventoryItemLocationQuantityModel(
                                            locationId = locationId,
                                            locationName = null,
                                            quantity = quantity.coerceAtLeast(1),
                                        ),
                                    )
                                } else {
                                    emptyList()
                                },
                            acquisitionDate = lot.acquisitionDate,
                            acquisitionDateNum = lot.acquisitionDateNum,
                            acquiredFrom = lot.seller,
                            financialDetails =
                                FinancialDetails(
                                    currency = lot.currency,
                                    purchasePrice = alloc.allocatedPurchasePrice,
                                    costAdditional = alloc.allocatedAdditionalCost,
                                ),
                        )
                    }
                invRepo.insertInventoryItems(newItems)
                loadSets(_state.value.selectedCategoryId)
                _state.value.selectedSet?.let { selSet ->
                    if (selSet.id == lot.catalogSetId) {
                        selectSet(selSet.id)
                    }
                }
                onSuccess("Acquired \"${lot.name}\" (${newItems.size} items added to inventory)")
            } catch (e: Exception) {
                OmnixLogger.e("SetsViewModel", "Error acquiring set: ${e.message}", e)
                onError(e.message ?: "Failed to acquire set")
            }
        }
    }

    private fun loadSets(categoryId: String?) {
        loadSetsJob?.cancel()
        loadSetsJob =
            viewModelScope.launch(defaultDispatcher) {
                _state.update { it.copy(isLoading = true) }
                try {
                    val flow =
                        if (categoryId == null) {
                            setRepository.getAllSets()
                        } else {
                            setRepository.getSetsByCategory(categoryId)
                        }

                    flow.collect { setList ->
                        val evaluated =
                            setList.map { set ->
                                SetCompletenessEvaluator.evaluate(set)
                            }
                        _state.update { current ->
                            val (filtered, grouped) =
                                filterAndGroupSets(
                                    evaluated,
                                    current.selectedCountryId,
                                    current.selectedCountryGroupId,
                                    current.selectedSectionId,
                                    current.catalogSections,
                                )
                            val updatedSelected =
                                current.selectedSet?.let { sel ->
                                    setList.find { it.id == sel.id } ?: sel
                                }
                            current.copy(
                                allSets = evaluated,
                                sets = filtered,
                                setsBySection = grouped,
                                selectedSet = updatedSelected,
                                isLoading = false,
                            )
                        }
                        val savedSetId = settingsRepository?.lastSelectedCollectibleSetId?.value?.ifBlank { null }
                        if (_state.value.selectedSet == null && savedSetId != null && setList.any { it.id == savedSetId }) {
                            selectSet(savedSetId)
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _state.update { it.copy(isLoading = false, appError = "Failed to load sets: ${e.message}") }
                }
            }
    }

    private fun selectSet(setId: String?) {
        observeSelectedSetJob?.cancel()
        settingsRepository?.updateLastSelectedCollectibleSetId(setId ?: "")
        if (setId == null) {
            _state.update {
                it.copy(
                    selectedSet = null,
                    selectedSetItems = emptyList(),
                    selectedSetValuations = emptyList(),
                    allocatedValues = emptyMap(),
                )
            }
            return
        }

        val isAlreadySelected = _state.value.selectedSet?.id == setId
        val cachedSet = _state.value.sets.firstOrNull { it.set.id == setId }?.set
        if (cachedSet != null) {
            _state.update {
                it.copy(
                    selectedSet = cachedSet,
                    selectedSetItems = if (isAlreadySelected) it.selectedSetItems else emptyList(),
                    selectedSetValuations = if (isAlreadySelected) it.selectedSetValuations else emptyList(),
                    allocatedValues = if (isAlreadySelected) it.allocatedValues else emptyMap(),
                )
            }
        }

        observeSelectedSetJob =
            viewModelScope.launch(defaultDispatcher) {
                try {
                    val initialSet = cachedSet ?: setRepository.getSetById(setId).firstOrNull()
                    if (initialSet == null) {
                        _state.update { it.copy(selectedSet = null) }
                        return@launch
                    }
                    if (_state.value.selectedSet == null) {
                        _state.update { it.copy(selectedSet = initialSet) }
                    }
                    observeSetItemsAndChanges(setId, initialSet)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _state.update { it.copy(appError = "Failed to select set: ${e.message}") }
                }
            }
    }

    private fun CoroutineScope.observeSetItemsAndChanges(
        setId: String,
        initialSet: CollectibleSetModel,
    ) {
        // Observe items
        launch {
            setRepository.getSetItems(setId).collect { items ->
                val baseSet = _state.value.selectedSet ?: initialSet
                val hasSubSets = _state.value.allSets.any { it.set.parentSetId == setId }
                val currentSet =
                    if (!hasSubSets) {
                        baseSet.copy(
                            memberItemsCount = items.size.toLong(),
                            ownedItemsCount = items.count { it.ownedQuantity > 0 }.toLong(),
                        )
                    } else {
                        baseSet
                    }
                val setVal = currentSet.latestValuationPrice ?: 0.0
                val distMode = currentSet.latestDistributionMode ?: "AUTO"
                val allocated =
                    if (setVal > 0.0) {
                        SetValuationEngine.distributeValuation(setVal, items, distMode)
                    } else {
                        emptyMap()
                    }
                val evaluated = SetCompletenessEvaluator.evaluate(currentSet, items)
                _state.update { currentState ->
                    val updatedAllSets =
                        currentState.allSets.map { res ->
                            if (res.set.id == setId) evaluated else res
                        }
                    val (filtered, grouped) =
                        filterAndGroupSets(
                            updatedAllSets,
                            currentState.selectedCountryId,
                            currentState.selectedCountryGroupId,
                            currentState.selectedSectionId,
                            currentState.catalogSections,
                        )
                    currentState.copy(
                        allSets = updatedAllSets,
                        sets = filtered,
                        setsBySection = grouped,
                        selectedSet = currentSet,
                        selectedSetItems = items,
                        allocatedValues = allocated,
                    )
                }
            }
        }

        // Observe set changes
        launch {
            setRepository.getSetById(setId).collect { updatedSet ->
                if (updatedSet != null) {
                    val currentItems = _state.value.selectedSetItems
                    val setVal = updatedSet.latestValuationPrice ?: 0.0
                    val distMode = updatedSet.latestDistributionMode ?: "AUTO"
                    val allocated =
                        if (setVal > 0.0) {
                            SetValuationEngine.distributeValuation(setVal, currentItems, distMode)
                        } else {
                            emptyMap()
                        }
                    val evaluated = SetCompletenessEvaluator.evaluate(updatedSet, currentItems)
                    _state.update { currentState ->
                        val updatedAllSets =
                            currentState.allSets.map { res ->
                                if (res.set.id == setId) evaluated else res
                            }
                        val (filtered, grouped) =
                            filterAndGroupSets(
                                updatedAllSets,
                                currentState.selectedCountryId,
                                currentState.selectedCountryGroupId,
                                currentState.selectedSectionId,
                                currentState.catalogSections,
                            )
                        currentState.copy(
                            allSets = updatedAllSets,
                            sets = filtered,
                            setsBySection = grouped,
                            selectedSet = updatedSet,
                            allocatedValues = allocated,
                        )
                    }
                }
            }
        }

        // Observe valuations
        launch {
            setRepository.getValuationsForSet(setId).collect { valuations ->
                _state.update { it.copy(selectedSetValuations = valuations) }
            }
        }
    }

    private fun runDiscovery() {
        viewModelScope.launch(defaultDispatcher) {
            _state.update {
                it.copy(
                    isRunningDiscovery = true,
                    discoveryProgressMessage = "Starting set discovery...",
                )
            }
            try {
                val candidates =
                    setRepository.discoverCandidates(_state.value.selectedCategoryId) { progress ->
                        _state.update { it.copy(discoveryProgressMessage = progress) }
                    }
                _state.update {
                    it.copy(
                        discoveryQueue = candidates,
                        isDiscoveryQueueOpen = true,
                        isRunningDiscovery = false,
                        discoveryProgressMessage = null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isRunningDiscovery = false,
                        discoveryProgressMessage = null,
                        appError = "Discovery failed: ${e.message}",
                    )
                }
            }
        }
    }

    private fun confirmCandidate(
        candidate: SuggestedSetCandidate,
        itemIds: List<String>,
    ) {
        viewModelScope.launch(defaultDispatcher) {
            try {
                setRepository.confirmDiscoveredSet(candidate, itemIds)
                _state.update {
                    it.copy(
                        discoveryQueue = it.discoveryQueue.filterNot { c -> c.name == candidate.name },
                    )
                }
                if (_state.value.discoveryQueue.isEmpty()) {
                    _state.update { it.copy(isDiscoveryQueueOpen = false) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(appError = "Failed to confirm set: ${e.message}") }
            }
        }
    }

    private fun confirmAllCandidates() {
        val candidates = _state.value.discoveryQueue
        if (candidates.isEmpty()) return
        viewModelScope.launch(defaultDispatcher) {
            try {
                val candidatePairs =
                    candidates.map { candidate ->
                        candidate to candidate.items.map { it.id }
                    }
                setRepository.confirmAllDiscoveredSets(candidatePairs)
                _state.update {
                    it.copy(
                        discoveryQueue = emptyList(),
                        isDiscoveryQueueOpen = false,
                        statusMessage = "Confirmed ${candidates.size} sets",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(appError = "Failed to confirm sets: ${e.message}") }
            }
        }
    }

    private fun dismissCandidate(candidate: SuggestedSetCandidate) {
        _state.update {
            val updated = it.discoveryQueue.filterNot { c -> c.name == candidate.name }
            it.copy(
                discoveryQueue = updated,
                isDiscoveryQueueOpen = updated.isNotEmpty(),
            )
        }
    }

    private fun saveSet(
        set: CollectibleSetModel,
        itemIds: List<String>?,
        openMembers: Boolean = false,
    ) {
        viewModelScope.launch(defaultDispatcher) {
            try {
                val wasSelected = _state.value.selectedSet?.id == set.id
                val setId = setRepository.saveSet(set)
                if (itemIds != null) {
                    setRepository.setItems(setId, itemIds)
                    if (set.sectionId != null) {
                        setRepository.assignSectionToSetItems(setId, set.sectionId)
                    }
                }
                _state.update { it.copy(isEditingSet = false, editingSet = null) }
                if (wasSelected || openMembers) {
                    selectSet(setId)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(appError = "Failed to save set: ${e.message}") }
            }
        }
    }

    private fun deleteSet(id: String) {
        if (_state.value.selectedSet?.id == id || settingsRepository?.lastSelectedCollectibleSetId?.value == id) {
            settingsRepository?.updateLastSelectedCollectibleSetId("")
            observeSelectedSetJob?.cancel()
        }
        viewModelScope.launch(defaultDispatcher) {
            try {
                setRepository.deleteSet(id)
                _state.update {
                    if (it.selectedSet?.id == id) {
                        it.copy(
                            selectedSet = null,
                            selectedSetItems = emptyList(),
                            selectedSetValuations = emptyList(),
                            allocatedValues = emptyMap(),
                        )
                    } else {
                        it
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(appError = "Failed to delete set: ${e.message}") }
            }
        }
    }

    private fun saveValuation(
        valuation: CollectibleSetValuationModel,
        publishToPriceHistory: Boolean = false,
    ) {
        viewModelScope.launch(defaultDispatcher) {
            try {
                setRepository.saveValuation(valuation)
                _state.update { it.copy(isAddingValuation = false) }
                // Refresh selected set
                selectSet(valuation.setId)
                if (publishToPriceHistory) {
                    val currentSet = _state.value.selectedSet ?: setRepository.getSetById(valuation.setId).firstOrNull()
                    val items = setRepository.getSetItems(valuation.setId).firstOrNull() ?: emptyList()
                    val allocated =
                        SetValuationEngine.distributeValuation(
                            setValuation = valuation.price,
                            items = items,
                            mode = valuation.distributionMode,
                        )
                    if (allocated.isNotEmpty() && currentSet != null) {
                        val count =
                            setRepository.applyAllocatedValuationsToPriceHistory(
                                setId = valuation.setId,
                                allocatedValues = allocated,
                                valuation = valuation,
                                setName = currentSet.name,
                            )
                        _state.update {
                            it.copy(
                                statusMessage = "Saved valuation and published $count allocated valuation(s) to reference item price history.",
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(appError = "Failed to save valuation: ${e.message}") }
            }
        }
    }

    private fun deleteValuation(id: String) {
        viewModelScope.launch(defaultDispatcher) {
            try {
                val currentSetId = _state.value.selectedSet?.id
                setRepository.deleteValuation(id)
                if (currentSetId != null) {
                    selectSet(currentSetId)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(appError = "Failed to delete valuation: ${e.message}") }
            }
        }
    }

    private fun addItemToSet(
        setId: String,
        referenceItemId: String,
    ) {
        viewModelScope.launch(defaultDispatcher) {
            try {
                setRepository.addItemToSet(setId, referenceItemId)
                selectSet(setId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(appError = "Failed to add item to set: ${e.message}") }
            }
        }
    }

    private fun removeItemFromSet(
        setId: String,
        referenceItemId: String,
    ) {
        viewModelScope.launch(defaultDispatcher) {
            try {
                _state.update { current ->
                    val isSelected = current.selectedSet?.id == setId
                    val remainingItems =
                        if (isSelected) {
                            current.selectedSetItems.filterNot { it.referenceItemId == referenceItemId }
                        } else {
                            current.selectedSetItems
                        }
                    val existingSetRes = current.allSets.find { it.set.id == setId }
                    if (existingSetRes != null) {
                        val hasSubSets = current.allSets.any { it.set.parentSetId == setId }
                        val newCount =
                            if (!hasSubSets && isSelected) {
                                remainingItems.size.toLong()
                            } else {
                                (existingSetRes.set.memberItemsCount - 1).coerceAtLeast(0)
                            }
                        val wasOwned =
                            if (isSelected) {
                                current.selectedSetItems.find { it.referenceItemId == referenceItemId }?.let { it.ownedQuantity > 0 } ?: false
                            } else {
                                false
                            }
                        val newOwnedCount =
                            if (!hasSubSets && isSelected) {
                                remainingItems.count { it.ownedQuantity > 0 }.toLong()
                            } else {
                                if (wasOwned) {
                                    (existingSetRes.set.ownedItemsCount - 1).coerceAtLeast(0)
                                } else {
                                    existingSetRes.set.ownedItemsCount
                                }
                            }
                        val updatedTargetSet =
                            existingSetRes.set.copy(
                                memberItemsCount = newCount,
                                ownedItemsCount = newOwnedCount,
                            )
                        val evaluated =
                            if (isSelected) {
                                SetCompletenessEvaluator.evaluate(updatedTargetSet, remainingItems)
                            } else {
                                SetCompletenessEvaluator.evaluate(updatedTargetSet)
                            }
                        val updatedAllSets =
                            current.allSets.map { res ->
                                if (res.set.id == setId) evaluated else res
                            }
                        val (filtered, grouped) =
                            filterAndGroupSets(
                                updatedAllSets,
                                current.selectedCountryId,
                                current.selectedCountryGroupId,
                                current.selectedSectionId,
                                current.catalogSections,
                            )
                        current.copy(
                            allSets = updatedAllSets,
                            sets = filtered,
                            setsBySection = grouped,
                            selectedSet = if (isSelected) updatedTargetSet else current.selectedSet,
                            selectedSetItems = remainingItems,
                        )
                    } else if (isSelected) {
                        val updatedSet =
                            current.selectedSet.copy(
                                memberItemsCount = remainingItems.size.toLong(),
                                ownedItemsCount = remainingItems.count { it.ownedQuantity > 0 }.toLong(),
                            )
                        current.copy(
                            selectedSet = updatedSet,
                            selectedSetItems = remainingItems,
                        )
                    } else {
                        current
                    }
                }
                setRepository.removeItemFromSet(setId, referenceItemId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(appError = "Failed to remove item from set: ${e.message}") }
            }
        }
    }

    private fun applyAllocatedValuations(setId: String) {
        viewModelScope.launch(defaultDispatcher) {
            try {
                val currentSet = _state.value.selectedSet ?: return@launch
                val latestValuation = _state.value.selectedSetValuations.firstOrNull()
                if (latestValuation == null) {
                    _state.update { it.copy(appError = "No set valuation available to publish.") }
                    return@launch
                }
                val allocated = _state.value.allocatedValues
                if (allocated.isEmpty()) {
                    _state.update { it.copy(appError = "No allocated item values to publish.") }
                    return@launch
                }
                val publishedCount =
                    setRepository.applyAllocatedValuationsToPriceHistory(
                        setId = setId,
                        allocatedValues = allocated,
                        valuation = latestValuation,
                        setName = currentSet.name,
                    )
                _state.update {
                    it.copy(
                        statusMessage = "Published $publishedCount allocated valuation(s) to reference item price history.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(appError = "Failed to publish valuations: ${e.message}") }
            }
        }
    }

    private fun addItemsFromDataset(
        setId: String,
        dataset: SavedDatasetModel,
    ) {
        viewModelScope.launch(defaultDispatcher) {
            try {
                _state.update { it.copy(isLoading = true, isAddFromDatasetDialogOpen = false) }
                val targetCategory = dataset.categoryId.ifBlank { _state.value.selectedCategoryId }
                val items =
                    referenceItemsRepository?.searchReferenceItemsPaged(
                        query = dataset.queryString,
                        limit = 10000L,
                        offset = 0L,
                        categoryId = targetCategory,
                        sortQuery = dataset.sortQuery,
                    )?.firstOrNull() ?: emptyList()

                if (items.isEmpty()) {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            appError = "Dataset '${dataset.name}' returned no matching catalog items.",
                        )
                    }
                    return@launch
                }

                items.forEach { item ->
                    setRepository.addItemToSet(setId, item.id)
                }

                selectSet(setId)
                _state.update {
                    it.copy(
                        isLoading = false,
                        statusMessage = "Added ${items.size} item(s) from dataset '${dataset.name}' to set.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        appError = "Failed to add items from dataset: ${e.message}",
                    )
                }
            }
        }
    }

    private fun loadDatasets() {
        savedDatasetsRepository?.let { repo ->
            viewModelScope.launch(defaultDispatcher) {
                try {
                    val datasets = repo.getAllDatasets()
                    _state.update { it.copy(savedDatasets = datasets) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Non-critical metadata
                }
            }
        }
    }

    private fun loadCandidateItems(
        categoryId: String?,
        filterQuery: String? = null,
        sortQuery: String? = null,
    ) {
        loadCandidatesJob?.cancel()
        loadCandidatesJob =
            viewModelScope.launch(defaultDispatcher) {
                try {
                    _state.update { it.copy(isLoadingCandidates = true) }
                    val targetCategory = categoryId?.takeIf { it.isNotBlank() } ?: _state.value.selectedCategoryId
                    val query = filterQuery ?: ""
                    val items =
                        referenceItemsRepository?.searchReferenceItemsPaged(
                            query = query,
                            limit = 2000L,
                            offset = 0L,
                            categoryId = targetCategory,
                            sortQuery = sortQuery,
                        )?.firstOrNull() ?: emptyList()

                    _state.update {
                        it.copy(
                            candidateItems = items,
                            isLoadingCandidates = false,
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _state.update {
                        it.copy(
                            isLoadingCandidates = false,
                            appError = "Failed to load catalog items: ${e.message}",
                        )
                    }
                }
            }
    }

    private fun addItemsToSet(
        setId: String,
        referenceItemIds: List<String>,
    ) {
        if (referenceItemIds.isEmpty()) return
        viewModelScope.launch(defaultDispatcher) {
            try {
                _state.update { it.copy(isLoading = true, isAddItemsDialogOpen = false) }
                referenceItemIds.forEach { itemId ->
                    setRepository.addItemToSet(setId, itemId)
                }
                selectSet(setId)
                _state.update {
                    it.copy(
                        isLoading = false,
                        statusMessage = "Added ${referenceItemIds.size} item(s) to set.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        appError = "Failed to add items to set: ${e.message}",
                    )
                }
            }
        }
    }

    private fun mergeSets(
        targetSetId: String,
        sourceSetId: String,
        preserveTargetMetadata: Boolean,
    ) {
        viewModelScope.launch(defaultDispatcher) {
            _state.update { it.copy(isLoading = true) }
            try {
                setRepository.mergeSets(targetSetId, sourceSetId, preserveTargetMetadata)
                _state.update {
                    it.copy(
                        isLoading = false,
                        statusMessage = "Sets merged successfully.",
                    )
                }
                loadSets(_state.value.selectedCategoryId)
                selectSet(targetSetId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                OmnixLogger.e("SetsViewModel", "Failed to merge sets: ${e.message}", e)
                _state.update {
                    it.copy(
                        isLoading = false,
                        appError = "Failed to merge sets: ${e.message}",
                    )
                }
            }
        }
    }

    /**
     * Retrieves autocomplete suggestions for a given field and prefix query in the context of candidate search.
     */
    suspend fun fetchFieldSuggestions(
        field: String,
        prefix: String,
        categoryId: String? = null,
    ): List<String> =
        referenceItemsRepository?.getFieldSuggestions(
            field = field,
            query = prefix,
            categoryId = categoryId ?: _state.value.selectedSet?.categoryId,
        ) ?: emptyList()

    /**
     * Retrieves the count of items matching a search query in the context of candidate search.
     */
    suspend fun fetchMatchCount(
        query: String,
        categoryId: String? = null,
    ): Long =
        referenceItemsRepository?.searchReferenceItemsCount(
            query = query,
            categoryId = categoryId ?: _state.value.selectedSet?.categoryId,
        )?.firstOrNull() ?: 0L

    /**
     * Retrieves distinct detail keys for dynamic detail search and sorting.
     */
    suspend fun getDistinctDetailKeys(categoryId: String? = null): List<String> =
        referenceItemsRepository?.getDistinctDetailKeys(
            categoryId = categoryId ?: _state.value.selectedSet?.categoryId,
        ) ?: emptyList()

    /**
     * Loads binary image bytes from the local database or storage repository for thumbnail display.
     *
     * @param id The image ID.
     * @return Decoded raw image byte array, or null if not available.
     */
    suspend fun loadImageBlob(id: String): ByteArray? = imageRepository?.getImageBlob(id)

    companion object {
        const val UNIVERSAL_COUNTRY_ID = "__universal__"

        val UniversalCountry =
            CountryModel(
                id = UNIVERSAL_COUNTRY_ID,
                name = "Other / Universal Sets",
                displayName = "Other / Universal Sets",
            )
    }
}
