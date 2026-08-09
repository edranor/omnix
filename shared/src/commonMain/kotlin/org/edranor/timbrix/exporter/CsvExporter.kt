package org.edranor.timbrix.exporter

import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonPrimitive
import org.edranor.timbrix.feature.catalog.domain.ReferenceItemModel
import org.edranor.timbrix.feature.referencedata.data.CategoriesRepository
import org.edranor.timbrix.feature.referencedata.data.CountriesRepository
import org.edranor.timbrix.feature.referencedata.data.DataSourcesRepository

class CsvExporter(
    private val categoriesRepository: CategoriesRepository,
    private val countriesRepository: CountriesRepository,
    private val dataSourcesRepository: DataSourcesRepository,
) {
    suspend fun exportCsv(
        items: List<ReferenceItemModel>,
        categoryId: String,
    ): String {
        val categoryName = categoriesRepository.getAllCategories().first().find { it.id == categoryId }?.name ?: "Unknown"

        val allKeys = items.flatMap { it.details.keys }.distinct().sorted()

        val header =
            mutableListOf("Id", "Title", "Category", "Country", "Denomination", "Source", "Year", "Issue Date", "Face Value", "Catalog Codes", "timbrix_category", "timbrix_country", "timbrix_denomination", "timbrix_source")
        header.addAll(allKeys)

        val sb = StringBuilder()
        sb.appendLine("Source:Timbrix")
        sb.appendLine("Version:1.0")
        sb.appendLine("Category:$categoryName")

        // Escape CSV value
        fun escape(value: String): String {
            if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
                return "\"" + value.replace("\"", "\"\"") + "\""
            }
            return value
        }

        sb.appendLine(header.joinToString(",") { escape(it) })

        val categories = categoriesRepository.getAllCategories().first()
        val categoryMap = categories.associateBy { it.id }

        val countries = countriesRepository.getAllCountries().first()
        val countryMap = countries.associateBy { it.id }

        val denominations = countriesRepository.getAllDenominations().first()
        val denominationMap = denominations.associateBy { it.id }

        val dataSources = dataSourcesRepository.getAllDataSources().first()
        val dataSourceMap = dataSources.associateBy { it.id }

        for (item in items) {
            val row = mutableListOf<String>()
            row.add(item.id)
            row.add(item.title)

            val category = categoryMap[item.categoryId]
            row.add(category?.name ?: "")

            val country = countryMap[item.countryId]
            row.add(country?.name ?: "")

            val denomination = denominationMap[item.denominationId]
            row.add(denomination?.name ?: "")

            val source = dataSourceMap[item.sourceId]
            row.add(source?.name ?: "")

            row.add(item.issueYear?.toString() ?: "")
            row.add(item.issueDate ?: "")
            row.add(item.faceValue ?: "")
            row.add(item.allCatalogs.joinToString(", ") { "${it.code}:${it.value}" })

            row.add(category?.let { Json.encodeToString(it) } ?: "")
            row.add(country?.let { Json.encodeToString(it) } ?: "")
            row.add(denomination?.let { Json.encodeToString(it) } ?: "")
            row.add(source?.let { Json.encodeToString(it) } ?: "")

            for (key in allKeys) {
                row.add(item.details[key]?.jsonPrimitive?.content ?: "")
            }

            sb.appendLine(row.joinToString(",") { escape(it) })
        }

        return sb.toString()
    }
}
