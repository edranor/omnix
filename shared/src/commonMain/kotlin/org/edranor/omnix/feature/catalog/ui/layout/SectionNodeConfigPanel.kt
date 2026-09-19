/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.edranor.omnix.feature.catalog.ui.layout

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.ui.FieldExpressionEditorDialog
import org.edranor.omnix.ui.components.table.SectionNode

/**
 * Configuration panel for editing a [SectionNode] in the layout editor.
 */
@Composable
fun SectionNodeConfigPanel(
    node: SectionNode,
    effectiveAllFields: List<FieldDefinition>,
    onUpdateNode: (SectionNode) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showExpressionEditor by remember { mutableStateOf(false) }

    if (showExpressionEditor) {
        FieldExpressionEditorDialog(
            initialExpression = node.name,
            allFields = effectiveAllFields,
            onConfirm = { newName ->
                onUpdateNode(node.copy(name = newName))
                showExpressionEditor = false
            },
            onDismiss = { showExpressionEditor = false },
        )
    }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(start = 40.dp, end = 8.dp, top = 8.dp, bottom = 16.dp),
    ) {
        OutlinedTextField(
            value = node.name,
            onValueChange = { newName ->
                onUpdateNode(node.copy(name = newName))
            },
            label = { Text("Heading Template (e.g. \${Width})") },
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
                IconButton(onClick = { showExpressionEditor = true }) {
                    Icon(Icons.Outlined.Code, contentDescription = "Expression Editor")
                }
            },
        )
    }
}
