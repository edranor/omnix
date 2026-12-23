package org.edranor.omnix.feature.inventory.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.feature.catalog.domain.parseDateToNum
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.inventory.domain.CertificationDetails
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
import org.edranor.omnix.feature.inventory.domain.InventoryFieldDefinition
import org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.referencedata.domain.CertificationServiceModel
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CertificationServicesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.ConditionsRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CurrenciesRepository
import org.edranor.omnix.feature.valuation.domain.ValuationBasis
import org.edranor.omnix.feature.valuation.domain.repository.ValuationRepository

/**
 * UI state for allocating or editing an inventory item.
 *
 * @property inventorySchema Dynamic schema fields for inventory items of the current category.
 * @property editingItem The inventory item currently loaded for editing, or null when creating a new allocation.
 * @property existingItems Existing inventory records associated with the reference item.
 * @property itemImages Images attached to the inventory item.
 * @property conditions Available condition grade definitions.
 * @property locations Available storage locations.
 * @property categoryId Optional category ID associated with the current item.
 * @property errorMessage Error message if an operation failed, or null.
 * @property saveCompleted Whether saving has completed successfully.
 * @property catalogItem Reference item in the catalog.
 * @property currencies Available currency codes for financial tracking.
 * @property baseCurrency Active portfolio base currency code.
 * @property certificationServices Available certification and grading services.
 * @property notes List of dated notes associated with this inventory item.
 */
data class InventoryAllocationViewState(
    val inventorySchema: List<InventoryFieldDefinition> = emptyList(),
    val editingItem: InventoryItemModel? = null,
    val existingItems: List<InventoryItemModel> = emptyList(),
    val itemImages: List<org.edranor.omnix.feature.inventory.domain.InventoryItemImageModel> = emptyList(),
    val conditions: List<ConditionModel> = emptyList(),
    val locations: List<LocationModel> = emptyList(),
    val categoryId: String? = null,
    val errorMessage: String? = null,
    val saveCompleted: Boolean = false,
    val catalogItem: org.edranor.omnix.feature.catalog.domain.ReferenceItemModel? = null,
    val currencies: List<String> = listOf("USD", "EUR", "GBP", "CAD", "AUD", "JPY", "CHF"),
    val baseCurrency: String = "USD",
    val certificationServices: List<CertificationServiceModel> = emptyList(),
    val notes: List<org.edranor.omnix.feature.notes.domain.ItemNoteModel> = emptyList(),
)

/**
 * User intents supported by [InventoryAllocationViewModel].
 */
sealed interface InventoryAllocationIntent {
    /** Saves or updates a note on the inventory item. */
    data class SaveNote(val note: org.edranor.omnix.feature.notes.domain.ItemNoteModel) : InventoryAllocationIntent

    /** Deletes a note from the inventory item. */
    data class DeleteNote(val noteId: String) : InventoryAllocationIntent

    /** Clears system-generated notes (either for this inventory item or across all items), preserving user notes. */
    data class ClearSystemNotes(
        val inventoryItemId: String,
        val clearAllItems: Boolean = false,
    ) : InventoryAllocationIntent

    /** Loads the inventory schema appropriate for the referenced catalog item. */
    data class LoadSchemaForReferenceItem(val referenceItemId: String) : InventoryAllocationIntent

    /** Loads an existing inventory item for editing. */
    data class LoadItemForEditing(val inventoryItemId: String) : InventoryAllocationIntent

    /** Allocates and saves a new inventory item. */
    data class AllocateItem(
        val referenceItemId: String,
        val status: InventoryStatus,
        val conditionId: Long?,
        val purchasePrice: Double? = null,
        val acquisitionDate: String? = null,
        val customAttributesMap: Map<String, String>,
        val locationQuantities: List<InventoryItemLocationQuantityModel>,
        val currentValue: Double? = null,
        val replacementValue: Double? = null,
        val acquiredFrom: String? = null,
        val soldPrice: Double? = null,
        val soldDate: String? = null,
        val dispositionNotes: String? = null,
        val currency: String = "USD",
        val costAdditional: Double? = 0.0,
        val originalPurchasePrice: Double? = null,
        val originalCurrency: String? = null,
        val soldTo: String? = null,
        val certService: String? = null,
        val certNumber: String? = null,
        val certGrade: String? = null,
        val certUrl: String? = null,
        val financialDetails: FinancialDetails? = null,
        val certification: CertificationDetails? = null,
        val valuationBasis: ValuationBasis? = null,
        val valuationNotes: String? = null,
        val valuationLocked: Boolean? = null,
        val specimenFormat: String = org.edranor.omnix.feature.inventory.domain.SpecimenFormat.SINGLE.name,
        val unitsPerSpecimen: Int = 1,
        val formatMultiplier: Double = 1.0,
    ) : InventoryAllocationIntent

    /** Updates an existing inventory item. */
    data class UpdateItem(
        val inventoryItemId: String,
        val referenceItemId: String?,
        val status: InventoryStatus,
        val conditionId: Long?,
        val purchasePrice: Double? = null,
        val acquisitionDate: String? = null,
        val customAttributesMap: Map<String, String>,
        val locationQuantities: List<InventoryItemLocationQuantityModel>,
        val currentValue: Double? = null,
        val replacementValue: Double? = null,
        val acquiredFrom: String? = null,
        val soldPrice: Double? = null,
        val soldDate: String? = null,
        val dispositionNotes: String? = null,
        val currency: String = "USD",
        val costAdditional: Double? = 0.0,
        val originalPurchasePrice: Double? = null,
        val originalCurrency: String? = null,
        val soldTo: String? = null,
        val certService: String? = null,
        val certNumber: String? = null,
        val certGrade: String? = null,
        val certUrl: String? = null,
        val financialDetails: FinancialDetails? = null,
        val certification: CertificationDetails? = null,
        val valuationBasis: ValuationBasis? = null,
        val valuationNotes: String? = null,
        val valuationLocked: Boolean? = null,
        val specimenFormat: String = org.edranor.omnix.feature.inventory.domain.SpecimenFormat.SINGLE.name,
        val unitsPerSpecimen: Int = 1,
        val formatMultiplier: Double = 1.0,
    ) : InventoryAllocationIntent

    /** Adds an image to the item being edited. */
    data class AddImage(val imageData: ByteArray, val caption: String? = null) : InventoryAllocationIntent

    /** Updates the caption of an image on the item being edited. */
    data class UpdateImageCaption(val imageId: String, val caption: String?) : InventoryAllocationIntent

    /** Deletes an image attached to the item being edited. */
    data class DeleteImage(val imageId: String) : InventoryAllocationIntent

    /** Designates an image as the primary image for the item being edited. */
    data class SetPrimaryImage(val imageId: String) : InventoryAllocationIntent

    /** Reorders images for the item being edited. */
    data class ReorderImages(val imageIds: List<String>) : InventoryAllocationIntent

    /** Creates a new physical storage location inline and invokes [onCreated] with its generated ID. */
    data class CreateLocation(
        val name: String,
        val type: String,
        val parentLocationId: String? = null,
        val onCreated: (String) -> Unit = {},
    ) : InventoryAllocationIntent

    /** Resets the view state for a clean allocation or edit session. */
    data object Reset : InventoryAllocationIntent
}

/**
 * Internal actions for state reductions within [InventoryAllocationViewModel].
 */
sealed interface InventoryAllocationAction {
    /** Updates the inventory schema in state. */
    data class SchemaLoaded(val schema: List<InventoryFieldDefinition>) : InventoryAllocationAction

    /** Updates the item being edited in state. */
    data class ItemLoaded(val item: InventoryItemModel?) : InventoryAllocationAction

    /** Updates the images for the item being edited in state. */
    data class ItemImagesLoaded(
        val images: List<org.edranor.omnix.feature.inventory.domain.InventoryItemImageModel>,
    ) : InventoryAllocationAction

    /** Updates the available conditions in state. */
    data class ConditionsLoaded(val conditions: List<ConditionModel>) : InventoryAllocationAction

    /** Updates the available locations in state. */
    data class LocationsLoaded(val locations: List<LocationModel>) : InventoryAllocationAction

    /** Updates the available currencies in state. */
    data class CurrenciesLoaded(
        val currencies: List<String>,
        val baseCurrency: String? = null,
    ) : InventoryAllocationAction

    /** Updates the active portfolio base currency in state. */
    data class BaseCurrencyLoaded(val baseCurrency: String) : InventoryAllocationAction

    /** Updates the available certification services in state. */
    data class CertificationServicesLoaded(
        val services: List<CertificationServiceModel>,
    ) : InventoryAllocationAction

    /** Sets or clears validation error message in state. */
    data class SetErrorMessage(val error: String?) : InventoryAllocationAction

    /** Signals that an item allocation or update has successfully finished saving. */
    object SaveCompleted : InventoryAllocationAction

    /** Resets the save completion flag and clears any error message. */
    object ResetSaveState : InventoryAllocationAction
}

/**
 * ViewModel managing allocation, editing, and attribute serialization for physical inventory items.
 *
 * @param inventoryRepository Repository for querying and persisting inventory items.
 * @param conditionsRepository Repository for condition grading definitions.
 * @param referenceItemsRepository Repository for catalog reference items.
 * @param categoriesRepository Repository for category definitions and schema configurations.
 * @param imageRepository Optional repository for querying image blobs.
 * @param currenciesRepository Optional repository for querying currency rates.
 * @param certificationServicesRepository Optional repository for querying certification services.
 * @param itemNotesRepository Optional repository for querying and managing item notes.
 * @param valuationRepository Optional repository for persisting valuation provenance and lock state.
 */
class InventoryAllocationViewModel(
    private val inventoryRepository: InventoryRepository,
    private val conditionsRepository: ConditionsRepository,
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val categoriesRepository: CategoriesRepository,
    imageRepository: ImageRepository? = null,
    private val currenciesRepository: CurrenciesRepository? = null,
    private val certificationServicesRepository: CertificationServicesRepository? = null,
    itemNotesRepository: org.edranor.omnix.feature.notes.domain.repository.ItemNotesRepository? = null,
    private val valuationRepository: ValuationRepository? = null,
) : ViewModel() {
    private val imageRepository: ImageRepository? = imageRepository
    private val itemNotesRepository: org.edranor.omnix.feature.notes.domain.repository.ItemNotesRepository? = itemNotesRepository

    private val jsonParser = org.edranor.omnix.core.serialization.AppJson

    private val _state = MutableStateFlow(InventoryAllocationViewState())

    /**
     * Flow of the allocation view state.
     */
    val state: StateFlow<InventoryAllocationViewState> = _state.asStateFlow()

    private var locationsJob: kotlinx.coroutines.Job? = null
    private var certificationServicesJob: kotlinx.coroutines.Job? = null
    private var imagesJob: kotlinx.coroutines.Job? = null
    private var notesJob: kotlinx.coroutines.Job? = null

    private fun loadLocationsForCategory(categoryId: String?) {
        locationsJob?.cancel()
        locationsJob =
            viewModelScope.launch {
                val flow =
                    if (categoryId != null) {
                        inventoryRepository.getLocationViewsByCategoryId(categoryId)
                    } else {
                        inventoryRepository.getAllLocationViews()
                    }
                flow.collect { list ->
                    _state.update { reduce(it, InventoryAllocationAction.LocationsLoaded(list)) }
                }
            }
    }

    private fun loadCertificationServicesForCategory(categoryId: String?) {
        certificationServicesJob?.cancel()
        certificationServicesJob =
            viewModelScope.launch {
                val repo = certificationServicesRepository ?: return@launch
                repo.getCertificationServicesForCategory(categoryId).collect { list ->
                    _state.update { reduce(it, InventoryAllocationAction.CertificationServicesLoaded(list)) }
                }
            }
    }

    init {
        viewModelScope.launch {
            conditionsRepository.getAllConditions(-1, 0).collect { conditions ->
                _state.update { reduce(it, InventoryAllocationAction.ConditionsLoaded(conditions)) }
            }
        }
        viewModelScope.launch {
            inventoryRepository.getAllCurrencies().collect { currList ->
                if (currList.isNotEmpty()) {
                    val base = currList.first()
                    _state.update { reduce(it, InventoryAllocationAction.CurrenciesLoaded(currList, base)) }
                }
            }
        }
        viewModelScope.launch {
            inventoryRepository.getBaseCurrency().collect { baseCurr ->
                if (!baseCurr.isNullOrBlank()) {
                    _state.update { reduce(it, InventoryAllocationAction.BaseCurrencyLoaded(baseCurr)) }
                }
            }
        }
        loadLocationsForCategory(null)
        loadCertificationServicesForCategory(null)
    }

    /**
     * Processes an [InventoryAllocationIntent] to load schemas, items, or persist allocations.
     *
     * @param intent The allocation intent to process.
     */
    fun processIntent(intent: InventoryAllocationIntent) {
        when (intent) {
            is InventoryAllocationIntent.Reset -> {
                imagesJob?.cancel()
                notesJob?.cancel()
                _state.update {
                    it.copy(
                        editingItem = null,
                        existingItems = emptyList(),
                        itemImages = emptyList(),
                        notes = emptyList(),
                        categoryId = null,
                        errorMessage = null,
                        saveCompleted = false,
                    )
                }
            }
            is InventoryAllocationIntent.LoadSchemaForReferenceItem -> loadSchemaForReferenceItem(intent.referenceItemId)
            is InventoryAllocationIntent.LoadItemForEditing -> loadItemForEditing(intent.inventoryItemId)
            is InventoryAllocationIntent.SaveNote -> saveNote(intent.note)
            is InventoryAllocationIntent.DeleteNote -> deleteNote(intent.noteId)
            is InventoryAllocationIntent.ClearSystemNotes -> clearSystemNotes(intent.inventoryItemId, intent.clearAllItems)
            is InventoryAllocationIntent.AddImage -> addImage(intent.imageData, intent.caption)
            is InventoryAllocationIntent.UpdateImageCaption -> updateImageCaption(intent.imageId, intent.caption)
            is InventoryAllocationIntent.DeleteImage -> deleteImage(intent.imageId)
            is InventoryAllocationIntent.SetPrimaryImage -> setPrimaryImage(intent.imageId)
            is InventoryAllocationIntent.ReorderImages -> reorderImages(intent.imageIds)
            is InventoryAllocationIntent.CreateLocation ->
                createLocation(intent.name, intent.type, intent.parentLocationId, intent.onCreated)
            is InventoryAllocationIntent.AllocateItem ->
                viewModelScope.launch {
                    try {
                        allocateItem(intent)
                        _state.update {
                            reduce(
                                reduce(it, InventoryAllocationAction.SetErrorMessage(null)),
                                InventoryAllocationAction.SaveCompleted,
                            )
                        }
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _state.update { reduce(it, InventoryAllocationAction.SetErrorMessage(e.message)) }
                    }
                }
            is InventoryAllocationIntent.UpdateItem ->
                viewModelScope.launch {
                    try {
                        updateItem(intent)
                        _state.update {
                            reduce(
                                reduce(it, InventoryAllocationAction.SetErrorMessage(null)),
                                InventoryAllocationAction.SaveCompleted,
                            )
                        }
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _state.update { reduce(it, InventoryAllocationAction.SetErrorMessage(e.message)) }
                    }
                }
        }
    }

    private fun reduce(
        state: InventoryAllocationViewState,
        action: InventoryAllocationAction,
    ): InventoryAllocationViewState {
        return when (action) {
            is InventoryAllocationAction.SchemaLoaded -> state.copy(inventorySchema = action.schema)
            is InventoryAllocationAction.ItemLoaded -> state.copy(editingItem = action.item)
            is InventoryAllocationAction.ItemImagesLoaded -> state.copy(itemImages = action.images)
            is InventoryAllocationAction.ConditionsLoaded -> state.copy(conditions = action.conditions)
            is InventoryAllocationAction.LocationsLoaded -> state.copy(locations = action.locations)
            is InventoryAllocationAction.CurrenciesLoaded -> {
                val resolvedBase =
                    action.baseCurrency
                        ?: if (state.baseCurrency == "USD" && action.currencies.isNotEmpty()) {
                            action.currencies.first()
                        } else {
                            state.baseCurrency
                        }
                state.copy(
                    currencies = action.currencies,
                    baseCurrency = resolvedBase,
                )
            }
            is InventoryAllocationAction.BaseCurrencyLoaded -> state.copy(baseCurrency = action.baseCurrency)
            is InventoryAllocationAction.CertificationServicesLoaded -> state.copy(certificationServices = action.services)
            is InventoryAllocationAction.SetErrorMessage -> state.copy(errorMessage = action.error)
            is InventoryAllocationAction.SaveCompleted -> state.copy(saveCompleted = true)
            is InventoryAllocationAction.ResetSaveState -> state.copy(saveCompleted = false, errorMessage = null)
        }
    }

    private fun loadSchemaForReferenceItem(referenceItemId: String) {
        _state.update { reduce(it, InventoryAllocationAction.ResetSaveState) }
        viewModelScope.launch {
            val item = referenceItemsRepository.getReferenceItemById(referenceItemId).firstOrNull()
            val catId = item?.categoryId
            val existing = inventoryRepository.getInventoryItemsForReferenceItem(referenceItemId).firstOrNull() ?: emptyList()
            _state.update { it.copy(categoryId = catId?.value, catalogItem = item, existingItems = existing) }
            loadLocationsForCategory(catId?.value)
            loadCertificationServicesForCategory(catId?.value)
            if (catId != null) {
                val category = categoriesRepository.getCategoryById(catId.value)
                val schemaStr = category?.inventorySchemaDefinition ?: "[]"
                try {
                    val decoded = jsonParser.decodeFromString<List<InventoryFieldDefinition>>(schemaStr)
                    _state.update { reduce(it, InventoryAllocationAction.SchemaLoaded(decoded)) }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _state.update { reduce(it, InventoryAllocationAction.SchemaLoaded(emptyList())) }
                }
            }
        }
    }

    private fun loadItemForEditing(inventoryItemId: String) {
        imagesJob?.cancel()
        notesJob?.cancel()
        _state.update {
            it.copy(
                editingItem = null,
                itemImages = emptyList(),
                notes = emptyList(),
                errorMessage = null,
                saveCompleted = false,
            )
        }
        imagesJob =
            viewModelScope.launch {
                inventoryRepository.getImagesForInventoryItem(inventoryItemId).collect { images ->
                    _state.update { reduce(it, InventoryAllocationAction.ItemImagesLoaded(images)) }
                }
            }
        notesJob =
            viewModelScope.launch {
                itemNotesRepository?.getNotesForInventoryItem(inventoryItemId)?.collect { notes ->
                    _state.update { it.copy(notes = notes) }
                }
            }
        viewModelScope.launch {
            val item = inventoryRepository.getInventoryItemById(inventoryItemId).firstOrNull()
            _state.update { reduce(it, InventoryAllocationAction.ItemLoaded(item)) }
            item?.referenceItemId?.let { loadSchemaForReferenceItem(it) }
        }
    }

    private fun saveNote(note: org.edranor.omnix.feature.notes.domain.ItemNoteModel) {
        viewModelScope.launch {
            try {
                itemNotesRepository?.saveInventoryItemNote(note)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { reduce(it, InventoryAllocationAction.SetErrorMessage("Failed to save note: ${e.message}")) }
            }
        }
    }

    private fun deleteNote(noteId: String) {
        viewModelScope.launch {
            try {
                itemNotesRepository?.deleteInventoryItemNote(noteId)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { reduce(it, InventoryAllocationAction.SetErrorMessage("Failed to delete note: ${e.message}")) }
            }
        }
    }

    private fun clearSystemNotes(
        inventoryItemId: String,
        clearAllItems: Boolean,
    ) {
        viewModelScope.launch {
            try {
                if (clearAllItems) {
                    itemNotesRepository?.deleteAllSystemNotes()
                } else {
                    itemNotesRepository?.deleteSystemNotesForInventoryItem(inventoryItemId)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { reduce(it, InventoryAllocationAction.SetErrorMessage("Failed to clear system notes: ${e.message}")) }
            }
        }
    }

    private suspend fun allocateItem(intent: InventoryAllocationIntent.AllocateItem) {
        validateInventoryInputs(
            status = intent.status,
            locationQuantities = intent.locationQuantities,
            purchasePrice = intent.purchasePrice,
            costAdditional = intent.costAdditional,
            originalPurchasePrice = intent.originalPurchasePrice,
            currentValue = intent.currentValue,
            replacementValue = intent.replacementValue,
            soldPrice = intent.soldPrice,
            certService = intent.certService,
            certNumber = intent.certNumber,
            certGrade = intent.certGrade,
            certUrl = intent.certUrl,
            hasExplicitCertification = intent.certification != null,
        )
        val customAttributesJson = serializeAttributes(intent.customAttributesMap)
        val financialDetails =
            resolveFinancialDetails(
                explicitFinancialDetails = intent.financialDetails,
                currency = intent.currency,
                purchasePrice = intent.purchasePrice,
                costAdditional = intent.costAdditional,
                originalPurchasePrice = intent.originalPurchasePrice,
                originalCurrency = intent.originalCurrency,
                currentValue = intent.currentValue,
                replacementValue = intent.replacementValue,
                soldPrice = intent.soldPrice,
                specimenFormat = intent.specimenFormat,
                unitsPerSpecimen = intent.unitsPerSpecimen,
                formatMultiplier = intent.formatMultiplier,
            )
        val certification =
            resolveCertificationDetails(
                explicitCertification = intent.certification,
                certService = intent.certService,
                certNumber = intent.certNumber,
                certGrade = intent.certGrade,
                certUrl = intent.certUrl,
            )

        if (intent.status == InventoryStatus.WANTED &&
            tryMergeExistingWanted(intent, customAttributesJson, financialDetails, certification)
        ) {
            return
        }

        val newItemId = "inv_" + generateUuidString()
        val newItem =
            InventoryItemModel(
                id = newItemId,
                referenceItemId = intent.referenceItemId,
                conditionId = intent.conditionId,
                status = intent.status,
                customAttributes = customAttributesJson,
                locationQuantities = intent.locationQuantities,
                financialDetails = financialDetails,
                certification = certification,
                acquisitionDate = intent.acquisitionDate,
                acquisitionDateNum = parseDateToNum(intent.acquisitionDate),
                acquiredFrom = intent.acquiredFrom,
                soldDate = intent.soldDate,
                soldDateNum = parseDateToNum(intent.soldDate),
                soldTo = intent.soldTo,
                dispositionNotes = intent.dispositionNotes,
            )
        inventoryRepository.insertInventoryItem(newItem)
        persistValuationProvenance(
            inventoryItemId = newItemId,
            currentValue = intent.currentValue,
            currency = intent.currency,
            valuationBasis = intent.valuationBasis,
            valuationNotes = intent.valuationNotes,
            valuationLocked = intent.valuationLocked,
            defaultLocked = false,
        )

        persistStagedImages(newItemId)
    }

    private suspend fun tryMergeExistingWanted(
        intent: InventoryAllocationIntent.AllocateItem,
        customAttributesJson: String,
        financialDetails: FinancialDetails?,
        certification: CertificationDetails?,
    ): Boolean {
        val existingItems =
            inventoryRepository.getInventoryItemsForReferenceItem(intent.referenceItemId).firstOrNull() ?: emptyList()
        val existingWanted =
            existingItems.firstOrNull { existing ->
                existing.status == InventoryStatus.WANTED &&
                    hasSameSpecifications(existing, intent.conditionId, intent.customAttributesMap)
            } ?: return false

        val updatedItem =
            existingWanted.copy(
                conditionId = intent.conditionId ?: existingWanted.conditionId,
                customAttributes = customAttributesJson,
                locationQuantities = intent.locationQuantities.ifEmpty { existingWanted.locationQuantities },
                financialDetails = financialDetails ?: existingWanted.financialDetails,
                certification = certification ?: existingWanted.certification,
                acquisitionDate = intent.acquisitionDate ?: existingWanted.acquisitionDate,
                acquisitionDateNum = parseDateToNum(intent.acquisitionDate) ?: existingWanted.acquisitionDateNum,
                acquiredFrom = intent.acquiredFrom ?: existingWanted.acquiredFrom,
                dispositionNotes = intent.dispositionNotes ?: existingWanted.dispositionNotes,
            )
        inventoryRepository.updateInventoryItem(updatedItem)
        persistValuationProvenance(
            inventoryItemId = updatedItem.id,
            currentValue = intent.currentValue,
            currency = intent.currency,
            valuationBasis = intent.valuationBasis,
            valuationNotes = intent.valuationNotes,
            valuationLocked = intent.valuationLocked,
            defaultLocked = existingWanted.valuationLocked,
        )
        return true
    }

    private suspend fun persistStagedImages(inventoryItemId: String) {
        val stagedImages = _state.value.itemImages
        stagedImages.forEach { staged ->
            val imageData = staged.imageData
            if (imageData != null) {
                inventoryRepository.insertInventoryItemImage(
                    inventoryItemId = inventoryItemId,
                    imageData = imageData,
                    originalFilename = staged.originalFilename,
                    caption = staged.caption,
                    isPrimary = staged.isPrimary == 1L,
                )
            }
        }
    }

    private suspend fun updateItem(intent: InventoryAllocationIntent.UpdateItem) {
        validateInventoryInputs(
            status = intent.status,
            locationQuantities = intent.locationQuantities,
            purchasePrice = intent.purchasePrice,
            costAdditional = intent.costAdditional,
            originalPurchasePrice = intent.originalPurchasePrice,
            currentValue = intent.currentValue,
            replacementValue = intent.replacementValue,
            soldPrice = intent.soldPrice,
            certService = intent.certService,
            certNumber = intent.certNumber,
            certGrade = intent.certGrade,
            certUrl = intent.certUrl,
            hasExplicitCertification = intent.certification != null,
        )
        val customAttributesJson = serializeAttributes(intent.customAttributesMap)
        val financialDetails =
            resolveFinancialDetails(
                explicitFinancialDetails = intent.financialDetails,
                currency = intent.currency,
                purchasePrice = intent.purchasePrice,
                costAdditional = intent.costAdditional,
                originalPurchasePrice = intent.originalPurchasePrice,
                originalCurrency = intent.originalCurrency,
                currentValue = intent.currentValue,
                replacementValue = intent.replacementValue,
                soldPrice = intent.soldPrice,
                specimenFormat = intent.specimenFormat,
                unitsPerSpecimen = intent.unitsPerSpecimen,
                formatMultiplier = intent.formatMultiplier,
            )
        val certification =
            resolveCertificationDetails(
                explicitCertification = intent.certification,
                certService = intent.certService,
                certNumber = intent.certNumber,
                certGrade = intent.certGrade,
                certUrl = intent.certUrl,
            )
        val updatedItem =
            InventoryItemModel(
                id = intent.inventoryItemId,
                referenceItemId = intent.referenceItemId,
                conditionId = intent.conditionId,
                status = intent.status,
                customAttributes = customAttributesJson,
                locationQuantities = intent.locationQuantities,
                financialDetails = financialDetails,
                certification = certification,
                acquisitionDate = intent.acquisitionDate,
                acquisitionDateNum = parseDateToNum(intent.acquisitionDate),
                acquiredFrom = intent.acquiredFrom,
                soldDate = intent.soldDate,
                soldDateNum = parseDateToNum(intent.soldDate),
                soldTo = intent.soldTo,
                dispositionNotes = intent.dispositionNotes,
            )
        inventoryRepository.updateInventoryItem(updatedItem)
        persistValuationProvenance(
            inventoryItemId = intent.inventoryItemId,
            currentValue = intent.currentValue,
            currency = intent.currency,
            valuationBasis = intent.valuationBasis,
            valuationNotes = intent.valuationNotes,
            valuationLocked = intent.valuationLocked,
            defaultLocked = _state.value.editingItem?.valuationLocked ?: false,
        )
    }

    @Suppress("LongParameterList")
    private suspend fun persistValuationProvenance(
        inventoryItemId: String,
        currentValue: Double?,
        currency: String,
        valuationBasis: ValuationBasis?,
        valuationNotes: String?,
        valuationLocked: Boolean?,
        defaultLocked: Boolean,
    ) {
        val repo = valuationRepository ?: return
        val effectiveLocked = valuationLocked ?: defaultLocked
        if (valuationBasis != null && currentValue != null) {
            repo.applyInventoryValuation(
                inventoryItemId = inventoryItemId,
                value = currentValue,
                currencyCode = currency,
                basis = valuationBasis,
                reviewedAt = "",
                locked = effectiveLocked,
                notes = valuationNotes,
                recordHistory = true,
            )
        } else if (valuationLocked != null) {
            repo.setInventoryValuationLocked(
                inventoryItemId = inventoryItemId,
                locked = effectiveLocked,
            )
        }
    }

    @Suppress("LongParameterList")
    private fun validateInventoryInputs(
        status: InventoryStatus,
        locationQuantities: List<InventoryItemLocationQuantityModel>,
        purchasePrice: Double?,
        costAdditional: Double?,
        originalPurchasePrice: Double?,
        currentValue: Double?,
        replacementValue: Double?,
        soldPrice: Double?,
        certService: String?,
        certNumber: String?,
        certGrade: String?,
        certUrl: String?,
        hasExplicitCertification: Boolean,
    ) {
        require(
            status == InventoryStatus.WANTED ||
                status == InventoryStatus.SOLD ||
                status == InventoryStatus.TRADED ||
                locationQuantities.any { it.locationId.isNotBlank() && it.quantity > 0 },
        ) {
            "Location is required when allocating inventory item"
        }
        require(purchasePrice == null || purchasePrice >= 0.0) { "Purchase price cannot be negative" }
        require(costAdditional == null || costAdditional >= 0.0) { "Additional costs cannot be negative" }
        require(originalPurchasePrice == null || originalPurchasePrice >= 0.0) { "Original purchase price cannot be negative" }
        require(currentValue == null || currentValue >= 0.0) { "Current value cannot be negative" }
        require(replacementValue == null || replacementValue >= 0.0) { "Replacement value cannot be negative" }
        require(soldPrice == null || soldPrice >= 0.0) { "Sold price cannot be negative" }

        val hasAnyCert = listOf(certService, certNumber, certGrade, certUrl).any { !it.isNullOrBlank() }
        if (!hasExplicitCertification && hasAnyCert) {
            require(!certService.isNullOrBlank() && !certNumber.isNullOrBlank()) {
                "Certification requires both a grading service and certification number"
            }
        }
    }

    @Suppress("LongParameterList")
    private fun resolveFinancialDetails(
        explicitFinancialDetails: FinancialDetails?,
        currency: String,
        purchasePrice: Double?,
        costAdditional: Double?,
        originalPurchasePrice: Double?,
        originalCurrency: String?,
        currentValue: Double?,
        replacementValue: Double?,
        soldPrice: Double?,
        specimenFormat: String = org.edranor.omnix.feature.inventory.domain.SpecimenFormat.SINGLE.name,
        unitsPerSpecimen: Int = 1,
        formatMultiplier: Double = 1.0,
    ): FinancialDetails? {
        if (explicitFinancialDetails != null) return explicitFinancialDetails
        val normalizedFormat =
            org.edranor.omnix.feature.inventory.domain.SpecimenFormat.fromCode(specimenFormat).name
        val safeUnits = unitsPerSpecimen.coerceAtLeast(1)
        val safeFormatMult = formatMultiplier.coerceAtLeast(0.0)
        val hasCustomFormat =
            normalizedFormat != org.edranor.omnix.feature.inventory.domain.SpecimenFormat.SINGLE.name ||
                safeUnits != 1 ||
                safeFormatMult != 1.0
        val hasFinancials =
            hasCustomFormat ||
                listOf(
                    purchasePrice,
                    currentValue,
                    replacementValue,
                    soldPrice,
                    originalPurchasePrice,
                    originalCurrency,
                ).any { it != null } || currency != "USD" || (costAdditional != null && costAdditional > 0.0)

        if (!hasFinancials) return null

        val purchaseVal = purchasePrice
        val additionalVal = costAdditional ?: 0.0
        val totalCost = (purchaseVal ?: 0.0) + additionalVal

        return FinancialDetails(
            currency = currency,
            purchasePrice = purchasePrice,
            originalPurchasePrice = originalPurchasePrice,
            originalCurrency = originalCurrency,
            costAdditional = costAdditional ?: 0.0,
            currentValue = currentValue,
            replacementValue = replacementValue,
            soldPrice = soldPrice,
            realizedGainLoss = soldPrice?.let { it - totalCost },
            unrealizedGainLoss = currentValue?.let { it - totalCost },
            specimenFormat = normalizedFormat,
            unitsPerSpecimen = safeUnits,
            formatMultiplier = safeFormatMult,
        )
    }

    private fun resolveCertificationDetails(
        explicitCertification: CertificationDetails?,
        certService: String?,
        certNumber: String?,
        certGrade: String?,
        certUrl: String?,
    ): CertificationDetails? {
        if (explicitCertification != null) return explicitCertification
        if (!certService.isNullOrBlank() && !certNumber.isNullOrBlank()) {
            return CertificationDetails(
                service = certService.trim(),
                certNumber = certNumber.trim(),
                grade = certGrade?.trim()?.takeIf { it.isNotBlank() },
                url = certUrl?.trim()?.takeIf { it.isNotBlank() },
            )
        }
        return null
    }

    private fun serializeAttributes(map: Map<String, String>): String {
        return kotlinx.serialization.json.buildJsonObject {
            map.forEach { (key, value) ->
                if (value.isNotBlank()) {
                    put(key, kotlinx.serialization.json.JsonPrimitive(value))
                }
            }
        }.toString()
    }

    /**
     * Parses a serialized JSON string representing custom inventory attributes into a key-value map.
     *
     * @param jsonStr The serialized JSON attribute string.
     * @return Map of attribute names to their string values.
     */
    fun parseCustomAttributes(jsonStr: String?): Map<String, String> {
        if (jsonStr.isNullOrBlank()) return emptyMap()
        return try {
            val parsed = jsonParser.parseToJsonElement(jsonStr)
            if (parsed !is kotlinx.serialization.json.JsonObject) return emptyMap()
            parsed.mapValues { (_, v) ->
                if (v is kotlinx.serialization.json.JsonPrimitive) v.content else v.toString().replace("\"", "")
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyMap()
        }
    }

    internal fun hasSameSpecifications(
        existing: InventoryItemModel,
        targetConditionId: Long?,
        targetAttributesMap: Map<String, String>,
    ): Boolean {
        if (existing.conditionId != targetConditionId) return false
        val existingAttrs = parseCustomAttributes(existing.customAttributes).filterValues { it.isNotBlank() }
        val targetAttrs = targetAttributesMap.filterValues { it.isNotBlank() }
        return existingAttrs == targetAttrs
    }

    private fun createLocation(
        name: String,
        type: String,
        parentLocationId: String?,
        onCreated: (String) -> Unit,
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return
        viewModelScope.launch {
            try {
                val location =
                    LocationModel(
                        id = "loc_" + generateUuidString(),
                        categoryId = null,
                        parentLocationId = parentLocationId,
                        type = type.trim().ifBlank { "Album" },
                        name = trimmedName,
                        children = emptyList(),
                    )
                inventoryRepository.insertLocation(location)
                onCreated(location.id)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    reduce(it, InventoryAllocationAction.SetErrorMessage(e.message ?: "Failed to create location"))
                }
            }
        }
    }

    private fun addImage(
        imageData: ByteArray,
        caption: String?,
    ) {
        val item = _state.value.editingItem
        if (item == null) {
            val stagedId = "staged_" + generateUuidString()
            val isFirst = _state.value.itemImages.isEmpty()
            val newImage =
                org.edranor.omnix.feature.inventory.domain.InventoryItemImageModel(
                    id = stagedId,
                    inventoryItemId = "",
                    originalFilename = null,
                    imageData = imageData,
                    isPrimary = if (isFirst) 1L else 0L,
                    sortOrder = _state.value.itemImages.size.toLong(),
                    createdAt = null,
                    caption = caption,
                )
            _state.update { it.copy(itemImages = it.itemImages + newImage) }
            return
        }
        viewModelScope.launch {
            try {
                inventoryRepository.insertInventoryItemImage(
                    inventoryItemId = item.id,
                    imageData = imageData,
                    caption = caption,
                )
            } catch (e: Exception) {
                _state.update { reduce(it, InventoryAllocationAction.SetErrorMessage("Failed to add image: ${e.message}")) }
            }
        }
    }

    private fun updateImageCaption(
        imageId: String,
        caption: String?,
    ) {
        val item = _state.value.editingItem
        if (item == null) {
            _state.update { current ->
                current.copy(
                    itemImages =
                        current.itemImages.map {
                            if (it.id == imageId) it.copy(caption = caption) else it
                        },
                )
            }
            return
        }
        viewModelScope.launch {
            try {
                inventoryRepository.updateInventoryItemImageCaption(imageId, caption)
            } catch (e: Exception) {
                _state.update { reduce(it, InventoryAllocationAction.SetErrorMessage("Failed to update caption: ${e.message}")) }
            }
        }
    }

    private fun deleteImage(imageId: String) {
        val item = _state.value.editingItem
        if (item == null) {
            _state.update { current ->
                val remaining = current.itemImages.filterNot { it.id == imageId }
                val updated =
                    if (remaining.isNotEmpty() && remaining.none { it.isPrimary == 1L }) {
                        remaining.mapIndexed { index, img ->
                            if (index == 0) img.copy(isPrimary = 1L) else img
                        }
                    } else {
                        remaining
                    }
                current.copy(itemImages = updated)
            }
            return
        }
        viewModelScope.launch {
            try {
                inventoryRepository.deleteInventoryItemImage(imageId)
            } catch (e: Exception) {
                _state.update { reduce(it, InventoryAllocationAction.SetErrorMessage("Failed to delete image: ${e.message}")) }
            }
        }
    }

    private fun setPrimaryImage(imageId: String) {
        val item = _state.value.editingItem
        if (item == null) {
            _state.update { current ->
                current.copy(
                    itemImages =
                        current.itemImages.map {
                            it.copy(isPrimary = if (it.id == imageId) 1L else 0L)
                        },
                )
            }
            return
        }
        viewModelScope.launch {
            try {
                inventoryRepository.setInventoryItemImagePrimary(item.id, imageId)
            } catch (e: Exception) {
                _state.update { reduce(it, InventoryAllocationAction.SetErrorMessage("Failed to set primary image: ${e.message}")) }
            }
        }
    }

    private fun reorderImages(imageIds: List<String>) {
        val item = _state.value.editingItem
        if (item == null) {
            _state.update { current ->
                val imageMap = current.itemImages.associateBy { it.id }
                val ordered =
                    imageIds.mapNotNull { imageMap[it] }.mapIndexed { index, img ->
                        img.copy(sortOrder = index.toLong())
                    }
                current.copy(itemImages = ordered)
            }
            return
        }
        viewModelScope.launch {
            try {
                inventoryRepository.reorderInventoryItemImages(item.id, imageIds)
            } catch (e: Exception) {
                _state.update { reduce(it, InventoryAllocationAction.SetErrorMessage("Failed to reorder images: ${e.message}")) }
            }
        }
    }

    /**
     * Loads raw image binary blob data by its ID.
     */
    suspend fun loadImageBlob(id: String): ByteArray? {
        return imageRepository?.getImageBlob(id)
    }
}
