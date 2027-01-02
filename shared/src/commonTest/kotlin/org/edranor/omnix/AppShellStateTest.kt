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

import org.edranor.omnix.core.eventbus.OpenItemEvent
import org.edranor.omnix.ui.navigation.AppDestination
import org.edranor.omnix.ui.navigation.ItemDetailsSource
import org.edranor.omnix.ui.navigation.ItemDetailsTab
import org.edranor.omnix.ui.navigation.NavigationStack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppShellStateTest {
    @Test
    fun openDialog_replacesPreviouslyActiveDialog() {
        val initial = AppShellState()
        val withAbout = initial.openDialog(AppDialog.About)
        assertEquals(AppDialog.About, withAbout.activeDialog)

        val withExport = withAbout.openDialog(AppDialog.Export)
        assertEquals(AppDialog.Export, withExport.activeDialog)

        val dismissed = withExport.dismissDialog()
        assertNull(dismissed.activeDialog)
    }

    @Test
    fun enterCompanionMode_dismissesActiveDialog() {
        val state = AppShellState().openDialog(AppDialog.EZEntry)
        val companionState = state.enterCompanionMode()

        assertTrue(companionState.isCompanionModeActive)
        assertNull(companionState.activeDialog)

        val exited = companionState.exitCompanionMode()
        assertFalse(exited.isCompanionModeActive)
    }

    @Test
    fun handleOpenItemEvent_withReferenceId_navigatesAndClearsCompanionAndDialog() {
        val stack = NavigationStack(AppDestination.Catalog)
        stack.navigateTo(AppDestination.Settings)
        val initialState =
            AppShellState(
                activeDialog = AppDialog.About,
                isCompanionModeActive = true,
            )

        val updated =
            handleOpenItemEvent(
                state = initialState,
                navigationStack = stack,
                event =
                    OpenItemEvent(
                        referenceItemId = "ref-1",
                        inventoryItemId = null,
                        openEditDialog = true,
                        requestId = 7L,
                    ),
            )

        assertFalse(updated.isCompanionModeActive)
        assertNull(updated.activeDialog)
        assertEquals(3, stack.size)
        val dest = assertIs<AppDestination.ItemDetails>(stack.currentDestination)
        assertEquals("ref-1", dest.itemId)
        assertTrue(dest.startInEditMode)
        assertEquals(ItemDetailsSource.Catalog, dest.source)
        assertEquals(ItemDetailsTab.Details, dest.initialTab)
        assertEquals(AppDestination.Settings, dest.returnDestination)
        assertNull(dest.initialInventoryItemIdToEdit)
        assertEquals(7L, dest.openRequestId)
    }

    @Test
    fun handleOpenItemEvent_withReferenceAndInventoryId_targetsInventoryTab() {
        val stack = NavigationStack(AppDestination.Catalog)

        val updated =
            handleOpenItemEvent(
                state = AppShellState(activeDialog = AppDialog.Export),
                navigationStack = stack,
                event =
                    OpenItemEvent(
                        referenceItemId = "ref-2",
                        inventoryItemId = "inv-9",
                        openEditDialog = true,
                        requestId = 11L,
                    ),
            )

        assertNull(updated.activeDialog)
        val dest = assertIs<AppDestination.ItemDetails>(stack.currentDestination)
        assertEquals("ref-2", dest.itemId)
        assertFalse(dest.startInEditMode)
        assertEquals(ItemDetailsSource.Inventory, dest.source)
        assertEquals(ItemDetailsTab.Inventory, dest.initialTab)
        assertEquals("inv-9", dest.initialInventoryItemIdToEdit)
        assertEquals(11L, dest.openRequestId)
    }

    @Test
    fun handleOpenItemEvent_whenAlreadyOnItemDetails_replacesCurrentAndPreservesReturnDestination() {
        val stack = NavigationStack(AppDestination.Catalog)
        stack.navigateTo(
            AppDestination.ItemDetails(
                itemId = "ref-old",
                returnDestination = AppDestination.Inventory(),
            ),
        )

        handleOpenItemEvent(
            state = AppShellState(),
            navigationStack = stack,
            event =
                OpenItemEvent(
                    referenceItemId = "ref-new",
                    inventoryItemId = "inv-5",
                    openEditDialog = false,
                    requestId = 3L,
                ),
        )

        assertEquals(2, stack.size)
        val dest = assertIs<AppDestination.ItemDetails>(stack.currentDestination)
        assertEquals("ref-new", dest.itemId)
        assertEquals(AppDestination.Inventory(), dest.returnDestination)
        assertNull(dest.initialInventoryItemIdToEdit)
    }

    @Test
    fun handleOpenItemEvent_withInventoryIdOnly_opensDirectEditDialogAndLeavesStackUnchanged() {
        val stack = NavigationStack(AppDestination.Catalog)
        val initialState =
            AppShellState(
                activeDialog = AppDialog.MobileSync,
                isCompanionModeActive = true,
            )

        val updated =
            handleOpenItemEvent(
                state = initialState,
                navigationStack = stack,
                event =
                    OpenItemEvent(
                        referenceItemId = "   ",
                        inventoryItemId = "inv-42",
                        openEditDialog = true,
                    ),
            )

        assertFalse(updated.isCompanionModeActive)
        assertEquals(AppDialog.DirectEditInventory("inv-42"), updated.activeDialog)
        assertEquals(1, stack.size)
        assertEquals(AppDestination.Catalog, stack.currentDestination)
    }

    @Test
    fun handleOpenItemEvent_withBlankIds_exitsCompanionAndClearsStaleDialog() {
        val stack = NavigationStack(AppDestination.Catalog)
        val initialState =
            AppShellState(
                activeDialog = AppDialog.About,
                isCompanionModeActive = true,
            )

        val updated =
            handleOpenItemEvent(
                state = initialState,
                navigationStack = stack,
                event = OpenItemEvent(referenceItemId = "", inventoryItemId = " "),
            )

        assertFalse(updated.isCompanionModeActive)
        assertNull(updated.activeDialog)
        assertEquals(1, stack.size)
    }
}
