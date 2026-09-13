package org.edranor.omnix.feature.catalog.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.ui.components.table.TableColumn
import org.junit.Rule
import kotlin.test.Test

class ReferenceItemCardLayoutTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createDummyItem(
        id: String = "item-1",
        title: String = "Penny Black",
        country: String = "United Kingdom",
        catalogCode: String = "SG-1",
        issueDate: String = "1840-05-06",
        faceValue: String = "1d",
        details: Map<String, String> = emptyMap(),
    ) = ReferenceItemModel(
        id = id,
        categoryId = CategoryId("cat-1"),
        categoryCode = null,
        categoryName = null,
        countryId = CountryId("country-1"),
        countryName = country,
        countryShortName = null,
        title = title,
        issueYear = 1840L,
        issueDate = issueDate,
        issueDateNum = null,
        faceValue = faceValue,
        faceValueNum = 1.0,
        denominationId = null,
        denominationName = "Penny",
        denominationSymbol = "d",
        denominationDisplayName = "Penny",
        denominationIsSymbolPrefix = false,
        catalogCode = catalogCode,
        defaultCatalogName = "Stanley Gibbons",
        defaultCatalogFullName = null,
        allCatalogs = emptyList(),
        primaryImage = null,
        altImage = null,
        images = emptyList(),
        details = details,
    )

    @Test
    fun testReferenceItemCard_rendersFieldLabelsAndValuesWithColon() {
        val item =
            createDummyItem(
                details = mapOf("Watermark" to "Small Crown"),
            )
        val columns =
            listOf(
                TableColumn.CoreDetail("title", "Title"),
                TableColumn.CoreDetail("catalog_code", "Catalog Ref"),
                TableColumn.CoreDetail("country", "Country"),
                TableColumn.CoreDetail("issued", "Issue Date"),
                TableColumn.DynamicDetail("Watermark", label = "Watermark"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                ReferenceItemCard(
                    item = item,
                    visibleColumns = columns,
                    columnAbbreviations = mapOf("issued" to "Issued"),
                    variantCache = emptyMap(),
                    labelWidth = 90f,
                    cardShowImages = false,
                )
            }
        }

        // Title
        composeTestRule.onNodeWithText("Penny Black").assertIsDisplayed()

        // Labels with colon
        composeTestRule.onNodeWithText("Catalog Ref:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Country:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Issued:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Watermark:").assertIsDisplayed()

        // Values
        composeTestRule.onNodeWithText("SG-1").assertIsDisplayed()
        composeTestRule.onNodeWithText("United Kingdom").assertIsDisplayed()
        composeTestRule.onNodeWithText("1840-05-06").assertIsDisplayed()
        composeTestRule.onNodeWithText("Small Crown").assertIsDisplayed()
    }

    @Test
    fun testReferenceItemCard_customLabelWidthRendersCorrectly() {
        val item = createDummyItem()
        val columns =
            listOf(
                TableColumn.CoreDetail("country", "Country"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                ReferenceItemCard(
                    item = item,
                    visibleColumns = columns,
                    variantCache = emptyMap(),
                    titleFieldCount = 0,
                    labelWidth = 120f,
                    cardShowImages = false,
                )
            }
        }

        composeTestRule.onNodeWithText("Country:").assertIsDisplayed()
        composeTestRule.onNodeWithText("United Kingdom").assertIsDisplayed()
    }

    @Test
    fun testReferenceItemCard_labelAlreadyEndingWithColonDoesNotDuplicateColon() {
        val item = createDummyItem()
        val columns =
            listOf(
                TableColumn.CoreDetail("country", "Country"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                ReferenceItemCard(
                    item = item,
                    visibleColumns = columns,
                    columnAbbreviations = mapOf("country" to "Country:"),
                    variantCache = emptyMap(),
                    titleFieldCount = 0,
                    labelColumnWidth = 100f,
                    cardShowImages = false,
                )
            }
        }

        composeTestRule.onNodeWithText("Country:").assertIsDisplayed()
        composeTestRule.onNodeWithText("United Kingdom").assertIsDisplayed()
    }
}
