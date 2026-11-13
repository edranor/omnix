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

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.feature.catalog.domain.ImageRightsStatus

/**
 * Pluggable Numista REST API v3 catalog resolver.
 *
 * Strict copyright hygiene: every reference photo URL returned from Numista is flagged as
 * [ImageRightsStatus.THIRD_PARTY_RESTRICTED] so it is never eligible for Storefront upload or preview.
 */
class NumistaReferenceResolver(
    private val httpClient: HttpClient,
    private val apiKeyProvider: () -> String,
    private val baseUrl: String = DEFAULT_BASE_URL,
) : CollectibleReferenceResolver {
    override val resolverId: String = "numista"

    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

    override suspend fun search(
        draft: SanitizedIntakeDraft,
        categoryCode: String,
    ): List<IntakeMatchCandidate> {
        val apiKey = apiKeyProvider().trim()
        if (apiKey.isBlank()) return emptyList()

        val numistaCategory =
            when {
                categoryCode.contains("banknote", ignoreCase = true) -> "banknote"
                categoryCode.contains("exonumia", ignoreCase = true) ||
                    categoryCode.contains("token", ignoreCase = true) ||
                    categoryCode.contains("medal", ignoreCase = true) -> "exonumia"
                categoryCode.contains("coin", ignoreCase = true) -> "coin"
                else -> "coin"
            }

        val query = buildNumistaQuery(draft)
        if (query.isBlank()) return emptyList()

        return try {
            val response =
                httpClient.get("$baseUrl/types") {
                    header("Numista-API-Key", apiKey)
                    parameter("q", query)
                    parameter("category", numistaCategory)
                    parameter("count", 10)
                }

            if (!response.status.isSuccess()) {
                OmnixLogger.w("NumistaResolver", "Search failed with status ${response.status.value}")
                return emptyList()
            }

            val bodyText: String = response.body()
            val decoded = json.decodeFromString(NumistaSearchResponse.serializer(), bodyText)
            decoded.types.mapIndexed { idx, type ->
                IntakeMatchCandidate(
                    id = "numista_${type.id}",
                    source = CatalogSource.NUMISTA,
                    title = type.title.takeIf { it.isNotBlank() },
                    countryName = type.issuer?.name,
                    issueYear = draft.issueYear ?: type.minYear?.toLong(),
                    faceValue = draft.faceValue,
                    faceValueNum = draft.faceValueNum,
                    catalogCode = "N#${type.id}",
                    publisherCodes = listOf("N" to "N#${type.id}"),
                    primaryImageUrl = type.obverseThumbnail,
                    altImageUrl = type.reverseThumbnail,
                    referenceImageRights = ImageRightsStatus.THIRD_PARTY_RESTRICTED,
                    score = 90 - idx,
                )
            }
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            throw e
        } catch (e: Exception) {
            OmnixLogger.w("NumistaResolver", "Numista search error: ${e.message}")
            emptyList()
        }
    }

    override suspend fun fetchDetails(externalId: String): ResolvedCatalogReference? {
        val apiKey = apiKeyProvider().trim()
        if (apiKey.isBlank()) return null

        val numericId = externalId.removePrefix("numista_").trim()
        if (numericId.isBlank()) return null

        return try {
            val response =
                httpClient.get("$baseUrl/types/$numericId") {
                    header("Numista-API-Key", apiKey)
                }
            if (!response.status.isSuccess()) {
                OmnixLogger.w("NumistaResolver", "Details failed with status ${response.status.value}")
                return null
            }

            val bodyText: String = response.body()
            val detail = json.decodeFromString(NumistaTypeDetailResponse.serializer(), bodyText)
            val publisherCodes =
                buildList {
                    add("N" to "N#${detail.id}")
                    detail.references.forEach { ref ->
                        val rawCode = ref.catalogue?.code?.uppercase()?.trim().orEmpty()
                        val num = ref.number?.trim().orEmpty()
                        if (rawCode.isNotEmpty() && num.isNotEmpty()) {
                            val pub = if (rawCode == "SP") "S" else rawCode
                            val formatted =
                                when (pub) {
                                    "KM", "Y" -> "$pub# $num"
                                    "S" -> "S.$num"
                                    else -> "$pub $num"
                                }
                            add(pub to formatted)
                        }
                    }
                }.distinct()

            val specs =
                buildMap {
                    detail.composition?.text?.takeIf { it.isNotBlank() }?.let { put("Composition", it) }
                    detail.weight?.let { put("Weight", "$it g") }
                    detail.size?.let { put("Diameter", "$it mm") }
                    detail.shape?.takeIf { it.isNotBlank() }?.let { put("Shape", it) }
                    detail.edge?.let { e ->
                        val edgeStr = listOfNotNull(e.type, e.description).filter { it.isNotBlank() }.joinToString(" — ")
                        if (edgeStr.isNotBlank()) put("Edge", edgeStr)
                    }
                }

            val refUrls = listOfNotNull(detail.obverse?.picture, detail.reverse?.picture).filter { it.isNotBlank() }

            ResolvedCatalogReference(
                sourceId = "numista",
                sourceItemId = detail.id.toString(),
                title = detail.title.takeIf { it.isNotBlank() },
                countryName = detail.issuer?.name,
                minYear = detail.minYear?.toLong(),
                maxYear = detail.maxYear?.toLong(),
                faceValue = detail.value?.text,
                faceValueNum = detail.value?.numericValue,
                sectionName = detail.ruler.firstOrNull()?.name,
                publisherCodes = publisherCodes,
                specs = specs,
                referenceImageUrls = refUrls,
                imageRightsStatus = ImageRightsStatus.THIRD_PARTY_RESTRICTED,
            )
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            throw e
        } catch (e: Exception) {
            OmnixLogger.w("NumistaResolver", "Numista details error: ${e.message}")
            null
        }
    }

    private fun buildNumistaQuery(draft: SanitizedIntakeDraft): String {
        val parts =
            listOfNotNull(
                draft.countryName,
                draft.faceValue,
                draft.issueYear?.toString(),
                draft.title,
                draft.catalogNumber,
            )
        return parts.joinToString(" ").ifBlank { draft.rawInput }
    }

    @Serializable
    private data class NumistaSearchResponse(
        val count: Int = 0,
        val types: List<NumistaSearchTypeDto> = emptyList(),
    )

    @Serializable
    private data class NumistaSearchTypeDto(
        val id: Long,
        val title: String = "",
        val issuer: NumistaIssuerDto? = null,
        @SerialName("min_year") val minYear: Int? = null,
        @SerialName("max_year") val maxYear: Int? = null,
        @SerialName("obverse_thumbnail") val obverseThumbnail: String? = null,
        @SerialName("reverse_thumbnail") val reverseThumbnail: String? = null,
    )

    @Serializable
    private data class NumistaTypeDetailResponse(
        val id: Long,
        val title: String = "",
        val issuer: NumistaIssuerDto? = null,
        @SerialName("min_year") val minYear: Int? = null,
        @SerialName("max_year") val maxYear: Int? = null,
        val value: NumistaValueDto? = null,
        val composition: NumistaCompositionDto? = null,
        val weight: Double? = null,
        val size: Double? = null,
        val shape: String? = null,
        val edge: NumistaEdgeDto? = null,
        val ruler: List<NumistaRulerDto> = emptyList(),
        val references: List<NumistaReferenceDto> = emptyList(),
        val obverse: NumistaFaceDto? = null,
        val reverse: NumistaFaceDto? = null,
    )

    @Serializable
    private data class NumistaIssuerDto(val name: String = "")

    @Serializable
    private data class NumistaValueDto(
        val text: String? = null,
        @SerialName("numeric_value") val numericValue: Double? = null,
    )

    @Serializable
    private data class NumistaCompositionDto(val text: String? = null)

    @Serializable
    private data class NumistaEdgeDto(
        val type: String? = null,
        val description: String? = null,
    )

    @Serializable
    private data class NumistaRulerDto(val name: String = "")

    @Serializable
    private data class NumistaReferenceDto(
        val catalogue: NumistaCatalogueDto? = null,
        val number: String? = null,
    )

    @Serializable
    private data class NumistaCatalogueDto(val code: String? = null)

    @Serializable
    private data class NumistaFaceDto(val picture: String? = null)

    companion object {
        const val DEFAULT_BASE_URL = "https://api.numista.com/api/v3"
    }
}
