package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.data.repository.SettingsRepository

private fun migrateLegacySchema(schema: List<FieldDefinition>): List<FieldDefinition> {
    var modified = false
    val newSchema =
        schema.map { field ->
            val legacyName = field.name
            // Find a match in DEFAULT_SCHEMA either by exact coreMapping or by name match (ignoring case and underscores)
            val defaultField =
                CoreSchemaManager.DEFAULT_SCHEMA.find {
                    it.core_mapping == field.core_mapping ||
                        it.core_mapping == legacyName ||
                        it.name.replace(" ", "_").equals(legacyName.replace(" ", "_"), ignoreCase = true)
                }

            if (defaultField != null && (field.name != defaultField.name || field.core_mapping != defaultField.core_mapping)) {
                modified = true
                field.copy(
                    name = defaultField.name,
                    core_mapping = defaultField.core_mapping,
                )
            } else {
                field
            }
        }

    return newSchema
}

class CoreSchemaManager(
    private val databaseSettingsRepository: DatabaseSettingsRepository,
    private val settingsRepository: SettingsRepository,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private var schemaCache: List<FieldDefinition>? = null

    fun getDatabaseSchema(): List<FieldDefinition>? {
        return databaseSettingsRepository.getSetting(SETTINGS_KEY)?.takeIf { it.isNotBlank() }?.let {
            try {
                val parsed = json.decodeFromString<List<FieldDefinition>>(it)
                migrateLegacySchema(parsed)
            } catch (e: Exception) {
                null
            }
        }
    }

    fun getGlobalSchema(): List<FieldDefinition>? {
        return settingsRepository.getSetting(SETTINGS_KEY)?.takeIf { it.isNotBlank() }?.let {
            try {
                val parsed = json.decodeFromString<List<FieldDefinition>>(it)
                migrateLegacySchema(parsed)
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
            schemaCache = dbSchema
            return dbSchema
        }

        // 2. Try Global schema
        val globalSchema = getGlobalSchema()
        if (globalSchema != null) {
            schemaCache = globalSchema
            return globalSchema
        }

        // 3. Fallback to default
        schemaCache = DEFAULT_SCHEMA
        return DEFAULT_SCHEMA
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
                val coreField = coreSchema.find { it.name.replace("_", " ").equals(normName.replace("_", " "), ignoreCase = true) }
                // Ensure exact case from core schema
                field.copy(
                    name = coreField?.name ?: normName,
                    label =
                        field.label?.takeIf {
                            it.isNotBlank() && !it.equals(field.name, ignoreCase = true)
                        } ?: coreField?.label ?: field.label,
                    core_mapping = coreField?.core_mapping ?: field.core_mapping,
                )
            }

        // Deduplicate by name, preferring the one that has a template or isn't just a raw duplicate
        val deduplicated =
            mapped.groupBy { it.name.lowercase() }.map { (_, group) ->
                group.firstOrNull { !it.template.isNullOrBlank() } ?: group.first()
            }

        return deduplicated
    }

    companion object {
        const val SETTINGS_KEY = "sys_core_schema"

        val DEFAULT_SCHEMA =
            listOf(
                FieldDefinition("Images", "Images", "image", core_mapping = "image"),
                FieldDefinition("Title", "Title", "text", core_mapping = "title"),
                FieldDefinition("Country", "Country", "text", core_mapping = "country"),
                FieldDefinition("Issue Year", "Year", "number", core_mapping = "issue_year"),
                FieldDefinition("Category", "Category", "text", core_mapping = "category"),
                FieldDefinition("Catalog Ref", "Catalog Ref", "text", core_mapping = "catalog_code"),
                FieldDefinition("Issue Date", "Issue Date", "text", core_mapping = "issued"),
                FieldDefinition("Source ID", "Source ID", "text", core_mapping = "source_ref"),
                FieldDefinition("Data Source", "Data Source", "text", core_mapping = "data_source"),
                FieldDefinition("Publisher", "Publisher", "text", core_mapping = "publisher"),
            )
    }
}
