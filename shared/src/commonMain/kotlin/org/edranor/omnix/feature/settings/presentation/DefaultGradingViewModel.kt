@file:Suppress("ktlint")

package org.edranor.omnix.feature.settings.presentation

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsConfig
import org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager

/**
 * UI state for default condition grades and inventory grading schemas across categories.
 *
 * @property config Current grading defaults configuration.
 * @property error Optional error message from save operations.
 * @property isSaved Flag indicating whether recent modifications have been saved.
 */
data class DefaultGradingState(
    val config: CategoryGradingDefaultsConfig = CategoryGradingDefaultsConfig(),
    val error: String? = null,
    val isSaved: Boolean = false,
)

/**
 * User intents for adjusting, saving, or resetting default grading configurations.
 */
sealed interface DefaultGradingIntent {
    data class UpdateConfig(val newConfig: CategoryGradingDefaultsConfig) : DefaultGradingIntent

    data object SaveConfig : DefaultGradingIntent

    data object ResetToFactory : DefaultGradingIntent
}

/**
 * Internal actions representing state transitions for default grading settings.
 */
sealed interface DefaultGradingAction {
    data class ConfigLoaded(val config: CategoryGradingDefaultsConfig) : DefaultGradingAction

    data class ConfigUpdated(val config: CategoryGradingDefaultsConfig) : DefaultGradingAction

    data class SaveSuccess(val success: Boolean) : DefaultGradingAction

    data class SaveFailed(val error: String) : DefaultGradingAction
}

/**
 * ViewModel managing the category grading defaults configuration.
 *
 * @param gradingDefaultsManager Manager for accessing and persisting grading default configurations.
 */
class DefaultGradingViewModel(
    private val gradingDefaultsManager: CategoryGradingDefaultsManager,
) : ViewModel() {
    private val _state = MutableStateFlow(DefaultGradingState())
    val state: StateFlow<DefaultGradingState> = _state.asStateFlow()

    init {
        loadConfig()
    }

    /**
     * Dispatches user intents to modify, save, or reset default grading configurations.
     *
     * @param intent The [DefaultGradingIntent] to execute.
     */
    fun processIntent(intent: DefaultGradingIntent) {
        when (intent) {
            is DefaultGradingIntent.UpdateConfig -> {
                _state.update { reduce(it, DefaultGradingAction.ConfigUpdated(intent.newConfig)) }
            }
            is DefaultGradingIntent.SaveConfig -> saveConfig()
            is DefaultGradingIntent.ResetToFactory -> resetToFactory()
        }
    }

    private fun reduce(state: DefaultGradingState, action: DefaultGradingAction): DefaultGradingState {
        return when (action) {
            is DefaultGradingAction.ConfigLoaded -> state.copy(config = action.config, error = null, isSaved = false)
            is DefaultGradingAction.ConfigUpdated -> state.copy(config = action.config, isSaved = false)
            is DefaultGradingAction.SaveSuccess -> state.copy(error = null, isSaved = true)
            is DefaultGradingAction.SaveFailed -> state.copy(error = action.error, isSaved = false)
        }
    }

    private fun loadConfig() {
        val config = gradingDefaultsManager.getConfig()
        _state.update { reduce(it, DefaultGradingAction.ConfigLoaded(config)) }
    }

    private fun saveConfig() {
        try {
            gradingDefaultsManager.saveConfig(_state.value.config)
            _state.update { reduce(it, DefaultGradingAction.SaveSuccess(true)) }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.update { reduce(it, DefaultGradingAction.SaveFailed("Save failed: ${e.message}")) }
        }
    }

    private fun resetToFactory() {
        gradingDefaultsManager.clearConfig()
        loadConfig()
    }
}
