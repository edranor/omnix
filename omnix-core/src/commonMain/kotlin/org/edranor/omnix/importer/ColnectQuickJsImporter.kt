package org.edranor.omnix.importer

import com.dokar.quickjs.QuickJs
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import org.edranor.omnix.core.logging.OmnixLogger

/**
 * Structured payload representing a single item scraped from a Colnect item webpage.
 *
 * @property pageUrl Canonical URL of the Colnect item page.
 * @property category Optional category name (inferred from [pageUrl] when null or blank).
 * @property title Optional item title scraped from the page header.
 * @property fields Raw label-to-value metadata pairs scraped from the Colnect item detail list.
 */
@Serializable
data class ColnectPageItemInput(
    val pageUrl: String,
    val category: String? = null,
    val title: String? = null,
    val fields: Map<String, String> = emptyMap(),
)

/**
 * Preprocesses Colnect CSV records and single Colnect webpage items using the embedded QuickJS
 * JavaScript runtime before passing the resulting structured JSON to [OmnixJsonImporter].
 *
 * @param jsonImporter The [OmnixJsonImporter] instance used to persist parsed items.
 */
class ColnectQuickJsImporter(
    private val jsonImporter: OmnixJsonImporter,
) {
    /**
     * Executes the embedded Colnect parsing script in QuickJS and imports the produced JSON.
     *
     * @param content Raw CSV text content.
     * @param fileName Original file name used for fallback metadata resolution.
     * @param notifyOnCompletion Whether to notify the event bus on completion.
     * @param skipExisting Whether existing items in the database should be skipped instead of updated.
     * @param includeVariants Whether variant rows should be included when importing.
     * @param onProgress Optional callback reporting import progress.
     * @return [ImportResult] containing imported item count and diagnostic messages.
     */
    suspend fun importCsv(
        content: String,
        fileName: String,
        notifyOnCompletion: Boolean = true,
        skipExisting: Boolean = false,
        includeVariants: Boolean = true,
        onProgress: ((imported: Int, total: Int, stage: String) -> Unit)? = null,
    ): ImportResult {
        onProgress?.invoke(0, 0, "Preprocessing Colnect CSV...")
        val inputObjects =
            buildJsonArray {
                add(
                    buildJsonObject {
                        put("filename", fileName)
                        put("content", content)
                    },
                )
            }.toString()

        val jsonResult =
            evaluateColnectScript(
                functionName = "processColnectCsvContents",
                inputPayload = inputObjects,
                includeVariants = includeVariants,
            )

        return importProcessedJson(
            jsonResult = jsonResult,
            notifyOnCompletion = notifyOnCompletion,
            skipExisting = skipExisting,
            onProgress = onProgress,
        )
    }

    /**
     * Converts a single scraped Colnect webpage item into canonical Omnix JSON without persisting it.
     *
     * @param item Scraped Colnect webpage item data.
     * @param includeVariants Whether variant metadata should be included.
     * @return [Result] containing the Omnix JSON string on success, or an error on failure.
     */
    suspend fun convertPageItemToOmnixJson(
        item: ColnectPageItemInput,
        includeVariants: Boolean = true,
    ): Result<String> {
        val inputPayload = Json.encodeToString(item)
        val rawResult =
            evaluateColnectScript(
                functionName = "processColnectPageItem",
                inputPayload = inputPayload,
                includeVariants = includeVariants,
            )
        return rawResult.fold(
            onSuccess = { jsonContent ->
                val errorMsg = extractJsonError(jsonContent)
                if (errorMsg != null) {
                    Result.failure(IllegalArgumentException(errorMsg))
                } else {
                    Result.success(jsonContent)
                }
            },
            onFailure = { Result.failure(it) },
        )
    }

    /**
     * Converts and imports a single scraped Colnect webpage item into the catalog database.
     *
     * @param item Scraped Colnect webpage item data.
     * @param notifyOnCompletion Whether to notify the event bus on completion.
     * @param skipExisting Whether existing items in the database should be skipped instead of updated.
     * @param includeVariants Whether variant metadata should be included.
     * @return [ImportResult] containing imported item count and diagnostic messages.
     */
    suspend fun importPageItem(
        item: ColnectPageItemInput,
        notifyOnCompletion: Boolean = true,
        skipExisting: Boolean = false,
        includeVariants: Boolean = true,
    ): ImportResult {
        val jsonResult = convertPageItemToOmnixJson(item, includeVariants = includeVariants)
        return importProcessedJson(
            jsonResult = jsonResult,
            notifyOnCompletion = notifyOnCompletion,
            skipExisting = skipExisting,
            onProgress = null,
        )
    }

    private suspend fun evaluateColnectScript(
        functionName: String,
        inputPayload: String,
        includeVariants: Boolean,
    ): Result<String> {
        var js: QuickJs? = null
        return try {
            js = QuickJs.create(kotlinx.coroutines.Dispatchers.Default)
            js.evaluate<Any>(OcfScript.SCRIPT)
            js.evaluate<Any>(ColnectScript.SCRIPT)
            val jsStringLiteral = Json.encodeToString(inputPayload)
            val optionsLiteral = if (includeVariants) "{\"includeVariants\": true}" else "{\"includeVariants\": false}"
            js.evaluate<Any>("var colnectInputStr = $jsStringLiteral;")
            val jsonContent = js.evaluate<String>("$functionName(colnectInputStr, $optionsLiteral)")
            if (jsonContent.isBlank()) {
                Result.failure(IllegalStateException("JS processing failed"))
            } else {
                Result.success(jsonContent)
            }
        } catch (e: Exception) {
            OmnixLogger.e("ColnectQuickJsImporter", "QuickJS error: ${e.message}", e)
            Result.failure(IllegalStateException("QuickJS error: ${e.message}", e))
        } finally {
            js?.close()
        }
    }

    private suspend fun importProcessedJson(
        jsonResult: Result<String>,
        notifyOnCompletion: Boolean,
        skipExisting: Boolean,
        onProgress: ((imported: Int, total: Int, stage: String) -> Unit)?,
    ): ImportResult {
        val jsonContent =
            jsonResult.getOrElse { error ->
                return ImportResult(0, listOf(error.message ?: "JS processing failed"))
            }

        val errorMsg = extractJsonError(jsonContent)
        if (errorMsg != null) {
            return ImportResult(0, listOf(errorMsg))
        }

        return try {
            jsonImporter.importJson(
                jsonContent,
                notifyOnCompletion = notifyOnCompletion,
                skipExisting = skipExisting,
                onProgress = onProgress,
            )
        } catch (e: Exception) {
            ImportResult(0, listOf("JS processing failed: ${e.message}"))
        }
    }

    private fun extractJsonError(jsonContent: String): String? {
        return try {
            val element = Json.parseToJsonElement(jsonContent)
            val errorElement = if (element is JsonObject) element["error"] else null
            val hasError =
                when {
                    errorElement == null || errorElement is JsonNull -> false
                    errorElement is JsonPrimitive && errorElement.booleanOrNull == false -> false
                    else -> true
                }
            if (hasError) {
                (errorElement as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: errorElement?.toString()
                    ?: "JS processing failed"
            } else {
                null
            }
        } catch (e: Exception) {
            "JS processing failed: ${e.message}"
        }
    }
}
