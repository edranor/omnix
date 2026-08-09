package org.edranor.timbrix.exporter

import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonPrimitive
import org.edranor.timbrix.feature.catalog.domain.ReferenceItemModel
import org.edranor.timbrix.feature.referencedata.data.CategoriesRepository
import org.edranor.timbrix.feature.referencedata.data.CountriesRepository

class CsvExporter(
    private val categoriesRepository: CategoriesRepository,
    private val countriesRepository: CountriesRepository,
) {
    suspend fun exportCsv(
        items: List<ReferenceItemModel>,
        categoryId: String,
    ): String {
        val categoryName = categoriesRepository.getAllCategories().first().find { it.id == categoryId }?.name ?: "Unknown"

        val allKeys = items.flatMap { it.details.keys }.distinct().sorted()

        val header =
            mutableListOf("Id", "Title", "Country", "timbrix_country", "Year", "Issue Date", "Face Value", "Catalog Codes")
        header.addAll(allKeys)

        val sb = StringBuilder()
        sb.appendLine("Source:Timbrix")
        sb.appendLine("Category:$categoryName")

        // Escape CSV value
        fun escape(value: String): String {
            if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
                return "\"" + value.replace("\"", "\"\"") + "\""
            }
            return value
        }

        sb.appendLine(header.joinToString(",") { escape(it) })

        val countries = countriesRepository.getAllCountries().first()
        val countryMap = countries.associateBy { it.id }

        for (item in items) {
            val row = mutableListOf<String>()
            row.add(item.id)
            row.add(item.title)

            val country = countryMap[item.countryId]
            row.add(country?.name ?: "")
            row.add(country?.let { Json.encodeToString(it) } ?: "")
            row.add(item.issueYear?.toString() ?: "")
            row.add(item.issueDate ?: "")
            row.add(item.faceValue ?: "")
            row.add(item.allCatalogs.joinToString(", ") { "${it.code}:${it.value}" })

            for (key in allKeys) {
                row.add(item.details[key]?.jsonPrimitive?.content ?: "")
            }

            sb.appendLine(row.joinToString(",") { escape(it) })
        }

        return sb.toString()
    }
}
