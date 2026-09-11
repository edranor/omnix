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
    val existingIds = layoutFields.map { it.name }.toSet()
    val isAutoDiscover = layoutFields.isEmpty()
    val defaultIds = TableColumn.defaultColumns.map { it.id }.toSet()
    val missing =
        allColumns.filter { !existingIds.contains(it.id) }.map {
            val isVisible = if (isAutoDiscover) defaultIds.contains(it.id) else false
            LayoutField(name = it.id, visible = isVisible)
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

        // Core schema unification migration
        val baseName = id.removePrefix("fix_").removePrefix("dyn_")

        // 1. First try matching the raw un-prefixed name directly (exact case)
        if (allColMap.containsKey(baseName)) return allColMap[baseName]

        // 2. Try case-insensitive match
        val insensitiveMatch = allColMap.values.find { it.id.equals(baseName, ignoreCase = true) }
        if (insensitiveMatch != null) return insensitiveMatch

        // 3. Fallback for legacy database snake_case names
        return when (baseName.lowercase()) {
            "image", "image_gallery" -> allColMap["Images"]
            "catalog", "catalog_code" -> allColMap["Catalog Ref"]
            "title" -> allColMap["Title"]
            "issued", "issue_date" -> allColMap["Issue Date"]
            "issue_year" -> allColMap["Issue Year"]
            "country" -> allColMap["Country"]
            "face_value" -> allColMap["Face Value"]
            "denomination" -> allColMap["Denomination"]
            "source_ref", "source_id" -> allColMap["Source ID"]
            "data_source" -> allColMap["Data Source"]
            "publisher" -> allColMap["Publisher"]
            "category" -> allColMap["Category"]
            else -> null
        }
    }

    private fun mergeWithAllColumns(
        layoutFields: List<LayoutField>,
        allColumns: List<TableColumn>,
    ): List<LayoutField> {
        val allColMap = allColumns.associateBy { it.id }

        val resolvedLayoutFields =
            layoutFields.mapNotNull { field ->
                val resolvedCol = resolveColumn(field.name, allColMap)
                if (resolvedCol != null) {
                    field.copy(name = resolvedCol.id)
                } else {
                    null
                }
            }.distinctBy { it.name }

        val existingIds = resolvedLayoutFields.map { it.name }.toSet()
        val isAutoDiscover = layoutFields.isEmpty()
        val defaultIds = TableColumn.defaultColumns.map { it.id }.toSet()
        val missing =
            allColumns.filter { !existingIds.contains(it.id) }.map {
                val isVisible = if (isAutoDiscover) defaultIds.contains(it.id) else false
                LayoutField(name = it.id, visible = isVisible)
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
        val cleanFieldId = fieldId.removePrefix("fix_").removePrefix("dyn_")
        val matchingIndices =
            fields.indices.filter {
                fields[it].name.removePrefix("fix_").removePrefix("dyn_").equals(cleanFieldId, ignoreCase = true)
            }
        if (matchingIndices.isNotEmpty()) {
            val firstIndex = matchingIndices.first()
            fields[firstIndex] = fields[firstIndex].copy(name = fieldId, visible = visible)
            // Remove any duplicates starting from the back
            for (i in matchingIndices.drop(1).reversed()) {
                fields.removeAt(i)
            }
        } else {
            fields.add(LayoutField(name = fieldId, visible = visible))
        }
        saveLayout(layout.copy(categoryId = categoryId ?: "default", template = fields))
    }

    fun saveFieldOrder(
        categoryId: String?,
        scope: LayoutScope,
        orderedFieldIds: List<String>,
        categoryCode: String? = null,
    ) {
        val layout = loadLayout(categoryId, scope, categoryCode)
        val currentFields = layout.template.associateBy { it.name.removePrefix("fix_").removePrefix("dyn_").lowercase() }.toMutableMap()

        val newFields = mutableListOf<org.edranor.omnix.feature.catalog.domain.LayoutField>()
        for (id in orderedFieldIds) {
            val key = id.removePrefix("fix_").removePrefix("dyn_").lowercase()
            val field = currentFields.remove(key) ?: org.edranor.omnix.feature.catalog.domain.LayoutField(name = id, visible = true)
            newFields.add(field.copy(name = id))
        }

        // Add any remaining fields that were not explicitly ordered to the end
        newFields.addAll(currentFields.values)

        saveLayout(layout.copy(categoryId = categoryId ?: "default", template = newFields))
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
        val cleanFieldId = fieldId.removePrefix("fix_").removePrefix("dyn_")
        val matchingIndices =
            fields.indices.filter {
                fields[it].name.removePrefix("fix_").removePrefix("dyn_").equals(cleanFieldId, ignoreCase = true)
            }
        if (matchingIndices.isNotEmpty()) {
            val firstIndex = matchingIndices.first()
            fields[firstIndex] = fields[firstIndex].copy(name = fieldId, alignment = alignment)
            for (i in matchingIndices.drop(1).reversed()) {
                fields.removeAt(i)
            }
        } else {
            fields.add(LayoutField(name = fieldId, alignment = alignment))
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
        val cleanFieldId = fieldId.removePrefix("fix_").removePrefix("dyn_")
        val matchingIndices =
            fields.indices.filter {
                fields[it].name.removePrefix("fix_").removePrefix("dyn_").equals(cleanFieldId, ignoreCase = true)
            }
        if (matchingIndices.isNotEmpty()) {
            val firstIndex = matchingIndices.first()
            fields[firstIndex] = fields[firstIndex].copy(name = fieldId, weight = weight)
            for (i in matchingIndices.drop(1).reversed()) {
                fields.removeAt(i)
            }
        } else {
            fields.add(LayoutField(name = fieldId, weight = weight))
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
        val visibleIds = mergedFields.filter { it.visible }.map { it.name }
        val allColMap = allColumns.associateBy { it.id }
        val visibleColumns =
            visibleIds.mapNotNull {
                allColMap[it] ?: if (it.startsWith("spacer_")) TableColumn.Spacer(it) else null
            }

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
        val visibleIds = mergedFields.filter { it.visible }.map { it.name }
        val allColMap = allColumns.associateBy { it.id }
        val visibleColumns =
            visibleIds.mapNotNull {
                allColMap[it] ?: if (it.startsWith("spacer_")) TableColumn.Spacer(it) else null
            }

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
        val migratedLayoutElements =
            layoutElements.map { node ->
                if (node is FieldNode) {
                    val baseName = node.id.removePrefix("fix_").removePrefix("dyn_")
                    val newBaseName =
                        when (baseName.lowercase()) {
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
                    if (newBaseName != node.id) {
                        node.copy(id = newBaseName)
                    } else {
                        node
                    }
                } else {
                    node
                }
            }

        return DetailLayoutSettings(
            layoutElements = migratedLayoutElements,
            abbreviations = loadAbbreviations(layout),
            variantHeadingExpression = layout.properties["variantHeadingExpression"],
            variantSubHeadingExpression = layout.properties["variantSubHeadingExpression"],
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
        props.remove("showVariantDescription")
        saveLayout(layout.copy(categoryId = categoryId ?: "default", properties = props))
    }

    fun loadEditSettings(
        categoryId: String?,
        scope: LayoutScope,
        allColumns: List<TableColumn>,
        categoryCode: String? = null,
    ): EditLayoutSettings {
        val layout = loadLayout(categoryId, scope, categoryCode)
        val layoutElementsJson = layout.properties["layoutElements"]
        val layoutElements =
            if (layoutElementsJson != null && layoutElementsJson.startsWith("[")) {
                try {
                    this.json.decodeFromString<List<LayoutNode>>(layoutElementsJson)
                } catch (e: Exception) {
                    emptyList()
                }
            } else {
                emptyList()
            }

        if (layoutElements.isNotEmpty()) {
            return EditLayoutSettings(layoutElements)
        }

        // Fallback for legacy
        val mergedFields = mergeWithAllColumns(layout.template, allColumns)
        val visibleFields = mergedFields.filter { it.visible }.map { org.edranor.omnix.ui.components.table.FieldNode(id = it.name) }
        return EditLayoutSettings(visibleFields)
    }

    fun saveEditSettings(
        categoryId: String?,
        scope: LayoutScope,
        layoutElements: List<LayoutNode>,
        categoryCode: String? = null,
    ) {
        val layout = loadLayout(categoryId, scope, categoryCode)
        val props = layout.properties.toMutableMap()
        props["layoutElements"] = this.json.encodeToString(layoutElements)
        saveLayout(layout.copy(categoryId = categoryId ?: "default", properties = props))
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
            it.name to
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
        return layout.template.associate { it.name to it.weight }
    }
}
