import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/ui/CategoryEditor.kt", "r") as f:
    content = f.read()

content = content.replace("fun SchemaEditorWrapper(\n    initialSchema: String,\n    onClose: () -> Unit,", "fun SchemaEditorWrapper(\n    initialSchema: String,\n    categoryId: String,\n    onFetchOrphanKeys: (suspend (String) -> List<String>)? = null,\n    onClose: () -> Unit,")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/ui/CategoryEditor.kt", "w") as f:
    f.write(content)
