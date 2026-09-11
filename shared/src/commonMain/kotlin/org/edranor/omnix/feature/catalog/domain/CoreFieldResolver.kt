package org.edranor.omnix.feature.catalog.domain

object CoreFieldResolver {
    fun getReferenceValue(
        item: ReferenceItemModel,
        coreMapping: String,
    ): String? {
        return when (coreMapping.lowercase()) {
            "image" -> item.primaryImage
            "country" -> item.displayCountry
            "country.code" -> item.countryCode
            "country.short_name" -> item.countryShortName
            "catalog_code", "catalog ref" -> item.catalogCode
            "issued" -> item.issueDate
            "issue_year" -> item.issueYear?.toString()
            "title" -> item.title
            "variant" -> null
            "face_value" -> item.displayFaceValue
            "face_value_num" -> item.faceValueNum?.toString()
            "denomination" -> item.displayDenominationName
            "source_ref" -> item.sourceRef
            "data_source" -> item.sourceFullName ?: item.sourceId?.value
            "publisher" -> item.defaultCatalogFullName ?: item.defaultCatalogName
            "category" -> item.categoryName ?: item.categoryId?.value
            "major_variant" -> item.majorVariantRootSourceRef
            "minor_variant" -> item.minorVariantRootSourceRef
            "overprint" -> item.overprintRootSourceRef
            else -> {
                item.details.entries.firstOrNull { it.key.equals(coreMapping, ignoreCase = true) }?.value
                    ?: item.details[coreMapping]
            }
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
