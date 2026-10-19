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

package org.edranor.omnix.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import platform.UIKit.UIApplication

/**
 * iOS implementation of [PlatformKeepScreenOn] toggling [UIApplication.idleTimerDisabled].
 *
 * @param enabled Whether to prevent the screen from turning off / sleeping.
 */
@Composable
actual fun PlatformKeepScreenOn(enabled: Boolean) {
    DisposableEffect(enabled) {
        val app = UIApplication.sharedApplication
        val previousState = app.idleTimerDisabled
        if (enabled) {
            app.idleTimerDisabled = true
        }
        onDispose {
            app.idleTimerDisabled = previousState
        }
    }
}
