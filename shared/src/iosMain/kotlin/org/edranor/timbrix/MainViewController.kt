package org.edranor.timbrix

import androidx.compose.ui.window.ComposeUIViewController
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import org.edranor.timbrix.shared.db.TimbrixDatabase
import org.koin.dsl.module

@Suppress("FunctionName", "FunctionNaming")
fun MainViewController(onImportRequested: () -> Unit = {}) =
    ComposeUIViewController {
        val driver = NativeSqliteDriver(TimbrixDatabase.Schema, "timbrix.db")
        val database = TimbrixDatabase(driver)

        val platformModule =
            module {
                single { database }
                single<com.russhwolf.settings.Settings> { 
                    com.russhwolf.settings.NSUserDefaultsSettings(platform.Foundation.NSUserDefaults.standardUserDefaults) 
                }
            }

        App(platformModule = platformModule, onImportRequested = onImportRequested)
    }
