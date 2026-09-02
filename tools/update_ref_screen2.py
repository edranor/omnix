import os
import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt"
with open(filepath, "r") as f:
    content = f.read()

content = content.replace(
    '"issue date", "issue year" -> item.issueDate',
    '"issue date" -> item.issueDate\n                    "issue year" -> item.issueYear?.toString() ?: ""'
)

with open(filepath, "w") as f:
    f.write(content)
print("Updated ReferenceItemDetailsScreen.kt")
