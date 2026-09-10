package org.edranor.omnix.feature.catalog.domain.usecase

import kotlinx.coroutines.flow.firstOrNull
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.data.insertImage
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.ToolExecutor
import org.edranor.omnix.feature.catalog.presentation.ToolUpdateHelper
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

class ExecuteToolUseCase(
    private val toolExecutor: ToolExecutor,
    private val repository: ReferenceItemsRepository,
) {
    suspend fun execute(
        tool: CustomTool,
        item: ReferenceItemModel,
    ): ExecuteToolResult {
        val response = toolExecutor.execute(tool, item) ?: return ExecuteToolResult(null, null, null)

        var errorMessage = response.errorMessage
        var displayMessage = response.displayMessage
        var updatedItem: ReferenceItemModel? = null

        val updates =
            if (response.action == "UPDATE_ITEM") {
                response.updates
            } else if (response.action == "UPDATE_ITEMS") {
                response.bulkUpdates?.get(item.id)
            } else {
                null
            }

        if (updates != null) {
            val intermediateItem = ToolUpdateHelper.applyUpdates(item, updates)

            val detailsJsonObject =
                kotlinx.serialization.json.JsonObject(
                    intermediateItem.details.mapValues { kotlinx.serialization.json.JsonPrimitive(it.value) },
                )
            val detailsJsonString = detailsJsonObject.toString()

            repository.updateReferenceItem(
                id = intermediateItem.id,
                title = intermediateItem.title,
                issueYear = intermediateItem.issueYear,
                issueDate = intermediateItem.issueDate,
                issueDateNum = intermediateItem.issueDateNum,
                faceValue = intermediateItem.faceValue,
                faceValueNum = intermediateItem.faceValueNum,
                denominationId = intermediateItem.denominationId?.value,
                detailsJson = detailsJsonString,
                majorVariantRootSourceId = intermediateItem.majorVariantRootSourceId?.value,
                majorVariantRootSourceRef = intermediateItem.majorVariantRootSourceRef,
                minorVariantRootSourceId = intermediateItem.minorVariantRootSourceId?.value,
                minorVariantRootSourceRef = intermediateItem.minorVariantRootSourceRef,
                overprintRootSourceId = intermediateItem.overprintRootSourceId?.value,
                overprintRootSourceRef = intermediateItem.overprintRootSourceRef,
                catalogs = intermediateItem.allCatalogs,
            )

            errorMessage = processNewImage(intermediateItem, updates, errorMessage)

            updatedItem = repository.getReferenceItemById(item.id).firstOrNull()
        }

        return ExecuteToolResult(errorMessage, displayMessage, updatedItem)
    }

    private suspend fun processNewImage(
        intermediateItem: ReferenceItemModel,
        updates: Map<String, String>,
        currentErrorMessage: String?,
    ): String? {
        val newImageBase64 = updates["new_image_base64"] ?: return currentErrorMessage
        val isStamp =
            intermediateItem.categoryId?.value?.contains("stamp", ignoreCase = true) == true ||
                intermediateItem.categoryCode?.contains("stamp", ignoreCase = true) == true ||
                intermediateItem.categoryName?.contains("stamp", ignoreCase = true) == true
        val isAltImage = isStamp && updates["new_image_is_alt_image"] == "1"

        return try {
            @OptIn(ExperimentalEncodingApi::class)
            val imageBytes = Base64.decode(newImageBase64)
            repository.insertImage(
                itemId = intermediateItem.id,
                imageData = imageBytes,
                isPrimary = false,
                isAltImage = if (isAltImage) 1L else 0L,
                sortOrder = 0,
            )
            currentErrorMessage
        } catch (e: Exception) {
            currentErrorMessage?.let { "$it\nFailed to process returned image: ${e.message}" }
                ?: "Failed to process returned image: ${e.message}"
        }
    }
}

data class ExecuteToolResult(
    val errorMessage: String?,
    val displayMessage: String?,
    val updatedItem: ReferenceItemModel?,
)
