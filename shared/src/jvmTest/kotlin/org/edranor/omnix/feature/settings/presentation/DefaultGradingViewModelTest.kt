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

package org.edranor.omnix.feature.settings.presentation

import org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsConfig
import org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager
import org.edranor.omnix.feature.inventory.domain.ConditionGradeDefault
import org.edranor.omnix.feature.inventory.domain.InventoryFieldDefinition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DefaultGradingViewModelTest {
    @Test
    fun testInitialLoadLoadsBuiltInDefaults() {
        val manager = CategoryGradingDefaultsManager(null)
        val viewModel = DefaultGradingViewModel(manager)

        val state = viewModel.state.value
        assertNull(state.error)
        assertFalse(state.isSaved)

        val conditionsByCategory = state.config.defaultConditionsByCategory
        assertTrue(conditionsByCategory.containsKey("stamp"))
        assertTrue(conditionsByCategory.containsKey("coin"))

        val stampConditions = conditionsByCategory["stamp"] ?: emptyList()
        assertTrue(stampConditions.any { it.code == "MNH" })

        val schemasByCategory = state.config.defaultInventorySchemaByCategory
        assertTrue(schemasByCategory.containsKey("stamp"))
        assertTrue(schemasByCategory.containsKey("coin"))
    }

    @Test
    fun testUpdateConfigAndSave() {
        val manager = CategoryGradingDefaultsManager(null)
        val viewModel = DefaultGradingViewModel(manager)

        val updatedConfig =
            CategoryGradingDefaultsConfig(
                defaultConditionsByCategory =
                    mapOf(
                        "postcard" to listOf(ConditionGradeDefault("VF", "Very Fine")),
                    ),
                defaultInventorySchemaByCategory =
                    mapOf(
                        "postcard" to listOf(InventoryFieldDefinition(name = "Postmark Type")),
                    ),
            )

        viewModel.processIntent(DefaultGradingIntent.UpdateConfig(updatedConfig))
        assertEquals(updatedConfig, viewModel.state.value.config)
        assertFalse(viewModel.state.value.isSaved)

        viewModel.processIntent(DefaultGradingIntent.SaveConfig)
        assertTrue(viewModel.state.value.isSaved)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun testResetToFactory() {
        val manager = CategoryGradingDefaultsManager(null)
        val viewModel = DefaultGradingViewModel(manager)

        val customConfig =
            CategoryGradingDefaultsConfig(
                defaultConditionsByCategory = mapOf("custom" to emptyList()),
                defaultInventorySchemaByCategory = mapOf("custom" to emptyList()),
            )

        viewModel.processIntent(DefaultGradingIntent.UpdateConfig(customConfig))
        assertEquals(customConfig, viewModel.state.value.config)

        viewModel.processIntent(DefaultGradingIntent.ResetToFactory)
        val restored = viewModel.state.value.config
        assertTrue(restored.defaultConditionsByCategory.containsKey("stamp"))
        assertTrue(restored.defaultConditionsByCategory.containsKey("coin"))
        assertFalse(restored.defaultConditionsByCategory.containsKey("custom"))
    }

    @Test
    fun testAddUpdateAndRemoveBlueprintCondition() {
        val manager = CategoryGradingDefaultsManager(null)
        val viewModel = DefaultGradingViewModel(manager)

        val initialConfig = viewModel.state.value.config
        val stampConditions = (initialConfig.defaultConditionsByCategory["stamp"] ?: emptyList()).toMutableList()

        // Add
        val newCondition = ConditionGradeDefault("SPECIMEN", "Specimen Copy")
        stampConditions.add(newCondition)
        var updatedConfig =
            initialConfig.copy(
                defaultConditionsByCategory = initialConfig.defaultConditionsByCategory + ("stamp" to stampConditions),
            )
        viewModel.processIntent(DefaultGradingIntent.UpdateConfig(updatedConfig))
        viewModel.processIntent(DefaultGradingIntent.SaveConfig)

        assertTrue(viewModel.state.value.config.defaultConditionsByCategory["stamp"]!!.any { it.code == "SPECIMEN" })

        // Update
        val index = stampConditions.indexOfFirst { it.code == "SPECIMEN" }
        stampConditions[index] = ConditionGradeDefault("SPECIMEN", "Specimen Copy (Official)")
        updatedConfig =
            initialConfig.copy(
                defaultConditionsByCategory = initialConfig.defaultConditionsByCategory + ("stamp" to stampConditions),
            )
        viewModel.processIntent(DefaultGradingIntent.UpdateConfig(updatedConfig))
        viewModel.processIntent(DefaultGradingIntent.SaveConfig)

        val updatedCondition = viewModel.state.value.config.defaultConditionsByCategory["stamp"]!!.first { it.code == "SPECIMEN" }
        assertEquals("Specimen Copy (Official)", updatedCondition.description)

        // Delete
        stampConditions.removeAt(index)
        updatedConfig =
            initialConfig.copy(
                defaultConditionsByCategory = initialConfig.defaultConditionsByCategory + ("stamp" to stampConditions),
            )
        viewModel.processIntent(DefaultGradingIntent.UpdateConfig(updatedConfig))
        viewModel.processIntent(DefaultGradingIntent.SaveConfig)

        assertFalse(viewModel.state.value.config.defaultConditionsByCategory["stamp"]!!.any { it.code == "SPECIMEN" })
    }

    @Test
    fun testAddUpdateAndRemoveBlueprintInventoryField() {
        val manager = CategoryGradingDefaultsManager(null)
        val viewModel = DefaultGradingViewModel(manager)

        val initialConfig = viewModel.state.value.config
        val coinFields = (initialConfig.defaultInventorySchemaByCategory["coin"] ?: emptyList()).toMutableList()

        // Add
        val newField =
            InventoryFieldDefinition(
                name = "patina",
                label = "Patina / Toning",
                allowed_values = listOf("Rainbow", "Golden", "Dark", "None"),
            )
        coinFields.add(newField)
        var updatedConfig =
            initialConfig.copy(
                defaultInventorySchemaByCategory = initialConfig.defaultInventorySchemaByCategory + ("coin" to coinFields),
            )
        viewModel.processIntent(DefaultGradingIntent.UpdateConfig(updatedConfig))
        viewModel.processIntent(DefaultGradingIntent.SaveConfig)

        assertTrue(viewModel.state.value.config.defaultInventorySchemaByCategory["coin"]!!.any { it.name == "patina" })

        // Update
        val index = coinFields.indexOfFirst { it.name == "patina" }
        coinFields[index] = newField.copy(label = "Surface Patina")
        updatedConfig =
            initialConfig.copy(
                defaultInventorySchemaByCategory = initialConfig.defaultInventorySchemaByCategory + ("coin" to coinFields),
            )
        viewModel.processIntent(DefaultGradingIntent.UpdateConfig(updatedConfig))
        viewModel.processIntent(DefaultGradingIntent.SaveConfig)

        val updatedField = viewModel.state.value.config.defaultInventorySchemaByCategory["coin"]!!.first { it.name == "patina" }
        assertEquals("Surface Patina", updatedField.label)

        // Delete
        coinFields.removeAt(index)
        updatedConfig =
            initialConfig.copy(
                defaultInventorySchemaByCategory = initialConfig.defaultInventorySchemaByCategory + ("coin" to coinFields),
            )
        viewModel.processIntent(DefaultGradingIntent.UpdateConfig(updatedConfig))
        viewModel.processIntent(DefaultGradingIntent.SaveConfig)

        assertFalse(viewModel.state.value.config.defaultInventorySchemaByCategory["coin"]!!.any { it.name == "patina" })
    }
}
