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

package org.edranor.omnix.feature.reports.data

import kotlinx.coroutines.flow.Flow
import org.edranor.omnix.feature.reports.domain.ReportDefinitionModel

/**
 * Data repository interface for persisting, querying, and seeding report and static site definitions.
 */
interface ReportsRepository {
    /**
     * Observes all available report definitions across all categories.
     *
     * @return Flow emitting list of [ReportDefinitionModel] ordered by sort_order and name.
     */
    fun getAllReportDefinitions(): Flow<List<ReportDefinitionModel>>

    /**
     * Observes report definitions filtered by category (including global reports).
     *
     * @param categoryId Optional category identifier to filter by.
     * @return Flow emitting list of [ReportDefinitionModel].
     */
    fun getReportDefinitionsByCategory(categoryId: String?): Flow<List<ReportDefinitionModel>>

    /**
     * Looks up a single report definition by its unique ID.
     *
     * @param id The report identifier.
     * @return The matching [ReportDefinitionModel], or null if not found.
     */
    suspend fun getReportDefinitionById(id: String): ReportDefinitionModel?

    /**
     * Looks up a single report definition by its programmatic code.
     *
     * @param code The report code.
     * @return The matching [ReportDefinitionModel], or null if not found.
     */
    suspend fun getReportDefinitionByCode(code: String): ReportDefinitionModel?

    /**
     * Looks up a single report definition by its user-facing display name.
     *
     * @param name The report display name.
     * @return The matching [ReportDefinitionModel], or null if not found.
     */
    suspend fun getReportDefinitionByName(name: String): ReportDefinitionModel?

    /**
     * Looks up a single report definition by reference (matching code, name, or ID).
     *
     * @param ref The report reference string.
     * @return The matching [ReportDefinitionModel], or null if not found.
     */
    suspend fun getReportDefinitionByRef(ref: String): ReportDefinitionModel?

    /**
     * Persists a report definition (insert or update).
     *
     * @param report The report model to save.
     */
    suspend fun saveReportDefinition(report: ReportDefinitionModel)

    /**
     * Deletes a report definition by ID.
     *
     * @param id The report identifier to remove.
     */
    suspend fun deleteReportDefinition(id: String)

    /**
     * Toggles the favorite status of a report definition.
     *
     * @param id The report identifier.
     */
    suspend fun toggleFavorite(id: String)

    /**
     * Ensures all built-in system reports and showcases are seeded into the database.
     */
    suspend fun ensureSystemReportsSeeded()

    /**
     * Gets all report IDs configured to trigger on the specified event ID.
     *
     * @param eventId The canonical trigger event identifier.
     * @return List of matching report definition IDs.
     */
    suspend fun getReportIdsForTriggerEvent(eventId: String): List<String>

    /**
     * Observes all trigger events configured across all reports.
     *
     * @return Flow emitting a map of eventId -> list of reportIds.
     */
    fun getAllTriggerEventsMap(): Flow<Map<String, List<String>>>

    /**
     * Sets or updates the trigger events configured for a given report.
     *
     * @param reportId The report definition ID.
     * @param eventIds List of trigger event IDs to attach to the report.
     */
    suspend fun setTriggerEventsForReport(
        reportId: String,
        eventIds: List<String>,
    )
}
