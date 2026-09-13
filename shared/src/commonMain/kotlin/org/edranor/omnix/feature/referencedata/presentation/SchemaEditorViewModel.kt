package org.edranor.omnix.feature.referencedata.presentation

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.StateFlow
import org.edranor.omnix.domain.repository.SettingsRepository

/**
 * ViewModel providing configuration paths for external schema editor tools and file locations.
 *
 * @param settingsRepository Repository exposing global application configuration settings.
 */
class SchemaEditorViewModel(
    settingsRepository: SettingsRepository,
) : ViewModel() {
    /** File path to the configured external text editor application. */
    val editorPath: StateFlow<String> = settingsRepository.textEditorPath

    /** Path to directory containing report/album templates. */
    val templatesPath: StateFlow<String> = settingsRepository.templatesLocation

    /** Path to documents folder used by external editor integrations. */
    val editorDocumentsLocation: StateFlow<String> = settingsRepository.editorDocumentsLocation

    /** Name of the currently active database file. */
    val activeDatabaseName: StateFlow<String> = settingsRepository.activeDatabaseName
}
