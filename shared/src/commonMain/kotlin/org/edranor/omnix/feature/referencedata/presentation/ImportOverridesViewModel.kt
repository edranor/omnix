package org.edranor.omnix.feature.referencedata.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverrides
import org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverridesManager

class ImportOverridesViewModel : ViewModel() {
    private val manager = ReferenceDataOverridesManager()
    private val launcher = ExternalToolsLauncher()

    private val _availableFiles = MutableStateFlow<List<String>>(emptyList())
    val availableFiles: StateFlow<List<String>> = _availableFiles.asStateFlow()

    private val _selectedFile = MutableStateFlow<String?>(null)
    val selectedFile: StateFlow<String?> = _selectedFile.asStateFlow()

    private val _currentOverrides = MutableStateFlow(ReferenceDataOverrides())
    val currentOverrides: StateFlow<ReferenceDataOverrides> = _currentOverrides.asStateFlow()

    init {
        refreshFileList()
    }

    fun refreshFileList() {
        viewModelScope.launch {
            val dir = launcher.getLayoutsDir()
            val files = launcher.listJsonFiles(dir).filter { it.endsWith("_reference_data.json") }
            _availableFiles.value = files
            if (files.isNotEmpty() && _selectedFile.value == null) {
                selectFile(files.first())
            }
        }
    }

    fun selectFile(filename: String) {
        _selectedFile.value = filename
        viewModelScope.launch {
            val data = manager.getOverrides(filename)
            _currentOverrides.value = data
        }
    }

    fun createNewFile(prefix: String) {
        val filename = "${prefix}_reference_data.json"
        _selectedFile.value = filename
        _currentOverrides.value = ReferenceDataOverrides()
        saveCurrent()
        refreshFileList()
    }

    fun updateOverrides(updater: (ReferenceDataOverrides) -> ReferenceDataOverrides) {
        _currentOverrides.value = updater(_currentOverrides.value)
    }

    fun saveCurrent() {
        val filename = _selectedFile.value ?: return
        viewModelScope.launch {
            manager.saveOverrides(_currentOverrides.value, filename)
        }
    }
}
