package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.domain.repository.DatabaseSettingsRepository
import org.edranor.omnix.domain.repository.SettingsRepository

class CoreSchemaManager(
    private val databaseSettingsRepository: DatabaseSettingsRepository,
    private val settingsRepository: SettingsRepository,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private var schemaCache: List<FieldDefinition>? = null

    fun parseToJsonElement(jsonStr: String): kotlinx.serialization.json.JsonElement {
        if (jsonStr.isBlank()) return kotlinx.serialization.json.JsonObject(emptyMap())
        return try {
            json.parseToJsonElement(jsonStr)
        } catch (e: Exception) {
            kotlinx.serialization.json.JsonObject(emptyMap())
        }
    }

    fun parseToJsonArray(jsonStr: String): kotlinx.serialization.json.JsonArray {
        if (jsonStr.isBlank()) return kotlinx.serialization.json.JsonArray(emptyList())
        return try {
            json.parseToJsonElement(jsonStr).let {
                if (it is kotlinx.serialization.json.JsonArray) it else kotlinx.serialization.json.JsonArray(emptyList())
            }
        } catch (e: Exception) {
            kotlinx.serialization.json.JsonArray(emptyList())
        }
    }

    fun parseToJsonObject(jsonStr: String): kotlinx.serialization.json.JsonObject {
        if (jsonStr.isBlank()) return kotlinx.serialization.json.JsonObject(emptyMap())
        return try {
            json.parseToJsonElement(jsonStr).let {
                if (it is kotlinx.serialization.json.JsonObject) it else kotlinx.serialization.json.JsonObject(emptyMap())
            }
        } catch (e: Exception) {
            kotlinx.serialization.json.JsonObject(emptyMap())
        }
    }

    fun parseSchema(jsonStr: String): List<FieldDefinition> {
        if (jsonStr.isBlank()) return emptyList()
        return try {
            json.decodeFromString<List<FieldDefinition>>(jsonStr)
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun encodeSchema(schema: List<FieldDefinition>): String {
        return try {
            json.encodeToString(schema)
        } catch (e: Exception) {
            "[]"
        }
    }

    fun getDatabaseSchema(): List<FieldDefinition>? {
        return databaseSettingsRepository.getSetting(SETTINGS_KEY)?.takeIf { it.isNotBlank() }?.let {
            try {
                json.decodeFromString<List<FieldDefinition>>(it)
            } catch (e: Exception) {
                null
            }
        }
    }

    fun getGlobalSchema(): List<FieldDefinition>? {
        return settingsRepository.getSetting(SETTINGS_KEY).takeIf { it.isNotBlank() }?.let {
            try {
                json.decodeFromString<List<FieldDefinition>>(it)
            } catch (e: Exception) {
                null
            }
        }
    }

    fun getCoreSchema(): List<FieldDefinition> {
        if (schemaCache != null) return schemaCache!!

        // 1. Try DB-specific schema
        val dbSchema = getDatabaseSchema()
        if (dbSchema != null) {
            val merged = mergeWithDefaultCoreSchema(dbSchema)
            schemaCache = merged
            return merged
        }

        // 2. Try Global schema
        val globalSchema = getGlobalSchema()
        if (globalSchema != null) {
            val merged = mergeWithDefaultCoreSchema(globalSchema)
            schemaCache = merged
            return merged
        }

        // 3. Fallback to default
        schemaCache = DEFAULT_SCHEMA
        return DEFAULT_SCHEMA
    }

    private fun mergeWithDefaultCoreSchema(schema: List<FieldDefinition>): List<FieldDefinition> {
        val existingMappings = schema.mapNotNull { it.core_mapping?.lowercase() }.toSet()
        val existingNames = schema.map { it.name.lowercase() }.toSet()
        val missingDefaults =
            DEFAULT_SCHEMA.filter { defaultField ->
                (defaultField.core_mapping == null || defaultField.core_mapping.lowercase() !in existingMappings) &&
                    defaultField.name.lowercase() !in existingNames
            }
        return if (missingDefaults.isEmpty()) schema else schema + missingDefaults
    }

    /**
     * Resolves the static table columns for catalog items from the active core collectible schema.
     */
    fun getAvailableStaticColumns(): List<org.edranor.omnix.ui.components.table.TableColumn> {
        return getCoreSchema().map {
            org.edranor.omnix.ui.components.table.TableColumn.CoreDetail(
                name = it.name,
                label = it.label ?: it.name,
                coreMapping = it.core_mapping,
            )
        }
    }

    /**
     * Resolves the static table columns for inventory items.
     */
    fun getAvailableInventoryColumns(): List<org.edranor.omnix.ui.components.table.TableColumn> {
        return org.edranor.omnix.ui.components.table.TableColumn.availableInventoryColumns
    }

    fun saveDatabaseSchema(schema: List<FieldDefinition>?) {
        if (schema == null) {
            databaseSettingsRepository.deleteSetting(SETTINGS_KEY)
        } else {
            val str = json.encodeToString(schema)
            databaseSettingsRepository.upsertSetting(SETTINGS_KEY, str)
        }
        schemaCache = null // invalidate cache
    }

    fun saveGlobalSchema(schema: List<FieldDefinition>) {
        val str = json.encodeToString(schema)
        settingsRepository.upsertSetting(SETTINGS_KEY, str)
        schemaCache = null // invalidate cache
    }

    fun getStableName(aliasOrStable: String): String {
        val schema = getCoreSchema()
        val field = schema.find { it.import_aliases?.contains(aliasOrStable) == true }
        if (field != null) return field.name
        return aliasOrStable
    }

    fun getAlias(stableName: String): String {
        val schema = getCoreSchema()
        val field = schema.find { it.name == stableName }
        return field?.import_aliases?.firstOrNull() ?: stableName
    }

    fun normalizeCategorySchema(schema: List<FieldDefinition>): List<FieldDefinition> {
        val coreSchema = getCoreSchema()
        val mapped =
            schema.map { field ->
                val normName = field.name
                val coreField =
                    coreSchema.find {
                        it.name.replace("_", " ").equals(normName.replace("_", " "), ignoreCase = true) ||
                            it.matches(normName) ||
                            it.core_mapping?.equals(normName, ignoreCase = true) == true
                    }
                // Ensure exact case from core schema
                field.copy(
                    name = coreField?.name ?: normName,
                    label =
                        field.label?.takeIf {
                            it.isNotBlank() && !it.equals(field.name, ignoreCase = true)
                        } ?: coreField?.label ?: field.label,
                    core_mapping = coreField?.core_mapping ?: field.core_mapping,
                    read_only = if (coreField?.read_only == true) true else field.read_only,
                )
            }

        val existingMappings = mapped.mapNotNull { it.core_mapping?.lowercase() }.toSet()
        val existingNames = mapped.map { it.name.lowercase() }.toSet()
        val missingCoreDefaults =
            coreSchema.filter { defaultField ->
                !defaultField.ignored &&
                    (defaultField.core_mapping == null || defaultField.core_mapping.lowercase() !in existingMappings) &&
                    defaultField.name.lowercase() !in existingNames
            }

        val all = mapped + missingCoreDefaults

        // Deduplicate by name, preferring the one that has a template or isn't just a raw duplicate
        val deduplicated =
            all.groupBy { it.name.lowercase() }.map { (_, group) ->
                group.firstOrNull { !it.template.isNullOrBlank() } ?: group.first()
            }

        return deduplicated
    }

    /**
     * Normalizes an inventory schema against default inventory definitions.
     *
     * Maps field names, labels, and core mappings to default inventory fields,
     * appends any missing default fields, and deduplicates the resulting definitions.
     *
     * @param schema The raw list of inventory [FieldDefinition] entries to normalize.
     * @return The normalized list of [FieldDefinition] entries.
     */
    fun normalizeInventorySchema(schema: List<FieldDefinition>): List<FieldDefinition> {
        val defaultInventory = DEFAULT_INVENTORY_SCHEMA
        val mapped =
            schema.map { field ->
                val normName = field.name
                val coreField =
                    defaultInventory.find {
                        it.name.replace("_", " ").equals(normName.replace("_", " "), ignoreCase = true) ||
                            (field.core_mapping != null && it.core_mapping?.equals(field.core_mapping, ignoreCase = true) == true) ||
                            it.matches(normName) ||
                            (field.core_mapping != null && it.matches(field.core_mapping)) ||
                            it.core_mapping?.equals(normName, ignoreCase = true) == true
                    }
                field.copy(
                    name = coreField?.name ?: normName,
                    label = field.label?.takeIf { it.isNotBlank() } ?: coreField?.label ?: field.label,
                    core_mapping = coreField?.core_mapping ?: field.core_mapping,
                    read_only = if (coreField?.read_only == true) true else field.read_only,
                )
            }

        val existingMappings = mapped.mapNotNull { it.core_mapping?.lowercase() }.toSet()
        val existingNames = mapped.map { it.name.lowercase() }.toSet()
        val missingDefaults =
            defaultInventory.filter { defaultField ->
                (defaultField.core_mapping == null || defaultField.core_mapping.lowercase() !in existingMappings) &&
                    defaultField.name.lowercase() !in existingNames
            }

        val all = mapped + missingDefaults
        return all.groupBy { it.name.lowercase() }.map { (_, group) ->
            group.firstOrNull { !it.template.isNullOrBlank() } ?: group.first()
        }
    }

    companion object {
        const val SETTINGS_KEY = "sys_core_schema"

        val DEFAULT_SCHEMA =
            listOf(
                FieldDefinition(
                    "Images",
                    "Images",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE,
                    core_mapping = "image",
                ),
                FieldDefinition(
                    "Title",
                    "Title",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    core_mapping = "title",
                ),
                FieldDefinition(
                    "Derived Title",
                    "Derived Title",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    core_mapping = "derived_title",
                    read_only = true,
                    import_aliases = listOf("derived_title", "derived title"),
                ),
                FieldDefinition(
                    "Country",
                    "Country",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    core_mapping = "country",
                ),
                FieldDefinition(
                    "Country Code",
                    "Code",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    core_mapping = "country.code",
                    ignored = true,
                ),
                FieldDefinition(
                    "Display Name",
                    "Display Name",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    core_mapping = "country.display_name",
                    ignored = true,
                    import_aliases = listOf("Short Name", "short_name", "country.short_name", "country_short_name"),
                ),
                FieldDefinition(
                    "Issue Year",
                    "Year",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.NUMBER,
                    core_mapping = "issue_year",
                ),
                FieldDefinition(
                    "Category",
                    "Category",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    core_mapping = "category",
                ),
                FieldDefinition(
                    "Catalog Ref",
                    "Catalog Ref",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    core_mapping = "catalog_code",
                ),
                FieldDefinition(
                    "Section",
                    "Section",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    core_mapping = "section",
                    import_aliases = listOf("section", "section_name", "section.name", "catalog_section", "catalog section"),
                ),
                FieldDefinition(
                    "Issue Date",
                    "Issue Date",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    core_mapping = "issued",
                ),
                FieldDefinition(
                    "Data Source Item ID",
                    "Data Source Item ID",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    core_mapping = "data_source_item_id",
                    import_aliases =
                        listOf(
                            "data_source_item_id", "data source item id", "data_source_id", "data source id",
                            "source_ref", "source_id", "source id", "source ref", "sourceid", "sourceref",
                        ),
                ),
                FieldDefinition(
                    name = "Item UUID",
                    label = "Item UUID",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    core_mapping = "id",
                    read_only = true,
                    import_aliases = listOf("id", "uuid", "item_uuid", "item uuid", "item id", "item_id"),
                ),
                FieldDefinition(
                    "Data Source",
                    "Data Source",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    core_mapping = "data_source",
                    import_aliases = listOf("data_source", "data source", "source", "source name"),
                ),
                FieldDefinition(
                    "Data Source Code",
                    "Data Source Code",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    core_mapping = "data_source_code",
                    import_aliases = listOf("data_source_code", "data source code", "source_code", "source code"),
                ),
                FieldDefinition(
                    "Publisher",
                    "Publisher",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    core_mapping = "publisher",
                ),
                FieldDefinition(
                    "Face Value",
                    "Face Value",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    core_mapping = "face_value",
                ),
                FieldDefinition(
                    "Face Value Num",
                    "Face Value Num",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.NUMBER,
                    core_mapping = "face_value_num",
                ),
                FieldDefinition(
                    "Face Value Inscription",
                    "Face Value Inscription",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    core_mapping = "face_value_inscription",
                    import_aliases = listOf("face_value_inscription", "face value inscription", "inscription"),
                ),
                FieldDefinition(
                    "Subject",
                    "Subject",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    core_mapping = "subject",
                    import_aliases = listOf("subject", "depiction"),
                ),
                FieldDefinition(
                    "Additional Text",
                    "Additional Text",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    core_mapping = "additional_text",
                    import_aliases = listOf("additional_text", "additional text", "subtitle"),
                ),
                FieldDefinition(
                    "Denomination",
                    "Denomination",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    core_mapping = "denomination",
                ),
                FieldDefinition(
                    "Variant",
                    "Variant",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    core_mapping = "variant",
                ),
                FieldDefinition(
                    "Major Variant",
                    "Major Variant",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    core_mapping = "major_variant",
                ),
                FieldDefinition(
                    "Minor Variant",
                    "Minor Variant",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    core_mapping = "minor_variant",
                ),
                FieldDefinition(
                    "Overprint",
                    "Overprint",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    core_mapping = "overprint",
                ),
            )

        val DEFAULT_INVENTORY_SCHEMA =
            listOf(
                FieldDefinition(
                    name = "Condition",
                    label = "Condition",
                    type = FieldDataType.TEXT,
                    core_mapping = "condition",
                ),
                FieldDefinition(
                    name = "Condition Code",
                    label = "Condition Code",
                    type = FieldDataType.TEXT,
                    core_mapping = "condition_code",
                    import_aliases = listOf("condition_code", "condition code", "grade_code", "grade code"),
                ),
                FieldDefinition(
                    name = "Condition Name",
                    label = "Condition Name",
                    type = FieldDataType.TEXT,
                    core_mapping = "condition_name",
                    import_aliases = listOf("condition_name", "condition name", "condition_description"),
                ),
                FieldDefinition(
                    name = "Location",
                    label = "Location",
                    type = FieldDataType.TEXT,
                    core_mapping = "location",
                ),
                FieldDefinition(
                    name = "Quantity",
                    label = "Quantity",
                    type = FieldDataType.NUMBER,
                    core_mapping = "quantity",
                ),
                FieldDefinition(
                    name = "Inventory Status",
                    label = "Status",
                    type = FieldDataType.TEXT,
                    core_mapping = "inventory_status",
                ),
                FieldDefinition(
                    name = "Purchase Price",
                    label = "Purchase Price",
                    type = FieldDataType.NUMBER,
                    core_mapping = "purchase_price",
                ),
                FieldDefinition(
                    name = "Acquisition Date",
                    label = "Acquisition Date",
                    type = FieldDataType.TEXT,
                    core_mapping = "acquisition_date",
                ),
                FieldDefinition(
                    name = "Notes",
                    label = "Notes",
                    type = FieldDataType.TEXT,
                    core_mapping = "notes",
                ),
            )
    }
}
