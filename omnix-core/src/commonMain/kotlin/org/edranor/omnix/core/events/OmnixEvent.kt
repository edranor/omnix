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

package org.edranor.omnix.core.events

/**
 * Base interface for all application domain lifecycle events fired across Omnix.
 */
sealed interface OmnixEvent {
    /**
     * Fired when an image has been added, replaced, or updated.
     *
     * @property hash The SHA-256 content hash of the image.
     * @property referenceItemId Optional ID of the reference item linked to this image.
     * @property inventoryItemId Optional ID of the inventory item linked to this image.
     */
    data class ImageChanged(
        val hash: String,
        val referenceItemId: String? = null,
        val inventoryItemId: String? = null,
    ) : OmnixEvent

    /**
     * Fired when a catalog item has been created or imported.
     *
     * @property itemId The ID of the imported or created reference item.
     * @property categoryId Optional category ID the item belongs to.
     */
    data class ItemImported(
        val itemId: String,
        val categoryId: String? = null,
    ) : OmnixEvent

    /**
     * Fired when a catalog reference item's details, fields, or metadata have been modified.
     *
     * @property itemId The ID of the modified reference item.
     * @property categoryId Optional category ID the item belongs to.
     */
    data class ItemUpdated(
        val itemId: String,
        val categoryId: String? = null,
    ) : OmnixEvent

    /**
     * Fired when an inventory item is added to the collection or converted to owned.
     *
     * @property inventoryId Unique identifier of the inventory item.
     * @property referenceItemId ID of the associated catalog reference item.
     * @property purchasePrice Optional recorded purchase price.
     * @property locationId Optional initial storage location ID.
     */
    data class InventoryItemAcquired(
        val inventoryId: String,
        val referenceItemId: String? = null,
        val purchasePrice: Double? = null,
        val locationId: String? = null,
    ) : OmnixEvent

    /**
     * Fired when an inventory item's ownership/listing status changes.
     *
     * @property inventoryId Unique identifier of the inventory item.
     * @property previousStatus Optional status prior to the transition.
     * @property newStatus The updated status (e.g. OWNED, WANTED, FOR_SALE, SOLD).
     */
    data class InventoryStatusChanged(
        val inventoryId: String,
        val previousStatus: String? = null,
        val newStatus: String,
    ) : OmnixEvent

    /**
     * Fired when an inventory item is sold, traded, or otherwise disposed of.
     *
     * @property inventoryId Unique identifier of the inventory item.
     * @property salePrice Realized disposition price.
     * @property saleDate Date of disposition in ISO-8601 format.
     * @property realizedGainLoss Calculated financial gain or loss.
     */
    data class InventoryItemDisposed(
        val inventoryId: String,
        val salePrice: Double? = null,
        val saleDate: String? = null,
        val realizedGainLoss: Double? = null,
    ) : OmnixEvent

    /**
     * Fired when an inventory item is moved to another storage location, binder, or vault.
     *
     * @property inventoryId Unique identifier of the inventory item.
     * @property oldLocationId Previous storage location ID if known.
     * @property newLocationId New target storage location ID.
     */
    data class ItemLocationChanged(
        val inventoryId: String,
        val oldLocationId: String? = null,
        val newLocationId: String,
    ) : OmnixEvent

    /**
     * Fired when a report generation process completes execution.
     *
     * @property reportId Identifier of the report definition that executed.
     * @property outputPath Path to the generated file or directory bundle.
     * @property success Whether report generation succeeded.
     * @property errorMessage Diagnostic details if the report failed.
     */
    data class ReportCompleted(
        val reportId: String,
        val outputPath: String,
        val success: Boolean,
        val errorMessage: String? = null,
    ) : OmnixEvent

    /**
     * Fired when a batch import of items or catalog data finishes.
     *
     * @property dataSource Name or code of the data source (e.g. Colnect, Omnix, CSV).
     * @property itemsImportedCount Number of items successfully imported.
     * @property hasErrors Whether any records encountered errors during the import.
     */
    data class ImportBatchCompleted(
        val dataSource: String,
        val itemsImportedCount: Int,
        val hasErrors: Boolean = false,
    ) : OmnixEvent

    /**
     * Fired when bulk image discovery and matching finishes.
     *
     * @property totalImagesCount Total images discovered and processed.
     * @property matchedItemsCount Images successfully matched and saved to catalog items.
     */
    data class BulkImagesImported(
        val totalImagesCount: Int,
        val matchedItemsCount: Int,
    ) : OmnixEvent

    /**
     * Fired when a database snapshot/backup is successfully created.
     *
     * @property backupFilePath Absolute path to the newly created backup database file.
     * @property fileSizeBytes Size of the backup file in bytes.
     */
    data class DatabaseBackupCompleted(
        val backupFilePath: String,
        val fileSizeBytes: Long,
    ) : OmnixEvent
}
