package org.edranor.omnix

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.edranor.omnix.database.OmnixDatabase
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.prefs.Preferences
import javax.swing.JFileChooser

const val DEFAULT_DATABASE_NAME = "omnix.db"

class AppOrchestrator(private val prefs: Preferences) {
    fun getDatabaseWorkspaceDir(): String {
        val configured = prefs.get("database_workspace_dir", "")
        if (configured.isNotEmpty()) return configured
        return System.getProperty("user.home") + File.separator + "Documents" + File.separator + "Omnix" + File.separator + "Databases"
    }

    fun initDatabase(): Pair<app.cash.sqldelight.db.SqlDriver, OmnixDatabase> {
        val dbDir = getDatabaseWorkspaceDir()
        File(dbDir).mkdirs()

        val dbName = prefs.get("active_database_name", DEFAULT_DATABASE_NAME)
        val dbFile = File(dbDir, dbName)

        val legacyFile = File("omnix.db")
        if (dbName == "omnix.db" && !dbFile.exists() && legacyFile.exists()) {
            legacyFile.copyTo(dbFile)
        }

        val driver = JdbcSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}")

        val currentVer =
            driver.executeQuery(
                identifier = null,
                sql = "PRAGMA user_version;",
                mapper = { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(
                        if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L,
                    )
                },
                parameters = 0,
                binders = null,
            ).value

        val tablesCount =
            driver.executeQuery(
                identifier = null,
                sql = "SELECT count(*) FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%';",
                mapper = { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(
                        if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L,
                    )
                },
                parameters = 0,
                binders = null,
            ).value

        val schemaVer = OmnixDatabase.Schema.version

        if (currentVer == 0L) {
            if (tablesCount == 0L) {
                OmnixDatabase.Schema.create(driver).value
            } else {
                val legacyVer = 1L
                if (legacyVer < schemaVer) {
                    OmnixDatabase.Schema.migrate(driver, legacyVer, schemaVer).value
                }
            }
            driver.execute(null, "PRAGMA user_version = $schemaVer", 0)
        } else if (currentVer < schemaVer) {
            OmnixDatabase.Schema.migrate(driver, currentVer, schemaVer).value
            driver.execute(null, "PRAGMA user_version = $schemaVer", 0)
        }

        return Pair(driver, OmnixDatabase(driver))
    }

    fun getBackupLocation(): String {
        val configured = prefs.get("default_backup_location", "")
        val location =
            if (configured.isNotEmpty()) {
                configured
            } else {
                System.getProperty("user.home") + File.separator + "Documents" +
                    File.separator + "Omnix" + File.separator + "Backups"
            }
        val file = File(location)
        if (!file.exists()) {
            file.mkdirs()
        }
        return location
    }

    fun getTransferLocation(): String {
        val configured = prefs.get("default_transfer_location", "")
        val location =
            if (configured.isNotEmpty()) {
                configured
            } else {
                System.getProperty("user.home") + File.separator + "Documents" +
                    File.separator + "Omnix" + File.separator + "Transfers"
            }
        val file = File(location)
        if (!file.exists()) {
            file.mkdirs()
        }
        return location
    }

    fun handleExport(
        content: String,
        defaultName: String,
    ): String {
        val transferDir = getTransferLocation()
        val destFile = File(transferDir, defaultName)
        destFile.writeText(content)
        println("Exported CSV to ${destFile.absolutePath}")
        return destFile.absolutePath
    }

    fun handleBackup(): String? {
        val backupDir = getBackupLocation()
        val formatter = DateTimeFormatter.ofPattern("yyyyMMdd.HHmmssSSS")
        val timestamp = LocalDateTime.now().format(formatter)

        val dbDir = getDatabaseWorkspaceDir()
        val dbName = prefs.get("active_database_name", "omnix.db")
        val nameWithoutExt = dbName.removeSuffix(".db")
        val fileName = "${nameWithoutExt}_backup_$timestamp.db"

        val destFile = File(backupDir, fileName)
        val sourceFile = File(dbDir, dbName)

        if (sourceFile.exists()) {
            sourceFile.copyTo(destFile, overwrite = true)
            println("Database backed up to ${destFile.absolutePath}")
            return destFile.absolutePath
        }

        return null
    }

    fun handleRestore(): Boolean {
        val dialog = FileDialog(null as Frame?, "Restore Database Backup", FileDialog.LOAD)
        dialog.directory = getBackupLocation()
        dialog.file = "*.db"
        dialog.isVisible = true

        val selectedDir = dialog.directory
        val selectedFile = dialog.file

        if (selectedDir != null && selectedFile != null) {
            val sourceFile = File(selectedDir, selectedFile)
            val dbDir = getDatabaseWorkspaceDir()
            val dbName = prefs.get("active_database_name", "omnix.db")
            val destFile = File(dbDir, dbName)
            if (sourceFile.exists()) {
                sourceFile.copyTo(destFile, overwrite = true)
                println("Database restored from ${sourceFile.absolutePath}")
                return true
            }
        }
        return false
    }

    fun handleDirectorySelection(
        title: String,
        currentDir: String,
        onSelected: (String) -> Unit,
    ) {
        val fileChooser =
            JFileChooser(currentDir).apply {
                fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
                dialogTitle = title
            }
        val result = fileChooser.showOpenDialog(null)
        if (result == JFileChooser.APPROVE_OPTION) {
            onSelected(fileChooser.selectedFile.absolutePath)
        }
    }

    fun handleFileSelection(
        title: String,
        currentDir: String,
        onSelected: (String) -> Unit,
    ) {
        val fileChooser =
            JFileChooser(currentDir).apply {
                fileSelectionMode = JFileChooser.FILES_ONLY
                dialogTitle = title
            }
        val result = fileChooser.showOpenDialog(null)
        if (result == JFileChooser.APPROVE_OPTION) {
            onSelected(fileChooser.selectedFile.absolutePath)
        }
    }

    fun createPlatformModule(
        driver: app.cash.sqldelight.db.SqlDriver,
        database: org.edranor.omnix.database.OmnixDatabase,
    ) = org.koin.dsl.module {
        single<app.cash.sqldelight.db.SqlDriver> { driver }
        single { database }
        single<com.russhwolf.settings.Settings> {
            com.russhwolf.settings.PreferencesSettings(prefs)
        }
        single<org.edranor.omnix.core.utils.TemplateEngine> { org.edranor.omnix.core.utils.PebbleTemplateEngine() }
    }
}
