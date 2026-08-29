with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/EditLayoutSettingsPanel.kt", "r") as f:
    content = f.read()

content = content.replace("DetailLayoutSettingsPanel", "EditLayoutSettingsPanel")
content = content.replace("DetailLayoutSettings", "EditLayoutSettings")
content = content.replace("detailSettings", "editSettings")
content = content.replace("onUpdateDetailSettings", "onUpdateEditSettings")
content = content.replace("Details View Layout", "Editor Layout")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/EditLayoutSettingsPanel.kt", "w") as f:
    f.write(content)
