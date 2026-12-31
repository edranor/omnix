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
import org.edranor.omnix.core.eventbus.AppEventBus
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.data.repository.DatabaseSettingsEventBus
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
 * @param appEventBus Event bus for database and reference item updates.
 */
class CatalogSectionRepositoryImpl(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val appEventBus: AppEventBus = DatabaseSettingsEventBus.defaultInstance,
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

    override fun getSectionsByCountryGroup(groupId: String): Flow<List<CatalogSectionModel>> =
        queries.getCatalogSectionsByCountryGroup(groupId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }

    override suspend fun saveSection(section: CatalogSectionModel): String =
        withContext(dispatcher) {
            val effectiveGroupId = section.effectiveCountryGroupId
            val distinctCountries = section.countryIds.filter { it.isNotBlank() }.distinct()
            val isNewSpecificCountriesSection =
                section.id.isBlank() && !section.appliesToAllCountries && effectiveGroupId == null
            val savedId =
                if (isNewSpecificCountriesSection && distinctCountries.size > 1) {
                    saveSectionForCountries(section, distinctCountries).first()
                } else {
                    val normalized = normalizeSectionScope(section)
                    val singleId =
                        queries.transactionWithResult {
                            val outcome = saveSingleSection(normalized)
                            reconcileAfterSave(outcome)
                            outcome.id
                        }
                    appEventBus.notifyReferenceItemUpdated()
                    singleId
                }
            savedId
        }

    override suspend fun saveSectionForCountries(
        baseSection: CatalogSectionModel,
        countryIds: List<String>,
    ): List<String> =
        withContext(dispatcher) {
            val distinctCountries = countryIds.filter { it.isNotBlank() }.distinct()
            val result =
                if (distinctCountries.isEmpty()) {
                    val normalized =
                        baseSection.copy(
                            countryId = null,
                            countryGroupId = null,
                            countryIds = emptyList(),
                            countryGroupIds = emptyList(),
                        )
                    val savedId =
                        queries.transactionWithResult {
                            val outcome = saveSingleSection(normalized)
                            reconcileAfterSave(outcome)
                            outcome.id
                        }
                    listOf(savedId)
                } else {
                    queries.transactionWithResult {
                        val savedOutcomes =
                            distinctCountries.map { cId ->
                                val perCountry =
                                    baseSection.copy(
                                        id = "",
                                        countryId = cId,
                                        countryGroupId = null,
                                        appliesToAllCountries = false,
                                        countryIds = listOf(cId),
                                        countryGroupIds = emptyList(),
                                    )
                                saveSingleSection(perCountry)
                            }
                        savedOutcomes.forEach { outcome ->
                            reconcileAfterSave(outcome)
                        }
                        savedOutcomes.map { it.id }
                    }
                }
            appEventBus.notifyReferenceItemUpdated()
            result
        }

    private data class SavedSectionOutcome(
        val id: String,
        val section: CatalogSectionModel,
        val previous: Catalog_section?,
        val scopeOrDatesChanged: Boolean,
    )

    private fun normalizeSectionScope(section: CatalogSectionModel): CatalogSectionModel {
        val effectiveGroupId = section.effectiveCountryGroupId
        return when {
            section.appliesToAllCountries ->
                section.copy(
                    countryId = null,
                    countryGroupId = null,
                    appliesToAllCountries = true,
                    countryIds = emptyList(),
                    countryGroupIds = emptyList(),
                )
            effectiveGroupId != null ->
                section.copy(
                    countryId = null,
                    countryGroupId = effectiveGroupId,
                    appliesToAllCountries = false,
                    countryIds = emptyList(),
                    countryGroupIds = listOf(effectiveGroupId),
                )
            else -> {
                val targetCountryId =
                    section.countryId?.takeIf { it.isNotBlank() }
                        ?: section.countryIds.firstOrNull { it.isNotBlank() }
                section.copy(
                    countryId = targetCountryId,
                    countryGroupId = null,
                    appliesToAllCountries = false,
                    countryIds = listOfNotNull(targetCountryId),
                    countryGroupIds = emptyList(),
                )
            }
        }
    }

    private fun isTemporalType(sectionType: String?): Boolean =
        sectionType.isNullOrBlank() || sectionType == CatalogSectionModel.TYPE_TEMPORAL

    private fun reconcileAfterSave(outcome: SavedSectionOutcome) {
        val section = outcome.section
        val categoryId = section.categoryId.takeIf { it.isNotBlank() }
        val isTemporal = isTemporalType(section.sectionType)
        val wasTemporal = outcome.previous != null && isTemporalType(outcome.previous.section_type)

        // Only re-evaluate items currently assigned to an edited section when its scope, parent, or dates actually changed.
        // Metadata-only edits (name, displayName, code, description, sortOrder) preserve manually placed out-of-range items.
        val isEditedTemporalSection = outcome.previous != null && wasTemporal && isTemporal
        if (isEditedTemporalSection && outcome.scopeOrDatesChanged) {
            val reconcileCategoryId =
                if (outcome.previous.category_id != section.categoryId) {
                    null
                } else {
                    categoryId
                }
            queries.reconcileEditedSectionAssignments(
                categoryId = reconcileCategoryId,
                editedSectionId = outcome.id,
            )
        }

        if (!isTemporal || (outcome.previous != null && !outcome.scopeOrDatesChanged)) {
            return
        }

        val targetCountryId = section.countryId?.takeIf { it.isNotBlank() }
        val targetGroupId = section.effectiveCountryGroupId
        val parentSectionId = section.parentSectionId?.takeIf { it.isNotBlank() && it != outcome.id }
        val shouldReconcileLowerPrecedence = targetCountryId != null || targetGroupId != null
        queries.reconcileTemporalSectionsForOverride(
            categoryId = categoryId,
            triggerSectionId = outcome.id,
            parentSectionId = parentSectionId,
            reconcileLowerPrecedence = if (shouldReconcileLowerPrecedence) 1L else 0L,
            targetCountryId = targetCountryId,
            targetGroupId = targetGroupId,
        )
    }

    private fun saveSingleSection(section: CatalogSectionModel): SavedSectionOutcome {
        val id = if (section.id.isBlank()) generateUuidString() else section.id
        val existing = queries.getCatalogSectionById(id).executeAsOneOrNull()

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

        val normalized = normalizeSectionScope(section)
        val targetCountryId = normalized.countryId
        val targetGroupId = normalized.countryGroupId
        val appliesToAll = if (normalized.appliesToAllCountries) 1L else 0L
        val safeParentId = normalized.parentSectionId?.takeIf { it.isNotBlank() && it != id }

        val scopeOrDatesChanged =
            existing == null ||
                existing.category_id != normalized.categoryId ||
                existing.country_id != targetCountryId ||
                existing.country_group_id != targetGroupId ||
                existing.applies_to_all_countries != appliesToAll ||
                existing.parent_section_id != safeParentId ||
                existing.section_type != normalized.sectionType ||
                existing.start_year != effStartYear ||
                existing.end_year != effEndYear ||
                existing.start_date_num != effStartDateNum ||
                existing.end_date_num != effEndDateNum ||
                existing.effective_start_date_num != actualEffStartDateNum ||
                existing.effective_end_date_num != actualEffEndDateNum

        if (existing != null) {
            queries.updateCatalogSection(
                category_id = normalized.categoryId,
                country_id = targetCountryId,
                parent_section_id = safeParentId,
                name = normalized.name,
                display_name = normalized.displayName?.takeIf { it.isNotBlank() },
                code = normalized.code,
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
                sort_order = normalized.sortOrder,
                section_type = normalized.sectionType,
                description = normalized.description,
                country_group_id = targetGroupId,
                applies_to_all_countries = appliesToAll,
                id = id,
            )
        } else {
            queries.insertCatalogSection(
                id = id,
                category_id = normalized.categoryId,
                country_id = targetCountryId,
                parent_section_id = safeParentId,
                name = normalized.name,
                display_name = normalized.displayName?.takeIf { it.isNotBlank() },
                code = normalized.code,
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
                sort_order = normalized.sortOrder,
                section_type = normalized.sectionType,
                description = normalized.description,
                country_group_id = targetGroupId,
                applies_to_all_countries = appliesToAll,
            )
        }

        return SavedSectionOutcome(
            id = id,
            section = normalized.copy(id = id, parentSectionId = safeParentId),
            previous = existing,
            scopeOrDatesChanged = scopeOrDatesChanged,
        )
    }

    override suspend fun deleteSectionsByCountryGroup(groupId: String): Unit =
        withContext(dispatcher) {
            queries.transaction {
                queries.deleteCatalogSectionsByCountryGroup(groupId)
                queries.backfillSectionIdsForCategory(null)
            }
            appEventBus.notifyReferenceItemUpdated()
        }

    override suspend fun deleteSection(id: String): Unit =
        withContext(dispatcher) {
            queries.transaction {
                val existing = queries.getCatalogSectionById(id).executeAsOneOrNull()
                queries.deleteCatalogSection(id)
                if (existing != null) {
                    queries.backfillSectionIdsForCategory(existing.category_id.takeIf { it.isNotBlank() })
                }
            }
            appEventBus.notifyReferenceItemUpdated()
        }

    private fun Catalog_section.toDomainModel(): CatalogSectionModel =
        CatalogSectionModel(
            id = id,
            categoryId = category_id,
            countryId = country_id,
            name = name,
            displayName = display_name,
            code = code,
            startYear = start_year,
            endYear = end_year,
            sortOrder = sort_order,
            sectionType = section_type,
            description = description,
            appliesToAllCountries = applies_to_all_countries == 1L,
            countryGroupId = country_group_id,
            countryIds = listOfNotNull(country_id),
            countryGroupIds = listOfNotNull(country_group_id),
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

/**
 * Factory function creating a [CatalogSectionRepository] instance.
 *
 * @param database Omnix database instance.
 * @param dispatcher Coroutine dispatcher for database queries.
 * @param appEventBus Event bus for database and reference item updates.
 */
fun CatalogSectionRepository(
    database: OmnixDatabase,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
    appEventBus: AppEventBus = DatabaseSettingsEventBus.defaultInstance,
): CatalogSectionRepository =
    CatalogSectionRepositoryImpl(
        database = database,
        dispatcher = dispatcher,
        appEventBus = appEventBus,
    )
