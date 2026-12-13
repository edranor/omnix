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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.core.utils.RangeSelectionHelper
import org.edranor.omnix.core.utils.RangeSelectionState
import org.edranor.omnix.feature.settings.domain.CustomScriptModel
import org.edranor.omnix.importer.ImportFileNameParser
import org.edranor.omnix.ui.components.OmnixDialogSurface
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
 * @param initialCategory Optional category name to pre-select in the sidebar by default.
 * @param customScripts List of user-configured custom scripts available for preprocessing.
 * @param isOcfFileDetector Predicate used to detect whether a candidate filename is an OCF JSON file.
 * @param onBrowseDirectory Optional callback to open a directory chooser to select a different import folder.
 * @param onDismiss Callback invoked when the dialog is dismissed without selection.
 * @param onFileSelected Callback invoked with selected filenames, optional custom script ID, includeSoldInventory, skipExisting, and includeVariants flags.
 */
@Composable
@Suppress("LongMethod", "CyclomaticComplexMethod", "LongParameterList", "ktlint:standard:function-naming", "FunctionName")
fun SelectFileDialog(
    title: String,
    availableFiles: List<String>,
    directoryPath: String? = null,
    initialCategory: String? = null,
    customScripts: List<CustomScriptModel> = emptyList(),
    isOcfFileDetector: (String) -> Boolean = { fileName -> detectOcfFileFast(directoryPath, fileName) },
    onBrowseDirectory: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onFileSelected: (List<String>, Long?, Boolean, Boolean, Boolean) -> Unit,
) {
    var selectedFiles by remember { mutableStateOf(setOf<String>()) }
    var includeSoldInventory by remember { mutableStateOf(true) }
    var skipExisting by remember { mutableStateOf(false) }
    var includeVariants by remember { mutableStateOf(true) }
    val hasSelectedOcfFile =
        remember(selectedFiles, directoryPath, isOcfFileDetector) {
            selectedFiles.any { fileName -> isOcfFileDetector(fileName) }
        }
    var anchorIndex by remember { mutableStateOf<Int?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }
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
    var selectedCategory by remember(fileItems, initialCategory) {
        mutableStateOf(
            availableCategories.firstOrNull { it.equals(initialCategory, ignoreCase = true) },
        )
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

    Dialog(
        properties = DialogProperties(usePlatformDefaultWidth = false),
        onDismissRequest = onDismiss,
    ) {
        OmnixDialogSurface(
            modifier =
                Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(min = 1000.dp, max = 1300.dp)
                    .height(760.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp).fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Top Header
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )

                if (!directoryPath.isNullOrBlank() || onBrowseDirectory != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth(),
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

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                if (fileItems.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 24.dp),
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
                    val hasCategories = availableCategories.isNotEmpty()
                    val hasFormats = availableFormats.size > 1
                    val showSidebar = hasCategories || hasFormats

                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (showSidebar) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                                modifier = Modifier.width(240.dp).fillMaxHeight(),
                            ) {
                                Column(
                                    modifier =
                                        Modifier
                                            .fillMaxSize()
                                            .padding(8.dp)
                                            .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "CATEGORIES",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )

                                    SidebarFilterItem(
                                        label = "All Files",
                                        count = fileItems.size,
                                        isSelected = selectedCategory == null,
                                        onClick = { selectedCategory = null },
                                    )

                                    availableCategories.forEach { cat ->
                                        val count = fileItems.count { it.category == cat }
                                        SidebarFilterItem(
                                            label = cat,
                                            count = count,
                                            isSelected = selectedCategory == cat,
                                            onClick = {
                                                selectedCategory = if (selectedCategory == cat) null else cat
                                            },
                                        )
                                    }

                                    if (hasFormats) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                                        )
                                        Text(
                                            text = "FORMAT",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )

                                        listOf("All", "CSV", "JSON").filter { it == "All" || it in availableFormats }.forEach { fmt ->
                                            val count =
                                                if (fmt == "All") {
                                                    fileItems.size
                                                } else {
                                                    fileItems.count { it.format.equals(fmt, ignoreCase = true) }
                                                }
                                            SidebarFilterItem(
                                                label = fmt,
                                                count = count,
                                                isSelected = formatFilter == fmt,
                                                onClick = { formatFilter = fmt },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            // Compact 36.dp Search Bar
                            Surface(
                                modifier = Modifier.fillMaxWidth().height(36.dp),
                                shape = RoundedCornerShape(8.dp),
                                color =
                                    if (isSearchFocused) {
                                        MaterialTheme.colorScheme.surface
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                    },
                                border =
                                    BorderStroke(
                                        width = 1.dp,
                                        color =
                                            if (isSearchFocused) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                            },
                                    ),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(start = 10.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = "Search",
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        modifier =
                                            Modifier
                                                .weight(1f)
                                                .onFocusChanged { isSearchFocused = it.isFocused },
                                        singleLine = true,
                                        textStyle =
                                            MaterialTheme.typography.bodyMedium.copy(
                                                color = MaterialTheme.colorScheme.onSurface,
                                            ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        decorationBox = { innerTextField ->
                                            if (searchQuery.isEmpty()) {
                                                Text(
                                                    text = "Search by title, country, series, or filename...",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                                )
                                            }
                                            innerTextField()
                                        },
                                    )
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { searchQuery = "" },
                                            modifier = Modifier.size(24.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Clear,
                                                contentDescription = "Clear search",
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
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
                                    modifier = Modifier.fillMaxWidth().weight(1f),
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
                                            .weight(1f)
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
                }

                if (hasSelectedOcfFile) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { includeSoldInventory = !includeSoldInventory }
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = includeSoldInventory,
                            onCheckedChange = { checked -> includeSoldInventory = checked },
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Include sold inventory items",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = "Imports SOLD stock history into Inventory without buyer personal data",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable { includeVariants = !includeVariants }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = includeVariants,
                        onCheckedChange = { checked -> includeVariants = checked },
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Include variants",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "Uncheck to import only one main entry per Colnect item (skips year, proof & minor variants)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable { skipExisting = !skipExisting }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = skipExisting,
                        onCheckedChange = { checked -> skipExisting = checked },
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Skip existing items",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "Keeps already-imported catalog items untouched (preserves sanitizer & manual edits)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                // Bottom Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text("Cancel", style = MaterialTheme.typography.labelMedium)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val orderedSelection = fileItems.map { it.rawFileName }.filter { it in selectedFiles }
                            onFileSelected(
                                orderedSelection,
                                selectedScriptId,
                                hasSelectedOcfFile && includeSoldInventory,
                                skipExisting,
                                includeVariants,
                            )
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
                }
            }
        }
    }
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

/**
 * Renders an interactive sidebar navigation item for selecting categories or format filters.
 *
 * @param label Category or format filter name.
 * @param count Number of matching data files.
 * @param isSelected Whether this filter item is currently active.
 * @param onClick Callback triggered when the filter item is clicked.
 * @param modifier Optional Compose modifier.
 */
@Composable
private fun SidebarFilterItem(
    label: String,
    count: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backgroundColor =
        if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            Color.Transparent
        }
    val contentColor =
        if (isSelected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        }

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = backgroundColor,
        modifier =
            modifier
                .fillMaxWidth()
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color =
                    if (isSelected) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    },
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color =
                        if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                )
            }
        }
    }
}

private const val MAX_FAST_OCF_READ_BYTES = 2 * 1024 * 1024L
private const val OCF_HEADER_PEEK_CHARS = 32 * 1024

internal fun detectOcfFileFast(
    directoryPath: String?,
    fileName: String,
): Boolean {
    if (directoryPath.isNullOrBlank() || !fileName.endsWith(".json", ignoreCase = true)) {
        return false
    }
    val file = java.io.File(directoryPath, fileName)
    if (!file.isFile || !file.canRead()) {
        return false
    }
    return runCatching {
        if (file.length() <= MAX_FAST_OCF_READ_BYTES) {
            org.edranor.omnix.importer.OcfQuickJsImporter.isOcfFormat(file.readText())
        } else {
            val head =
                file.bufferedReader().use { reader ->
                    val buffer = CharArray(OCF_HEADER_PEEK_CHARS)
                    val readCount = reader.read(buffer)
                    if (readCount > 0) String(buffer, 0, readCount) else ""
                }
            if (head.contains("\"dbSchemaVersion\"")) {
                false
            } else {
                head.contains("\"format\"") &&
                    (head.contains("\"omnix_common_v1\"") || head.contains("\"omnix_catalog_v1\""))
            }
        }
    }.getOrDefault(false)
}
