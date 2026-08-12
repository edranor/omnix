import sys

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/ui/EditItemDialog.kt"
with open(file_path, "r") as f:
    content = f.read()

# Fix 1: AutocompleteTextField
old_auto = """                                                            modifier =
                                                                Modifier.menuAnchor(
                                                                    type = androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryEditable,
                                                                ).fillMaxWidth(),
                                                            enabled = !isReadOnly,"""

new_auto = """                                                            modifier =
                                                                if (isReadOnly) {
                                                                    Modifier.fillMaxWidth()
                                                                } else {
                                                                    Modifier.menuAnchor(
                                                                        type = androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryEditable,
                                                                    ).fillMaxWidth()
                                                                },
                                                            enabled = true,
                                                            readOnly = isReadOnly,
                                                            trailingIcon = {
                                                                if (isReadOnly) {
                                                                    Icon(androidx.compose.material.icons.Icons.Outlined.Lock, contentDescription = "Read Only", modifier = Modifier.size(org.edranor.timbrix.core.ui.Dimens.iconSmall))
                                                                } else {
                                                                    ExposedDropdownMenuDefaults.TrailingIcon(
                                                                        expanded = expanded,
                                                                    )
                                                                }
                                                            },"""
content = content.replace(old_auto, new_auto)

# Also remove the TrailingIcon that is already there in AutocompleteTextField
old_trailing = """                                                            isError = isError,
                                                            supportingText = { errorMsg?.let { Text(it) } },
                                                        )"""
# We don't want to replace this. Wait, there was a trailingIcon already? 
# I checked before and it didn't have one in my grep output? Wait! Let's grep it.
