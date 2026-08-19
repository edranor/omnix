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

@file:Suppress("ktlint:standard:max-line-length", "MaxLineLength")

package org.edranor.timbrix.exporter

import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonPrimitive
import org.edranor.timbrix.feature.catalog.data.PublishersRepository
import org.edranor.timbrix.feature.catalog.domain.PublisherModel
import org.edranor.timbrix.feature.catalog.domain.ReferenceItemModel
import org.edranor.timbrix.feature.referencedata.data.CategoriesRepository
import org.edranor.timbrix.feature.referencedata.data.CountriesRepository
import org.edranor.timbrix.feature.referencedata.data.DataSourcesRepository
import org.edranor.timbrix.feature.referencedata.domain.CategoryModel

/**
 * Represents the category metadata serialized in the CSV export headers.
 * This metadata allows Timbrix to correctly recreate or map the category
 * when importing the CSV into another database.
 */
@Serializable
data class ExportCategoryModel(
    val category: CategoryModel,
    val defaultCatalog: PublisherModel?,
)

/**
 * Handles exporting a list of [ReferenceItemModel]s to a Timbrix-formatted CSV string.
 * The exported CSV includes a header section with database version, source, and category
 * metadata (JSON-encoded) to ensure seamless imports. Dynamic reference data (Countries,
 * Sources, Denominations) are exported alongside the items' details.
 */
class CsvExporter(
    private val categoriesRepository: CategoriesRepository,
    private val countriesRepository: CountriesRepository,
    private val dataSourcesRepository: DataSourcesRepository,
    private val publishersRepository: PublishersRepository,
    private val databaseSettingsRepository: org.edranor.timbrix.data.repository.DatabaseSettingsRepository,
) {
    suspend fun exportCsv(
        items: List<ReferenceItemModel>,
        categoryId: String,
    ): String {
        val categoryName = categoriesRepository.getAllCategories().first().find { it.id == categoryId }?.name ?: "Unknown"

        val allKeys = items.flatMap { it.details.keys }.distinct().sorted()

        val header =
            mutableListOf("Id", "Title", "Category", "Country", "Denomination", "Source", "Year", "Issue Date", "Face Value", "Catalog Codes")
        header.addAll(allKeys)
        header.addAll(listOf("timbrix_category", "timbrix_country", "timbrix_denomination", "timbrix_source"))

        val sb = StringBuilder()
        sb.appendLine("Source:Timbrix")
        sb.appendLine("Version:1.0")
        sb.appendLine("DbSchemaVersion:${org.edranor.timbrix.database.TimbrixDatabase.Schema.version}")
        sb.appendLine("Category:$categoryName")

        val settingsMap = databaseSettingsRepository.getAllSettings()
        if (settingsMap.isNotEmpty()) {
            val settingsJson = Json.encodeToString(settingsMap)
            sb.appendLine("SystemSettings:$settingsJson")
        }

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

        val publishers = publishersRepository.getAllPublishers().first()
        val publisherMap = publishers.associateBy { it.id }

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

            for (key in allKeys) {
                row.add(item.details[key]?.jsonPrimitive?.content ?: "")
            }

            val exportCategory =
                category?.let {
                    ExportCategoryModel(it, it.defaultCatalogId?.let { id -> publisherMap[id] })
                }
            row.add(exportCategory?.let { Json.encodeToString(it) } ?: "")
            row.add(country?.let { Json.encodeToString(it) } ?: "")
            row.add(denomination?.let { Json.encodeToString(it) } ?: "")
            row.add(source?.let { Json.encodeToString(it) } ?: "")

            sb.appendLine(row.joinToString(",") { escape(it) })
        }

        return sb.toString()
    }
}
