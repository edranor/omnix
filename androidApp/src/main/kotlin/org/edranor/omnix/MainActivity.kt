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

/**
 * Main activity for the Omnix Android application.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val isCompanion = packageName.endsWith(".companion")
        val app = application as? OmnixApplication
        val platformModule = app?.platformModule ?: org.koin.dsl.module { }
        setContent {
            if (isCompanion) {
                org.edranor.omnix.companion.CompanionApp(
                    platformModule = platformModule,
                    onDatabaseReloaded = {
                        app?.restartApp() ?: run {
                            app?.closeDatabase()
                            recreate()
                        }
                    },
                )
            } else {
                App(
                    platformModule = platformModule,
                    hostActions =
                        AppHostActions(
                            onDatabaseReloaded = {
                                app?.restartApp() ?: run {
                                    app?.closeDatabase()
                                    recreate()
                                }
                            },
                        ),
                )
            }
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
