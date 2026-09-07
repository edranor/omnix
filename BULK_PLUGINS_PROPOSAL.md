# Implementation Plan

## Bulk Execution for Plugins

### Goal Description
Currently, custom plugins (`CustomToolType.LOCAL_PLUGIN`) receive a single `ReferenceItemModel` serialized as a JSON object via standard input (`stdin`). The goal is to extend this system to support passing an array of items, which opens the door for bulk processing—such as batch exporting, bulk data lookups, or applying mass edits across multiple selected catalog items.

## User Review Required
> [!CAUTION]
> **Returning Updates:** Currently, plugins can return a JSON `PluginResponse` with an `updates` map to edit the item. If a plugin receives an array of 50 items and wants to modify 10 of them, a single `updates` map is no longer sufficient. We will need to extend `PluginResponse` to include a new field (e.g., `bulkUpdates: Map<String, Map<String, String>>`) where the key is the `itemId` and the value is the map of fields to update.

## Open Questions
> [!IMPORTANT]
> 1. **URL & App Tools:** `CustomToolType.WEB_URL` and `LOCAL_APP` rely on string substitution (e.g., substituting `{reference_item.title}` into a URL). If a user selects 10 items and clicks a Web URL tool, should we launch 10 separate browser tabs (looping through the items), or should bulk execution *only* be supported for `LOCAL_PLUGIN` types?
> 2. **UI Integration:** Are you planning to add these tools to a bulk-action context menu in the main catalog gallery/grid view when multiple items are selected?

---

## Proposed Changes

### `core/domain/tools` (Domain Models)
We need to update the `PluginResponse` data class to handle bulk updates, while maintaining backward compatibility for single-item plugins.
#### [MODIFY] `CustomTool.kt`
```kotlin
@Serializable
data class PluginResponse(
    val success: Boolean? = null,
    val action: String? = null,
    val updates: Map<String, String>? = null,
    // NEW: Allows updating multiple items at once. Key is item.id, Value is map of changes
    val bulkUpdates: Map<String, Map<String, String>>? = null, 
    val displayMessage: String? = null,
    val errorMessage: String? = null,
)
```

### `feature/catalog/domain` (Execution Logic)
We will add a new `executeBulk` method to `ToolExecutor`. For `LOCAL_PLUGIN`s, it will serialize the `List<ReferenceItemModel>` to a JSON array. For `WEB_URL`/`LOCAL_APP`, it will either iterate or ignore based on the answer to Open Question #1.
#### [MODIFY] `ToolExecutor.kt`
```kotlin
    suspend fun executeBulk(
        tool: CustomTool,
        items: List<ReferenceItemModel>,
    ): PluginResponse? {
        val isWebUrl = tool.type == CustomToolType.WEB_URL
        
        return withContext(Dispatchers.Default) {
            when (tool.type) {
                CustomToolType.LOCAL_PLUGIN -> {
                    // Send JSON array of items instead of a single object
                    val argsList = parseArguments(tool.arguments) // Can't substitute item properties for bulk
                    val inputJson = json.encodeToString(items)
                    val outputJson = launcher.executePlugin(tool.path, argsList, inputJson)

                    // ... same response parsing as `execute()`
                }
                else -> {
                    // Pending answer to Open Question 1 (e.g., loop over items and call execute(tool, item) for each)
                    null
                }
            }
        }
    }
```

### `feature/catalog/presentation` (ViewModels)
We will add a method in the `CatalogViewModel` to handle triggering a tool for a set of selected items, process the new `bulkUpdates` response, and persist those changes to the repository.
#### [MODIFY] `CatalogViewModel.kt`
```kotlin
    fun executeToolOnMultiple(
        tool: CustomTool,
        items: List<ReferenceItemModel>,
    ) {
        viewModelScope.launch {
            val response = toolExecutor?.executeBulk(tool, items)
            if (response != null) {
                if (response.errorMessage != null) {
                    _uiEvents.emit("Error: ${response.errorMessage}")
                }
                
                // Handle bulk updates
                if (response.action == "UPDATE_ITEMS" && response.bulkUpdates != null) {
                    response.bulkUpdates.forEach { (itemId, updates) ->
                        // Apply updates to the database via repository
                    }
                    _uiEvents.emit("Updated ${response.bulkUpdates.size} items")
                }
            }
        }
    }
```

---

## Verification Plan

### Automated Tests
Run common module tests to ensure serialization works for lists.
`./gradlew :shared:test`

### Manual Verification
1. Create a dummy Python/Bash plugin that reads a JSON array from `stdin`.
2. Configure the plugin to output a `PluginResponse` with `bulkUpdates` modifying the titles of two distinct items.
3. Select multiple items in the UI, trigger the tool, and verify both items are successfully updated in the UI and database.
