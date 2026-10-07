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
import org.edranor.omnix.core.utils.FallbackTemplateEngine
import org.edranor.omnix.core.utils.TemplateEngine
import org.edranor.omnix.database.DatabaseMigrationManager
import org.edranor.omnix.database.OmnixDatabase
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Android Application class managing application-scoped database driver and Koin platform module.
 */
class OmnixApplication : Application() {
    val driver: SqlDriver by lazy {
        val d = AndroidSqliteDriver(OmnixDatabase.Schema, applicationContext, "omnix.db")
        DatabaseMigrationManager().migrateIfNeeded(d)
        d
    }

    val database: OmnixDatabase by lazy {
        OmnixDatabase(driver)
    }

    val platformModule: Module by lazy {
        module {
            single<SqlDriver> { driver }
            single { database }
            single<Settings> {
                SharedPreferencesSettings(
                    applicationContext.getSharedPreferences("omnix_settings", MODE_PRIVATE),
                )
            }
            single<TemplateEngine> {
                FallbackTemplateEngine()
            }
        }
    }
}
