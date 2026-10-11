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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.domain.TransformationRule
import org.edranor.omnix.feature.catalog.domain.TransformationRulesManager
import org.edranor.omnix.feature.catalog.domain.repository.TransformationRulesRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.DataSourceModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.DataSourcesRepository
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * UI state for transformation rules configuration screen.
 *
 * @property rules Active list of transformation rules.
 * @property dataSources Available data source references.
 * @property categories Available category definitions.
 * @property isApplying Whether transformation rules are currently being reapplied across catalog items.
 */
data class TransformationRulesViewState(
    val rules: List<TransformationRule> = emptyList(),
    val dataSources: List<DataSourceModel> = emptyList(),
    val categories: List<CategoryModel> = emptyList(),
    val isApplying: Boolean = false,
)

/**
 * User intents supported by [TransformationRulesViewModel].
 */
sealed interface TransformationRulesIntent {
    /** Adds a new transformation rule. */
    data class AddRule(
        val targetField: String,
        val expression: String,
        val requiredFields: String,
        val sourceId: String?,
        val categoryName: String?,
        val removeSourceFields: Boolean = false,
        val applyNow: Boolean = true,
    ) : TransformationRulesIntent

    /** Updates an existing transformation rule. */
    data class UpdateRule(
        val id: String,
        val targetField: String,
        val expression: String,
        val requiredFields: String,
        val sourceId: String?,
        val categoryName: String?,
        val removeSourceFields: Boolean = false,
        val applyNow: Boolean = true,
    ) : TransformationRulesIntent

    /** Deletes a transformation rule by its unique ID. */
    data class DeleteRule(val id: String) : TransformationRulesIntent

    /** Manually re-applies all active transformation rules across the database. */
    data object ReapplyRules : TransformationRulesIntent
}

/**
 * Internal actions for state reductions within [TransformationRulesViewModel].
 */
sealed interface TransformationRulesAction {
    /** Updates the list of rules in state. */
    data class RulesLoaded(val rules: List<TransformationRule>) : TransformationRulesAction

    /** Updates the list of data sources in state. */
    data class DataSourcesLoaded(val dataSources: List<DataSourceModel>) : TransformationRulesAction

    /** Updates the list of categories in state. */
    data class CategoriesLoaded(val categories: List<CategoryModel>) : TransformationRulesAction

    /** Updates the applying state flag. */
    data class IsApplyingChanged(val isApplying: Boolean) : TransformationRulesAction
}

/**
 * ViewModel managing custom expression-based transformation rules applied to catalog items.
 *
 * @param rulesManager Manager handling transformation rule storage and retrieval.
 * @param dataSourcesRepository Repository for data sources.
 * @param categoriesRepository Repository for categories.
 * @param transformationRulesRepository Repository for executing rule reapplications.
 */
@OptIn(ExperimentalUuidApi::class)
class TransformationRulesViewModel(
    private val rulesManager: TransformationRulesManager,
    dataSourcesRepository: DataSourcesRepository,
    categoriesRepository: CategoriesRepository,
    private val transformationRulesRepository: TransformationRulesRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(TransformationRulesViewState())

    /**
     * Flow of the transformation rules view state.
     */
    val state: StateFlow<TransformationRulesViewState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            rulesManager.getRulesFlow().collect { rules ->
                _state.update { reduce(it, TransformationRulesAction.RulesLoaded(rules)) }
            }
        }
        viewModelScope.launch {
            dataSourcesRepository.getAllDataSources().collect { ds ->
                _state.update { reduce(it, TransformationRulesAction.DataSourcesLoaded(ds)) }
            }
        }
        viewModelScope.launch {
            categoriesRepository.getAllCategories().collect { cats ->
                _state.update { reduce(it, TransformationRulesAction.CategoriesLoaded(cats)) }
            }
        }
    }

    /**
     * Processes a [TransformationRulesIntent] to add, update, or remove formatting rules.
     *
     * @param intent The intent to execute.
     */
    fun processIntent(intent: TransformationRulesIntent) {
        when (intent) {
            is TransformationRulesIntent.AddRule ->
                addRule(
                    intent.targetField,
                    intent.expression,
                    intent.requiredFields,
                    intent.sourceId,
                    intent.categoryName,
                    intent.removeSourceFields,
                    intent.applyNow,
                )
            is TransformationRulesIntent.UpdateRule ->
                updateRule(
                    intent.id,
                    intent.targetField,
                    intent.expression,
                    intent.requiredFields,
                    intent.sourceId,
                    intent.categoryName,
                    intent.removeSourceFields,
                    intent.applyNow,
                )
            is TransformationRulesIntent.DeleteRule -> deleteRule(intent.id)
            is TransformationRulesIntent.ReapplyRules -> reapplyRules(_state.value.rules)
        }
    }

    private fun reduce(
        state: TransformationRulesViewState,
        action: TransformationRulesAction,
    ): TransformationRulesViewState {
        return when (action) {
            is TransformationRulesAction.RulesLoaded -> state.copy(rules = action.rules)
            is TransformationRulesAction.DataSourcesLoaded -> state.copy(dataSources = action.dataSources)
            is TransformationRulesAction.CategoriesLoaded -> state.copy(categories = action.categories)
            is TransformationRulesAction.IsApplyingChanged -> state.copy(isApplying = action.isApplying)
        }
    }

    private fun addRule(
        targetField: String,
        expression: String,
        requiredFields: String,
        sourceId: String?,
        categoryName: String?,
        removeSourceFields: Boolean,
        applyNow: Boolean,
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
                removeSourceFields = removeSourceFields,
            )

        val updated = _state.value.rules + newRule
        rulesManager.saveRules(updated)
        if (applyNow) {
            reapplyRules(updated)
        }
    }

    private fun updateRule(
        id: String,
        targetField: String,
        expression: String,
        requiredFields: String,
        sourceId: String?,
        categoryName: String?,
        removeSourceFields: Boolean,
        applyNow: Boolean,
    ) {
        val reqFields =
            requiredFields.split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }

        val updated =
            _state.value.rules.map {
                if (it.id == id) {
                    it.copy(
                        targetField = targetField,
                        expression = expression,
                        requiredFields = reqFields,
                        sourceId = sourceId?.takeIf { it.isNotBlank() },
                        categoryName = categoryName?.takeIf { it.isNotBlank() },
                        removeSourceFields = removeSourceFields,
                    )
                } else {
                    it
                }
            }
        rulesManager.saveRules(updated)
        if (applyNow) {
            reapplyRules(updated)
        }
    }

    private fun deleteRule(id: String) {
        val updated = _state.value.rules.filter { it.id != id }
        rulesManager.saveRules(updated)
    }

    private fun reapplyRules(rules: List<TransformationRule>) {
        viewModelScope.launch {
            _state.update { reduce(it, TransformationRulesAction.IsApplyingChanged(true)) }
            transformationRulesRepository.reapplyFormattingRules(rules)
            _state.update { reduce(it, TransformationRulesAction.IsApplyingChanged(false)) }
        }
    }
}
