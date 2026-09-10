@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.catalog.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel

fun ReferenceItemsRepository.getMinorVariants(
    rootSourceId: String,
    rootSourceRef: String,
    limit: Long = 1000,
    offset: Long = 0,
): Flow<List<ReferenceItemModel>> {
    return queries.getMinorVariants(rootSourceId, rootSourceRef, limit, offset)
        .asFlow()
        .mapToList(dbDispatcher)
        .map { list -> list.map { it.toDomainModel() } }
}

fun ReferenceItemsRepository.getMajorVariants(
    rootSourceId: String,
    rootSourceRef: String,
    limit: Long = 1000,
    offset: Long = 0,
): Flow<List<ReferenceItemModel>> {
    return queries.getMajorVariants(rootSourceId, rootSourceRef, limit, offset)
        .asFlow()
        .mapToList(dbDispatcher)
        .map { list -> list.map { it.toDomainModel() } }
}

fun ReferenceItemsRepository.getOverprintVariants(
    rootSourceId: String,
    rootSourceRef: String,
    limit: Long = 1000,
    offset: Long = 0,
): Flow<List<ReferenceItemModel>> {
    return queries.getOverprintVariants(rootSourceId, rootSourceRef, limit, offset)
        .asFlow()
        .mapToList(dbDispatcher)
        .map { list -> list.map { it.toDomainModel() } }
}

suspend fun ReferenceItemsRepository.normalizeMinorVariantRoots() =
    withContext(dbDispatcher) {
        queries.transaction {
            val allItems = queries.getAllReferenceItems(9999999, 0).executeAsList()

            // Group items by the original Colnect variant group ID stored in details
            val groupedByColnectId = mutableMapOf<String, MutableList<org.edranor.omnix.database.Reference_item>>()

            for (item in allItems) {
                if (item.details != null) {
                    try {
                        val detailsObj = Json.parseToJsonElement(item.details).jsonObject
                        val groupId =
                            (detailsObj["ColnectGroupId"] as? kotlinx.serialization.json.JsonPrimitive)?.content
                                ?: (detailsObj["ColnectVariantGroupId"] as? kotlinx.serialization.json.JsonPrimitive)?.content

                        if (!groupId.isNullOrBlank()) {
                            groupedByColnectId.getOrPut(groupId) { mutableListOf() }.add(item)
                        }
                    } catch (e: Exception) {
                        // ignore parsing errors
                    }
                }
            }

            for ((rootRef, itemsInGroup) in groupedByColnectId) {
                // Also include the item that literally HAS this Colnect ID as its own sourceRef
                val currentRootItem = allItems.find { it.source_ref == rootRef }
                val fullGroup =
                    if (currentRootItem != null && currentRootItem !in itemsInGroup) {
                        itemsInGroup + currentRootItem
                    } else {
                        itemsInGroup
                    }

                val bestRoot =
                    currentRootItem ?: fullGroup.find {
                        val detailsObj = Json.parseToJsonElement(it.details ?: "{}").jsonObject
                        !detailsObj.containsKey("Variant Year") &&
                            !detailsObj.containsKey("Variant Mint Mark") &&
                            !detailsObj.containsKey("Variant Note") &&
                            !detailsObj.containsKey("Parent Item")
                    } ?: fullGroup.minWithOrNull(
                        compareBy<org.edranor.omnix.database.Reference_item>(
                            { it.issue_date_num ?: Long.MAX_VALUE },
                            { it.title.length },
                        ),
                    )

                if (bestRoot != null) {
                    for (item in fullGroup) {
                        // Point ALL items in the group (including the root) to the bestRoot's source_ref
                        // This allows VariantBadges.kt to identify the root via item.sourceRef == item.minorVariantRootSourceRef
                        val newRootRef = bestRoot.source_ref
                        val newRootId = bestRoot.source_id

                        // Only update if it actually changed to save time
                        if (item.minor_variant_root_source_ref != newRootRef) {
                            queries.updateReferenceItem(
                                title = item.title,
                                issue_year = item.issue_year,
                                issue_date = item.issue_date,
                                issue_date_num = item.issue_date_num,
                                face_value = item.face_value,
                                face_value_num = item.face_value_num,
                                denomination_id = item.denomination_id,
                                details = item.details ?: "{}",
                                major_variant_root_source_id = item.major_variant_root_source_id,
                                major_variant_root_source_ref = item.major_variant_root_source_ref,
                                minor_variant_root_source_id = newRootId,
                                minor_variant_root_source_ref = newRootRef,
                                overprint_root_source_id = item.overprint_root_source_id,
                                overprint_root_source_ref = item.overprint_root_source_ref,
                                id = item.id,
                            )
                        }
                    }
                }
            }
        }
    }

fun ReferenceItemsRepository.applyDenominationRuleRetroactively(
    sourceDenominationId: String,
    targetDenominationId: String,
    multiplier: Double,
    asFraction: Boolean,
) {
    transaction {
        val items = queries.getItemsByDenominationId(sourceDenominationId).executeAsList()
        for (item in items) {
            var newFaceValueStr: String? = null
            var newFaceValueNum: Double? = null
            if (item.face_value != null) {
                val parsedValue = org.edranor.omnix.domain.utils.FractionalMath.parseToDouble(item.face_value)
                if (parsedValue != null) {
                    val multiplied = parsedValue * multiplier
                    newFaceValueNum = multiplied
                    newFaceValueStr =
                        if (asFraction) {
                            org.edranor.omnix.domain.utils.FractionalMath.formatFraction(multiplied)
                        } else {
                            multiplied.toString()
                        }
                }
            }
            val newFaceValue = newFaceValueStr ?: item.face_value
            val finalFaceValueNum = newFaceValueNum ?: item.face_value_num

            queries.insertReferenceItem(
                id = item.id,
                category_id = item.category_id,
                country_id = item.country_id,
                title = item.title,
                issue_year = item.issue_year,
                issue_date = item.issue_date,
                issue_date_num = item.issue_date_num,
                face_value = newFaceValue,
                face_value_num = finalFaceValueNum,
                denomination_id = targetDenominationId,
                source_id = item.source_id,
                source_ref = item.source_ref,
                major_variant_root_source_id = item.major_variant_root_source_id,
                major_variant_root_source_ref = item.major_variant_root_source_ref,
                minor_variant_root_source_id = item.minor_variant_root_source_id,
                minor_variant_root_source_ref = item.minor_variant_root_source_ref,
                overprint_root_source_id = item.overprint_root_source_id,
                overprint_root_source_ref = item.overprint_root_source_ref,
                details = item.details,
            )
        }
    }
}

suspend fun ReferenceItemsRepository.getDenominationsByCountryId(countryId: String): List<String> =
    withContext(dbDispatcher) {
        queries.getCountryDenominations(countryId).executeAsList().mapNotNull { it.name }.sorted()
    }

suspend fun ReferenceItemsRepository.getOrCreateDenominationId(
    denom: String,
    countryId: String,
): String =
    withContext(dbDispatcher) {
        val existing = queries.getDenominationByNameAndCountry(denom, countryId).executeAsOneOrNull()
        if (existing != null) {
            existing.id
        } else {
            val newId = "denom_" + org.edranor.omnix.core.utils.generateUuidString()
            queries.insertCountryDenomination(
                id = newId,
                country_id = countryId,
                name = denom,
                symbol = denom,
                display_name = denom,
                is_symbol_prefix = 0,
                base_multiplier = 1.0,
            )
            newId
        }
    }

fun ReferenceItemsRepository.ensureDataSourceExists(
    id: String,
    name: String,
    code: String? = null,
) {
    queries.insertDataSource(id, name, code)
}

fun ReferenceItemsRepository.getAllDataSources(): List<org.edranor.omnix.database.Data_source> {
    return queries.getAllDataSources().executeAsList()
}

suspend fun ReferenceItemsRepository.getAllPublishers(): List<org.edranor.omnix.feature.catalog.domain.PublisherModel> =
    withContext(Dispatchers.Default) {
        queries.getAllPublishers(-1, 0).executeAsList().map { it.toDomainModel() }
    }

fun org.edranor.omnix.database.Publisher.toDomainModel(): org.edranor.omnix.feature.catalog.domain.PublisherModel {
    return org.edranor.omnix.feature.catalog.domain.PublisherModel(
        id = id,
        code = code,
        name = name,
    )
}

fun ReferenceItemsRepository.insertPublisherCode(
    itemId: String,
    catalogId: String,
    code: String,
) {
    queries.insertPublisherCode(itemId, catalogId, code)
}

fun ReferenceItemsRepository.inferSchemaKeysFromData(categoryId: String): List<String> {
    val jsonParser = Json { ignoreUnknownKeys = true }
    // We scan up to 1000 items to avoid taking forever on massive datasets.
    val items = queries.getReferenceItemsPaged(categoryId, 1000, 0).executeAsList()
    val allKeys = mutableSetOf<String>()
    items.forEach { item ->
        try {
            if (!item.details.isNullOrBlank()) {
                val detailsObj = jsonParser.parseToJsonElement(item.details).jsonObject
                allKeys.addAll(detailsObj.keys.filter { it != "_user_added_keys" })
            }
        } catch (e: Exception) {
            // Ignore parse errors
        }
    }
    return allKeys.toList()
}

suspend fun ReferenceItemsRepository.reapplyFormattingRules(
    rules: List<org.edranor.omnix.feature.catalog.domain.TransformationRule> = emptyList(),
) = withContext(dbDispatcher) {
    queries.transaction {
        var offset = 0L
        val limit = 500L
        while (true) {
            val dbItems = queries.getAllReferenceItems(limit, offset).executeAsList()
            if (dbItems.isEmpty()) break

            for (dbItem in dbItems) {
                val model = dbItem.toDomainModel()

                val detailsJsonObject =
                    kotlinx.serialization.json.JsonObject(
                        model.details.mapValues { kotlinx.serialization.json.JsonPrimitive(it.value) },
                    )
                val updatedDetails =
                    org.edranor.omnix.feature.catalog.domain.CalculatedFieldTransformer.applyRules(
                        sourceId = model.sourceId?.value,
                        categoryName = null,
                        details = detailsJsonObject,
                        rules = rules,
                    )

                val newIssueDateNum =
                    model.issueDateNum
                        ?: org.edranor.omnix.feature.catalog.domain.parseDateToNum(model.issueDate)

                // Check if anything actually changed
                if (updatedDetails.toString() != model.details.toString() || newIssueDateNum != model.issueDateNum) {
                    queries.insertReferenceItem(
                        id = model.id,
                        category_id = model.categoryId?.value,
                        country_id = model.countryId?.value,
                        title = model.title,
                        issue_year = model.issueYear,
                        issue_date = model.issueDate,
                        issue_date_num = newIssueDateNum,
                        face_value = model.faceValue,
                        face_value_num = model.faceValueNum,
                        denomination_id = model.denominationId?.value,
                        source_id = model.sourceId?.value,
                        source_ref = model.sourceRef,
                        major_variant_root_source_id = model.majorVariantRootSourceId?.value,
                        major_variant_root_source_ref = model.majorVariantRootSourceRef,
                        minor_variant_root_source_id = model.minorVariantRootSourceId?.value,
                        minor_variant_root_source_ref = model.minorVariantRootSourceRef,
                        overprint_root_source_id = model.overprintRootSourceId?.value,
                        overprint_root_source_ref = model.overprintRootSourceRef,
                        details = updatedDetails.toString(),
                    )
                }
            }
            offset += limit
        }
    }
}

suspend fun ReferenceItemsRepository.reapplySchemaToCategory(
    categoryId: String,
    schema: List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>,
) {
    withContext(Dispatchers.Default) {
        queries.transaction {
            var offset = 0L
            val limit = 1000L
            while (true) {
                val items = queries.getReferenceItemsPaged(categoryId = categoryId, limit = limit, offset = offset).executeAsList()
                if (items.isEmpty()) break

                for (item in items) {
                    try {
                        val detailsObj = kotlinx.serialization.json.Json.parseToJsonElement(item.details ?: "{}").jsonObject
                        val nativeFields =
                            mapOf(
                                "title" to (item.title ?: ""),
                                "issued" to (item.issue_date ?: ""),
                                "face_value" to (item.face_value?.toString() ?: ""),
                                "denomination" to (item.denomination_name ?: item.denomination_symbol ?: ""),
                                "catalog_code" to (item.catalog_code ?: item.source_code ?: item.source_ref ?: ""),
                                "source_ref" to (item.source_ref ?: ""),
                                "data_source" to (item.source_full_name ?: item.source_code ?: ""),
                                "data_source_code" to (item.source_code ?: ""),
                                "country" to (item.country_name ?: ""),
                                "publisher" to (item.default_catalog_full_name ?: item.default_catalog_name ?: ""),
                            )

                        val model = item.toDomainModel()
                        val contextJson =
                            kotlinx.serialization.json.Json.encodeToJsonElement(
                                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel.serializer(),
                                model,
                            ) as kotlinx.serialization.json.JsonObject

                        val newDetails =
                            org.edranor.omnix.feature.catalog.domain.DerivedFieldsHelper.applyDerivedFields(
                                details = detailsObj,
                                schema = schema,
                                nativeFields = nativeFields,
                                itemContext = contextJson,
                            )

                        queries.updateReferenceItem(
                            title = item.title,
                            issue_year = item.issue_year,
                            issue_date = item.issue_date,
                            issue_date_num = item.issue_date_num,
                            face_value = item.face_value,
                            face_value_num = item.face_value_num,
                            denomination_id = item.denomination_id,
                            details = newDetails.toString(),
                            major_variant_root_source_id = item.major_variant_root_source_id,
                            major_variant_root_source_ref = item.major_variant_root_source_ref,
                            minor_variant_root_source_id = item.minor_variant_root_source_id,
                            minor_variant_root_source_ref = item.minor_variant_root_source_ref,
                            overprint_root_source_id = item.overprint_root_source_id,
                            overprint_root_source_ref = item.overprint_root_source_ref,
                            id = item.id,
                        )
                    } catch (e: Exception) {
                        // Skip items with invalid json
                    }
                }
                offset += limit
            }
        }
    }
}
