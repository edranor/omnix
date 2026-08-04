package org.edranor.timbrix.shared.importer

// import removed
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.edranor.timbrix.shared.db.TimbrixDatabase
import org.edranor.timbrix.shared.domain.CatalogItemModel
import org.edranor.timbrix.shared.domain.CatalogItemsRepository
import org.edranor.timbrix.shared.domain.CatalogsRepository
import org.edranor.timbrix.shared.domain.CategoriesRepository
import org.edranor.timbrix.shared.domain.CountriesRepository
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

data class ImportResult(
    val importedCount: Int,
    val errors: List<String>,
)

class ColnectImporter(private val database: TimbrixDatabase) {
    private val categoriesRepository = CategoriesRepository(database)
    private val catalogsRepository = CatalogsRepository(database)
    private val countriesRepository = CountriesRepository(database)
    private val catalogItemsRepository = CatalogItemsRepository(database)

    internal fun sanitizeValue(input: String): String {
        var cleaned = input
        // Decode common HTML entities first (Colnect uses &amp;, &quot;, &lt;, &gt;)
        cleaned =
            cleaned.replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
        // Replace <br> or <br/> with space
        cleaned = cleaned.replace(Regex("(?i)<br\\s*/?>"), " ")
        // Strip HTML tags
        cleaned = cleaned.replace(Regex("<[^>]*>"), "")
        // Strip BBCode tags
        cleaned = cleaned.replace(Regex("\\[/?.*?\\]"), "")
        // Clean up excessive spaces
        cleaned = cleaned.replace(Regex("\\s{2,}"), " ").trim()
        return cleaned
    }

    @OptIn(ExperimentalUuidApi::class)
    fun importCsv(
        rawContent: String,
        fileName: String,
    ): ImportResult {
        val errors = mutableListOf<String>()

        val headerStartIndex = rawContent.indexOf("Name,Country,Series")
        if (headerStartIndex == -1) {
            val msg = "Error: Could not find Colnect CSV header in $fileName"
            return ImportResult(0, listOf(msg))
        }

        val footerStartIndex = rawContent.indexOf("\"END of Colnect list")

        val validCsvContent =
            if (footerStartIndex != -1) {
                rawContent.substring(headerStartIndex, footerStartIndex).trim()
            } else {
                rawContent.substring(headerStartIndex).trim()
            }

        val rows = CsvParser.parseCsvWithHeader(validCsvContent)
        var importedCount = 0

        val firstLine = rawContent.substringBefore("\n").lowercase()
        val (categoryId, categoryName) =
            when {
                firstLine.contains("coins on colnect") -> "coins" to "Coins"
                firstLine.contains("banknotes on colnect") -> "banknotes" to "Banknotes"
                firstLine.contains("stamps on colnect") -> "stamps" to "Stamps"
                fileName.contains("_coins_", ignoreCase = true) -> "coins" to "Coins" // fallback
                fileName.contains("_banknotes_", ignoreCase = true) -> "banknotes" to "Banknotes" // fallback
                else -> "stamps" to "Stamps" // ultimate fallback
            }

        val knownCatalogs =
            mapOf(
                "Sg" to "Stanley Gibbons",
                "Sn" to "Scott",
                "Mi" to "Michel",
                "Yt" to "Yvert et Tellier",
                "Un" to "Unificato",
                "Scc" to "Sassone",
                "Afa" to "AFA",
                "Zum" to "Zumstein",
            )

        // Wrapping everything in a transaction is CRITICAL for bulk performance
        catalogItemsRepository.transaction {
            categoriesRepository.ensureCategoryExists(categoryId, categoryName)

            val catalogIdMap = mutableMapOf<String, String>()
            knownCatalogs.forEach { (code, name) ->
                catalogIdMap[code] = catalogsRepository.getOrCreateCatalog(code, name)
            }

            for (rowMap in rows) {
                val name = sanitizeValue(rowMap["Name"] ?: "Unknown Item")
                val countryName = sanitizeValue(rowMap["Country"]?.takeIf { it.isNotBlank() } ?: "Unknown Country")
                val countryId = countriesRepository.getOrCreateCountry(countryName)

                val issuedOn = sanitizeValue(rowMap["Issued on"] ?: "")
                var formattedFaceValue = rowMap["FaceValue"]?.replace("*", " x ")
                formattedFaceValue = formattedFaceValue?.replace("+", " + ")

                val rawCurrency = rowMap["Currency"]
                val link = rowMap["Link"] ?: ""

                val faceValue =
                    if (!formattedFaceValue.isNullOrBlank()) {
                        if (!rawCurrency.isNullOrBlank()) {
                            val symbol = rawCurrency.substringBefore(" - ")
                            if (formattedFaceValue.contains(" + ")) {
                                formattedFaceValue.split(" + ").joinToString(" + ") { "$it$symbol" }
                            } else {
                                "$formattedFaceValue$symbol"
                            }
                        } else {
                            formattedFaceValue
                        }
                    } else {
                        null
                    }

                val issueYear = Regex("\\d{4}").find(issuedOn)?.value?.toLongOrNull()
                val colnectId = link.substringAfterLast("/").takeIf { it.isNotBlank() }

                val rawCatalogCodes = rowMap["Catalog Codes"] ?: ""

                val majorRoot = rowMap["Parent Item"]?.takeIf { it != "0" && it.isNotBlank() }
                val minorRoot = rowMap["Variant"]?.takeIf { it != "0" && it.isNotBlank() }
                val overprintRoot = rowMap["Overprint Variant"]?.takeIf { it != "0" && it.isNotBlank() }

                val detailsJson =
                    buildJsonObject {
                        rowMap.forEach { (key, value) ->
                            val excludedKeys =
                                listOf(
                                    "Name", "Country", "Issued on", "FaceValue", "Currency", "Link", "List",
                                    "Quantity", "Condition", "Public Note", "Private Note", "Catalog Codes",
                                    "Parent Item", "Variant", "Overprint Variant",
                                )
                            if (value.isNotBlank() && key !in excludedKeys) {
                                put(key, sanitizeValue(value))
                            }
                        }
                    }

                val model =
                    CatalogItemModel(
                        id = Uuid.random().toString(),
                        categoryId = categoryId,
                        countryId = countryId,
                        countryName = countryName,
                        countryShortName = null,
                        title = name,
                        issueYear = issueYear,
                        issueDate = issuedOn,
                        faceValue = faceValue,
                        colnectId = colnectId,
                        majorVariantRootColnectId = majorRoot,
                        minorVariantRootColnectId = minorRoot,
                        overprintRootColnectId = overprintRoot,
                        catalogCode = null,
                        defaultCatalogName = null,
                        details = detailsJson,
                    )

                try {
                    catalogItemsRepository.insertCatalogItem(model)

                    if (rawCatalogCodes.isNotBlank()) {
                        rawCatalogCodes.split(",").forEach { codePair ->
                            val parts = codePair.split(":")
                            if (parts.size == 2) {
                                val catCodeId = parts[0].trim()
                                val catCodeVal = parts[1].trim()

                                // Ensure the catalog exists in case it's a new unknown one
                                val catId =
                                    catalogIdMap.getOrPut(catCodeId) {
                                        val fallbackName = knownCatalogs[catCodeId] ?: catCodeId
                                        catalogsRepository.getOrCreateCatalog(catCodeId, fallbackName)
                                    }

                                catalogItemsRepository.insertCatalogCode(model.id, catId, catCodeVal)
                            }
                        }
                    }

                    importedCount++
                } catch (e: Exception) {
                    errors.add("Skipping item '$name' (Colnect ID: $colnectId) - ${e.message}")
                }
            }
        }

        return ImportResult(importedCount, errors)
    }
}
