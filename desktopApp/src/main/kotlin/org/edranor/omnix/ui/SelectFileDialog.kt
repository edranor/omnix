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

package org.edranor.omnix.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.edranor.omnix.core.utils.RangeSelectionHelper
import org.edranor.omnix.core.utils.RangeSelectionState
import org.edranor.omnix.feature.settings.domain.CustomScriptModel
import org.edranor.omnix.importer.ImportFileNameParser
import org.edranor.omnix.ui.components.pageUpDownScroll

/**
 * Modern Material 3 dialog for selecting and importing external data files (Colnect CSV, JSON, etc.).
 *
 * Features humanized series titles, category chips, instant keyword searching, batch selection,
 * range-click selection, and custom import script overrides.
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
@Suppress("LongMethod", "CyclomaticComplexMethod", "ktlint:standard:function-naming", "FunctionName")
fun SelectFileDialog(
    title: String,
    availableFiles: List<String>,
    directoryPath: String? = null,
    customScripts: List<CustomScriptModel> = emptyList(),
    onBrowseDirectory: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onFileSelected: (List<String>, Long?) -> Unit,
) {
    var selectedFiles by remember { mutableStateOf(setOf<String>()) }
    var anchorIndex by remember { mutableStateOf<Int?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var formatFilter by remember { mutableStateOf("All") }
    var selectedScriptId by remember { mutableStateOf<Long?>(null) }
    var scriptDropdownExpanded by remember { mutableStateOf(false) }

    val fileItems =
        remember(availableFiles) {
            availableFiles.map { ImportFileNameParser.parse(it) }
                .sortedWith(
                    compareBy<org.edranor.omnix.importer.ImportFileInfo, String>(String.CASE_INSENSITIVE_ORDER) { it.category ?: "zzz" }
                        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.country ?: "" }
                        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title },
                )
        }

    val availableCategories =
        remember(fileItems) {
            fileItems.mapNotNull { it.category }.distinct().sorted()
        }
    val availableFormats =
        remember(fileItems) {
            fileItems.map { it.format }.distinct().sorted()
        }

    LaunchedEffect(selectedCategory, formatFilter, searchQuery) {
        anchorIndex = null
    }

    LaunchedEffect(directoryPath) {
        selectedFiles = emptySet()
        anchorIndex = null
    }

    val filteredItems =
        remember(fileItems, searchQuery, selectedCategory, formatFilter) {
            fileItems.filter { item ->
                val matchesFormat =
                    when (formatFilter) {
                        "CSV" -> item.format.equals("CSV", ignoreCase = true)
                        "JSON" -> item.format.equals("JSON", ignoreCase = true)
                        else -> true
                    }
                val matchesCategory = selectedCategory == null || item.category == selectedCategory
                val matchesSearch =
                    if (searchQuery.isBlank()) {
                        true
                    } else {
                        val q = searchQuery.trim().lowercase()
                        item.title.lowercase().contains(q) ||
                            (item.country?.lowercase()?.contains(q) == true) ||
                            (item.category?.lowercase()?.contains(q) == true) ||
                            item.rawFileName.lowercase().contains(q)
                    }
                matchesFormat && matchesCategory && matchesSearch
            }
        }

    AlertDialog(
        modifier = Modifier.width(860.dp).heightIn(max = 720.dp),
        shape = RoundedCornerShape(16.dp),
        onDismissRequest = onDismiss,
        title = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                if (!directoryPath.isNullOrBlank() || onBrowseDirectory != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f, fill = false),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Folder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = directoryPath ?: "No directory specified",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (onBrowseDirectory != null) {
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = onBrowseDirectory,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    modifier = Modifier.height(28.dp),
                                    shape = RoundedCornerShape(6.dp),
                                ) {
                                    Text("Change Folder...", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        },
        text = {
            if (fileItems.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        "No data files found in folder.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (onBrowseDirectory != null) {
                        Button(onClick = onBrowseDirectory, shape = RoundedCornerShape(8.dp)) {
                            Text("Choose Different Folder...")
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Search Bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search by title, country, series, or filename...") },
                        leadingIcon = {
                            Icon(
                                Icons.Outlined.Search,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(24.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.Clear,
                                        contentDescription = "Clear search",
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                    )

                    // Category & Format Filter Chips
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("All (${fileItems.size})", style = MaterialTheme.typography.labelSmall) },
                        )
                        availableCategories.forEach { cat ->
                            val count = fileItems.count { it.category == cat }
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                label = { Text("$cat ($count)", style = MaterialTheme.typography.labelSmall) },
                            )
                        }

                        if (availableFormats.size > 1) {
                            Spacer(modifier = Modifier.width(6.dp))
                            listOf("All", "CSV", "JSON").filter { it == "All" || it in availableFormats }.forEach { fmt ->
                                FilterChip(
                                    selected = formatFilter == fmt,
                                    onClick = { formatFilter = fmt },
                                    label = { Text(fmt, style = MaterialTheme.typography.labelSmall) },
                                )
                            }
                        }
                    }

                    // Selection Summary & Batch Actions Bar
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "${selectedFiles.size} of ${filteredItems.size} selected",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color =
                                    if (selectedFiles.isNotEmpty()) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                            )
                            Text(
                                text = "• Shift+Click range, Ctrl/Cmd+Click toggle",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            )
                        }

                        val filteredSet = filteredItems.map { it.rawFileName }.toSet()
                        val allFilteredSelected = filteredSet.isNotEmpty() && selectedFiles.containsAll(filteredSet)
                        TextButton(
                            onClick = {
                                selectedFiles =
                                    if (allFilteredSelected) {
                                        selectedFiles - filteredSet
                                    } else {
                                        selectedFiles + filteredSet
                                    }
                                anchorIndex = null
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = if (allFilteredSelected) "Deselect Visible" else "Select Visible",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }

                    // File List
                    if (filteredItems.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(200.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "No files match your search criteria.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        val listState = rememberLazyListState()
                        LazyColumn(
                            state = listState,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 240.dp, max = 380.dp)
                                    .pageUpDownScroll(listState),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            items(filteredItems.size, key = { filteredItems[it].rawFileName }) { index ->
                                val item = filteredItems[index]
                                val isSelected = selectedFiles.contains(item.rawFileName)

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color =
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)
                                        },
                                    border =
                                        BorderStroke(
                                            width = 1.dp,
                                            color =
                                                if (isSelected) {
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                                } else {
                                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                                },
                                        ),
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .pointerHoverIcon(PointerIcon.Hand)
                                            .onSelectionClick { isShift, isCtrlOrCmd ->
                                                val rawNames = filteredItems.map { it.rawFileName }
                                                val result =
                                                    RangeSelectionHelper.handleItemClick(
                                                        items = rawNames,
                                                        clickedIndex = index,
                                                        currentState = RangeSelectionState(selectedFiles, anchorIndex),
                                                        isShift = isShift,
                                                        isCtrlOrCmd = isCtrlOrCmd,
                                                    )
                                                selectedFiles = result.selected
                                                anchorIndex = result.anchorIndex
                                            },
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Checkbox(
                                            checked = isSelected,
                                            onCheckedChange = null,
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))

                                        item.category?.let { cat ->
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                modifier = Modifier.padding(end = 10.dp),
                                            ) {
                                                Text(
                                                    text = cat.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                val country = item.country
                                                if (!country.isNullOrBlank()) {
                                                    Text(
                                                        text = country,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.Medium,
                                                        color = MaterialTheme.colorScheme.primary,
                                                    )
                                                    Text(
                                                        text = "•",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.outlineVariant,
                                                    )
                                                }
                                                Text(
                                                    text = item.rawFileName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Optional Custom JS Script Selector
                    if (customScripts.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Importer Script:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Box {
                                val activeScript = customScripts.find { it.id == selectedScriptId }
                                val scriptLabel = activeScript?.name ?: "Auto-detect / Built-in"
                                OutlinedButton(
                                    onClick = { scriptDropdownExpanded = true },
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(30.dp),
                                ) {
                                    Text(scriptLabel, style = MaterialTheme.typography.labelSmall)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Outlined.ArrowDropDown,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                DropdownMenu(
                                    expanded = scriptDropdownExpanded,
                                    onDismissRequest = { scriptDropdownExpanded = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Auto-detect / Built-in") },
                                        onClick = {
                                            selectedScriptId = null
                                            scriptDropdownExpanded = false
                                        },
                                    )
                                    customScripts.forEach { script ->
                                        DropdownMenuItem(
                                            text = { Text(script.name) },
                                            onClick = {
                                                selectedScriptId = script.id
                                                scriptDropdownExpanded = false
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val orderedSelection = fileItems.map { it.rawFileName }.filter { it in selectedFiles }
                    onFileSelected(orderedSelection, selectedScriptId)
                },
                enabled = selectedFiles.isNotEmpty(),
                shape = RoundedCornerShape(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.FileDownload,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (selectedFiles.isEmpty()) "Import" else "Import (${selectedFiles.size})",
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(8.dp),
            ) {
                Text("Cancel", style = MaterialTheme.typography.labelMedium)
            }
        },
    )
}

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
