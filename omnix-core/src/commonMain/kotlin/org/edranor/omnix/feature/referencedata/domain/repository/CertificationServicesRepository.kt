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

package org.edranor.omnix.feature.referencedata.domain.repository

import kotlinx.coroutines.flow.Flow
import org.edranor.omnix.feature.referencedata.domain.CertificationServiceModel

/**
 * Repository interface for managing certification/grading services in the database.
 */
interface CertificationServicesRepository {
    /**
     * Observes all certification services ordered by code ascending.
     */
    fun getAllCertificationServices(): Flow<List<CertificationServiceModel>>

    /**
     * Observes certification services applicable to a specific category (including universal services where category_id is null).
     */
    fun getCertificationServicesForCategory(categoryId: String?): Flow<List<CertificationServiceModel>>

    /**
     * Observes a single certification service by its code.
     */
    fun getCertificationServiceByCode(code: String): Flow<CertificationServiceModel?>

    /**
     * Inserts or updates a certification service.
     */
    suspend fun upsertCertificationService(service: CertificationServiceModel)

    /**
     * Deletes a certification service by its code. Fails if the service is currently referenced by any inventory items.
     */
    suspend fun deleteCertificationService(code: String): Result<Unit>

    /**
     * Seeds the standard default certification services if the table is currently empty.
     */
    suspend fun seedDefaultsIfEmpty()
}
