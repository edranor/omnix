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

package org.edranor.omnix.companion.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import org.edranor.omnix.companion.domain.CompanionOwnershipStatus
import org.edranor.omnix.companion.domain.resolveOwnershipInfo
import org.edranor.omnix.companion.ui.dialogs.CompanionAcquireItemDialog
import org.edranor.omnix.companion.ui.dialogs.CompanionDispositionDialog
import org.edranor.omnix.companion.ui.tabs.CompanionOwnershipBadge
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.parseDateToNum
import org.edranor.omnix.feature.catalog.presentation.ItemDetailsViewModel
import org.edranor.omnix.feature.catalog.ui.CatalogItemImage
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.PlatformBackHandler
import org.koin.compose.getKoin
import org.koin.compose.viewmodel.koinViewModel

/**
 * Mobile-first item detail screen for Omnix Companion.
 *
 * Tailored for touch-screen mobile devices and bourse floor lookups:
 * 1. Clean mobile top bar with back navigation and ownership badge.
 * 2. Large high-resolution specimen image with lightbox zoom and multi-image carousel.
 * 3. Philatelic & Collectible attributes card (Country, Year, Catalogs, Color, Perforation, Watermark).
 * 4. Ownership & Valuation summary card (Grade, Cost, Market Value, Physical Location).
 * 5. Related variants quick-list with link navigation allowing instant hopping between varieties.
 *
 * @param item Reference item to display.
 * @param onBack Callback invoked when navigating back.
 * @param onSelectVariant Callback invoked when user selects a variant item.
 * @param modifier Composable layout modifier.
 * @param viewModel Injected [ItemDetailsViewModel] providing rich metadata, variants, and images.
 * @param inventoryRepository Injected [InventoryRepository] for marking items acquired or modifying holdings.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanionItemDetailScreen(
    item: ReferenceItemModel,
    onBack: () -> Unit,
    onSelectVariant: (ReferenceItemModel) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ItemDetailsViewModel = koinViewModel(),
    inventoryRepository: InventoryRepository? = getKoin().getOrNull(),
) {
    val scope = rememberCoroutineScope()

    // Intercept hardware and gesture back navigation on Android
    PlatformBackHandler(enabled = true, onBack = onBack)

    // Trigger full item loading in the ViewModel
    LaunchedEffect(item.id) {
        viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem(item.id))
    }

    val state by viewModel.state.collectAsState()
    val activeItem = state.item ?: item

    // Real-time ownership information computed from inventory summaries
    val ownershipInfo =
        remember(state.inventorySummary) {
            resolveOwnershipInfo(state.inventorySummary)
        }

    // Active image selection for carousel
    var selectedImagePath by remember(activeItem.id) {
        mutableStateOf<String?>(null)
    }

    val inventoryCopies by inventoryRepository?.getInventoryItemsForReferenceItem(item.id)?.collectAsState(emptyList())
        ?: remember { mutableStateOf(emptyList()) }

    var showAcquireDialog by remember { mutableStateOf(false) }
    var showDispositionDialog by remember { mutableStateOf(false) }

    val allImages =
        remember(activeItem.primaryImage, activeItem.images, state.itemImages) {
            buildList {
                activeItem.primaryImage?.let { add(it) }
                addAll(activeItem.images)
                state.itemImages.forEach { img ->
                    add("db://image/${img.id}")
                }
            }.distinct()
        }

    // Distinct variants list across major, minor, and overprint categories
    val variants =
        remember(state.majorVariants, state.minorVariants, state.overprintVariants) {
            val combined = mutableListOf<Pair<ReferenceItemModel, String>>()
            state.majorVariants.forEach { v -> combined.add(v to "Major") }
            state.minorVariants.forEach { v -> combined.add(v to "Minor") }
            state.overprintVariants.forEach { v -> combined.add(v to "Overprint") }
            combined.distinctBy { it.first.id }
        }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = activeItem.catalogCode?.let { "$it • ${activeItem.title}" } ?: activeItem.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val subtitle =
                            listOfNotNull(
                                activeItem.displayCountry,
                                activeItem.issueYear?.toString(),
                                activeItem.displayFaceValue.takeIf { it.isNotBlank() },
                            ).joinToString(" • ")

                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                actions = {
                    CompanionOwnershipBadge(
                        ownership = ownershipInfo,
                        modifier = Modifier.padding(end = 12.dp),
                    )
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
            )
        },
    ) { paddingValues ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Dimens.paddingMedium, vertical = Dimens.paddingSmall),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Specimen Image Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(260.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CatalogItemImage(
                            item = activeItem,
                            imagePath = selectedImagePath ?: activeItem.primaryImage,
                            onLoadImageBlob = viewModel::loadImageBlob,
                            contentScale = ContentScale.Fit,
                            enableLightbox = true,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    // Multi-image thumbnail strip if available
                    if (allImages.size > 1) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            items(allImages) { imgPath ->
                                val isSelected = (selectedImagePath ?: activeItem.primaryImage) == imgPath
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border =
                                        if (isSelected) {
                                            androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                        } else {
                                            androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        },
                                    modifier =
                                        Modifier
                                            .size(52.dp)
                                            .clickable { selectedImagePath = imgPath },
                                ) {
                                    CatalogItemImage(
                                        item = activeItem,
                                        imagePath = imgPath,
                                        onLoadImageBlob = viewModel::loadImageBlob,
                                        enableLightbox = false,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize().padding(2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Key Philatelic & Catalog Metadata Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SectionHeader(
                        icon = Icons.Outlined.CollectionsBookmark,
                        title = "Catalog Attributes",
                    )

                    // Core Attributes Grid
                    AttributeRow(label = "Country", value = activeItem.displayCountry ?: "—")
                    activeItem.sectionDisplayName?.takeIf { it.isNotBlank() }?.let { section ->
                        AttributeRow(label = "Section", value = section)
                    }
                    AttributeRow(
                        label = "Issue Date",
                        value = activeItem.issueDate?.takeIf { it.isNotBlank() } ?: activeItem.issueYear?.toString() ?: "—",
                    )
                    activeItem.displayFaceValue.takeIf { it.isNotBlank() }?.let { fv ->
                        AttributeRow(label = "Face Value", value = fv)
                    }
                    activeItem.catalogCode?.takeIf { it.isNotBlank() }?.let { code ->
                        val catalogName = activeItem.defaultCatalogFullName ?: activeItem.defaultCatalogName ?: "Primary Catalog"
                        AttributeRow(label = catalogName, value = code, isHighlight = true)
                    }

                    // Additional Catalog Cross-References
                    if (activeItem.allCatalogs.size > 1) {
                        val otherCatalogs = activeItem.allCatalogs.filter { it.value != activeItem.catalogCode }
                        if (otherCatalogs.isNotEmpty()) {
                            Column(modifier = Modifier.padding(top = 4.dp)) {
                                Text(
                                    text = "Cross-References",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    otherCatalogs.forEach { cat ->
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                        ) {
                                            Text(
                                                text = "${cat.name}: ${cat.value}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Physical Attributes
                    activeItem.color?.takeIf { it.isNotBlank() }?.let { color ->
                        AttributeRow(label = "Color", value = color)
                    }
                    (activeItem.details["Perforation"] ?: activeItem.details["perforation"])?.takeIf { it.isNotBlank() }?.let { perf ->
                        AttributeRow(label = "Perforation", value = perf)
                    }
                    (activeItem.details["Watermark"] ?: activeItem.details["watermark"])?.takeIf { it.isNotBlank() }?.let { wm ->
                        AttributeRow(label = "Watermark", value = wm)
                    }
                    (activeItem.details["Paper"] ?: activeItem.composition)?.takeIf { it.isNotBlank() }?.let { paper ->
                        AttributeRow(label = "Paper / Material", value = paper)
                    }
                    (activeItem.details["Printing"] ?: activeItem.details["printing"])?.takeIf { it.isNotBlank() }?.let { prt ->
                        AttributeRow(label = "Printing", value = prt)
                    }
                }
            }

            // 3. Inventory & Valuation Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SectionHeader(
                        icon = Icons.Outlined.Inventory2,
                        title = "Holdings & Valuation",
                    )

                    when (ownershipInfo.status) {
                        CompanionOwnershipStatus.OWNED -> {
                            val summaries = state.inventorySummary.filter { it.status.equals("OWNED", ignoreCase = true) }
                            val primary = summaries.firstOrNull()

                            AttributeRow(
                                label = "Status",
                                value = if (ownershipInfo.quantity > 1) "Owned (${ownershipInfo.quantity} copies)" else "Owned",
                                isHighlight = true,
                            )

                            val condition = primary?.conditionName ?: primary?.conditionCode ?: ownershipInfo.condition
                            condition?.let {
                                AttributeRow(label = "Condition Grade", value = it)
                            }

                            val paid = primary?.purchasePrice ?: ownershipInfo.totalCost
                            paid?.let {
                                AttributeRow(label = "Purchase Price", value = "$$it")
                            }

                            val seller = primary?.acquiredFrom
                            seller?.takeIf { it.isNotBlank() }?.let {
                                AttributeRow(label = "Acquired From", value = it)
                            }

                            inventoryCopies.firstOrNull { it.lotName != null }?.let { lotCopy ->
                                AttributeRow(label = "Lot / Set", value = lotCopy.lotName ?: "")
                            }

                            val acqDate = primary?.acquisitionDate
                            acqDate?.takeIf { it.isNotBlank() }?.let {
                                AttributeRow(label = "Acquired Date", value = it)
                            }

                            val valuation =
                                primary?.currentValue
                                    ?: state.priceHistory.firstOrNull()?.price
                            valuation?.let {
                                val curr = state.priceHistory.firstOrNull()?.currency ?: "$"
                                AttributeRow(label = "Catalog Valuation", value = "$curr $it")
                            }

                            val location = primary?.locationName
                            location?.takeIf { it.isNotBlank() }?.let {
                                AttributeRow(label = "Location", value = it)
                            }

                            inventoryCopies.firstOrNull { it.lotName != null }?.let { lotCopy ->
                                AttributeRow(label = "Lot / Set", value = lotCopy.lotName ?: "")
                            }

                            OutlinedButton(
                                onClick = { showDispositionDialog = true },
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Payments,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Record Sale / Mark as Sold", fontWeight = FontWeight.Medium)
                            }

                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val newId = "inv_" + generateUuidString()
                                        val newItem =
                                            InventoryItemModel(
                                                id = newId,
                                                referenceItemId = activeItem.id,
                                                conditionId = null,
                                                status = InventoryStatus.OWNED,
                                                customAttributes = "{}",
                                            )
                                        inventoryRepository?.insertInventoryItem(newItem)
                                        viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem(activeItem.id))
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Add Another Copy", fontWeight = FontWeight.Medium)
                            }

                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        summaries.forEach { summary ->
                                            inventoryRepository?.updateInventoryItemsStatus(
                                                listOf(summary.id),
                                                InventoryStatus.WANTED,
                                            )
                                        }
                                        viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem(activeItem.id))
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Undo,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Move to Want List (Reverse Acquired)", fontWeight = FontWeight.Medium)
                            }

                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        summaries.forEach { summary ->
                                            inventoryRepository?.updateInventoryItemsStatus(
                                                listOf(summary.id),
                                                InventoryStatus.FOR_SALE,
                                            )
                                        }
                                        viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem(activeItem.id))
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Sell,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Mark for Disposal (Plan to Sell)", fontWeight = FontWeight.Medium)
                            }
                        }
                        CompanionOwnershipStatus.FOR_SALE -> {
                            AttributeRow(label = "Status", value = "Earmarked for Disposal (To Sell)", isHighlight = true)
                            val forSaleSummaries =
                                state.inventorySummary.filter {
                                    it.status.equals("FOR_SALE", ignoreCase = true) || it.status.equals("DISPOSAL", ignoreCase = true)
                                }
                            val primary = forSaleSummaries.firstOrNull()

                            val condition = primary?.conditionName ?: primary?.conditionCode ?: ownershipInfo.condition
                            condition?.let {
                                AttributeRow(label = "Condition Grade", value = it)
                            }

                            val paid = primary?.purchasePrice ?: ownershipInfo.totalCost
                            paid?.let {
                                AttributeRow(label = "Purchase Price (Cost)", value = "$$it")
                            }

                            val valuation =
                                primary?.currentValue
                                    ?: state.priceHistory.firstOrNull()?.price
                            valuation?.let {
                                val curr = state.priceHistory.firstOrNull()?.currency ?: "$"
                                AttributeRow(label = "Catalog Valuation", value = "$curr $it")
                            }

                            val location = primary?.locationName
                            location?.takeIf { it.isNotBlank() }?.let {
                                AttributeRow(label = "Location", value = it)
                            }

                            inventoryCopies.firstOrNull { it.lotName != null }?.let { lotCopy ->
                                AttributeRow(label = "Lot / Set", value = lotCopy.lotName ?: "")
                            }

                            Button(
                                onClick = { showDispositionDialog = true },
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Payments,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Record Sale (Sold)", fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        forSaleSummaries.forEach { summary ->
                                            inventoryRepository?.updateInventoryItemsStatus(
                                                listOf(summary.id),
                                                InventoryStatus.OWNED,
                                            )
                                        }
                                        viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem(activeItem.id))
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Undo,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Keep in Collection (Return to Owned)", fontWeight = FontWeight.Medium)
                            }
                        }
                        CompanionOwnershipStatus.WANTED -> {
                            AttributeRow(label = "Status", value = "★ In Your Want List", isHighlight = true)
                            val wantedSummaries = state.inventorySummary.filter { it.status.equals("WANTED", ignoreCase = true) }
                            val wantedSummary = wantedSummaries.firstOrNull()
                            wantedSummary?.conditionName?.let {
                                AttributeRow(label = "Desired Condition", value = it)
                            }
                            state.priceHistory.firstOrNull()?.let { est ->
                                AttributeRow(label = "Est. Catalog Value", value = "${est.currency} ${est.price}")
                            }

                            Button(
                                onClick = { showAcquireDialog = true },
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Mark as Acquired (Owned)", fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        wantedSummaries.forEach { summary ->
                                            inventoryRepository?.deleteInventoryItem(summary.id)
                                        }
                                        viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem(activeItem.id))
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Remove from Want List",
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                        CompanionOwnershipStatus.SOLD -> {
                            AttributeRow(label = "Status", value = "Sold / Disposed", isHighlight = true)
                            val soldSummary = state.inventorySummary.firstOrNull { it.status.equals("SOLD", ignoreCase = true) }

                            val soldPrice = soldSummary?.soldPrice ?: ownershipInfo.soldPrice
                            soldPrice?.let {
                                AttributeRow(label = "Sold Price", value = "$$it")
                            }

                            val buyer = soldSummary?.soldTo ?: ownershipInfo.soldTo
                            buyer?.takeIf { it.isNotBlank() }?.let {
                                AttributeRow(label = "Buyer / Recipient", value = it)
                            }

                            val soldDate = soldSummary?.soldDate ?: ownershipInfo.soldDate
                            soldDate?.takeIf { it.isNotBlank() }?.let {
                                AttributeRow(label = "Sold Date", value = it)
                            }

                            val gainLoss = soldSummary?.realizedGainLoss
                            gainLoss?.let {
                                val sign = if (it >= 0) "+" else ""
                                AttributeRow(label = "Realized Gain/Loss", value = "$sign$$it", isHighlight = true)
                            }

                            val notes = soldSummary?.dispositionNotes
                            notes?.takeIf { it.isNotBlank() }?.let {
                                AttributeRow(label = "Disposition Notes", value = it)
                            }

                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        soldSummary?.let { summary ->
                                            val existing = inventoryRepository?.getInventoryItemById(summary.id)?.firstOrNull()
                                            if (existing != null) {
                                                inventoryRepository?.updateInventoryItem(
                                                    existing.copy(
                                                        status = InventoryStatus.OWNED,
                                                        soldDate = null,
                                                        soldDateNum = null,
                                                        soldTo = null,
                                                        dispositionNotes = null,
                                                        financialDetails =
                                                            existing.financialDetails?.copy(
                                                                soldPrice = null,
                                                                realizedGainLoss = null,
                                                            ),
                                                    ),
                                                )
                                            } else {
                                                inventoryRepository?.updateInventoryItemsStatus(
                                                    listOf(summary.id),
                                                    InventoryStatus.OWNED,
                                                )
                                            }
                                            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem(activeItem.id))
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Undo,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Revert Sale (Move back to Owned)", fontWeight = FontWeight.Medium)
                            }
                        }
                        CompanionOwnershipStatus.NOT_OWNED -> {
                            AttributeRow(label = "Status", value = "Not in Collection")
                            state.priceHistory.firstOrNull()?.let { est ->
                                AttributeRow(label = "Est. Catalog Value", value = "${est.currency} ${est.price}")
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = { showAcquireDialog = true },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AddCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Mark Acquired", fontWeight = FontWeight.Bold, maxLines = 1)
                                }

                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            val newId = "inv_" + generateUuidString()
                                            val newItem =
                                                InventoryItemModel(
                                                    id = newId,
                                                    referenceItemId = activeItem.id,
                                                    conditionId = null,
                                                    status = InventoryStatus.WANTED,
                                                    customAttributes = "{}",
                                                )
                                            inventoryRepository?.insertInventoryItem(newItem)
                                            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem(activeItem.id))
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.StarBorder,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Want List", fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // 4. Variants Section (if any exist)
            if (variants.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SectionHeader(
                            icon = Icons.Outlined.FolderSpecial,
                            title = "Variants & Varieties (${variants.size})",
                        )

                        variants.forEach { (variantItem, variantType) ->
                            VariantItemRow(
                                variant = variantItem,
                                variantType = variantType,
                                onLoadImageBlob = viewModel::loadImageBlob,
                                onClick = { onSelectVariant(variantItem) },
                            )
                        }
                    }
                }
            }

            // 5. Notes & Description (if present)
            val description = activeItem.details["Description"] ?: activeItem.details["description"]
            val notes = state.notes
            if (!description.isNullOrBlank() || notes.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SectionHeader(
                            icon = Icons.Outlined.Info,
                            title = "Notes & Details",
                        )

                        description?.takeIf { it.isNotBlank() }?.let { desc ->
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        notes.forEach { note ->
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                text = note.content,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            note.createdAt?.let { date ->
                                Text(
                                    text = date,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showAcquireDialog) {
        val wantedSummary = state.inventorySummary.firstOrNull { it.status.equals("WANTED", ignoreCase = true) }
        CompanionAcquireItemDialog(
            itemTitle = activeItem.title,
            catalogCode = activeItem.catalogCode,
            conditions = state.conditions,
            onConfirm = { price, seller, date, conditionId ->
                scope.launch {
                    if (wantedSummary != null) {
                        val existing = inventoryRepository?.getInventoryItemById(wantedSummary.id)?.firstOrNull()
                        if (existing != null) {
                            inventoryRepository?.updateInventoryItem(
                                existing.copy(
                                    status = InventoryStatus.OWNED,
                                    conditionId = conditionId ?: existing.conditionId,
                                    acquisitionDate = date,
                                    acquisitionDateNum = date?.let { parseDateToNum(it) },
                                    acquiredFrom = seller,
                                    financialDetails =
                                        (existing.financialDetails ?: FinancialDetails()).copy(
                                            purchasePrice = price ?: existing.financialDetails?.purchasePrice,
                                        ),
                                ),
                            )
                        } else {
                            inventoryRepository?.updateInventoryItemsStatus(
                                listOf(wantedSummary.id),
                                InventoryStatus.OWNED,
                            )
                        }
                    } else {
                        val newId = "inv_" + generateUuidString()
                        val newItem =
                            InventoryItemModel(
                                id = newId,
                                referenceItemId = activeItem.id,
                                conditionId = conditionId,
                                status = InventoryStatus.OWNED,
                                acquisitionDate = date,
                                acquisitionDateNum = date?.let { parseDateToNum(it) },
                                acquiredFrom = seller,
                                financialDetails = if (price != null) FinancialDetails(purchasePrice = price) else null,
                                customAttributes = "{}",
                            )
                        inventoryRepository?.insertInventoryItem(newItem)
                    }
                    viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem(activeItem.id))
                    showAcquireDialog = false
                }
            },
            onDismiss = { showAcquireDialog = false },
        )
    }

    if (showDispositionDialog) {
        val summaries = state.inventorySummary.filter { it.status.equals("OWNED", ignoreCase = true) }
        val primary = summaries.firstOrNull()
        CompanionDispositionDialog(
            itemTitle = activeItem.title,
            catalogCode = activeItem.catalogCode,
            costBasis = primary?.purchasePrice ?: ownershipInfo.totalCost,
            onConfirm = { soldPrice, buyer, soldDate, notes ->
                scope.launch {
                    if (primary != null) {
                        val existing = inventoryRepository?.getInventoryItemById(primary.id)?.firstOrNull()
                        if (existing != null) {
                            val cost = existing.purchasePrice ?: 0.0
                            val gainLoss = soldPrice?.let { it - cost }
                            inventoryRepository?.updateInventoryItem(
                                existing.copy(
                                    status = InventoryStatus.SOLD,
                                    soldDate = soldDate,
                                    soldDateNum = soldDate?.let { parseDateToNum(it) },
                                    soldTo = buyer,
                                    dispositionNotes = notes,
                                    financialDetails =
                                        (existing.financialDetails ?: FinancialDetails()).copy(
                                            soldPrice = soldPrice,
                                            realizedGainLoss = gainLoss,
                                        ),
                                ),
                            )
                        } else {
                            inventoryRepository?.updateInventoryItemsStatus(
                                listOf(primary.id),
                                InventoryStatus.SOLD,
                            )
                        }
                    }
                    viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem(activeItem.id))
                    showDispositionDialog = false
                }
            },
            onDismiss = { showDispositionDialog = false },
        )
    }
}

@Composable
private fun SectionHeader(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun AttributeRow(
    label: String,
    value: String,
    isHighlight: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (isHighlight) FontWeight.Bold else FontWeight.Medium,
            color = if (isHighlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun VariantItemRow(
    variant: ReferenceItemModel,
    variantType: String,
    onLoadImageBlob: suspend (String) -> ByteArray?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Thumbnail
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(44.dp),
            ) {
                CatalogItemImage(
                    item = variant,
                    onLoadImageBlob = onLoadImageBlob,
                    enableLightbox = false,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Info
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    variant.catalogCode?.let { code ->
                        Text(
                            text = code,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(
                        text = variant.title,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    ) {
                        Text(
                            text = variantType,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }

                    val detail = variant.details["Perforation"] ?: variant.details["Colors"] ?: variant.displayFaceValue
                    if (detail.isNotBlank()) {
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Open Icon (square with arrow)
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                contentDescription = "View variant details",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
