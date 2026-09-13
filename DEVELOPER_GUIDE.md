# Omnix Developer & Architecture Guide

This document outlines the architectural patterns, technologies, and structural philosophies used to build and maintain the Omnix codebase. Whether you are fixing a bug or adding a new feature, adhering to these guidelines ensures the project remains scalable, maintainable, and robust.

---

## 1. Core Technologies

Omnix is a modern, cross-platform application built using the latest Kotlin ecosystem technologies:

* **Kotlin Multiplatform (KMP):** The core business logic, database, and view models are shared entirely across Android, iOS, and Desktop (JVM) targets.
* **Compose Multiplatform:** The UI layer is written entirely in Jetpack Compose and shared natively across all platforms.
* **SQLDelight:** Used for type-safe database access and schema generation from raw SQL (`.sq`) files.
* **Koin:** A lightweight dependency injection framework used to wire Repositories and ViewModels.
* **Coroutines & Flow:** Asynchronous operations and reactive state management (`StateFlow`, `SharedFlow`).
* **Pebble/Jinja:** The underlying template engine used to dynamically generate `.txt` files for the AlbumEasy PDF builder.

---

## 2. Clean Architecture & Modularization

Omnix strictly adheres to **Clean Architecture** principles. The `shared/src/` directory is modularized by **Feature** (e.g., `catalog`, `inventory`, `referencedata`, `reports`), and each feature is further divided into strict architectural layers:

### The Layers (Dependency Rule)

Dependencies always point *inward*. The UI knows about the Presentation layer, the Presentation layer knows about the Domain layer, and the Domain layer defines the rules the Data layer must follow.

1. **`data` (Data Layer):**
   
   * Contains concrete Repository implementations (e.g., `ReferenceItemsRepositoryImpl`, `InventoryRepositoryImpl`, `CategoriesRepositoryImpl`).
   * Responsible for fetching, mapping, and persisting data to/from the SQLDelight `Queries` and database views.
   * *Rule:* Never expose SQLDelight generated models directly to the presentation layer. Map them to Domain Models first.

2. **`domain` (Domain Layer):**
   
   * Contains Business Models (e.g., `ReferenceItemModel`, `CategoryModel`, `InventoryItemModel`).
   * Contains **Domain Repository Interfaces** (e.g., `ReferenceItemsRepository`, `InventoryRepository`, `CategoriesRepository`), completely isolating domain logic from database and persistence details.
   * Contains **Use Cases and Engines** (e.g., `ItemDetailsNavigationUseCase`, `LoadItemVariantsUseCase`, `CategorySchemaUseCases`, `GeneratePagePdfUseCase`, `AlbumAutoLayoutEngine`).
   * *Rule:* This layer must have zero dependencies on the UI, database frameworks (SQLDelight), or platform-specific libraries.

3. **`presentation` (Presentation / ViewModel Layer):**
   
   * Contains ViewModels (e.g., `CatalogViewModel`, `ItemDetailsViewModel`, `SchemaEditorViewModel`).
   * Injects Domain Repository interfaces and Use Cases via constructor injection (managed by Koin).
   * Responsible for hoisting state using `MutableStateFlow` and handling user intents.
   * *Rule:* ViewModels should never hold references to UI components or Composables, and should delegate complex domain workflows and transformations to Use Cases.

4. **`ui` (User Interface Layer):**
   
   * Contains all `@Composable` functions and Screens.
   * Observes the ViewModel's `StateFlow` via `.collectAsState()`.
   * *Rule:* UI components must **never** inject Repositories directly. Always use a ViewModel to bridge the Data and UI layers.

### Repository Interface Abstraction

All 11 repositories across the codebase expose pure Kotlin interfaces residing in their respective `domain.repository` packages:
1. `org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository`
2. `org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository`
3. `org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository`
4. `org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository`
5. `org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository`
6. `org.edranor.omnix.feature.referencedata.domain.repository.DataSourcesRepository`
7. `org.edranor.omnix.feature.referencedata.domain.repository.ConditionsRepository`
8. `org.edranor.omnix.feature.reports.domain.repository.AlbumRepository`
9. `org.edranor.omnix.domain.repository.SettingsRepository`
10. `org.edranor.omnix.domain.repository.DatabaseSettingsRepository`
11. `org.edranor.omnix.importer.CustomScriptRepository`

Concrete implementations live in `data` packages and are bound to their respective interfaces in Koin (`repositoryModule`).

### Domain Use Case Layer

To prevent ViewModels from becoming monolithic "God ViewModels", complex business orchestration and data mapping have been decomposed into dedicated domain Use Cases:
- **`ItemDetailsNavigationUseCase`**: Computes next/previous item navigation boundaries, item indices, and transitions across active datasets.
- **`LoadItemVariantsUseCase`**: Orchestrates variant lookups (major, minor, overprints) and manages variant group caching.
- **`CategorySchemaUseCases`**: Encapsulates schema validation, field discovery, dynamic derived field evaluation, and schema definition persistence.
- **`GeneratePagePdfUseCase`**: Manages the AlbumEasy PDF compilation pipeline, temporary script generation, and process execution.
- **`PageElementMountingUseCase` & `PageElementOperationsUseCase`**: Handles printable album element sequencing, inventory mounting/unmounting, and slot positioning.
- **`ExecuteToolUseCase` & `UpdateItemDetailsUseCase`**: Handles external tool execution and safe item detail mutations via `ToolUpdateHelper`.
- **`ItemDetailsAutocompleteUseCase`**: Resolves dictionary providers and query suggestions for countries, publishers, and denominations using `AutocompleteSource`.
- **`DeleteCatalogItemsUseCase`**: Orchestrates cascaded deletion of catalog reference items and associated inventory/album references.
- **`SearchUseCases`**: Evaluates query tokens, column aliases, and chip filtering logic.
- **`ExportUseCases` & `ImageManagementUseCases`**: Manages catalog snapshots (JSON/CSV) and item image blobs.
- **`BulkImageImportUseCase`**: High-throughput multi-threaded local image discovery, filename pattern parsing, and database synchronization.

---

## 3. State Management (MVI / MVVM)

Omnix uses a unidirectional data flow pattern.

* **State:** The ViewModel exposes a single source of truth via `StateFlow` properties.
* **Events:** The UI triggers events (e.g., `onSaveClicked`) by calling public functions on the ViewModel.
* **One-Time Actions:** For transient events (like showing a Snackbar or navigation), the ViewModel can expose a `SharedFlow` or a state variable representing an error message that the UI consumes and clears.

---

## 4. Dependency Injection (Koin)

We use Koin for DI. The dependency tree is split into modular definitions in `shared/src/commonMain/kotlin/org/edranor/omnix/di/AppModule.kt`:
- **`appModule`**: Registers UI Use Cases, Exporters, Engines, and all ViewModel factories across Android, iOS, and Desktop.
- **`repositoryModule`**: Registers all 11 repository implementations mapped strictly to their domain interfaces (e.g., `factory<ReferenceItemsRepository> { ... }`).

**Important Native (iOS) Consideration:**
When registering ViewModels in `AppModule.kt`, do not use the shorthand `factoryOf(::MyViewModel)`. Because of how Kotlin/Native handles type erasure and nullability, this will cause fatal `NoBeanDefFoundException` crashes on iOS if the ViewModel has nullable parameters.

* **Correct:** Use explicit lambdas with `getOrNull()` for nullable parameters and `get()` for non-nullable parameters.
  
  ```kotlin
  factory { MyViewModel(get(), getOrNull()) }
  ```

---

## 5. Platform-Specific Implementations (`expect` / `actual`)

While 95% of Omnix is shared code, occasionally we need to access platform-specific APIs (e.g., interacting with the File System to save images or launch external processes).

We use Kotlin's `expect` / `actual` mechanism for this:

1. Define the `expect` function or class in `commonMain` (e.g., `PlatformDirectories.kt`).
2. Provide the `actual` implementation in `androidMain`, `iosMain`, and `jvmMain` (Desktop).

---

## 6. Database Design Philosophy

The local database (`Collectibles.sq`) is the beating heart of Omnix. It uses a **Hybrid Document-Relational Model** to balance strict querying with extreme dynamic flexibility.

### Separation of Concerns

The database is strictly divided into logical domains:

* **Catalog (Reference Data):** `reference_item`, `category`, `country`. This is the global encyclopedia of items.
* **Inventory (User Data):** `inventory_item`, `location`. This tracks what the user physically owns, their purchase prices, and physical condition.
* **Presentation:** `printable_album`, `printable_page`. The visual representations used for PDF printing.

### Handling Dynamic Attributes

Because a Stamp has a "Watermark" but a Coin has a "Weight", we do not create thousands of sparse columns. Instead:

* Standard, searchable properties (Title, Year, Face Value) are standard SQLite columns.
* Highly variable, category-specific properties are serialized and stored in a single JSON `TEXT` blob (`details` in `reference_item`).
* SQLite's `json_extract()` is used when these dynamic fields need to be queried or indexed.

### Hybrid Settings Architecture

Omnix uses `com.russhwolf.settings` to intentionally split app settings:

* **Database Settings:** Saved to the `system_settings` table. Used for configurations that *must* travel with the user's data (like transformation rules and UI layouts).
* **Local Device Settings:** Saved to the host OS. Used for contextual states that should *not* be exported or backed up (like window bounds or the active database file path). These are stored natively:
  * **Windows:** Registry (`HKEY_CURRENT_USER\Software\JavaSoft\Prefs\omnix_settings`)
  * **macOS:** `~/Library/Preferences/com.apple.java.util.prefs.plist`
  * **Linux:** `~/.java/.userPrefs/omnix_settings/prefs.xml`

### Database Views in SQLDelight

To avoid expensive repeated joins, complex Kotlin-side projections, and N+1 query patterns, `Collectibles.sq` defines standard SQL views that project rich composite entities directly at the SQLite level:

1. **`reference_item_view`**: The master projection for catalog reference items. Joins `reference_item` with `category_schema`, `country`, `reference_item_publisher_code`, `publisher`, `reference_item_variant`, and `reference_item_image` (deriving `primary_image_path`). Eliminates separate queries for catalog codes, publisher names, and images.
2. **`inventory_item_location_view`**: Creates a single unified location stream by performing a `UNION ALL` between physical stock locations (`inventory_item_location_quantity`) and virtual album mounts (`page_element` joined through `printable_page`, `printable_album`, and `location`).
3. **`inventory_item_view`**: The primary inventory browsing projection. Joins `inventory_item` with `condition_grade`, `reference_item_view`, and aggregates all physical and album locations into a formatted `locations_string` via `GROUP_CONCAT`.
4. **`category_summary_view`**: Pre-aggregates total reference items, inventory items, owned counts (`status = 'OWNED'`), and wanted counts (`status = 'WANTED'`) grouped by category schema. Powers the high-performance reference data dashboard.
5. **`printable_page_element_view`**: Denormalizes album page elements by joining `page_element` with `reference_item_view`, `inventory_item`, and `condition_grade`, simplifying the Page Editor UI and AlbumEasy PDF generation.
6. **`country_summary_view`**: Computes total reference items, inventory counts, owned items, and wanted items grouped per country.
7. **`publisher_summary_view`**: Computes item counts and owned/wanted inventory statistics grouped per catalog publisher.
8. **`location_view`**: Performs hierarchical self-joins on `location` to resolve parent/grandparent relationships and generate a human-readable `full_path` string (e.g., `"Main Cabinet > Binder 1 > Page 3"`).
9. **`saved_dataset_view`**: Joins `saved_dataset` with `category_schema` to resolve human-readable category names and codes alongside dataset queries.

---

## 7. UI Best Practices & "God Files"

Because Jetpack Compose makes it incredibly easy to nest UI components, files can quickly balloon into 1000+ line "God Files" (e.g., combining a Screen, 4 Dialogs, and a BottomSheet into one file).

* **Rule:** If a component is a distinct structural piece—such as a `Dialog`, `BottomSheet`, or a highly complex `ListItem`—it **must** be extracted into its own `.kt` file within the same `ui` package.
* This improves readability, encourages reusability, and makes state hoisting much easier to track.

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

## 9. Modern Query Building & Search Infrastructure (`DynamicQueryBuilder`)

The catalog querying system provides type-safe, dynamic SQL generation without brittle string concatenation:

### Declarative Column Registry (`QueryColumnRegistry`)

Omnix replaces hardcoded `when` blocks with a centralized, declarative `QueryColumnRegistry`.
- Each `QueryColumnMapping` pairs an SQL column expression (or SQLite JSON extraction expression) with all recognized aliases (e.g., `country_name` maps to `["country", "country.name", "country_name", "country name"]`).
- `DynamicQueryBuilder` queries `QueryColumnRegistry.resolveColumn(token)` to resolve any user or UI filter token to its exact SQL expression.

### Strongly-Typed Domain Enums

Domain enums eliminate magic strings throughout search, routing, and autocompletion:
- **`VariantType`**: Replaces raw string literals (`"major"`, `"minor"`, `"overprint"`) with a typed enum (`VariantType.MAJOR`, `VariantType.MINOR`, `VariantType.OVERPRINT`), providing exhaustive `when` matching across variant queries and badge renderers.
- **`AutocompleteSource`**: Replaces hardcoded dictionary keys with a typed enum representing autocompletion data providers (`COUNTRY`, `PUBLISHER`, `DENOMINATION`, etc.).

---

## 10. Code Quality & CI/CD

Omnix enforces strict static analysis to maintain a pristine codebase.

* **Ktlint:** Enforces official Kotlin styling rules. Run `./gradlew ktlintFormat` to automatically fix spacing and style violations.
* **Detekt:** Analyzes the code for code smells and complexity. Run `./gradlew detekt`.

---

## 11. Layouts and Blueprints Architecture

Omnix allows users to dynamically configure their grid, list, card, and item details views by adjusting columns, fields, sections, and spacers. Layouts have a fine-grained scope: Catalog grids, Inventory grids, Catalog item details, and Inventory item details are completely separated and independently configured.

### The 3-Tier Fallback Hierarchy

The architecture uses a strict 3-tier fallback system to determine what layout configuration is applied to a category:

1. **Local DB Overrides (Tier 1):** The user's active session layout tweaks (e.g., column reordering, adding sections, hiding fields) are saved to the local SQLite database (`system_settings` table) via `LayoutSettingsManager`. **This takes absolute precedence.** Once a user modifies a layout in the app, their Local DB override is used forever for that category and scope.
2. **External Custom Blueprints (Tier 2):** If no local DB override exists (which happens when a **new category is created** or the user explicitly clicks "Reset to Blueprint"), `LayoutDefaultsManager` checks the external `~/Documents/Omnix/Blueprints/` folder for a user-provided `<category>_layouts.json` file.
3. **Compiled Factory Blueprints (Tier 3):** If no external JSON file is present in the Blueprints directory, the system safely falls back to compiled JSON blueprints defined in `SysCategoryDefaults.FACTORY_LAYOUT_BLUEPRINTS` (e.g. `STAMPS_LAYOUT_BLUEPRINTS`, `COINS_LAYOUT_BLUEPRINTS`, `BANKNOTES_LAYOUT_BLUEPRINTS`, and `GENERIC_LAYOUTS`).

*Note: Layout blueprints (Tiers 2 & 3) are ONLY invoked to seed the layout upon initial category creation or explicit reset. After that, any user tweaks are saved to Tier 1 and shadow the blueprints.*

### Smart Fallback Merging (`LayoutDefaultsManager`)

If an external `<category>_layouts.json` blueprint exists but is missing specific scopes (for example, it customizes `CATALOG_DETAILS` but omits `CATALOG_LIST_CARD`), `LayoutDefaultsManager` automatically performs a smart merge:
- It preserves the user's custom scopes.
- It backfills any missing or empty scopes directly from the compiled factory blueprints (`SysCategoryDefaults.FACTORY_LAYOUT_BLUEPRINTS`).
- If the blueprint's schema definition is missing or empty, it populates it with the matching category default schema (`STAMP_CATEGORY_SCHEMA_DEFAULT`, `COIN_CATEGORY_SCHEMA_DEFAULT`, `BANKNOTE_CATEGORY_SCHEMA_DEFAULT`, or `GENERIC_CATEGORY_SCHEMA_DEFAULT`).

### Default Schemas and Columns

The layout architecture relies on three primary files:

1. **`SysCategoryDefaults.kt` (`shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt`)**
   
   - **`BASE_CATEGORY_SCHEMA_DEFAULT` & `GENERIC_CATEGORY_SCHEMA_DEFAULT`**: Foundational schemas defining dynamic and common fields.
   - **`STAMP_CATEGORY_SCHEMA_DEFAULT`, `COIN_CATEGORY_SCHEMA_DEFAULT`, `BANKNOTE_CATEGORY_SCHEMA_DEFAULT`**: Rich, domain-tailored default schemas for popular collectible categories.
   - **`FACTORY_LAYOUT_BLUEPRINTS`**: Precompiled JSON layout blueprints providing default templates and properties for table, card, gallery, and detail views.

2. **`CoreSchemaManager.kt` (`shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/CoreSchemaManager.kt`)**
   
   - Defines `DEFAULT_SCHEMA`, outlining the strict static properties that every item must have (e.g., `image`, `title`, `country`, `issue_year`, `category`).

3. **`TableColumn.kt` (`shared/src/commonMain/kotlin/org/edranor/omnix/ui/components/table/TableColumn.kt`)**
   
   - Defines core column data structures (`CoreDetail`, `DynamicDetail`) bridging JSON schemas to the Compose UI framework.

### View-Driven Layout Elements

Visual elements (Spacers, Sections, Images) are purely view-related. They do NOT exist in the core Data Schema (`FieldDefinition`). Instead, they are defined in the `layoutElements` list within the View Settings (e.g., `DetailLayoutSettings`, `EditLayoutSettings`) managed by the View Layout Editors.

The `layoutElements` list uses structured `LayoutNode` objects (`SectionNode`, `SpacerNode`, `ImageNode`) or serialized directives:
* `__section:[Name]`: Creates a header section to group following items.
* `__spacer:[ID]`: Renders vertical whitespace.
* `__image:[ID]`: Renders an Image Gallery component.
* `fix_[id]`: References a built-in static column/field (e.g., `fix_title`).
* `dyn_[id]`: References a dynamic schema field (e.g., `dyn_color`).

---

## 12. Catalog & Item Card Layout Customization

The catalog card view (`ReferenceItemCard`) provides rich, responsive layout configuration via `CardLayoutSettings`:

- **Colon Alignment**: Card field labels are automatically normalized (trailing colons stripped and uniformly appended) and right-aligned (`TextAlign.End`) within a fixed-width label column. This produces a clean, perfectly straight vertical colon line across all card fields regardless of label text length.
- **Configurable Label Column Width**: Users can configure the width of the label column (`labelWidth` / `labelColumnWidth`, defaulting to 80dp). This allows expanding the label area for verbose schema attributes or shrinking it for compact, high-density browsing.
- **Body Column Spacing & Title Sizing**: Configurable body column spacing (`columnSpacing`), image spacing (`imageSpacing`), max height constraints, and title field counts allow tailoring cards to portrait stamps, square coins, or wide banknotes.
