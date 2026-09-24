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

package org.edranor.omnix.feature.referencedata.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CertificationServiceModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CertificationServicesRepository

/**
 * UI state for reference data certification service management.
 *
 * @property appError Error message to display in a dialog, if any.
 * @property editingService Certification service model currently being edited, or null.
 * @property deletingService Certification service model pending deletion, or null.
 * @property isAddingService Whether the add certification service dialog is visible.
 */
data class CertificationServicesViewState(
    val appError: String? = null,
    val editingService: CertificationServiceModel? = null,
    val deletingService: CertificationServiceModel? = null,
    val isAddingService: Boolean = false,
)

/**
 * ViewModel managing certification and grading services in reference data.
 *
 * @param repository Repository for certification services.
 * @param categoriesRepository Optional repository for loading categories.
 * @param defaultDispatcher Coroutine dispatcher for background tasks.
 */
class CertificationServicesViewModel(
    private val repository: CertificationServicesRepository,
    private val categoriesRepository: CategoriesRepository? = null,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    /**
     * User intents supported by [CertificationServicesViewModel].
     */
    sealed interface Intent {
        /** Clears any active error message. */
        data object ClearError : Intent

        /** Toggles the add service dialog visibility. */
        data class SetAddingService(val isAdding: Boolean) : Intent

        /** Sets the service currently being edited, or null to close the edit dialog. */
        data class SetEditingService(val service: CertificationServiceModel?) : Intent

        /** Initiates deletion confirmation for a service. */
        data class AttemptDeleteService(val service: CertificationServiceModel) : Intent

        /** Confirms and executes deletion of the targeted service. */
        data object ConfirmDeleteService : Intent

        /** Cancels service deletion. */
        data object CancelDeleteService : Intent

        /** Persists a new or updated certification service. */
        data class SaveService(
            val code: String,
            val name: String,
            val categoryId: String?,
            val websiteUrl: String?,
            val verificationUrlPattern: String?,
        ) : Intent
    }

    private sealed interface Action {
        data object ClearError : Action

        data class SetAddingService(val isAdding: Boolean) : Action

        data class SetEditingService(val service: CertificationServiceModel?) : Action

        data class SetDeletingService(val service: CertificationServiceModel?) : Action

        data class SetAppError(val error: String) : Action
    }

    val services: Flow<List<CertificationServiceModel>> = repository.getAllCertificationServices()

    val categories: StateFlow<List<CategoryModel>> =
        categoriesRepository?.getAllCategories(limit = 200, offset = 0)
            ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
            ?: MutableStateFlow(emptyList())

    private val _state = MutableStateFlow(CertificationServicesViewState())
    val state: StateFlow<CertificationServicesViewState> = _state.asStateFlow()

    init {
        viewModelScope.launch(defaultDispatcher) {
            repository.seedDefaultsIfEmpty()
        }
    }

    /**
     * Dispatches an [Intent] to update state or perform repository mutations.
     *
     * @param intent The user intent to process.
     */
    fun processIntent(intent: Intent) {
        when (intent) {
            is Intent.ClearError -> onAction(Action.ClearError)
            is Intent.SetAddingService -> onAction(Action.SetAddingService(intent.isAdding))
            is Intent.SetEditingService -> onAction(Action.SetEditingService(intent.service))
            is Intent.AttemptDeleteService -> onAction(Action.SetDeletingService(intent.service))
            is Intent.CancelDeleteService -> onAction(Action.SetDeletingService(null))
            is Intent.ConfirmDeleteService -> handleDelete()
            is Intent.SaveService -> handleSave(intent)
        }
    }

    private fun onAction(action: Action) {
        _state.update { currentState ->
            when (action) {
                is Action.ClearError -> currentState.copy(appError = null)
                is Action.SetAddingService -> currentState.copy(isAddingService = action.isAdding)
                is Action.SetEditingService -> currentState.copy(editingService = action.service)
                is Action.SetDeletingService -> currentState.copy(deletingService = action.service)
                is Action.SetAppError -> currentState.copy(appError = action.error)
            }
        }
    }

    private fun handleDelete() {
        val target = _state.value.deletingService ?: return
        viewModelScope.launch(defaultDispatcher) {
            val result = repository.deleteCertificationService(target.code)
            result.onSuccess {
                onAction(Action.SetDeletingService(null))
            }.onFailure { error ->
                onAction(Action.SetDeletingService(null))
                onAction(Action.SetAppError(error.message ?: "Failed to delete certification service ${target.code}"))
            }
        }
    }

    private fun handleSave(intent: Intent.SaveService) {
        val cleanCode = intent.code.trim().uppercase()
        val cleanName = intent.name.trim()

        if (cleanCode.isBlank()) {
            onAction(Action.SetAppError("Certification service code cannot be blank."))
            return
        }
        if (cleanName.isBlank()) {
            onAction(Action.SetAppError("Certification service name cannot be blank."))
            return
        }

        val service =
            CertificationServiceModel(
                code = cleanCode,
                name = cleanName,
                categoryId = intent.categoryId?.trim()?.takeIf { it.isNotBlank() },
                websiteUrl = intent.websiteUrl?.trim()?.takeIf { it.isNotBlank() },
                verificationUrlPattern = intent.verificationUrlPattern?.trim()?.takeIf { it.isNotBlank() },
            )

        viewModelScope.launch(defaultDispatcher) {
            try {
                repository.upsertCertificationService(service)
                onAction(Action.SetAddingService(false))
                onAction(Action.SetEditingService(null))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onAction(Action.SetAppError("Failed to save certification service: ${e.message}"))
            }
        }
    }
}
