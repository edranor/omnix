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

package org.edranor.omnix.feature.inventory.domain.ezentry

import org.edranor.omnix.feature.catalog.domain.ImageRightsStatus

/**
 * Origin of a catalog match candidate in EZEntry.
 */
enum class CatalogSource {
    LOCAL,
    OFFLINE_CONCORDANCE,
    NUMISTA,
}

/**
 * Ranked candidate surfaced during EZEntry local, concordance, or external catalog lookup.
 *
 * @property id Unique candidate key (local reference_item.id or synthetic resolver ID).
 * @property source Whether the match originated from the local DB, offline concordance, or Numista.
 * @property existingReferenceItemId Non-null when this match maps directly to an existing DB row.
 * @property title Normalized item title (null when item title should remain non-redundant).
 * @property countryCode ISO-2 country code.
 * @property countryName Display country name.
 * @property issueYear Issue year (Gregorian, negative for BC).
 * @property faceValue Normalized display face value.
 * @property faceValueNum Numeric face value.
 * @property additionalText Variety/monarch/mintmark context.
 * @property catalogCode Primary catalog number (e.g. `"KM# 856"`).
 * @property publisherCodes Secondary publisher code pairs (`publisherCode` to `codeValue`).
 * @property sectionName Catalog section / ruler name if known.
 * @property composition Physical composition detail if known.
 * @property weightG Physical weight in grams if known.
 * @property diameterMm Physical diameter in millimeters if known.
 * @property edge Edge description if known.
 * @property shape Shape description if known.
 * @property primaryImageUrl Local `db://image/...` path or external reference URL (restricted!).
 * @property altImageUrl Optional reverse/alt image reference URL (restricted!).
 * @property referenceImageRights Rights classification applied when persisting reference photos.
 * @property score Relevance score used to sort merged results.
 */
data class IntakeMatchCandidate(
    val id: String,
    val source: CatalogSource,
    val existingReferenceItemId: String? = null,
    val title: String? = null,
    val countryCode: String? = null,
    val countryName: String? = null,
    val issueYear: Long? = null,
    val faceValue: String? = null,
    val faceValueNum: Double? = null,
    val additionalText: String? = null,
    val catalogCode: String? = null,
    val publisherCodes: List<Pair<String, String>> = emptyList(),
    val sectionName: String? = null,
    val composition: String? = null,
    val weightG: Double? = null,
    val diameterMm: Double? = null,
    val edge: String? = null,
    val shape: String? = null,
    val primaryImageUrl: String? = null,
    val altImageUrl: String? = null,
    val referenceImageRights: ImageRightsStatus = ImageRightsStatus.PUBLIC_DOMAIN,
    val score: Int = 0,
)

/**
 * Enriched catalog specification returned when inspecting a resolved external or concordance match.
 *
 * @property sourceId Data source identifier (e.g., `"numista"` or `"british_concordance"`).
 * @property sourceItemId External item identifier (e.g., Numista type ID `"5734"`).
 * @property title Canonical catalog title.
 * @property countryName Country name.
 * @property countryCode ISO-2 country code.
 * @property minYear Start year of the issue span.
 * @property maxYear End year of the issue span.
 * @property faceValue Normalized face value.
 * @property faceValueNum Numeric face value.
 * @property sectionName Monarch / period / section name.
 * @property publisherCodes Map/list of catalog references (`"KM" to "KM# 856"`, `"S" to "S.4080"`).
 * @property specs Structured physical specifications (`"Composition"`, `"Weight"`, `"Diameter"`, etc.).
 * @property referenceImageUrls External image URLs tagged with strict [ImageRightsStatus.THIRD_PARTY_RESTRICTED].
 * @property imageRightsStatus Forced rights classification for all downloaded external reference images.
 */
data class ResolvedCatalogReference(
    val sourceId: String,
    val sourceItemId: String,
    val title: String? = null,
    val countryName: String? = null,
    val countryCode: String? = null,
    val minYear: Long? = null,
    val maxYear: Long? = null,
    val faceValue: String? = null,
    val faceValueNum: Double? = null,
    val sectionName: String? = null,
    val publisherCodes: List<Pair<String, String>> = emptyList(),
    val specs: Map<String, String> = emptyMap(),
    val referenceImageUrls: List<String> = emptyList(),
    val imageRightsStatus: ImageRightsStatus = ImageRightsStatus.THIRD_PARTY_RESTRICTED,
)

/**
 * Pluggable catalog lookup abstraction for Omnix EZEntry (local concordance rules or remote APIs).
 */
interface CollectibleReferenceResolver {
    /** Unique identifier of this resolver (e.g., `"british_concordance"`, `"numista"`). */
    val resolverId: String

    /**
     * Searches this catalog source using [draft] and the target [categoryCode].
     */
    suspend fun search(
        draft: SanitizedIntakeDraft,
        categoryCode: String,
    ): List<IntakeMatchCandidate>

    /**
     * Optional deep inspection for an external candidate to hydrate full catalog numbers and specs.
     */
    suspend fun fetchDetails(externalId: String): ResolvedCatalogReference? = null
}
