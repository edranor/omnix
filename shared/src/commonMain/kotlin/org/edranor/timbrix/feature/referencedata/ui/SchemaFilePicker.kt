package org.edranor.timbrix.feature.referencedata.ui

import androidx.compose.runtime.Composable

@Composable
expect fun rememberSchemaExportLauncher(onExportComplete: (Boolean) -> Unit): (String, String) -> Unit

@Composable
expect fun rememberSchemaImportLauncher(onFilePicked: (String?) -> Unit): () -> Unit
