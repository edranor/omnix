import sys
import re

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/referencedata/ui/SchemaEditorDialog.kt"
with open(file_path, "r") as f:
    content = f.read()

# Fix 1: Add LazyRow import
if "import androidx.compose.foundation.lazy.LazyRow" not in content:
    content = content.replace(
        "import androidx.compose.foundation.lazy.LazyColumn",
        "import androidx.compose.foundation.lazy.LazyColumn\nimport androidx.compose.foundation.lazy.LazyRow"
    )

if "import androidx.compose.foundation.lazy.items" not in content:
    content = content.replace(
        "import androidx.compose.foundation.lazy.LazyColumn",
        "import androidx.compose.foundation.lazy.LazyColumn\nimport androidx.compose.foundation.lazy.items"
    )

# Fix 2: Change items(sectionFields.size) to items(sectionFields)
old_items = "items(sectionFields.size, key = { sectionFields[it].id }) { i ->\n                                                    val sectionField = sectionFields[i]"
new_items = "items(sectionFields, key = { it.id }) { sectionField ->"
content = content.replace(old_items, new_items)

# Fix 3: Fix ReorderableItem
# Actually this might just work once LazyRow and items are resolved.
# Let's ensure sh.calvin.reorderable.ReorderableItem is available. It is, it's used elsewhere.

# Fix 4: Fix IconButtonWithTooltip
old_icon_btn = """                                                                IconButtonWithTooltip(
                                                                    onClick = {
                                                                        val newFields = fields.toMutableList()
                                                                        newFields.removeAt(indexInFields)
                                                                        fields = newFields
                                                                    },
                                                                    icon = Icons.Default.Close,
                                                                    tooltip = "Delete Section",
                                                                    contentDescription = "Delete Section",
                                                                    modifier = Modifier.size(16.dp)
                                                                )"""

new_icon_btn = """                                                                IconButtonWithTooltip(
                                                                    onClick = {
                                                                        val newFields = fields.toMutableList()
                                                                        newFields.removeAt(indexInFields)
                                                                        fields = newFields
                                                                    },
                                                                    icon = Icons.Default.Close,
                                                                    contentDescription = "Delete Section",
                                                                    modifier = Modifier.size(16.dp)
                                                                )"""
content = content.replace(old_icon_btn, new_icon_btn)

# Fix 5: Add import for draggableHandle
if "import sh.calvin.reorderable.ReorderableItem" not in content:
    content = content.replace(
        "import sh.calvin.reorderable.rememberReorderableLazyListState",
        "import sh.calvin.reorderable.rememberReorderableLazyListState\nimport sh.calvin.reorderable.ReorderableItem"
    )

with open(file_path, "w") as f:
    f.write(content)
