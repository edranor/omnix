/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.exporter

import kotlinx.serialization.Serializable
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.feature.catalog.domain.DataSourceId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel

/**
 * Controls which potentially copyright-sensitive or third-party fields are included
 * when exporting catalog data to JSON or CSV.
 *
 * All flags default to `true` to preserve full-fidelity personal backups.
 *
 * @property includeCatalogRefs Include third-party publisher catalog numbers (e.g., Scott, SG, Michel, KM).
 * @property includeSourceRefs Include external source provenance, IDs, URLs, and raw source variant group IDs (e.g., Colnect).
 * @property includeDescriptions Include editorial prose descriptions and notes.
 * @property includeCatalogValuations Include third-party catalog guide price baselines (JSON only).
 */
@Serializable
data class ExportRedactionOptions(
    val includeCatalogRefs: Boolean = true,
    val includeSourceRefs: Boolean = true,
    val includeDescriptions: Boolean = true,
    val includeCatalogValuations: Boolean = true,
) {
    /** True if any content redaction option is turned off. */
    val hasAnyExclusions: Boolean
        get() = !includeCatalogRefs || !includeSourceRefs || !includeDescriptions || !includeCatalogValuations

    /**
     * Returns machine-readable labels of excluded categories for export header metadata.
     *
     * @param includeImages Whether binary images / image URLs are included in the export.
     */
    fun excludedFieldLabels(includeImages: Boolean = true): List<String> =
        buildList {
            if (!includeImages) add("images")
            if (!includeCatalogRefs) add("catalog_refs")
            if (!includeSourceRefs) add("source_refs")
            if (!includeDescriptions) add("descriptions")
            if (!includeCatalogValuations) add("catalog_valuations")
        }

    /**
     * Computes an optional filename suffix (`"public"`, `"redacted"`, or `null`) to help users
     * distinguish public/redacted exports from full personal backups at a glance.
     *
     * @param isJson True when exporting JSON (where images and catalog valuations apply).
     * @param includeImages Whether images are included (relevant for JSON exports).
     */
    fun filenameSuffix(
        isJson: Boolean,
        includeImages: Boolean = true,
    ): String? {
        val isFullyPublicSafe =
            if (isJson) {
                !includeImages && !includeCatalogRefs && !includeSourceRefs && !includeDescriptions && !includeCatalogValuations
            } else {
                !includeCatalogRefs && !includeSourceRefs && !includeDescriptions
            }
        if (isFullyPublicSafe) return "public"

        val hasRelevantExclusions =
            if (isJson) {
                !includeImages || hasAnyExclusions
            } else {
                !includeCatalogRefs || !includeSourceRefs || !includeDescriptions
            }
        return if (hasRelevantExclusions) "redacted" else null
    }

    companion object {
        /** Full-fidelity export including all fields. */
        val INCLUDE_ALL = ExportRedactionOptions()

        /** Public-sharing preset excluding all potentially copyright-sensitive third-party fields. */
        val PUBLIC_SAFE =
            ExportRedactionOptions(
                includeCatalogRefs = false,
                includeSourceRefs = false,
                includeDescriptions = false,
                includeCatalogValuations = false,
            )
    }
}

/**
 * Result of sanitizing a batch of [ReferenceItemModel]s for export.
 *
 * @property items Sanitized items in the same order as the input list.
 * @property itemIdRemap Mapping from original item IDs to newly generated opaque Omnix IDs
 *   (populated when an original item ID embedded a third-party source identifier such as `"colnect"`).
 */
data class SanitizedExportBatch(
    val items: List<ReferenceItemModel>,
    val itemIdRemap: Map<String, String>,
)

/**
 * Pure sanitizer that applies [ExportRedactionOptions] to a batch of [ReferenceItemModel]s,
 * including export-time opaque Omnix UUID remapping for variant hierarchies when external
 * source references are excluded.
 */
object ExportItemSanitizer {
    private const val OMNIX_NATIVE_SOURCE_ID = "src_omnix"

    private val CATALOG_REF_DETAIL_KEYS =
        setOf(
            "catalog codes",
            "catalog_codes",
            "catalog code",
            "catalog_code",
            "catalog ref",
            "catalog_ref",
            "publisher",
            "ord mi",
            "ord sg",
            "ord sn",
            "ord yt",
        )

    private val SOURCE_REF_DETAIL_KEYS =
        setOf(
            "source",
            "data source",
            "data_source",
            "data source code",
            "data_source_code",
            "data source item id",
            "data_source_item_id",
            "link",
            "externalurl",
            "external_url",
            "colnectgroupid",
            "colnectvariantgroupid",
            "colnectmajorvariantgroupid",
            "variant",
            "parent item",
            "overprint variant",
        )

    private val DESCRIPTION_DETAIL_KEYS =
        setOf(
            "description",
            "notes",
            "comments",
            "obverse",
            "reverse",
            "obverse description",
            "reverse description",
            "edge description",
            "variant note",
        )

    private val IMAGE_DETAIL_KEYS =
        setOf(
            "images",
            "image",
            "image url",
            "image_url",
        )

    private data class SourceRemapIndex(
        val exportedIds: List<String>,
        val itemIdRemap: Map<String, String>,
        val sourcePairToExportedId: Map<Pair<String?, String>, String>,
        val sourceRefFallbackToExportedId: Map<String, String>,
        val groupFallbackToExportedId: Map<String, String>,
    ) {
        fun resolveParentId(
            rootSourceId: DataSourceId?,
            rootSourceRef: String?,
        ): String? {
            val cleanRef = rootSourceRef?.trim()?.takeIf { it.isNotBlank() } ?: return null
            return sourcePairToExportedId[rootSourceId?.value to cleanRef]
                ?: sourceRefFallbackToExportedId[cleanRef]
                ?: groupFallbackToExportedId[cleanRef]
        }
    }

    /**
     * Sanitizes a batch of reference items according to [options] and [includeImages].
     *
     * When `options.includeSourceRefs` is `false`, external source IDs (such as Colnect IDs)
     * are replaced with opaque Omnix IDs under `src_omnix`, and any major/minor/overprint
     * variant links referencing parents within [items] are remapped to the parents' exported
     * Omnix IDs. Dangling variant links pointing outside [items] are dropped.
     */
    fun sanitizeBatch(
        items: List<ReferenceItemModel>,
        options: ExportRedactionOptions = ExportRedactionOptions.INCLUDE_ALL,
        includeImages: Boolean = true,
        idGenerator: () -> String = { generateUuidString() },
    ): SanitizedExportBatch {
        if (!options.hasAnyExclusions && includeImages) {
            return SanitizedExportBatch(items = items, itemIdRemap = emptyMap())
        }

        val remapIndex =
            if (!options.includeSourceRefs) {
                buildSourceRemapIndex(items, idGenerator)
            } else {
                null
            }

        val keysToStrip = buildKeysToStrip(options, includeImages)
        val sanitizedItems =
            items.mapIndexed { index, item ->
                sanitizeItem(item, index, options, includeImages, keysToStrip, remapIndex)
            }

        return SanitizedExportBatch(
            items = sanitizedItems,
            itemIdRemap = remapIndex?.itemIdRemap ?: emptyMap(),
        )
    }

    private fun buildKeysToStrip(
        options: ExportRedactionOptions,
        includeImages: Boolean,
    ): Set<String> =
        buildSet {
            if (!options.includeCatalogRefs) addAll(CATALOG_REF_DETAIL_KEYS)
            if (!options.includeSourceRefs) addAll(SOURCE_REF_DETAIL_KEYS)
            if (!options.includeDescriptions) addAll(DESCRIPTION_DETAIL_KEYS)
            if (!includeImages) addAll(IMAGE_DETAIL_KEYS)
        }

    private fun buildSourceRemapIndex(
        items: List<ReferenceItemModel>,
        idGenerator: () -> String,
    ): SourceRemapIndex {
        val itemIdRemap = mutableMapOf<String, String>()
        val sourcePairToExportedId = mutableMapOf<Pair<String?, String>, String>()
        val sourceRefFallbackToExportedId = mutableMapOf<String, String>()
        val groupFallbackToExportedId = mutableMapOf<String, String>()
        val groupFallbackIsRoot = mutableMapOf<String, Boolean>()

        val exportedIds =
            items.map { item ->
                val needsOpaqueId = item.id.isBlank() || item.id.contains("colnect", ignoreCase = true)
                val exportedId = if (needsOpaqueId) idGenerator() else item.id
                if (exportedId != item.id) {
                    itemIdRemap[item.id] = exportedId
                }
                val oldRef = item.dataSourceItemId?.trim()?.takeIf { it.isNotBlank() }
                if (oldRef != null) {
                    sourcePairToExportedId[item.dataSourceId?.value to oldRef] = exportedId
                    if (oldRef !in sourceRefFallbackToExportedId) {
                        sourceRefFallbackToExportedId[oldRef] = exportedId
                    }
                }
                indexBareGroupIds(item, oldRef, exportedId, groupFallbackToExportedId, groupFallbackIsRoot)
                exportedId
            }

        return SourceRemapIndex(
            exportedIds = exportedIds,
            itemIdRemap = itemIdRemap,
            sourcePairToExportedId = sourcePairToExportedId,
            sourceRefFallbackToExportedId = sourceRefFallbackToExportedId,
            groupFallbackToExportedId = groupFallbackToExportedId,
        )
    }

    private fun indexBareGroupIds(
        item: ReferenceItemModel,
        oldRef: String?,
        exportedId: String,
        groupFallbackToExportedId: MutableMap<String, String>,
        groupFallbackIsRoot: MutableMap<String, Boolean>,
    ) {
        fun isUnsetOrSelf(rootRef: String?): Boolean = rootRef.isNullOrBlank() || (oldRef != null && rootRef.trim() == oldRef)

        val isRootCandidate =
            isUnsetOrSelf(item.majorVariantRootDataSourceItemId) &&
                isUnsetOrSelf(item.minorVariantRootDataSourceItemId) &&
                isUnsetOrSelf(item.overprintRootDataSourceItemId)
        val bareGroupIds =
            buildList {
                item.details.entries
                    .firstOrNull { it.key.trim().equals("colnectgroupid", ignoreCase = true) }
                    ?.value
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?.let { add(it) }
                if (oldRef != null && oldRef.contains('_')) {
                    oldRef.substringBefore('_').trim().takeIf { it.isNotBlank() }?.let { add(it) }
                }
            }.distinct()
        for (groupId in bareGroupIds) {
            val existingIsRoot = groupFallbackIsRoot[groupId] == true
            if (groupId !in groupFallbackToExportedId || (isRootCandidate && !existingIsRoot)) {
                groupFallbackToExportedId[groupId] = exportedId
                groupFallbackIsRoot[groupId] = isRootCandidate
            }
        }
    }

    private fun sanitizeItem(
        item: ReferenceItemModel,
        index: Int,
        options: ExportRedactionOptions,
        includeImages: Boolean,
        keysToStrip: Set<String>,
        remapIndex: SourceRemapIndex?,
    ): ReferenceItemModel {
        val filteredDetails =
            if (keysToStrip.isEmpty()) {
                item.details
            } else {
                item.details.filterKeys { key -> key.trim().lowercase() !in keysToStrip }
            }

        var updated = item.copy(details = filteredDetails)

        if (!options.includeCatalogRefs) {
            updated =
                updated.copy(
                    allCatalogs = emptyList(),
                    catalogCode = null,
                    catalogCodePrefix = null,
                    catalogCodeNumber = null,
                    catalogCodeSuffix = null,
                    defaultCatalogName = null,
                    defaultCatalogFullName = null,
                )
        }

        if (remapIndex != null) {
            val exportedId = remapIndex.exportedIds[index]
            val remappedMajor = remapIndex.resolveParentId(item.majorVariantRootDataSourceId, item.majorVariantRootDataSourceItemId)
            val remappedMinor = remapIndex.resolveParentId(item.minorVariantRootDataSourceId, item.minorVariantRootDataSourceItemId)
            val remappedOverprint = remapIndex.resolveParentId(item.overprintRootDataSourceId, item.overprintRootDataSourceItemId)
            val omnixSourceId = DataSourceId(OMNIX_NATIVE_SOURCE_ID)

            updated =
                updated.copy(
                    id = exportedId,
                    dataSourceId = omnixSourceId,
                    dataSourceItemId = exportedId,
                    dataSourceCode = null,
                    dataSource = null,
                    majorVariantRootDataSourceId = remappedMajor?.let { omnixSourceId },
                    majorVariantRootDataSourceItemId = remappedMajor,
                    minorVariantRootDataSourceId = remappedMinor?.let { omnixSourceId },
                    minorVariantRootDataSourceItemId = remappedMinor,
                    overprintRootDataSourceId = remappedOverprint?.let { omnixSourceId },
                    overprintRootDataSourceItemId = remappedOverprint,
                )
        }

        if (!includeImages) {
            updated =
                updated.copy(
                    primaryImage = null,
                    altImage = null,
                    images = emptyList(),
                )
        }

        return updated
    }
}
