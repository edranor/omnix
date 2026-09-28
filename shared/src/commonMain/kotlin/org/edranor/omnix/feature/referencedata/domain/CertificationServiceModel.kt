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

package org.edranor.omnix.feature.referencedata.domain

import kotlinx.serialization.Serializable

/**
 * Domain model representing a third-party grading or authentication service.
 *
 * @property code Short unique identifier/acronym for the service (e.g. PSA, PCGS, NGC).
 * @property name Full legal or trade name of the certification service.
 * @property categoryId Optional category ID this service specializes in (null = universal / all categories).
 * @property categoryCode Optional category code this service specializes in (e.g. coins, stamps, banknotes).
 * @property websiteUrl Main website URL of the service.
 * @property verificationUrlPattern URL pattern for online certification lookup, supporting {certNumber} token.
 */
@Serializable
data class CertificationServiceModel(
    val code: String,
    val name: String,
    val categoryId: String? = null,
    val categoryCode: String? = null,
    val websiteUrl: String? = null,
    val verificationUrlPattern: String? = null,
) {
    /**
     * Constructs a full verification URL for a given certification number using [verificationUrlPattern].
     */
    fun buildVerificationUrl(certNumber: String): String? {
        val pattern = verificationUrlPattern?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val cleanCert = certNumber.trim()
        if (cleanCert.isEmpty()) return null
        return if (pattern.contains("{certNumber}")) {
            pattern.replace("{certNumber}", cleanCert)
        } else if (pattern.endsWith("/")) {
            pattern + cleanCert
        } else {
            "$pattern/$cleanCert"
        }
    }
}
