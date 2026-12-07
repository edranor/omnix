package org.edranor.omnix.feature.inventory.data

import org.edranor.omnix.database.GetAllInventoryItemImages
import org.edranor.omnix.database.GetImagesForInventoryItem
import org.edranor.omnix.database.Inventory_item_image
import org.edranor.omnix.feature.inventory.domain.InventoryItemImageModel

/** Maps a database [Inventory_item_image] entity to domain [InventoryItemImageModel]. */
fun Inventory_item_image.toDomainModel(): InventoryItemImageModel {
    return InventoryItemImageModel(
        id = id,
        inventoryItemId = inventory_item_id,
        originalFilename = original_filename,
        imageData = null,
        isPrimary = is_primary,
        sortOrder = sort_order,
        createdAt = created_at,
        caption = caption,
        imageHash = image_hash,
    )
}

/** Maps a [GetImagesForInventoryItem] query result to domain [InventoryItemImageModel]. */
fun GetImagesForInventoryItem.toDomainModel(): InventoryItemImageModel {
    return InventoryItemImageModel(
        id = id,
        inventoryItemId = inventory_item_id,
        originalFilename = original_filename,
        imageData = image_data,
        isPrimary = is_primary,
        sortOrder = sort_order,
        createdAt = created_at,
        caption = caption,
        imageHash = image_hash,
    )
}

/** Maps a [GetAllInventoryItemImages] query result to domain [InventoryItemImageModel]. */
fun GetAllInventoryItemImages.toDomainModel(): InventoryItemImageModel {
    return InventoryItemImageModel(
        id = id,
        inventoryItemId = inventory_item_id,
        originalFilename = original_filename,
        imageData = image_data,
        isPrimary = is_primary,
        sortOrder = sort_order,
        createdAt = created_at,
        caption = caption,
        imageHash = image_hash,
    )
}

/** Maps a [org.edranor.omnix.database.GetInventoryImagesForReferenceItem] query result to [org.edranor.omnix.feature.inventory.domain.OwnedCopyImageModel]. */
fun org.edranor.omnix.database.GetInventoryImagesForReferenceItem.toDomainModel(): org.edranor.omnix.feature.inventory.domain.OwnedCopyImageModel {
    return org.edranor.omnix.feature.inventory.domain.OwnedCopyImageModel(
        id = id,
        inventoryItemId = inventory_item_id,
        imageHash = image_hash,
        originalFilename = original_filename,
        caption = caption,
        imageData = null,
        isPrimary = is_primary,
        isAltImage = 0L,
        sortOrder = sort_order,
        createdAt = created_at,
        conditionCode = condition_code,
        status = status,
        locationName = location_name,
    )
}
