@file:Suppress("ktlint:standard:max-line-length")

/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.feature.referencedata.ui

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.junit.Test
import kotlin.test.assertEquals

import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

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
            parsedFields.mapIndexed { index, fieldDef ->
                val rawObj = schemaArr[index].jsonObject
                val sectionVal = rawObj["section"]?.jsonPrimitive?.content ?: "other"
                DynamicFieldModel(
                    name = fieldDef.name,
                    type = fieldDef.type.name.lowercase(),
                    section = sectionVal,
                )
            }

        val existingSectionNames = mappedFields.filter { it.type == "text" }.map { it.name }.toSet()
        val usedSectionNames = mappedFields.filter { true }.map { it.section }.toSet()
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
