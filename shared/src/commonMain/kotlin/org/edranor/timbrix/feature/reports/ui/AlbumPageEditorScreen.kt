package org.edranor.timbrix.feature.reports.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.timbrix.feature.reports.presentation.PageEditorViewModel
import org.edranor.timbrix.theme.Dimens
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumPageEditorScreen(
    pageId: String,
    albumId: String,
    onBack: () -> Unit,
    viewModel: PageEditorViewModel = koinViewModel(),
) {
    val elements by viewModel.elements.collectAsState()

    var showAddMenu by remember { mutableStateOf(false) }

    var showAddItemDialog by remember { mutableStateOf(false) }
    var newItemId by remember { mutableStateOf("") }

    var showAddTextDialog by remember { mutableStateOf(false) }
    var newTextContent by remember { mutableStateOf("") }

    var showAddSpacerDialog by remember { mutableStateOf(false) }
    var newSpacerWidth by remember { mutableStateOf("10.0") }

    var editingElementId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(pageId) {
        viewModel.loadPageElements(pageId)
    }

    if (showAddItemDialog) {
        AlertDialog(
            onDismissRequest = {
                showAddItemDialog = false
                editingElementId = null
            },
            title = { Text(if (editingElementId == null) "Add Catalog Item" else "Edit Catalog Item") },
            text = {
                Column {
                    Text("Enter Reference Item ID:")
                    OutlinedTextField(
                        value = newItemId,
                        onValueChange = { newItemId = it },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newItemId.isNotBlank()) {
                        if (editingElementId == null) {
                            viewModel.addElement(type = "ITEM", referenceItemId = newItemId)
                        } else {
                            val element = elements.find { it.id == editingElementId }
                            if (element != null) {
                                viewModel.updateElement(element.copy(reference_item_id = newItemId))
                            }
                        }
                        newItemId = ""
                    }
                    showAddItemDialog = false
                    editingElementId = null
                }) { Text(if (editingElementId == null) "Add" else "Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddItemDialog = false
                    editingElementId = null
                }) { Text("Cancel") }
            },
        )
    }

    if (showAddTextDialog) {
        AlertDialog(
            onDismissRequest = {
                showAddTextDialog = false
                editingElementId = null
            },
            title = { Text(if (editingElementId == null) "Add Text Area" else "Edit Text Area") },
            text = {
                Column {
                    Text("Enter text content:")
                    OutlinedTextField(
                        value = newTextContent,
                        onValueChange = { newTextContent = it },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newTextContent.isNotBlank()) {
                        if (editingElementId == null) {
                            viewModel.addElement(type = "TEXT", textContent = newTextContent, textAlignment = "CENTER")
                        } else {
                            val element = elements.find { it.id == editingElementId }
                            if (element != null) {
                                viewModel.updateElement(element.copy(text_content = newTextContent))
                            }
                        }
                        newTextContent = ""
                    }
                    showAddTextDialog = false
                    editingElementId = null
                }) { Text(if (editingElementId == null) "Add" else "Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddTextDialog = false
                    editingElementId = null
                }) { Text("Cancel") }
            },
        )
    }

    if (showAddSpacerDialog) {
        AlertDialog(
            onDismissRequest = {
                showAddSpacerDialog = false
                editingElementId = null
            },
            title = { Text(if (editingElementId == null) "Add Spacer" else "Edit Spacer") },
            text = {
                Column {
                    Text("Enter width (mm):")
                    OutlinedTextField(
                        value = newSpacerWidth,
                        onValueChange = { newSpacerWidth = it },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val w = newSpacerWidth.toDoubleOrNull()
                    if (w != null) {
                        if (editingElementId == null) {
                            viewModel.addElement(type = "SPACER", width = w)
                        } else {
                            val element = elements.find { it.id == editingElementId }
                            if (element != null) {
                                viewModel.updateElement(element.copy(width = w))
                            }
                        }
                        newSpacerWidth = "10.0"
                    }
                    showAddSpacerDialog = false
                    editingElementId = null
                }) { Text(if (editingElementId == null) "Add" else "Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddSpacerDialog = false
                    editingElementId = null
                }) { Text("Cancel") }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Page Editor") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = { viewModel.applyAutoLayout(albumId) }) {
                        Text("Auto-Layout", color = MaterialTheme.colorScheme.primary)
                    }
                    Box {
                        IconButton(onClick = { showAddMenu = true }) {
                            Icon(imageVector = Icons.Outlined.PostAdd, contentDescription = "Add Element")
                        }
                        DropdownMenu(
                            expanded = showAddMenu,
                            onDismissRequest = { showAddMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Add Catalog Item") },
                                onClick = {
                                    showAddMenu = false
                                    showAddItemDialog = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Add Text Area") },
                                onClick = {
                                    showAddMenu = false
                                    showAddTextDialog = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Add Horizontal Spacer") },
                                onClick = {
                                    showAddMenu = false
                                    showAddSpacerDialog = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Add Line Break") },
                                onClick = {
                                    showAddMenu = false
                                    viewModel.addElement(type = "LINE_BREAK")
                                },
                            )
                        }
                    }
                },
                modifier =
                    Modifier.background(
                        Brush.horizontalGradient(
                            colors =
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.surfaceVariant,
                                ),
                        ),
                    ),
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
            )
        },
    ) { paddingValues ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
        ) {
            if (elements.isEmpty()) {
                Text(
                    "No elements on this page.",
                    modifier = Modifier.padding(Dimens.paddingLarge),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(Dimens.paddingMedium),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                ) {
                    itemsIndexed(elements) { index, element ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        ) {
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = Dimens.paddingMedium, vertical = Dimens.paddingSmall),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val icon =
                                    when (element.element_type) {
                                        "ITEM" -> Icons.Outlined.PostAdd
                                        "TEXT" -> Icons.Outlined.Edit
                                        "SPACER" -> Icons.Outlined.ArrowForward
                                        "LINE_BREAK" -> Icons.Outlined.ArrowDownward
                                        else -> Icons.Outlined.PostAdd
                                    }
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = Dimens.paddingMedium),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${element.sequence}. ${element.element_type}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    when (element.element_type) {
                                        "ITEM" ->
                                            Text(
                                                "Item ID: ${element.reference_item_id ?: ""}",
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        "TEXT" -> Text("Text: ${element.text_content ?: ""}", style = MaterialTheme.typography.bodySmall)
                                        "SPACER" -> Text("Width: ${element.width ?: ""} mm", style = MaterialTheme.typography.bodySmall)
                                        "LINE_BREAK" -> Text("Start a new line", style = MaterialTheme.typography.bodySmall)
                                    }
                                }

                                if (element.element_type == "TEXT" || element.element_type == "SPACER" || element.element_type == "ITEM") {
                                    IconButton(onClick = {
                                        editingElementId = element.id
                                        if (element.element_type == "TEXT") {
                                            newTextContent = element.text_content ?: ""
                                            showAddTextDialog = true
                                        } else if (element.element_type == "SPACER") {
                                            newSpacerWidth = element.width?.toString() ?: "10.0"
                                            showAddSpacerDialog = true
                                        } else if (element.element_type == "ITEM") {
                                            newItemId = element.reference_item_id ?: ""
                                            showAddItemDialog = true
                                        }
                                    }) {
                                        Icon(imageVector = Icons.Outlined.Edit, contentDescription = "Edit Element")
                                    }
                                }

                                IconButton(onClick = { viewModel.moveElementUp(index) }, enabled = index > 0) {
                                    Icon(imageVector = Icons.Outlined.ArrowUpward, contentDescription = "Move Up")
                                }
                                IconButton(onClick = { viewModel.moveElementDown(index) }, enabled = index < elements.size - 1) {
                                    Icon(imageVector = Icons.Outlined.ArrowDownward, contentDescription = "Move Down")
                                }
                                IconButton(onClick = { viewModel.deleteElement(element.id) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "Delete Element",
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
