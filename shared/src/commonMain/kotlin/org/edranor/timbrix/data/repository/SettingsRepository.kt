package org.edranor.timbrix.data.repository

import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Repository for managing local, device-specific settings that should NOT travel with
 * the database. This includes properties like window size, default paths (backup, transfer),
 * and local font scales.
 *
 * Contrast with [DatabaseSettingsRepository] which holds data-driven settings.
 */
class SettingsRepository(private val settings: Settings) {
    private val _fontScaleMultiplier = MutableStateFlow(getSetting("font_scale_multiplier", "1.0").toFloatOrNull() ?: 1.0f)
    val fontScaleMultiplier: StateFlow<Float> = _fontScaleMultiplier.asStateFlow()

    private val _activeDatabaseName = MutableStateFlow(getSetting("active_database_name", "timbrix.db"))
    val activeDatabaseName: StateFlow<String> = _activeDatabaseName.asStateFlow()

    fun updateActiveDatabaseName(name: String) {
        upsertSetting("active_database_name", name)
        _activeDatabaseName.value = name
    }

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

    private val _defaultTransferLocation = MutableStateFlow(getSetting("default_transfer_location", ""))
    val defaultTransferLocation: StateFlow<String> = _defaultTransferLocation.asStateFlow()

    fun updateDefaultTransferLocation(path: String) {
        upsertSetting("default_transfer_location", path)
        _defaultTransferLocation.value = path
    }

    private val _editorDocumentsLocation = MutableStateFlow(getSetting("editor_documents_location", ""))
    val editorDocumentsLocation: StateFlow<String> = _editorDocumentsLocation.asStateFlow()

    fun updateEditorDocumentsLocation(path: String) {
        upsertSetting("editor_documents_location", path)
        _editorDocumentsLocation.value = path
    }

    private val _defaultDatabaseLocation = MutableStateFlow(getSetting("database_workspace_dir", ""))
    val defaultDatabaseLocation: StateFlow<String> = _defaultDatabaseLocation.asStateFlow()

    fun updateDefaultDatabaseLocation(path: String) {
        upsertSetting("database_workspace_dir", path)
        _defaultDatabaseLocation.value = path
    }

    private val _albumEasyPath = MutableStateFlow(getSetting("album_easy_path", ""))
    val albumEasyPath: StateFlow<String> = _albumEasyPath.asStateFlow()

    fun updateAlbumEasyPath(path: String) {
        upsertSetting("album_easy_path", path)
        _albumEasyPath.value = path
    }

    private val _textEditorPath = MutableStateFlow(getSetting("text_editor_path", ""))
    val textEditorPath: StateFlow<String> = _textEditorPath.asStateFlow()

    fun updateTextEditorPath(path: String) {
        upsertSetting("text_editor_path", path)
        _textEditorPath.value = path
    }

    private val _templatesLocation = MutableStateFlow(getSetting("templates_location", ""))
    val templatesLocation: StateFlow<String> = _templatesLocation.asStateFlow()

    fun updateTemplatesLocation(path: String) {
        upsertSetting("templates_location", path)
        _templatesLocation.value = path
    }

    private val _defaultAlbumTemplate = MutableStateFlow(getSetting("default_album_template", "default.jinja"))
    val defaultAlbumTemplate: StateFlow<String> = _defaultAlbumTemplate.asStateFlow()

    fun updateDefaultAlbumTemplate(template: String) {
        upsertSetting("default_album_template", template)
        _defaultAlbumTemplate.value = template
    }

    val keys: Set<String> get() = settings.keys

    fun getSetting(
        key: String,
        defaultValue: String = "",
    ): String {
        return settings.getString(key, defaultValue)
    }

    fun removeSetting(key: String) {
        settings.remove(key)
    }

    fun upsertSetting(
        key: String,
        value: String,
    ) {
        settings.putString(key, value)
    }
}
