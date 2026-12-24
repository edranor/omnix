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

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.runtime.snapshots.SnapshotStateList
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.ui.components.table.EditLayoutSettings

/**
 * State holder encapsulating form values, schema definitions, and callbacks for catalog item editing.
 */
data class EditDetailsFormState(
    val title: String,
    val onTitleChange: (String) -> Unit,
    val subject: String = "",
    val onSubjectChange: (String) -> Unit = {},
    val issueDate: String,
    val onIssueDateChange: (String) -> Unit,
    val faceValue: String,
    val onFaceValueChange: (String) -> Unit,
    val faceValueInscription: String = "",
    val onFaceValueInscriptionChange: (String) -> Unit = {},
    val additionalText: String = "",
    val onAdditionalTextChange: (String) -> Unit = {},
    val denominationText: String?,
    val onDenominationTextChange: (String) -> Unit,
    val displayCountry: String,
    val onDisplayCountryChange: (String) -> Unit,
    val publisherName: String,
    val onPublisherNameChange: (String) -> Unit,
    val catalogRef: String,
    val onCatalogRefChange: (String) -> Unit,
    val sourceRef: String,
    val item: ReferenceItemModel,
    val detailsList: SnapshotStateList<Pair<String, String>>,
    val availableDynamicKeys: List<String>,
    val validationRules: List<FieldDefinition>,
    val editSettings: EditLayoutSettings? = null,
    val onUpdateSchema: ((List<FieldDefinition>) -> Unit)? = null,
    val autocompleteValues: Map<String, List<String>> = emptyMap(),
    val readOnlyKeys: List<String> = emptyList(),
    val userAddedKeys: Set<String> = emptySet(),
    val sectionId: String? = null,
    val onSectionIdChange: (String?) -> Unit = {},
    val availableSections: List<org.edranor.omnix.feature.catalog.domain.CatalogSectionModel> = emptyList(),
    val availableCountries: List<org.edranor.omnix.feature.referencedata.domain.CountryModel> = emptyList(),
    val allowCountryEdit: Boolean = item.isCountryUnknown,
    val isCountrySet: Boolean =
        if (allowCountryEdit) {
            val trimmed = displayCountry.trim()
            val hasNonUnknownText =
                trimmed.isNotBlank() &&
                    !trimmed.equals("Unknown Country", ignoreCase = true) &&
                    !trimmed.equals("Unknown", ignoreCase = true)
            if (availableCountries.isNotEmpty()) {
                availableCountries.any {
                    it.name.equals(trimmed, ignoreCase = true) ||
                        it.displayName?.equals(trimmed, ignoreCase = true) == true ||
                        it.code?.equals(trimmed, ignoreCase = true) == true
                }
            } else {
                hasNonUnknownText
            }
        } else {
            !item.countryName.isNullOrBlank() ||
                !item.displayCountry.isNullOrBlank() ||
                item.countryId != null
        },
)
