# TODO

## 3. "Pokemon" Exception Handling (Catching 'em all)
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

## 4. Direct SQLite for UI Preferences
Currently, user settings like column widths and card heights are stored directly in your SQLite `app_settings` table. While functional, relational databases aren't the best tool for simple key-value UI preferences. It requires database transactions just to update a slider value (like `cardMaxHeight`), which can cause UI lag.
**How to fix:**
Use **Multiplatform Settings** (a popular KMP library) or **Jetpack DataStore**, which are specifically optimized for fast, in-memory, key-value reads/writes across all platforms.
