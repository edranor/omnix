package org.edranor.omnix.di

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.database.DatabaseMigrationManager
import org.koin.core.qualifier.named
import org.koin.dsl.module
import com.russhwolf.settings.Settings
import com.russhwolf.settings.PreferencesSettings
import java.util.prefs.Preferences

val desktopAppModule = module {
    single<SqlDriver> {
        val dbPath = get<String>(named("dbPath"))
        val driver = JdbcSqliteDriver("jdbc:sqlite:$dbPath")
        DatabaseMigrationManager().migrateIfNeeded(driver)
        driver
    }
    single { OmnixDatabase(get()) }
    single<Settings> {
        val prefs = get<Preferences>()
        PreferencesSettings(prefs)
    }
    single<org.edranor.omnix.core.utils.TemplateEngine> { org.edranor.omnix.core.utils.PebbleTemplateEngine() }
}
