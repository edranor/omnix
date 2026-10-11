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

package org.edranor.omnix.feature.referencedata.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.ThemeModel
import org.edranor.omnix.feature.referencedata.presentation.getDescendantThemeIds
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.CrudColumn
import org.edranor.omnix.ui.components.CrudListEditor
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.DesktopInspectorFooter
import org.edranor.omnix.ui.components.DesktopInspectorHeader

/**
 * Editor component for catalog themes in reference data.
 *
 * Uses [CrudListEditor] to display all themes and provides a side inspector
 * to create, edit, and delete themes with parent-child cycle prevention.
 *
 * @param themes The list of all themes to display.
 * @param editingTheme The theme currently open for editing, or null.
 * @param deletingTheme The theme staged for deletion confirmation, or null.
 * @param isAdding Whether the add theme inspector is open.
 * @param appError Error message to display, if any.
 * @param onSetAdding Callback to toggle adding mode.
 * @param onSetEditing Callback to set the active editing theme.
 * @param onAttemptDelete Callback to initiate deletion confirmation.
 * @param onConfirmDelete Callback to execute deletion.
 * @param onCancelDelete Callback to cancel deletion.
 * @param onSave Callback to save a new or modified theme.
 * @param onClearError Callback to dismiss an error dialog.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun ThemeEditor(
    themes: List<ThemeModel>,
    editingTheme: ThemeModel?,
    deletingTheme: ThemeModel?,
    isAdding: Boolean,
    appError: String?,
    onSetAdding: (Boolean) -> Unit,
    onSetEditing: (ThemeModel?) -> Unit,
    onAttemptDelete: (ThemeModel) -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onSave: (ThemeModel) -> Unit,
    onClearError: () -> Unit,
) {
    val themeMap = remember(themes) { themes.associateBy { it.id } }

    val columns =
        listOf(
            CrudColumn<ThemeModel>("Name", 1.8f) {
                Text(
                    text = it.name,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Medium,
                )
            },
            CrudColumn<ThemeModel>("Parent Theme", 1.5f) {
                val parentName = it.parentThemeId?.let { pid -> themeMap[pid]?.name } ?: "-"
                Text(
                    text = parentName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            CrudColumn<ThemeModel>("Item Count", 1f) {
                Text(
                    text = it.totalCatalogItems.toString(),
                    maxLines = 1,
                )
            },
            CrudColumn<ThemeModel>("Description", 2f) {
                Text(
                    text = it.description ?: "-",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
        )

    CrudListEditor(
        title = "Themes",
        items = themes,
        columns = columns,
        actionsWeight = 0.8f,
        filterPredicate = { theme, query ->
            theme.name.contains(query, ignoreCase = true) ||
                (theme.description?.contains(query, ignoreCase = true) == true) ||
                (theme.parentThemeId?.let { pid -> themeMap[pid]?.name }?.contains(query, ignoreCase = true) == true)
        },
        onAddClick = { onSetAdding(true) },
        onEditClick = { onSetEditing(it) },
        onDeleteClick = { onAttemptDelete(it) },
        selectedItem = editingTheme,
        onRowClick = { onSetEditing(it) },
        inspectorWidth = 420.dp,
        inspectorContent =
            if (isAdding || editingTheme != null) {
                {
                    ThemeInspectorPane(
                        initialTheme = if (isAdding) null else editingTheme,
                        allThemes = themes,
                        onClose = {
                            onSetAdding(false)
                            onSetEditing(null)
                        },
                        onSave = onSave,
                        onDelete =
                            if (!isAdding && editingTheme != null) {
                                { onAttemptDelete(editingTheme) }
                            } else {
                                null
                            },
                    )
                }
            } else {
                null
            },
        dialogContent = {
            if (deletingTheme != null) {
                AlertDialog(
                    onDismissRequest = onCancelDelete,
                    title = { Text("Delete Theme") },
                    text = {
                        Text(
                            "Are you sure you want to delete '${deletingTheme.name}'? " +
                                "All reference item associations with this theme will also be removed.",
                        )
                    },
                    confirmButton = {
                        Button(onClick = onConfirmDelete) { Text("Delete") }
                    },
                    dismissButton = {
                        TextButton(onClick = onCancelDelete) { Text("Cancel") }
                    },
                )
            }

            if (appError != null) {
                AlertDialog(
                    onDismissRequest = onClearError,
                    title = { Text("Error") },
                    text = { Text(appError) },
                    confirmButton = {
                        TextButton(onClick = onClearError) { Text("OK") }
                    },
                )
            }
        },
    )
}

@Composable
private fun ThemeInspectorPane(
    initialTheme: ThemeModel?,
    allThemes: List<ThemeModel>,
    onClose: () -> Unit,
    onSave: (ThemeModel) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var name by remember(initialTheme) { mutableStateOf(initialTheme?.name ?: "") }
    var parentThemeId by remember(initialTheme) { mutableStateOf(initialTheme?.parentThemeId) }
    var description by remember(initialTheme) { mutableStateOf(initialTheme?.description ?: "") }
    var parentDropdownExpanded by remember { mutableStateOf(false) }

    val forbiddenIds =
        remember(initialTheme?.id, allThemes) {
            if (initialTheme != null && initialTheme.id.isNotBlank()) {
                getDescendantThemeIds(initialTheme.id, allThemes) + initialTheme.id
            } else {
                emptySet()
            }
        }

    val availableParents =
        remember(allThemes, forbiddenIds) {
            allThemes.filter { it.id !in forbiddenIds }
        }

    val selectedParent =
        remember(parentThemeId, allThemes) {
            allThemes.find { it.id == parentThemeId }
        }

    Column(modifier = Modifier.fillMaxSize()) {
        DesktopInspectorHeader(
            parentTitle = "Themes",
            title = if (initialTheme == null) "New Theme" else initialTheme.name,
            subtitle = if (initialTheme == null) "Create a catalog theme" else "Theme: ${initialTheme.name}",
            onClose = onClose,
        )

        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(Dimens.paddingMedium),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
        ) {
            DesktopFormField(
                label = "Theme Name *",
                value = name,
                onValueChange = { name = it },
                placeholder = "e.g. Aviation, Space Exploration",
                singleLine = true,
            )

            DesktopDropdownField(
                label = "Parent Theme",
                value = selectedParent?.name ?: "(None - Root Theme)",
                expanded = parentDropdownExpanded,
                onExpandedChange = { parentDropdownExpanded = it },
            ) {
                DropdownMenuItem(
                    text = { Text("(None - Root Theme)") },
                    onClick = {
                        parentThemeId = null
                        parentDropdownExpanded = false
                    },
                )
                availableParents.forEach { parent ->
                    DropdownMenuItem(
                        text = { Text(parent.name) },
                        onClick = {
                            parentThemeId = parent.id
                            parentDropdownExpanded = false
                        },
                    )
                }
            }

            DesktopFormField(
                label = "Description (Optional)",
                value = description,
                onValueChange = { description = it },
                placeholder = "e.g. Scope, notes, or thematic context",
                singleLine = false,
            )
        }

        DesktopInspectorFooter(
            onCancel = onClose,
            onSave = {
                val themeToSave =
                    ThemeModel(
                        id = initialTheme?.id ?: "",
                        name = name.trim(),
                        parentThemeId = parentThemeId,
                        description = description.trim().takeIf { it.isNotBlank() },
                        createdAt = initialTheme?.createdAt,
                    )
                onSave(themeToSave)
            },
            onDelete = onDelete,
            saveText = if (initialTheme == null) "Create Theme" else "Save Changes",
            saveEnabled = name.isNotBlank(),
        )
    }
}
