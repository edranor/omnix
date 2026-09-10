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

    private val _activeDatabaseName = MutableStateFlow(getSetting("active_database_name", "omnix.db"))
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

    private val _defaultLayoutsLocation = MutableStateFlow(getSetting("default_layouts_location", ""))
    val defaultLayoutsLocation: StateFlow<String> = _defaultLayoutsLocation.asStateFlow()

    fun updateDefaultLayoutsLocation(path: String) {
        upsertSetting("default_layouts_location", path)
        _defaultLayoutsLocation.value = path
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

    private val _lastSelectedAlbumId = MutableStateFlow(getSetting("last_selected_album_id", ""))
    val lastSelectedAlbumId: StateFlow<String> = _lastSelectedAlbumId.asStateFlow()

    fun updateLastSelectedAlbumId(id: String) {
        upsertSetting("last_selected_album_id", id)
        _lastSelectedAlbumId.value = id
    }

    private val _lastSelectedPageId = MutableStateFlow(getSetting("last_selected_page_id", ""))
    val lastSelectedPageId: StateFlow<String> = _lastSelectedPageId.asStateFlow()

    fun updateLastSelectedPageId(id: String) {
        upsertSetting("last_selected_page_id", id)
        _lastSelectedPageId.value = id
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

    private val _albumEasyOutputLocation = MutableStateFlow(getSetting("albumeasy_output_location", ""))
    val albumEasyOutputLocation: StateFlow<String> = _albumEasyOutputLocation.asStateFlow()

    fun updateAlbumEasyOutputLocation(path: String) {
        upsertSetting("albumeasy_output_location", path)
        _albumEasyOutputLocation.value = path
    }

    private val _showTagsAsTab = MutableStateFlow(getSetting("show_tags_as_tab", "true").toBooleanStrictOrNull() ?: true)
    val showTagsAsTab: StateFlow<Boolean> = _showTagsAsTab.asStateFlow()

    fun updateShowTagsAsTab(show: Boolean) {
        upsertSetting("show_tags_as_tab", show.toString())
        _showTagsAsTab.value = show
    }

    private val _showCatalogsAsTab = MutableStateFlow(getSetting("show_catalogs_as_tab", "true").toBooleanStrictOrNull() ?: true)
    val showCatalogsAsTab: StateFlow<Boolean> = _showCatalogsAsTab.asStateFlow()

    fun updateShowCatalogsAsTab(show: Boolean) {
        upsertSetting("show_catalogs_as_tab", show.toString())
        _showCatalogsAsTab.value = show
    }

    private val _defaultAlbumTemplate = MutableStateFlow(getSetting("default_album_template", "default.jinja"))
    val defaultAlbumTemplate: StateFlow<String> = _defaultAlbumTemplate.asStateFlow()

    fun updateDefaultAlbumTemplate(template: String) {
        upsertSetting("default_album_template", template)
        _defaultAlbumTemplate.value = template
    }

    private val _lastActiveCategoryId = MutableStateFlow(getSetting("last_active_category_id", ""))
    val lastActiveCategoryId: StateFlow<String> = _lastActiveCategoryId.asStateFlow()

    fun updateLastActiveCategoryId(id: String) {
        upsertSetting("last_active_category_id", id)
        _lastActiveCategoryId.value = id
    }

    private val _lastSearchQuery = MutableStateFlow(getSetting("last_search_query", ""))
    val lastSearchQuery: StateFlow<String> = _lastSearchQuery.asStateFlow()

    fun updateLastSearchQuery(query: String) {
        upsertSetting("last_search_query", query)
        _lastSearchQuery.value = query
    }

    private val _lastSortQuery = MutableStateFlow(getSetting("last_sort_query", ""))
    val lastSortQuery: StateFlow<String> = _lastSortQuery.asStateFlow()

    fun updateLastSortQuery(query: String) {
        upsertSetting("last_sort_query", query)
        _lastSortQuery.value = query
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
