package org.edranor.omnix

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.feature.catalog.domain.LayoutBlueprint
import org.edranor.omnix.feature.catalog.domain.LayoutScope
import org.edranor.omnix.ui.components.table.DetailLayoutSettings
import org.edranor.omnix.ui.components.table.FieldNode
import org.edranor.omnix.ui.components.table.LayoutNode
import kotlin.test.Test

class TestFullFlow {
    @Test
    fun testFlow() {
        val json =
            Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
            }

        // 1. Create original blueprint
        val originalLayout =
            LayoutBlueprint(
                categoryId = null,
                scope = LayoutScope.CATALOG_DETAILS,
                template = emptyList(),
                properties = emptyMap(),
            )

        // 2. User edits and saves
        val settings =
            DetailLayoutSettings(
                layoutElements = listOf(FieldNode("country")),
                abbreviations = emptyMap(),
                variantHeadingExpression = null,
                variantSubHeadingExpression = null,
                imageBackground = null,
            )

        val props = originalLayout.properties.toMutableMap()
        props["layoutElements"] = json.encodeToString<List<LayoutNode>>(settings.layoutElements)

        val layoutToSave = originalLayout.copy(categoryId = "UUID", properties = props)

        // 3. Serialize to DB
        val savedJson = json.encodeToString(layoutToSave)
        println("SAVED: $savedJson")

        // 4. Load from DB
        try {
            val loadedLayout = json.decodeFromString<LayoutBlueprint>(savedJson)
            println("LOADED: $loadedLayout")
        } catch (e: Exception) {
            println("FAIL DECODE: ${e.message}")
        }
    }
}
