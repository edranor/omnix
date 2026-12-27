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

package org.edranor.omnix.exporter

import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.domain.repository.DatabaseSettingsRepository
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.DataSourcesRepository

/**
 * Represents the category metadata serialized in the CSV export headers.
 * This metadata allows Omnix to correctly recreate or map the category
 * when importing the CSV into another database.
 */
@Serializable
data class ExportCategoryModel(
    val category: CategoryModel,
    val defaultCatalog: PublisherModel? = null,
)

/**
 * Handles exporting a list of [ReferenceItemModel]s to a Omnix-formatted CSV string.
 * The exported CSV includes a header section with database version, source, and category
 * metadata (JSON-encoded) to ensure seamless imports. Dynamic reference data (Countries,
 * Sources, Denominations) are exported alongside the items' details.
 */
class CsvExporter(
    private val categoriesRepository: CategoriesRepository,
    private val countriesRepository: CountriesRepository,
    private val dataSourcesRepository: DataSourcesRepository,
    private val publishersRepository: PublishersRepository,
    private val databaseSettingsRepository: DatabaseSettingsRepository,
) {
    /**
     * Exports a list of reference items for a specific category into an Omnix formatted CSV string.
     *
     * @param items List of reference items to export.
     * @param categoryId Unique identifier of the items' category.
     * @param redactionOptions Controls exclusion of potentially copyright-sensitive third-party fields.
     * @param includeImages Whether to preserve image filename/URL metadata in details columns.
     * @param onProgress Optional callback to report CSV export formatting progress.
     * @return Formatted CSV string containing headers, metadata, and row records.
     */
    suspend fun exportCsv(
        items: List<ReferenceItemModel>,
        categoryId: String,
        redactionOptions: ExportRedactionOptions = ExportRedactionOptions.INCLUDE_ALL,
        includeImages: Boolean = true,
        onProgress: ((current: Int, total: Int, message: String) -> Unit)? = null,
    ): String {
        onProgress?.invoke(0, items.size, "Preparing CSV export...")
        val categoryName = categoriesRepository.getAllCategories().first().find { it.id == categoryId }?.name ?: "Unknown"

        val sanitizedItems =
            ExportItemSanitizer.sanitizeBatch(
                items = items,
                options = redactionOptions,
                includeImages = includeImages,
            ).items

        val allKeys = sanitizedItems.flatMap { it.details.keys }.distinct().sorted()

        val header =
            mutableListOf("Id", "Title", "Category", "Country", "Denomination", "Source", "Year", "Issue Date", "Face Value", "Catalog Codes")
        header.addAll(allKeys)
        header.addAll(listOf("omnix_category", "omnix_country", "omnix_denomination", "omnix_source"))

        val sb = StringBuilder()
        sb.appendLine("Source:Omnix")
        sb.appendLine("Version:1.0")
        sb.appendLine("DbSchemaVersion:${org.edranor.omnix.database.OmnixDatabase.Schema.version}")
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

        val total = sanitizedItems.size
        for ((index, item) in sanitizedItems.withIndex()) {
            onProgress?.invoke(index + 1, total, "Formatting row ${index + 1} of $total...")
            val row = mutableListOf<String>()
            row.add(item.id)
            row.add(item.displayTitle)

            val category = item.categoryId?.value?.let { categoryMap[it] }
            row.add(category?.name ?: "")

            val country = item.countryId?.value?.let { countryMap[it] }
            row.add(country?.name ?: "")

            val denomination = item.denominationId?.value?.let { denominationMap[it] }
            row.add(denomination?.name ?: "")

            val source =
                if (redactionOptions.includeSourceRefs) {
                    item.sourceId?.value?.let { dataSourceMap[it] }
                } else {
                    null
                }
            row.add(source?.name ?: "")

            row.add(item.issueYear?.toString() ?: "")
            row.add(item.issueDate ?: "")
            row.add(item.faceValue ?: "")
            row.add(
                if (redactionOptions.includeCatalogRefs) {
                    item.allCatalogs.joinToString(", ") { "${it.code}:${it.value}" }
                } else {
                    ""
                },
            )

            for (key in allKeys) {
                row.add(item.details[key] ?: "")
            }

            val exportCategory = buildExportCategory(category, publisherMap, redactionOptions)
            row.add(exportCategory?.let { Json.encodeToString(it) } ?: "")
            row.add(country?.let { Json.encodeToString(it) } ?: "")
            row.add(denomination?.let { Json.encodeToString(it) } ?: "")
            row.add(source?.let { Json.encodeToString(it) } ?: "")

            sb.appendLine(row.joinToString(",") { escape(it) })
        }

        return sb.toString()
    }

    private fun buildExportCategory(
        category: CategoryModel?,
        publisherMap: Map<String, PublisherModel>,
        redactionOptions: ExportRedactionOptions,
    ): ExportCategoryModel? {
        if (category == null) return null
        return if (redactionOptions.includeCatalogRefs) {
            ExportCategoryModel(category, category.defaultCatalogId?.let { publisherMap[it] })
        } else {
            ExportCategoryModel(category.copy(defaultCatalogId = null), null)
        }
    }
}
