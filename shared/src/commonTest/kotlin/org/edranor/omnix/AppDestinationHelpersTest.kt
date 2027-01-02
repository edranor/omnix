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

package org.edranor.omnix

import org.edranor.omnix.ui.navigation.AppDestination
import org.edranor.omnix.ui.navigation.InventoryAllocationTab
import org.edranor.omnix.ui.navigation.ItemDetailsTab
import org.edranor.omnix.ui.navigation.NavigationStack
import org.edranor.omnix.ui.navigation.ValuationWorkbenchTab
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppDestinationHelpersTest {
    @Test
    fun buildQuotedFilterQuery_trimsAndStripsEmbeddedQuotes() {
        assertEquals(
            "set:\"1937 Coronation Issue\"",
            buildQuotedFilterQuery("set", "  1937 \"Coronation\" Issue  "),
        )
        assertEquals(
            "id:\"inv-42\"",
            buildQuotedFilterQuery("id", " \"inv-42\" "),
        )
    }

    @Test
    fun popBackOrCatalog_usesFallbackOrDefaultsToCatalog() {
        val singleSettingsStack = NavigationStack(AppDestination.Settings)
        assertTrue(singleSettingsStack.popBackOrCatalog(fallback = null))
        assertEquals(AppDestination.Catalog, singleSettingsStack.currentDestination)

        val singleTemplatesStack = NavigationStack(AppDestination.Templates())
        val fallback = AppDestination.PageSetEditor("ps-7")
        assertTrue(singleTemplatesStack.popBackOrCatalog(fallback = fallback))
        assertEquals(fallback, singleTemplatesStack.currentDestination)
    }

    @Test
    fun openSetsFrom_pushesSetsWithCategoryAndReturnDestination() {
        val origin = AppDestination.Catalog(initialCategoryId = "stamps")
        val stack = NavigationStack(origin)

        openSetsFrom(
            navigationStack = stack,
            initialCategoryId = origin.initialCategoryId,
            returnDestination = origin,
        )

        val dest = assertIs<AppDestination.Sets>(stack.currentDestination)
        assertEquals("stamps", dest.initialCategoryId)
        assertEquals(origin, dest.returnDestination)
    }

    @Test
    fun openValuationWorkbenchFrom_prefersExplicitCategoryOverFallback() {
        val origin = AppDestination.Inventory(initialCategoryId = "stamps")
        val stack = NavigationStack(origin)

        openValuationWorkbenchFrom(
            navigationStack = stack,
            categoryId = "coins",
            fallbackCategoryId = origin.initialCategoryId,
            tab = ValuationWorkbenchTab.RULES_AND_BATCH,
            returnDestination = origin,
        )

        val explicitDest = assertIs<AppDestination.ValuationWorkbench>(stack.currentDestination)
        assertEquals("coins", explicitDest.initialCategoryId)
        assertEquals(ValuationWorkbenchTab.RULES_AND_BATCH, explicitDest.initialTab)
        assertEquals(origin, explicitDest.returnDestination)

        openValuationWorkbenchFrom(
            navigationStack = stack,
            categoryId = null,
            fallbackCategoryId = "stamps",
            tab = ValuationWorkbenchTab.COMPARABLE_SALES,
            returnDestination = origin,
        )

        val fallbackDest = assertIs<AppDestination.ValuationWorkbench>(stack.currentDestination)
        assertEquals("stamps", fallbackDest.initialCategoryId)
        assertEquals(ValuationWorkbenchTab.COMPARABLE_SALES, fallbackDest.initialTab)
    }

    @Test
    fun openInventoryFromItemDetails_rewritesReturnTabAndUsesSanitizedIdQuery() {
        val itemDetails = AppDestination.ItemDetails(itemId = "ref-1", initialTab = ItemDetailsTab.Details)
        val stack = NavigationStack(AppDestination.Catalog)
        stack.navigateTo(itemDetails)

        openInventoryFromItemDetails(
            navigationStack = stack,
            dest = itemDetails,
            invId = " \"inv-99\" ",
            categoryId = "stamps",
            searchQuery = null,
        )

        assertEquals(3, stack.size)
        val inventoryDest = assertIs<AppDestination.Inventory>(stack.currentDestination)
        assertEquals("id:\"inv-99\"", inventoryDest.initialSearchQuery)
        assertEquals("stamps", inventoryDest.initialCategoryId)
        assertTrue(inventoryDest.clearThemeFilter)

        val returnDest = assertIs<AppDestination.ItemDetails>(inventoryDest.returnDestination)
        assertEquals(ItemDetailsTab.Inventory, returnDest.initialTab)
        assertEquals(returnDest, stack.stack[1])
    }

    @Test
    fun openInventoryFromItemDetails_usesExplicitSearchQueryWhenProvided() {
        val itemDetails = AppDestination.ItemDetails(itemId = "ref-1")
        val stack = NavigationStack(itemDetails)

        openInventoryFromItemDetails(
            navigationStack = stack,
            dest = itemDetails,
            invId = "inv-1",
            categoryId = null,
            searchQuery = "status:OWNED",
        )

        val inventoryDest = assertIs<AppDestination.Inventory>(stack.currentDestination)
        assertEquals("status:OWNED", inventoryDest.initialSearchQuery)
    }

    @Test
    fun openValuationFromItemDetails_withInventoryId_selectsValuationTabAndIncrementsRequestId() {
        val itemDetails = AppDestination.ItemDetails(itemId = "ref-1", openRequestId = 4L)
        val stack = NavigationStack(itemDetails)

        openValuationFromItemDetails(
            navigationStack = stack,
            dest = itemDetails,
            categoryId = "stamps",
            workbenchTab = ValuationWorkbenchTab.COMPARABLE_SALES,
            returnTab = ItemDetailsTab.Inventory,
            invId = "inv-12",
        )

        val workbenchDest = assertIs<AppDestination.ValuationWorkbench>(stack.currentDestination)
        assertEquals("stamps", workbenchDest.initialCategoryId)
        assertEquals(ValuationWorkbenchTab.COMPARABLE_SALES, workbenchDest.initialTab)

        val returnDest = assertIs<AppDestination.ItemDetails>(workbenchDest.returnDestination)
        assertEquals(ItemDetailsTab.Inventory, returnDest.initialTab)
        assertEquals("inv-12", returnDest.initialInventoryItemIdToEdit)
        assertEquals(InventoryAllocationTab.VALUATION.tabIndex, returnDest.initialAllocationTabIndex)
        assertEquals(5L, returnDest.openRequestId)
        assertEquals(returnDest, stack.stack[0])
    }

    @Test
    fun openValuationFromItemDetails_withoutInventoryId_keepsRequestIdAndUsesDetailsTab() {
        val itemDetails = AppDestination.ItemDetails(itemId = "ref-1", openRequestId = 4L)
        val stack = NavigationStack(itemDetails)

        openValuationFromItemDetails(
            navigationStack = stack,
            dest = itemDetails,
            categoryId = "coins",
            workbenchTab = ValuationWorkbenchTab.NEEDS_ATTENTION,
            returnTab = ItemDetailsTab.Details,
            invId = null,
        )

        val workbenchDest = assertIs<AppDestination.ValuationWorkbench>(stack.currentDestination)
        val returnDest = assertIs<AppDestination.ItemDetails>(workbenchDest.returnDestination)
        assertNull(returnDest.initialInventoryItemIdToEdit)
        assertEquals(InventoryAllocationTab.DETAILS.tabIndex, returnDest.initialAllocationTabIndex)
        assertEquals(4L, returnDest.openRequestId)
    }
}
