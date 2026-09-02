filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectImporter.kt"
with open(filepath, "r") as f:
    content = f.read()

content = content.replace(
    '"title" to name',
    '"Title" to name'
)
content = content.replace(
    '"issued" to issuedOn',
    '"Issue Date" to issuedOn'
)
content = content.replace(
    '"face_value" to (formattedFaceValue ?: "")',
    '"Face Value" to (formattedFaceValue ?: "")'
)
content = content.replace(
    '"source_ref" to (colnectId ?: "")',
    '"Source ID" to (colnectId ?: "")'
)
content = content.replace(
    '"data_source" to "Colnect"',
    '"Data Source" to "Colnect"'
)
content = content.replace(
    '"data_source_code" to "colnect"',
    '"Data Source Code" to "colnect"'
)
with open(filepath, "w") as f:
    f.write(content)
print("Updated ColnectImporter.kt")
