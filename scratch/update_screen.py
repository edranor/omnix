import sys

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/ui/ReferenceItemDetailsScreen.kt"
with open(file_path, "r") as f:
    content = f.read()

old_fun = """                onSave = {
                        title,
                        issueDate,
                        faceValue,
                        updatedDetails,
                        updatedCatalogs,
                        majorVariantSourceId,
                        majorVariantSourceRef,
                        minorVariantSourceId,
                        minorVariantSourceRef,
                        overprintSourceId,
                        overprintSourceRef,
                    ->
                    viewModel.updateItemDetails(
                        title = title,
                        issueDate = issueDate,
                        faceValue = faceValue,
                        updatedDetailsMap = updatedDetails,
                        majorVariantRootSourceId = majorVariantSourceId,"""

new_fun = """                onSave = {
                        title,
                        issueDate,
                        faceValue,
                        denominationText,
                        updatedDetails,
                        updatedCatalogs,
                        majorVariantSourceId,
                        majorVariantSourceRef,
                        minorVariantSourceId,
                        minorVariantSourceRef,
                        overprintSourceId,
                        overprintSourceRef,
                    ->
                    viewModel.updateItemDetails(
                        title = title,
                        issueDate = issueDate,
                        faceValue = faceValue,
                        denominationText = denominationText,
                        updatedDetailsMap = updatedDetails,
                        majorVariantRootSourceId = majorVariantSourceId,"""

content = content.replace(old_fun, new_fun)

with open(file_path, "w") as f:
    f.write(content)
