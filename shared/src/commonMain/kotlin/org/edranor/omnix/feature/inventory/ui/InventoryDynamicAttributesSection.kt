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

package org.edranor.omnix.feature.inventory.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Modifier
import org.edranor.omnix.feature.catalog.domain.FieldDataType
import org.edranor.omnix.feature.inventory.domain.InventoryFieldDefinition
import org.edranor.omnix.theme.Dimens

private val CORE_EXCLUDED_INVENTORY_KEYS =
    setOf(
        "condition",
        "condition_code",
        "condition code",
        "condition_name",
        "condition name",
        "condition_description",
        "location",
        "quantity",
        "qty",
        "inventory_status",
        "status",
        "purchase_price",
        "price",
        "acquisition_date",
        "date",
        "current_value",
        "current value",
        "acquired_from",
        "acquired from",
        "vendor",
        "source",
        "sold_price",
        "sold price",
        "sold_date",
        "sold date",
        "disposition_notes",
        "disposition notes",
        "realized_gain_loss",
        "unrealized_gain_loss",
    )

/**
 * Renders dynamic schema-defined custom attributes for inventory items.
 *
 * @param inventorySchema Schema definitions for inventory fields.
 * @param dynamicValues State map holding current dynamic attribute values.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryDynamicAttributesSection(
    inventorySchema: List<InventoryFieldDefinition>,
    dynamicValues: SnapshotStateMap<String, String>,
) {
    val dynamicSchemaFields =
        inventorySchema.filter { field ->
            val mapping = field.core_mapping?.lowercase()?.trim()
            val name = field.name.lowercase().trim()
            mapping !in CORE_EXCLUDED_INVENTORY_KEYS && name !in CORE_EXCLUDED_INVENTORY_KEYS
        }

    if (dynamicSchemaFields.isEmpty()) return

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        dynamicSchemaFields.chunked(2).forEach { rowFields ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
            ) {
                rowFields.forEach { field ->
                    DynamicSchemaFieldItem(
                        field = field,
                        dynamicValues = dynamicValues,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowFields.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DynamicSchemaFieldItem(
    field: InventoryFieldDefinition,
    dynamicValues: SnapshotStateMap<String, String>,
    modifier: Modifier = Modifier,
) {
    val currentValue =
        dynamicValues[field.name]
            ?: dynamicValues.entries.firstOrNull { it.key.equals(field.name, ignoreCase = true) }?.value

    when (field.type) {
        FieldDataType.LIST -> {
            var expanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded },
                modifier = modifier,
            ) {
                OutlinedTextField(
                    value = currentValue ?: "Select ${field.label ?: field.name}",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(field.label ?: field.name) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier =
                        Modifier
                            .menuAnchor(
                                androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                true,
                            )
                            .fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("None") },
                        onClick = {
                            val existingKey =
                                dynamicValues.keys.firstOrNull {
                                    it.equals(field.name, ignoreCase = true)
                                }
                            if (existingKey != null) {
                                dynamicValues.remove(existingKey)
                            }
                            expanded = false
                        },
                    )
                    field.allowed_values?.forEach { value ->
                        DropdownMenuItem(
                            text = { Text(value) },
                            onClick = {
                                val existingKey =
                                    dynamicValues.keys.firstOrNull {
                                        it.equals(field.name, ignoreCase = true)
                                    }
                                if (existingKey != null && existingKey != field.name) {
                                    dynamicValues.remove(existingKey)
                                }
                                dynamicValues[field.name] = value
                                expanded = false
                            },
                        )
                    }
                }
            }
        }
        else -> {
            OutlinedTextField(
                value = currentValue ?: "",
                onValueChange = { newValue ->
                    val existingKey = dynamicValues.keys.firstOrNull { it.equals(field.name, ignoreCase = true) }
                    if (existingKey != null && existingKey != field.name) {
                        dynamicValues.remove(existingKey)
                    }
                    dynamicValues[field.name] = newValue
                },
                label = { Text(field.label ?: field.name) },
                modifier = modifier,
            )
        }
    }
}
