@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.ui.components.ImageBackgroundDropdown
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.table.DetailLayoutSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailLayoutSettingsPanel(
    allFields: List<FieldDefinition>,
    detailSettings: DetailLayoutSettings,
    baseSchema: List<FieldDefinition> = allFields,
    onUpdateDetailSettings: (settings: org.edranor.omnix.ui.components.table.DetailLayoutSettings) -> Unit,
    onOpenSchemaEditor: () -> Unit,
    onToggleSide: () -> Unit = {},
    onResetToBlueprint: () -> Unit = {},
    onClose: () -> Unit,
    panelOnLeft: Boolean = false,
    showCatalogsAsTab: Boolean = true,
    onUpdateShowCatalogsAsTab: ((Boolean) -> Unit)? = null,
    showTagsAsTab: Boolean = true,
    onUpdateShowTagsAsTab: ((Boolean) -> Unit)? = null,
) {
    var layoutElements by remember(detailSettings) { mutableStateOf(detailSettings.layoutElements) }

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

    var showHeadingFormulaEditor by remember { mutableStateOf(false) }
    var showSubHeadingFormulaEditor by remember { mutableStateOf(false) }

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
                    text = "Detail Layout",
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

            var layoutOptionsExpanded by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

            Row(
                modifier =
                    Modifier.fillMaxWidth().clickable { layoutOptionsExpanded = !layoutOptionsExpanded }.padding(
                        vertical = Dimens.paddingSmall,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Detail Layout Options", style = MaterialTheme.typography.titleSmall)
                Icon(
                    imageVector = if (layoutOptionsExpanded) androidx.compose.material.icons.Icons.Outlined.ExpandLess else androidx.compose.material.icons.Icons.Outlined.ExpandMore,
                    contentDescription = if (layoutOptionsExpanded) "Collapse" else "Expand",
                )
            }

            androidx.compose.animation.AnimatedVisibility(visible = layoutOptionsExpanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (onUpdateShowCatalogsAsTab != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.paddingSmall, vertical = 0.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            androidx.compose.material3.Checkbox(checked = showCatalogsAsTab, onCheckedChange = onUpdateShowCatalogsAsTab)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Show Catalogs as Tab", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    if (onUpdateShowTagsAsTab != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.paddingSmall, vertical = 0.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            androidx.compose.material3.Checkbox(checked = !showTagsAsTab, onCheckedChange = { onUpdateShowTagsAsTab(!it) })
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Show Assigned Tags in Details View", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    ImageBackgroundDropdown(
                        currentValue = detailSettings.imageBackground,
                        onValueChange = { onUpdateDetailSettings(detailSettings.copy(imageBackground = it)) },
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = detailSettings.variantHeadingExpression ?: "",
                        onValueChange = {
                            onUpdateDetailSettings(
                                detailSettings.copy(
                                    variantHeadingExpression =
                                        it?.takeIf { s -> s.isNotBlank() },
                                ),
                            )
                        },
                        label = { Text("Variant Heading Template") },
                        placeholder = { Text("\${catalogCode} \${title}") },
                        trailingIcon = {
                            IconButton(onClick = { showHeadingFormulaEditor = true }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit Template")
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.paddingSmall, vertical = Dimens.paddingExtraSmall),
                    )

                    OutlinedTextField(
                        value = detailSettings.variantSubHeadingExpression ?: "",
                        onValueChange = {
                            onUpdateDetailSettings(
                                detailSettings.copy(
                                    variantSubHeadingExpression =
                                        it?.takeIf { s -> s.isNotBlank() },
                                ),
                            )
                        },
                        label = { Text("Variant Sub-heading Template") },
                        placeholder = { Text("\${Variant Note}") },
                        trailingIcon = {
                            IconButton(onClick = { showSubHeadingFormulaEditor = true }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit Template")
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.paddingSmall, vertical = Dimens.paddingExtraSmall),
                    )

                    if (showHeadingFormulaEditor) {
                        FormulaEditorDialog(
                            initialTemplate = detailSettings.variantHeadingExpression ?: "",
                            availableFields =
                                (baseSchema + effectiveAllFields).distinctBy { it.name.lowercase() }.filter {
                                    true && it.name !in listOf("major_variant", "minor_variant", "overprint", "variant")
                                }.map { it.name }.sortedBy { it.lowercase() },
                            onDismissRequest = { showHeadingFormulaEditor = false },
                            onSave = { newFormula ->
                                onUpdateDetailSettings(
                                    detailSettings.copy(variantHeadingExpression = newFormula.takeIf { it.isNotBlank() }),
                                )
                                showHeadingFormulaEditor = false
                            },
                            tokenFormatter = { "\${$it}" },
                        )
                    }

                    if (showSubHeadingFormulaEditor) {
                        FormulaEditorDialog(
                            initialTemplate = detailSettings.variantSubHeadingExpression ?: "",
                            availableFields =
                                (baseSchema + effectiveAllFields).distinctBy { it.name.lowercase() }.filter {
                                    true && it.name !in listOf("major_variant", "minor_variant", "overprint", "variant")
                                }.map { it.name }.sortedBy { it.lowercase() },
                            onDismissRequest = { showSubHeadingFormulaEditor = false },
                            onSave = { newFormula ->
                                onUpdateDetailSettings(
                                    detailSettings.copy(variantSubHeadingExpression = newFormula.takeIf { it.isNotBlank() }),
                                )
                                showSubHeadingFormulaEditor = false
                            },
                            tokenFormatter = { "\${$it}" },
                        )
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))

            LayoutElementsEditor(
                allFields = effectiveAllFields,
                layoutElements = layoutElements,
                onUpdateLayoutElements = { newLayout ->
                    layoutElements = newLayout
                    onUpdateDetailSettings(detailSettings.copy(layoutElements = newLayout))
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}
