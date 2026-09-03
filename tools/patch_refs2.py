import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/ui/ReferenceDataScreen.kt", "r") as f:
    content = f.read()

# find CategoryEditor call and replace its onClearError
pattern = r'(CategoryEditor\(\s*categories = categories,.*?onClearError = vm::clearError,)'
content = re.sub(pattern, r'\1\n                            onFetchOrphanKeys = vm::getOrphanKeys,', content, flags=re.DOTALL)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/ui/ReferenceDataScreen.kt", "w") as f:
    f.write(content)
