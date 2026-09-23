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

@Suppress("DEPRECATION")
class NavigationStackTest {
    @Test
    fun testInitialState() {
        val nav = NavigationStack()
        assertEquals(AppDestination.Catalog, nav.currentDestination)
        assertEquals(listOf(AppDestination.Catalog), nav.stack)
        assertEquals(1, nav.size)
        assertFalse(nav.canPopBack)

        val customNav = NavigationStack(AppDestination.Inventory)
        assertEquals(AppDestination.Inventory, customNav.currentDestination)
        assertEquals(listOf(AppDestination.Inventory), customNav.stack)
        assertEquals(1, customNav.size)
        assertFalse(customNav.canPopBack)
    }

    @Test
    fun testNavigateToPushesDestinations() {
        val nav = NavigationStack()
        nav.navigateTo(AppDestination.Inventory)
        assertEquals(AppDestination.Inventory, nav.currentDestination)
        assertEquals(2, nav.size)
        assertTrue(nav.canPopBack)
        assertEquals(listOf(AppDestination.Catalog, AppDestination.Inventory), nav.stack)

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
        assertEquals(listOf(AppDestination.Catalog), nav.stack)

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

        nav.resetTo(AppDestination.Inventory)
        assertEquals(AppDestination.Inventory, nav.currentDestination)
        assertEquals(1, nav.size)
        assertEquals(listOf(AppDestination.Inventory), nav.stack)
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
        assertEquals(listOf(AppDestination.Catalog, AppDestination.Settings), nav.stack)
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
        nav.navigateTo(AppDestination.Inventory)
        nav.navigateTo(
            AppDestination.ItemDetails(
                itemId = "inv-item-1",
                startInEditMode = true,
                source = ItemDetailsSource.Inventory,
            ),
        )

        assertEquals(3, nav.size)
        assertTrue(nav.popBack(fallback = AppDestination.Catalog))
        assertEquals(AppDestination.Inventory, nav.currentDestination)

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

        nav.replaceCurrent(AppDestination.Inventory)
        assertEquals(1, nav.size)
        assertEquals(AppDestination.Inventory, nav.currentDestination)

        nav.replaceCurrent(AppDestination.Catalog)
        assertEquals(1, nav.size)
        assertEquals(AppDestination.Catalog, nav.currentDestination)

        nav.replaceCurrent(AppDestination.Inventory)
        assertEquals(1, nav.size)
        assertEquals(AppDestination.Inventory, nav.currentDestination)

        assertFalse(nav.canPopBack)
    }
}
