/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.ui.components.table

import kotlinx.serialization.json.Json
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.data.repository.SettingsRepository

class LayoutSettingsManager(
    private val settingsRepository: SettingsRepository?,
    private val databaseSettingsRepository: DatabaseSettingsRepository?,
) {
    private val jsonParser = Json { ignoreUnknownKeys = true }

    companion object {
        const val SETTING_ALL_COLUMNS = "inv_all_columns"
        const val SETTING_VISIBLE_COLUMNS = "inv_visible_columns"
        const val SETTING_CARD_VISIBLE_COLUMNS = "inv_card_visible_columns"
        const val SETTING_COLUMN_ALIGNMENTS = "inv_column_alignments"
        const val SETTING_COLUMN_WEIGHTS = "inv_column_weights"
        const val SETTING_TABLE_COLUMN_ABBREVIATIONS = "inv_table_column_abbreviations"
        const val SETTING_CARD_COLUMN_ABBREVIATIONS = "inv_card_column_abbreviations"
        const val SETTING_DETAIL_COLUMN_ABBREVIATIONS = "inv_detail_column_abbreviations"
        const val SETTING_CARD_COLUMN_SPACING = "inv_card_column_spacing"
        const val SETTING_CARD_MAX_HEIGHT = "inv_card_max_height"
        const val SETTING_CARD_TITLE_FIELDS = "inv_card_title_fields"
        const val SETTING_CARD_REPEATED_TITLE_COLUMNS = "inv_card_repeated_title_cols"
        const val SETTING_TABLE_TITLE_FIELDS = "inv_table_title_fields"
        const val SETTING_TABLE_REPEATED_TITLE_COLUMNS = "inv_table_repeated_title_cols"
        const val SETTING_TABLE_COLUMN_SPACING = "inv_table_column_spacing"
        const val SETTING_SHOW_UNMAPPED_FIELDS = "inv_show_unmapped_fields"
        const val SETTING_CARD_SHOW_IMAGES = "inv_card_show_images"
        const val SETTING_CARD_IMAGE_SPACING = "inv_card_image_spacing"
        const val SETTING_CARD_IMAGE_SIZE = "inv_card_image_size"
        const val SETTING_CARD_TITLE_FONT_SIZE = "inv_card_title_font_size"
        const val SETTING_CARD_TITLE_SPACING = "inv_card_title_spacing"
        const val SETTING_DETAIL_GENERAL_FIELDS = "inv_detail_general_fields"
        const val SETTING_DETAIL_SPECIFICS_FIELDS = "inv_detail_specifics_fields"
        const val SETTING_DETAIL_HIDDEN_FIELDS = "inv_detail_hidden_fields"
        const val SETTING_GALLERY_ITEM_SIZE = "inv_gallery_item_size"
        const val SETTING_GALLERY_CAPTION_FIELD = "inv_gallery_caption_field"
        const val SETTING_GALLERY_CAPTION_FIELD2 = "inv_gallery_caption_field2"
        const val SETTING_GALLERY_FORCE_SQUARE_ASPECT = "inv_gallery_force_square_aspect"
        const val SETTING_GALLERY_SHOW_IMAGES = "inv_gallery_show_images"
    }

    private fun getSettingKey(
        baseKey: String,
        categoryId: String?,
    ): String {
        return if (categoryId != null) "${baseKey}_$categoryId" else baseKey
    }

    fun loadAllColumns(
        categoryId: String?,
        schemaDynamicAliases: Map<String, List<String>>,
        schemaAvailableCols: List<TableColumn>,
    ): List<TableColumn> {
        val allSaved = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_ALL_COLUMNS, categoryId))
        return if (!allSaved.isNullOrBlank()) {
            val ids = allSaved.split(",")
            val loadedAll =
                ids.mapNotNull { id ->
                    (TableColumn.availableStaticColumns + TableColumn.availableInventoryColumns).find { it.id == id }
                        ?: if (id.startsWith("dyn_")) {
                            val key = id.removePrefix("dyn_")
                            TableColumn.DynamicDetail(key, aliases = schemaDynamicAliases[key] ?: emptyList())
                        } else {
                            null
                        }
                }.filter { col ->
                    col !is TableColumn.DynamicDetail || schemaAvailableCols.contains(col)
                }.distinctBy { it.id }.distinctBy { it.displayTitle }

            val missing = schemaAvailableCols - loadedAll.toSet()
            loadedAll + missing.filter { missingCol -> loadedAll.none { it.displayTitle == missingCol.displayTitle } }
        } else {
            schemaAvailableCols.distinctBy { it.displayTitle }
        }
    }

    fun saveAllColumns(
        categoryId: String?,
        columns: List<TableColumn>,
    ) {
        databaseSettingsRepository?.upsertSetting(getSettingKey(SETTING_ALL_COLUMNS, categoryId), columns.joinToString(",") { it.id })
    }

    fun loadVisibleColumns(
        categoryId: String?,
        allColumns: List<TableColumn>,
        schemaDefaultCols: List<TableColumn>,
        isTable: Boolean,
    ): List<TableColumn> {
        val key = if (isTable) SETTING_VISIBLE_COLUMNS else SETTING_CARD_VISIBLE_COLUMNS
        val saved = databaseSettingsRepository?.getSetting(getSettingKey(key, categoryId))
        return if (!saved.isNullOrBlank()) {
            val ids = saved.split(",")
            val loaded = ids.mapNotNull { id -> allColumns.find { it.id == id } }
            if (loaded.isNotEmpty()) loaded else schemaDefaultCols
        } else {
            schemaDefaultCols
        }
    }

    fun saveVisibleColumns(
        categoryId: String?,
        columns: List<TableColumn>,
        isTable: Boolean,
    ) {
        val key = if (isTable) SETTING_VISIBLE_COLUMNS else SETTING_CARD_VISIBLE_COLUMNS
        databaseSettingsRepository?.upsertSetting(getSettingKey(key, categoryId), columns.joinToString(",") { it.id })
    }

    fun resetCategoryColumns(categoryId: String?) {
        databaseSettingsRepository?.deleteSetting(getSettingKey(SETTING_VISIBLE_COLUMNS, categoryId))
        databaseSettingsRepository?.deleteSetting(getSettingKey(SETTING_CARD_VISIBLE_COLUMNS, categoryId))

        // Reset Card Settings
        settingsRepository?.removeSetting(getSettingKey(SETTING_CARD_COLUMN_SPACING, categoryId))
        settingsRepository?.removeSetting(getSettingKey(SETTING_CARD_IMAGE_SPACING, categoryId))
        settingsRepository?.removeSetting(getSettingKey(SETTING_CARD_IMAGE_SIZE, categoryId))
        settingsRepository?.removeSetting(getSettingKey(SETTING_CARD_MAX_HEIGHT, categoryId))
        databaseSettingsRepository?.deleteSetting(getSettingKey(SETTING_CARD_TITLE_FIELDS, categoryId))
        settingsRepository?.removeSetting(getSettingKey(SETTING_CARD_TITLE_FONT_SIZE, categoryId))
        settingsRepository?.removeSetting(getSettingKey(SETTING_CARD_TITLE_SPACING, categoryId))
        databaseSettingsRepository?.deleteSetting(getSettingKey(SETTING_CARD_SHOW_IMAGES, categoryId))
        databaseSettingsRepository?.deleteSetting(getSettingKey(SETTING_CARD_REPEATED_TITLE_COLUMNS, categoryId))
        databaseSettingsRepository?.deleteSetting(getSettingKey(SETTING_CARD_COLUMN_ABBREVIATIONS, categoryId))

        // Reset Table Settings
        databaseSettingsRepository?.deleteSetting(getSettingKey(SETTING_TABLE_TITLE_FIELDS, categoryId))
        databaseSettingsRepository?.deleteSetting(getSettingKey(SETTING_TABLE_COLUMN_SPACING, categoryId))
        databaseSettingsRepository?.deleteSetting(getSettingKey(SETTING_TABLE_REPEATED_TITLE_COLUMNS, categoryId))
        databaseSettingsRepository?.deleteSetting(getSettingKey(SETTING_TABLE_COLUMN_ABBREVIATIONS, categoryId))

        // Reset Gallery Settings
        databaseSettingsRepository?.deleteSetting(getSettingKey(SETTING_GALLERY_ITEM_SIZE, categoryId))
        databaseSettingsRepository?.deleteSetting(getSettingKey(SETTING_GALLERY_CAPTION_FIELD, categoryId))
        databaseSettingsRepository?.deleteSetting(getSettingKey(SETTING_GALLERY_CAPTION_FIELD2, categoryId))
        databaseSettingsRepository?.deleteSetting(getSettingKey(SETTING_GALLERY_FORCE_SQUARE_ASPECT, categoryId))
        databaseSettingsRepository?.deleteSetting(getSettingKey(SETTING_GALLERY_SHOW_IMAGES, categoryId))

        // Reset Detail Settings
        databaseSettingsRepository?.deleteSetting(getSettingKey(SETTING_DETAIL_COLUMN_ABBREVIATIONS, categoryId))
        databaseSettingsRepository?.deleteSetting(getSettingKey(SETTING_DETAIL_GENERAL_FIELDS, categoryId))
        databaseSettingsRepository?.deleteSetting(getSettingKey(SETTING_DETAIL_SPECIFICS_FIELDS, categoryId))
        databaseSettingsRepository?.deleteSetting(getSettingKey(SETTING_DETAIL_HIDDEN_FIELDS, categoryId))

        // Reset Columns Properties
        settingsRepository?.removeSetting(getSettingKey(SETTING_COLUMN_WEIGHTS, categoryId))
        settingsRepository?.removeSetting(getSettingKey(SETTING_COLUMN_ALIGNMENTS, categoryId))
    }

    fun loadCardSettings(
        categoryId: String?,
        allColumns: List<TableColumn>,
        schemaDefaultCols: List<TableColumn>,
    ): CardLayoutSettings {
        val visibleColumns = loadVisibleColumns(categoryId, allColumns, schemaDefaultCols, isTable = false)
        val spacing = settingsRepository?.getSetting(getSettingKey(SETTING_CARD_COLUMN_SPACING, categoryId))?.toFloatOrNull() ?: 32f
        val imageSpacing = settingsRepository?.getSetting(getSettingKey(SETTING_CARD_IMAGE_SPACING, categoryId))?.toFloatOrNull() ?: 16f
        val imageSize = settingsRepository?.getSetting(getSettingKey(SETTING_CARD_IMAGE_SIZE, categoryId))?.toFloatOrNull() ?: 120f
        val maxHeight = settingsRepository?.getSetting(getSettingKey(SETTING_CARD_MAX_HEIGHT, categoryId))?.toFloatOrNull() ?: 120f
        val titleFieldCount = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_CARD_TITLE_FIELDS, categoryId))?.toIntOrNull() ?: 1
        val titleFontSize = settingsRepository?.getSetting(getSettingKey(SETTING_CARD_TITLE_FONT_SIZE, categoryId))?.toFloatOrNull() ?: 16f
        val titleSpacing = settingsRepository?.getSetting(getSettingKey(SETTING_CARD_TITLE_SPACING, categoryId))?.toFloatOrNull() ?: 8f

        val showImagesSaved = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_CARD_SHOW_IMAGES, categoryId))
        val showImages = if (!showImagesSaved.isNullOrBlank()) showImagesSaved.toBoolean() else true

        val repeatedCols = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_CARD_REPEATED_TITLE_COLUMNS, categoryId))
        val repeatedSet = if (!repeatedCols.isNullOrBlank()) repeatedCols.split(",").filter { it.isNotBlank() }.toSet() else emptySet()

        val abbrSaved = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_CARD_COLUMN_ABBREVIATIONS, categoryId))
        val abbrMap =
            if (!abbrSaved.isNullOrBlank()) {
                abbrSaved.split(",").mapNotNull { part ->
                    val parts = part.split(":")
                    if (parts.size == 2) parts[0] to parts[1] else null
                }.toMap()
            } else {
                emptyMap()
            }

        return CardLayoutSettings(visibleColumns, spacing, imageSpacing, imageSize, maxHeight, titleFieldCount, titleFontSize, titleSpacing, showImages, repeatedSet, abbrMap)
    }

    fun loadTableSettings(
        categoryId: String?,
        allColumns: List<TableColumn>,
        schemaDefaultCols: List<TableColumn>,
    ): TableLayoutSettings {
        val visibleColumns = loadVisibleColumns(categoryId, allColumns, schemaDefaultCols, isTable = true)
        val titleFieldCount = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_TABLE_TITLE_FIELDS, categoryId))?.toIntOrNull() ?: 0
        val columnSpacing = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_TABLE_COLUMN_SPACING, categoryId))?.toFloatOrNull() ?: 16f

        val repeatedCols = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_TABLE_REPEATED_TITLE_COLUMNS, categoryId))
        val repeatedSet = if (!repeatedCols.isNullOrBlank()) repeatedCols.split(",").filter { it.isNotBlank() }.toSet() else emptySet()

        val abbrSaved = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_TABLE_COLUMN_ABBREVIATIONS, categoryId))
        val abbrMap =
            if (!abbrSaved.isNullOrBlank()) {
                abbrSaved.split(",").mapNotNull { part ->
                    val parts = part.split(":")
                    if (parts.size >= 2) parts[0] to parts.drop(1).joinToString(":") else null
                }.toMap()
            } else {
                emptyMap()
            }

        return TableLayoutSettings(visibleColumns, columnSpacing, titleFieldCount, repeatedSet, abbrMap)
    }

    fun loadGallerySettings(categoryId: String?): GalleryLayoutSettings {
        val sizeStr = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_GALLERY_ITEM_SIZE, categoryId))
        val cap1 = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_GALLERY_CAPTION_FIELD, categoryId))
        val cap2 = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_GALLERY_CAPTION_FIELD2, categoryId))
        val sqStr = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_GALLERY_FORCE_SQUARE_ASPECT, categoryId))
        val showImgStr = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_GALLERY_SHOW_IMAGES, categoryId))
        return GalleryLayoutSettings(
            itemSize = sizeStr?.toFloatOrNull() ?: 120f,
            captionFieldId =
                if (cap1 == null) {
                    TableColumn.CatalogCode.id
                } else if (cap1.isBlank()) {
                    null
                } else {
                    cap1
                },
            captionFieldId2 = if (cap2.isNullOrBlank()) null else cap2,
            forceSquareAspect = sqStr?.toBooleanStrictOrNull() ?: false,
            showImages = showImgStr?.toBooleanStrictOrNull() ?: true,
        )
    }

    fun loadDetailSettings(
        categoryId: String?,
        allColumns: List<TableColumn>,
    ): DetailLayoutSettings {
        val savedGeneral = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_DETAIL_GENERAL_FIELDS, categoryId))
        val savedSpecifics = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_DETAIL_SPECIFICS_FIELDS, categoryId))
        val savedHidden = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_DETAIL_HIDDEN_FIELDS, categoryId))

        var generalList = emptyList<String>()
        var specificsList = emptyList<String>()
        var hiddenList = emptyList<String>()

        val allColumnIds = allColumns.map { it.id }.toSet()

        if (savedGeneral != null && savedSpecifics != null && savedHidden != null) {
            generalList = if (savedGeneral.isBlank()) emptyList() else savedGeneral.split(",").filter { it in allColumnIds }
            hiddenList = if (savedHidden.isBlank()) emptyList() else savedHidden.split(",").filter { it in allColumnIds }

            val loadedSpecifics = if (savedSpecifics.isBlank()) emptyList() else savedSpecifics.split(",").filter { it in allColumnIds }
            val existingIds = generalList.toSet() + loadedSpecifics.toSet() + hiddenList.toSet()
            val missingIds = allColumnIds - existingIds - TableColumn.Image.id

            specificsList = loadedSpecifics + missingIds
        } else {
            val defaultGeneral =
                listOf(
                    TableColumn.Country.id, TableColumn.Title.id, TableColumn.SourceRef.id,
                    TableColumn.DataSource.id, TableColumn.CatalogCode.id, TableColumn.Publisher.id,
                    TableColumn.Category.id, TableColumn.Issued.id, TableColumn.FaceValue.id,
                    TableColumn.Denomination.id, TableColumn.MajorVariant.id, TableColumn.MinorVariant.id,
                    TableColumn.Overprint.id,
                )
            generalList = allColumns.map { it.id }.filter { it in defaultGeneral }
            hiddenList = allColumns.map { it.id }.filter { it.startsWith("dyn_Ord ") || it.startsWith("dyn_Zst") }
            specificsList = allColumns.map { it.id }.filter { it !in generalList && it !in hiddenList && it != TableColumn.Image.id }
        }

        val abbrSaved = databaseSettingsRepository?.getSetting(getSettingKey(SETTING_DETAIL_COLUMN_ABBREVIATIONS, categoryId))
        val abbrMap =
            if (!abbrSaved.isNullOrBlank()) {
                abbrSaved.split(",").mapNotNull { part ->
                    val parts = part.split(":")
                    if (parts.size == 2) parts[0] to parts[1] else null
                }.toMap()
            } else {
                emptyMap()
            }

        return DetailLayoutSettings(generalList, specificsList, hiddenList, abbrMap)
    }

    fun loadAlignments(categoryId: String?): Map<String, ColumnAlignment> {
        val saved = settingsRepository?.getSetting(getSettingKey(SETTING_COLUMN_ALIGNMENTS, categoryId))
        return if (!saved.isNullOrBlank()) {
            saved.split(",").mapNotNull { part ->
                val split = part.split(":")
                if (split.size != 2) return@mapNotNull null
                runCatching { split[0] to ColumnAlignment.valueOf(split[1]) }.getOrNull()
            }.toMap()
        } else {
            emptyMap()
        }
    }

    fun loadWeights(categoryId: String?): Map<String, Float> {
        val saved = settingsRepository?.getSetting(getSettingKey(SETTING_COLUMN_WEIGHTS, categoryId))
        return if (!saved.isNullOrBlank()) {
            saved.split(",").mapNotNull { part ->
                val split = part.split(":")
                if (split.size != 2) return@mapNotNull null
                split[1].toFloatOrNull()?.let { split[0] to it }
            }.toMap()
        } else {
            emptyMap()
        }
    }

    // Save functions
    fun saveSetting(
        categoryId: String?,
        key: String,
        value: String,
        useDatabaseSettings: Boolean = true,
    ) {
        if (useDatabaseSettings) {
            databaseSettingsRepository?.upsertSetting(getSettingKey(key, categoryId), value)
        } else {
            settingsRepository?.upsertSetting(getSettingKey(key, categoryId), value)
        }
    }
}
