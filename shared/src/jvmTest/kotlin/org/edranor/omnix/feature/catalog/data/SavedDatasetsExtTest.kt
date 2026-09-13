/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.feature.catalog.data

import org.edranor.omnix.database.Saved_dataset
import org.junit.Test
import kotlin.test.assertEquals

class SavedDatasetsExtTest {
    @Test
    fun testDetermineDatasetTarget_catalogQueryReturnsCatalog() {
        val target = determineDatasetTarget("title = 'Penny Black'", "issue_year ASC")
        assertEquals("CATALOG", target)
    }

    @Test
    fun testDetermineDatasetTarget_emptyQueryReturnsCatalog() {
        assertEquals("CATALOG", determineDatasetTarget("", null))
        assertEquals("CATALOG", determineDatasetTarget("   ", ""))
    }

    @Test
    fun testDetermineDatasetTarget_inventoryFieldsInQueryReturnInventory() {
        val inventoryFields = listOf("status", "purchase_price", "acquisition_date", "quantity", "location_name", "condition_code")
        for (field in inventoryFields) {
            val target = determineDatasetTarget("$field = 'val'", null)
            assertEquals("INVENTORY", target, "Expected $field to determine INVENTORY target")
        }
    }

    @Test
    fun testDetermineDatasetTarget_nestedAndOrQueryWithInventoryField() {
        val andTarget = determineDatasetTarget("title = 'Penny' AND status = 'OWNED'", null)
        assertEquals("INVENTORY", andTarget)

        val orTarget = determineDatasetTarget("quantity > 0 OR issue_year = 1900", null)
        assertEquals("INVENTORY", orTarget)
    }

    @Test
    fun testDetermineDatasetTarget_inventoryFieldInSortQuery() {
        val target = determineDatasetTarget("title = 'Penny'", "purchase_price DESC")
        assertEquals("INVENTORY", target)

        val sortOnlyTarget = determineDatasetTarget("", "quantity ASC")
        assertEquals("INVENTORY", sortOnlyTarget)
    }

    @Test
    fun testDetermineDatasetTarget_malformedQueryHandledGracefully() {
        val target = determineDatasetTarget("((( broken query ===", "!! broken sort")
        assertEquals("CATALOG", target)
    }

    @Test
    fun testSavedDatasetToDomainModel() {
        val entity =
            Saved_dataset(
                id = "ds_1",
                category_id = "cat_1",
                name = "My Collection",
                query_string = "status = 'OWNED'",
                sort_query = "purchase_price DESC",
                target = "INVENTORY",
                created_at = "2026-01-01T12:00:00Z",
            )

        val domain = entity.toDomainModel()
        assertEquals("ds_1", domain.id)
        assertEquals("cat_1", domain.categoryId)
        assertEquals("My Collection", domain.name)
        assertEquals("status = 'OWNED'", domain.queryString)
        assertEquals("purchase_price DESC", domain.sortQuery)
        assertEquals("INVENTORY", domain.target)
        assertEquals("2026-01-01T12:00:00Z", domain.createdAt)
    }
}
