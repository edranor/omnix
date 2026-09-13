package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.json.Json
import org.junit.Test
import kotlin.test.assertTrue

class BlueprintParserTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun testParseCoinsLayouts() {
        val parsed = json.decodeFromString<CategoryLayouts>(SysCategoryDefaults.COINS_LAYOUT_BLUEPRINTS)
        val listLayout = parsed.layouts.firstOrNull { it.scope == LayoutScope.CATALOG_LIST_TABLE }
        kotlin.test.assertNotNull(listLayout)
        assertTrue(listLayout.template.isNotEmpty())
    }

    @Test
    fun testParseStampsLayouts() {
        val parsed = json.decodeFromString<CategoryLayouts>(SysCategoryDefaults.STAMPS_LAYOUT_BLUEPRINTS)
        kotlin.test.assertEquals(10, parsed.layouts.size)
        assertTrue(parsed.layouts.any { it.scope == LayoutScope.CATALOG_DETAILS })
    }

    @Test
    fun testParseBanknotesLayouts() {
        val parsed = json.decodeFromString<CategoryLayouts>(SysCategoryDefaults.BANKNOTES_LAYOUT_BLUEPRINTS)
        assertTrue(parsed.layouts.isNotEmpty())
    }
}
