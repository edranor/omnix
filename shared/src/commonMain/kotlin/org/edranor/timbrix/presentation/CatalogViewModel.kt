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
import org.edranor.timbrix.shared.domain.CatalogItemModel
import org.edranor.timbrix.shared.domain.CatalogItemsRepository
import org.edranor.timbrix.shared.domain.CategoriesRepository
import org.edranor.timbrix.shared.domain.CategoryModel
import org.edranor.timbrix.shared.domain.SettingsRepository

class CatalogViewModel(
    private val repository: CatalogItemsRepository?,
    private val categoriesRepository: CategoriesRepository?,
    private val settingsRepository: SettingsRepository?,
) : ViewModel() {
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
            val allSaved = settingsRepository?.getSetting(getSettingKey(SETTING_ALL_COLUMNS))
            if (!allSaved.isNullOrBlank()) {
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

            val savedTable = settingsRepository?.getSetting(getSettingKey(SETTING_VISIBLE_COLUMNS))
            if (!savedTable.isNullOrBlank()) {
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

            val savedCard = settingsRepository?.getSetting(getSettingKey(SETTING_CARD_VISIBLE_COLUMNS))
            if (!savedCard.isNullOrBlank()) {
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

            val savedAlignments = settingsRepository?.getSetting(getSettingKey(SETTING_COLUMN_ALIGNMENTS))
            if (!savedAlignments.isNullOrBlank()) {
                val map =
                    savedAlignments.split(",").mapNotNull { part ->
                        val split = part.split(":")
                        if (split.size == 2) {
                            runCatching { split[0] to org.edranor.timbrix.presentation.ColumnAlignment.valueOf(split[1]) }.getOrNull()
                        } else {
                            null
                        }
                    }.toMap()
                _columnAlignments.value = map
            } else {
                _columnAlignments.value = emptyMap()
            }

            val savedWeights = settingsRepository?.getSetting(getSettingKey(SETTING_COLUMN_WEIGHTS))
            if (!savedWeights.isNullOrBlank()) {
                val map =
                    savedWeights.split(",").mapNotNull { part ->
                        val split = part.split(":")
                        if (split.size == 2) {
                            split[1].toFloatOrNull()?.let { split[0] to it }
                        } else {
                            null
                        }
                    }.toMap()
                _columnWeights.value = map
            } else {
                _columnWeights.value = emptyMap()
            }

            val savedSpacing = settingsRepository?.getSetting(getSettingKey(SETTING_CARD_COLUMN_SPACING))
            if (savedSpacing != null && savedSpacing.isNotBlank()) {
                savedSpacing.toFloatOrNull()?.let { _cardColumnSpacing.value = it }
            } else {
                _cardColumnSpacing.value = 32f
            }

            val savedHeight = settingsRepository?.getSetting(getSettingKey(SETTING_CARD_MAX_HEIGHT))
            if (savedHeight != null && savedHeight.isNotBlank()) {
                savedHeight.toFloatOrNull()?.let { _cardMaxHeight.value = it }
            } else {
                _cardMaxHeight.value = 120f
            }

            val savedTitleCount = settingsRepository?.getSetting(getSettingKey(SETTING_CARD_TITLE_FIELDS))
            if (savedTitleCount != null && savedTitleCount.isNotBlank()) {
                savedTitleCount.toIntOrNull()?.let { _cardTitleFieldCount.value = it }
            } else {
                _cardTitleFieldCount.value = 1
            }

            val savedRepeatedCols = settingsRepository?.getSetting(getSettingKey(SETTING_CARD_REPEATED_TITLE_COLUMNS))
            if (savedRepeatedCols != null && savedRepeatedCols.isNotBlank()) {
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
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            throw e
        } catch (e: Exception) {
            // Ignore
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

    private val _variantCache = MutableStateFlow<Map<String, List<CatalogItemModel>>>(emptyMap())
    val variantCache: StateFlow<Map<String, List<CatalogItemModel>>> = _variantCache.asStateFlow()

    fun loadMajorVariants(colnectId: String) {
        if (_variantCache.value.containsKey("major_$colnectId")) return
        viewModelScope.launch {
            repository?.getMajorVariants(colnectId)?.collect { list ->
                _variantCache.value = _variantCache.value + ("major_$colnectId" to list)
            }
        }
    }

    fun loadMinorVariants(colnectId: String) {
        if (_variantCache.value.containsKey("minor_$colnectId")) return
        viewModelScope.launch {
            repository?.getMinorVariants(colnectId)?.collect { list ->
                _variantCache.value = _variantCache.value + ("minor_$colnectId" to list)
            }
        }
    }

    fun loadOverprintVariants(colnectId: String) {
        if (_variantCache.value.containsKey("overprint_$colnectId")) return
        viewModelScope.launch {
            repository?.getOverprintVariants(colnectId)?.collect { list ->
                _variantCache.value = _variantCache.value + ("overprint_$colnectId" to list)
            }
        }
    }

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

        settingsRepository?.upsertSetting(getSettingKey(settingKey), ordered.joinToString(",") { it.id })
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

        settingsRepository?.upsertSetting(getSettingKey(SETTING_ALL_COLUMNS), list.joinToString(",") { it.id })
        settingsRepository?.upsertSetting(getSettingKey(settingKey), orderedVisible.joinToString(",") { it.id })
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

        val serialized = currentMap.entries.joinToString(",") { "${it.key}:${it.value.name}" }
        settingsRepository?.upsertSetting(getSettingKey(SETTING_COLUMN_ALIGNMENTS), serialized)
    }

    fun setColumnWeight(
        column: CatalogColumn,
        weight: Float,
    ) {
        val currentMap = _columnWeights.value.toMutableMap()
        currentMap[column.id] = weight
        _columnWeights.value = currentMap

        val serialized = currentMap.entries.joinToString(",") { "${it.key}:${it.value}" }
        settingsRepository?.upsertSetting(getSettingKey(SETTING_COLUMN_WEIGHTS), serialized)
    }

    fun setCardColumnSpacing(spacing: Float) {
        _cardColumnSpacing.value = spacing
        settingsRepository?.upsertSetting(getSettingKey(SETTING_CARD_COLUMN_SPACING), spacing.toString())
    }

    fun setCardMaxHeight(height: Float) {
        _cardMaxHeight.value = height
        settingsRepository?.upsertSetting(getSettingKey(SETTING_CARD_MAX_HEIGHT), height.toString())
    }

    fun setCardTitleFieldCount(count: Int) {
        _cardTitleFieldCount.value = count
        settingsRepository?.upsertSetting(getSettingKey(SETTING_CARD_TITLE_FIELDS), count.toString())
    }

    fun toggleCardRepeatedTitleColumn(column: CatalogColumn) {
        val current = _cardRepeatedTitleColumnIds.value.toMutableSet()
        if (current.contains(column.id)) {
            current.remove(column.id)
        } else {
            current.add(column.id)
        }
        _cardRepeatedTitleColumnIds.value = current
        settingsRepository?.upsertSetting(getSettingKey(SETTING_CARD_REPEATED_TITLE_COLUMNS), current.joinToString(","))
    }
}
