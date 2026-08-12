package org.edranor.timbrix.feature.referencedata.ui

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import org.edranor.timbrix.feature.catalog.domain.FieldDefinition
import org.junit.Test
import kotlin.test.assertEquals

class ParseJsonToStateTest {
    @Test
    fun testParseGeneratesMissingSections() {
        val jsonSchema =
            """
            [
              {
                "name": "Title",
                "type": "text",
                "section": "Core Section"
              }
            ]
            """.trimIndent()

        val jsonParser = Json { ignoreUnknownKeys = true }
        val schemaArr = Json.parseToJsonElement(jsonSchema).jsonArray

        val parsedFields =
            jsonParser.decodeFromJsonElement(
                kotlinx.serialization.builtins.ListSerializer(FieldDefinition.serializer()),
                schemaArr,
            )

        val mappedFields =
            parsedFields.map { fieldDef ->
                DynamicFieldModel(
                    name = fieldDef.name,
                    type = fieldDef.type,
                    section = fieldDef.section ?: "other",
                )
            }

        val existingSectionNames = mappedFields.filter { it.type == "section" }.map { it.name }.toSet()
        val usedSectionNames = mappedFields.filter { it.type != "section" && it.type != "spacer" }.map { it.section }.toSet()
        val missingSectionNames = usedSectionNames - existingSectionNames

        val generatedSectionFields =
            missingSectionNames.filter { it != "other" && it.isNotBlank() }.map { sectionName ->
                DynamicFieldModel(
                    name = sectionName,
                    type = "section",
                    editorWidth = "medium",
                )
            }

        val fields = generatedSectionFields + mappedFields

        println(fields)
        assertEquals(2, fields.size)
        assertEquals("section", fields[0].type)
        assertEquals("Core Section", fields[0].name)
    }
}
