package org.edranor.timbrix.shared.domain

import com.russhwolf.settings.Settings

class SettingsRepository(private val settings: Settings) {
    fun getSetting(
        key: String,
        defaultValue: String = "",
    ): String {
        return settings.getString(key, defaultValue)
    }

    fun upsertSetting(
        key: String,
        value: String,
    ) {
        settings.putString(key, value)
    }
}
