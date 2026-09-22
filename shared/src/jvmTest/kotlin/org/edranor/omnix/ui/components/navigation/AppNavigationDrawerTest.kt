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

package org.edranor.omnix.ui.components.navigation

import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.edranor.omnix.ui.navigation.AppDestination
import org.edranor.omnix.ui.navigation.NavigationStack
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@Suppress("DEPRECATION")
class AppNavigationDrawerTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testAppNavigationDrawer_closeButtonClosesDrawer() {
        val drawerState = DrawerState(initialValue = DrawerValue.Open)

        composeTestRule.setContent {
            AppNavigationDrawer(
                drawerState = drawerState,
                currentDestination = AppDestination.Catalog,
                onNavigate = {},
                onImportRequested = { true },
                onBulkImageImportRequested = {},
                onExportRequested = {},
                onBackupRequested = {},
                onRestoreRequested = {},
                onSwitchDatabaseRequested = {},
                onDeleteDatabaseRequested = {},
                onShowAboutDialog = {},
                onShowCoreSchemaEditor = {},
                onShowImportOverridesEditor = {},
                onExitRequested = {},
            ) {
                Text("Main Content")
            }
        }

        assertTrue(drawerState.isOpen)
        composeTestRule.onNodeWithContentDescription("Close Menu").performClick()
        composeTestRule.waitForIdle()
        assertTrue(drawerState.isClosed)
    }

    @Test
    fun testAppNavigationDrawer_navigationItemsInvokeCallbackAndCloseDrawer() {
        var navigatedDestination: AppDestination? = null
        val drawerState = DrawerState(initialValue = DrawerValue.Open)

        composeTestRule.setContent {
            AppNavigationDrawer(
                drawerState = drawerState,
                currentDestination = AppDestination.Catalog,
                onNavigate = { navigatedDestination = it },
                onImportRequested = { true },
                onBulkImageImportRequested = {},
                onExportRequested = {},
                onBackupRequested = {},
                onRestoreRequested = {},
                onSwitchDatabaseRequested = null,
                onDeleteDatabaseRequested = null,
                onShowAboutDialog = {},
                onShowCoreSchemaEditor = {},
                onShowImportOverridesEditor = {},
                onExitRequested = null,
            ) {
                Text("Main Content")
            }
        }

        composeTestRule.onNodeWithText("Inventory").performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppDestination.Inventory, navigatedDestination)
        assertTrue(drawerState.isClosed)
    }

    @Test
    fun testAppNavigationDrawer_pageSetsSubmenuNavigation() {
        var navigatedDestination: AppDestination? = null
        val drawerState = DrawerState(initialValue = DrawerValue.Open)

        composeTestRule.setContent {
            AppNavigationDrawer(
                drawerState = drawerState,
                currentDestination = AppDestination.Catalog,
                onNavigate = { navigatedDestination = it },
                onImportRequested = { true },
                onBulkImageImportRequested = {},
                onExportRequested = {},
                onBackupRequested = {},
                onRestoreRequested = {},
                onSwitchDatabaseRequested = null,
                onDeleteDatabaseRequested = null,
                onShowAboutDialog = {},
                onShowCoreSchemaEditor = {},
                onShowImportOverridesEditor = {},
                onExitRequested = null,
            ) {
                Text("Main Content")
            }
        }

        // Expand Page Sets submenu
        composeTestRule.onNodeWithText("Page Sets & Reports").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Page Sets").performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppDestination.PageSets, navigatedDestination)
        assertTrue(drawerState.isClosed)
    }

    @Test
    fun testAppNavigationDrawer_pageTemplatesNavigation() {
        var navigatedDestination: AppDestination? = null
        val drawerState = DrawerState(initialValue = DrawerValue.Open)

        composeTestRule.setContent {
            AppNavigationDrawer(
                drawerState = drawerState,
                currentDestination = AppDestination.Catalog,
                onNavigate = { navigatedDestination = it },
                onImportRequested = { true },
                onBulkImageImportRequested = {},
                onExportRequested = {},
                onBackupRequested = {},
                onRestoreRequested = {},
                onSwitchDatabaseRequested = null,
                onDeleteDatabaseRequested = null,
                onShowAboutDialog = {},
                onShowCoreSchemaEditor = {},
                onShowImportOverridesEditor = {},
                onExitRequested = null,
            ) {
                Text("Main Content")
            }
        }

        composeTestRule.onNodeWithText("Page Sets & Reports").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Page Templates").performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppDestination.Templates(returnDestination = AppDestination.Catalog), navigatedDestination)
        assertTrue(drawerState.isClosed)
    }

    @Test
    fun testAppNavigationDrawer_databaseActionsTriggerCallbacksAndCloseDrawer() {
        var importInvoked = false
        val drawerState = DrawerState(initialValue = DrawerValue.Open)

        composeTestRule.setContent {
            AppNavigationDrawer(
                drawerState = drawerState,
                currentDestination = AppDestination.Catalog,
                onNavigate = {},
                onImportRequested = {
                    importInvoked = true
                    true
                },
                onBulkImageImportRequested = {},
                onExportRequested = {},
                onBackupRequested = {},
                onRestoreRequested = {},
                onSwitchDatabaseRequested = {},
                onDeleteDatabaseRequested = {},
                onShowAboutDialog = {},
                onShowCoreSchemaEditor = {},
                onShowImportOverridesEditor = {},
                onExitRequested = null,
            ) {
                Text("Main Content")
            }
        }

        // Expand Database menu
        composeTestRule.onNodeWithText("Database").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Import Data...").performClick()
        composeTestRule.waitForIdle()
        assertTrue(importInvoked)
        assertTrue(drawerState.isClosed)
    }

    @Test
    fun testAppNavigationDrawer_databaseSecondaryActions() {
        var actionTriggered: String? = null
        val drawerState = DrawerState(initialValue = DrawerValue.Open)

        composeTestRule.setContent {
            AppNavigationDrawer(
                drawerState = drawerState,
                currentDestination = AppDestination.Catalog,
                onNavigate = {},
                onImportRequested = { true },
                onBulkImageImportRequested = { actionTriggered = "bulkImport" },
                onExportRequested = { actionTriggered = "export" },
                onBackupRequested = { actionTriggered = "backup" },
                onRestoreRequested = { actionTriggered = "restore" },
                onSwitchDatabaseRequested = { actionTriggered = "switchDb" },
                onDeleteDatabaseRequested = { actionTriggered = "deleteDb" },
                onShowAboutDialog = {},
                onShowCoreSchemaEditor = {},
                onShowImportOverridesEditor = {},
                onExitRequested = null,
            ) {
                Text("Main Content")
            }
        }

        composeTestRule.onNodeWithText("Database").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Bulk Import Images...").performClick()
        composeTestRule.waitForIdle()
        assertEquals("bulkImport", actionTriggered)
        assertTrue(drawerState.isClosed)
    }

    @Test
    fun testAppNavigationDrawer_configurationAndAdvancedActionsCloseDrawer() {
        var coreSchemaInvoked = false
        val drawerState = DrawerState(initialValue = DrawerValue.Open)

        composeTestRule.setContent {
            AppNavigationDrawer(
                drawerState = drawerState,
                currentDestination = AppDestination.Catalog,
                onNavigate = {},
                onImportRequested = { true },
                onBulkImageImportRequested = {},
                onExportRequested = {},
                onBackupRequested = {},
                onRestoreRequested = {},
                onSwitchDatabaseRequested = null,
                onDeleteDatabaseRequested = null,
                onShowAboutDialog = {},
                onShowCoreSchemaEditor = { coreSchemaInvoked = true },
                onShowImportOverridesEditor = {},
                onExitRequested = null,
            ) {
                Text("Main Content")
            }
        }

        // Expand Configuration menu
        composeTestRule.onNodeWithText("Configuration").performClick()
        composeTestRule.waitForIdle()

        // Expand Advanced submenu
        composeTestRule.onNodeWithText("Advanced").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Default Item Fields...").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(coreSchemaInvoked)
        assertTrue(drawerState.isClosed)
    }

    @Test
    fun testAppNavigationDrawer_importOverridesActionClosesDrawer() {
        var importOverridesInvoked = false
        val drawerState = DrawerState(initialValue = DrawerValue.Open)

        composeTestRule.setContent {
            AppNavigationDrawer(
                drawerState = drawerState,
                currentDestination = AppDestination.Catalog,
                onNavigate = {},
                onImportRequested = { true },
                onBulkImageImportRequested = {},
                onExportRequested = {},
                onBackupRequested = {},
                onRestoreRequested = {},
                onSwitchDatabaseRequested = null,
                onDeleteDatabaseRequested = null,
                onShowAboutDialog = {},
                onShowCoreSchemaEditor = {},
                onShowImportOverridesEditor = { importOverridesInvoked = true },
                onExitRequested = null,
            ) {
                Text("Main Content")
            }
        }

        composeTestRule.onNodeWithText("Configuration").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Advanced").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Import Overrides (Global)...").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(importOverridesInvoked)
        assertTrue(drawerState.isClosed)
    }

    @Test
    fun testAppNavigationDrawer_aboutAndExitActionsCloseDrawer() {
        var aboutInvoked = false
        var exitInvoked = false
        val drawerState = DrawerState(initialValue = DrawerValue.Open)

        composeTestRule.setContent {
            AppNavigationDrawer(
                drawerState = drawerState,
                currentDestination = AppDestination.Catalog,
                onNavigate = {},
                onImportRequested = { true },
                onBulkImageImportRequested = {},
                onExportRequested = {},
                onBackupRequested = {},
                onRestoreRequested = {},
                onSwitchDatabaseRequested = null,
                onDeleteDatabaseRequested = null,
                onShowAboutDialog = { aboutInvoked = true },
                onShowCoreSchemaEditor = {},
                onShowImportOverridesEditor = {},
                onExitRequested = { exitInvoked = true },
            ) {
                Text("Main Content")
            }
        }

        composeTestRule.onNodeWithText("About").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(aboutInvoked)
        assertTrue(drawerState.isClosed)
    }

    @Test
    fun testAppNavigationDrawer_exitActionClosesDrawer() {
        var exitInvoked = false
        val drawerState = DrawerState(initialValue = DrawerValue.Open)

        composeTestRule.setContent {
            AppNavigationDrawer(
                drawerState = drawerState,
                currentDestination = AppDestination.Catalog,
                onNavigate = {},
                onImportRequested = { true },
                onBulkImageImportRequested = {},
                onExportRequested = {},
                onBackupRequested = {},
                onRestoreRequested = {},
                onSwitchDatabaseRequested = null,
                onDeleteDatabaseRequested = null,
                onShowAboutDialog = {},
                onShowCoreSchemaEditor = {},
                onShowImportOverridesEditor = {},
                onExitRequested = { exitInvoked = true },
            ) {
                Text("Main Content")
            }
        }

        composeTestRule.onNodeWithText("Exit Omnix").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(exitInvoked)
        assertTrue(drawerState.isClosed)
    }

    @Test
    fun testDrawerNavigationDestinationSelection() {
        val nav = NavigationStack(AppDestination.Catalog)

        // Select PageSets
        nav.navigateTo(AppDestination.PageSets)
        assertEquals(AppDestination.PageSets, nav.currentDestination)

        // Select ReferenceData
        nav.navigateTo(AppDestination.ReferenceData)
        assertEquals(AppDestination.ReferenceData, nav.currentDestination)

        // Select DefaultGrading
        nav.navigateTo(AppDestination.DefaultGrading)
        assertEquals(AppDestination.DefaultGrading, nav.currentDestination)

        // Select BlueprintManager
        nav.navigateTo(AppDestination.BlueprintManager)
        assertEquals(AppDestination.BlueprintManager, nav.currentDestination)

        // Select Settings
        nav.navigateTo(AppDestination.Settings)
        assertEquals(AppDestination.Settings, nav.currentDestination)

        // Back-stack allows returning step by step
        assertTrue(nav.popBack())
        assertEquals(AppDestination.BlueprintManager, nav.currentDestination)
        assertTrue(nav.popBack())
        assertEquals(AppDestination.DefaultGrading, nav.currentDestination)
        assertTrue(nav.popBack())
        assertEquals(AppDestination.ReferenceData, nav.currentDestination)
        assertTrue(nav.popBack())
        assertEquals(AppDestination.PageSets, nav.currentDestination)
        assertTrue(nav.popBack())
        assertEquals(AppDestination.Catalog, nav.currentDestination)
        assertFalse(nav.popBack())
    }
}
