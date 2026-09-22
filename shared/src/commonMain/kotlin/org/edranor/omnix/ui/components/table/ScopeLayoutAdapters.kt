@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package org.edranor.omnix.ui.components.table

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.feature.catalog.domain.LayoutBlueprint
import org.edranor.omnix.feature.catalog.domain.LayoutScope

/**
 * Utility parser for reading serialized layout blueprint properties.
 */
object LayoutPropertyParsers {
    /**
     * Parses the abbreviations mapping from layout properties.
     *
     * @param layout The layout blueprint containing properties.
     * @return Map of column ID to abbreviation text.
     */
    fun loadAbbreviations(layout: LayoutBlueprint): Map<String, String> {
        val abbrevStr = layout.properties["abbreviations"]
        if (abbrevStr.isNullOrBlank()) return emptyMap()
        return abbrevStr.split(",").mapNotNull {
            val parts = it.split(":", limit = 2)
            if (parts.size == 2) parts[0] to parts[1] else null
        }.toMap()
    }
}

/**
 * Adapter converting generic [LayoutBlueprint] instances to and from [TableLayoutSettings].
 */
object TableLayoutAdapter {
    /**
     * Translates a [LayoutBlueprint] into strongly-typed [TableLayoutSettings].
     *
     * @param layout The blueprint to convert.
     * @param allColumns The available columns for the category.
     * @param scope The layout scope.
     * @return The configured [TableLayoutSettings].
     */
    fun load(
        layout: LayoutBlueprint,
        allColumns: List<TableColumn>,
        scope: LayoutScope,
    ): TableLayoutSettings {
        val mergedFields = LegacyColumnResolver.mergeWithAllColumns(layout.template, allColumns, scope)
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
            abbreviations = LayoutPropertyParsers.loadAbbreviations(layout),
            imageBackground = layout.properties["imageBackground"],
        )
    }
}

/**
 * Adapter converting generic [LayoutBlueprint] instances to and from [CardLayoutSettings].
 */
object CardLayoutAdapter {
    /**
     * Translates a [LayoutBlueprint] into strongly-typed [CardLayoutSettings].
     *
     * @param layout The blueprint to convert.
     * @param allColumns The available columns for the category.
     * @param scope The layout scope.
     * @return The configured [CardLayoutSettings].
     */
    fun load(
        layout: LayoutBlueprint,
        allColumns: List<TableColumn>,
        scope: LayoutScope,
    ): CardLayoutSettings {
        val mergedFields = LegacyColumnResolver.mergeWithAllColumns(layout.template, allColumns, scope)
        val visibleIds = mergedFields.filter { it.visible }.map { it.name }
        val allColMap = allColumns.associateBy { it.id }
        val visibleColumns =
            visibleIds.mapNotNull {
                allColMap[it] ?: if (it.startsWith("spacer_")) TableColumn.Spacer(it) else null
            }

        val fieldWraps = mutableMapOf<String, Boolean>()
        val fieldReserveSpaces = mutableMapOf<String, Boolean>()
        for (f in layout.template) {
            fieldWraps[f.name] = f.wrap
            fieldReserveSpaces[f.name] = f.reserveSpace
            val resolved = LegacyColumnResolver.resolveColumn(f.name, allColMap)
            if (resolved != null) {
                fieldWraps[resolved.id] = f.wrap
                fieldReserveSpaces[resolved.id] = f.reserveSpace
            }
        }
        for (f in mergedFields) {
            if (!fieldWraps.containsKey(f.name)) {
                fieldWraps[f.name] = f.wrap
            }
            if (!fieldReserveSpaces.containsKey(f.name)) {
                fieldReserveSpaces[f.name] = f.reserveSpace
            }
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
            abbreviations = LayoutPropertyParsers.loadAbbreviations(layout),
            imageBackground = layout.properties["imageBackground"],
            labelWidth =
                layout.properties["labelWidth"]?.toFloatOrNull()
                    ?: layout.properties["labelColumnWidth"]?.toFloatOrNull()
                    ?: 80f,
            columnWidth =
                layout.properties["columnWidth"]?.toFloatOrNull()
                    ?: layout.properties["cardColumnWidth"]?.toFloatOrNull()
                    ?: 230f,
            fieldWraps = fieldWraps,
            fieldReserveSpaces = fieldReserveSpaces,
        )
    }
}

/**
 * Adapter converting generic [LayoutBlueprint] instances to and from [GalleryLayoutSettings].
 */
object GalleryLayoutAdapter {
    /**
     * Translates a [LayoutBlueprint] into strongly-typed [GalleryLayoutSettings].
     *
     * @param layout The blueprint to convert.
     * @return The configured [GalleryLayoutSettings].
     */
    fun load(layout: LayoutBlueprint): GalleryLayoutSettings {
        return GalleryLayoutSettings(
            itemSize = layout.properties["itemSize"]?.toFloatOrNull() ?: 120f,
            captionFieldId = layout.properties["captionFieldId"],
            captionFieldId2 = layout.properties["captionFieldId2"],
            captionFieldId3 = layout.properties["captionFieldId3"],
            forceSquareAspect = layout.properties["forceSquareAspect"]?.toBooleanStrictOrNull() ?: false,
            showImages = layout.properties["showImages"]?.toBooleanStrictOrNull() ?: true,
            imageBackground = layout.properties["imageBackground"],
            breakRowOnShapeChange = layout.properties["breakRowOnShapeChange"]?.toBooleanStrictOrNull() ?: false,
            rowSpacing = layout.properties["rowSpacing"]?.toFloatOrNull() ?: 12f,
            columnSpacing = layout.properties["columnSpacing"]?.toFloatOrNull() ?: 12f,
        )
    }
}

/**
 * Adapter converting generic [LayoutBlueprint] instances to and from [DetailLayoutSettings].
 */
object DetailLayoutAdapter {
    /**
     * Translates a [LayoutBlueprint] into strongly-typed [DetailLayoutSettings].
     *
     * @param layout The blueprint to convert.
     * @param json The JSON serializer.
     * @return The configured [DetailLayoutSettings].
     */
    fun load(
        layout: LayoutBlueprint,
        json: Json,
    ): DetailLayoutSettings {
        val layoutElementsJson = layout.properties["layoutElements"]
        val layoutElements =
            if (layoutElementsJson != null && layoutElementsJson.startsWith("[")) {
                try {
                    json.decodeFromString<List<LayoutNode>>(layoutElementsJson)
                } catch (e: Exception) {
                    try {
                        val stringList = json.decodeFromString<List<String>>(layoutElementsJson)
                        stringList.map { str ->
                            when {
                                str.startsWith("__section:") ->
                                    SectionNode(
                                        id = generateUuidString(),
                                        name = str.removePrefix("__section:"),
                                    )
                                str.startsWith("__spacer:") -> SpacerNode(id = generateUuidString())
                                str.startsWith("__image:") -> ImageNode(id = generateUuidString())
                                else -> FieldNode(id = str)
                            }
                        }
                    } catch (e2: Exception) {
                        emptyList()
                    }
                }
            } else {
                emptyList()
            }

        val migratedLayoutElements =
            layoutElements.map { node ->
                if (node is FieldNode) {
                    val baseName = node.id.removePrefix("fix_").removePrefix("dyn_")
                    val newBaseName = LegacyColumnResolver.normalizeColumnName(baseName)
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
            abbreviations = LayoutPropertyParsers.loadAbbreviations(layout),
            variantHeadingExpression = layout.properties["variantHeadingExpression"],
            variantSubHeadingExpression = layout.properties["variantSubHeadingExpression"],
            imageBackground = layout.properties["imageBackground"],
        )
    }

    /**
     * Serializes [DetailLayoutSettings] into a layout properties map.
     *
     * @param existingProperties Existing layout properties.
     * @param settings The settings to serialize.
     * @param json The JSON serializer.
     * @return The updated properties map.
     */
    fun buildProperties(
        existingProperties: Map<String, String>,
        settings: DetailLayoutSettings,
        json: Json,
    ): Map<String, String> {
        val props = existingProperties.toMutableMap()
        props["layoutElements"] = json.encodeToString(settings.layoutElements)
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
        return props
    }
}

/**
 * Adapter converting generic [LayoutBlueprint] instances to and from [EditLayoutSettings].
 */
object EditLayoutAdapter {
    /**
     * Translates a [LayoutBlueprint] into strongly-typed [EditLayoutSettings].
     *
     * @param layout The blueprint to convert.
     * @param allColumns The available columns for the category.
     * @param scope The layout scope.
     * @param json The JSON serializer.
     * @return The configured [EditLayoutSettings].
     */
    fun load(
        layout: LayoutBlueprint,
        allColumns: List<TableColumn>,
        scope: LayoutScope,
        json: Json,
    ): EditLayoutSettings {
        val layoutElementsJson = layout.properties["layoutElements"]
        val layoutElements =
            if (layoutElementsJson != null && layoutElementsJson.startsWith("[")) {
                try {
                    json.decodeFromString<List<LayoutNode>>(layoutElementsJson)
                } catch (e: Exception) {
                    try {
                        val stringList = json.decodeFromString<List<String>>(layoutElementsJson)
                        stringList.map { str ->
                            when {
                                str.startsWith("sec_") -> SectionNode(id = str, name = str.removePrefix("sec_"))
                                str.startsWith("sp_") -> SpacerNode(id = str)
                                else -> FieldNode(id = str)
                            }
                        }
                    } catch (e2: Exception) {
                        emptyList()
                    }
                }
            } else {
                emptyList()
            }

        val migratedLayoutElements =
            layoutElements.map { node ->
                if (node is FieldNode) {
                    val baseName = node.id.removePrefix("fix_").removePrefix("dyn_")
                    val newBaseName = LegacyColumnResolver.normalizeColumnName(baseName)
                    if (newBaseName != node.id) {
                        node.copy(id = newBaseName)
                    } else {
                        node
                    }
                } else {
                    node
                }
            }

        if (migratedLayoutElements.isNotEmpty()) {
            return EditLayoutSettings(migratedLayoutElements)
        }

        val mergedFields = LegacyColumnResolver.mergeWithAllColumns(layout.template, allColumns, scope)
        val visibleFields = mergedFields.filter { it.visible }.map { FieldNode(id = it.name) }
        return EditLayoutSettings(visibleFields)
    }

    /**
     * Serializes edit layout elements into a layout properties map.
     *
     * @param existingProperties Existing layout properties.
     * @param layoutElements The elements to serialize.
     * @param json The JSON serializer.
     * @return The updated properties map.
     */
    fun buildProperties(
        existingProperties: Map<String, String>,
        layoutElements: List<LayoutNode>,
        json: Json,
    ): Map<String, String> {
        val props = existingProperties.toMutableMap()
        props["layoutElements"] = json.encodeToString(layoutElements)
        return props
    }
}
