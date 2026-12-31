package org.edranor.omnix

import org.edranor.omnix.database.OmnixDatabase
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.prefs.Preferences
import javax.swing.JFileChooser

/**
 * Default database filename used by Omnix when no custom database is selected.
 */
const val DEFAULT_DATABASE_NAME = "omnix.db"

/**
 * Orchestrates application lifecycle, database connections, preferences, directory workspaces,
 * backups, restores, and import pipelines for the desktop application.
 *
 * @param prefs The user preferences node for persisting desktop configuration.
 * @param defaultDatabaseName The fallback filename for the primary SQLite database.
 * @param userHomeDir The path to the user's home directory.
 */
class AppOrchestrator(
    private val prefs: Preferences,
    private val defaultDatabaseName: String = "omnix.db",
    private val userHomeDir: String = System.getProperty("user.home"),
) : org.edranor.omnix.feature.api.DatabaseSyncProvider,
    org.edranor.omnix.core.warehouse.WarehouseWorkspaceService {
    private var currentDriver: app.cash.sqldelight.db.SqlDriver? = null
    private var currentDatabase: OmnixDatabase? = null

    /**
     * Returns the configured or default directory where Omnix database files are stored.
     *
     * @return Absolute path string to the database workspace folder.
     */
    fun getDatabaseWorkspaceDir(): String {
        val configured = prefs.get("database_workspace_dir", "")
        if (configured.isNotEmpty()) return configured
        return userHomeDir + File.separator + "Documents" + File.separator + "Omnix" +
            File.separator + "Data" + File.separator + "Databases"
    }

    /**
     * Resolves all valid database files currently located in the database workspace directory.
     *
     * @return List of database file names found in the workspace.
     */
    fun getAvailableDatabases(): List<String> {
        val dbDir = File(getDatabaseWorkspaceDir())
        return org.edranor.omnix.feature.catalog.domain.BulkImportFileFilter.resolveAvailableDatabaseFiles(dbDir)
    }

    /**
     * Checks each database file in the workspace for active/reserved/queued Storefront listings
     * in `inventory_item_storefront`, returning a map of filename to human-readable lock reason.
     */
    fun getDatabaseDeletionLocks(): Map<String, String> {
        val dbDir = File(getDatabaseWorkspaceDir())
        val locks = mutableMapOf<String, String>()
        for (name in getAvailableDatabases()) {
            val activeCount = countActiveStorefrontListings(File(dbDir, name))
            if (activeCount > 0) {
                locks[name] = "$activeCount Active Listings (cannot delete)"
            }
        }
        return locks
    }

    private fun countActiveStorefrontListings(dbFile: File): Int {
        if (!dbFile.exists() || !dbFile.canRead()) return 0
        return try {
            java.sql.DriverManager.getConnection("jdbc:sqlite:${dbFile.absolutePath}").use(::queryActiveListingsCount)
        } catch (_: Exception) {
            // Ignore unreadable or non-Omnix SQLite files
            0
        }
    }

    private fun queryActiveListingsCount(conn: java.sql.Connection): Int =
        conn.createStatement().use { stmt ->
            val hasTable =
                stmt.executeQuery(
                    "SELECT 1 FROM sqlite_master WHERE type='table' AND name='inventory_item_storefront'",
                ).use(java.sql.ResultSet::next)
            if (!hasTable) return 0
            stmt.executeQuery(
                "SELECT COUNT(*) FROM inventory_item_storefront WHERE listing_status IN ('ACTIVE', 'RESERVED', 'QUEUED')",
            ).use(::readFirstIntOrZero)
        }

    private fun readFirstIntOrZero(rs: java.sql.ResultSet): Int = if (rs.next()) rs.getInt(1) else 0

    /**
     * Deletes the database file with the specified name from the database workspace,
     * provided it is not currently active or locked by active Storefront listings.
     *
     * @param name The filename of the database to delete.
     * @return `true` if the database file was successfully deleted; `false` otherwise.
     */
    fun deleteDatabase(name: String): Boolean {
        val activeDbName = prefs.get("active_database_name", defaultDatabaseName)
        if (name.equals(activeDbName, ignoreCase = true)) {
            return false
        }
        if (getDatabaseDeletionLocks().containsKey(name)) {
            return false
        }
        val dbDir = File(getDatabaseWorkspaceDir())
        val dbFile = File(dbDir, name)
        return if (dbFile.exists()) {
            val deleted = dbFile.delete()
            if (deleted) {
                File(dbDir, "$name-wal").delete()
                File(dbDir, "$name-shm").delete()
            }
            deleted
        } else {
            false
        }
    }

    /**
     * Initializes and returns an [OmnixDatabase] instance, ensuring workspace directories exist,
     * migrating schema if necessary, and connecting the SQLite driver.
     *
     * @return An initialized [OmnixDatabase] instance.
     */
    fun initDatabase(): OmnixDatabase {
        val dbDir = getDatabaseWorkspaceDir()
        val targetDir = File(dbDir)
        targetDir.mkdirs()

        val dbName = prefs.get("active_database_name", defaultDatabaseName)
        val dbFile = File(dbDir, dbName)

        currentDriver?.close()
        val connectionProperties =
            java.util.Properties().apply {
                put("busy_timeout", "30000")
            }
        val driver =
            app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(
                url = "jdbc:sqlite:${dbFile.absolutePath}",
                properties = connectionProperties,
            )
        org.edranor.omnix.database.DatabaseMigrationManager().migrateIfNeeded(driver)
        currentDriver = driver
        val db = OmnixDatabase(driver)
        currentDatabase = db
        return db
    }

    private var currentApiServer: org.edranor.omnix.feature.api.ApiServer? = null

    /**
     * Optional desktop window callback invoked by the embedded API server (e.g. `/api/open-item`)
     * to bring the Omnix window to the front.
     */
    var onBringWindowToFront: (() -> Unit)? = null

    /**
     * Stops the embedded HTTP API server if running.
     */
    fun stopApiServer() {
        currentApiServer?.stop()
        currentApiServer = null
    }

    /**
     * Closes the currently active SQLite driver and releases database resources.
     */
    fun closeDatabase() {
        stopApiServer()
        currentDriver?.close()
        currentDriver = null
        currentDatabase = null
    }

    private val settingsRepository: org.edranor.omnix.domain.repository.SettingsRepository by lazy {
        org.edranor.omnix.data.repository.SettingsRepository(com.russhwolf.settings.PreferencesSettings(prefs))
    }

    /**
     * Creates an [ImportOrchestrator] configured with the active database, driver, and transfer directories.
     *
     * @param database The [OmnixDatabase] instance to import data into.
     * @return A configured [ImportOrchestrator] instance.
     */
    fun createImportOrchestrator(database: OmnixDatabase): ImportOrchestrator {
        return ImportOrchestrator(
            database = database,
            driver = currentDriver!!,
            transferDir = getImportLocation(),
            customScriptRepo = org.edranor.omnix.importer.CustomScriptRepository(database),
            settingsRepository = settingsRepository,
        )
    }

    /**
     * Retrieves or creates the directory used for database backups.
     *
     * @return Absolute path string to the backup folder.
     */
    fun getBackupLocation(): String {
        val configured = prefs.get("default_backup_location", "")
        val location =
            if (configured.isNotEmpty()) {
                configured
            } else {
                userHomeDir + File.separator + "Documents" +
                    File.separator + "Omnix" + File.separator + "Data" + File.separator + "Backups"
            }
        val file = File(location)
        if (!file.exists()) {
            file.mkdirs()
        }
        return location
    }

    /**
     * Retrieves or creates the directory used for incoming import files.
     *
     * @return Absolute path string to the import folder.
     */
    fun getImportLocation(): String {
        val configured = prefs.get("default_import_location", "")
        val location =
            if (configured.isNotEmpty()) {
                configured
            } else {
                userHomeDir + File.separator + "Documents" +
                    File.separator + "Omnix" + File.separator + "Data" + File.separator + "Imports"
            }
        val file = File(location)
        if (!file.exists()) {
            file.mkdirs()
        }
        return location
    }

    /**
     * Retrieves or creates the directory used for outgoing exported files.
     *
     * @return Absolute path string to the export folder.
     */
    fun getExportLocation(): String {
        val configured = prefs.get("default_export_location", "")
        val location =
            if (configured.isNotEmpty()) {
                configured
            } else {
                userHomeDir + File.separator + "Documents" +
                    File.separator + "Omnix" + File.separator + "Data" + File.separator + "Exports"
            }
        val file = File(location)
        if (!file.exists()) {
            file.mkdirs()
        }
        return location
    }

    /**
     * Retrieves or creates the directory used for import/export file transfers (legacy fallback).
     *
     * @return Absolute path string to the transfer folder.
     */
    fun getTransferLocation(): String {
        return getImportLocation()
    }

    /**
     * Scans the import location for supported CSV and JSON import data files.
     *
     * @param directoryPath Directory to scan for import files. Defaults to [getImportLocation].
     * @return List of filenames available for import.
     */
    fun getAvailableImportFiles(directoryPath: String = getImportLocation()): List<String> {
        val importDir = File(directoryPath)
        return org.edranor.omnix.feature.catalog.domain.BulkImportFileFilter.resolveAvailableDataFiles(importDir)
    }

    /**
     * Writes exported text content to a file in the export directory.
     *
     * @param content The text content to write.
     * @param defaultName The target filename.
     * @return The absolute path to the written export file.
     */
    fun handleExport(
        content: String,
        defaultName: String,
    ): String {
        val exportDir = getExportLocation()
        val destFile = File(exportDir, defaultName)
        destFile.writeText(content)
        org.edranor.omnix.core.logging.OmnixLogger.i("AppOrchestrator", "Exported CSV to ${destFile.absolutePath}")
        return destFile.absolutePath
    }

    /**
     * Creates a timestamped backup copy of the currently active database file in the backups directory.
     *
     * @return The absolute path of the created backup file, or `null` if the active database does not exist.
     */
    fun handleBackup(): String? {
        val backupDir = getBackupLocation()
        val formatter = DateTimeFormatter.ofPattern("yyyyMMdd.HHmmssSSS")
        val timestamp = LocalDateTime.now().format(formatter)

        val dbDir = getDatabaseWorkspaceDir()
        val dbName = prefs.get("active_database_name", defaultDatabaseName)
        val nameWithoutExt = dbName.removeSuffix(".db")
        val fileName = "${nameWithoutExt}_backup_$timestamp.db"

        val destFile = File(backupDir, fileName)
        val sourceFile = File(dbDir, dbName)

        if (sourceFile.exists()) {
            sourceFile.copyTo(destFile, overwrite = true)
            org.edranor.omnix.core.logging.OmnixLogger.i("AppOrchestrator", "Database backed up to ${destFile.absolutePath}")
            val eventBus = org.koin.core.context.GlobalContext.getOrNull()?.getOrNull<org.edranor.omnix.core.events.OmnixEventBus>()
            eventBus?.emit(
                org.edranor.omnix.core.events.OmnixEvent.DatabaseBackupCompleted(
                    backupFilePath = destFile.absolutePath,
                    fileSizeBytes = destFile.length(),
                ),
            )
            return destFile.absolutePath
        }

        return null
    }

    private var hasBackedUpOnExit = false

    /**
     * Checks if backup on exit is enabled in preferences.
     *
     * @return `true` if automatic backup on close is configured; `false` otherwise.
     */
    fun isBackupOnExitEnabled(): Boolean {
        return prefs.get("backup_on_exit", "false").toBoolean()
    }

    /**
     * Executes a backup on exit if enabled and not already performed during this shutdown sequence.
     *
     * @return The absolute path of the backup if created, or `null`.
     */
    fun handleBackupOnExit(): String? {
        if (!hasBackedUpOnExit && isBackupOnExitEnabled()) {
            hasBackedUpOnExit = true
            return handleBackup()
        }
        return null
    }

    /**
     * Prompts the user via a filtered file dialog (`.db` / `.sqlite` only) to select a
     * database backup file, validates its SQLite header, and restores it.
     *
     * @return `true` if the database was restored successfully; `false` otherwise.
     */
    fun handleRestore(): Boolean {
        val sourceFile = selectBackupFile(getBackupLocation()) ?: return false
        if (!isValidSqliteDatabaseFile(sourceFile)) {
            org.edranor.omnix.core.logging.OmnixLogger.w(
                "AppOrchestrator",
                "Rejected restore file (invalid SQLite header): ${sourceFile.absolutePath}",
            )
            javax.swing.JOptionPane.showMessageDialog(
                findActiveWindow(),
                "The selected file is not a valid SQLite database backup:\n${sourceFile.name}",
                "Invalid Backup File",
                javax.swing.JOptionPane.ERROR_MESSAGE,
            )
            return false
        }

        val dbDir = getDatabaseWorkspaceDir()
        val dbName = prefs.get("active_database_name", defaultDatabaseName)
        val destFile = File(dbDir, dbName)
        sourceFile.copyTo(destFile, overwrite = true)
        org.edranor.omnix.core.logging.OmnixLogger.i("AppOrchestrator", "Database restored from ${sourceFile.absolutePath}")
        return true
    }

    private fun selectBackupFile(initialDir: String): File? {
        val osName = System.getProperty("os.name").lowercase()
        val title = "Restore Database Backup"
        if (osName.contains("linux")) {
            val initialDirWithSlash = if (initialDir.endsWith(File.separator)) initialDir else "$initialDir${File.separator}"
            try {
                val zenityProc =
                    ProcessBuilder(
                        "zenity",
                        "--file-selection",
                        "--title=$title",
                        "--filename=$initialDirWithSlash",
                        "--file-filter=SQLite Database Backups (*.db, *.sqlite) | *.db *.sqlite",
                    ).start()
                val output = zenityProc.inputStream.bufferedReader().readText().trim()
                val exitCode = zenityProc.waitFor()
                return if (exitCode == 0 && output.isNotBlank()) File(output).takeIf { it.isFile } else null
            } catch (_: java.io.IOException) {
                // Zenity not installed; try kdialog
            }

            try {
                val kdialogProc =
                    ProcessBuilder(
                        "kdialog",
                        "--getopenfilename",
                        initialDir,
                        "*.db *.sqlite|SQLite Database Backups (*.db, *.sqlite)",
                        "--title",
                        title,
                    ).start()
                val output = kdialogProc.inputStream.bufferedReader().readText().trim()
                val exitCode = kdialogProc.waitFor()
                return if (exitCode == 0 && output.isNotBlank()) File(output).takeIf { it.isFile } else null
            } catch (_: java.io.IOException) {
                // Kdialog not installed; fall back to Swing chooser
            }
        }

        val fileChooser =
            JFileChooser().apply {
                dialogTitle = title
                fileSelectionMode = JFileChooser.FILES_ONLY
                isAcceptAllFileFilterUsed = false
                fileFilter = javax.swing.filechooser.FileNameExtensionFilter("SQLite Database Backups (*.db, *.sqlite)", "db", "sqlite")
                val dir = File(initialDir)
                if (dir.isDirectory) {
                    currentDirectory = dir
                }
            }
        val result = fileChooser.showOpenDialog(findActiveWindow())
        return if (result == JFileChooser.APPROVE_OPTION) fileChooser.selectedFile?.takeIf { it.isFile } else null
    }

    /**
     * Resolves and normalizes an initial path string into a [File] object, supporting tilde expansion
     * and resolving relative paths against [userHomeDir].
     */
    private fun resolveInitialFile(path: String): File? = resolveInitialFile(path, userHomeDir)

    /**
     * Locates the active or topmost visible Swing window/dialog to use as parent for modal dialogs.
     */
    private fun findActiveWindow(): java.awt.Window? {
        val allWindows = java.awt.Window.getWindows()
        return allWindows.lastOrNull { it is java.awt.Dialog && it.isVisible }
            ?: java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().activeWindow
            ?: allWindows.firstOrNull { it.isActive }
            ?: allWindows.firstOrNull()
    }

    /**
     * Opens a native directory chooser dialog and invokes the callback with the selected directory path.
     * Uses native OS file dialogs (matching system file dialogs) with Swing fallback.
     *
     * @param title Title to display on the directory chooser dialog.
     * @param currentDir The initial directory to open.
     * @param onSelected Callback invoked with the selected absolute directory path.
     */
    fun handleDirectorySelection(
        title: String,
        currentDir: String,
        onSelected: (String) -> Unit,
    ) {
        val initialPath = resolveInitialDirectory(currentDir, userHomeDir)
        val initialFile = File(initialPath)

        val osName = System.getProperty("os.name", "").lowercase()
        if (osName.contains("mac")) {
            when (val result = selectDirectoryViaMacNative(title, initialPath)) {
                is NativeDirectoryPickResult.Selected -> {
                    onSelected(result.path)
                    return
                }
                NativeDirectoryPickResult.Cancelled -> return
                NativeDirectoryPickResult.Unavailable -> Unit // Fall through to Swing chooser
            }
        } else if (osName.contains("nix") || osName.contains("nux") || osName.contains("aix")) {
            Thread {
                val selected = selectDirectoryViaLinuxNative(title, initialPath)
                if (selected != null) {
                    javax.swing.SwingUtilities.invokeLater { onSelected(selected) }
                }
            }.start()
            return
        }

        showSwingDirectoryChooser(title, initialFile, onSelected)
    }

    private fun selectDirectoryViaMacNative(
        title: String,
        initialPath: String,
    ): NativeDirectoryPickResult {
        val prev = System.getProperty("apple.awt.fileDialogForDirectories")
        return try {
            System.setProperty("apple.awt.fileDialogForDirectories", "true")
            val activeWindow = findActiveWindow()
            val dialog =
                when (activeWindow) {
                    is java.awt.Dialog -> FileDialog(activeWindow, title, FileDialog.LOAD)
                    is Frame -> FileDialog(activeWindow, title, FileDialog.LOAD)
                    else -> FileDialog(null as Frame?, title, FileDialog.LOAD)
                }
            dialog.directory = initialPath
            dialog.isVisible = true
            val selectedFile = dialog.file
            val selectedDir = dialog.directory
            val targetFile =
                when {
                    selectedFile != null && selectedDir != null -> File(selectedDir, selectedFile)
                    selectedFile != null -> File(selectedFile)
                    selectedDir != null -> File(selectedDir)
                    else -> null
                }
            if (targetFile != null && targetFile.exists()) {
                NativeDirectoryPickResult.Selected(targetFile.absolutePath)
            } else {
                NativeDirectoryPickResult.Cancelled
            }
        } catch (_: Exception) {
            NativeDirectoryPickResult.Unavailable
        } finally {
            if (prev != null) {
                System.setProperty("apple.awt.fileDialogForDirectories", prev)
            } else {
                System.clearProperty("apple.awt.fileDialogForDirectories")
            }
        }
    }

    private fun selectDirectoryViaLinuxNative(
        title: String,
        initialPath: String,
    ): String? {
        val initialDirWithSlash = if (initialPath.endsWith(File.separator)) initialPath else "$initialPath${File.separator}"
        return selectDirectoryWithNativeFallback(
            nativePickers =
                listOf(
                    {
                        pickDirectoryWithCommand(
                            listOf(
                                "zenity",
                                "--file-selection",
                                "--directory",
                                "--title=$title",
                                "--filename=$initialDirWithSlash",
                            ),
                        )
                    },
                    {
                        pickDirectoryWithCommand(
                            listOf("kdialog", "--getexistingdirectory", initialPath, "--title", title),
                        )
                    },
                ),
            fallbackPicker = {
                var fallbackResult: String? = null
                val latch = java.util.concurrent.CountDownLatch(1)
                javax.swing.SwingUtilities.invokeLater {
                    showSwingDirectoryChooser(title, File(initialPath)) { path ->
                        fallbackResult = path
                    }
                    latch.countDown()
                }
                latch.await()
                fallbackResult
            },
        )
    }

    private fun showSwingDirectoryChooser(
        title: String,
        initialFile: File?,
        onSelected: (String) -> Unit,
    ) {
        val fileChooser =
            JFileChooser().apply {
                fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
                dialogTitle = title
                if (initialFile != null) {
                    if (initialFile.isDirectory) {
                        currentDirectory = initialFile
                    } else if (initialFile.parentFile?.exists() == true) {
                        currentDirectory = initialFile.parentFile
                    }
                }
            }
        val activeWindow = findActiveWindow()
        val result = fileChooser.showOpenDialog(activeWindow)
        if (result == JFileChooser.APPROVE_OPTION && fileChooser.selectedFile != null) {
            onSelected(fileChooser.selectedFile.absolutePath)
        }
    }

    /**
     * Opens a native file dialog and invokes the callback with the selected file path.
     *
     * @param title Title to display on the file dialog.
     * @param currentDir The initial directory or file to open.
     * @param onSelected Callback invoked with the selected absolute file path.
     */
    fun handleFileSelection(
        title: String,
        currentDir: String,
        onSelected: (String) -> Unit,
    ) {
        val initialFile = resolveInitialFile(currentDir)
        val activeWindow = findActiveWindow()
        val dialog =
            when (activeWindow) {
                is java.awt.Dialog -> FileDialog(activeWindow, title, FileDialog.LOAD)
                is Frame -> FileDialog(activeWindow, title, FileDialog.LOAD)
                else -> FileDialog(null as Frame?, title, FileDialog.LOAD)
            }
        if (initialFile != null) {
            if (initialFile.isDirectory) {
                dialog.directory = initialFile.absolutePath
            } else {
                if (initialFile.parentFile?.exists() == true) {
                    dialog.directory = initialFile.parentFile?.absolutePath
                }
                if (initialFile.exists()) {
                    dialog.file = initialFile.name
                }
            }
        } else {
            dialog.directory = getTransferLocation()
        }
        dialog.isAlwaysOnTop = true
        dialog.isVisible = true

        val dir = dialog.directory
        val file = dialog.file
        if (dir != null && file != null) {
            onSelected(File(dir, file).absolutePath)
        }
    }

    /**
     * Resolves the absolute file path to the currently active SQLite database file.
     *
     * @return Absolute file path string to the database.
     */
    fun getActiveDatabasePath(): String {
        val dbDir = getDatabaseWorkspaceDir()
        val dbName = prefs.get("active_database_name", defaultDatabaseName)
        return File(dbDir, dbName).absolutePath
    }

    /**
     * Returns the name of the currently active database file.
     *
     * @return The active database filename (e.g. "omnix.db").
     */
    override fun getActiveDatabaseName(): String {
        return prefs.get("active_database_name", defaultDatabaseName)
    }

    override fun getDatabaseSizeBytes(databaseName: String?): Long {
        val name = databaseName ?: getActiveDatabaseName()
        val file = File(getDatabaseWorkspaceDir(), name)
        return if (file.exists()) file.length() else 0L
    }

    override fun createSnapshot(databaseName: String?): File? {
        val targetName = databaseName ?: getActiveDatabaseName()
        val activeName = getActiveDatabaseName()

        return if (targetName == activeName && currentDriver != null) {
            try {
                currentDriver?.execute(null, "PRAGMA wal_checkpoint(PASSIVE);", 0)
                val tempFile = File.createTempFile("omnix_sync_${targetName.removeSuffix(".db")}_", ".db")
                tempFile.delete()
                val sanitizedPath = tempFile.absolutePath.replace("'", "''")
                currentDriver?.execute(null, "VACUUM INTO '$sanitizedPath';", 0)
                if (tempFile.exists() && tempFile.length() > 0) {
                    cleanSnapshotDeltas(tempFile)
                    tempFile
                } else {
                    null
                }
            } catch (e: Exception) {
                org.edranor.omnix.core.logging.OmnixLogger.e(
                    "AppOrchestrator",
                    "Failed to create VACUUM INTO snapshot: ${e.message}",
                    e,
                )
                null
            }
        } else {
            val sourceFile = File(getDatabaseWorkspaceDir(), targetName)
            if (sourceFile.exists()) {
                val tempFile = File.createTempFile("omnix_sync_${targetName.removeSuffix(".db")}_", ".db")
                sourceFile.copyTo(tempFile, overwrite = true)
                cleanSnapshotDeltas(tempFile)
                tempFile
            } else {
                null
            }
        }
    }

    private fun cleanSnapshotDeltas(file: File) {
        try {
            val tempDriver = app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
            tempDriver.execute(null, "DELETE FROM sync_delta_log;", 0)
            tempDriver.execute(null, "PRAGMA wal_checkpoint(PASSIVE);", 0)
            tempDriver.close()
        } catch (e: Exception) {
            org.edranor.omnix.core.logging.OmnixLogger.w(
                "AppOrchestrator",
                "Could not clear sync_delta_log in snapshot: ${e.message}",
            )
        }
    }

    override fun mergeDeltas(
        payload: org.edranor.omnix.feature.sync.domain.SyncDeltaPayload,
    ): org.edranor.omnix.feature.sync.domain.SyncDeltaResponse {
        val db = currentDatabase ?: initDatabase()
        val appEventBus: org.edranor.omnix.core.eventbus.AppEventBus? =
            try {
                org.koin.core.context.GlobalContext.getOrNull()?.getOrNull()
            } catch (_: Exception) {
                null
            }
        val engine = org.edranor.omnix.feature.sync.domain.SyncMergeEngine(db, appEventBus)
        val response = engine.merge(payload)
        if (response.success) {
            try {
                db.collectiblesQueries.clearAllSyncDeltas()
                currentDriver?.execute(null, "PRAGMA wal_checkpoint(PASSIVE);", 0)
            } catch (e: Exception) {
                org.edranor.omnix.core.logging.OmnixLogger.w(
                    "AppOrchestrator",
                    "Failed to clear sync_delta_log or checkpoint after merge: ${e.message}",
                )
            }
        }
        return response
    }

    override suspend fun listWarehouses(): List<org.edranor.omnix.core.warehouse.WarehouseWorkspaceInfo> {
        val activeName = prefs.get("active_database_name", defaultDatabaseName)
        val locks = getDatabaseDeletionLocks()
        return getAvailableDatabases().map { name ->
            org.edranor.omnix.core.warehouse.WarehouseWorkspaceInfo(
                name = name,
                isActive = name.equals(activeName, ignoreCase = true),
                deletionLockReason = locks[name],
            )
        }
    }

    override suspend fun getDeletionLocks(): Map<String, String> = getDatabaseDeletionLocks()

    override suspend fun deleteWarehouse(name: String): Boolean = deleteDatabase(name)

    /**
     * Creates a Koin DI module providing desktop platform-specific dependencies.
     *
     * @param database The initialized [org.edranor.omnix.database.OmnixDatabase] instance.
     * @return A Koin [org.koin.core.module.Module] instance.
     */
    fun createPlatformModule(database: org.edranor.omnix.database.OmnixDatabase) =
        org.koin.dsl.module {
            single<org.edranor.omnix.core.warehouse.WarehouseWorkspaceService> { this@AppOrchestrator }
            single<app.cash.sqldelight.db.SqlDriver> { currentDriver!! }
            single {
                currentDatabase = database
                database
            }
            single<com.russhwolf.settings.Settings> {
                com.russhwolf.settings.PreferencesSettings(prefs)
            }
            single<() -> String?>(org.koin.core.qualifier.named("activeDatabasePathProvider")) {
                { getActiveDatabasePath() }
            }
            single<org.edranor.omnix.feature.ai.domain.VisionAiService> {
                org.edranor.omnix.feature.ai.data.JvmVisionAiService()
            }
            single<org.edranor.omnix.feature.ai.domain.GeminiAiService> {
                get<org.edranor.omnix.feature.ai.domain.VisionAiService>()
            }
            single<org.edranor.omnix.feature.catalog.domain.PerceptualHashCalculator> {
                val fileSystemManager: org.edranor.omnix.core.utils.FileSystemManager = get()
                org.edranor.omnix.feature.catalog.domain.PythonPerceptualHashCalculator(
                    pluginDirProvider = { fileSystemManager.getDefaultPluginsDir() },
                    fallbackCalculator = org.edranor.omnix.feature.catalog.domain.JvmPerceptualHashCalculator(),
                )
            }
            single<org.edranor.omnix.feature.api.ApiServer> {
                currentApiServer?.stop()
                val colnectImporter =
                    org.edranor.omnix.importer.ColnectQuickJsImporter(
                        org.edranor.omnix.importer.OmnixJsonImporter(
                            categoriesRepository = get(),
                            countriesRepository = get(),
                            publishersRepository = get(),
                            referenceItemsRepository = get(),
                            dataSourcesRepository = get(),
                            inventoryRepository = getOrNull(),
                            variantsRepository = getOrNull(),
                            imageRepository = getOrNull(),
                            settingsRepository = getOrNull(),
                            currenciesRepository = getOrNull(),
                            certificationServicesRepository = getOrNull(),
                            savedDatasetsRepository = getOrNull(),
                            appEventBus = get(),
                            collectibleSetRepository = getOrNull(),
                            catalogSectionRepository = getOrNull(),
                            conditionsRepository = getOrNull(),
                            storefrontRepository = getOrNull(),
                            valuationRepository = getOrNull(),
                            countryGroupRepository = getOrNull(),
                        ),
                    )
                val server =
                    org.edranor.omnix.feature.api.JvmEmbeddedApiServer(
                        activeItemTracker = get(),
                        imageRepository = get(),
                        onImageClipped = { itemId ->
                            get<org.edranor.omnix.core.eventbus.AppEventBus>().notifyReferenceItemUpdated(itemId)
                        },
                        geminiAiService = get(),
                        settingsRepository = get(),
                        appEventBus = get(),
                        visualSearchUseCase = getOrNull(),
                        referenceItemsRepository = getOrNull(),
                        databaseSyncProvider = this@AppOrchestrator,
                        inventoryRepository = getOrNull(),
                        storefrontSkuResolver = { sku ->
                            database.storefrontQueries.getStorefrontListingBySku(sku).executeAsOneOrNull()?.inventory_item_id
                        },
                        onBringToFront = { onBringWindowToFront?.invoke() },
                        colnectImporter = colnectImporter,
                        publishersRepository = getOrNull(),
                    )
                currentApiServer = server
                val settings: org.edranor.omnix.domain.repository.SettingsRepository = get()
                if (settings.apiServerEnabled.value) {
                    server.start(settings.apiServerPort.value)
                }
                server
            }
        }
}

internal fun resolveInitialFile(
    path: String,
    homeDir: String,
): File? {
    val cleanPath = path.trim().removeSurrounding("\"").removeSurrounding("'")
    if (cleanPath.isBlank()) return null
    val resolvedPath =
        when {
            cleanPath == "~" -> homeDir
            cleanPath.startsWith("~/") -> homeDir + File.separator + cleanPath.removePrefix("~/")
            cleanPath.startsWith("~\\") -> homeDir + File.separator + cleanPath.removePrefix("~\\")
            else -> cleanPath
        }
    val file = File(resolvedPath)
    return if (file.isAbsolute) file else File(homeDir, resolvedPath)
}

internal fun resolveInitialDirectory(
    path: String,
    homeDir: String,
): String {
    val initialFile = resolveInitialFile(path, homeDir)
    return generateSequence(initialFile) { it.parentFile }
        .firstOrNull { it.isDirectory && (it == initialFile || it.parentFile != null) }
        ?.absolutePath
        ?: homeDir
}

internal sealed interface NativeDirectoryPickResult {
    data class Selected(val path: String) : NativeDirectoryPickResult

    data object Cancelled : NativeDirectoryPickResult

    data object Unavailable : NativeDirectoryPickResult
}

internal data class ProcessCommandResult(
    val exitCode: Int,
    val output: String,
)

private fun runNativePickerCommand(command: List<String>): ProcessCommandResult {
    val process = ProcessBuilder(command).start()
    val output = process.inputStream.bufferedReader().readText()
    val exitCode = process.waitFor()
    return ProcessCommandResult(exitCode = exitCode, output = output)
}

internal fun pickDirectoryWithCommand(
    command: List<String>,
    runCommand: (List<String>) -> ProcessCommandResult = ::runNativePickerCommand,
    directoryExists: (String) -> Boolean = { File(it).exists() },
): NativeDirectoryPickResult {
    val result =
        try {
            runCommand(command)
        } catch (_: java.io.IOException) {
            return NativeDirectoryPickResult.Unavailable
        }
    val trimmed = result.output.trim()
    return if (result.exitCode == 0 && trimmed.isNotBlank() && directoryExists(trimmed)) {
        NativeDirectoryPickResult.Selected(trimmed)
    } else {
        NativeDirectoryPickResult.Cancelled
    }
}

internal fun selectDirectoryWithNativeFallback(
    nativePickers: List<() -> NativeDirectoryPickResult>,
    fallbackPicker: () -> String?,
): String? {
    for (picker in nativePickers) {
        when (val result = picker()) {
            is NativeDirectoryPickResult.Selected -> return result.path
            NativeDirectoryPickResult.Cancelled -> return null
            NativeDirectoryPickResult.Unavailable -> continue
        }
    }
    return fallbackPicker()
}

private val SQLITE_HEADER_MAGIC = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)

/**
 * Validates that [file] exists, is a regular file, and begins with the 16-byte SQLite 3 format header.
 */
internal fun isValidSqliteDatabaseFile(file: File): Boolean {
    if (!file.isFile || file.length() < SQLITE_HEADER_MAGIC.size) return false
    val header = ByteArray(SQLITE_HEADER_MAGIC.size)
    return try {
        file.inputStream().use { input ->
            input.read(header) == SQLITE_HEADER_MAGIC.size && header.contentEquals(SQLITE_HEADER_MAGIC)
        }
    } catch (_: Exception) {
        false
    }
}
