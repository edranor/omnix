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

import kotlinx.coroutines.flow.SharedFlow
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.presentation.ItemDetailsViewModel
import org.edranor.omnix.feature.catalog.presentation.ItemDetailsViewState
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.ui.components.table.DetailLayoutSettings
import org.edranor.omnix.ui.components.table.LayoutNode
import org.edranor.omnix.ui.components.table.LayoutState

/**
 * Context containing navigation, category, search, and dataset parameters.
 */
data class ItemDetailsNavigationContext(
    val itemId: String,
    val startInEditMode: Boolean = false,
    val onBack: () -> Unit,
    val searchQuery: String = "",
    val sortQuery: String = "",
    val activeCategoryId: String? = null,
    val activeDatabaseName: String? = null,
    val categories: List<CategoryModel> = emptyList(),
    val savedDatasets: List<SavedDatasetModel> = emptyList(),
    val totalCount: Long = 0L,
    val databaseTotalItems: Long = 0L,
)

/**
 * UI display state including item details state, table layout state, and tab visibility flags.
 */
data class ItemDetailsDisplayState(
    val state: ItemDetailsViewState,
    val layoutState: LayoutState,
    val coreSchema: List<FieldDefinition> = emptyList(),
    val showCatalogsAsTab: Boolean = false,
    val showTagsAsTab: Boolean = false,
)

/**
 * Actions for updating catalog layout settings, tab visibility, and resetting blueprints.
 */
data class ItemDetailsLayoutActions(
    val onUpdateDetailSettings: (DetailLayoutSettings) -> Unit,
    val onUpdateEditSettings: (List<LayoutNode>) -> Unit,
    val onReloadLayout: () -> Unit,
    val onResetToBlueprint: () -> Unit,
    val onSetActiveCategory: (String) -> Unit,
    val onUpdateShowCatalogsAsTab: (Boolean) -> Unit,
    val onUpdateShowTagsAsTab: (Boolean) -> Unit,
)

/**
 * Domain actions and event streams for interacting with the item details ViewModel.
 */
data class ItemDetailsActions(
    val onIntent: (ItemDetailsViewModel.Intent) -> Unit,
    val uiEvents: SharedFlow<String>,
    val onLoadImageBlob: suspend (String) -> ByteArray?,
    val onGetOrphanKeys: suspend (String) -> List<String>,
    val onSearchReferenceItem: suspend (String, String?) -> List<ReferenceItemModel>,
)
