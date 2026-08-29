import re

def clean_schema_editor(filepath):
    with open(filepath, "r") as f:
        content = f.read()

    # Remove "+Spacer" block
    spacer_pattern = re.compile(r'TooltipBox\([^)]+TooltipAnchorPosition\.Above,\s*\)[^}]+\{\s*PlainTooltip\s*\{\s*Text\("Add Spacer"\)\s*\}\s*\},[^}]+\{\s*Button\(\s*onClick\s*=\s*\{[^}]+\}\s*\)\s*\{\s*Text\("\+Spacer"\)\s*\}\s*\}', re.DOTALL)
    content = spacer_pattern.sub('', content)

    # Remove "+Section" block
    section_pattern = re.compile(r'var showAddSection by remember \{ mutableStateOf\(false\) \}.*?Text\("\+Section"\)\s*\}\s*\}', re.DOTALL)
    content = section_pattern.sub('', content)

    # Remove "+Image" block
    image_pattern = re.compile(r'TooltipBox\([^)]+TooltipAnchorPosition\.Above,\s*\)[^}]+\{\s*PlainTooltip\s*\{\s*Text\("Add Image Gallery"\)\s*\}\s*\},[^}]+\{\s*Button\(\s*onClick\s*=\s*\{[^}]+\}\s*\)\s*\{\s*Text\("\+Image"\)\s*\}\s*\}', re.DOTALL)
    content = image_pattern.sub('', content)
    
    # Remove the dialog for "+Section"
    dialog_pattern = re.compile(r'if \(showAddSection\)\s*\{.*?showAddSection = false \}\s*\}\s*\)', re.DOTALL)
    content = dialog_pattern.sub('', content)
    
    with open(filepath, "w") as f:
        f.write(content)

clean_schema_editor("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt")
