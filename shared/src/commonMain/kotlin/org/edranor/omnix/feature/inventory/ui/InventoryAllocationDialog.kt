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

package org.edranor.omnix.feature.inventory.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PriceCheck
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.presentation.InventoryAllocationIntent
import org.edranor.omnix.feature.inventory.presentation.InventoryAllocationViewModel
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.referencedata.domain.filterForCategory
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.OmnixDialogSurface
import org.edranor.omnix.ui.components.TooltipIconButton
import org.koin.compose.viewmodel.koinViewModel

/**
 * Dialog for creating, editing, or viewing inventory item allocations.
 *
 * @param referenceItemId ID of the catalog reference item to allocate or view.
 * @param inventoryItemId Optional ID of an existing inventory item if editing.
 * @param initialStatus Initial inventory status to pre-select.
 * @param onDismiss Callback invoked when the dialog is dismissed or canceled.
 * @param onViewCatalogItem Optional callback to navigate to the catalog item view.
 * @param onViewInInventory Optional callback to navigate to the inventory item view.
 * @param viewModel ViewModel managing inventory allocation and editing state.
 * @param valuationViewModel Optional valuation workbench view model (resolved from Koin when available).
 */
@Composable
fun InventoryAllocationDialog(
    referenceItemId: String,
    inventoryItemId: String? = null,
    initialStatus: InventoryStatus,
    onDismiss: () -> Unit,
    onViewCatalogItem: ((String) -> Unit)? = null,
    onViewInInventory: ((String) -> Unit)? = null,
    viewModel: InventoryAllocationViewModel = koinViewModel<InventoryAllocationViewModel>(),
    valuationViewModel: org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchViewModel? = null,
) {
    val state = viewModel.state.collectAsState()
    val locations = state.value.locations

    var selectedStatus by remember(initialStatus) { mutableStateOf(initialStatus) }
    var selectedConditionId by remember { mutableStateOf<Long?>(null) }
    val itemCategoryId = state.value.categoryId ?: state.value.catalogItem?.categoryId?.value
    val conditions =
        remember(state.value.conditions, itemCategoryId, selectedConditionId) {
            state.value.conditions.filterForCategory(
                categoryId = itemCategoryId,
                selectedConditionId = selectedConditionId,
            )
        }
    var currency by remember { mutableStateOf(state.value.baseCurrency) }
    var userModifiedCurrency by remember(inventoryItemId) { mutableStateOf(false) }
    var purchasePriceStr by remember { mutableStateOf("") }
    var costAdditionalStr by remember { mutableStateOf("") }
    var originalPurchasePriceStr by remember { mutableStateOf("") }
    var originalCurrencyStr by remember { mutableStateOf("") }
    var acquisitionDateStr by remember { mutableStateOf("") }
    var currentValueStr by remember { mutableStateOf("") }
    var replacementValueStr by remember { mutableStateOf("") }
    var specimenFormatStr by remember { mutableStateOf(org.edranor.omnix.feature.inventory.domain.SpecimenFormat.SINGLE.name) }
    var unitsPerSpecimenStr by remember { mutableStateOf("1") }
    var formatMultiplierStr by remember { mutableStateOf("1.0") }
    var acquiredFromStr by remember { mutableStateOf("") }
    var soldPriceStr by remember { mutableStateOf("") }
    var soldDateStr by remember { mutableStateOf("") }
    var soldToStr by remember { mutableStateOf("") }
    var dispositionNotesStr by remember { mutableStateOf("") }
    var certServiceStr by remember { mutableStateOf("") }
    var certNumberStr by remember { mutableStateOf("") }
    var certGradeStr by remember { mutableStateOf("") }
    var certUrlStr by remember { mutableStateOf("") }
    val resolvedValuationViewModel =
        valuationViewModel
            ?: org.edranor.omnix.feature.valuation.ui.resolveValuationViewModel()
    var pendingValuationBasis by remember(inventoryItemId) {
        mutableStateOf<org.edranor.omnix.feature.valuation.domain.ValuationBasis?>(null)
    }
    var pendingValuationNotes by remember(inventoryItemId) { mutableStateOf<String?>(null) }
    var pendingValuationLocked by remember(inventoryItemId) { mutableStateOf<Boolean?>(null) }
    var quantityStr by remember {
        mutableStateOf(if (initialStatus == InventoryStatus.SOLD || initialStatus == InventoryStatus.TRADED) "0" else "1")
    }
    var selectedLocationId by remember { mutableStateOf<String?>(null) }

    val dynamicValues = remember { mutableStateMapOf<String, String>() }
    var initializedFromEdit by remember(inventoryItemId) { mutableStateOf(false) }

    val matchingExistingWantedItem =
        remember(state.value.existingItems, selectedStatus, selectedConditionId, dynamicValues.toMap()) {
            if (selectedStatus == InventoryStatus.WANTED && inventoryItemId == null) {
                state.value.existingItems.firstOrNull { existing ->
                    existing.status == InventoryStatus.WANTED &&
                        viewModel.hasSameSpecifications(existing, selectedConditionId, dynamicValues.toMap())
                }
            } else {
                null
            }
        }

    val otherWantedConditions =
        remember(state.value.existingItems) {
            state.value.existingItems
                .filter { it.status == InventoryStatus.WANTED }
                .mapNotNull { it.conditionName ?: it.conditionCode }
                .distinct()
        }

    DisposableEffect(inventoryItemId) {
        onDispose {
            viewModel.processIntent(InventoryAllocationIntent.Reset)
        }
    }

    LaunchedEffect(referenceItemId) {
        viewModel.processIntent(InventoryAllocationIntent.LoadSchemaForReferenceItem(referenceItemId))
    }

    LaunchedEffect(inventoryItemId) {
        if (inventoryItemId != null) {
            viewModel.processIntent(InventoryAllocationIntent.LoadItemForEditing(inventoryItemId))
        }
    }

    LaunchedEffect(state.value.baseCurrency, state.value.currencies) {
        if (inventoryItemId == null && !userModifiedCurrency) {
            val effectiveBase =
                state.value.baseCurrency.takeIf { it.isNotBlank() }
                    ?: state.value.currencies.firstOrNull()
            if (effectiveBase != null) {
                currency = effectiveBase
            }
        }
    }

    LaunchedEffect(state.value.editingItem, inventoryItemId) {
        val item = state.value.editingItem
        if (item != null && item.id == inventoryItemId && !initializedFromEdit) {
            selectedStatus = if (initialStatus != item.status) initialStatus else item.status
            selectedConditionId = item.conditionId
            currency = item.financialDetails?.currency ?: state.value.baseCurrency
            purchasePriceStr = item.financialDetails?.purchasePrice?.let { org.edranor.omnix.core.utils.formatTwoDecimals(it) } ?: ""
            costAdditionalStr =
                item.financialDetails
                    ?.costAdditional
                    ?.takeIf { it > 0.0 }
                    ?.let { org.edranor.omnix.core.utils.formatTwoDecimals(it) } ?: ""
            originalPurchasePriceStr =
                item.financialDetails?.originalPurchasePrice?.let { org.edranor.omnix.core.utils.formatTwoDecimals(it) } ?: ""
            originalCurrencyStr = item.financialDetails?.originalCurrency ?: ""
            acquisitionDateStr = item.acquisitionDate ?: ""
            currentValueStr = item.financialDetails?.currentValue?.let { org.edranor.omnix.core.utils.formatTwoDecimals(it) } ?: ""
            replacementValueStr = item.financialDetails?.replacementValue?.let { org.edranor.omnix.core.utils.formatTwoDecimals(it) } ?: ""
            specimenFormatStr = item.specimenFormat
            unitsPerSpecimenStr = item.unitsPerSpecimen.toString()
            formatMultiplierStr = item.formatMultiplier.toString()
            acquiredFromStr = item.acquiredFrom ?: ""
            soldPriceStr = item.financialDetails?.soldPrice?.let { org.edranor.omnix.core.utils.formatTwoDecimals(it) } ?: ""
            soldDateStr = item.soldDate ?: ""
            soldToStr = item.soldTo ?: ""
            dispositionNotesStr = item.dispositionNotes ?: ""

            certServiceStr = item.certification?.service ?: ""
            certNumberStr = item.certification?.certNumber ?: ""
            certGradeStr = item.certification?.grade ?: ""
            certUrlStr = item.certification?.url ?: ""

            dynamicValues.clear()
            val attributesMap = viewModel.parseCustomAttributes(item.customAttributes)
            attributesMap.forEach { (k, v) -> dynamicValues[k] = v }

            val isDisposedItem = item.status == InventoryStatus.SOLD || item.status == InventoryStatus.TRADED
            val loc = item.locationQuantities.firstOrNull()
            selectedLocationId = loc?.locationId
            quantityStr = loc?.quantity?.toString() ?: if (isDisposedItem) "0" else "1"

            initializedFromEdit = true
        }
    }

    val saveCompleted = state.value.saveCompleted
    LaunchedEffect(saveCompleted) {
        if (saveCompleted) {
            onDismiss()
        }
    }

    val coroutineScope = rememberCoroutineScope()
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val resolvedSettingsRepo =
        org.koin.mp.KoinPlatformTools.defaultContext().getOrNull()?.getOrNull<org.edranor.omnix.domain.repository.SettingsRepository>()
    val isSellingEnabled = resolvedSettingsRepo?.isSellingEnabled?.collectAsState()?.value ?: false
    val resolvedStorefrontRepo =
        org.koin.mp.KoinPlatformTools.defaultContext().getOrNull()
            ?.getOrNull<org.edranor.omnix.feature.storefront.domain.repository.StorefrontRepository>()
    val storefrontListing by
        remember(inventoryItemId, resolvedStorefrontRepo) {
            if (inventoryItemId != null && resolvedStorefrontRepo != null) {
                resolvedStorefrontRepo.getStorefrontListing(inventoryItemId)
            } else {
                kotlinx.coroutines.flow.flowOf(null)
            }
        }.collectAsState(initial = null)
    val effectiveSku =
        storefrontListing?.sku?.takeIf { it.isNotBlank() }
            ?: state.value.editingItem?.sku?.takeIf { it.isNotBlank() }
            ?: state.value.catalogItem?.details?.entries
                ?.firstOrNull { it.key.equals("sku", ignoreCase = true) }
                ?.value
                ?.takeIf { it.isNotBlank() }
    val storefrontTitle =
        storefrontListing?.listingTitleOverride?.takeIf { it.isNotBlank() }
            ?: state.value.catalogItem?.displayTitle?.takeIf { it.isNotBlank() }
    val catalogItem = state.value.catalogItem
    val isSellerOwnedCatalogPhotos =
        remember(catalogItem) {
            catalogItem?.let {
                org.edranor.omnix.feature.storefront.domain.isCoinOnABudget(
                    sourceCode = it.sourceCode,
                    sourceName = it.sourceFullName,
                    sourceRef = it.sourceRef,
                    dataSourceId = it.dataSourceId?.toString(),
                    details = it.details,
                )
            } ?: false
        }
    val effectivePhotoCount =
        if (state.value.itemImages.isNotEmpty()) {
            state.value.itemImages.size
        } else if (isSellerOwnedCatalogPhotos) {
            catalogItem?.images?.count { it.isNotBlank() }?.takeIf { it > 0 }
                ?: if (!catalogItem?.primaryImage.isNullOrBlank()) 1 else 0
        } else {
            0
        }
    val tabs =
        buildList {
            add("Details")
            add("Financials")
            add("Valuation")
            add("Certification")
            add("Item Photos ($effectivePhotoCount)")
            if (inventoryItemId != null) {
                val notesLabel = if (state.value.notes.isNotEmpty()) "Notes (${state.value.notes.size})" else "Notes"
                add(notesLabel)
                if (isSellingEnabled) {
                    add("Selling")
                }
            }
        }

    val isDisposed = selectedStatus == InventoryStatus.SOLD || selectedStatus == InventoryStatus.TRADED
    val isLocationRequired = selectedStatus != InventoryStatus.WANTED && !isDisposed
    val isLocationSelected = !selectedLocationId.isNullOrBlank()
    val parsedQty = quantityStr.toIntOrNull()
    val isQuantityValid =
        if (selectedStatus != InventoryStatus.WANTED && !isDisposed) {
            parsedQty != null && parsedQty > 0
        } else if (isDisposed && isLocationSelected) {
            parsedQty != null && parsedQty > 0
        } else {
            true
        }
    val isLocationMissing = isLocationRequired && !isLocationSelected
    val isQuantityInvalid = !isQuantityValid
    val isSaveEnabled = !isLocationMissing && !isQuantityInvalid

    Dialog(
        onDismissRequest = onDismiss,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnClickOutside = false,
            ),
    ) {
        OmnixDialogSurface(
            modifier =
                Modifier
                    .fillMaxWidth(0.92f)
                    .fillMaxHeight(0.92f)
                    .padding(16.dp),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                val headerThumbnailPath =
                    state.value.itemImages.firstOrNull()?.let { "db://image/${it.id}" }
                        ?: state.value.editingItem?.inventoryImage?.takeIf { it.isNotBlank() }
                        ?: catalogItem?.primaryImage?.takeIf { it.isNotBlank() }
                        ?: catalogItem?.images?.firstOrNull { it.isNotBlank() }
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (catalogItem != null && !headerThumbnailPath.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier.size(48.dp),
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            org.edranor.omnix.feature.catalog.ui.CatalogItemImage(
                                item = catalogItem,
                                imagePath = headerThumbnailPath,
                                onLoadImageBlob = viewModel::loadImageBlob,
                                enableHoverZoom = false,
                                enableLightbox = true,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        val titleText =
                            when {
                                inventoryItemId != null -> "Edit Inventory Item"
                                selectedStatus == InventoryStatus.WANTED ->
                                    if (matchingExistingWantedItem != null) "Edit Wishlist Item (Already in Wishlist)" else "Add to Wishlist"
                                else -> "Add to Collection"
                            }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                        ) {
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (effectiveSku != null) {
                                SkuReadOnlyBadge(sku = effectiveSku)
                            } else if (inventoryItemId != null) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                ) {
                                    Text(
                                        text = "SKU: Not assigned",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                        val catalogCode = catalogItem?.catalogCode?.trim()?.takeIf { it.isNotEmpty() }
                        val headerItemLine =
                            when {
                                catalogCode != null && storefrontTitle != null &&
                                    !storefrontTitle.contains(catalogCode, ignoreCase = true) ->
                                    "$catalogCode - $storefrontTitle"
                                storefrontTitle != null -> storefrontTitle
                                catalogCode != null -> catalogCode
                                else -> null
                            }
                        if (headerItemLine != null) {
                            Text(
                                text = headerItemLine,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (matchingExistingWantedItem != null) {
                            Text(
                                text = "Item already in wishlist with this specification. Saving will update it.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        } else if (inventoryItemId == null && selectedStatus == InventoryStatus.WANTED && otherWantedConditions.isNotEmpty()) {
                            Text(
                                text = "Also in wishlist: ${otherWantedConditions.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val statusText =
                            when (selectedStatus) {
                                InventoryStatus.OWNED -> "Owned"
                                InventoryStatus.WANTED -> "Wanted"
                                InventoryStatus.FOR_SALE -> "For Sale"
                                InventoryStatus.SOLD -> "Sold"
                                InventoryStatus.TRADED -> "Traded"
                                InventoryStatus.IN_TRANSIT -> "In Transit"
                                InventoryStatus.DISPOSAL -> "Disposal"
                                InventoryStatus.FOR_SALE_INVALID -> "For Sale (Invalid)"
                                InventoryStatus.RESERVED -> "Reserved"
                            }
                        val conditionName =
                            conditions.find { it.id == selectedConditionId }?.description
                                ?: conditions.find { it.id == selectedConditionId }?.code
                        val centeringValue =
                            state.value.inventorySchema
                                .firstOrNull {
                                    it.name.equals("Centering", ignoreCase = true) ||
                                        it.label?.contains("Centering", ignoreCase = true) == true
                                }?.let { field ->
                                    dynamicValues[field.name]
                                        ?: dynamicValues.entries.firstOrNull { it.key.equals(field.name, ignoreCase = true) }?.value
                                } ?: dynamicValues.entries.firstOrNull { it.key.contains("Centering", ignoreCase = true) }?.value
                        val subtitleParts =
                            if (conditionName != null || !centeringValue.isNullOrBlank()) {
                                listOfNotNull(
                                    statusText,
                                    conditionName,
                                    centeringValue?.takeIf { it.isNotBlank() },
                                )
                            } else {
                                emptyList()
                            }
                        if (subtitleParts.isNotEmpty()) {
                            Text(
                                text = subtitleParts.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    TooltipIconButton(
                        text = "Close",
                        onClick = onDismiss,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Body: Sidebar + Content
                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        // Left Navigation Sidebar
                        Surface(
                            modifier = Modifier.width(Dimens.sidePanelWidth).fillMaxHeight(),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Column(
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(Dimens.paddingSmall),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                tabs.forEachIndexed { index, tabTitle ->
                                    val isSelected = selectedTabIndex == index
                                    NavigationDrawerItem(
                                        icon = {
                                            Icon(
                                                imageVector = getInventoryTabIcon(tabTitle),
                                                contentDescription = null,
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tabTitle,
                                                style = MaterialTheme.typography.labelLarge,
                                            )
                                        },
                                        badge = {
                                            if (index == 0 && !isSaveEnabled) {
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = MaterialTheme.colorScheme.errorContainer,
                                                ) {
                                                    Text(
                                                        text = "Required",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        },
                                        selected = isSelected,
                                        onClick = { selectedTabIndex = index },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }

                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        // Content Pane
                        Box(modifier = Modifier.weight(1f).fillMaxHeight().padding(Dimens.paddingLarge)) {
                            val activeTab = tabs.getOrNull(selectedTabIndex.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))) ?: ""
                            val isPhotosTab = activeTab.startsWith("Item Photos")
                            val isNotesTab = inventoryItemId != null && activeTab.startsWith("Notes")
                            val isSellingTab = inventoryItemId != null && (activeTab == "Selling" || activeTab == "Storefront")
                            if (isPhotosTab) {
                                InventorySpecimenPhotosSection(
                                    state = state.value,
                                    viewModel = viewModel,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else if (isNotesTab) {
                                org.edranor.omnix.feature.notes.ui.NotesTimelineSection(
                                    notes = state.value.notes,
                                    targetItemId = inventoryItemId,
                                    onSaveNote = { viewModel.processIntent(InventoryAllocationIntent.SaveNote(it)) },
                                    onDeleteNote = { viewModel.processIntent(InventoryAllocationIntent.DeleteNote(it)) },
                                    onClearSystemNotes = { clearAllItems ->
                                        viewModel.processIntent(
                                            InventoryAllocationIntent.ClearSystemNotes(
                                                inventoryItemId = inventoryItemId,
                                                clearAllItems = clearAllItems,
                                            ),
                                        )
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else if (isSellingTab) {
                                val itemPhotoHashes = state.value.itemImages.mapNotNull { it.imageHash }
                                val sellingScrollState = rememberScrollState()
                                Box(modifier = Modifier.fillMaxSize()) {
                                    org.edranor.omnix.feature.storefront.ui.StorefrontInventoryPanel(
                                        inventoryItemId = inventoryItemId,
                                        referenceItemId = referenceItemId,
                                        currentValue = currentValueStr.toDoubleOrNull(),
                                        purchasePrice = purchasePriceStr.toDoubleOrNull(),
                                        baseCurrency = currency,
                                        itemPhotoHashes = itemPhotoHashes,
                                        inventoryStatus = selectedStatus,
                                        modifier =
                                            Modifier
                                                .fillMaxSize()
                                                .verticalScroll(sellingScrollState)
                                                .padding(end = 12.dp),
                                    )
                                    org.edranor.omnix.ui.components.OmnixVerticalScrollbar(
                                        scrollState = sellingScrollState,
                                        modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                                    )
                                }
                            } else {
                                val scrollState = rememberScrollState()
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Column(
                                        modifier =
                                            Modifier
                                                .fillMaxSize()
                                                .verticalScroll(scrollState)
                                                .padding(end = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                                    ) {
                                        when (selectedTabIndex) {
                                            0 -> {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                                                ) {
                                                    InventoryStatusDropdown(
                                                        selectedStatus = selectedStatus,
                                                        onStatusSelected = { newStatus ->
                                                            selectedStatus = newStatus
                                                            if ((newStatus == InventoryStatus.SOLD || newStatus == InventoryStatus.TRADED) && selectedLocationId == null) {
                                                                quantityStr = "0"
                                                            } else if (newStatus != InventoryStatus.SOLD && newStatus != InventoryStatus.TRADED && quantityStr == "0") {
                                                                quantityStr = "1"
                                                            }
                                                        },
                                                        modifier = Modifier.weight(1f),
                                                    )

                                                    InventoryConditionDropdown(
                                                        conditions = conditions,
                                                        selectedConditionId = selectedConditionId,
                                                        onConditionSelected = { selectedConditionId = it },
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                }

                                                InventoryDynamicAttributesSection(
                                                    inventorySchema = state.value.inventorySchema,
                                                    dynamicValues = dynamicValues,
                                                )

                                                if (selectedStatus != InventoryStatus.WANTED) {
                                                    InventoryLocationQuantitySection(
                                                        locations = locations,
                                                        selectedLocationId = selectedLocationId,
                                                        onLocationSelected = { locId ->
                                                            selectedLocationId = locId
                                                            if (locId != null && (quantityStr == "0" || quantityStr.isBlank())) {
                                                                quantityStr = "1"
                                                            } else if (locId == null && isDisposed) {
                                                                quantityStr = "0"
                                                            }
                                                        },
                                                        isLocationRequired = isLocationRequired,
                                                        isLocationSelected = isLocationSelected,
                                                        quantityStr = quantityStr,
                                                        onQuantityChange = { quantityStr = it },
                                                        isQuantityValid = isQuantityValid,
                                                        isQuantityEnabled = !isDisposed || isLocationSelected,
                                                    )
                                                }
                                            }
                                            1 -> {
                                                InventoryFinancialsSection(
                                                    selectedStatus = selectedStatus,
                                                    purchasePriceStr = purchasePriceStr,
                                                    onPurchasePriceChange = { purchasePriceStr = it },
                                                    currentValueStr = currentValueStr,
                                                    onCurrentValueChange = { currentValueStr = it },
                                                    acquiredFromStr = acquiredFromStr,
                                                    onAcquiredFromChange = { acquiredFromStr = it },
                                                    isDisposed = isDisposed,
                                                    currency = currency,
                                                    onCurrencyChange = {
                                                        currency = it
                                                        userModifiedCurrency = true
                                                    },
                                                    currencies = state.value.currencies,
                                                    costAdditionalStr = costAdditionalStr,
                                                    onCostAdditionalChange = { costAdditionalStr = it },
                                                    originalPurchasePriceStr = originalPurchasePriceStr,
                                                    onOriginalPurchasePriceChange = { originalPurchasePriceStr = it },
                                                    originalCurrencyStr = originalCurrencyStr,
                                                    onOriginalCurrencyChange = { originalCurrencyStr = it },
                                                    acquisitionDateStr = acquisitionDateStr,
                                                    onAcquisitionDateChange = { acquisitionDateStr = it },
                                                    showValuationFields = false,
                                                )

                                                if (isDisposed) {
                                                    InventoryDispositionSection(
                                                        selectedStatus = selectedStatus,
                                                        purchasePriceStr = purchasePriceStr,
                                                        soldPriceStr = soldPriceStr,
                                                        onSoldPriceChange = { soldPriceStr = it },
                                                        soldDateStr = soldDateStr,
                                                        onSoldDateChange = { soldDateStr = it },
                                                        dispositionNotesStr = dispositionNotesStr,
                                                        onDispositionNotesChange = { dispositionNotesStr = it },
                                                        costAdditionalStr = costAdditionalStr,
                                                        soldToStr = soldToStr,
                                                        onSoldToChange = { soldToStr = it },
                                                        currency = currency,
                                                    )
                                                }
                                            }
                                            2 -> {
                                                val valState = resolvedValuationViewModel?.state?.collectAsState()?.value
                                                val selectedCondition = conditions.firstOrNull { it.id == selectedConditionId }
                                                val selectedConditionMultiplier =
                                                    selectedCondition?.valueMultiplier
                                                        ?: org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine.DEFAULT_CONDITION_MULTIPLIER
                                                val activeCertService = certServiceStr.trim().takeIf { it.isNotEmpty() }
                                                val activeCertGrade = certGradeStr.trim().takeIf { it.isNotEmpty() }
                                                val inferredMarketState =
                                                    org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine
                                                        .resolveMarketState(
                                                            explicitMarketState = selectedCondition?.marketState,
                                                            conditionCode =
                                                                selectedCondition?.code
                                                                    ?: state.value.editingItem?.conditionCode,
                                                            conditionDescription = selectedCondition?.description,
                                                            certService = activeCertService,
                                                            certGrade = activeCertGrade,
                                                        )
                                                val replacementDefaults =
                                                    valState?.effectiveReplacementDefaults(itemCategoryId)
                                                val parsedUnitsPerSpecimen = (unitsPerSpecimenStr.toIntOrNull() ?: 1).coerceAtLeast(1)
                                                val parsedFormatMult = (formatMultiplierStr.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.0)
                                                val effectiveUseCatalog =
                                                    replacementDefaults?.useCatalogBaseline
                                                        ?: org.edranor.omnix.domain.repository.SettingsRepository.DEFAULT_REPLACEMENT_USE_CATALOG_BASELINE
                                                val preferredCatalogNames =
                                                    valState?.preferredCatalogNames(
                                                        itemCategoryId,
                                                        state.value.catalogItem?.countryId?.value,
                                                    ).orEmpty()
                                                val crossStateFallback =
                                                    org.edranor.omnix.feature.valuation.domain.CrossStateReplacementResolver
                                                        .resolveFallbackIfNeeded(
                                                            useCatalogBaseline = effectiveUseCatalog,
                                                            rules = valState?.valuationRules.orEmpty(),
                                                            baselines = valState?.catalogBaselines.orEmpty(),
                                                            categoryId = itemCategoryId,
                                                            countryId = state.value.catalogItem?.countryId?.value,
                                                            issueYear = state.value.catalogItem?.issueYear?.toInt(),
                                                            marketState = inferredMarketState,
                                                            targetCurrency = currency,
                                                            ratesToBase = valState?.ratesToBase ?: emptyMap(),
                                                            preferredCatalogNames = preferredCatalogNames,
                                                        )
                                                val derivedReplacement =
                                                    org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine
                                                        .resolveReplacementValue(
                                                            targetCurrency = currency,
                                                            ratesToBase = valState?.ratesToBase ?: emptyMap(),
                                                            itemCurrency = currency,
                                                            replacementValueOverride = null,
                                                            currentValue = currentValueStr.toDoubleOrNull(),
                                                            marketState = inferredMarketState,
                                                            baselines = valState?.catalogBaselines.orEmpty(),
                                                            replacementMultiplier =
                                                                replacementDefaults?.multiplier
                                                                    ?: org.edranor.omnix.domain.repository.SettingsRepository.DEFAULT_REPLACEMENT_VALUE_MULTIPLIER,
                                                            replacementFloor =
                                                                replacementDefaults?.floor
                                                                    ?: org.edranor.omnix.domain.repository.SettingsRepository.DEFAULT_REPLACEMENT_VALUE_FLOOR,
                                                            useCatalogBaseline = effectiveUseCatalog,
                                                            catalogReplacementPercent =
                                                                replacementDefaults?.catalogPercent
                                                                    ?: org.edranor.omnix.domain.repository.SettingsRepository.DEFAULT_REPLACEMENT_CATALOG_PERCENT,
                                                            applyFloorToCatalogBaseline =
                                                                replacementDefaults?.applyFloorToCatalogBaseline
                                                                    ?: org.edranor.omnix.domain.repository.SettingsRepository.DEFAULT_REPLACEMENT_APPLY_FLOOR_TO_CATALOG,
                                                            roundingStep =
                                                                replacementDefaults?.roundingStep
                                                                    ?: org.edranor.omnix.domain.repository.SettingsRepository.DEFAULT_VALUATION_ROUNDING_STEP,
                                                            preferredCatalogNames = preferredCatalogNames,
                                                            conditionMultiplier = selectedConditionMultiplier,
                                                            unitsPerSpecimen = parsedUnitsPerSpecimen,
                                                            formatMultiplier = parsedFormatMult,
                                                            crossStateFallback = crossStateFallback,
                                                        )
                                                val derivedHint =
                                                    derivedReplacement?.let {
                                                        "Auto: ${it.currencyCode} ${org.edranor.omnix.feature.valuation.ui.formatTwoDecimals(it.amount)} (${it.source.displayLabel})"
                                                    } ?: "Auto from catalog or resale"
                                                InventoryValuationFieldsSection(
                                                    currentValueStr = currentValueStr,
                                                    onCurrentValueChange = {
                                                        currentValueStr = it
                                                        val currentBasis =
                                                            pendingValuationBasis?.name ?: state.value.editingItem?.valuationBasis
                                                        if (currentBasis != null &&
                                                            currentBasis != org.edranor.omnix.feature.valuation.domain.ValuationBasis.MANUAL.name
                                                        ) {
                                                            pendingValuationBasis =
                                                                org.edranor.omnix.feature.valuation.domain.ValuationBasis.MANUAL
                                                            pendingValuationNotes = null
                                                        }
                                                    },
                                                    replacementValueStr = replacementValueStr,
                                                    onReplacementValueChange = { replacementValueStr = it },
                                                    derivedReplacementHint = derivedHint,
                                                    purchasePriceStr = purchasePriceStr,
                                                    costAdditionalStr = costAdditionalStr,
                                                    isDisposed = isDisposed,
                                                    currency = currency,
                                                    specimenFormat = specimenFormatStr,
                                                    onSpecimenFormatChange = { fmt ->
                                                        specimenFormatStr = fmt.name
                                                        unitsPerSpecimenStr = fmt.defaultUnits.toString()
                                                        formatMultiplierStr = fmt.defaultMultiplier.toString()
                                                    },
                                                    unitsPerSpecimenStr = unitsPerSpecimenStr,
                                                    onUnitsPerSpecimenChange = { unitsPerSpecimenStr = it },
                                                    formatMultiplierStr = formatMultiplierStr,
                                                    onFormatMultiplierChange = { formatMultiplierStr = it },
                                                )

                                                if (resolvedValuationViewModel != null) {
                                                    val editingItem = state.value.editingItem ?: state.value.existingItems.firstOrNull { it.id == inventoryItemId }
                                                    org.edranor.omnix.feature.valuation.ui.AssistedValuationPanel(
                                                        referenceItem = state.value.catalogItem,
                                                        referenceItemId = referenceItemId,
                                                        inventoryItemId = inventoryItemId,
                                                        conditionCode = selectedCondition?.code ?: editingItem?.conditionCode,
                                                        conditionDescription = selectedCondition?.description,
                                                        explicitMarketState = selectedCondition?.marketState,
                                                        certService = activeCertService,
                                                        certGrade = activeCertGrade,
                                                        conditionMultiplier = selectedConditionMultiplier,
                                                        unitsPerSpecimen = parsedUnitsPerSpecimen,
                                                        formatMultiplier = parsedFormatMult,
                                                        currency = currency,
                                                        purchasePrice = purchasePriceStr.toDoubleOrNull(),
                                                        currentValue = currentValueStr.toDoubleOrNull(),
                                                        initialValuationBasis = pendingValuationBasis?.name ?: editingItem?.valuationBasis ?: "MANUAL",
                                                        initialReviewedAt = editingItem?.valuationReviewedAt,
                                                        initialLocked = pendingValuationLocked ?: editingItem?.valuationLocked ?: false,
                                                        onApplySuggestion = { suggestion ->
                                                            currentValueStr =
                                                                org.edranor.omnix.feature.valuation.ui.formatTwoDecimals(suggestion.amount)
                                                            pendingValuationBasis = suggestion.basis
                                                            pendingValuationNotes = suggestion.explanation
                                                        },
                                                        onLockChanged = { locked ->
                                                            pendingValuationLocked = locked
                                                        },
                                                        viewModel = resolvedValuationViewModel,
                                                    )
                                                }
                                            }
                                            3 -> {
                                                InventoryCertificationSection(
                                                    certService = certServiceStr,
                                                    onCertServiceChange = { certServiceStr = it },
                                                    certNumber = certNumberStr,
                                                    onCertNumberChange = { certNumberStr = it },
                                                    certGrade = certGradeStr,
                                                    onCertGradeChange = { certGradeStr = it },
                                                    certUrl = certUrlStr,
                                                    onCertUrlChange = { certUrlStr = it },
                                                    certificationServices = state.value.certificationServices,
                                                )
                                            }
                                        }

                                        state.value.errorMessage?.let { errorMsg ->
                                            Text(
                                                text = errorMsg,
                                                color = MaterialTheme.colorScheme.error,
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                    }
                                    org.edranor.omnix.ui.components.OmnixVerticalScrollbar(
                                        scrollState = scrollState,
                                        modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                                    )
                                }
                            }
                        }
                    }
                }

                // Pinned Footer
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (onViewCatalogItem != null && referenceItemId.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        onDismiss()
                                        onViewCatalogItem(referenceItemId)
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text("View Catalog Item")
                                }
                            }
                            if (onViewInInventory != null && !inventoryItemId.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        onDismiss()
                                        onViewInInventory(inventoryItemId)
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text("View in Inventory")
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!isSaveEnabled) {
                                val validationMessage =
                                    when {
                                        isLocationMissing && isQuantityInvalid ->
                                            "Location and valid quantity (> 0) required"
                                        isLocationMissing ->
                                            "Location required for owned items"
                                        isQuantityInvalid ->
                                            "Valid quantity (> 0) required"
                                        else -> null
                                    }
                                if (validationMessage != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier =
                                            Modifier
                                                .clickable(enabled = selectedTabIndex != 0) {
                                                    selectedTabIndex = 0
                                                }
                                                .padding(end = 8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Warning,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = if (selectedTabIndex != 0) "$validationMessage (go to Details)" else validationMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text("Cancel")
                            }

                            Button(
                                enabled = isSaveEnabled,
                                onClick = {
                                    val price = purchasePriceStr.toDoubleOrNull()
                                    val costAdd = costAdditionalStr.toDoubleOrNull()
                                    val origPrice = originalPurchasePriceStr.toDoubleOrNull()
                                    val origCurr = originalCurrencyStr.takeIf { it.isNotBlank() }
                                    val acqDate = acquisitionDateStr.takeIf { it.isNotBlank() }
                                    val currVal = currentValueStr.toDoubleOrNull()
                                    val replVal = replacementValueStr.toDoubleOrNull()
                                    val acqFrom = acquiredFromStr.takeIf { it.isNotBlank() }
                                    val soldVal = soldPriceStr.toDoubleOrNull()
                                    val sDate = soldDateStr.takeIf { it.isNotBlank() }
                                    val sTo = soldToStr.takeIf { it.isNotBlank() }
                                    val dispNotes = dispositionNotesStr.takeIf { it.isNotBlank() }
                                    val cService = certServiceStr.takeIf { it.isNotBlank() }
                                    val cNumber = certNumberStr.takeIf { it.isNotBlank() }
                                    val cGrade = certGradeStr.takeIf { it.isNotBlank() }
                                    val cUrl = certUrlStr.takeIf { it.isNotBlank() }
                                    val qty = quantityStr.toIntOrNull() ?: if (isDisposed && selectedLocationId == null) 0 else 1
                                    val locationQuantities =
                                        if (selectedStatus != InventoryStatus.WANTED && qty > 0) {
                                            selectedLocationId?.let { locId ->
                                                val selectedLocName = locations.find { it.id == locId }?.name
                                                listOf(InventoryItemLocationQuantityModel(locId, selectedLocName, qty))
                                            } ?: emptyList()
                                        } else {
                                            emptyList()
                                        }

                                    coroutineScope.launch {
                                        if (inventoryItemId != null) {
                                            viewModel.processIntent(
                                                InventoryAllocationIntent.UpdateItem(
                                                    inventoryItemId = inventoryItemId,
                                                    referenceItemId = referenceItemId,
                                                    status = selectedStatus,
                                                    conditionId = selectedConditionId,
                                                    purchasePrice = price,
                                                    acquisitionDate = acqDate,
                                                    customAttributesMap = dynamicValues.toMap(),
                                                    locationQuantities = locationQuantities,
                                                    currentValue = currVal,
                                                    replacementValue = replVal,
                                                    acquiredFrom = acqFrom,
                                                    soldPrice = soldVal,
                                                    soldDate = sDate,
                                                    dispositionNotes = dispNotes,
                                                    currency = currency,
                                                    costAdditional = costAdd,
                                                    originalPurchasePrice = origPrice,
                                                    originalCurrency = origCurr,
                                                    soldTo = sTo,
                                                    certService = cService,
                                                    certNumber = cNumber,
                                                    certGrade = cGrade,
                                                    certUrl = cUrl,
                                                    valuationBasis = pendingValuationBasis,
                                                    valuationNotes = pendingValuationNotes,
                                                    valuationLocked = pendingValuationLocked,
                                                    specimenFormat = specimenFormatStr,
                                                    unitsPerSpecimen = (unitsPerSpecimenStr.toIntOrNull() ?: 1).coerceAtLeast(1),
                                                    formatMultiplier = (formatMultiplierStr.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.0),
                                                ),
                                            )
                                        } else {
                                            viewModel.processIntent(
                                                InventoryAllocationIntent.AllocateItem(
                                                    referenceItemId = referenceItemId,
                                                    status = selectedStatus,
                                                    conditionId = selectedConditionId,
                                                    purchasePrice = price,
                                                    acquisitionDate = acqDate,
                                                    customAttributesMap = dynamicValues.toMap(),
                                                    locationQuantities = locationQuantities,
                                                    currentValue = currVal,
                                                    replacementValue = replVal,
                                                    acquiredFrom = acqFrom,
                                                    soldPrice = soldVal,
                                                    soldDate = sDate,
                                                    dispositionNotes = dispNotes,
                                                    currency = currency,
                                                    costAdditional = costAdd,
                                                    originalPurchasePrice = origPrice,
                                                    originalCurrency = origCurr,
                                                    soldTo = sTo,
                                                    certService = cService,
                                                    certNumber = cNumber,
                                                    certGrade = cGrade,
                                                    certUrl = cUrl,
                                                    valuationBasis = pendingValuationBasis,
                                                    valuationNotes = pendingValuationNotes,
                                                    valuationLocked = pendingValuationLocked,
                                                    specimenFormat = specimenFormatStr,
                                                    unitsPerSpecimen = (unitsPerSpecimenStr.toIntOrNull() ?: 1).coerceAtLeast(1),
                                                    formatMultiplier = (formatMultiplierStr.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.0),
                                                ),
                                            )
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Save,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun getInventoryTabIcon(tabTitle: String): ImageVector =
    when {
        tabTitle.startsWith("Details") -> Icons.Outlined.Info
        tabTitle.startsWith("Financials") -> Icons.Outlined.Payments
        tabTitle.startsWith("Valuation") -> Icons.Outlined.PriceCheck
        tabTitle.startsWith("Certification") -> Icons.Outlined.Verified
        tabTitle.startsWith("Item Photos") -> Icons.Outlined.Image
        tabTitle.startsWith("Notes") -> Icons.Outlined.EditNote
        tabTitle.startsWith("Selling") || tabTitle.startsWith("Storefront") -> Icons.Outlined.Storefront
        else -> Icons.Outlined.Info
    }

@Composable
private fun InventoryStatusDropdown(
    selectedStatus: InventoryStatus,
    onStatusSelected: (InventoryStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    var statusExpanded by remember { mutableStateOf(false) }

    val statusLabel =
        when (selectedStatus) {
            InventoryStatus.OWNED -> "Owned"
            InventoryStatus.WANTED -> "Wanted"
            InventoryStatus.FOR_SALE -> "For Sale"
            InventoryStatus.SOLD -> "Sold"
            InventoryStatus.TRADED -> "Traded"
            InventoryStatus.IN_TRANSIT -> "In Transit"
            InventoryStatus.DISPOSAL -> "Disposal"
            InventoryStatus.FOR_SALE_INVALID -> "For Sale (Invalid)"
            InventoryStatus.RESERVED -> "Reserved"
        }

    DesktopDropdownField(
        label = "Status",
        value = statusLabel,
        expanded = statusExpanded,
        onExpandedChange = { statusExpanded = it },
        modifier = modifier,
    ) {
        InventoryStatus.entries.forEach { status ->
            val label =
                when (status) {
                    InventoryStatus.OWNED -> "Owned"
                    InventoryStatus.WANTED -> "Wanted"
                    InventoryStatus.FOR_SALE -> "For Sale"
                    InventoryStatus.SOLD -> "Sold"
                    InventoryStatus.TRADED -> "Traded"
                    InventoryStatus.IN_TRANSIT -> "In Transit"
                    InventoryStatus.DISPOSAL -> "Disposal"
                    InventoryStatus.FOR_SALE_INVALID -> "For Sale (Invalid)"
                    InventoryStatus.RESERVED -> "Reserved"
                }
            DropdownMenuItem(
                text = { Text(label) },
                onClick = {
                    onStatusSelected(status)
                    statusExpanded = false
                },
            )
        }
    }
}

@Composable
private fun InventoryConditionDropdown(
    conditions: List<ConditionModel>,
    selectedConditionId: Long?,
    onConditionSelected: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var conditionExpanded by remember { mutableStateOf(false) }

    val selectedCondition = conditions.find { it.id == selectedConditionId }
    val conditionValue =
        selectedCondition?.code?.ifBlank { null }
            ?: selectedCondition?.description
            ?: "Select Condition"

    DesktopDropdownField(
        label = "Condition (Optional)",
        value = conditionValue,
        expanded = conditionExpanded,
        onExpandedChange = { conditionExpanded = it },
        modifier = modifier,
    ) {
        DropdownMenuItem(
            text = { Text("None") },
            onClick = {
                onConditionSelected(null)
                conditionExpanded = false
            },
        )
        conditions.forEach { condition ->
            DropdownMenuItem(
                text = { Text(condition.code.ifBlank { condition.description ?: "" }) },
                onClick = {
                    onConditionSelected(condition.id)
                    conditionExpanded = false
                },
            )
        }
    }
}

@Composable
private fun SkuReadOnlyBadge(
    sku: String,
    modifier: Modifier = Modifier,
) {
    val clipboardManager = LocalClipboardManager.current
    var copiedSku by remember(sku) { mutableStateOf(false) }
    LaunchedEffect(copiedSku) {
        if (copiedSku) {
            kotlinx.coroutines.delay(1500)
            copiedSku = false
        }
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
        modifier =
            modifier.clickable {
                clipboardManager.setText(AnnotatedString(sku))
                copiedSku = true
            },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "SKU: $sku",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Icon(
                imageVector = if (copiedSku) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                contentDescription = if (copiedSku) "SKU Copied" else "Copy SKU",
                modifier = Modifier.size(13.dp),
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}
