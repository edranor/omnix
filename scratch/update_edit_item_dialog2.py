import sys

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/ui/EditItemDialog.kt"
with open(file_path, "r") as f:
    content = f.read()

# Fix the signature of EditItemDialog
old_sig = """        title: String,
        issueDate: String?,
        faceValue: String?,
        updatedDetails: Map<String, String>,
        updatedCatalogs: List<org.edranor.timbrix.feature.catalog.domain.CatalogReference>,
        majorVariantSourceId: String?,
        majorVariantSourceRef: String?,
        minorVariantSourceId: String?,
        minorVariantSourceRef: String?,
        overprintSourceId: String?,
        overprintSourceRef: String?,"""

new_sig = """        title: String,
        issueDate: String?,
        faceValue: String?,
        denominationText: String?,
        updatedDetails: Map<String, String>,
        updatedCatalogs: List<org.edranor.timbrix.feature.catalog.domain.CatalogReference>,
        majorVariantSourceId: String?,
        majorVariantSourceRef: String?,
        minorVariantSourceId: String?,
        minorVariantSourceRef: String?,
        overprintSourceId: String?,
        overprintSourceRef: String?,"""

content = content.replace(old_sig, new_sig)


# Add mutableState for denominationText
old_faceval = """    var faceValue by remember { mutableStateOf(item.faceValue ?: "") }
    val userAddedKeys ="""

new_faceval = """    var faceValue by remember { mutableStateOf(item.faceValue ?: "") }
    var denominationText by remember {
        mutableStateOf(
            if (!item.denominationName.isNullOrBlank()) {
                item.denominationName!!
            } else if (!item.denominationSymbol.isNullOrBlank()) {
                item.denominationSymbol!!
            } else {
                ""
            }
        )
    }
    val userAddedKeys ="""

content = content.replace(old_faceval, new_faceval)


# Fix the onSave call inside attemptSave
old_save = """                        title = title,
                        issueDate = issueDate,
                        faceValue = faceValue,
                        updatedDetails = finalDetails,
                        updatedCatalogs = catalogsList,
                        majorVariantSourceId = majorVariantSourceId,
                        majorVariantSourceRef = majorVariantSourceRef,"""

new_save = """                        title = title,
                        issueDate = issueDate,
                        faceValue = faceValue,
                        denominationText = denominationText,
                        updatedDetails = finalDetails,
                        updatedCatalogs = catalogsList,
                        majorVariantSourceId = majorVariantSourceId,
                        majorVariantSourceRef = majorVariantSourceRef,"""

content = content.replace(old_save, new_save)


# Fix the Denomination UI component to use AutocompleteTextField if it's autocomplete enabled
old_denom_ui = """                                            org.edranor.timbrix.feature.catalog.domain.FixedFields.DENOMINATION -> {
                                                val denomName = item.denominationName ?: ""
                                                val denomSymbol = item.denominationSymbol ?: ""
                                                val denomText =
                                                    if (denomName.isNotBlank()) {
                                                        denomName
                                                    } else if (denomSymbol.isNotBlank()) {
                                                        denomSymbol
                                                    } else {
                                                        ""
                                                    }
                                                OutlinedTextField(
                                                    value = denomText,
                                                    onValueChange = {},
                                                    label = { Text("Denomination") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    enabled = true,
                                                    readOnly = isReadOnly,
                                                    trailingIcon = {
                                                        if (isReadOnly) {
                                                            Icon(androidx.compose.material.icons.Icons.Outlined.Lock, contentDescription = "Read Only", modifier = Modifier.size(Dimens.iconSmall))
                                                        }
                                                    },
                                                )
                                            }"""

new_denom_ui = """                                            org.edranor.timbrix.feature.catalog.domain.FixedFields.DENOMINATION -> {
                                                if (ruleForRemovable?.autocomplete == true && !isReadOnly) {
                                                    var expanded by remember { mutableStateOf(false) }
                                                    val lookupKey = org.edranor.timbrix.feature.catalog.domain.FixedFields.DENOMINATION
                                                    val allOptions = autocompleteValues[lookupKey] ?: emptyList()
                                                    val suggestions = allOptions.filter { it.contains(denominationText, ignoreCase = true) }
                                                    ExposedDropdownMenuBox(
                                                        expanded = expanded,
                                                        onExpandedChange = { expanded = !expanded },
                                                    ) {
                                                        OutlinedTextField(
                                                            value = denominationText,
                                                            onValueChange = { newValue ->
                                                                denominationText = newValue
                                                                expanded = true
                                                            },
                                                            label = { Text("Denomination") },
                                                            modifier = Modifier.menuAnchor(
                                                                type = androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryEditable,
                                                            ).fillMaxWidth(),
                                                            trailingIcon = {
                                                                ExposedDropdownMenuDefaults.TrailingIcon(
                                                                    expanded = expanded,
                                                                )
                                                            },
                                                            singleLine = true,
                                                        )
                                                        ExposedDropdownMenu(
                                                            expanded = expanded,
                                                            onDismissRequest = { expanded = false },
                                                        ) {
                                                            if (suggestions.isEmpty()) {
                                                                DropdownMenuItem(
                                                                    text = { Text("No suggestions", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                                                    onClick = {},
                                                                    enabled = false,
                                                                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                                                                )
                                                            } else {
                                                                suggestions.forEach { selectionOption ->
                                                                    DropdownMenuItem(
                                                                        text = { Text(selectionOption) },
                                                                        onClick = {
                                                                            denominationText = selectionOption
                                                                            expanded = false
                                                                        },
                                                                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                } else {
                                                    OutlinedTextField(
                                                        value = denominationText,
                                                        onValueChange = { denominationText = it },
                                                        label = { Text("Denomination") },
                                                        modifier = Modifier.fillMaxWidth(),
                                                        enabled = true,
                                                        readOnly = isReadOnly,
                                                        singleLine = true,
                                                        trailingIcon = {
                                                            if (isReadOnly) {
                                                                Icon(androidx.compose.material.icons.Icons.Outlined.Lock, contentDescription = "Read Only", modifier = Modifier.size(Dimens.iconSmall))
                                                            }
                                                        },
                                                    )
                                                }
                                            }"""

content = content.replace(old_denom_ui, new_denom_ui)


with open(file_path, "w") as f:
    f.write(content)
