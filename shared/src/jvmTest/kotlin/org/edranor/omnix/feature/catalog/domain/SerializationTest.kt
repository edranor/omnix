package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Test

class SerializationTest {
    @Test
    fun testSerialization() {
        val json = Json { ignoreUnknownKeys = true }
        val bp =
            LayoutBlueprint(
                categoryId = "coins",
                scope = LayoutScope.CATALOG_DETAILS,
                template = emptyList(),
                properties = mapOf("layoutElements" to "some value"),
            )
        val str = json.encodeToString(bp)
        println("MY_JSON_OUTPUT: " + str)
    }
}
