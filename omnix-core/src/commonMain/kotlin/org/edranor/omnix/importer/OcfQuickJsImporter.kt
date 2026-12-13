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

package org.edranor.omnix.importer

import com.dokar.quickjs.QuickJs
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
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
 * Preprocesses Omnix Common Format (OCF) JSON feeds using embedded QuickJS JavaScript runtime
 * before passing the resulting structured JSON to [OmnixJsonImporter].
 *
 * @param jsonImporter The [OmnixJsonImporter] instance used to persist parsed items.
 */
class OcfQuickJsImporter(
    private val jsonImporter: OmnixJsonImporter,
) {
    /**
     * Executes the embedded OCF parsing script in QuickJS and imports the produced JSON.
     *
     * @param content Raw OCF JSON content.
     * @param fileName Original file name used for fallback resolution.
     * @param notifyOnCompletion Whether to notify the event bus on completion.
     * @param excludeSoldInventory Whether sold inventory items should be omitted during catalog import.
     * @param skipExisting Whether existing items in the database should be skipped instead of updated.
     * @param includeVariants Whether variant items should be included when importing.
     * @param onProgress Optional callback reporting import progress.
     * @return [ImportResult] containing imported item count and diagnostic messages.
     */
    suspend fun importOcf(
        content: String,
        fileName: String,
        notifyOnCompletion: Boolean = true,
        excludeSoldInventory: Boolean = false,
        skipExisting: Boolean = false,
        includeVariants: Boolean = true,
        onProgress: ((imported: Int, total: Int, stage: String) -> Unit)? = null,
    ): ImportResult {
        onProgress?.invoke(0, 0, "Preprocessing catalog data...")
        var jsonContent = ""
        var js: QuickJs? = null
        try {
            js = QuickJs.create(kotlinx.coroutines.Dispatchers.Default)
            js.evaluate<Any>(OcfScript.SCRIPT)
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
            js.evaluate<Any>("var inputStr = $jsStringLiteral;")
            val optionsLiteral =
                buildJsonObject {
                    put("excludeSoldInventory", excludeSoldInventory)
                    put("includeVariants", includeVariants)
                }.toString()
            jsonContent = js.evaluate<String>("processOcfContents(inputStr, $optionsLiteral)")
        } catch (e: Exception) {
            OmnixLogger.e("OcfQuickJsImporter", "QuickJS error: ${e.message}", e)
            return ImportResult(0, listOf("QuickJS error: ${e.message}"))
        } finally {
            js?.close()
        }

        if (jsonContent.isBlank()) {
            return ImportResult(0, listOf("OCF processing failed"))
        }

        val preflightErrors = extractOcfErrors(jsonContent)
        if (preflightErrors != null) {
            return ImportResult(0, preflightErrors)
        }

        return try {
            jsonImporter.importJson(
                jsonContent,
                notifyOnCompletion = notifyOnCompletion,
                skipExisting = skipExisting,
                onProgress = onProgress,
            )
        } catch (e: Exception) {
            ImportResult(0, listOf("OCF processing failed: ${e.message}"))
        }
    }

    private fun extractOcfErrors(jsonContent: String): List<String>? =
        try {
            val element = Json.parseToJsonElement(jsonContent)
            val errorElement = (element as? JsonObject)?.get("error")
            val hasError =
                when {
                    errorElement == null || errorElement is JsonNull -> false
                    errorElement is JsonPrimitive && errorElement.booleanOrNull == false -> false
                    else -> true
                }
            if (!hasError) {
                null
            } else {
                val errorsList =
                    (element as? JsonObject)
                        ?.get("errors")
                        ?.let { it as? JsonArray }
                        ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.takeIf { s -> s.isNotBlank() } }
                        .orEmpty()
                val errorMsg =
                    (errorElement as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
                        ?: errorElement?.toString()
                        ?: "OCF processing failed"
                errorsList.ifEmpty { listOf(errorMsg) }
            }
        } catch (e: Exception) {
            listOf("OCF processing failed: ${e.message}")
        }

    companion object {
        /**
         * Detects whether a given JSON string conforms to the Omnix Common/Catalog Format (OCF)
         * rather than native Omnix archive format.
         */
        fun isOcfFormat(content: String): Boolean {
            val trimmed = content.trim()
            if (!trimmed.startsWith("{")) return false

            val root = runCatching { Json.parseToJsonElement(trimmed) as? JsonObject }.getOrNull() ?: return false

            // Native Omnix exports have dbSchemaVersion
            if ("dbSchemaVersion" in root) return false

            val format =
                (root["format"] as? JsonPrimitive)?.contentOrNull
                    ?: ((root["header"] as? JsonObject)?.get("format") as? JsonPrimitive)?.contentOrNull

            return format == "omnix_common_v1" || format == "omnix_catalog_v1"
        }
    }
}
