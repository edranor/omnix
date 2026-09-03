import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/ui/ReferenceDataScreen.kt", "r") as f:
    content = f.read()

if "onFetchOrphanKeys = vm::getOrphanKeys" not in content:
    content = content.replace("onClearError = vm::clearError,\n                        )", "onClearError = vm::clearError,\n                            onFetchOrphanKeys = vm::getOrphanKeys,\n                        )")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/ui/ReferenceDataScreen.kt", "w") as f:
    f.write(content)
