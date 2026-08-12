import sys
import re

file_paths = [
    "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/referencedata/ui/SchemaEditorDialog.kt",
    "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/ui/ReferenceItemDetailsScreen.kt"
]

for file_path in file_paths:
    with open(file_path, "r") as f:
        lines = f.readlines()

    for i in range(len(lines)):
        line = lines[i]
        # Manual comment fix for line 71, 72 in SchemaEditorDialog
        if file_path.endswith("SchemaEditorDialog.kt") and ("// ignored by default" in line or "// used by imports" in line):
            lines[i] = line.replace("// ignored by default", "\n// ignored by default")
            lines[i] = lines[i].replace("// used by imports", "\n// used by imports")
            continue
            
        if len(line) > 135:
            # naive wrap
            idx = line.rfind(',', 0, 135)
            if idx != -1 and line[idx+1:].strip() != "":
                lines[i] = line[:idx+1] + "\n    " + line[idx+1:].lstrip()
            else:
                idx = line.rfind(' ', 0, 135)
                if idx != -1:
                    lines[i] = line[:idx] + "\n    " + line[idx+1:].lstrip()

    with open(file_path, "w") as f:
        f.writelines(lines)
