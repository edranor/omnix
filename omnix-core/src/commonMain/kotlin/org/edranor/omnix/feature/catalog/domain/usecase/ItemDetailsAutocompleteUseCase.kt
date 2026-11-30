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

package org.edranor.omnix.feature.catalog.domain.usecase

import kotlinx.coroutines.CancellationException
import org.edranor.omnix.feature.catalog.domain.AutocompleteSource
import org.edranor.omnix.feature.catalog.domain.CoreSchemaManager
import org.edranor.omnix.feature.catalog.domain.FieldDataType
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository

/**
 * Encapsulates reference data and autocomplete value mappings to enrich item detail views.
 *
 * @property countries List of available country reference models.
 * @property publishers List of available publisher reference models.
 * @property validationRules Parsed field schema validation rules for the item's category.
 * @property autocompleteValues Map of field names to suggested autocomplete string values.
 */
data class ItemDetailsEnrichment(
    val countries: List<CountryModel>,
    val publishers: List<PublisherModel>,
    val validationRules: List<FieldDefinition>,
    val autocompleteValues: Map<String, List<String>>,
)

/**
 * Use case that builds autocomplete options and validation rules for catalog item detail editing.
 *
 * @property referenceItemsRepository Repository for reference items and distinct field values.
 * @property categoriesRepository Repository for category schema definitions.
 * @property coreSchemaManager Schema manager for parsing and normalizing field rules.
 */
class ItemDetailsAutocompleteUseCase(
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val categoriesRepository: CategoriesRepository,
    private val coreSchemaManager: CoreSchemaManager,
) {
    /**
     * Gathers country, publisher, denomination, and dynamic field autocomplete suggestions for the given item.
     *
     * @param item The reference item being viewed or edited.
     * @return [ItemDetailsEnrichment] containing collected reference data and autocomplete maps.
     */
    suspend fun enrichItem(item: ReferenceItemModel?): ItemDetailsEnrichment {
        val countryList = referenceItemsRepository.getAllCountries()
        val countryNames =
            countryList.mapNotNull {
                it.displayName?.takeIf {
                        d ->
                    d.isNotBlank()
                } ?: it.name
            }.filter { it.isNotBlank() }.distinct().sorted()

        val publisherList = referenceItemsRepository.getAllPublishers()
        val publisherNames = publisherList.map { it.name }.filter { it.isNotBlank() }.distinct().sorted()

        val allDenoms = referenceItemsRepository.getAllDenominations()
        val countryDenoms =
            if (item?.countryId != null) {
                referenceItemsRepository.getDenominationsByCountryId(item.countryId.value)
            } else {
                emptyList()
            }
        val denoms =
            if (countryDenoms.isNotEmpty()) {
                countryDenoms
            } else {
                allDenoms
            }

        val baseAutocompleteMap = mutableMapOf<String, List<String>>()
        AutocompleteSource.COUNTRY.aliases.forEach { baseAutocompleteMap[it] = countryNames }
        AutocompleteSource.PUBLISHER.aliases.forEach { baseAutocompleteMap[it] = publisherNames }
        AutocompleteSource.DENOMINATION.aliases.forEach { baseAutocompleteMap[it] = denoms }

        val categoryId =
            item?.categoryId?.value
                ?: return ItemDetailsEnrichment(countryList, publisherList, emptyList(), baseAutocompleteMap)

        val category = categoriesRepository.getCategoryById(categoryId)
        val schemaStr = category?.schemaDefinition
        if (schemaStr.isNullOrBlank() || schemaStr == "[]") {
            return ItemDetailsEnrichment(countryList, publisherList, emptyList(), baseAutocompleteMap)
        }

        return try {
            val rawRules = coreSchemaManager.parseSchema(schemaStr)
            val rules = coreSchemaManager.normalizeCategorySchema(rawRules)
            val autocompleteMap =
                buildCategoryAutocompleteMap(
                    rules = rules,
                    baseMap = baseAutocompleteMap,
                    countryNames = countryNames,
                    publisherNames = publisherNames,
                    denoms = denoms,
                    categoryId = categoryId,
                )
            ItemDetailsEnrichment(countryList, publisherList, rules, autocompleteMap)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // ignore parse errors
            ItemDetailsEnrichment(countryList, publisherList, emptyList(), baseAutocompleteMap)
        }
    }

    private suspend fun buildCategoryAutocompleteMap(
        rules: List<FieldDefinition>,
        baseMap: Map<String, List<String>>,
        countryNames: List<String>,
        publisherNames: List<String>,
        denoms: List<String>,
        categoryId: String,
    ): Map<String, List<String>> {
        val map = baseMap.toMutableMap()
        for (rule in rules) {
            when (AutocompleteSource.matchSource(rule.select_list, rule.name, rule.core_mapping)) {
                AutocompleteSource.COUNTRY -> {
                    map[rule.name] = countryNames
                    rule.label?.let { map[it] = countryNames }
                }
                AutocompleteSource.PUBLISHER -> {
                    map[rule.name] = publisherNames
                    rule.label?.let { map[it] = publisherNames }
                }
                AutocompleteSource.DENOMINATION -> {
                    map[rule.name] = denoms
                    rule.label?.let { map[it] = denoms }
                    map["denomination"] = denoms
                    map["Denomination"] = denoms
                }
                null -> resolveCustomAutocomplete(rule, categoryId)?.let { map[rule.name] = it }
            }
        }
        return map
    }

    private suspend fun resolveCustomAutocomplete(
        rule: FieldDefinition,
        categoryId: String,
    ): List<String>? {
        val isList = rule.type == FieldDataType.LIST
        if (isList && rule.allowed_values.isNullOrEmpty()) {
            val values = mutableSetOf<String>()
            val rawValues = mutableListOf<String>()
            rawValues.addAll(referenceItemsRepository.getDistinctDetailValues(rule.name, categoryId))
            rule.import_aliases?.forEach { alias ->
                rawValues.addAll(referenceItemsRepository.getDistinctDetailValues(alias, categoryId))
            }
            values.addAll(rawValues.filter { it.isNotBlank() })
            return values.toList().sorted()
        } else if (rule.autocomplete || rule.type == FieldDataType.TAGS) {
            val values = mutableSetOf<String>()
            val rawValues = mutableListOf<String>()
            rawValues.addAll(referenceItemsRepository.getDistinctDetailValues(rule.name, categoryId))
            rule.import_aliases?.forEach { alias ->
                rawValues.addAll(referenceItemsRepository.getDistinctDetailValues(alias, categoryId))
            }
            if (rule.type == FieldDataType.TAGS) {
                if (rule.name.equals("Tags", ignoreCase = true) && rule.import_aliases?.none { it.equals("Themes", ignoreCase = true) } != false) {
                    rawValues.addAll(referenceItemsRepository.getDistinctDetailValues("Themes", categoryId))
                } else if (rule.name.equals("Themes", ignoreCase = true) && rule.import_aliases?.none { it.equals("Tags", ignoreCase = true) } != false) {
                    rawValues.addAll(referenceItemsRepository.getDistinctDetailValues("Tags", categoryId))
                }
            }

            if (rule.type == FieldDataType.TAGS) {
                values.addAll(
                    rawValues.flatMap { it.split(Regex("[,|]")) }.map { it.trim() }.filter { it.isNotEmpty() },
                )
            } else {
                values.addAll(rawValues.filter { it.isNotBlank() })
            }

            return values.toList().sorted()
        }
        return null
    }
}
