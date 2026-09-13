package org.edranor.omnix.importer

import com.dokar.quickjs.QuickJs
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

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
     * @return [ImportResult] containing imported item count and diagnostic messages.
     */
    suspend fun importCsv(
        content: String,
        fileName: String,
    ): ImportResult {
        var jsonContent = ""
        var js: QuickJs? = null
        try {
            js = QuickJs.create(kotlinx.coroutines.Dispatchers.Default)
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
            js.evaluate<Any>("var inputCsvStr = $jsStringLiteral;")
            jsonContent = js.evaluate<String>("processColnectCsvContents(inputCsvStr)")
        } catch (e: Exception) {
            println("QuickJS error: ${e.message}")
            return ImportResult(0, listOf("QuickJS error: ${e.message}"))
        } finally {
            js?.close()
        }

        if (jsonContent.isNotBlank() && !jsonContent.contains("\"error\":")) {
            return jsonImporter.importJson(jsonContent)
        }
        return ImportResult(0, listOf("JS processing failed"))
    }
}
