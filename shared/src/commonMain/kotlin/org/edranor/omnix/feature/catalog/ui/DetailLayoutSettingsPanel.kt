@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.table.DetailLayoutSettings
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailLayoutSettingsPanel(
    allFields: List<FieldDefinition>,
    detailSettings: DetailLayoutSettings,
    onUpdateDetailSettings: (layoutElements: List<String>) -> Unit,
    onOpenSchemaEditor: () -> Unit,
    onClose: () -> Unit,
) {
    var layoutElements by remember(detailSettings) { mutableStateOf(detailSettings.layoutElements) }

    // If it's totally empty (unconfigured), we might want to populate it with default fields
    LaunchedEffect(detailSettings) {
        if (detailSettings.layoutElements.isEmpty()) {
            val defaults = mutableListOf("__section:General Information")
            defaults.addAll(allFields.filter { it.type != "section" && it.type != "spacer" && it.type != "image" }.map { "dyn_${it.name}" })
            defaults.add("__section:Images")
            defaults.add("__image:main")
            layoutElements = defaults
            onUpdateDetailSettings(defaults)
        }
    }

    Card(
        modifier = Modifier.width(Dimens.settingsPanelWidth + 50.dp).fillMaxHeight(),
        elevation = CardDefaults.cardElevation(defaultElevation = Dimens.settingsPanelElevation),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.padding(Dimens.paddingMedium).fillMaxHeight()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Details View Layout",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f),
                )
                TooltipIconButton(text = "Close", onClick = onClose) {
                    Icon(imageVector = Icons.Outlined.Close, contentDescription = "Close")
                }
            }

            Text(
                "Arrange fields into sections. Drag to reorder, add spacers or images.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = Dimens.paddingMedium),
            )

            OutlinedButton(
                onClick = onOpenSchemaEditor,
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
            ) {
                Text("Open Global Schema Editor")
            }

            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                var showAddSection by remember { mutableStateOf(false) }
                Button(onClick = { showAddSection = true }, modifier = Modifier.weight(1f)) {
                    Text("+Section")
                }
                if (showAddSection) {
                    var newSectionName by remember { mutableStateOf("") }
                    AlertDialog(
                        onDismissRequest = { showAddSection = false },
                        title = { Text("Add Section") },
                        text = {
                            OutlinedTextField(
                                value = newSectionName,
                                onValueChange = { newSectionName = it },
                                label = { Text("Section Name") },
                                singleLine = true,
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    if (newSectionName.isNotBlank()) {
                                        val newLayout = layoutElements.toMutableList()
                                        newLayout.add("__section:$newSectionName")
                                        layoutElements = newLayout
                                        onUpdateDetailSettings(newLayout)
                                    }
                                    showAddSection = false
                                },
                            ) { Text("Add") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showAddSection = false }) { Text("Cancel") }
                        },
                    )
                }

                Button(onClick = {
                    val newLayout = layoutElements.toMutableList()
                    newLayout.add("__spacer:1")
                    layoutElements = newLayout
                    onUpdateDetailSettings(newLayout)
                }, modifier = Modifier.weight(1f)) {
                    Text("+Spacer")
                }

                Button(onClick = {
                    val newLayout = layoutElements.toMutableList()
                    newLayout.add("__image:main")
                    layoutElements = newLayout
                    onUpdateDetailSettings(newLayout)
                }, modifier = Modifier.weight(1f)) {
                    Text("+Image")
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))

            val listState = rememberLazyListState()
            val reorderableState =
                rememberReorderableLazyListState(listState) { from, to ->
                    val newLayout = layoutElements.toMutableList()
                    val item = newLayout.removeAt(from.index)
                    newLayout.add(to.index, item)
                    layoutElements = newLayout
                    onUpdateDetailSettings(newLayout)
                }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
            ) {
                items(layoutElements, key = { it + layoutElements.indexOf(it) }) { element ->
                    ReorderableItem(reorderableState, key = element + layoutElements.indexOf(element)) { isDragging ->
                        val elevation by animateDpAsState(if (isDragging) 8.dp else 0.dp)
                        val isSection = element.startsWith("__section:")
                        val isSpacer = element.startsWith("__spacer:")
                        val isImage = element.startsWith("__image:")

                        Card(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = elevation),
                            colors =
                                CardDefaults.cardColors(
                                    containerColor = if (isSection) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                ),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DragHandle,
                                    contentDescription = "Reorder",
                                    modifier = Modifier.draggableHandle().padding(end = 8.dp),
                                )

                                if (isSection) {
                                    val sectionName = element.removePrefix("__section:")
                                    Text(
                                        text = sectionName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f),
                                    )
                                } else if (isSpacer) {
                                    Text("Spacer", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else if (isImage) {
                                    Text(
                                        "Image Gallery",
                                        modifier = Modifier.weight(1f),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    val fieldName = element.removePrefix("dyn_").removePrefix("fix_")
                                    Text(text = fieldName, modifier = Modifier.weight(1f))
                                }

                                IconButton(onClick = {
                                    val newLayout = layoutElements.toMutableList()
                                    newLayout.remove(element)
                                    layoutElements = newLayout
                                    onUpdateDetailSettings(newLayout)
                                }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete")
                                }
                            }
                        }
                    }
                }

                // Add any missing fields at the bottom
                val usedFields = layoutElements.filter { !it.startsWith("__") }
                val unusedFields =
                    allFields.filter {
                        it.type != "section" && it.type != "spacer" && it.type != "image" && !usedFields.contains("dyn_${it.name}")
                    }

                if (unusedFields.isNotEmpty()) {
                    item {
                        Text(
                            "Unused Fields (Click to add):",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
                        )
                    }
                    items(unusedFields) { field ->
                        Row(
                            modifier =
                                Modifier.fillMaxWidth().clickable {
                                    val newLayout = layoutElements.toMutableList()
                                    newLayout.add("dyn_${field.name}")
                                    layoutElements = newLayout
                                    onUpdateDetailSettings(newLayout)
                                }.padding(vertical = 4.dp, horizontal = 8.dp),
                        ) {
                            Text("+ ${field.name}", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
