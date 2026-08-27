package org.edranor.omnix.feature.settings.presentation

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.feature.catalog.domain.CategoryDefaultsManager
import org.edranor.omnix.feature.catalog.domain.DefaultColumnsConfig
import org.edranor.omnix.ui.components.table.TableColumn

data class DefaultColumnsState(
    val defaultColumnsByCategory: Map<String, List<TableColumn>> = emptyMap(),
    val availableColumns: List<TableColumn> = emptyList(),
    val isExporting: Boolean = false,
    val isImporting: Boolean = false,
)

class DefaultColumnsViewModel(
    private val databaseSettingsRepository: DatabaseSettingsRepository?,
) : ViewModel() {
    private val categoryDefaultsManager = CategoryDefaultsManager(databaseSettingsRepository)

    private val _state = MutableStateFlow(DefaultColumnsState())
    val state: StateFlow<DefaultColumnsState> = _state.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        val config = categoryDefaultsManager.getConfig()
        val allAvailable = TableColumn.availableStaticColumns + TableColumn.availableInventoryColumns

        val mapped =
            config.defaultColumnsByCategory.mapValues { (_, colIds) ->
                colIds.mapNotNull { id ->
                    allAvailable.find { it.id == id } ?: if (id.startsWith("dyn_")) {
                        TableColumn.DynamicDetail(id.removePrefix("dyn_"))
                    } else {
                        null
                    }
                }
            }

        _state.update {
            it.copy(
                defaultColumnsByCategory = mapped,
                availableColumns = allAvailable,
            )
        }
    }

    fun updateColumnsForCategory(
        categoryStr: String,
        columns: List<TableColumn>,
    ) {
        val currentMapped = _state.value.defaultColumnsByCategory.toMutableMap()
        currentMapped[categoryStr] = columns

        val newConfig =
            categoryDefaultsManager.getConfig().copy(
                defaultColumnsByCategory = currentMapped.mapValues { (_, cols) -> cols.map { it.id } },
            )
        categoryDefaultsManager.saveConfig(newConfig)

        _state.update { it.copy(defaultColumnsByCategory = currentMapped) }
    }

    fun removeCategory(categoryStr: String) {
        val currentMapped = _state.value.defaultColumnsByCategory.toMutableMap()
        currentMapped.remove(categoryStr)

        val newConfig =
            categoryDefaultsManager.getConfig().copy(
                defaultColumnsByCategory = currentMapped.mapValues { (_, cols) -> cols.map { it.id } },
            )
        categoryDefaultsManager.saveConfig(newConfig)

        _state.update { it.copy(defaultColumnsByCategory = currentMapped) }
    }

    fun getExportJson(): String {
        val config = categoryDefaultsManager.getConfig()
        return Json { prettyPrint = true }.encodeToString(config)
    }

    fun importJson(jsonString: String): Boolean {
        return try {
            val config = Json { ignoreUnknownKeys = true }.decodeFromString<DefaultColumnsConfig>(jsonString)
            categoryDefaultsManager.saveConfig(config)
            loadData()
            true
        } catch (e: Exception) {
            false
        }
    }
}
