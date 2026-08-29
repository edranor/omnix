with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt", "r") as f:
    lines = f.readlines()

out = []
skip = False
for line in lines:
    if 'TooltipBox(' in line and 'Text("Add Spacer")' in "".join(lines[lines.index(line):lines.index(line)+10]):
        skip = True
    elif 'var showAddSection by remember' in line:
        skip = True
    elif 'TooltipBox(' in line and 'Text("Add Image Gallery")' in "".join(lines[lines.index(line):lines.index(line)+10]):
        skip = True
    elif 'if (showAddSection) {' in line:
        skip = True
    
    if skip:
        if line.strip() == '}': # Simplistic, probably won't work well
            pass

# Since manual block deletion is tricky in python, let's just use line ranges
