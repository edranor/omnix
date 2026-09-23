@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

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

    private fun normalizeColumnName(name: String): String = LayoutColumnResolver.normalizeColumnName(name)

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

    private inline fun updateOrAddField(
        categoryId: String?,
        scope: LayoutScope,
        fieldId: String,
        categoryCode: String? = null,
        transform: (LayoutField) -> LayoutField,
        createDefault: (String) -> LayoutField,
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
            fields[firstIndex] = transform(fields[firstIndex]).copy(name = fieldId)
            // Remove any duplicates starting from the back
            for (i in matchingIndices.drop(1).reversed()) {
                fields.removeAt(i)
            }
        } else {
            fields.add(createDefault(fieldId))
        }
        saveLayout(layout.copy(categoryId = categoryId ?: "default", template = fields))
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
        updateOrAddField(
            categoryId = categoryId,
            scope = scope,
            fieldId = fieldId,
            categoryCode = categoryCode,
            transform = { it.copy(visible = visible) },
            createDefault = { LayoutField(name = it, visible = visible) },
        )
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
        updateOrAddField(
            categoryId = categoryId,
            scope = scope,
            fieldId = fieldId,
            categoryCode = categoryCode,
            transform = { it.copy(alignment = alignment) },
            createDefault = { LayoutField(name = it, alignment = alignment) },
        )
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
        updateOrAddField(
            categoryId = categoryId,
            scope = scope,
            fieldId = fieldId,
            categoryCode = categoryCode,
            transform = { it.copy(weight = weight) },
            createDefault = { LayoutField(name = it, weight = weight) },
        )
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
        updateOrAddField(
            categoryId = categoryId,
            scope = scope,
            fieldId = fieldId,
            categoryCode = categoryCode,
            transform = { it.copy(wrap = wrap) },
            createDefault = { LayoutField(name = it, wrap = wrap) },
        )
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
        updateOrAddField(
            categoryId = categoryId,
            scope = scope,
            fieldId = fieldId,
            categoryCode = categoryCode,
            transform = { it.copy(reserveSpace = reserveSpace) },
            createDefault = { LayoutField(name = it, reserveSpace = reserveSpace) },
        )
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
        return TableLayoutAdapter.load(layout, allColumns, scope)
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
        return CardLayoutAdapter.load(layout, allColumns, scope)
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
        return GalleryLayoutAdapter.load(layout)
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
        return DetailLayoutAdapter.load(layout, json)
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
        val props = DetailLayoutAdapter.buildProperties(layout.properties, settings, json)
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
        return EditLayoutAdapter.load(layout, allColumns, scope, json)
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
        val props = EditLayoutAdapter.buildProperties(layout.properties, layoutElements, json)
        saveLayout(layout.copy(categoryId = categoryId ?: "default", properties = props))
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

    private fun loadFieldFlag(
        categoryId: String?,
        scope: LayoutScope,
        categoryCode: String?,
        allColumns: List<TableColumn>,
        fieldSelector: (LayoutField) -> Boolean,
        columnSelector: (TableColumn) -> Boolean,
    ): Map<String, Boolean> {
        val layout = loadLayout(categoryId, scope, categoryCode)
        if (allColumns.isEmpty()) {
            val map = mutableMapOf<String, Boolean>()
            for (f in layout.template) {
                map[f.name] = fieldSelector(f)
                val normalized = normalizeColumnName(f.name)
                if (normalized != f.name) {
                    map[normalized] = fieldSelector(f)
                }
            }
            return map
        }
        val allColMap = allColumns.associateBy { it.id }
        val map = mutableMapOf<String, Boolean>()
        for (f in layout.template) {
            map[f.name] = fieldSelector(f)
            val resolved = LayoutColumnResolver.resolveColumn(f.name, allColMap)
            if (resolved != null) {
                map[resolved.id] = fieldSelector(f)
            }
        }
        for (col in allColumns) {
            if (!map.containsKey(col.id)) {
                map[col.id] = columnSelector(col)
            }
        }
        return map
    }

    /**
     * Loads field wrap configurations for fields in the given scope and category.
     *
     * @param categoryId The ID of the category or null for default.
     * @param scope The layout scope.
     * @param categoryCode The category code for fallback default layouts.
     * @param allColumns Optional list of all columns to resolve aliases and populate defaults.
     * @return A map of field ID to wrap boolean value.
     */
    fun loadFieldWraps(
        categoryId: String?,
        scope: LayoutScope,
        categoryCode: String? = null,
        allColumns: List<TableColumn> = emptyList(),
    ): Map<String, Boolean> {
        return loadFieldFlag(
            categoryId = categoryId,
            scope = scope,
            categoryCode = categoryCode,
            allColumns = allColumns,
            fieldSelector = { it.wrap },
            columnSelector = { it.wrap },
        )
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
        return loadFieldFlag(
            categoryId = categoryId,
            scope = scope,
            categoryCode = categoryCode,
            allColumns = allColumns,
            fieldSelector = { it.reserveSpace },
            columnSelector = { it.reserveSpace },
        )
    }
}
