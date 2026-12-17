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

package org.edranor.omnix.feature.api

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import org.edranor.omnix.core.eventbus.AppEventBus
import org.edranor.omnix.core.eventbus.OpenItemEvent
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.serialization.AppJson
import org.edranor.omnix.exporter.OmnixExportData
import org.edranor.omnix.feature.catalog.domain.CatalogReference
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.importer.ColnectPageItemInput
import org.edranor.omnix.importer.ColnectQuickJsImporter
import java.net.URI
import java.util.Base64

@Serializable
internal data class ColnectLookupMatch(
    val referenceItemId: String,
    val sourceRef: String? = null,
    val title: String? = null,
    val subject: String? = null,
    val categoryName: String? = null,
    val hasImages: Boolean = false,
    val catalogCodes: List<String> = emptyList(),
)

@Serializable
internal data class ColnectLookupResponse(
    val success: Boolean,
    val colnectId: String? = null,
    val exists: Boolean = false,
    val matches: List<ColnectLookupMatch> = emptyList(),
    val error: String? = null,
)

@Serializable
internal data class ColnectClipImageInput(
    val imageUrl: String? = null,
    val imageBase64: String? = null,
    val filename: String? = null,
    val caption: String? = null,
)

@Serializable
internal data class ColnectClipItemRequest(
    val pageUrl: String = "",
    val category: String? = null,
    val title: String? = null,
    val fields: Map<String, String> = emptyMap(),
    val imageUrls: List<String> = emptyList(),
    val images: List<ColnectClipImageInput> = emptyList(),
    val mode: String = MODE_CREATE,
    val targetReferenceItemId: String? = null,
    val openInOmnix: Boolean = true,
    val edit: Boolean = true,
) {
    companion object {
        const val MODE_CREATE = "create"
        const val MODE_UPDATE_MISSING = "update_missing"
        const val MODE_OVERWRITE = "overwrite"
    }
}

@Serializable
internal data class ColnectClipItemResponse(
    val success: Boolean,
    val action: String? = null,
    val referenceItemId: String? = null,
    val title: String? = null,
    val imagesAdded: Int = 0,
    val message: String? = null,
    val error: String? = null,
)

private data class ResolvedClipOutcome(
    val statusCode: Int,
    val action: String? = null,
    val referenceItemId: String? = null,
    val title: String? = null,
    val error: String? = null,
)

/**
 * Handles Colnect lookup and single-item create/update operations for [JvmEmbeddedApiServer].
 */
internal class ColnectApiHandler(
    private val referenceItemsRepository: ReferenceItemsRepository?,
    private val imageRepository: ImageRepository,
    private val colnectImporter: ColnectQuickJsImporter?,
    private val appEventBus: AppEventBus?,
    private val onBringToFront: (() -> Unit)?,
    private val publishersRepository: PublishersRepository? = null,
    private val imageUrlFetcher: (String) -> ByteArray = { url -> URI(url).toURL().openStream().use { it.readBytes() } },
) {
    private val json = AppJson

    fun lookup(urlOrId: String?): Pair<Int, ColnectLookupResponse> {
        val repo =
            referenceItemsRepository
                ?: return HTTP_SERVICE_UNAVAILABLE to
                    ColnectLookupResponse(success = false, error = "Catalog repository is unavailable")

        val colnectId = extractColnectId(urlOrId)
        if (colnectId == null) {
            return HTTP_BAD_REQUEST to
                ColnectLookupResponse(success = false, error = "Provide a valid Colnect item URL or numeric ID")
        }

        val matches = findMatchesByColnectId(colnectId, repo)
        return HTTP_OK to
            ColnectLookupResponse(
                success = true,
                colnectId = colnectId,
                exists = matches.isNotEmpty(),
                matches = matches,
            )
    }

    suspend fun clipItem(request: ColnectClipItemRequest): Pair<Int, ColnectClipItemResponse> {
        val repo = referenceItemsRepository
        val importer = colnectImporter
        if (repo == null || importer == null) {
            return HTTP_SERVICE_UNAVAILABLE to
                ColnectClipItemResponse(success = false, error = "Colnect importer is unavailable")
        }

        val validationError = validateClipRequest(request)
        if (validationError != null) {
            return HTTP_BAD_REQUEST to ColnectClipItemResponse(success = false, error = validationError)
        }

        val mode = request.mode.trim().lowercase()
        val pageInput =
            ColnectPageItemInput(
                pageUrl = request.pageUrl.trim(),
                category = request.category?.trim()?.takeIf { it.isNotEmpty() },
                title = request.title?.trim()?.takeIf { it.isNotEmpty() },
                fields = request.fields,
            )

        val outcome =
            when (mode) {
                ColnectClipItemRequest.MODE_UPDATE_MISSING ->
                    handleUpdateMissing(request, pageInput, repo, importer)
                else ->
                    handleCreateOrOverwrite(mode, pageInput, repo, importer)
            }

        if (outcome.statusCode != HTTP_OK || outcome.referenceItemId == null) {
            return outcome.statusCode to
                ColnectClipItemResponse(success = false, error = outcome.error ?: "Failed to clip Colnect item")
        }

        val imagesAdded = attachImages(outcome.referenceItemId, request)
        if (request.openInOmnix) {
            notifyOpenReferenceItem(outcome.referenceItemId, request.edit)
        }

        return HTTP_OK to
            ColnectClipItemResponse(
                success = true,
                action = outcome.action,
                referenceItemId = outcome.referenceItemId,
                title = outcome.title,
                imagesAdded = imagesAdded,
                message = "Colnect item ${outcome.action} successfully",
            )
    }

    private fun validateClipRequest(request: ColnectClipItemRequest): String? {
        val mode = request.mode.trim().lowercase()
        if (mode !in ALLOWED_MODES) {
            return "Invalid mode '$mode'. Expected create, update_missing, or overwrite"
        }
        val hasContent =
            request.pageUrl.isNotBlank() || !request.title.isNullOrBlank() || request.fields.isNotEmpty()
        return if (!hasContent) "Provide pageUrl, title, or fields" else null
    }

    private suspend fun handleUpdateMissing(
        request: ColnectClipItemRequest,
        pageInput: ColnectPageItemInput,
        repo: ReferenceItemsRepository,
        importer: ColnectQuickJsImporter,
    ): ResolvedClipOutcome {
        val targetItem = resolveTargetItemForUpdate(request, repo)
        if (targetItem.error != null) {
            return targetItem
        }
        val existingId =
            targetItem.referenceItemId
                ?: return handleCreateOrOverwrite(ColnectClipItemRequest.MODE_CREATE, pageInput, repo, importer)

        val existing =
            repo.getReferenceItemByIdSync(existingId)
                ?: return ResolvedClipOutcome(HTTP_NOT_FOUND, error = "Target reference item not found: $existingId")

        val incoming =
            parseSingleExportItem(pageInput, importer)
                ?: return ResolvedClipOutcome(HTTP_BAD_REQUEST, error = "Failed to normalize Colnect page item")

        mergeMissingFields(existing, incoming, repo)
        appEventBus?.notifyReferenceItemUpdated(existing.id)
        val refreshed = repo.getReferenceItemByIdSync(existing.id) ?: existing
        return ResolvedClipOutcome(
            statusCode = HTTP_OK,
            action = "updated",
            referenceItemId = refreshed.id,
            title = refreshed.title ?: refreshed.subject,
        )
    }

    private fun resolveTargetItemForUpdate(
        request: ColnectClipItemRequest,
        repo: ReferenceItemsRepository,
    ): ResolvedClipOutcome {
        val explicitId = request.targetReferenceItemId?.trim()?.takeIf { it.isNotEmpty() }
        if (explicitId != null) {
            return ResolvedClipOutcome(HTTP_OK, referenceItemId = explicitId)
        }
        val colnectId = extractColnectId(request.pageUrl) ?: return ResolvedClipOutcome(HTTP_OK)
        val matches = findMatchesByColnectId(colnectId, repo)
        return when {
            matches.isEmpty() -> ResolvedClipOutcome(HTTP_OK)
            matches.size == 1 -> ResolvedClipOutcome(HTTP_OK, referenceItemId = matches.first().referenceItemId)
            else ->
                ResolvedClipOutcome(
                    statusCode = HTTP_CONFLICT,
                    error = "Multiple Omnix items match Colnect ID $colnectId; specify targetReferenceItemId",
                )
        }
    }

    private suspend fun handleCreateOrOverwrite(
        mode: String,
        pageInput: ColnectPageItemInput,
        repo: ReferenceItemsRepository,
        importer: ColnectQuickJsImporter,
    ): ResolvedClipOutcome {
        val incoming =
            parseSingleExportItem(pageInput, importer)
                ?: return ResolvedClipOutcome(HTTP_BAD_REQUEST, error = "Failed to normalize Colnect page item")

        val sourceRef = incoming.dataSourceItemId ?: extractColnectId(pageInput.pageUrl)
        val existedBefore = sourceRef != null && findExactOrGroupMatchIds(sourceRef, repo).isNotEmpty()

        val result =
            importer.importPageItem(
                item = pageInput,
                notifyOnCompletion = true,
                skipExisting = (mode == ColnectClipItemRequest.MODE_CREATE),
            )

        if (result.errors.isNotEmpty()) {
            return ResolvedClipOutcome(HTTP_BAD_REQUEST, error = result.errors.joinToString("; "))
        }

        val resolvedId =
            sourceRef?.let { findExactOrGroupMatchIds(it, repo).firstOrNull() }
                ?: extractColnectId(pageInput.pageUrl)?.let { findMatchesByColnectId(it, repo).firstOrNull()?.referenceItemId }

        val resolvedItem = resolvedId?.let { repo.getReferenceItemByIdSync(it) }
        val action =
            when {
                mode == ColnectClipItemRequest.MODE_CREATE && existedBefore -> "existing"
                existedBefore -> "updated"
                else -> "created"
            }

        return if (resolvedId != null) {
            ResolvedClipOutcome(
                statusCode = HTTP_OK,
                action = action,
                referenceItemId = resolvedId,
                title = resolvedItem?.title ?: resolvedItem?.subject ?: incoming.title ?: incoming.subject,
            )
        } else {
            ResolvedClipOutcome(HTTP_INTERNAL_ERROR, error = "Item imported but could not be resolved in catalog")
        }
    }

    private suspend fun parseSingleExportItem(
        pageInput: ColnectPageItemInput,
        importer: ColnectQuickJsImporter,
    ): ReferenceItemModel? {
        val jsonContent = importer.convertPageItemToOmnixJson(pageInput).getOrNull() ?: return null
        return try {
            val exportData = json.decodeFromString(OmnixExportData.serializer(), jsonContent)
            exportData.items.firstOrNull()?.item
        } catch (e: Exception) {
            OmnixLogger.e("ColnectApiHandler", "Failed to parse OmnixExportData: ${e.message}", e)
            null
        }
    }

    private suspend fun mergeMissingFields(
        existing: ReferenceItemModel,
        incoming: ReferenceItemModel,
        repo: ReferenceItemsRepository,
    ) {
        val mergedDetails = existing.details.toMutableMap()
        for ((key, value) in incoming.details) {
            if (value.isNotBlank() && mergedDetails[key].isNullOrBlank()) {
                mergedDetails[key] = value
            }
        }
        val mergedCatalogs =
            if (publishersRepository != null) {
                mergeCatalogReferences(existing.allCatalogs, incoming.allCatalogs, publishersRepository)
            } else {
                null
            }

        repo.updateReferenceItem(
            id = existing.id,
            title = existing.title?.takeIf { it.isNotBlank() } ?: incoming.title,
            subject = existing.subject?.takeIf { it.isNotBlank() } ?: incoming.subject,
            issueYear = existing.issueYear ?: incoming.issueYear,
            issueDate = existing.issueDate?.takeIf { it.isNotBlank() } ?: incoming.issueDate,
            issueDateNum = existing.issueDateNum ?: incoming.issueDateNum,
            faceValue = existing.faceValue?.takeIf { it.isNotBlank() } ?: incoming.faceValue,
            faceValueNum = existing.faceValueNum ?: incoming.faceValueNum,
            faceValueInscription =
                existing.faceValueInscription?.takeIf { it.isNotBlank() } ?: incoming.faceValueInscription,
            additionalText = existing.additionalText?.takeIf { it.isNotBlank() } ?: incoming.additionalText,
            denominationId = existing.denominationId?.value,
            detailsJson = json.encodeToString(mergedDetails),
            catalogs = mergedCatalogs,
            countryId = existing.countryId?.value,
            updateVariants = false,
            sectionId = existing.sectionId,
            updateSection = false,
        )
    }

    private fun mergeCatalogReferences(
        existing: List<CatalogReference>,
        incoming: List<CatalogReference>,
        publishersRepo: PublishersRepository,
    ): List<CatalogReference> {
        val seen = existing.map { "${it.name.lowercase()}|${it.value.lowercase()}" }.toMutableSet()
        val combined = existing.toMutableList()
        for (ref in incoming) {
            val key = "${ref.name.lowercase()}|${ref.value.lowercase()}"
            if (seen.add(key)) {
                val publisherId = publishersRepo.getOrCreatePublisher(code = ref.code, name = ref.name)
                combined.add(ref.copy(code = publisherId))
            }
        }
        return combined
    }

    private fun attachImages(
        referenceItemId: String,
        request: ColnectClipItemRequest,
    ): Int {
        val inputs =
            request.images +
                request.imageUrls
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .map { ColnectClipImageInput(imageUrl = it) }

        if (inputs.isEmpty()) return 0

        val existingImages = imageRepository.getImagesListForReferenceItem(referenceItemId)
        val existingFilenames = existingImages.mapNotNull { it.originalFilename?.lowercase() }.toMutableSet()
        var nextSort = (existingImages.maxOfOrNull { it.sortOrder } ?: -1L) + 1L
        var hasPrimary = existingImages.any { it.isPrimary == 1L }
        var added = 0

        for ((index, img) in inputs.withIndex()) {
            val filename = resolveImageFilename(img, index)
            if (existingFilenames.contains(filename.lowercase())) continue
            val bytes = decodeOrFetchImageBytes(img) ?: continue

            imageRepository.insertImage(
                itemId = referenceItemId,
                imageData = bytes,
                originalFilename = filename,
                caption = img.caption,
                isPrimary = !hasPrimary,
                isAltImage = if (hasPrimary) 1L else 0L,
                sortOrder = nextSort,
            )
            hasPrimary = true
            nextSort += 1L
            existingFilenames.add(filename.lowercase())
            added += 1
        }
        return added
    }

    private fun resolveImageFilename(
        img: ColnectClipImageInput,
        index: Int,
    ): String {
        val explicit = img.filename?.trim()?.takeIf { it.isNotEmpty() }
        if (explicit != null) return explicit
        val fromUrl =
            img.imageUrl
                ?.substringBefore('?')
                ?.substringAfterLast('/')
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
        return fromUrl ?: "colnect_image_${index + 1}.jpg"
    }

    private fun decodeOrFetchImageBytes(img: ColnectClipImageInput): ByteArray? {
        return try {
            val b64 = img.imageBase64?.trim()?.takeIf { it.isNotEmpty() }
            if (b64 != null) {
                val clean = if (b64.contains(",")) b64.substringAfter(",") else b64
                Base64.getDecoder().decode(clean)
            } else {
                val url = img.imageUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return null
                imageUrlFetcher(url)
            }
        } catch (e: Exception) {
            OmnixLogger.w("ColnectApiHandler", "Skipping image (${img.imageUrl ?: img.filename}): ${e.message}")
            null
        }
    }

    private fun notifyOpenReferenceItem(
        referenceItemId: String,
        openEditDialog: Boolean,
    ) {
        appEventBus?.notifyOpenItem(
            OpenItemEvent(
                referenceItemId = referenceItemId,
                inventoryItemId = null,
                openEditDialog = openEditDialog,
                requestId = System.nanoTime(),
            ),
        )
        onBringToFront?.invoke()
    }

    private fun findMatchesByColnectId(
        colnectId: String,
        repo: ReferenceItemsRepository,
    ): List<ColnectLookupMatch> {
        val itemIds = findExactOrGroupMatchIds(colnectId, repo)
        return itemIds.mapNotNull { id ->
            val item = repo.getReferenceItemByIdSync(id) ?: return@mapNotNull null
            val hasImages = imageRepository.getImagesListForReferenceItem(id).isNotEmpty()
            val codes = item.allCatalogs.map { "${it.code}:${it.value}" }.ifEmpty { listOfNotNull(item.catalogCode) }
            ColnectLookupMatch(
                referenceItemId = item.id,
                sourceRef = item.dataSourceItemId,
                title = item.title,
                subject = item.subject,
                categoryName = item.categoryName,
                hasImages = hasImages,
                catalogCodes = codes,
            )
        }
    }

    private fun findExactOrGroupMatchIds(
        colnectIdOrRef: String,
        repo: ReferenceItemsRepository,
    ): List<String> {
        val sourceIds = resolveColnectSourceIds(repo)
        val matchedItemIds = LinkedHashSet<String>()
        val groupPrefix = "${colnectIdOrRef}_"

        for (sourceId in sourceIds) {
            repo.getReferenceItemIdBySource(sourceId, colnectIdOrRef)?.let { matchedItemIds.add(it) }
            val matchingRefs =
                repo.getAllDataSourceItemIdsForDataSource(sourceId)
                    .filter { ref -> ref == colnectIdOrRef || ref.startsWith(groupPrefix) }
            matchingRefs
                .mapNotNull { ref -> repo.getReferenceItemIdBySource(sourceId, ref) }
                .forEach { matchedItemIds.add(it) }
        }
        return matchedItemIds.toList()
    }

    private fun resolveColnectSourceIds(repo: ReferenceItemsRepository): List<String> {
        val ids =
            repo.getAllDataSources()
                .filter { source ->
                    source.id.equals(COLNECT_SOURCE_ID, ignoreCase = true) ||
                        source.code.equals("colnect", ignoreCase = true) ||
                        source.name.equals("colnect", ignoreCase = true)
                }.map { it.id }
        return ids.ifEmpty { listOf(COLNECT_SOURCE_ID) }
    }

    companion object {
        private const val COLNECT_SOURCE_ID = "src_colnect"
        private const val HTTP_OK = 200
        private const val HTTP_BAD_REQUEST = 400
        private const val HTTP_NOT_FOUND = 404
        private const val HTTP_CONFLICT = 409
        private const val HTTP_INTERNAL_ERROR = 500
        private const val HTTP_SERVICE_UNAVAILABLE = 503

        private val ALLOWED_MODES =
            setOf(
                ColnectClipItemRequest.MODE_CREATE,
                ColnectClipItemRequest.MODE_UPDATE_MISSING,
                ColnectClipItemRequest.MODE_OVERWRITE,
            )

        private val DIGITS_REGEX = Regex("\\d+")

        internal fun extractColnectId(urlOrId: String?): String? {
            if (urlOrId.isNullOrBlank()) return null
            val cleaned = urlOrId.trim().substringBefore('?').substringBefore('#').trimEnd('/')
            if (cleaned.isEmpty() || cleaned == "0") return null
            val lastSegment = cleaned.substringAfterLast('/')
            return DIGITS_REGEX.find(lastSegment)?.value
        }
    }
}
