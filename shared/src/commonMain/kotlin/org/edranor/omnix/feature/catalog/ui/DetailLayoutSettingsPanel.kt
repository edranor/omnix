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
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.table.DetailLayoutSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailLayoutSettingsPanel(
    allFields: List<FieldDefinition>,
    detailSettings: DetailLayoutSettings,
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

    LaunchedEffect(detailSettings) {
        if (detailSettings.layoutElements.isEmpty()) {
            val defaults =
                mutableListOf<org.edranor.omnix.ui.components.table.LayoutNode>(
                    org.edranor.omnix.ui.components.table.SectionNode(
                        id = org.edranor.omnix.core.utils.generateUuidString(),
                        name = "General Information",
                    ),
                )
            val visibleFields =
                allFields.filter {
                    it.type != "section" && it.type != "spacer" && it.visibility.in_details != -1 && !it.visibility.ignored
                }.sortedBy { it.visibility.in_details }

            defaults.addAll(
                visibleFields.map {
                    if (it.type == "image") {
                        org.edranor.omnix.ui.components.table.ImageNode(id = org.edranor.omnix.core.utils.generateUuidString())
                    } else {
                        org.edranor.omnix.ui.components.table.FieldNode(id = "dyn_${it.name}")
                    }
                },
            )

            layoutElements = defaults
            onUpdateDetailSettings(detailSettings.copy(layoutElements = defaults))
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
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Outlined.ChevronLeft,
                            contentDescription = "Collapse Panel",
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                TooltipIconButton(text = "Open Category Schema Editor", onClick = onOpenSchemaEditor) {
                    Icon(androidx.compose.material.icons.Icons.Outlined.Code, contentDescription = "Open Schema Editor")
                }
                TooltipIconButton(text = "Reset to Blueprint", onClick = onResetToBlueprint) {
                    Icon(androidx.compose.material.icons.Icons.Outlined.Refresh, contentDescription = "Reset to Blueprint")
                }
                TooltipIconButton(text = "Switch Sides", onClick = onToggleSide) {
                    Icon(androidx.compose.material.icons.Icons.Outlined.SwapHoriz, contentDescription = "Switch Sides")
                }
                if (!panelOnLeft) {
                    TooltipIconButton(text = "Collapse Panel", onClick = onClose) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Outlined.ChevronRight,
                            contentDescription = "Collapse Panel",
                        )
                    }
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
                            modifier =
                                Modifier.fillMaxWidth().padding(
                                    horizontal = Dimens.paddingSmall,
                                    vertical = Dimens.paddingExtraSmall,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Show Catalogs as Tab", style = MaterialTheme.typography.bodyMedium)
                            androidx.compose.material3.Switch(checked = showCatalogsAsTab, onCheckedChange = onUpdateShowCatalogsAsTab)
                        }
                    }
                    if (onUpdateShowTagsAsTab != null) {
                        Row(
                            modifier =
                                Modifier.fillMaxWidth().padding(
                                    horizontal = Dimens.paddingSmall,
                                    vertical = Dimens.paddingExtraSmall,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Show Assigned Tags in Details View", style = MaterialTheme.typography.bodyMedium)
                            androidx.compose.material3.Switch(checked = !showTagsAsTab, onCheckedChange = { onUpdateShowTagsAsTab(!it) })
                        }
                    }

                    OutlinedTextField(
                        value = detailSettings.variantHeadingExpression ?: "",
                        onValueChange = {
                            onUpdateDetailSettings(
                                detailSettings.copy(
                                    variantHeadingExpression =
                                        it.takeIf {
                                                s ->
                                            s.isNotBlank()
                                        },
                                ),
                            )
                        },
                        label = { Text("Variant Heading Template") },
                        placeholder = { Text("\${catalogCode} \${title}") },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.paddingSmall, vertical = Dimens.paddingExtraSmall),
                    )

                    OutlinedTextField(
                        value = detailSettings.variantSubHeadingExpression ?: "",
                        onValueChange = {
                            onUpdateDetailSettings(
                                detailSettings.copy(
                                    variantSubHeadingExpression =
                                        it.takeIf {
                                                s ->
                                            s.isNotBlank()
                                        },
                                ),
                            )
                        },
                        label = { Text("Variant Sub-heading Template") },
                        placeholder = { Text("\${Variant Note}") },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.paddingSmall, vertical = Dimens.paddingExtraSmall),
                    )

                    ImageBackgroundDropdown(
                        currentValue = detailSettings.imageBackground,
                        onValueChange = { onUpdateDetailSettings(detailSettings.copy(imageBackground = it)) },
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.paddingSmall, vertical = Dimens.paddingExtraSmall),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Show Variant Description", style = MaterialTheme.typography.bodyMedium)
                        androidx.compose.material3.Switch(
                            checked = detailSettings.showVariantDescription,
                            onCheckedChange = { onUpdateDetailSettings(detailSettings.copy(showVariantDescription = it)) },
                        )
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))

            LayoutElementsEditor(
                allFields = allFields,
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
