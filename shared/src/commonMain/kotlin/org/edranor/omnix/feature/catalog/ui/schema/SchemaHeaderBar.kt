/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.edranor.omnix.feature.catalog.ui.schema

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.ui.SchemaEditorTab
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton

/**
 * Top header bar for the schema editor displaying title and action buttons.
 */
@Composable
fun SchemaHeaderBar(
    activeTab: SchemaEditorTab,
    onClose: () -> Unit,
    onReapplySchema: (() -> Unit)? = null,
    onSaveAsBlueprint: ((onSuccess: () -> Unit) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.paddingLarge, vertical = Dimens.paddingMedium),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Custom Fields Editor", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (activeTab == SchemaEditorTab.CATALOG && onReapplySchema != null) {
                var showReapplyConfirm by remember { mutableStateOf(false) }

                TooltipIconButton(
                    text = "Re-apply Schema to All Items",
                    onClick = { showReapplyConfirm = true },
                ) {
                    Icon(
                        Icons.Outlined.Sync,
                        contentDescription = "Re-apply Schema to All Items",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }

                if (showReapplyConfirm) {
                    AlertDialog(
                        onDismissRequest = { showReapplyConfirm = false },
                        title = { Text("Re-apply Schema") },
                        text = {
                            Text(
                                "Are you sure you want to re-apply this schema to all items in the database? " +
                                    "This will update item fields to match the schema defaults.",
                            )
                        },
                        confirmButton = {
                            Button(onClick = {
                                showReapplyConfirm = false
                                onReapplySchema()
                            }) {
                                Text("Re-apply")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showReapplyConfirm = false }) {
                                Text("Cancel")
                            }
                        },
                    )
                }
                Spacer(modifier = Modifier.width(Dimens.paddingSmall))
            }

            if (onSaveAsBlueprint != null) {
                var showBlueprintSavedFeedback by remember(activeTab) { mutableStateOf(false) }
                val coroutineScope = rememberCoroutineScope()

                TooltipIconButton(
                    text = if (showBlueprintSavedFeedback) "Saved as Category Default" else "Save as Category Default",
                    onClick = {
                        onSaveAsBlueprint {
                            coroutineScope.launch {
                                showBlueprintSavedFeedback = true
                                delay(2000)
                                showBlueprintSavedFeedback = false
                            }
                        }
                    },
                ) {
                    Icon(
                        imageVector = if (showBlueprintSavedFeedback) Icons.Outlined.Check else Icons.Outlined.Save,
                        contentDescription = if (showBlueprintSavedFeedback) "Saved as Category Default" else "Save as Category Default",
                        tint = if (showBlueprintSavedFeedback) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(modifier = Modifier.width(Dimens.paddingSmall))
            }

            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, contentDescription = "Close Schema")
            }
        }
    }
}
