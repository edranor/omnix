## Goal Description
The objective is to refactor the Omnix architecture to resolve significant code and design smells identified during the investigation, specifically targeting God components, tight coupling, domain leakage, database BLOB storage anti-patterns, and UI recomposition performance issues.

## User Review Required
> [!WARNING] Breaking Changes
> Migrating image BLOBs out of SQLite and into the local filesystem will require a database migration script that reads all existing bytes and writes them to disk. This could be slow and memory-intensive for large existing databases.

> [!CAUTION] UI Refactor
> Splitting the single `CatalogViewState` into multiple independent flows to fix the Recomposition Anti-Pattern will require a significant rewrite of `CatalogScreen` and how it observes state.

## Open Questions
- Do you want to prioritize the backend/architecture refactoring (Koin DI, Repository splits, BLOB migration) or the frontend/UI refactoring (Compose decomposition, state optimization) first?
- Are there specific performance bottlenecks you are already experiencing in the UI that we should target immediately?

## Proposed Changes

### Dependency Injection Layer
The current ViewModels fallback to manual instantiation of UseCases because Koin is missing the bindings.
#### [MODIFY] shared/src/commonMain/kotlin/org/edranor/omnix/di/AppModule.kt
- Register `ExecuteToolUseCase`, `CategorySchemaUseCases`, `DeleteCatalogItemsUseCase`, `ItemDetailsAutocompleteUseCase`, and other missing UseCases to enforce proper Dependency Injection.

### Presentation Layer
ViewModels suffer from over-injection and God-object anti-patterns.
#### [MODIFY] shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CatalogViewModel.kt
- Refactor the single `CatalogViewState` into separate decoupled `StateFlow`s (e.g., `SearchState`, `PaginationState`, `ListState`) to prevent full-screen recompositions.
- Delegate tool execution and export generation to separate specialized handlers or managers.
#### [MODIFY] shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/ItemDetailsViewModel.kt
- Apply similar decoupling and remove manual UseCase instantiation defaults in the constructor to improve testability.

### UI Layer
Compose files are massive and manage too much local state.
#### [MODIFY] shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/CatalogScreen.kt
- Extract inline dialogs (`SaveDatasetDialog`, `AddToAlbumDialog`, etc.) into standalone composable files.
- Replace `viewModel.state.collectAsState()` with granular state observations to prevent 800-line recompositions on every keystroke.
#### [MODIFY] shared/src/commonMain/kotlin/org/edranor/omnix/feature/inventory/ui/InventoryListScreen.kt
- Perform similar dialog extraction and state optimization to reduce the 1009-line footprint.

### Data Layer
The Repository is a massive >1000 line class mixing many entities and storing BLOBs.
#### [MODIFY] shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/data/ReferenceItemsRepository.kt
- **Split Repository**: Extract image management, tags, publishers, and variants into their own repositories (`ImageRepository`, `TagRepository`, etc.).
- **Domain Leakage**: Remove hardcoded "ColnectGroupId" logic from the generic repository and push it up to an importer/mapper layer.
- **BLOB Anti-Pattern**: Refactor `insertImageBlob` and related queries to use the platform `PlatformDirectories.kt` to write bytes to the filesystem, and only store relative file paths in SQLite.

## Verification Plan

### Automated Tests
- Run `./gradlew :shared:jvmTest` to ensure all existing repository and viewmodel tests pass.
- Write new unit tests for the newly extracted UseCases and Repositories to ensure complete coverage.

### Manual Verification
- Perform an end-to-end user test of catalog browsing, searching, and filtering to verify UI performance improvements (no UI stuttering on typing).
- Verify image loading from the filesystem successfully displays images on both Desktop and Android without OutOfMemory exceptions.
