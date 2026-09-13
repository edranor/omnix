package org.edranor.omnix.feature.catalog.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.edranor.omnix.domain.repository.DatabaseSettingsRepository
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository

/**
 * ViewModel managing layout configuration and column customizations for catalog views
 * (table, card, gallery, details, and edit dialogs).
 *
 * @param settingsRepository Repository for global application settings.
 * @param databaseSettingsRepository Repository for database-backed user settings.
 * @param repository Repository for catalog reference items.
 * @param categoriesRepository Repository for category definitions and schemas.
 * @param coreSchemaManager Manager resolving core schema fields and rules.
 */
@Suppress("TooManyFunctions")
class CatalogLayoutViewModel(
    settingsRepository: SettingsRepository?,
    databaseSettingsRepository: DatabaseSettingsRepository?,
    repository: ReferenceItemsRepository?,
    categoriesRepository: CategoriesRepository?,
    coreSchemaManager: org.edranor.omnix.feature.catalog.domain.CoreSchemaManager? = null,
) : BaseLayoutViewModel(
        settingsRepository,
        databaseSettingsRepository,
        repository,
        categoriesRepository,
        coreSchemaManager,
    ) {
    override val listTableScope = org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_TABLE
    override val listCardScope = org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_CARD
    override val listGalleryScope = org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_GALLERY
    override val detailsScope = org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_DETAILS
    override val editScope = org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_EDIT

    init {
        loadSettingsForCategory()
        viewModelScope.launch {
            org.edranor.omnix.data.repository.DatabaseSettingsEventBus.importEvents.collect {
                loadSettingsForCategory()
            }
        }
        viewModelScope.launch {
            org.edranor.omnix.data.repository.DatabaseSettingsEventBus.categoryEvents.collect { categoryId ->
                if (categoryId == activeCategoryId.value) {
                    loadSettingsForCategory()
                }
            }
        }
    }

    /**
     * Reloads layout settings and configuration for the currently active category.
     */
    @Suppress("LongMethod")
    fun reloadLayout() {
        loadSettingsForCategory()
    }

    /**
     * Manager coordinating layout state mutations and persistence across scopes.
     */
    val layoutManager =
        org.edranor.omnix.ui.components.table.LayoutStateManager(
            state = _state,
            settingsManager = settingsManager,
            getActiveCategoryId = { activeCategoryId.value },
            getActiveCategoryCode = { activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it)?.code } },
            listTableScope = org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_TABLE,
            listCardScope = org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_CARD,
            listGalleryScope = org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_GALLERY,
            detailsScope = org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_DETAILS,
            editScope = org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_EDIT,
        )

    /**
     * Processes a layout-related user intent, delegating to the layout manager.
     *
     * @param intent The layout intent to process.
     */
    fun processIntent(intent: LayoutIntent) {
        layoutManager.processIntent(intent)
    }
}
