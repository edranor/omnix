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

@file:Suppress("ktlint:standard:function-naming", "FunctionName", "LongMethod", "MaxLineLength")

package org.edranor.omnix.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.Card
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isMetaPressed
import androidx.compose.ui.input.pointer.isOutOfBounds
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindow
import org.edranor.omnix.DEFAULT_DATABASE_NAME
import org.edranor.omnix.core.utils.RangeSelectionHelper
import org.edranor.omnix.core.utils.RangeSelectionState
import org.edranor.omnix.ui.components.pageUpDownScroll

/**
 * Dialog allowing the user to select an existing database from the workspace,
 * or enter a name to create and initialize a new database.
 *
 * @param availableDatabases List of database file names available in the workspace.
 * @param currentDatabase The filename of the currently active database.
 * @param onDismiss Callback invoked when the dialog is cancelled or closed.
 * @param onDatabaseSelected Callback invoked with the selected or newly created database name.
 */
@Composable
fun SwitchDatabaseDialog(
    availableDatabases: List<String>,
    currentDatabase: String,
    onDismiss: () -> Unit,
    onDatabaseSelected: (String) -> Unit,
) {
    var isCreatingNew by remember { mutableStateOf(false) }
    var newDbName by remember { mutableStateOf("") }

    DialogWindow(onCloseRequest = onDismiss, title = "Switch Database") {
        Column(modifier = Modifier.padding(16.dp)) {
            if (!isCreatingNew) {
                Text("Select a database to open:", style = MaterialTheme.typography.h6)
                Spacer(modifier = Modifier.padding(8.dp))
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).pageUpDownScroll(listState),
                ) {
                    items(availableDatabases.size) { index ->
                        val db = availableDatabases[index]
                        Card(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable { onDatabaseSelected(db) },
                            elevation = 2.dp,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val dbText =
                                    buildString {
                                        append(db)
                                        if (db == DEFAULT_DATABASE_NAME) append(" (Default)")
                                        if (db == currentDatabase) append(" (Current)")
                                    }
                                Text(
                                    text = dbText,
                                    fontWeight = if (db == currentDatabase || db == DEFAULT_DATABASE_NAME) FontWeight.Bold else null,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(onClick = { isCreatingNew = true }) { Text("New Database") }
                }
            } else {
                val focusRequester = remember { FocusRequester() }
                LaunchedEffect(Unit) {
                    focusRequester.requestFocus()
                }

                Text("Create New Database", style = MaterialTheme.typography.h6)
                Spacer(modifier = Modifier.padding(8.dp))
                TextField(
                    value = newDbName,
                    onValueChange = { newDbName = it },
                    label = { Text("Database Name") },
                    singleLine = true,
                    modifier =
                        Modifier.fillMaxWidth().focusRequester(focusRequester).onKeyEvent {
                            if (it.type == KeyEventType.KeyUp && it.key == Key.Enter) {
                                val finalName = if (newDbName.endsWith(".db")) newDbName else "$newDbName.db"
                                if (finalName.isNotBlank()) {
                                    onDatabaseSelected(finalName)
                                }
                                true
                            } else {
                                false
                            }
                        },
                )
                Spacer(modifier = Modifier.padding(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = { isCreatingNew = false }) { Text("Back") }
                    Button(
                        onClick = {
                            val finalName = if (newDbName.endsWith(".db")) newDbName else "$newDbName.db"
                            if (finalName.isNotBlank()) {
                                onDatabaseSelected(finalName)
                            }
                        },
                        enabled = newDbName.isNotBlank(),
                    ) { Text("Create & Switch") }
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
private fun isAwtShiftDown(event: java.awt.event.InputEvent): Boolean =
    event.isShiftDown ||
        (event.modifiersEx and java.awt.event.InputEvent.SHIFT_DOWN_MASK) != 0 ||
        (event.modifiers and java.awt.event.InputEvent.SHIFT_MASK) != 0

@Suppress("DEPRECATION")
private fun isAwtCtrlOrCmdDown(event: java.awt.event.InputEvent): Boolean {
    val maskEx = java.awt.event.InputEvent.CTRL_DOWN_MASK or java.awt.event.InputEvent.META_DOWN_MASK
    val mask = java.awt.event.InputEvent.CTRL_MASK or java.awt.event.InputEvent.META_MASK
    return event.isControlDown || event.isMetaDown ||
        (event.modifiersEx and maskEx) != 0 ||
        (event.modifiers and mask) != 0
}

private fun isShiftActive(
    downModifiers: androidx.compose.ui.input.pointer.PointerKeyboardModifiers,
    upModifiers: androidx.compose.ui.input.pointer.PointerKeyboardModifiers,
    downNative: java.awt.event.MouseEvent?,
    upNative: java.awt.event.MouseEvent?,
    windowInfo: WindowInfo?,
): Boolean {
    if (downModifiers.isShiftPressed || upModifiers.isShiftPressed) return true
    if (windowInfo?.keyboardModifiers?.isShiftPressed == true) return true
    if (downNative?.let(::isAwtShiftDown) == true) return true
    if (upNative?.let(::isAwtShiftDown) == true) return true
    val currentAwt = java.awt.EventQueue.getCurrentEvent() as? java.awt.event.InputEvent
    return currentAwt?.let(::isAwtShiftDown) == true
}

private fun isCtrlOrCmdActive(
    downModifiers: androidx.compose.ui.input.pointer.PointerKeyboardModifiers,
    upModifiers: androidx.compose.ui.input.pointer.PointerKeyboardModifiers,
    downNative: java.awt.event.MouseEvent?,
    upNative: java.awt.event.MouseEvent?,
    windowInfo: WindowInfo?,
): Boolean {
    val downCmd = downModifiers.isCtrlPressed || downModifiers.isMetaPressed
    val upCmd = upModifiers.isCtrlPressed || upModifiers.isMetaPressed
    if (downCmd || upCmd) return true
    if (windowInfo?.keyboardModifiers?.let { it.isCtrlPressed || it.isMetaPressed } == true) return true
    if (downNative?.let(::isAwtCtrlOrCmdDown) == true) return true
    if (upNative?.let(::isAwtCtrlOrCmdDown) == true) return true
    val currentAwt = java.awt.EventQueue.getCurrentEvent() as? java.awt.event.InputEvent
    return currentAwt?.let(::isAwtCtrlOrCmdDown) == true
}

/**
 * Pointer modifier detecting primary clicks while recording keyboard modifier keys (Shift, Ctrl, Meta).
 * Robust across macOS, Linux, and Windows desktop environments by querying pointer, window, and AWT states.
 */
@Composable
private fun Modifier.onSelectionClick(onClick: (Boolean, Boolean) -> Unit): Modifier {
    val windowInfo = LocalWindowInfo.current
    val currentOnClick by rememberUpdatedState(onClick)
    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(pass = PointerEventPass.Initial)
            val downModifiers = currentEvent.keyboardModifiers
            val downNative = currentEvent.nativeEvent as? java.awt.event.MouseEvent

            var upChange: androidx.compose.ui.input.pointer.PointerInputChange? = null
            var upModifiers = downModifiers
            var upNative = downNative

            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull() ?: break
                if (change.changedToUp()) {
                    if (!change.isOutOfBounds(size, extendedTouchPadding)) {
                        upChange = change
                        upModifiers = event.keyboardModifiers
                        upNative = event.nativeEvent as? java.awt.event.MouseEvent
                    }
                    break
                }
                if (change.isOutOfBounds(size, extendedTouchPadding)) {
                    break
                }
            }

            if (upChange != null) {
                upChange.consume()
                val isShift = isShiftActive(downModifiers, upModifiers, downNative, upNative, windowInfo)
                val isCtrlOrCmd = isCtrlOrCmdActive(downModifiers, upModifiers, downNative, upNative, windowInfo)
                currentOnClick(isShift, isCtrlOrCmd)
            }
        }
    }
}

/**
 * Dialog enabling multi-selection and range-selection of import files with custom script options.
 *
 * @param title Dialog heading text.
 * @param availableFiles List of file names available in the transfer directory.
 * @param directoryPath Optional directory path string being scanned for files.
 * @param customScripts List of user-configured custom scripts available for preprocessing.
 * @param onBrowseDirectory Optional callback to open a directory chooser to select a different import folder.
 * @param onDismiss Callback invoked when the dialog is dismissed without selection.
 * @param onFileSelected Callback invoked with the list of selected files and the optional selected script ID.
 */
@Composable
@Suppress("CyclomaticComplexMethod", "LongMethod", "ktlint:standard:function-naming", "FunctionName")
fun SelectFileDialog(
    title: String,
    availableFiles: List<String>,
    directoryPath: String? = null,
    customScripts: List<org.edranor.omnix.feature.settings.domain.CustomScriptModel> = emptyList(),
    onBrowseDirectory: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onFileSelected: (List<String>, Long?) -> Unit,
) {
    var selectedFiles by remember { mutableStateOf(setOf<String>()) }
    var anchorIndex by remember { mutableStateOf<Int?>(null) }
    var filterType by remember { mutableStateOf("All") }
    var selectedScriptId by remember { mutableStateOf<Long?>(null) }
    val sortedAvailableFiles =
        remember(availableFiles) {
            availableFiles.sortedWith(compareBy<String, String>(String.CASE_INSENSITIVE_ORDER) { it }.thenBy { it })
        }

    LaunchedEffect(filterType) {
        anchorIndex = null
    }

    LaunchedEffect(directoryPath) {
        selectedFiles = emptySet()
        anchorIndex = null
    }

    AlertDialog(
        modifier = Modifier.width(600.dp),
        onDismissRequest = onDismiss,
        title = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(title)
                if (!directoryPath.isNullOrBlank() || onBrowseDirectory != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        if (!directoryPath.isNullOrBlank()) {
                            Text(
                                directoryPath,
                                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f, fill = false),
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        }
                        if (onBrowseDirectory != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            androidx.compose.material.OutlinedButton(
                                onClick = onBrowseDirectory,
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp),
                            ) {
                                Text("Browse...", style = MaterialTheme.typography.caption)
                            }
                        }
                    }
                }
            }
        },
        text = {
            if (sortedAvailableFiles.isEmpty()) {
                Column {
                    Text("No files found.")
                    if (!directoryPath.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Place CSV or JSON data files in:\n$directoryPath",
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (onBrowseDirectory != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        androidx.compose.material.OutlinedButton(onClick = onBrowseDirectory) {
                            Text("Choose Folder...")
                        }
                    }
                }
            } else {
                val filteredFiles =
                    remember(sortedAvailableFiles, filterType) {
                        sortedAvailableFiles.filter {
                            when (filterType) {
                                "CSV" -> it.endsWith(".csv", ignoreCase = true)
                                "JSON" -> it.endsWith(".json", ignoreCase = true)
                                else -> true
                            }
                        }
                    }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Filter: ")
                            Spacer(modifier = Modifier.width(8.dp))
                            listOf("All", "CSV", "JSON").forEach { type ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable { filterType = type }.padding(end = 8.dp),
                                ) {
                                    androidx.compose.material.RadioButton(
                                        selected = filterType == type,
                                        onClick = { filterType = type },
                                    )
                                    Text(type)
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (selectedFiles.isNotEmpty()) {
                                Text(
                                    "${selectedFiles.size} selected",
                                    style = MaterialTheme.typography.caption,
                                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 8.dp),
                                )
                            }
                            TextButton(onClick = {
                                val filteredSet = filteredFiles.toSet()
                                if (selectedFiles.containsAll(filteredSet)) {
                                    selectedFiles = selectedFiles - filteredSet
                                } else {
                                    selectedFiles = selectedFiles + filteredSet
                                }
                                anchorIndex = null
                            }) {
                                val filteredSet = filteredFiles.toSet()
                                Text(
                                    if (filteredSet.isNotEmpty() && selectedFiles.containsAll(filteredSet)) {
                                        "Deselect All"
                                    } else {
                                        "Select All"
                                    },
                                )
                            }
                        }
                    }

                    if (filteredFiles.isEmpty()) {
                        Text("No files match the filter.", modifier = Modifier.padding(16.dp))
                    } else {
                        Text(
                            "Tip: Click to toggle. Use Shift+Click to select a range, and Ctrl/Cmd+Click to toggle individual files.",
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                        val listState = rememberLazyListState()
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxWidth().heightIn(max = 500.dp).pageUpDownScroll(listState),
                        ) {
                            items(filteredFiles.size, key = { filteredFiles[it] }) { index ->
                                val file = filteredFiles[index]
                                val isSelected = selectedFiles.contains(file)
                                Row(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .pointerHoverIcon(PointerIcon.Hand)
                                            .background(
                                                if (isSelected) {
                                                    androidx.compose.material3.MaterialTheme.colorScheme.primaryContainer.copy(
                                                        alpha = 0.4f,
                                                    )
                                                } else {
                                                    androidx.compose.ui.graphics.Color.Transparent
                                                },
                                                shape = RoundedCornerShape(4.dp),
                                            )
                                            .onSelectionClick { isShift, isCtrlOrCmd ->
                                                val result =
                                                    RangeSelectionHelper.handleItemClick(
                                                        items = filteredFiles,
                                                        clickedIndex = index,
                                                        currentState = RangeSelectionState(selectedFiles, anchorIndex),
                                                        isShift = isShift,
                                                        isCtrlOrCmd = isCtrlOrCmd,
                                                    )
                                                selectedFiles = result.selected
                                                anchorIndex = result.anchorIndex
                                            }
                                            .padding(vertical = 4.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    androidx.compose.material.Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = null,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(file)
                                }
                            }
                        }
                    }

                    if (customScripts.isNotEmpty()) {
                        Spacer(modifier = Modifier.padding(8.dp))
                        Text("Custom JS Importer:")
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material.RadioButton(
                                selected = selectedScriptId == null,
                                onClick = { selectedScriptId = null },
                            )
                            Text("Auto-detect / Built-in")
                        }
                        customScripts.forEach { script ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.material.RadioButton(
                                    selected = selectedScriptId == script.id,
                                    onClick = { selectedScriptId = script.id },
                                )
                                Text(script.name)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val orderedSelection = sortedAvailableFiles.filter { it in selectedFiles }
                    onFileSelected(orderedSelection, selectedScriptId)
                },
                enabled = selectedFiles.isNotEmpty(),
            ) {
                Text("Import")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

/**
 * Dialog allowing the user to select and permanently delete a database file from the workspace,
 * requiring explicit name confirmation if attempting to delete the active database.
 *
 * @param availableDatabases List of database files found in the workspace.
 * @param currentDatabase The filename of the currently open database.
 * @param onDismiss Callback invoked when the dialog is closed.
 * @param onDatabaseDeleted Callback invoked with the filename of the database to delete.
 */
@Composable
fun DeleteDatabaseDialog(
    availableDatabases: List<String>,
    currentDatabase: String,
    onDismiss: () -> Unit,
    onDatabaseDeleted: (String) -> Unit,
) {
    var dbToDelete by remember { mutableStateOf<String?>(null) }
    var confirmDbName by remember { mutableStateOf("") }

    DialogWindow(onCloseRequest = onDismiss, title = "Delete Database") {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Select a database to delete:", style = MaterialTheme.typography.h6)
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).pageUpDownScroll(listState),
            ) {
                items(availableDatabases.size) { index ->
                    val db = availableDatabases[index]
                    val isCurrent = db == currentDatabase
                    Card(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .then(
                                    if (!isCurrent) {
                                        Modifier.clickable {
                                            dbToDelete = db
                                            confirmDbName = ""
                                        }
                                    } else {
                                        Modifier
                                    },
                                ),
                        elevation = 2.dp,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val dbText =
                                buildString {
                                    append(db)
                                    if (db == DEFAULT_DATABASE_NAME) append(" (Default)")
                                    if (isCurrent) append(" (Active - cannot delete)")
                                }
                            Text(
                                text = dbText,
                                fontWeight = if (isCurrent || db == DEFAULT_DATABASE_NAME) FontWeight.Bold else null,
                                color = if (isCurrent) androidx.compose.ui.graphics.Color.Gray else androidx.compose.ui.graphics.Color.Unspecified,
                                modifier = Modifier.weight(1f),
                            )
                            if (!isCurrent) {
                                androidx.compose.material.TextButton(onClick = {
                                    dbToDelete = db
                                    confirmDbName = ""
                                }) {
                                    androidx.compose.material.Text(
                                        "Delete",
                                        color = androidx.compose.ui.graphics.Color.Red,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (dbToDelete != null) {
                val focusRequester = remember { FocusRequester() }
                LaunchedEffect(dbToDelete) {
                    focusRequester.requestFocus()
                }
                AlertDialog(
                    onDismissRequest = { dbToDelete = null },
                    title = { Text("Delete Database") },
                    text = {
                        Column {
                            Text("Are you sure you want to delete '$dbToDelete'? This cannot be undone.")
                            Spacer(modifier = Modifier.padding(8.dp))
                            Text("Please type '$dbToDelete' to confirm.")
                            Spacer(modifier = Modifier.padding(4.dp))
                            TextField(
                                value = confirmDbName,
                                onValueChange = { confirmDbName = it },
                                singleLine = true,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focusRequester)
                                        .onKeyEvent {
                                            if (it.type == KeyEventType.KeyUp && it.key == Key.Enter) {
                                                if (confirmDbName == dbToDelete) {
                                                    dbToDelete?.let { db -> onDatabaseDeleted(db) }
                                                    dbToDelete = null
                                                }
                                                true
                                            } else {
                                                false
                                            }
                                        },
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                dbToDelete?.let { onDatabaseDeleted(it) }
                                dbToDelete = null
                            },
                            enabled = confirmDbName == dbToDelete,
                            colors =
                                androidx.compose.material.ButtonDefaults.buttonColors(
                                    backgroundColor = androidx.compose.ui.graphics.Color.Red,
                                ),
                        ) {
                            Text("Delete", color = androidx.compose.ui.graphics.Color.White)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { dbToDelete = null }) { Text("Cancel") }
                    },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    }
}

/**
 * Dialog allowing the user to select and permanently remove data import/export files
 * from the transfer directory.
 *
 * @param availableFiles List of data files present in the transfer directory.
 * @param onDismiss Callback invoked when the dialog is closed.
 * @param onFileDeleted Callback invoked with the filename of the data file to delete.
 */
@Composable
fun DeleteDataFileDialog(
    availableFiles: List<String>,
    onDismiss: () -> Unit,
    onFileDeleted: (String) -> Unit,
) {
    var fileToDelete by remember { mutableStateOf<String?>(null) }
    val sortedAvailableFiles =
        remember(availableFiles) {
            availableFiles.sortedWith(compareBy<String, String>(String.CASE_INSENSITIVE_ORDER) { it }.thenBy { it })
        }
    DialogWindow(onCloseRequest = onDismiss, title = "Manage Data Files") {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Select a data file to delete:", style = MaterialTheme.typography.h6)
            Spacer(modifier = Modifier.padding(8.dp))
            if (sortedAvailableFiles.isEmpty()) {
                Text("No data files found.", modifier = Modifier.weight(1f))
            } else {
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).pageUpDownScroll(listState),
                ) {
                    items(sortedAvailableFiles.size) { index ->
                        val file = sortedAvailableFiles[index]
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            elevation = 2.dp,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(text = file, modifier = Modifier.weight(1f))
                                androidx.compose.material.TextButton(onClick = {
                                    fileToDelete = file
                                }) {
                                    androidx.compose.material.Text("Delete", color = androidx.compose.ui.graphics.Color.Red)
                                }
                            }
                        }
                    }
                }
            }

            if (fileToDelete != null) {
                AlertDialog(
                    onDismissRequest = { fileToDelete = null },
                    title = { Text("Delete Data File") },
                    text = {
                        Text("Are you sure you want to delete '$fileToDelete'? This cannot be undone.")
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                fileToDelete?.let { onFileDeleted(it) }
                                fileToDelete = null
                            },
                            colors =
                                androidx.compose.material.ButtonDefaults.buttonColors(
                                    backgroundColor = androidx.compose.ui.graphics.Color.Red,
                                    contentColor = androidx.compose.ui.graphics.Color.White,
                                ),
                        ) {
                            Text("Delete")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { fileToDelete = null }) { Text("Cancel") }
                    },
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    }
}

/**
 * Modal progress dialog displayed during batch data imports to prevent screen flashing
 * and provide visual feedback while files are being processed.
 *
 * @param current Current 1-based index of the file being processed.
 * @param total Total number of files in the batch.
 * @param currentFileName Name of the file currently being processed.
 */
@Composable
fun ImportProgressDialog(
    current: Int,
    total: Int,
    currentFileName: String,
) {
    AlertDialog(
        onDismissRequest = {},
        title = {
            Text(
                text = "Importing Data",
                style = MaterialTheme.typography.h6,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (total > 1) {
                    Text(
                        text = "Processing file $current of $total:",
                        style = MaterialTheme.typography.body1,
                    )
                } else {
                    Text(
                        text = "Processing data file:",
                        style = MaterialTheme.typography.body1,
                    )
                }
                Text(
                    text = currentFileName,
                    style = MaterialTheme.typography.body2,
                    color = MaterialTheme.colors.onSurface.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                if (total > 1 && current > 0) {
                    val progress = (current.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                    androidx.compose.material.LinearProgressIndicator(
                        progress = progress,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    androidx.compose.material.LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        buttons = {},
    )
}
