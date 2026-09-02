import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/DetailLayoutSettingsPanel.kt"
with open(filepath, "r") as f:
    content = f.read()

# Change the text for Show Variant
content = content.replace('Text("Show $variantLabel", style = MaterialTheme.typography.bodyMedium)', 'Text("Show Description in Variant Tab", style = MaterialTheme.typography.bodyMedium)')

# Introduce state variables for FormulaEditorDialog
state_vars = """
    var showHeadingFormulaEditor by remember { mutableStateOf(false) }
    var showSubHeadingFormulaEditor by remember { mutableStateOf(false) }
"""
content = content.replace('var layoutElements by remember(detailSettings) { mutableStateOf(detailSettings.layoutElements) }', 'var layoutElements by remember(detailSettings) { mutableStateOf(detailSettings.layoutElements) }\n' + state_vars)

# Move ImageBackgroundDropdown
old_layout_block = """                        Text("Show Description in Variant Tab", style = MaterialTheme.typography.bodyMedium)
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
                    )"""

new_layout_block = """                        Text("Show Description in Variant Tab", style = MaterialTheme.typography.bodyMedium)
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
                        placeholder = { Text("\\${catalogCode} \\${title}") },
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
                        placeholder = { Text("\\${Variant Note}") },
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
                            availableFields = allFields.map { it.name },
                            onDismissRequest = { showHeadingFormulaEditor = false },
                            onSave = { newFormula ->
                                onUpdateDetailSettings(detailSettings.copy(variantHeadingExpression = newFormula.takeIf { it.isNotBlank() }))
                                showHeadingFormulaEditor = false
                            },
                        )
                    }

                    if (showSubHeadingFormulaEditor) {
                        FormulaEditorDialog(
                            initialTemplate = detailSettings.variantSubHeadingExpression ?: "",
                            availableFields = allFields.map { it.name },
                            onDismissRequest = { showSubHeadingFormulaEditor = false },
                            onSave = { newFormula ->
                                onUpdateDetailSettings(detailSettings.copy(variantSubHeadingExpression = newFormula.takeIf { it.isNotBlank() }))
                                showSubHeadingFormulaEditor = false
                            },
                        )
                    }"""

content = content.replace(old_layout_block, new_layout_block)
with open(filepath, "w") as f:
    f.write(content)
print("Updated DetailLayoutSettingsPanel.kt")
