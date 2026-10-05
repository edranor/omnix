package org.edranor.omnix.feature.inventory.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.edranor.omnix.core.eventbus.AppEventBus
import org.edranor.omnix.domain.repository.DatabaseSettingsRepository
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.presentation.BaseLayoutViewModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.ui.components.table.TableColumn

/**
 * ViewModel managing layout configuration and column customizations for inventory views
 * (inventory table, card, gallery, details, and edit dialogs).
 *
 * @param settingsRepository Repository for global application settings.
 * @param databaseSettingsRepository Repository for database-backed settings.
 * @param repository Repository for catalog items.
 * @param categoriesRepository Repository for category definitions.
 * @param coreSchemaManager Manager resolving core schema fields and rules.
 * @param appEventBus Event bus for database and category updates.
 */
class InventoryLayoutViewModel(
    settingsRepository: SettingsRepository,
    databaseSettingsRepository: DatabaseSettingsRepository,
    repository: ReferenceItemsRepository,
    categoriesRepository: CategoriesRepository,
    coreSchemaManager: org.edranor.omnix.feature.catalog.domain.CoreSchemaManager? = null,
    private val appEventBus: AppEventBus = org.edranor.omnix.data.repository.DatabaseSettingsEventBus.defaultInstance,
) : BaseLayoutViewModel(
        settingsRepository,
        databaseSettingsRepository,
        repository,
        categoriesRepository,
        coreSchemaManager,
    ) {
    override val listTableScope = org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_LIST_TABLE
    override val listCardScope = org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_LIST_CARD
    override val listGalleryScope = org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_LIST_GALLERY
    override val detailsScope = org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_DETAILS
    override val editScope = org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_EDIT

    override val extraAvailableStaticColumns: List<TableColumn>
        get() = coreSchemaManager?.getAvailableInventoryColumns() ?: TableColumn.availableInventoryColumns

    override fun getCategoryFields(
        category: org.edranor.omnix.feature.referencedata.domain.CategoryModel?,
    ): List<org.edranor.omnix.feature.catalog.domain.FieldDefinition> {
        val catalogFields = super.getCategoryFields(category)
        val invSchemaStr = category?.inventorySchemaDefinition ?: "[]"
        val invFields =
            try {
                if (invSchemaStr.isNotBlank() && invSchemaStr != "[]") {
                    coreSchemaManager?.parseSchema(invSchemaStr)
                        ?: kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.decodeFromString(
                            kotlinx.serialization.builtins.ListSerializer(
                                org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer(),
                            ),
                            invSchemaStr,
                        )
                } else {
                    emptyList()
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                emptyList()
            }
        return (catalogFields + invFields).distinctBy { it.name.lowercase() }
    }

    init {
        loadSettingsForCategory()
        viewModelScope.launch {
            appEventBus.importEvents.collect {
                loadSettingsForCategory()
            }
        }
        viewModelScope.launch {
            appEventBus.categoryEvents.collect { categoryId ->
                if (categoryId == activeCategoryId.value) {
                    loadSettingsForCategory()
                }
            }
        }
    }

    /**
     * Manager coordinating layout state mutations and persistence across inventory scopes.
     */
    val layoutManager =
        org.edranor.omnix.ui.components.table.LayoutStateManager(
            state = _state,
            settingsManager = settingsManager,
            getActiveCategoryId = { activeCategoryId.value },
            getActiveCategoryCode = { activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it)?.code } },
            listTableScope = org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_LIST_TABLE,
            listCardScope = org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_LIST_CARD,
            listGalleryScope = org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_LIST_GALLERY,
            detailsScope = org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_DETAILS,
            editScope = org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_EDIT,
        )
}
