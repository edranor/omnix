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

@file:Suppress(
    "LongMethod",
    "CyclomaticComplexMethod",
    "TooManyFunctions",
    "MaxLineLength",
    "FunctionNaming",
    "TooGenericExceptionCaught",
    "SwallowedException",
)

package org.edranor.omnix

import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import org.edranor.omnix.core.AppInfo
import org.edranor.omnix.ui.DesktopApp
import java.util.prefs.Preferences

/**
 * Default desktop application window width in density-independent pixels (dp).
 */
private const val DEFAULT_WINDOW_WIDTH = 1200f

/**
 * Default desktop application window height in density-independent pixels (dp).
 */
private const val DEFAULT_WINDOW_HEIGHT = 800f

/**
 * Persists current window dimensions and coordinates into the provided preferences node.
 *
 * @param prefs Preferences node where window bounds are stored.
 * @param windowState Current Compose window state containing size and position.
 */
private fun saveWindowState(
    prefs: Preferences,
    windowState: androidx.compose.ui.window.WindowState,
) {
    prefs.putFloat("width", windowState.size.width.value)
    prefs.putFloat("height", windowState.size.height.value)
    if (windowState.position is WindowPosition.Absolute) {
        val absPos = windowState.position as WindowPosition.Absolute
        prefs.putFloat("x", absPos.x.value)
        prefs.putFloat("y", absPos.y.value)
    }
}

private const val SIZE_ARG_PREFIX = "--size="
private const val SIZE_ARG_FLAG = "--size"

/**
 * Parses an optional `--size=WIDTHxHEIGHT` or `--size WIDTHxHEIGHT` launch argument.
 *
 * Returns `null` if no size flag is provided or if the supplied value is invalid.
 */
internal fun parseWindowSizeArg(
    args: Array<String>,
    onWarning: (String) -> Unit = { System.err.println(it) },
): DpSize? {
    var rawValue: String? = null
    var index = 0
    while (index < args.size) {
        val arg = args[index]
        when {
            arg.startsWith(SIZE_ARG_PREFIX) -> {
                rawValue = arg.removePrefix(SIZE_ARG_PREFIX)
            }
            arg == SIZE_ARG_FLAG -> {
                if (index + 1 < args.size) {
                    rawValue = args[++index]
                } else {
                    onWarning("Missing value for --size. Expected WIDTHxHEIGHT (e.g., --size=1920x1080).")
                    return null
                }
            }
        }
        index++
    }

    if (rawValue == null) return null

    val parts = rawValue.trim().split('x', 'X')
    if (parts.size != 2) {
        onWarning("Invalid --size value '$rawValue'. Expected WIDTHxHEIGHT (e.g., --size=1920x1080).")
        return null
    }

    val width = parts[0].trim().toFloatOrNull()?.takeIf { it.isFinite() && it > 0f }
    val height = parts[1].trim().toFloatOrNull()?.takeIf { it.isFinite() && it > 0f }
    if (width == null || height == null) {
        onWarning("Invalid --size value '$rawValue'. Width and height must be positive numbers.")
        return null
    }

    return DpSize(width.dp, height.dp)
}

/**
 * Main application entry point for the desktop Compose UI.
 */
fun main(args: Array<String>) {
    val cliWindowSize = parseWindowSizeArg(args)
    System.setProperty("apple.awt.application.name", AppInfo.APP_NAME)
    try {
        javax.swing.UIManager.setLookAndFeel(javax.swing.UIManager.getSystemLookAndFeelClassName())
    } catch (e: Exception) {
        // Ignore
    }

    var orchestratorRef: AppOrchestrator? = null

    // Register JVM shutdown hook for terminal SIGINT / SIGTERM signals
    Runtime.getRuntime().addShutdownHook(
        Thread(
            {
                orchestratorRef?.handleBackupOnExit()
                org.edranor.omnix.core.utils.ProcessRegistry.terminateAll()
                orchestratorRef?.stopApiServer()
                orchestratorRef?.closeDatabase()
            },
            "Omnix-Shutdown-Hook",
        ),
    )

    application {
        val appSettingsPrefs = Preferences.userRoot().node("omnix_settings")
        val prefs = Preferences.userRoot().node("omnix_window")

        val appOrchestrator =
            remember {
                AppOrchestrator(appSettingsPrefs).also { orchestratorRef = it }
            }

        fun handleShutdown() {
            appOrchestrator.handleBackupOnExit()
            org.edranor.omnix.core.utils.ProcessRegistry.terminateAll()
            appOrchestrator.stopApiServer()
            appOrchestrator.closeDatabase()
        }

        val savedWidth = prefs.getFloat("width", DEFAULT_WINDOW_WIDTH)
        val savedHeight = prefs.getFloat("height", DEFAULT_WINDOW_HEIGHT)
        val savedX = prefs.getFloat("x", Float.NaN)
        val savedY = prefs.getFloat("y", Float.NaN)

        val initialSize = cliWindowSize ?: DpSize(savedWidth.dp, savedHeight.dp)
        val initialPosition =
            if (savedX.isNaN() || savedY.isNaN()) {
                WindowPosition.PlatformDefault
            } else {
                WindowPosition(savedX.dp, savedY.dp)
            }

        val windowState =
            rememberWindowState(
                size = initialSize,
                position = initialPosition,
            )

        Window(
            onCloseRequest = {
                if (cliWindowSize == null) {
                    saveWindowState(prefs, windowState)
                }
                handleShutdown()
                exitApplication()
            },
            state = windowState,
            title = AppInfo.APP_NAME,
            icon = org.edranor.omnix.ui.omnixLogoPainter(),
            onPreviewKeyEvent = { event ->
                org.edranor.omnix.ui.navigation.WindowKeyEventDispatcher.dispatch(event)
            },
        ) {
            androidx.compose.runtime.LaunchedEffect(window) {
                org.edranor.omnix.feature.catalog.ui.DesktopExternalDropBridge.installOnWindow(window)
            }
            DesktopApp(
                appOrchestrator = appOrchestrator,
                appSettingsPrefs = appSettingsPrefs,
                onExitRequested = {
                    if (cliWindowSize == null) {
                        saveWindowState(prefs, windowState)
                    }
                    handleShutdown()
                    exitApplication()
                },
            )
        }
    }
}
