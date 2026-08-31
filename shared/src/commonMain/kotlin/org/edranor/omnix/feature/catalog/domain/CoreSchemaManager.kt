package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.data.repository.SettingsRepository

class CoreSchemaManager(
    private val databaseSettingsRepository: DatabaseSettingsRepository,
    private val settingsRepository: SettingsRepository,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private var schemaCache: List<FieldDefinition>? = null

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
        return settingsRepository.getSetting(SETTINGS_KEY)?.takeIf { it.isNotBlank() }?.let {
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
        val mapped = schema.map { field ->
            val normName = when (field.name.lowercase().replace("_", " ")) {
                "catalog ref", "catalog code", "source ref" -> "catalog_code"
                "issue date" -> "issued"
                "face value" -> "face_value"
                "variant description" -> "variant"
                "data source" -> "data_source"
                "data source code" -> "data_source_code"
                "default catref" -> "default_catref"
                "minor variant" -> "minor_variant"
                "major variant" -> "major_variant"
                "issue year" -> "issue_year"
                else -> field.name
            }
            
            // If the field name changed, or if it doesn't have a label, try to apply the core label
            val coreField = coreSchema.find { it.name.equals(normName, ignoreCase = true) }
            field.copy(
                name = coreField?.name ?: normName, // Ensure exact case from core schema
                label = field.label ?: coreField?.label
            )
        }
        
        // Deduplicate by name, preferring the one that has a template or isn't just a raw duplicate
        val deduplicated = mapped.groupBy { it.name.lowercase() }.map { (_, group) ->
            group.firstOrNull { !it.template.isNullOrBlank() } ?: group.first()
        }
        
        return deduplicated
    }

    companion object {
        const val SETTINGS_KEY = "sys_core_schema"

        val DEFAULT_SCHEMA =
            listOf(
                FieldDefinition("image", "Image", "text"),
                FieldDefinition("country", "Country", "text"),
                FieldDefinition("catalog_code", "Catalog", "text"),
                FieldDefinition("issued", "Issued", "text"),
                FieldDefinition("issue_year", "Year", "text"),
                FieldDefinition("title", "Title", "text"),
                FieldDefinition("variant", "Variant", "text"),
                FieldDefinition("face_value", "Face Value", "text"),
                FieldDefinition("denomination", "Denomination", "text"),
                FieldDefinition("source_ref", "Source Ref", "text"),
                FieldDefinition("data_source", "Data Source", "text"),
                FieldDefinition("publisher", "Publisher", "text"),
                FieldDefinition("category", "Category", "text"),
                FieldDefinition("major_variant", "Major Variant", "text"),
                FieldDefinition("minor_variant", "Minor Variant", "text"),
                FieldDefinition("overprint", "Overprint", "text"),
                FieldDefinition("inventory_status", "Status", "text"),
                FieldDefinition("purchase_price", "Price", "text"),
                FieldDefinition("acquisition_date", "Date", "text"),
                FieldDefinition("quantity", "Qty", "text"),
                FieldDefinition("location", "Location", "text"),
            )
    }
}
