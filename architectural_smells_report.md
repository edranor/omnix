# Architectural Smells & Technical Debt Report

Following the `/boost` delegation, an audit of the `shared` module was conducted. The investigation surfaced systemic architectural issues, code smells, and testing deficiencies that should be prioritized for refactoring.

## 1. Massive ViewModels

Several ViewModels have grown too large, absorbing complex orchestration, data mapping, and variant fetching logic that should reside in the domain layer (Use Cases / Interactors).

* **`CatalogViewModel.kt`** (687 lines)
* **`ItemDetailsViewModel.kt`** (640 lines)
* **`PageEditorViewModel.kt`** (505 lines)
* **`CategoriesViewModel.kt`** (322 lines)

> [!WARNING]
> These classes violate the Single Responsibility Principle by managing state, coordinating data fetching, formatting data for UI, and handling raw error flows all in one place.

## 2. Tight Coupling & Missing Interfaces

The data layer is tightly coupled to the presentation layer. 

* **Concrete Repositories**: ViewModels inject massive concrete classes (e.g., `ReferenceItemsRepository`, which is 510 lines) rather than domain interfaces. This makes it impossible to substitute data sources, mock effectively without heavy frameworks, or swap out implementations. There are over 20 repository classes in the project that lack interface abstractions.
* **Leaking Domain Logic**: `ToolUpdateHelper.kt` performs pure domain data-manipulation but is incorrectly located in the `presentation` package.
* **Leaking UI Logic**: `DesktopApp.kt` improperly contains file-system filtering logic directly inside the Compose UI layout tree.

## 3. Code Smells & Hardcoded Strings

There is a reliance on magic strings and hardcoded mappings instead of declarative configurations, constants, or enums.

* **`DynamicQueryBuilder.kt`**: Contains a massive 60-line `when` block (lines 149-208) filled with string mappings to SQL expressions (e.g., `"country" -> "country_name"`, `"dataset_id" -> "dataset_id"`). This is brittle and difficult to maintain.
* **Routing & Autocompletion**: ViewModels use hardcoded strings for variant routing (e.g., `"major"`) and generating autocompletion maps (e.g., `"Country"`, `"Publisher"`).

## 4. Testing Deficiencies

While ViewModels *do* have tests in the `jvmTest` source set (e.g., `CatalogViewModelTest.kt`), other areas are completely uncovered.

> [!IMPORTANT]
> **Strict Unit Testing Requirement Violation:** `ToolUpdateHelper.kt` performs data and domain manipulation but has **zero** unit tests, violating the core rule established in `GEMINI.md`.

## Recommended Action Plan

1. **Extract Interfaces**: Generate interfaces for all Repositories (e.g. `IReferenceItemsRepository`) and inject those into ViewModels.
2. **Implement Use Cases**: Move complex orchestration out of the massive ViewModels into dedicated Interactor/UseCase classes.
3. **Refactor Query Builder**: Replace the hardcoded `when` block in `DynamicQueryBuilder.kt` with a declarative, map-based or enum-based configuration registry.
4. **Relocate & Test Domain Logic**: Move `ToolUpdateHelper.kt` to the domain layer and write comprehensive unit tests for it.
