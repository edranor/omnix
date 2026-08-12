import sys

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/data/ReferenceItemsRepository.kt"
with open(file_path, "r") as f:
    content = f.read()

old_update = """    suspend fun updateReferenceItem(
        id: String,
        title: String,
        issueYear: Long?,
        issueDate: String?,
        issueDateNum: Long?,
        faceValue: String?,
        detailsJson: String,
        majorVariantRootSourceId: String? = null,
        majorVariantRootSourceRef: String? = null,
        minorVariantRootSourceId: String? = null,
        minorVariantRootSourceRef: String? = null,
        overprintRootSourceId: String? = null,
        overprintRootSourceRef: String? = null,
        catalogs: List<org.edranor.timbrix.feature.catalog.domain.CatalogReference>? = null,
    ) {
        withContext(Dispatchers.Default) {
            queries.transaction {
                queries.updateReferenceItem(
                    title = title,
                    issue_year = issueYear,
                    issue_date = issueDate,
                    issue_date_num = issueDateNum,
                    face_value = faceValue,
                    details = detailsJson,
                    major_variant_root_source_id = majorVariantRootSourceId,
                    major_variant_root_source_ref = majorVariantRootSourceRef,
                    minor_variant_root_source_id = minorVariantRootSourceId,
                    minor_variant_root_source_ref = minorVariantRootSourceRef,
                    overprint_root_source_id = overprintRootSourceId,
                    overprint_root_source_ref = overprintRootSourceRef,
                    id = id,
                )"""

new_update = """    suspend fun updateReferenceItem(
        id: String,
        title: String,
        issueYear: Long?,
        issueDate: String?,
        issueDateNum: Long?,
        faceValue: String?,
        denominationId: String?,
        detailsJson: String,
        majorVariantRootSourceId: String? = null,
        majorVariantRootSourceRef: String? = null,
        minorVariantRootSourceId: String? = null,
        minorVariantRootSourceRef: String? = null,
        overprintRootSourceId: String? = null,
        overprintRootSourceRef: String? = null,
        catalogs: List<org.edranor.timbrix.feature.catalog.domain.CatalogReference>? = null,
    ) {
        withContext(Dispatchers.Default) {
            queries.transaction {
                queries.updateReferenceItem(
                    title = title,
                    issue_year = issueYear,
                    issue_date = issueDate,
                    issue_date_num = issueDateNum,
                    face_value = faceValue,
                    denomination_id = denominationId,
                    details = detailsJson,
                    major_variant_root_source_id = majorVariantRootSourceId,
                    major_variant_root_source_ref = majorVariantRootSourceRef,
                    minor_variant_root_source_id = minorVariantRootSourceId,
                    minor_variant_root_source_ref = minorVariantRootSourceRef,
                    overprint_root_source_id = overprintRootSourceId,
                    overprint_root_source_ref = overprintRootSourceRef,
                    id = id,
                )"""

content = content.replace(old_update, new_update)

with open(file_path, "w") as f:
    f.write(content)
