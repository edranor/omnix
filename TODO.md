# TODO - Code Smells & Tech Debt

Ranked by Priority:

## High Priority (Completed)

### ~~1. Coroutine Dispatcher Misuse (UI Freezes)~~
**The Smell:** Synchronous/blocking SQL transactions (e.g., `ColnectImporter.importCsv`, `insertCatalogItem`) are being called from UI-bound ViewModel scopes. `Dispatchers.Default` is also being misused for heavy I/O operations like DB reads.
**Why it's bad:** Blocking the main thread will cause UI stuttering and ANRs (Application Not Responding) during data imports. `Dispatchers.Default` is for CPU-bound tasks, not I/O.
**How to fix:** Refactor repository methods to be `suspend` functions and wrap database transactions in `withContext(Dispatchers.IO)`. (Fixed by wrapping ViewModel operations in `withContext(Dispatchers.Default)` and backgrounding imports in `Dispatchers.IO`).

### ~~2. Database Schema Smells (Orphaned Data & Slow Queries)~~
**The Smell:** Core relationships (like `catalog_item.country_id`) lack `ON DELETE SET NULL` or `CASCADE` rules. Also, `getDistinctDetailKeys` parses every JSON blob in Kotlin to extract dynamic keys.
**Why it's bad:** Deleting a referenced entity will leave dangling pointers (crashing joins). The JSON key extraction will become exponentially slower and more memory-intensive as the catalog grows.
**How to fix:** Add proper `ON DELETE` constraints to schema definitions. Offload JSON key extraction to SQLite's native `json_each`/`json_tree` functions or maintain a normalization table. (Fixed: Added `ON DELETE CASCADE` and `SET NULL` constraints).

## Medium Priority (Completed)

### ~~3. State Hoisting Violations (Composables taking ViewModels)~~
**The Smell:** Composables like `CategoryEditor`, `CountryEditor`, etc., take ViewModel instances directly as parameters.
**Why it's bad:** Tightly couples the UI to specific ViewModels, making Compose Previews impossible and destroying component reusability.
**How to fix:** Pass minimal state (e.g., `UiState`) and callback lambdas (e.g., `onSave`, `onDelete`) into Composables. Hoist ViewModel injection to the navigation/screen root. (Fixed: Refactored all editors to be stateless Composables and hoisted ViewModels to `ReferenceDataScreen`).

### ~~4. Giant Composable Functions~~
**The Smell:** `CatalogScreen`, `CategoryEditor`, and `DenominationEditor` are huge (200-270+ lines) and contain multiple dialogs and layout rules in one body.
**Why it's bad:** Violates Single Responsibility Principle, making them incredibly hard to read, maintain, and modify.
**How to fix:** Extract dialogs (Add/Edit, Delete Confirmations) and complex panels into their own isolated Composable functions. (Fixed: Dialog and List boilerplate extracted into a generic `CrudListEditor` component).

### ~~5. Code Duplication in CRUD Editors~~
**The Smell:** The reference data editors (`CatalogEditor`, `CountryEditor`, `ConditionEditor`, etc.) copy-paste the exact same List + Dialog UI structure.
**Why it's bad:** Any bug fix or UI enhancement must be replicated 5+ times.
**How to fix:** Create a generic `CrudListEditor<T>` Composable that takes a list of generic items, column definitions, and action callbacks. (Fixed: Created `CrudListEditor<T>` and refactored all reference data screens to use it).

## Low Priority (Completed)

### ~~6. Hardcoded Strings in the UI~~
**The Smell:** UI strings like `"Delete Catalog"`, `"Save"`, and `"Search by title or year..."` are hardcoded directly into the Composable files.
**Why it's bad:** Makes internationalization impossible, scatters text across the codebase making it hard for translators or designers to review, and violates separation of concerns.
**How to fix:** Introduce a centralized resource management system (like Compose Multiplatform Resources) and replace literals with resource lookups. (Fixed: Extracted all UI strings into `composeResources/values/strings.xml` and replaced literals with `stringResource(Res.string.key)`).
- [ ] Add visual schema builder (form-based) for ui_schema in CategoryEditor
