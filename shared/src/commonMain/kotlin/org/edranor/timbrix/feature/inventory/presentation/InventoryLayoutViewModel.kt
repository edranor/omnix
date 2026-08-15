@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.timbrix.feature.inventory.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.add
import kotlinx.serialization.json.jsonArray
import org.edranor.timbrix.data.repository.DatabaseSettingsRepository
import org.edranor.timbrix.data.repository.SettingsRepository
import org.edranor.timbrix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.timbrix.feature.catalog.presentation.CatalogColumn
import org.edranor.timbrix.feature.catalog.presentation.ColumnAlignment
import org.edranor.timbrix.feature.referencedata.data.CategoriesRepository

/**
 * ViewModel responsible for managing the layout and display settings of the catalog items.
 * It handles the configuration of columns for both table and card views, their alignments,
 * weights, and other UI preferences. Settings are persisted based on the active category.
 *
 * @property settingsRepository Repository for persisting and retrieving layout settings.
 * @property repository Repository for accessing catalog item details to discover dynamic columns.
 */
class InventoryLayoutViewModel(
    private val settingsRepository: SettingsRepository?,
    private val databaseSettingsRepository: DatabaseSettingsRepository?,
    private val repository: ReferenceItemsRepository?,
    private val categoriesRepository: CategoriesRepository?,
) : ViewModel() {
    private val jsonParser = Json { ignoreUnknownKeys = true }

    private val _isTableView = MutableStateFlow(true)

    /** State representing whether the view is in table mode (true) or card mode (false). */
    val isTableView: StateFlow<Boolean> = _isTableView.asStateFlow()

    private val activeCategoryId = MutableStateFlow<String?>(null)

    companion object {
        private const val SETTING_ALL_COLUMNS = "inv_all_columns"
        private const val SETTING_VISIBLE_COLUMNS = "inv_visible_columns"
        private const val SETTING_CARD_VISIBLE_COLUMNS = "inv_card_visible_columns"
        private const val SETTING_COLUMN_ALIGNMENTS = "inv_column_alignments"
        private const val SETTING_COLUMN_WEIGHTS = "inv_column_weights"
        private const val SETTING_TABLE_COLUMN_ABBREVIATIONS = "inv_table_column_abbreviations"
        private const val SETTING_CARD_COLUMN_ABBREVIATIONS = "inv_card_column_abbreviations"
        private const val SETTING_DETAIL_COLUMN_ABBREVIATIONS = "inv_detail_column_abbreviations"
        private const val SETTING_CARD_COLUMN_SPACING = "inv_card_column_spacing"
        private const val SETTING_CARD_MAX_HEIGHT = "inv_card_max_height"
        private const val SETTING_CARD_TITLE_FIELDS = "inv_card_title_fields"
        private const val SETTING_CARD_REPEATED_TITLE_COLUMNS = "inv_card_repeated_title_cols"
        private const val SETTING_TABLE_TITLE_FIELDS = "inv_table_title_fields"
        private const val SETTING_TABLE_REPEATED_TITLE_COLUMNS = "inv_table_repeated_title_cols"
        private const val SETTING_TABLE_COLUMN_SPACING = "inv_table_column_spacing"
        private const val SETTING_SHOW_UNMAPPED_FIELDS = "inv_show_unmapped_fields"
        private const val SETTING_CARD_SHOW_IMAGES = "inv_card_show_images"
        private const val SETTING_CARD_IMAGE_SPACING = "inv_card_image_spacing"
        private const val SETTING_CARD_IMAGE_SIZE = "inv_card_image_size"
        private const val SETTING_CARD_TITLE_FONT_SIZE = "inv_card_title_font_size"
        private const val SETTING_CARD_TITLE_SPACING = "inv_card_title_spacing"

        private const val SETTING_DETAIL_GENERAL_FIELDS = "inv_detail_general_fields"
        private const val SETTING_DETAIL_SPECIFICS_FIELDS = "inv_detail_specifics_fields"
        private const val SETTING_DETAIL_HIDDEN_FIELDS = "inv_detail_hidden_fields"
    }

    private fun getSettingKey(baseKey: String): String {
        val cat = activeCategoryId.value
        return if (cat != null) "${baseKey}_$cat" else baseKey
    }

    private val _isDiscoveringFields = MutableStateFlow(false)
    val isDiscoveringFields: StateFlow<Boolean> = _isDiscoveringFields.asStateFlow()

    private val _tableVisibleColumns = MutableStateFlow((CatalogColumn.defaultColumns + CatalogColumn.availableInventoryColumns))

    /** State representing the list of visible columns in the table view. */
    val tableVisibleColumns: StateFlow<List<CatalogColumn>> = _tableVisibleColumns.asStateFlow()

    private val _cardVisibleColumns = MutableStateFlow((CatalogColumn.defaultColumns + CatalogColumn.availableInventoryColumns))

    /** State representing the list of visible columns in the card view. */
    val cardVisibleColumns: StateFlow<List<CatalogColumn>> = _cardVisibleColumns.asStateFlow()

    private val _cardColumnSpacing = MutableStateFlow(32f)

    /** State representing the spacing between columns in the card layout. */
    val cardColumnSpacing: StateFlow<Float> = _cardColumnSpacing.asStateFlow()

    private val _cardImageSpacing = MutableStateFlow(16f)

    /** State representing the spacing between the image and the first column in the card layout. */
    val cardImageSpacing: StateFlow<Float> = _cardImageSpacing.asStateFlow()

    private val _cardImageSize = MutableStateFlow(120f)

    /** State representing the size of the image in the card layout. */
    val cardImageSize: StateFlow<Float> = _cardImageSize.asStateFlow()

    private val _cardMaxHeight = MutableStateFlow(120f)

    /** State representing the maximum height of a card. */
    val cardMaxHeight: StateFlow<Float> = _cardMaxHeight.asStateFlow()

    private val _cardTitleFieldCount = MutableStateFlow(1)

    /** State representing the number of fields to extract for the title area in the card layout. */
    val cardTitleFieldCount: StateFlow<Int> = _cardTitleFieldCount.asStateFlow()

    private val _cardTitleFontSize = MutableStateFlow(16f)

    /** State representing the font size of the title in the card layout. */
    val cardTitleFontSize: StateFlow<Float> = _cardTitleFontSize.asStateFlow()

    private val _cardTitleSpacing = MutableStateFlow(8f)

    /** State representing the spacing between the title and the body in the card layout. */
    val cardTitleSpacing: StateFlow<Float> = _cardTitleSpacing.asStateFlow()

    private val _cardRepeatedTitleColumnIds = MutableStateFlow<Set<String>>(emptySet())

    /** State representing the set of column IDs whose titles are repeated inside the card. */
    val cardRepeatedTitleColumnIds: StateFlow<Set<String>> = _cardRepeatedTitleColumnIds.asStateFlow()

    private val _tableTitleFieldCount = MutableStateFlow(0)

    /** State representing the number of fields to display as a title in the table view. */
    val tableTitleFieldCount: StateFlow<Int> = _tableTitleFieldCount.asStateFlow()

    private val _tableRepeatedTitleColumnIds = MutableStateFlow<Set<String>>(emptySet())

    /** State representing the set of column IDs whose titles are repeated inside the table view. */
    val tableRepeatedTitleColumnIds: StateFlow<Set<String>> = _tableRepeatedTitleColumnIds.asStateFlow()

    private val _tableColumnSpacing = MutableStateFlow(16f)

    /** State representing the spacing between columns in the table layout. */
    val tableColumnSpacing: StateFlow<Float> = _tableColumnSpacing.asStateFlow()

    private val _cardShowImages = MutableStateFlow(true)

    /** State representing whether images should be displayed in the card view. */
    val cardShowImages: StateFlow<Boolean> = _cardShowImages.asStateFlow()

    private val _allColumns = MutableStateFlow((CatalogColumn.availableStaticColumns + CatalogColumn.availableInventoryColumns))

    /** State representing all available columns, including dynamically discovered ones. */
    val allColumns: StateFlow<List<CatalogColumn>> = _allColumns.asStateFlow()

    private val _detailGeneralFields = MutableStateFlow<List<String>>(emptyList())
    val detailGeneralFields: StateFlow<List<String>> = _detailGeneralFields.asStateFlow()

    private val _detailSpecificsFields = MutableStateFlow<List<String>>(emptyList())
    val detailSpecificsFields: StateFlow<List<String>> = _detailSpecificsFields.asStateFlow()

    private val _detailHiddenFields = MutableStateFlow<List<String>>(emptyList())
    val detailHiddenFields: StateFlow<List<String>> = _detailHiddenFields.asStateFlow()

    private val _columnAlignments =
        MutableStateFlow<Map<String, ColumnAlignment>>(emptyMap())

    /** State representing the text alignments for each column, mapped by column ID. */
    val columnAlignments: StateFlow<Map<String, ColumnAlignment>> = _columnAlignments.asStateFlow()

    private val _columnWeights = MutableStateFlow<Map<String, Float>>(emptyMap())

    /** State representing the relative layout weights for each column, mapped by column ID. */
    val columnWeights: StateFlow<Map<String, Float>> = _columnWeights.asStateFlow()

    private val _tableColumnAbbreviations = MutableStateFlow<Map<String, String>>(emptyMap())
    val tableColumnAbbreviations: StateFlow<Map<String, String>> = _tableColumnAbbreviations.asStateFlow()

    private val _cardColumnAbbreviations = MutableStateFlow<Map<String, String>>(emptyMap())
    val cardColumnAbbreviations: StateFlow<Map<String, String>> = _cardColumnAbbreviations.asStateFlow()

    private val _detailColumnAbbreviations = MutableStateFlow<Map<String, String>>(emptyMap())
    val detailColumnAbbreviations: StateFlow<Map<String, String>> = _detailColumnAbbreviations.asStateFlow()

    /**
     * Sets the active category ID and reloads the specific settings for this category.
     *
     * @param categoryId The new category ID to set.
     */
    init {
        viewModelScope.launch {
            org.edranor.timbrix.data.repository.DatabaseSettingsEventBus.importEvents.collect {
                loadSettingsForCategory()
            }
        }
    }

    fun setActiveCategory(categoryId: String?) {
        if (activeCategoryId.value != categoryId) {
            activeCategoryId.value = categoryId
            loadSettingsForCategory()
        }
    }

    private fun loadSettingsForCategory() {
        try {
            val category = activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it) }
            val schemaStr = category?.schemaDefinition ?: "[]"
            var schemaAvailable: List<String>? = null
            var schemaDefaultTable: List<String>? = null
            var schemaDynamicAliases = emptyMap<String, List<String>>()
            try {
                val jsonArray = Json.parseToJsonElement(schemaStr).jsonArray
                val fields =
                    jsonParser.decodeFromJsonElement(
                        kotlinx.serialization.builtins.ListSerializer(
                            org.edranor.timbrix.feature.catalog.domain.FieldDefinition.serializer(),
                        ),
                        jsonArray,
                    )
                schemaAvailable = fields.filter { !it.visibility.ignored && it.type != "spacer" && it.type != "section" }.map { "dyn_" + it.name }
                schemaDefaultTable =
                    fields.filter {
                        it.visibility.in_inventory && !it.visibility.ignored && it.type != "spacer" && it.type != "section"
                    }.map { "dyn_" + it.name }
                schemaDynamicAliases = fields.associate { it.name to (it.import_aliases ?: emptyList()) }
            } catch (e: Exception) {
                // Ignore parse errors
            }

            var schemaAvailableCols =
                (
                    (
                        (CatalogColumn.availableStaticColumns + CatalogColumn.availableInventoryColumns).map {
                            it.id
                        }
                    ) + (schemaAvailable ?: emptyList())
                ).distinct().mapNotNull {
                        id ->
                    (CatalogColumn.availableStaticColumns + CatalogColumn.availableInventoryColumns).find { it.id == id }
                        ?: if (id.startsWith("dyn_")) {
                            val key = id.removePrefix("dyn_")
                            CatalogColumn.DynamicDetail(key, aliases = schemaDynamicAliases[key] ?: emptyList())
                        } else {
                            null
                        }
                }
            if (!schemaAvailableCols.contains(CatalogColumn.Image)) {
                schemaAvailableCols = listOf(CatalogColumn.Image) + schemaAvailableCols
            }

            var schemaDefaultCols =
                (
                    (
                        (listOf(CatalogColumn.Image, CatalogColumn.CatalogCode, CatalogColumn.Title, CatalogColumn.Variant) + CatalogColumn.availableInventoryColumns).map {
                            it.id
                        }
                    ) + (schemaDefaultTable ?: emptyList())
                ).distinct().mapNotNull {
                        id ->
                    (CatalogColumn.availableStaticColumns + CatalogColumn.availableInventoryColumns).find { it.id == id }
                        ?: if (id.startsWith("dyn_")) {
                            val key = id.removePrefix("dyn_")
                            CatalogColumn.DynamicDetail(key, aliases = schemaDynamicAliases[key] ?: emptyList())
                        } else {
                            null
                        }
                }
            if (!schemaDefaultCols.contains(CatalogColumn.Image)) {
                schemaDefaultCols = listOf(CatalogColumn.Image) + schemaDefaultCols
            }

            val migrationKey = getSettingKey("image_col_migrated_v2")
            val hasMigratedImageCol = settingsRepository?.getSetting(migrationKey) == "true"

            val allSaved = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_ALL_COLUMNS))
            if (!allSaved.isNullOrBlank()) {
                val ids = allSaved.split(",")
                val loadedAll =
                    ids.mapNotNull { id ->
                        (CatalogColumn.availableStaticColumns + CatalogColumn.availableInventoryColumns).find { it.id == id }
                            ?: if (id.startsWith("dyn_")) {
                                val key = id.removePrefix("dyn_")
                                CatalogColumn.DynamicDetail(key, aliases = schemaDynamicAliases[key] ?: emptyList())
                            } else {
                                null
                            }
                    }.filter { col ->
                        col !is CatalogColumn.DynamicDetail || schemaAvailableCols.contains(col)
                    }
                        .distinctBy { it.id }
                        .distinctBy { it.displayTitle }

                val missing = schemaAvailableCols - loadedAll.toSet()
                _allColumns.value = loadedAll +
                    missing.filter { missingCol ->
                        loadedAll.none { it.displayTitle == missingCol.displayTitle }
                    }
            } else {
                _allColumns.value = schemaAvailableCols.distinctBy { it.displayTitle }
            }

            val savedTable = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_VISIBLE_COLUMNS))
            if (!savedTable.isNullOrBlank()) {
                val ids = savedTable.split(",")
                val loadedColumns =
                    ids.mapNotNull { id ->
                        _allColumns.value.find { it.id == id }
                    }
                if (loadedColumns.isNotEmpty()) {
                    _tableVisibleColumns.value = loadedColumns
                } else {
                    _tableVisibleColumns.value = schemaDefaultCols
                }
            } else {
                _tableVisibleColumns.value = schemaDefaultCols
            }

            val savedCard = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_CARD_VISIBLE_COLUMNS))
            if (!savedCard.isNullOrBlank()) {
                val ids = savedCard.split(",")
                val loadedColumns =
                    ids.mapNotNull { id ->
                        _allColumns.value.find { it.id == id }
                    }
                if (loadedColumns.isNotEmpty()) {
                    _cardVisibleColumns.value = loadedColumns
                } else {
                    _cardVisibleColumns.value = schemaDefaultCols
                }
            } else {
                _cardVisibleColumns.value = schemaDefaultCols
            }

            if (!hasMigratedImageCol) {
                if (!_allColumns.value.contains(CatalogColumn.Image)) {
                    _allColumns.value = listOf(CatalogColumn.Image) + _allColumns.value
                } else {
                    val allList = _allColumns.value.toMutableList()
                    allList.remove(CatalogColumn.Image)
                    allList.add(0, CatalogColumn.Image)
                    _allColumns.value = allList
                }

                if (!_tableVisibleColumns.value.contains(CatalogColumn.Image)) {
                    _tableVisibleColumns.value = listOf(CatalogColumn.Image) + _tableVisibleColumns.value
                } else {
                    val tblList = _tableVisibleColumns.value.toMutableList()
                    tblList.remove(CatalogColumn.Image)
                    tblList.add(0, CatalogColumn.Image)
                    _tableVisibleColumns.value = tblList
                }

                if (!_cardVisibleColumns.value.contains(CatalogColumn.Image)) {
                    _cardVisibleColumns.value = listOf(CatalogColumn.Image) + _cardVisibleColumns.value
                } else {
                    val cardList = _cardVisibleColumns.value.toMutableList()
                    cardList.remove(CatalogColumn.Image)
                    cardList.add(0, CatalogColumn.Image)
                    _cardVisibleColumns.value = cardList
                }

                databaseSettingsRepository?.upsertSetting(getSettingKey(SETTING_ALL_COLUMNS), _allColumns.value.joinToString(",") { it.id })
                settingsRepository?.upsertSetting(
                    getSettingKey(SETTING_VISIBLE_COLUMNS),
                    _tableVisibleColumns.value.joinToString(",") { it.id },
                )
                settingsRepository?.upsertSetting(
                    getSettingKey(SETTING_CARD_VISIBLE_COLUMNS),
                    _cardVisibleColumns.value.joinToString(",") { it.id },
                )
                settingsRepository?.upsertSetting(migrationKey, "true")
            }

            val savedGeneral = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_DETAIL_GENERAL_FIELDS))
            val savedSpecifics = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_DETAIL_SPECIFICS_FIELDS))
            val savedHidden = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_DETAIL_HIDDEN_FIELDS))

            if (savedGeneral != null && savedSpecifics != null && savedHidden != null) {
                val allColumnIds = _allColumns.value.map { it.id }.toSet()
                _detailGeneralFields.value = if (savedGeneral.isBlank()) emptyList() else savedGeneral.split(",").filter { it in allColumnIds }
                _detailHiddenFields.value = if (savedHidden.isBlank()) emptyList() else savedHidden.split(",").filter { it in allColumnIds }

                val loadedSpecifics = if (savedSpecifics.isBlank()) emptyList() else savedSpecifics.split(",").filter { it in allColumnIds }
                val existingIds = _detailGeneralFields.value.toSet() + loadedSpecifics.toSet() + _detailHiddenFields.value.toSet()
                val missingIds = allColumnIds - existingIds - CatalogColumn.Image.id

                _detailSpecificsFields.value = loadedSpecifics + missingIds
            } else {
                val defaultGeneral =
                    listOf(
                        CatalogColumn.Country.id,
                        CatalogColumn.Title.id,
                        CatalogColumn.SourceRef.id,
                        CatalogColumn.DataSource.id,
                        CatalogColumn.CatalogCode.id,
                        CatalogColumn.Publisher.id,
                        CatalogColumn.Category.id,
                        CatalogColumn.Issued.id,
                        CatalogColumn.FaceValue.id,
                        CatalogColumn.Denomination.id,
                        CatalogColumn.MajorVariant.id,
                        CatalogColumn.MinorVariant.id,
                        CatalogColumn.Overprint.id,
                    )
                _detailGeneralFields.value = _allColumns.value.map { it.id }.filter { it in defaultGeneral }
                _detailHiddenFields.value = _allColumns.value.map { it.id }.filter { it.startsWith("dyn_Ord ") || it.startsWith("dyn_Zst") }
                _detailSpecificsFields.value =
                    _allColumns.value.map {
                        it.id
                    }.filter { it !in _detailGeneralFields.value && it !in _detailHiddenFields.value && it != CatalogColumn.Image.id }

                databaseSettingsRepository?.upsertSetting(
                    getSettingKey(SETTING_DETAIL_GENERAL_FIELDS),
                    _detailGeneralFields.value.joinToString(","),
                )
                databaseSettingsRepository?.upsertSetting(
                    getSettingKey(SETTING_DETAIL_SPECIFICS_FIELDS),
                    _detailSpecificsFields.value.joinToString(","),
                )
                databaseSettingsRepository?.upsertSetting(
                    getSettingKey(SETTING_DETAIL_HIDDEN_FIELDS),
                    _detailHiddenFields.value.joinToString(","),
                )
            }

            val savedAlignments = settingsRepository?.getSetting(getSettingKey(SETTING_COLUMN_ALIGNMENTS))
            if (!savedAlignments.isNullOrBlank()) {
                val map =
                    savedAlignments.split(",").mapNotNull { part ->
                        val split = part.split(":")
                        if (split.size != 2) return@mapNotNull null
                        runCatching { split[0] to ColumnAlignment.valueOf(split[1]) }.getOrNull()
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
                        if (split.size != 2) return@mapNotNull null
                        split[1].toFloatOrNull()?.let { split[0] to it }
                    }.toMap()
                _columnWeights.value = map
            } else {
                _columnWeights.value = emptyMap()
            }

            val savedTableAbbreviations = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_TABLE_COLUMN_ABBREVIATIONS))
            if (!savedTableAbbreviations.isNullOrBlank()) {
                val map =
                    savedTableAbbreviations.split(",").mapNotNull { part ->
                        val split = part.split(":")
                        if (split.size >= 2) split[0] to split.drop(1).joinToString(":") else null
                    }.toMap()
                _tableColumnAbbreviations.value = map
            } else {
                _tableColumnAbbreviations.value = emptyMap()
            }

            val savedCardAbbreviations = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_CARD_COLUMN_ABBREVIATIONS))
            if (!savedCardAbbreviations.isNullOrBlank()) {
                val map =
                    savedCardAbbreviations.split(",").mapNotNull { part ->
                        val parts = part.split(":")
                        if (parts.size == 2) parts[0] to parts[1] else null
                    }.toMap()
                _cardColumnAbbreviations.value = map
            } else {
                _cardColumnAbbreviations.value = emptyMap()
            }

            val savedDetailAbbreviations = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_DETAIL_COLUMN_ABBREVIATIONS))
            if (!savedDetailAbbreviations.isNullOrBlank()) {
                val map =
                    savedDetailAbbreviations.split(",").mapNotNull { part ->
                        val parts = part.split(":")
                        if (parts.size == 2) parts[0] to parts[1] else null
                    }.toMap()
                _detailColumnAbbreviations.value = map
            } else {
                _detailColumnAbbreviations.value = emptyMap()
            }

            val savedSpacing = settingsRepository?.getSetting(getSettingKey(SETTING_CARD_COLUMN_SPACING))
            if (savedSpacing != null && savedSpacing.isNotBlank()) {
                savedSpacing.toFloatOrNull()?.let { _cardColumnSpacing.value = it }
            } else {
                _cardColumnSpacing.value = 32f
            }

            val savedImageSpacing = settingsRepository?.getSetting(getSettingKey(SETTING_CARD_IMAGE_SPACING))
            if (savedImageSpacing != null && savedImageSpacing.isNotBlank()) {
                savedImageSpacing.toFloatOrNull()?.let { _cardImageSpacing.value = it }
            } else {
                _cardImageSpacing.value = 16f
            }

            val savedImageSize = settingsRepository?.getSetting(getSettingKey(SETTING_CARD_IMAGE_SIZE))
            if (savedImageSize != null && savedImageSize.isNotBlank()) {
                savedImageSize.toFloatOrNull()?.let { _cardImageSize.value = it }
            } else {
                _cardImageSize.value = 120f
            }

            val savedHeight = settingsRepository?.getSetting(getSettingKey(SETTING_CARD_MAX_HEIGHT))
            if (savedHeight != null && savedHeight.isNotBlank()) {
                savedHeight.toFloatOrNull()?.let { _cardMaxHeight.value = it }
            } else {
                _cardMaxHeight.value = 120f
            }

            val savedTitleFieldCount = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_CARD_TITLE_FIELDS))
            if (savedTitleFieldCount != null && savedTitleFieldCount.isNotBlank()) {
                savedTitleFieldCount.toIntOrNull()?.let { _cardTitleFieldCount.value = it }
            } else {
                _cardTitleFieldCount.value = 1
            }

            val savedTitleFontSize = settingsRepository?.getSetting(getSettingKey(SETTING_CARD_TITLE_FONT_SIZE))
            if (savedTitleFontSize != null && savedTitleFontSize.isNotBlank()) {
                savedTitleFontSize.toFloatOrNull()?.let { _cardTitleFontSize.value = it }
            } else {
                _cardTitleFontSize.value = 16f
            }

            val savedTitleSpacing = settingsRepository?.getSetting(getSettingKey(SETTING_CARD_TITLE_SPACING))
            if (savedTitleSpacing != null && savedTitleSpacing.isNotBlank()) {
                savedTitleSpacing.toFloatOrNull()?.let { _cardTitleSpacing.value = it }
            } else {
                _cardTitleSpacing.value = 8f
            }

            val savedRepeatedCols = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_CARD_REPEATED_TITLE_COLUMNS))
            if (savedRepeatedCols != null && savedRepeatedCols.isNotBlank()) {
                _cardRepeatedTitleColumnIds.value = savedRepeatedCols.split(",").filter { it.isNotBlank() }.toSet()
            } else {
                _cardRepeatedTitleColumnIds.value = emptySet()
            }

            val savedTableTitleCount = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_TABLE_TITLE_FIELDS))
            if (savedTableTitleCount != null && savedTableTitleCount.isNotBlank()) {
                savedTableTitleCount.toIntOrNull()?.let { _tableTitleFieldCount.value = it }
            } else {
                _tableTitleFieldCount.value = 0
            }

            val savedTableRepeatedCols = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_TABLE_REPEATED_TITLE_COLUMNS))
            if (savedTableRepeatedCols != null && savedTableRepeatedCols.isNotBlank()) {
                _tableRepeatedTitleColumnIds.value = savedTableRepeatedCols.split(",").filter { it.isNotBlank() }.toSet()
            } else {
                _tableRepeatedTitleColumnIds.value = emptySet()
            }

            val savedTableSpacing = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_TABLE_COLUMN_SPACING))
            if (savedTableSpacing != null && savedTableSpacing.isNotBlank()) {
                savedTableSpacing.toFloatOrNull()?.let { _tableColumnSpacing.value = it }
            } else {
                _tableColumnSpacing.value = 16f
            }

            val savedCardShowImages = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_CARD_SHOW_IMAGES))
            if (savedCardShowImages != null && savedCardShowImages.isNotBlank()) {
                _cardShowImages.value = savedCardShowImages.toBoolean()
            } else {
                _cardShowImages.value = true
            }
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            throw e
        } catch (e: Exception) {
            // Ignore
        }
    }

    /**
     * Discovers dynamic fields from the database and adds them to the available columns list.
     */
    fun discoverDynamicFields(onComplete: (total: Int, new: Int) -> Unit = { _, _ -> }) {
        repository?.let { repo ->
            viewModelScope.launch {
                _isDiscoveringFields.value = true

                var ignoredKeys = emptySet<String>()
                var schemaDynamicAliases = emptyMap<String, List<String>>()
                try {
                    val category = activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it) }
                    val schemaStr = category?.schemaDefinition ?: "[]"
                    val jsonArray = Json.parseToJsonElement(schemaStr).jsonArray
                    val fields =
                        jsonParser.decodeFromJsonElement(
                            kotlinx.serialization.builtins.ListSerializer(
                                org.edranor.timbrix.feature.catalog.domain.FieldDefinition.serializer(),
                            ),
                            jsonArray,
                        )
                    ignoredKeys = fields.filter { it.visibility.ignored }.map { it.name }.toSet() +
                        fields.flatMap { it.import_aliases ?: emptyList() }.toSet()
                    schemaDynamicAliases = fields.associate { it.name to (it.import_aliases ?: emptyList()) }
                } catch (e: Exception) {
                    // Ignore parse errors
                }

                val dynamicKeys = repo.getDistinctDetailKeys(activeCategoryId.value)
                val newDynamicColumns =
                    dynamicKeys.filter { it !in ignoredKeys }.map {
                        CatalogColumn.DynamicDetail(it, aliases = schemaDynamicAliases[it] ?: emptyList())
                    }

                val currentAll = _allColumns.value
                val updatedAll =
                    currentAll.map { existingCol ->
                        if (existingCol is CatalogColumn.DynamicDetail) {
                            newDynamicColumns.find { it.id == existingCol.id } ?: existingCol
                        } else {
                            existingCol
                        }
                    }

                val unseenDynamic = newDynamicColumns.filterNot { updatedAll.contains(it) }
                val unseenStatic =
                    (CatalogColumn.availableStaticColumns + CatalogColumn.availableInventoryColumns).filterNot {
                        updatedAll.contains(
                            it,
                        )
                    }

                if (unseenDynamic.isNotEmpty() || unseenStatic.isNotEmpty() || currentAll != updatedAll) {
                    val finalAll =
                        (updatedAll + unseenStatic + unseenDynamic)
                            .distinctBy { it.id }
                            .distinctBy { it.displayTitle }
                    _allColumns.value = finalAll

                    _tableVisibleColumns.value = _tableVisibleColumns.value.mapNotNull { col -> finalAll.find { it.id == col.id } }
                    _cardVisibleColumns.value = _cardVisibleColumns.value.mapNotNull { col -> finalAll.find { it.id == col.id } }
                }
                _isDiscoveringFields.value = false
                onComplete(dynamicKeys.size, unseenDynamic.size)
            }
        }
    }

    /**
     * Toggles between table view and card view modes.
     *
     * @param isTableView True for table view, false for card view.
     */
    fun setTableView(isTableView: Boolean) {
        _isTableView.value = isTableView
    }

    /**
     * Toggles the visibility of a specified [CatalogColumn] for the current view mode (table or card).
     * The changes are persisted to the settings repository.
     *
     * @param column The column to toggle.
     */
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

        databaseSettingsRepository?.upsertSetting(getSettingKey(settingKey), ordered.joinToString(",") { it.id })
    }

    /**
     * Reorders a column in the list of all columns and updates the visible columns accordingly.
     *
     * @param fromIndex The original index of the column.
     * @param toIndex The target index for the column.
     */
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

        databaseSettingsRepository?.upsertSetting(getSettingKey(SETTING_ALL_COLUMNS), list.joinToString(",") { it.id })
        databaseSettingsRepository?.upsertSetting(getSettingKey(settingKey), orderedVisible.joinToString(",") { it.id })
    }

    fun updateDetailFields(
        general: List<String>,
        specifics: List<String>,
        hidden: List<String>,
    ) {
        _detailGeneralFields.value = general
        _detailSpecificsFields.value = specifics
        _detailHiddenFields.value = hidden
    }

    fun saveDetailFieldsAsDefault() {
        databaseSettingsRepository?.upsertSetting(
            getSettingKey(SETTING_DETAIL_GENERAL_FIELDS),
            _detailGeneralFields.value.joinToString(","),
        )
        databaseSettingsRepository?.upsertSetting(
            getSettingKey(SETTING_DETAIL_SPECIFICS_FIELDS),
            _detailSpecificsFields.value.joinToString(","),
        )
        databaseSettingsRepository?.upsertSetting(getSettingKey(SETTING_DETAIL_HIDDEN_FIELDS), _detailHiddenFields.value.joinToString(","))

        val serialized = _detailColumnAbbreviations.value.entries.joinToString(",") { "${it.key}:${it.value}" }
        databaseSettingsRepository?.upsertSetting(getSettingKey(SETTING_DETAIL_COLUMN_ABBREVIATIONS), serialized)
    }

    /**
     * Toggles the horizontal alignment of the specified column between Left and Center.
     *
     * @param column The column to update.
     */
    fun toggleColumnAlignment(column: CatalogColumn) {
        val currentMap = _columnAlignments.value.toMutableMap()
        val currentAlignment = currentMap[column.id] ?: column.alignment
        val newAlignment =
            when (currentAlignment) {
                ColumnAlignment.Left -> ColumnAlignment.Center
                ColumnAlignment.Center -> ColumnAlignment.Right
                ColumnAlignment.Right -> ColumnAlignment.Left
            }
        currentMap[column.id] = newAlignment
        _columnAlignments.value = currentMap

        val serialized = currentMap.entries.joinToString(",") { "${it.key}:${it.value.name}" }
        settingsRepository?.upsertSetting(getSettingKey(SETTING_COLUMN_ALIGNMENTS), serialized)
    }

    /**
     * Sets a custom abbreviation for the specified column in the current layout mode.
     *
     * @param column The column to update.
     * @param abbr The new abbreviation (or empty to remove).
     */
    fun setColumnAbbreviation(
        column: CatalogColumn,
        abbr: String,
    ) {
        if (_isTableView.value) {
            val currentMap = _tableColumnAbbreviations.value.toMutableMap()
            if (abbr.isEmpty()) {
                currentMap.remove(column.id)
            } else {
                currentMap[column.id] = abbr
            }
            _tableColumnAbbreviations.value = currentMap

            val serialized = currentMap.entries.joinToString(",") { "${it.key}:${it.value}" }
            databaseSettingsRepository?.upsertSetting(getSettingKey(SETTING_TABLE_COLUMN_ABBREVIATIONS), serialized)
        } else {
            val currentMap = _cardColumnAbbreviations.value.toMutableMap()
            if (abbr.isEmpty()) {
                currentMap.remove(column.id)
            } else {
                currentMap[column.id] = abbr
            }
            _cardColumnAbbreviations.value = currentMap

            val serialized = currentMap.entries.joinToString(",") { "${it.key}:${it.value}" }
            databaseSettingsRepository?.upsertSetting(getSettingKey(SETTING_CARD_COLUMN_ABBREVIATIONS), serialized)
        }
    }

    fun setDetailColumnAbbreviation(
        columnId: String,
        abbr: String,
    ) {
        if (activeCategoryId.value == null) return
        val currentMap = _detailColumnAbbreviations.value.toMutableMap()
        if (abbr.isBlank()) {
            currentMap.remove(columnId)
        } else {
            currentMap[columnId] = abbr
        }
        _detailColumnAbbreviations.value = currentMap
    }

    /**
     * Sets the layout weight for the specified column.
     *
     * @param column The column to update.
     * @param weight The new layout weight.
     */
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

    /**
     * Sets the spacing between columns in the card view.
     *
     * @param spacing The new spacing value.
     */
    fun setCardColumnSpacing(spacing: Float) {
        _cardColumnSpacing.value = spacing
        settingsRepository?.upsertSetting(getSettingKey(SETTING_CARD_COLUMN_SPACING), spacing.toString())
    }

    /**
     * Sets the spacing between the image and the first column in the card view.
     *
     * @param spacing The new spacing value.
     */
    fun setCardImageSpacing(spacing: Float) {
        _cardImageSpacing.value = spacing
        settingsRepository?.upsertSetting(getSettingKey(SETTING_CARD_IMAGE_SPACING), spacing.toString())
    }

    /**
     * Sets the size of the image in the card view.
     *
     * @param size The new size value.
     */
    fun setCardImageSize(size: Float) {
        _cardImageSize.value = size
        settingsRepository?.upsertSetting(getSettingKey(SETTING_CARD_IMAGE_SIZE), size.toString())
    }

    /**
     * Sets the maximum height for cards in the card view.
     *
     * @param height The new maximum height.
     */
    fun setCardMaxHeight(height: Float) {
        _cardMaxHeight.value = height
        settingsRepository?.upsertSetting(getSettingKey(SETTING_CARD_MAX_HEIGHT), height.toString())
    }

    /**
     * Sets the number of fields to extract for the title area in the card view.
     *
     * @param count The new title field count.
     */
    fun setCardTitleFieldCount(count: Int) {
        _cardTitleFieldCount.value = count
        databaseSettingsRepository?.upsertSetting(getSettingKey(SETTING_CARD_TITLE_FIELDS), count.toString())
    }

    /**
     * Sets the font size of the title in the card view.
     *
     * @param size The new title font size.
     */
    fun setCardTitleFontSize(size: Float) {
        _cardTitleFontSize.value = size
        settingsRepository?.upsertSetting(getSettingKey(SETTING_CARD_TITLE_FONT_SIZE), size.toString())
    }

    /**
     * Sets the spacing between the title and the body in the card view.
     *
     * @param spacing The new title spacing.
     */
    fun setCardTitleSpacing(spacing: Float) {
        _cardTitleSpacing.value = spacing
        settingsRepository?.upsertSetting(getSettingKey(SETTING_CARD_TITLE_SPACING), spacing.toString())
    }

    /**
     * Toggles whether the title of a specific column is repeated inside the card content.
     *
     * @param column The column to toggle.
     */
    fun toggleCardRepeatedTitleColumn(column: CatalogColumn) {
        val current = _cardRepeatedTitleColumnIds.value.toMutableSet()
        if (current.contains(column.id)) {
            current.remove(column.id)
        } else {
            current.add(column.id)
        }
        _cardRepeatedTitleColumnIds.value = current
        databaseSettingsRepository?.upsertSetting(getSettingKey(SETTING_CARD_REPEATED_TITLE_COLUMNS), current.joinToString(","))
    }

    /**
     * Sets the number of fields to display in the table title.
     *
     * @param count The number of title fields.
     */
    fun setTableTitleFieldCount(count: Int) {
        _tableTitleFieldCount.value = count
        viewModelScope.launch {
            databaseSettingsRepository?.upsertSetting(getSettingKey(SETTING_TABLE_TITLE_FIELDS), count.toString())
        }
    }

    /**
     * Sets the horizontal spacing between columns in the table layout.
     *
     * @param spacing The spacing in dp.
     */
    fun setTableColumnSpacing(spacing: Float) {
        _tableColumnSpacing.value = spacing
        viewModelScope.launch {
            databaseSettingsRepository?.upsertSetting(getSettingKey(SETTING_TABLE_COLUMN_SPACING), spacing.toString())
        }
    }

    /**
     * Toggles whether images are shown in the card view.
     */
    fun toggleCardShowImages() {
        val newValue = !_cardShowImages.value
        _cardShowImages.value = newValue
        viewModelScope.launch {
            databaseSettingsRepository?.upsertSetting(getSettingKey(SETTING_CARD_SHOW_IMAGES), newValue.toString())
        }
    }

    /**
     * Toggles whether the title of a specific column is repeated inside the table content.
     *
     * @param column The column to toggle.
     */
    fun toggleTableRepeatedTitleColumn(column: CatalogColumn) {
        val current = _tableRepeatedTitleColumnIds.value.toMutableSet()
        if (current.contains(column.id)) {
            current.remove(column.id)
        } else {
            current.add(column.id)
        }
        _tableRepeatedTitleColumnIds.value = current
        databaseSettingsRepository?.upsertSetting(getSettingKey(SETTING_TABLE_REPEATED_TITLE_COLUMNS), current.joinToString(","))
    }

    /**
     * Saves the current layout (table/card columns, repeated title columns, etc.)
     * as the default schema for the active category.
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

            val schemaStr = category.schemaDefinition.takeIf { it.isNotBlank() } ?: "[]"
            val fields =
                try {
                    val jsonArray = Json.parseToJsonElement(schemaStr).jsonArray
                    jsonParser.decodeFromJsonElement(
                        kotlinx.serialization.builtins.ListSerializer(
                            org.edranor.timbrix.feature.catalog.domain.FieldDefinition.serializer(),
                        ),
                        jsonArray,
                    )
                } catch (e: Exception) {
                    emptyList()
                }

            val currentVisible = if (_isTableView.value) _tableVisibleColumns.value else _cardVisibleColumns.value
            val newFields =
                fields.map { field ->
                    val dynId = "dyn_${field.name}"
                    val inLists = currentVisible.any { it.id == dynId }
                    field.copy(
                        visibility = field.visibility.copy(in_inventory = inLists),
                    )
                }

            categoriesRepository.updateCategory(
                id = category.id,
                name = category.name,
                schemaDefinition =
                    kotlinx.serialization.json.Json.encodeToString(
                        kotlinx.serialization.builtins.ListSerializer(
                            org.edranor.timbrix.feature.catalog.domain.FieldDefinition.serializer(),
                        ),
                        newFields,
                    ),
                defaultCatalogId = category.defaultCatalogId,
            )

            withContext(Dispatchers.Main) {
                onSuccess()
            }
        }
    }
}
