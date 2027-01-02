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

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.ui.navigation.AppDestination
import org.edranor.omnix.ui.navigation.InventoryAllocationTab
import org.edranor.omnix.ui.navigation.NavigationStack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class AppHelpersTest {
    @Test
    fun navigateFromAppShell_resetsStackAndPreservesCatalogParameters() {
        val stack = NavigationStack(AppDestination.Catalog)
        stack.navigateTo(AppDestination.Settings)
        stack.navigateTo(AppDestination.ReferenceData)

        val filteredCatalog =
            AppDestination.Catalog(
                initialSearchQuery = "set:\"Birds\"",
                initialCategoryId = "stamps",
                clearThemeFilter = true,
            )

        navigateFromAppShell(stack, filteredCatalog)

        assertEquals(1, stack.size)
        assertEquals(filteredCatalog, stack.currentDestination)
    }

    @Test
    fun navigateFromAppShell_resetsStackForDefaultCatalog() {
        val stack = NavigationStack(AppDestination.Catalog)
        stack.navigateTo(AppDestination.Settings)

        navigateFromAppShell(stack, AppDestination.Catalog)

        assertEquals(1, stack.size)
        assertEquals(AppDestination.Catalog, stack.currentDestination)
    }

    @Test
    fun navigateFromAppShell_pushesNonCatalogDestinations() {
        val stack = NavigationStack(AppDestination.Catalog)

        navigateFromAppShell(stack, AppDestination.Settings)

        assertEquals(2, stack.size)
        assertEquals(AppDestination.Settings, stack.currentDestination)
    }

    @Test
    fun templatesDestinationFrom_preservesPageSetEditorAndPageSetId() {
        val pageSetEditor =
            AppDestination.PageSetEditor(
                pageSetId = "ps-42",
                returnDestination = AppDestination.Catalog,
            )

        val templatesDest = templatesDestinationFrom(pageSetEditor)

        assertEquals(pageSetEditor, templatesDest.returnDestination)

        val singleEntryStack = NavigationStack(templatesDest)
        singleEntryStack.popBack(fallback = templatesDest.returnDestination)
        assertEquals(pageSetEditor, singleEntryStack.currentDestination)
    }

    @Test
    fun initializeBundledPlugins_executesExtractThenSyncInOrder() =
        runTest {
            val calls = mutableListOf<String>()
            var capturedError: Exception? = null

            initializeBundledPlugins(
                extractPlugins = { calls.add("extract") },
                syncBuiltInCategories = { calls.add("sync") },
                onError = { capturedError = it },
            )

            assertEquals(listOf("extract", "sync"), calls)
            assertNull(capturedError)
        }

    @Test
    fun initializeBundledPlugins_catchesExceptionsWithoutCrashing() =
        runTest {
            var capturedError: Exception? = null
            var syncCalled = false

            initializeBundledPlugins(
                extractPlugins = { throw IllegalStateException("disk full") },
                syncBuiltInCategories = { syncCalled = true },
                onError = { capturedError = it },
            )

            assertEquals("disk full", capturedError?.message)
            assertEquals(false, syncCalled)
        }

    @Test
    fun initializeBundledPlugins_rethrowsCancellationException() =
        runTest {
            var errorHandlerCalled = false

            assertFailsWith<CancellationException> {
                initializeBundledPlugins(
                    extractPlugins = { throw CancellationException("cancelled") },
                    syncBuiltInCategories = {},
                    onError = { errorHandlerCalled = true },
                )
            }

            assertEquals(false, errorHandlerCalled)
        }

    @Test
    fun inventoryAllocationTab_matchesExpectedIndices() {
        assertEquals(0, InventoryAllocationTab.DETAILS.tabIndex)
        assertEquals(1, InventoryAllocationTab.FINANCIALS.tabIndex)
        assertEquals(2, InventoryAllocationTab.VALUATION.tabIndex)
        assertEquals(3, InventoryAllocationTab.CERTIFICATION.tabIndex)
    }

    @Test
    fun resolveValuationActiveCategoryId_prefersExplicitInitialCategory() {
        val result =
            resolveValuationActiveCategoryId(
                initialCategoryId = "coins",
                returnDestination = AppDestination.Inventory(),
                catalogActiveCategoryId = "stamps",
                inventoryActiveCategoryId = "banknotes",
            )
        assertEquals("coins", result)
    }

    @Test
    fun resolveValuationActiveCategoryId_fromInventoryPrefersInventoryThenCatalog() {
        assertEquals(
            "banknotes",
            resolveValuationActiveCategoryId(
                initialCategoryId = null,
                returnDestination = AppDestination.Inventory(),
                catalogActiveCategoryId = "stamps",
                inventoryActiveCategoryId = "banknotes",
            ),
        )
        assertEquals(
            "stamps",
            resolveValuationActiveCategoryId(
                initialCategoryId = null,
                returnDestination = AppDestination.Inventory(),
                catalogActiveCategoryId = "stamps",
                inventoryActiveCategoryId = null,
            ),
        )
    }

    @Test
    fun resolveValuationActiveCategoryId_fromCatalogPrefersCatalogThenInventory() {
        assertEquals(
            "stamps",
            resolveValuationActiveCategoryId(
                initialCategoryId = null,
                returnDestination = AppDestination.Catalog,
                catalogActiveCategoryId = "stamps",
                inventoryActiveCategoryId = "banknotes",
            ),
        )
        assertEquals(
            "banknotes",
            resolveValuationActiveCategoryId(
                initialCategoryId = null,
                returnDestination = null,
                catalogActiveCategoryId = null,
                inventoryActiveCategoryId = "banknotes",
            ),
        )
        assertNull(
            resolveValuationActiveCategoryId(
                initialCategoryId = null,
                returnDestination = AppDestination.Catalog,
                catalogActiveCategoryId = null,
                inventoryActiveCategoryId = null,
            ),
        )
    }

    @Test
    fun appHostActions_defaultsAreSafeNoOps() {
        val actions = AppHostActions()
        assertEquals(false, actions.onImportRequested())
        assertNull(actions.onSwitchDatabaseRequested)
        assertNull(actions.onDeleteDatabaseRequested)
        assertNull(actions.onExitRequested)
        assertNull(actions.onSelectDirectory)
        assertNull(actions.onSelectFile)
    }
}
