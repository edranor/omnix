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

package org.edranor.omnix.feature.catalog.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.repository.TagRepository

typealias TagRepository = org.edranor.omnix.feature.catalog.domain.repository.TagRepository

/**
 * Repository implementation for managing collectible tags / themes in the database.
 */
class TagRepositoryImpl(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : TagRepository {
    private val queries = database.collectiblesQueries

    override fun getAllTags(categoryId: String?): Flow<List<String>> {
        return queries.getAllTagsRaw(categoryId = categoryId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list ->
                val allThemes = mutableSetOf<String>()
                list.forEach { row ->
                    val themesStr = row.tag_string
                    if (!themesStr.isNullOrBlank()) {
                        themesStr.split(Regex("[,|]")).map { it.trim() }.filter { it.isNotEmpty() }.forEach {
                            allThemes.add(it)
                        }
                    }
                }
                allThemes.sorted()
            }
    }
}

/**
 * Factory function for creating a [TagRepository] instance.
 */
fun TagRepository(
    database: OmnixDatabase,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
): TagRepository = TagRepositoryImpl(database, dispatcher)
