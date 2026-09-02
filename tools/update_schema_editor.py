import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt"
with open(filepath, "r") as f:
    content = f.read()

pattern = r'(\s*if\s*\(\s*field\.type\.equals\("image",\s*ignoreCase\s*=\s*true\)\s*\)\s*\{.*?\s*\}\s*)(?=\s*\}\s*// Properties row)'
new_content = re.sub(pattern, '\n                                            ', content, flags=re.DOTALL)

with open(filepath, "w") as f:
    f.write(new_content)
print("Updated SchemaEditorView.kt")
