package org.edranor.omnix.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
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

@Composable
fun FrameWindowScope.DesktopApp(
    appOrchestrator: AppOrchestrator,
    appSettingsPrefs: Preferences,
    onExitRequested: () -> Unit,
) {
    androidx.compose.runtime.LaunchedEffect(Unit) {
        // Workaround for Compose Desktop Linux clipping bug on initial launch
        val currentWidth = window.width
        val currentHeight = window.height
        window.setSize(currentWidth, currentHeight + 1)
        @Suppress("MagicNumber")
        kotlinx.coroutines.delay(50)
        window.setSize(currentWidth, currentHeight)
    }

    var databaseRestartTrigger by remember { mutableStateOf(0) }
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
                onImportRequested = {
                    showImportDialog = true
                    true
                },
                onBulkImageImportRequested = {
                    val dialog = java.awt.FileDialog(window, "Select ANY image to import its ENTIRE folder", java.awt.FileDialog.LOAD)
                    dialog.isMultipleMode = true
                    dialog.isVisible = true
                    val selectedFiles = dialog.files ?: emptyArray()
                    if (selectedFiles.isNotEmpty()) {
                        val imagesToProcess =
                            if (selectedFiles.size == 1) {
                                selectedFiles.first().parentFile?.listFiles()?.filter {
                                    it.isFile && it.extension.lowercase() in listOf("jpg", "jpeg", "png", "webp")
                                } ?: emptyList()
                            } else {
                                selectedFiles.filter { it.isFile && it.extension.lowercase() in listOf("jpg", "jpeg", "png", "webp") }
                            }
                        if (imagesToProcess.isNotEmpty()) {
                            bulkImportFiles = imagesToProcess
                        }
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
                            if (refreshNeeded) databaseRestartTrigger++
                        },
                    )
                }

                importedCount?.let { count ->
                    InfoDialog(title = "Import Complete", text = "Successfully imported $count items into your collection.", onDismiss = {
                        importedCount = null
                    })
                }

                backupPath?.let { path ->
                    InfoDialog(
                        title = "Backup Complete",
                        text = "Database has been successfully backed up to:\n\n$path",
                        onDismiss = { backupPath = null },
                    )
                }

                exportedPath?.let { ePath ->
                    InfoDialog(
                        title = "Export Complete",
                        text = "Data has been successfully exported to:\n\n$ePath",
                        onDismiss = { exportedPath = null },
                    )
                }

                if (showSwitchDatabaseDialog) {
                    val dbDir = appOrchestrator.getDatabaseWorkspaceDir()
                    val currentDb = appSettingsPrefs.get("active_database_name", "omnix.db")
                    val files =
                        remember(dbFilesRefreshTrigger) {
                            File(dbDir).listFiles {
                                    f ->
                                f.extension == "db"
                            }?.map { it.name } ?: emptyList()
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
                    val dbDir = appOrchestrator.getDatabaseWorkspaceDir()
                    val currentDb = appSettingsPrefs.get("active_database_name", "omnix.db")
                    val files =
                        remember(dbFilesRefreshTrigger) {
                            File(dbDir).listFiles {
                                    f ->
                                f.extension == "db"
                            }?.map { it.name } ?: emptyList()
                        }
                    DeleteDatabaseDialog(
                        availableDatabases = files,
                        currentDatabase = currentDb,
                        onDismiss = { showDeleteDatabaseDialog = false },
                        onDatabaseDeleted = { db ->
                            val dbFile = File(dbDir, db)
                            if (dbFile.exists()) {
                                dbFile.delete()
                                dbFilesRefreshTrigger++
                            }
                            showDeleteDatabaseDialog = false
                        },
                    )
                }

                if (showImportDialog) {
                    val transferDir = appOrchestrator.getTransferLocation()
                    val files =
                        File(transferDir).listFiles {
                                f ->
                            f.extension == "csv" || f.extension == "json"
                        }?.map { it.name } ?: emptyList()
                    val customScriptsList =
                        remember(showImportDialog) {
                            if (showImportDialog) customScriptRepo.getAllScripts() else emptyList()
                        }
                    SelectFileDialog(
                        title = "Select Data File to Import",
                        availableFiles = files,
                        customScripts = customScriptsList,
                        onDismiss = { showImportDialog = false },
                        onFileSelected = { selectedFiles, selectedScriptId ->
                            showImportDialog = false
                            scope.launch(Dispatchers.IO) {
                                importOrchestrator.runImport(
                                    selectedFiles,
                                    selectedScriptId,
                                    onComplete = { totalImported, combinedSettings ->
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

                if (pendingRestart && importedCount == null && settingsToImport == null) {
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
