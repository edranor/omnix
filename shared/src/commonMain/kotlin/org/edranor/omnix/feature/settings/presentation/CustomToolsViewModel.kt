package org.edranor.omnix.feature.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.core.domain.tools.BuiltInPluginDefinition
import org.edranor.omnix.core.domain.tools.BundledPluginsManager
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolType
import org.edranor.omnix.core.domain.tools.CustomToolsManager
import org.edranor.omnix.core.domain.tools.PluginInputField
import org.edranor.omnix.core.utils.FileSystemManager
import org.edranor.omnix.core.utils.PlatformProcessLauncher
import org.edranor.omnix.core.utils.tokenizeCommandLine
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository

/**
 * Lightweight category choice shown in the "Applies to Categories" multi-select dropdown.
 *
 * @property code Normalized lowercase category code stored in [CustomTool.categories].
 * @property label Human-readable category name shown in the UI.
 */
data class ToolCategoryOption(
    val code: String,
    val label: String,
)

val DEFAULT_TOOL_CATEGORY_OPTIONS: List<ToolCategoryOption> =
    listOf(
        ToolCategoryOption("coins", "Coins"),
        ToolCategoryOption("stamps", "Stamps"),
        ToolCategoryOption("banknotes", "Banknotes"),
        ToolCategoryOption("comics", "Comics"),
        ToolCategoryOption("books", "Books"),
        ToolCategoryOption("trading_cards", "Trading Cards"),
        ToolCategoryOption("medals", "Medals"),
        ToolCategoryOption("postcards", "Postcards"),
    )

/**
 * UI state for the custom tools configuration panel.
 *
 * @property tools Active list of configured external tools.
 * @property availableBuiltInPlugins Available core plugins bundled in Compose resources.
 * @property availableCategories Categories available for scoping tools/plugins.
 * @property extractionMessage User feedback message after plugin extraction or restore.
 */
data class CustomToolsViewState(
    val tools: List<CustomTool> = emptyList(),
    val availableBuiltInPlugins: List<BuiltInPluginDefinition> = emptyList(),
    val availableCategories: List<ToolCategoryOption> = DEFAULT_TOOL_CATEGORY_OPTIONS,
    val extractionMessage: String? = null,
)

/**
 * User intents for adding, modifying, or removing external custom tools.
 */
sealed interface CustomToolsIntent {
    /** Intent to add a new custom tool. */
    data class AddTool(val tool: CustomTool) : CustomToolsIntent

    /** Intent to update an existing custom tool. */
    data class UpdateTool(val tool: CustomTool) : CustomToolsIntent

    /** Intent to remove a custom tool by identifier. */
    data class RemoveTool(val id: String) : CustomToolsIntent

    /** Intent to install a built-in plugin definition. */
    data class InstallBuiltInPlugin(val plugin: BuiltInPluginDefinition) : CustomToolsIntent

    /** Intent to extract bundled plugins, optionally overwriting existing files. */
    data class ExtractPlugins(val overwrite: Boolean = false) : CustomToolsIntent

    /** Intent to clear the current plugin extraction notification message. */
    data object ClearExtractionMessage : CustomToolsIntent
}

/**
 * Internal actions representing data updates for the custom tools panel.
 */
sealed interface CustomToolsAction {
    data class ToolsLoaded(val tools: List<CustomTool>) : CustomToolsAction
}

/**
 * ViewModel managing custom tool configurations and external tool launches.
 *
 * @param manager Domain manager handling custom tool persistence and execution.
 * @param bundledPluginsManager Optional manager for extracting and configuring built-in plugins.
 * @param processLauncher Optional launcher for executing standalone/preprocessor plugins.
 * @param fileSystemManager Optional filesystem manager for resolving default plugin directories.
 * @param settingsRepository Optional settings repository for configured plugin/import paths.
 * @param categoriesRepository Optional repository for loading category options in the tool editor.
 */
class CustomToolsViewModel(
    private val manager: CustomToolsManager,
    private val bundledPluginsManager: BundledPluginsManager? = null,
    private val processLauncher: PlatformProcessLauncher? = null,
    private val fileSystemManager: FileSystemManager? = null,
    private val settingsRepository: SettingsRepository? = null,
    private val categoriesRepository: CategoriesRepository? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(CustomToolsViewState())
    val state: StateFlow<CustomToolsViewState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            manager.tools.collect { tools ->
                _state.update { reduce(it, CustomToolsAction.ToolsLoaded(tools)) }
            }
        }

        categoriesRepository?.let { repo ->
            viewModelScope.launch {
                repo.getAllCategories().collect { dbCategories ->
                    val merged = LinkedHashMap<String, ToolCategoryOption>()
                    dbCategories.forEach { cat ->
                        val code =
                            cat.code?.trim()?.lowercase()?.removePrefix("cat_")
                                ?.takeIf { it.isNotBlank() }
                                ?: cat.id.removePrefix("cat_").lowercase()
                        if (code.isNotBlank()) {
                            merged[code] = ToolCategoryOption(code = code, label = cat.name.ifBlank { code })
                        }
                    }
                    DEFAULT_TOOL_CATEGORY_OPTIONS.forEach { opt ->
                        if (opt.code !in merged) {
                            merged[opt.code] = opt
                        }
                    }
                    _state.update { it.copy(availableCategories = merged.values.toList()) }
                }
            }
        }

        bundledPluginsManager?.let { bundled ->
            viewModelScope.launch {
                val available = bundled.getAvailablePlugins()
                _state.update { it.copy(availableBuiltInPlugins = available) }
                // Automatically ensure plugins are extracted to disk on launch if missing
                bundled.extractPlugins(overwrite = false)
            }
        }
    }

    /**
     * Dispatches user intents to add, modify, or delete custom tools.
     *
     * @param intent The [CustomToolsIntent] to perform.
     */
    fun processIntent(intent: CustomToolsIntent) {
        when (intent) {
            is CustomToolsIntent.AddTool -> manager.addTool(intent.tool)
            is CustomToolsIntent.UpdateTool -> manager.updateTool(intent.tool)
            is CustomToolsIntent.RemoveTool -> manager.removeTool(intent.id)
            is CustomToolsIntent.InstallBuiltInPlugin -> {
                val tool =
                    bundledPluginsManager?.createCustomTool(intent.plugin)
                        ?: CustomTool(
                            id = intent.plugin.id,
                            name = intent.plugin.name,
                            type = CustomToolType.LOCAL_PLUGIN,
                            path = intent.plugin.executable,
                            arguments = intent.plugin.arguments,
                            showInRowMenu = intent.plugin.showInRowMenu,
                            showInTableContext = intent.plugin.showInTableContext,
                            showInDetailContext = intent.plugin.showInDetailContext,
                            hook = intent.plugin.hook,
                            outputExtension = intent.plugin.outputExtension,
                            inputFields = intent.plugin.inputFields,
                            categories = intent.plugin.categories,
                        )
                manager.addTool(tool)
            }
            is CustomToolsIntent.ExtractPlugins -> {
                viewModelScope.launch {
                    val count = bundledPluginsManager?.extractPlugins(intent.overwrite) ?: 0
                    val msg =
                        if (intent.overwrite) {
                            "Restored $count plugin file(s) to factory defaults."
                        } else {
                            "Extracted $count missing plugin file(s) to plugins directory."
                        }
                    _state.update { it.copy(extractionMessage = msg) }
                }
            }
            is CustomToolsIntent.ClearExtractionMessage -> {
                _state.update { it.copy(extractionMessage = null) }
            }
        }
    }

    /** Returns true if [tool] can be launched directly from Settings > Tools. */
    fun isStandaloneRunnable(tool: CustomTool): Boolean {
        if (tool.type != CustomToolType.LOCAL_PLUGIN) return false
        if (tool.isStandaloneRunnable) return true
        return resolveEffectivePluginInputFields(tool, _state.value.availableBuiltInPlugins).isNotEmpty()
    }

    /** Returns the configured description for [tool] if it matches a bundled plugin definition. */
    fun descriptionForTool(tool: CustomTool): String? = _state.value.availableBuiltInPlugins.firstOrNull { it.id == tool.id }?.description

    /**
     * Resolves declarative [PluginInputField] metadata for [tool] from the tool configuration,
     * bundled plugin manifest, or by probing `--describe` for user-authored plugins.
     */
    suspend fun resolveInputFields(tool: CustomTool): List<PluginInputField> {
        val staticFields = resolveEffectivePluginInputFields(tool, _state.value.availableBuiltInPlugins)
        if (staticFields.isNotEmpty()) return staticFields
        return probePluginInputFields(
            tool = tool,
            processLauncher = processLauncher,
            fileSystemManager = fileSystemManager,
            bundledPluginsManager = bundledPluginsManager,
            settingsRepository = settingsRepository,
            tokenizeCommandLine = ::tokenizeCommandLine,
        )
    }

    /** Executes a standalone or preprocessor [tool] via JSON stdin/stdout IPC. */
    suspend fun runStandalonePlugin(
        tool: CustomTool,
        fields: List<PluginInputField>,
        inputValues: Map<String, String>,
        rawJsonOverride: String? = null,
    ): StandalonePluginRunResult =
        executeStandalonePlugin(
            tool = tool,
            fields = fields,
            inputValues = inputValues,
            rawJsonOverride = rawJsonOverride,
            processLauncher = processLauncher,
            fileSystemManager = fileSystemManager,
            bundledPluginsManager = bundledPluginsManager,
            settingsRepository = settingsRepository,
            tokenizeCommandLine = ::tokenizeCommandLine,
        )

    private fun reduce(
        state: CustomToolsViewState,
        action: CustomToolsAction,
    ): CustomToolsViewState {
        return when (action) {
            is CustomToolsAction.ToolsLoaded -> state.copy(tools = action.tools)
        }
    }
}
