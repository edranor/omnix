@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.inventory.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CategoryGradingDefaultsManagerTest {
    private val manager = CategoryGradingDefaultsManager(null)

    @Test
    fun testGetDefaultInventorySchemaJsonForStamp() {
        val schemaJson = manager.getDefaultInventorySchemaJson("stamp")
        assertTrue(schemaJson.contains("Gum"))
        assertTrue(schemaJson.contains("Centering"))
    }

    @Test
    fun testGetDefaultInventorySchemaJsonForCoin() {
        val schemaJson = manager.getDefaultInventorySchemaJson("coin")
        assertTrue(schemaJson.contains("Strike"))
        assertTrue(schemaJson.contains("Luster"))
    }

    @Test
    fun testGetDefaultInventorySchemaJsonForUnknown() {
        val schemaJson = manager.getDefaultInventorySchemaJson("unknown")
        assertEquals("[]", schemaJson)
    }

    @Test
    fun testDefaultConditionsByCategory() {
        val stampConditions = manager.getDefaultConditions("stamp")
        assertTrue(stampConditions.any { it.code == "MNH" })

        val coinConditions = manager.getDefaultConditions("coin")
        assertTrue(coinConditions.any { it.code == "PF" })
        assertTrue(coinConditions.any { it.code == "CIRC" && it.description == "Circulated" })
    }
}
