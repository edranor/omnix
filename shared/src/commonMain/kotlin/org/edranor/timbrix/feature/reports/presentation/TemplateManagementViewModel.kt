package org.edranor.timbrix.feature.reports.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.edranor.timbrix.core.utils.ExternalToolsLauncher
import org.edranor.timbrix.data.repository.SettingsRepository

class TemplateManagementViewModel(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    private val externalToolsLauncher = ExternalToolsLauncher()

    private val _templates = MutableStateFlow<List<String>>(emptyList())
    val templates: StateFlow<List<String>> = _templates.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        loadTemplates()
    }

    fun loadTemplates() {
        viewModelScope.launch {
            try {
                var path = settingsRepository.templatesLocation.first()
                if (path.isBlank()) {
                    path = externalToolsLauncher.getDefaultTemplatesDir()
                }
                if (path.isNotBlank()) {
                    val files = externalToolsLauncher.listTemplates(path)
                    _templates.value = files
                } else {
                    _templates.value = emptyList()
                }
            } catch (e: Exception) {
                _errorMessage.value = "Failed to load templates: ${e.message}"
            }
        }
    }

    fun createTemplate(filename: String) {
        viewModelScope.launch {
            try {
                var path = settingsRepository.templatesLocation.first()
                if (path.isBlank()) {
                    path = externalToolsLauncher.getDefaultTemplatesDir()
                }
                if (path.isBlank()) {
                    _errorMessage.value = "Please set a Templates Location in Settings first."
                    return@launch
                }

                val finalName = if (filename.endsWith(".jinja")) filename else "$filename.jinja"
                val success = externalToolsLauncher.createDefaultTemplate(path, finalName)

                if (success) {
                    loadTemplates()
                    openTemplate(finalName)
                } else {
                    _errorMessage.value = "Failed to create template. It may already exist."
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error creating template: ${e.message}"
            }
        }
    }

    fun openTemplate(filename: String) {
        viewModelScope.launch {
            try {
                var dir = settingsRepository.templatesLocation.first()
                if (dir.isBlank()) {
                    dir = externalToolsLauncher.getDefaultTemplatesDir()
                }
                val editor = settingsRepository.textEditorPath.first()

                val filePath =
                    if (dir.endsWith("/") || dir.endsWith("\\")) {
                        "$dir$filename"
                    } else {
                        "$dir/$filename"
                    }

                val success = externalToolsLauncher.launchTextEditor(editorPath = editor, filePath = filePath)
                if (!success) {
                    _errorMessage.value = "Failed to open template. Please check your Text Editor Executable Path in Settings."
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error opening template: ${e.message}"
            }
        }
    }

    fun deleteTemplate(filename: String) {
        viewModelScope.launch {
            try {
                var path = settingsRepository.templatesLocation.first()
                if (path.isBlank()) {
                    path = externalToolsLauncher.getDefaultTemplatesDir()
                }
                val success = externalToolsLauncher.deleteFile(path, filename)
                if (success) {
                    loadTemplates()
                } else {
                    _errorMessage.value = "Failed to delete template."
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error deleting template: ${e.message}"
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
}
