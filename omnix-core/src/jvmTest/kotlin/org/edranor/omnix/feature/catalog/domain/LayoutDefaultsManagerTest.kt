package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalSerializationApi::class)
class LayoutDefaultsManagerTest {
    private lateinit var tempDir: File
    private lateinit var manager: LayoutDefaultsManager

    @BeforeTest
    fun setup() {
        tempDir = java.nio.file.Files.createTempDirectory("blueprint_test").toFile()
        manager = LayoutDefaultsManager()
    }

    @AfterTest
    fun teardown() {
        tempDir.deleteRecursively()
    }

    @Test
    fun testFilesystemRoundTrip() {
        val originalLayout =
            LayoutBlueprint(
                categoryId = "test_cat",
                scope = LayoutScope.CATALOG_LIST_TABLE,
                template = listOf(LayoutField(name = "Title", visible = true, weight = 1.5f)),
            )
        val original =
            CategoryLayouts(
                layouts = listOf(originalLayout),
                schemaDefinition = "[{\"name\":\"CustomField\"}]",
            )

        manager.exportLayouts("TestCat", original, tempDir.absolutePath)
        val loaded = manager.getFactoryLayouts("TestCat", tempDir.absolutePath)

        assertEquals("[{\"name\":\"CustomField\"}]", loaded.schemaDefinition)
        val loadedTable = loaded.layouts.find { it.scope == LayoutScope.CATALOG_LIST_TABLE }
        assertNotNull(loadedTable)
        assertEquals("Title", loadedTable.template.first().name)
        assertEquals(1.5f, loadedTable.template.first().weight)
    }

    @Test
    fun testMissingFileFallsBackToBuiltinFactory() {
        val loaded = manager.getFactoryLayouts("stamps", tempDir.absolutePath)
        assertTrue(loaded.layouts.isNotEmpty())
        assertTrue(loaded.schemaDefinition!!.contains("Themes"))
    }

    @Test
    fun testUnknownCategoryFallsBackToGeneric() {
        val loaded = manager.getFactoryLayouts("minerals", tempDir.absolutePath)
        assertTrue(loaded.layouts.isNotEmpty())
        assertTrue(loaded.schemaDefinition!!.contains("Issue Date"))
    }

    @Test
    fun testCorruptedFileFallsBackGracefully() {
        File(tempDir, "stamps_layouts.json").writeText("{ corrupted_json: true, invalid... ")
        val loaded = manager.getFactoryLayouts("stamps", tempDir.absolutePath)
        assertTrue(loaded.layouts.isNotEmpty())
        assertTrue(loaded.schemaDefinition!!.contains("Themes"))
    }

    @Test
    fun testPartialFileMergesMissingScopesAndEmptyTemplates() {
        val partialJson =
            """
            {
                "layouts": [
                    { "scope": "CATALOG_LIST_TABLE", "template": [] }
                ],
                "schemaDefinition": ""
            }
            """.trimIndent()
        File(tempDir, "coins_layouts.json").writeText(partialJson)

        val loaded = manager.getFactoryLayouts("coins", tempDir.absolutePath)
        assertNotNull(loaded.schemaDefinition)
        assertTrue(loaded.schemaDefinition.contains("Composition") || loaded.schemaDefinition.contains("Printers"))
        assertTrue(loaded.layouts.size > 1)
        val tableLayout = loaded.layouts.find { it.scope == LayoutScope.CATALOG_LIST_TABLE }
        assertNotNull(tableLayout)
        assertTrue(tableLayout.template.isNotEmpty())
    }

    @Test
    fun testDetailAndGalleryLayoutsWithEmptyTemplateArePreserved() {
        val detailLayout =
            LayoutBlueprint(
                categoryId = "stamps",
                scope = LayoutScope.CATALOG_DETAILS,
                template = emptyList(),
                properties =
                    mapOf(
                        "layoutElements" to "[{\"type\":\"section\",\"id\":\"custom_sec_1\",\"name\":\"Custom Section\"}]",
                        "imageBackground" to "black",
                    ),
            )
        val galleryLayout =
            LayoutBlueprint(
                categoryId = "stamps",
                scope = LayoutScope.CATALOG_LIST_GALLERY,
                template = emptyList(),
                properties =
                    mapOf(
                        "showImages" to "true",
                        "imageBackground" to "black",
                    ),
            )
        val categoryLayouts =
            CategoryLayouts(
                layouts = listOf(detailLayout, galleryLayout),
                schemaDefinition = "[{\"name\":\"CustomField\"}]",
            )
        manager.exportLayouts("stamps", categoryLayouts, tempDir.absolutePath)

        val loaded = manager.getFactoryLayouts("stamps", tempDir.absolutePath)
        val loadedDetail = loaded.layouts.find { it.scope == LayoutScope.CATALOG_DETAILS }
        assertNotNull(loadedDetail)
        assertEquals("black", loadedDetail.properties["imageBackground"])
        assertTrue(loadedDetail.properties["layoutElements"]!!.contains("custom_sec_1"))

        val loadedGallery = loaded.layouts.find { it.scope == LayoutScope.CATALOG_LIST_GALLERY }
        assertNotNull(loadedGallery)
        assertEquals("black", loadedGallery.properties["imageBackground"])
    }

    @Test
    fun testDetailLayoutWithEmptyLayoutElementsFallsBackToBuiltin() {
        val emptyDetailJson =
            """
            {
                "layouts": [
                    {
                        "scope": "CATALOG_DETAILS",
                        "template": [],
                        "properties": { "layoutElements": "[]" }
                    }
                ],
                "schemaDefinition": ""
            }
            """.trimIndent()
        File(tempDir, "stamps_layouts.json").writeText(emptyDetailJson)

        val loaded = manager.getFactoryLayouts("stamps", tempDir.absolutePath)
        val loadedDetail = loaded.layouts.find { it.scope == LayoutScope.CATALOG_DETAILS }
        assertNotNull(loadedDetail)
        // Should fall back to the built-in stamps details layout
        val elements = loadedDetail.properties["layoutElements"]!!
        assertTrue(
            elements.contains("Technical Details") || elements.contains("title"),
        )
    }

    @Test
    fun testAllCategoriesProduceValidSchemaDefinitions() {
        val testCategories = listOf("stamps", "coins", "banknotes", "generic", "comics", "unknown_category")
        val json = Json { ignoreUnknownKeys = true }

        for (category in testCategories) {
            val loaded = manager.getFactoryLayouts(category, tempDir.absolutePath)
            assertNotNull(loaded.schemaDefinition, "schemaDefinition for $category must not be null")

            val schemaStr = loaded.schemaDefinition.trim()
            assertTrue(
                schemaStr.startsWith("["),
                "schemaDefinition for $category must be a JSON array starting with '[', got: $schemaStr",
            )
            assertTrue(
                schemaStr.endsWith("]"),
                "schemaDefinition for $category must be a JSON array ending with ']'",
            )
            assertFalse(
                schemaStr.contains("\"layouts\""),
                "schemaDefinition for $category must never contain 'layouts' (cannot be a CategoryLayouts object)",
            )

            val fields = json.decodeFromString<List<FieldDefinition>>(schemaStr)
            assertTrue(fields.isNotEmpty(), "schemaDefinition for $category must parse to non-empty List<FieldDefinition>")
            assertTrue(fields.all { it.name.isNotBlank() }, "All fields in $category must have non-blank names")
        }
    }

    @Test
    fun testCoinsFallbackSchemaIsJsonArrayNotJsonObject() {
        val loaded = manager.getFactoryLayouts("coins", tempDir.absolutePath)
        val schemaStr = loaded.schemaDefinition!!.trim()

        assertTrue(schemaStr.startsWith("["), "Coins default schema must start with '['")
        assertFalse(schemaStr.contains("\"layouts\""), "Coins default schema must not be a CategoryLayouts blueprint")

        val json = Json { ignoreUnknownKeys = true }
        val fields = json.decodeFromString<List<FieldDefinition>>(schemaStr)
        assertTrue(fields.any { it.name == "Composition" }, "Coins schema must contain Composition field")
        assertTrue(fields.any { it.name == "Catalog Ref" }, "Coins schema must contain Catalog Ref field")
    }

    @Test
    fun testExternalPartialFileWithEmptySchemaReceivesCanonicalSchemaArray() {
        val partialCoinsJson =
            """
            {
                "layouts": [],
                "schemaDefinition": ""
            }
            """.trimIndent()
        File(tempDir, "coins_layouts.json").writeText(partialCoinsJson)

        val loaded = manager.getFactoryLayouts("coins", tempDir.absolutePath)
        val schemaStr = loaded.schemaDefinition!!.trim()

        assertTrue(schemaStr.startsWith("["), "Merged schema must start with '['")
        assertFalse(schemaStr.contains("\"layouts\""), "Merged schema must not contain blueprint layouts")

        val json = Json { ignoreUnknownKeys = true }
        val fields = json.decodeFromString<List<FieldDefinition>>(schemaStr)
        assertTrue(fields.any { it.name == "Composition" }, "Merged coins schema must contain Composition")
    }

    @Test
    fun testLegacyCorruptedBlueprintObjectAsSchemaIsHealedWithCanonicalSchema() {
        val corruptedSchemaFile =
            """
            {
                "layouts": [],
                "schemaDefinition": "{\"layouts\":[{\"scope\":\"CATALOG_LIST_TABLE\",\"template\":[]}]}"
            }
            """.trimIndent()
        File(tempDir, "coins_layouts.json").writeText(corruptedSchemaFile)

        val loaded = manager.getFactoryLayouts("coins", tempDir.absolutePath)
        val schemaStr = loaded.schemaDefinition!!.trim()

        assertTrue(schemaStr.startsWith("["), "Healed schema must start with '['")
        assertTrue(schemaStr.endsWith("]"), "Healed schema must end with ']'")
        assertFalse(schemaStr.contains("\"layouts\""), "Healed schema must not contain blueprint layouts")

        val json = Json { ignoreUnknownKeys = true }
        val fields = json.decodeFromString<List<FieldDefinition>>(schemaStr)
        assertTrue(fields.any { it.name == "Composition" }, "Healed coins schema must contain Composition")
    }

    @Test
    fun testBanknotesFallbackSchemaContainsCoreMappings() {
        val loaded = manager.getFactoryLayouts("banknotes", tempDir.absolutePath)
        val schemaStr = loaded.schemaDefinition!!.trim()

        val json = Json { ignoreUnknownKeys = true }
        val fields = json.decodeFromString<List<FieldDefinition>>(schemaStr)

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
}
