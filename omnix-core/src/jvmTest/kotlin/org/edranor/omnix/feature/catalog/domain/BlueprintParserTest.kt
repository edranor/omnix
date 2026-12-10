package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalSerializationApi::class)
class BlueprintParserTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun testParseCoinsLayouts() {
        val parsed = json.decodeFromString<CategoryLayouts>(SysCategoryDefaults.COINS_LAYOUT_BLUEPRINTS)
        assertEquals(10, parsed.layouts.size)
        val listLayout = parsed.layouts.firstOrNull { it.scope == LayoutScope.CATALOG_LIST_TABLE }
        assertNotNull(listLayout)
        assertTrue(listLayout.template.isNotEmpty())
        assertValidSchemaDefinition(parsed.schemaDefinition, "coins")
    }

    @Test
    fun testParseStampsLayouts() {
        val parsed = json.decodeFromString<CategoryLayouts>(SysCategoryDefaults.STAMPS_LAYOUT_BLUEPRINTS)
        assertEquals(10, parsed.layouts.size)
        assertTrue(parsed.layouts.any { it.scope == LayoutScope.CATALOG_DETAILS })
        assertValidSchemaDefinition(parsed.schemaDefinition, "stamps")
    }

    @Test
    fun testParseBanknotesLayouts() {
        val parsed = json.decodeFromString<CategoryLayouts>(SysCategoryDefaults.BANKNOTES_LAYOUT_BLUEPRINTS)
        assertEquals(10, parsed.layouts.size)
        assertTrue(parsed.layouts.any { it.scope == LayoutScope.CATALOG_LIST_TABLE })
        assertValidSchemaDefinition(parsed.schemaDefinition, "banknotes")
    }

    @Test
    fun testParseGenericLayouts() {
        val parsed = json.decodeFromString<CategoryLayouts>(SysCategoryDefaults.GENERIC_LAYOUTS)
        assertTrue(parsed.layouts.isNotEmpty())
        assertValidSchemaDefinition(parsed.schemaDefinition, "generic")
    }

    @Test
    fun testAllFactoryLayoutBlueprintsContainValidEmbeddedSchemas() {
        assertTrue(SysCategoryDefaults.FACTORY_LAYOUT_BLUEPRINTS.containsKey("coins"))
        assertTrue(SysCategoryDefaults.FACTORY_LAYOUT_BLUEPRINTS.containsKey("stamps"))
        assertTrue(SysCategoryDefaults.FACTORY_LAYOUT_BLUEPRINTS.containsKey("banknotes"))
        assertTrue(SysCategoryDefaults.FACTORY_LAYOUT_BLUEPRINTS.containsKey("generic"))

        for ((catName, blueprintStr) in SysCategoryDefaults.FACTORY_LAYOUT_BLUEPRINTS) {
            val parsed = json.decodeFromString<CategoryLayouts>(blueprintStr)
            assertTrue(parsed.layouts.isNotEmpty(), "Layouts for $catName should not be empty")
            assertValidSchemaDefinition(parsed.schemaDefinition, catName)
        }
    }

    @Test
    fun testBanknotesSchemaCoreMappings() {
        val parsed = json.decodeFromString<CategoryLayouts>(SysCategoryDefaults.BANKNOTES_LAYOUT_BLUEPRINTS)
        val fields = json.decodeFromString<List<FieldDefinition>>(parsed.schemaDefinition!!)
        val catalogRefField = fields.find { it.name == "Catalog Ref" }
        assertNotNull(catalogRefField)
        assertEquals("catalog_code", catalogRefField.core_mapping)

        val titleField = fields.find { it.name == "Title" }
        assertNotNull(titleField)
        assertEquals("title", titleField.core_mapping)

        val countryField = fields.find { it.name == "Country" }
        assertNotNull(countryField)
        assertEquals("country", countryField.core_mapping)

        val faceValueField = fields.find { it.name == "Face Value" }
        assertNotNull(faceValueField)
        assertEquals("face_value", faceValueField.core_mapping)
    }

    private fun assertValidSchemaDefinition(
        schemaDef: String?,
        categoryName: String,
    ) {
        assertNotNull(schemaDef, "schemaDefinition for $categoryName must not be null")
        val trimmed = schemaDef.trim()
        assertTrue(trimmed.startsWith("["), "schemaDefinition for $categoryName must start with '[' (JSON array), got: $trimmed")
        assertTrue(trimmed.endsWith("]"), "schemaDefinition for $categoryName must end with ']' (JSON array)")
        assertFalse(
            trimmed.contains("\"layouts\""),
            "schemaDefinition for $categoryName must be a schema field array, not an entire CategoryLayouts object",
        )

        val fields = json.decodeFromString<List<FieldDefinition>>(trimmed)
        assertTrue(fields.isNotEmpty(), "schemaDefinition for $categoryName must contain fields")
        assertTrue(fields.all { it.name.isNotBlank() }, "All fields in $categoryName schema must have a non-blank name")
    }
}
