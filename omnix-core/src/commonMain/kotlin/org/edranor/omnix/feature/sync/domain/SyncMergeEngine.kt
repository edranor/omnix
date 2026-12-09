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

package org.edranor.omnix.feature.sync.domain

import org.edranor.omnix.core.eventbus.AppEventBus
import org.edranor.omnix.core.eventbus.SyncMergeEvent
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.database.OmnixDatabase
import kotlin.io.encoding.Base64

/**
 * Transactional merge processor applying mobile delta payloads into the primary database.
 * Ensures referential integrity, auto-provisions missing currencies, and broadcasts UI update events.
 *
 * @param database Active SQLDelight [OmnixDatabase] instance.
 * @param appEventBus Application event bus to notify UI components of merged entities.
 */
class SyncMergeEngine(
    private val database: OmnixDatabase,
    private val appEventBus: AppEventBus? = null,
) {
    /**
     * Applies a [SyncDeltaPayload] inside a single atomic SQLite transaction.
     *
     * @param payload Incoming field acquisition and delta records from mobile.
     * @return [SyncDeltaResponse] summarizing the outcome and number of merged records.
     */
    @Suppress("TooGenericExceptionCaught")
    fun merge(payload: SyncDeltaPayload): SyncDeltaResponse {
        var mergedCount = 0
        val affectedRefIds = mutableSetOf<String>()

        try {
            database.transaction {
                mergedCount += mergeImages(payload.newImages)
                mergedCount += mergeInventoryItems(payload.inventoryAdditions + payload.inventoryUpdates, affectedRefIds)
                mergedCount += mergeFinancials(payload.financials)
                mergedCount += mergeLocations(payload.locations)
                mergedCount += mergeItemImages(payload.itemImages)
                mergedCount += mergeNotes(payload.notes, affectedRefIds)
            }

            // Post-commit UI notifications
            for (refId in affectedRefIds) {
                appEventBus?.notifyReferenceItemUpdated(refId)
            }
            if (affectedRefIds.isNotEmpty() || mergedCount > 0) {
                appEventBus?.notifyReferenceItemUpdated("")
                appEventBus?.notifyCategoryUpdated("")
            }

            val deviceName = payload.deviceId.ifBlank { "Mobile" }
            val message = "Field acquisitions successfully merged ($mergedCount record(s) from $deviceName)."
            appEventBus?.notifySyncMerge(
                SyncMergeEvent(
                    deviceId = payload.deviceId,
                    mergedCount = mergedCount,
                    message = message,
                    timestamp = payload.timestamp,
                ),
            )

            OmnixLogger.i("SyncMergeEngine", message)
            return SyncDeltaResponse(
                success = true,
                mergedRecords = mergedCount,
                message = message,
            )
        } catch (e: Exception) {
            val errorMsg = "Sync delta merge failed: ${e.message}"
            OmnixLogger.e("SyncMergeEngine", errorMsg, e)
            return SyncDeltaResponse(
                success = false,
                mergedRecords = 0,
                message = errorMsg,
                errors = listOf(e.message ?: "Unknown merge failure"),
            )
        }
    }

    private fun mergeImages(newImages: List<SyncImageDto>): Int {
        var count = 0
        for (img in newImages) {
            if (img.hash.isNotBlank() && img.base64Data.isNotBlank()) {
                val cleanB64 = img.base64Data.substringAfter("base64,").trim()
                val bytes = Base64.decode(cleanB64)
                database.collectiblesQueries.insertImageBlob(img.hash, bytes)
                count++
            }
        }
        return count
    }

    private fun mergeInventoryItems(
        items: List<InventoryItemSyncDto>,
        affectedRefIds: MutableSet<String>,
    ): Int {
        var count = 0
        for (item in items) {
            val existing = database.collectiblesQueries.getInventoryItemById(item.id).executeAsOneOrNull()
            if (existing == null) {
                database.collectiblesQueries.insertOrReplaceInventoryItem(
                    id = item.id,
                    reference_item_id = item.referenceItemId,
                    condition_id = item.conditionId,
                    status = item.status,
                    custom_attributes = item.customAttributes ?: "{}",
                    acquisition_date = item.acquisitionDate,
                    acquisition_date_num = item.acquisitionDateNum,
                    acquired_from = item.acquiredFrom,
                    sold_date = null,
                    sold_date_num = null,
                    sold_to = null,
                    disposition_notes = item.dispositionNotes,
                )
            } else {
                database.collectiblesQueries.updateInventoryItem(
                    condition_id = item.conditionId ?: existing.condition_id,
                    status = item.status,
                    custom_attributes = item.customAttributes ?: existing.custom_attributes,
                    acquisition_date = item.acquisitionDate ?: existing.acquisition_date,
                    acquisition_date_num = item.acquisitionDateNum ?: existing.acquisition_date_num,
                    acquired_from = item.acquiredFrom ?: existing.acquired_from,
                    sold_date = existing.sold_date,
                    sold_date_num = existing.sold_date_num,
                    sold_to = existing.sold_to,
                    disposition_notes = item.dispositionNotes ?: existing.disposition_notes,
                    id = item.id,
                )
            }
            item.referenceItemId?.let { affectedRefIds.add(it) }
            count++
        }
        return count
    }

    private fun mergeFinancials(financials: List<InventoryFinancialSyncDto>): Int {
        var count = 0
        for (fin in financials) {
            ensureCurrencyExists(fin.currency)
            fin.originalCurrency?.let { ensureCurrencyExists(it) }

            val resolvedCurrency = fin.currency.trim().ifEmpty { "USD" }
            database.collectiblesQueries.insertInventoryItemFinancial(
                inventory_item_id = fin.inventoryItemId,
                currency = resolvedCurrency,
                purchase_price = fin.purchasePrice,
                original_purchase_price = fin.originalPurchasePrice,
                original_currency = fin.originalCurrency,
                cost_additional = fin.costAdditional ?: 0.0,
                current_value = fin.currentValue,
                replacement_value = null,
                sold_price = fin.soldPrice,
            )
            count++
        }
        return count
    }

    private fun mergeItemImages(itemImages: List<InventoryItemImageSyncDto>): Int {
        var count = 0
        for (itemImg in itemImages) {
            database.collectiblesQueries.insertOrReplaceInventoryItemImage(
                id = itemImg.id,
                inventory_item_id = itemImg.inventoryItemId,
                image_hash = itemImg.imageHash,
                original_filename = itemImg.originalFilename,
                caption = itemImg.caption,
                is_primary = itemImg.isPrimary,
                sort_order = itemImg.sortOrder,
            )
            count++
        }
        return count
    }

    private fun mergeNotes(
        notes: List<SyncNoteDto>,
        affectedRefIds: MutableSet<String>,
    ): Int {
        var count = 0
        for (note in notes) {
            if (note.referenceItemId != null) {
                database.collectiblesQueries.insertOrReplaceReferenceItemNote(
                    id = note.id,
                    reference_item_id = note.referenceItemId,
                    note_date = note.noteDate,
                    note_date_num = note.noteDateNum,
                    title = note.title,
                    content = note.content,
                )
                affectedRefIds.add(note.referenceItemId)
                count++
            } else if (note.inventoryItemId != null) {
                database.collectiblesQueries.insertOrReplaceInventoryItemNote(
                    id = note.id,
                    inventory_item_id = note.inventoryItemId,
                    note_date = note.noteDate,
                    note_date_num = note.noteDateNum,
                    title = note.title,
                    content = note.content,
                )
                count++
            }
        }
        return count
    }

    private fun ensureCurrencyExists(rawCode: String?) {
        if (rawCode.isNullOrBlank()) return
        val code = rawCode.trim().uppercase()
        val exists = database.collectiblesQueries.getCurrencyRateByCode(code).executeAsOneOrNull() != null
        if (!exists) {
            database.collectiblesQueries.insertCurrencyRate(
                code = code,
                name = code,
                symbol = code,
                rate_to_base = 1.0,
                is_base = 0L,
            )
            OmnixLogger.i("SyncMergeEngine", "Auto-provisioned missing currency: $code")
        }
    }

    private fun mergeLocations(locations: List<InventoryItemLocationSyncDto>): Int {
        var count = 0
        for (loc in locations) {
            if (loc.inventoryItemId.isNotBlank()) {
                val targetLocationId = ensureLocationExists(loc.locationId, loc.locationName, loc.locationType)
                database.collectiblesQueries.insertOrUpdateLocationQuantity(
                    inventory_item_id = loc.inventoryItemId,
                    location_id = targetLocationId,
                    quantity = loc.quantity.coerceAtLeast(1L),
                )
                count++
            }
        }
        return count
    }

    private fun ensureLocationExists(
        id: String,
        name: String?,
        type: String?,
    ): String {
        val existing = database.collectiblesQueries.getLocationById(id).executeAsOneOrNull()
        if (existing != null) return existing.id

        val effectiveName = name?.trim()?.ifBlank { null } ?: "New Acquisitions"
        val existingByName = database.collectiblesQueries.getLocationByName(effectiveName).executeAsOneOrNull()
        if (existingByName != null) return existingByName.id

        val effectiveType = type?.trim()?.ifBlank { null } ?: "Storage"
        val finalId = id.ifBlank { "loc_${effectiveName.hashCode().toUInt()}_global" }
        database.collectiblesQueries.insertOrIgnoreLocation(
            id = finalId,
            category_id = null,
            parent_location_id = null,
            type = effectiveType,
            name = effectiveName,
        )
        return finalId
    }
}
