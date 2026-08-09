package org.edranor.timbrix.feature.catalog.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.edranor.timbrix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.timbrix.feature.catalog.domain.TransformationRule
import org.edranor.timbrix.feature.catalog.domain.TransformationRulesManager
import org.edranor.timbrix.feature.referencedata.data.CategoriesRepository
import org.edranor.timbrix.feature.referencedata.data.DataSourcesRepository
import org.edranor.timbrix.feature.referencedata.domain.CategoryModel
import org.edranor.timbrix.feature.referencedata.domain.DataSourceModel
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class TransformationRulesViewModel(
    private val rulesManager: TransformationRulesManager,
    dataSourcesRepository: DataSourcesRepository,
    categoriesRepository: CategoriesRepository,
    private val referenceItemsRepository: ReferenceItemsRepository,
) : ViewModel() {
    private val _rules = MutableStateFlow<List<TransformationRule>>(emptyList())
    val rules: StateFlow<List<TransformationRule>> = _rules.asStateFlow()

    val dataSources: StateFlow<List<DataSourceModel>> =
        dataSourcesRepository.getAllDataSources()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<CategoryModel>> =
        categoriesRepository.getAllCategories()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isApplying = MutableStateFlow(false)
    val isApplying: StateFlow<Boolean> = _isApplying.asStateFlow()

    init {
        loadRules()
    }

    private fun loadRules() {
        _rules.value = rulesManager.getRules()
    }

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

        val updated = _rules.value + newRule
        _rules.value = updated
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
            _rules.value.map {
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
        _rules.value = updated
        rulesManager.saveRules(updated)
        reapplyRules(updated)
    }

    fun deleteRule(id: String) {
        val updated = _rules.value.filter { it.id != id }
        _rules.value = updated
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
