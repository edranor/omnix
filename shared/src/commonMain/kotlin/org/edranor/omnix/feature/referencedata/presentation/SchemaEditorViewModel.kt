package org.edranor.omnix.feature.referencedata.presentation

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.StateFlow
import org.edranor.omnix.data.repository.SettingsRepository

class SchemaEditorViewModel(
    settingsRepository: SettingsRepository,
) : ViewModel() {
    val editorPath: StateFlow<String> = settingsRepository.textEditorPath
    val templatesPath: StateFlow<String> = settingsRepository.templatesLocation
    val editorDocumentsLocation: StateFlow<String> = settingsRepository.editorDocumentsLocation
    val activeDatabaseName: StateFlow<String> = settingsRepository.activeDatabaseName
}
