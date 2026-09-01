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

    LaunchedEffect(detailSettings) {
        if (detailSettings.layoutElements.isEmpty()) {
            val defaults = mutableListOf<org.edranor.omnix.ui.components.table.LayoutNode>()
            val defaultSectionName = "General Information"
            val fieldsBySection = mutableMapOf<String, MutableList<org.edranor.omnix.feature.catalog.domain.FieldDefinition>>()
            val sectionNames = mutableListOf<String>()

            for (field in baseSchema) {
                if (field.type == "section") {
                    sectionNames.add(field.name)
                }

                if (field.type != "section" && field.type != "spacer" && field.scopes?.detail?.visible != false && !field.ignored) {
                    val sec = field.section?.takeIf { it.isNotBlank() } ?: defaultSectionName
                    fieldsBySection.getOrPut(sec) { mutableListOf() }.add(field)
                }
            }

            for (sec in fieldsBySection.keys) {
                // No longer sort
            }

            val orderedSections = mutableListOf<String>()
            sectionNames.forEach { if (it.lowercase() != defaultSectionName.lowercase()) orderedSections.add(it) }

            if (sectionNames.isNotEmpty() || !fieldsBySection[defaultSectionName].isNullOrEmpty()) {
                orderedSections.add(defaultSectionName)
            }

            val hasImages = orderedSections.any { it.equals("Images", ignoreCase = true) } || baseSchema.any { it.type == "image" }
            if (!hasImages) {
                if (orderedSections.isNotEmpty()) {
                    orderedSections.add(1, "Images")
                } else {
                    orderedSections.add("Images")
                }
            }

            for (sec in orderedSections) {
                val secFields = fieldsBySection[sec]
                if (secFields.isNullOrEmpty() && sec != "Images") continue

                defaults.add(
                    org.edranor.omnix.ui.components.table.SectionNode(
                        id = org.edranor.omnix.core.utils.generateUuidString(),
                        name = sec,
                    ),
                )

                if (sec == "Images" && !hasImages) {
                    defaults.add(
                        org.edranor.omnix.ui.components.table.ImageNode(
                            id = org.edranor.omnix.core.utils.generateUuidString(),
                            width = "full",
                        ),
                    )
                }

                secFields?.forEach { field ->
                    val w = field.scopes?.detail?.width?.takeIf { it.isNotBlank() }
                    if (field.type == "image") {
                        defaults.add(
                            org.edranor.omnix.ui.components.table.ImageNode(
                                id = org.edranor.omnix.core.utils.generateUuidString(),
                                width = w ?: "small",
                                alignment = field.scopes?.detail?.alignment?.takeIf { it.isNotBlank() } ?: "center",
                            ),
                        )
                    } else {
                        defaults.add(
                            org.edranor.omnix.ui.components.table.FieldNode(
                                id = "dyn_${field.name}",
                                width = w ?: "medium",
                                alignment = field.scopes?.detail?.alignment?.takeIf { it.isNotBlank() } ?: "left",
                                wrap = field.scopes?.detail?.wrap ?: false,
                            ),
                        )
                    }
                }
            }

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

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.paddingSmall, vertical = 0.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        androidx.compose.material3.Checkbox(
                            checked = detailSettings.showVariantDescription,
                            onCheckedChange = { onUpdateDetailSettings(detailSettings.copy(showVariantDescription = it)) },
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val variantLabel =
                            org.edranor.omnix.ui.components.table.TableColumn.availableStaticColumns.find {
                                it.internalName == "variant"
                            }?.title ?: "Variant"
                        Text("Show $variantLabel", style = MaterialTheme.typography.bodyMedium)
                    }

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
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.paddingSmall, vertical = Dimens.paddingExtraSmall),
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    ImageBackgroundDropdown(
                        currentValue = detailSettings.imageBackground,
                        onValueChange = { onUpdateDetailSettings(detailSettings.copy(imageBackground = it)) },
                    )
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
