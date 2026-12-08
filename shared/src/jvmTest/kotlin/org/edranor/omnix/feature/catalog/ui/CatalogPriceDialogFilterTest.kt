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

import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import kotlin.test.Test
import kotlin.test.assertEquals

class CatalogPriceDialogFilterTest {
    private val sampleConditions =
        listOf(
            ConditionModel(id = 1L, code = "UNC", description = "Uncirculated Note", categoryId = "cat_banknotes"),
            ConditionModel(id = 2L, code = "AU", description = "About Uncirculated Note", categoryId = "cat_banknotes"),
            ConditionModel(id = 3L, code = "MS-65", description = "Gem Uncirculated Coin", categoryId = "cat_coins"),
            ConditionModel(id = 4L, code = "XF-40", description = "Extremely Fine Coin", categoryId = "cat_coins"),
            ConditionModel(id = 5L, code = "MNH", description = "Mint Never Hinged", categoryId = "cat_stamps"),
            ConditionModel(id = 6L, code = "GEN", description = "Universal Grade", categoryId = null),
        )

    @Test
    fun `filters conditions to coins category and universal grades after switching from banknotes`() {
        val banknoteGrades = filterConditionsForCategory(sampleConditions, categoryId = "cat_banknotes")
        assertEquals(listOf("UNC", "AU", "GEN"), banknoteGrades.map { it.code })

        val coinGrades = filterConditionsForCategory(sampleConditions, categoryId = "cat_coins")
        assertEquals(listOf("MS-65", "XF-40", "GEN"), coinGrades.map { it.code })
    }

    @Test
    fun `returns all conditions when categoryId is null or blank`() {
        assertEquals(sampleConditions, filterConditionsForCategory(sampleConditions, categoryId = null))
        assertEquals(sampleConditions, filterConditionsForCategory(sampleConditions, categoryId = "   "))
    }

    @Test
    fun `preserves existing selectedConditionId even if it belongs to another category`() {
        val coinGrades =
            filterConditionsForCategory(
                conditions = sampleConditions,
                categoryId = "cat_coins",
                selectedConditionId = 1L,
            )
        assertEquals(listOf("UNC", "MS-65", "XF-40", "GEN"), coinGrades.map { it.code })
    }
}
