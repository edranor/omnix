import sys

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/ui/EditItemDialog.kt"
with open(file_path, "r") as f:
    content = f.read()

old_denom_block = """                                                    var expanded by remember { mutableStateOf(false) }
                                                    val lookupKey = org.edranor.timbrix.feature.catalog.domain.FixedFields.DENOMINATION
                                                    val allOptions = autocompleteValues[lookupKey] ?: emptyList()
                                                    val suggestions = allOptions.filter { it.contains(denominationText ?: "", ignoreCase = true) }
                                                    ExposedDropdownMenuBox(
                                                        expanded = expanded,
                                                        onExpandedChange = { expanded = !expanded },
                                                    ) {
                                                        OutlinedTextField(
                                                            value = denominationText ?: "",
                                                            onValueChange = { newValue ->
                                                                onDenominationTextChange(newValue)
                                                                expanded = true
                                                            },"""

new_denom_block = """                                                    var expanded by remember { mutableStateOf(false) }
                                                    var isTyping by remember { mutableStateOf(false) }
                                                    val lookupKey = org.edranor.timbrix.feature.catalog.domain.FixedFields.DENOMINATION
                                                    val allOptions = autocompleteValues[lookupKey] ?: emptyList()
                                                    val suggestions =
                                                        if (isTyping && !denominationText.isNullOrBlank()) {
                                                            allOptions.filter { it.contains(denominationText ?: "", ignoreCase = true) }
                                                        } else {
                                                            allOptions
                                                        }
                                                    ExposedDropdownMenuBox(
                                                        expanded = expanded,
                                                        onExpandedChange = { 
                                                            expanded = it
                                                            if (!it) isTyping = false 
                                                        },
                                                    ) {
                                                        OutlinedTextField(
                                                            value = denominationText ?: "",
                                                            onValueChange = { newValue ->
                                                                onDenominationTextChange(newValue)
                                                                isTyping = true
                                                                expanded = true
                                                            },"""

content = content.replace(old_denom_block, new_denom_block)

old_denom_select = """                                                                            onDenominationTextChange(selectionOption)
                                                                            expanded = false
                                                                        },"""

new_denom_select = """                                                                            onDenominationTextChange(selectionOption)
                                                                            isTyping = false
                                                                            expanded = false
                                                                        },"""

content = content.replace(old_denom_select, new_denom_select)

with open(file_path, "w") as f:
    f.write(content)
