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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ViewQuilt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.ViewModule
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.supportsLocalApiServer
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.navigation.AppDestination
import org.edranor.omnix.ui.navigation.NavigationShortcutTarget
import org.edranor.omnix.ui.navigation.NavigationShortcutsMode
import org.edranor.omnix.ui.navigation.getNavigationShortcutBadge
import org.edranor.omnix.ui.omnixLogoPainter

/**
 * Actions related to database import, export, backup, restore, and management in [AppNavigationDrawer].
 *
 * @property onImportRequested Callback invoked when the user selects Import Data.
 * @property onBulkImageImportRequested Callback invoked when the user selects Bulk Import Images.
 * @property onExportRequested Callback invoked when the user selects Export Data.
 * @property onBackupRequested Callback invoked when the user selects Backup Database.
 * @property onRestoreRequested Callback invoked when the user selects Restore Database.
 * @property onSwitchDatabaseRequested Optional callback to switch to a different database.
 * @property onDeleteDatabaseRequested Optional callback to delete a database.
 * @property onSyncRequested Optional callback to initiate network synchronization between devices.
 */
data class DrawerDatabaseActions(
    val onImportRequested: () -> Boolean,
    val onBulkImageImportRequested: () -> Unit = {},
    val onExportRequested: () -> Unit = {},
    val onBackupRequested: () -> Unit = {},
    val onRestoreRequested: () -> Unit = {},
    val onSwitchDatabaseRequested: (() -> Unit)? = null,
    val onDeleteDatabaseRequested: (() -> Unit)? = null,
    val onSyncRequested: (() -> Unit)? = null,
)

/**
 * Actions related to advanced configuration dialogs in [AppNavigationDrawer].
 *
 * @property onShowCoreSchemaEditor Callback to show the Default Item Fields dialog.
 * @property onShowImportOverridesEditor Callback to show the Import Overrides dialog.
 */
data class DrawerConfigurationActions(
    val onShowCoreSchemaEditor: () -> Unit = {},
    val onShowImportOverridesEditor: () -> Unit = {},
)

/**
 * Omnix modal navigation drawer component managing the side navigation menu
 * across Catalog, Inventory, Page Sets, Database operations, Reference Data,
 * Configuration, Settings, and Exit.
 *
 * @param drawerState State controlling the open/close state of the drawer.
 * @param currentDestination The currently active navigation destination.
 * @param onNavigate Callback invoked when navigating to a new destination.
 * @param databaseActions Database import, export, backup, restore, and management actions.
 * @param configurationActions Advanced configuration and schema editor actions.
 * @param onShowAboutDialog Callback to show the About dialog.
 * @param onExitRequested Optional callback to exit the application.
 * @param onEnterCompanionMode Optional callback to switch to mobile Companion Mode.
 * @param onOpenEZEntry Optional callback to open the EZEntry quick-add dialog.
 * @param navigationShortcutsMode Active navigation shortcut keys mode.
 * @param modifier Modifier to apply to the navigation drawer container.
 * @param topPadding Top inset for the drawer to avoid obscuring the header bar.
 * @param bottomPadding Bottom inset for the drawer to avoid obscuring the status bar.
 * @param content The main screen content to display inside the drawer container.
 */
@Composable
fun AppNavigationDrawer(
    drawerState: DrawerState,
    currentDestination: AppDestination,
    onNavigate: (AppDestination) -> Unit,
    databaseActions: DrawerDatabaseActions,
    configurationActions: DrawerConfigurationActions = DrawerConfigurationActions(),
    onShowAboutDialog: () -> Unit,
    onExitRequested: (() -> Unit)? = null,
    onEnterCompanionMode: (() -> Unit)? = null,
    onOpenEZEntry: (() -> Unit)? = null,
    navigationShortcutsMode: NavigationShortcutsMode = NavigationShortcutsMode.BOTH,
    modifier: Modifier = Modifier,
    topPadding: Dp =
        if (currentDestination is AppDestination.Catalog || currentDestination is AppDestination.Inventory) 64.dp else 0.dp,
    bottomPadding: Dp =
        if (currentDestination is AppDestination.Catalog || currentDestination is AppDestination.Inventory) 28.dp else 0.dp,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()

    fun closeDrawerAnd(action: () -> Unit = {}) {
        scope.launch {
            try {
                if (drawerState.isOpen) {
                    drawerState.close()
                }
            } catch (_: Throwable) {
                // Ignore cancellation or animation interruptions
            }
        }
        action()
    }

    Box(modifier = modifier.fillMaxSize()) {
        content()

        val isDrawerVisible =
            drawerState.isOpen ||
                drawerState.targetValue == DrawerValue.Open ||
                drawerState.currentValue == DrawerValue.Open
        if (isDrawerVisible) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = currentDestination !is AppDestination.PageEditor,
                scrimColor = Color.Transparent,
                modifier = Modifier.fillMaxSize(),
                drawerContent = {
                    val hairlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    val typographyScale = (MaterialTheme.typography.labelLarge.fontSize.value / 14f).coerceAtLeast(1f)
                    val fontScale = (LocalDensity.current.fontScale * typographyScale).coerceAtLeast(1f)
                    val drawerWidth = (Dimens.menuWidth * fontScale).coerceAtMost(360.dp)
                    val topLevelItemHeight = 38.dp * fontScale
                    val subItemHeight = 34.dp * fontScale
                    ModalDrawerSheet(
                        drawerShape = RoundedCornerShape(0.dp),
                        drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        drawerTonalElevation = 0.dp,
                        modifier =
                            Modifier
                                .padding(top = topPadding, bottom = bottomPadding)
                                .width(drawerWidth)
                                .fillMaxHeight()
                                .shadow(elevation = 8.dp)
                                .drawBehind {
                                    val strokeWidth = 1.dp.toPx()
                                    drawLine(
                                        color = hairlineColor,
                                        start = Offset(size.width - strokeWidth / 2, 0f),
                                        end = Offset(size.width - strokeWidth / 2, size.height),
                                        strokeWidth = strokeWidth,
                                    )
                                }
                                .verticalScroll(rememberScrollState()),
                    ) {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = Dimens.paddingMedium,
                                        top = 12.dp,
                                        bottom = 12.dp,
                                        end = Dimens.paddingMedium,
                                    ),
                            horizontalArrangement = Arrangement.Start,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = { closeDrawerAnd() },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close Menu",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                            Text(
                                text = "Omnix Menu",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Icon(
                                painter = omnixLogoPainter(),
                                contentDescription = "Omnix Logo",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        HorizontalDivider(color = hairlineColor)

                        val itemColors =
                            NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                unselectedContainerColor = Color.Transparent,
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurface,
                            )

                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            NavigationDrawerItem(
                                icon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text = "Catalog",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (currentDestination is AppDestination.Catalog) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                },
                                selected = currentDestination is AppDestination.Catalog,
                                onClick = {
                                    closeDrawerAnd {
                                        onNavigate(
                                            AppDestination.Catalog(clearThemeFilter = currentDestination is AppDestination.Inventory),
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth().height(topLevelItemHeight),
                                colors = itemColors,
                                badge = {
                                    NavigationShortcutBadge(
                                        target = NavigationShortcutTarget.CATALOG,
                                        mode = navigationShortcutsMode,
                                    )
                                },
                            )

                            NavigationDrawerItem(
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Inventory2,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text = "Inventory",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (currentDestination is AppDestination.Inventory) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                },
                                selected = currentDestination is AppDestination.Inventory,
                                onClick = {
                                    closeDrawerAnd {
                                        onNavigate(
                                            AppDestination.Inventory(clearThemeFilter = currentDestination is AppDestination.Catalog),
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth().height(topLevelItemHeight),
                                colors = itemColors,
                                badge = {
                                    NavigationShortcutBadge(
                                        target = NavigationShortcutTarget.INVENTORY,
                                        mode = navigationShortcutsMode,
                                    )
                                },
                            )

                            if (onOpenEZEntry != null) {
                                NavigationDrawerItem(
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Bolt,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "EZEntry Quick Add",
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    },
                                    selected = false,
                                    onClick = {
                                        closeDrawerAnd {
                                            onOpenEZEntry()
                                        }
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth().height(topLevelItemHeight),
                                    colors = itemColors,
                                    badge = {
                                        if (
                                            navigationShortcutsMode == NavigationShortcutsMode.BOTH ||
                                            navigationShortcutsMode == NavigationShortcutsMode.STANDARD
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                            ) {
                                                Text(
                                                    text = "Ctrl+E",
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                )
                                            }
                                        }
                                    },
                                )
                            }

                            if (onEnterCompanionMode != null) {
                                NavigationDrawerItem(
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Checklist,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "Companion Mode",
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    },
                                    selected = false,
                                    onClick = {
                                        closeDrawerAnd {
                                            onEnterCompanionMode()
                                        }
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth().height(topLevelItemHeight),
                                    colors = itemColors,
                                    badge = {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                        ) {
                                            Text(
                                                text = "Bourse",
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    },
                                )
                            }

                            val isOrganizeSelected =
                                currentDestination is AppDestination.Sets ||
                                    currentDestination is AppDestination.Sections ||
                                    currentDestination is AppDestination.Themes ||
                                    currentDestination is AppDestination.Locations
                            var organizeMenuExpanded by remember { mutableStateOf(isOrganizeSelected) }
                            LaunchedEffect(isOrganizeSelected) {
                                if (isOrganizeSelected) {
                                    organizeMenuExpanded = true
                                }
                            }
                            NavigationDrawerItem(
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.CollectionsBookmark,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text = "Organize",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isOrganizeSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                },
                                selected = isOrganizeSelected,
                                onClick = { organizeMenuExpanded = !organizeMenuExpanded },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth().height(topLevelItemHeight),
                                colors = itemColors,
                                badge = {
                                    Icon(
                                        imageVector = if (organizeMenuExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                },
                            )
                            if (organizeMenuExpanded) {
                                NavigationDrawerItem(
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Category,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "Sets",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (currentDestination is AppDestination.Sets) FontWeight.SemiBold else FontWeight.Normal,
                                        )
                                    },
                                    selected = currentDestination is AppDestination.Sets,
                                    onClick = {
                                        closeDrawerAnd {
                                            onNavigate(AppDestination.Sets())
                                        }
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp).height(subItemHeight),
                                    colors = itemColors,
                                    badge = {
                                        NavigationShortcutBadge(
                                            target = NavigationShortcutTarget.SETS,
                                            mode = navigationShortcutsMode,
                                        )
                                    },
                                )
                                NavigationDrawerItem(
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Layers,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "Sections",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (currentDestination is AppDestination.Sections) FontWeight.SemiBold else FontWeight.Normal,
                                        )
                                    },
                                    selected = currentDestination is AppDestination.Sections,
                                    onClick = {
                                        closeDrawerAnd {
                                            onNavigate(AppDestination.Sections())
                                        }
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp).height(subItemHeight),
                                    colors = itemColors,
                                )
                                NavigationDrawerItem(
                                    icon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.Label,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "Themes",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (currentDestination is AppDestination.Themes) FontWeight.SemiBold else FontWeight.Normal,
                                        )
                                    },
                                    selected = currentDestination is AppDestination.Themes,
                                    onClick = {
                                        closeDrawerAnd {
                                            onNavigate(AppDestination.Themes())
                                        }
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp).height(subItemHeight),
                                    colors = itemColors,
                                )
                                NavigationDrawerItem(
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Inventory2,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "Locations",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (currentDestination is AppDestination.Locations) FontWeight.SemiBold else FontWeight.Normal,
                                        )
                                    },
                                    selected = currentDestination is AppDestination.Locations,
                                    onClick = {
                                        closeDrawerAnd {
                                            onNavigate(AppDestination.Locations())
                                        }
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp).height(subItemHeight),
                                    colors = itemColors,
                                )
                            }

                            val isAlbumPagesSelected =
                                currentDestination is AppDestination.PageSets ||
                                    currentDestination is AppDestination.Templates ||
                                    currentDestination is AppDestination.PageSetEditor ||
                                    currentDestination is AppDestination.PageEditor
                            var albumPagesMenuExpanded by remember { mutableStateOf(isAlbumPagesSelected) }
                            LaunchedEffect(isAlbumPagesSelected) {
                                if (isAlbumPagesSelected) {
                                    albumPagesMenuExpanded = true
                                }
                            }
                            NavigationDrawerItem(
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Book,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text = "Album Pages",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isAlbumPagesSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                },
                                selected = isAlbumPagesSelected,
                                onClick = { albumPagesMenuExpanded = !albumPagesMenuExpanded },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth().height(topLevelItemHeight),
                                colors = itemColors,
                                badge = {
                                    Icon(
                                        imageVector = if (albumPagesMenuExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                },
                            )
                            if (albumPagesMenuExpanded) {
                                val isPageSetsSelected =
                                    currentDestination is AppDestination.PageSets ||
                                        currentDestination is AppDestination.PageSetEditor ||
                                        currentDestination is AppDestination.PageEditor
                                NavigationDrawerItem(
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Outlined.AutoStories,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "Page Sets",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (isPageSetsSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        )
                                    },
                                    selected = isPageSetsSelected,
                                    onClick = {
                                        closeDrawerAnd {
                                            onNavigate(AppDestination.PageSets())
                                        }
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp).height(subItemHeight),
                                    colors = itemColors,
                                    badge = {
                                        NavigationShortcutBadge(
                                            target = NavigationShortcutTarget.PAGE_SETS,
                                            mode = navigationShortcutsMode,
                                        )
                                    },
                                )
                                NavigationDrawerItem(
                                    icon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.ViewQuilt,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "Page Templates",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (currentDestination is AppDestination.Templates) FontWeight.SemiBold else FontWeight.Normal,
                                        )
                                    },
                                    selected = currentDestination is AppDestination.Templates,
                                    onClick = {
                                        closeDrawerAnd {
                                            onNavigate(AppDestination.Templates())
                                        }
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp).height(subItemHeight),
                                    colors = itemColors,
                                )
                            }

                            NavigationDrawerItem(
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Description,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text = "Reports",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (currentDestination is AppDestination.Reports) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                },
                                selected = currentDestination is AppDestination.Reports,
                                onClick = {
                                    closeDrawerAnd {
                                        onNavigate(AppDestination.Reports())
                                    }
                                },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth().height(topLevelItemHeight),
                                colors = itemColors,
                                badge = {
                                    NavigationShortcutBadge(
                                        target = NavigationShortcutTarget.REPORTS,
                                        mode = navigationShortcutsMode,
                                    )
                                },
                            )

                            NavigationDrawerItem(
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.AttachMoney,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text = "Valuation Assistant",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (currentDestination is AppDestination.ValuationWorkbench) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                },
                                selected = currentDestination is AppDestination.ValuationWorkbench,
                                onClick = {
                                    closeDrawerAnd {
                                        onNavigate(AppDestination.ValuationWorkbench(returnDestination = currentDestination))
                                    }
                                },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth().height(topLevelItemHeight),
                                colors = itemColors,
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                color = hairlineColor,
                            )

                            var databaseMenuExpanded by remember { mutableStateOf(false) }
                            NavigationDrawerItem(
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Storage,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text = "Database",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Normal,
                                    )
                                },
                                selected = false,
                                onClick = { databaseMenuExpanded = !databaseMenuExpanded },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth().height(topLevelItemHeight),
                                colors = itemColors,
                                badge = {
                                    Icon(
                                        imageVector = if (databaseMenuExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                },
                            )
                            if (databaseMenuExpanded) {
                                Text(
                                    text = "IMPORT & EXPORT",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    letterSpacing = 0.5.sp,
                                    modifier = Modifier.padding(start = 14.dp, top = 6.dp, bottom = 2.dp),
                                )
                                NavigationDrawerItem(
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Download,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = { Text("Import Data...", style = MaterialTheme.typography.labelLarge) },
                                    selected = false,
                                    onClick = { closeDrawerAnd { databaseActions.onImportRequested() } },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp).height(subItemHeight),
                                    colors = itemColors,
                                )
                                NavigationDrawerItem(
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Outlined.PhotoCamera,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = { Text("Bulk Import Images...", style = MaterialTheme.typography.labelLarge) },
                                    selected = false,
                                    onClick = { closeDrawerAnd { databaseActions.onBulkImageImportRequested() } },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp).height(subItemHeight),
                                    colors = itemColors,
                                )
                                NavigationDrawerItem(
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Upload,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = { Text("Export Data...", style = MaterialTheme.typography.labelLarge) },
                                    selected = false,
                                    onClick = { closeDrawerAnd { databaseActions.onExportRequested() } },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp).height(subItemHeight),
                                    colors = itemColors,
                                )

                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                                    color = hairlineColor,
                                )
                                Text(
                                    text = "MANAGEMENT",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    letterSpacing = 0.5.sp,
                                    modifier = Modifier.padding(start = 14.dp, top = 4.dp, bottom = 2.dp),
                                )
                                NavigationDrawerItem(
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Save,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = { Text("Backup Database...", style = MaterialTheme.typography.labelLarge) },
                                    selected = false,
                                    onClick = { closeDrawerAnd { databaseActions.onBackupRequested() } },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp).height(subItemHeight),
                                    colors = itemColors,
                                )
                                NavigationDrawerItem(
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Outlined.RestartAlt,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = { Text("Restore Database...", style = MaterialTheme.typography.labelLarge) },
                                    selected = false,
                                    onClick = { closeDrawerAnd { databaseActions.onRestoreRequested() } },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp).height(subItemHeight),
                                    colors = itemColors,
                                )
                                if (databaseActions.onSwitchDatabaseRequested != null) {
                                    NavigationDrawerItem(
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Outlined.SwapHoriz,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                        label = { Text("Switch Database...", style = MaterialTheme.typography.labelLarge) },
                                        selected = false,
                                        onClick = { closeDrawerAnd { databaseActions.onSwitchDatabaseRequested() } },
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.fillMaxWidth().padding(start = 14.dp).height(subItemHeight),
                                        colors = itemColors,
                                    )
                                }
                                if (databaseActions.onDeleteDatabaseRequested != null) {
                                    NavigationDrawerItem(
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Delete,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                        label = { Text("Delete Database...", style = MaterialTheme.typography.labelLarge) },
                                        selected = false,
                                        onClick = { closeDrawerAnd { databaseActions.onDeleteDatabaseRequested() } },
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.fillMaxWidth().padding(start = 14.dp).height(subItemHeight),
                                        colors = itemColors,
                                    )
                                }

                                if (databaseActions.onSyncRequested != null) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                                        color = hairlineColor,
                                    )
                                    Text(
                                        text = "SYNCHRONIZATION",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        letterSpacing = 0.5.sp,
                                        modifier = Modifier.padding(start = 14.dp, top = 4.dp, bottom = 2.dp),
                                    )
                                    NavigationDrawerItem(
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Sync,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = if (supportsLocalApiServer) "Sync to Mobile..." else "Pull from Desktop...",
                                                style = MaterialTheme.typography.labelLarge,
                                            )
                                        },
                                        selected = false,
                                        onClick = { closeDrawerAnd { databaseActions.onSyncRequested() } },
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.fillMaxWidth().padding(start = 14.dp).height(subItemHeight),
                                        colors = itemColors,
                                    )
                                }
                            }

                            val isConfigurationSelected =
                                currentDestination is AppDestination.ReferenceData ||
                                    currentDestination is AppDestination.DefaultGrading ||
                                    currentDestination == AppDestination.BlueprintManager ||
                                    currentDestination is AppDestination.TransformationRules
                            var configurationMenuExpanded by remember { mutableStateOf(isConfigurationSelected) }
                            LaunchedEffect(isConfigurationSelected) {
                                if (isConfigurationSelected) {
                                    configurationMenuExpanded = true
                                }
                            }
                            NavigationDrawerItem(
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Tune,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text = "Configuration",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isConfigurationSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                },
                                selected = isConfigurationSelected,
                                onClick = { configurationMenuExpanded = !configurationMenuExpanded },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth().height(topLevelItemHeight),
                                colors = itemColors,
                                badge = {
                                    Icon(
                                        imageVector = if (configurationMenuExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                },
                            )
                            if (configurationMenuExpanded) {
                                NavigationDrawerItem(
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Folder,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "Reference Data",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (currentDestination is AppDestination.ReferenceData) FontWeight.SemiBold else FontWeight.Normal,
                                        )
                                    },
                                    selected = currentDestination is AppDestination.ReferenceData,
                                    onClick = {
                                        closeDrawerAnd {
                                            onNavigate(AppDestination.ReferenceData())
                                        }
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp).height(subItemHeight),
                                    colors = itemColors,
                                )
                                NavigationDrawerItem(
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Outlined.StarBorder,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "Grading Schemas",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (currentDestination is AppDestination.DefaultGrading) FontWeight.SemiBold else FontWeight.Normal,
                                        )
                                    },
                                    selected = currentDestination is AppDestination.DefaultGrading,
                                    onClick = {
                                        closeDrawerAnd {
                                            onNavigate(AppDestination.DefaultGrading())
                                        }
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp).height(subItemHeight),
                                    colors = itemColors,
                                )

                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                                    color = hairlineColor,
                                )
                                val isAdvancedSelected =
                                    currentDestination == AppDestination.BlueprintManager ||
                                        currentDestination is AppDestination.TransformationRules
                                var advancedMenuExpanded by remember { mutableStateOf(isAdvancedSelected) }
                                LaunchedEffect(isAdvancedSelected) {
                                    if (isAdvancedSelected) {
                                        advancedMenuExpanded = true
                                    }
                                }
                                NavigationDrawerItem(
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Outlined.DisplaySettings,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "Advanced",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (isAdvancedSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        )
                                    },
                                    selected = false,
                                    onClick = { advancedMenuExpanded = !advancedMenuExpanded },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp).height(subItemHeight),
                                    colors = itemColors,
                                    badge = {
                                        Icon(
                                            imageVector = if (advancedMenuExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    },
                                )
                                if (advancedMenuExpanded) {
                                    NavigationDrawerItem(
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Outlined.ViewModule,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = "Import/Export UI Layouts",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (currentDestination == AppDestination.BlueprintManager) FontWeight.SemiBold else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        selected = currentDestination == AppDestination.BlueprintManager,
                                        onClick = { closeDrawerAnd { onNavigate(AppDestination.BlueprintManager) } },
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.fillMaxWidth().padding(start = 22.dp).height(subItemHeight),
                                        colors = itemColors,
                                    )
                                    NavigationDrawerItem(
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Outlined.EditNote,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = "Default Item Fields...",
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        selected = false,
                                        onClick = { closeDrawerAnd { configurationActions.onShowCoreSchemaEditor() } },
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.fillMaxWidth().padding(start = 22.dp).height(subItemHeight),
                                        colors = itemColors,
                                    )
                                    NavigationDrawerItem(
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Build,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = "Import Overrides (Global)...",
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        selected = false,
                                        onClick = { closeDrawerAnd { configurationActions.onShowImportOverridesEditor() } },
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.fillMaxWidth().padding(start = 22.dp).height(subItemHeight),
                                        colors = itemColors,
                                    )
                                    NavigationDrawerItem(
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Outlined.DataObject,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = "Data Transformation Rules",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight =
                                                    if (currentDestination is AppDestination.TransformationRules) {
                                                        FontWeight.SemiBold
                                                    } else {
                                                        FontWeight.Normal
                                                    },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        selected = currentDestination is AppDestination.TransformationRules,
                                        onClick = {
                                            closeDrawerAnd {
                                                onNavigate(AppDestination.TransformationRules(returnDestination = currentDestination))
                                            }
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.fillMaxWidth().padding(start = 22.dp).height(subItemHeight),
                                        colors = itemColors,
                                    )
                                }
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                color = hairlineColor,
                            )

                            NavigationDrawerItem(
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Settings,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text = "Settings",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (currentDestination is AppDestination.Settings) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                },
                                selected = currentDestination is AppDestination.Settings,
                                onClick = {
                                    closeDrawerAnd {
                                        onNavigate(AppDestination.Settings())
                                    }
                                },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth().height(topLevelItemHeight),
                                colors = itemColors,
                            )
                            NavigationDrawerItem(
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text = "About",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                },
                                selected = false,
                                onClick = { closeDrawerAnd { onShowAboutDialog() } },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth().height(topLevelItemHeight),
                                colors = itemColors,
                            )
                            if (onExitRequested != null) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                    color = hairlineColor,
                                )
                                NavigationDrawerItem(
                                    icon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.ExitToApp,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "Exit Omnix",
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    },
                                    selected = false,
                                    onClick = { closeDrawerAnd { onExitRequested() } },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth().height(topLevelItemHeight),
                                    colors = itemColors,
                                )
                            }
                        }
                    }
                },
                content = {
                    Box(Modifier.fillMaxSize())
                },
            )
        }
    }
}

@Composable
private fun NavigationShortcutBadge(
    target: NavigationShortcutTarget,
    mode: NavigationShortcutsMode,
) {
    val text = getNavigationShortcutBadge(target, mode) ?: return
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
        )
    }
}
