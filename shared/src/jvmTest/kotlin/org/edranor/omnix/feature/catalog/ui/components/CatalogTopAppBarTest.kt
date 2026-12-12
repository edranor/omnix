package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.ui.dialogs.BulkAddToInventoryDialog
import org.edranor.omnix.feature.catalog.ui.dialogs.BulkAddToWishlistDialog
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.ui.components.table.LayoutMode
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class CatalogTopAppBarTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testCatalogTopAppBar_extensionMenuOptions_whenTotalCountPositive() {
        var bulkInventoryClicked = false
        var bulkWishlistClicked = false

        composeTestRule.setContent {
            CatalogTopAppBar(
                categories =
                    listOf(
                        CategoryModel(id = "cat-1", name = "Coins", code = "coins", schemaDefinition = "[]", defaultCatalogId = null),
                    ),
                activeCategoryId = "cat-1",
                savedDatasets = emptyList(),
                searchQuery = "",
                sortQuery = "",
                layoutMode = LayoutMode.TABLE,
                totalCount = 5L,
                showSettingsPanel = false,
                showSearchBar = false,
                showSortBar = false,
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = {},
                onSetSortQuery = {},
                onSetLayoutMode = {},
                onShowManageDatasetsDialog = {},
                onShowSaveDatasetDialog = {},
                onShowBulkDeleteDialog = {},
                onShowBulkAddToInventoryDialog = { bulkInventoryClicked = true },
                onShowBulkAddToWishlistDialog = { bulkWishlistClicked = true },
                onSetShowSettingsPanel = {},
                onSetShowSearchBar = {},
                onSetShowSortBar = {},
                onExportCsvClick = {},
            )
        }

        // Open extension menu (More options)
        composeTestRule.onNodeWithContentDescription("More options").performClick()
        composeTestRule.waitForIdle()

        // Verify options are displayed
        composeTestRule.onNodeWithText("Add 5 to Inventory...").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add 5 to Wishlist...").assertIsDisplayed()

        // Click Add to Inventory
        composeTestRule.onNodeWithText("Add 5 to Inventory...").performClick()
        composeTestRule.waitForIdle()
        assertTrue(bulkInventoryClicked)

        // Open menu again to test Wishlist
        composeTestRule.onNodeWithContentDescription("More options").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Add 5 to Wishlist...").performClick()
        composeTestRule.waitForIdle()
        assertTrue(bulkWishlistClicked)
    }

    @Test
    fun testCatalogTopAppBar_extensionMenuOptions_hiddenWhenTotalCountZero() {
        composeTestRule.setContent {
            CatalogTopAppBar(
                categories =
                    listOf(
                        CategoryModel(id = "cat-1", name = "Coins", code = "coins", schemaDefinition = "[]", defaultCatalogId = null),
                    ),
                activeCategoryId = "cat-1",
                savedDatasets = emptyList(),
                searchQuery = "",
                sortQuery = "",
                layoutMode = LayoutMode.TABLE,
                totalCount = 0L,
                showSettingsPanel = false,
                showSearchBar = false,
                showSortBar = false,
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = {},
                onSetSortQuery = {},
                onSetLayoutMode = {},
                onShowManageDatasetsDialog = {},
                onShowSaveDatasetDialog = {},
                onShowBulkDeleteDialog = {},
                onSetShowSettingsPanel = {},
                onSetShowSearchBar = {},
                onSetShowSortBar = {},
                onExportCsvClick = {},
            )
        }

        composeTestRule.onNodeWithContentDescription("More options").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Add 0 to Inventory...").assertDoesNotExist()
        composeTestRule.onNodeWithText("Add 0 to Wishlist...").assertDoesNotExist()
    }

    @Test
    fun testBulkAddToWishlistDialog_confirm() {
        var confirmed = false
        var dismissed = false

        composeTestRule.setContent {
            BulkAddToWishlistDialog(
                showDialog = true,
                totalCount = 42L,
                onDismissRequest = { dismissed = true },
                onConfirm = { confirmed = true },
            )
        }

        composeTestRule.onNodeWithText("Add to Wishlist").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add all 42 matching items to your wishlist?").assertIsDisplayed()

        composeTestRule.onNodeWithText("Add").performClick()
        composeTestRule.waitForIdle()
        assertTrue(confirmed)
    }

    @Test
    fun testBulkAddToInventoryDialog_selectionAndConfirm() {
        var confirmedLocationId: String? = null
        val locations =
            listOf(
                LocationModel(id = "loc-1", parentLocationId = null, type = "BOX", name = "Box 1", fullPath = "Main > Box 1"),
                LocationModel(id = "loc-2", parentLocationId = null, type = "ALBUM", name = "Album 2", fullPath = "Main > Album 2"),
            )

        composeTestRule.setContent {
            BulkAddToInventoryDialog(
                showDialog = true,
                totalCount = 10L,
                locations = locations,
                onDismissRequest = {},
                onConfirm = { confirmedLocationId = it.locationId },
            )
        }

        composeTestRule.onNodeWithText("Add to Inventory").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add all 10 matching items to your inventory.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Main > Box 1").assertIsDisplayed()

        composeTestRule.onNodeWithText("Add").assertIsEnabled()
        composeTestRule.onNodeWithText("Add").performClick()
        composeTestRule.waitForIdle()
        assertEquals("loc-1", confirmedLocationId)
    }

    @Test
    fun testBulkAddToInventoryDialog_emptyLocations_disabled() {
        composeTestRule.setContent {
            BulkAddToInventoryDialog(
                showDialog = true,
                totalCount = 10L,
                locations = emptyList<LocationModel>(),
                onDismissRequest = {},
                onConfirm = {},
            )
        }

        composeTestRule.onNodeWithText("No locations available. Please create a location first.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add").assertIsNotEnabled()
    }

    @Test
    fun testCatalogTopAppBar_displaysDatasetSelectorChip_andClearsQuery() {
        var queryCleared = false
        val sampleDataset =
            SavedDatasetModel(
                id = "ds-1",
                categoryId = "cat-1",
                name = "Penny Black Study",
                queryString = "title:Penny Black",
                sortQuery = null,
                createdAt = "2026-01-01T00:00:00Z",
            )
        val sampleDataset2 =
            SavedDatasetModel(
                id = "ds-2",
                categoryId = "cat-1",
                name = "Definitives",
                queryString = "title:Definitive",
                sortQuery = null,
                createdAt = "2026-01-02T00:00:00Z",
            )

        composeTestRule.setContent {
            CatalogTopAppBar(
                categories =
                    listOf(
                        CategoryModel(id = "cat-1", name = "Coins", code = "coins", schemaDefinition = "[]", defaultCatalogId = null),
                    ),
                activeCategoryId = "cat-1",
                savedDatasets = listOf(sampleDataset, sampleDataset2),
                searchQuery = "title:Penny Black",
                sortQuery = "",
                layoutMode = LayoutMode.TABLE,
                totalCount = 42L,
                showSettingsPanel = false,
                showSearchBar = false,
                showSortBar = false,
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = { if (it.isEmpty()) queryCleared = true },
                onSetSortQuery = {},
                onSetLayoutMode = {},
                onShowManageDatasetsDialog = {},
                onShowSaveDatasetDialog = {},
                onShowBulkDeleteDialog = {},
                onSetShowSettingsPanel = {},
                onSetShowSearchBar = {},
                onSetShowSortBar = {},
                onExportCsvClick = {},
            )
        }

        // Title displays clean screen name
        composeTestRule.onNodeWithText("Catalog").assertIsDisplayed()

        // Dataset chip displays name and count
        composeTestRule.onNodeWithText("Filter: Penny Black Study").assertIsDisplayed()

        // Open dataset dropdown and select All items to clear dataset
        composeTestRule.onNodeWithText("Filter: Penny Black Study").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("All items").performClick()
        composeTestRule.waitForIdle()
        assertTrue(queryCleared)
    }

    @Test
    fun testCatalogTopAppBar_displaysSetSelectorChip_andFiltersBySet() {
        var querySet = ""
        val sampleSet =
            CollectibleSetModel(
                id = "set-1",
                categoryId = "cat-1",
                name = "1935 Jubilee",
                memberItemsCount = 4,
            )
        val sampleSet2 =
            CollectibleSetModel(
                id = "set-2",
                categoryId = "cat-1",
                name = "1937 Coronation",
                memberItemsCount = 3,
            )

        composeTestRule.setContent {
            CatalogTopAppBar(
                categories =
                    listOf(
                        CategoryModel(id = "cat-1", name = "Coins", code = "coins", schemaDefinition = "[]", defaultCatalogId = null),
                    ),
                activeCategoryId = "cat-1",
                savedDatasets = emptyList(),
                searchQuery = "",
                sortQuery = "",
                layoutMode = LayoutMode.TABLE,
                totalCount = 42L,
                showSettingsPanel = false,
                showSearchBar = false,
                showSortBar = false,
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = { querySet = it },
                onSetSortQuery = {},
                onSetLayoutMode = {},
                onShowManageDatasetsDialog = {},
                onShowSaveDatasetDialog = {},
                onShowBulkDeleteDialog = {},
                onSetShowSettingsPanel = {},
                onSetShowSearchBar = {},
                onSetShowSortBar = {},
                onExportCsvClick = {},
                collectibleSets = listOf(sampleSet, sampleSet2),
            )
        }

        // Chip shows All Sets
        composeTestRule.onNodeWithText("All Sets").assertIsDisplayed()

        // Open menu and select 1935 Jubilee
        composeTestRule.onNodeWithText("All Sets").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("1935 Jubilee").performClick()
        composeTestRule.waitForIdle()

        assertEquals("set:\"1935 Jubilee\"", querySet)
    }

    @Test
    fun testCatalogTopAppBar_hidesChips_whenEmpty() {
        val sampleCategory =
            CategoryModel(id = "cat-1", name = "Stamps", code = "stamps", schemaDefinition = "[]", defaultCatalogId = null)

        composeTestRule.setContent {
            CatalogTopAppBar(
                categories = listOf(sampleCategory),
                activeCategoryId = "cat-1",
                savedDatasets = emptyList(),
                searchQuery = "",
                sortQuery = "",
                layoutMode = LayoutMode.TABLE,
                totalCount = 10L,
                showSettingsPanel = false,
                showSearchBar = false,
                showSortBar = false,
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = {},
                onSetSortQuery = {},
                onSetLayoutMode = {},
                onShowManageDatasetsDialog = {},
                onShowSaveDatasetDialog = {},
                onShowBulkDeleteDialog = {},
                onSetShowSettingsPanel = {},
                onSetShowSearchBar = {},
                onSetShowSortBar = {},
                onExportCsvClick = {},
                countries = emptyList(),
                catalogSections = emptyList(),
                collectibleSets = emptyList(),
            )
        }

        // Screen title is visible
        composeTestRule.onNodeWithText("Catalog").assertIsDisplayed()

        // None of the empty dropdown pills are rendered
        composeTestRule.onNodeWithText("Stamps").assertDoesNotExist()
        composeTestRule.onNodeWithText("All Countries").assertDoesNotExist()
        composeTestRule.onNodeWithText("All Sections").assertDoesNotExist()
        composeTestRule.onNodeWithText("All Sets").assertDoesNotExist()
        composeTestRule.onNodeWithText("Filter: All Items").assertDoesNotExist()
    }

    @Test
    fun testCatalogTopAppBar_displaysDatasetSelectorChip_whenSingleSavedDatasetExists() {
        var appliedQuery = ""
        val sampleDataset =
            SavedDatasetModel(
                id = "ds-1",
                categoryId = "cat-1",
                name = "Penny Black Study",
                queryString = "title:Penny Black",
                sortQuery = null,
                createdAt = "2026-01-01T00:00:00Z",
            )

        composeTestRule.setContent {
            CatalogTopAppBar(
                categories =
                    listOf(
                        CategoryModel(id = "cat-1", name = "Stamps", code = "stamps", schemaDefinition = "[]", defaultCatalogId = null),
                    ),
                activeCategoryId = "cat-1",
                savedDatasets = listOf(sampleDataset),
                searchQuery = "",
                sortQuery = "",
                layoutMode = LayoutMode.TABLE,
                totalCount = 10L,
                showSettingsPanel = false,
                showSearchBar = false,
                showSortBar = false,
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = { appliedQuery = it },
                onSetSortQuery = {},
                onSetLayoutMode = {},
                onShowManageDatasetsDialog = {},
                onShowSaveDatasetDialog = {},
                onShowBulkDeleteDialog = {},
                onSetShowSettingsPanel = {},
                onSetShowSearchBar = {},
                onSetShowSortBar = {},
                onExportCsvClick = {},
            )
        }

        composeTestRule.onNodeWithText("Filter: All Items").assertIsDisplayed()
        composeTestRule.onNodeWithText("Filter: All Items").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Penny Black Study").performClick()
        composeTestRule.waitForIdle()
        assertEquals("title:Penny Black", appliedQuery)
    }

    @Test
    fun testCatalogTopAppBar_allowsSavingFilter_whenNoSavedDatasetsAndFilterActive() {
        var saveClicked = false

        composeTestRule.setContent {
            CatalogTopAppBar(
                categories =
                    listOf(
                        CategoryModel(id = "cat-1", name = "Stamps", code = "stamps", schemaDefinition = "[]", defaultCatalogId = null),
                    ),
                activeCategoryId = "cat-1",
                savedDatasets = emptyList(),
                searchQuery = "year:1937",
                sortQuery = "",
                layoutMode = LayoutMode.TABLE,
                totalCount = 12L,
                showSettingsPanel = false,
                showSearchBar = false,
                showSortBar = false,
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = {},
                onSetSortQuery = {},
                onSetLayoutMode = {},
                onShowManageDatasetsDialog = {},
                onShowSaveDatasetDialog = { saveClicked = true },
                onShowBulkDeleteDialog = {},
                onSetShowSettingsPanel = {},
                onSetShowSearchBar = {},
                onSetShowSortBar = {},
                onExportCsvClick = {},
            )
        }

        composeTestRule.onNodeWithText("Filter: Filtered (12)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Filter: Filtered (12)").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Save as Filter...").performClick()
        composeTestRule.waitForIdle()
        assertTrue(saveClicked)
    }

    @Test
    fun testCatalogTopAppBar_moreOptionsExposesManageSavedFilters_whenEmpty() {
        var manageClicked = false

        composeTestRule.setContent {
            CatalogTopAppBar(
                categories =
                    listOf(
                        CategoryModel(id = "cat-1", name = "Stamps", code = "stamps", schemaDefinition = "[]", defaultCatalogId = null),
                    ),
                activeCategoryId = "cat-1",
                savedDatasets = emptyList(),
                searchQuery = "",
                sortQuery = "",
                layoutMode = LayoutMode.TABLE,
                totalCount = 0L,
                showSettingsPanel = false,
                showSearchBar = false,
                showSortBar = false,
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = {},
                onSetSortQuery = {},
                onSetLayoutMode = {},
                onShowManageDatasetsDialog = { manageClicked = true },
                onShowSaveDatasetDialog = {},
                onShowBulkDeleteDialog = {},
                onSetShowSettingsPanel = {},
                onSetShowSearchBar = {},
                onSetShowSortBar = {},
                onExportCsvClick = {},
            )
        }

        composeTestRule.onNodeWithContentDescription("More options").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Manage Saved Filters...").assertIsDisplayed()
        composeTestRule.onNodeWithText("Manage Saved Filters...").performClick()
        composeTestRule.waitForIdle()
        assertTrue(manageClicked)
    }

    @Test
    fun testCatalogTopAppBar_hidesCategoryAndCountryAndSection_butDisplaysSet() {
        val sampleCategory =
            CategoryModel(id = "cat-1", name = "Stamps", code = "stamps", schemaDefinition = "[]", defaultCatalogId = null)
        val sampleCountry =
            org.edranor.omnix.feature.referencedata.domain.CountryModel(id = "c-1", name = "Great Britain", code = "GB")
        val sampleSection =
            org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(id = "sec-1", categoryId = "cat-1", name = "KGVI", sortOrder = 0)
        val sampleSet =
            CollectibleSetModel(id = "set-1", categoryId = "cat-1", name = "1935 Jubilee", memberItemsCount = 4)

        composeTestRule.setContent {
            CatalogTopAppBar(
                categories = listOf(sampleCategory),
                activeCategoryId = "cat-1",
                savedDatasets = emptyList(),
                searchQuery = "",
                sortQuery = "",
                layoutMode = LayoutMode.TABLE,
                totalCount = 10L,
                showSettingsPanel = false,
                showSearchBar = false,
                showSortBar = false,
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = {},
                onSetSortQuery = {},
                onSetLayoutMode = {},
                onShowManageDatasetsDialog = {},
                onShowSaveDatasetDialog = {},
                onShowBulkDeleteDialog = {},
                onSetShowSettingsPanel = {},
                onSetShowSearchBar = {},
                onSetShowSortBar = {},
                onExportCsvClick = {},
                countries = listOf(sampleCountry),
                selectedCountryId = "c-1",
                catalogSections = listOf(sampleSection),
                selectedSectionId = "sec-1",
                collectibleSets = listOf(sampleSet),
                selectedSetId = "set-1",
            )
        }

        composeTestRule.onNodeWithText("Catalog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Great Britain").assertDoesNotExist()
        composeTestRule.onNodeWithText("KGVI").assertDoesNotExist()
        composeTestRule.onNodeWithText("Set: 1935 Jubilee").assertIsDisplayed()
    }

    @Test
    fun testCatalogTopAppBar_rendersSidebarToggle_whenCallbackProvided() {
        var toggled = false
        composeTestRule.setContent {
            CatalogTopAppBar(
                categories = emptyList(),
                activeCategoryId = null,
                savedDatasets = emptyList(),
                searchQuery = "",
                sortQuery = "",
                layoutMode = LayoutMode.TABLE,
                totalCount = 0L,
                showSettingsPanel = false,
                showSearchBar = false,
                showSortBar = false,
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = {},
                onSetSortQuery = {},
                onSetLayoutMode = {},
                onShowManageDatasetsDialog = {},
                onShowSaveDatasetDialog = {},
                onShowBulkDeleteDialog = {},
                onSetShowSettingsPanel = {},
                onSetShowSearchBar = {},
                onSetShowSortBar = {},
                onExportCsvClick = {},
                onToggleSidebar = { toggled = true },
                isSidebarActive = true,
            )
        }

        composeTestRule.onNodeWithContentDescription("Hide Sections sidebar").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Hide Sections sidebar").performClick()
        assertTrue(toggled)
    }

    @Test
    fun testCatalogTopAppBar_hidesSectionAndSetChips_whenEmpty() {
        val sampleCategory =
            CategoryModel(id = "cat-1", name = "Stamps", code = "stamps", schemaDefinition = "[]", defaultCatalogId = null)
        val sampleCountry =
            org.edranor.omnix.feature.referencedata.domain.CountryModel(id = "c-1", name = "Great Britain", code = "GB")

        composeTestRule.setContent {
            CatalogTopAppBar(
                categories = listOf(sampleCategory),
                activeCategoryId = "cat-1",
                savedDatasets = emptyList(),
                searchQuery = "",
                sortQuery = "",
                layoutMode = LayoutMode.TABLE,
                totalCount = 10L,
                showSettingsPanel = false,
                showSearchBar = false,
                showSortBar = false,
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = {},
                onSetSortQuery = {},
                onSetLayoutMode = {},
                onShowManageDatasetsDialog = {},
                onShowSaveDatasetDialog = {},
                onShowBulkDeleteDialog = {},
                onSetShowSettingsPanel = {},
                onSetShowSearchBar = {},
                onSetShowSortBar = {},
                onExportCsvClick = {},
                countries = listOf(sampleCountry),
                selectedCountryId = "c-1",
                catalogSections = emptyList(),
                selectedSectionId = null,
                collectibleSets = emptyList(),
                selectedSetId = null,
            )
        }

        composeTestRule.onNodeWithText("Catalog").assertIsDisplayed()
        composeTestRule.onNodeWithText("All Sections").assertDoesNotExist()
        composeTestRule.onNodeWithText("All Sets").assertDoesNotExist()
    }

    @Test
    fun testCatalogTopAppBar_switchesLayoutMode_viaSegmentedControl() {
        var selectedMode: LayoutMode? = null
        val sampleCategory =
            CategoryModel(id = "cat-1", name = "Stamps", code = "stamps", schemaDefinition = "[]", defaultCatalogId = null)

        composeTestRule.setContent {
            CatalogTopAppBar(
                categories = listOf(sampleCategory),
                activeCategoryId = "cat-1",
                savedDatasets = emptyList(),
                searchQuery = "",
                sortQuery = "",
                layoutMode = LayoutMode.TABLE,
                totalCount = 10L,
                showSettingsPanel = false,
                showSearchBar = false,
                showSortBar = false,
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = {},
                onSetSortQuery = {},
                onSetLayoutMode = { selectedMode = it },
                onShowManageDatasetsDialog = {},
                onShowSaveDatasetDialog = {},
                onShowBulkDeleteDialog = {},
                onSetShowSettingsPanel = {},
                onSetShowSearchBar = {},
                onSetShowSortBar = {},
                onExportCsvClick = {},
            )
        }

        // Verify segment buttons are displayed
        composeTestRule.onNodeWithContentDescription("Table View").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Card View").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Gallery View").assertIsDisplayed()

        // Click Card View segment
        composeTestRule.onNodeWithContentDescription("Card View").performClick()
        composeTestRule.waitForIdle()
        assertEquals(LayoutMode.CARD, selectedMode)

        // Click Gallery View segment
        composeTestRule.onNodeWithContentDescription("Gallery View").performClick()
        composeTestRule.waitForIdle()
        assertEquals(LayoutMode.GALLERY, selectedMode)
    }

    @Test
    fun testCatalogTopAppBar_mainMenuNavigationIcon() {
        var drawerOpened = false

        composeTestRule.setContent {
            CatalogTopAppBar(
                categories =
                    listOf(
                        CategoryModel(id = "cat-1", name = "Coins", code = "coins", schemaDefinition = "[]", defaultCatalogId = null),
                    ),
                activeCategoryId = "cat-1",
                savedDatasets = emptyList(),
                searchQuery = "",
                sortQuery = "",
                layoutMode = LayoutMode.TABLE,
                totalCount = 0L,
                showSettingsPanel = false,
                showSearchBar = false,
                showSortBar = false,
                onOpenDrawer = { drawerOpened = true },
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = {},
                onSetSortQuery = {},
                onSetLayoutMode = {},
                onShowManageDatasetsDialog = {},
                onShowSaveDatasetDialog = {},
                onShowBulkDeleteDialog = {},
                onSetShowSettingsPanel = {},
                onSetShowSearchBar = {},
                onSetShowSortBar = {},
                onExportCsvClick = {},
            )
        }

        // Verify Main Menu icon button is displayed and clickable
        composeTestRule.onNodeWithContentDescription("Main Menu").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Main Menu").performClick()
        composeTestRule.waitForIdle()
        assertTrue(drawerOpened, "Clicking Main Menu button should invoke onOpenDrawer")
    }

    @Test
    fun testCatalogTopAppBar_toggleSelectionBarDisabledWhenNoSelection() {
        composeTestRule.setContent {
            CatalogTopAppBar(
                categories = emptyList(),
                activeCategoryId = "cat-1",
                savedDatasets = emptyList(),
                searchQuery = "",
                sortQuery = "",
                layoutMode = LayoutMode.TABLE,
                totalCount = 10L,
                showSettingsPanel = false,
                showSearchBar = false,
                showSortBar = false,
                showSelectionBar = true,
                hasActiveSelection = false,
                onToggleSelectionBar = {},
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = {},
                onSetSortQuery = {},
                onSetLayoutMode = {},
                onShowManageDatasetsDialog = {},
                onShowSaveDatasetDialog = {},
                onShowBulkDeleteDialog = {},
                onSetShowSettingsPanel = {},
                onSetShowSearchBar = {},
                onSetShowSortBar = {},
                onExportCsvClick = {},
            )
        }

        val toggleBtn = composeTestRule.onNodeWithContentDescription("Toggle Selection Bar")
        toggleBtn.assertIsDisplayed()
        toggleBtn.assertIsNotEnabled()
    }

    @Test
    fun testCatalogTopAppBar_toggleSelectionBarEnabledWhenHasSelection() {
        var toggleClicked = false

        composeTestRule.setContent {
            CatalogTopAppBar(
                categories = emptyList(),
                activeCategoryId = "cat-1",
                savedDatasets = emptyList(),
                searchQuery = "",
                sortQuery = "",
                layoutMode = LayoutMode.TABLE,
                totalCount = 10L,
                showSettingsPanel = false,
                showSearchBar = false,
                showSortBar = false,
                showSelectionBar = true,
                hasActiveSelection = true,
                onToggleSelectionBar = { toggleClicked = true },
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = {},
                onSetSortQuery = {},
                onSetLayoutMode = {},
                onShowManageDatasetsDialog = {},
                onShowSaveDatasetDialog = {},
                onShowBulkDeleteDialog = {},
                onSetShowSettingsPanel = {},
                onSetShowSearchBar = {},
                onSetShowSortBar = {},
                onExportCsvClick = {},
            )
        }

        val toggleBtn = composeTestRule.onNodeWithContentDescription("Toggle Selection Bar")
        toggleBtn.assertIsDisplayed()
        toggleBtn.assertIsEnabled()
        toggleBtn.performClick()
        composeTestRule.waitForIdle()
        assertTrue(toggleClicked)
    }

    @Test
    fun testCatalogTopAppBar_hidesSetSelectorChip_whenThematicModeActive() {
        val sampleSet =
            CollectibleSetModel(
                id = "set-1",
                categoryId = "cat-1",
                name = "1935 Jubilee",
                memberItemsCount = 4,
            )

        composeTestRule.setContent {
            CatalogTopAppBar(
                categories =
                    listOf(
                        CategoryModel(id = "cat-1", name = "Stamps", code = "stamps", schemaDefinition = "[]", defaultCatalogId = null),
                    ),
                activeCategoryId = "cat-1",
                savedDatasets = emptyList(),
                searchQuery = "",
                sortQuery = "",
                layoutMode = LayoutMode.TABLE,
                totalCount = 42L,
                showSettingsPanel = false,
                showSearchBar = false,
                showSortBar = false,
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = {},
                onSetSortQuery = {},
                onSetLayoutMode = {},
                onShowManageDatasetsDialog = {},
                onShowSaveDatasetDialog = {},
                onShowBulkDeleteDialog = {},
                onSetShowSettingsPanel = {},
                onSetShowSearchBar = {},
                onSetShowSortBar = {},
                onExportCsvClick = {},
                collectibleSets = listOf(sampleSet),
                isThematicMode = true,
            )
        }

        composeTestRule.onNodeWithText("All Sets").assertDoesNotExist()
    }
}
