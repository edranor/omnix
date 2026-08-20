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

@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import org.edranor.omnix.theme.Dimens

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun EditVariantsTab(
    dataSources: List<org.edranor.omnix.feature.referencedata.domain.DataSourceModel>,
    majorVariantSourceId: String,
    majorVariantSourceRef: String,
    onMajorVariantChange: (String, String) -> Unit,
    minorVariantSourceId: String,
    minorVariantSourceRef: String,
    onMinorVariantChange: (String, String) -> Unit,
    overprintSourceId: String,
    overprintSourceRef: String,
    onOverprintChange: (String, String) -> Unit,
    onSearchVariant: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        Text(
            "These fields link this item to a root item to form a variant group. Ensure the reference ID matches exactly.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(Dimens.paddingMedium))

        VariantInputRow("Major Variant Root", majorVariantSourceId, majorVariantSourceRef, dataSources, onMajorVariantChange) {
            onSearchVariant("Major")
        }
        VariantInputRow("Minor Variant Root", minorVariantSourceId, minorVariantSourceRef, dataSources, onMinorVariantChange) {
            onSearchVariant("Minor")
        }
        VariantInputRow(
            "Overprint Root",
            overprintSourceId,
            overprintSourceRef,
            dataSources,
            onOverprintChange,
        ) { onSearchVariant("Overprint") }
    }
}
