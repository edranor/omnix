package org.edranor.omnix.feature.catalog.domain

object CoreFieldResolver {
    fun getReferenceValue(
        item: ReferenceItemModel,
        coreMapping: String,
    ): String? {
        return when (coreMapping) {
            "image" -> item.primaryImage
            "country" -> item.displayCountry
            "country.code" -> item.countryCode
            "country.short_name" -> item.countryShortName
            "catalog_code" -> item.defaultCatalogName?.let { "[$it: ${item.catalogCode}]" } ?: item.catalogCode
            "issued" -> item.issueDate
            "issue_year" -> item.issueYear?.toString()
            "title" -> item.title
            "variant" -> null
            "face_value" -> item.displayFaceValue
            "denomination" -> item.displayDenominationName
            "source_ref" -> item.sourceRef
            "data_source" -> item.sourceFullName ?: item.sourceId?.value
            "publisher" -> item.defaultCatalogFullName ?: item.defaultCatalogName
            "category" -> item.categoryName ?: item.categoryId?.value
            "major_variant" -> item.majorVariantRootSourceRef
            "minor_variant" -> item.minorVariantRootSourceRef
            "overprint" -> item.overprintRootSourceRef
            else -> null
        }
    }

    fun getInventoryValue(
        item: org.edranor.omnix.feature.catalog.domain.TableRowData,
        coreMapping: String,
    ): String? {
        return when (coreMapping) {
            "inventory_status" -> item.inventoryStatus
            "purchase_price" -> item.purchasePrice?.toString()
            "acquisition_date" -> item.acquisitionDate
            "quantity" -> item.inventoryQuantity?.toString()
            "location" -> item.locationSummaries
            else -> item.referenceItem?.let { getReferenceValue(it, coreMapping) }
        }
    }
}
