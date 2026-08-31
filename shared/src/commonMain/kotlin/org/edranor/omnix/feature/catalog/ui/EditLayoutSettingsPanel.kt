@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.table.EditLayoutSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditLayoutSettingsPanel(
    allFields: List<FieldDefinition>,
    editSettings: EditLayoutSettings,
    onUpdateEditSettings: (layoutElements: List<org.edranor.omnix.ui.components.table.LayoutNode>) -> Unit,
    onOpenSchemaEditor: () -> Unit,
    onClose: () -> Unit,
    panelOnLeft: Boolean = false,
) {
    var layoutElements by remember(editSettings) { mutableStateOf(editSettings.layoutElements) }

    LaunchedEffect(editSettings) {
        if (editSettings.layoutElements.isEmpty()) {
            val defaults =
                mutableListOf<org.edranor.omnix.ui.components.table.LayoutNode>(
                    org.edranor.omnix.ui.components.table.SectionNode(
                        id = org.edranor.omnix.core.utils.generateUuidString(),
                        name = "General Information",
                    ),
                )
            val visibleFields =
                allFields.filter {
                    it.type != "section" && it.type != "spacer" && it.type != "image" && it.visibility.in_editor != -1 && !it.visibility.ignored
                }.sortedBy { it.visibility.in_editor }

            defaults.addAll(visibleFields.map { org.edranor.omnix.ui.components.table.FieldNode(id = "dyn_${it.name}") })

            defaults.add(
                org.edranor.omnix.ui.components.table.SectionNode(id = org.edranor.omnix.core.utils.generateUuidString(), name = "Images"),
            )
            defaults.add(org.edranor.omnix.ui.components.table.ImageNode(id = org.edranor.omnix.core.utils.generateUuidString()))
            layoutElements = defaults
            onUpdateEditSettings(defaults)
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
                if (panelOnLeft) {
                    TooltipIconButton(text = "Collapse Panel", onClick = onClose) {
                        Icon(imageVector = Icons.Outlined.ChevronLeft, contentDescription = "Collapse Panel")
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                TooltipIconButton(text = "Open Category Schema Editor", onClick = onOpenSchemaEditor) {
                    Icon(imageVector = Icons.Outlined.Code, contentDescription = "Open Schema Editor")
                }
                if (!panelOnLeft) {
                    TooltipIconButton(text = "Collapse Panel", onClick = onClose) {
                        Icon(imageVector = Icons.Outlined.ChevronRight, contentDescription = "Collapse Panel")
                    }
                }
            }

            Text(
                "Arrange fields into sections. Drag to reorder, add spacers or images.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = Dimens.paddingMedium),
            )

            LayoutElementsEditor(
                allFields = allFields,
                layoutElements = layoutElements,
                onUpdateLayoutElements = { newLayout ->
                    layoutElements = newLayout
                    onUpdateEditSettings(newLayout)
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}
