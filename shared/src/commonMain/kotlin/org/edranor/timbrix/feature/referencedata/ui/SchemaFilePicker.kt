package org.edranor.timbrix.feature.referencedata.ui

import androidx.compose.runtime.Composable

/**
 * Provides a platform-specific file picker launcher for exporting schema JSON files.
 *
 * @param onExportComplete Callback invoked with true if the export succeeded, false otherwise.
 * @return A function that takes a (fileName, jsonContent) to initiate the save dialog.
 */
@Composable
expect fun rememberSchemaExportLauncher(onExportComplete: (Boolean) -> Unit): (String, String) -> Unit

/**
 * Provides a platform-specific file picker launcher for importing schema JSON files.
 *
 * @param onFilePicked Callback invoked with the selected file's raw JSON content, or null if cancelled.
 * @return A function to initiate the file open dialog.
 */
@Composable
expect fun rememberSchemaImportLauncher(onFilePicked: (String?) -> Unit): () -> Unit
