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

import android.app.Application
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.russhwolf.settings.Settings
import com.russhwolf.settings.SharedPreferencesSettings
import org.edranor.omnix.database.DatabaseMigrationManager
import org.edranor.omnix.database.OmnixDatabase
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Android Application class managing application-scoped database driver and Koin platform module.
 */
class OmnixApplication : Application() {
    private var _driver: SqlDriver? = null

    val driver: SqlDriver
        get() {
            if (_driver == null) {
                val d = AndroidSqliteDriver(OmnixDatabase.Schema, applicationContext, "omnix.db")
                DatabaseMigrationManager().migrateIfNeeded(d)
                _driver = d
            }
            return _driver!!
        }

    /**
     * Closes the active database connection and resets the driver instance.
     */
    fun closeDatabase() {
        try {
            _driver?.close()
        } catch (_: Exception) {}
        _driver = null
    }

    /**
     * Resets the database driver, terminates the active Koin container, and restarts the
     * application process cleanly. Essential after replacing the master SQLite database via sync.
     */
    fun restartApp() {
        closeDatabase()
        try {
            org.koin.core.context.stopKoin()
        } catch (_: Exception) {}
        val intent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        if (intent != null) {
            startActivity(intent)
            Runtime.getRuntime().exit(0)
        }
    }

    val database: OmnixDatabase
        get() = OmnixDatabase(driver)

    override fun onCreate() {
        super.onCreate()
        org.edranor.omnix.core.resources.registerComposeBundledResources()
        org.edranor.omnix.feature.sync.domain.PlatformDatabaseRestorer.appContext = applicationContext
        org.edranor.omnix.feature.sync.domain.PlatformDatabaseRestorer.closeDatabaseAction = {
            closeDatabase()
        }
    }

    val platformModule: Module
        get() =
            module {
                single<SqlDriver> { driver }
                single { database }
                single<Settings> {
                    SharedPreferencesSettings(
                        applicationContext.getSharedPreferences("omnix_settings", MODE_PRIVATE),
                    )
                }
            }
}
