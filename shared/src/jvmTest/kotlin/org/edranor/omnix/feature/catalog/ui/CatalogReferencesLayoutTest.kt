package org.edranor.omnix.feature.catalog.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.CatalogReference
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.tabs.CatalogsTab
import org.edranor.omnix.feature.catalog.ui.tabs.DetailSection
import org.edranor.omnix.feature.catalog.ui.tabs.DetailsTab
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class CatalogReferencesLayoutTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createDummyItem(
        id: String = "1",
        title: String = "Test Item",
        allCatalogs: List<CatalogReference> = emptyList(),
    ) = ReferenceItemModel(
        id = id,
        categoryId = CategoryId("cat-1"),
        categoryCode = null,
        categoryName = null,
        countryId = CountryId("country-1"),
        countryName = "United Kingdom",
        countryShortName = "UK",
        title = title,
        issueYear = 1840L,
        issueDate = "1840-05-06",
        issueDateNum = null,
        faceValue = "1d",
        faceValueNum = 1.0,
        denominationId = null,
        denominationName = "Penny",
        denominationSymbol = "d",
        denominationDisplayName = "Penny",
        denominationIsSymbolPrefix = false,
        catalogCode = "SG-1",
        defaultCatalogName = "Stanley Gibbons",
        defaultCatalogFullName = null,
        allCatalogs = allCatalogs,
        primaryImage = null,
        altImage = null,
        images = emptyList(),
        details = emptyMap(),
    )

    @Test
    fun testDetailSection_catalogReferences_rendersLabelsAndValues() {
        val items =
            listOf(
                DetailFieldData(label = "AFA", value = "GB P20", widthCols = "small", alignment = "left"),
                DetailFieldData(label = "Mi", value = "GB P20", widthCols = "small", alignment = "left"),
                DetailFieldData(label = "Sg", value = "GB D21", widthCols = "small", alignment = "left"),
                DetailFieldData(label = "Sn", value = "GB J20", widthCols = "small", alignment = "left"),
                DetailFieldData(label = "Un", value = "GB S18", widthCols = "small", alignment = "left"),
                DetailFieldData(label = "Yt", value = "GB T18", widthCols = "small", alignment = "left"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                DetailSection(
                    title = "Catalog References",
                    items = items,
                    columns = 3,
                    arrangeVertically = false,
                )
            }
        }

        composeTestRule.onNodeWithText("CATALOG REFERENCES").assertIsDisplayed()
        composeTestRule.onNodeWithText("AFA:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Mi:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sg:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sn:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Un:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Yt:").assertIsDisplayed()
        composeTestRule.onNodeWithText("GB D21").assertIsDisplayed()
        composeTestRule.onNodeWithText("GB J20").assertIsDisplayed()
    }

    @Test
    fun testDetailSection_catalogReferences_customLabelWidth() {
        val items =
            listOf(
                DetailFieldData(label = "Stanley Gibbons", value = "SG 123", widthCols = "small", alignment = "left"),
                DetailFieldData(label = "Michel", value = "Mi 456", widthCols = "small", alignment = "left"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                DetailSection(
                    title = "Catalog References",
                    items = items,
                    columns = 3,
                    arrangeVertically = false,
                    labelWidth = 100.dp,
                )
            }
        }

        composeTestRule.onNodeWithText("CATALOG REFERENCES").assertIsDisplayed()
        composeTestRule.onNodeWithText("Stanley Gibbons:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Michel:").assertIsDisplayed()
        composeTestRule.onNodeWithText("SG 123").assertIsDisplayed()
        composeTestRule.onNodeWithText("Mi 456").assertIsDisplayed()
    }

    @Test
    fun testDetailsTab_catalogReferencesSectionRendersCorrectly() {
        val testItem =
            createDummyItem(
                id = "test-item-1",
                title = "Penny Black",
                allCatalogs =
                    listOf(
                        CatalogReference(code = "afa", name = "AFA", value = "GB P20"),
                        CatalogReference(code = "mi", name = "Mi", value = "GB P20"),
                        CatalogReference(code = "sg", name = "Sg", value = "GB D21"),
                    ),
            )

        composeTestRule.setContent {
            MaterialTheme {
                DetailsTab(
                    item = testItem,
                    detailSettings = null,
                    onLoadImageBlob = { null },
                    schema = emptyList(),
                    showCatalogsSection = true,
                    showTagsSection = false,
                )
            }
        }

        composeTestRule.onNodeWithText("CATALOG REFERENCES").assertIsDisplayed()
        composeTestRule.onNodeWithText("AFA:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Mi:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sg:").assertIsDisplayed()
        composeTestRule.onNodeWithText("GB D21").assertIsDisplayed()
    }

    @Test
    fun testCatalogsTab_rendersCorrectly() {
        val testItem =
            createDummyItem(
                id = "test-item-2",
                title = "Two Pence Blue",
                allCatalogs =
                    listOf(
                        CatalogReference(code = "sn", name = "Sn", value = "GB J20"),
                        CatalogReference(code = "un", name = "Un", value = "GB S18"),
                    ),
            )

        composeTestRule.setContent {
            MaterialTheme {
                CatalogsTab(item = testItem)
            }
        }

        composeTestRule.onNodeWithText("CATALOG REFERENCES").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sn:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Un:").assertIsDisplayed()
        composeTestRule.onNodeWithText("GB J20").assertIsDisplayed()
        composeTestRule.onNodeWithText("GB S18").assertIsDisplayed()
    }

    @Test
    fun testCatalogsTab_withPriceHistory_rendersPriceAndBadges() {
        val testItem =
            createDummyItem(
                id = "test-item-3",
                title = "Penny Black",
            )
        val prices =
            listOf(
                org.edranor.omnix.feature.catalog.domain.ReferenceItemPriceModel(
                    id = "p-1",
                    referenceItemId = "test-item-3",
                    publisherName = "Scott",
                    conditionCode = "MNH",
                    priceDate = "2024",
                    price = 125.0,
                    currency = "USD",
                    priceType = "CATALOG",
                    sourceNotes = "2024 Specialised",
                ),
            )

        composeTestRule.setContent {
            MaterialTheme {
                CatalogsTab(
                    item = testItem,
                    priceHistory = prices,
                )
            }
        }

        composeTestRule.onNodeWithText("Catalog Values & Valuations").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add Catalog Value").assertIsDisplayed()
        composeTestRule.onNodeWithText("Scott").assertIsDisplayed()
        composeTestRule.onNodeWithText("MNH").assertIsDisplayed()
        composeTestRule.onNodeWithText("CATALOG").assertIsDisplayed()
        composeTestRule.onNodeWithText("• 2024").assertIsDisplayed()
        composeTestRule.onNodeWithText("$125.00").assertIsDisplayed()
        composeTestRule.onNodeWithText("2024 Specialised").assertIsDisplayed()
    }

    @Test
    fun testCatalogsTab_clickingAdd_opensDialog() {
        val testItem = createDummyItem(id = "item-add-dialog", title = "Test")
        composeTestRule.setContent {
            MaterialTheme {
                CatalogsTab(item = testItem)
            }
        }

        composeTestRule.onNodeWithText("Add Catalog Value").performClick()
        composeTestRule.onNodeWithText("Price Amount").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cancel").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cancel").performClick()
    }

    @Test
    fun testCatalogPriceDialog_validationAndSave() {
        var saved: org.edranor.omnix.feature.catalog.domain.ReferenceItemPriceModel? = null
        composeTestRule.setContent {
            MaterialTheme {
                CatalogPriceDialog(
                    referenceItemId = "ref-1",
                    publishers = listOf(PublisherModel("pub_sc", "SC", "Scott")),
                    conditions = emptyList(),
                    currencies = emptyList(),
                    itemCatalogs = listOf(CatalogReference("pub_sc", "Scott", "SC 100")),
                    onDismissRequest = {},
                    onSavePrice = { price, _ -> saved = price },
                )
            }
        }

        composeTestRule.onNodeWithText("Price Amount").performTextInput("50.0")
        composeTestRule.onNodeWithText("Save").performClick()

        assertNotNull(saved)
        assertEquals(50.0, saved.price)
        assertEquals("2024", saved.priceDate)
        assertEquals(20240101L, saved.priceDateNum)
        assertEquals("pub_sc", saved.publisherId)
    }

    @Test
    fun testCatalogPriceDialog_groupsPublishersAndRequiresCatalogReferenceForNewPublishers() {
        var savedPrice: org.edranor.omnix.feature.catalog.domain.ReferenceItemPriceModel? = null
        var savedRef: String? = null

        val pubs =
            listOf(
                PublisherModel("pub_col", "Col", "Colnect", isPricingCatalog = false),
                PublisherModel("pub_mi", "MI", "Michel"),
                PublisherModel("pub_sg", "SG", "Stanley Gibbons"),
            )
        val itemRefs =
            listOf(
                CatalogReference(code = "pub_col", name = "Colnect", value = "1001"),
                CatalogReference(code = "pub_mi", name = "Michel", value = "123"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                CatalogPriceDialog(
                    referenceItemId = "ref-item-123",
                    publishers = pubs,
                    conditions = emptyList(),
                    currencies = emptyList(),
                    itemCatalogs = itemRefs,
                    onDismissRequest = {},
                    onSavePrice = { price, newRef ->
                        savedPrice = price
                        savedRef = newRef
                    },
                )
            }
        }

        // Open publisher dropdown
        composeTestRule.onNodeWithText("Publisher *").performClick()

        // Colnect must NOT appear anywhere in the valuation publisher dropdown
        composeTestRule.onNodeWithText("Colnect").assertDoesNotExist()
        composeTestRule.onNodeWithText("Colnect (1001)").assertDoesNotExist()

        // Associated section and items
        composeTestRule.onNodeWithText("Item's Catalogs").assertIsDisplayed()
        composeTestRule.onNodeWithText("Michel (123)").assertIsDisplayed()

        // Other publishers section
        composeTestRule.onNodeWithText("Other Publishers").assertIsDisplayed()
        composeTestRule.onNodeWithText("Stanley Gibbons").assertIsDisplayed()

        // Select Stanley Gibbons (which is not in itemCatalogs)
        composeTestRule.onNodeWithText("Stanley Gibbons").performClick()

        // Verify the mandatory catalog reference input appears
        composeTestRule.onNodeWithText("Catalog Reference / Number *").assertIsDisplayed()

        // Enter price
        composeTestRule.onNodeWithText("Price Amount").performTextInput("120.0")

        // Save should be disabled because catalog reference is mandatory for unassociated publisher
        composeTestRule.onNodeWithText("Save").assertIsNotEnabled()

        // Type catalog reference
        composeTestRule.onNodeWithText("Catalog Reference / Number *").performTextInput("SG 999")

        // Save is now enabled
        composeTestRule.onNodeWithText("Save").assertIsEnabled()
        composeTestRule.onNodeWithText("Save").performClick()

        assertNotNull(savedPrice)
        assertEquals(120.0, savedPrice.price)
        assertEquals("pub_sg", savedPrice.publisherId)
        assertEquals("SG 999", savedRef)
    }

    @Test
    fun testDetailsTab_rendersCatalogValues() {
        val testItem = createDummyItem(id = "details-item", title = "Penny")
        val prices =
            listOf(
                org.edranor.omnix.feature.catalog.domain.ReferenceItemPriceModel(
                    id = "p-det",
                    referenceItemId = "details-item",
                    publisherName = "Michel",
                    conditionCode = "USED",
                    priceDate = "2023",
                    price = 45.0,
                    currency = "EUR",
                ),
            )

        composeTestRule.setContent {
            MaterialTheme {
                DetailsTab(
                    item = testItem,
                    detailSettings = null,
                    onLoadImageBlob = { null },
                    schema = emptyList(),
                    showCatalogsSection = true,
                    showTagsSection = false,
                    allTags = emptyList(),
                    onToggleTag = { _, _ -> },
                    tagsFieldName = "",
                    aliases = emptyList(),
                    imageBackground = "white",
                    priceHistory = prices,
                )
            }
        }

        composeTestRule.onNodeWithText("CATALOG VALUES").assertIsDisplayed()
        composeTestRule.onNodeWithText("Michel (USED):").assertIsDisplayed()
        composeTestRule.onNodeWithText("€45.00 (2023)").assertIsDisplayed()
    }
}
