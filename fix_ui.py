import re

# 1. Fix SchemaEditorView.kt

with open('shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt', 'r') as f:
    content = f.read()

# Replace the OutlinedButton text block
# Search for `OutlinedButton(\s*onClick = \{ widthExpanded = true \},\s*contentPadding = .*?\s*.*?\) \{\s*Text\(field\.visibility\.editor_width.*?\)\s*\}`
button_match = re.search(r'(OutlinedButton\(\s*onClick = \{ widthExpanded = true \},\s*contentPadding = .*?\)\s*\{\s*)(Text\(field\.visibility\.editor_width\..*?\))(\s*\})', content, re.DOTALL)
if button_match:
    new_button_body = """val w = field.visibility.editor_width.lowercase()
                                                val label = when (w) {
                                                    "tiny", "x-small" -> "X-Small (¼)"
                                                    "small" -> "Small (⅓)"
                                                    "medium" -> "Medium (½)"
                                                    "large" -> "Large (⅔)"
                                                    "x-large" -> "X-Large (¾)"
                                                    else -> "Full"
                                                }
                                                Text(label)"""
    new_button_str = button_match.group(1) + new_button_body + button_match.group(3)
    content = content.replace(button_match.group(0), new_button_str)
else:
    print("Failed to find button in SchemaEditorView")


# Replace the DropdownMenu
dropdown_match = re.search(r'listOf\(.*?\.forEach \{ w ->\s*val label =.*?when \(w\) \{.*?\}\s*DropdownMenuItem', content, re.DOTALL)
if dropdown_match:
    new_dropdown_str = """listOf("x-small", "small", "medium", "large", "x-large", "full").forEach { w ->
                                                    val label = when (w) {
                                                        "x-small" -> "X-Small (¼)"
                                                        "small" -> "Small (⅓)"
                                                        "medium" -> "Medium (½)"
                                                        "large" -> "Large (⅔)"
                                                        "x-large" -> "X-Large (¾)"
                                                        else -> "Full"
                                                    }
                                                    DropdownMenuItem"""
    content = content.replace(dropdown_match.group(0), new_dropdown_str)
else:
    # Maybe the first script failed entirely, let's search for the original dropdown list
    dropdown_match2 = re.search(r'listOf\("tiny".*?\.forEach \{ w ->\s*DropdownMenuItem\(\s*text = \{ Text\(w\.replaceFirstChar \{ it\.uppercase\(\) \}\) \},', content, re.DOTALL)
    if dropdown_match2:
        new_dropdown_str = """listOf("x-small", "small", "medium", "large", "x-large", "full").forEach { w ->
                                                    val label = when (w) {
                                                        "x-small" -> "X-Small (¼)"
                                                        "small" -> "Small (⅓)"
                                                        "medium" -> "Medium (½)"
                                                        "large" -> "Large (⅔)"
                                                        "x-large" -> "X-Large (¾)"
                                                        else -> "Full"
                                                    }
                                                    DropdownMenuItem(
                                                        text = { Text(label) },"""
        content = content.replace(dropdown_match2.group(0), new_dropdown_str)
    else:
        print("Failed to find dropdown in SchemaEditorView")

with open('shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt', 'w') as f:
    f.write(content)
    
    
# 2. Fix SchemaEditorDialog.kt
with open('shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/ui/SchemaEditorDialog.kt', 'r') as f:
    content = f.read()
    
# In SchemaEditorDialog, the button is an OutlinedTextField.
# Let's see what is actually there!
