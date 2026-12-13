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
 * Evaluates custom user-provided JavaScript scripts in QuickJS to parse custom CSV data
 * into JSON for ingestion by [OmnixJsonImporter].
 *
 * @param jsonImporter The JSON importer instance used to store parsed items.
 * @param scriptContent User-defined JavaScript code to execute.
 */
class CustomQuickJsImporter(
    private val jsonImporter: OmnixJsonImporter,
    private val scriptContent: String,
) {
    /**
     * Executes the custom script in QuickJS and imports the produced JSON data.
     *
     * @param content Raw CSV text content.
     * @param fileName File name of the import data.
     * @param notifyOnCompletion Whether to notify the event bus on completion.
     * @param excludeSoldInventory Whether sold inventory items should be omitted when processing OCF output.
     * @param skipExisting Whether existing items in the database should be skipped instead of updated.
     * @param onProgress Optional callback reporting import progress.
     * @return [ImportResult] containing imported item counts and any error diagnostics.
     */
    suspend fun importCsv(
        content: String,
        fileName: String,
        notifyOnCompletion: Boolean = true,
        excludeSoldInventory: Boolean = false,
        skipExisting: Boolean = false,
        onProgress: ((imported: Int, total: Int, stage: String) -> Unit)? = null,
    ): ImportResult {
        onProgress?.invoke(0, 0, "Executing custom preprocessor...")
        var jsonContent = ""
        var js: QuickJs? = null
        try {
            js = QuickJs.create(kotlinx.coroutines.Dispatchers.Default)
            js.evaluate<Any>(OcfScript.SCRIPT)
            js.evaluate<Any>(ColnectScript.SCRIPT)
            js.evaluate<Any>(scriptContent)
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
            js.evaluate<Any>("var inputCsvStr = $jsStringLiteral;")
            val evalCode =
                """
                if (typeof processCsvContents === 'function') {
                    processCsvContents(inputCsvStr);
                } else if (typeof processColnectCsvContents === 'function') {
                    processColnectCsvContents(inputCsvStr);
                } else {
                    JSON.stringify({ error: "No entry point found: define processCsvContents or processColnectCsvContents" });
                }
                """.trimIndent()
            jsonContent = js.evaluate<String>(evalCode)
            if (OcfQuickJsImporter.isOcfFormat(jsonContent)) {
                val ocfLiteral = Json.encodeToString(jsonContent)
                val optionsJson =
                    buildJsonObject {
                        put("excludeSoldInventory", excludeSoldInventory)
                    }.toString()
                js.evaluate<Any>("var rawOcfStr = $ocfLiteral;")
                js.evaluate<Any>("var ocfOptions = $optionsJson;")
                jsonContent = js.evaluate<String>("processOcfContents(rawOcfStr, ocfOptions)")
            }
        } catch (e: Exception) {
            OmnixLogger.e("CustomQuickJsImporter", "QuickJS error: ${e.message}", e)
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
