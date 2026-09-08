@file:Suppress("ktlint")

package org.edranor.omnix.feature.settings.presentation

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsConfig
import org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager

data class DefaultGradingState(
    val config: CategoryGradingDefaultsConfig = CategoryGradingDefaultsConfig(),
    val error: String? = null,
    val isSaved: Boolean = false
)

class DefaultGradingViewModel(
    private val gradingDefaultsManager: CategoryGradingDefaultsManager
) : ViewModel() {

    private val _state = MutableStateFlow(DefaultGradingState())
    val state = _state.asStateFlow()

    init {
        loadConfig()
    }

    private fun loadConfig() {
        val config = gradingDefaultsManager.getConfig()
        _state.update {
            it.copy(
                config = config,
                error = null,
                isSaved = false,
            )
        }
    }

    fun updateConfig(newConfig: CategoryGradingDefaultsConfig) {
        _state.update { it.copy(config = newConfig, isSaved = false) }
    }

    fun saveConfig() {
        try {
            gradingDefaultsManager.saveConfig(_state.value.config)
            _state.update { it.copy(error = null, isSaved = true) }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.update { it.copy(error = "Save failed: ${e.message}", isSaved = false) }
        }
    }

    fun resetToFactory() {
        gradingDefaultsManager.clearConfig()
        loadConfig()
    }
}
