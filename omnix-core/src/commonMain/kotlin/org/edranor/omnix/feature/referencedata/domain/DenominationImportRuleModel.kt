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
 * Domain model representing a denomination import matching rule.
 *
 * @property id Unique identifier of the rule.
 * @property categoryId Category ID the rule applies to.
 * @property countryId Country ID the rule applies to.
 * @property importMatchString String pattern or text to match during import.
 * @property targetDenominationId Target denomination record ID.
 * @property valueMultiplier Multiplier applied to item face value.
 * @property asFraction Whether the face value should be formatted as a fraction.
 */
@Serializable
data class DenominationImportRuleModel(
    val id: String,
    val categoryId: String,
    val countryId: String,
    val importMatchString: String,
    val targetDenominationId: String,
    val valueMultiplier: Double,
    val asFraction: Boolean = false,
)
