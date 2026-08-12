import sys

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/ui/EditItemDialog.kt"
with open(file_path, "r") as f:
    content = f.read()

# Fix 1: Denomination Field (and other fixed fields if any) to use readOnly = isReadOnly, enabled = true, lock icon
# We will do this across the whole file.

# Replace AutocompleteTextField block
old_autocomplete_block = """                                                                modifier =
                                                                    Modifier.menuAnchor(
                                                                        type = androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryEditable,
                                                                    ).fillMaxWidth(),
                                                                enabled = !isReadOnly,
                                                                singleLine = !(rule?.wrap ?: false),"""

new_autocomplete_block = """                                                                modifier =
                                                                    if (isReadOnly) {
                                                                        Modifier.fillMaxWidth()
                                                                    } else {
                                                                        Modifier.menuAnchor(
                                                                            type = androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryEditable,
                                                                        ).fillMaxWidth()
                                                                    },
                                                                enabled = true,
                                                                readOnly = isReadOnly,
                                                                singleLine = !(rule?.wrap ?: false),"""
content = content.replace(old_autocomplete_block, new_autocomplete_block)

old_trailing_icon_auto = """                                                                trailingIcon = {
                                                                    ExposedDropdownMenuDefaults.TrailingIcon(
                                                                        expanded = expanded,
                                                                    )
                                                                },"""

new_trailing_icon_auto = """                                                                trailingIcon = {
                                                                    if (isReadOnly) {
                                                                        Icon(androidx.compose.material.icons.Icons.Outlined.Lock, contentDescription = "Read Only", modifier = Modifier.size(Dimens.iconSmall))
                                                                    } else {
                                                                        ExposedDropdownMenuDefaults.TrailingIcon(
                                                                            expanded = expanded,
                                                                        )
                                                                    }
                                                                },"""
content = content.replace(old_trailing_icon_auto, new_trailing_icon_auto)


# Replace OutlinedTextField block
old_textfield_block = """                                                            modifier = Modifier.weight(1f),
                                                            enabled = !isReadOnly && !isTagsField,"""

new_textfield_block = """                                                            modifier = Modifier.weight(1f),
                                                            enabled = !isTagsField,
                                                            readOnly = isReadOnly,
                                                            trailingIcon = {
                                                                if (isReadOnly) {
                                                                    Icon(androidx.compose.material.icons.Icons.Outlined.Lock, contentDescription = "Read Only", modifier = Modifier.size(Dimens.iconSmall))
                                                                }
                                                            },"""
content = content.replace(old_textfield_block, new_textfield_block)


# Replace Denomination block
old_denom_block = """                                                    modifier = Modifier.fillMaxWidth(),
                                                    enabled = false,
                                                )"""

new_denom_block = """                                                    modifier = Modifier.fillMaxWidth(),
                                                    enabled = true,
                                                    readOnly = isReadOnly,
                                                    trailingIcon = {
                                                        if (isReadOnly) {
                                                            Icon(androidx.compose.material.icons.Icons.Outlined.Lock, contentDescription = "Read Only", modifier = Modifier.size(Dimens.iconSmall))
                                                        }
                                                    },
                                                )"""
content = content.replace(old_denom_block, new_denom_block)

# Denomination Autocomplete support!
# The user wants Denomination to be editable.
# Wait! `denomText` is what is displayed, but if they change it, we need to save it!
# Right now, `onValueChange = {}` for Denomination!
# Let's see if we should map it back to `updatedDetails` or what?
# "items selected from the country_denomination table must be from the item's country only."
# Wait, `detailsList` is saved in `updatedDetails`. If we add `Denomination` to `detailsList`, it will save the text in the JSON `details` field!
# Is that what they want? Or do they want to save `denomination_id` in the `reference_item` table?
# That's impossible without changing `ReferenceItemDetailsScreen` `onSave`!

with open(file_path, "w") as f:
    f.write(content)
