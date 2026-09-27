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

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.runtime.Composable

/**
 * Remembers a dataset export launcher for Android.
 */
@Composable
actual fun rememberDatasetExportLauncher(onExportComplete: (Boolean, String?) -> Unit): (String, String) -> Unit {
    return { _, _ -> onExportComplete(false, null) }
}

/**
 * Remembers a dataset import launcher for Android.
 */
@Composable
actual fun rememberDatasetImportLauncher(onFilePicked: (String?) -> Unit): () -> Unit {
    return {}
}
