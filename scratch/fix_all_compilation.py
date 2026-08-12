import sys

# Fix ReferenceItemsRepository
file_path_repo = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/data/ReferenceItemsRepository.kt"
with open(file_path_repo, "r") as f:
    content_repo = f.read()

# Fix 1: datetime unresolved in ReferenceItemsRepository
content_repo = content_repo.replace(
    'val newId = "denom_" + kotlinx.datetime.Clock.System.now().toEpochMilliseconds()',
    'val newId = "denom_" + org.edranor.timbrix.core.utils.generateUuidString()'
)

# Fix 2: missing denomination_id in the second updateReferenceItem call
old_update_call = """                            queries.updateReferenceItem(
                                title = item.title,
                                issue_year = item.issue_year,
                                issue_date = item.issue_date,
                                issue_date_num = item.issue_date_num,
                                face_value = item.face_value,
                                details = newDetails.toString(),
                                major_variant_root_source_id = item.major_variant_root_source_id,
                                major_variant_root_source_ref = item.major_variant_root_source_ref,
                                minor_variant_root_source_id = item.minor_variant_root_source_id,
                                minor_variant_root_source_ref = item.minor_variant_root_source_ref,
                                overprint_root_source_id = item.overprint_root_source_id,
                                overprint_root_source_ref = item.overprint_root_source_ref,
                                id = item.id,
                            )"""

new_update_call = """                            queries.updateReferenceItem(
                                title = item.title,
                                issue_year = item.issue_year,
                                issue_date = item.issue_date,
                                issue_date_num = item.issue_date_num,
                                face_value = item.face_value,
                                denomination_id = item.denomination_id,
                                details = newDetails.toString(),
                                major_variant_root_source_id = item.major_variant_root_source_id,
                                major_variant_root_source_ref = item.major_variant_root_source_ref,
                                minor_variant_root_source_id = item.minor_variant_root_source_id,
                                minor_variant_root_source_ref = item.minor_variant_root_source_ref,
                                overprint_root_source_id = item.overprint_root_source_id,
                                overprint_root_source_ref = item.overprint_root_source_ref,
                                id = item.id,
                            )"""
content_repo = content_repo.replace(old_update_call, new_update_call)

with open(file_path_repo, "w") as f:
    f.write(content_repo)


# Fix ItemDetailsViewModel.kt
file_path_vm = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/presentation/ItemDetailsViewModel.kt"
with open(file_path_vm, "r") as f:
    content_vm = f.read()

# Fix `DatabaseHelper` and `datetime` and type parameter unresolved
# Wait, I already moved `getOrCreateDenominationId` into ReferenceItemsRepository!
# So in `ItemDetailsViewModel.kt`, I shouldn't have `DatabaseHelper` or `datetime` there anymore.
# Let's verify what `updateItemDetails` has in `ItemDetailsViewModel`.
# The compiler said: `ItemDetailsViewModel.kt:236:34 Unresolved reference 'denominationText'.`
# And: `EditItemDialog.kt:389:37 Argument type mismatch...`
# Ah! `EditItemDialog.kt` argument order!
# The `onSave` signature in `EditItemDialog.kt` changed:
#   faceValue: String?,
#   denominationText: String?,
#   updatedDetails: Map<String, String>,
# But where is it called? In `EditItemDialog.kt`, inside the `attemptSave` lambda!
# Let's fix EditItemDialog.kt.

file_path_dialog = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/ui/EditItemDialog.kt"
with open(file_path_dialog, "r") as f:
    content_dialog = f.read()

# Let's fix the argument mismatch. 
# `ReferenceItemDetailsScreen.kt` call to `EditItemDialog` might not pass `onSave` correctly.
# Oh! In `ReferenceItemDetailsScreen.kt`, `onSave = { title, issueDate, faceValue, updatedDetails, updatedCatalogs, ... ->`
# I changed the parameter name in `ReferenceItemDetailsScreen` to `denominationText`, but the signature of `onSave` in `EditItemDialog` expects `denominationText: String?`.
# Let's look at `EditItemDialog.kt` signature.
# And `attemptSave` call.
