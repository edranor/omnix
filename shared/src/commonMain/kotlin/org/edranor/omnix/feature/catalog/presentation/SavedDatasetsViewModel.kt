package org.edranor.omnix.feature.catalog.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository

/**
 * UI state for saved datasets view model.
 *
 * @property activeCategoryId Identifier of the category currently active in the view.
 */
data class SavedDatasetsViewState(
    val activeCategoryId: String? = null,
)

/**
 * ViewModel managing saved query datasets for catalog filters.
 *
 * @param repository Repository for persisting and retrieving saved datasets.
 */
class SavedDatasetsViewModel(
    private val repository: SavedDatasetsRepository,
) : ViewModel() {
    /**
     * User intents supported by [SavedDatasetsViewModel].
     */
    sealed interface Intent {
        /** Sets the active category filter for retrieving datasets. */
        data class SetActiveCategory(val categoryId: String?) : Intent

        /** Creates and saves a new dataset. */
        data class SaveDataset(val name: String, val query: String, val sortQuery: String? = null) : Intent

        /** Deletes a saved dataset by its identifier. */
        data class DeleteDataset(val id: String) : Intent

        /** Updates the query and sort criteria of an existing dataset. */
        data class UpdateDataset(val id: String, val query: String, val sortQuery: String? = null) : Intent

        /** Renames an existing dataset. */
        data class RenameDataset(val id: String, val newName: String) : Intent
    }

    /**
     * Internal actions for state reductions within [SavedDatasetsViewModel].
     */
    sealed interface Action {
        /** Updates the active category in state. */
        data class SetActiveCategory(val categoryId: String?) : Action
    }

    private val _state = MutableStateFlow(SavedDatasetsViewState())

    /**
     * Observable state flow representing current view state.
     */
    val state: StateFlow<SavedDatasetsViewState> = _state.asStateFlow()

    /**
     * Processes a [SavedDatasetsViewModel.Intent] to execute dataset management operations.
     *
     * @param intent The intent to execute.
     */
    fun processIntent(intent: Intent) {
        when (intent) {
            is Intent.SetActiveCategory -> setActiveCategory(intent.categoryId)
            is Intent.SaveDataset -> saveDataset(intent.name, intent.query, intent.sortQuery)
            is Intent.DeleteDataset -> deleteDataset(intent.id)
            is Intent.UpdateDataset -> updateDataset(intent.id, intent.query, intent.sortQuery)
            is Intent.RenameDataset -> renameDataset(intent.id, intent.newName)
        }
    }

    private fun reduce(
        state: SavedDatasetsViewState,
        action: Action,
    ): SavedDatasetsViewState {
        return when (action) {
            is Action.SetActiveCategory -> state.copy(activeCategoryId = action.categoryId)
        }
    }

    private fun updateState(action: Action) {
        _state.update { reduce(it, action) }
    }

    private fun setActiveCategory(categoryId: String?) {
        updateState(Action.SetActiveCategory(categoryId))
    }

    /**
     * Flow of saved datasets belonging to the active category.
     */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val savedDatasets: StateFlow<List<SavedDatasetModel>> =
        _state.flatMapLatest { state ->
            val categoryId = state.activeCategoryId
            if (categoryId != null) {
                repository.getSavedDatasets(categoryId, listOf("CATALOG"))
            } else {
                flowOf(emptyList())
            }
        }.stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000), emptyList())

    private fun saveDataset(
        name: String,
        query: String,
        sortQuery: String? = null,
    ) {
        val categoryId = _state.value.activeCategoryId ?: return
        viewModelScope.launch {
            repository.saveDataset(categoryId, name, query, sortQuery)
        }
    }

    private fun deleteDataset(id: String) {
        viewModelScope.launch {
            repository.deleteDataset(id)
        }
    }

    private fun updateDataset(
        id: String,
        query: String,
        sortQuery: String? = null,
    ) {
        viewModelScope.launch {
            repository.updateDataset(id, query, sortQuery)
        }
    }

    private fun renameDataset(
        id: String,
        newName: String,
    ) {
        viewModelScope.launch {
            repository.renameDataset(id, newName)
        }
    }

    private val json =
        kotlinx.serialization.json.Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    /**
     * Serializes saved datasets (optionally filtered by [datasetIds]) into a JSON bundle string.
     */
    suspend fun exportDatasetsJson(datasetIds: Set<String>? = null): String {
        val categoryId = _state.value.activeCategoryId
        val allDatasets =
            if (categoryId != null) {
                repository.getDatasetsByCategory(categoryId)
            } else {
                repository.getAllDatasets()
            }
        val datasets =
            if (datasetIds != null) {
                allDatasets.filter { it.id in datasetIds }
            } else {
                allDatasets
            }
        val exportModels =
            datasets.map { ds ->
                org.edranor.omnix.exporter.SavedDatasetExportModel(
                    id = ds.id,
                    categoryId = ds.categoryId,
                    name = ds.name,
                    queryString = ds.queryString,
                    sortQuery = ds.sortQuery,
                    target = ds.target,
                    createdAt = ds.createdAt,
                )
            }
        val bundle =
            org.edranor.omnix.exporter.SavedDatasetsExportBundle(
                datasets = exportModels,
            )
        return json.encodeToString(org.edranor.omnix.exporter.SavedDatasetsExportBundle.serializer(), bundle)
    }

    /**
     * Deserializes a JSON string containing either [SavedDatasetsExportBundle] or [OmnixExportData],
     * and persists the datasets into SQLite.
     *
     * @param jsonContent The JSON content to import.
     * @return Number of datasets successfully imported.
     */
    suspend fun importDatasetsJson(jsonContent: String): Int {
        val clean = jsonContent.replace("\uFEFF", "")
        val datasetsToImport =
            try {
                val bundle = json.decodeFromString<org.edranor.omnix.exporter.SavedDatasetsExportBundle>(clean)
                bundle.datasets
            } catch (_: Exception) {
                try {
                    val exportData = json.decodeFromString<org.edranor.omnix.exporter.OmnixExportData>(clean)
                    exportData.datasets ?: emptyList()
                } catch (_: Exception) {
                    emptyList()
                }
            }

        val activeCat = _state.value.activeCategoryId
        var count = 0
        for (ds in datasetsToImport) {
            val targetCat = activeCat ?: ds.categoryId
            repository.upsertDataset(
                id = ds.id,
                categoryId = targetCat,
                name = ds.name,
                queryString = ds.queryString,
                sortQuery = ds.sortQuery,
                target = ds.target,
                createdAt = ds.createdAt,
            )
            count++
        }
        return count
    }
}
