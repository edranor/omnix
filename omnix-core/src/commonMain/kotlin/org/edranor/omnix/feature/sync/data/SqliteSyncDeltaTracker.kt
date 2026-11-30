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

package org.edranor.omnix.feature.sync.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.core.utils.getCurrentIsoDate
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.database.Sync_delta_log
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.sync.domain.InventoryFinancialSyncDto
import org.edranor.omnix.feature.sync.domain.InventoryItemImageSyncDto
import org.edranor.omnix.feature.sync.domain.InventoryItemLocationSyncDto
import org.edranor.omnix.feature.sync.domain.InventoryItemSyncDto
import org.edranor.omnix.feature.sync.domain.SyncDeltaLogEntryDto
import org.edranor.omnix.feature.sync.domain.SyncDeltaPayload
import org.edranor.omnix.feature.sync.domain.SyncDeltaTracker
import org.edranor.omnix.feature.sync.domain.SyncImageDto
import org.edranor.omnix.feature.sync.domain.SyncNoteDto

@Serializable
private data class ItemWithFinancialDelta(
    val item: InventoryItemSyncDto,
    val financial: InventoryFinancialSyncDto? = null,
    val locations: List<InventoryItemLocationSyncDto> = emptyList(),
)

@Serializable
private data class ImageDelta(
    val itemImage: InventoryItemImageSyncDto,
    val base64Data: String? = null,
)

/**
 * SQLite-backed implementation of [SyncDeltaTracker] persisting offline field changes to `sync_delta_log`.
 *
 * @param database Active [OmnixDatabase] instance.
 */
class SqliteSyncDeltaTracker(
    private val database: OmnixDatabase,
) : SyncDeltaTracker {
    private val json = Json { ignoreUnknownKeys = true }

    override fun recordInventoryItem(
        item: InventoryItemModel,
        isUpdate: Boolean,
    ) {
        try {
            val syncItem =
                InventoryItemSyncDto(
                    id = item.id,
                    referenceItemId = item.referenceItemId,
                    conditionId = item.conditionId,
                    status = item.status.name,
                    acquisitionDate = item.acquisitionDate,
                    acquisitionDateNum = item.acquisitionDateNum,
                    acquiredFrom = item.acquiredFrom,
                    customAttributes = item.customAttributes,
                    dispositionNotes = item.dispositionNotes,
                    createdAt = getCurrentIsoDate(),
                )

            val financialDto =
                item.financialDetails?.let { fin ->
                    InventoryFinancialSyncDto(
                        inventoryItemId = item.id,
                        currency = fin.currency,
                        purchasePrice = fin.purchasePrice,
                        originalPurchasePrice = fin.originalPurchasePrice,
                        originalCurrency = fin.originalCurrency,
                        costAdditional = fin.costAdditional,
                        currentValue = fin.currentValue,
                        soldPrice = fin.soldPrice,
                    )
                }

            val locationDtos =
                item.locationQuantities.map { loc ->
                    InventoryItemLocationSyncDto(
                        inventoryItemId = item.id,
                        locationId = loc.locationId,
                        locationName = loc.locationName,
                        quantity = loc.quantity.toLong(),
                    )
                }

            val payloadStr = json.encodeToString(ItemWithFinancialDelta(syncItem, financialDto, locationDtos))
            val action = if (isUpdate) "UPDATE" else "INSERT"

            database.collectiblesQueries.insertSyncDelta(
                id = generateUuidString(),
                action_type = action,
                entity_type = "inventory_item",
                entity_id = item.id,
                payload = payloadStr,
                created_at = getCurrentIsoDate(),
            )
        } catch (e: Exception) {
            OmnixLogger.e("SqliteSyncDeltaTracker", "Failed to record inventory item delta: ${e.message}", e)
        }
    }

    override fun recordInventoryItems(items: List<InventoryItemModel>) {
        for (item in items) {
            recordInventoryItem(item, isUpdate = false)
        }
    }

    override fun recordInventoryItemImage(
        id: String,
        inventoryItemId: String,
        imageHash: String,
        base64Data: String?,
        originalFilename: String?,
        caption: String?,
        isPrimary: Long,
        sortOrder: Long,
    ) {
        try {
            val imageDto =
                InventoryItemImageSyncDto(
                    id = id,
                    inventoryItemId = inventoryItemId,
                    imageHash = imageHash,
                    originalFilename = originalFilename,
                    caption = caption,
                    isPrimary = isPrimary,
                    sortOrder = sortOrder,
                )
            val payloadStr = json.encodeToString(ImageDelta(imageDto, base64Data))

            database.collectiblesQueries.insertSyncDelta(
                id = generateUuidString(),
                action_type = "INSERT",
                entity_type = "inventory_item_image",
                entity_id = id,
                payload = payloadStr,
                created_at = getCurrentIsoDate(),
            )
        } catch (e: Exception) {
            OmnixLogger.e("SqliteSyncDeltaTracker", "Failed to record image delta: ${e.message}", e)
        }
    }

    override fun recordNote(
        id: String,
        noteDate: String,
        noteDateNum: Long,
        title: String?,
        content: String,
        referenceItemId: String?,
        inventoryItemId: String?,
    ) {
        try {
            val noteDto =
                SyncNoteDto(
                    id = id,
                    referenceItemId = referenceItemId,
                    inventoryItemId = inventoryItemId,
                    noteDate = noteDate,
                    noteDateNum = noteDateNum,
                    title = title,
                    content = content,
                )
            val payloadStr = json.encodeToString(noteDto)

            database.collectiblesQueries.insertSyncDelta(
                id = generateUuidString(),
                action_type = "INSERT",
                entity_type = "note",
                entity_id = id,
                payload = payloadStr,
                created_at = getCurrentIsoDate(),
            )
        } catch (e: Exception) {
            OmnixLogger.e("SqliteSyncDeltaTracker", "Failed to record note delta: ${e.message}", e)
        }
    }

    override fun getPendingCount(): Long {
        return try {
            database.collectiblesQueries.countSyncDeltas().executeAsOne()
        } catch (_: Exception) {
            0L
        }
    }

    override fun buildPayload(
        deviceId: String,
        token: String?,
    ): SyncDeltaPayload {
        val additions = mutableListOf<InventoryItemSyncDto>()
        val updates = mutableListOf<InventoryItemSyncDto>()
        val financials = mutableListOf<InventoryFinancialSyncDto>()
        val locations = mutableListOf<InventoryItemLocationSyncDto>()
        val itemImages = mutableListOf<InventoryItemImageSyncDto>()
        val newImages = mutableListOf<SyncImageDto>()
        val notes = mutableListOf<SyncNoteDto>()
        val rawDeltas = mutableListOf<SyncDeltaLogEntryDto>()

        try {
            val logs = database.collectiblesQueries.getAllSyncDeltas().executeAsList()
            for (log in logs) {
                rawDeltas.add(
                    SyncDeltaLogEntryDto(
                        id = log.id,
                        actionType = log.action_type,
                        entityType = log.entity_type,
                        entityId = log.entity_id,
                        payload = log.payload,
                        createdAt = log.created_at,
                    ),
                )
                parseDeltaLogEntry(log, additions, updates, financials, locations, itemImages, newImages, notes)
            }
        } catch (e: Exception) {
            OmnixLogger.e("SqliteSyncDeltaTracker", "Error reading sync deltas: ${e.message}", e)
        }

        return SyncDeltaPayload(
            token = token,
            deviceId = deviceId,
            timestamp = getCurrentIsoDate(),
            inventoryAdditions = additions,
            inventoryUpdates = updates,
            financials = financials,
            locations = locations,
            itemImages = itemImages,
            newImages = newImages,
            notes = notes,
            rawDeltas = rawDeltas,
        )
    }

    @Suppress("LongParameterList")
    private fun parseDeltaLogEntry(
        log: Sync_delta_log,
        additions: MutableList<InventoryItemSyncDto>,
        updates: MutableList<InventoryItemSyncDto>,
        financials: MutableList<InventoryFinancialSyncDto>,
        locations: MutableList<InventoryItemLocationSyncDto>,
        itemImages: MutableList<InventoryItemImageSyncDto>,
        newImages: MutableList<SyncImageDto>,
        notes: MutableList<SyncNoteDto>,
    ) {
        when (log.entity_type) {
            "inventory_item" -> parseInventoryDelta(log, additions, updates, financials, locations)
            "inventory_item_image" -> parseImageDelta(log, itemImages, newImages)
            "note" -> parseNoteDelta(log, notes)
        }
    }

    private fun parseInventoryDelta(
        log: Sync_delta_log,
        additions: MutableList<InventoryItemSyncDto>,
        updates: MutableList<InventoryItemSyncDto>,
        financials: MutableList<InventoryFinancialSyncDto>,
        locations: MutableList<InventoryItemLocationSyncDto>,
    ) {
        try {
            val data = json.decodeFromString(ItemWithFinancialDelta.serializer(), log.payload)
            if (log.action_type == "UPDATE") {
                updates.add(data.item)
            } else {
                additions.add(data.item)
            }
            data.financial?.let { financials.add(it) }
            locations.addAll(data.locations)
        } catch (e: Exception) {
            OmnixLogger.w("SqliteSyncDeltaTracker", "Could not decode inventory delta: ${e.message}")
        }
    }

    private fun parseImageDelta(
        log: Sync_delta_log,
        itemImages: MutableList<InventoryItemImageSyncDto>,
        newImages: MutableList<SyncImageDto>,
    ) {
        try {
            val data = json.decodeFromString(ImageDelta.serializer(), log.payload)
            itemImages.add(data.itemImage)
            if (!data.base64Data.isNullOrBlank()) {
                newImages.add(SyncImageDto(data.itemImage.imageHash, data.base64Data))
            }
        } catch (e: Exception) {
            OmnixLogger.w("SqliteSyncDeltaTracker", "Could not decode image delta: ${e.message}")
        }
    }

    private fun parseNoteDelta(
        log: Sync_delta_log,
        notes: MutableList<SyncNoteDto>,
    ) {
        try {
            val note = json.decodeFromString(SyncNoteDto.serializer(), log.payload)
            notes.add(note)
        } catch (e: Exception) {
            OmnixLogger.w("SqliteSyncDeltaTracker", "Could not decode note delta: ${e.message}")
        }
    }

    override fun clearDeltas(ids: List<String>) {
        if (ids.isEmpty()) return
        try {
            database.collectiblesQueries.deleteSyncDeltasByIds(ids)
        } catch (e: Exception) {
            OmnixLogger.e("SqliteSyncDeltaTracker", "Failed to clear sync deltas: ${e.message}", e)
        }
    }

    override fun clearAllDeltas() {
        try {
            database.collectiblesQueries.clearAllSyncDeltas()
        } catch (e: Exception) {
            OmnixLogger.e("SqliteSyncDeltaTracker", "Failed to clear all sync deltas: ${e.message}", e)
        }
    }
}
