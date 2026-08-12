package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.timbrix.feature.catalog.presentation.CatalogColumn
import org.edranor.timbrix.theme.Dimens
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailSettingsPanel(
    onDismissRequest: () -> Unit,
    onToggleSide: () -> Unit,
    allColumns: List<CatalogColumn>,
    generalFields: List<String>,
    specificsFields: List<String>,
    hiddenFields: List<String>,
    abbreviations: Map<String, String>,
    onSave: (general: List<String>, specifics: List<String>, hidden: List<String>) -> Unit,
    onSaveAsDefault: () -> Unit,
    onAbbreviationChange: (String, String) -> Unit,
) {
    // We represent the list as a flat list of strings.
    // "HEADER_GENERAL", "HEADER_SPECIFICS", "HEADER_HIDDEN" are used to split sections.
    val fullColumnList =
        remember(allColumns) {
            (allColumns + CatalogColumn.availableStaticColumns).distinctBy { it.id }
        }

    val initialList =
        buildList {
            add("HEADER_GENERAL")
            addAll(generalFields)
            add("HEADER_SPECIFICS")
            addAll(specificsFields)
            add("HEADER_HIDDEN")
            add("blank_factory")
            addAll(hiddenFields)
            // Ensure any new columns not in lists are in hidden
            val existing = (generalFields + specificsFields + hiddenFields).toSet()
            val missing = fullColumnList.map { it.id }.filter { it !in existing && it != CatalogColumn.Image.id && it != CatalogColumn.Variant.id }
            addAll(missing)
        }

    var items by remember { mutableStateOf(initialList) }

    fun applyChanges(currentItems: List<String>) {
        val gen = mutableListOf<String>()
        val spec = mutableListOf<String>()
        val hid = mutableListOf<String>()
        var currentList = gen
        for (item in currentItems) {
            when (item) {
                "HEADER_GENERAL" -> currentList = gen
                "HEADER_SPECIFICS" -> currentList = spec
                "HEADER_HIDDEN" -> currentList = hid
                "blank_factory" -> {} // ignore factory
                else -> currentList.add(item)
            }
        }
        onSave(gen, spec, hid)
    }

    val lazyListState = rememberLazyListState()
    val reorderableState =
        rememberReorderableLazyListState(lazyListState) { from, to ->
            items =
                items.toMutableList().apply {
                    add(to.index, removeAt(from.index))
                }
            applyChanges(items)
        }

    val isDragging = reorderableState.isAnyItemDragging
    LaunchedEffect(isDragging) {
        if (!isDragging) {
            var changed = false
            val newItems = items.toMutableList()
            val hiddenIdx = newItems.indexOf("HEADER_HIDDEN")
            val factoryIdx = newItems.indexOf("blank_factory")

            // 1. If factory was dragged out of hidden, convert it and spawn a new one
            if (factoryIdx != -1 && factoryIdx < hiddenIdx) {
                newItems[factoryIdx] = "blank_${kotlin.random.Random.nextLong()}"
                newItems.add(newItems.indexOf("HEADER_HIDDEN") + 1, "blank_factory")
                changed = true
            } else if (factoryIdx != -1 && factoryIdx > hiddenIdx + 1) {
                // Keep factory at the very top of hidden fields
                newItems.removeAt(factoryIdx)
                newItems.add(newItems.indexOf("HEADER_HIDDEN") + 1, "blank_factory")
                changed = true
            }

            // 2. If any regular blank space was dragged into hidden, remove it
            for (i in newItems.indices.reversed()) {
                val item = newItems[i]
                if (item.startsWith("blank_") && item != "blank_factory" && i > newItems.indexOf("HEADER_HIDDEN")) {
                    newItems.removeAt(i)
                    changed = true
                }
            }

            if (changed) {
                items = newItems
                applyChanges(items)
            }
        }
    }

    Card(
        modifier = Modifier.width(Dimens.settingsPanelWidth).fillMaxHeight(),
        elevation = CardDefaults.cardElevation(defaultElevation = Dimens.settingsPanelElevation),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(Dimens.paddingLarge),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Detail Layout",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onToggleSide) {
                    Icon(imageVector = Icons.Outlined.SwapHoriz, contentDescription = "Switch Sides")
                }
                IconButton(onClick = onDismissRequest) {
                    Icon(imageVector = Icons.Outlined.Close, contentDescription = "Close")
                }
            }
            Spacer(modifier = Modifier.height(Dimens.paddingMedium))
            Text(
                text = "Drag fields to organize them into sections.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(Dimens.paddingLarge))

            LazyColumn(
                state = lazyListState,
                modifier = Modifier.weight(1f, fill = false),
            ) {
                itemsIndexed(items, key = { _, item -> item }) { _, item ->
                    if (item.startsWith("HEADER_")) {
                        val title =
                            when (item) {
                                "HEADER_GENERAL" -> "General Information"
                                "HEADER_SPECIFICS" -> "Other Properties"
                                else -> "Hidden"
                            }
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = Dimens.paddingMedium),
                        ) {
                            Text(
                                text = title.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    } else {
                        ReorderableItem(reorderableState, key = item) { isDragging ->
                            val col = fullColumnList.find { it.id == item }
                            val originalTitle =
                                when {
                                    item == "blank_factory" -> "Blank Space"
                                    item.startsWith("blank_") -> "Blank Space"
                                    else -> col?.title ?: if (item.startsWith("dyn_")) item.removePrefix("dyn_") else item
                                }
                            val currentAbbr = abbreviations[item]

                            var isExpanded by remember { mutableStateOf(false) }

                            Column(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .background(
                                            if (isDragging) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
                                        )
                                        .padding(vertical = Dimens.paddingSmall),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DragIndicator,
                                        contentDescription = "Drag",
                                        modifier = Modifier.draggableHandle().padding(end = Dimens.paddingMedium),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = originalTitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f).padding(end = Dimens.paddingMedium),
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    )
                                    if (!item.startsWith("blank_")) {
                                        IconButton(onClick = { isExpanded = !isExpanded }) {
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                                contentDescription = if (isExpanded) "Collapse settings" else "Expand settings",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }

                                androidx.compose.animation.AnimatedVisibility(visible = isExpanded) {
                                    Column(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(
                                                    start = 48.dp,
                                                    top = Dimens.paddingSmall,
                                                    end = Dimens.paddingSmall,
                                                    bottom = Dimens.paddingSmall,
                                                )
                                                .background(
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                                    androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                                                )
                                                .padding(Dimens.paddingSmall),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "Label: ",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.width(60.dp),
                                            )
                                            androidx.compose.foundation.text.BasicTextField(
                                                value = currentAbbr ?: "",
                                                onValueChange = { onAbbreviationChange(item, it) },
                                                textStyle =
                                                    MaterialTheme.typography.bodySmall.copy(
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                    ),
                                                singleLine = true,
                                                modifier =
                                                    Modifier
                                                        .weight(1f)
                                                        .background(
                                                            MaterialTheme.colorScheme.surfaceVariant,
                                                            androidx.compose.foundation.shape.RoundedCornerShape(4.dp),
                                                        )
                                                        .padding(horizontal = Dimens.paddingExtraSmall, vertical = 6.dp),
                                                decorationBox = { innerTextField ->
                                                    if (currentAbbr.isNullOrEmpty()) {
                                                        Text(
                                                            text = originalTitle,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                                            maxLines = 1,
                                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                    innerTextField()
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

            Spacer(modifier = Modifier.height(Dimens.paddingLarge))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Button(onClick = onSaveAsDefault) {
                    Text("Save as category defaults")
                }
            }
            Spacer(modifier = Modifier.height(Dimens.paddingLarge))
        }
    }
}
