@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package org.edranor.omnix.ui.components.table

import org.edranor.omnix.feature.catalog.domain.LayoutField
import org.edranor.omnix.feature.catalog.domain.LayoutScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LegacyColumnResolverTest {
    @Test
    fun testResolveColumnExactMatch() {
        val col = TableColumn.CoreDetail("Title", "Title")
        val map = mapOf("Title" to col)
        val resolved = LegacyColumnResolver.resolveColumn("Title", map)
        assertEquals(col, resolved)
    }

    @Test
    fun testResolveColumnPrefixedAndCaseInsensitive() {
        val col = TableColumn.CoreDetail("Title", "Title")
        val map = mapOf("Title" to col)

        assertEquals(col, LegacyColumnResolver.resolveColumn("fix_Title", map))
        assertEquals(col, LegacyColumnResolver.resolveColumn("dyn_title", map))
    }

    @Test
    fun testResolveColumnLegacySnakeCaseAliases() {
        val catalogCol = TableColumn.CoreDetail("Catalog Ref", "Catalog Ref")
        val imageCol = TableColumn.CoreDetail("Images", "Images")
        val dateCol = TableColumn.CoreDetail("Issue Date", "Issue Date")
        val map =
            mapOf(
                "Catalog Ref" to catalogCol,
                "Images" to imageCol,
                "Issue Date" to dateCol,
            )

        assertEquals(catalogCol, LegacyColumnResolver.resolveColumn("catalog_code", map))
        assertEquals(catalogCol, LegacyColumnResolver.resolveColumn("fix_catalog", map))
        assertEquals(imageCol, LegacyColumnResolver.resolveColumn("image_gallery", map))
        assertEquals(dateCol, LegacyColumnResolver.resolveColumn("issued", map))
        assertNull(LegacyColumnResolver.resolveColumn("unknown_field", map))
    }

    @Test
    fun testNormalizeColumnName() {
        assertEquals("Catalog Ref", LegacyColumnResolver.normalizeColumnName("fix_catalog_code"))
        assertEquals("Images", LegacyColumnResolver.normalizeColumnName("dyn_image"))
        assertEquals("Data Source Item ID", LegacyColumnResolver.normalizeColumnName("source_id"))
        assertEquals("Custom Field", LegacyColumnResolver.normalizeColumnName("fix_Custom Field"))
    }

    @Test
    fun testMergeWithAllColumnsResolvesAliasesAndFillsMissing() {
        val catalogCol = TableColumn.CoreDetail("Catalog Ref", "Catalog Ref", w = 1.5f)
        val titleCol = TableColumn.CoreDetail("Title", "Title", w = 2.0f)
        val countryCol = TableColumn.CoreDetail("Country", "Country", w = 1.0f)
        val allColumns = listOf(catalogCol, titleCol, countryCol)

        val template =
            listOf(
                LayoutField(name = "catalog_code", visible = true, weight = 1.5f),
            )

        val merged =
            LegacyColumnResolver.mergeWithAllColumns(
                layoutFields = template,
                allColumns = allColumns,
                scope = LayoutScope.CATALOG_LIST_TABLE,
            )

        // catalog_code was resolved to "Catalog Ref"
        val resolvedCatalog = merged.find { it.name == "Catalog Ref" }
        assertNotNull(resolvedCatalog)
        assertTrue(resolvedCatalog.visible)

        // Missing columns (Title and Country) should be appended and visible = false (since not auto-discover)
        assertEquals(3, merged.size)
        val title = merged.find { it.name == "Title" }
        assertNotNull(title)
        assertEquals(false, title.visible)
    }
}
