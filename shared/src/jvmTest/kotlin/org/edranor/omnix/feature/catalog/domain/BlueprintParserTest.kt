package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.json.Json
import org.junit.Test
import java.io.File
import kotlin.test.assertTrue

class BlueprintParserTest {
    @Test
    fun testParseCoinsLayouts() {
        val jsonString = File("/home/robert/Documents/Omnix/Blueprints/coins_layouts.json").readText()
        val parser = Json { ignoreUnknownKeys = true }
        try {
            val parsed = parser.decodeFromString<CategoryLayouts>(jsonString)
            val listLayout = parsed.layouts.firstOrNull { it.scope.name == "CATALOG_LIST_TABLE" }
            println("CATALOG_LIST_TABLE template:")
            listLayout?.template?.forEach { println(it) }
            assertTrue(true)
        } catch (e: Exception) {
            e.printStackTrace()
            throw e
        }
    }
}
