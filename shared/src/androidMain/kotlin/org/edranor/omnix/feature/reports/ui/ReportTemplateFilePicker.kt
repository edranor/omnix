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
 * Android launcher for exporting report templates (stubbed for non-desktop).
 *
 * @param onExportComplete Callback invoked with export result.
 */
@Composable
actual fun rememberReportTemplateExportLauncher(onExportComplete: (Boolean, String?) -> Unit): (String, String) -> Unit =
    { _, _ -> onExportComplete(false, null) }

/**
 * Android launcher for importing report templates (stubbed for non-desktop).
 *
 * @param onTemplateLoaded Callback invoked with imported template content.
 */
@Composable
actual fun rememberReportTemplateImportLauncher(onTemplateLoaded: (String?) -> Unit): () -> Unit = {}
