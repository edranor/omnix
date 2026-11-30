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

package org.edranor.omnix.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.domain.repository.DatabaseSettingsRepository

typealias DatabaseSettingsRepository = org.edranor.omnix.domain.repository.DatabaseSettingsRepository

/**
 * Concrete implementation of [DatabaseSettingsRepository] backed by SQLDelight database queries.
 *
 * @param database The [OmnixDatabase] instance.
 * @param dispatcher Coroutine dispatcher used for query execution.
 */
class DatabaseSettingsRepositoryImpl(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : DatabaseSettingsRepository {
    override fun getSetting(
        key: String,
        defaultValue: String?,
    ): String? {
        return database.collectiblesQueries.getSystemSetting(key).executeAsOneOrNull() ?: defaultValue
    }

    /**
     * Retrieves all settings from the database as a Map.
     */
    override fun getAllSettings(): Map<String, String> {
        return database.collectiblesQueries.getAllSystemSettings().executeAsList().associate { it.key to it.value_ }
    }

    override fun getAllSettingsFlow(): Flow<Map<String, String>> {
        return database.collectiblesQueries.getAllSystemSettings()
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.associate { it.key to it.value_ } }
    }

    /**
     * Retrieves a setting from the database as a reactive Flow.
     */
    override fun getSettingFlow(
        key: String,
        defaultValue: String?,
    ): Flow<String?> {
        return database.collectiblesQueries.getSystemSetting(key)
            .asFlow()
            .mapToOneOrNull(dispatcher)
            .map { it ?: defaultValue }
    }

    /**
     * Inserts or updates a setting in the database.
     */
    override fun upsertSetting(
        key: String,
        value: String,
    ) {
        database.collectiblesQueries.upsertSystemSetting(key, value)
    }

    override fun deleteSetting(key: String) {
        database.collectiblesQueries.deleteSystemSetting(key)
    }
}

fun DatabaseSettingsRepository(
    database: OmnixDatabase,
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
): DatabaseSettingsRepository = DatabaseSettingsRepositoryImpl(database, dispatcher)
