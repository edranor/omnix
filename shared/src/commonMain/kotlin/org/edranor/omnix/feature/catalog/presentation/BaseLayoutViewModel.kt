@file:Suppress("ktlint:standard:property-naming")

package org.edranor.omnix.feature.catalog.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.edranor.omnix.domain.repository.DatabaseSettingsRepository
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.ui.components.table.LayoutSettingsManager
import org.edranor.omnix.ui.components.table.LayoutState
import org.edranor.omnix.ui.components.table.TableColumn

/**
 * Base ViewModel providing shared layout state management, blueprint persistence,
 * dynamic field discovery, and column customization across Catalog and Inventory views.
 *
 * @param settingsRepository Multiplatform preferences repository.
 * @param databaseSettingsRepository Database-backed preferences repository.
 * @param repository Reference items repository.
 * @param categoriesRepository Categories repository.
 * @param coreSchemaManager System collectible schema manager.
 */
@Suppress("TooManyFunctions")
abstract class BaseLayoutViewModel(
    protected val settingsRepository: SettingsRepository?,
    protected val databaseSettingsRepository: DatabaseSettingsRepository?,
    protected val repository: ReferenceItemsRepository?,
    protected val categoriesRepository: CategoriesRepository?,
    protected val coreSchemaManager: org.edranor.omnix.feature.catalog.domain.CoreSchemaManager? = null,
) : ViewModel() {
    protected val settingsManager = LayoutSettingsManager(settingsRepository, databaseSettingsRepository)

    protected val activeCategoryId = MutableStateFlow<String?>(null)

    @Suppress("VariableNaming", "ktlint:standard:property-naming")
    protected val _state = MutableStateFlow(LayoutState())
    val state: StateFlow<LayoutState> = _state.asStateFlow()

    protected abstract val listTableScope: org.edranor.omnix.feature.catalog.domain.LayoutScope
    protected abstract val listCardScope: org.edranor.omnix.feature.catalog.domain.LayoutScope
    protected abstract val listGalleryScope: org.edranor.omnix.feature.catalog.domain.LayoutScope
    protected abstract val detailsScope: org.edranor.omnix.feature.catalog.domain.LayoutScope
    protected abstract val editScope: org.edranor.omnix.feature.catalog.domain.LayoutScope

    protected open val extraAvailableStaticColumns: List<TableColumn> = emptyList()

    /**
     * Updates the active category filter and reloads corresponding layout settings.
     *
     * @param categoryId Identifier of the selected category, or null for all categories.
     */
    fun setActiveCategory(categoryId: String?) {
        if (activeCategoryId.value != categoryId) {
            activeCategoryId.value = categoryId
            loadSettingsForCategory()
        }
    }

    /**
     * Reloads layout settings and configuration for the currently active category.
     */
    fun reloadLayout() {
        loadSettingsForCategory()
    }

    protected open fun getCategoryFields(category: org.edranor.omnix.feature.referencedata.domain.CategoryModel?): List<FieldDefinition> {
        val schemaStr = category?.schemaDefinition ?: "[]"
        return try {
            if (schemaStr.isBlank() || schemaStr == "[]") {
                emptyList()
            } else {
                coreSchemaManager?.parseSchema(schemaStr)
                    ?: kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.decodeFromString(
                        kotlinx.serialization.builtins.ListSerializer(FieldDefinition.serializer()),
                        schemaStr,
                    )
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
    }

    @Suppress("LongMethod")
    protected fun loadSettingsForCategory() {
        try {
            val catId = activeCategoryId.value
            val category = catId?.let { categoriesRepository?.getCategoryById(it) }

            var schemaAvailable: List<String>? = null
            var schemaDefaultTable: List<String>? = null
            var schemaDynamicAliases = emptyMap<String, List<String>>()
            var schemaLabels = emptyMap<String, String>()
            var defaultImageBackground = "white"

            try {
                val fields = getCategoryFields(category)
                schemaAvailable = fields.filter { !it.ignored && true }.map { it.name }
                schemaDefaultTable =
                    fields.filter {
                        !it.ignored && true
                    }.map { it.name }
                schemaDynamicAliases = fields.associate { it.name to (it.import_aliases ?: emptyList()) }
                schemaLabels = fields.associate { it.name to (it.label ?: it.name) }

                val imageFields =
                    fields.filter {
                        it.name.equals("image", ignoreCase = true) || it.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE
                    }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                // Ignore parse errors
            }

            val allAvailable = TableColumn.availableStaticColumns + extraAvailableStaticColumns

            var schemaAvailableCols =
                (allAvailable.map { it.id } + (schemaAvailable ?: emptyList()))
                    .distinct().mapNotNull { id ->
                        val staticCol = allAvailable.find { it.id == id }
                        if (staticCol != null) {
                            val customLabel = schemaLabels[staticCol.id] ?: schemaLabels[staticCol.internalName]
                            if (staticCol is TableColumn.CoreDetail && customLabel != null && customLabel != staticCol.title) {
                                staticCol.copy(label = customLabel)
                            } else {
                                staticCol
                            }
                        } else {
                            val dynName = id
                            if (allAvailable.any { it.internalName.equals(dynName, ignoreCase = true) }) {
                                null
                            } else {
                                TableColumn.DynamicDetail(
                                    dynName,
                                    aliases = schemaDynamicAliases[dynName] ?: emptyList(),
                                    label = schemaLabels[dynName] ?: dynName,
                                )
                            }
                        }
                    }
            if (schemaAvailableCols.none {
                    it.internalName == "image"
                }
            ) {
                schemaAvailableCols = listOfNotNull(TableColumn.availableStaticColumns.find { it.internalName == "image" }) + schemaAvailableCols
            }

            val allCols = schemaAvailableCols // We use schema available cols as all cols directly now

            val cardSettings =
                settingsManager.loadCardSettings(
                    catId,
                    listCardScope,
                    allCols,
                    activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it)?.code },
                )
            val tableSettings =
                settingsManager.loadTableSettings(
                    catId,
                    listTableScope,
                    allCols,
                    activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it)?.code },
                )
            val detailSettings =
                settingsManager.loadDetailSettings(
                    catId,
                    detailsScope,
                    allCols,
                    activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it)?.code },
                )
            val editSettings =
                settingsManager.loadEditSettings(
                    catId,
                    editScope,
                    allCols,
                    activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it)?.code },
                )
            val gallerySettings =
                settingsManager.loadGallerySettings(
                    catId,
                    listGalleryScope,
                    activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it)?.code },
                )
            val layoutMode = settingsManager.loadLayoutMode(catId)

            _state.update {
                it.copy(
                    layoutMode = layoutMode,
                    allColumns = allCols,
                    columnAlignments =
                        settingsManager.loadAlignments(
                            catId,
                            listTableScope,
                            activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it)?.code },
                        ),
                    columnWeights =
                        settingsManager.loadWeights(
                            catId,
                            listTableScope,
                            activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it)?.code },
                        ),
                    columnWraps = cardSettings.fieldWraps,
                    columnReserveSpaces = cardSettings.fieldReserveSpaces,
                    cardSettings = cardSettings,
                    tableSettings = tableSettings,
                    detailSettings = detailSettings,
                    gallerySettings = gallerySettings,
                    editSettings = editSettings,
                    defaultImageBackground = defaultImageBackground,
                )
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
            // Ignore
        }
    }

    /**
     * Inspects stored item records to discover previously unindexed dynamic JSON keys.
     *
     * @param onComplete Callback receiving the total count of discovered keys and the count of newly added columns.
     */
    fun discoverDynamicFields(onComplete: (total: Int, new: Int) -> Unit = { _, _ -> }) {
        repository?.let { repo ->
            viewModelScope.launch {
                _state.update { it.copy(isDiscoveringFields = true) }

                var ignoredKeys = emptySet<String>()
                var schemaDynamicAliases = emptyMap<String, List<String>>()
                var schemaLabels = emptyMap<String, String>()
                try {
                    val category = activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it) }
                    val schemaStr = category?.schemaDefinition ?: "[]"
                    val fields = coreSchemaManager?.parseSchema(schemaStr) ?: emptyList()
                    ignoredKeys = fields.filter { it.ignored }.map { it.name }.toSet() + fields.flatMap { it.import_aliases ?: emptyList() }.toSet()
                    schemaDynamicAliases = fields.associate { it.name to (it.import_aliases ?: emptyList()) }
                    schemaLabels = fields.associate { it.name to (it.label ?: it.name) }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                }

                val dynamicKeys = repo.getDistinctDetailKeys(activeCategoryId.value)
                val newDynamicColumns =
                    dynamicKeys.filter { it !in ignoredKeys }.map {
                        TableColumn.DynamicDetail(it, aliases = schemaDynamicAliases[it] ?: emptyList(), label = schemaLabels[it] ?: it)
                    }

                val currentAll = _state.value.allColumns
                val updatedAll =
                    currentAll.map { existingCol ->
                        if (existingCol is TableColumn.DynamicDetail) newDynamicColumns.find { it.id == existingCol.id } ?: existingCol else existingCol
                    }

                val unseenDynamic = newDynamicColumns.filterNot { updatedAll.contains(it) }
                val unseenStatic =
                    (TableColumn.availableStaticColumns + extraAvailableStaticColumns).filterNot {
                        updatedAll.contains(
                            it,
                        )
                    }

                if (unseenDynamic.isNotEmpty() || unseenStatic.isNotEmpty() || currentAll != updatedAll) {
                    val finalAll = (updatedAll + unseenStatic + unseenDynamic).distinctBy { it.id }.distinctBy { it.displayTitle }

                    val newCardCols = _state.value.cardSettings.visibleColumns.mapNotNull { col -> finalAll.find { it.id == col.id } }
                    val newTableCols = _state.value.tableSettings.visibleColumns.mapNotNull { col -> finalAll.find { it.id == col.id } }
                    val newEditSettings =
                        settingsManager.loadEditSettings(
                            activeCategoryId.value,
                            editScope,
                            finalAll,
                            activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it)?.code },
                        )
                    val newDetailSettings =
                        settingsManager.loadDetailSettings(
                            activeCategoryId.value,
                            detailsScope,
                            finalAll,
                            activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it)?.code },
                        )

                    _state.update {
                        it.copy(
                            allColumns = finalAll,
                            cardSettings = it.cardSettings.copy(visibleColumns = newCardCols),
                            tableSettings = it.tableSettings.copy(visibleColumns = newTableCols),
                            editSettings = newEditSettings,
                            detailSettings = newDetailSettings,
                        )
                    }
                }
                _state.update { it.copy(isDiscoveringFields = false) }
                onComplete(dynamicKeys.size, unseenDynamic.size)
            }
        }
    }

    /**
     * Persists the active column layout blueprint as the category default template.
     *
     * @param onSuccess Callback invoked when saving completes successfully.
     * @param onError Callback invoked with an error description upon failure.
     */
    fun saveCurrentLayoutAsDefault(
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        val catId = activeCategoryId.value
        if (catId == null) {
            onError("Cannot save default layout for All Categories")
            return
        }
        viewModelScope.launch(Dispatchers.Default) {
            val category = categoriesRepository?.getCategoryById(catId) ?: return@launch

            val defaultsManager = org.edranor.omnix.feature.catalog.domain.LayoutDefaultsManager()

            val tableLayout = settingsManager.loadLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_TABLE)
            val cardLayout = settingsManager.loadLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_CARD)
            val galleryLayout = settingsManager.loadLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_GALLERY)
            val detailLayout = settingsManager.loadLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_DETAILS)
            val editLayout = settingsManager.loadLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_EDIT)

            val invTableLayout =
                settingsManager.loadLayout(
                    catId,
                    org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_LIST_TABLE,
                    activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it)?.code },
                )
            val invCardLayout = settingsManager.loadLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_LIST_CARD)
            val invGalleryLayout =
                settingsManager.loadLayout(
                    catId,
                    org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_LIST_GALLERY,
                )
            val invDetailLayout = settingsManager.loadLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_DETAILS)
            val invEditLayout = settingsManager.loadLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_EDIT)

            val layouts =
                org.edranor.omnix.feature.catalog.domain.CategoryLayouts(
                    layouts = listOf(tableLayout, cardLayout, galleryLayout, detailLayout, editLayout, invTableLayout, invCardLayout, invGalleryLayout, invDetailLayout, invEditLayout),
                    schemaDefinition = category.schemaDefinition,
                )

            val customPath = settingsRepository?.defaultLayoutsLocation?.value
            defaultsManager.exportLayouts(category.name, layouts, customPath)

            withContext(Dispatchers.Main) {
                onSuccess()
            }
        }
    }
}
