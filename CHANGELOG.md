# Changelog

All notable changes to Omnix will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- **First-Class Country Group Section Scope (Schema v2)**: Added `country_group_id` (`ON DELETE SET NULL`), `applies_to_all_countries`, index `idx_catalog_section_country_group`, and scope exclusivity triggers (`trg_catalog_section_scope_insert`, `trg_catalog_section_scope_update`) to `catalog_section` with an automatic v1 → v2 SQLDelight migration (`1.sqm`). A single section can now be scoped to a Country Group (e.g., *British Commonwealth*) instead of duplicating one section per member country.
- **Inline Country Group Creation & Scope Selector**: Updated the Section Inspector (`CreateEditSectionInspectorPane`) with explicit **All Countries**, **Country Group**, **Countries**, and **Unassigned** scope chips. Selecting multiple individual countries now offers inline Country Group creation (with duplicate-name validation) or optional per-country batch creation.
- **Optional Cascade Delete for Country Groups**: Deleting a Country Group keeps its scoped sections as **Unassigned** (preserving existing item and set links) by default, with an optional confirmation checkbox to also delete the group's scoped sections and nested sub-sections.
- **Country Group Export & Import Support**: Included `countryGroups` alongside `sections` (with parent-before-child ordering and parent ID remapping) in `JsonExporter` / `OmnixJsonImporter`, and preserved `country_group_id` in both standalone and embedded OCF importers (`tools/ocf_to_omnix.js`, `OcfScript.kt`).
- **Create Country Override Shortcut**: Added a **Create Country Override** action inside `CreateEditSectionInspectorPane` when editing a Country Group or All Countries section, pre-filling a new country-scoped override section with member countries prioritized at the top of the picker.
- **Assign to Section Menu Actions**: Added **Assign to Section...** to Catalog item context menus (`ReferenceItemContextMenu` across Table and Card views) and bulk **Assign X to Section...** to the Catalog toolbar overflow menu (`CatalogTopAppBar`), backed by `AssignToSectionDialog` and `CatalogViewModel.assignItemsToSection`.

### Changed
- **Valuation Workbench Delegate Extraction & Secret Hygiene**: Extracted `QuickPricingGridHandler` (with baseline save/delete error recovery) and `BaselineImportHandler` (with root-path-safe file path splitting) from `ValuationToolsViewModel`, kept `ownedReferenceItemIds` synced on in-place inventory refreshes, grouped optional repositories and platform dependencies into `ValuationToolsOptionalRepos` and `ValuationToolsPlatformDeps` (removing remaining `@Suppress("LongParameterList")` annotations), and removed the raw `opencodeApiKey` string from `ValuationToolsUiState` so OpenCode model discovery reads the key on demand from `SettingsRepository`.
- **Valuation Workbench Metrics Pipeline & Immutable Cache**: Replaced the six mutable `cached*` fields in `ValuationToolsViewModel` with an immutable `ValuationCacheSnapshot`, extracted a pure `ValuationMetricsCalculator` and `ValuationEvaluationContext` shared across `refresh()`, `refreshInventoryMetricsInPlace()`, and `refreshBaselinesInPlace()`, removed duplicated `triageForLoaded`/`triageForState` and `ratesToBase`/`refMap` helpers, and cleaned up inline FQNs.
- **AppDestinationHost Decomposition & BlueprintManager ViewModel Default**: Extracted `CatalogDestinationHost`, `InventoryDestinationHost`, `SetsDestinationHost`, and `ItemDetailsDestinationHost` from `AppDestinationHost` (removing `@Suppress("LongMethod", "CyclomaticComplexMethod")`), passed `AppHostActions` consistently to `ValuationWorkbenchDestinationHost`, and added a default `koinViewModel()` parameter to `BlueprintManagerScreen`.
- **About Dialog Polish & Accessibility**: Made `AboutDialog` scrollable for large font scales and compact viewports, replaced newline spacing with Compose layout spacing, left-aligned the third-party software credits list, wrapped version and schema metadata in a `SelectionContainer`, localized labels via `strings.xml` (reusing `Res.string.ok`), marked the decorative logo `contentDescription = null`, and replaced internal `Omnix KMP` / repo path copy with `Omnix` and `Licensed under GNU GPL v3`.
- **App Shell Decomposition & Host Actions API**: Refactored `App.kt` into dedicated `AppShellState` (`AppDialog` sealed state + `handleOpenItemEvent`), `AppShellHosts` (`AppLifecycleEffects`, `AppDialogsHost`), and `AppDestinationHost` (`ValuationWorkbenchDestinationHost`, `PageSetListDestinationHost`); grouped `App()` platform callbacks into `AppHostActions` across Desktop, Android, and iOS entry points; hoisted drawer/navigation lambdas; replaced inline magic tab index `2` with `InventoryAllocationTab`; migrated `KoinApplication` to `koinConfiguration`; and localized top-level `"Back"` labels via `Res.string.back`.
- **Search Bar Default Mode & Auto-Focus**: Defaulted the Search Bar (`CatalogSearchBar`) to Direct Text Search mode on the Catalog, Inventory, and Quick Pricing Grid screens (matching picker dialogs), auto-focused the text field when opening the Search Bar on Catalog and Inventory, and dispatched `Ctrl+F` / `Cmd+F` at the Desktop window level (`WindowKeyEventDispatcher`) so it reliably opens and focuses the search box even when no inner control holds keyboard focus.
- **Section Precedence & Safe Temporal Reconciliation**: Enforced `Country > Country Group > All Countries` precedence (with child sub-sections taking precedence over parents) across `SectionResolutionEngine`, SQL reconciliation queries, sidebars, `SetSelectorChip`, and `PageCandidateSetsResolver`. Metadata-only section edits, group renames without membership changes, and child sub-section creation preserve manually placed or unassigned item links.
- **Country Group Duplicate Validation & Query Operators**: Added inline and ViewModel case-insensitive duplicate validation for Country Group `name` and `code` in `CountryGroupsEditor` / `CountryGroupsViewModel`, included overlapping sub-group sections in `getCatalogSectionsByCountryGroupAndCategory`, and expanded `DynamicQueryBuilder` to support `IS NULL`, `IS NOT NULL`, `IN`, `NOT IN`, and pattern operators on `country_group` / `country_group_id` plus `IN` / `NOT IN` on `section` / `section_id`.
- **Section Inspector & List Clarity**: Updated `CreateEditSectionInspectorPane` and `CountryGroupsEditor` labels to `Display Name (Optional)`, `Start Date (Optional)`, and `End Date (Optional)`; displayed `Effective: ...` dates beneath display dates in `SectionEditor`; appended scope labels to disambiguate duplicate names in the **Parent Section** and `EditSetDialog` **Catalog Section** dropdowns (with full-width section and parent-set rows in `EditSetDialog`); and widened `DesktopDropdownField` menus to match the anchor field width.
- **Version Bump**: Set development version to `1.3.0-dev` in `gradle.properties`.

### Fixed
- **Valuation Workbench Mutation Off-Main Error Recovery & Windows Drive-Root Paths**: Wrapped remaining `ValuationToolsViewModel` rule, melt-floor, bulk-floor, quick-valuation, snapshot, and comp-median mutations in `ioDispatcher` + `try/catch` error recovery (`launchValuationMutation`), annotated `cache` with `@Volatile`, preserved trailing separators for Windows drive-root paths (`C:\...`) in `splitImportFilePath`, and replaced inline FQNs for `ValuationToolsOptionalRepos`/`ValuationToolsPlatformDeps` in `AppModule`.
- **Valuation Workbench Refresh Concurrency, Off-Main Loading & Baseline Triage Sync**: Loaded `countryDefaultCatalogs` before computing initial triage/summary/batch previews in `ValuationToolsViewModel`, added cancellable `refreshJob` tracking and `try/catch` error recovery so `isLoading`/`isSearchingQuickPricing` never hang on failure, moved repository loads and CPU valuation calculations off `Dispatchers.Main` (parallelizing independent loads), recomputed `triageItems` in place when saving or deleting Quick Pricing baselines, unbound `ActiveItemTracker` photo bridges in `onCleared()`, and rejected non-finite values in `setQuickInventoryValuation`.
- **App Destination Routing & Filter Query Sanitization**: Sanitized embedded double quotes in `Sets` catalog/inventory search queries via a shared `buildQuotedFilterQuery` helper, propagated `returnDestination` consistently across `Catalog → ItemDetails`, `ItemDetails → Catalog`, and `Settings → TransformationRules`, and extracted pure unit-tested navigation helpers (`popBackOrCatalog`, `openSetsFrom`, `openValuationWorkbenchFrom`, `openInventoryFromItemDetails`, `openValuationFromItemDetails`) in `AppDestinationHost`.
- **App Shell Recomposition, Startup & Navigation Edge Cases**: Scoped `App` settings observation (`collectAppShellSettings`) to `fontScaleMultiplier` and `navigationShortcutsMode` with `distinctUntilChanged()` to avoid full-app recompositions on unrelated settings changes; guarded `registerComposeBundledResources()` to run once per composition; added error handling for startup plugin initialization (`initializeBundledPlugins`); conditionally allocated the fallback `ViewModelStore` only when `LocalViewModelStoreOwner.current` is null; cleared active global dialogs on `AppEventBus.openItemEvents` and Companion Mode transitions; preserved parameterized `AppDestination.Catalog` filters in `navigateFromAppShell`; and preserved `PageSetEditor.pageSetId` when navigating to Templates.
- **Navigation Drawer Scaling at Higher Font Scales**: Scaled `AppNavigationDrawer` width (up to 360dp) and item heights with both Omnix's typography font-scale multiplier and `LocalDensity.current.fontScale`, tightened nested **Advanced** indentation, and applied single-line ellipsis so labels fit cleanly at 1.2×+ font scale without vertical clipping.
- **Per-Mode Sidebar Quick Filter State**: Kept separate filter text for Geographic and Thematic modes in `CatalogNavigationSidebar` (with a mode-appropriate `"Filter themes..."` placeholder in Thematic mode) so entering a country filter in Geographic mode no longer hides themes when switching to Thematic mode.
- **Set Type Dropdown & Constraint Normalization**: Replaced the free-text **Set Type** field in `EditSetDialog` with a `DesktopDropdownField` limited to the five valid types (`Series`, `Definitive`, `Commemorative`, `Lot`, `Custom`) and normalized `setType` in `CollectibleSetRepository.saveSet` (`CollectibleSetModel.normalizeSetType`) so mixed-case or unrecognized values cannot violate the SQLite `CHECK` constraint.
- **Migration Pre-Existing Foreign Key Hygiene**: Cleaned orphaned `inventory_item_financial` and `country_group_member` rows prior to post-migration foreign-key verification in `DatabaseMigrationManager`, and included `fkid` in violation fingerprints so new foreign-key errors on a second column of the same row are always detected.

## [1.2.0] - 2026-12-30

### Changed
- **Navigation Drawer Reorganization (Organize & Album Pages)**: Split the previous **Collections** menu into **Organize** (**Sets**, **Sections**, **Themes**, and **Locations**) and **Album Pages** (**Page Sets** and **Page Templates**), promoted **Sections**, **Themes**, and **Locations** out of **Configuration → Reference Data** into standalone top-level screens, and auto-expanded the active drawer group when one of its destinations is selected.
- **US English Copy & Page Alignment Consistency**: Standardized base UI strings and documentation to US English, aligned `PageSetDetailEditor` and `EditPageSetDialog` alignment codes to `L`/`C`/`R`, and preserved backward compatibility for legacy full alignment names in `PageVisualPreview`.

### Fixed
- **Reference Data Editor Reset on Navigation**: Cleared active add/edit states in `ReferenceDataScreen` when switching tables, re-selecting the active table, or leaving Reference Data so stale forms no longer persist.
- **Thematic Sidebar Total Count Refresh**: Recomputed the Catalog thematic sidebar total count (`CatalogViewModel`) whenever `thematicMetrics` changes so the displayed total stays in sync with updated theme assignments.
- **Shilling/Pence Face Value Import & Sanitizer Repair**: Preserved pre-decimal shilling/pence slash notation (e.g., `1/6`, `1/3`, `1/4`, `3/4`) instead of converting it to Unicode vulgar fractions in `OmnixJsonImporter`, `FaceValueFormatter`, and the standalone/embedded OCF importers (`tools/ocf_to_omnix.js`, `OcfScript.kt`), and updated `stamp_sanitizer.py` and `stamp_sanitizer_plugin.py` to repair previously converted shilling Unicode fractions along with `face_value_num` and `face_value_inscription`.

## [1.1.0] - 2026-12-27

### Added
- **Export Copyright & Third-Party Redaction**: Added granular copyright/third-party redaction toggles (`ExportRedactionOptions`) and a one-click **Public Share Preset** in `ExportDialog` for CSV and JSON exports, opaque Omnix UUID variant hierarchy remapping when external source references are excluded, and automatic `_public` / `_redacted` filename cues.
- **Manual Catalog Item Creation**: Added `Add Catalog Item...` to the Catalog overflow menu (`CreateCatalogItemDialog` / `CreateReferenceItemUseCase`) and made **Title** optional when creating or editing catalog items.
- **Inline Storage Location Creation**: Added `QuickAddLocationDialog` (`New Location`) directly inside the Inventory Allocation and Bulk Add to Inventory dialogs so new locations can be created without losing form state.
- **Tutorial Videos**: Added YouTube tutorial video links (Installation, Importing Catalog Data, Importing Images, Backup and Restore, and Inventory I) to `README.md`.

### Changed
- **Inventory Allocation Layout & Quantity Formatting**: Placed the Quantity field on its own row below Location and the inline Add button in `InventoryLocationQuantitySection`, and formatted integer quantities cleanly without trailing decimals.
- **AlbumEasy Attribution**: Credited AlbumEasy to Bundu Technology Ltd. in `AboutDialog`, `README.md`, and `docs/ADVANCED_USER_GUIDE.md`.
- **Documentation Refresh**: Synchronized `README.md`, user/developer/category/migration guides, `SYSTEM_TEST_CHECKLIST.md`, `THIRD_PARTY_LICENSES.md`, and plugin/extension READMEs with the `1.1.0` codebase.

### Fixed
- **Export Variant Roots & CSV Option Isolation**: Handled self-referential variant root references during export sanitization and isolated the JSON-only `Include Images` toggle from CSV export redaction state and filename cues.
- **Desktop Modal Image Drag-and-Drop & Scroll Restoration**: Fixed external image drag-and-drop over modal dialogs (`DesktopExternalDropBridge`) and preserved catalog scroll position across navigation.
- **Native Desktop Directory Picker**: Prevented falling back to a Swing dialog when cancelling the native desktop directory picker and resolved default directory paths against the user's home directory.

## [1.0.1] - 2026-12-21

### Added
- **External Image Drag-and-Drop on Item Details**: Drag and drop external image files directly onto the Item Details screen (with visual drop-target border feedback) to attach them to the item.
- **Generic Stamp CSV Importer Template**: Added a reusable QuickJS custom importer script (`tools/custom_stamp_csv_importer.js`) with unit tests (`CustomQuickJsImporterTest`) for importing stamp catalogs from generic CSV files.
- **Apple Distribution & Signing Setup**: Added macOS code signing and notarization configuration to `desktopApp/build.gradle.kts`, and prepared iOS App Store metadata including `PrivacyInfo.xcprivacy` and `Info.plist` updates.

### Changed
- **Documentation & Assets**: Added release download links and YouTube overview walkthrough link to `README.md`, updated `docs/USER_GUIDE.md` and `docs/ADVANCED_USER_GUIDE.md`, and removed unused video PNG assets from `docs/assets/`.

### Fixed
- **Clipper Queue Navigation Sync**: Synchronized `ItemDetailsViewModel` with `ActiveItemTracker` queue step events so stepping Next/Prev in the browser clipper queue automatically loads the corresponding item on the Item Details screen.
- **Desktop Gradle Configuration Cache**: Opted macOS notarization tasks (`AbstractNotarizationTask`) out of the Gradle configuration cache to prevent build failures.

## [1.0.0] - 2026-12-18

Initial stable release of Omnix.

[Unreleased]: https://github.com/edranor/omnix/compare/v1.2.0...HEAD
[1.2.0]: https://github.com/edranor/omnix/compare/v1.1.0...v1.2.0
[1.1.0]: https://github.com/edranor/omnix/compare/v1.0.1...v1.1.0
[1.0.1]: https://github.com/edranor/omnix/compare/v1.0.0...v1.0.1
[1.0.0]: https://github.com/edranor/omnix/releases/tag/v1.0.0
