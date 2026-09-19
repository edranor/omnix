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

package org.edranor.omnix

import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.util.sha256
import java.io.File
import java.util.UUID
import javax.imageio.ImageIO

/**
 * A utility script configuration to link local images to items in your omnix.db database.
 * Place your images in the `import-images` folder.
 * The filename (without extension) should match the sourceRef of the item (e.g., 516235.jpg -> sourceRef 516235).
 *
 * Set to true to completely remove existing images for an item before importing new ones.
 */
const val REPLACE_EXISTING_IMAGES = false

/**
 * Entry point for executing the bulk local image import utility script.
 */
fun main() {
    println("Starting Local Image Import (Replace mode: $REPLACE_EXISTING_IMAGES)...")

    val dbFile = File("omnix.db")
    if (!dbFile.exists()) {
        println("Error: Could not find database at ${dbFile.absolutePath}")
        return
    }

    val koinApp =
        org.koin.core.context.startKoin {
            modules(
                org.edranor.omnix.di.appModule,
                org.edranor.omnix.di.repositoryModule,
                org.edranor.omnix.di.desktopAppModule,
                org.koin.dsl.module {
                    single<String>(org.koin.core.qualifier.named("dbPath")) { dbFile.absolutePath }
                    single<java.util.prefs.Preferences> { java.util.prefs.Preferences.userRoot().node("import_dummy") }
                },
            )
        }
    val driver = koinApp.koin.get<app.cash.sqldelight.db.SqlDriver>()
    val database = koinApp.koin.get<OmnixDatabase>()

    val imagesDir = File("import-images")
    if (!imagesDir.exists() || !imagesDir.isDirectory) {
        imagesDir.mkdirs()
        println("Created 'import-images' directory. Please place your images there and run again.")
        return
    }

    val imageFiles =
        imagesDir.listFiles { file ->
            file.isFile && file.extension.lowercase() in listOf("jpg", "jpeg", "png", "webp")
        } ?: emptyArray()

    if (imageFiles.isEmpty()) {
        println("No images found in 'import-images' directory.")
        return
    }

    println("Found ${imageFiles.size} images. Linking to database...")

    var linkedCount = 0
    var notFoundCount = 0

    database.transaction {
        imageFiles.forEach { file ->
            val found = processImageFile(file, database)
            if (found) {
                linkedCount++
            } else {
                notFoundCount++
            }
        }
    }

    println("\nDone! Linked $linkedCount images. ($notFoundCount not found)")
    org.koin.core.context.stopKoin()
}

private fun processImageFile(
    file: java.io.File,
    database: org.edranor.omnix.database.OmnixDatabase,
): Boolean {
    val sourceRef = file.nameWithoutExtension.replace(Regex("-(?i)back"), "").replace(Regex("-(?i)altImage"), "")
    var itemId: String? = null
    var categoryId: String = ""

    val queryResult = database.collectiblesQueries.getReferenceItemBySourceRef(sourceRef).executeAsOneOrNull()
    if (queryResult != null) {
        itemId = queryResult.id
        categoryId = queryResult.category_id ?: ""
    }

    if (itemId != null) {
        var existingImages = database.collectiblesQueries.getImagesForReferenceItem(itemId).executeAsList()

        if (REPLACE_EXISTING_IMAGES && existingImages.isNotEmpty()) {
            database.collectiblesQueries.deleteReferenceItemImages(itemId)
            existingImages = emptyList() // Cleared out
        } else if (!REPLACE_EXISTING_IMAGES && existingImages.any { it.original_filename == file.name }) {
            println("Skipped ${file.name} (already exists)")
            return true
        }

        val imageId = java.util.UUID.randomUUID().toString()
        val fileBytes = file.readBytes()

        val maxSortOrder = existingImages.maxOfOrNull { it.sort_order } ?: -1L
        val newSortOrder = maxSortOrder + 1L
        val isPrimary = if (existingImages.isEmpty()) 1L else 0L

        val hasWatermarkKeywords =
            categoryId.contains("stamp", true) ||
                file.name.contains("altImage", true) ||
                file.name.contains("-back", true)
        val isAltImage = hasWatermarkKeywords && isAltImageImage(file)

        val hash = fileBytes.sha256()
        database.collectiblesQueries.insertImageBlob(
            hash = hash,
            image_data = fileBytes,
        )

        database.collectiblesQueries.insertReferenceItemImage(
            id = imageId,
            reference_item_id = itemId,
            image_hash = hash,
            original_filename = file.name,
            caption = null,
            is_primary = isPrimary,
            is_alt_image = if (isAltImage) 1L else 0L,
            sort_order = newSortOrder,
        )
        println("Linked ${file.name} to item ID: $itemId")
        return true
    } else {
        println("Warning: No catalog item found for sourceRef = $sourceRef (${file.name})")
        return false
    }
}

private fun isAltImageImage(file: File): Boolean {
    val nameLower = file.name.lowercase()
    if (nameLower.contains("altImage") || nameLower.contains("-back")) return true

    val img =
        try {
            ImageIO.read(file)
        } catch (e: Exception) {
            null
        } ?: return false

    var colorPixels = 0
    var totalPixels = 0
    val step = maxOf(1, img.width / 100) // sample to save time

    for (x in 0 until img.width step step) {
        for (y in 0 until img.height step step) {
            val rgb = img.getRGB(x, y)
            val r = (rgb shr 16) and 0xFF
            val g = (rgb shr 8) and 0xFF
            val b = rgb and 0xFF

            val max = maxOf(r, g, b)
            val min = minOf(r, g, b)
            if (max - min > 20) {
                colorPixels++
            }
            totalPixels++
        }
    }
    val colorRatio = colorPixels.toDouble() / totalPixels
    return colorRatio < 0.1 // Less than 10% color = altImage
}
