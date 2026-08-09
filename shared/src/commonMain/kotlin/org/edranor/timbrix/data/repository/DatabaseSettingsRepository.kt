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

    fun deleteSetting(key: String) {
        database.collectiblesQueries.deleteSystemSetting(key)
    }
}
