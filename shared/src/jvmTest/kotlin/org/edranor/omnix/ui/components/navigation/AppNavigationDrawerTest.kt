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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import org.edranor.omnix.ui.navigation.AppDestination
import org.edranor.omnix.ui.navigation.NavigationShortcutsMode
import org.edranor.omnix.ui.navigation.NavigationStack
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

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
                databaseActions =
                    DrawerDatabaseActions(
                        onImportRequested = { true },
                        onSwitchDatabaseRequested = {},
                        onDeleteDatabaseRequested = {},
                    ),
                configurationActions = DrawerConfigurationActions(),
                onShowAboutDialog = {},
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
    fun testAppNavigationDrawer_logoIsToRightOfTitle() {
        val drawerState = DrawerState(initialValue = DrawerValue.Open)

        composeTestRule.setContent {
            AppNavigationDrawer(
                drawerState = drawerState,
                currentDestination = AppDestination.Catalog,
                onNavigate = {},
                databaseActions =
                    DrawerDatabaseActions(
                        onImportRequested = { true },
                        onSwitchDatabaseRequested = {},
                        onDeleteDatabaseRequested = {},
                    ),
                configurationActions = DrawerConfigurationActions(),
                onShowAboutDialog = {},
                onExitRequested = {},
            ) {
                Text("Main Content")
            }
        }

        val titleBounds = composeTestRule.onNodeWithText("Omnix Menu").fetchSemanticsNode().boundsInRoot
        val logoBounds = composeTestRule.onNodeWithContentDescription("Omnix Logo").fetchSemanticsNode().boundsInRoot

        assertTrue(logoBounds.left > titleBounds.right)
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
                databaseActions = DrawerDatabaseActions(onImportRequested = { true }),
                configurationActions = DrawerConfigurationActions(),
                onShowAboutDialog = {},
            ) {
                Text("Main Content")
            }
        }

        composeTestRule.onNodeWithText("Inventory").performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppDestination.Inventory(clearThemeFilter = true), navigatedDestination)
        assertTrue(drawerState.isClosed)
    }

    @Test
    fun testAppNavigationDrawer_setsNavigation() {
        var navigatedDestination: AppDestination? = null
        val drawerState = DrawerState(initialValue = DrawerValue.Open)

        composeTestRule.setContent {
            AppNavigationDrawer(
                drawerState = drawerState,
                currentDestination = AppDestination.Catalog,
                onNavigate = { navigatedDestination = it },
                databaseActions = DrawerDatabaseActions(onImportRequested = { true }),
                configurationActions = DrawerConfigurationActions(),
                onShowAboutDialog = {},
            ) {
                Text("Main Content")
            }
        }

        // Expand Organize submenu
        composeTestRule.onNodeWithText("Organize").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Sets").performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppDestination.Sets(), navigatedDestination)
        assertTrue(drawerState.isClosed)
    }

    @Test
    fun testAppNavigationDrawer_sectionsNavigation() {
        var navigatedDestination: AppDestination? = null
        val drawerState = DrawerState(initialValue = DrawerValue.Open)

        composeTestRule.setContent {
            AppNavigationDrawer(
                drawerState = drawerState,
                currentDestination = AppDestination.Catalog,
                onNavigate = { navigatedDestination = it },
                databaseActions = DrawerDatabaseActions(onImportRequested = { true }),
                configurationActions = DrawerConfigurationActions(),
                onShowAboutDialog = {},
            ) {
                Text("Main Content")
            }
        }

        composeTestRule.onNodeWithText("Organize").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Sections").performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppDestination.Sections(), navigatedDestination)
        assertTrue(drawerState.isClosed)
    }

    @Test
    fun testAppNavigationDrawer_themesNavigation() {
        var navigatedDestination: AppDestination? = null
        val drawerState = DrawerState(initialValue = DrawerValue.Open)

        composeTestRule.setContent {
            AppNavigationDrawer(
                drawerState = drawerState,
                currentDestination = AppDestination.Catalog,
                onNavigate = { navigatedDestination = it },
                databaseActions = DrawerDatabaseActions(onImportRequested = { true }),
                configurationActions = DrawerConfigurationActions(),
                onShowAboutDialog = {},
            ) {
                Text("Main Content")
            }
        }

        composeTestRule.onNodeWithText("Organize").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Themes").performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppDestination.Themes(), navigatedDestination)
        assertTrue(drawerState.isClosed)
    }

    @Test
    fun testAppNavigationDrawer_locationsNavigation() {
        var navigatedDestination: AppDestination? = null
        val drawerState = DrawerState(initialValue = DrawerValue.Open)

        composeTestRule.setContent {
            AppNavigationDrawer(
                drawerState = drawerState,
                currentDestination = AppDestination.Catalog,
                onNavigate = { navigatedDestination = it },
                databaseActions = DrawerDatabaseActions(onImportRequested = { true }),
                configurationActions = DrawerConfigurationActions(),
                onShowAboutDialog = {},
            ) {
                Text("Main Content")
            }
        }

        composeTestRule.onNodeWithText("Organize").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Locations").performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppDestination.Locations(), navigatedDestination)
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
                databaseActions = DrawerDatabaseActions(onImportRequested = { true }),
                configurationActions = DrawerConfigurationActions(),
                onShowAboutDialog = {},
            ) {
                Text("Main Content")
            }
        }

        // Expand Album Pages submenu
        composeTestRule.onNodeWithText("Album Pages").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Page Sets").performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppDestination.PageSets(), navigatedDestination)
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
                databaseActions = DrawerDatabaseActions(onImportRequested = { true }),
                configurationActions = DrawerConfigurationActions(),
                onShowAboutDialog = {},
            ) {
                Text("Main Content")
            }
        }

        // Expand Album Pages submenu
        composeTestRule.onNodeWithText("Album Pages").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Page Templates").performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppDestination.Templates(), navigatedDestination)
        assertTrue(drawerState.isClosed)
    }

    @Test
    fun testAppNavigationDrawer_autoExpandsOrganizeWhenChildSelected() {
        val drawerState = DrawerState(initialValue = DrawerValue.Open)

        composeTestRule.setContent {
            AppNavigationDrawer(
                drawerState = drawerState,
                currentDestination = AppDestination.Themes(returnDestination = AppDestination.Catalog),
                onNavigate = {},
                databaseActions = DrawerDatabaseActions(onImportRequested = { true }),
                configurationActions = DrawerConfigurationActions(),
                onShowAboutDialog = {},
            ) {
                Text("Main Content")
            }
        }

        // Organize should already be expanded without clicking it
        composeTestRule.onNodeWithText("Themes").assertExists()
        composeTestRule.onNodeWithText("Locations").assertExists()
    }

    @Test
    fun testAppNavigationDrawer_autoExpandsAlbumPagesWhenPageSetsHasReturnDestination() {
        val drawerState = DrawerState(initialValue = DrawerValue.Open)

        composeTestRule.setContent {
            AppNavigationDrawer(
                drawerState = drawerState,
                currentDestination = AppDestination.PageSets(returnDestination = AppDestination.Catalog),
                onNavigate = {},
                databaseActions = DrawerDatabaseActions(onImportRequested = { true }),
                configurationActions = DrawerConfigurationActions(),
                onShowAboutDialog = {},
            ) {
                Text("Main Content")
            }
        }

        // Album Pages should already be expanded even when PageSets carries a returnDestination
        composeTestRule.onNodeWithText("Page Sets").assertExists()
        composeTestRule.onNodeWithText("Page Templates").assertExists()
    }

    @Test
    fun testAppNavigationDrawer_autoExpandsConfigurationWhenReferenceDataHasReturnDestination() {
        val drawerState = DrawerState(initialValue = DrawerValue.Open)

        composeTestRule.setContent {
            AppNavigationDrawer(
                drawerState = drawerState,
                currentDestination = AppDestination.ReferenceData(returnDestination = AppDestination.Catalog),
                onNavigate = {},
                databaseActions = DrawerDatabaseActions(onImportRequested = { true }),
                configurationActions = DrawerConfigurationActions(),
                onShowAboutDialog = {},
            ) {
                Text("Main Content")
            }
        }

        // Configuration should already be expanded even when ReferenceData carries a returnDestination
        composeTestRule.onNodeWithText("Reference Data").assertExists()
        composeTestRule.onNodeWithText("Grading Schemas").assertExists()
    }

    @Test
    fun testAppNavigationDrawer_reportsNavigation() {
        var navigatedDestination: AppDestination? = null
        val drawerState = DrawerState(initialValue = DrawerValue.Open)

        composeTestRule.setContent {
            AppNavigationDrawer(
                drawerState = drawerState,
                currentDestination = AppDestination.Catalog,
                onNavigate = { navigatedDestination = it },
                databaseActions = DrawerDatabaseActions(onImportRequested = { true }),
                configurationActions = DrawerConfigurationActions(),
                onShowAboutDialog = {},
            ) {
                Text("Main Content")
            }
        }

        // Reports is now a direct item
        composeTestRule.onNodeWithText("Reports").performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppDestination.Reports(), navigatedDestination)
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
                databaseActions =
                    DrawerDatabaseActions(
                        onImportRequested = {
                            importInvoked = true
                            true
                        },
                        onSwitchDatabaseRequested = {},
                        onDeleteDatabaseRequested = {},
                    ),
                configurationActions = DrawerConfigurationActions(),
                onShowAboutDialog = {},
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
                databaseActions =
                    DrawerDatabaseActions(
                        onImportRequested = { true },
                        onBulkImageImportRequested = { actionTriggered = "bulkImport" },
                        onExportRequested = { actionTriggered = "export" },
                        onBackupRequested = { actionTriggered = "backup" },
                        onRestoreRequested = { actionTriggered = "restore" },
                        onSwitchDatabaseRequested = { actionTriggered = "switchDb" },
                        onDeleteDatabaseRequested = { actionTriggered = "deleteDb" },
                    ),
                configurationActions = DrawerConfigurationActions(),
                onShowAboutDialog = {},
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
                databaseActions = DrawerDatabaseActions(onImportRequested = { true }),
                configurationActions =
                    DrawerConfigurationActions(
                        onShowCoreSchemaEditor = { coreSchemaInvoked = true },
                    ),
                onShowAboutDialog = {},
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
                databaseActions = DrawerDatabaseActions(onImportRequested = { true }),
                configurationActions =
                    DrawerConfigurationActions(
                        onShowImportOverridesEditor = { importOverridesInvoked = true },
                    ),
                onShowAboutDialog = {},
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
    fun testAppNavigationDrawer_transformationRulesNavigationClosesDrawer() {
        var navigatedDestination: AppDestination? = null
        val drawerState = DrawerState(initialValue = DrawerValue.Open)

        composeTestRule.setContent {
            AppNavigationDrawer(
                drawerState = drawerState,
                currentDestination = AppDestination.Catalog,
                onNavigate = { navigatedDestination = it },
                databaseActions = DrawerDatabaseActions(onImportRequested = { true }),
                configurationActions = DrawerConfigurationActions(),
                onShowAboutDialog = {},
            ) {
                Text("Main Content")
            }
        }

        composeTestRule.onNodeWithText("Configuration").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Advanced").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Data Transformation Rules").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertTrue(navigatedDestination is AppDestination.TransformationRules)
        assertEquals(AppDestination.Catalog, (navigatedDestination as AppDestination.TransformationRules).returnDestination)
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
                databaseActions = DrawerDatabaseActions(onImportRequested = { true }),
                configurationActions = DrawerConfigurationActions(),
                onShowAboutDialog = { aboutInvoked = true },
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
                databaseActions = DrawerDatabaseActions(onImportRequested = { true }),
                configurationActions = DrawerConfigurationActions(),
                onShowAboutDialog = {},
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

    @Test
    fun testAppNavigationDrawer_opensBetweenTopAndBottomBoundsWithoutObscuringOutside() {
        val drawerState = DrawerState(initialValue = DrawerValue.Open)

        composeTestRule.setContent {
            AppNavigationDrawer(
                drawerState = drawerState,
                currentDestination = AppDestination.Catalog,
                onNavigate = {},
                databaseActions = DrawerDatabaseActions(onImportRequested = { true }),
                configurationActions = DrawerConfigurationActions(),
                onShowAboutDialog = {},
                topPadding = 64.dp,
                bottomPadding = 48.dp,
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Text(
                        "Top Header Bar",
                        modifier = Modifier.align(Alignment.TopStart),
                    )
                    Text(
                        "Bottom Status Bar",
                        modifier = Modifier.align(Alignment.BottomStart),
                    )
                }
            }
        }

        // Both Top Header Bar and Bottom Status Bar must still be present and findable
        composeTestRule.onNodeWithText("Top Header Bar").assertExists()
        composeTestRule.onNodeWithText("Bottom Status Bar").assertExists()

        // The drawer content ("Omnix Menu") must be positioned below the Top Header Bar
        val headerBounds = composeTestRule.onNodeWithText("Top Header Bar").fetchSemanticsNode().boundsInRoot
        val drawerTitleBounds = composeTestRule.onNodeWithText("Omnix Menu").fetchSemanticsNode().boundsInRoot
        val statusBarBounds = composeTestRule.onNodeWithText("Bottom Status Bar").fetchSemanticsNode().boundsInRoot

        assertTrue(drawerTitleBounds.top >= headerBounds.bottom)
        assertTrue(drawerTitleBounds.bottom <= statusBarBounds.top)
    }

    @Test
    fun testAppNavigationDrawer_clickingOutsideDrawerClosesIt() {
        val drawerState = DrawerState(initialValue = DrawerValue.Open)

        composeTestRule.setContent {
            AppNavigationDrawer(
                drawerState = drawerState,
                currentDestination = AppDestination.Catalog,
                onNavigate = {},
                databaseActions = DrawerDatabaseActions(onImportRequested = { true }),
                configurationActions = DrawerConfigurationActions(),
                onShowAboutDialog = {},
                topPadding = 64.dp,
                bottomPadding = 28.dp,
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Text(
                        "Search Icon",
                        modifier = Modifier.align(Alignment.TopEnd),
                    )
                }
            }
        }

        assertTrue(drawerState.isOpen)
        composeTestRule.onNodeWithText("Search Icon").performClick()
        composeTestRule.waitForIdle()
        assertTrue(drawerState.isClosed)
    }

    @Test
    fun testAppNavigationDrawer_showsShortcutBadgesInBothMode() {
        val drawerState = DrawerState(initialValue = DrawerValue.Open)

        composeTestRule.setContent {
            AppNavigationDrawer(
                drawerState = drawerState,
                currentDestination = AppDestination.Catalog,
                onNavigate = {},
                databaseActions = DrawerDatabaseActions(onImportRequested = { true }),
                configurationActions = DrawerConfigurationActions(),
                onShowAboutDialog = {},
                navigationShortcutsMode = NavigationShortcutsMode.BOTH,
            ) {
                Text("Main Content")
            }
        }

        composeTestRule.onNodeWithText("Ctrl+1 · F1").assertExists()
        composeTestRule.onNodeWithText("Ctrl+2 · F2").assertExists()
        composeTestRule.onNodeWithText("Ctrl+5 · F6").assertExists()
    }

    @Test
    fun testAppNavigationDrawer_showsShortcutBadgesInFunctionKeysMode() {
        val drawerState = DrawerState(initialValue = DrawerValue.Open)

        composeTestRule.setContent {
            AppNavigationDrawer(
                drawerState = drawerState,
                currentDestination = AppDestination.Catalog,
                onNavigate = {},
                databaseActions = DrawerDatabaseActions(onImportRequested = { true }),
                configurationActions = DrawerConfigurationActions(),
                onShowAboutDialog = {},
                navigationShortcutsMode = NavigationShortcutsMode.FUNCTION_KEYS,
            ) {
                Text("Main Content")
            }
        }

        composeTestRule.onNodeWithText("F1").assertExists()
        composeTestRule.onNodeWithText("F2").assertExists()
        composeTestRule.onNodeWithText("F6").assertExists()
    }

    @Test
    fun testAppNavigationDrawer_doesNotShowBadgesWhenDisabled() {
        val drawerState = DrawerState(initialValue = DrawerValue.Open)

        composeTestRule.setContent {
            AppNavigationDrawer(
                drawerState = drawerState,
                currentDestination = AppDestination.Catalog,
                onNavigate = {},
                databaseActions = DrawerDatabaseActions(onImportRequested = { true }),
                configurationActions = DrawerConfigurationActions(),
                onShowAboutDialog = {},
                navigationShortcutsMode = NavigationShortcutsMode.DISABLED,
            ) {
                Text("Main Content")
            }
        }

        composeTestRule.onNodeWithText("Ctrl+1 · F1").assertDoesNotExist()
        composeTestRule.onNodeWithText("F1").assertDoesNotExist()
        composeTestRule.onNodeWithText("Ctrl+1").assertDoesNotExist()
    }
}
