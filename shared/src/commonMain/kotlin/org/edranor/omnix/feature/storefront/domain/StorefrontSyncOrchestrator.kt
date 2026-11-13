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

package org.edranor.omnix.feature.storefront.domain

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.parseDateToNum
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.storefront.data.StorefrontApiClient
import org.edranor.omnix.feature.storefront.domain.repository.StorefrontRepository
import kotlin.time.Duration.Companion.minutes

data class StorefrontNotification(
    val title: String,
    val message: String,
    val isError: Boolean = false,
)

sealed interface StorefrontSyncState {
    data object Idle : StorefrontSyncState

    data object Syncing : StorefrontSyncState

    data class Success(val message: String) : StorefrontSyncState

    data class Error(val error: String) : StorefrontSyncState
}

class StorefrontSyncOrchestrator(
    private val apiClient: StorefrontApiClient,
    private val storefrontRepository: StorefrontRepository,
    private val inventoryRepository: InventoryRepository,
    private val settingsRepository: SettingsRepository,
    private val database: OmnixDatabase,
    private val coroutineScope: CoroutineScope,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val syncMutex = Mutex()
    private var pollingJob: Job? = null

    private val _syncState = MutableStateFlow<StorefrontSyncState>(StorefrontSyncState.Idle)
    val syncState: StateFlow<StorefrontSyncState> = _syncState.asStateFlow()

    private val _unreadInquiriesCount = MutableStateFlow(0)
    val unreadInquiriesCount: StateFlow<Int> = _unreadInquiriesCount.asStateFlow()

    private val _recentSalesCount = MutableStateFlow(0)
    val recentSalesCount: StateFlow<Int> = _recentSalesCount.asStateFlow()

    private val _notifications = MutableSharedFlow<StorefrontNotification>(extraBufferCapacity = 64)
    val notifications: SharedFlow<StorefrontNotification> = _notifications.asSharedFlow()

    private val _cachedCapabilities = MutableStateFlow<List<StoreCapabilities>>(emptyList())
    val cachedCapabilities: StateFlow<List<StoreCapabilities>> = _cachedCapabilities.asStateFlow()

    init {
        // Load initial cached capabilities from settings if available
        val cachedJson = settingsRepository.storefrontCapabilitiesCacheJson.value
        if (cachedJson.isNotBlank()) {
            try {
                val list = json.decodeFromString(ListSerializer(StoreCapabilities.serializer()), cachedJson)
                _cachedCapabilities.value = list
            } catch (e: Exception) {
                OmnixLogger.w("StorefrontSyncOrchestrator", "Failed to deserialize cached capabilities: ${e.message}")
            }
        }
    }

    /**
     * Starts the orchestrator: executes startup sync and begins interval polling loop.
     */
    fun start() {
        if (pollingJob != null) return

        pollingJob =
            coroutineScope.launch(dispatcher) {
                val url = settingsRepository.storefrontUrl.value
                val token = settingsRepository.storefrontApiToken.value

                // 1. Startup trigger
                if (url.isNotBlank() && token.isNotBlank()) {
                    refreshCapabilities(url, token)
                    syncNow(silent = true)
                }

                // 2. Configurable interval loop
                while (isActive) {
                    val intervalMins = settingsRepository.storefrontSyncIntervalMinutes.value
                    if (intervalMins > 0) {
                        delay(intervalMins.minutes)
                        val activeUrl = settingsRepository.storefrontUrl.value
                        val activeToken = settingsRepository.storefrontApiToken.value
                        if (activeUrl.isNotBlank() && activeToken.isNotBlank()) {
                            syncNow(silent = true)
                        }
                    } else {
                        // Check every minute if interval setting changed
                        delay(1.minutes)
                    }
                }
            }
    }

    fun stop() {
        pollingJob?.cancel()
        pollingJob = null
    }

    /**
     * Refreshes capabilities from omnix-storefront server and updates cache.
     */
    suspend fun refreshCapabilities(
        url: String,
        token: String,
    ): Result<List<StoreCapabilities>> {
        val result = apiClient.getCapabilities(url, token)
        result.onSuccess { caps ->
            _cachedCapabilities.value = caps
            try {
                val capsJson = json.encodeToString(ListSerializer(StoreCapabilities.serializer()), caps)
                settingsRepository.updateStorefrontCapabilitiesCacheJson(capsJson)
            } catch (e: Exception) {
                OmnixLogger.w("StorefrontSyncOrchestrator", "Failed to cache capabilities JSON: ${e.message}")
            }
        }
        return result
    }

    /**
     * 3. On-demand ("Sync Now") trigger: pulls updates, reconciles events, and acks cursor.
     */
    suspend fun syncNow(silent: Boolean = false): Result<Int> {
        val url = settingsRepository.storefrontUrl.value
        val token = settingsRepository.storefrontApiToken.value

        if (url.isBlank() || token.isBlank()) {
            val error = "Storefront URL and API Token must be configured in Settings"
            if (!silent) _syncState.value = StorefrontSyncState.Error(error)
            return Result.failure(IllegalStateException(error))
        }

        return syncMutex.withLock {
            _syncState.value = StorefrontSyncState.Syncing
            try {
                // Refresh capabilities as part of sync
                refreshCapabilities(url, token)

                var cursor = settingsRepository.storefrontLastSyncCursor.value.takeIf { it.isNotBlank() }
                var totalProcessed = 0
                var hasMore = true

                while (hasMore) {
                    val updateResult = apiClient.pullUpdates(url, token, cursor)
                    if (updateResult.isFailure) {
                        val ex = updateResult.exceptionOrNull() ?: RuntimeException("Unknown pull error")
                        _syncState.value = StorefrontSyncState.Error(ex.message ?: "Failed to pull updates")
                        return@withLock Result.failure(ex)
                    }

                    val response = updateResult.getOrThrow()
                    val events = response.events

                    if (events.isNotEmpty()) {
                        for (event in events) {
                            reconcileEvent(event)
                            totalProcessed++
                        }
                    }

                    val newCursor = response.cursor
                    if (!newCursor.isNullOrBlank()) {
                        cursor = newCursor
                        settingsRepository.updateStorefrontLastSyncCursor(newCursor)
                        apiClient.ackUpdates(url, token, newCursor)
                    }

                    hasMore = response.hasMore && events.isNotEmpty()
                }

                val nowTimestamp = "Just now"
                settingsRepository.updateStorefrontLastSyncedTimestamp(nowTimestamp)
                val successMessage = if (totalProcessed > 0) "Synced $totalProcessed updates" else "Storefront is up to date"
                _syncState.value = StorefrontSyncState.Success(successMessage)
                Result.success(totalProcessed)
            } catch (e: Exception) {
                OmnixLogger.e("StorefrontSyncOrchestrator", "Sync failed: ${e.message}", e)
                _syncState.value = StorefrontSyncState.Error(e.message ?: "Sync error")
                Result.failure(e)
            }
        }
    }

    /**
     * Automated event reconciliation inside SQLite transaction.
     */
    internal suspend fun reconcileEvent(event: SyncEvent) {
        when (event.type.uppercase()) {
            "ITEM_SOLD" -> reconcileItemSold(event)
            "INQUIRY_RECEIVED" -> reconcileInquiryReceived(event)
            "LISTING_ERROR" -> reconcileListingError(event)
            "ITEM_RESERVED" -> reconcileItemReserved(event)
            else -> {
                OmnixLogger.d("StorefrontSyncOrchestrator", "Ignoring unknown event type: ${event.type}")
            }
        }
    }

    private suspend fun reconcileItemSold(event: SyncEvent) {
        val invId = event.inventoryItemId ?: return
        val currentItem = inventoryRepository.getInventoryItemById(invId).firstOrNull()

        val dateStr = event.timestamp.substringBefore("T")
        val dateNum = parseDateToNum(dateStr)

        if (currentItem != null) {
            val updatedFinancial =
                (currentItem.financialDetails ?: FinancialDetails()).copy(
                    soldPrice = event.saleDetails?.soldPrice ?: currentItem.financialDetails?.soldPrice,
                    currency = event.saleDetails?.currency ?: currentItem.financialDetails?.currency ?: "GBP",
                )
            val updatedItem =
                currentItem.copy(
                    status = InventoryStatus.SOLD,
                    soldDate = dateStr,
                    soldDateNum = dateNum,
                    soldTo = event.saleDetails?.buyerHandle ?: currentItem.soldTo,
                    financialDetails = updatedFinancial,
                )
            inventoryRepository.updateInventoryItem(updatedItem)
        }

        storefrontRepository.updateListingStatus(
            inventoryItemId = invId,
            status = StorefrontListingStatus.SOLD,
            syncedAt = event.timestamp,
        )

        _recentSalesCount.value += 1

        val soldPriceStr = event.saleDetails?.soldPrice?.let { " for ${event.saleDetails.currency} $it" } ?: ""
        val channelStr = event.channel?.let { " on $it" } ?: ""
        val itemLabel = resolveItemDisplayLabel(invId)
        val notificationMsg = "$itemLabel sold$channelStr$soldPriceStr. Inventory updated."
        _notifications.emit(StorefrontNotification("Item Sold", notificationMsg))
    }

    private suspend fun reconcileInquiryReceived(event: SyncEvent) {
        val invId = event.inventoryItemId
        val inq = event.inquiryDetails

        if (invId != null && inq != null) {
            val noteId = "note_${event.eventId}"
            val dateStr = event.timestamp.substringBefore("T")
            val dateNum = parseDateToNum(dateStr) ?: 0L
            val content =
                buildString {
                    if (!inq.senderEmail.isNullOrBlank()) {
                        append("From: ${inq.senderName} <${inq.senderEmail}>\n\n")
                    } else {
                        append("From: ${inq.senderName}\n\n")
                    }
                    append(inq.message)
                }
            try {
                database.itemNotesQueries.insertInventoryItemNote(
                    id = noteId,
                    inventory_item_id = invId,
                    note_date = dateStr,
                    note_date_num = dateNum,
                    title = "Storefront Inquiry: ${inq.senderName}",
                    content = content,
                    created_at = event.timestamp,
                )
            } catch (e: Exception) {
                OmnixLogger.w("StorefrontSyncOrchestrator", "Failed to save inquiry note: ${e.message}")
            }
        }

        _unreadInquiriesCount.value += 1

        val sender = inq?.senderName ?: "A buyer"
        val subject = if (invId != null) "on ${resolveItemDisplayLabel(invId)}" else "general inquiry"
        val notificationMsg = "New inquiry from $sender $subject"
        _notifications.emit(StorefrontNotification("Storefront Inquiry", notificationMsg))
    }

    private suspend fun reconcileListingError(event: SyncEvent) {
        val invId = event.inventoryItemId ?: return
        val errorMsg = event.error ?: "Marketplace sync error"
        storefrontRepository.updateListingStatus(
            inventoryItemId = invId,
            status = StorefrontListingStatus.ERROR,
            errorMessage = errorMsg,
            syncedAt = event.timestamp,
        )
        val itemLabel = resolveItemDisplayLabel(invId)
        _notifications.emit(StorefrontNotification("Listing Sync Error", "Error for $itemLabel: $errorMsg", isError = true))
    }

    private suspend fun reconcileItemReserved(event: SyncEvent) {
        val invId = event.inventoryItemId ?: return
        storefrontRepository.updateListingStatus(
            inventoryItemId = invId,
            status = StorefrontListingStatus.RESERVED,
            syncedAt = event.timestamp,
        )
        inventoryRepository.updateInventoryItemsStatus(
            listOf(invId),
            org.edranor.omnix.feature.inventory.domain.InventoryStatus.RESERVED,
        )
        val itemLabel = resolveItemDisplayLabel(invId)
        _notifications.emit(StorefrontNotification("Item Reserved", "$itemLabel has been reserved pending payment."))
    }

    private suspend fun resolveItemDisplayLabel(invId: String): String {
        val listing = storefrontRepository.getStorefrontListingSync(invId)
        val sku = listing?.sku?.takeIf { it.isNotBlank() }
        val title =
            listing?.listingTitleOverride?.takeIf { it.isNotBlank() }
                ?: findWarehouseItemTitleOrNull(invId)
        return formatLabelFromTitleAndSku(title, sku)
    }

    private fun findWarehouseItemTitleOrNull(invId: String): String? =
        try {
            database.collectiblesQueries.getInventoryItemById(invId).executeAsOneOrNull()?.title?.takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            OmnixLogger.d("StorefrontSyncOrchestrator", "Unable to resolve title for item: ${e.message}")
            null
        }

    private fun formatLabelFromTitleAndSku(
        title: String?,
        sku: String?,
    ): String =
        when {
            title != null && sku != null -> "$title ($sku)"
            title != null -> title
            sku != null -> sku
            else -> "Specimen"
        }
}
