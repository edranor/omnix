package org.edranor.omnix.di

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.russhwolf.settings.PreferencesSettings
import com.russhwolf.settings.Settings
import org.edranor.omnix.database.DatabaseMigrationManager
import org.edranor.omnix.database.OmnixDatabase
import org.koin.core.qualifier.named
import org.koin.dsl.module
import java.util.prefs.Preferences

/**
 * Desktop application dependency injection module providing SQLite drivers,
 * [OmnixDatabase], and multiplatform settings.
 */
val desktopAppModule =
    module {
        single<SqlDriver> {
            val dbPath = get<String>(named("dbPath"))
            val connectionProperties =
                java.util.Properties().apply {
                    put("busy_timeout", "30000")
                }
            val driver = JdbcSqliteDriver("jdbc:sqlite:$dbPath", connectionProperties)
            DatabaseMigrationManager().migrateIfNeeded(driver)
            driver
        }
        single { OmnixDatabase(get()) }
        single<Settings> {
            val prefs = get<Preferences>()
            PreferencesSettings(prefs)
        }
    }
