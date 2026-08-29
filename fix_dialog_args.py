with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt", "r") as f:
    content = f.read()

content = content.replace("                detailGeneralFields = detailGeneralFields,\n", "")
content = content.replace("                detailSpecificsFields = detailSpecificsFields,\n", "")
content = content.replace("                editVisibleFields = layoutState.editSettings.layoutElements,\n", "                editVisibleFields = layoutState.editSettings.layoutElements,\n")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt", "w") as f:
    f.write(content)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/EditItemDialog.kt", "r") as f:
    content2 = f.read()

content2 = content2.replace("    detailGeneralFields: List<String> = emptyList(),\n", "")
content2 = content2.replace("    detailSpecificsFields: List<String> = emptyList(),\n", "")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/EditItemDialog.kt", "w") as f:
    f.write(content2)

