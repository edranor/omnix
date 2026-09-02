import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt"
with open(filepath, "r") as f:
    lines = f.readlines()

with open(filepath, "w") as f:
    for idx, line in enumerate(lines):
        line_num = idx + 1
        if line_num == 166:
            line = line.replace("Are you sure", '" +\n "Are you sure')
        elif line_num == 351:
            line = line.replace("field = field.copy(label =", "field = field.copy(\nlabel =")
        elif line_num == 417:
            line = line.replace("field = field.copy(read_only", "field = field.copy(\nread_only")
        elif line_num == 440:
            line = line.replace("field = field.copy(required", "field = field.copy(\nrequired")
        elif line_num == 517:
            line = line.replace("field.type.equals", "\nfield.type.equals")
        f.write(line)

print("Wrapped 2!")
