package org.edranor.omnix.feature.catalog.presentation

import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel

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
    val databaseTotalItems: Long = 0L,
    val items: List<ReferenceItemModel>? = null,
    val totalItems: Long = 0L,
    val dynamicDetails: List<String> = emptyList(),
)
