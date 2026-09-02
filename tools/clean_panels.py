import re

def clean_panel(filepath, var_name):
    with open(filepath, "r") as f:
        content = f.read()

    # Find LaunchedEffect
    pattern = r"LaunchedEffect\(" + var_name + r"\) \{.*?\n    \}\n"
    content = re.sub(pattern, "", content, flags=re.DOTALL)

    with open(filepath, "w") as f:
        f.write(content)

clean_panel("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/DetailLayoutSettingsPanel.kt", "detailSettings")
clean_panel("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/EditLayoutSettingsPanel.kt", "editSettings")

print("Cleaned panels!")
