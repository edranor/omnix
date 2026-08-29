with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/EditItemDialog.kt", "r") as f:
    content = f.read()

content = content.replace("detailGeneralFields = detailGeneralFields", "// detailGeneralFields")
content = content.replace("detailSpecificsFields = detailSpecificsFields", "// detailSpecificsFields")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/EditItemDialog.kt", "w") as f:
    f.write(content)

