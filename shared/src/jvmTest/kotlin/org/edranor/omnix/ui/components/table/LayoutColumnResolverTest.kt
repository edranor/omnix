@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package org.edranor.omnix.ui.components.table

import org.edranor.omnix.feature.catalog.domain.LayoutField
import org.edranor.omnix.feature.catalog.domain.LayoutScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LayoutColumnResolverTest {
    @Test
    fun testResolveColumnExactMatch() {
        val col = TableColumn.CoreDetail("Title", "Title")
        val map = mapOf("Title" to col)
        val resolved = LayoutColumnResolver.resolveColumn("Title", map)
        assertEquals(col, resolved)
    }

    @Test
    fun testResolveColumnCaseInsensitive() {
        val col = TableColumn.CoreDetail("Title", "Title")
        val map = mapOf("Title" to col)

        assertEquals(col, LayoutColumnResolver.resolveColumn("title", map))
        assertEquals(col, LayoutColumnResolver.resolveColumn("TITLE", map))
    }

    @Test
    fun testResolveColumnNotFound() {
        val map = mapOf("Title" to TableColumn.CoreDetail("Title", "Title"))
        assertNull(LayoutColumnResolver.resolveColumn("unknown_field", map))
    }

    @Test
    fun testNormalizeColumnName() {
        assertEquals("Title", LayoutColumnResolver.normalizeColumnName("  Title  "))
        assertEquals("Catalog Ref", LayoutColumnResolver.normalizeColumnName("Catalog Ref"))
    }

    @Test
    fun testMergeWithAllColumnsResolvesAndFillsMissing() {
        val catalogCol = TableColumn.CoreDetail("Catalog Ref", "Catalog Ref", w = 1.5f)
        val titleCol = TableColumn.CoreDetail("Title", "Title", w = 2.0f)
        val countryCol = TableColumn.CoreDetail("Country", "Country", w = 1.0f)
        val allColumns = listOf(catalogCol, titleCol, countryCol)

        val template =
            listOf(
                LayoutField(name = "catalog ref", visible = true, weight = 1.5f),
            )

        val merged =
            LayoutColumnResolver.mergeWithAllColumns(
                layoutFields = template,
                allColumns = allColumns,
                scope = LayoutScope.CATALOG_LIST_TABLE,
            )

        // "catalog ref" was resolved to canonical "Catalog Ref"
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
