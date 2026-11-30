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

package org.edranor.omnix.domain.repository

import kotlinx.coroutines.flow.Flow

/**
 * Domain interface for managing database-backed settings.
 */
interface DatabaseSettingsRepository {
    /**
     * Retrieves the setting value associated with the given key.
     *
     * @param key The setting key.
     * @param defaultValue Optional fallback value returned if the setting is absent.
     * @return The stored setting string, or [defaultValue] if not found.
     */
    fun getSetting(
        key: String,
        defaultValue: String? = null,
    ): String?

    /**
     * Retrieves all settings currently stored in the database.
     *
     * @return Map of all setting keys to their string values.
     */
    fun getAllSettings(): Map<String, String>

    /**
     * Returns an observable [Flow] emitting the complete map of database settings.
     *
     * @return Flow of settings key-value maps.
     */
    fun getAllSettingsFlow(): Flow<Map<String, String>>

    /**
     * Returns an observable [Flow] emitting the value for a specific setting key whenever it changes.
     *
     * @param key The setting key.
     * @param defaultValue Optional fallback value returned when absent.
     * @return Flow emitting the setting value or default.
     */
    fun getSettingFlow(
        key: String,
        defaultValue: String? = null,
    ): Flow<String?>

    /**
     * Inserts or updates the setting value associated with the specified key.
     *
     * @param key The setting key.
     * @param value The value to store.
     */
    fun upsertSetting(
        key: String,
        value: String,
    )

    /**
     * Deletes the setting corresponding to the given key.
     *
     * @param key The key of the setting to delete.
     */
    fun deleteSetting(key: String)
}
