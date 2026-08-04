package org.edranor.timbrix.feature.referencedata.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.edranor.timbrix.feature.referencedata.data.ConditionsRepository
import org.edranor.timbrix.feature.referencedata.domain.ConditionModel

class ConditionsViewModel(private val repository: ConditionsRepository?) : ViewModel() {
    private val _appError = MutableStateFlow<String?>(null)
    val appError: StateFlow<String?> = _appError.asStateFlow()

    val conditions = repository?.getAllConditions() ?: flowOf(emptyList())

    private val _editingCondition = MutableStateFlow<ConditionModel?>(null)
    val editingCondition: StateFlow<ConditionModel?> = _editingCondition.asStateFlow()
    private val _deletingCondition = MutableStateFlow<ConditionModel?>(null)
    val deletingCondition: StateFlow<ConditionModel?> = _deletingCondition.asStateFlow()
    private val _isAddingCondition = MutableStateFlow(false)
    val isAddingCondition: StateFlow<Boolean> = _isAddingCondition.asStateFlow()

    fun clearError() {
        _appError.value = null
    }

    fun setAddingCondition(isAdding: Boolean) {
        _isAddingCondition.value = isAdding
    }

    fun setEditingCondition(condition: ConditionModel?) {
        _editingCondition.value = condition
    }

    fun attemptDeleteCondition(condition: ConditionModel) {
        viewModelScope.launch {
            val count = withContext(Dispatchers.Default) { repository?.countConditionItems(condition.id) ?: 0 }
            if (count > 0) {
                _appError.value = "Cannot delete: This condition is used by $count item(s)."
            } else {
                _deletingCondition.value = condition
            }
        }
    }

    fun confirmDeleteCondition() {
        _deletingCondition.value?.let { condition ->
            viewModelScope.launch {
                withContext(Dispatchers.Default) {
                    repository?.deleteCondition(condition.id)
                }
                _deletingCondition.value = null
            }
        }
    }

    fun cancelDeleteCondition() {
        _deletingCondition.value = null
    }

    fun saveCondition(
        code: String,
        description: String,
    ) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.Default) {
                    if (_isAddingCondition.value) {
                        repository?.addCondition(code, description.takeIf { it.isNotBlank() })
                    } else {
                        _editingCondition.value?.let { condition ->
                            repository?.updateCondition(condition.id, code, description.takeIf { it.isNotBlank() })
                        }
                    }
                }
                _isAddingCondition.value = false
                _editingCondition.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _appError.value = "Error saving condition: ${e.message}"
            }
        }
    }
}
