package org.edranor.omnix.importer

import com.dokar.quickjs.QuickJs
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
 * Preprocesses Colnect CSV records using embedded QuickJS JavaScript runtime
 * before passing the resulting structured JSON to [OmnixJsonImporter].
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
        var jsonContent = ""
        var js: QuickJs? = null
        try {
            js = QuickJs.create(kotlinx.coroutines.Dispatchers.Default)
            js.evaluate<Any>(OcfScript.SCRIPT)
            js.evaluate<Any>(ColnectScript.SCRIPT)
            val inputObjects =
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put("filename", fileName)
                            put("content", content)
                        },
                    )
                }.toString()

            val jsStringLiteral = Json.encodeToString(inputObjects)
            val optionsLiteral = if (includeVariants) "{\"includeVariants\": true}" else "{\"includeVariants\": false}"
            js.evaluate<Any>("var inputCsvStr = $jsStringLiteral;")
            jsonContent = js.evaluate<String>("processColnectCsvContents(inputCsvStr, $optionsLiteral)")
        } catch (e: Exception) {
            OmnixLogger.e("ColnectQuickJsImporter", "QuickJS error: ${e.message}", e)
            return ImportResult(0, listOf("QuickJS error: ${e.message}"))
        } finally {
            js?.close()
        }

        if (jsonContent.isNotBlank()) {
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
                    val errorMsg =
                        (errorElement as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
                            ?: errorElement?.toString()
                            ?: "JS processing failed"
                    ImportResult(0, listOf(errorMsg))
                } else {
                    jsonImporter.importJson(
                        jsonContent,
                        notifyOnCompletion = notifyOnCompletion,
                        skipExisting = skipExisting,
                        onProgress = onProgress,
                    )
                }
            } catch (e: Exception) {
                ImportResult(0, listOf("JS processing failed: ${e.message}"))
            }
        }
        return ImportResult(0, listOf("JS processing failed"))
    }
}
