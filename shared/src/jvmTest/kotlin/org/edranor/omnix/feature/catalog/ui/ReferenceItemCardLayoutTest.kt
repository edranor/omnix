package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.ui.components.table.TableColumn
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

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

    @Test
    fun testReferenceItemCard_customColumnWidthRendersCorrectly() {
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
                    labelWidth = 80f,
                    columnWidth = 300f,
                    cardShowImages = false,
                )
            }
        }

        composeTestRule.onNodeWithText("Country:").assertIsDisplayed()
        composeTestRule.onNodeWithText("United Kingdom").assertIsDisplayed()
    }

    @Test
    fun testReferenceItemCard_adaptsToNarrowWidthWithoutError() {
        val item =
            createDummyItem(
                details = mapOf("Description" to "Operation Bernhard counterfeit"),
            )
        val columns =
            listOf(
                TableColumn.CoreDetail("title", "Title"),
                TableColumn.CoreDetail("country", "Country"),
                TableColumn.CoreDetail("issued", "Issue Date"),
                TableColumn.CoreDetail("face_value", "Face Value"),
                TableColumn.DynamicDetail("Description", label = "Description"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.width(350.dp)) {
                    ReferenceItemCard(
                        item = item,
                        visibleColumns = columns,
                        variantCache = emptyMap(),
                        cardShowImages = false,
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Country:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Issue Date:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Face Value:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Description:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Operation Bernhard counterfeit").assertIsDisplayed()
    }

    @Test
    fun testReferenceItemCard_adaptsToWideWidth() {
        val item =
            createDummyItem(
                details = mapOf("Description" to "Operation Bernhard counterfeit"),
            )
        val columns =
            listOf(
                TableColumn.CoreDetail("title", "Title"),
                TableColumn.CoreDetail("country", "Country"),
                TableColumn.CoreDetail("issued", "Issue Date"),
                TableColumn.CoreDetail("face_value", "Face Value"),
                TableColumn.DynamicDetail("Description", label = "Description"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.width(1200.dp)) {
                    ReferenceItemCard(
                        item = item,
                        visibleColumns = columns,
                        variantCache = emptyMap(),
                        cardShowImages = false,
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Country:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Issue Date:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Face Value:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Description:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Operation Bernhard counterfeit").assertIsDisplayed()
    }

    @Test
    fun testReferenceItemCard_rendersBanknoteWithImagesShown() {
        val banknoteItem =
            createDummyItem(
                id = "banknote-1",
                title = "10 Pounds White Note",
                country = "Great Britain",
                catalogCode = "P-336a.1",
            ).copy(
                categoryCode = "banknotes",
                categoryName = "Banknotes",
            )
        val columns =
            listOf(
                TableColumn.CoreDetail("title", "Title"),
                TableColumn.CoreDetail("country", "Country"),
                TableColumn.CoreDetail("catalog_code", "Catalog Ref"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                ReferenceItemCard(
                    item = banknoteItem,
                    visibleColumns = columns,
                    variantCache = emptyMap(),
                    cardShowImages = true,
                    imageSize = 120f,
                )
            }
        }

        composeTestRule.onNodeWithText("10 Pounds White Note").assertIsDisplayed()
        composeTestRule.onNodeWithText("Country:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Great Britain").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Image Placeholder").assertIsDisplayed()
    }

    @Test
    fun testReferenceItemCard_rendersNonBanknoteWithImagesShown() {
        val coinItem =
            createDummyItem(
                id = "coin-1",
                title = "Sovereign",
                country = "Great Britain",
                catalogCode = "KM-123",
            ).copy(
                categoryCode = "coins",
                categoryName = "Coins",
            )
        val columns =
            listOf(
                TableColumn.CoreDetail("title", "Title"),
                TableColumn.CoreDetail("country", "Country"),
                TableColumn.CoreDetail("catalog_code", "Catalog Ref"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                ReferenceItemCard(
                    item = coinItem,
                    visibleColumns = columns,
                    variantCache = emptyMap(),
                    cardShowImages = true,
                    imageSize = 120f,
                )
            }
        }

        composeTestRule.onNodeWithText("Sovereign").assertIsDisplayed()
        composeTestRule.onNodeWithText("Country:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Great Britain").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Image Placeholder").assertIsDisplayed()
    }

    @Test
    fun testReferenceItemCard_fieldsFitInColumn_stackedVerticallyInSingleColumn() {
        // Reproduces screenshot scenario: 4 fields on wide screen with default maxHeight=120dp.
        // Should be stacked vertically in 1 column instead of 4 separate columns across a row.
        val item =
            createDummyItem(
                details = mapOf("Description" to "Dimensions: 220x290 mm"),
            )
        val columns =
            listOf(
                TableColumn.CoreDetail("title", "Title"),
                TableColumn.CoreDetail("country", "Country"),
                TableColumn.CoreDetail("issued", "Issue Date"),
                TableColumn.CoreDetail("face_value", "Face Value"),
                TableColumn.DynamicDetail("Description", label = "Description"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.width(1200.dp)) {
                    ReferenceItemCard(
                        item = item,
                        visibleColumns = columns,
                        variantCache = emptyMap(),
                        cardShowImages = false,
                        maxHeight = 120f,
                    )
                }
            }
        }

        val countryBounds = composeTestRule.onNodeWithText("Country:").getUnclippedBoundsInRoot()
        val issueDateBounds = composeTestRule.onNodeWithText("Issue Date:").getUnclippedBoundsInRoot()
        val faceValueBounds = composeTestRule.onNodeWithText("Face Value:").getUnclippedBoundsInRoot()
        val descriptionBounds = composeTestRule.onNodeWithText("Description:").getUnclippedBoundsInRoot()

        // All fields are in the same vertical column (same left alignment)
        assertEquals(countryBounds.left, issueDateBounds.left)
        assertEquals(countryBounds.left, faceValueBounds.left)
        assertEquals(countryBounds.left, descriptionBounds.left)

        // Stacked vertically downwards
        assertTrue(countryBounds.bottom <= issueDateBounds.top)
        assertTrue(issueDateBounds.bottom <= faceValueBounds.top)
        assertTrue(faceValueBounds.bottom <= descriptionBounds.top)
    }

    @Test
    fun testReferenceItemCard_fieldsExceedMaxRows_wrapsToNextColumn() {
        // With maxHeight=48dp, calculateMaxRowsPerColumn(48) = 2 rows per column.
        // 4 fields should split into 2 columns (2 in col 0, 2 in col 1).
        val item =
            createDummyItem(
                details = mapOf("Description" to "Dimensions: 220x290 mm"),
            )
        val columns =
            listOf(
                TableColumn.CoreDetail("title", "Title"),
                TableColumn.CoreDetail("country", "Country"),
                TableColumn.CoreDetail("issued", "Issue Date"),
                TableColumn.CoreDetail("face_value", "Face Value"),
                TableColumn.DynamicDetail("Description", label = "Description"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.width(1200.dp)) {
                    ReferenceItemCard(
                        item = item,
                        visibleColumns = columns,
                        variantCache = emptyMap(),
                        cardShowImages = false,
                        maxHeight = 48f,
                    )
                }
            }
        }

        val countryBounds = composeTestRule.onNodeWithText("Country:").getUnclippedBoundsInRoot()
        val issueDateBounds = composeTestRule.onNodeWithText("Issue Date:").getUnclippedBoundsInRoot()
        val faceValueBounds = composeTestRule.onNodeWithText("Face Value:").getUnclippedBoundsInRoot()
        val descriptionBounds = composeTestRule.onNodeWithText("Description:").getUnclippedBoundsInRoot()

        // Country & Issue Date in Column 0
        assertEquals(countryBounds.left, issueDateBounds.left)
        assertTrue(countryBounds.bottom <= issueDateBounds.top)

        // Face Value & Description in Column 1 (to the right of Column 0)
        assertEquals(faceValueBounds.left, descriptionBounds.left)
        assertTrue(faceValueBounds.bottom <= descriptionBounds.top)
        assertTrue(faceValueBounds.left > countryBounds.left)
    }

    @Test
    fun testReferenceItemCard_narrowWindow_constrainsToSingleColumnEvenIfExceedingRows() {
        // Even if maxHeight only allows 2 rows, a narrow container (maxColumns=1) forces 1 column
        val item =
            createDummyItem(
                details = mapOf("Description" to "Dimensions: 220x290 mm"),
            )
        val columns =
            listOf(
                TableColumn.CoreDetail("title", "Title"),
                TableColumn.CoreDetail("country", "Country"),
                TableColumn.CoreDetail("issued", "Issue Date"),
                TableColumn.CoreDetail("face_value", "Face Value"),
                TableColumn.DynamicDetail("Description", label = "Description"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.width(300.dp)) {
                    ReferenceItemCard(
                        item = item,
                        visibleColumns = columns,
                        variantCache = emptyMap(),
                        cardShowImages = false,
                        maxHeight = 48f,
                    )
                }
            }
        }

        val countryBounds = composeTestRule.onNodeWithText("Country:").getUnclippedBoundsInRoot()
        val issueDateBounds = composeTestRule.onNodeWithText("Issue Date:").getUnclippedBoundsInRoot()
        val faceValueBounds = composeTestRule.onNodeWithText("Face Value:").getUnclippedBoundsInRoot()
        val descriptionBounds = composeTestRule.onNodeWithText("Description:").getUnclippedBoundsInRoot()

        // All 4 stay in 1 column due to width restriction
        assertEquals(countryBounds.left, issueDateBounds.left)
        assertEquals(countryBounds.left, faceValueBounds.left)
        assertEquals(countryBounds.left, descriptionBounds.left)
    }

    @Test
    fun testReferenceItemCard_zeroOrNegativeMaxHeight_rendersWithoutCrashing() {
        val item = createDummyItem()
        val columns =
            listOf(
                TableColumn.CoreDetail("title", "Title"),
                TableColumn.CoreDetail("country", "Country"),
                TableColumn.CoreDetail("issued", "Issue Date"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                ReferenceItemCard(
                    item = item,
                    visibleColumns = columns,
                    variantCache = emptyMap(),
                    cardShowImages = false,
                    maxHeight = 0f,
                )
            }
        }

        composeTestRule.onNodeWithText("Country:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Issue Date:").assertIsDisplayed()
    }

    @Test
    fun testReferenceItemCard_comicCardsScreenshotScenario_stackedVerticallyBesideImage() {
        val item =
            createDummyItem(
                id = "comic-1",
                title = "UK-AH-0013 - Asterix and the Laurel Wreath",
                country = "Great Britain",
                issueDate = "1976",
                faceValue = "80p",
                details = mapOf("Description" to "Dimensions: 220x290 mm"),
            )
        val columns =
            listOf(
                TableColumn.CoreDetail("title", "Title"),
                TableColumn.CoreDetail("country", "Country"),
                TableColumn.CoreDetail("issued", "Issue Date"),
                TableColumn.CoreDetail("face_value", "Face Value"),
                TableColumn.DynamicDetail("Description", label = "Description"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.width(1200.dp)) {
                    ReferenceItemCard(
                        item = item,
                        visibleColumns = columns,
                        variantCache = emptyMap(),
                        cardShowImages = true,
                        imageSize = 120f,
                        maxHeight = 120f,
                    )
                }
            }
        }

        val imageBounds = composeTestRule.onNodeWithContentDescription("Image Placeholder").getUnclippedBoundsInRoot()
        val countryBounds = composeTestRule.onNodeWithText("Country:").getUnclippedBoundsInRoot()
        val issueDateBounds = composeTestRule.onNodeWithText("Issue Date:").getUnclippedBoundsInRoot()
        val faceValueBounds = composeTestRule.onNodeWithText("Face Value:").getUnclippedBoundsInRoot()
        val descriptionBounds = composeTestRule.onNodeWithText("Description:").getUnclippedBoundsInRoot()

        // Fields are positioned to the right of the image box
        assertTrue(countryBounds.left >= imageBounds.right)

        // All 4 body fields share the same vertical column (left alignment)
        assertEquals(countryBounds.left, issueDateBounds.left)
        assertEquals(countryBounds.left, faceValueBounds.left)
        assertEquals(countryBounds.left, descriptionBounds.left)

        // Fields are stacked vertically downwards beside the 120dp image box
        assertTrue(countryBounds.bottom <= issueDateBounds.top)
        assertTrue(issueDateBounds.bottom <= faceValueBounds.top)
        assertTrue(faceValueBounds.bottom <= descriptionBounds.top)
    }

    @Test
    fun testReferenceItemCard_eightFieldsWithMaxRowsFive_flowsIntoTwoColumnsWithoutExpandingHeight() {
        val item =
            createDummyItem(
                details =
                    mapOf(
                        "Watermark" to "Crown CA",
                        "Perforation" to "14",
                        "Printing" to "Typography",
                        "Paper" to "Chalk-surfaced",
                        "Description" to "Dimensions: 220x290 mm",
                    ),
            )
        val columns =
            listOf(
                TableColumn.CoreDetail("title", "Title"),
                TableColumn.CoreDetail("country", "Country"),
                TableColumn.CoreDetail("issued", "Issue Date"),
                TableColumn.CoreDetail("face_value", "Face Value"),
                TableColumn.DynamicDetail("Watermark", label = "Watermark"),
                TableColumn.DynamicDetail("Perforation", label = "Perforation"),
                TableColumn.DynamicDetail("Printing", label = "Printing"),
                TableColumn.DynamicDetail("Paper", label = "Paper"),
                TableColumn.DynamicDetail("Description", label = "Description"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.width(1200.dp)) {
                    ReferenceItemCard(
                        item = item,
                        visibleColumns = columns,
                        variantCache = emptyMap(),
                        cardShowImages = true,
                        imageSize = 120f,
                        maxHeight = 120f,
                    )
                }
            }
        }

        val countryBounds = composeTestRule.onNodeWithText("Country:").getUnclippedBoundsInRoot()
        val issueDateBounds = composeTestRule.onNodeWithText("Issue Date:").getUnclippedBoundsInRoot()
        val faceValueBounds = composeTestRule.onNodeWithText("Face Value:").getUnclippedBoundsInRoot()
        val watermarkBounds = composeTestRule.onNodeWithText("Watermark:").getUnclippedBoundsInRoot()

        val perforationBounds = composeTestRule.onNodeWithText("Perforation:").getUnclippedBoundsInRoot()
        val printingBounds = composeTestRule.onNodeWithText("Printing:").getUnclippedBoundsInRoot()
        val paperBounds = composeTestRule.onNodeWithText("Paper:").getUnclippedBoundsInRoot()
        val descriptionBounds = composeTestRule.onNodeWithText("Description:").getUnclippedBoundsInRoot()

        // Column 0 fields are aligned vertically in the first column
        assertEquals(countryBounds.left, issueDateBounds.left)
        assertEquals(countryBounds.left, faceValueBounds.left)
        assertEquals(countryBounds.left, watermarkBounds.left)

        // Column 1 fields are aligned vertically in the second column
        assertEquals(perforationBounds.left, printingBounds.left)
        assertEquals(perforationBounds.left, paperBounds.left)
        assertEquals(perforationBounds.left, descriptionBounds.left)

        // Column 1 is positioned horizontally to the right of Column 0
        assertTrue(perforationBounds.left > countryBounds.left)

        // Fields in Column 0 stacked vertically
        assertTrue(countryBounds.bottom <= issueDateBounds.top)
        assertTrue(issueDateBounds.bottom <= faceValueBounds.top)
        assertTrue(faceValueBounds.bottom <= watermarkBounds.top)

        // Fields in Column 1 stacked vertically
        assertTrue(perforationBounds.bottom <= printingBounds.top)
        assertTrue(printingBounds.bottom <= paperBounds.top)
        assertTrue(paperBounds.bottom <= descriptionBounds.top)

        // Heights of both columns do not exceed maxHeight (120dp)
        assertTrue(watermarkBounds.bottom - countryBounds.top <= 120.dp)
        assertTrue(descriptionBounds.bottom - perforationBounds.top <= 120.dp)
    }

    @Test
    fun testReferenceItemCard_multiLineDescription_doesNotExpandCardHeightBeyondMaxHeight() {
        val longMultiLineDescription =
            "Dimensions: 220x290 mm\nDetailed note line 2\nDetailed note line 3\nAdditional provenance note line 4"
        val item =
            createDummyItem(
                details =
                    mapOf(
                        "Watermark" to "Crown CA",
                        "Perforation" to "14",
                        "Printing" to "Typography",
                        "Paper" to "Chalk-surfaced",
                        "Description" to longMultiLineDescription,
                    ),
            )
        val columns =
            listOf(
                TableColumn.CoreDetail("title", "Title"),
                TableColumn.CoreDetail("country", "Country"),
                TableColumn.CoreDetail("issued", "Issue Date"),
                TableColumn.CoreDetail("face_value", "Face Value"),
                TableColumn.DynamicDetail("Watermark", label = "Watermark"),
                TableColumn.DynamicDetail("Perforation", label = "Perforation"),
                TableColumn.DynamicDetail("Printing", label = "Printing"),
                TableColumn.DynamicDetail("Paper", label = "Paper"),
                TableColumn.DynamicDetail("Description", label = "Description"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.width(1200.dp)) {
                    ReferenceItemCard(
                        item = item,
                        visibleColumns = columns,
                        variantCache = emptyMap(),
                        cardShowImages = true,
                        imageSize = 120f,
                        maxHeight = 120f,
                    )
                }
            }
        }

        val perforationBounds = composeTestRule.onNodeWithText("Perforation:").getUnclippedBoundsInRoot()
        val descriptionBounds = composeTestRule.onNodeWithText("Description:").getUnclippedBoundsInRoot()

        // With maxLines = 1, description does not blow out column height
        assertTrue(descriptionBounds.bottom - perforationBounds.top <= 120.dp)
    }

    @Test
    fun testReferenceItemCard_nineFieldsWithMaxRowsFive_flowsIntoTwoColumnsWithoutExpandingHeight() {
        val item =
            createDummyItem(
                details =
                    mapOf(
                        "Watermark" to "Crown CA",
                        "Perforation" to "14",
                        "Printing" to "Typography",
                        "Paper" to "Chalk-surfaced",
                        "Color" to "Carmine",
                        "Description" to "Dimensions: 220x290 mm",
                    ),
            )
        val columns =
            listOf(
                TableColumn.CoreDetail("title", "Title"),
                TableColumn.CoreDetail("country", "Country"),
                TableColumn.CoreDetail("issued", "Issue Date"),
                TableColumn.CoreDetail("face_value", "Face Value"),
                TableColumn.DynamicDetail("Watermark", label = "Watermark"),
                TableColumn.DynamicDetail("Perforation", label = "Perforation"),
                TableColumn.DynamicDetail("Printing", label = "Printing"),
                TableColumn.DynamicDetail("Paper", label = "Paper"),
                TableColumn.DynamicDetail("Color", label = "Color"),
                TableColumn.DynamicDetail("Description", label = "Description"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.width(1200.dp)) {
                    ReferenceItemCard(
                        item = item,
                        visibleColumns = columns,
                        variantCache = emptyMap(),
                        cardShowImages = true,
                        imageSize = 120f,
                        maxHeight = 120f,
                    )
                }
            }
        }

        val countryBounds = composeTestRule.onNodeWithText("Country:").getUnclippedBoundsInRoot()
        val perforationBounds = composeTestRule.onNodeWithText("Perforation:").getUnclippedBoundsInRoot()
        val printingBounds = composeTestRule.onNodeWithText("Printing:").getUnclippedBoundsInRoot()
        val descriptionBounds = composeTestRule.onNodeWithText("Description:").getUnclippedBoundsInRoot()

        // Column 0 has 5 fields (country .. perforation)
        // Column 1 has 4 fields (printing .. description)
        assertTrue(printingBounds.left > countryBounds.left)
        assertTrue(perforationBounds.bottom - countryBounds.top <= 120.dp)
        assertTrue(descriptionBounds.bottom - printingBounds.top <= 120.dp)
    }

    @Test
    fun testReferenceItemCard_longCatalogCodeWithInfoPopup_doesNotExpandCardHeightBeyondMaxHeight() {
        val longCode = "SG-1234567890-VERY-LONG-CATALOG-CODE-NUMBER-EXTRA-DETAILS"
        val item =
            createDummyItem(
                catalogCode = longCode,
                details =
                    mapOf(
                        "Watermark" to "Crown CA",
                        "Perforation" to "14",
                        "Printing" to "Typography",
                        "Paper" to "Chalk-surfaced",
                        "Description" to "Dimensions: 220x290 mm",
                    ),
            )
        val columns =
            listOf(
                TableColumn.CoreDetail("title", "Title"),
                TableColumn.CoreDetail("catalog_code", "Catalog Code"),
                TableColumn.CoreDetail("country", "Country"),
                TableColumn.CoreDetail("issued", "Issue Date"),
                TableColumn.CoreDetail("face_value", "Face Value"),
                TableColumn.DynamicDetail("Watermark", label = "Watermark"),
                TableColumn.DynamicDetail("Perforation", label = "Perforation"),
                TableColumn.DynamicDetail("Printing", label = "Printing"),
                TableColumn.DynamicDetail("Paper", label = "Paper"),
                TableColumn.DynamicDetail("Description", label = "Description"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.width(1200.dp)) {
                    ReferenceItemCard(
                        item = item,
                        visibleColumns = columns,
                        variantCache = emptyMap(),
                        cardShowImages = true,
                        imageSize = 120f,
                        maxHeight = 120f,
                    )
                }
            }
        }

        val catCodeBounds = composeTestRule.onNodeWithText("Catalog Code:").getUnclippedBoundsInRoot()
        val watermarkBounds = composeTestRule.onNodeWithText("Watermark:").getUnclippedBoundsInRoot()
        val perforationBounds = composeTestRule.onNodeWithText("Perforation:").getUnclippedBoundsInRoot()
        val descriptionBounds = composeTestRule.onNodeWithText("Description:").getUnclippedBoundsInRoot()

        // 9 body fields total (catalog_code, country, issued, face_value, watermark in col 0; perforation, printing, paper, description in col 1)
        assertTrue(perforationBounds.left > catCodeBounds.left)
        assertTrue(watermarkBounds.bottom - catCodeBounds.top <= 120.dp)
        assertTrue(descriptionBounds.bottom - perforationBounds.top <= 120.dp)
    }

    @Test
    fun testReferenceItemCard_reserveSpaceFalse_omitsBlankField() {
        val item = createDummyItem(details = emptyMap())
        val columns =
            listOf(
                TableColumn.CoreDetail("country", "Country"),
                TableColumn.DynamicDetail("Watermark", label = "Watermark"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                ReferenceItemCard(
                    item = item,
                    visibleColumns = columns,
                    variantCache = emptyMap(),
                    titleFieldCount = 0,
                    cardShowImages = false,
                    fieldReserveSpaces = mapOf("Watermark" to false),
                )
            }
        }

        composeTestRule.onNodeWithText("Country:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Watermark:").assertDoesNotExist()
    }

    @Test
    fun testReferenceItemCard_reserveSpaceTrue_rendersLabelForBlankField() {
        val item = createDummyItem(details = emptyMap())
        val columns =
            listOf(
                TableColumn.CoreDetail("country", "Country"),
                TableColumn.DynamicDetail("Watermark", label = "Watermark"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                ReferenceItemCard(
                    item = item,
                    visibleColumns = columns,
                    variantCache = emptyMap(),
                    titleFieldCount = 0,
                    cardShowImages = false,
                    fieldReserveSpaces = mapOf("Watermark" to true),
                )
            }
        }

        composeTestRule.onNodeWithText("Country:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Watermark:").assertIsDisplayed()
    }

    @Test
    fun testReferenceItemCard_wrapOption_rendersWrappedFieldWithoutError() {
        val descriptionText = "This is a long description that is configured to wrap onto multiple lines in card view"
        val item =
            createDummyItem(
                details = mapOf("Description" to descriptionText),
            )
        val columns =
            listOf(
                TableColumn.CoreDetail("country", "Country"),
                TableColumn.DynamicDetail("Description", label = "Description"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                ReferenceItemCard(
                    item = item,
                    visibleColumns = columns,
                    variantCache = emptyMap(),
                    titleFieldCount = 0,
                    cardShowImages = false,
                    fieldWraps = mapOf("Description" to true),
                )
            }
        }

        composeTestRule.onNodeWithText("Description:").assertIsDisplayed()
        composeTestRule.onNodeWithText(descriptionText).assertIsDisplayed()
    }

    @Test
    fun testReferenceItemCard_wrappedDescriptionExceedingRemainingSpace_startsAtTopOfNextColumnAndTruncatesWithoutFlowing() {
        val longDescription =
            (1..12).joinToString("\n") { "Detailed coin description line $it with extended text" }
        val item =
            createDummyItem(
                details = mapOf("Description" to longDescription),
            )
        val columns =
            listOf(
                TableColumn.CoreDetail("title", "Title"),
                TableColumn.CoreDetail("country", "Country"),
                TableColumn.CoreDetail("issued", "Issue Date"),
                TableColumn.CoreDetail("face_value", "Face Value"),
                TableColumn.DynamicDetail("Description", label = "Description"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.width(1200.dp)) {
                    ReferenceItemCard(
                        item = item,
                        visibleColumns = columns,
                        variantCache = emptyMap(),
                        cardShowImages = true,
                        imageSize = 120f,
                        maxHeight = 120f,
                        fieldWraps = mapOf("Description" to true),
                    )
                }
            }
        }

        val countryBounds = composeTestRule.onNodeWithText("Country:").getUnclippedBoundsInRoot()
        val issueDateBounds = composeTestRule.onNodeWithText("Issue Date:").getUnclippedBoundsInRoot()
        val faceValueBounds = composeTestRule.onNodeWithText("Face Value:").getUnclippedBoundsInRoot()
        val descriptionBounds = composeTestRule.onNodeWithText("Description:").getUnclippedBoundsInRoot()

        // Column 0 has Country, Issue Date, Face Value vertically stacked
        assertEquals(countryBounds.left, issueDateBounds.left)
        assertEquals(countryBounds.left, faceValueBounds.left)
        assertTrue(countryBounds.bottom <= issueDateBounds.top)
        assertTrue(issueDateBounds.bottom <= faceValueBounds.top)

        // Description does not fit in remaining space of Column 0, so it starts at the top of the next column
        assertTrue(descriptionBounds.left > countryBounds.left)
        assertEquals(countryBounds.top, descriptionBounds.top)

        // Card column heights do not exceed maxHeight (120dp)
        assertTrue(faceValueBounds.bottom - countryBounds.top <= 120.dp)
        assertTrue(descriptionBounds.bottom - descriptionBounds.top <= 120.dp)

        // Only one Description node exists, verifying no continuation column was created for the description
        composeTestRule.onAllNodesWithText("Description:").assertCountEquals(1)
        composeTestRule.onAllNodesWithText(longDescription).assertCountEquals(1)
    }

    @Test
    fun testReferenceItemCard_truncatedDescription_showsFullTextInTooltip() {
        val longDescription =
            (1..10).joinToString("\n") { "Detailed line $it of coin info" }
        val item =
            createDummyItem(
                details = mapOf("Description" to longDescription),
            )
        val columns =
            listOf(
                TableColumn.CoreDetail("country", "Country"),
                TableColumn.CoreDetail("issued", "Issue Date"),
                TableColumn.CoreDetail("face_value", "Face Value"),
                TableColumn.DynamicDetail("Description", label = "Description"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.width(800.dp)) {
                    ReferenceItemCard(
                        item = item,
                        visibleColumns = columns,
                        variantCache = emptyMap(),
                        cardShowImages = false,
                        maxHeight = 120f,
                        fieldWraps = mapOf("Description" to true),
                    )
                }
            }
        }

        // Before click, only 1 node with description text exists (the card field)
        composeTestRule.onAllNodesWithText(longDescription).assertCountEquals(1)

        // Description is truncated, so clicking on it displays the tooltip popup containing the full description
        composeTestRule.onAllNodesWithText(longDescription)[0].performClick()

        // After click, 2 nodes exist: the card field and the tooltip popup
        composeTestRule.onAllNodesWithText(longDescription).assertCountEquals(2)
    }

    @Test
    fun testReferenceItemCard_wrappedDescriptionFittingInRemainingSpace_staysInCurrentColumn() {
        val shortDescription = "Short note line 1\nShort note line 2"
        val item =
            createDummyItem(
                details = mapOf("Description" to shortDescription),
            )
        val columns =
            listOf(
                TableColumn.CoreDetail("title", "Title"),
                TableColumn.CoreDetail("country", "Country"),
                TableColumn.DynamicDetail("Description", label = "Description"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.width(1200.dp)) {
                    ReferenceItemCard(
                        item = item,
                        visibleColumns = columns,
                        variantCache = emptyMap(),
                        cardShowImages = false,
                        maxHeight = 120f,
                        fieldWraps = mapOf("Description" to true),
                    )
                }
            }
        }

        val countryBounds = composeTestRule.onNodeWithText("Country:").getUnclippedBoundsInRoot()
        val descriptionBounds = composeTestRule.onNodeWithText("Description:").getUnclippedBoundsInRoot()

        // Country takes 1 row, Description takes 2 rows -> 1 + 2 = 3 rows <= 5 rows (120dp).
        // It fits in remaining space of Column 0, so it stays in the same column!
        assertEquals(countryBounds.left, descriptionBounds.left)
        assertTrue(countryBounds.bottom <= descriptionBounds.top)
    }

    @Test
    fun testReferenceItemCard_evenSpacingBetweenColumns_reproducingScreenshotScenario() {
        val longDescription =
            "Front: Little bird, a wren (left, Troglodytidae) designer: (lower right) WP (Harold Wilson Parker) legend: (top, year) 1937 until 1948 (bottom, value) FARTHING"
        val item =
            createDummyItem(
                id = "km843",
                title = "km843 - 1 Farthing (George VI, Ind: Imp:)",
                issueDate = "1937",
                faceValue = "1British farthing",
                details =
                    mapOf(
                        "Composition" to "Bronze",
                        "Width" to "20",
                        "Edge" to "Plain/smooth",
                        "Description" to longDescription,
                        "Variant Note" to "Proof",
                    ),
            ).copy(
                denominationName = null,
                denominationDisplayName = null,
                denominationSymbol = null,
            )
        val columns =
            listOf(
                TableColumn.CoreDetail("title", "Title"),
                TableColumn.CoreDetail("issued", "Issue Date"),
                TableColumn.CoreDetail("face_value", "Face Value"),
                TableColumn.DynamicDetail("Composition", label = "Composition"),
                TableColumn.DynamicDetail("Width", label = "Width"),
                TableColumn.DynamicDetail("Edge", label = "Edge"),
                TableColumn.DynamicDetail("Description", label = "Description"),
                TableColumn.DynamicDetail("Variant Note", label = "Variant Note"),
            )

        val columnSpacing = 32f

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.width(1200.dp)) {
                    ReferenceItemCard(
                        item = item,
                        visibleColumns = columns,
                        variantCache = emptyMap(),
                        cardShowImages = false,
                        maxHeight = 120f,
                        columnSpacing = columnSpacing,
                        columnWidth = 230f,
                        labelWidth = 80f,
                        fieldWraps = mapOf("Description" to true),
                    )
                }
            }
        }

        val issueDateLabelBounds = composeTestRule.onNodeWithText("Issue Date:").getUnclippedBoundsInRoot()
        val faceValueBounds = composeTestRule.onNodeWithText("1British farthing").getUnclippedBoundsInRoot()
        val descriptionLabelBounds = composeTestRule.onNodeWithText("Description:").getUnclippedBoundsInRoot()
        val descriptionValueBounds = composeTestRule.onNodeWithText(longDescription).getUnclippedBoundsInRoot()
        val variantNoteBounds = composeTestRule.onNodeWithText("Variant Note:").getUnclippedBoundsInRoot()

        val col1Width = faceValueBounds.right - issueDateLabelBounds.left
        val gapCol1ToCol2 = descriptionLabelBounds.left - faceValueBounds.right
        val gapCol2ToCol3 = variantNoteBounds.left - descriptionValueBounds.right

        // Column 1 should flexibly hug its content (~195dp), strictly less than the max columnWidth (230dp)
        assertTrue(
            col1Width < 230.dp,
            "Column 1 width ($col1Width) must hug its content rather than occupying the full fixed columnWidth (230dp)",
        )
        assertEquals(195.dp, col1Width)

        // Column 2 starts immediately after Column 1's flexible width plus columnSpacing (243dp vs 278dp if rigid)
        assertEquals(243.dp, descriptionLabelBounds.left)

        // Both gaps should be exactly 32.dp (columnSpacing)
        assertEquals(32.dp, gapCol1ToCol2, "Gap between Col 1 and Col 2 should equal columnSpacing (32dp)")
        assertEquals(32.dp, gapCol2ToCol3, "Gap between Col 2 and Col 3 should equal columnSpacing (32dp)")
        assertEquals(gapCol1ToCol2, gapCol2ToCol3, "Spacing across all text columns must be consistent and even")
    }

    @Test
    fun testReferenceItemCard_flexibleColumnWidth_hugsShorterContentEliminatingDeadWhitespace() {
        // When Column 0 has even shorter content, it hugs that shorter width and Column 1 starts earlier
        val item =
            createDummyItem(
                id = "km843",
                title = "km843 - 1 Farthing",
                issueDate = "1937",
                faceValue = "1 farthing",
                details =
                    mapOf(
                        "Composition" to "Bronze",
                        "Width" to "20",
                        "Edge" to "Plain",
                        "Variant Note" to "Proof",
                    ),
            ).copy(
                denominationName = null,
                denominationDisplayName = null,
                denominationSymbol = null,
            )
        val columns =
            listOf(
                TableColumn.CoreDetail("title", "Title"),
                TableColumn.CoreDetail("issued", "Issue Date"),
                TableColumn.CoreDetail("face_value", "Face Value"),
                TableColumn.DynamicDetail("Composition", label = "Composition"),
                TableColumn.DynamicDetail("Width", label = "Width"),
                TableColumn.DynamicDetail("Edge", label = "Edge"),
                TableColumn.DynamicDetail("Variant Note", label = "Variant Note"),
            )

        val columnSpacing = 32f

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.width(1200.dp)) {
                    ReferenceItemCard(
                        item = item,
                        visibleColumns = columns,
                        variantCache = emptyMap(),
                        cardShowImages = false,
                        maxHeight = 120f,
                        columnSpacing = columnSpacing,
                        columnWidth = 230f,
                        labelWidth = 80f,
                    )
                }
            }
        }

        val issueDateLabelBounds = composeTestRule.onNodeWithText("Issue Date:").getUnclippedBoundsInRoot()
        val faceValueBounds = composeTestRule.onNodeWithText("1 farthing").getUnclippedBoundsInRoot()
        val variantNoteBounds = composeTestRule.onNodeWithText("Variant Note:").getUnclippedBoundsInRoot()

        val col1Width = faceValueBounds.right - issueDateLabelBounds.left
        val gapCol1ToCol2 = variantNoteBounds.left - faceValueBounds.right

        // Column 1 with short fields ("1 farthing" instead of "1British farthing") hugs even more tightly (~165dp)
        assertTrue(col1Width < 180.dp, "Column 1 with shorter fields should hug tightly: $col1Width")

        // Inter-column gap remains strictly equal to columnSpacing
        assertEquals(32.dp, gapCol1ToCol2)
    }
}
