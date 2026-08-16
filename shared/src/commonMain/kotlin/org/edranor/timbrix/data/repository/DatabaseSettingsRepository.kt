package org.edranor.timbrix.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.edranor.timbrix.database.TimbrixDatabase

/**
 * Repository responsible for managing system settings stored within the SQLite database.
 * This forms the core of the Hybrid Settings Architecture. Settings that dictate how data
 * is displayed, processed, or managed globally (like transformation rules or layout choices)
 * belong here so they travel with the database file during backups and transfers.
 */
class DatabaseSettingsRepository(
    private val database: TimbrixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    /**
     * Retrieves a setting from the database synchronously.
     */
    fun getSetting(
        key: String,
        defaultValue: String? = null,
    ): String? {
        return database.collectiblesQueries.getSystemSetting(key).executeAsOneOrNull() ?: defaultValue
    }

    /**
     * Retrieves all settings from the database as a Map.
     */
    fun getAllSettings(): Map<String, String> {
        return database.collectiblesQueries.getAllSystemSettings().executeAsList().associate { it.key to it.value_ }
    }

    fun getAllSettingsFlow(): Flow<Map<String, String>> {
        return database.collectiblesQueries.getAllSystemSettings()
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.associate { it.key to it.value_ } }
    }

    /**
     * Retrieves a setting from the database as a reactive Flow.
     */
    fun getSettingFlow(
        key: String,
        defaultValue: String? = null,
    ): Flow<String?> {
        return database.collectiblesQueries.getSystemSetting(key)
            .asFlow()
            .mapToOneOrNull(dispatcher)
            .map { it ?: defaultValue }
    }

    /**
     * Inserts or updates a setting in the database.
     */
    fun upsertSetting(
        key: String,
        value: String,
    ) {
        database.collectiblesQueries.upsertSystemSetting(key, value)
    }

    /**
     * Migrates legacy local-only settings into the database automatically upon startup.
     * Checks all keys from the old `SettingsRepository` and copies them to the database
     * unless they are known device-specific settings (like window bounds).
     */
    fun migrateLegacySettings(legacySettings: SettingsRepository) {
        if (getSetting("db_migration_complete") == "true") return

        val localKeys =
            setOf(
                "font_scale_multiplier",
                "default_backup_location",
                "default_transfer_location",
                "database_workspace_dir",
            )

        // We migrate any setting that isn't explicitly a local key.
        legacySettings.keys.toList().forEach { key ->
            if (key !in localKeys && !key.startsWith("window_")) {
                val value = legacySettings.getSetting(key)
                if (value.isNotEmpty()) {
                    upsertSetting(key, value)
                    legacySettings.removeSetting(key)
                }
            }
        }

        upsertSetting("db_migration_complete", "true")
    }

    fun deleteSetting(key: String) {
        database.collectiblesQueries.deleteSystemSetting(key)
    }
}
