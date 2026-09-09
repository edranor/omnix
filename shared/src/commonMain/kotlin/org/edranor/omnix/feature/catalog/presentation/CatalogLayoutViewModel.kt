package org.edranor.omnix.feature.catalog.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository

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

    @Suppress("LongMethod")
    fun reloadLayout() {
        loadSettingsForCategory()
    }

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

    fun processIntent(intent: LayoutIntent) {
        layoutManager.processIntent(intent)
    }
}
