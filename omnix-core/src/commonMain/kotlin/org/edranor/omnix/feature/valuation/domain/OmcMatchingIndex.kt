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

package org.edranor.omnix.feature.valuation.domain

import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.referencedata.domain.CountryDefaultCatalog
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import kotlin.math.abs

internal data class OmcParsedRange(
    val prefix: String,
    val startNum: Int,
    val endNum: Int,
    val display: String,
)

internal data class OmcSetMatchCandidate(
    val set: CollectibleSetModel,
    val matchedMembers: Int,
    val totalMembers: Int,
)

internal object OmcNormalization {
    val CODE_STRIP_REGEX = Regex("[\\s#\\-/_]+")
    val PUBLISHER_PREFIX_REGEX = Regex("^([A-Za-z]+)\\s*\\.?\\s*(\\d.*)$")
    val NUMERIC_CODE_REGEX = Regex("^([a-z]{0,4})(\\d+)([a-z]{0,4})$")
    val RANGE_REGEX = Regex("^([A-Za-z]{0,4})(\\d+)[A-Za-z]{0,3}\\s*[-/]\\s*([A-Za-z]{0,4})(\\d+)[A-Za-z]{0,3}$")
    private val MULTI_SPACE_REGEX = Regex("\\s+")
    private val NON_ALNUM_SPACE_REGEX = Regex("[^a-z0-9\\s]")

    val PUBLISHER_ALIASES: Map<String, Set<String>> =
        mapOf(
            "sg" to setOf("sg", "stanley gibbons", "gibbons"),
            "sc" to setOf("sc", "scott"),
            "mi" to setOf("mi", "michel"),
            "yt" to setOf("yt", "yvert", "yvert et tellier", "yvert & tellier"),
            "sn" to setOf("sn", "stampnumber"),
            "km" to setOf("km", "krause", "krause mishler"),
        )

    val COUNTRY_ALIASES: Map<String, Set<String>> =
        mapOf(
            "great britain" to setOf("great britain", "united kingdom", "uk", "gb", "britain"),
            "united kingdom" to setOf("great britain", "united kingdom", "uk", "gb", "britain"),
            "united states" to setOf("united states", "united states of america", "usa", "us"),
            "usa" to setOf("united states", "united states of america", "usa", "us"),
            "bechuanaland" to setOf("bechuanaland", "bechuanaland protectorate"),
            "falkland islands" to setOf("falkland islands", "falkland is"),
            "trinidad and tobago" to setOf("trinidad and tobago", "trinidad tobago"),
            "antigua and barbuda" to setOf("antigua and barbuda", "antigua"),
            "saint helena" to setOf("saint helena", "st helena"),
            "saint kitts and nevis" to setOf("saint kitts and nevis", "st kitts and nevis", "st kitts nevis"),
            "saint lucia" to setOf("saint lucia", "st lucia"),
            "saint vincent" to setOf("saint vincent", "st vincent", "saint vincent and the grenadines"),
            "turks and caicos islands" to setOf("turks and caicos islands", "turks and caicos"),
            "british virgin islands" to setOf("british virgin islands", "virgin islands"),
            "cayman islands" to setOf("cayman islands", "cayman is"),
            "solomon islands" to setOf("solomon islands", "british solomon islands"),
            "british solomon islands" to setOf("solomon islands", "british solomon islands"),
        )

    fun normalizeCountryKey(raw: String): String =
        raw
            .trim()
            .lowercase()
            .replace('’', '\'')
            .replace("&", " and ")
            .replace(".", " ")
            .replace(NON_ALNUM_SPACE_REGEX, " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()

    fun normalizeCatalogCode(
        rawCode: String,
        stripPublisherPrefix: String? = null,
    ): String {
        var cleaned = rawCode.trim()
        if (!stripPublisherPrefix.isNullOrBlank()) {
            val prefixTokens = publisherPrefixTokens(stripPublisherPrefix)
            val m = PUBLISHER_PREFIX_REGEX.matchEntire(cleaned)
            if (m != null && m.groupValues[1].lowercase() in prefixTokens) {
                cleaned = m.groupValues[2]
            }
        }
        return cleaned
            .lowercase()
            .replace(CODE_STRIP_REGEX, "")
            .trimEnd('.')
    }

    fun parseRangeBounds(
        rangeStart: String?,
        rangeEnd: String?,
        rawRange: String,
    ): OmcParsedRange? {
        val s = rangeStart?.trim().orEmpty()
        val e = rangeEnd?.trim().orEmpty()
        if (s.isNotEmpty() && e.isNotEmpty()) {
            val ms = NUMERIC_CODE_REGEX.matchEntire(normalizeCatalogCode(s))
            val me = NUMERIC_CODE_REGEX.matchEntire(normalizeCatalogCode(e))
            if (ms != null && me != null && ms.groupValues[1] == me.groupValues[1]) {
                val n1 = ms.groupValues[2].toIntOrNull() ?: return null
                val n2 = me.groupValues[2].toIntOrNull() ?: return null
                if (n2 >= n1) {
                    return OmcParsedRange(ms.groupValues[1], n1, n2, "$s-$e")
                }
            }
        }
        val m = RANGE_REGEX.matchEntire(rawRange.trim()) ?: return null
        val p1 = m.groupValues[1].lowercase()
        val n1Str = m.groupValues[2]
        val p2 = m.groupValues[3].lowercase().ifEmpty { p1 }
        var n2Str = m.groupValues[4]
        if (p1 != p2) return null
        val n1 = n1Str.toIntOrNull() ?: return null
        if (n2Str.length < n1Str.length) {
            var expanded = n1Str.substring(0, n1Str.length - n2Str.length) + n2Str
            if ((expanded.toIntOrNull() ?: 0) < n1) {
                val prefixInt = (n1Str.substring(0, n1Str.length - n2Str.length).toIntOrNull() ?: 0) + 1
                expanded = "$prefixInt$n2Str"
            }
            n2Str = expanded
        }
        val n2 = n2Str.toIntOrNull() ?: return null
        if (n2 < n1) return null
        return OmcParsedRange(p1, n1, n2, rawRange)
    }

    private fun publisherPrefixTokens(catalogSystem: String): Set<String> {
        val norm = catalogSystem.trim().lowercase()
        val matchingGroup = PUBLISHER_ALIASES.entries.firstOrNull { (k, v) -> norm == k || norm in v }
        return matchingGroup?.let { setOf(it.key) + it.value.filter { alias -> !alias.contains(' ') } }
            ?: setOf(norm)
    }
}

internal class OmcCountryResolver(countries: List<CountryModel>) {
    private val idsByKey: Map<String, Set<String>>

    init {
        val map = mutableMapOf<String, MutableSet<String>>()
        for (c in countries) {
            val keys =
                buildSet {
                    add(OmcNormalization.normalizeCountryKey(c.name))
                    c.shortName?.let { add(OmcNormalization.normalizeCountryKey(it)) }
                    c.code?.let { add(OmcNormalization.normalizeCountryKey(it)) }
                }.filter { it.isNotEmpty() }
            for (k in keys) {
                map.getOrPut(k) { mutableSetOf() }.add(c.id)
                OmcNormalization.COUNTRY_ALIASES[k]?.forEach { alias ->
                    map.getOrPut(OmcNormalization.normalizeCountryKey(alias)) { mutableSetOf() }.add(c.id)
                }
                if (k.startsWith("saint ")) {
                    map.getOrPut("st ${k.removePrefix("saint ")}") { mutableSetOf() }.add(c.id)
                } else if (k.startsWith("st ")) {
                    map.getOrPut("saint ${k.removePrefix("st ")}") { mutableSetOf() }.add(c.id)
                }
            }
        }
        idsByKey = map
    }

    fun resolveCountryIds(rawCountry: String): Set<String> {
        val key = OmcNormalization.normalizeCountryKey(rawCountry)
        if (key.isEmpty()) return emptySet()
        idsByKey[key]?.let { return it }
        OmcNormalization.COUNTRY_ALIASES[key]?.forEach { alias ->
            idsByKey[OmcNormalization.normalizeCountryKey(alias)]?.let { return it }
        }
        return emptySet()
    }
}

internal class OmcStrictCatalogIndex(
    private val referenceItems: List<ReferenceItemModel>,
    publishers: List<PublisherModel>,
    countryDefaultCatalogs: List<CountryDefaultCatalog>,
) {
    private val publishersById: Map<String, PublisherModel> = publishers.associateBy { it.id }
    private val defaultPublishersByCountry: Map<String, Set<String>>
    private val refsByCountry: Map<String, List<ReferenceItemModel>> =
        referenceItems.groupBy { it.countryId?.value.orEmpty() }

    init {
        val map = mutableMapOf<String, MutableSet<String>>()
        for (cdc in countryDefaultCatalogs) {
            map.getOrPut(cdc.countryId) { mutableSetOf() }.add(cdc.publisherId)
        }
        defaultPublishersByCountry = map
    }

    fun findMatches(
        rawCode: String,
        allowedCountryIds: Set<String>,
        catalogSystem: String?,
    ): List<ReferenceItemModel> {
        val targetNorm = OmcNormalization.normalizeCatalogCode(rawCode, catalogSystem)
        if (targetNorm.isEmpty()) return emptyList()

        val candidateRefs =
            if (allowedCountryIds.isEmpty()) {
                referenceItems
            } else {
                allowedCountryIds.flatMap { cid -> refsByCountry[cid].orEmpty() }
            }
        if (candidateRefs.isEmpty()) return emptyList()

        val matchingSystemTokens = catalogSystem?.let { systemAliases(it) }.orEmpty()

        val refMatches = mutableListOf<ReferenceItemModel>()
        if (matchingSystemTokens.isNotEmpty()) {
            for (ref in candidateRefs) {
                val hasPublisherMatch =
                    ref.allCatalogs.any { c ->
                        publisherMatchesSystem(c.code, c.name, matchingSystemTokens) &&
                            OmcNormalization.normalizeCatalogCode(c.value, catalogSystem) == targetNorm
                    }
                if (hasPublisherMatch) refMatches.add(ref)
            }
            if (refMatches.isNotEmpty()) return refMatches
        }

        for (ref in candidateRefs) {
            val code = ref.catalogCode?.trim().orEmpty()
            if (code.isEmpty()) continue
            val allowedFallback =
                matchingSystemTokens.isEmpty() ||
                    hasExplicitPrefix(code, matchingSystemTokens) ||
                    isDefaultPublisherForCountry(ref.countryId?.value, matchingSystemTokens)
            if (allowedFallback && OmcNormalization.normalizeCatalogCode(code, catalogSystem) == targetNorm) {
                refMatches.add(ref)
            }
        }
        return refMatches
    }

    fun extractSystemCode(
        ref: ReferenceItemModel,
        catalogSystem: String?,
    ): String? {
        val tokens = catalogSystem?.let { systemAliases(it) }.orEmpty()
        if (tokens.isNotEmpty()) {
            val explicit =
                ref.allCatalogs.firstOrNull { c ->
                    publisherMatchesSystem(c.code, c.name, tokens)
                }
            if (explicit != null) return OmcNormalization.normalizeCatalogCode(explicit.value, catalogSystem)
        }
        val code = ref.catalogCode?.trim().orEmpty()
        if (code.isEmpty()) return null
        val allowedFallback =
            tokens.isEmpty() ||
                hasExplicitPrefix(code, tokens) ||
                isDefaultPublisherForCountry(ref.countryId?.value, tokens)
        return if (allowedFallback) OmcNormalization.normalizeCatalogCode(code, catalogSystem) else null
    }

    fun bestDisplayCode(
        ref: ReferenceItemModel,
        catalogSystem: String?,
    ): String? {
        val tokens = catalogSystem?.let { systemAliases(it) }.orEmpty()
        if (tokens.isNotEmpty()) {
            val explicit =
                ref.allCatalogs.firstOrNull { c ->
                    publisherMatchesSystem(c.code, c.name, tokens)
                }
            if (explicit != null) return "${explicit.code} ${explicit.value}".trim()
        }
        return ref.catalogCode
    }

    private fun isDefaultPublisherForCountry(
        countryId: String?,
        systemTokens: Set<String>,
    ): Boolean {
        if (countryId.isNullOrBlank()) return false
        val defaultPubIds = defaultPublishersByCountry[countryId].orEmpty()
        return defaultPubIds.any { pubId ->
            val pub = publishersById[pubId] ?: return@any false
            publisherMatchesSystem(pub.code, pub.name, systemTokens)
        }
    }

    private fun hasExplicitPrefix(
        rawCode: String,
        systemTokens: Set<String>,
    ): Boolean {
        val m = OmcNormalization.PUBLISHER_PREFIX_REGEX.matchEntire(rawCode.trim()) ?: return false
        return m.groupValues[1].lowercase() in systemTokens
    }

    private fun publisherMatchesSystem(
        pubCode: String,
        pubName: String,
        systemTokens: Set<String>,
    ): Boolean {
        val c = pubCode.trim().lowercase()
        val n = pubName.trim().lowercase()
        return c in systemTokens || n in systemTokens
    }

    private fun systemAliases(catalogSystem: String): Set<String> {
        val norm = catalogSystem.trim().lowercase()
        val aliasSet = OmcNormalization.PUBLISHER_ALIASES.entries.firstOrNull { (k, v) -> norm == k || norm in v }?.value
        return (aliasSet ?: emptySet()) + norm
    }
}

internal class OmcSetRangeMatcher(
    private val sets: List<CollectibleSetModel>,
    private val setMembersBySetId: Map<String, Set<String>>,
    private val referenceItemsById: Map<String, ReferenceItemModel>,
    private val catalogIndex: OmcStrictCatalogIndex,
) {
    fun findMatchingSets(
        range: OmcParsedRange,
        allowedCountryIds: Set<String>,
        catalogSystem: String?,
        expectedItemCount: Int?,
    ): List<OmcSetMatchCandidate> {
        val candidates = mutableListOf<OmcSetMatchCandidate>()
        for (set in sets) {
            val memberIds = setMembersBySetId[set.id].orEmpty()
            if (memberIds.size < 2) continue
            if (!matchesCountry(set, memberIds, allowedCountryIds)) continue

            val parsedNumbers = extractMemberNumbers(memberIds, range.prefix, catalogSystem)
            if (parsedNumbers.size < 2) continue

            val inRangeCount = parsedNumbers.count { it in range.startNum..range.endNum }
            val coverage = inRangeCount.toDouble() / memberIds.size.toDouble()
            val matchesEndpoints = parsedNumbers.min() == range.startNum && parsedNumbers.max() == range.endNum
            val matchesCount = expectedItemCount == null || abs(memberIds.size - expectedItemCount) <= 1

            if (matchesEndpoints && coverage >= 0.8 && matchesCount) {
                candidates.add(OmcSetMatchCandidate(set, inRangeCount, memberIds.size))
            }
        }

        if (candidates.size > 1 && expectedItemCount != null) {
            val exactCount = candidates.filter { it.totalMembers == expectedItemCount }
            if (exactCount.size == 1) return exactCount
        }
        return candidates
    }

    private fun matchesCountry(
        set: CollectibleSetModel,
        memberIds: Set<String>,
        allowedCountryIds: Set<String>,
    ): Boolean {
        if (allowedCountryIds.isEmpty()) return true
        val setCountry = set.countryId
        return if (!setCountry.isNullOrBlank()) {
            setCountry in allowedCountryIds
        } else {
            memberIds.all { id -> referenceItemsById[id]?.countryId?.value in allowedCountryIds }
        }
    }

    private fun extractMemberNumbers(
        memberIds: Set<String>,
        prefix: String,
        catalogSystem: String?,
    ): List<Int> =
        memberIds.mapNotNull { id ->
            val ref = referenceItemsById[id] ?: return@mapNotNull null
            val code = catalogIndex.extractSystemCode(ref, catalogSystem) ?: return@mapNotNull null
            val m = OmcNormalization.NUMERIC_CODE_REGEX.matchEntire(code) ?: return@mapNotNull null
            if (m.groupValues[1] != prefix) return@mapNotNull null
            m.groupValues[2].toIntOrNull()
        }
}
