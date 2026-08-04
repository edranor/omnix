package org.edranor.timbrix

import androidx.compose.ui.window.ComposeUIViewController

@Suppress("FunctionName", "FunctionNaming")
fun MainViewController(onImportRequested: () -> Unit = {}) = ComposeUIViewController { App(onImportRequested = onImportRequested) }
