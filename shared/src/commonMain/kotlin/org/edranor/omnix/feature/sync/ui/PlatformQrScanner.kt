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

package org.edranor.omnix.feature.sync.ui

/**
 * Platform abstraction for scanning QR codes using the device camera.
 */
expect object PlatformQrScanner {
    /**
     * Whether camera-based QR scanning is supported on this platform.
     */
    val isSupported: Boolean

    /**
     * Launches the camera scanner interface to read a QR code.
     *
     * @param onScanned Callback invoked on the main thread when a QR code is recognized.
     * @param onDismiss Callback invoked when the user cancels or closes the scanner.
     */
    fun startScan(
        onScanned: (String) -> Unit,
        onDismiss: () -> Unit = {},
    )
}
