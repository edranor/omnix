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

package org.edranor.omnix.feature.reports.ui

import androidx.compose.runtime.Composable

/**
 * Provides a platform-specific file picker launcher for exporting report templates.
 *
 * @param onExportComplete Callback invoked with success flag and the absolute saved file path (or null).
 * @return A function that takes (content, defaultFileName) to open the native save dialog.
 */
@Composable
expect fun rememberReportTemplateExportLauncher(onExportComplete: (Boolean, String?) -> Unit = { _, _ -> }): (String, String) -> Unit

/**
 * Provides a platform-specific file picker launcher for importing report templates.
 *
 * @param onTemplateLoaded Callback invoked with the raw template string loaded from disk, or null if cancelled.
 * @return A function to initiate the native file open dialog.
 */
@Composable
expect fun rememberReportTemplateImportLauncher(onTemplateLoaded: (String?) -> Unit): () -> Unit
