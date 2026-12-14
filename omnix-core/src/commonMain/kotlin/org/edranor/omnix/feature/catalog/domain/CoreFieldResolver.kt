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
            "country",
            "country.display_name", "country.displayname", "country_display_name", "country display name",
            "country.short_name", "country.shortname", "country_short_name", "country short name",
            "country.name", "country_name", "country name",
            -> item.displayCountry
            "country.raw_name", "country_raw_name", "country raw name" -> item.countryName
            "country.code", "country code", "country iso code", "country.iso_code" -> item.countryCode
            "catalog_code", "catalog ref", "catalog code", "catalog", "catalog_ref" -> item.catalogCode
            "catalog_code_prefix", "catalog prefix", "cat_ref_prefix", "cat ref prefix", "prefix" -> item.catalogCodePrefix
            "catalog_code_number", "catalog number", "cat_ref_code", "cat_ref_number", "cat ref number", "number" ->
                item.catalogCodeNumber?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }
            "catalog_code_suffix", "catalog suffix", "cat_ref_suffix", "cat ref suffix", "suffix" -> item.catalogCodeSuffix
            "issued", "issue_date", "issue date", "date" -> item.issueDate
            "issue_year", "issue year", "year" -> item.issueYear?.toString()
            "title", "title_override", "title override" -> item.title
            "subject", "depiction" -> item.subject
            "derived_title", "derived title" -> item.derivedTitle.takeIf { it.isNotBlank() }
            "variant" -> null
            "face_value", "face value" -> item.displayFaceValue
            "face_value_num", "face value num" -> item.faceValueNum?.toString()
            "face_value_inscription", "face value inscription", "inscription" -> item.displayFaceValueInscription
            "additional_text", "additional text", "subtitle" -> item.additionalText
            "denomination", "denomination name", "denomination.name" -> item.displayDenominationName
            "source_ref", "source id", "source_id", "source ref", "sourceid", "sourceref",
            "data source item id", "data_source_item_id", "data.source.item.id",
            "data source id", "data_source_id",
            ->
                resolveDataSourceItemId(
                    item,
                ).takeIf { it.isNotBlank() }
            "data_source", "data source", "source", "source.name" -> item.dataSource ?: item.dataSourceId?.value
            "data_source_code", "data source code", "source_code", "source code" -> item.dataSourceCode
            "publisher", "publisher name", "publisher.name" -> item.defaultCatalogFullName ?: item.defaultCatalogName
            "category", "category name", "category.name" -> item.categoryName ?: item.categoryId?.value
            "section", "section_name", "section.name", "catalog_section", "catalog section" ->
                item.sectionDisplayName ?: item.sectionName
            "section_id", "section.id" -> item.sectionId
            "section_display_name", "section.display_name" -> item.sectionDisplayName ?: item.sectionName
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
        val clean = coreMapping.trim().removePrefix("fix_").removePrefix("dyn_").lowercase()
        return when (clean) {
            "id", "uuid", "item_uuid", "item uuid", "item id", "item_id" -> item.id
            "sku", "item_sku", "item sku" -> item.sku
            "inventory_status", "inventory status", "status" -> item.inventoryStatus
            "purchase_price", "purchase price", "price" -> item.purchasePrice?.toString()
            "current_value", "current value", "catalog_value", "catalog value", "estimated_value", "estimated value", "value" ->
                item.currentValue?.toString()
            "acquired_from", "acquired from", "vendor", "seller", "source" ->
                item.acquiredFrom
            "sold_price", "sold price", "realized_value", "realized value" ->
                item.soldPrice?.toString()
            "sold_date", "sold date", "disposition_date", "disposition date" ->
                item.soldDate
            "disposition_notes", "disposition notes", "buyer", "buyer notes" ->
                item.dispositionNotes
            "realized_gain_loss", "realized gain loss", "gain_loss", "gain loss", "gain / loss", "gain/loss", "realized gain", "profit" ->
                item.realizedGainLoss?.toString()
            "unrealized_gain_loss", "unrealized gain loss", "unrealized gain", "unrealized gain / loss", "unrealized gain/loss", "appreciation" ->
                item.unrealizedGainLoss?.toString()
            "acquisition_date", "acquisition date", "date" -> item.acquisitionDate
            "quantity", "qty" -> item.inventoryQuantity?.toString()
            "location", "locations" -> item.locationSummaries
            "condition_code", "condition code", "grade_code", "grade code", "condition_grade.code", "condition_grade_code", "condition grade code" ->
                item.conditionCode ?: item.referenceItem?.let { getReferenceValue(it, coreMapping) }
            "condition", "grade", "condition_name", "condition name", "condition_grade", "condition grade", "condition_description", "condition_grade.description", "condition_grade_description", "condition_grade.name", "condition_grade_name" ->
                item.conditionName ?: item.referenceItem?.let { getReferenceValue(it, coreMapping) }
            "notes", "note", "remarks", "inventory_notes", "inventory notes", "item_notes", "item notes" ->
                item.inventoryNotes ?: item.referenceItem?.let { getReferenceValue(it, coreMapping) }
            else -> {
                val cleanNorm = clean.replace(" ", "_").replace("-", "_")
                item.inventoryCustomAttributes.entries.firstOrNull { entry ->
                    val k = entry.key.trim().lowercase()
                    k == clean || k.replace(" ", "_").replace("-", "_") == cleanNorm
                }?.value
                    ?: item.inventoryCustomAttributes[clean]
                    ?: item.inventoryCustomAttributes[coreMapping]
                    ?: item.referenceItem?.let { getReferenceValue(it, coreMapping) }
            }
        }
    }
}
