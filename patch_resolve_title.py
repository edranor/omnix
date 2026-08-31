import re

file_path = "/home/robert/IdeaProjects/omnix/shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt"
with open(file_path, "r") as f:
    content = f.read()

resolve_title_func = """        fun resolveTitle(template: String): String {
            var result = template
            val regex = Regex("\\\\\\{([^}]+)\\\\\\}")
            regex.findAll(template).forEach { match ->
                val fieldName = match.groupValues[1].trim()
                val cleanFieldName = if (fieldName.startsWith("item.", ignoreCase = true)) fieldName.substring(5) else fieldName

                val normalizedName =
                    when (cleanFieldName.lowercase().replace("_", " ")) {
                        "catalog ref", "catalog code", "source ref" -> org.edranor.omnix.feature.catalog.domain.FixedFields.CATALOG_REF
                        "issue date" -> org.edranor.omnix.feature.catalog.domain.FixedFields.ISSUE_DATE
                        "face value" -> org.edranor.omnix.feature.catalog.domain.FixedFields.FACE_VALUE
                        "variant description" -> org.edranor.omnix.feature.catalog.domain.FixedFields.VARIANT_DESCRIPTION
                        else -> cleanFieldName
                    }

                val fieldDef =
                    schema.firstOrNull { it.name.equals(normalizedName, ignoreCase = true) }
                        ?: org.edranor.omnix.feature.catalog.domain.FieldDefinition(name = normalizedName, type = "text")
                val value = getFieldValue(fieldDef).value ?: ""
                result = result.replace(match.value, value)
            }
            return result
        }"""

# Actually, resolveTitle depends on getFieldValue!
