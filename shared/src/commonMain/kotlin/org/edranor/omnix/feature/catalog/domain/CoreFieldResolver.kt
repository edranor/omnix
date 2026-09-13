package org.edranor.omnix.feature.catalog.domain

object CoreFieldResolver {
    fun resolveDataSourceItemId(item: ReferenceItemModel): String {
        item.dataSourceItemId?.takeIf { it.isNotBlank() }?.let { return it }
        val candidateKeys =
            listOf(
                "data source item id", "data_source_item_id", "data source id", "data_source_id",
                "source_ref", "source id", "source_id", "source ref", "sourceid", "sourceref",
                "sourcereference", "source_reference",
            )
        for (key in candidateKeys) {
            val found = item.details.entries.firstOrNull { it.key.trim().equals(key, ignoreCase = true) }?.value
            if (!found.isNullOrBlank()) return found
        }
        item.dataSourceId?.value?.takeIf { !it.startsWith("src_") && it.isNotBlank() }?.let { return it }
        return ""
    }

    fun resolveSourceRef(item: ReferenceItemModel): String = resolveDataSourceItemId(item)

    fun getReferenceValue(
        item: ReferenceItemModel,
        coreMapping: String,
    ): String? {
        val clean = coreMapping.trim().removePrefix("fix_").removePrefix("dyn_").lowercase()
        return when (clean) {
            "id", "uuid", "item_uuid", "item uuid", "item id", "item_id" -> item.id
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
            "source_ref", "source id", "source_id", "source ref", "sourceid", "sourceref",
            "data source item id", "data_source_item_id", "data.source.item.id",
            "data source id", "data_source_id",
            ->
                resolveDataSourceItemId(
                    item,
                ).takeIf { it.isNotBlank() }
            "data_source", "data source", "source", "source.name" -> item.dataSource ?: item.dataSourceId?.value
            "data_source_code", "data source code", "source_code", "source code" -> item.dataSourceCode
            "publisher" -> item.defaultCatalogFullName ?: item.defaultCatalogName
            "category" -> item.categoryName ?: item.categoryId?.value
            "major_variant" -> item.majorVariantRootDataSourceItemId
            "minor_variant" -> item.minorVariantRootDataSourceItemId
            "overprint" -> item.overprintRootDataSourceItemId
            else -> {
                item.details.entries.firstOrNull { it.key.equals(clean, ignoreCase = true) }?.value
                    ?: item.details[clean]
                    ?: item.details[coreMapping]
            }
        }
    }

    fun getInventoryValue(
        item: org.edranor.omnix.feature.catalog.domain.TableRowData,
        coreMapping: String,
    ): String? {
        return when (coreMapping.lowercase()) {
            "id", "uuid", "item_uuid", "item uuid", "item id", "item_id" -> item.id
            "inventory_status" -> item.inventoryStatus
            "purchase_price" -> item.purchasePrice?.toString()
            "acquisition_date" -> item.acquisitionDate
            "quantity" -> item.inventoryQuantity?.toString()
            "location" -> item.locationSummaries
            else -> item.referenceItem?.let { getReferenceValue(it, coreMapping) }
        }
    }
}
