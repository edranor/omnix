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

package org.edranor.omnix.feature.catalog.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.database.Catalog_section
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.SectionDateUtils
import org.edranor.omnix.feature.catalog.domain.repository.CatalogSectionRepository

typealias CatalogSectionRepository = org.edranor.omnix.feature.catalog.domain.repository.CatalogSectionRepository

/**
 * Implementation of [CatalogSectionRepository] using SQLDelight and SQLite.
 *
 * @param database Omnix database instance.
 * @param dispatcher Coroutine dispatcher for database queries.
 */
class CatalogSectionRepositoryImpl(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : CatalogSectionRepository {
    private val queries = database.collectiblesQueries

    override fun getAllSections(): Flow<List<CatalogSectionModel>> =
        queries.getAllCatalogSections()
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }

    override fun getSectionsByCountryAndCategory(
        countryId: String,
        categoryId: String,
    ): Flow<List<CatalogSectionModel>> =
        queries.getCatalogSectionsByCountryAndCategory(
            categoryId = categoryId,
            countryId = countryId,
        )
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }

    override fun getSectionsByCountryGroupAndCategory(
        groupId: String,
        categoryId: String,
    ): Flow<List<CatalogSectionModel>> =
        queries.getCatalogSectionsByCountryGroupAndCategory(
            categoryId = categoryId,
            groupId = groupId,
        )
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }

    override fun getSectionsByCategory(categoryId: String): Flow<List<CatalogSectionModel>> =
        queries.getCatalogSectionsByCategory(categoryId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }

    override fun getSectionById(id: String): Flow<CatalogSectionModel?> =
        queries.getCatalogSectionById(id)
            .asFlow()
            .mapToOneOrNull(dispatcher)
            .map { it?.toDomainModel() }

    override suspend fun saveSection(section: CatalogSectionModel): String =
        withContext(dispatcher) {
            val id = if (section.id.isBlank()) generateUuidString() else section.id
            val existing = queries.getCatalogSectionById(id).executeAsOneOrNull()
            val appliesAll = if (section.appliesToAllCountries) 1L else 0L

            val parsedStart =
                section.startDate?.let { SectionDateUtils.parseStart(it) }
                    ?: section.startYear?.let { SectionDateUtils.parseStart(it.toString()) }
            val parsedEnd =
                section.endDate?.let { SectionDateUtils.parseEnd(it) }
                    ?: section.endYear?.let { SectionDateUtils.parseEnd(it.toString()) }

            val effStartYear = section.startYear ?: parsedStart?.year
            val effEndYear = section.endYear ?: parsedEnd?.year
            val effStartDate = section.startDate ?: parsedStart?.rawDate
            val effEndDate = section.endDate ?: parsedEnd?.rawDate
            val effStartDateNum = section.startDateNum ?: parsedStart?.dateNum
            val effEndDateNum = section.endDateNum ?: parsedEnd?.dateNum

            val parsedEffStart = section.effectiveStartDate?.let { SectionDateUtils.parseStart(it) }
            val parsedEffEnd = section.effectiveEndDate?.let { SectionDateUtils.parseEnd(it) }
            val actualEffStartDate = section.effectiveStartDate ?: parsedEffStart?.rawDate
            val actualEffEndDate = section.effectiveEndDate ?: parsedEffEnd?.rawDate
            val actualEffStartDateNum = section.effectiveStartDateNum ?: parsedEffStart?.dateNum
            val actualEffEndDateNum = section.effectiveEndDateNum ?: parsedEffEnd?.dateNum

            if (existing != null) {
                queries.updateCatalogSection(
                    category_id = section.categoryId,
                    parent_section_id = section.parentSectionId?.takeIf { it.isNotBlank() },
                    name = section.name,
                    display_name = section.displayName?.takeIf { it.isNotBlank() },
                    code = section.code,
                    start_year = effStartYear,
                    end_year = effEndYear,
                    start_date = effStartDate,
                    end_date = effEndDate,
                    start_date_num = effStartDateNum,
                    end_date_num = effEndDateNum,
                    effective_start_date = actualEffStartDate,
                    effective_end_date = actualEffEndDate,
                    effective_start_date_num = actualEffStartDateNum,
                    effective_end_date_num = actualEffEndDateNum,
                    sort_order = section.sortOrder,
                    section_type = section.sectionType,
                    description = section.description,
                    applies_to_all_countries = appliesAll,
                    id = id,
                )
            } else {
                queries.insertCatalogSection(
                    id = id,
                    category_id = section.categoryId,
                    parent_section_id = section.parentSectionId?.takeIf { it.isNotBlank() },
                    name = section.name,
                    display_name = section.displayName?.takeIf { it.isNotBlank() },
                    code = section.code,
                    start_year = effStartYear,
                    end_year = effEndYear,
                    start_date = effStartDate,
                    end_date = effEndDate,
                    start_date_num = effStartDateNum,
                    end_date_num = effEndDateNum,
                    effective_start_date = actualEffStartDate,
                    effective_end_date = actualEffEndDate,
                    effective_start_date_num = actualEffStartDateNum,
                    effective_end_date_num = actualEffEndDateNum,
                    sort_order = section.sortOrder,
                    section_type = section.sectionType,
                    description = section.description,
                    applies_to_all_countries = appliesAll,
                )
            }

            queries.deleteCatalogSectionCountries(id)
            val allCountryIds = (section.countryIds + listOfNotNull(section.countryId)).filter { it.isNotBlank() }.distinct()
            for (cId in allCountryIds) {
                queries.insertCatalogSectionCountry(section_id = id, country_id = cId)
            }

            queries.deleteCatalogSectionCountryGroups(id)
            for (gId in section.countryGroupIds.filter { it.isNotBlank() }.distinct()) {
                queries.insertCatalogSectionCountryGroup(section_id = id, group_id = gId)
            }

            id
        }

    override suspend fun deleteSection(id: String): Unit =
        withContext(dispatcher) {
            queries.deleteCatalogSection(id)
        }

    private fun Catalog_section.toDomainModel(): CatalogSectionModel {
        val countries = queries.getCountriesForCatalogSection(id).executeAsList()
        val groups = queries.getCountryGroupsForCatalogSection(id).executeAsList()
        return CatalogSectionModel(
            id = id,
            categoryId = category_id,
            countryId = countries.firstOrNull(),
            name = name,
            displayName = display_name,
            code = code,
            startYear = start_year,
            endYear = end_year,
            sortOrder = sort_order,
            sectionType = section_type,
            description = description,
            appliesToAllCountries = applies_to_all_countries == 1L,
            countryIds = countries,
            countryGroupIds = groups,
            createdAt = created_at,
            startDate = start_date,
            endDate = end_date,
            startDateNum = start_date_num,
            endDateNum = end_date_num,
            effectiveStartDate = effective_start_date,
            effectiveEndDate = effective_end_date,
            effectiveStartDateNum = effective_start_date_num,
            effectiveEndDateNum = effective_end_date_num,
            parentSectionId = parent_section_id,
        )
    }
}

/**
 * Factory function creating a [CatalogSectionRepository] instance.
 *
 * @param database Omnix database instance.
 * @param dispatcher Coroutine dispatcher for database queries.
 */
fun CatalogSectionRepository(
    database: OmnixDatabase,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
): CatalogSectionRepository =
    CatalogSectionRepositoryImpl(
        database = database,
        dispatcher = dispatcher,
    )
