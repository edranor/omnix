@file:Suppress("ktlint:standard:max-line-length")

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

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.DataSourceId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.junit.Rule
import kotlin.test.Test

class VariantBadgesTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createDummyItem(
        id: String,
        dataSourceItemId: String? = null,
        sourceRef: String? = null,
        majorVariantRootDataSourceItemId: String? = null,
        majorVariantRootSourceRef: String? = null,
        minorVariantRootDataSourceItemId: String? = null,
        minorVariantRootSourceRef: String? = null,
        overprintRootDataSourceItemId: String? = null,
        overprintRootSourceRef: String? = null,
    ) = ReferenceItemModel(
        id = id,
        categoryId = CategoryId("category1"),
        categoryCode = null, categoryName = null, countryId = CountryId("country1"),
        countryName = "Country",
        countryShortName = "CO",
        title = "Title $id",
        issueYear = 2024L,
        issueDate = null,
        issueDateNum = null,
        faceValue = "1",
        faceValueNum = 1.0,
        denominationId = null,
        denominationName = null,
        denominationSymbol = null,
        denominationDisplayName = null,
        denominationIsSymbolPrefix = false,
        dataSourceId = DataSourceId("source1"),
        dataSourceItemId = sourceRef ?: dataSourceItemId,
        majorVariantRootDataSourceId = null,
        majorVariantRootDataSourceItemId = majorVariantRootSourceRef ?: majorVariantRootDataSourceItemId,
        minorVariantRootDataSourceId = null,
        minorVariantRootDataSourceItemId = minorVariantRootSourceRef ?: minorVariantRootDataSourceItemId,
        overprintRootDataSourceId = null,
        overprintRootDataSourceItemId = overprintRootSourceRef ?: overprintRootDataSourceItemId,
        catalogCode = "CC-$id",
        defaultCatalogName = "Default",
        defaultCatalogFullName = null,
        dataSourceCode = "SC-$id",
        dataSource = null,
        allCatalogs = emptyList(),
        primaryImage = null,
        images = emptyList(),
        details = emptyMap(),
    )

    @Test
    fun testVariantBadges_noVariants_rendersNothing() {
        val item = createDummyItem(id = "1")

        composeTestRule.setContent {
            VariantBadges(item = item)
        }

        // Assert nothing is displayed since there are no variant roots
        composeTestRule.onNodeWithText("Maj").assertDoesNotExist()
        composeTestRule.onNodeWithText("Min").assertDoesNotExist()
        composeTestRule.onNodeWithText("Ovp").assertDoesNotExist()
    }

    @Test
    fun testVariantBadges_majorVariant_rendersBadge() {
        val item =
            createDummyItem(
                id = "1",
                sourceRef = "REF-2",
                majorVariantRootSourceRef = "REF-1",
            )

        composeTestRule.setContent {
            VariantBadges(
                item = item,
                onLoadMajorVariants = { _, _ -> },
            )
        }

        composeTestRule.onNodeWithText("Maj").assertIsDisplayed()
        composeTestRule.onNodeWithText("Min").assertDoesNotExist()
        composeTestRule.onNodeWithText("Ovp").assertDoesNotExist()
    }

    @Test
    fun testVariantBadges_allVariants_rendersBadges() {
        val item =
            createDummyItem(
                id = "1",
                sourceRef = "REF-1",
                majorVariantRootSourceRef = "REF-1",
                minorVariantRootSourceRef = "REF-1",
                overprintRootSourceRef = "REF-1",
            )

        composeTestRule.setContent {
            VariantBadges(
                item = item,
                onLoadMajorVariants = { _, _ -> },
                onLoadMinorVariants = { _, _ -> },
                onLoadOverprintVariants = { _, _ -> },
            )
        }

        composeTestRule.onNodeWithText("Maj (Base)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Min (Base)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Ovp (Base)").assertIsDisplayed()
    }
}
