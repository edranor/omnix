# Omnix Developer & Architecture Guide

This document outlines the architectural patterns, technologies, and structural philosophies used to build and maintain the Omnix codebase. Whether you are fixing a bug or adding a new feature, adhering to these guidelines ensures the project remains scalable, maintainable, and robust.

---

## Table of Contents

1. [Core Technologies](#1-core-technologies)
2. [Clean Architecture & Modularization](#2-clean-architecture--modularization)
   - [The Layers (Dependency Rule)](#the-layers-dependency-rule)
   - [Repository Interface Abstraction](#repository-interface-abstraction)
   - [Domain Use Case Layer](#domain-use-case-layer)
3. [State Management (MVI / MVVM)](#3-state-management-mvi--mvvm)
4. [Dependency Injection (Koin)](#4-dependency-injection-koin)
5. [Platform-Specific Implementations (`expect` / `actual`)](#5-platform-specific-implementations-expect--actual)
6. [Database Design Philosophy](#6-database-design-philosophy)
   - [Separation of Concerns](#separation-of-concerns)
   - [Handling Dynamic Attributes](#handling-dynamic-attributes)
   - [Hybrid Settings Architecture](#hybrid-settings-architecture)
   - [Database Views in SQLDelight](#database-views-in-sqldelight)
   - [Schema Initialization & Startup Reconciliation (`DatabaseMigrationManager`)](#schema-initialization--startup-reconciliation-databasemigrationmanager)
6a. [Reference Data Seeding & Import Overrides](#6a-reference-data-seeding--import-overrides)
6b. [Per-Category Inventory Schemas](#6b-per-category-inventory-schemas)
   - [Inventory Dynamic Querying](#inventory-dynamic-querying)
   - [Catalog & Inventory Bulk Operations Architecture](#catalog--inventory-bulk-operations-architecture)
6c. [Add to Page Set Flow](#6c-add-to-page-set-flow)
6d. [Gallery Caption Fields](#6d-gallery-caption-fields)
6e. [Dual-Layer Image Architecture & Gallery System](#6e-dual-layer-image-architecture--gallery-system)
   - [Schema & Data Models](#schema--data-models)
   - [Unified Presentation Layer (`ImagesTab.kt`)](#unified-presentation-layer-imagestabkt)
   - [Specimen-to-Standard Comparison (`InventoryAllocationDialog`)](#specimen-to-standard-comparison-inventoryallocationdialog)
   - [Copy List Thumbnail Previews (`InventoryTab.kt`)](#copy-list-thumbnail-previews-inventorytabkt)
6f. [Collector Lifecycle & Financial Tracking Engine](#6f-collector-lifecycle--financial-tracking-engine)
   - [Lifecycle Statuses (`InventoryStatus`)](#lifecycle-statuses-inventorystatus)
   - [Inventory Lots & Cost Allocation (`inventory_lot`)](#inventory-lots--cost-allocation-inventory_lot)
   - [Data Layer & Relational Financial Fields](#data-layer--relational-financial-fields)
   - [Realized & Unrealized Calculations](#realized--unrealized-calculations)
   - [Storage Location Validation Logic](#storage-location-validation-logic)
6g. [QuickJS Embedded Importer & OCF Architecture](#6g-quickjs-embedded-importer--ocf-architecture)
   - [Component Structure](#component-structure)
   - [The JavaScript Importer Contract](#the-javascript-importer-contract)
   - [Critical Synchronization Requirement](#critical-synchronization-requirement)
   - [Concurrency & Lifecycle](#concurrency--lifecycle)
   - [Reference Data Setup for Colnect Imports](#reference-data-setup-for-colnect-imports)
   - [Pre-Decimal Currency Converter Plugin (`pre_decimal_converter.py`)](#pre-decimal-currency-converter-plugin-pre_decimal_converterpy)
   - [Export Redaction & Privacy Pipeline (`ExportItemSanitizer`)](#export-redaction--privacy-pipeline-exportitemsanitizer)
6h. [EZEntry Rapid Intake Subsystem (`ezentry`)](#6h-ezentry-rapid-intake-subsystem-ezentry)
6i. [Four-App Omnix Commerce Ecosystem & Storefront Selling (`feature/storefront`)](#6i-four-app-omnix-commerce-ecosystem--storefront-selling-featurestorefront)
7. [UI Best Practices & "God Files"](#7-ui-best-practices--god-files)
8. [External Tools & Decoupled Tool Interfaces](#8-external-tools--decoupled-tool-interfaces)
   - [Interface Segregation (`FileSystemManager`, `PlatformProcessLauncher`, `TemplateManager`)](#interface-segregation-filesystemmanager-platformprocesslauncher-templatemanager)
   - [The Pipeline Flow](#the-pipeline-flow)
   - [Plugin Input Schema](#plugin-input-schema)
   - [Plugin Output Schema (`PluginResponse`)](#plugin-output-schema-pluginresponse)
   - [Example Plugin (Python)](#example-plugin-python)
   - [Subprocess Lifecycle & ProcessRegistry](#subprocess-lifecycle--processregistry)
   - [Multi-Process SQLite Concurrency](#multi-process-sqlite-concurrency)
   - [Event-Driven Plugin Hooks (`OmnixEventBus` & `PluginHookCoordinator`)](#event-driven-plugin-hooks-omnixeventbus--pluginhookcoordinator)
     - [Generated Domain Lifecycle Events (`OmnixEvent`)](#generated-domain-lifecycle-events-omnixevent)
     - [Event Chaining & Automation Examples](#event-chaining--automation-examples)
9. [Modern Query Building & Search Infrastructure (`DynamicQueryBuilder`)](#9-modern-query-building--search-infrastructure-dynamicquerybuilder)
   - [Declarative Column Registry (`QueryColumnRegistry`)](#declarative-column-registry-querycolumnregistry)
   - [Query Parsing & Dynamic SQL Generation](#query-parsing--dynamic-sql-generation)
   - [Ad-Hoc Exclusions & Search Builder Integration](#ad-hoc-exclusions--search-builder-integration)
   - [Strongly-Typed Domain Enums](#strongly-typed-domain-enums)
10. [Code Quality, Testing & CI/CD](#10-code-quality-testing--cicd)
11. [Layouts and Blueprints Architecture](#11-layouts-and-blueprints-architecture)
    - [The 3-Tier Fallback Hierarchy](#the-3-tier-fallback-hierarchy)
    - [Smart Fallback Merging (`LayoutDefaultsManager`)](#smart-fallback-merging-layoutdefaultsmanager)
    - [Default Schemas and Columns](#default-schemas-and-columns)
    - [View-Driven Layout Elements](#view-driven-layout-elements)
12. [Catalog & Item Card Layout Customization](#12-catalog--item-card-layout-customization)
13. [Templated Reporting Engine & Static Website Creator (`feature/reports`)](#13-templated-reporting-engine--static-website-creator-featurereports)
    - [Domain Models (`ReportModels.kt`)](#domain-models-reportmodelskt)
    - [Pre-Seeded Built-In Templates (`BuiltInReports.kt`)](#pre-seeded-built-in-templates-builtinreportskt)
    - [Starter Boilerplates (`StarterReportTemplates.kt`)](#starter-boilerplates-starterreporttemplateskt)
    - [Domain Use Case (`GenerateReportUseCase.kt`)](#domain-use-case-generatereportusecasekt)
    - [Presentation & UI Layer](#presentation--ui-layer)
14. [Visual Image Indexing & Similarity Search Engine](#14-visual-image-indexing--similarity-search-engine)
    - [Architecture & Processing Pipeline](#architecture--processing-pipeline)
    - [Feature Extraction & Representation](#feature-extraction--representation)
    - [Indexing Performance & Concurrency](#indexing-performance--concurrency)
    - [Search Candidate Pruning & Similarity Scoring](#search-candidate-pruning--similarity-scoring)
    - [Spatial Consistency & Geometric Verification](#spatial-consistency--geometric-verification)
    - [Adaptive Background & Margin Segmentation](#adaptive-background--margin-segmentation)
15. [Embedded Local API Server & Mobile Camera Bridge](#15-embedded-local-api-server--mobile-camera-bridge)
    - [Architecture & Components](#architecture--components)
    - [REST API Endpoints](#rest-api-endpoints)
15b. [Peer-to-Peer Mobile Sync Engine (`feature/sync`) & Companion Dual-Shell (`companion`)](#15b-peer-to-peer-mobile-sync-engine-featuresync--companion-dual-shell-companion)
    - [Architectural Components & Endpoints](#1-architectural-components)
    - [Companion 4-Tab Shell vs. In-App Companion Mode](#companion-4-tab-shell-vs-in-app-companion-mode)
16. [Build & Packaging Prerequisites](#16-build--packaging-prerequisites)
    - [Java Development Kit (JDK 21)](#java-development-kit-jdk-21)
    - [Ubuntu / Debian](#ubuntu--debian)
    - [Fedora / RHEL / CentOS / Rocky Linux](#fedora--rhel--centos--rocky-linux)
    - [macOS](#macos)
    - [Windows](#windows)
    - [Packaging Commands Reference](#packaging-commands-reference)

---

## 1. Core Technologies

Omnix is a modern, cross-platform application built using the latest Kotlin ecosystem technologies:

* **Kotlin Multiplatform (KMP):** The core business logic, database, and view models are shared entirely across Android, iOS, and Desktop (JVM) targets.
* **Compose Multiplatform:** The UI layer is written entirely in Jetpack Compose and shared natively across all platforms.
* **SQLDelight:** Used for type-safe database access and schema generation from raw SQL (`.sq`) files.
* **Koin:** A lightweight dependency injection framework used to wire Repositories and ViewModels.
* **Coroutines & Flow:** Asynchronous operations and reactive state management (`StateFlow`, `SharedFlow`).
* **Omnix DSL (ODSL):** The multiplatform report and album domain-specific language engine used for multi-target reporting, album generation, and web publishing.
* **Apache PDFBox & Omnix Page DSL:** In-process vector PDF generation engine for album pages (Apache PDFBox 3.0 on JVM/Desktop), coupled with the typed Omnix Album AST and bidirectional AlbumEasy emitter.

---

## 2. Clean Architecture & Modularization

Omnix strictly adheres to **Clean Architecture** principles and enforces a compile-time boundary between the headless warehouse engine and the Compose Multiplatform GUI across two KMP library modules:

- **`:omnix-core` (Headless Core — Zero Compose Dependencies):** Owns SQLDelight (`OmnixDatabase` `.sq` schemas and `DatabaseMigrationManager`), the `WarehouseEngine` service port (`LocalWarehouseEngine`), all 26 repository interfaces + SQLDelight implementations, pure domain models, query parsers, importers/exporters, `BundledResources`, and `BlobMemoryCache`.
- **`:shared` (Compose UI & Presentation):** Depends on `:omnix-core` (`api(project(":omnix-core"))`) and owns Compose UI screens, ViewModels, Koin DI wiring (`AppModule.kt`), `ImageMemoryCache` / `ImageBitmapUtils`, `ComposeBundledResources`, and platform UI bridges. UI screens must never inject `OmnixDatabase` directly.

Within `:omnix-core` and `:shared`, code is modularized by **Feature** (e.g., `ai`, `catalog`, `inventory`, `notes`, `referencedata`, `reports`, `settings`, `storefront`, `sync`, `valuation`, plus `api` in `:shared`), and each feature is further divided into strict architectural layers:

### The Layers (Dependency Rule)

Dependencies always point *inward*. The UI knows about the Presentation layer, the Presentation layer knows about the Domain layer, and the Domain layer defines the rules the Data layer must follow.

1. **`data` (Data Layer):**
   
   * Contains concrete Repository implementations (e.g., `ReferenceItemsRepositoryImpl`, `InventoryRepositoryImpl`, `CategoriesRepositoryImpl`).
   * Responsible for fetching, mapping, and persisting data to/from the SQLDelight `Queries` and database views.
   * *Rule:* Never expose SQLDelight generated models directly to the presentation layer. Map them to Domain Models first.

2. **`domain` (Domain Layer):**
   
   * Contains Business Models (e.g., `ReferenceItemModel`, `CategoryModel`, `InventoryItemModel`).
   * Contains **Domain Repository Interfaces** (e.g., `ReferenceItemsRepository`, `InventoryRepository`, `CategoriesRepository`), completely isolating domain logic from database and persistence details.
   * Contains **Use Cases and Engines** (e.g., `ItemDetailsNavigationUseCase`, `LoadItemVariantsUseCase`, `CategorySchemaUseCases`, `GeneratePagePdfUseCase`, `DirectPdfGenerator`, `OmnixAstBuilder`, `OmnixPageLayoutCalculator`).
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

All 26 repositories registered in `repositoryModule` (`AppModule.kt`) provide modular persistence across catalog, inventory, sets, notes, reporting, scripts, Storefront selling, and reference data:
1. `ReferenceItemsRepository`, `InventoryRepository`, `ImageRepository`, `TagRepository`, `ThemeRepository`, `VariantsRepository`, `SavedDatasetsRepository`, `CollectibleSetRepository`, `CatalogSectionRepository`, `PublishersRepository`, `ValuationRepository` (`org.edranor.omnix.feature.valuation.domain.repository.ValuationRepository`, exposed on `CatalogPort.valuation`) (`feature.catalog` / `feature.inventory` / `feature.valuation`)
2. `CategoriesRepository`, `CountriesRepository`, `CountryGroupRepository`, `DataSourcesRepository`, `ConditionsRepository`, `CurrenciesRepository`, `CertificationServicesRepository`, `TransformationRulesRepository` (`feature.referencedata` / `feature.catalog`)
3. `ReportsRepository`, `PageSetRepository` (`feature.reports`)
4. `ItemNotesRepository` (`feature.notes`)
5. `StorefrontRepository` (`feature.storefront`)
6. `SettingsRepository`, `DatabaseSettingsRepository`, `CustomScriptRepository` (`domain.repository` / `importer`)

Concrete implementations live in `omnix-core` `data` packages and are exposed behind the **`WarehouseEngine`** service port (`omnix-core/src/commonMain/kotlin/org/edranor/omnix/core/warehouse/WarehouseEngine.kt`), which groups repositories into cohesive ports (`catalog`, `inventory`, `referenceData`, `notes`, `storefront`, `reports`, `settings`), coarse-grained batch commands (`WarehouseBatchCommands`: `importJson`, `importCsv`, `searchSimilarImages`), and optional multi-database workspace management (`WarehouseWorkspaceService`).

In Koin (`repositoryModule`), `LocalWarehouseEngine` is bound as the active `WarehouseEngine` singleton and every warehouse repository interface resolves directly from `get<WarehouseEngine>()` (alongside `SqliteSyncDeltaTracker`, `ExchangeRateService`, and `QuickJsExchangeRateParser`). See [OMNIX_DECOUPLING_PLAN.md](OMNIX_DECOUPLING_PLAN.md) for the Phase 1 boundary and deferred remote-daemon roadmap.

### Domain Use Case Layer

To prevent ViewModels from becoming monolithic "God ViewModels", complex business orchestration and data mapping have been decomposed into dedicated domain Use Cases:
- **`SetDiscoveryEngine`**: Heuristic catalog analysis engine detecting candidate collectible sets from `details.Series` and same-day Commemorative emissions, deduplicated against confirmed sets.
- **`SetCompletenessEvaluator`**: Evaluates set completeness percentages and computes net collection value (100% full set value, <100% full value less missing items' catalog prices, with fallback to owned items' catalog prices).
- **`SetValuationEngine`**: Pro-rata value distribution hierarchy (`CATALOG_RATIO`, `FACE_VALUE_RATIO`, `EQUAL_SPLIT`, `LUMP_SUM_ONLY`, `AUTO`) with integer-cent floor and remainder cent reconciliation.
- **`ItemDetailsNavigationUseCase`**: Computes next/previous item navigation boundaries, item indices, and transitions across active datasets.
- **`LoadItemVariantsUseCase`**: Orchestrates variant lookups (major, minor, overprints) and manages variant group caching.
- **`CategorySchemaUseCases`**: Encapsulates schema validation, field discovery, dynamic derived field evaluation, and schema definition persistence.
- **`GenerateReportUseCase`**: Orchestrates ODSL report rendering, SQL data aggregation, privacy sanitization, single-file exports, and static site generator directory bundle generation.
- **`GeneratePagePdfUseCase`**: Manages the direct PDF compilation pipeline (`DirectPdfGenerator` via Apache PDFBox), AST layout computation, and optional AlbumEasy script generation.
- **`PageElementOperationsUseCase`**: Handles printable page set element sequencing and slot positioning.
- **`ExecuteToolUseCase` & `UpdateItemDetailsUseCase`**: Handles external tool execution and safe item detail mutations via `ToolUpdateHelper`.
- **`ItemDetailsAutocompleteUseCase`**: Resolves dictionary providers and query suggestions for countries, publishers, and denominations using `AutocompleteSource`.
- **`DeleteCatalogItemsUseCase`**: Orchestrates cascaded deletion of catalog reference items and associated inventory/album references.
- **`SearchUseCases`**: Evaluates query tokens, column aliases, and chip filtering logic.
- **`PageTemplateOperationsUseCase`**, **`TemplateManager`**, & **`TemplateManagementViewModel`**: Manage directory resolution, loading, fallback resolution, saving, and external editing for Omnix Page DSL templates (`.omnix`).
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
- **`repositoryModule`**: Binds the active `WarehouseEngine` singleton (defaulting to `LocalWarehouseEngine`) and resolves all 25 database-backed repository contracts through it (plus local `SettingsRepository`), alongside sync delta tracking, exchange rates, Storefront publishing, and automation coordinators.

**Important Native (iOS) Consideration:**
When registering ViewModels in `AppModule.kt`, do not use the shorthand `factoryOf(::MyViewModel)`. Because of how Kotlin/Native handles type erasure and nullability, this will cause fatal `NoBeanDefFoundException` crashes on iOS if the ViewModel has nullable parameters.

* **Correct:** Use explicit lambdas with `getOrNull()` for nullable parameters and `get()` for non-nullable parameters.
  
  ```kotlin
  factory { MyViewModel(get(), getOrNull()) }
  ```

---

## 5. Platform-Specific Implementations (`expect` / `actual`)

While 95% of Omnix is shared code, occasionally we need to access platform-specific APIs (e.g., interacting with the File System to save images, launching external processes, or rendering desktop-native scrollbars).

We use Kotlin's `expect` / `actual` mechanism for this:

1. Define the `expect` function or class in `commonMain` (e.g., `PlatformDirectories.kt`, `OmnixScrollbar.kt`).
2. Provide the `actual` implementation in `androidMain`, `iosMain`, and `jvmMain` (Desktop).

Key multiplatform bridges include:
- **`OmnixVerticalScrollbar.kt`** (`org.edranor.omnix.ui.components`): Provides native desktop vertical scrollbars (`VerticalScrollbar` with `rememberScrollbarAdapter` for `LazyListState`, `LazyGridState`, and `ScrollState`) on JVM/Desktop, while resolving to a clean no-op on touch platforms (Android, iOS) where touch drag and fling gestures are native. Integrated directly into `DataTableView` (table/list view), `CatalogCardView` (card view), and `CatalogGalleryView` (gallery view).
- **`ReportEditorScrollbar.kt`**: Multiplatform scrollbar helper for the report template editor text field.
- **`ReportTemplateFilePicker.kt`**: Native `FileDialog` on Desktop JVM with mobile fallback dialogs.
- **`PlatformDirectories.kt`**: Resolves OS-specific workspace paths, database files, and export directories.
- **`ExternalToolsLauncher.kt`**: Launches external system applications (e.g., AlbumEasy runner, default browser, text editors) on desktop hosts.

---

## 6. Database Design Philosophy

The local database is defined across eight SQLDelight `.sq` schema and query files under `omnix-core/src/commonMain/sqldelight/org/edranor/omnix/database/` (`Collectibles.sq`, `CustomScripts.sq`, `ItemNotes.sq`, `PageSets.sq`, `Storefront.sq`, `Tags.sq`, `Themes.sq`, `Valuation.sq`). Legacy pre-release `.sqm` migrations were removed for the clean v1 release (there are currently 0 `.sqm` files). It uses a **Hybrid Document-Relational Model** to balance strict querying with extreme dynamic flexibility.

### Separation of Concerns

The database is strictly divided into logical domains:

* **Catalog (Reference Data):** `reference_item`, `category_schema`, `country`, `publisher`, `reference_item_publisher_code` (`Collectibles.sq`), plus extracted tag queries (`Tags.sq`) and thematic hierarchies (`Themes.sq`: `theme`, `reference_item_theme`). This is the global encyclopedia of items. Official catalog reference imagery is stored in `reference_item_image` (with `image_hash`, `caption`, `is_primary`, `is_alt_image`, `sort_order`).
* **Inventory (User Data):** `inventory_item`, `inventory_lot`, `inventory_item_financial`, `inventory_item_certification`, `inventory_item_location_quantity`, `location`, `condition_grade` (`Collectibles.sq`), item notes (`ItemNotes.sq`: `reference_item_note`, `inventory_item_note`), and storefront listing state (`Storefront.sq`: `inventory_item_storefront`). This tracks what the user physically owns, condition grades, acquisition dates/vendors (`acquisition_date`, `acquired_from`), disposition records (`sold_date`, `sold_to`, `disposition_notes`), financial metrics (`inventory_item_financial`), and third-party certification. Dedicated physical specimen photos are stored in `inventory_item_image` (with `image_hash`, `caption`, `is_primary`, `sort_order`).
* **Shared Media Storage:** The `images` table (`hash TEXT PRIMARY KEY`, `image_data BLOB`, `rights_status`, `created_at`) provides SHA-256 content-addressable binary storage shared by both `reference_item_image` and `inventory_item_image`, preventing duplicate binary image bloat across catalog and inventory entries.
* **Presentation:** `page_set`, `printable_page`, `page_element` (`Collectibles.sq` / `PageSets.sq`). The visual layout templates used for PDF generation.
* **Reporting & SSG Publishing:** `report_definition` (`id`, `code`, `category_id`, `name`, `description`, `report_type`, `execution_mode`, `target_type`, `target_set_id`, `target_page_set_id`, `filter_id`, `query_override`, `sort_query`, `output_format`, `template_content`, `parameters_schema`, `is_system`, `is_favorite`, `sort_order`, `trigger_completion_hooks`, `trigger_delay_seconds`, `allow_plugin_trigger`, `created_at`, `updated_at`) and `report_trigger_event`. Stores reporting definitions, automation triggers, and SSG export templates.
* **Market Valuation & Currencies:** `currency_rate`, `inventory_item_valuation_history`, and `portfolio_snapshot` (`Collectibles.sq`), paired with `Valuation.sq` (`reference_catalog_baseline`, `reference_market_comp`, `valuation_rule`, `metal_spot_rate`) for state-based published catalog baselines, logged comparable sales, valuation rules, and spot metal pricing.
* **Custom Importer Scripts:** `custom_script` (`CustomScripts.sq`) stores user-defined QuickJS importer scripts.
* **Sets & Series Valuation:** `collectible_set`, `collectible_set_item`, `collectible_set_valuation`, `collectible_set_view`. Curates definitive sets, commemorative omnibus series, completeness tracking, and set-level valuations.

### Handling Dynamic Attributes

Because a Stamp has a "Watermark" but a Coin has a "Weight", we do not create thousands of sparse columns. Instead:

* Standard, searchable properties (Title, Year, Face Value, Purchase Price, Current Value, Sold Price) are standard SQLite columns.
* Highly variable, category-specific properties are serialized and stored in a single JSON `TEXT` blob (`details` in `reference_item`, `custom_attributes` in `inventory_item`).
* SQLite's `json_extract()` is used when these dynamic fields need to be queried or indexed.

### Hybrid Settings Architecture

Omnix uses `com.russhwolf.settings` to intentionally split app settings:

* **Database Settings:** Saved to the `system_settings` table. Used for configurations that *must* travel with the user's data (like transformation rules and UI layouts).
* **Local Device Settings:** Saved to the host OS. Used for contextual states that should *not* be exported or backed up (like window bounds or the active database file path). These are stored natively:
  * **Windows:** Registry (`HKEY_CURRENT_USER\Software\JavaSoft\Prefs\omnix_settings`)
  * **macOS:** `~/Library/Preferences/com.apple.java.util.prefs.plist`
  * **Linux:** `~/.java/.userPrefs/omnix_settings/prefs.xml`

### Database Views in SQLDelight

To avoid expensive repeated joins, complex Kotlin-side projections, and N+1 query patterns, `Collectibles.sq` defines **12** standard SQL views that project rich composite entities directly at the SQLite level:

1. **`reference_item_view`**: The master projection for catalog reference items. Joins `reference_item` with `category_schema`, `country`, `catalog_section`, `data_source`, `reference_item_publisher_code`, `publisher`, `country_denomination`, `reference_item_variant`, and `reference_item_image` (deriving `primary_image_path` and `alt_image_path`). Eliminates separate queries for catalog codes, publisher names, and images.
2. **`inventory_item_location_view`**: Projects physical stock locations by joining `inventory_item_location_quantity` with `location`.
3. **`inventory_item_view`**: The primary inventory browsing projection. Joins `inventory_item` (`i`) with `inventory_lot`, `inventory_item_financial` (`iif`), `inventory_item_certification` (`iic`), `inventory_item_storefront` (`iis`), `condition_grade`, and `reference_item_view` (exposing `catalog_code`, `face_value`, `issue_date`, and the `details` JSON blob). Exposes financial, certification, SKU, and disposition columns and calculates:
   - **`realized_gain_loss`**: Evaluated as `CASE WHEN iif.sold_price IS NOT NULL THEN iif.sold_price - (COALESCE(iif.purchase_price, 0.0) + COALESCE(iif.cost_additional, 0.0)) ELSE NULL END`.
   - **`unrealized_gain_loss`**: Evaluated as `CASE WHEN iif.current_value IS NOT NULL THEN iif.current_value - (COALESCE(iif.purchase_price, 0.0) + COALESCE(iif.cost_additional, 0.0)) ELSE NULL END`.
   - **`primary_image_path`**: Prioritizes the copy's own primary photo (`inventory_item_image`), falling back to the catalog reference image (`riv.primary_image_path`).
   - **`inventory_image_path`**: The URI of the copy's primary photo (`db://image/{id}`).
   - **`all_inventory_images_string`**: Concatenation of all image URIs attached to the physical copy (`db://image/{id}|||...`).
   - Aggregated `quantity` (sum across locations), `location` (first location name alphabetically), and a formatted `locations_string` (`location_id::location_name::quantity` joined by `|||`) via correlated subqueries over `inventory_item_location_view`.
4. **`inventory_lot_view`**: Aggregates `inventory_lot` with member `inventory_item` and `inventory_item_financial` rows, exposing `items_count`, `owned_count`, `sold_count`, `for_sale_count`, `total_allocated_cost`, `total_realized_proceeds`, and `total_current_value`.
5. **`category_summary_view`**: Pre-aggregates total reference items, inventory items, owned counts (`status = 'OWNED'`), wanted counts (`status = 'WANTED'`), and financial totals grouped by category schema. Powers the high-performance reference data dashboard.
6. **`printable_page_element_view`**: Denormalizes page set elements by joining `page_element` with `reference_item_view`, simplifying the Page Editor UI and Direct PDF generation.
7. **`report_definition_view`**: Joins `report_definition` with `category_schema`, `saved_filter`, `collectible_set`, and `page_set` to project report definitions with human-readable category, filter, set, and page-set names alongside system template badges.
8. **`country_summary_view`**: Computes total reference items, inventory counts, owned/wanted items, and owned cost/value totals grouped per country.
9. **`publisher_summary_view`**: Computes item counts and owned/wanted inventory statistics grouped per catalog publisher.
10. **`location_view`**: Performs hierarchical self-joins on `location` to resolve parent/grandparent relationships and generate a human-readable `full_path` string (e.g., `"Main Cabinet > Binder 1 > Page 3"`).
11. **`saved_filter_view`**: Joins `saved_filter` with `category_schema` to resolve human-readable category names and codes alongside saved filter queries.
12. **`collectible_set_view`**: Denormalizes collectible sets with category, country, section, and parent set details (`parent_set_id`, `parent_set_name`). Rolls up total member items (`member_items_count`) and owned inventory items (`owned_items_count`) across both the parent set and all of its 1-level child sub-sets via `WHERE csi.set_id = cs.id OR csi.set_id IN (SELECT id FROM collectible_set WHERE parent_set_id = cs.id)`. Left-joins latest set market valuation details (`latest_valuation_price`, `latest_valuation_currency`, `latest_valuation_date`, and `latest_distribution_mode`).

### Schema Initialization & Startup Reconciliation (`DatabaseMigrationManager`)

`DatabaseMigrationManager.migrateIfNeeded(driver)` (`omnix-core/src/commonMain/kotlin/org/edranor/omnix/database/DatabaseMigrationManager.kt`) runs on every database open:
1. **SQLite Pragmas**: Configures `PRAGMA foreign_keys = ON;`, `PRAGMA busy_timeout = 30000;`, `PRAGMA journal_mode = WAL;`, and `PRAGMA synchronous = NORMAL;`.
2. **Schema Initialization & Migrations (`applySchema`)**: If `PRAGMA user_version` is 0 and no schema exists, executes `OmnixDatabase.Schema.create(driver)` inside a transaction and records `schema.version` in `user_version`. Existing databases on older versions migrate forward inside a transaction with `PRAGMA foreign_key_check;` verification.
3. **Fallback Country Seeding (`ensureDefaultCountrySeeded`)**: Idempotently inserts the built-in `co_various` (`Various`, code `VAR`, `default_channel = 'DIRECT'`) country record for multi-country or unattributed items.
4. **Auto-UUID Triggers (`ensureAutoUuidTriggersExist`)**: Ensures `AFTER INSERT` triggers (`trg_<table>_auto_uuid`) exist across 17 core tables to populate UUIDv4 IDs (with table prefixes such as `loc_`, `lot_`, `co_`, `grp_`, `set_`, `page_`, `el_`, `pageset_`) whenever `NEW.id` is null or empty.
5. **Built-in System Reports Seeding (`ensureSystemReportsSeeded`)**: Upserts built-in templates from `BuiltInReports.ALL_SYSTEM_REPORTS` into `report_definition` while preserving user-customized favorite and trigger flags.
6. **Default Transformation Rules (`ensureDefaultTransformationRules`)**: Seeds `global_transformation_rules` in `system_settings` from `TransformationRulesManager.DEFAULT_RULES` if absent.
7. **On-Open Integrity Reconciliation**:
   - **`cleanupOrphanedInventoryItems(driver)`**: Deletes orphaned `inventory_item` rows whose `reference_item_id` no longer exists in `reference_item` (along with their child financial, location, storefront, image, and certification rows).
   - **`reconcileForSaleValidation(driver)`**: Demotes invalid `FOR_SALE` rows to `FOR_SALE_INVALID` (missing image, zero/missing price, or incomplete catalog metadata) and heals newly valid `FOR_SALE_INVALID` rows back to `FOR_SALE`, keeping Omnix Desktop aligned with Omnix BackOffice validation rules.

---

## 6a. Reference Data Seeding & Import Overrides

Reference data (locations, categories, countries, denominations, publishers, catalog aliases) can be seeded from three sources, orchestrated by **`ReferenceDataImporter`** (`feature/referencedata/domain/ReferenceDataImporter.kt`):

1. **User override files**: `*_reference_data.json` files in the Reference Data directory (resolved via `ExternalToolsLauncher.getReferenceDataDir()`, defaulting to `~/Documents/Omnix/Config/ReferenceData/`), read by `ReferenceDataOverridesManager`. `shared/src/commonMain/composeResources/files/reference_data/colnect_reference_data.json` provides the canonical reference data blueprint for Colnect, which can also be copied to the local `Omnix/Config/ReferenceData` folder if user customization is desired prior to importing Colnect CSV files.
2. **Compiled factory defaults**: `SysReferenceDataDefaults` (`feature/referencedata/domain/SysReferenceDataDefaults.kt`) embeds canonical JSON blueprints (`STAMPS_REFERENCE_DATA`, `COINS_REFERENCE_DATA`, `BANKNOTES_REFERENCE_DATA`, `COLNECT_REFERENCE_DATA`, `GENERIC_REFERENCE_DATA`) loaded dynamically from `shared/src/commonMain/composeResources/files/reference_data/` and mapped via `FACTORY_REFERENCE_DATA` (keys normalize both bare names like `"colnect"` and filenames like `"colnect_reference_data.json"`).
3. **Bundled resources**: `shared/src/commonMain/composeResources/files/reference_data/` contains all built-in starter templates and blueprints.

**Seeding precedence** (`seedLocations()` with no filename): `colnect_reference_data.json` and user `*_reference_data.json` files — combined into one list and de-duplicated by category and trimmed location name (first occurrence wins). Locations are scoped by `category_id` (or global if null). Seeding is idempotent: `InventoryRepository.ensureLocationExists(name, type, parentLocationId, id, categoryId)` resolves by name and category and inserts only when missing.

**Call sites**: `ReferenceDataImporter` is registered as a `factory` in `AppModule.kt` (`appModule`). Seeding locations is invoked selectively during source/category imports (e.g. `ColnectQuickJsImporter` and `OmnixJsonImporter`), keeping fresh databases unpolluted until items and categories are actually imported. `importReferenceData()` operates cleanly through injected repositories (`CategoriesRepository`, `CountriesRepository`, `PublishersRepository`, `InventoryRepository`, `CurrenciesRepository`, `CertificationServicesRepository`, `CountryGroupRepository`), adhering to Clean Architecture boundaries without direct database query coupling.

**Override file format** (`ReferenceDataOverrides` in `ReferenceDataSeed.kt`): all fields optional — `globalDefaultCatalog`, `categories[]` (with optional `locations[]` array per category and `defaultCatalog`), `countries[]` (with per-category `defaultCatalogs`), `denominations[]` (countryName, names, symbol, displayName, isSymbolPrefix, baseMultiplier), `locations[]` (name, type, parentLocationId), `publishers{code:name}`, `catalogAliases{alias:code}`.

**Editing UI**: `ImportOverridesViewModel` + `ImportOverridesEditor` provide the "Import Overrides (Global)" full-screen editor (drawer → Configuration), with six tabs (Catalog Aliases, Publishers, Categories, Countries, Denominations, Locations) and auto-save to disk on every edit.

---

## 6b. Per-Category Inventory Schemas

Alongside the catalog schema, every category owns an **inventory schema** stored as a JSON `List<FieldDefinition>` in `category_schema.inventory_schema_definition` (sibling of `schema_definition`), read/written through `CategoriesRepository.updateCategory(..., inventorySchemaDefinition)`.

- **`CoreSchemaManager.DEFAULT_INVENTORY_SCHEMA`** defines the 9 core inventory fields (Condition, Condition Code, Condition Name, Location, Quantity, Status, Purchase Price, Acquisition Date, Notes) with their `core_mapping` and `import_aliases`.
- **`CoreSchemaManager.normalizeInventorySchema(schema)`** canonicalizes user fields against the defaults (by name, core_mapping, or alias), appends any missing defaults, and de-duplicates by lowercase name (preferring entries with a `template`).
- **`CategorySchemaUseCases`** exposes `getInventorySchema(categoryId)`, `updateInventorySchema(...)`, `saveInventorySchemaAsBlueprint(...)` (persists to the category's schema column), and `getSuggestedInventoryFields(categoryId)` (category-aware suggestions: stamp → Gum/Centering/Faults/…, coin → Strike/Luster/Eye Appeal/…, generic → Certification Number/Grading Company/Provenance/Comments).
- **UI**: `SchemaEditorView` renders a `TabRow` driven by `enum class SchemaEditorTab { CATALOG, INVENTORY }`. The Inventory screen opens the editor with `initialTab = INVENTORY`; Catalog opens on `CATALOG`. "Re-apply Schema to All Items" is catalog-only.
- **`InventoryFieldDefinition`** is a lighter serializable model with bidirectional converters `toFieldDefinition()` / `toInventoryFieldDefinition()`.
- **`InventoryLayoutViewModel.getCategoryFields()`** appends inventory schema fields to catalog fields (distinct by lowercase name) so they become selectable layout columns.
- **Core Financial Columns**: In addition to dynamic inventory schema fields, fixed core financial columns (`Current Value`, `Acquired From`, `Sold Price`, `Sold Date`, `Disposition Notes`, `Gain / Loss`, `Unrealized Gain / Loss`) are natively registered in `TableColumn.availableInventoryColumns`, mapped in `LayoutSettingsManager`, and dynamically resolved by `CoreFieldResolver` for captions, card views, and table layouts.

### Inventory Dynamic Querying

`InventoryRepositoryImpl` optionally receives the `SqlDriver` (injected in `repositoryModule`). When present, `searchInventoryItemsPaged`/`searchInventoryItemsCount` build SQL dynamically over `inventory_item_view` using the same `QueryParser` + `DynamicQueryBuilder` pipeline as the catalog (ids first with LIMIT/OFFSET, then `getInventoryItemsByIds`), falling back to static SQLDelight queries when the driver is null or on SQL errors. Inventory search also matches `catalog_code`.

### Catalog & Inventory Bulk Operations Architecture

Both `CatalogViewModel` and `InventoryListViewModel` support scalable bulk execution:
- **`CatalogViewModel.bulkAddToInventory(itemIds, conditionId, quantity, locationId)`**: Creates and allocates multiple `inventory_item` records and corresponding location quantities within a single database transaction.
- **`CatalogViewModel.bulkAddToWishlist(itemIds, priority, notes)`**: Creates multiple wishlist `inventory_item` entries with status `WANTED` without requiring storage location foreign keys.
- **`InventoryListViewModel.bulkUpdateStatus(status)`**: Updates the lifecycle status of multiple selected inventory items in bulk, safely resetting location requirements if moving to `SOLD` or `TRADED`.
- **`InventoryListViewModel.bulkUpdateLocation(locationId)`**: Transfers selected inventory items to a new storage location, updating `inventory_item_location_quantity` entries atomically.
- **`InventoryListViewModel.bulkDelete(ids)`**: Removes multiple inventory records and associated copy images in a single transaction.

---

## 6c. Add to Page Set Flow

`AddToPageSetViewModel` (`feature/catalog/presentation/AddToPageSetViewModel.kt`, registered as `factory { AddToPageSetViewModel(get(), get()) }` with `PageSetRepository` + `SettingsRepository`) powers `AddToPageSetDialog`:

- **Confirm mode**: on load it resolves `settingsRepository.lastSelectedPageSetId/PageId`; if both exist, the dialog shows a one-tap "Add to: Page Set / Page" confirmation with a "Change Page Set/Page" escape hatch. After a successful add, the selection is persisted as the new last-used pair.
- **In-dialog creation (ViewModel-level)**: `CreatePageSet(name)` creates an A4 page set (210×297, 15mm margins, 5mm spacing, 0.5 mount border) plus an initial "Page 1"; `CreatePage(title?)` appends a page with the next sequence number. These intents are implemented and tested but not yet surfaced in `AddToPageSetDialog`'s UI.
- **Decoupled from inventory**: digital page elements place catalog reference items on printable layouts and have no mounting side-effects on physical inventory items or storage locations.
- **Entry points**: "Add to Page Set" context-menu item on catalog TABLE and CARD views (not Gallery) via `ReferenceItemContextMenu`, and on inventory rows/cards in `InventoryListScreen` (passing catalog reference ids).

---

## 6d. Gallery Caption Fields

Gallery cards support **three caption slots** — `captionFieldId` (primary), `captionFieldId2` (secondary), and `captionFieldId3` (tertiary) — persisted per category in the gallery layout blueprint properties (`LayoutSettingsManager`, `GalleryLayoutSettings`).

- Each caption accepts either a plain field id/name or a **formula expression** containing `{...}` tokens with pipe fallbacks (e.g., `"{Catalog Ref} - {Location|Unassigned} (Qty: {Quantity|1})"`).
- Evaluation lives in `CatalogGalleryView.kt`: `evaluateGalleryCaption(...)` handles template interpolation and `resolveGalleryFieldValue(...)` resolves tokens against table columns, `CoreFieldResolver` inventory mappings, `inventoryCustomAttributes`, and `referenceItem.details` (in that order).
- Configuration UI: `ColumnSettingsPanel` (gallery section) provides Primary/Secondary/Tertiary dropdowns with "None", "Custom Expression…" (opens `FormulaEditorDialog`), and all available columns; intents flow through `LayoutIntent.SetGalleryCaptionFieldId/2/3`.

---

## 6e. Dual-Layer Image Architecture & Gallery System

Omnix implements a dual-layer image management architecture that cleanly separates ideal catalog reference standards from user-owned physical specimen photos:

### Schema & Data Models
1. **Catalog Reference Imagery (`reference_item_image`)**: Stores official or stock reference images associated with a `reference_item` (`id`, `reference_item_id`, `image_hash`, `original_filename`, `caption`, `is_primary`, `is_alt_image`, `sort_order`, `created_at`). Managed via `EditImagesTab.kt` within the `EditItemDialog`.
2. **Physical Specimen Imagery (`inventory_item_image`)**: Stores individual photos of the physical copy owned by the collector (`id`, `inventory_item_id`, `image_hash`, `original_filename`, `caption`, `is_primary`, `sort_order`, `created_at`). Mapped to `InventoryItemImageModel` in the domain layer and managed within the "Item Photos" tab of `InventoryAllocationDialog`.
3. **Content-Addressable Image Blob Store (`images`)**: Both reference and inventory image records point to `images(hash, image_data, created_at)`. The SHA-256 hash deduplication ensures that duplicate images (such as using a reference image as a starting placeholder for an inventory copy) do not consume duplicate storage.

### Unified Presentation Layer (`ImagesTab.kt`)
In the Item Details view, the "Images" tab provides a unified view of both layers using the `UnifiedGalleryImage` sealed interface:
- **`UnifiedGalleryImage.Catalog`**: Wraps `ReferenceItemImageModel`. Badged as `"Cat."` with `isOwned = false`.
- **`UnifiedGalleryImage.OwnedCopy`**: Wraps `OwnedCopyImageModel`, combining copy image metadata with the copy's condition code and storage location. Dynamically generates provenance badges formatted as `"Inv: [Condition] • [Location]"` (e.g., `"Inv: VF • Safe"`), or `"Inv."` if neither is specified.
- **Segmented Filter Chips (`ImageFilterTab`)**: The tab exposes a filter chip bar (`ALL`, `CATALOG`, `OWNED`) allowing collectors to filter images instantly by source with real-time count badges.
- **Smart Fallback Captions & Centered Display**: `UnifiedGalleryImage.displayCaption` and `GalleryLightboxItem.displayCaption` evaluate `ImageExportUtils.resolveDisplayCaption(caption, originalFilename)`, suppressing uninformative generic captions (e.g. `Colnect item \d+`, `image`, `photo`, `clipped-image`) and falling back to meaningful descriptors (e.g. `Front`, `Reverse`, `Watermark`) or leaving the caption cleanly blank. Captions are centered across both card grids and lightbox overlays.
- **Direct Image Export (`ImageExportLauncher.kt` & `ImageExportUtils.kt`)**:
  - `rememberImageExportLauncher()`: An `expect/actual` multiplatform launcher (using AWT native `FileDialog(..., FileDialog.SAVE)` on JVM Desktop).
  - Magic byte sniffing via `ImageExportUtils.detectImageExtension(bytes)` accurately identifies JPEG (`FF D8 FF`), PNG (`89 50 4E 47`), GIF (`47 49 46 38`), and WEBP (`RIFF...WEBP`).
  - `buildDefaultExportFileName(...)` produces sanitized export file names based on catalog numbers and captions.
  - Quick-export button on each gallery card and an Export button in the top bar of `CatalogLightbox`.
- **Lightbox Inspection (`CatalogLightbox.kt`)**: Clicking any image opens a full-screen Compose lightbox supporting double-tap and pinch-to-zoom, pan gestures, image rotation, prev/next keyboard navigation, centered image captions, single-image export, and provenance pill overlays.

### Specimen-to-Standard Comparison (`InventoryAllocationDialog`)
When managing or grading physical items in `InventoryAllocationDialog`, the "Item Photos" tab displays:
- A prominent **Catalog Reference Preview Banner** featuring the official catalog reference image (`catalogItem.primaryImage`), catalog code, and title.
- Direct click-to-inspect action on the reference banner to open it in a lightbox for specimen-to-standard comparison.
- Full photo curation controls for the copy (`onAddImage`, `onSetPrimaryImage`, `onDeleteImage`, `onCaptionChange`, `onReorderImages`).

### Copy List Thumbnail Previews (`InventoryTab.kt`)
In the Item Details "Inventory" tab and inventory table/cards, physical copies render 64dp thumbnail previews of the primary copy photo (decoded via `decodeImageBitmap(targetSize = 128)` with a fallback camera placeholder when unphotographed).

---

## 6f. Collector Lifecycle & Financial Tracking Engine

Omnix treats collectibles not merely as static catalog entries, but as financial and physical assets with complete lifecycle tracking:

### Lifecycle Statuses (`InventoryStatus`)
- `OWNED`: Actively owned specimen in user collection.
- `FOR_SALE`: Priced and complete item staged or published for sale.
- `FOR_SALE_INVALID`: Holding status for imported `FOR_SALE` items missing required sale fields (year/set, denomination/title, or required images) pending curation.
- `RESERVED`: Physical specimen held by an active buyer inquiry or Storefront checkout lock.
- `WANTED`: Target wishlist item.
- `IN_TRANSIT`: Purchased or traded item awaiting physical receipt.
- `SOLD`: Disposed copy sold to a buyer or through Storefront/BackOffice.
- `TRADED`: Disposed copy exchanged with a counterparty.
- `DISPOSAL`: Written-off, gifted, or deaccessioned copy.

### Inventory Lots & Cost Allocation (`inventory_lot`)
`LotValuationEngine` and `Purchase as Lot...` group multiple `inventory_item` records under a shared `inventory_lot` header (`total_cost`, `currency`, acquisition metadata) and compute pro-rata allocated purchase cost across member specimens.

### Data Layer & Relational Financial Fields
Financial and lifecycle metadata are cleanly split across `inventory_item` and its 1:1 extension table `inventory_item_financial` (projected together in `inventory_item_view` and `InventoryItemModel`):
- **`inventory_item` (Lifecycle & Disposition):**
  - `acquisition_date` (`TEXT`): Date of purchase/acquisition (`YYYY-MM-DD`).
  - `acquired_from` (`TEXT`): Vendor, dealer, auction house, or seller source.
  - `sold_date` (`TEXT`): Date of sale/disposition (`YYYY-MM-DD`).
  - `sold_to` (`TEXT`): Optional counterparty/buyer reference (stripped during PII-safe exports/imports).
  - `disposition_notes` (`TEXT`): Counterparty details, order references, or sale notes.
- **`inventory_item_financial` (Monetary & Valuation):**
  - `currency` (`TEXT`): Valuation/accounting currency code (defaults to `USD`).
  - `purchase_price` (`REAL`): Acquisition price or maximum target price.
  - `original_purchase_price` (`REAL`) & `original_currency` (`TEXT`): Original purchase amount and currency before base conversion.
  - `cost_additional` (`REAL`): Ancillary acquisition costs (shipping, buyer's premium, grading fees).
  - `current_value` (`REAL`) & `replacement_value` (`REAL`): Current market and insurance replacement valuations.
  - `sold_price` (`REAL`): Realized sale price or trade valuation credit.

### Realized & Unrealized Calculations
Calculated directly in the SQLite projection `inventory_item_view` and mapped to domain models:
- **Unrealized Gain / Loss**: `current_value - total_cost` (where `total_cost = purchase_price + additional_costs`).
- **Realized Gain / Loss**: `sold_price - total_cost` (evaluated for `SOLD`, `TRADED`, and `DISPOSAL` holdings).

### Storage Location Validation Logic
Validation enforced in `InventoryAllocationDialog.kt`:
- For active physical holdings (`OWNED`, `IN_TRANSIT`, `FOR_SALE`, `FOR_SALE_INVALID`, `RESERVED`), a valid `location_id` and `quantity > 0` are required.
- For wishlist targets (`WANTED`) and disposed holdings (`SOLD`, `TRADED`, `DISPOSAL`), location selection is optional (`isLocationRequired = false`). This preserves historical transaction records without holding phantom items in physical storage.

---

## 6g. QuickJS Embedded Importer & OCF Architecture

Omnix incorporates an embedded JavaScript runtime powered by **QuickJS** (`io.github.dokar3:quickjs-kt`) to validate, parse, and transform external datasets (Colnect CSVs, OCF feeds, custom spreadsheets, and exchange-rate feeds) directly inside the application process without external Node.js or Python runtimes.

For the full pre-import Drupal/OCF extraction and sanitization pipeline (`tools/run_migration_pipeline.sh`, `tools/clean_migration_json.py`, `tools/coin_sanitizer.py`), see [**Migration Workflow**](MIGRATION_WORKFLOW.md).

### Component Structure
1. **`CustomScriptRepository` (`importer/CustomScriptRepository.kt`)**: Manages user-registered importer scripts stored in the `custom_script` table (`id`, `name`, `script_content`). Exposed through Koin DI.
2. **`ColnectQuickJsImporter` (`importer/ColnectQuickJsImporter.kt`)**: Executes the canonical built-in Colnect parsing logic compiled into the application (`ColnectScript.kt`).
3. **`OcfQuickJsImporter` (`importer/OcfQuickJsImporter.kt`)**: Executes the strict fail-fast **Omnix Common Format (OCF)** validator and 1:1 transformer (`OcfScript.kt`), accepting `"omnix_common_v1"` and `"omnix_catalog_v1"` via `isOcfFormat` (and `SelectFileDialog.detectOcfFileFast` for large files > 2 MB), surfacing all validation failures in `ImportResult.errors` before touching SQLite, ignoring commerce-only keys (`customers[]`, `orders[]`, `pages`), stripping buyer PII (`isPiiKey`, `soldTo = null`), honoring `excludeSoldInventory` (default `false`, toggled via `"Include sold inventory items"`), and emitting `ExportStorefrontModel` payloads (`sku`, `storefrontListingId`, `listingStatus = "SOLD"`, `askingPrice`) for historical `SOLD` items.
4. **`CustomQuickJsImporter` (`importer/CustomQuickJsImporter.kt`)**: Executes arbitrary user-defined JavaScript parsing scripts stored in `CustomScriptRepository`.
5. **`OmnixCsvImporter` (`importer/OmnixCsvImporter.kt`)**: Ingests native Omnix CSV files directly.
6. **`OmnixJsonImporter` (`importer/OmnixJsonImporter.kt`)**: The downstream ingestion engine that deserializes `OmnixExportData` (including `defaultCatalogs` lookup, declared conditions, section/set error diagnostics, strict `InventoryStatus` parsing, `FOR_SALE_INVALID` holding checks, and `StorefrontRepository` persistence for `inventory_item_storefront` rows) into SQLite.
7. **`QuickJsExchangeRateParser` & `ExchangeRateService` (`feature/referencedata/data/`)**: Executes currency-rate parser scripts (bundled `default_exchange_rate_parser.js`) inside QuickJS to refresh `currency_rate`.

### The JavaScript Importer Contract
QuickJS importer scripts support three tiers of interaction:

#### 1. Lightweight Item Cleansing Hook (`cleanItem`)
When a user script is selected, `CustomQuickJsImporter` evaluates `OcfScript.SCRIPT` first, then `ColnectScript.SCRIPT`, and then the user's custom script. If the user defines `cleanItem(item)`, it overrides the default identity implementation:

```javascript
/**
 * Cleansing hook invoked on each item parsed by the Colnect importer.
 * @param {Object} item - Mapped catalog item object.
 * @returns {Object|null|undefined|false} - Return modified item, or null/false to filter out.
 */
function cleanItem(item) {
    if (item.faceValue && item.faceValue.endsWith('s') && item.faceValue.includes("'")) {
        item.faceValue = item.faceValue.replace("'", "/").replace(/s$/, '');
    }
    return item;
}
```
- **In-process & Cross-Platform**: Runs in QuickJS on JVM, iOS/iPadOS, and Android.
- **Filtering**: Returning `null`, `undefined`, or `false` drops the item immediately from the ingestion pipeline.
- **Zero Boilerplate**: Users only supply this single function; no CSV parsing or schema construction code is required.

#### 2. Full CSV Importer (`processCsvContents`)
For custom or proprietary spreadsheet schemas, an importer script defines a global JavaScript function `processCsvContents(inputStr)` (see `tools/custom_stamp_csv_importer.js` for a complete reference template). `CustomQuickJsImporter` passes a JSON array string `[{"filename": "...", "content": "..."}]` to `processCsvContents` (falling back to `processColnectCsvContents` if `processCsvContents` is not defined). If the returned JSON string is detected as OCF (`OcfQuickJsImporter.isOcfFormat(jsonContent)`), `CustomQuickJsImporter` automatically pipes it through `processOcfContents(rawOcfStr, { excludeSoldInventory })` before handing the native Omnix JSON to `OmnixJsonImporter`:

```javascript
function processCsvContents(inputStr) {
    const files = JSON.parse(inputStr); // [{ filename: "...", content: "..." }]
    // 1. Parse files[0].content into rows/records
    // 2. Map source columns into OCF (omnix_common_v1 / omnix_catalog_v1) or native Omnix JSON
    return JSON.stringify({
        format: "omnix_catalog_v1",
        category: "Stamps",
        items: [...]
    });
}
```

#### 3. Dual Catalog & Physical Inventory Ingestion
When importing via `OmnixJsonImporter`, incoming payloads can contain both catalog master definitions (`item`) and physical inventory specimens (`inventoryItem` and `financial` in `OmnixExportItem`):
- **Catalog Entities:** Inserts `reference_item`, monarch/period sections (`catalog_section`), and sets (`collectible_set`).
- **Physical Holdings:** If `inventoryItem` is defined, automatically creates an `inventory_item` record (resolving condition grade via `ConditionsRepository` and linking to `reference_item.id`), along with an `inventory_item_financial` record storing asking price (`current_value` for active stock) or realized sale price (`sold_price` for sold items).
*Note: `ColnectScript.kt` exposes three entry points: `processColnectCsvContents`, `processCsvContents` (default alias to `processColnectCsvContents`), and `processColnectPageItem` (used by `/api/colnect/clip-item` for single-item clipping from Colnect pages).*

### Critical Synchronization Requirement
Whenever changes are made to the Colnect or OCF import parsing or transformation logic, you **MUST** update both standalone and embedded scripts:
1. **Colnect**: `tools/colnect_to_omnix.js` <-> `omnix-core/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectScript.kt` (covering `processColnectCsvContents`, `processCsvContents`, and `processColnectPageItem`; verified by `CustomQuickJsImporterTest.kt`).
2. **OCF (`omnix_common_v1` / `omnix_catalog_v1`)**: `tools/ocf_to_omnix.js` <-> `omnix-core/src/commonMain/kotlin/org/edranor/omnix/importer/OcfScript.kt` (verified by `OcfImporterTest.kt`).

### Concurrency & Lifecycle
- QuickJS instances are instantiated on `Dispatchers.Default` using `QuickJs.create(Dispatchers.Default)`.
- Because QuickJS requires isolated single-threaded execution per instance, each import job instantiates its own `QuickJs` context wrapped in a `try / finally { js.close() }` block to prevent native memory leaks.

### Reference Data Setup for Colnect Imports
Omnix provides `shared/src/commonMain/composeResources/files/reference_data/colnect_reference_data.json` containing standardized publisher catalog definitions, catalog aliases, default catalogs per category/country, short country name mappings, and starter inventory locations. If customization is desired before importing Colnect CSV files, this file can be copied to the local user's `Omnix/Config/ReferenceData` folder (`~/Documents/Omnix/Config/ReferenceData/colnect_reference_data.json`).

### Pre-Decimal Currency Converter Plugin (`pre_decimal_converter.py`)
For Colnect imports of British (GB) stamps, face values frequently appear with irregular notations (e.g., `2'6s`, `6p`, `10/-`, `1/2`, `£1`). The primary purpose of `shared/src/commonMain/composeResources/files/plugins/pre_decimal_converter.py` (which is bundled and automatically extracted to `~/Documents/Omnix/Config/Plugins/pre_decimal_converter.py`) is to fix non-standard face values such as `2'6s` &rarr; `2/6` and pre-decimal `6p` &rarr; `6d`.
- **Purpose**:
  1. **Malformed String & Suffix Normalization**: Cleans irregular apostrophes and suffixes (converting `2'6s` into `2/6`, and pre-decimal `6p` into `6` with `d` suffix). Injects `_override_currency_prefix` and `_override_currency_suffix` along with cleaned `face_value` into the item's details. This guarantees `ReferenceItemModel.displayFaceValue` formats items with their canonical currency symbols (`1d`, `2/6`, `10/-`, `£1`) in cards, tables, the page editor, and album page output.
  2. **Numeric Pence Calculation (`face_value_num`)**: Normalizes typography and fractions (`½`, `¼`, `¾`, `1/2`), computing total pence as a floating-point number (12d per shilling, 240d per pound: e.g., `2/6` = 30.0d, `10/-` = 120.0d). This enables correct numeric sorting by face value across all pre-decimal items.
- **Protocol**: Operates over Omnix's standard two-way JSON stdio pipeline, supporting both single-item processing and high-throughput batch operations (`"action": "UPDATE_ITEMS"` with `bulkUpdates`).
- **Cross-Platform Alternative (`cleanItem`)**: While `pre_decimal_converter.py` is available on desktop as an external post-import tool, the embedded `cleanItem(item)` JavaScript hook runs directly inside QuickJS during CSV import across all platforms (Desktop, iPadOS, Android) without requiring Python or external processes.

### Export Redaction & Privacy Pipeline (`ExportItemSanitizer`)
Both `JsonExporter` and `CsvExporter` (`omnix-core/src/commonMain/kotlin/org/edranor/omnix/exporter/`) pass catalog batches through a pure redaction pipeline (`ExportRedactionOptions.kt`) so collectors can produce full-fidelity personal backups (`ExportRedactionOptions.INCLUDE_ALL`) or copyright-/privacy-safe public shares (`ExportRedactionOptions.PUBLIC_SAFE`):
- **`ExportRedactionOptions`**: Toggles `includeCatalogRefs`, `includeSourceRefs`, `includeDescriptions`, and `includeCatalogValuations` (JSON only), generates machine-readable `excludedFieldLabels(includeImages)` recorded in `ExportHeaderModel.excludedFields`, and suggests `public` / `redacted` filename suffixes via `filenameSuffix(...)`.
- **`ExportItemSanitizer.sanitizeBatch(...)` & `SanitizedExportBatch`**: Strips disallowed `details` keys and top-level catalog/source fields, returning sanitized items alongside `itemIdRemap`.
- **Opaque `src_omnix` UUID & Variant-Root Remapping**: When `includeSourceRefs = false`, items with blank or third-party-derived IDs (such as `"colnect"`) receive fresh opaque UUIDs under `dataSourceId = "src_omnix"`. Major, minor, and overprint variant-root links pointing to parents within the exported batch are remapped to the parents' exported opaque IDs, dangling variant links outside the batch are dropped, and `JsonExporter` applies `itemIdRemap` to set memberships (`ExportCollectibleSetMemberModel`) and exported valuations.
- **Isolated JSON `includeImages` Control**: In `JsonExporter`, `includeImages` operates independently of `ExportRedactionOptions`; disabling it clears `primaryImage`, `altImage`, `images`, and image-related `details` keys without forcing catalog/source redaction, and logs `"images"` in `header.excludedFields`.

---

## 6h. EZEntry Rapid Intake Subsystem (`ezentry`)

Located under `feature/inventory/domain/ezentry` and `feature/inventory/ui/ezentry` (plus `core/utils/DocumentScannerBridge.jvm.kt`), EZEntry decouples shorthand parsing, reference lookup, multi-channel image acquisition, and rapid submission:
- **Zero-Latency Domain Sanitizers (`IntakeSanitizer.kt`):** `CoinIntakeSanitizer`, `StampIntakeSanitizer`, `GeneralIntakeSanitizer`, and `IntakeSanitizerRegistry` normalize countries, non-Gregorian calendars (`BE`, `AH`, `SH`, `ROC`, `BC`, `ND`), pre-decimal UK denominations, and redundant title warnings.
- **Shorthand Query Engine (`IntakeQueryTokenizer.kt`):** Parses shorthand tokens (`gv`, `gvi`, `qe2`, `vic`, `2/6`, catalog codes) into ranked SQL queries over `reference_item_view`.
- **Pluggable Reference Resolvers (`CollectibleReferenceResolver.kt`):** `BritishCoinConcordanceResolver` (0ms offline UK coin specs) and `NumistaReferenceResolver` (Ktor REST v3 client tagging fetched external images as `ImageRightsStatus.THIRD_PARTY_RESTRICTED` in `images.rights_status`).
- **Four-Channel Specimen Capture & Workbench UI (`EZEntryDialog.kt`, `EZEntryViewModel.kt`, `EZEntrySubmitUseCase.kt`, `StorefrontCardPreview.kt`):** Supports multi-file drag-and-drop (`onExternalMultiImageDrop`), system clipboard paste, Wi-Fi camera `/camera?mode=clip&itemId=__ezentry__`, and SANE (`scanimage`) / Windows WIA (`powershell`) scanners, plus sticky `EZEntrySettingsExt` persistence.

---

## 6i. Four-App Omnix Commerce Ecosystem & Storefront Selling (`feature/storefront`)

Omnix Desktop integrates with the companion applications while maintaining clean process, GDPR/PII, and copyright boundaries:
1. **Omnix (`omnix`):** Offline Catalog & Warehouse Stockroom (`Storefront.sq`: `inventory_item_storefront`). Never stores customer emails, addresses, or commerce tables.
2. **Omnix BackOffice (`omnix-backoffice`):** Desktop/daemon commercial desk running a local HTTP server on `127.0.0.1:8090` (`backoffice.db`, immutable SKU trigger, PDF packing slips/invoices/thermal labels, Margin VAT reports, CMS authoring, real-time Storefront SSE sync).
3. **Omnix Storefront (`omnix-storefront`):** Self-hosted SvelteKit 5 + Drizzle/SQLite showcase, content-addressed SHA-256 image server, collector accounts/basket/checkout, and monotonic ULID `sync_events` queue.
4. **Omnix Pulse (`omnix-pulse`):** Read-only Android/iOS KMP monitor polling `/api/v1/pulse/health` using `omnix_pk_...` tokens.

Key `feature/storefront` primitives:
- **`SalesChannelRegistry`:** 3-tier resolution (live cached `/api/v1/adapters/capabilities` &rarr; `<ReferenceDataDir>/sales_channels.json` &rarr; bundled `files/reference_data/sales_channels.json`).
- **`StorefrontApiClient` & `BulkPublishStorefrontUseCase`:** Implements the resilient publish cascade (`Primary BackOffice URL :8090` &rarr; `Alternate Publish Queue URL ?mode=queue`), OFAC restricted-country auto-routing to `DIRECT`, `StorefrontPayloadBuilder.SENSITIVE_ATTRIBUTE_KEYS` redaction, and `/api/v1/listings/batch` submission.
- **`StorefrontSyncOrchestrator`:** Reconciles `ITEM_SOLD`, `ITEM_RESERVED`, `INQUIRY_RECEIVED` (`inventory_item_note`), and `LISTING_ERROR` events cleanly into `InventoryStatus`.
- **Deletion Guards:** `AppOrchestrator.getDatabaseDeletionLocks` blocks deleting `.db` workspaces containing `ACTIVE`, `RESERVED`, or `QUEUED` Storefront listings.

---

## 7. UI Best Practices & "God Files"

Because Jetpack Compose makes it incredibly easy to nest UI components, files can quickly balloon into 1000+ line "God Files" (e.g., combining a Screen, 4 Dialogs, and a BottomSheet into one file).

* **Rule:** If a component is a distinct structural piece—such as a `Dialog`, `BottomSheet`, a complex settings tab, or a panel section—it **must** be extracted into its own `.kt` file within a dedicated subpackage (e.g. `tabs` or `components`).
* **Settings Decomposition**: `SettingsScreen.kt` delegates across dedicated composables (`SettingsGeneralTab.kt`, `SettingsFinancialTab.kt`, `SettingsValuationTab.kt`, `SettingsStorefrontTab.kt`, `SettingsLocationsTab.kt`, `SettingsApisTab.kt`, `SettingsReportsTab.kt`, `SettingsReportTriggersTab.kt`, plus `CustomToolsSettingsPanel.kt`, `CustomScriptsSettingsPanel.kt`, and `TransformationRulesScreen.kt`).
* **Panel Decomposition**: `ColumnSettingsPanel.kt` delegates to modular subcomponents (`ColumnSettingsPanelHeader.kt`, `CardLayoutOptionsSection.kt`, `TableLayoutOptionsSection.kt`, `GalleryLayoutOptionsSection.kt`, `GalleryCaptionSelector.kt`, `ColumnSettingsFieldsSection.kt`).
* **Dialog Decomposition**: `SetSelectorChip.kt` delegates heavy modal browsing to the dedicated `SetPickerDialog.kt` component, maintaining clean separation of concerns.
* This improves readability, encourages reusability, minimizes recomposition scope, and keeps file sizes strictly under 300 lines.

### Toolbar Selector Visibility & Auto-Selection Heuristics
When configuring top-level filter chips in `CatalogTopAppBar` and `InventoryTopAppBar`:
1. **Container Scopes (`Category`, `Country`)**:
   - Gated by `size > 1`. When only 1 category or 1 country exists in the collection, the chip hides automatically because every item belongs to that single scope with no secondary alternative.
   - Auto-defaults to that single container when `size == 1`.
2. **Filter Subsets (`Section`, `Set`)**:
   - Gated by `isNotEmpty()`. Defining a single section (e.g., *King George VI*) or set (e.g., *1935 Jubilee*) creates **two** valid choices: *"All Sections / Sets"* vs. *"Section X / Set X"*.
   - Never auto-defaults to selecting the single section or set; selection defaults to `null` ("All") so items outside the subset (e.g., post-1952 stamps) remain visible and accessible.
3. **Large Set Catalog Management**:
   - `SetSelectorChip` groups sets under collapsible section headers via `SectionResolutionEngine` when "All Sections" is active.
   - Constrains dropdown heights (`heightIn(max = 480.dp)`) and surfaces `SetPickerDialog` with virtualized `LazyColumn` scrolling for large catalogs (≥ 15 sets).

---

## 8. External Tools & Decoupled Tool Interfaces

Omnix supports an extensible plugin architecture using a language-agnostic **Two-Way JSON Stdio Pipeline**. This design explicitly keeps heavy, specialized operations (like OpenCV image processing, ML grading, or web scraping) out of the Kotlin core, delegating them to independent scripts (e.g., Python, Rust, Node.js).

### Interface Segregation (`FileSystemManager`, `PlatformProcessLauncher`, `TemplateManager`)

To adhere to the Interface Segregation Principle (ISP), platform operations formerly united in a single God Object are decoupled into focused interfaces:
- **`FileSystemManager`**: Manages application directory paths (`getAppDir`, `getReferenceDataDir`, `getTemplatesDir`, `getGeneratedDir`, `getLayoutsDir`, etc.) and basic file existence.
- **`PlatformProcessLauncher`**: Platform-specific execution for launching external text editors, system web browsers, and CLI processes.
- **`TemplateManager`**: Resolves, discovers, and reads Omnix Page DSL `.omnix` template files from local config and bundled resources, operating internal-by-default in memory without requiring on-disk template files.
- **`ExternalToolsLauncher`**: High-level orchestrator implementing or delegating to these interfaces across JVM, Android, and iOS targets.

### The Pipeline Flow

1. **Invocation**: When a user selects a `LOCAL_PLUGIN` from the Omnix UI, `PlatformProcessLauncher` (implemented via `ProcessBuilder` on the JVM) spawns the target executable as a background subprocess.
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
  "success": true,
  "action": "UPDATE_ITEM",
  "updates": {
    "reference_item.details.color": "Intense Black",
    "catalogCode": "SG3"
  },
  "displayMessage": "Successfully identified via OpenCV",
  "errorMessage": null,
  "trigger_reports": [
    "WEB_SHOWCASE",
    "Self-Contained Web Showcase",
    "sys_rep_inventory_manifest"
  ]
}
```

#### Plugin Response Properties:
- **`action`**: Optional action instruction (`"UPDATE_ITEM"` for single item, or `"UPDATE_ITEMS"` with `bulkUpdates` dictionary).
- **`updates`**: Key-value map of catalog fields to update.
- **`bulkUpdates`**: Dictionary of `{ "<itemId>": { "<field>": "<value>" } }` when `action` is `"UPDATE_ITEMS"`.
- **`displayMessage`**: User-facing notification or status message.
- **`errorMessage`**: Error diagnostics if the plugin failed or experienced partial errors.
- **`trigger_reports`** (or camelCase **`triggerReports`**): Optional array of Report references. Can specify the report's programmatic **`code`** (e.g. `"WEB_SHOWCASE"`, `"INVENTORY_MANIFEST"`), user-facing **`name`** (e.g. `"Self-Contained Web Showcase"`), internal **`id`**, or an object specifying custom parameters: `{"report": "WEB_SHOWCASE", "parameters": {"redact_financials": false}}`. Reports must have **Allow execution from plugins** enabled in their Trigger settings.
- **`report_parameters`** (or camelCase **`reportParameters`**): Optional dictionary of parameters applied globally to all triggered reports in `trigger_reports`.

#### Lifecycle Hook Environment Variables & Tokens:
When Omnix executes a plugin triggered by an application domain event (e.g. `ON_ITEM_UPDATED`, `ON_IMAGE_CHANGED`, `ON_BACKUP_COMPLETED`), Omnix provides the following environment variables to the child process:
- `OMNIX_EVENT_NAME`: The canonical event identifier (e.g. `ITEM_UPDATED`, `ITEM_IMPORTED`, `IMAGE_CHANGED`, `REPORT_COMPLETED`, `BACKUP_COMPLETED`).
- `OMNIX_HOOK_NAME`: The lifecycle hook identifier (e.g. `ON_ITEM_UPDATED`).
- `OMNIX_ITEM_ID`: Target item ID (for `ITEM_UPDATED`, `ITEM_IMPORTED`).
- `OMNIX_CATEGORY_ID`: Optional category ID (for `ITEM_UPDATED`, `ITEM_IMPORTED`).
- `OMNIX_REPORT_ID`, `OMNIX_OUTPUT_PATH`, `OMNIX_REPORT_SUCCESS`: Report run details.
- `OMNIX_BACKUP_PATH`, `OMNIX_BACKUP_SIZE`: Database snapshot details.

Additionally, tool argument strings support `{event}`, `{event_name}`, `{hook}`, `{hook_name}`, and `{item_id}` token substitution (e.g. `script.py --event {event} --item {item_id}`).

### Bundled Core Plugins (`composeResources/files/plugins/`)
To eliminate manual setup friction, core plugins are bundled directly inside the application binary in `shared/src/commonMain/composeResources/files/plugins/` along with a declarative `manifest.json`.

1. **Auto-Extraction:**
   On application startup, `BundledPluginsManager` checks `Documents/Omnix/Config/Plugins/` and extracts any missing plugin files.
   If a user customizes their scripts, `BundledPluginsManager` will not overwrite them unless explicitly requested via **"Restore Default Files"**.
2. **1-Click UI Installation:**
   In **Settings > Tools & Plugins**, users can click **"Plugin Library"** and click **Enable** on any bundled plugin (e.g. Visual Image Search, Image Feature Indexer, Event Hook Tester, Coin/Stamp Data Sanitizer) with executable, arguments, and lifecycle hooks pre-configured.
3. **Bundled Core Suite (`manifest.json` vs. Additional Extracted Utilities):**
   - *Registered for 1-click install via `manifest.json` (18 built-in plugins):*
     - **`builtin_coin_sanitizer`** (`coin_sanitizer_plugin.py` / `coin_sanitizer.py`, `ON_ITEM_UPDATED`): Standardizes messy coin titles, denomination typos, GB monarch/specialty sections, and pre-decimal face values.
     - **`builtin_stamp_sanitizer`** (`stamp_sanitizer_plugin.py` / `stamp_sanitizer.py`, `MANUAL`): Cleans stamp titles into Subject/Additional Text, strips leaked grades/catalog codes, and normalizes perforations, colors, and pre-decimal face values.
     - **`builtin_catalog_enricher`** (`enrich_catalog.py`, `MANUAL`): Enriches coins with Spink, KM#, and Numista N# catalog codes and technical specifications via offline concordances and the Numista API.
     - **`builtin_event_hook_tester`** (`event_hook_tester.py`, `ON_ITEM_UPDATED`): Diagnostic tool for testing reactive event hooks.
     - **`builtin_image_indexer`** (`image_indexer.py`, `ON_IMAGE_CHANGED`): OpenCV feature extractor computing DCT pHash, dHash, HSV histograms, and ORB descriptors.
     - **`builtin_image_exporter`** (`image_exporter.py`, `ON_IMAGE_CHANGED`): SHA-256 deduplicated image exporter with conflict policies.
     - **`builtin_sample_plugin`** (`samples/sample_plugin.py`, `MANUAL`): Starter stdin/stdout JSON plugin template.
     - **`builtin_react_exporter`** (`react_exporter.js`, `REPORT_EXPORTER`): Compiles report ASTs into standalone `.tsx` components.
     - **`builtin_sync_listing_valuations`** (`sync_listing_valuations.py`, `MANUAL`): Syncs Storefront asking prices into inventory current valuations while respecting locked items and appending valuation history.
     - **`builtin_catalog_page_extractor`** (`catalog_page_extractor.py`, `BASELINE_EXTRACTOR`): Cleans photographed catalog pages and extracts state catalog baselines using Vision AI.
     - **`builtin_ebay_sold_search`** (`ebay_sold_search.py`, `MANUAL`): Builds grouped eBay Sold Boolean OR searches from active Catalog/Inventory results.
     - **7 OMC Market-Comps Converters (`OMC_EXTRACTOR`):** `builtin_upa_to_omc` (`upa_to_omc.py`), `builtin_ebay_to_omc` (`ebay_to_omc.py`), `builtin_san_to_omc` (`san_to_omc.py`), `builtin_delcampe_to_omc` (`delcampe_to_omc.py`), `builtin_numisbids_to_omc` (`numisbids_to_omc.py`), `builtin_sixbid_to_omc` (`sixbid_to_omc.py`), and `builtin_csv_to_omc` (`csv_to_omc.py`).
   - *Also extracted to `Documents/Omnix/Config/Plugins/` for manual **Settings > Tools & Plugins > Add Tool** registration:* `image_search_bridge.py`, `british_penny_fix.py`, and `pre_decimal_converter.py`.

### Catalog Enrichment Engine (`tools/enrich_catalog.py`)

A high-performance, respectful catalog enrichment tool designed to flesh out sparse catalog records (such as migrated e-commerce inventory) with official catalog numbers (Spink, KM#) and technical specifications (composition, weight, diameter, edge, shape, mintage).

#### Architecture & Design Principles
1. **Specimen Deduplication:** Groups items by `(Country, Denomination, Year)` into distinct coin types before making any external queries. In a 16,000-specimen store, this reduces external queries from 16,000 to ~1,200 unique types.
2. **Dual-Tier Resolution:**
   - **Tier 1 (Instant Offline Concordance):** Built-in concordance for standard British coinage (Victoria through Elizabeth II: Half Crowns, Florins, Shillings, Sixpences, Pennies) with Spink, KM#, weight, diameter, and composition. Zero network overhead.
   - **Tier 2 (Polite Numista REST API):** Queries Numista's `/types` API when `--api-key` (or `NUMISTA_API_KEY`) is set.
3. **Polite Server Pacing & Jitter:** Enforces configurable delays (e.g. 2.0s with ±0.4s random jitter) to prevent bursting and Cloudflare/WAF throttling.
4. **Persistent Local Disk Cache:** Caches all remote queries permanently in `~/.cache/omnix/numista/`. No coin type is ever queried from the network more than once.
5. **Circuit Breakers & Exponential Backoff:** Automatically handles HTTP 429 (`Retry-After`) and pauses remote calls upon 3 consecutive network failures.
6. **Execution Modes:**
   - `--mode dry-run`: Simulates matching and prints proposed catalog numbers and specs without touching SQLite.
   - `--mode polite`: Standard rate-limiting (2.0s delay).
   - `--mode gentle`: Extra conservative background rate-limiting (5.0s delay).
   - `--mode fast`: Rapid execution (0.8s delay).
   - `--offline-only`: Strictly offline concordance and disk cache lookups (0 network calls).

```bash
# Preview British coin matches
python3 tools/enrich_catalog.py --db ~/Documents/Omnix/Data/Databases/coins.db --country "Great Britain" --mode dry-run

# Run offline enrichment on George VI coins
python3 tools/enrich_catalog.py --db ~/Documents/Omnix/Data/Databases/coins.db --country "Great Britain" --section "George VI" --offline-only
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

### Subprocess Lifecycle & ProcessRegistry

To prevent external tools, background scripts, or custom plugins from becoming orphaned zombie processes when Omnix exits:
* **`ProcessRegistry`** (`org.edranor.omnix.core.utils.ProcessRegistry`): A thread-safe process registry that tracks all active child OS processes spawned via `launchCommand` and `executePlugin`.
* **Auto-Deregistration**: Whenever a child process exits naturally, `ProcessHandle.onExit()` automatically removes it from the active registry.
* **Graceful & Forceful Termination (`terminateAll`)**:
  - Sends a graceful `SIGTERM` (`process.destroy()`).
  - Waits up to a configurable grace period (default: 1,000 ms).
  - Automatically escalates to `destroyForcibly()` if the subprocess fails to shut down.
* **Shutdown Hooks**: Wired directly into both:
  1. Window close and application exit events (`onCloseRequest`, `onExitRequested` in Compose Desktop `Main.kt`).
  2. The JVM shutdown hook (`Runtime.getRuntime().addShutdownHook`), ensuring child processes are terminated even if the parent process receives terminal `SIGINT` (Ctrl+C) or `SIGTERM`.

### Multi-Process SQLite Concurrency

Omnix databases are configured for concurrent multi-process access to enable external scripts, background indexers, and companion plugins to interact with `omnix.db` simultaneously:
* **Write-Ahead Logging (`PRAGMA journal_mode = WAL;`)**: Ensures readers never block writers and writers never block readers. Background plugins can stream image blobs or write feature vectors without causing UI stuttering or freezes.
* **Busy Timeout (`PRAGMA busy_timeout = 30000;`)**: Configured on initialization in `DatabaseMigrationManager` so that if two processes write at the same millisecond, SQLite automatically waits and retries for up to 30,000 ms rather than failing with `SQLITE_BUSY`.
* **Clean Driver Teardown**: The active SQLite driver connection (`appOrchestrator.closeDatabase()`) is explicitly closed upon application exit and JVM shutdown to release file handles cleanly.

### Event-Driven Plugin Hooks (`OmnixEventBus` & `PluginHookCoordinator`)

Omnix supports reactive, lifecycle-driven execution of internal actions and external plugins/tools via a centralized event bus:

* **`OmnixEventBus`** (`org.edranor.omnix.core.events.OmnixEventBus`): Central reactive in-memory event bus providing a `SharedFlow<OmnixEvent>`.
* **`ToolHook`** (`org.edranor.omnix.core.domain.tools.ToolHook`): Configured per `CustomTool` (9 hook values):
  - `MANUAL`: Default behavior, triggered explicitly by user action via toolbar or context menu.
  - `ON_IMAGE_CHANGED`: Registered to execute automatically in the background when catalog images change.
  - `ON_ITEM_IMPORTED`: Registered to execute when new catalog reference items are created or ingested.
  - `ON_ITEM_UPDATED`: Registered to execute when catalog reference items are modified.
  - `ON_REPORT_COMPLETED`: Registered to execute when reports or static website bundles finish generating.
  - `ON_BACKUP_COMPLETED`: Registered to execute when database backups are written.
  - `REPORT_EXPORTER`: Invoked as an external report output format exporter plugin.
  - `BASELINE_EXTRACTOR`: Invoked to extract catalog valuation baselines from a catalog page image via CLI IPC.
  - `OMC_EXTRACTOR`: Invoked to preprocess auction/marketplace files into an Omnix Market Comps (OMC) JSON feed via CLI IPC.
* **Data-Driven Hook Registry (`composeResources/files/tools/lifecycle_hooks.json`)**:
  - The available lifecycle hooks, human-readable labels, and explanatory descriptions are loaded dynamically via `LifecycleHookRegistry` (`Res.readBytes("files/tools/lifecycle_hooks.json")`), allowing hook metadata and documentation to remain completely data-driven.
* **`PluginHookCoordinator`** (`org.edranor.omnix.core.domain.tools.PluginHookCoordinator`):
  - Listens to `OmnixEventBus` and filters for relevant events.
  - **Debouncing**: Coalesces rapid event bursts (such as bulk imports or multi-image drops) with a configurable debounce window (default: 1,500 ms) so external indexers/plugins are invoked once per batch rather than per item.
  - Passes the active database file path (and contextual IDs like item IDs or report paths) to the invoked plugin.
  - Lifecycle is bound to the application window (`DisposableEffect` in `App.kt`).

#### Generated Domain Lifecycle Events (`OmnixEvent`)

All domain events implement the `OmnixEvent` sealed interface (`omnix-core/src/commonMain/kotlin/org/edranor/omnix/core/events/OmnixEvent.kt`). The following events are fired across the application:

| Event Signature | Emitted By | Trigger Description |
| :--- | :--- | :--- |
| `ImageChanged(hash, refItemId?, invItemId?)` | `ImageRepository` | Reference or specimen image added, replaced, or imported |
| `ItemImported(itemId, categoryId?)` | `ReferenceItemsRepository` | New catalog reference item created or imported |
| `ItemUpdated(itemId, categoryId?)` | `ReferenceItemsRepository` | Catalog reference item details or metadata modified |
| `InventoryItemAcquired(invId, refItemId?, price?, locationId?)` | `InventoryRepository` | Specimen added to inventory or converted to `OWNED` |
| `InventoryStatusChanged(invId, prevStatus?, newStatus)` | `InventoryRepository` | Status changed (`OWNED`, `WANTED`, `IN_TRANSIT`, `SOLD`, `TRADED`) |
| `InventoryItemDisposed(invId, salePrice?, saleDate?, gainLoss?)` | `InventoryRepository` | Inventory item sold or traded with realized gain/loss |
| `ItemLocationChanged(invId, oldLocationId?, newLocationId)` | `InventoryRepository` | Specimen moved to a different storage location or binder |
| `ReportCompleted(reportId, outputPath, success, error?)` | `GenerateReportUseCase` | Single report or SSG directory bundle completed |
| `ImportBatchCompleted(dataSource, count, hasErrors)` | `OmnixJsonImporter` | Batch ingestion completed (Colnect CSV, JSON, spreadsheet) |
| `BulkImagesImported(totalImagesCount, matchedItemsCount)` | `BulkImportPreviewDialog` | Bulk image discovery and matching completed |
| `DatabaseBackupCompleted(backupFilePath, fileSizeBytes)` | `AppOrchestrator` | 1:1 SQLite database backup snapshot written |

#### Event Chaining & Automation Examples

Domain events enable declarative chaining of internal use cases and external tools:
- **Catalog Update &rarr; SSG Build &rarr; Remote Publish**:
  1. A collector updates reference items &rarr; `ItemUpdated` fires.
  2. Automation triggers `GenerateReportUseCase` for an Astro/Hugo web bundle &rarr; `ReportCompleted(outputPath)` fires.
  3. External plugin hooked to `ReportCompleted` executes `rsync` or AWS S3 upload script to publish the rendered static website.
- **Bulk Image Import &rarr; Background Visual Feature Indexing**:
  1. User runs Bulk Image Import &rarr; `BulkImagesImported` / `ImageChanged` fires.
  2. `PluginHookCoordinator` debounces image bursts and invokes a local Python / OpenCV visual similarity indexing plugin with the database path.


## 9. Modern Query Building & Search Infrastructure (`DynamicQueryBuilder`)

The catalog querying system provides type-safe, dynamic SQL generation without brittle string concatenation:

### Declarative Column Registry (`QueryColumnRegistry`)

Omnix replaces hardcoded `when` blocks with a centralized, declarative `QueryColumnRegistry`.
- Each `QueryColumnMapping` pairs an SQL column expression (or SQLite JSON extraction expression) with all recognized aliases (e.g., `country_name` maps to `["country", "country.name", "country_name", "country name"]`, and `id` maps to `["id", "uuid", "item_id", "item_uuid"]`).
- `DynamicQueryBuilder` queries `QueryColumnRegistry.resolveColumn(token)` to resolve any user or UI filter token to its exact SQL expression.

### Query Parsing & Dynamic SQL Generation

The query parsing and SQL generation pipeline supports robust, parameter-bound filtering across both catalog and inventory:
- **`QueryParser`**: Parses text queries into AST expressions (`QueryExpr.And`, `QueryExpr.Or`, `QueryExpr.Condition`, `QueryExpr.TextSearch`). Supports set membership expressions: `field IN (val1, val2)` and `field NOT IN (val1, val2)`.
- **`DynamicQueryBuilder`**: Converts AST expressions into SQLite `WHERE` clauses with positional `?` binds:
  - `IN`: Emits `column IN (?, ...)` or `column IN (NULL)` for empty lists.
  - `NOT IN`: Emits `(column NOT IN (?, ...) OR column IS NULL)` to uphold SQL 3-valued logic and prevent silently dropping rows with `NULL` column values. Emits `1=1` for empty exclusion lists.
  - Inverted comparisons (`!=`, `<>`, `NOT LIKE`): Wrapped with `OR column IS NULL` safeguards.

### Ad-Hoc Exclusions & Search Builder Integration

- **`QueryExclusionHelper`**: Centralized utility for managing row-level exclusions from active search queries:
  - `appendExclusion(query, itemId)`: Merges item IDs into existing `id NOT IN (...)` clauses (case-insensitively deduplicating) or appends a new clause with `AND`.
  - `removeExclusion(query, itemId)`: Removes the ID on undo actions, cleanly removing the entire exclusion clause and connecting `AND` operators when no IDs remain.
- **`SearchBuilderHelper`**: Centralized bidirectional mapper between AST query expressions and the visual Search Builder UI (`AdvancedSearchDialog`):
  - `getFieldGroups(...)`: Returns mapped entity-to-field structures including `id`, standard fields, and dynamic schema fields.
  - `parseQueryToConditions(query, fieldGroups)`: Flattens AST trees into linear `SearchCondition` rows, recognizing field aliases and list operators (`IN`, `NOT IN`).
  - `buildQueryString(conditions, fieldGroups)`: Reconstructs canonical query strings with proper list formatting and quotation escaping.

### Strongly-Typed Domain Enums

Domain enums eliminate magic strings throughout search, routing, and autocompletion:
- **`VariantType`**: Replaces raw string literals (`"major"`, `"minor"`, `"overprint"`) with a typed enum (`VariantType.MAJOR`, `VariantType.MINOR`, `VariantType.OVERPRINT`), providing exhaustive `when` matching across variant queries and badge renderers.
- **`AutocompleteSource`**: Replaces hardcoded dictionary keys with a typed enum representing autocompletion data providers (`COUNTRY`, `PUBLISHER`, `DENOMINATION`, etc.).

---

## 10. Code Quality, Testing & CI/CD

Omnix enforces strict static analysis and testing to maintain a pristine, regression-free codebase.

* **Ktlint:** Enforces official Kotlin styling rules. Run `./gradlew ktlintFormat` to automatically fix spacing and style violations, or `./gradlew ktlintCheck` to verify.
* **Detekt:** Analyzes the code for code smells and complexity. Run `./gradlew detekt`.
* **Automated Unit Tests:** Extensive automated unit test suites (3,200+ Kotlin tests across 350+ test files) cover domain models, use cases, viewmodels, SQLDelight queries, and serialization. Run all checks via:
  ```bash
  ./gradlew check
  ```
  Or run the JVM test suites directly:
  ```bash
  ./gradlew :omnix-core:jvmTest :shared:jvmTest :desktopApp:test
  ```
* **Pre-Release System Test Checklist:** Prior to merging major features, tagging release versions, or publishing builds, follow the standardized manual test verification procedures in [SYSTEM_TEST_CHECKLIST.md](SYSTEM_TEST_CHECKLIST.md). It outlines a fast 12-step sequential smoke test (covering data import, images, search, datasets, sets, export, and clean database recreation) and a full release audit.

---

## 11. Layouts and Blueprints Architecture

Omnix allows users to dynamically configure their grid, list, card, and item details views by adjusting columns, fields, sections, and spacers. Layouts have a fine-grained scope: Catalog grids, Inventory grids, Catalog item details, and Inventory item details are completely separated and independently configured.

### The 3-Tier Fallback Hierarchy

The architecture uses a strict 3-tier fallback system to determine what layout configuration is applied to a category:

1. **Local DB Overrides (Tier 1):** The user's active session layout tweaks (e.g., column reordering, adding sections, hiding fields) are saved to the local SQLite database (`system_settings` table) via `LayoutSettingsManager`. **This takes absolute precedence.** Once a user modifies a layout in the app, their Local DB override is used forever for that category and scope.
2. **External Custom Blueprints (Tier 2):** If no local DB override exists (which happens when a **new category is created** or the user explicitly clicks "Reset to Blueprint"), `LayoutDefaultsManager` checks the external `~/Documents/Omnix/Config/Layouts/` folder for a user-provided `<category>_layouts.json` file.
3. **Dynamic Factory Blueprints (Tier 3):** If no external JSON file is present in the Layouts directory, the system safely falls back to canonical JSON blueprints loaded dynamically from `shared/src/commonMain/composeResources/files/blueprints/` via `BundledResources.readBytes` (backed by Compose `Res.readBytes` in UI apps and JVM classpath resources in headless `:omnix-core`) and mapped in `SysCategoryDefaults.FACTORY_LAYOUT_BLUEPRINTS` (e.g. `STAMPS_LAYOUT_BLUEPRINTS`, `COINS_LAYOUT_BLUEPRINTS`, `BANKNOTES_LAYOUT_BLUEPRINTS`, and `GENERIC_LAYOUTS`).

*Note: Layout blueprints (Tiers 2 & 3) are ONLY invoked to seed the layout upon initial category creation or explicit reset. After that, any user tweaks are saved to Tier 1 and shadow the blueprints.*

### Smart Fallback Merging (`LayoutDefaultsManager`)

If an external `<category>_layouts.json` blueprint exists but is missing specific scopes (for example, it customizes `CATALOG_DETAILS` but omits `CATALOG_LIST_CARD`), `LayoutDefaultsManager` automatically performs a smart merge:
- It preserves the user's custom scopes.
- It backfills any missing or empty scopes directly from the factory blueprints (`SysCategoryDefaults.FACTORY_LAYOUT_BLUEPRINTS`).
- If the blueprint's schema definition is missing or empty, it populates it with the matching category default schema embedded directly in the canonical blueprint (`FACTORY_LAYOUT_BLUEPRINTS` or `GENERIC_LAYOUTS`).

### Default Schemas and Columns

The layout architecture relies on three primary files:

1. **`SysCategoryDefaults.kt` (`omnix-core/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt`)**
   
   - **`COINS_LAYOUT_BLUEPRINTS`, `STAMPS_LAYOUT_BLUEPRINTS`, `BANKNOTES_LAYOUT_BLUEPRINTS`, `GENERIC_LAYOUTS`**: JSON layout blueprints loaded dynamically from `composeResources/files/blueprints/` providing canonical UI layout templates (for table, card, gallery, and detail views) and embedded `schemaDefinition` field arrays.
   - **`FACTORY_LAYOUT_BLUEPRINTS`**: Maps category IDs (`"coins"`, `"stamps"`, `"banknotes"`) to their dynamic layout blueprints.

2. **`CoreSchemaManager.kt` (`omnix-core/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/CoreSchemaManager.kt`)**
   
   - Defines `DEFAULT_SCHEMA`, outlining the strict static properties that every item must have (e.g., `image`, `title`, `country`, `issue_year`, `category`).

3. **`TableColumn.kt` (`omnix-core/src/commonMain/kotlin/org/edranor/omnix/ui/components/table/TableColumn.kt`)**
   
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

---

## 13. Templated Reporting Engine & Static Website Creator (`feature/reports`)

Omnix features a unified, template-driven reporting and publishing architecture split across `:omnix-core` (domain models, ODSL AST builders, text/HTML/CSV/JSON/Markdown emitters, `BuiltInReports`, `StarterReportTemplates`, and `ReportsRepository` / `ReportsRepositoryImpl` under `omnix-core/src/commonMain/kotlin/org/edranor/omnix/feature/reports/`) and `:shared` (`GenerateReportUseCase`, `DirectPdfReportEmitter`, `DirectPdfGenerator`, `ReportsViewModel`, and Compose UI screens/dialogs under `shared/src/commonMain/kotlin/org/edranor/omnix/feature/reports/`). This system decouples presentation formatting from underlying data structures, allowing both document generation (PDF/HTML/CSV) and full static website publishing via the same pipeline.

### Domain Models (`ReportModels.kt`)
- **`ReportDefinitionModel`**: Represents templates stored in SQLite (`report_definition` and `report_definition_view`):
  - `id`: Unique identifier (UUID or deterministic system IDs like `sys_rep_valuation_insurance`).
  - `code`, `name`, `description`, `categoryId`: Programmatic code, human-readable title, description, and category filtering scope.
  - `templateContent`: Omnix DSL (ODSL) script string.
  - `filterId` / `datasetId`, `queryOverride`, `sortQuery`: Saved filter reference, optional custom query override (e.g., `status = WANTED`), and default sort order.
  - `reportType`, `targetType`, `targetSetId`, `targetPageSetId`: Report classification and target scope (`GLOBAL`, `SET`, `ALL_SETS`, `PAGE_SET`).
  - `outputFormat` & `supportedFormats`: Default `ReportOutputFormat` (`HTML`, `CSV`, `MARKDOWN`, `JSON`, `PDF`, `TEXT`, or `PLUGIN`) and curated supported formats.
  - `parametersSchema`: JSON schema string storing template parameters and curated format configuration. Key properties include `supported_formats` (a JSON array of format keys such as `["PLUGIN:builtin_react_exporter", "HTML", "PDF"]`, where the first item acts as the default format).
  - `executionMode`: `ReportExecutionMode.SINGLE_FILE` vs `ReportExecutionMode.DIRECTORY_BUNDLE`.
  - `isSystem`: Boolean flag protecting built-in factory templates from accidental deletion.
- **`ReportFormatDescriptor`**: Encapsulates a selectable format representation for UI and execution:
  - `id`: Unique format key (e.g., `"HTML"`, `"PDF"`, `"PLUGIN:builtin_react_exporter"`).
  - `coreFormat`: Non-null `ReportOutputFormat` when backed by a built-in core format.
  - `pluginTool`: Non-null `CustomTool` when backed by an external plugin exporter (exposing convenience properties `isPlugin` and `pluginId`).
  - `displayName`: Human-readable format name displayed in selectors.
  - `extension`: Resolved file extension (e.g., `.html`, `.pdf`, `.tsx`, `.json`).
  - `description` & `category`: Helper text and `ReportFormatCategory` grouping.
- **`ReportExecutionResult`**: Encapsulates `report`, `renderedContent`, `outputFormat`, `executionMode`, `generatedFilePath`, `generatedDirectoryPath`, `itemCount`, and `generatedAt` timestamp.

### Pre-Seeded Built-In Templates (`BuiltInReports.kt`)
Omnix comes pre-seeded with **15** production-ready templates (`BuiltInReports.ALL_SYSTEM_REPORTS`) written in Omnix DSL (`.omnix`). Template scripts and supporting presentation shells/themes are stored as compile-time assets in `shared/src/commonMain/composeResources/files/reports/` (with user override support in `Documents/Omnix/Config/reports/`):
1. `WEB_SHOWCASE_HTML`: Self-contained, responsive dark/light grid showcase with client-side search and an interactive lightbox.
2. `ASTRO_WEB_BUNDLE_MD`: Astro/Hugo static site generator directory bundle producing per-item Markdown files with YAML frontmatter, bundled image binaries, and `site.json`.
3. `VALUATION_INSURANCE_HTML`: Comprehensive valuation schedule with category summaries and replacement cost totals.
4. `LOCATION_AUDIT_HTML`: Print-ready physical inventory audit sheet with checkboxes and storage location bins.
5. `WANTLIST_HTML`: Acquisition target sheet filtering items where `status = WANTED`.
6. `FINANCIAL_PERFORMANCE_HTML`: Capital gains and disposition accounting schedule with percentage return metrics.
7. `FULL_INVENTORY_MANIFEST`: Unified complete inventory manifest export supporting CSV, JSON, and plain text output (consolidating and replacing the deprecated `FULL_INVENTORY_CSV` and `FULL_INVENTORY_JSON` definitions).
8. `INTERACTIVE_DIGITAL_EXHIBIT_HTML`: Compiles digital Page Sets into responsive web exhibits with high-resolution image viewing.
9. `CERTIFIED_REGISTRY_HTML`: Specialized census registry for third-party graded specimens (PCGS, NGC, PSE, PMG).
10. `DUPLICATES_TRADERS_HTML`: Surplus copy inventory sheet with condition grades, asking prices, and bourse trade checkboxes.
11. `COLLECTION_DASHBOARD_HTML`: Executive collection KPI dashboard with portfolio metrics, Top 10 Crown Jewels, and country/grade share charts.
12. `LOCATION_INDEX_SHEET_HTML`: Compact physical binder insert sheet formatted for standard A4/Letter front sleeve inserts.
13. `COMPLETION_CHECKLIST_HTML`: Chronological catalog checklist tracking set completion percentage and missing items.
14. `TAX_DISPOSITION_HTML`: Capital gains compliance and disposition schedule calculating cost basis and net profits.
15. `STOCK_BOOK_LABELS_HTML`: Formatted row and pocket labels for physical stockbooks and dealer trays.

### Starter Boilerplates (`StarterReportTemplates.kt`)
To assist collectors authoring new reports, Omnix provides format-tailored starter ODSL templates in `StarterReportTemplates`:
- Generates clean, idiomatic ODSL scripts configuring document titles, KPI summaries, and structured tables or galleries.
- Clicking **"Insert Boilerplate"** in the editor populates a syntax-correct baseline tailored to the selected output format.

### Domain Use Case (`GenerateReportUseCase.kt`)
The generation pipeline coordinates data aggregation, query filtering, privacy sanitization, and AST-driven multi-format emission:
1. **Query Filtering & Resolution**: Evaluates `filterId` / `queryOverride` and `sortQuery` against the active dataset or category using `QueryColumnRegistry` (mapping `inventory_status`, `location`, `status`, etc.).
2. **Privacy Filtering & Sanitization**: When generating public web showcases, the use case automatically redacts sensitive collector metadata:
   - Private storage locations are cleared.
   - Acquisition costs (`purchase_price`, `cost_additional`, `total_cost`) are omitted.
   - Acquisition sources (`acquired_from`), seller notes, and serial numbers are stripped.
3. **AST Construction & Multi-Format Emission**:
   - Parses the ODSL template via `OmnixReportAstBuilder` into a canonical `OmnixReportAst`.
   - Dispatches to specialized in-process emitters for standard formats: `HtmlReportEmitter`, `CsvReportEmitter`, `MarkdownReportEmitter`, `JsonReportEmitter`, `DirectPdfReportEmitter` (backed by `DirectPdfGenerator` / Apache PDFBox), and `TextReportEmitter`.
   - Dispatches directly to external `REPORT_EXPORTER` plugins when `outputFormat == ReportOutputFormat.PLUGIN`.
   - Employs `ReportPresentationManager` to wrap rendered HTML fragments in customizable presentation shells and themes (`composeResources/files/reports/shells/` and `composeResources/files/themes/`).
4. **External Plugin Exporter Execution**:
   - External tools registered with `hook = "REPORT_EXPORTER"` (such as the bundled React TSX component generator) serve as report format targets.
   - `GenerateReportUseCase` serializes the AST with `JsonReportEmitter().emit(ast)` and invokes `externalToolsLauncher.executePlugin(...)`, piping the AST JSON into `stdin` and appending `--out <targetFilePath>` if `--out` is not already present in the tool's argument template.
   - If the plugin writes directly to `--out`, Omnix verifies the output file; otherwise non-status `stdout` content is written to the target path. File extensions are resolved dynamically from the tool definition's `outputExtension` (e.g., `.tsx`), with fallback inheritance for bundled plugins.
5. **Execution Modes**:
   - **`SINGLE_FILE`**: Writes the rendered content directly to `Documents/Omnix/Data/Generated/<slug>.<ext>`.
   - **`DIRECTORY_BUNDLE`**: Creates a dedicated subfolder (`<slug>_bundle/`), writes individual documents with YAML frontmatter, exports specimen images into `images/`, and writes an aggregated `site.json` manifest.
6. **Robust Error Handling**: Catches syntax, execution, and emission exceptions, returning clean `Result.failure(e)` instances to prevent application crashes.

### Presentation & UI Layer
- **`ReportsRepository` & `ReportsRepositoryImpl`**: Exposes reactive flows from SQLDelight queries, manages seeding of built-in templates, and handles custom template CRUD.
- **`ReportsViewModel`**: Manages template filtering by category, search queries, report execution, preview states, and dialog visibility. Automatically sorts reports by category group (`ReportType.ordinal`) and alphabetically by name (`compareBy({ it.reportType.ordinal }, { it.name.lowercase() })`).
- **`ReportsScreen.kt`**: Material 3 dashboard rendering grouped report sections (`ReportGroupHeader`) with item counts and divider lines, accompanied by Run, Configure & Run, Edit Template, Duplicate, and Delete actions.
- **`RunReportDialog.kt`**: Execution modal with dataset override selector, curated format switcher (with runtime format override), generated file details, edit action (launches configured internal or external text editor), Open in Browser, Open Containing Folder, and Save As. Eliminates eager execution on dialog open.
- **`ReportTemplateEditorDialog.kt`**: Dedicated ODSL template editor supporting syntax editing, format-tailored boilerplate insertion, interactive template variable cheat sheet popup, and native file import/export.
- **`ReportEditorDialog.kt`**: Dialog for configuring report metadata, execution mode, category association, and curated supported formats (with interactive reordering and plugin exporter selection).
- **`ReportTemplateFilePicker.kt`**: Multiplatform `expect`/`actual` helper providing native `FileDialog` on Desktop JVM and stubbed launchers for mobile.
- **`ReportEditorScrollbar.kt`**: Multiplatform `expect`/`actual` helper providing desktop vertical scrollbars while seamlessly supporting mobile touch scrolling.

---

## 14. Visual Image Indexing & Similarity Search Engine

Omnix includes an integrated, high-performance visual similarity search system designed to rapidly identify unknown collectibles (such as stamps, coins, or banknotes) from a digital photo or mobile camera scan.

```mermaid
flowchart TD
    subgraph Capture & Query ["Query Ingestion (Native / Embedded Camera)"]
        RawImage["User Photo / Scan (File Picker or /camera QR Bridge)"] --> SegmentQuery["Adaptive Item Segmentation (Otsu & Variance)"]
        SegmentQuery --> AutoOrient["Baseline Deskew / Auto-Orientation"]
        AutoOrient --> ExtractQuery["Extract pHash, dHash, HSV Color Hist, Packed ORB"]
    end

    subgraph SearchEngine ["Similarity Search Engine (Kotlin Multiplatform)"]
        ExtractQuery --> FetchIndex["Load Catalog Signatures from image_index"]
        FetchIndex --> FilterAspect["Aspect Ratio Tolerance Filter (±30%)"]
        FilterAspect --> PopcntHash["Fast 64-bit POPCNT Hamming Distance"]
        PopcntHash --> RestrictPool["Rank & Restrict to Top 25 Candidates"]
        RestrictPool --> HistSim["Cosine HSV Color Histogram Distance"]
        RestrictPool --> OrbMatch["ORB Matching (Lowe's Ratio + Early Saturation @ 25)"]
        OrbMatch --> SpatialCheck["Spatial Verification (Translation Consensus Inliers)"]
        SpatialCheck --> BlendScore["Composite Weighted Score"]
    end

    subgraph UI ["Compose Multiplatform Presentation"]
        BlendScore --> RankedResults["VisualSearchResultsDialog (Ranked Matches & Item Links)"]
    end
```

### Architecture & Processing Pipeline
1. **Background Indexer (`image_indexer.py`)**: Standalone Python utility triggered automatically on `ON_IMAGE_CHANGED` (or via manual `--sync` / `--reindex`). Extracts perceptual signatures and stores them in the SQLite `image_index` table.
2. **Native Visual Search (`NativeVisualSearchUseCase.kt`)**: High-performance pure Kotlin usecase utilizing `PerceptualHashCalculator` (`JvmPerceptualHashCalculator` or Python fallback) to extract multi-orientation perceptual hashes and color distributions directly in-process without spawning external shell processes for search queries.
3. **Similarity Search Engine (`ImageSimilaritySearchEngine.kt`)**: Pure Kotlin Multiplatform matching engine that evaluates candidate catalog items in under 15ms using native 64-bit hardware POPCNT bit-twiddling and spatial geometric consistency verification.
4. **Presentation Dialog (`VisualSearchResultsDialog.kt`)**: Compose UI dialog rendering the captured query image side-by-side with ranked catalog matches, percentage similarity meters, and one-click navigation to item detail screens.

### Feature Extraction & Representation
For each indexed image, the following visual signatures are extracted:
- **64-bit DCT Perceptual Hash (`phash`)**: Frequency-domain DCT hash invariant to minor contrast variations and compression artifacts.
- **64-bit Gradient Difference Hash (`dhash`)**: Spatial gradient hash tracking relative horizontal luminance gradients.
- **64-bin 3D HSV Color Histogram (`color_hist`)**: Normalized 4×4×4 bin 3D HSV histogram (256 bytes) sampling chromatic distribution after illuminant white-balance normalization.
- **Cartouche & Denomination Hashes (`cartouche_phash`, `cartouche_dhash`)**: Sub-region hashes capturing the bottom 30% (denomination tablet) and top 30% (country header) to differentiate same-design stamp series with distinct face values.
- **Spatial ORB Descriptors (`orb_descriptors`)**: Up to 500 ORB keypoints packed into 36-byte binary records:
  `[uint16 x (LE)][uint16 y (LE)][32-byte binary descriptor]`
  Storing keypoint coordinates alongside descriptors enables spatial geometric consistency checks in pure Kotlin without external C++ dependencies.

### Indexing Performance & Concurrency
- **Catalog Scale Normalization (480px)**: Catalog images are downsampled to a max dimension of 480px prior to ORB feature extraction (`scale_orb = 480.0 / max(h, w)`). This achieves a 5×–10× speedup over raw scanned resolutions while ensuring octave scale parity with query photos.
- **Multi-Core Parallelism**: `sync_database()` employs Python's `concurrent.futures.ThreadPoolExecutor` (`max_workers=None`, defaulting to CPU core count). Because OpenCV's underlying C++ routines release the Python Global Interpreter Lock (GIL), multi-threaded execution scales linearly across CPU cores.
- **Batch Streaming & Periodic Commits**: Instead of loading thousands of image BLOBs into memory with `fetchall()`, `sync_database()` streams records using `fetchmany(batch_size=100)` with separate read/write cursors, committing periodically to keep RAM usage constant.

### Search Candidate Pruning & Similarity Scoring
Matching against thousands of catalog images runs in milliseconds through a hierarchical, multi-stage filtering pipeline:
1. **Aspect Ratio Gating**: Candidates whose aspect ratio deviates by more than 30% from the query image are pruned upfront.
2. **Hardware POPCNT Pre-Scoring**: The engine evaluates multi-orientation Hamming distances using Kotlin's `Long.countOneBits()` (which compiles to native hardware `POPCNT` instructions on x86-64 and ARM64).
3. **Top Candidate Pool Restriction**: Full descriptor comparison is restricted to the top 25 candidates ranked by perceptual hash distance, skipping 80%+ of expensive descriptor matching operations.
4. **ORB Match Saturation Early-Exit**: Because the final ORB similarity score saturates at 25 Lowe-verified correspondences (`(goodMatches / 25.0).coerceIn(0.0, 1.0)`), the descriptor comparison loop terminates immediately once 25 matches are found, cutting comparison time on true matches by 50%–80%.

### Spatial Consistency & Geometric Verification
Standard Lowe ratio tests can yield false matches on stamps due to repetitive perforation teeth or cancellation postmark bars:
- `ImageSimilaritySearchEngine` groups candidate matches by $(dx, dy)$ translation displacement vectors.
- Matches sharing a consistent translation vector (within an adaptive Euclidean tolerance $\le 36\text{px}$) form a spatial inlier cluster (`findMaxSpatialInliers`).
- Scrambled, spatially inconsistent false-positive matches are filtered out, drastically improving precision on postmarked specimens.

### Adaptive Background & Margin Segmentation
Query photos and scanner captures often include dark scanner lids, white album mounts, or table surfaces:
- `segment_collectible_item()` evaluates outer border pixel variance and median brightness.
- If a uniform dark or light border surrounds the item, adaptive Otsu thresholding isolates the collectible's bounding contour, discarding background borders before color histogram and perceptual hash extraction.
- Preserves color histogram purity and eliminates false mismatches caused by background coloration.

---

## 15. Embedded Local API Server & Mobile Camera Bridge

Omnix embeds a zero-dependency local HTTP API server (`ApiServer` / `JvmEmbeddedApiServer`) bound to wildcard `0.0.0.0` (so both `127.0.0.1` loopback and LAN phones/tablets can connect; default TCP port `8765`, managed in **Settings > APIs**). It powers local browser automation, EZEntry & Item Details mobile camera bridging, AI stamp identification, and peer-to-peer Wi-Fi database sync.

### Architecture & Components

```mermaid
flowchart TD
    Phone["Smartphone Browser (/camera)"] -->|HTTP GET /camera| ApiServer["JvmEmbeddedApiServer (HttpServer 0.0.0.0)"]
    Companion["Omnix Companion (MobileSyncClient)"] -->|GET /api/sync/info & /download & POST /merge-deltas| ApiServer
    Phone -->|POST /api/clip-image| ApiServer
    Phone -->|POST /api/visual-search| ApiServer
    ApiServer --> ActiveItemTracker["ActiveItemTracker (Active Item & EZEntry Receiver)"]
    ApiServer --> ImageRepo["ImageRepository (Save Image BLOB)"]
    ApiServer --> VisualSearch["NativeVisualSearchUseCase"]
    ApiServer --> Vision["VisionAiService (JvmVisionAiService: Gemini / Ollama / OpenCode)"]
    VisualSearch --> AppEventBus["AppEventBus (Broadcast Results)"]
    AppEventBus --> CatalogUI["CatalogScreen / ItemDetailsScreen / EZEntry"]
```

1. **`JvmEmbeddedApiServer` (`feature/api/JvmEmbeddedApiServer.kt`)**: Built on `com.sun.net.httpserver.HttpServer`. Runs on an independent daemon thread pool (`Executors.newFixedThreadPool(4)`), enabling concurrent range downloads and image uploads without blocking UI rendering.
2. **Mobile Camera Web App (`CameraWebPage.kt`)**: Dynamically serves a responsive HTML5 mobile camera interface when users scan a desktop QR code (`MobileCameraDialog.kt` or EZEntry `CameraBridgeQrOverlay`, supporting `?itemId=__ezentry__&mode=clip`). Uses HTML5 `<input type="file" accept="image/*" capture="environment">` over local HTTP without requiring HTTPS certificates or companion app installs.
3. **`ActiveItemTracker` (`feature/api/ActiveItemTracker.kt`)**: Thread-safe tracker maintaining the currently selected item (`activeItem`) as well as EZEntry specimen photo capture receivers (`hasSpecimenPhotoReceiver()`).
4. **Multi-Provider Vision AI Identification (`VisionAiService` / `JvmVisionAiService.kt`)**: Unified protocol-based vision layer supporting **Google Gemini** (`generateContent`), **Local Ollama** (`/api/chat`), and **OpenCode Go / OpenAI-Compatible** (`/chat/completions` with `x-opencode-session`). Configured in **Settings > APIs** via the **Active Provider** selector (`Auto`, `Google Gemini`, `Local Ollama`, or `OpenCode Go`) and used by both desktop/mobile Item Image Search and `POST /api/identify-stamp`.

### REST API Endpoints

- `GET /api/status`: Returns server health, app version, LAN IP, active port, and current active / EZEntry target item metadata.
- `GET /camera`: Serves the responsive mobile camera web interface.
- `POST /api/clip-image` / `POST /api/upload-photo`: Ingests image data (URL, base64, or multipart), stores it via `ImageRepository` or routes to EZEntry clipboard, and fires refresh events.
- `POST /api/visual-search`: Submits an image for native perceptual visual matching against the database.
- `POST /api/identify-stamp`: Calls the active `VisionAiService` provider (Google Gemini, Local Ollama, or OpenCode Go) to identify the collectible.
- `GET /api/sync/info`: Returns active database size, file name, SHA-256 snapshot hash, and item counts (authenticated by ephemeral QR token or persistent `syncMobileKey`).
- `GET /api/sync/download`: Streams an atomic `VACUUM INTO` database snapshot via HTTP `Range` (`206 Partial Content`, `Accept-Ranges`, `X-Omnix-Database-Hash`).
- `POST /api/sync/merge-deltas`: Applies batched JSON delta logs uploaded by a mobile client inside an atomic database transaction.
- `POST /api/open-item`: Resolves an item by `inventoryItemId`, `referenceItemId`, or Storefront `sku`, focuses the Omnix Desktop window, and opens the item (optionally in edit mode).
- `POST /api/active-item/next`: Advances the active clip queue to the next item (supporting `skipWithImages` and `requireExternalUrl` options).
- `POST /api/active-item/prev`: Steps backward to the previous item in the active clip queue.
- `GET /api/colnect/lookup`: Checks whether a Colnect item ID or page URL already exists in the local catalog and returns matching reference item metadata.
- `POST /api/colnect/clip-item`: Clips a Colnect item page payload into Omnix (`create`, `update_missing`, or `overwrite` mode) via `ColnectQuickJsImporter` (`processColnectPageItem`), attaches images, and optionally opens the item in the desktop UI.

---

## 15b. Peer-to-Peer Mobile Sync Engine (`feature/sync`) & Companion Dual-Shell (`companion`)

Omnix features a local Wi-Fi synchronization engine enabling desktop workspaces and mobile companions (iPadOS, iOS, Android) to synchronize collections, want lists, and inventory mutations with zero third-party cloud servers.

### 1. Architectural Components
1. **Change Tracking (`SqliteSyncDeltaTracker.kt` / `SyncDeltaTracker.kt`)**:
   - Tracks mutations across `InventoryRepository`, `ReferenceItemsRepository`, `SettingsRepository`, images, and notes into the `sync_delta_log` SQLite table (`id`, `action_type`, `entity_type`, `entity_id`, `payload`, `created_at`).
2. **Atomic Snapshot Creation & HTTP Range Streaming (`AppOrchestrator.createSnapshot`, `MobileSyncClient.kt`)**:
   - Before download, Desktop checkpoints WAL (`PRAGMA wal_checkpoint(PASSIVE)`) and executes `VACUUM INTO` to produce a consistent single-file SQLite snapshot, clearing applied delta state cleanly.
   - `MobileSyncClient` downloads the snapshot in **4 MB** HTTP `Range` chunks directly into `PlatformSnapshotSink` (~256 KB peak stream buffer) and swaps the local DB via `PlatformDatabaseRestorer.{android,ios,jvm}.kt`.
3. **Conflict Resolution & Merging (`SyncMergeEngine.kt`)**:
   - Executes transactional delta merges on Desktop (merging images, inventory additions/updates, financial fields, locations, and notes, and auto-provisioning missing currencies/locations as needed).
4. **Authentication & Pairing (`MobileSyncDialog.kt`, `MobileSyncReceiverDialog.kt`, `PlatformQrScanner`)**:
   - Initial QR pairing uses short-lived sync tokens and optionally configures persistent `syncDesktopAddress` + `syncMobileKey` credentials so repeat syncs require only one tap.

### Companion 4-Tab Shell vs. In-App Companion Mode
Omnix supports a two-tier mobile workflow:
- **Standalone Omnix Companion (`companion/CompanionApp.kt`, `CompanionShell.kt`)**: Launched via `CompanionActivity` on Android or `CompanionViewController()` on iOS, providing a dedicated 4-tab field shell (`CATALOG`, `WANT_LIST`, `IDENTIFY`, `SYNC`), `CompanionItemDetailScreen`, `CompanionTransactionDialogs`, and `CompanionLotTransactionDialogs`.
- **In-App Companion Mode ("Bourse")**: Users in full `App.kt` (such as iPadOS Split View or tablet setups) can toggle **Companion Mode** directly in the navigation drawer (`AppNavigationDrawer.kt`) to switch immediately to the 4-tab shell against the active local database without needing any network transfer.

---

## 16. Build & Packaging Prerequisites

Omnix compiles into native desktop packages using **Compose Multiplatform** and the JDK's built-in **`jpackage`** utility (which links a modular, stripped JRE via `jlink`).

### Java Development Kit (JDK 21)

Omnix requires **JDK 21** or later to compile and package:
- Ensure `JAVA_HOME` points to the JDK 21 root directory.
- Verify installation:
  ```bash
  java -version
  jpackage --version
  ```

---

### Ubuntu / Debian

#### 1. Quick One-Liner Installation
```bash
sudo apt-get update && sudo apt-get install -y \
    openjdk-21-jdk \
    fakeroot dpkg-dev \
    libgl1-mesa-dev libxcursor-dev libxi-dev libxrandr-dev libxinerama-dev \
    libxext-dev libxrender-dev fontconfig libasound2
```

#### 2. Component Breakdown
* **JDK**: `openjdk-21-jdk` provides the compiler and `jpackage`.
* **Packaging Utilities**:
  * `fakeroot`: **Mandatory**. `jpackage` calls `fakeroot` to generate Debian package permissions without requiring root privileges. If absent, packaging fails with `Cannot run program "fakeroot"`.
  * `dpkg-dev`: Contains core Debian archive and package management helpers (`dpkg-deb`).
* **Graphics & Compose/Skiko Runtimes**:
  * `libgl1-mesa-dev` / `libgl1`: OpenGL / Mesa hardware acceleration required for Skiko rendering.
  * `libxcursor-dev`, `libxi-dev`, `libxrandr-dev`, `libxinerama-dev`: X11 windowing extensions for mouse cursor, multi-monitor geometry, and input handling.
  * `libxext-dev`, `libxrender-dev`: X11 graphics rendering pipeline support.
* **Fonts & Audio**:
  * `fontconfig`: Font matching and rasterization across Compose screens.
  * `libasound2`: ALSA runtime library for JVM audio subsystem.

---

### Fedora / RHEL / CentOS / Rocky Linux

> [!NOTE]
> **Check Available Java Versions**: OpenJDK package names change across Fedora releases. For example, Fedora 44+ provides `java-25-openjdk-devel`, whereas earlier Fedora versions and RHEL package `java-21-openjdk-devel`. Verify available versions using `dnf list 'java-*-openjdk-devel'`. Always use the `-devel` variant so `jpackage` is included.

#### 1. Quick One-Liner Installation
```bash
# Substitute java-25-openjdk-devel or java-21-openjdk-devel according to your release:
sudo dnf install -y \
    java-25-openjdk-devel \
    rpm-build \
    mesa-libGL-devel libXcursor-devel libXi-devel libXrandr-devel libXinerama-devel \
    libXext-devel libXrender-devel fontconfig alsa-lib-devel
```

#### 2. Component Breakdown
* **JDK**: `java-25-openjdk-devel` (or `java-21-openjdk-devel`) provides OpenJDK and development headers including `jpackage` and `jlink`.
* **Packaging Utilities**:
  * `rpm-build`: **Mandatory**. `jpackage` invokes `rpmbuild` under the hood to generate `.rpm` installers. If absent, packaging fails with `Cannot run program "rpmbuild"`.
* **Graphics & Runtimes**:
  * `mesa-libGL-devel`: Hardware-accelerated Mesa OpenGL implementation for Skiko.
  * `libXcursor-devel`, `libXi-devel`, `libXrandr-devel`, `libXinerama-devel`, `libXext-devel`, `libXrender-devel`: X11 windowing, display scaling, and input libraries.
* **Fonts & Audio**:
  * `fontconfig`: System font resolution.
  * `alsa-lib-devel`: ALSA audio library.

---

### macOS

Omnix compiles for macOS on both Apple Silicon (ARM64) and Intel (x86_64).

#### 1. Prerequisites Installation
1. **Xcode Command Line Tools**:
   ```bash
   xcode-select --install
   ```
   *Required for native build toolchains, iOS simulation, and system SDK headers.*

2. **JDK 21**:
   Install via Homebrew:
   ```bash
   brew install openjdk@21
   sudo ln -sfn $(brew --prefix openjdk@21)/libexec/openjdk.jdk /Library/Java/JavaVirtualMachines/openjdk-21.jdk
   export JAVA_HOME=$(/usr/libexec/java_home -v 21)
   ```

#### 2. Packaging Notes
* `jpackage` on macOS produces `.dmg` disk images and `.pkg` installers using native system tools (`hdiutil`, `pkgbuild`, `productbuild`). No third-party packaging CLI tools are needed.
* For external notarization and Gatekeeper compliance, configure your Apple Developer ID Certificate in Keychain and submit via `xcrun notarytool`.

#### 3. Release & Ad-Hoc / Beta Packaging (`packageDmg` vs. `packageMacBeta`)
Omnix is now on `1.1.0` (`omnix.version=1.1.0` in `gradle.properties`), so standard `./gradlew :desktopApp:packageDmg` and `./gradlew :desktopApp:packagePkg` carry the real release version directly.

For `0.x` or suffixed pre-releases, `jpackage` rejects any macOS app version whose major component is `0` (*"The first number in an app-version cannot be zero or negative"*) and disallows suffixes like `-beta.1`. In `desktopApp/build.gradle.kts`, `macOS { packageVersion }` only uses the `1.0.0` placeholder when `omnix.version` starts with `0.`; otherwise it uses `omnix.version` directly.

The `packageMacBeta` task reads `macBetaVersion` (`omnix.version`) and `macBetaLabel` (`omnix.version` + `omnix.versionSuffix`) automatically from `gradle.properties`, builds the `.app` via `createDistributable`, then:
1. Rewrites `Info.plist` with `PlistBuddy` — `CFBundleShortVersionString` = `macBetaVersion`, `CFBundleVersion` = `macBetaLabel`.
2. Re-signs the bundle ad-hoc (`codesign --force --deep --sign -`), since the plist edit invalidates the signature.
3. Builds the DMG with `hdiutil` as `Omnix-<macBetaLabel>.dmg`.

```bash
./gradlew :desktopApp:packageMacBeta
# -> desktopApp/build/compose/binaries/main/dmg-beta/Omnix-1.1.0.dmg
```

**Releasing a new version or beta:** update `omnix.version` (and optional `omnix.versionSuffix`) in `gradle.properties`; all desktop targets and `packageMacBeta` pick up the values automatically.

**Gatekeeper (no Developer ID):** ad-hoc signed / unsigned DMGs are not notarized, so macOS blocks the first launch unless Developer ID signing & notarization properties are configured. Testers can either:
* Right-click the app → **Open** (or System Settings → Privacy & Security → **Open Anyway**), or
* Run `xattr -dr com.apple.quarantine /Applications/Omnix.app`.

---

### Windows

#### 1. Prerequisites Installation
1. **JDK 21**:
   Install Microsoft OpenJDK 21 (or Eclipse Temurin 21):
   ```cmd
   winget install Microsoft.OpenJDK.21
   ```
   Ensure `JAVA_HOME` is set to your installation directory (e.g. `C:\Program Files\Microsoft\jdk-21.x.y`) and `%JAVA_HOME%\bin` is in your `PATH`.

2. **WiX Toolset v3 (3.11+ / 3.14)** (Mandatory for `.msi` Installers):
   JDK 21's `jpackage` relies on WiX Toolset v3 (`candle.exe` and `light.exe`; WiX v4+ is not supported by JDK 21) to compile Windows Installer (`.msi`) packages:
   ```cmd
   winget install --id WiXToolset.WiXToolset --exact
   ```
   *Important*: Ensure `C:\Program Files (x86)\WiX Toolset v3.14\bin` (or your WiX install directory) is added to your Windows system `PATH`. If missing, `jpackage` will abort with:
   `Error: Can not find WiX tools (candle.exe, light.exe)`.

3. **Visual C++ Redistributable**:
   ```cmd
   winget install Microsoft.VCRedist.2015+.x64
   ```
   *Required by Skiko's native graphic rendering DLLs (`skiko-windows-x64.dll`).*

---

### Packaging Commands Reference

Omnix provides targeted Gradle tasks for creating distribution packages:

| Platform | Format | Gradle Task | Output Location |
| :--- | :--- | :--- | :--- |
| **Linux** | `.deb` | `./gradlew :desktopApp:packageDeb` | `desktopApp/build/compose/binaries/main/deb/` |
| **Linux** | `.rpm` | `./gradlew :desktopApp:packageRpm` | `desktopApp/build/compose/binaries/main/rpm/` |
| **macOS** | `.dmg` | `./gradlew :desktopApp:packageDmg` | `desktopApp/build/compose/binaries/main/dmg/` |
| **macOS** | `.pkg` | `./gradlew :desktopApp:packagePkg` | `desktopApp/build/compose/binaries/main/pkg/` |
| **macOS** | `.dmg` (0.x beta) | `./gradlew :desktopApp:packageMacBeta` | `desktopApp/build/compose/binaries/main/dmg-beta/` |
| **Windows** | `.msi` | `./gradlew :desktopApp:packageMsi` | `desktopApp/build/compose/binaries/main/msi/` |
| **Current OS** | Native Package | `./gradlew :desktopApp:packageDistributionForCurrentOS` | `desktopApp/build/compose/binaries/main/<format>/` |
| **Current OS** | Unpacked Directory | `./gradlew :desktopApp:createDistributable` | `desktopApp/build/compose/binaries/main/app/` |
| **All Platforms**| Fat JAR | `./gradlew :desktopApp:packageUberJarForCurrentOS` | `desktopApp/build/compose/jars/` |

> [!TIP]
> **Building DEB only on Ubuntu / Debian (Skipping RPM)**:
> When running `packageDistributionForCurrentOS` on Linux, Gradle evaluates all formats declared for Linux (`.deb` and `.rpm`). If `rpm-build` is not installed on Ubuntu, you can build solely for Debian/Ubuntu using either:
> 1. The dedicated task: `./gradlew :desktopApp:packageDeb` (or `./gradlew :desktopApp:packageReleaseDeb`)
> 2. Or excluding RPM: `./gradlew :desktopApp:packageDistributionForCurrentOS -x :desktopApp:packageRpm`
