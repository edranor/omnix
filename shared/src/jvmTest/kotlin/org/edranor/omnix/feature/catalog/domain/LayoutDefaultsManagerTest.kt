package org.edranor.omnix.feature.catalog.domain

import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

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
        assertTrue(loaded.schemaDefinition!!.contains("Composition") || loaded.schemaDefinition!!.contains("Printers"))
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
}
