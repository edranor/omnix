package org.edranor.omnix.feature.catalog.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.data.deleteDataset
import org.edranor.omnix.feature.catalog.data.getSavedDatasets
import org.edranor.omnix.feature.catalog.data.renameDataset
import org.edranor.omnix.feature.catalog.data.saveDataset
import org.edranor.omnix.feature.catalog.data.updateDataset
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel

class SavedDatasetsViewModel(
    private val repository: ReferenceItemsRepository?,
) : ViewModel() {
    private val activeCategoryId = MutableStateFlow<String?>(null)

    fun setActiveCategory(categoryId: String?) {
        activeCategoryId.value = categoryId
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val savedDatasets: StateFlow<List<SavedDatasetModel>> =
        activeCategoryId.flatMapLatest { categoryId ->
            if (categoryId != null && repository != null) {
                repository.getSavedDatasets(categoryId, listOf("CATALOG"))
            } else {
                flowOf(emptyList())
            }
        }.stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveDataset(
        name: String,
        query: String,
        sortQuery: String? = null,
    ) {
        val categoryId = activeCategoryId.value ?: return
        if (repository == null) return
        viewModelScope.launch {
            repository.saveDataset(categoryId, name, query, sortQuery)
        }
    }

    fun deleteDataset(id: String) {
        if (repository == null) return
        viewModelScope.launch {
            repository.deleteDataset(id)
        }
    }

    fun updateDataset(
        id: String,
        query: String,
        sortQuery: String? = null,
    ) {
        if (repository == null) return
        viewModelScope.launch {
            repository.updateDataset(id, query, sortQuery)
        }
    }

    fun renameDataset(
        id: String,
        newName: String,
    ) {
        if (repository == null) return
        viewModelScope.launch {
            repository.renameDataset(id, newName)
        }
    }
}
