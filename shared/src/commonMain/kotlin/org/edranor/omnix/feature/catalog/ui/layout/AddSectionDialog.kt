/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.edranor.omnix.feature.catalog.ui.layout

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.*

/**
 * Modal dialog for inputting and adding a new section node to the layout.
 */
@Composable
fun AddSectionDialog(
    onDismissRequest: () -> Unit,
    onAddSection: (String) -> Unit,
) {
    var sectionName by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    val addAction = {
        if (sectionName.isNotBlank()) {
            onAddSection(sectionName.trim())
            onDismissRequest()
        }
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text("Add Section") },
        text = {
            OutlinedTextField(
                value = sectionName,
                onValueChange = { sectionName = it },
                label = { Text("Section Name") },
                singleLine = true,
                modifier =
                    Modifier.focusRequester(focusRequester).onKeyEvent {
                        if (it.key == Key.Enter && it.type == KeyEventType.KeyUp) {
                            addAction()
                            true
                        } else {
                            false
                        }
                    },
            )
        },
        confirmButton = {
            Button(onClick = { addAction() }) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancel")
            }
        },
    )
}
