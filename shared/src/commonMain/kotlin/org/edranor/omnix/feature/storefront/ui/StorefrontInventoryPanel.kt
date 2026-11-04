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

package org.edranor.omnix.feature.storefront.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.storefront.data.StorefrontApiClient
import org.edranor.omnix.feature.storefront.domain.InventoryItemStorefrontModel
import org.edranor.omnix.feature.storefront.domain.StoreFeature
import org.edranor.omnix.feature.storefront.domain.StorefrontListingStatus
import org.edranor.omnix.feature.storefront.domain.StorefrontPayloadBuilder
import org.edranor.omnix.feature.storefront.domain.StorefrontSyncOrchestrator
import org.edranor.omnix.feature.storefront.domain.StorefrontTargetChannel
import org.edranor.omnix.feature.storefront.domain.repository.StorefrontRepository
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField

@Composable
fun StorefrontInventoryPanel(
    inventoryItemId: String,
    referenceItemId: String,
    currentValue: Double? = null,
    purchasePrice: Double? = null,
    baseCurrency: String,
    itemPhotoHashes: List<String>,
    inventoryStatus: org.edranor.omnix.feature.inventory.domain.InventoryStatus = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current

    val storefrontRepo = org.koin.compose.koinInject<StorefrontRepository>()
    val syncOrchestrator = org.koin.compose.koinInject<StorefrontSyncOrchestrator>()
    val apiClient = org.koin.compose.koinInject<StorefrontApiClient>()
    val settingsRepo = org.koin.compose.koinInject<SettingsRepository>()
    val refRepo = org.koin.compose.koinInject<ReferenceItemsRepository>()
    val invRepo = org.koin.compose.koinInject<InventoryRepository>()
    val imageRepo = org.koin.compose.koinInject<ImageRepository>()
    val database = org.koin.compose.koinInject<org.edranor.omnix.database.OmnixDatabase>()

    val storefrontUrl by settingsRepo.storefrontUrl.collectAsState()
    val storefrontAlternateUrl by settingsRepo.storefrontAlternateUrl.collectAsState()
    val apiToken by settingsRepo.storefrontApiToken.collectAsState()
    val capabilities by syncOrchestrator.cachedCapabilities.collectAsState()
    val listingState by storefrontRepo.getStorefrontListing(inventoryItemId).collectAsState(initial = null)

    val catalogPhotoHashes =
        remember(referenceItemId) {
            database.collectiblesQueries.getImagesForReferenceItem(referenceItemId)
                .executeAsList()
                .mapNotNull { it.image_hash }
        }
    val effectivePhotoHashes: List<String> = if (itemPhotoHashes.isNotEmpty()) itemPhotoHashes else catalogPhotoHashes
    val hasOnlyCatalogImages = itemPhotoHashes.isEmpty() && catalogPhotoHashes.isNotEmpty()

    val activeRef by refRepo.getReferenceItemById(referenceItemId).collectAsState(initial = null)
    val isCoinBudget =
        remember(activeRef) {
            activeRef?.let {
                org.edranor.omnix.feature.storefront.domain.isCoinOnABudget(
                    sourceCode = it.sourceCode,
                    sourceName = it.sourceFullName,
                    sourceRef = it.sourceRef,
                    dataSourceId = it.dataSourceId?.toString(),
                    details = it.details,
                )
            } ?: false
        }

    var targetChannel by remember { mutableStateOf(StorefrontTargetChannel.DIRECT) }
    var askingPriceStr by remember { mutableStateOf("") }
    var currencyStr by remember { mutableStateOf(baseCurrency.ifBlank { "GBP" }) }
    var allowBestOffer by remember { mutableStateOf(false) }
    var autoAcceptPriceStr by remember { mutableStateOf("") }
    var minimumOfferPriceStr by remember { mutableStateOf("") }
    var titleOverride by remember { mutableStateOf("") }
    var sellerNotes by remember { mutableStateOf("") }

    var isPerformingAction by remember { mutableStateOf(false) }
    var actionFeedback by remember { mutableStateOf<String?>(null) }
    var isFeedbackError by remember { mutableStateOf(false) }

    // Initialize from database listing
    LaunchedEffect(listingState) {
        listingState?.let { l ->
            targetChannel = l.targetChannel
            askingPriceStr = l.askingPrice?.toString() ?: ""
            currencyStr = l.currency.ifBlank { baseCurrency.ifBlank { "GBP" } }
            allowBestOffer = l.allowBestOffer
            autoAcceptPriceStr = l.autoAcceptPrice?.toString() ?: ""
            minimumOfferPriceStr = l.minimumOfferPrice?.toString() ?: ""
            titleOverride = l.listingTitleOverride ?: ""
            sellerNotes = l.sellerNotes ?: ""
        } ?: run {
            if (askingPriceStr.isBlank()) {
                val defaultVal = if (currentValue != null && currentValue > 0) currentValue else purchasePrice
                if (defaultVal != null && defaultVal > 0) {
                    askingPriceStr = defaultVal.toString()
                }
            }
        }
    }

    if (storefrontUrl.isBlank() || apiToken.isBlank()) {
        Card(
            modifier = modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        ) {
            Column(
                modifier = Modifier.padding(Dimens.paddingLarge),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Storefront,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                    Text(
                        text = "Selling Integration Not Configured",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = "To publish items to BackOffice or online channels, configure your BackOffice connection in Settings -> Selling.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }

    val selectedChannelCap = capabilities.find { it.adapterId.equals(targetChannel.name, ignoreCase = true) }
    val offersEnabled = selectedChannelCap?.features?.contains(StoreFeature.OFFERS_ENABLED) == true
    val maxPhotosAllowed = selectedChannelCap?.imagePolicy?.maxPhotos ?: 24
    val hasPhotoExceeded = effectivePhotoHashes.size > maxPhotosAllowed

    // Pre-flight checks
    val isItemSold = inventoryStatus == org.edranor.omnix.feature.inventory.domain.InventoryStatus.SOLD
    val validationErrors =
        buildList {
            if (isItemSold) {
                add("This item is marked as SOLD in your inventory and cannot be published to marketplaces.")
            }
            if (targetChannel != StorefrontTargetChannel.DIRECT && selectedChannelCap?.isConfigured != true) {
                add("The selected channel (${targetChannel.name}) is not configured on the storefront server.")
            }
            if (hasPhotoExceeded) {
                add("Item has ${effectivePhotoHashes.size} photos, but ${targetChannel.name} allows a maximum of $maxPhotosAllowed.")
            }
            if (effectivePhotoHashes.isEmpty()) {
                add("Item has no photos attached (neither specimen nor catalog). At least one photo is required to publish.")
            }
            val price = askingPriceStr.toDoubleOrNull()
            if (price == null || price < 0.0) {
                add("A valid non-negative asking price is required.")
            }
        }

    val currentStatus = listingState?.listingStatus ?: StorefrontListingStatus.DRAFT
    val isLive = currentStatus == StorefrontListingStatus.ACTIVE || currentStatus == StorefrontListingStatus.RESERVED

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        // Status & Links Bar
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
            modifier =
                Modifier.fillMaxWidth().border(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    RoundedCornerShape(8.dp),
                ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = Dimens.paddingMedium, vertical = Dimens.paddingSmall),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val (statusColor, statusText) =
                        when (currentStatus) {
                            StorefrontListingStatus.ACTIVE -> MaterialTheme.colorScheme.primary to "ACTIVE"
                            StorefrontListingStatus.QUEUED -> MaterialTheme.colorScheme.secondary to "QUEUED"
                            StorefrontListingStatus.SOLD -> MaterialTheme.colorScheme.tertiary to "SOLD"
                            StorefrontListingStatus.RESERVED -> MaterialTheme.colorScheme.error to "RESERVED"
                            StorefrontListingStatus.ERROR -> MaterialTheme.colorScheme.error to "ERROR"
                            StorefrontListingStatus.ENDED -> MaterialTheme.colorScheme.onSurfaceVariant to "ENDED"
                            StorefrontListingStatus.DRAFT -> MaterialTheme.colorScheme.onSurfaceVariant to "DRAFT"
                        }
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = statusColor.copy(alpha = 0.15f),
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }

                    if (listingState?.lastSyncedAt != null) {
                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                        Text(
                            text = "Last synced: ${listingState?.lastSyncedAt}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Live links
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall)) {
                    val showcaseUrl = listingState?.showcaseUrl
                    if (!showcaseUrl.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = { uriHandler.openUri(showcaseUrl) },
                            modifier = Modifier.height(28.dp),
                        ) {
                            Icon(Icons.Outlined.Public, contentDescription = null, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("View on Showcase", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    val extUrl = listingState?.externalListingUrl
                    if (!extUrl.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = { uriHandler.openUri(extUrl) },
                            modifier = Modifier.height(28.dp),
                        ) {
                            Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            val extLabel = if (targetChannel == StorefrontTargetChannel.EBAY) "View on eBay" else "View External"
                            Text(extLabel, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        if (currentStatus == StorefrontListingStatus.ERROR && !listingState?.lastErrorMessage.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(Dimens.paddingMedium), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                    Text(
                        text = listingState?.lastErrorMessage ?: "Marketplace sync error",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        }

        // Channel Selection
        Text(
            text = "Target Transaction Channel",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = true,
                onCheckedChange = null,
                enabled = false,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Publish to Omnix Storefront Web Showcase (Mandatory)",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
        ) {
            ChannelRadioButton(
                label = "Direct (Contact Seller)",
                description = "0% fee, offline postal or direct invoice",
                selected = targetChannel == StorefrontTargetChannel.DIRECT,
                onClick = { targetChannel = StorefrontTargetChannel.DIRECT },
                modifier = Modifier.weight(1f),
            )

            val ebayCap = capabilities.find { it.adapterId.equals("ebay", ignoreCase = true) }
            val ebayConfigured = ebayCap?.isConfigured == true
            ChannelRadioButton(
                label = "eBay UK / US",
                description = if (ebayConfigured) "Automated checkout & escrow" else "Not configured on server",
                selected = targetChannel == StorefrontTargetChannel.EBAY,
                enabled = ebayConfigured,
                onClick = { targetChannel = StorefrontTargetChannel.EBAY },
                modifier = Modifier.weight(1f),
            )

            val colnectCap = capabilities.find { it.adapterId.equals("colnect", ignoreCase = true) }
            val colnectConfigured = colnectCap?.isConfigured == true
            ChannelRadioButton(
                label = "Colnect Marketplace",
                description = if (colnectConfigured) "0% fee catalog matching" else "Not configured on server",
                selected = targetChannel == StorefrontTargetChannel.COLNECT,
                enabled = colnectConfigured,
                onClick = { targetChannel = StorefrontTargetChannel.COLNECT },
                modifier = Modifier.weight(1f),
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))

        // Dynamic Pricing & Offer Controls
        Text(
            text = "Pricing & Marketplace Offers",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium)) {
            DesktopFormField(
                value = askingPriceStr,
                onValueChange = { askingPriceStr = it },
                label = "Asking Price",
                placeholder = "0.00",
                modifier = Modifier.weight(1f),
            )
            val currencies = selectedChannelCap?.supportedCurrencies?.toList() ?: listOf("GBP", "USD", "EUR")
            var currencyDropdownExpanded by remember { mutableStateOf(false) }
            Box(modifier = Modifier.weight(1f)) {
                DesktopDropdownField(
                    label = "Currency",
                    value = currencyStr,
                    expanded = currencyDropdownExpanded,
                    onExpandedChange = { currencyDropdownExpanded = it },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    currencies.forEach { curr ->
                        DropdownMenuItem(
                            text = { Text(curr) },
                            onClick = {
                                currencyStr = curr
                                currencyDropdownExpanded = false
                            },
                        )
                    }
                }
            }
        }

        if (offersEnabled || targetChannel == StorefrontTargetChannel.DIRECT) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Allow Best Offer",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                Switch(checked = allowBestOffer, onCheckedChange = { allowBestOffer = it })
            }

            if (allowBestOffer) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium)) {
                    DesktopFormField(
                        value = autoAcceptPriceStr,
                        onValueChange = { autoAcceptPriceStr = it },
                        label = "Auto-Accept Price (Optional)",
                        placeholder = "e.g. 450.00",
                        modifier = Modifier.weight(1f),
                    )
                    DesktopFormField(
                        value = minimumOfferPriceStr,
                        onValueChange = { minimumOfferPriceStr = it },
                        label = "Minimum Offer Price (Optional)",
                        placeholder = "e.g. 400.00",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        DesktopFormField(
            value = titleOverride,
            onValueChange = { titleOverride = it },
            label = "Listing Title Override (Optional)",
            placeholder = "Leave blank to use catalog reference title",
            modifier = Modifier.fillMaxWidth(),
        )

        DesktopFormField(
            value = sellerNotes,
            onValueChange = { sellerNotes = it },
            label = "Public Description & Seller Notes",
            placeholder = "Notes for prospective buyers (provenance, luster, slab condition)",
            modifier = Modifier.fillMaxWidth(),
        )

        // Catalog Images Only Copyright Warning Banner
        if (hasOnlyCatalogImages) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(Dimens.paddingMedium),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                    Column {
                        Text(
                            text = "Catalog Images Only (Copyright Notice)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        Text(
                            text =
                                if (isCoinBudget) {
                                    "Publishing using Coin on a Budget catalog images (seller-owned inventory photos)."
                                } else {
                                    "No physical specimen photos are attached. The listing will use catalog image(s). Ensure you have copyright permission if using third-party catalog images (Coin on a Budget images are seller-owned)."
                                },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            }
        }

        // Pre-Flight Validation Banner
        if (validationErrors.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(Dimens.paddingMedium), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "Pre-Flight Validation",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    validationErrors.forEach { err ->
                        Text("• $err", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
        }

        // Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!isLive) {
                Button(
                    onClick = {
                        isPerformingAction = true
                        actionFeedback = null
                        scope.launch {
                            try {
                                val ref = refRepo.getReferenceItemById(referenceItemId).firstOrNull()
                                val inv = invRepo.getInventoryItemById(inventoryItemId).firstOrNull()
                                if (ref == null || inv == null) {
                                    actionFeedback = "Cannot load item details"
                                    isFeedbackError = true
                                    isPerformingAction = false
                                    return@launch
                                }

                                val listingModel =
                                    InventoryItemStorefrontModel(
                                        inventoryItemId = inventoryItemId,
                                        targetChannel = targetChannel,
                                        askingPrice = askingPriceStr.toDoubleOrNull(),
                                        currency = currencyStr,
                                        allowBestOffer = allowBestOffer,
                                        autoAcceptPrice = autoAcceptPriceStr.toDoubleOrNull(),
                                        minimumOfferPrice = minimumOfferPriceStr.toDoubleOrNull(),
                                        listingTitleOverride = titleOverride.ifBlank { null },
                                        sellerNotes = sellerNotes.ifBlank { null },
                                        listingStatus = StorefrontListingStatus.ACTIVE,
                                    )

                                // Check and upload missing images to storefront server
                                if (effectivePhotoHashes.isNotEmpty()) {
                                    val checkRes = apiClient.checkImages(storefrontUrl, apiToken, effectivePhotoHashes)
                                    if (checkRes.isSuccess) {
                                        val missingHashes = checkRes.getOrThrow()
                                        for (hash in missingHashes) {
                                            val imgBlob = database.collectiblesQueries.getImageBlobByHash(hash).executeAsOneOrNull()
                                            if (imgBlob != null) {
                                                apiClient.uploadImage(
                                                    baseUrl = storefrontUrl,
                                                    token = apiToken,
                                                    hash = hash,
                                                    bytes = imgBlob,
                                                    mimeType = "image/jpeg",
                                                )
                                            }
                                        }
                                    }
                                }

                                val payload =
                                    StorefrontPayloadBuilder.buildListingPayload(
                                        referenceItem = ref,
                                        inventoryItem = inv,
                                        storefrontListing = listingModel,
                                        inventoryItemImageHashes = effectivePhotoHashes,
                                        categoryCode = ref.categoryCode,
                                        sectionName = ref.sectionName,
                                    )

                                val pubRes = apiClient.publishListing(storefrontUrl, apiToken, payload, storefrontAlternateUrl)
                                if (pubRes.isSuccess) {
                                    val resp = pubRes.getOrThrow()
                                    val savedModel =
                                        listingModel.copy(
                                            storefrontListingId = resp.storefrontListingId,
                                            showcaseUrl = resp.showcaseUrl,
                                            externalListingId = resp.channelResult?.externalListingId,
                                            externalListingUrl = resp.channelResult?.externalUrl,
                                            listingStatus = StorefrontListingStatus.ACTIVE,
                                            lastSyncedAt = "Just now",
                                        )
                                    storefrontRepo.saveStorefrontListing(savedModel)
                                    invRepo.updateInventoryItemsStatus(
                                        listOf(inv.id),
                                        org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE,
                                    )
                                    actionFeedback = "Listing successfully published!"
                                    isFeedbackError = false
                                } else {
                                    invRepo.updateInventoryItemsStatus(
                                        listOf(inv.id),
                                        org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE_VALIDATION,
                                    )
                                    actionFeedback = "Publish failed: ${pubRes.exceptionOrNull()?.message}"
                                    isFeedbackError = true
                                }
                            } catch (e: Exception) {
                                actionFeedback = "Error: ${e.message}"
                                isFeedbackError = true
                            }
                            isPerformingAction = false
                        }
                    },
                    enabled = !isPerformingAction && validationErrors.isEmpty(),
                ) {
                    if (isPerformingAction) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                        Text("Publishing...")
                    } else {
                        Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                        Text("Publish Listing")
                    }
                }
            } else {
                Button(
                    onClick = {
                        isPerformingAction = true
                        actionFeedback = null
                        scope.launch {
                            val remoteId = listingState?.storefrontListingId ?: ""
                            val ref = refRepo.getReferenceItemById(referenceItemId).firstOrNull()
                            val inv = invRepo.getInventoryItemById(inventoryItemId).firstOrNull()
                            if (ref != null && inv != null) {
                                val updatedModel =
                                    (listingState ?: InventoryItemStorefrontModel(inventoryItemId)).copy(
                                        targetChannel = targetChannel,
                                        askingPrice = askingPriceStr.toDoubleOrNull(),
                                        currency = currencyStr,
                                        allowBestOffer = allowBestOffer,
                                        autoAcceptPrice = autoAcceptPriceStr.toDoubleOrNull(),
                                        minimumOfferPrice = minimumOfferPriceStr.toDoubleOrNull(),
                                        listingTitleOverride = titleOverride.ifBlank { null },
                                        sellerNotes = sellerNotes.ifBlank { null },
                                        lastSyncedAt = "Just now",
                                    )
                                val payload =
                                    StorefrontPayloadBuilder.buildListingPayload(
                                        referenceItem = ref,
                                        inventoryItem = inv,
                                        storefrontListing = updatedModel,
                                        inventoryItemImageHashes = itemPhotoHashes,
                                        categoryCode = ref.categoryCode,
                                        sectionName = ref.sectionName,
                                    )
                                val updateRes = apiClient.updateListing(storefrontUrl, apiToken, remoteId, payload)
                                if (updateRes.isSuccess) {
                                    storefrontRepo.saveStorefrontListing(updatedModel)
                                    actionFeedback = "Listing updated successfully!"
                                    isFeedbackError = false
                                } else {
                                    actionFeedback = "Update failed: ${updateRes.exceptionOrNull()?.message}"
                                    isFeedbackError = true
                                }
                            }
                            isPerformingAction = false
                        }
                    },
                    enabled = !isPerformingAction && validationErrors.isEmpty(),
                ) {
                    Text("Update Listing")
                }

                OutlinedButton(
                    onClick = {
                        isPerformingAction = true
                        actionFeedback = null
                        scope.launch {
                            val remoteId = listingState?.storefrontListingId?.takeIf { it.isNotBlank() } ?: inventoryItemId
                            val endRes = apiClient.endListing(storefrontUrl, apiToken, remoteId)
                            if (endRes.isSuccess) {
                                storefrontRepo.updateListingStatus(inventoryItemId, StorefrontListingStatus.ENDED, syncedAt = "Just now")
                                invRepo.updateInventoryItemsStatus(
                                    listOf(inventoryItemId),
                                    org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED,
                                )
                                actionFeedback = "Listing withdrawn/ended."
                                isFeedbackError = false
                            } else {
                                actionFeedback = "End listing failed: ${endRes.exceptionOrNull()?.message}"
                                isFeedbackError = true
                            }
                            isPerformingAction = false
                        }
                    },
                    enabled = !isPerformingAction,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                    Text("Withdraw / End Listing")
                }
            }

            if (actionFeedback != null) {
                Text(
                    text = actionFeedback ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isFeedbackError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun ChannelRadioButton(
    label: String,
    description: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surface,
        modifier =
            modifier
                .border(
                    width = 1.dp,
                    color =
                        if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(
                                alpha = 0.5f,
                            )
                        },
                    shape = RoundedCornerShape(8.dp),
                )
                .clickable(enabled = enabled, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(Dimens.paddingMedium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (selected) Icons.Outlined.RadioButtonChecked else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                tint =
                    if (!enabled) {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                    } else if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(Dimens.paddingSmall))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color =
                        if (enabled) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                alpha = 0.4f,
                            )
                        },
                )
            }
        }
    }
}
