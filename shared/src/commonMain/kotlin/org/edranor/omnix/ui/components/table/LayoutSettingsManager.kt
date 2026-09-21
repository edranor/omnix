package org.edranor.omnix.ui.components.table

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.domain.repository.DatabaseSettingsRepository
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.LayoutBlueprint
import org.edranor.omnix.feature.catalog.domain.LayoutDefaultsManager
import org.edranor.omnix.feature.catalog.domain.LayoutField
import org.edranor.omnix.feature.catalog.domain.LayoutScope

/**
 * Manages persisting, loading, and migrating layout settings across different [LayoutScope]s.
 *
 * @property settingsRepository Optional repository for application-level settings.
 * @property databaseSettingsRepository Optional repository for database-backed layout blueprints.
 */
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
            "source_ref", "source_id", "source id", "data source item id", "data_source_item_id" ->
                allColMap["Data Source Item ID"] ?: allColMap["Source ID"]
            "data_source", "data source" -> allColMap["Data Source"]
            "publisher" -> allColMap["Publisher"]
            "category" -> allColMap["Category"]
            "location" -> allColMap["Location"]
            "quantity" -> allColMap["Quantity"]
            "inventory_status", "status" -> allColMap["Inventory Status"]
            "purchase_price" -> allColMap["Purchase Price"]
            "current_value" -> allColMap["Current Value"]
            "acquired_from" -> allColMap["Acquired From"]
            "sold_price" -> allColMap["Sold Price"]
            "sold_date" -> allColMap["Sold Date"]
            "disposition_notes" -> allColMap["Disposition Notes"]
            "realized_gain_loss", "gain_loss" -> allColMap["Gain / Loss"]
            "unrealized_gain_loss" -> allColMap["Unrealized Gain / Loss"]
            "acquisition_date" -> allColMap["Acquisition Date"]
            else -> null
        }
    }

    private fun normalizeColumnName(name: String): String {
        val base = name.removePrefix("fix_").removePrefix("dyn_").trim()
        return when (base.lowercase()) {
            "image", "image_gallery" -> "Images"
            "catalog", "catalog_code" -> "Catalog Ref"
            "title" -> "Title"
            "issued", "issue_date" -> "Issue Date"
            "issue_year" -> "Issue Year"
            "country" -> "Country"
            "face_value" -> "Face Value"
            "denomination" -> "Denomination"
            "source_ref", "source_id", "source id", "data source item id", "data_source_item_id" -> "Data Source Item ID"
            "data_source", "data source" -> "Data Source"
            "publisher" -> "Publisher"
            "category" -> "Category"
            "location" -> "Location"
            "quantity" -> "Quantity"
            "inventory_status", "status" -> "Inventory Status"
            "purchase_price" -> "Purchase Price"
            "current_value" -> "Current Value"
            "acquired_from" -> "Acquired From"
            "sold_price" -> "Sold Price"
            "sold_date" -> "Sold Date"
            "disposition_notes" -> "Disposition Notes"
            "realized_gain_loss", "gain_loss" -> "Gain / Loss"
            "unrealized_gain_loss" -> "Unrealized Gain / Loss"
            "acquisition_date" -> "Acquisition Date"
            else -> base
        }
    }

    private fun mergeWithAllColumns(
        layoutFields: List<LayoutField>,
        allColumns: List<TableColumn>,
        scope: LayoutScope? = null,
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
        val defaultCols = if (scope?.isInventory == true) TableColumn.defaultInventoryColumns else TableColumn.defaultColumns
        val defaultIds = defaultCols.map { it.id }.toSet()
        val missing =
            allColumns.filter { !existingIds.contains(it.id) }.map {
                val isVisible = if (isAutoDiscover) defaultIds.contains(it.id) else false
                LayoutField(
                    name = it.id,
                    visible = isVisible,
                    weight = it.weight,
                    wrap = it.wrap,
                    reserveSpace = it.reserveSpace,
                )
            }
        return resolvedLayoutFields + missing
    }

    /**
     * Constructs the settings key for the given layout scope and category.
     *
     * @param scope The layout scope (e.g. LIST_TABLE, DETAIL).
     * @param categoryId The ID of the category or null for default.
     * @return The formatted setting key string.
     */
    fun getSettingKey(
        scope: LayoutScope,
        categoryId: String?,
    ): String {
        return "layout_${scope.name.lowercase()}_${categoryId ?: "default"}"
    }

    /**
     * Loads the layout blueprint for a given category and scope, falling back to defaults if not found.
     *
     * @param categoryId The ID of the category or null for default.
     * @param scope The layout scope.
     * @param categoryCode The code of the category used to resolve factory defaults.
     * @return The loaded or default [LayoutBlueprint].
     */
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
        val customPath = databaseSettingsRepository?.getSetting("default_layouts_location")
        val defaultLayouts = defaultsManager.getFactoryLayouts(categoryCode ?: "Stamps", customPath)
        return defaultLayouts.layouts.firstOrNull { it.scope == scope }
            ?: LayoutBlueprint(categoryId ?: "default", scope, emptyList())
    }

    /**
     * Persists the given [LayoutBlueprint] to database settings.
     *
     * @param layout The layout blueprint to save.
     */
    fun saveLayout(layout: LayoutBlueprint) {
        val key = getSettingKey(layout.scope, layout.categoryId)
        val jsonString = json.encodeToString(layout)
        databaseSettingsRepository?.upsertSetting(key, jsonString)
    }

    /**
     * Resets the layout blueprint for a specific category and scope.
     *
     * @param categoryId The ID of the category or null for default.
     * @param scope The layout scope to reset.
     */
    fun resetLayout(
        categoryId: String?,
        scope: LayoutScope,
    ) {
        val key = getSettingKey(scope, categoryId)
        databaseSettingsRepository?.deleteSetting(key)
    }

    /**
     * Resets all layout blueprints across all scopes for a specific category.
     *
     * @param categoryId The ID of the category or null for default.
     */
    fun resetAllLayouts(categoryId: String?) {
        LayoutScope.entries.forEach { scope ->
            resetLayout(categoryId, scope)
        }
    }

    /**
     * Updates a property key-value pair on the layout blueprint.
     *
     * @param categoryId The ID of the category or null for default.
     * @param scope The layout scope.
     * @param propertyKey The key of the property to set.
     * @param value The value to set, or null to remove the property.
     * @param categoryCode The category code for fallback default layouts.
     */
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

    /**
     * Removes a property from the layout blueprint.
     *
     * @param categoryId The ID of the category or null for default.
     * @param scope The layout scope.
     * @param propertyKey The key of the property to remove.
     * @param categoryCode The category code for fallback default layouts.
     */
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

    /**
     * Updates whether a specific field is visible in the layout template.
     *
     * @param categoryId The ID of the category or null for default.
     * @param scope The layout scope.
     * @param fieldId The identifier of the field.
     * @param visible True if the field should be visible, false otherwise.
     * @param categoryCode The category code for fallback default layouts.
     */
    fun updateFieldVisibility(
        categoryId: String?,
        scope: LayoutScope,
        fieldId: String,
        visible: Boolean,
        categoryCode: String? = null,
    ) {
        val layout = loadLayout(categoryId, scope, categoryCode)
        val fields = layout.template.toMutableList()
        val cleanFieldId = normalizeColumnName(fieldId)
        val matchingIndices =
            fields.indices.filter {
                normalizeColumnName(fields[it].name).equals(cleanFieldId, ignoreCase = true)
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

    /**
     * Reorders fields in the layout template according to the given list of field IDs.
     *
     * @param categoryId The ID of the category or null for default.
     * @param scope The layout scope.
     * @param orderedFieldIds The ordered list of field IDs.
     * @param categoryCode The category code for fallback default layouts.
     */
    fun saveFieldOrder(
        categoryId: String?,
        scope: LayoutScope,
        orderedFieldIds: List<String>,
        categoryCode: String? = null,
    ) {
        val layout = loadLayout(categoryId, scope, categoryCode)
        val currentFields = layout.template.associateBy { normalizeColumnName(it.name).lowercase() }.toMutableMap()

        val newFields = mutableListOf<org.edranor.omnix.feature.catalog.domain.LayoutField>()
        for (id in orderedFieldIds) {
            val key = normalizeColumnName(id).lowercase()
            val field = currentFields.remove(key) ?: org.edranor.omnix.feature.catalog.domain.LayoutField(name = id, visible = true)
            newFields.add(field.copy(name = id))
        }

        // Add any remaining fields that were not explicitly ordered to the end
        newFields.addAll(currentFields.values)

        saveLayout(layout.copy(categoryId = categoryId ?: "default", template = newFields))
    }

    /**
     * Updates the alignment of a specific field in the layout template.
     *
     * @param categoryId The ID of the category or null for default.
     * @param scope The layout scope.
     * @param fieldId The identifier of the field.
     * @param alignment The alignment string value (e.g. "Left", "Right", "Center").
     * @param categoryCode The category code for fallback default layouts.
     */
    fun updateFieldAlignment(
        categoryId: String?,
        scope: LayoutScope,
        fieldId: String,
        alignment: String,
        categoryCode: String? = null,
    ) {
        val layout = loadLayout(categoryId, scope, categoryCode)
        val fields = layout.template.toMutableList()
        val cleanFieldId = normalizeColumnName(fieldId)
        val matchingIndices =
            fields.indices.filter {
                normalizeColumnName(fields[it].name).equals(cleanFieldId, ignoreCase = true)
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

    /**
     * Updates the layout weight of a specific field in the layout template.
     *
     * @param categoryId The ID of the category or null for default.
     * @param scope The layout scope.
     * @param fieldId The identifier of the field.
     * @param weight The layout weight value.
     * @param categoryCode The category code for fallback default layouts.
     */
    fun updateFieldWeight(
        categoryId: String?,
        scope: LayoutScope,
        fieldId: String,
        weight: Float,
        categoryCode: String? = null,
    ) {
        val layout = loadLayout(categoryId, scope, categoryCode)
        val fields = layout.template.toMutableList()
        val cleanFieldId = normalizeColumnName(fieldId)
        val matchingIndices =
            fields.indices.filter {
                normalizeColumnName(fields[it].name).equals(cleanFieldId, ignoreCase = true)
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

    /**
     * Updates whether a specific field should wrap its text in the layout template.
     *
     * @param categoryId The ID of the category or null for default.
     * @param scope The layout scope.
     * @param fieldId The identifier of the field.
     * @param wrap True if the field's text should wrap, false for single line with ellipsis.
     * @param categoryCode The category code for fallback default layouts.
     */
    fun updateFieldWrap(
        categoryId: String?,
        scope: LayoutScope,
        fieldId: String,
        wrap: Boolean,
        categoryCode: String? = null,
    ) {
        val layout = loadLayout(categoryId, scope, categoryCode)
        val fields = layout.template.toMutableList()
        val cleanFieldId = normalizeColumnName(fieldId)
        val matchingIndices =
            fields.indices.filter {
                normalizeColumnName(fields[it].name).equals(cleanFieldId, ignoreCase = true)
            }
        if (matchingIndices.isNotEmpty()) {
            val firstIndex = matchingIndices.first()
            fields[firstIndex] = fields[firstIndex].copy(name = fieldId, wrap = wrap)
            for (i in matchingIndices.drop(1).reversed()) {
                fields.removeAt(i)
            }
        } else {
            fields.add(LayoutField(name = fieldId, wrap = wrap))
        }
        saveLayout(layout.copy(categoryId = categoryId ?: "default", template = fields))
    }

    /**
     * Updates whether a specific field should reserve UI space even when blank/null in the layout template.
     *
     * @param categoryId The ID of the category or null for default.
     * @param scope The layout scope.
     * @param fieldId The identifier of the field.
     * @param reserveSpace True if UI space should be allocated even when empty, false otherwise.
     * @param categoryCode The category code for fallback default layouts.
     */
    fun updateFieldReserveSpace(
        categoryId: String?,
        scope: LayoutScope,
        fieldId: String,
        reserveSpace: Boolean,
        categoryCode: String? = null,
    ) {
        val layout = loadLayout(categoryId, scope, categoryCode)
        val fields = layout.template.toMutableList()
        val cleanFieldId = normalizeColumnName(fieldId)
        val matchingIndices =
            fields.indices.filter {
                normalizeColumnName(fields[it].name).equals(cleanFieldId, ignoreCase = true)
            }
        if (matchingIndices.isNotEmpty()) {
            val firstIndex = matchingIndices.first()
            fields[firstIndex] = fields[firstIndex].copy(name = fieldId, reserveSpace = reserveSpace)
            for (i in matchingIndices.drop(1).reversed()) {
                fields.removeAt(i)
            }
        } else {
            fields.add(LayoutField(name = fieldId, reserveSpace = reserveSpace))
        }
        saveLayout(layout.copy(categoryId = categoryId ?: "default", template = fields))
    }

    // --- Legacy UI Model Support ---

    /**
     * Loads the [TableLayoutSettings] for the given category and scope.
     *
     * @param categoryId The ID of the category or null for default.
     * @param scope The layout scope.
     * @param allColumns The list of all available table columns.
     * @param categoryCode The category code for fallback default layouts.
     * @return The configured [TableLayoutSettings].
     */
    fun loadTableSettings(
        categoryId: String?,
        scope: LayoutScope,
        allColumns: List<TableColumn>,
        categoryCode: String? = null,
    ): TableLayoutSettings {
        val layout = loadLayout(categoryId, scope, categoryCode)
        val mergedFields = mergeWithAllColumns(layout.template, allColumns, scope)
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

    /**
     * Loads the [CardLayoutSettings] for the given category and scope.
     *
     * @param categoryId The ID of the category or null for default.
     * @param scope The layout scope.
     * @param allColumns The list of all available table columns.
     * @param categoryCode The category code for fallback default layouts.
     * @return The configured [CardLayoutSettings].
     */
    fun loadCardSettings(
        categoryId: String?,
        scope: LayoutScope,
        allColumns: List<TableColumn>,
        categoryCode: String? = null,
    ): CardLayoutSettings {
        val layout = loadLayout(categoryId, scope, categoryCode)
        val mergedFields = mergeWithAllColumns(layout.template, allColumns, scope)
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
            val resolved = resolveColumn(f.name, allColMap)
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
            abbreviations = loadAbbreviations(layout),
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

    /**
     * Loads the [GalleryLayoutSettings] for the given category and scope.
     *
     * @param categoryId The ID of the category or null for default.
     * @param scope The layout scope.
     * @param categoryCode The category code for fallback default layouts.
     * @return The configured [GalleryLayoutSettings].
     */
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
            captionFieldId3 = layout.properties["captionFieldId3"],
            forceSquareAspect = layout.properties["forceSquareAspect"]?.toBooleanStrictOrNull() ?: false,
            showImages = layout.properties["showImages"]?.toBooleanStrictOrNull() ?: true,
            imageBackground = layout.properties["imageBackground"],
            breakRowOnShapeChange = layout.properties["breakRowOnShapeChange"]?.toBooleanStrictOrNull() ?: false,
            rowSpacing = layout.properties["rowSpacing"]?.toFloatOrNull() ?: 12f,
            columnSpacing = layout.properties["columnSpacing"]?.toFloatOrNull() ?: 12f,
        )
    }

    /**
     * Loads the [DetailLayoutSettings] for the given category and scope.
     *
     * @param categoryId The ID of the category or null for default.
     * @param scope The layout scope.
     * @param allColumns The list of all available table columns.
     * @param categoryCode The category code for fallback default layouts.
     * @return The configured [DetailLayoutSettings].
     */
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
                    val newBaseName = normalizeColumnName(baseName)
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

    /**
     * Saves the [DetailLayoutSettings] to the database blueprint for the given category and scope.
     *
     * @param categoryId The ID of the category or null for default.
     * @param scope The layout scope.
     * @param settings The detail layout settings to persist.
     * @param categoryCode The category code for fallback default layouts.
     */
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

    /**
     * Loads the [EditLayoutSettings] for the given category and scope.
     *
     * @param categoryId The ID of the category or null for default.
     * @param scope The layout scope.
     * @param allColumns The list of all available table columns.
     * @param categoryCode The category code for fallback default layouts.
     * @return The configured [EditLayoutSettings].
     */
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
                    try {
                        val stringList = this.json.decodeFromString<List<String>>(layoutElementsJson)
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
                    val newBaseName = normalizeColumnName(baseName)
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

        // Fallback for legacy
        val mergedFields = mergeWithAllColumns(layout.template, allColumns, scope)
        val visibleFields = mergedFields.filter { it.visible }.map { org.edranor.omnix.ui.components.table.FieldNode(id = it.name) }
        return EditLayoutSettings(visibleFields)
    }

    /**
     * Saves the edit layout elements to the database blueprint for the given category and scope.
     *
     * @param categoryId The ID of the category or null for default.
     * @param scope The layout scope.
     * @param layoutElements The list of [LayoutNode] elements to persist.
     * @param categoryCode The category code for fallback default layouts.
     */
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

    /**
     * Loads the active [LayoutMode] (TABLE, CARD, or GALLERY) for the given category.
     *
     * @param categoryId The ID of the category or null for default.
     * @return The active [LayoutMode], defaulting to [LayoutMode.TABLE].
     */
    fun loadLayoutMode(categoryId: String?): LayoutMode {
        val key = "sys_layout_mode_${categoryId ?: "default"}"
        val dbSaved = databaseSettingsRepository?.getSetting(key)
        if (!dbSaved.isNullOrBlank()) {
            return runCatching { LayoutMode.valueOf(dbSaved) }.getOrDefault(LayoutMode.TABLE)
        }
        val saved = settingsRepository?.getSetting(key)
        return if (!saved.isNullOrBlank()) {
            runCatching { LayoutMode.valueOf(saved) }.getOrDefault(LayoutMode.TABLE)
        } else {
            LayoutMode.TABLE
        }
    }

    /**
     * Persists the selected [LayoutMode] for the given category.
     *
     * @param categoryId The ID of the category or null for default.
     * @param mode The selected layout mode.
     */
    fun saveLayoutMode(
        categoryId: String?,
        mode: LayoutMode,
    ) {
        val key = "sys_layout_mode_${categoryId ?: "default"}"
        databaseSettingsRepository?.upsertSetting(key, mode.name)
        settingsRepository?.removeSetting(key)
    }

    /**
     * Loads column alignments for fields in the given scope and category.
     *
     * @param categoryId The ID of the category or null for default.
     * @param scope The layout scope.
     * @param categoryCode The category code for fallback default layouts.
     * @return A map of field ID to [ColumnAlignment].
     */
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

    /**
     * Loads column weights for fields in the given scope and category.
     *
     * @param categoryId The ID of the category or null for default.
     * @param scope The layout scope.
     * @param categoryCode The category code for fallback default layouts.
     * @return A map of field ID to layout weight float value.
     */
    fun loadWeights(
        categoryId: String?,
        scope: LayoutScope,
        categoryCode: String? = null,
    ): Map<String, Float> {
        val layout = loadLayout(categoryId, scope, categoryCode)
        return layout.template.associate { it.name to it.weight }
    }

    /**
     * Loads field wrap configurations for fields in the given scope and category.
     *
     * @param categoryId The ID of the category or null for default.
     * @param scope The layout scope.
     * @param categoryCode The category code for fallback default layouts.
     * @return A map of field ID to wrap boolean value.
     */
    fun loadFieldWraps(
        categoryId: String?,
        scope: LayoutScope,
        categoryCode: String? = null,
        allColumns: List<TableColumn> = emptyList(),
    ): Map<String, Boolean> {
        val layout = loadLayout(categoryId, scope, categoryCode)
        if (allColumns.isEmpty()) {
            val map = mutableMapOf<String, Boolean>()
            for (f in layout.template) {
                map[f.name] = f.wrap
                val normalized = normalizeColumnName(f.name)
                if (normalized != f.name) {
                    map[normalized] = f.wrap
                }
            }
            return map
        }
        val allColMap = allColumns.associateBy { it.id }
        val map = mutableMapOf<String, Boolean>()
        for (f in layout.template) {
            map[f.name] = f.wrap
            val resolved = resolveColumn(f.name, allColMap)
            if (resolved != null) {
                map[resolved.id] = f.wrap
            }
        }
        for (col in allColumns) {
            if (!map.containsKey(col.id)) {
                map[col.id] = col.wrap
            }
        }
        return map
    }

    /**
     * Loads field reserve space configurations for fields in the given scope and category.
     *
     * @param categoryId The ID of the category or null for default.
     * @param scope The layout scope.
     * @param categoryCode The category code for fallback default layouts.
     * @param allColumns Optional list of all columns to resolve aliases and populate defaults.
     * @return A map of field ID to reserveSpace boolean value.
     */
    fun loadFieldReserveSpaces(
        categoryId: String?,
        scope: LayoutScope,
        categoryCode: String? = null,
        allColumns: List<TableColumn> = emptyList(),
    ): Map<String, Boolean> {
        val layout = loadLayout(categoryId, scope, categoryCode)
        if (allColumns.isEmpty()) {
            val map = mutableMapOf<String, Boolean>()
            for (f in layout.template) {
                map[f.name] = f.reserveSpace
                val normalized = normalizeColumnName(f.name)
                if (normalized != f.name) {
                    map[normalized] = f.reserveSpace
                }
            }
            return map
        }
        val allColMap = allColumns.associateBy { it.id }
        val map = mutableMapOf<String, Boolean>()
        for (f in layout.template) {
            map[f.name] = f.reserveSpace
            val resolved = resolveColumn(f.name, allColMap)
            if (resolved != null) {
                map[resolved.id] = f.reserveSpace
            }
        }
        for (col in allColumns) {
            if (!map.containsKey(col.id)) {
                map[col.id] = col.reserveSpace
            }
        }
        return map
    }
}
