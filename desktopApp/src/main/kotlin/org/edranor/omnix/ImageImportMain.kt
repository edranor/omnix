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

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.edranor.omnix.database.OmnixDatabase
import java.io.File
import java.util.UUID

/**
 * A utility script to link local images to items in your omnix.db database.
 * Place your images in the `import-images` folder.
 * The filename (without extension) should match the sourceRef of the item (e.g., 516235.jpg -> sourceRef 516235).
 */
@Suppress("ReturnCount", "LongMethod", "ktlint:standard:max-line-length")
fun main() {
    println("Starting Local Image Import...")

    val dbFile = File("omnix.db")
    if (!dbFile.exists()) {
        println("Error: Could not find database at ${dbFile.absolutePath}")
        return
    }

    val driver = JdbcSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}")
    val database = OmnixDatabase(driver)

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
            val found = processImageFile(file, database, driver)
            if (found) {
                linkedCount++
            } else {
                notFoundCount++
            }
        }
    }

    println("\nDone! Linked $linkedCount images. ($notFoundCount not found)")
}

private fun processImageFile(
    file: java.io.File,
    database: org.edranor.omnix.database.OmnixDatabase,
    driver: app.cash.sqldelight.db.SqlDriver,
): Boolean {
    val sourceRef = file.nameWithoutExtension
    var found = false

    val query = "SELECT id FROM reference_item WHERE source_ref = ?"
    driver.executeQuery(
        identifier = null,
        sql = query,
        mapper = { cursor ->
            if (cursor.next().value) {
                found = true
                val itemId = cursor.getString(0)!!
                val imageId = java.util.UUID.randomUUID().toString()

                val fileBytes = file.readBytes()

                database.collectiblesQueries.insertReferenceItemImage(
                    id = imageId,
                    reference_item_id = itemId,
                    original_filename = file.name,
                    image_data = fileBytes,
                    is_primary = 1,
                    is_watermark = if (file.name.contains("watermark", ignoreCase = true)) 1 else 0,
                    sort_order = 0L,
                )
                println("Linked ${file.name} to item ID: $itemId")
            } else {
                println("Warning: No catalog item found for sourceRef = $sourceRef (${file.name})")
            }
            app.cash.sqldelight.db.QueryResult.Value(Unit)
        },
        parameters = 1,
        binders = {
            bindString(0, sourceRef)
        },
    )
    return found
}
