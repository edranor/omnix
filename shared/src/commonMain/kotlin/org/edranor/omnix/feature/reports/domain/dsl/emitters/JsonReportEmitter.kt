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

package org.edranor.omnix.feature.reports.domain.dsl.emitters

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import org.edranor.omnix.core.serialization.AppJson
import org.edranor.omnix.feature.reports.domain.dsl.GalleryNode
import org.edranor.omnix.feature.reports.domain.dsl.KpiGridNode
import org.edranor.omnix.feature.reports.domain.dsl.OmnixReportAst
import org.edranor.omnix.feature.reports.domain.dsl.StockBookStripNode
import org.edranor.omnix.feature.reports.domain.dsl.TableNode

/**
 * Transforms an [OmnixReportAst] into a structured JSON representation.
 */
class JsonReportEmitter : StringReportEmitter {
    @Suppress("LongMethod", "CyclomaticComplexMethod")
    override suspend fun emit(ast: OmnixReportAst): String {
        val root =
            buildJsonObject {
                val hasInventoryManifest = ast.rawScope.containsKey("items")

                if (hasInventoryManifest) {
                    val reportMap = (ast.rawScope["report"] as? Map<*, *>) ?: emptyMap<Any, Any>()
                    val summaryMap = (ast.rawScope["summary"] as? Map<*, *>) ?: emptyMap<Any, Any>()
                    val currencyMap = (ast.rawScope["currency"] as? Map<*, *>) ?: emptyMap<Any, Any>()
                    val paramsMap = (ast.rawScope["parameters"] as? Map<*, *>) ?: emptyMap<Any, Any>()
                    val itemsList = (ast.rawScope["items"] as? List<*>) ?: emptyList<Any>()

                    putJsonObject("metadata") {
                        put("reportName", (reportMap["name"] ?: ast.title).toString())
                        put("category", reportMap["categoryName"]?.toString() ?: "")
                        putJsonObject("currency") {
                            put("code", currencyMap["code"]?.toString() ?: "USD")
                            put("symbol", currencyMap["symbol"]?.toString() ?: "$")
                        }
                        put("generatedAt", reportMap["generatedAt"]?.toString() ?: "")
                        put("itemCount", (summaryMap["totalItems"] as? Number)?.toInt() ?: itemsList.size)
                        putJsonObject("redacted") {
                            put("financials", paramsMap["redact_financials"] == true)
                            put("locations", paramsMap["redact_locations"] == true)
                            put("certNumbers", paramsMap["redact_cert_numbers"] == true)
                            put("privateNotes", paramsMap["redact_private_notes"] == true)
                        }
                    }

                    putJsonObject("summary") {
                        put("totalItems", (summaryMap["totalItems"] as? Number)?.toInt() ?: 0)
                        put("totalQuantity", (summaryMap["totalQuantity"] as? Number)?.toInt() ?: 0)
                        put("totalCurrentValue", (summaryMap["totalCurrentValue"] as? Number)?.toDouble() ?: 0.0)
                        put("totalPurchaseCost", (summaryMap["totalPurchaseCost"] as? Number)?.toDouble() ?: 0.0)
                        put("totalUnrealizedGain", (summaryMap["totalUnrealizedGain"] as? Number)?.toDouble() ?: 0.0)
                        put("totalRealizedGain", (summaryMap["totalRealizedGain"] as? Number)?.toDouble() ?: 0.0)
                        put("ownedCount", (summaryMap["ownedCount"] as? Number)?.toInt() ?: 0)
                        put("wantedCount", (summaryMap["wantedCount"] as? Number)?.toInt() ?: 0)
                        put("duplicateCount", (summaryMap["duplicateCount"] as? Number)?.toInt() ?: 0)
                        put("certifiedCount", (summaryMap["certifiedCount"] as? Number)?.toInt() ?: 0)
                    }

                    putJsonArray("items") {
                        for (rawItem in itemsList) {
                            val item = (rawItem as? Map<*, *>) ?: continue
                            add(
                                buildJsonObject {
                                    put("id", item["id"]?.toString() ?: "")
                                    put("referenceId", item["referenceId"]?.toString() ?: "")
                                    put("catalogCode", item["catalogCode"]?.toString() ?: "")
                                    put("title", item["title"]?.toString() ?: "")
                                    put("category", item["categoryName"]?.toString() ?: "")
                                    put("country", item["countryName"]?.toString() ?: "")
                                    put("issueYear", item["issueYear"]?.toString() ?: "")
                                    put("faceValue", item["faceValue"]?.toString() ?: "")
                                    put("status", item["status"]?.toString() ?: "")
                                    putJsonObject("condition") {
                                        put("code", item["conditionCode"]?.toString() ?: "")
                                        put("name", item["conditionName"]?.toString() ?: "")
                                    }
                                    put("quantity", (item["quantity"] as? Number)?.toInt() ?: 1)
                                    put("location", item["locationName"]?.toString() ?: "")

                                    putJsonObject("financials") {
                                        val pPrice = item["purchasePrice"] as? Number
                                        if (pPrice != null) put("purchasePrice", pPrice.toDouble()) else put("purchasePrice", JsonNull)
                                        val cValue = item["currentValue"] as? Number
                                        if (cValue != null) put("currentValue", cValue.toDouble()) else put("currentValue", JsonNull)
                                        val cAdd = item["costAdditional"] as? Number
                                        if (cAdd != null) put("additionalCost", cAdd.toDouble()) else put("additionalCost", JsonNull)
                                        val unGain = item["unrealizedGainLoss"] as? Number
                                        if (unGain != null) {
                                            put(
                                                "unrealizedGainLoss",
                                                unGain.toDouble(),
                                            )
                                        } else {
                                            put("unrealizedGainLoss", JsonNull)
                                        }
                                        val sPrice = item["soldPrice"] as? Number
                                        if (sPrice != null) put("soldPrice", sPrice.toDouble()) else put("soldPrice", JsonNull)
                                        val rGain = item["realizedGainLoss"] as? Number
                                        if (rGain != null) put("realizedGainLoss", rGain.toDouble()) else put("realizedGainLoss", JsonNull)
                                        val acqDate = item["acquisitionDate"]?.toString()
                                        if (!acqDate.isNullOrBlank()) put("acquisitionDate", acqDate) else put("acquisitionDate", JsonNull)
                                        val acqFrom = item["acquiredFrom"]?.toString()
                                        if (!acqFrom.isNullOrBlank()) put("acquiredFrom", acqFrom) else put("acquiredFrom", JsonNull)
                                    }

                                    putJsonObject("certification") {
                                        put("isCertified", item["isCertified"] == true)
                                        put("service", item["certService"]?.toString() ?: "")
                                        val cNum = item["certNumber"]?.toString()
                                        if (!cNum.isNullOrBlank()) put("certNumber", cNum) else put("certNumber", JsonNull)
                                        put("grade", item["certGrade"]?.toString() ?: "")
                                        val cUrl = item["certUrl"]?.toString()
                                        if (!cUrl.isNullOrBlank()) put("url", cUrl) else put("url", JsonNull)
                                    }

                                    putJsonObject("attributes") {
                                        val details = item["details"] as? Map<*, *>
                                        if (details != null) {
                                            for ((k, v) in details) {
                                                put(k.toString(), v?.toString() ?: "")
                                            }
                                        }
                                    }
                                },
                            )
                        }
                    }
                }

                put("title", ast.title)
                if (!ast.subtitle.isNullOrBlank()) {
                    put("subtitle", ast.subtitle)
                }
                put("theme", ast.theme)
                put("mode", ast.mode.name)

                val kpiGrids = ast.nodes.filterIsInstance<KpiGridNode>()
                if (kpiGrids.isNotEmpty()) {
                    putJsonArray("kpis") {
                        for (grid in kpiGrids) {
                            for (card in grid.cards) {
                                add(
                                    buildJsonObject {
                                        put("label", card.label)
                                        put("value", card.value)
                                        if (card.helperText != null) {
                                            put("helperText", card.helperText)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                val tables = ast.nodes.filterIsInstance<TableNode>()
                if (tables.isNotEmpty()) {
                    putJsonArray("tables") {
                        for (table in tables) {
                            add(
                                buildJsonObject {
                                    putJsonArray("columns") {
                                        for (col in table.columns) {
                                            add(
                                                buildJsonObject {
                                                    put("header", col.header)
                                                    put("align", col.align.name)
                                                    if (col.widthPercentage != null) {
                                                        put("widthPercentage", col.widthPercentage)
                                                    }
                                                },
                                            )
                                        }
                                    }
                                    putJsonArray("rows") {
                                        for (row in table.rows) {
                                            add(
                                                buildJsonArray {
                                                    for (cell in row.cells) {
                                                        add(JsonPrimitive(cell))
                                                    }
                                                },
                                            )
                                        }
                                    }
                                    if (table.totalRow != null) {
                                        putJsonArray("totalRow") {
                                            for (cell in table.totalRow.cells) {
                                                add(JsonPrimitive(cell))
                                            }
                                        }
                                    }
                                },
                            )
                        }
                    }
                }

                val galleries = ast.nodes.filterIsInstance<GalleryNode>()
                if (galleries.isNotEmpty()) {
                    putJsonArray("galleries") {
                        for (gallery in galleries) {
                            for (card in gallery.cards) {
                                add(
                                    buildJsonObject {
                                        put("id", card.id)
                                        put("title", card.title)
                                        if (card.subtitle != null) put("subtitle", card.subtitle)
                                        if (card.imagePath != null) put("image", card.imagePath)
                                        if (card.badge != null) put("badge", card.badge)
                                        if (card.tags.isNotEmpty()) {
                                            putJsonArray("tags") {
                                                for (tag in card.tags) add(JsonPrimitive(tag))
                                            }
                                        }
                                        if (card.attributes.isNotEmpty()) {
                                            putJsonObject("attributes") {
                                                for ((k, v) in card.attributes) put(k, v)
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                val strips = ast.nodes.filterIsInstance<StockBookStripNode>()
                if (strips.isNotEmpty()) {
                    putJsonArray("stockBookStrips") {
                        for (strip in strips) {
                            add(
                                buildJsonObject {
                                    put("location", strip.locationName ?: "")
                                    put("rowNumber", strip.rowNumber)
                                    put("widthMm", strip.rowWidthMm)
                                    put("heightMm", strip.stripHeightMm)
                                    put("isCard", strip.isCard)
                                    putJsonArray("cells") {
                                        for (cell in strip.cells) {
                                            add(
                                                buildJsonObject {
                                                    put("line1", cell.line1)
                                                    put("line2", cell.line2)
                                                    put("line3", cell.line3)
                                                    put("widthMm", cell.widthMm)
                                                    if (cell.qrSvg != null) put("qrSvg", cell.qrSvg)
                                                },
                                            )
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        return AppJson.encodeToString(kotlinx.serialization.json.JsonObject.serializer(), root)
    }
}
