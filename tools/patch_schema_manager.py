import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/CoreSchemaManager.kt"
with open(filepath, "r") as f:
    content = f.read()

migration_code = """
    private fun migrateLegacySchema(schema: List<FieldDefinition>): List<FieldDefinition> {
        var modified = false
        val newSchema = schema.map { field ->
            val legacyName = field.name
            // Find a match in DEFAULT_SCHEMA either by exact coreMapping or by name match (ignoring case and underscores)
            val defaultField = DEFAULT_SCHEMA.find { 
                it.core_mapping == field.core_mapping || 
                it.core_mapping == legacyName || 
                it.name.replace(" ", "_").equals(legacyName.replace(" ", "_"), ignoreCase = true) 
            }
            
            if (defaultField != null && (field.name != defaultField.name || field.core_mapping != defaultField.core_mapping)) {
                modified = true
                field.copy(
                    name = defaultField.name,
                    core_mapping = defaultField.core_mapping
                )
            } else {
                field
            }
        }
        
        return newSchema
    }
"""

content = content.replace("class CoreSchemaManager(", migration_code + "\nclass CoreSchemaManager(")

# Replace getDatabaseSchema parsing
content = content.replace(
"""            try {
                json.decodeFromString<List<FieldDefinition>>(it)
            } catch (e: Exception) {
                null
            }""",
"""            try {
                val parsed = json.decodeFromString<List<FieldDefinition>>(it)
                migrateLegacySchema(parsed)
            } catch (e: Exception) {
                null
            }"""
)

# And in getCoreSchema, let's just make sure we save it back if it's different.
# Actually, it's easier to just let `getDatabaseSchema()` return the migrated version in memory.
# It doesn't strictly need to save it back immediately as it will be saved next time they edit it, but memory is enough for the UI to be fixed.

with open(filepath, "w") as f:
    f.write(content)
