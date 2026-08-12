package org.edranor.timbrix.feature.referencedata.ui

import androidx.compose.runtime.Composable

@Composable
actual fun rememberSchemaExportLauncher(onExportComplete: (Boolean) -> Unit): (String, String) -> Unit {
    return { _, _ -> onExportComplete(false) }
}

@Composable
actual fun rememberSchemaImportLauncher(onFilePicked: (String?) -> Unit): () -> Unit {
    return {}
}
