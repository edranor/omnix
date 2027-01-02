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

/**
 * Global modal dialogs hosted at the application shell level.
 *
 * Modeling them as a sealed hierarchy guarantees at most one global dialog is active at a time.
 */
internal sealed interface AppDialog {
    data object CoreSchemaEditor : AppDialog

    data object ImportOverridesEditor : AppDialog

    data object MobileSync : AppDialog

    data object Export : AppDialog

    data object About : AppDialog

    data object EZEntry : AppDialog

    data class DirectEditInventory(val inventoryItemId: String) : AppDialog
}

/**
 * Consolidated UI state for global dialogs and Companion Mode at the root [App] shell.
 */
internal data class AppShellState(
    val activeDialog: AppDialog? = null,
    val isCompanionModeActive: Boolean = false,
) {
    /** Opens [dialog], replacing any currently active global dialog. */
    fun openDialog(dialog: AppDialog): AppShellState = copy(activeDialog = dialog)

    /** Dismisses the currently active global dialog, if any. */
    fun dismissDialog(): AppShellState = copy(activeDialog = null)

    /** Enters Companion Mode and dismisses any active global dialog. */
    fun enterCompanionMode(): AppShellState =
        copy(
            isCompanionModeActive = true,
            activeDialog = null,
        )

    /** Exits Companion Mode. */
    fun exitCompanionMode(): AppShellState = copy(isCompanionModeActive = false)
}

/**
 * Handles an external [OpenItemEvent] by exiting Companion Mode, clearing stale dialogs,
 * and either navigating to [AppDestination.ItemDetails] or opening [AppDialog.DirectEditInventory].
 */
internal fun handleOpenItemEvent(
    state: AppShellState,
    navigationStack: NavigationStack,
    event: OpenItemEvent,
): AppShellState {
    val refId = event.referenceItemId?.takeIf { it.isNotBlank() }
    val invId = event.inventoryItemId?.takeIf { it.isNotBlank() }

    if (refId != null) {
        val activeDest = navigationStack.currentDestination
        val target =
            AppDestination.ItemDetails(
                itemId = refId,
                startInEditMode = invId == null && event.openEditDialog,
                source = if (invId != null) ItemDetailsSource.Inventory else ItemDetailsSource.Catalog,
                initialTab = if (invId != null) ItemDetailsTab.Inventory else ItemDetailsTab.Details,
                returnDestination =
                    if (activeDest is AppDestination.ItemDetails) {
                        activeDest.returnDestination ?: AppDestination.Catalog
                    } else {
                        activeDest
                    },
                initialInventoryItemIdToEdit = if (event.openEditDialog) invId else null,
                openRequestId = event.requestId,
            )
        if (activeDest is AppDestination.ItemDetails) {
            navigationStack.replaceCurrent(target)
        } else {
            navigationStack.navigateTo(target)
        }
        return state.copy(isCompanionModeActive = false, activeDialog = null)
    }

    if (invId != null) {
        return state.copy(
            isCompanionModeActive = false,
            activeDialog = AppDialog.DirectEditInventory(invId),
        )
    }

    return state.copy(isCompanionModeActive = false, activeDialog = null)
}
