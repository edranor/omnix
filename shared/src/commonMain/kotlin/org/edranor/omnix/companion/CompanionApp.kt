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

package org.edranor.omnix.companion

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import org.edranor.omnix.companion.ui.CompanionShell
import org.edranor.omnix.di.appModule
import org.edranor.omnix.di.repositoryModule
import org.edranor.omnix.theme.DarkColors
import org.edranor.omnix.theme.LightColors
import org.koin.compose.KoinApplication
import org.koin.compose.KoinContext
import org.koin.core.Koin
import org.koin.dsl.module

/**
 * Main application entry point for the standalone Omnix Companion application on Android and iOS.
 *
 * Sets up Koin dependency injection, Material Theme, and hosts [CompanionShell].
 *
 * @param platformModule Platform-specific Koin module to inject dependencies.
 * @param koin Optional pre-built Koin instance (useful on iOS to prevent double-initialization).
 * @param onExitCompanionMode Optional callback when embedded in iPad companion mode.
 * @param onDatabaseReloaded Callback invoked when a snapshot database has been restored.
 */
@Suppress("FunctionName")
@Composable
fun CompanionApp(
    platformModule: org.koin.core.module.Module = module { },
    koin: Koin? = null,
    onExitCompanionMode: (() -> Unit)? = null,
    onDatabaseReloaded: () -> Unit = {},
) {
    org.edranor.omnix.core.resources.registerComposeBundledResources()
    val isDark = isSystemInDarkTheme()
    val colors = if (isDark) DarkColors else LightColors

    val content: @Composable () -> Unit = {
        MaterialTheme(colorScheme = colors) {
            CompanionShell(
                onExitCompanionMode = onExitCompanionMode,
                onDatabaseReloaded = onDatabaseReloaded,
            )
        }
    }

    if (koin != null) {
        KoinContext(koin, content = content)
    } else {
        KoinApplication(application = {
            modules(appModule, repositoryModule, platformModule)
        }) {
            content()
        }
    }
}
