import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt"
with open(filepath, "r") as f:
    lines = f.readlines()

with open(filepath, "w") as f:
    for line in lines:
        if len(line) > 130:
            # Try to break on some obvious boundaries
            line = line.replace("val defaultCategory = ", "val defaultCategory =\n")
            line = line.replace("val isReservedField = ", "val isReservedField =\n")
            line = line.replace("val builtInProperties = ", "val builtInProperties =\n")
            line = line.replace("contentPadding = PaddingValues(start = ", "contentPadding = PaddingValues(\nstart = ")
            line = line.replace("modifier = Modifier.padding", "modifier = Modifier\n.padding")
        f.write(line)

print("Wrapped!")
