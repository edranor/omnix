package org.edranor.timbrix.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import org.edranor.timbrix.shared.db.TimbrixDatabase
import org.edranor.timbrix.shared.domain.CatalogItemsRepository
import org.edranor.timbrix.shared.domain.CategoriesRepository
import org.edranor.timbrix.shared.domain.CategoryModel

/**
 * ViewModel managing the state for the Catalog screen.
 */
class CatalogViewModel(
    private val repository: CatalogItemsRepository?,
    private val database: TimbrixDatabase? = null,
) : ViewModel() {
    private val categoriesRepository = database?.let { CategoriesRepository(it) }

    private val _isTableView = MutableStateFlow(true)
    val isTableView: StateFlow<Boolean> = _isTableView.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _currentPage = MutableStateFlow(0)
    val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

    private val _categories = MutableStateFlow<List<CategoryModel>>(emptyList())
    val categories: StateFlow<List<CategoryModel>> = _categories.asStateFlow()

    private val _activeCategoryId = MutableStateFlow<String?>(null)
    val activeCategoryId: StateFlow<String?> = _activeCategoryId.asStateFlow()

    companion object {
        private const val SETTING_ALL_COLUMNS = "all_columns"
        private const val SETTING_VISIBLE_COLUMNS = "visible_columns"
        private const val SETTING_CARD_VISIBLE_COLUMNS = "card_visible_columns"
        private const val SETTING_COLUMN_ALIGNMENTS = "column_alignments"
        private const val SETTING_COLUMN_WEIGHTS = "column_weights"
        private const val SETTING_CARD_COLUMN_SPACING = "card_column_spacing"
        private const val SETTING_CARD_MAX_HEIGHT = "card_max_height"
        private const val SETTING_CARD_TITLE_FIELDS = "card_title_fields"
        private const val SETTING_CARD_REPEATED_TITLE_COLUMNS = "card_repeated_title_cols"
    }

    private fun getSettingKey(baseKey: String): String {
        val cat = _activeCategoryId.value
        return if (cat != null) "${baseKey}_$cat" else baseKey
    }

    private val _tableVisibleColumns = MutableStateFlow(CatalogColumn.defaultColumns)
    val tableVisibleColumns: StateFlow<List<CatalogColumn>> = _tableVisibleColumns.asStateFlow()

    private val _cardVisibleColumns = MutableStateFlow(CatalogColumn.defaultColumns)
    val cardVisibleColumns: StateFlow<List<CatalogColumn>> = _cardVisibleColumns.asStateFlow()

    private val _cardColumnSpacing = MutableStateFlow(32f)
    val cardColumnSpacing: StateFlow<Float> = _cardColumnSpacing.asStateFlow()

    private val _cardMaxHeight = MutableStateFlow(120f)
    val cardMaxHeight: StateFlow<Float> = _cardMaxHeight.asStateFlow()

    private val _cardTitleFieldCount = MutableStateFlow(1)
    val cardTitleFieldCount: StateFlow<Int> = _cardTitleFieldCount.asStateFlow()

    private val _cardRepeatedTitleColumnIds = MutableStateFlow<Set<String>>(emptySet())
    val cardRepeatedTitleColumnIds: StateFlow<Set<String>> = _cardRepeatedTitleColumnIds.asStateFlow()

    private val _allColumns = MutableStateFlow(CatalogColumn.availableStaticColumns)
    val allColumns: StateFlow<List<CatalogColumn>> = _allColumns.asStateFlow()

    private val _columnAlignments = MutableStateFlow<Map<String, org.edranor.timbrix.presentation.ColumnAlignment>>(emptyMap())
    val columnAlignments: StateFlow<Map<String, org.edranor.timbrix.presentation.ColumnAlignment>> = _columnAlignments.asStateFlow()

    private val _columnWeights = MutableStateFlow<Map<String, Float>>(emptyMap())
    val columnWeights: StateFlow<Map<String, Float>> = _columnWeights.asStateFlow()

    init {
        viewModelScope.launch {
            categoriesRepository?.getAllCategories()?.collect { cats ->
                _categories.value = cats
                if (_activeCategoryId.value == null && cats.isNotEmpty()) {
                    setActiveCategory(cats.first().id)
                }
            }
        }
        loadSettingsForCategory()
    }

    fun setActiveCategory(categoryId: String?) {
        if (_activeCategoryId.value != categoryId) {
            _activeCategoryId.value = categoryId
            _currentPage.value = 0
            loadSettingsForCategory()
        }
    }

    private fun loadSettingsForCategory() {
        try {
            val allSaved = database?.collectiblesQueries?.getSetting(getSettingKey(SETTING_ALL_COLUMNS))?.executeAsOneOrNull()
            if (allSaved != null && allSaved.isNotBlank()) {
                val ids = allSaved.split(",")
                val loadedAll =
                    ids.mapNotNull { id ->
                        CatalogColumn.availableStaticColumns.find { it.id == id }
                            ?: if (id.startsWith("detail_")) CatalogColumn.DynamicDetail(id.removePrefix("detail_")) else null
                    }
                val missing = CatalogColumn.availableStaticColumns - loadedAll.toSet()
                _allColumns.value = loadedAll + missing
            } else {
                _allColumns.value = CatalogColumn.availableStaticColumns
            }

            val savedTable = database?.collectiblesQueries?.getSetting(getSettingKey(SETTING_VISIBLE_COLUMNS))?.executeAsOneOrNull()
            if (savedTable != null && savedTable.isNotBlank()) {
                val ids = savedTable.split(",")
                val loadedColumns =
                    ids.mapNotNull { id ->
                        _allColumns.value.find { it.id == id }
                    }
                if (loadedColumns.isNotEmpty()) {
                    _tableVisibleColumns.value = _allColumns.value.filter { it in loadedColumns }
                }
            } else {
                _tableVisibleColumns.value = CatalogColumn.defaultColumns
            }

            val savedCard = database?.collectiblesQueries?.getSetting(getSettingKey(SETTING_CARD_VISIBLE_COLUMNS))?.executeAsOneOrNull()
            if (savedCard != null && savedCard.isNotBlank()) {
                val ids = savedCard.split(",")
                val loadedColumns =
                    ids.mapNotNull { id ->
                        _allColumns.value.find { it.id == id }
                    }
                if (loadedColumns.isNotEmpty()) {
                    _cardVisibleColumns.value = _allColumns.value.filter { it in loadedColumns }
                }
            } else {
                _cardVisibleColumns.value = CatalogColumn.defaultColumns
            }

            val savedAlignments = database?.collectiblesQueries?.getSetting(getSettingKey(SETTING_COLUMN_ALIGNMENTS))?.executeAsOneOrNull()
            if (savedAlignments != null && savedAlignments.isNotBlank()) {
                val map =
                    savedAlignments.split(",").mapNotNull { part ->
                        val split = part.split(":")
                        if (split.size == 2) {
                            try {
                                split[0] to org.edranor.timbrix.presentation.ColumnAlignment.valueOf(split[1])
                            } catch (e: Exception) {
                                null
                            }
                        } else {
                            null
                        }
                    }.toMap()
                _columnAlignments.value = map
            } else {
                _columnAlignments.value = emptyMap()
            }

            val savedWeights = database?.collectiblesQueries?.getSetting(getSettingKey(SETTING_COLUMN_WEIGHTS))?.executeAsOneOrNull()
            if (savedWeights != null && savedWeights.isNotBlank()) {
                val map =
                    savedWeights.split(",").mapNotNull { part ->
                        val split = part.split(":")
                        if (split.size == 2) {
                            try {
                                split[0] to split[1].toFloat()
                            } catch (e: Exception) {
                                null
                            }
                        } else {
                            null
                        }
                    }.toMap()
                _columnWeights.value = map
            } else {
                _columnWeights.value = emptyMap()
            }

            val savedSpacing = database?.collectiblesQueries?.getSetting(getSettingKey(SETTING_CARD_COLUMN_SPACING))?.executeAsOneOrNull()
            if (savedSpacing != null) {
                savedSpacing.toFloatOrNull()?.let { _cardColumnSpacing.value = it }
            } else {
                _cardColumnSpacing.value = 32f
            }

            val savedHeight = database?.collectiblesQueries?.getSetting(getSettingKey(SETTING_CARD_MAX_HEIGHT))?.executeAsOneOrNull()
            if (savedHeight != null) {
                savedHeight.toFloatOrNull()?.let { _cardMaxHeight.value = it }
            } else {
                _cardMaxHeight.value = 120f
            }

            val savedTitleCount = database?.collectiblesQueries?.getSetting(getSettingKey(SETTING_CARD_TITLE_FIELDS))?.executeAsOneOrNull()
            if (savedTitleCount != null) {
                savedTitleCount.toIntOrNull()?.let { _cardTitleFieldCount.value = it }
            } else {
                _cardTitleFieldCount.value = 1
            }

            val savedRepeatedCols =
                database?.collectiblesQueries?.getSetting(
                    getSettingKey(SETTING_CARD_REPEATED_TITLE_COLUMNS),
                )?.executeAsOneOrNull()
            if (savedRepeatedCols != null) {
                _cardRepeatedTitleColumnIds.value = savedRepeatedCols.split(",").filter { it.isNotBlank() }.toSet()
            } else {
                _cardRepeatedTitleColumnIds.value = emptySet()
            }

            repository?.let { repo ->
                viewModelScope.launch {
                    val dynamicKeys = repo.getDistinctDetailKeys(_activeCategoryId.value)
                    val newDynamicColumns = dynamicKeys.map { CatalogColumn.DynamicDetail(it) }

                    val currentAll = _allColumns.value
                    val unseen = newDynamicColumns.filterNot { currentAll.contains(it) }
                    if (unseen.isNotEmpty()) {
                        _allColumns.value = currentAll + unseen
                    }
                }
            }
        } catch (e: Exception) {
            // Ignore if table doesn't exist yet
        }
    }

    val pageSize = 100L

    @OptIn(ExperimentalCoroutinesApi::class)
    val items =
        combine(_searchQuery, _currentPage, _activeCategoryId) { query, page, categoryId ->
            Triple(query, page, categoryId)
        }.flatMapLatest { (query, page, categoryId) ->
            val offset = page * pageSize
            if (query.isBlank()) {
                repository?.getCatalogItemsPaged(pageSize, offset, categoryId) ?: flowOf(emptyList())
            } else {
                repository?.searchCatalogItemsPaged(query, pageSize, offset, categoryId) ?: flowOf(emptyList())
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    val totalItems =
        combine(_searchQuery, _activeCategoryId) { query, categoryId ->
            Pair(query, categoryId)
        }.flatMapLatest { (query, categoryId) ->
            if (query.isBlank()) {
                repository?.getCatalogItemsCount(categoryId) ?: flowOf(0L)
            } else {
                repository?.searchCatalogItemsCount(query, categoryId) ?: flowOf(0L)
            }
        }

    fun setTableView(isTableView: Boolean) {
        _isTableView.value = isTableView
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        _currentPage.value = 0
    }

    fun setPage(page: Int) {
        _currentPage.value = page
    }

    fun getMajorVariants(colnectId: String) = repository?.getMajorVariants(colnectId) ?: kotlinx.coroutines.flow.flowOf(emptyList())

    fun getMinorVariants(colnectId: String) = repository?.getMinorVariants(colnectId) ?: kotlinx.coroutines.flow.flowOf(emptyList())

    fun getOverprintVariants(colnectId: String) = repository?.getOverprintVariants(colnectId) ?: kotlinx.coroutines.flow.flowOf(emptyList())

    fun toggleColumn(column: CatalogColumn) {
        val isTable = _isTableView.value
        val flow = if (isTable) _tableVisibleColumns else _cardVisibleColumns
        val settingKey = if (isTable) SETTING_VISIBLE_COLUMNS else SETTING_CARD_VISIBLE_COLUMNS

        val current = flow.value
        val updated =
            if (current.contains(column)) {
                current - column
            } else {
                current + column
            }
        val ordered =
            _allColumns.value.filter {
                it in updated
            } + updated.filterIsInstance<CatalogColumn.DynamicDetail>().filterNot { it in _allColumns.value }
        flow.value = ordered

        try {
            database?.collectiblesQueries?.upsertSetting(getSettingKey(settingKey), ordered.joinToString(",") { it.id })
        } catch (e: Exception) {
            // Ignore
        }
    }

    fun reorderColumn(
        fromIndex: Int,
        toIndex: Int,
    ) {
        val list = _allColumns.value.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices) return
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)
        _allColumns.value = list

        val isTable = _isTableView.value
        val flow = if (isTable) _tableVisibleColumns else _cardVisibleColumns
        val settingKey = if (isTable) SETTING_VISIBLE_COLUMNS else SETTING_CARD_VISIBLE_COLUMNS

        val orderedVisible =
            list.filter {
                it in flow.value
            } + flow.value.filterIsInstance<CatalogColumn.DynamicDetail>().filterNot { it in list }
        flow.value = orderedVisible

        try {
            database?.collectiblesQueries?.upsertSetting(getSettingKey(SETTING_ALL_COLUMNS), list.joinToString(",") { it.id })
            database?.collectiblesQueries?.upsertSetting(getSettingKey(settingKey), orderedVisible.joinToString(",") { it.id })
        } catch (e: Exception) {
            // Ignore
        }
    }

    fun toggleColumnAlignment(column: CatalogColumn) {
        val currentMap = _columnAlignments.value.toMutableMap()
        val currentAlignment = currentMap[column.id] ?: column.alignment
        val newAlignment =
            if (currentAlignment == org.edranor.timbrix.presentation.ColumnAlignment.Left) {
                org.edranor.timbrix.presentation.ColumnAlignment.Center
            } else {
                org.edranor.timbrix.presentation.ColumnAlignment.Left
            }
        currentMap[column.id] = newAlignment
        _columnAlignments.value = currentMap

        try {
            val serialized = currentMap.entries.joinToString(",") { "${it.key}:${it.value.name}" }
            database?.collectiblesQueries?.upsertSetting(getSettingKey(SETTING_COLUMN_ALIGNMENTS), serialized)
        } catch (e: Exception) {
            // Ignore
        }
    }

    fun setColumnWeight(
        column: CatalogColumn,
        weight: Float,
    ) {
        val currentMap = _columnWeights.value.toMutableMap()
        currentMap[column.id] = weight
        _columnWeights.value = currentMap

        try {
            val serialized = currentMap.entries.joinToString(",") { "${it.key}:${it.value}" }
            database?.collectiblesQueries?.upsertSetting(getSettingKey(SETTING_COLUMN_WEIGHTS), serialized)
        } catch (e: Exception) {
            // Ignore
        }
    }

    fun setCardColumnSpacing(spacing: Float) {
        _cardColumnSpacing.value = spacing
        try {
            database?.collectiblesQueries?.upsertSetting(getSettingKey(SETTING_CARD_COLUMN_SPACING), spacing.toString())
        } catch (e: Exception) {
            // Ignore
        }
    }

    fun setCardMaxHeight(height: Float) {
        _cardMaxHeight.value = height
        try {
            database?.collectiblesQueries?.upsertSetting(getSettingKey(SETTING_CARD_MAX_HEIGHT), height.toString())
        } catch (e: Exception) {
            // Ignore
        }
    }

    fun setCardTitleFieldCount(count: Int) {
        _cardTitleFieldCount.value = count
        try {
            database?.collectiblesQueries?.upsertSetting(getSettingKey(SETTING_CARD_TITLE_FIELDS), count.toString())
        } catch (e: Exception) {
            // Ignore
        }
    }

    fun toggleCardRepeatedTitleColumn(column: CatalogColumn) {
        val current = _cardRepeatedTitleColumnIds.value.toMutableSet()
        if (current.contains(column.id)) {
            current.remove(column.id)
        } else {
            current.add(column.id)
        }
        _cardRepeatedTitleColumnIds.value = current
        try {
            database?.collectiblesQueries?.upsertSetting(getSettingKey(SETTING_CARD_REPEATED_TITLE_COLUMNS), current.joinToString(","))
        } catch (e: Exception) {
            // Ignore
        }
    }
}
