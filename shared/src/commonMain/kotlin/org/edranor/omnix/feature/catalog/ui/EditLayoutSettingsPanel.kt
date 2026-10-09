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
    onToggleSide: () -> Unit = {},
    onResetToBlueprint: () -> Unit = {},
    onClose: () -> Unit,
    panelOnLeft: Boolean = false,
    onUpdateSchema: ((List<FieldDefinition>) -> Unit)? = null,
) {
    var layoutElements by remember(editSettings.layoutElements) { mutableStateOf(editSettings.layoutElements) }

    LaunchedEffect(editSettings.layoutElements) {
        layoutElements = editSettings.layoutElements
    }

    val effectiveAllFields =
        remember(allFields) {
            val hasUuid =
                allFields.any { field ->
                    field.core_mapping?.equals("id", ignoreCase = true) == true ||
                        field.name.equals("Item UUID", ignoreCase = true) ||
                        field.name.equals("id", ignoreCase = true) ||
                        field.name.equals("uuid", ignoreCase = true) ||
                        field.name.equals("item_uuid", ignoreCase = true) ||
                        field.name.equals("item id", ignoreCase = true) ||
                        field.name.equals("item_id", ignoreCase = true)
                }
            if (!hasUuid) {
                val itemUuidDef =
                    org.edranor.omnix.feature.catalog.domain.CoreSchemaManager.DEFAULT_SCHEMA.find {
                        it.core_mapping == "id"
                    } ?: org.edranor.omnix.feature.catalog.domain.FieldDefinition(
                        name = "Item UUID",
                        label = "Item UUID",
                        type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                        core_mapping = "id",
                        read_only = true,
                        import_aliases = listOf("id", "uuid", "item_uuid", "item id"),
                    )
                allFields + itemUuidDef
            } else {
                allFields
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
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.spacingSmall),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 8.dp).size(20.dp),
                )
                Text(
                    text = "Edit Layout",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.weight(1f))
                TooltipIconButton(
                    text = "Open Custom Fields Editor",
                    onClick = onOpenSchemaEditor,
                    modifier = Modifier.size(30.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Code,
                        contentDescription = "Open Custom Fields Editor",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                TooltipIconButton(
                    text = "Reset to Blueprint",
                    onClick = onResetToBlueprint,
                    modifier = Modifier.size(30.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Reset to Blueprint",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                TooltipIconButton(
                    text = "Switch Sides",
                    onClick = onToggleSide,
                    modifier = Modifier.size(30.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SwapHoriz,
                        contentDescription = "Switch Sides",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                VerticalDivider(
                    modifier = Modifier.height(16.dp).padding(horizontal = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )
                TooltipIconButton(
                    text = "Close Panel",
                    onClick = onClose,
                    modifier = Modifier.size(30.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close Panel",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            LayoutElementsEditor(
                allFields = effectiveAllFields,
                layoutElements = layoutElements,
                onUpdateLayoutElements = { newLayout ->
                    layoutElements = newLayout
                    onUpdateEditSettings(newLayout)
                },
                modifier = Modifier.weight(1f),
                showEditableOption = true,
                onUpdateSchema = onUpdateSchema,
                onOpenSchemaEditor = onOpenSchemaEditor,
            )
        }
    }
}
