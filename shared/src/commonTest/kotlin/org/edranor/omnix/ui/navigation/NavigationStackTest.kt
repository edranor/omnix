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

package org.edranor.omnix.ui.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NavigationStackTest {
    @Test
    fun testInitialState() {
        val nav = NavigationStack()
        assertEquals(AppDestination.Catalog, nav.currentDestination)
        assertEquals(listOf(AppDestination.Catalog), nav.stack.toList())
        assertEquals(1, nav.size)
        assertFalse(nav.canPopBack)

        val customNav = NavigationStack(AppDestination.Inventory())
        assertEquals(AppDestination.Inventory(), customNav.currentDestination)
        assertEquals(listOf(AppDestination.Inventory()), customNav.stack.toList())
        assertEquals(1, customNav.size)
        assertFalse(customNav.canPopBack)
    }

    @Test
    fun testNavigateToPushesDestinations() {
        val nav = NavigationStack()
        nav.navigateTo(AppDestination.Inventory())
        assertEquals(AppDestination.Inventory(), nav.currentDestination)
        assertEquals(2, nav.size)
        assertTrue(nav.canPopBack)
        assertEquals(listOf(AppDestination.Catalog, AppDestination.Inventory()), nav.stack.toList())

        nav.navigateTo(AppDestination.Settings)
        assertEquals(AppDestination.Settings, nav.currentDestination)
        assertEquals(3, nav.size)
        assertTrue(nav.canPopBack)
    }

    @Test
    fun testNavigateToIgnoresConsecutiveDuplicates() {
        val nav = NavigationStack()
        nav.navigateTo(AppDestination.Catalog)
        assertEquals(1, nav.size)
        assertEquals(listOf(AppDestination.Catalog), nav.stack.toList())

        nav.navigateTo(AppDestination.Settings)
        nav.navigateTo(AppDestination.Settings)
        assertEquals(2, nav.size)
        assertEquals(AppDestination.Settings, nav.currentDestination)
    }

    @Test
    fun testPopBackWithMultipleItems() {
        val nav = NavigationStack()
        nav.navigateTo(AppDestination.PageSets)
        nav.navigateTo(AppDestination.PageSetEditor("ps-1"))
        assertEquals(3, nav.size)

        val poppedFirst = nav.popBack()
        assertTrue(poppedFirst)
        assertEquals(AppDestination.PageSets, nav.currentDestination)
        assertEquals(2, nav.size)

        val poppedSecond = nav.popBack()
        assertTrue(poppedSecond)
        assertEquals(AppDestination.Catalog, nav.currentDestination)
        assertEquals(1, nav.size)
        assertFalse(nav.canPopBack)
    }

    @Test
    fun testPopBackAtBaseWithoutFallback() {
        val nav = NavigationStack()
        val popped = nav.popBack()
        assertFalse(popped)
        assertEquals(AppDestination.Catalog, nav.currentDestination)
        assertEquals(1, nav.size)
    }

    @Test
    fun testPopBackAtBaseWithFallback() {
        val nav = NavigationStack(AppDestination.ReferenceData)
        val popped = nav.popBack(fallback = AppDestination.Catalog)
        assertTrue(popped)
        assertEquals(AppDestination.Catalog, nav.currentDestination)
        assertEquals(1, nav.size)
    }

    @Test
    fun testPopBackAtBaseWithSameFallback() {
        val nav = NavigationStack(AppDestination.Catalog)
        val popped = nav.popBack(fallback = AppDestination.Catalog)
        assertFalse(popped)
        assertEquals(AppDestination.Catalog, nav.currentDestination)
        assertEquals(1, nav.size)
    }

    @Test
    fun testResetTo() {
        val nav = NavigationStack()
        nav.navigateTo(AppDestination.Settings)
        nav.navigateTo(AppDestination.TransformationRules)
        assertEquals(3, nav.size)

        nav.resetTo(AppDestination.Inventory())
        assertEquals(AppDestination.Inventory(), nav.currentDestination)
        assertEquals(1, nav.size)
        assertEquals(listOf(AppDestination.Inventory()), nav.stack.toList())
        assertFalse(nav.canPopBack)
    }

    @Test
    fun testReplaceCurrent() {
        val nav = NavigationStack()
        nav.navigateTo(AppDestination.PageSets)
        assertEquals(2, nav.size)

        nav.replaceCurrent(AppDestination.Settings)
        assertEquals(AppDestination.Settings, nav.currentDestination)
        assertEquals(2, nav.size)
        assertEquals(listOf(AppDestination.Catalog, AppDestination.Settings), nav.stack.toList())
    }

    @Test
    fun testDeepWorkflowNavigation() {
        val nav = NavigationStack()
        val pageEditorDest = AppDestination.PageEditor("page-1", "ps-1")

        nav.navigateTo(AppDestination.PageSets)
        nav.navigateTo(AppDestination.PageSetEditor("ps-1"))
        nav.navigateTo(pageEditorDest)
        nav.navigateTo(AppDestination.ItemDetails("item-1"))

        assertEquals(5, nav.size)
        assertEquals(AppDestination.ItemDetails("item-1"), nav.currentDestination)

        assertTrue(nav.popBack(fallback = AppDestination.Catalog))
        assertEquals(pageEditorDest, nav.currentDestination)

        assertTrue(nav.popBack(fallback = AppDestination.PageSetEditor("ps-1")))
        assertEquals(AppDestination.PageSetEditor("ps-1"), nav.currentDestination)

        assertTrue(nav.popBack(fallback = AppDestination.PageSets))
        assertEquals(AppDestination.PageSets, nav.currentDestination)

        assertTrue(nav.popBack(fallback = AppDestination.Catalog))
        assertEquals(AppDestination.Catalog, nav.currentDestination)

        assertFalse(nav.popBack(fallback = AppDestination.Catalog))
    }

    @Test
    fun testInventoryWorkflowNavigation() {
        val nav = NavigationStack()
        nav.navigateTo(AppDestination.Inventory())
        nav.navigateTo(
            AppDestination.ItemDetails(
                itemId = "inv-item-1",
                startInEditMode = true,
                source = ItemDetailsSource.Inventory,
            ),
        )

        assertEquals(3, nav.size)
        assertTrue(nav.popBack(fallback = AppDestination.Catalog))
        assertEquals(AppDestination.Inventory(), nav.currentDestination)

        assertTrue(nav.popBack(fallback = AppDestination.Catalog))
        assertEquals(AppDestination.Catalog, nav.currentDestination)
    }

    @Test
    fun testItemDetailsAtStackBasePopsToFallback() {
        val nav =
            NavigationStack(
                AppDestination.ItemDetails(
                    itemId = "item-base",
                    source = ItemDetailsSource.Catalog,
                ),
            )
        assertEquals(1, nav.size)
        assertTrue(nav.popBack(fallback = AppDestination.Catalog))
        assertEquals(AppDestination.Catalog, nav.currentDestination)
    }

    @Test
    fun testQuickSwitchDoesNotGrowStack() {
        val nav = NavigationStack()
        assertEquals(1, nav.size)
        assertEquals(AppDestination.Catalog, nav.currentDestination)

        nav.replaceCurrent(AppDestination.Inventory())
        assertEquals(1, nav.size)
        assertEquals(AppDestination.Inventory(), nav.currentDestination)

        nav.replaceCurrent(AppDestination.Catalog)
        assertEquals(1, nav.size)
        assertEquals(AppDestination.Catalog, nav.currentDestination)

        nav.replaceCurrent(AppDestination.Inventory())
        assertEquals(1, nav.size)
        assertEquals(AppDestination.Inventory(), nav.currentDestination)

        assertFalse(nav.canPopBack)
    }

    @Test
    fun testInventoryWithReturnDestinationPopsBackToItemDetails() {
        val nav = NavigationStack(AppDestination.Catalog)
        val itemDetails = AppDestination.ItemDetails(itemId = "item-123")
        nav.navigateTo(itemDetails)
        assertEquals(2, nav.size)
        assertEquals(itemDetails, nav.currentDestination)

        val inventoryDest =
            AppDestination.Inventory(
                initialSearchQuery = "code:123",
                returnDestination = itemDetails,
            )
        assertTrue(inventoryDest.hasInitialFilter)
        assertTrue(inventoryDest.hasReturnPath)
        assertFalse(AppDestination.Inventory().hasInitialFilter)
        assertFalse(AppDestination.Inventory().hasReturnPath)
        nav.navigateTo(inventoryDest)
        assertEquals(3, nav.size)
        assertEquals(inventoryDest, nav.currentDestination)

        assertTrue(nav.popBack(fallback = inventoryDest.returnDestination ?: AppDestination.Catalog))
        assertEquals(2, nav.size)
        assertEquals(itemDetails.copy(initialTab = ItemDetailsTab.Inventory), nav.currentDestination)

        assertTrue(nav.popBack(fallback = AppDestination.Catalog))
        assertEquals(1, nav.size)
        assertEquals(AppDestination.Catalog, nav.currentDestination)
    }

    @Test
    fun testItemDetailsDefaultInitialTab() {
        val catalogItemDetails = AppDestination.ItemDetails(itemId = "item-cat")
        assertEquals(ItemDetailsSource.Catalog, catalogItemDetails.source)
        assertEquals(ItemDetailsTab.Details, catalogItemDetails.initialTab)

        val inventoryItemDetails =
            AppDestination.ItemDetails(
                itemId = "item-inv",
                source = ItemDetailsSource.Inventory,
            )
        assertEquals(ItemDetailsSource.Inventory, inventoryItemDetails.source)
        assertEquals(ItemDetailsTab.Inventory, inventoryItemDetails.initialTab)

        val explicitTabDetails =
            AppDestination.ItemDetails(
                itemId = "item-explicit",
                initialTab = ItemDetailsTab.Inventory,
            )
        assertEquals(ItemDetailsTab.Inventory, explicitTabDetails.initialTab)
    }

    @Test
    fun testInventoryReturnDestinationUpdatesItemDetailsTabToInventory() {
        val nav = NavigationStack(AppDestination.Catalog)
        val itemDetails = AppDestination.ItemDetails(itemId = "item-123")
        nav.navigateTo(itemDetails)
        assertEquals(ItemDetailsTab.Details, (nav.currentDestination as AppDestination.ItemDetails).initialTab)

        val returnDest = itemDetails.copy(initialTab = ItemDetailsTab.Inventory)
        val inventoryDest =
            AppDestination.Inventory(
                initialSearchQuery = "code:123",
                returnDestination = returnDest,
            )
        nav.navigateTo(inventoryDest)
        assertEquals(inventoryDest, nav.currentDestination)

        assertTrue(nav.popBack(fallback = inventoryDest.returnDestination ?: AppDestination.Catalog))
        val current = nav.currentDestination as AppDestination.ItemDetails
        assertEquals("item-123", current.itemId)
        assertEquals(ItemDetailsTab.Inventory, current.initialTab)
    }

    @Test
    fun testInventoryReturnToItemDetailsViaReplaceCurrent() {
        val nav = NavigationStack(AppDestination.Catalog)
        val itemDetails = AppDestination.ItemDetails(itemId = "item-456")
        nav.navigateTo(itemDetails)

        val returnDest = itemDetails.copy(initialTab = ItemDetailsTab.Inventory)
        nav.replaceCurrent(returnDest)
        val inventoryDest =
            AppDestination.Inventory(
                initialSearchQuery = "code:456",
                returnDestination = returnDest,
            )
        nav.navigateTo(inventoryDest)

        assertTrue(nav.popBack(fallback = inventoryDest.returnDestination ?: AppDestination.Catalog))
        val current = nav.currentDestination as AppDestination.ItemDetails
        assertEquals("item-456", current.itemId)
        assertEquals(ItemDetailsTab.Inventory, current.initialTab)
    }

    @Test
    fun testInventoryAtBaseWithReturnDestinationPopsBackToItemDetailsWithInventoryTab() {
        val returnDest =
            AppDestination.ItemDetails(
                itemId = "item-789",
                initialTab = ItemDetailsTab.Inventory,
            )
        val nav =
            NavigationStack(
                AppDestination.Inventory(
                    returnDestination = returnDest,
                ),
            )
        assertEquals(1, nav.size)

        assertTrue(nav.popBack(fallback = returnDest))
        assertEquals(1, nav.size)
        val current = nav.currentDestination as AppDestination.ItemDetails
        assertEquals("item-789", current.itemId)
        assertEquals(ItemDetailsTab.Inventory, current.initialTab)
    }

    @Test
    fun testPoppingInventoryWithoutFallbackUpdatesRevealedItemDetailsToInventoryTab() {
        val nav = NavigationStack(AppDestination.Catalog)
        val itemDetails = AppDestination.ItemDetails(itemId = "item-no-fallback", initialTab = ItemDetailsTab.Details)
        nav.navigateTo(itemDetails)
        assertEquals(ItemDetailsTab.Details, (nav.currentDestination as AppDestination.ItemDetails).initialTab)

        nav.navigateTo(AppDestination.Inventory())
        assertEquals(AppDestination.Inventory(), nav.currentDestination)

        assertTrue(nav.popBack())
        val current = nav.currentDestination as AppDestination.ItemDetails
        assertEquals("item-no-fallback", current.itemId)
        assertEquals(ItemDetailsTab.Inventory, current.initialTab)
    }

    @Test
    fun testPoppingInventoryWithNonItemDetailsFallbackUpdatesRevealedItemDetailsToInventoryTab() {
        val nav = NavigationStack(AppDestination.Catalog)
        val itemDetails = AppDestination.ItemDetails(itemId = "item-filter", initialTab = ItemDetailsTab.Details)
        nav.navigateTo(itemDetails)
        assertEquals(ItemDetailsTab.Details, (nav.currentDestination as AppDestination.ItemDetails).initialTab)

        val inventoryDest = AppDestination.Inventory(initialSearchQuery = "code:filter")
        nav.navigateTo(inventoryDest)

        assertTrue(nav.popBack(fallback = AppDestination.Catalog))
        val current = nav.currentDestination as AppDestination.ItemDetails
        assertEquals("item-filter", current.itemId)
        assertEquals(ItemDetailsTab.Inventory, current.initialTab)
    }

    @Test
    fun testPoppingInventoryAtBaseWithItemDetailsFallbackSetsInventoryTab() {
        val nav = NavigationStack(AppDestination.Inventory())
        val fallback = AppDestination.ItemDetails(itemId = "item-base-fallback", initialTab = ItemDetailsTab.Details)

        assertTrue(nav.popBack(fallback = fallback))
        assertEquals(1, nav.size)
        val current = nav.currentDestination as AppDestination.ItemDetails
        assertEquals("item-base-fallback", current.itemId)
        assertEquals(ItemDetailsTab.Inventory, current.initialTab)
    }

    @Test
    fun testRoundTripFromItemDetailsCatalogsAndInventoryValuationToValuationWorkbench() {
        val nav = NavigationStack(AppDestination.Catalog)
        val itemDetails = AppDestination.ItemDetails(itemId = "item-kgvi", initialTab = ItemDetailsTab.Details)
        nav.navigateTo(itemDetails)

        // Jump from Catalogs tab -> Valuation Assistant (Catalog Pricing) -> Back
        val catalogsReturn = itemDetails.copy(initialTab = ItemDetailsTab.Catalogs)
        nav.replaceCurrent(catalogsReturn)
        nav.navigateTo(
            AppDestination.ValuationWorkbench(
                initialCategoryId = "cat-stamps",
                initialTab = ValuationWorkbenchTab.CATALOG_PRICING,
                returnDestination = catalogsReturn,
            ),
        )
        val workbenchFromCatalogs = nav.currentDestination as AppDestination.ValuationWorkbench
        assertEquals(ValuationWorkbenchTab.CATALOG_PRICING, workbenchFromCatalogs.initialTab)
        assertEquals("cat-stamps", workbenchFromCatalogs.initialCategoryId)

        assertTrue(nav.popBack(fallback = workbenchFromCatalogs.returnDestination ?: AppDestination.Catalog))
        val returnedToCatalogs = nav.currentDestination as AppDestination.ItemDetails
        assertEquals("item-kgvi", returnedToCatalogs.itemId)
        assertEquals(ItemDetailsTab.Catalogs, returnedToCatalogs.initialTab)

        // Jump from Inventory Valuation dialog -> Valuation Assistant (Rules & Batch Apply) -> Back
        val invValuationReturn =
            returnedToCatalogs.copy(
                initialTab = ItemDetailsTab.Inventory,
                initialInventoryItemIdToEdit = "inv-123",
                initialAllocationTabIndex = 2,
                openRequestId = returnedToCatalogs.openRequestId + 1,
            )
        nav.replaceCurrent(invValuationReturn)
        nav.navigateTo(
            AppDestination.ValuationWorkbench(
                initialCategoryId = "cat-stamps",
                initialTab = ValuationWorkbenchTab.RULES_AND_BATCH,
                returnDestination = invValuationReturn,
            ),
        )
        val workbenchFromInv = nav.currentDestination as AppDestination.ValuationWorkbench
        assertEquals(ValuationWorkbenchTab.RULES_AND_BATCH, workbenchFromInv.initialTab)

        assertTrue(nav.popBack(fallback = workbenchFromInv.returnDestination ?: AppDestination.Catalog))
        val returnedToInv = nav.currentDestination as AppDestination.ItemDetails
        assertEquals(ItemDetailsTab.Inventory, returnedToInv.initialTab)
        assertEquals("inv-123", returnedToInv.initialInventoryItemIdToEdit)
        assertEquals(2, returnedToInv.initialAllocationTabIndex)
    }

    @Test
    fun testOrganizeDestinationsNavigateAndPopCleanly() {
        val nav = NavigationStack(AppDestination.Catalog)

        nav.navigateTo(AppDestination.Sections())
        assertEquals(AppDestination.Sections, nav.currentDestination)
        assertEquals(AppDestination.Sections(), nav.currentDestination)

        nav.navigateTo(AppDestination.Themes())
        assertEquals(AppDestination.Themes, nav.currentDestination)
        assertEquals(AppDestination.Themes(), nav.currentDestination)

        nav.navigateTo(AppDestination.Locations())
        assertEquals(AppDestination.Locations, nav.currentDestination)
        assertEquals(AppDestination.Locations(), nav.currentDestination)

        assertTrue(nav.popBack(fallback = AppDestination.Catalog))
        assertEquals(AppDestination.Themes, nav.currentDestination)

        assertTrue(nav.popBack(fallback = AppDestination.Catalog))
        assertEquals(AppDestination.Sections, nav.currentDestination)

        assertTrue(nav.popBack(fallback = AppDestination.Catalog))
        assertEquals(AppDestination.Catalog, nav.currentDestination)
    }
}
