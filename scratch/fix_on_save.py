import sys

# 1. Fix EditItemDialog.kt
file_path_dialog = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/ui/EditItemDialog.kt"
with open(file_path_dialog, "r") as f:
    content_dialog = f.read()

old_save_call = """                                onSave(
                                    title,
                                    issueDate.takeIf { it.isNotBlank() },
                                    faceValue.takeIf { it.isNotBlank() },
                                    newDetails,
                                    catalogsList.toList(),
                                    majorVariantSourceId.takeIf { majorVariantSourceRef.isNotBlank() },
                                    majorVariantSourceRef.takeIf { it.isNotBlank() },
                                    minorVariantSourceId.takeIf { minorVariantSourceRef.isNotBlank() },
                                    minorVariantSourceRef.takeIf { it.isNotBlank() },
                                    overprintSourceId.takeIf { overprintSourceRef.isNotBlank() },
                                    overprintSourceRef.takeIf { it.isNotBlank() },
                                )"""

new_save_call = """                                onSave(
                                    title,
                                    issueDate.takeIf { it.isNotBlank() },
                                    faceValue.takeIf { it.isNotBlank() },
                                    denominationText.takeIf { it.isNotBlank() },
                                    newDetails,
                                    catalogsList.toList(),
                                    majorVariantSourceId.takeIf { majorVariantSourceRef.isNotBlank() },
                                    majorVariantSourceRef.takeIf { it.isNotBlank() },
                                    minorVariantSourceId.takeIf { minorVariantSourceRef.isNotBlank() },
                                    minorVariantSourceRef.takeIf { it.isNotBlank() },
                                    overprintSourceId.takeIf { overprintSourceRef.isNotBlank() },
                                    overprintSourceRef.takeIf { it.isNotBlank() },
                                )"""

content_dialog = content_dialog.replace(old_save_call, new_save_call)

with open(file_path_dialog, "w") as f:
    f.write(content_dialog)


# 2. Fix ReferenceItemDetailsScreen.kt
# The issue there is "No parameter with name 'denominationText' found."
# because we might have messed up `ReferenceItemDetailsScreen`'s call to `onSave`.
file_path_screen = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/ui/ReferenceItemDetailsScreen.kt"
with open(file_path_screen, "r") as f:
    content_screen = f.read()

old_on_save = """                onSave = {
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

# The compiler error was "No parameter with name 'denominationText' found."
# This means `ItemDetailsViewModel` might not have `denominationText` parameter!
# Ah! Did I not apply `update_vm.py` properly, or did I mess up the `ItemDetailsViewModel` method signature?
