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

package org.edranor.omnix.feature.catalog.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.data.*
import org.edranor.omnix.feature.catalog.domain.TransformationRule
import org.edranor.omnix.feature.catalog.domain.TransformationRulesManager
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.DataSourcesRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.DataSourceModel
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class TransformationRulesViewModel(
    private val rulesManager: TransformationRulesManager,
    dataSourcesRepository: DataSourcesRepository,
    categoriesRepository: CategoriesRepository,
    private val referenceItemsRepository: ReferenceItemsRepository,
) : ViewModel() {
    val rules: StateFlow<List<TransformationRule>> =
        rulesManager.getRulesFlow()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dataSources: StateFlow<List<DataSourceModel>> =
        dataSourcesRepository.getAllDataSources()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<CategoryModel>> =
        categoriesRepository.getAllCategories()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isApplying = MutableStateFlow(false)
    val isApplying: StateFlow<Boolean> = _isApplying.asStateFlow()

    // init removed as it's not needed

    fun addRule(
        targetField: String,
        expression: String,
        requiredFields: String,
        sourceId: String?,
        categoryName: String?,
    ) {
        val reqFields =
            requiredFields.split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }

        val newRule =
            TransformationRule(
                id = Uuid.random().toString(),
                targetField = targetField,
                expression = expression,
                requiredFields = reqFields,
                sourceId = sourceId?.takeIf { it.isNotBlank() },
                categoryName = categoryName?.takeIf { it.isNotBlank() },
            )

        val updated = rules.value + newRule
        rulesManager.saveRules(updated)
        reapplyRules(updated)
    }

    fun updateRule(
        id: String,
        targetField: String,
        expression: String,
        requiredFields: String,
        sourceId: String?,
        categoryName: String?,
    ) {
        val reqFields =
            requiredFields.split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }

        val updated =
            rules.value.map {
                if (it.id == id) {
                    it.copy(
                        targetField = targetField,
                        expression = expression,
                        requiredFields = reqFields,
                        sourceId = sourceId?.takeIf { it.isNotBlank() },
                        categoryName = categoryName?.takeIf { it.isNotBlank() },
                    )
                } else {
                    it
                }
            }
        rulesManager.saveRules(updated)
        reapplyRules(updated)
    }

    fun deleteRule(id: String) {
        val updated = rules.value.filter { it.id != id }
        rulesManager.saveRules(updated)
        reapplyRules(updated)
    }

    private fun reapplyRules(rules: List<TransformationRule>) {
        viewModelScope.launch {
            _isApplying.value = true
            referenceItemsRepository.reapplyFormattingRules(rules)
            _isApplying.value = false
        }
    }
}
