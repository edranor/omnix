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

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import org.edranor.omnix.database.OmnixDatabase
import org.koin.dsl.module

/**
 * Main activity for the Omnix Android application.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        
        val driver = AndroidSqliteDriver(OmnixDatabase.Schema, applicationContext, "omnix.db")
        val database = OmnixDatabase(driver)
        
        val platformModule = module {
            single<app.cash.sqldelight.db.SqlDriver> { driver }
            single { database }
            single<com.russhwolf.settings.Settings> { 
                com.russhwolf.settings.SharedPreferencesSettings(
                    applicationContext.getSharedPreferences("omnix_settings", android.content.Context.MODE_PRIVATE)
                ) 
            }
            single<org.edranor.omnix.core.utils.TemplateEngine> { 
                org.edranor.omnix.core.utils.FallbackTemplateEngine() 
            }
        }

        setContent {
            App(platformModule = platformModule)
        }
    }
}

/**
 * Preview composable for the main application on Android.
 */
@Suppress("FunctionNaming")
@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
