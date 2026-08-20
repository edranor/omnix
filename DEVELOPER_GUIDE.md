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

## 8. Code Quality & CI/CD

Omnix enforces strict static analysis to maintain a pristine codebase.

*   **Ktlint:** Enforces official Kotlin styling rules. Run `./gradlew ktlintFormat` to automatically fix spacing and style violations.
*   **Detekt:** Analyzes the code for code smells and complexity. Run `./gradlew detekt`.
*   **GitHub Actions:** The `.github/workflows/ci.yml` pipeline automatically runs on every Push and Pull Request. It executes `ktlintCheck` and runs all Unit Tests (`./gradlew allTests`) on a macOS runner (to ensure iOS compatibility). Your PR will be rejected if these checks fail.
