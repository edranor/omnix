import os
import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt"
with open(filepath, "r") as f:
    content = f.read()

content = content.replace('"country" -> item.displayCountry', '"country" -> item.displayCountry')
content = content.replace('"title" -> item.title', '"title" -> item.title')
content = content.replace('"issued", "issue_year" -> item.issueDate', '"issue date", "issue year" -> item.issueDate')
content = content.replace('"face_value" -> item.displayFaceValue', '"face value" -> item.displayFaceValue')
content = content.replace('"denomination" -> item.displayDenominationName', '"denomination" -> item.displayDenominationName')
content = content.replace('"publisher" -> item.defaultCatalogFullName ?: item.defaultCatalogName', '"publisher" -> item.defaultCatalogFullName ?: item.defaultCatalogName')
content = content.replace('"source_ref" -> item.sourceRef', '"source id" -> item.sourceRef')

with open(filepath, "w") as f:
    f.write(content)
print("Updated ReferenceItemDetailsScreen.kt")
