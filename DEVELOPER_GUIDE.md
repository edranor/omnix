# Omnix Developer & Architecture Guide

This document outlines the architectural patterns, technologies, and structural philosophies used to build and maintain the Omnix codebase. Whether you are fixing a bug or adding a new feature, adhering to these guidelines ensures the project remains scalable, maintainable, and robust.

---

## 1. Core Technologies

Omnix is a modern, cross-platform application built using the latest Kotlin ecosystem technologies:

*   **Kotlin Multiplatform (KMP):** The core business logic, database, and view models are shared entirely across Android, iOS, and Desktop (JVM) targets.
*   **Compose Multiplatform:** The UI layer is written entirely in Jetpack Compose and shared natively across all platforms.
*   **SQLDelight:** Used for type-safe database access and schema generation from raw SQL (`.sq`) files.
*   **Koin:** A lightweight dependency injection framework used to wire Repositories and ViewModels.
*   **Coroutines & Flow:** Asynchronous operations and reactive state management (`StateFlow`, `SharedFlow`).
*   **Pebble/Jinja:** The underlying template engine used to dynamically generate `.txt` files for the AlbumEasy PDF builder.

---

## 2. Clean Architecture & Modularization

Omnix strictly adheres to **Clean Architecture** principles. The `shared/src/` directory is modularized by **Feature** (e.g., `catalog`, `inventory`, `referencedata`, `reports`), and each feature is further divided into strict architectural layers:

### The Layers (Dependency Rule)
Dependencies always point *inward*. The UI knows about the Presentation layer, the Presentation layer knows about the Domain layer, and the Domain layer defines the rules the Data layer must follow.

1.  **`data` (Data Layer):**
    *   Contains Repositories (e.g., `SettingsRepository`, `CategoriesRepository`).
    *   Responsible for fetching, mapping, and saving data to/from the SQLDelight `Queries` classes.
    *   *Rule:* Never expose SQLDelight generated models directly to the presentation layer. Map them to Domain Models first.

2.  **`domain` (Domain Layer):**
    *   Contains Business Models (e.g., `ReferenceItemModel`, `CategoryModel`).
    *   Contains Use Cases and Engines (e.g., `AlbumAutoLayoutEngine`, `FractionalMath`).
    *   *Rule:* This layer must have zero dependencies on the UI, database frameworks, or platform-specific libraries.

3.  **`presentation` (Presentation / ViewModel Layer):**
    *   Contains ViewModels (e.g., `CatalogViewModel`, `SchemaEditorViewModel`).
    *   Injects Repositories via constructor injection (managed by Koin).
    *   Responsible for hoisting state using `MutableStateFlow` and handling user intents.
    *   *Rule:* ViewModels should never hold references to UI components or Composables.

4.  **`ui` (User Interface Layer):**
    *   Contains all `@Composable` functions and Screens.
    *   Observes the ViewModel's `StateFlow` via `.collectAsState()`.
    *   *Rule:* UI components must **never** inject Repositories directly. Always use a ViewModel to bridge the Data and UI layers.

---

## 3. State Management (MVI / MVVM)

Omnix uses a unidirectional data flow pattern.

*   **State:** The ViewModel exposes a single source of truth via `StateFlow` properties.
*   **Events:** The UI triggers events (e.g., `onSaveClicked`) by calling public functions on the ViewModel.
*   **One-Time Actions:** For transient events (like showing a Snackbar or navigation), the ViewModel can expose a `SharedFlow` or a state variable representing an error message that the UI consumes and clears.

---

## 4. Dependency Injection (Koin)

We use Koin for DI. The dependency tree is configured in `shared/src/commonMain/kotlin/org/edranor/omnix/di/AppModule.kt`.

**Important Native (iOS) Consideration:**
When registering ViewModels in `AppModule.kt`, do not use the shorthand `factoryOf(::MyViewModel)`. Because of how Kotlin/Native handles type erasure and nullability, this will cause fatal `NoBeanDefFoundException` crashes on iOS if the ViewModel has nullable parameters.
*   **Correct:** Use explicit lambdas with `getOrNull()` for nullable parameters and `get()` for non-nullable parameters.
    ```kotlin
    factory { MyViewModel(get(), getOrNull()) }
    ```

---

## 5. Platform-Specific Implementations (`expect` / `actual`)

While 95% of Omnix is shared code, occasionally we need to access platform-specific APIs (e.g., interacting with the File System to save images or launch external processes).

We use Kotlin's `expect` / `actual` mechanism for this:
1.  Define the `expect` function or class in `commonMain` (e.g., `PlatformDirectories.kt`).
2.  Provide the `actual` implementation in `androidMain`, `iosMain`, and `jvmMain` (Desktop).

---

## 6. Database Design Philosophy

The local database (`Collectibles.sq`) is the beating heart of Omnix. It uses a **Hybrid Document-Relational Model** to balance strict querying with extreme dynamic flexibility.

### Separation of Concerns
The database is strictly divided into logical domains:
*   **Catalog (Reference Data):** `reference_item`, `category`, `country`. This is the global encyclopedia of items.
*   **Inventory (User Data):** `inventory_item`, `location`. This tracks what the user physically owns, their purchase prices, and physical condition.
*   **Presentation:** `printable_album`, `printable_page`. The visual representations used for PDF printing.

### Handling Dynamic Attributes
Because a Stamp has a "Watermark" but a Coin has a "Weight", we do not create thousands of sparse columns. Instead:
*   Standard, searchable properties (Title, Year, Face Value) are standard SQLite columns.
*   Highly variable, category-specific properties are serialized and stored in a single JSON `TEXT` blob (`details` in `reference_item`).
*   SQLite's `json_extract()` is used when these dynamic fields need to be queried or indexed.

### Hybrid Settings Architecture
Omnix uses `com.russhwolf.settings` to intentionally split app settings:
*   **Database Settings:** Saved to the `system_settings` table. Used for configurations that *must* travel with the user's data (like transformation rules and UI layouts).
*   **Local Device Settings:** Saved to the host OS. Used for contextual states that should *not* be exported or backed up (like window bounds or the active database file path). These are stored natively:
    *   **Windows:** Registry (`HKEY_CURRENT_USER\Software\JavaSoft\Prefs\omnix_settings`)
    *   **macOS:** `~/Library/Preferences/com.apple.java.util.prefs.plist`
    *   **Linux:** `~/.java/.userPrefs/omnix_settings/prefs.xml`

---

## 7. UI Best Practices & "God Files"

Because Jetpack Compose makes it incredibly easy to nest UI components, files can quickly balloon into 1000+ line "God Files" (e.g., combining a Screen, 4 Dialogs, and a BottomSheet into one file).

*   **Rule:** If a component is a distinct structural piece—such as a `Dialog`, `BottomSheet`, or a highly complex `ListItem`—it **must** be extracted into its own `.kt` file within the same `ui` package.
*   This improves readability, encourages reusability, and makes state hoisting much easier to track.

---

## 8. External Tools & Plugin API Architecture

Omnix supports an extensible plugin architecture using a language-agnostic **Two-Way JSON Stdio Pipeline**. This design explicitly keeps heavy, specialized operations (like OpenCV image processing, ML grading, or web scraping) out of the Kotlin core, delegating them to independent scripts (e.g., Python, Rust, Node.js).

### The Pipeline Flow

1. **Invocation**: When a user selects a `LOCAL_PLUGIN` from the Omnix UI, `ExternalToolsLauncher` (implemented via `ProcessBuilder` on the JVM) spawns the target executable as a background subprocess.
2. **Standard Input (Stdin)**: Omnix immediately serializes the active `ReferenceItemModel` into a JSON string and pipes it directly into the plugin's Standard Input stream.
3. **Processing**: The external plugin parses the JSON, performs its specialized logic, and constructs a response.
4. **Standard Output (Stdout)**: The plugin must emit a JSON object matching the `PluginResponse` schema to its Standard Output stream.
5. **Consumption**: Omnix reads the Stdout stream, decodes the JSON payload, and dispatches the requested actions (e.g., updating the item in the local SQLite database).

*Note: On mobile targets (`iosMain`, `androidMain`), `LOCAL_APP` and `LOCAL_PLUGIN` commands gracefully return null due to native OS subprocess sandboxing restrictions. `WEB_URL` tools remain fully supported via URL Intents.*

### Plugin Input Schema
Omnix passes the full `ReferenceItemModel` via `stdin`.
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "title": "Penny Black",
  "catalogCode": "SG2",
  "categoryId": "stamps",
  "countryId": "gb",
  "details": {
    "color": "Black",
    "perforation": "14"
  }
}
```

### Plugin Output Schema (`PluginResponse`)
The plugin must output valid JSON matching this structure:
```json
{
  "action": "UPDATE_ITEM",
  "updates": {
    "reference_item.details.color": "Intense Black",
    "catalogCode": "SG3"
  },
  "message": "Successfully identified via OpenCV"
}
```

### Example Plugin (Python)

```python
#!/usr/bin/env python3
import sys
import json

def process_item():
    # 1. Read the ReferenceItemModel JSON from Omnix via Stdin
    input_data = sys.stdin.read()
    item = json.loads(input_data)
    
    # 2. Perform specialized logic (e.g. OpenCV image matching)
    detected_color = "Intense Black" # Mock result
    
    # 3. Construct the PluginResponse
    response = {
        "action": "UPDATE_ITEM",
        "updates": {
            "reference_item.details.color": detected_color
        }
    }
    
    # 4. Write back to Omnix via Stdout
    print(json.dumps(response))
    sys.exit(0)

if __name__ == "__main__":
    process_item()
```



## 9. Code Quality & CI/CD

Omnix enforces strict static analysis to maintain a pristine codebase.

*   **Ktlint:** Enforces official Kotlin styling rules. Run `./gradlew ktlintFormat` to automatically fix spacing and style violations.
*   **Detekt:** Analyzes the code for code smells and complexity. Run `./gradlew detekt`.

## 10. Layouts and Blueprints Architecture

Omnix allows users to dynamically configure their grid, list, card, and item details views by adjusting columns, fields, sections, and spacers. Layouts have a fine-grained scope: Catalog grids, Inventory grids, Catalog item details, and Inventory item details are completely separated and independently configured.

### The 3-Tier Fallback Hierarchy
The architecture uses a strict 3-tier fallback system to determine what layout configuration is applied to a category:

1.  **Local DB Overrides (Tier 1):** The user's active session layout tweaks (e.g., column reordering, adding sections, hiding fields) are saved to the local SQLite database (`system_settings` table) via `LayoutSettingsManager`. **This takes absolute precedence.** Once a user modifies a layout in the app, their Local DB override is used forever for that category and scope.
2.  **External Custom Blueprints (Tier 2):** If no local DB override exists (which only happens when a **new category is created** or the user explicitly clicks "Reset to Blueprint"), `LayoutDefaultsManager` checks the external `~/Documents/Omnix/Blueprints/` folder for a user-provided `<category>_layouts.json` file.
3.  **Compiled Fallbacks (Tier 3):** If no external JSON file is present in the Blueprints directory, it safely falls back to a baked-in compiled mapping found in `SysCategoryDefaults.kt` (`SysCategoryDefaults.FALLBACKS`).

*Note: Layout blueprints (Tiers 2 & 3) are ONLY invoked to seed the layout upon initial category creation. After that, any user tweaks are saved to Tier 1 and will shadow the blueprints.*

### Default Schemas and Columns
The fallback architecture relies on three primary files to construct the fallback schemas and column fields when the application initializes or resets:

1. **`SysCategoryDefaults.kt` (`shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt`)**
   - **`BASE_SCHEMA`**: The massive JSON blueprint defining every single dynamic field available in the app (e.g., `Face Value`, `Ord Sg`, `Colnect IDs`). This is primarily injected into well-known built-in categories (like coins or stamps) that require hyper-specific domain fields.
   - **`GENERIC_SCHEMA`**: A highly stripped-down version of `BASE_SCHEMA` that only includes universally common fields (like `Description`, `Width`, `Height`, `Tags`). This schema is automatically injected as a fallback when a user creates a brand new, completely unknown custom category, keeping the category schema editor clean from domain-bleed.
   - **`FALLBACKS`**: The hardcoded JSON layouts for specific categories (e.g., `coins`). This dictates which columns should appear by default in the Table and Card views when a user clicks "Reset to Blueprint".

2. **`CoreSchemaManager.kt` (`shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/CoreSchemaManager.kt`)**
   - Defines the `DEFAULT_SCHEMA`, which outlines the strict static properties that every item absolutely must have to exist (e.g., `image`, `title`, `country`, `issue_year`, `category`).

3. **`TableColumn.kt` (`shared/src/commonMain/kotlin/org/edranor/omnix/ui/components/table/TableColumn.kt`)**
   - Defines the core data structures (`CoreDetail`, `DynamicDetail`) that bridge the JSON schemas to the UI framework. It also holds the `defaultColumns` list which acts as the ultimate failsafe column collection if blue-print auto-discovery mechanisms fail.

### View-Driven Layout Elements
Visual elements (Spacers, Sections, Images) are purely view-related. They do NOT exist in the core Data Schema (`FieldDefinition`). Instead, they are defined in the `layoutElements` list within the View Settings (e.g., `DetailLayoutSettings`, `EditLayoutSettings`) managed by the View Layout Editors.

The `layoutElements` list is a strict sequence of string directives that dictate the UI structure from top to bottom. Supported element prefixes:
*   `__section:[Name]`: Creates a header section to group following items.
*   `__spacer:[ID]`: Renders vertical whitespace.
*   `__image:[ID]`: Renders an Image Gallery component.
*   `fix_[id]`: References a built-in static column/field (e.g., `fix_title`).
*   `dyn_[id]`: References a dynamic schema field (e.g., `dyn_color`).

## 11. Custom Python Utilities

Omnix includes developer tools located in the `tools/` directory.

### bake_layouts.py
This tool converts user-created JSON blueprints (from `~/Documents/Omnix/Blueprints/`) into compiled Kotlin fallback code inside `SysCategoryDefaults.kt`.

**When to use it:** 
If you (the developer) perfect a layout using the app's drag-and-drop layout editors and want it to become the factory default (Tier 3) for all new installations or resets, you should:
1. Use the app to arrange your ideal layout.
2. Export the layout to `~/Documents/Omnix/Blueprints/` via the UI.
3. Run `python3 tools/bake_layouts.py` from the project root.

**How it works:** 
It scans the Blueprints directory, parses every `*_layouts.json` file, safely escapes the JSON strings, and injects them into the `SysCategoryDefaults.FALLBACKS` map in the `shared/src/commonMain` Kotlin source code. Upon the next compilation, the app will carry these defaults baked-in.
