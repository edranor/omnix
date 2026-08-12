package org.edranor.timbrix.feature.catalog.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Test

class SectionTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            prettyPrint = true
        }

    @Test
    fun testSerialization() {
        val fields =
            listOf(
                FieldDefinition(name = "Core Section", type = "section"),
                FieldDefinition(name = "Title", type = "text", section = "Core Section"),
            )

        val jsonString = json.encodeToString(fields)
        println(jsonString)

        val decoded = json.decodeFromString<List<FieldDefinition>>(jsonString)
        println(decoded)
        assert(decoded.any { it.type == "section" })
    }
}
