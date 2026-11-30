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

package org.edranor.omnix.feature.catalog.domain

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ToolUpdateHelperTest {
    private val baseItem =
        ReferenceItemModel(
            id = "item1",
            categoryId = CategoryId("cat1"),
            categoryCode = "stamps",
            categoryName = "Stamps",
            countryId = null,
            countryName = null,
            countryShortName = null,
            title = "Original Title",
            issueDate = "2020-01-01",
            faceValue = "5c",
            faceValueNum = 0.05,
            denominationName = "Cent",
            details = mapOf("color" to "red"),
        )

    @Test
    fun testApplyUpdates_standardFields() {
        val updates =
            mapOf(
                "title" to "Updated Title",
                "issue_date" to "2021-05-10",
                "face_value" to "10c",
                "face_value_num" to "0.10",
                "denomination_name" to "Dime",
            )

        val updated = ToolUpdateHelper.applyUpdates(baseItem, updates)

        assertEquals("Updated Title", updated.title)
        assertEquals("2021-05-10", updated.issueDate)
        assertEquals("10c", updated.faceValue)
        assertEquals(0.10, updated.faceValueNum)
        assertEquals("Dime", updated.denominationName)
        assertEquals("red", updated.details["color"])
    }

    @Test
    fun testApplyUpdates_invalidFaceValueNum() {
        val updates = mapOf("face_value_num" to "invalid_number")
        val updated = ToolUpdateHelper.applyUpdates(baseItem, updates)
        assertNull(updated.faceValueNum)
    }

    @Test
    fun testApplyUpdates_ignoresInternalKeysFromDetails() {
        val updates =
            mapOf(
                "new_image_base64" to "dummy_base64",
                "new_image_is_alt_image" to "true",
                "denomination_symbol" to "p",
            )
        val updated = ToolUpdateHelper.applyUpdates(baseItem, updates)
        assertEquals(baseItem.details, updated.details)
    }

    @Test
    fun testApplyUpdates_customFieldsRegisteredInUserAddedKeys() {
        val updates =
            mapOf(
                "perforation" to "14x14",
                "watermark" to "Crown",
            )

        val updated = ToolUpdateHelper.applyUpdates(baseItem, updates)

        assertEquals("14x14", updated.details["perforation"])
        assertEquals("Crown", updated.details["watermark"])
        val userKeys = updated.details["_user_added_keys"]?.split(",")?.toSet() ?: emptySet()
        assertTrue(userKeys.contains("perforation"))
        assertTrue(userKeys.contains("watermark"))
    }

    @Test
    fun testApplyUpdates_mergesWithExistingUserAddedKeys() {
        val itemWithUserKeys =
            baseItem.copy(
                details =
                    mapOf(
                        "color" to "red",
                        "_user_added_keys" to "color",
                    ),
            )

        val updates = mapOf("perforation" to "11x11")
        val updated = ToolUpdateHelper.applyUpdates(itemWithUserKeys, updates)

        assertEquals("11x11", updated.details["perforation"])
        val userKeys = updated.details["_user_added_keys"]?.split(",")?.toSet() ?: emptySet()
        assertTrue(userKeys.contains("color"))
        assertTrue(userKeys.contains("perforation"))
    }

    @Test
    fun testApplyUpdates_updatingExistingKeyDoesNotDuplicateInUserAddedKeys() {
        val item =
            baseItem.copy(
                details = mapOf("color" to "red"),
            )
        val updates = mapOf("color" to "blue")
        val updated = ToolUpdateHelper.applyUpdates(item, updates)

        assertEquals("blue", updated.details["color"])
        assertNull(updated.details["_user_added_keys"])
    }

    @Test
    fun testApplyUpdates_emptyUpdatesPreservesOriginal() {
        val updated = ToolUpdateHelper.applyUpdates(baseItem, emptyMap())
        assertEquals(baseItem.title, updated.title)
        assertEquals(baseItem.issueDate, updated.issueDate)
        assertEquals(baseItem.faceValue, updated.faceValue)
        assertEquals(baseItem.faceValueNum, updated.faceValueNum)
        assertEquals(baseItem.denominationName, updated.denominationName)
        assertEquals(baseItem.details, updated.details)
    }

    @Test
    fun testApplyUpdates_validNumericFaceValue() {
        val updates = mapOf("face_value_num" to "42.75")
        val updated = ToolUpdateHelper.applyUpdates(baseItem, updates)
        assertEquals(42.75, updated.faceValueNum)

        val negativeUpdates = mapOf("face_value_num" to "-3.50")
        val negativeUpdated = ToolUpdateHelper.applyUpdates(baseItem, negativeUpdates)
        assertEquals(-3.5, negativeUpdated.faceValueNum)
    }

    @Test
    fun testApplyUpdates_blankUserAddedKeysIgnored() {
        val item =
            baseItem.copy(
                details =
                    mapOf(
                        "color" to "red",
                        "_user_added_keys" to " , ,,   ,",
                    ),
            )
        val updates = mapOf("perforation" to "12")
        val updated = ToolUpdateHelper.applyUpdates(item, updates)

        assertEquals("12", updated.details["perforation"])
        val userKeys = updated.details["_user_added_keys"]?.split(",")?.toSet() ?: emptySet()
        assertEquals(setOf("perforation"), userKeys)
    }

    @Test
    fun testApplyUpdates_updatingExistingUserAddedKeyRetainsSet() {
        val item =
            baseItem.copy(
                details =
                    mapOf(
                        "watermark" to "Crown",
                        "_user_added_keys" to "watermark",
                    ),
            )
        val updates = mapOf("watermark" to "Star")
        val updated = ToolUpdateHelper.applyUpdates(item, updates)

        assertEquals("Star", updated.details["watermark"])
        val userKeys = updated.details["_user_added_keys"]?.split(",")?.toSet() ?: emptySet()
        assertEquals(setOf("watermark"), userKeys)
    }

    @Test
    fun testApplyUpdates_simultaneousStandardAndCustomUpdates() {
        val updates =
            mapOf(
                "title" to "New Stamp Title",
                "face_value" to "$2.00",
                "face_value_num" to "2.0",
                "custom_field_1" to "Val1",
                "custom_field_2" to "Val2",
            )
        val updated = ToolUpdateHelper.applyUpdates(baseItem, updates)

        assertEquals("New Stamp Title", updated.title)
        assertEquals("$2.00", updated.faceValue)
        assertEquals(2.0, updated.faceValueNum)
        assertEquals("Val1", updated.details["custom_field_1"])
        assertEquals("Val2", updated.details["custom_field_2"])
        assertEquals("red", updated.details["color"])

        val userKeys = updated.details["_user_added_keys"]?.split(",")?.toSet() ?: emptySet()
        assertTrue(userKeys.contains("custom_field_1"))
        assertTrue(userKeys.contains("custom_field_2"))
        assertTrue(!userKeys.contains("title"))
        assertTrue(!userKeys.contains("face_value"))
    }

    @Test
    fun testApplyUpdates_userAddedKeysInUpdatesIsIgnored() {
        val updates =
            mapOf(
                "_user_added_keys" to "injected_key",
                "real_custom_field" to "real_value",
            )
        val updated = ToolUpdateHelper.applyUpdates(baseItem, updates)

        assertEquals("real_value", updated.details["real_custom_field"])
        val userKeys = updated.details["_user_added_keys"]?.split(",")?.toSet() ?: emptySet()
        assertEquals(setOf("real_custom_field"), userKeys)
        assertTrue(!userKeys.contains("_user_added_keys"))
    }

    @Test
    fun testApplyUpdates_whitespaceTokensTrimmedInUserAddedKeys() {
        val itemWithSpaces =
            baseItem.copy(
                details =
                    mapOf(
                        "color" to "red",
                        "_user_added_keys" to "  watermark  ,  perforation  ",
                    ),
            )
        val updates = mapOf("color" to "green")
        val updated = ToolUpdateHelper.applyUpdates(itemWithSpaces, updates)

        val userKeys = updated.details["_user_added_keys"]?.split(",")?.toSet() ?: emptySet()
        assertEquals(setOf("watermark", "perforation"), userKeys)
    }

    @Test
    fun testApplyUpdates_blankDetailValueRemovesKey() {
        val itemWithNotes =
            baseItem.copy(
                details =
                    mapOf(
                        "color" to "red",
                        "Notes" to "BELGIE",
                        "_user_added_keys" to "Notes",
                    ),
            )
        val updates = mapOf("Notes" to "")
        val updated = ToolUpdateHelper.applyUpdates(itemWithNotes, updates)

        assertNull(updated.details["Notes"])
        assertEquals("red", updated.details["color"])
        assertNull(updated.details["_user_added_keys"])
    }
}
