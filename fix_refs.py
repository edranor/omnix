with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt", "r") as f:
    content = f.read()

content = content.replace("val detailGeneralFields = layoutState.detailSettings.generalFields", "// removed generalFields")
content = content.replace("val detailSpecificsFields = layoutState.detailSettings.specificsFields", "// removed specificsFields")
content = content.replace("val detailHiddenFields = layoutState.detailSettings.hiddenFields", "// removed hiddenFields")
content = content.replace("editSettings.visibleFields", "editSettings.layoutElements")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt", "w") as f:
    f.write(content)

