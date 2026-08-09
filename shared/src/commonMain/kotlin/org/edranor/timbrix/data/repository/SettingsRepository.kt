package org.edranor.timbrix.data.repository

import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(private val settings: Settings) {
    private val _fontScaleMultiplier = MutableStateFlow(getSetting("font_scale_multiplier", "1.0").toFloatOrNull() ?: 1.0f)
    val fontScaleMultiplier: StateFlow<Float> = _fontScaleMultiplier.asStateFlow()

    fun updateFontScaleMultiplier(scale: Float) {
        upsertSetting("font_scale_multiplier", scale.toString())
        _fontScaleMultiplier.value = scale
    }

    private val _defaultBackupLocation = MutableStateFlow(getSetting("default_backup_location", ""))
    val defaultBackupLocation: StateFlow<String> = _defaultBackupLocation.asStateFlow()

    fun updateDefaultBackupLocation(path: String) {
        upsertSetting("default_backup_location", path)
        _defaultBackupLocation.value = path
    }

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
