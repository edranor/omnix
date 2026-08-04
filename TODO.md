# TODO

## 1. "Pokemon" Exception Handling (Catching 'em all)
In the `ColnectImporter` (and inside parts of `CatalogViewModel` when loading settings), there are blocks that do:
```kotlin
try { 
   // ... code ...
} catch (e: Exception) { 
   // ignore or log generic string 
}
```
Catching the generic base `Exception` is considered a code smell because it can accidentally swallow critical crashes (like OutOfMemory errors or Coroutine cancellations).
**How to fix:**
Catch specific exceptions (e.g., `NumberFormatException`, `SqlException`) or use Kotlin's `runCatching { ... }` blocks to handle failures more idiomatically.

## 2. Unbounded Database Queries
**The Smell:** Queries in `Collectibles.sq` like `getAllCategories`, `getAllCountries`, and variant lookups do not use `LIMIT` or `OFFSET`.
**How to fix:** Enforce pagination on all lists that can grow unboundedly to prevent Out-Of-Memory (OOM) crashes on mobile devices as the catalog scales.

## 3. Data Fetching Inside Lazy List Items (Compose Performance)
**The Smell:** `CatalogTableView` passes lambda fetching functions (`onFetchMajorVariants`, etc.) down into individual `CatalogTableRow` items rendered inside a `LazyColumn`.
**How to fix:** Firing off repository Flow fetches from inside individual Lazy list items during composition can lead to severe performance issues. Data should be pre-fetched, cached in the ViewModel, or loaded via a proper Paging library.

## 4. Database Leaking into the Presentation Layer
**The Smell:** The raw SQLDelight `TimbrixDatabase` instance is passed directly down into the UI layer (like `App.kt` and `CatalogScreen.kt`) and into ViewModels.
**How to fix:** Abstract local storage behind repository interfaces so the UI layer is oblivious to the persistence framework. Rely on Dependency Injection (e.g., Koin) to provide these dependencies.

## 5. Direct SQLite for UI Preferences
Currently, user settings like column widths and card heights are stored directly in your SQLite `app_settings` table. While functional, relational databases aren't the best tool for simple key-value UI preferences. It requires database transactions just to update a slider value (like `cardMaxHeight`), which can cause UI lag.
**How to fix:**
Use **Multiplatform Settings** (a popular KMP library) or **Jetpack DataStore**, which are specifically optimized for fast, in-memory, key-value reads/writes across all platforms.

## 6. God ViewModel (Blob Pattern) in CatalogViewModel
**The Smell:** The `CatalogViewModel` does too much. It handles data fetching, search, pagination, AND managing a massive list of UI preferences (grid vs. table, column alignments, spacing, weights).
**How to fix:** Split the responsibilities. Create a dedicated `CatalogLayoutViewModel` or hoisted state object for UI layout preference management, leaving the main ViewModel to handle only domain data fetching.
