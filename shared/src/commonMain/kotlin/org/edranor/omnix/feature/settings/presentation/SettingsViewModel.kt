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

package org.edranor.omnix.feature.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.data.*
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.TransformationRulesManager

/**
 * ViewModel managing application settings, such as re-applying transformation rules.
 * @property settingsRepository Repository for reading and updating user settings.
 * @property repository Repository for retrieving and updating reference items and their images.
 */
class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val repository: ReferenceItemsRepository,
    private val rulesManager: TransformationRulesManager,
    private val dispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    private val _isMigrating = MutableStateFlow(false)
    val isMigrating: StateFlow<Boolean> = _isMigrating.asStateFlow()

    private val _migrationProgress = MutableStateFlow(0f)
    val migrationProgress: StateFlow<Float> = _migrationProgress.asStateFlow()

    private val _showMigrationCompleteDialog = MutableStateFlow(false)
    val showMigrationCompleteDialog: StateFlow<Boolean> = _showMigrationCompleteDialog.asStateFlow()

    val fontScaleMultiplier: StateFlow<Float> = settingsRepository.fontScaleMultiplier

    fun updateFontScaleMultiplier(scale: Float) {
        settingsRepository.updateFontScaleMultiplier(scale)
    }

    val defaultBackupLocation: StateFlow<String> = settingsRepository.defaultBackupLocation

    fun updateDefaultBackupLocation(path: String) {
        settingsRepository.updateDefaultBackupLocation(path)
    }

    val defaultLayoutsLocation: StateFlow<String> = settingsRepository.defaultLayoutsLocation

    fun updateDefaultLayoutsLocation(path: String) {
        settingsRepository.updateDefaultLayoutsLocation(path)
    }

    val defaultTransferLocation: StateFlow<String> = settingsRepository.defaultTransferLocation

    fun updateDefaultTransferLocation(path: String) {
        settingsRepository.updateDefaultTransferLocation(path)
    }

    val defaultDatabaseLocation: StateFlow<String> = settingsRepository.defaultDatabaseLocation

    fun updateDefaultDatabaseLocation(path: String) {
        settingsRepository.updateDefaultDatabaseLocation(path)
    }

    val albumEasyPath: StateFlow<String> = settingsRepository.albumEasyPath

    fun updateAlbumEasyPath(path: String) {
        settingsRepository.updateAlbumEasyPath(path)
    }

    val textEditorPath: StateFlow<String> = settingsRepository.textEditorPath

    fun updateTextEditorPath(path: String) {
        settingsRepository.updateTextEditorPath(path)
    }

    val templatesLocation: StateFlow<String> = settingsRepository.templatesLocation

    fun updateTemplatesLocation(path: String) {
        settingsRepository.updateTemplatesLocation(path)
    }

    val editorDocumentsLocation: StateFlow<String> = settingsRepository.editorDocumentsLocation

    fun updateEditorDocumentsLocation(path: String) {
        settingsRepository.updateEditorDocumentsLocation(path)
    }

    val albumEasyOutputLocation: StateFlow<String> = settingsRepository.albumEasyOutputLocation

    fun updateAlbumEasyOutputLocation(path: String) {
        settingsRepository.updateAlbumEasyOutputLocation(path)
    }

    val showTagsAsTab: StateFlow<Boolean> = settingsRepository.showTagsAsTab

    fun updateShowTagsAsTab(show: Boolean) {
        settingsRepository.updateShowTagsAsTab(show)
    }

    val showCatalogsAsTab: StateFlow<Boolean> = settingsRepository.showCatalogsAsTab

    fun updateShowCatalogsAsTab(show: Boolean) {
        settingsRepository.updateShowCatalogsAsTab(show)
    }

    val defaultAlbumTemplate: StateFlow<String> = settingsRepository.defaultAlbumTemplate

    fun updateDefaultAlbumTemplate(template: String) {
        settingsRepository.updateDefaultAlbumTemplate(template)
    }

    /**
     * Dismisses the migration complete dialog.
     */
    fun dismissMigrationCompleteDialog() {
        _showMigrationCompleteDialog.value = false
    }

    /**
     * Reapplies formatting rules to all items in the database.
     * This iterates through items and updates calculated JSON fields (like Size).
     */
    fun reapplyFormattingRules() {
        viewModelScope.launch(dispatcher) {
            _isMigrating.value = true
            _migrationProgress.value = 0f
            try {
                val rules = rulesManager.getRules()
                repository.reapplyFormattingRules(rules)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isMigrating.value = false
                _migrationProgress.value = 1f
                // We'll reuse the migration complete dialog for now
                _showMigrationCompleteDialog.value = true
            }
        }
    }
}
