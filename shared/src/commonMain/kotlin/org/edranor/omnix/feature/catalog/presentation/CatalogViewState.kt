package org.edranor.omnix.feature.catalog.presentation

import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel

/**
 * Represents the complete UI view state for the main catalog browsing and search screen.
 *
 * @property customTools Configured external custom tools available for execution on catalog items.
 * @property searchQuery Active free-text search filter query string.
 * @property searchChips Visual query tokens or filter chips parsed from the search query.
 * @property currentPage Zero-based current page index for item pagination.
 * @property categories All available collectible categories.
 * @property activeCategoryId Identifier of the currently selected category filter, or null if all categories.
 * @property sortQuery Comma-separated sort expressions string.
 * @property sortChips Parsed sort expression chips representing current column ordering.
 * @property variantCache In-memory cache of loaded variants keyed by variant search query.
 * @property activeDatabaseName Name of the currently active SQLite database file.
 * @property databaseTotalItems Total count of reference items stored across the entire database, or null if loading.
 * @property items Currently loaded page of reference items matching active filters, or null if initial load.
 * @property totalItems Total count of reference items matching the active filter and category query.
 * @property dynamicDetails Extracted dynamic detail field keys present among visible items.
 * @property runningToolName Name of the tool currently executing, or null if no tool is running.
 * @property visualSearchResults Visual similarity search results payload to display in dialog, or null if closed.
 * @property activeAiIdentification Philatelic stamp identification returned by Gemini AI, or null if inactive.
 * @property aiQueryImageBase64 Base64 data URI of the query stamp image used for AI identification.
 * @property showAiIdentificationDialog Whether the Gemini AI stamp identification dialog is visible.
 * @property geoCountryId Remembered country ID for geographic navigation mode.
 * @property geoCountryGroupId Remembered country group ID for geographic navigation mode.
 * @property geoSectionId Remembered section ID for geographic navigation mode.
 * @property geoSetId Remembered set ID for geographic navigation mode.
 * @property thematicThemeId Remembered theme ID for thematic navigation mode.
 * @property selectedCountryId Active country identifier filter, or null for all countries.
 * @property selectedCountryGroupId Active country group identifier filter, or null for all country groups.
 * @property selectedSectionId Active catalog section identifier filter, or null for all sections.
 * @property selectedSetId Active collectible set identifier filter, or null for all sets.
 * @property catalogSections Available catalog sections for the active category and country.
 * @property allSections All catalog sections across all countries for the active category.
 * @property itemCountsByCountry Item counts mapped by country ID (or null for unassigned).
 * @property itemCountsBySection Item counts mapped by section ID.
 * @property itemCountsByCountryAndSection Item counts mapped by (country ID to section ID).
 * @property countries Available countries for filtering.
 * @property countryGroups Available country groups for filtering.
 * @property isSidebarVisible Whether the sections navigation sidebar is visible or collapsed.
 * @property themes Available catalog themes.
 * @property selectedThemeId Selected theme identifier for filtering.
 * @property filterMissingFromCollection Whether to filter only missing items in the selected theme.
 * @property thematicMetrics Inventory metrics grouped by theme.
 * @property thematicTotalItems Total count of reference items having at least one theme.
 * @property sidebarMode Active sidebar display mode (Geographic or Thematic).
 * @property isSelectionBarVisible Whether the active selection bar is visible.
 */
data class CatalogViewState(
    val customTools: List<CustomTool> = emptyList(),
    val searchQuery: String = "",
    val searchChips: List<Any> = emptyList(),
    val currentPage: Int = 0,
    val categories: List<CategoryModel> = emptyList(),
    val activeCategoryId: String? = null,
    val sortQuery: String = "",
    val sortChips: List<org.edranor.omnix.domain.query.SortExpr> = emptyList(),
    val variantCache: Map<String, List<ReferenceItemModel>> = emptyMap(),
    val activeDatabaseName: String = "omnix",
    val databaseTotalItems: Long? = null,
    val items: List<ReferenceItemModel>? = null,
    val totalItems: Long = 0L,
    val dynamicDetails: List<String> = emptyList(),
    val runningToolName: String? = null,
    val visualSearchResults: org.edranor.omnix.feature.catalog.domain.VisualSearchPayload? = null,
    val activeAiIdentification: org.edranor.omnix.core.domain.tools.AiIdentificationData? = null,
    val aiQueryImageBase64: String? = null,
    val showAiIdentificationDialog: Boolean = false,
    val geoCountryId: String? = null,
    val geoCountryGroupId: String? = null,
    val geoSectionId: String? = null,
    val geoSetId: String? = null,
    val thematicThemeId: String? = null,
    val selectedCountryId: String? = null,
    val selectedCountryGroupId: String? = null,
    val selectedSectionId: String? = null,
    val selectedSetId: String? = null,
    val catalogSections: List<CatalogSectionModel> = emptyList(),
    val allSections: List<CatalogSectionModel> = emptyList(),
    val itemCountsByCountry: Map<String?, Long> = emptyMap(),
    val itemCountsBySection: Map<String, Long> = emptyMap(),
    val itemCountsByCountryAndSection: Map<Pair<String?, String>, Long> = emptyMap(),
    val countries: List<CountryModel> = emptyList(),
    val countryGroups: List<org.edranor.omnix.feature.referencedata.domain.CountryGroupModel> = emptyList(),
    val isSidebarVisible: Boolean = true,
    val themes: List<org.edranor.omnix.feature.catalog.domain.ThemeModel> = emptyList(),
    val selectedThemeId: String? = null,
    val filterMissingFromCollection: Boolean = false,
    val thematicMetrics: Map<String, org.edranor.omnix.feature.catalog.domain.ThemeInventoryMetrics> = emptyMap(),
    val thematicTotalItems: Long? = null,
    val sidebarMode: org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode = org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.GEOGRAPHIC,
    val isSelectionBarVisible: Boolean = true,
) {
    /** Indicates whether any search or cascading filter is currently active. */
    val hasActiveFilters: Boolean
        get() =
            searchQuery.isNotBlank() ||
                selectedCountryId != null ||
                selectedCountryGroupId != null ||
                selectedSectionId != null ||
                selectedSetId != null ||
                selectedThemeId != null ||
                filterMissingFromCollection ||
                sidebarMode == org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.THEMATIC

    /** Indicates whether any geographic or set filter is currently active. */
    val hasActiveGeographicFilters: Boolean
        get() =
            selectedCountryId != null ||
                selectedCountryGroupId != null ||
                selectedSectionId != null ||
                selectedSetId != null

    /** Indicates whether any navigational scope selection is currently active. */
    val hasActiveSelection: Boolean
        get() =
            selectedCountryId != null ||
                selectedCountryGroupId != null ||
                selectedSectionId != null ||
                selectedSetId != null ||
                selectedThemeId != null
}
