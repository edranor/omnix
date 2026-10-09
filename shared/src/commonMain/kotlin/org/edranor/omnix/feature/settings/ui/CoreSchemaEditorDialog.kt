package org.edranor.omnix.feature.settings.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.feature.catalog.domain.CoreSchemaManager

/**
 * Modernized desktop dialog for customizing Default Item Fields (core properties, import aliases, and display labels).
 *
 * @param coreSchemaManager Manager handling local database and global fallback schema persistence.
 * @param onSaved Callback invoked when changes are saved or database override cleared.
 * @param onDismissRequest Callback invoked when closing or cancelling the dialog.
 */
@Composable
fun CoreSchemaEditorDialog(
    coreSchemaManager: CoreSchemaManager,
    onSaved: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    var isGlobalMode by remember { mutableStateOf(false) }

    val defaultSchema = remember { CoreSchemaManager.DEFAULT_SCHEMA }
    val globalSchema = remember { coreSchemaManager.getGlobalSchema() ?: defaultSchema }
    var dbSchema by remember { mutableStateOf(coreSchemaManager.getDatabaseSchema()) }

    var editedSchema by remember(isGlobalMode) {
        mutableStateOf(
            if (isGlobalMode) {
                globalSchema.sortedBy { it.name }
            } else {
                (dbSchema ?: globalSchema).sortedBy { it.name }
            },
        )
    }

    var searchQuery by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val filteredSchema =
        remember(editedSchema, searchQuery) {
            if (searchQuery.isBlank()) {
                editedSchema
            } else {
                val query = searchQuery.trim()
                editedSchema.filter { field ->
                    val alias = field.import_aliases?.firstOrNull() ?: field.name
                    val label = field.label ?: field.name
                    field.name.contains(query, ignoreCase = true) ||
                        alias.contains(query, ignoreCase = true) ||
                        label.contains(query, ignoreCase = true)
                }
            }
        }

    val colorScheme = MaterialTheme.colorScheme
    val gradientColors =
        remember(colorScheme.primaryContainer, colorScheme.surfaceVariant) {
            listOf(colorScheme.primaryContainer, colorScheme.surfaceVariant)
        }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier =
                Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth(0.92f)
                    .heightIn(max = 680.dp)
                    .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            shadowElevation = 8.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Branded Header Bar
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .background(
                                androidx.compose.ui.graphics.Brush.horizontalGradient(
                                    colors = gradientColors,
                                ),
                            ),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = "Default Item Fields",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text =
                                    if (isGlobalMode) {
                                        "Global Fallback Configuration"
                                    } else {
                                        "Active Database Overrides"
                                    },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        IconButton(onClick = onDismissRequest) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Main Content
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                ) {
                    // Scope Selector (Segmented Pill)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            // Local Mode Tab
                            val isLocalSelected = !isGlobalMode
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color =
                                    if (isLocalSelected) {
                                        MaterialTheme.colorScheme.surface
                                    } else {
                                        Color.Transparent
                                    },
                                border =
                                    if (isLocalSelected) {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    } else {
                                        null
                                    },
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .clickable {
                                            isGlobalMode = false
                                            errorMessage = null
                                        },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Storage,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint =
                                            if (isLocalSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Current Database Override",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isLocalSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color =
                                            if (isLocalSelected) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color =
                                            if (dbSchema != null) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerHighest
                                            },
                                    ) {
                                        Text(
                                            text = if (dbSchema != null) "Customized" else "Inheriting Global",
                                            style = MaterialTheme.typography.labelSmall,
                                            color =
                                                if (dbSchema != null) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }

                            // Global Mode Tab
                            val isGlobalSelected = isGlobalMode
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color =
                                    if (isGlobalSelected) {
                                        MaterialTheme.colorScheme.surface
                                    } else {
                                        Color.Transparent
                                    },
                                border =
                                    if (isGlobalSelected) {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    } else {
                                        null
                                    },
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .clickable {
                                            isGlobalMode = true
                                            errorMessage = null
                                        },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Public,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint =
                                            if (isGlobalSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Global Defaults",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isGlobalSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color =
                                            if (isGlobalSelected) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                    )
                                }
                            }
                        }
                    }

                    // Scope Info Description Bar
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    ) {
                        Text(
                            text =
                                if (isGlobalMode) {
                                    "Editing system-wide fallback defaults. Applies to all databases without a local override."
                                } else {
                                    "Editing overrides for the active database. Takes priority over global defaults during import and display."
                                },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }

                    // Search & Actions Bar (36dp)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Search Box (36dp)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.weight(1f).height(36.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "Search properties, aliases, or labels...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle =
                                            MaterialTheme.typography.bodyMedium.copy(
                                                color = MaterialTheme.colorScheme.onSurface,
                                            ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.size(24.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Clear",
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        // Reset All to Default Button
                        OutlinedButton(
                            onClick = {
                                editedSchema = defaultSchema.sortedBy { it.name }
                                errorMessage = null
                            },
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.height(36.dp),
                        ) {
                            Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset Defaults", style = MaterialTheme.typography.labelMedium)
                        }

                        // Clear DB Override (if in Local Mode with custom DB override)
                        if (!isGlobalMode && dbSchema != null) {
                            OutlinedButton(
                                onClick = {
                                    coreSchemaManager.saveDatabaseSchema(null)
                                    dbSchema = null
                                    editedSchema = globalSchema.sortedBy { it.name }
                                    onSaved()
                                },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(36.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    "Clear DB Override",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }

                    // Error Message (if any)
                    if (errorMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        ) {
                            Text(
                                text = errorMessage!!,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }

                    // Table Header
                    Surface(
                        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "CORE PROPERTY",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1.1f),
                            )
                            Text(
                                text = "IMPORT ALIAS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1.2f),
                            )
                            Text(
                                text = "DISPLAY LABEL",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1.2f),
                            )
                            Spacer(modifier = Modifier.width(40.dp))
                        }
                    }

                    // Table Body (Compact Rows)
                    Surface(
                        shape = RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) {
                        if (filteredSchema.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "No properties match \"$searchQuery\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                itemsIndexed(
                                    items = filteredSchema,
                                    key = { _, item -> item.name },
                                ) { _, field ->
                                    val originalIndex = editedSchema.indexOfFirst { it.name == field.name }
                                    val alias = field.import_aliases?.firstOrNull() ?: field.name
                                    val label = field.label ?: field.name
                                    val defaultField = defaultSchema.find { it.name == field.name }
                                    val defaultAlias = defaultField?.import_aliases?.firstOrNull() ?: field.name
                                    val defaultLabel = defaultField?.label ?: field.name
                                    val isModified = alias != defaultAlias || label != defaultLabel

                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        // Property Name
                                        Column(modifier = Modifier.weight(1.1f)) {
                                            Text(
                                                text = field.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }

                                        // Import Alias (32dp)
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border =
                                                BorderStroke(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                                ),
                                            modifier = Modifier.weight(1.2f).height(32.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                                contentAlignment = Alignment.CenterStart,
                                            ) {
                                                BasicTextField(
                                                    value = alias,
                                                    onValueChange = { newAlias ->
                                                        if (originalIndex >= 0) {
                                                            val newAliases =
                                                                if (newAlias.isNotBlank()) {
                                                                    listOf(newAlias)
                                                                } else {
                                                                    emptyList()
                                                                }
                                                            val newList = editedSchema.toMutableList()
                                                            newList[originalIndex] =
                                                                field.copy(import_aliases = newAliases)
                                                            editedSchema = newList
                                                        }
                                                    },
                                                    singleLine = true,
                                                    textStyle =
                                                        MaterialTheme.typography.bodyMedium.copy(
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                        ),
                                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        // Display Label (32dp)
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border =
                                                BorderStroke(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                                ),
                                            modifier = Modifier.weight(1.2f).height(32.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                                contentAlignment = Alignment.CenterStart,
                                            ) {
                                                BasicTextField(
                                                    value = label,
                                                    onValueChange = { newLabel ->
                                                        if (originalIndex >= 0) {
                                                            val newList = editedSchema.toMutableList()
                                                            newList[originalIndex] = field.copy(label = newLabel)
                                                            editedSchema = newList
                                                        }
                                                    },
                                                    singleLine = true,
                                                    textStyle =
                                                        MaterialTheme.typography.bodyMedium.copy(
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                        ),
                                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                            }
                                        }

                                        // Row Reset Button (32dp)
                                        Box(
                                            modifier = Modifier.width(40.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (isModified && defaultField != null) {
                                                IconButton(
                                                    onClick = {
                                                        if (originalIndex >= 0) {
                                                            val newList = editedSchema.toMutableList()
                                                            newList[originalIndex] =
                                                                field.copy(
                                                                    import_aliases = defaultField.import_aliases,
                                                                    label = defaultField.label,
                                                                )
                                                            editedSchema = newList
                                                        }
                                                    },
                                                    modifier = Modifier.size(28.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.RestartAlt,
                                                        contentDescription = "Reset to default",
                                                        modifier = Modifier.size(16.dp),
                                                        tint = MaterialTheme.colorScheme.primary,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Dialog Footer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Total properties: ${editedSchema.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onDismissRequest,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(36.dp),
                            ) {
                                Text("Cancel")
                            }

                            Button(
                                onClick = {
                                    val allAliases = editedSchema.map { it.import_aliases?.firstOrNull() ?: it.name }
                                    val duplicates =
                                        allAliases
                                            .groupBy { it.trim().lowercase() }
                                            .filter { it.value.size > 1 }
                                            .keys
                                    if (duplicates.isNotEmpty()) {
                                        errorMessage = "Duplicate aliases found: ${duplicates.joinToString()}"
                                    } else {
                                        if (isGlobalMode) {
                                            coreSchemaManager.saveGlobalSchema(editedSchema)
                                        } else {
                                            coreSchemaManager.saveDatabaseSchema(editedSchema)
                                        }
                                        onSaved()
                                    }
                                },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(36.dp),
                            ) {
                                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Save Changes")
                            }
                        }
                    }
                }
            }
        }
    }
}
