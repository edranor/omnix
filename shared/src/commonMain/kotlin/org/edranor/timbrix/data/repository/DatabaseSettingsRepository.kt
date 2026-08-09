package org.edranor.timbrix.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.edranor.timbrix.database.TimbrixDatabase

class DatabaseSettingsRepository(private val database: TimbrixDatabase) {
    fun getSetting(
        key: String,
        defaultValue: String? = null,
    ): String? {
        return database.collectiblesQueries.getSystemSetting(key).executeAsOneOrNull() ?: defaultValue
    }

    fun getSettingFlow(
        key: String,
        defaultValue: String? = null,
    ): Flow<String?> {
        return database.collectiblesQueries.getSystemSetting(key)
            .asFlow()
            .mapToOneOrNull(Dispatchers.IO)
            .map { it ?: defaultValue }
    }

    fun upsertSetting(
        key: String,
        value: String,
    ) {
        database.collectiblesQueries.upsertSystemSetting(key, value)
    }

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
