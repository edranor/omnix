with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/EditItemDialog.kt", "r") as f:
    content = f.read()

content = content.replace("remember(detailGeneralFields, detailSpecificsFields)", "remember()")
with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/EditItemDialog.kt", "w") as f:
    f.write(content)

