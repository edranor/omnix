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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CollectibleSetItemModelTest {
    @Test
    fun testDisplayFaceValueSuffixSymbol() {
        val item =
            CollectibleSetItemModel(
                setId = "s1",
                referenceItemId = "i1",
                title = "1d Wilding",
                faceValue = "1",
                denominationSymbol = "d",
                denominationIsSymbolPrefix = 0L,
            )
        assertEquals("1d", item.displayFaceValue)
    }

    @Test
    fun testDisplayFaceValueAlreadyContainsSymbol() {
        val item =
            CollectibleSetItemModel(
                setId = "s1",
                referenceItemId = "i1",
                title = "1/2d Wilding",
                faceValue = "1/2d",
                denominationSymbol = "d",
                denominationIsSymbolPrefix = 0L,
            )
        assertEquals("1/2d", item.displayFaceValue)
    }

    @Test
    fun testDisplayFaceValuePrefixSymbol() {
        val item =
            CollectibleSetItemModel(
                setId = "s1",
                referenceItemId = "i1",
                title = "5 Dollar Stamp",
                faceValue = "5",
                denominationSymbol = "$",
                denominationIsSymbolPrefix = 1L,
            )
        assertEquals("$5", item.displayFaceValue)
    }

    @Test
    fun testDisplayFaceValueWithoutDenominationSymbol() {
        val item =
            CollectibleSetItemModel(
                setId = "s1",
                referenceItemId = "i1",
                title = "No Symbol Stamp",
                faceValue = "10",
                denominationSymbol = null,
            )
        assertEquals("10", item.displayFaceValue)
    }

    @Test
    fun testDisplayFaceValueNull() {
        val item =
            CollectibleSetItemModel(
                setId = "s1",
                referenceItemId = "i1",
                title = "Null Face Value",
                faceValue = null,
            )
        assertNull(item.displayFaceValue)
    }

    @Test
    fun testCandidateDisplayFaceValue() {
        val candidate =
            ReferenceItemCandidate(
                id = "c1",
                title = "1d Wilding Candidate",
                faceValue = "1",
                denominationSymbol = "d",
                denominationIsSymbolPrefix = 0L,
            )
        assertEquals("1d", candidate.displayFaceValue)
    }

    @Test
    fun testMemberItemToReferenceItemModelWithMultipleImages() {
        val item =
            CollectibleSetItemModel(
                setId = "set_1",
                referenceItemId = "ref_1",
                title = "6d Postal Union",
                primaryImage = "db://image/front",
                images = listOf("db://image/front", "db://image/back"),
            )
        val refModel = item.toReferenceItemModel()
        assertEquals("ref_1", refModel.id)
        assertEquals("6d Postal Union", refModel.title)
        assertEquals("db://image/front", refModel.primaryImage)
        assertEquals(listOf("db://image/front", "db://image/back"), refModel.images)
    }

    @Test
    fun testCandidateToReferenceItemModelWithMultipleImages() {
        val candidate =
            ReferenceItemCandidate(
                id = "ref_2",
                title = "2 1/2d Postal Union",
                primaryImage = "db://image/img1",
                images = listOf("db://image/img1", "db://image/img2", "db://image/img3"),
            )
        val refModel = candidate.toReferenceItemModel()
        assertEquals("ref_2", refModel.id)
        assertEquals(listOf("db://image/img1", "db://image/img2", "db://image/img3"), refModel.images)
    }
}
