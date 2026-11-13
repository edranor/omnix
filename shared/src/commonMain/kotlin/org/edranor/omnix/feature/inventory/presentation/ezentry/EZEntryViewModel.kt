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

package org.edranor.omnix.feature.inventory.presentation.ezentry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.utils.DocumentScannerProvider
import org.edranor.omnix.core.utils.PlatformDocumentScannerProvider
import org.edranor.omnix.core.utils.ScannerDeviceInfo
import org.edranor.omnix.core.utils.cropImageCenterSquare
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.core.utils.readClipboardImageBytes
import org.edranor.omnix.core.utils.rotateImage90Clockwise
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.api.ActiveItemTracker
import org.edranor.omnix.feature.api.ApiServer
import org.edranor.omnix.feature.api.ApiServerStatus
import org.edranor.omnix.feature.catalog.ui.DroppedImageFile
import org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager
import org.edranor.omnix.feature.inventory.domain.InventoryLotModel
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.inventory.domain.ezentry.BritishCoinConcordanceResolver
import org.edranor.omnix.feature.inventory.domain.ezentry.CatalogSource
import org.edranor.omnix.feature.inventory.domain.ezentry.EZEntryStickyDefaults
import org.edranor.omnix.feature.inventory.domain.ezentry.EZEntrySubmission
import org.edranor.omnix.feature.inventory.domain.ezentry.EZEntrySubmitResult
import org.edranor.omnix.feature.inventory.domain.ezentry.EZEntrySubmitUseCase
import org.edranor.omnix.feature.inventory.domain.ezentry.IntakeMatchCandidate
import org.edranor.omnix.feature.inventory.domain.ezentry.IntakeQueryTokenizer
import org.edranor.omnix.feature.inventory.domain.ezentry.IntakeSanitizerRegistry
import org.edranor.omnix.feature.inventory.domain.ezentry.NumistaReferenceResolver
import org.edranor.omnix.feature.inventory.domain.ezentry.ResolvedCatalogReference
import org.edranor.omnix.feature.inventory.domain.ezentry.SanitizedIntakeDraft
import org.edranor.omnix.feature.inventory.domain.ezentry.SpecimenPhotoDraft
import org.edranor.omnix.feature.inventory.domain.ezentry.getEZEntryStickyDefaults
import org.edranor.omnix.feature.inventory.domain.ezentry.getNumistaApiKey
import org.edranor.omnix.feature.inventory.domain.ezentry.saveEZEntryStickyDefaults
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.ConditionsRepository

/**
 * UI state for Omnix EZEntry rapid-fire intake modal.
 */
data class EZEntryUiState(
    val categories: List<CategoryModel> = emptyList(),
    val selectedCategoryId: String? = null,
    val locations: List<LocationModel> = emptyList(),
    val selectedLocationId: String? = null,
    val newLocationName: String = "",
    val lots: List<InventoryLotModel> = emptyList(),
    val selectedLotId: String? = null,
    val currency: String = "EUR",
    val conditionOptions: List<ConditionModel> = emptyList(),
    val rawQuery: String = "",
    val sanitizedDraft: SanitizedIntakeDraft = SanitizedIntakeDraft(""),
    val matchCandidates: List<IntakeMatchCandidate> = emptyList(),
    val selectedCandidate: IntakeMatchCandidate? = null,
    val resolvedExternalDetails: ResolvedCatalogReference? = null,
    val isManualMode: Boolean = false,
    val manualCountry: String = "",
    val manualCountryCode: String = "",
    val manualYear: String = "",
    val manualFaceValue: String = "",
    val manualTitle: String = "",
    val manualAdditionalText: String = "",
    val manualCatalogNumber: String = "",
    val conditionId: Long? = null,
    val conditionCode: String = "",
    val conditionName: String = "",
    val showCertification: Boolean = false,
    val certService: String = "NGC",
    val certNumber: String = "",
    val certGrade: String = "",
    val purchasePriceText: String = "",
    val askingPriceText: String = "",
    val sellerNotes: String = "",
    val specimenPhotos: List<SpecimenPhotoDraft> = emptyList(),
    val isSearchingLocal: Boolean = false,
    val isSearchingNumista: Boolean = false,
    val hasNumistaApiKey: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
    val lastAdded: EZEntrySubmitResult? = null,
    val cameraBridgeUrl: String? = null,
    val availableLanIps: List<String> = emptyList(),
    val selectedLanIp: String? = null,
    val scannerSupported: Boolean = PlatformDocumentScannerProvider.isSupported,
    val availableScanners: List<ScannerDeviceInfo> = emptyList(),
    val selectedScannerId: String? = null,
    val scannerDpi: Int = 300,
    val isRefreshingScanners: Boolean = false,
    val isScanningDocument: Boolean = false,
    val focusResetCounter: Int = 0,
) {
    val selectedCategory: CategoryModel?
        get() = categories.firstOrNull { it.id == selectedCategoryId } ?: categories.firstOrNull()

    val effectiveCountry: String
        get() = manualCountry.ifBlank { selectedCandidate?.countryName ?: sanitizedDraft.countryName.orEmpty() }

    val effectiveYear: Long?
        get() = manualYear.toLongOrNull() ?: selectedCandidate?.issueYear ?: sanitizedDraft.issueYear

    val effectiveFaceValue: String
        get() = manualFaceValue.ifBlank { selectedCandidate?.faceValue ?: sanitizedDraft.faceValue.orEmpty() }

    val effectiveTitle: String
        get() = manualTitle.ifBlank { selectedCandidate?.title ?: sanitizedDraft.title.orEmpty() }

    val effectiveAdditionalText: String
        get() = manualAdditionalText.ifBlank { selectedCandidate?.additionalText ?: sanitizedDraft.additionalText.orEmpty() }

    val askingPrice: Double?
        get() = askingPriceText.replace(",", ".").toDoubleOrNull()

    val purchasePrice: Double?
        get() = purchasePriceText.replace(",", ".").toDoubleOrNull()

    val canPublishDirect: Boolean
        get() = specimenPhotos.isNotEmpty() && (askingPrice ?: 0.0) > 0.0 && !isSubmitting

    val isTitleRedundantWarning: Boolean
        get() {
            val t = manualTitle.trim()
            if (t.isEmpty()) return false
            var stripped = t.lowercase()
            effectiveCountry.lowercase().takeIf { it.isNotEmpty() }?.let { stripped = stripped.replace(it, "") }
            effectiveYear?.toString()?.let { stripped = stripped.replace(it, "") }
            effectiveFaceValue.lowercase().takeIf { it.isNotEmpty() }?.let { stripped = stripped.replace(it, "") }
            return stripped.replace(Regex("""[\s,.\-/]+"""), "").isEmpty()
        }
}

/**
 * ViewModel powering Omnix EZEntry live sanitization, local + concordance + Numista search,
 * high-res specimen photo editing, and atomic intake + Storefront Direct publishing.
 */
@OptIn(FlowPreview::class)
class EZEntryViewModel(
    private val categoriesRepository: CategoriesRepository,
    private val conditionsRepository: ConditionsRepository,
    private val gradingDefaultsManager: CategoryGradingDefaultsManager,
    private val inventoryRepository: InventoryRepository,
    private val settingsRepository: SettingsRepository,
    private val intakeQueryTokenizer: IntakeQueryTokenizer,
    private val britishCoinConcordanceResolver: BritishCoinConcordanceResolver,
    private val numistaReferenceResolver: NumistaReferenceResolver,
    private val submitUseCase: EZEntrySubmitUseCase,
    private val activeItemTracker: ActiveItemTracker? = null,
    private val apiServer: ApiServer? = null,
    private val documentScanner: DocumentScannerProvider = PlatformDocumentScannerProvider,
) : ViewModel() {
    private val _state = MutableStateFlow(EZEntryUiState(scannerSupported = documentScanner.isSupported))
    val state: StateFlow<EZEntryUiState> = _state.asStateFlow()

    private var allConditions: List<ConditionModel> = emptyList()
    private var numistaSearchJob: Job? = null

    init {
        loadReferenceData()
        observeQueryForLocalSearch()
        observeApiServer()
        refreshCameraBridgeUrl()
    }

    private fun observeApiServer() {
        val srv = apiServer ?: return
        viewModelScope.launch {
            srv.status.collect { refreshCameraBridgeUrl() }
        }
        viewModelScope.launch {
            srv.boundPort.collect { refreshCameraBridgeUrl() }
        }
    }

    /**
     * Registers this ViewModel to receive wireless smartphone photos via `/camera` & `/api/upload-photo`.
     */
    fun bindSpecimenPhotoBridge() {
        activeItemTracker?.setSpecimenPhotoReceiver { bytes, filename ->
            viewModelScope.launch(Dispatchers.Main) {
                appendPhoto(bytes, filename)
                _state.update { it.copy(statusMessage = "Received mobile photo: $filename", errorMessage = null) }
            }
        }
        refreshCameraBridgeUrl()
    }

    /**
     * Unregisters the transient EZEntry specimen photo receiver when the dialog closes.
     */
    fun unbindSpecimenPhotoBridge() {
        activeItemTracker?.setSpecimenPhotoReceiver(null)
    }

    /** Refreshes the LAN camera bridge URL, candidate IPs, and Numista API key availability in UI state. */
    fun refreshCameraBridgeUrl() {
        val srv = apiServer
        val ips =
            if (srv != null && srv.status.value == ApiServerStatus.RUNNING) {
                srv.availableLanIpAddresses.ifEmpty {
                    listOfNotNull(srv.localIpAddress?.takeIf { it.isNotBlank() })
                }
            } else {
                emptyList()
            }
        _state.update { current ->
            val chosenIp =
                current.selectedLanIp?.takeIf { it in ips }
                    ?: ips.firstOrNull()
                    ?: srv?.localIpAddress?.takeIf { it.isNotBlank() }
            val url =
                if (srv != null && srv.status.value == ApiServerStatus.RUNNING) {
                    val effectiveIp = chosenIp ?: "127.0.0.1"
                    "http://$effectiveIp:${srv.boundPort.value}/camera?mode=clip&itemId=__ezentry__"
                } else {
                    null
                }
            current.copy(
                cameraBridgeUrl = url,
                availableLanIps = ips,
                selectedLanIp = chosenIp,
                scannerSupported = documentScanner.isSupported,
                hasNumistaApiKey = settingsRepository.getNumistaApiKey().isNotBlank(),
            )
        }
    }

    /** Selects a specific local IPv4 address for the wireless camera bridge QR and URL. */
    fun selectCameraBridgeIp(ip: String) {
        if (ip.isBlank()) return
        _state.update { it.copy(selectedLanIp = ip) }
        refreshCameraBridgeUrl()
    }

    /** Enables and starts the local API server on the configured port for wireless phone capture. */
    fun startCameraBridgeServer() {
        val port = settingsRepository.apiServerPort.value
        settingsRepository.updateApiServerEnabled(true)
        apiServer?.start(port)
        refreshCameraBridgeUrl()
    }

    /** Discovers connected SANE/WIA flatbed or document scanners into UI state. */
    fun refreshScanners() {
        if (!documentScanner.isSupported) return
        _state.update { it.copy(isRefreshingScanners = true, errorMessage = null) }
        viewModelScope.launch {
            documentScanner
                .listScanners()
                .onSuccess { devices ->
                    _state.update { current ->
                        val chosenId =
                            current.selectedScannerId?.takeIf { id -> devices.any { it.id == id } }
                                ?: devices.firstOrNull()?.id
                        current.copy(
                            availableScanners = devices,
                            selectedScannerId = chosenId,
                            isRefreshingScanners = false,
                        )
                    }
                }.onFailure { err ->
                    _state.update {
                        it.copy(
                            isRefreshingScanners = false,
                            errorMessage = err.message ?: "Failed to discover scanners.",
                        )
                    }
                }
        }
    }

    /** Selects the active hardware scanner device identifier and persists sticky defaults. */
    fun selectScanner(deviceId: String) {
        if (deviceId.isBlank()) return
        _state.update { it.copy(selectedScannerId = deviceId, errorMessage = null) }
        persistStickyDefaults()
    }

    /** Updates the target scan resolution in DPI and persists sticky defaults. */
    fun selectScannerDpi(dpi: Int) {
        _state.update { it.copy(scannerDpi = dpi.coerceIn(75, 2400), errorMessage = null) }
        persistStickyDefaults()
    }

    /** Triggers a scan from the selected flatbed/document scanner and appends the specimen photo. */
    fun scanSpecimenFromScanner() {
        if (!documentScanner.isSupported) return
        val snapshot = _state.value
        if (snapshot.isScanningDocument) return
        val scannerId = snapshot.selectedScannerId
        if (scannerId.isNullOrBlank()) {
            _state.update { it.copy(errorMessage = "Select a scanner device first.") }
            return
        }
        val dpi = snapshot.scannerDpi
        val scannerName =
            snapshot.availableScanners.firstOrNull { it.id == scannerId }?.displayName ?: scannerId
        _state.update { it.copy(isScanningDocument = true, errorMessage = null, statusMessage = null) }
        viewModelScope.launch {
            documentScanner
                .scanImage(deviceId = scannerId, dpi = dpi)
                .onSuccess { jpegBytes ->
                    appendPhoto(jpegBytes, "scan-${dpi}dpi.jpg")
                    _state.update {
                        it.copy(
                            isScanningDocument = false,
                            statusMessage = "Scanned from $scannerName ($dpi DPI)",
                        )
                    }
                }.onFailure { err ->
                    _state.update {
                        it.copy(
                            isScanningDocument = false,
                            errorMessage = err.message ?: "Flatbed scan failed.",
                        )
                    }
                }
        }
    }

    private fun loadReferenceData() {
        viewModelScope.launch {
            val sticky = settingsRepository.getEZEntryStickyDefaults()
            val cats = categoriesRepository.getAllCategories(100, 0).firstOrNull().orEmpty()
            val locs = inventoryRepository.getAllLocations().firstOrNull().orEmpty()
            val lots = inventoryRepository.getAllInventoryLots().firstOrNull().orEmpty()
            allConditions = conditionsRepository.getAllConditions(1000, 0).firstOrNull().orEmpty()

            val chosenCatId =
                sticky.categoryId?.takeIf { id -> cats.any { it.id == id } }
                    ?: cats.firstOrNull { it.code.equals("COINS", ignoreCase = true) }?.id
                    ?: cats.firstOrNull()?.id

            val chosenLocId =
                sticky.locationId?.takeIf { id -> locs.any { it.id == id } }
                    ?: locs.firstOrNull()?.id

            val chosenLotId =
                sticky.lotId?.takeIf { id -> lots.any { it.id == id } }

            val cat = cats.firstOrNull { it.id == chosenCatId }
            val filteredConditions = filterConditionsForCategory(cat)

            _state.update { current ->
                current.copy(
                    categories = cats,
                    selectedCategoryId = chosenCatId,
                    locations = locs,
                    selectedLocationId = chosenLocId,
                    lots = lots,
                    selectedLotId = chosenLotId,
                    currency = sticky.currency,
                    selectedScannerId = current.selectedScannerId ?: sticky.scannerDeviceId,
                    scannerDpi = sticky.scannerDpi,
                    conditionOptions = filteredConditions,
                    hasNumistaApiKey = settingsRepository.getNumistaApiKey().isNotBlank(),
                )
            }
            if (documentScanner.isSupported) {
                refreshScanners()
            }
        }
    }

    private fun observeQueryForLocalSearch() {
        viewModelScope.launch {
            _state
                .map { Triple(it.rawQuery, it.selectedCategoryId, it.sanitizedDraft) }
                .distinctUntilChanged()
                .debounce(220L)
                .collect { (query, categoryId, draft) ->
                    if (query.isBlank()) {
                        _state.update {
                            it.copy(
                                matchCandidates = emptyList(),
                                isSearchingLocal = false,
                            )
                        }
                        return@collect
                    }
                    _state.update { it.copy(isSearchingLocal = true) }
                    val cat = _state.value.categories.firstOrNull { it.id == categoryId }
                    val catCode = cat?.code ?: cat?.name.orEmpty()
                    val localHits = intakeQueryTokenizer.searchLocalCatalog(query, draft, categoryId)
                    val concordanceHits = britishCoinConcordanceResolver.search(draft, catCode)
                    val merged =
                        (localHits + concordanceHits)
                            .sortedByDescending { it.score }
                            .take(15)

                    _state.update { st ->
                        val autoSelected =
                            if (st.selectedCandidate == null && merged.isNotEmpty() && !st.isManualMode) {
                                merged.first()
                            } else {
                                st.selectedCandidate
                            }
                        st.copy(
                            matchCandidates = merged,
                            selectedCandidate = autoSelected,
                            isSearchingLocal = false,
                        )
                    }
                }
        }
    }

    /** Updates the raw quick-entry query string and re-runs sanitization and condition matching. */
    fun updateRawQuery(newQuery: String) {
        val cat = _state.value.selectedCategory
        val sanitizer = IntakeSanitizerRegistry.forCategory(cat?.code ?: cat?.name)
        val draft = sanitizer.sanitize(newQuery)
        _state.update { st ->
            val matchedCondition =
                if (!draft.conditionCode.isNullOrBlank()) {
                    st.conditionOptions.firstOrNull { it.code.equals(draft.conditionCode, ignoreCase = true) }
                } else {
                    null
                }
            st.copy(
                rawQuery = newQuery,
                sanitizedDraft = draft,
                selectedCandidate = null,
                resolvedExternalDetails = null,
                conditionCode = matchedCondition?.code ?: draft.conditionCode ?: st.conditionCode,
                conditionId = matchedCondition?.id ?: if (draft.conditionCode != null) null else st.conditionId,
                conditionName = matchedCondition?.description ?: st.conditionName,
                errorMessage = null,
            )
        }
    }

    /** Selects an inventory category and re-sanitizes the current query for that category. */
    fun selectCategory(categoryId: String) {
        val cat = _state.value.categories.firstOrNull { it.id == categoryId }
        val filteredConds = filterConditionsForCategory(cat)
        val sanitizer = IntakeSanitizerRegistry.forCategory(cat?.code ?: cat?.name)
        val reDraft = sanitizer.sanitize(_state.value.rawQuery)
        _state.update {
            it.copy(
                selectedCategoryId = categoryId,
                conditionOptions = filteredConds,
                sanitizedDraft = reDraft,
                selectedCandidate = null,
                resolvedExternalDetails = null,
            )
        }
        persistStickyDefaults()
    }

    /** Selects an existing storage location and persists sticky intake defaults. */
    fun selectLocation(locationId: String?) {
        _state.update { it.copy(selectedLocationId = locationId, newLocationName = "") }
        persistStickyDefaults()
    }

    /** Updates the inline new location name input. */
    fun updateNewLocationName(name: String) {
        _state.update { it.copy(newLocationName = name) }
    }

    /** Selects a purchase lot or clears the lot selection and persists sticky defaults. */
    fun selectLot(lotId: String?) {
        _state.update { it.copy(selectedLotId = lotId) }
        persistStickyDefaults()
    }

    /** Updates the active pricing currency and persists sticky defaults. */
    fun updateCurrency(currency: String) {
        _state.update { it.copy(currency = currency) }
        persistStickyDefaults()
    }

    /** Selects a catalog match candidate and fetches full Numista details when applicable. */
    fun selectCandidate(candidate: IntakeMatchCandidate) {
        _state.update {
            it.copy(
                selectedCandidate = candidate,
                isManualMode = false,
                errorMessage = null,
            )
        }
        if (candidate.source == CatalogSource.NUMISTA) {
            viewModelScope.launch {
                val detail = numistaReferenceResolver.fetchDetails(candidate.id)
                if (detail != null) {
                    _state.update { st ->
                        if (st.selectedCandidate?.id == candidate.id) {
                            st.copy(resolvedExternalDetails = detail)
                        } else {
                            st
                        }
                    }
                }
            }
        }
    }

    /** Enables or disables manual catalog entry mode, pre-filling blank fields from the draft. */
    fun toggleManualMode(enabled: Boolean) {
        _state.update { st ->
            if (enabled) {
                st.copy(
                    isManualMode = true,
                    selectedCandidate = null,
                    manualCountry = st.manualCountry.ifBlank { st.sanitizedDraft.countryName.orEmpty() },
                    manualCountryCode = st.manualCountryCode.ifBlank { st.sanitizedDraft.countryCode.orEmpty() },
                    manualYear = st.manualYear.ifBlank { st.sanitizedDraft.issueYear?.toString().orEmpty() },
                    manualFaceValue = st.manualFaceValue.ifBlank { st.sanitizedDraft.faceValue.orEmpty() },
                    manualTitle = st.manualTitle.ifBlank { st.sanitizedDraft.title.orEmpty() },
                    manualAdditionalText = st.manualAdditionalText.ifBlank { st.sanitizedDraft.additionalText.orEmpty() },
                    manualCatalogNumber = st.manualCatalogNumber.ifBlank { st.sanitizedDraft.catalogNumber.orEmpty() },
                )
            } else {
                st.copy(isManualMode = false)
            }
        }
    }

    /** Updates one or more manual catalog override fields in the intake state. */
    fun updateManualFields(
        country: String? = null,
        year: String? = null,
        faceValue: String? = null,
        title: String? = null,
        additionalText: String? = null,
        catalogNumber: String? = null,
    ) {
        _state.update { st ->
            st.copy(
                manualCountry = country ?: st.manualCountry,
                manualYear = year ?: st.manualYear,
                manualFaceValue = faceValue ?: st.manualFaceValue,
                manualTitle = title ?: st.manualTitle,
                manualAdditionalText = additionalText ?: st.manualAdditionalText,
                manualCatalogNumber = catalogNumber ?: st.manualCatalogNumber,
            )
        }
    }

    /** Selects a physical condition grade for the specimen. */
    fun selectCondition(condition: ConditionModel) {
        _state.update {
            it.copy(
                conditionId = condition.id,
                conditionCode = condition.code,
                conditionName = condition.description ?: condition.code,
            )
        }
    }

    /** Toggles visibility of the third-party certification fields. */
    fun toggleCertificationRow() {
        _state.update { it.copy(showCertification = !it.showCertification) }
    }

    /** Updates optional third-party certification service, serial number, and grade fields. */
    fun updateCertification(
        service: String? = null,
        number: String? = null,
        grade: String? = null,
    ) {
        _state.update {
            it.copy(
                certService = service ?: it.certService,
                certNumber = number ?: it.certNumber,
                certGrade = grade ?: it.certGrade,
            )
        }
    }

    /** Updates purchase price, asking price, and seller notes text fields. */
    fun updatePricingAndNotes(
        purchasePriceText: String? = null,
        askingPriceText: String? = null,
        sellerNotes: String? = null,
    ) {
        _state.update {
            it.copy(
                purchasePriceText = purchasePriceText ?: it.purchasePriceText,
                askingPriceText = askingPriceText ?: it.askingPriceText,
                sellerNotes = sellerNotes ?: it.sellerNotes,
            )
        }
    }

    /** Triggers an on-demand Numista catalog search using the sanitized intake draft. */
    fun searchNumista() {
        val st = _state.value
        val key = settingsRepository.getNumistaApiKey()
        if (key.isBlank()) {
            _state.update {
                it.copy(
                    hasNumistaApiKey = false,
                    errorMessage = "Numista API key not configured. Add it in Settings → Local API & Integrations.",
                )
            }
            return
        }
        numistaSearchJob?.cancel()
        numistaSearchJob =
            viewModelScope.launch {
                _state.update { it.copy(isSearchingNumista = true, hasNumistaApiKey = true, errorMessage = null) }
                val catCode = st.selectedCategory?.code ?: st.selectedCategory?.name ?: "COINS"
                val remoteHits = numistaReferenceResolver.search(st.sanitizedDraft, catCode)
                _state.update { cur ->
                    val nonNumista = cur.matchCandidates.filter { it.source != CatalogSource.NUMISTA }
                    val merged = (nonNumista + remoteHits).sortedByDescending { it.score }
                    cur.copy(
                        matchCandidates = merged,
                        isSearchingNumista = false,
                        statusMessage =
                            if (remoteHits.isEmpty()) {
                                "No Numista matches found for \"${st.rawQuery}\""
                            } else {
                                "Loaded ${remoteHits.size} Numista result(s)"
                            },
                    )
                }
            }
    }

    /** Appends externally dropped specimen image files to the current photo list. */
    fun addDroppedPhotos(files: List<DroppedImageFile>) {
        if (files.isEmpty()) return
        _state.update { st ->
            val appended =
                files.map { f ->
                    SpecimenPhotoDraft(
                        id = generateUuidString(),
                        bytes = f.bytes,
                        filename = f.filename,
                    )
                }
            st.copy(specimenPhotos = st.specimenPhotos + appended, errorMessage = null)
        }
    }

    /** Appends a single encoded specimen photo to the current photo list. */
    fun appendPhoto(
        bytes: ByteArray,
        filename: String = "specimen.jpg",
    ) {
        _state.update { st ->
            st.copy(
                specimenPhotos = st.specimenPhotos + SpecimenPhotoDraft(generateUuidString(), bytes, filename),
                errorMessage = null,
            )
        }
    }

    /** Pastes an image from the system clipboard as a specimen photo, returning whether one was found. */
    fun pasteClipboardPhoto(): Boolean {
        val bytes = readClipboardImageBytes() ?: return false
        appendPhoto(bytes, "clipboard-specimen.jpg")
        return true
    }

    /** Rotates the identified specimen photo 90 degrees clockwise in place. */
    fun rotatePhotoClockwise(photoId: String) {
        viewModelScope.launch {
            val target = _state.value.specimenPhotos.firstOrNull { it.id == photoId } ?: return@launch
            val rotated = withContext(Dispatchers.Default) { rotateImage90Clockwise(target.bytes) } ?: return@launch
            _state.update { st ->
                st.copy(
                    specimenPhotos = st.specimenPhotos.map { if (it.id == photoId) it.copy(bytes = rotated) else it },
                )
            }
        }
    }

    /** Center-crops the identified specimen photo into a square in place. */
    fun cropPhotoSquare(photoId: String) {
        viewModelScope.launch {
            val target = _state.value.specimenPhotos.firstOrNull { it.id == photoId } ?: return@launch
            val cropped = withContext(Dispatchers.Default) { cropImageCenterSquare(target.bytes) } ?: return@launch
            _state.update { st ->
                st.copy(
                    specimenPhotos = st.specimenPhotos.map { if (it.id == photoId) it.copy(bytes = cropped) else it },
                )
            }
        }
    }

    /** Swaps the order of the first two specimen photos (obverse and reverse). */
    fun swapFirstTwoPhotos() {
        _state.update { st ->
            if (st.specimenPhotos.size < 2) return@update st
            val mutable = st.specimenPhotos.toMutableList()
            val first = mutable[0]
            mutable[0] = mutable[1]
            mutable[1] = first
            st.copy(specimenPhotos = mutable)
        }
    }

    /** Moves the identified specimen photo to the primary (first) slot. */
    fun makePrimaryPhoto(photoId: String) {
        _state.update { st ->
            val idx = st.specimenPhotos.indexOfFirst { it.id == photoId }
            if (idx <= 0) return@update st
            val mutable = st.specimenPhotos.toMutableList()
            val target = mutable.removeAt(idx)
            mutable.add(0, target)
            st.copy(specimenPhotos = mutable)
        }
    }

    /** Removes the identified specimen photo from the draft list. */
    fun removePhoto(photoId: String) {
        _state.update { st ->
            st.copy(specimenPhotos = st.specimenPhotos.filterNot { it.id == photoId })
        }
    }

    /** Submits the current intake draft to inventory and optionally publishes a Direct Storefront listing. */
    fun submit(publishToStorefront: Boolean) {
        val st = _state.value
        val catId = st.selectedCategory?.id
        if (catId == null) {
            _state.update { it.copy(errorMessage = "Please select a category.") }
            return
        }
        if (st.isSubmitting) return

        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, errorMessage = null, statusMessage = null) }
            val submission = buildSubmission(st, catId, publishToStorefront)
            val res = submitUseCase.execute(submission)
            if (res.isSuccess) {
                handleSubmitSuccess(st, res.getOrThrow())
            } else {
                val err = res.exceptionOrNull()?.message ?: "Failed to save item"
                OmnixLogger.w("EZEntryViewModel", "Submit failed: $err")
                _state.update { it.copy(isSubmitting = false, errorMessage = err) }
            }
        }
    }

    private fun buildSubmission(
        st: EZEntryUiState,
        catId: String,
        publishToStorefront: Boolean,
    ): EZEntrySubmission {
        val draft = st.sanitizedDraft
        val cand = if (st.isManualMode) null else st.selectedCandidate
        val country = st.manualCountry.trim().takeIf { it.isNotEmpty() } ?: cand?.countryName ?: draft.countryName
        val countryCode = st.manualCountryCode.trim().takeIf { it.isNotEmpty() } ?: cand?.countryCode ?: draft.countryCode
        val year = st.manualYear.trim().toLongOrNull() ?: cand?.issueYear ?: draft.issueYear
        val faceVal = st.manualFaceValue.trim().takeIf { it.isNotEmpty() } ?: cand?.faceValue ?: draft.faceValue
        val title = st.manualTitle.trim().takeIf { it.isNotEmpty() } ?: cand?.title ?: draft.title
        val additional = st.manualAdditionalText.trim().takeIf { it.isNotEmpty() } ?: cand?.additionalText ?: draft.additionalText
        val catalogNum = st.manualCatalogNumber.trim().takeIf { it.isNotEmpty() } ?: draft.catalogNumber ?: cand?.catalogCode
        return EZEntrySubmission(
            categoryId = catId,
            categoryCode = st.selectedCategory?.code,
            categoryName = st.selectedCategory?.name,
            locationId = st.selectedLocationId,
            newLocationName = st.newLocationName.trim().takeIf { it.isNotEmpty() },
            lotId = st.selectedLotId,
            currency = st.currency,
            selectedCandidate = cand,
            resolvedExternalDetails = st.resolvedExternalDetails,
            countryName = country,
            countryCode = countryCode,
            issueYear = year,
            faceValue = faceVal,
            faceValueNum = draft.faceValueNum ?: cand?.faceValueNum,
            title = title,
            additionalText = additional,
            catalogNumber = catalogNum,
            catalogPublisher = draft.catalogPublisher,
            conditionId = st.conditionId,
            conditionCode = st.conditionCode.trim().takeIf { it.isNotEmpty() },
            conditionName = st.conditionName.trim().takeIf { it.isNotEmpty() },
            certService = if (st.showCertification) st.certService else null,
            certNumber = if (st.showCertification) st.certNumber else null,
            certGrade = if (st.showCertification) st.certGrade else null,
            purchasePrice = st.purchasePrice,
            askingPrice = st.askingPrice,
            sellerNotes = st.sellerNotes,
            specimenPhotos = st.specimenPhotos,
            publishToStorefront = publishToStorefront,
        )
    }

    private suspend fun handleSubmitSuccess(
        st: EZEntryUiState,
        ok: EZEntrySubmitResult,
    ) {
        val updatedLocs = inventoryRepository.getAllLocations().firstOrNull().orEmpty()
        val resolvedStickyLoc =
            if (st.newLocationName.isNotBlank()) {
                updatedLocs.firstOrNull { it.name.equals(st.newLocationName.trim(), ignoreCase = true) }?.id ?: st.selectedLocationId
            } else {
                st.selectedLocationId
            }
        persistStickyDefaults(locationIdOverride = resolvedStickyLoc)

        _state.update { cur ->
            cur.copy(
                isSubmitting = false,
                locations = updatedLocs,
                selectedLocationId = resolvedStickyLoc,
                newLocationName = "",
                rawQuery = "",
                sanitizedDraft = SanitizedIntakeDraft(""),
                matchCandidates = emptyList(),
                selectedCandidate = null,
                resolvedExternalDetails = null,
                isManualMode = false,
                manualCountry = "",
                manualCountryCode = "",
                manualYear = "",
                manualFaceValue = "",
                manualTitle = "",
                manualAdditionalText = "",
                manualCatalogNumber = "",
                conditionId = null,
                conditionCode = "",
                conditionName = "",
                certNumber = "",
                certGrade = "",
                purchasePriceText = "",
                askingPriceText = "",
                sellerNotes = "",
                specimenPhotos = emptyList(),
                lastAdded = ok,
                errorMessage = null,
                statusMessage = ok.warningMessage ?: if (ok.published) "Published Direct (${ok.sku})" else "Saved to Inventory",
                focusResetCounter = cur.focusResetCounter + 1,
            )
        }
    }

    private fun persistStickyDefaults(locationIdOverride: String? = null) {
        val st = _state.value
        viewModelScope.launch {
            settingsRepository.saveEZEntryStickyDefaults(
                EZEntryStickyDefaults(
                    categoryId = st.selectedCategoryId,
                    locationId = locationIdOverride ?: st.selectedLocationId,
                    lotId = st.selectedLotId,
                    currency = st.currency,
                    scannerDeviceId = st.selectedScannerId,
                    scannerDpi = st.scannerDpi,
                ),
            )
        }
    }

    private fun filterConditionsForCategory(category: CategoryModel?): List<ConditionModel> {
        if (category == null) return allConditions
        val catSpecific = allConditions.filter { it.categoryId == category.id }
        if (catSpecific.isNotEmpty()) return catSpecific
        val catCode = category.code ?: category.name
        val defaults = gradingDefaultsManager.getDefaultConditions(catCode)
        return defaults.mapIndexed { idx, grade ->
            ConditionModel(
                id = -(idx + 1).toLong(),
                code = grade.code,
                description = grade.description,
                categoryId = category.id,
            )
        }
    }
}
