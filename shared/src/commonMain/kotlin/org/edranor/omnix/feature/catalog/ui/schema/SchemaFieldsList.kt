/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.edranor.omnix.feature.catalog.ui.schema

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.ui.EditorField
import org.edranor.omnix.feature.catalog.ui.SchemaEditorTab

/**
 * Scrollable list of schema fields rendered as accordion cards.
 */
@Composable
fun SchemaFieldsList(
    fields: List<EditorField>,
    expandedFieldId: String?,
    activeTab: SchemaEditorTab,
    listState: LazyListState,
    onToggleExpand: (String) -> Unit,
    onToggleVisibility: (EditorField) -> Unit,
    onUpdateField: (EditorField, FieldDefinition) -> Unit,
    onRequestDeleteField: (String) -> Unit,
    onOpenFormulaEditor: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(fields, key = { _, item -> item.id }) { _, editorField ->
            val isExpanded = expandedFieldId == editorField.id
            SchemaFieldAccordionItem(
                editorField = editorField,
                isExpanded = isExpanded,
                activeTab = activeTab,
                onToggleExpand = { onToggleExpand(editorField.id) },
                onToggleVisibility = { onToggleVisibility(editorField) },
                onUpdateField = { updatedDef -> onUpdateField(editorField, updatedDef) },
                onDeleteField = { onRequestDeleteField(editorField.id) },
                onOpenFormulaEditor = { onOpenFormulaEditor(editorField.id) },
            )
        }
    }
}
