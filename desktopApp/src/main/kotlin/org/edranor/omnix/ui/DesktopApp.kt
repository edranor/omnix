package org.edranor.omnix.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.FrameWindowScope
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.edranor.omnix.*
import org.edranor.omnix.ui.components.InfoDialog
import java.io.File
import java.util.prefs.Preferences

/**
 * Main desktop application composable hosting the primary navigation, top bar,
 * dialogs, database initialization, and view models for Omnix on desktop.
 *
 * @param appOrchestrator Orchestrator managing database lifecycle, backups, and file choices.
 * @param appSettingsPrefs System preferences for desktop application settings.
 * @param onExitRequested Callback invoked when the user requests application termination.
 */
@Composable
fun FrameWindowScope.DesktopApp(
    appOrchestrator: AppOrchestrator,
    appSettingsPrefs: Preferences,
    onExitRequested: () -> Unit,
) {
    var databaseRestartTrigger by remember { mutableStateOf(0) }

    androidx.compose.runtime.LaunchedEffect(databaseRestartTrigger) {
        // Workaround for Compose Desktop Linux clipping bug on initial launch and post-import reloads.
        // Defer AWT layout mutations via SwingUtilities.invokeLater so they never execute reentrantly
        // inside ComposeSceneMediator.onRender() (which throws on Windows Direct3DRedrawer).
        if (!isLinuxOrUnix()) return@LaunchedEffect
        val isMaximized = (window.extendedState and java.awt.Frame.MAXIMIZED_BOTH) == java.awt.Frame.MAXIMIZED_BOTH
        if (!isMaximized) {
            val currentWidth = window.width
            val currentHeight = window.height
            if (currentWidth > 0 && currentHeight > 0) {
                javax.swing.SwingUtilities.invokeLater {
                    window.setSize(currentWidth, currentHeight + 1)
                }
                @Suppress("MagicNumber")
                kotlinx.coroutines.delay(50)
                javax.swing.SwingUtilities.invokeLater {
                    window.setSize(currentWidth, currentHeight)
                    window.revalidate()
                    window.repaint()
                }
                return@LaunchedEffect
            }
        }
        javax.swing.SwingUtilities.invokeLater {
            window.revalidate()
            window.repaint()
        }
    }

    DisposableEffect(window) {
        var lastScreenBounds = window.graphicsConfiguration?.bounds
        var lastGraphicsConfig = window.graphicsConfiguration
        var moveDebounceJob: kotlinx.coroutines.Job? = null
        val scope = kotlinx.coroutines.CoroutineScope(Dispatchers.Main)

        fun nudgeWindowLayout() {
            val isMaximized = (window.extendedState and java.awt.Frame.MAXIMIZED_BOTH) == java.awt.Frame.MAXIMIZED_BOTH
            if (!isMaximized) {
                val currentWidth = window.width
                val currentHeight = window.height
                if (currentWidth > 0 && currentHeight > 0) {
                    javax.swing.SwingUtilities.invokeLater {
                        window.setSize(currentWidth, currentHeight + 1)
                    }
                    scope.launch {
                        @Suppress("MagicNumber")
                        kotlinx.coroutines.delay(50)
                        javax.swing.SwingUtilities.invokeLater {
                            window.setSize(currentWidth, currentHeight)
                            window.revalidate()
                            window.repaint()
                        }
                    }
                }
            } else {
                javax.swing.SwingUtilities.invokeLater {
                    window.revalidate()
                    window.repaint()
                }
            }
        }

        val componentListener =
            object : java.awt.event.ComponentAdapter() {
                override fun componentMoved(e: java.awt.event.ComponentEvent) {
                    val currentConfig = window.graphicsConfiguration
                    val currentBounds = currentConfig?.bounds
                    if (currentConfig != lastGraphicsConfig || currentBounds != lastScreenBounds) {
                        lastGraphicsConfig = currentConfig
                        lastScreenBounds = currentBounds
                        moveDebounceJob?.cancel()
                        moveDebounceJob =
                            scope.launch {
                                @Suppress("MagicNumber")
                                kotlinx.coroutines.delay(150)
                                nudgeWindowLayout()
                            }
                    }
                }
            }

        window.addComponentListener(componentListener)

        val propChangeListener =
            java.beans.PropertyChangeListener { evt ->
                if (evt.propertyName == "graphicsConfiguration") {
                    val currentConfig = window.graphicsConfiguration
                    lastGraphicsConfig = currentConfig
                    lastScreenBounds = currentConfig?.bounds
                    moveDebounceJob?.cancel()
                    moveDebounceJob =
                        scope.launch {
                            @Suppress("MagicNumber")
                            kotlinx.coroutines.delay(150)
                            nudgeWindowLayout()
                        }
                }
            }
        window.addPropertyChangeListener("graphicsConfiguration", propChangeListener)
        val detachCursorListener = attachLinuxCursorResetListener(window)

        appOrchestrator.onBringWindowToFront = {
            javax.swing.SwingUtilities.invokeLater {
                if ((window.extendedState and java.awt.Frame.ICONIFIED) == java.awt.Frame.ICONIFIED) {
                    window.extendedState = window.extendedState and java.awt.Frame.ICONIFIED.inv()
                }
                window.isVisible = true
                window.toFront()
                window.requestFocus()
            }
        }

        onDispose {
            appOrchestrator.onBringWindowToFront = null
            window.removeComponentListener(componentListener)
            window.removePropertyChangeListener("graphicsConfiguration", propChangeListener)
            moveDebounceJob?.cancel()
            detachCursorListener()
        }
    }
    var restoreComplete by remember { mutableStateOf(false) }
    var databaseSwitched by remember { mutableStateOf<String?>(null) }
    var bulkImportFiles by remember { mutableStateOf<List<File>?>(null) }

    androidx.compose.runtime.key(databaseRestartTrigger) {
        val database = remember(databaseRestartTrigger) { appOrchestrator.initDatabase() }
        val platformModule = remember(databaseRestartTrigger) { appOrchestrator.createPlatformModule(database) }
        val importOrchestrator =
            remember(databaseRestartTrigger) { appOrchestrator.createImportOrchestrator(database) }
        val scope = rememberCoroutineScope()
        var importedCount by remember { mutableStateOf<Int?>(null) }
        var settingsToImport by remember { mutableStateOf<Map<String, String>?>(null) }
        var pendingRestart by remember { mutableStateOf(false) }
        val importProgressFlow = remember { kotlinx.coroutines.flow.MutableStateFlow<org.edranor.omnix.ImportProgressState?>(null) }
        val importProgress by importProgressFlow.collectAsState()
        val databaseSettingsRepo =
            remember(databaseRestartTrigger) { org.edranor.omnix.data.repository.DatabaseSettingsRepository(database) }
        val customScriptRepo =
            remember(databaseRestartTrigger) { org.edranor.omnix.importer.CustomScriptRepository(database) }
        var backupPath by remember { mutableStateOf<String?>(null) }
        var exportedPath by remember { mutableStateOf<String?>(null) }
        var showSwitchDatabaseDialog by remember { mutableStateOf(false) }
        var showDeleteDatabaseDialog by remember { mutableStateOf(false) }
        var fileRefreshTrigger by remember { mutableStateOf(0) }
        var dbFilesRefreshTrigger by remember { mutableStateOf(0) }
        var showImportDialog by remember { mutableStateOf(false) }

        val viewModelStore = remember(databaseRestartTrigger) { ViewModelStore() }
        val viewModelStoreOwner =
            remember(databaseRestartTrigger) {
                object : ViewModelStoreOwner {
                    override val viewModelStore = viewModelStore
                }
            }
        DisposableEffect(databaseRestartTrigger) {
            onDispose { viewModelStore.clear() }
        }

        CompositionLocalProvider(LocalViewModelStoreOwner provides viewModelStoreOwner) {
            App(
                platformModule = platformModule,
                hostActions =
                    org.edranor.omnix.AppHostActions(
                        onImportRequested = {
                            showImportDialog = true
                            true
                        },
                        onBulkImageImportRequested = {
                            val dialog =
                                java.awt.FileDialog(
                                    window,
                                    "Select ANY image to import its ENTIRE folder",
                                    java.awt.FileDialog.LOAD,
                                )
                            dialog.isMultipleMode = true
                            dialog.isVisible = true
                            val selectedFiles = dialog.files
                            val imagesToProcess =
                                org.edranor.omnix.feature.catalog.domain.BulkImportFileFilter.resolveImagesToProcess(
                                    selectedFiles,
                                )
                            if (imagesToProcess.isNotEmpty()) {
                                bulkImportFiles = imagesToProcess
                            }
                        },
                        onBackupRequested = {
                            javax.swing.SwingUtilities.invokeLater { backupPath = appOrchestrator.handleBackup() }
                        },
                        onRestoreRequested = {
                            javax.swing.SwingUtilities.invokeLater {
                                if (appOrchestrator.handleRestore()) {
                                    appOrchestrator.closeDatabase()
                                    org.koin.core.context.stopKoin()
                                    databaseRestartTrigger++
                                    restoreComplete = true
                                }
                            }
                        },
                        onExportRequested = { content, defaultName ->
                            exportedPath = appOrchestrator.handleExport(content, defaultName)
                        },
                        onSwitchDatabaseRequested = { showSwitchDatabaseDialog = true },
                        onDeleteDatabaseRequested = { showDeleteDatabaseDialog = true },
                        onExitRequested = onExitRequested,
                        onSelectDirectory = { title, current, onSelected ->
                            javax.swing.SwingUtilities.invokeLater { appOrchestrator.handleDirectorySelection(title, current, onSelected) }
                        },
                        onSelectFile = { title, current, onSelected ->
                            javax.swing.SwingUtilities.invokeLater { appOrchestrator.handleFileSelection(title, current, onSelected) }
                        },
                    ),
            )
        }

        val isDark = androidx.compose.foundation.isSystemInDarkTheme()
        val m3Colors = if (isDark) org.edranor.omnix.theme.DarkColors else org.edranor.omnix.theme.LightColors
        val m2Colors =
            if (isDark) {
                androidx.compose.material.darkColors(
                    primary = m3Colors.primary,
                    primaryVariant = m3Colors.primaryContainer,
                    secondary = m3Colors.secondary,
                    background = m3Colors.background,
                    surface = m3Colors.surface,
                    onPrimary = m3Colors.onPrimary,
                    onSecondary = m3Colors.onSecondary,
                    onBackground = m3Colors.onBackground,
                    onSurface = m3Colors.onSurface,
                )
            } else {
                androidx.compose.material.lightColors(
                    primary = m3Colors.primary,
                    primaryVariant = m3Colors.primaryContainer,
                    secondary = m3Colors.secondary,
                    background = m3Colors.background,
                    surface = m3Colors.surface,
                    onPrimary = m3Colors.onPrimary,
                    onSecondary = m3Colors.onSecondary,
                    onBackground = m3Colors.onBackground,
                    onSurface = m3Colors.onSurface,
                )
            }

        androidx.compose.material3.MaterialTheme(colorScheme = m3Colors) {
            androidx.compose.material.MaterialTheme(colors = m2Colors) {
                bulkImportFiles?.let { files ->
                    org.edranor.omnix.ui.BulkImportPreviewDialog(
                        files = files,
                        useCase = org.koin.core.context.GlobalContext.get().get(),
                        onDismiss = { refreshNeeded ->
                            bulkImportFiles = null
                            if (refreshNeeded) {
                                org.edranor.omnix.core.utils.ImageMemoryCache.clear()
                                val appEventBus =
                                    org.koin.core.context.GlobalContext.getOrNull()
                                        ?.getOrNull<org.edranor.omnix.core.eventbus.AppEventBus>()
                                appEventBus?.notifyReferenceItemUpdated("")
                            }
                        },
                    )
                }

                importProgress?.let { progressState ->
                    ImportProgressDialog(
                        progress = progressState,
                    )
                }

                importedCount?.let { count ->
                    InfoDialog(title = "Import Complete", text = "Successfully imported $count items into your collection.", onDismiss = {
                        importedCount = null
                    })
                }

                backupPath?.let { path ->
                    FileExportSuccessDialog(
                        title = "Backup Complete",
                        message = "Database has been successfully backed up to:",
                        filePath = path,
                        onDismiss = { backupPath = null },
                    )
                }

                exportedPath?.let { ePath ->
                    FileExportSuccessDialog(
                        title = "Export Complete",
                        message = "Data has been successfully exported to:",
                        filePath = ePath,
                        onDismiss = { exportedPath = null },
                    )
                }

                if (showSwitchDatabaseDialog) {
                    val currentDb = appSettingsPrefs.get("active_database_name", "omnix.db")
                    val files =
                        remember(dbFilesRefreshTrigger) {
                            appOrchestrator.getAvailableDatabases()
                        }
                    SwitchDatabaseDialog(
                        availableDatabases = files,
                        currentDatabase = currentDb,
                        onDismiss = { showSwitchDatabaseDialog = false },
                        onDatabaseSelected = { selectedDb ->
                            appSettingsPrefs.put("active_database_name", selectedDb)
                            appSettingsPrefs.flush()
                            showSwitchDatabaseDialog = false
                            appOrchestrator.closeDatabase()
                            org.koin.core.context.stopKoin()
                            databaseRestartTrigger++
                            databaseSwitched = selectedDb
                        },
                    )
                }

                if (showDeleteDatabaseDialog) {
                    val currentDb = appSettingsPrefs.get("active_database_name", "omnix.db")
                    val files =
                        remember(dbFilesRefreshTrigger, showDeleteDatabaseDialog) {
                            appOrchestrator.getAvailableDatabases()
                        }
                    val lockedDbs =
                        remember(dbFilesRefreshTrigger, showDeleteDatabaseDialog) {
                            appOrchestrator.getDatabaseDeletionLocks()
                        }
                    DeleteDatabaseDialog(
                        availableDatabases = files,
                        currentDatabase = currentDb,
                        onDismiss = { showDeleteDatabaseDialog = false },
                        onDatabaseDeleted = { db ->
                            if (appOrchestrator.deleteDatabase(db)) {
                                dbFilesRefreshTrigger++
                            }
                            showDeleteDatabaseDialog = false
                        },
                        lockedDatabases = lockedDbs,
                    )
                }

                var customImportDirectory by remember { mutableStateOf<String?>(null) }
                if (showImportDialog) {
                    val activeImportLocation = customImportDirectory ?: appOrchestrator.getImportLocation()
                    val files =
                        remember(activeImportLocation, showImportDialog) {
                            appOrchestrator.getAvailableImportFiles(activeImportLocation)
                        }
                    val customScriptsList =
                        remember(showImportDialog) {
                            if (showImportDialog) customScriptRepo.getAllScripts() else emptyList()
                        }
                    val activeCategoryName =
                        remember(showImportDialog, databaseRestartTrigger) {
                            val activeCatId = databaseSettingsRepo.getSetting("last_active_category_id", null)
                            activeCatId?.let { id ->
                                database.collectiblesQueries.getCategorySummaryById(id).executeAsOneOrNull()?.let { summary ->
                                    summary.display_name?.takeIf { it.isNotBlank() } ?: summary.name
                                }
                            }
                        }
                    SelectFileDialog(
                        title = "Select Data File to Import",
                        availableFiles = files,
                        directoryPath = activeImportLocation,
                        initialCategory = activeCategoryName,
                        customScripts = customScriptsList,
                        onBrowseDirectory = {
                            appOrchestrator.handleDirectorySelection(
                                title = "Select Import Folder",
                                currentDir = activeImportLocation,
                            ) { selectedPath ->
                                customImportDirectory = selectedPath
                            }
                        },
                        onDismiss = { showImportDialog = false },
                        onFileSelected = { selectedFiles, selectedScriptId, includeSoldInventory, skipExisting, includeVariants ->
                            showImportDialog = false
                            importProgressFlow.value =
                                org.edranor.omnix.ImportProgressState(
                                    currentFileIndex = 1,
                                    totalFiles = selectedFiles.size,
                                    currentFileName = selectedFiles.firstOrNull() ?: "",
                                    stageDescription = "Starting import...",
                                )
                            scope.launch(Dispatchers.IO) {
                                importOrchestrator.runImport(
                                    selectedFiles = selectedFiles,
                                    selectedCustomScriptId = selectedScriptId,
                                    includeSoldInventory = includeSoldInventory,
                                    skipExisting = skipExisting,
                                    includeVariants = includeVariants,
                                    directory = activeImportLocation,
                                    onProgress = { progressState ->
                                        importProgressFlow.value = progressState
                                    },
                                    onComplete = { totalImported, combinedSettings ->
                                        importProgressFlow.value = null
                                        javax.swing.SwingUtilities.invokeLater {
                                            importedCount = totalImported
                                            if (combinedSettings.isNotEmpty()) settingsToImport = combinedSettings
                                            pendingRestart = true
                                        }
                                    },
                                )
                            }
                        },
                    )
                }

                settingsToImport?.let { importedSettings ->
                    org.edranor.omnix.ui.components.ConfirmationDialog(
                        title = "Import Custom Settings?",
                        text = "This file contains custom layouts and rules. Would you like to import them too?",
                        confirmText = "Import Settings",
                        cancelText = "Skip",
                        onConfirm = {
                            scope.launch(Dispatchers.IO) {
                                importedSettings.forEach { (key, value) -> databaseSettingsRepo.upsertSetting(key, value) }
                                org.edranor.omnix.data.repository.DatabaseSettingsEventBus.notifySettingsImported()
                                settingsToImport = null
                            }
                        },
                        onDismiss = { settingsToImport = null },
                    )
                }

                val noActiveImportDialogs = importedCount == null && settingsToImport == null && importProgress == null
                if (pendingRestart && noActiveImportDialogs) {
                    androidx.compose.runtime.LaunchedEffect(Unit) {
                        pendingRestart = false
                        databaseRestartTrigger++
                    }
                }

                if (restoreComplete) {
                    InfoDialog(
                        title = "Restore Complete",
                        text = "Database has been restored successfully.",
                        onDismiss = { restoreComplete = false },
                    )
                }

                databaseSwitched?.let { switched ->
                    InfoDialog(
                        title = "Database Switched",
                        text = "Active database is now $switched.",
                        onDismiss = { databaseSwitched = null },
                    )
                }
            }
        }
    }
}

/**
 * Threshold in pixels from the window boundary where Linux window managers (e.g., GNOME Mutter)
 * display directional resize cursors for window edges.
 */
private const val LINUX_RESIZE_BORDER_THRESHOLD_PX = 12

private fun isLinuxOrUnix(): Boolean =
    System.getProperty("os.name")?.lowercase()?.let {
        !it.contains("win") && !it.contains("mac")
    } ?: true

/**
 * Attaches an AWT event listener on Linux/Unix systems that detects when the mouse cursor transitions
 * from the window resize border back into the client area.
 *
 * In Compose Multiplatform Desktop on Linux (particularly over remote desktop sessions like Remmina / RDP / VNC),
 * GNOME Mutter sets native directional resize cursors on window edges. When the pointer moves back into the
 * client area, Compose Desktop suppresses native cursor updates if its internal hover icon state is already
 * [androidx.compose.ui.input.pointer.PointerIcon.Default]. This leaves the remote client stuck displaying
 * the resize cursor indefinitely.
 *
 * This listener monitors mouse movement and forces a native cursor update whenever the cursor transitions
 * inward from the window edge.
 *
 * @param window The top-level [java.awt.Window] to monitor.
 * @return A lambda to remove the listener upon window disposal.
 */
private fun attachLinuxCursorResetListener(window: java.awt.Window): () -> Unit {
    if (!isLinuxOrUnix()) return {}

    var wasNearEdgeOrOutside = true

    val cursorListener =
        java.awt.event.AWTEventListener { event ->
            if (event !is java.awt.event.MouseEvent) return@AWTEventListener
            val comp = event.component ?: return@AWTEventListener
            if (comp != window && !javax.swing.SwingUtilities.isDescendingFrom(comp, window)) return@AWTEventListener

            val frame = window as? java.awt.Frame
            val isMaximized =
                frame != null &&
                    (frame.extendedState and java.awt.Frame.MAXIMIZED_BOTH) == java.awt.Frame.MAXIMIZED_BOTH
            if (isMaximized) return@AWTEventListener

            if (window.width <= LINUX_RESIZE_BORDER_THRESHOLD_PX * 2 ||
                window.height <= LINUX_RESIZE_BORDER_THRESHOLD_PX * 2
            ) {
                return@AWTEventListener
            }

            val pt = javax.swing.SwingUtilities.convertPoint(comp, event.point, window)
            val isNearEdgeOrOutside =
                pt.x < LINUX_RESIZE_BORDER_THRESHOLD_PX ||
                    pt.y < LINUX_RESIZE_BORDER_THRESHOLD_PX ||
                    pt.x >= (window.width - LINUX_RESIZE_BORDER_THRESHOLD_PX) ||
                    pt.y >= (window.height - LINUX_RESIZE_BORDER_THRESHOLD_PX)

            when (event.id) {
                java.awt.event.MouseEvent.MOUSE_EXITED -> {
                    wasNearEdgeOrOutside = true
                }
                java.awt.event.MouseEvent.MOUSE_ENTERED,
                java.awt.event.MouseEvent.MOUSE_MOVED,
                java.awt.event.MouseEvent.MOUSE_DRAGGED,
                java.awt.event.MouseEvent.MOUSE_RELEASED,
                -> {
                    if (isNearEdgeOrOutside) {
                        wasNearEdgeOrOutside = true
                    } else if (wasNearEdgeOrOutside) {
                        wasNearEdgeOrOutside = false
                        val defaultCursor = java.awt.Cursor.getDefaultCursor()
                        window.cursor = defaultCursor
                        val contentPane = (window as? javax.swing.RootPaneContainer)?.contentPane
                        if (contentPane?.cursor == null || contentPane.cursor.type == java.awt.Cursor.DEFAULT_CURSOR) {
                            contentPane?.cursor = defaultCursor
                        }
                        if (comp != window) {
                            val compCursor = comp.cursor
                            if (compCursor == null || compCursor.type == java.awt.Cursor.DEFAULT_CURSOR) {
                                comp.cursor = defaultCursor
                            }
                        }
                    }
                }
            }
        }

    val mask = java.awt.AWTEvent.MOUSE_EVENT_MASK or java.awt.AWTEvent.MOUSE_MOTION_EVENT_MASK
    val toolkit = java.awt.Toolkit.getDefaultToolkit()
    toolkit.addAWTEventListener(cursorListener, mask)

    return {
        toolkit.removeAWTEventListener(cursorListener)
    }
}
