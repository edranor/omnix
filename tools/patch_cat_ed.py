import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/ui/CategoryEditor.kt", "r") as f:
    content = f.read()

if "onFetchOrphanKeys:" not in content:
    content = content.replace("onClearError: () -> Unit,", "onClearError: () -> Unit,\n    onFetchOrphanKeys: (suspend (String) -> List<String>)? = null,")

if "onFetchOrphanKeys = onFetchOrphanKeys" not in content:
    content = content.replace("initialSchema = cat.schemaDefinition,", "initialSchema = cat.schemaDefinition,\n                    categoryId = cat.id,\n                    onFetchOrphanKeys = onFetchOrphanKeys,")

if "fun SchemaEditorWrapper(" in content and "categoryId: String" not in content:
    content = content.replace("fun SchemaEditorWrapper(\n    initialSchema: String,", "fun SchemaEditorWrapper(\n    initialSchema: String,\n    categoryId: String,\n    onFetchOrphanKeys: (suspend (String) -> List<String>)? = null,")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/ui/CategoryEditor.kt", "w") as f:
    f.write(content)
