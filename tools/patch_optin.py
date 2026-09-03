import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/ui/ImportOverridesEditor.kt", "r") as f:
    content = f.read()

content = content.replace("@Composable\nfun ImportOverridesEditor(", "@OptIn(ExperimentalMaterial3Api::class)\n@Composable\nfun ImportOverridesEditor(")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/ui/ImportOverridesEditor.kt", "w") as f:
    f.write(content)
