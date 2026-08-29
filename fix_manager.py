with open("shared/src/commonMain/kotlin/org/edranor/omnix/ui/components/table/LayoutSettingsManager.kt", "r") as f:
    content = f.read()

# Replace any lingering visibleFields with layoutElements
content = content.replace("visibleFields.map { fieldId ->", "layoutElements.map { fieldId ->")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/ui/components/table/LayoutSettingsManager.kt", "w") as f:
    f.write(content)
