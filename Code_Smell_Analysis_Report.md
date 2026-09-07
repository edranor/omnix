# Code and Design Smell Review: Omnix Project

After conducting a comprehensive review of the `omnix` project (specifically within `shared/src/commonMain/kotlin`), several significant architectural and design smells have been identified. 

The codebase exhibits classic symptoms of architectural boundary erosion, particularly between the data/serialization layers and the presentation layer. Below is a detailed breakdown of the findings along with actionable refactoring recommendations.

---

### 1. God Classes & Large ViewModels
The project suffers from excessively large ViewModels that take on far too many responsibilities. Instead of acting as a simple bridge between domain logic and the UI, they handle layout management, data fetching, formatting, and JSON parsing.

*   **`CatalogLayoutViewModel.kt`**: ~36KB, 800+ lines. Contains `@Suppress("TooManyFunctions")` and `@Suppress("LongMethod")`. It manages everything from column reordering, resizing, and saving layout settings, to state emission.
*   **`InventoryLayoutViewModel.kt`**: ~33KB, 760+ lines. Contains `@Suppress("LongMethod")` on methods like `loadSettingsForCategory`. It duplicates much of the layout logic found in the catalog module.
*   **`ItemDetailsViewModel.kt`**: ~30KB, 660+ lines. Manages tools, variants, tags, dynamic schema parsing, and references to multiple database objects.
*   **`CatalogViewModel.kt`**: ~24KB. Extensive querying, pagination, mapping, and raw business logic intertwined with the presentation layer.

**🛠 Refactoring Suggestion:** 
*   Extract UI-agnostic layout setting persistence into a dedicated `LayoutSettingsManager` (domain layer).
*   Decouple presentation layout interactions into an MVI Intent processor.
*   Break down `CatalogViewModel` by delegating data loading and sorting to discrete `UseCases` (e.g., `GetCatalogItemsUseCase`).

---

### 2. Architectural Violations (Leaky Abstractions)
Business and serialization logic leaks heavily into the presentation layer, and raw database entities bypass the domain layer entirely.

*   **JSON Parsing in ViewModels**: 
    *   `ItemDetailsViewModel` instantiates a `jsonParser` and calls `Json.decodeFromString` inside `getOrphanKeys` to parse category schema definitions. 
    *   `InventoryLayoutViewModel.loadSettingsForCategory` does the same with `Json.parseToJsonElement(schemaStr)` to extract schema fields.
*   **Raw Database Entities in UI Layer**: 
    *   `ItemDetailsViewModel` directly exposes SQLDelight entities via `StateFlow`: `org.edranor.omnix.database.Reference_item_image`, `GetInventorySummaryForReferenceItem`, and `Publisher`.
    *   `AddToAlbumViewModel` directly imports `Page_element`, `Printable_album`, and `Printable_page`.

**🛠 Refactoring Suggestion:**
*   Move all JSON schema parsing to a dedicated `SchemaParser` or `CoreSchemaManager` in the Domain layer. 
*   Introduce mapping extensions (`toDomainModel()`) for all database entities (like images, publishers, and albums) so the UI layer only ever interacts with pure Kotlin data classes.

---

### 3. MVI / State Management Issues
The presentation layer uses multiple standalone `StateFlow`s instead of a unified ViewState, making the UI vulnerable to race conditions, synchronization issues, and making it difficult to reason about the exact state of the screen at any given time.

*   **Scattered State Emissions**: 
    *   `ItemDetailsViewModel` exposes over 14 distinct `StateFlow`s (`item`, `imageBlob`, `itemImages`, `majorVariants`, `minorVariants`, `inventorySummary`, `publishers`, `validationRules`, etc.).
    *   `CatalogViewModel` similarly exposes `searchQuery`, `currentPage`, `categories`, `sortQuery`, `variantCache`, etc. as standalone flows.

**🛠 Refactoring Suggestion:**
*   Refactor ViewModels to follow a stricter MVI (Model-View-Intent) architecture. 
*   Consolidate these disparate variables into a single ViewState data class (e.g., `data class ItemDetailsViewState(val item: ReferenceItemModel? = null, val isLoading: Boolean = false, val images: List<ItemImageModel> = emptyList())`). 
*   Use a single `MutableStateFlow<ItemDetailsViewState>` modified via `_state.update { it.copy(...) }`.

---

### 4. General Kotlin Smells
The domain models suffer from poor encapsulation and primitive obsession.

*   **Massive Data Classes & Primitive Obsession**: 
    *   `ReferenceItemModel` (in `feature/catalog/domain`) is a massive data class (40+ properties).
    *   Almost all IDs are represented as `String?` (e.g., `categoryId`, `countryId`, `denominationId`) rather than type-safe Value Classes. This means a developer could accidentally pass a country ID into a category ID parameter without any compiler warnings.
*   **Leaking Serialization Types to Domain**: 
    *   `ReferenceItemModel` includes `val details: JsonObject`. This couples the pure domain model to the `kotlinx.serialization.json` library, violating Clean Architecture principles.

**🛠 Refactoring Suggestion:**
*   Break down `ReferenceItemModel` by grouping related fields into nested objects (e.g., `val denomination: DenominationInfo`, `val sourceInfo: SourceInfo`). 
*   Introduce Kotlin `value class` for IDs (e.g., `value class CategoryId(val value: String)`). 
*   Replace `JsonObject` in the domain model with a generic `Map<String, String>` or a sealed class structure to decouple it from `kotlinx.serialization`.
