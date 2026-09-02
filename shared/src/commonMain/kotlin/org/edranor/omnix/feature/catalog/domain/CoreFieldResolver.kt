package org.edranor.omnix.feature.catalog.domain

object CoreFieldResolver {
    fun getReferenceValue(
        item: ReferenceItemModel,
        internalName: String,
    ): String? {
        return when (internalName) {
            "image" -> item.primaryImage
            "Country" -> item.displayCountry
            "Catalog Ref" -> item.defaultCatalogName?.let { "[$it: ${item.catalogCode}]" } ?: item.catalogCode
            "Issue Date" -> item.issueDate
            "Issue Year" -> item.issueYear?.toString()
            "Title" -> item.title
            "variant" -> null
            "face_value" -> item.displayFaceValue
            "denomination" -> item.displayDenominationName
            "Source ID" -> item.sourceRef
            "Data Source" -> item.sourceFullName ?: item.sourceId
            "Publisher" -> item.defaultCatalogFullName ?: item.defaultCatalogName
            "category" -> item.categoryName ?: item.categoryId
            "major_variant" -> item.majorVariantRootSourceRef
            "minor_variant" -> item.minorVariantRootSourceRef
            "overprint" -> item.overprintRootSourceRef
            else -> null
        }
    }

    fun getInventoryValue(
        item: org.edranor.omnix.feature.catalog.domain.TableRowData,
        internalName: String,
    ): String? {
        return when (internalName) {
            "inventory_status" -> item.inventoryStatus
            "purchase_price" -> item.purchasePrice?.toString()
            "acquisition_date" -> item.acquisitionDate
            "quantity" -> item.inventoryQuantity?.toString()
            "location" -> item.locationSummaries
            else -> item.referenceItem?.let { getReferenceValue(it, internalName) }
        }
    }
}
