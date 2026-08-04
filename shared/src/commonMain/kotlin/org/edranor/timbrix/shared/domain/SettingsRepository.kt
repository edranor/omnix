package org.edranor.timbrix.shared.domain

import org.edranor.timbrix.shared.db.TimbrixDatabase

class SettingsRepository(private val database: TimbrixDatabase) {
    private val queries = database.collectiblesQueries

    fun getSetting(
        key: String,
        defaultValue: String = "",
    ): String {
        return try {
            val result = queries.getSetting(key).executeAsOneOrNull()
            if (result.isNullOrBlank()) defaultValue else result
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            throw e
        } catch (e: Exception) {
            defaultValue
        }
    }

    fun upsertSetting(
        key: String,
        value: String,
    ) {
        try {
            queries.upsertSetting(key, value)
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            throw e
        } catch (e: Exception) {
            // Ignore if table doesn't exist yet
        }
    }
}
