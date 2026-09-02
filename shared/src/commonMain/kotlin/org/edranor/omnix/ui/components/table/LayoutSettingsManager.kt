package org.edranor.omnix.ui.components.table

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.LayoutBlueprint
import org.edranor.omnix.feature.catalog.domain.LayoutDefaultsManager
import org.edranor.omnix.feature.catalog.domain.LayoutField
import org.edranor.omnix.feature.catalog.domain.LayoutScope

private fun mergeWithAllColumns(
    layoutFields: List<LayoutField>,
    allColumns: List<TableColumn>,
): List<LayoutField> {
    val existingIds = layoutFields.map { it.fieldId }.toSet()
    val isAutoDiscover = layoutFields.isEmpty()
    val defaultIds = TableColumn.defaultColumns.map { it.id }.toSet()
    val missing =
        allColumns.filter { !existingIds.contains(it.id) }.map {
            val isVisible = if (isAutoDiscover) defaultIds.contains(it.id) else false
            LayoutField(fieldId = it.id, visible = isVisible)
        }
    return layoutFields + missing
}

class LayoutSettingsManager(
    private val settingsRepository: SettingsRepository?,
    private val databaseSettingsRepository: DatabaseSettingsRepository?,
) {
    private val defaultsManager = LayoutDefaultsManager()
    private val json = Json { ignoreUnknownKeys = true }

    private fun resolveColumn(
        id: String,
        allColMap: Map<String, TableColumn>,
    ): TableColumn? {
        if (allColMap.containsKey(id)) return allColMap[id]

        // Migration logic: Fallback layouts use fix_ prefix for fields that might be dyn_ now
        if (id.startsWith("fix_")) {
            val baseName = id.removePrefix("fix_")
            val dynId = "dyn_$baseName"
            if (allColMap.containsKey(dynId)) return allColMap[dynId]

            // Special mappings for old static names
            when (baseName.lowercase()) {
                "image", "image_gallery" -> return allColMap["fix_Images"]
                "catalog", "catalog_code" -> return allColMap["fix_Catalog Ref"] ?: allColMap["dyn_Catalog Ref"]
                "title" -> return allColMap["fix_Title"]
                "issued", "issue_date" -> return allColMap["fix_Issue Date"]
                "issue_year" -> return allColMap["fix_Issue Year"]
                "country" -> return allColMap["fix_Country"]
            }
        }
        return null
    }

    private fun mergeWithAllColumns(
        layoutFields: List<LayoutField>,
        allColumns: List<TableColumn>,
    ): List<LayoutField> {
        val allColMap = allColumns.associateBy { it.id }

        val resolvedLayoutFields =
            layoutFields.mapNotNull { field ->
                val resolvedCol = resolveColumn(field.fieldId, allColMap)
                if (resolvedCol != null) {
                    field.copy(fieldId = resolvedCol.id)
                } else {
                    null
                }
            }.distinctBy { it.fieldId }

        val existingIds = resolvedLayoutFields.map { it.fieldId }.toSet()
        val isAutoDiscover = layoutFields.isEmpty()
        val defaultIds = TableColumn.defaultColumns.map { it.id }.toSet()
        val missing =
            allColumns.filter { !existingIds.contains(it.id) }.map {
                val isVisible = if (isAutoDiscover) defaultIds.contains(it.id) else false
                LayoutField(fieldId = it.id, visible = isVisible)
            }
        return resolvedLayoutFields + missing
    }

    fun getSettingKey(
        scope: LayoutScope,
        categoryId: String?,
    ): String {
        return "layout_${scope.name.lowercase()}_${categoryId ?: "default"}"
    }

    fun loadLayout(
        categoryId: String?,
        scope: LayoutScope,
        categoryCode: String? = null,
    ): LayoutBlueprint {
        val key = getSettingKey(scope, categoryId)
        val savedJson = databaseSettingsRepository?.getSetting(key)

        if (!savedJson.isNullOrBlank()) {
            try {
                return json.decodeFromString<LayoutBlueprint>(savedJson)
            } catch (e: Exception) {
                // Fallback to default
            }
        }

        // Load from defaults
        val defaultLayouts = defaultsManager.getFactoryLayouts(categoryCode ?: "Stamps")
        return defaultLayouts.layouts.firstOrNull { it.scope == scope }
            ?: LayoutBlueprint(categoryId ?: "default", scope, emptyList())
    }

    fun saveLayout(layout: LayoutBlueprint) {
        val key = getSettingKey(layout.scope, layout.categoryId)
        val jsonString = json.encodeToString(layout)
        databaseSettingsRepository?.upsertSetting(key, jsonString)
    }

    fun resetLayout(
        categoryId: String?,
        scope: LayoutScope,
    ) {
        val key = getSettingKey(scope, categoryId)
        databaseSettingsRepository?.deleteSetting(key)
    }

    fun resetAllLayouts(categoryId: String?) {
        LayoutScope.entries.forEach { scope ->
            resetLayout(categoryId, scope)
        }
    }

    fun updateLayoutProperty(
        categoryId: String?,
        scope: LayoutScope,
        propertyKey: String,
        value: String?,
        categoryCode: String? = null,
    ) {
        val layout = loadLayout(categoryId, scope, categoryCode)
        val newProps = layout.properties.toMutableMap()
        if (value == null) {
            newProps.remove(propertyKey)
        } else {
            newProps[propertyKey] = value
        }
        saveLayout(layout.copy(categoryId = categoryId ?: "default", properties = newProps))
    }

    fun removeLayoutProperty(
        categoryId: String?,
        scope: LayoutScope,
        propertyKey: String,
        categoryCode: String? = null,
    ) {
        val layout = loadLayout(categoryId, scope, categoryCode)
        val newProps = layout.properties.toMutableMap()
        newProps.remove(propertyKey)
        saveLayout(layout.copy(categoryId = categoryId ?: "default", properties = newProps))
    }

    fun updateFieldVisibility(
        categoryId: String?,
        scope: LayoutScope,
        fieldId: String,
        visible: Boolean,
        categoryCode: String? = null,
    ) {
        val layout = loadLayout(categoryId, scope, categoryCode)
        val fields = layout.template.toMutableList()
        val index = fields.indexOfFirst { it.fieldId == fieldId }
        if (index != -1) {
            fields[index] = fields[index].copy(visible = visible)
        } else {
            fields.add(LayoutField(fieldId = fieldId, visible = visible))
        }
        saveLayout(layout.copy(categoryId = categoryId ?: "default", template = fields))
    }

    fun updateFieldAlignment(
        categoryId: String?,
        scope: LayoutScope,
        fieldId: String,
        alignment: String,
        categoryCode: String? = null,
    ) {
        val layout = loadLayout(categoryId, scope, categoryCode)
        val fields = layout.template.toMutableList()
        val index = fields.indexOfFirst { it.fieldId == fieldId }
        if (index != -1) {
            fields[index] = fields[index].copy(alignment = alignment)
        } else {
            fields.add(LayoutField(fieldId = fieldId, alignment = alignment))
        }
        saveLayout(layout.copy(categoryId = categoryId ?: "default", template = fields))
    }

    fun updateFieldWeight(
        categoryId: String?,
        scope: LayoutScope,
        fieldId: String,
        weight: Float,
        categoryCode: String? = null,
    ) {
        val layout = loadLayout(categoryId, scope, categoryCode)
        val fields = layout.template.toMutableList()
        val index = fields.indexOfFirst { it.fieldId == fieldId }
        if (index != -1) {
            fields[index] = fields[index].copy(weight = weight)
        } else {
            fields.add(LayoutField(fieldId = fieldId, weight = weight))
        }
        saveLayout(layout.copy(categoryId = categoryId ?: "default", template = fields))
    }

    // --- Legacy UI Model Support ---

    fun loadTableSettings(
        categoryId: String?,
        scope: LayoutScope,
        allColumns: List<TableColumn>,
        categoryCode: String? = null,
    ): TableLayoutSettings {
        val layout = loadLayout(categoryId, scope, categoryCode)
        val mergedFields = mergeWithAllColumns(layout.template, allColumns)
        val visibleIds = mergedFields.filter { it.visible }.map { it.fieldId }
        val allColMap = allColumns.associateBy { it.id }
        val visibleColumns = visibleIds.mapNotNull { allColMap[it] }

        return TableLayoutSettings(
            visibleColumns = visibleColumns,
            columnSpacing = layout.properties["columnSpacing"]?.toFloatOrNull() ?: 16f,
            titleFieldCount = layout.properties["titleFieldCount"]?.toIntOrNull() ?: 0,
            repeatedTitleColumnIds =
                layout.properties["repeatedTitleColumnIds"]?.split(",")
                    ?.filter { it.isNotBlank() }?.toSet() ?: emptySet(),
            abbreviations = loadAbbreviations(layout),
            imageBackground = layout.properties["imageBackground"],
        )
    }

    fun loadCardSettings(
        categoryId: String?,
        scope: LayoutScope,
        allColumns: List<TableColumn>,
        categoryCode: String? = null,
    ): CardLayoutSettings {
        val layout = loadLayout(categoryId, scope, categoryCode)
        val mergedFields = mergeWithAllColumns(layout.template, allColumns)
        val visibleIds = mergedFields.filter { it.visible }.map { it.fieldId }
        val allColMap = allColumns.associateBy { it.id }
        val visibleColumns = visibleIds.mapNotNull { allColMap[it] }

        return CardLayoutSettings(
            visibleColumns = visibleColumns,
            columnSpacing = layout.properties["columnSpacing"]?.toFloatOrNull() ?: 32f,
            imageSpacing = layout.properties["imageSpacing"]?.toFloatOrNull() ?: 16f,
            imageSize = layout.properties["imageSize"]?.toFloatOrNull() ?: 120f,
            maxHeight = layout.properties["maxHeight"]?.toFloatOrNull() ?: 120f,
            titleFieldCount = layout.properties["titleFieldCount"]?.toIntOrNull() ?: 1,
            titleFontSize = layout.properties["titleFontSize"]?.toFloatOrNull() ?: 16f,
            titleSpacing = layout.properties["titleSpacing"]?.toFloatOrNull() ?: 8f,
            showImages = layout.properties["showImages"]?.toBooleanStrictOrNull() ?: true,
            repeatedTitleColumnIds =
                layout.properties["repeatedTitleColumnIds"]?.split(",")
                    ?.filter { it.isNotBlank() }?.toSet() ?: emptySet(),
            abbreviations = loadAbbreviations(layout),
            imageBackground = layout.properties["imageBackground"],
        )
    }

    fun loadGallerySettings(
        categoryId: String?,
        scope: LayoutScope,
        categoryCode: String? = null,
    ): GalleryLayoutSettings {
        val layout = loadLayout(categoryId, scope, categoryCode)

        return GalleryLayoutSettings(
            itemSize = layout.properties["itemSize"]?.toFloatOrNull() ?: 120f,
            captionFieldId = layout.properties["captionFieldId"],
            captionFieldId2 = layout.properties["captionFieldId2"],
            forceSquareAspect = layout.properties["forceSquareAspect"]?.toBooleanStrictOrNull() ?: false,
            showImages = layout.properties["showImages"]?.toBooleanStrictOrNull() ?: true,
            imageBackground = layout.properties["imageBackground"],
        )
    }

    fun loadDetailSettings(
        categoryId: String?,
        scope: LayoutScope,
        allColumns: List<TableColumn>,
        categoryCode: String? = null,
    ): DetailLayoutSettings {
        val layout = loadLayout(categoryId, scope, categoryCode)
        val layoutElementsJson = layout.properties["layoutElements"]
        val layoutElements =
            if (layoutElementsJson != null && layoutElementsJson.startsWith("[")) {
                try {
                    this.json.decodeFromString<List<LayoutNode>>(layoutElementsJson)
                } catch (e: Exception) {
                    // Migration path: Try parsing as old List<String>
                    try {
                        val stringList = this.json.decodeFromString<List<String>>(layoutElementsJson)
                        stringList.map { str ->
                            when {
                                str.startsWith(
                                    "__section:",
                                ) ->
                                    SectionNode(
                                        id = org.edranor.omnix.core.utils.generateUuidString(),
                                        name = str.removePrefix("__section:"),
                                    )
                                str.startsWith("__spacer:") -> SpacerNode(id = org.edranor.omnix.core.utils.generateUuidString())
                                str.startsWith("__image:") -> ImageNode(id = org.edranor.omnix.core.utils.generateUuidString())
                                else -> FieldNode(id = str)
                            }
                        }
                    } catch (e2: Exception) {
                        println("Failed to decode layoutElements: ${e.message}")
                        emptyList()
                    }
                }
            } else {
                emptyList()
            }

        
        // Migrate legacy IDs in layoutElements
        val migratedLayoutElements = layoutElements.map { node ->
            if (node is FieldNode && node.id.startsWith("fix_")) {
                val baseName = node.id.removePrefix("fix_")
                val newBaseName = when (baseName.lowercase()) {
                    "image", "image_gallery" -> "Images"
                    "catalog", "catalog_code" -> "Catalog Ref"
                    "title" -> "Title"
                    "issued", "issue_date" -> "Issue Date"
                    "issue_year" -> "Issue Year"
                    "country" -> "Country"
                    "face_value" -> "Face Value"
                    "denomination" -> "Denomination"
                    "source_ref", "source_id" -> "Source ID"
                    "data_source" -> "Data Source"
                    "publisher" -> "Publisher"
                    "category" -> "Category"
                    else -> baseName
                }
                node.copy(id = "fix_$newBaseName")
            } else {
                node
            }
        }

        return DetailLayoutSettings(
            layoutElements = migratedLayoutElements,
            abbreviations = loadAbbreviations(layout),
            variantHeadingExpression = layout.properties["variantHeadingExpression"],
            variantSubHeadingExpression = layout.properties["variantSubHeadingExpression"],
            showVariantDescription = layout.properties["showVariantDescription"]?.toBooleanStrictOrNull() ?: true,
            imageBackground = layout.properties["imageBackground"],
        )
    }

    fun saveDetailSettings(
        categoryId: String?,
        scope: LayoutScope,
        settings: DetailLayoutSettings,
        categoryCode: String? = null,
    ) {
        val layout = loadLayout(categoryId, scope, categoryCode)
        val props = layout.properties.toMutableMap()
        props["layoutElements"] = this.json.encodeToString(settings.layoutElements)
        if (settings.variantHeadingExpression != null) {
            props["variantHeadingExpression"] = settings.variantHeadingExpression
        } else {
            props.remove("variantHeadingExpression")
        }
        if (settings.variantSubHeadingExpression != null) {
            props["variantSubHeadingExpression"] = settings.variantSubHeadingExpression
        } else {
            props.remove("variantSubHeadingExpression")
        }
        if (settings.imageBackground != null) {
            props["imageBackground"] = settings.imageBackground
        } else {
            props.remove("imageBackground")
        }
        props["showVariantDescription"] = settings.showVariantDescription.toString()
        saveLayout(layout.copy(categoryId = categoryId ?: "default", properties = props))
    }

    fun loadEditSettings(
        categoryId: String?,
        scope: LayoutScope,
        allColumns: List<TableColumn>,
        categoryCode: String? = null,
    ): EditLayoutSettings {
        val layout = loadLayout(categoryId, scope, categoryCode)
        val mergedFields = mergeWithAllColumns(layout.template, allColumns)
        val visibleFields = mergedFields.filter { it.visible }.map { org.edranor.omnix.ui.components.table.FieldNode(id = it.fieldId) }
        return EditLayoutSettings(visibleFields)
    }

    fun saveEditSettings(
        categoryId: String?,
        scope: LayoutScope,
        layoutElements: List<LayoutNode>,
        categoryCode: String? = null,
    ) {
        val layout = loadLayout(categoryId, scope, categoryCode)
        val allFields = layout.template.associateBy { it.fieldId }.toMutableMap()

        // Mark everything invisible first
        allFields.values.forEach {
            allFields[it.fieldId] = it.copy(visible = false)
        }

        // Create or update visible fields in order
        val newFieldsList =
            layoutElements.map { node ->
                allFields[node.id]?.copy(visible = true)
                    ?: org.edranor.omnix.feature.catalog.domain.LayoutField(node.id, true)
            }.toMutableList()

        // Append remaining invisible fields
        newFieldsList.addAll(allFields.values.filter { !it.visible })

        saveLayout(layout.copy(categoryId = categoryId ?: "default", template = newFieldsList))
    }

    private fun loadAbbreviations(layout: LayoutBlueprint): Map<String, String> {
        val abbrevStr = layout.properties["abbreviations"]
        if (abbrevStr.isNullOrBlank()) return emptyMap()
        return abbrevStr.split(",").mapNotNull {
            val parts = it.split(":", limit = 2)
            if (parts.size == 2) parts[0] to parts[1] else null
        }.toMap()
    }

    fun loadLayoutMode(categoryId: String?): LayoutMode {
        val saved = settingsRepository?.getSetting("sys_layout_mode_${categoryId ?: "default"}")
        return if (!saved.isNullOrBlank()) {
            runCatching { LayoutMode.valueOf(saved) }.getOrDefault(LayoutMode.TABLE)
        } else {
            LayoutMode.TABLE
        }
    }

    fun saveLayoutMode(
        categoryId: String?,
        mode: LayoutMode,
    ) {
        settingsRepository?.upsertSetting("sys_layout_mode_${categoryId ?: "default"}", mode.name)
    }

    fun loadAlignments(
        categoryId: String?,
        scope: LayoutScope,
        categoryCode: String? = null,
    ): Map<String, ColumnAlignment> {
        val layout = loadLayout(categoryId, scope, categoryCode)
        return layout.template.associate {
            it.fieldId to
                runCatching {
                    ColumnAlignment.valueOf(
                        it.alignment.replaceFirstChar {
                            if (it.isLowerCase()) it.titlecase() else it.toString()
                        },
                    )
                }.getOrDefault(ColumnAlignment.Left)
        }
    }

    fun loadWeights(
        categoryId: String?,
        scope: LayoutScope,
        categoryCode: String? = null,
    ): Map<String, Float> {
        val layout = loadLayout(categoryId, scope, categoryCode)
        return layout.template.associate { it.fieldId to it.weight }
    }
}
