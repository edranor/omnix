# iOS File Management Analysis

Here is an analysis of the current iOS file management workflows (CSV import/export, Database backup/restore) compared to standard Apple platform practices.

While the current implementation works for small datasets, there are several architectural issues that could lead to crashes or database corruption on iOS as your collection grows.

## 1. Database Backup (Exporting `.db`)
**The Problem:** Memory Exhaustion (OOM Crashes)
Currently, our `DatabaseDocument` struct reads the *entire* SQLite database file directly into iOS memory (RAM) as a `Data` object in order to pass it to SwiftUI's `.fileExporter`. 
- **Why this is bad:** If your database grows to 50MB, 100MB, or larger, iOS will terminate the app for consuming too much memory. 
- **The Apple Way:** You should never load a database into memory to copy it. Instead of `.fileExporter`, you should use `UIActivityViewController` (the Share Sheet) or `UIDocumentPickerViewController` directly, passing the `URL` of the file. iOS will stream the file securely out-of-process without using your app's RAM.
- **Bonus Issue:** We are copying the database while the SQLite connection is actively open. If an automatic background save occurs during the exact millisecond of backup, the backup could be corrupted.

## 2. Database Restore (Importing `.db`)
**The Problem:** Overwriting an active file & Force Quitting
Currently, we read the imported database into memory, overwrite `timbrix.db`, and show a popup telling the user to completely close and restart the app.
- **Why this is bad:** iOS users are trained *never* to force-quit apps unless they are frozen. Apple Human Interface Guidelines strictly advise against telling users to restart apps. Furthermore, overwriting a `.db` file while the Kotlin SQLite driver still has an active file handle on it can cause fatal crashes or lockups.
- **The Apple Way:** Instead of reading the imported file into memory, you should use `FileManager.default.copyItem(at: to:)` which is memory-efficient. More importantly, when the restore is triggered, the Swift layer needs to tell the Kotlin layer to formally `close()` the database connection, replace the file, and then instruct Kotlin to re-initialize the UI—completely avoiding the need for a user-initiated app restart.

## 3. CSV Export
**The Problem:** Passing huge strings across the Kotlin/Swift Bridge
Currently, the Kotlin shared code generates the entire CSV as one giant String, passes that String across the bridge to Swift, and Swift holds it in memory to give to `.fileExporter`.
- **Why this is bad:** Passing massive strings across the Kotlin-Native/Swift boundary is computationally expensive and memory-heavy.
- **The Apple Way:** The Kotlin code should write the CSV file incrementally to a temporary file on disk (e.g., in the `NSTemporaryDirectory`). It should then pass just the *file path string* to Swift. Swift can then present a Share Sheet for that temporary file. 

## 4. CSV Import
**The Problem:** Reading the whole file at once
Currently, Swift reads the entire CSV file into a `String` and passes the whole string to `MainViewControllerKt.processImportedCsv(content: String)`.
- **Why this is bad:** Again, a 20MB CSV file becomes a massive memory allocation in Swift, and passing it to Kotlin causes it to be copied again in memory. 
- **The Apple Way:** Swift should pass the `URL` or file path of the selected CSV file directly to Kotlin. The Kotlin importer should then use a streaming file reader (like `okio` or standard File APIs) to parse the CSV line-by-line, which uses virtually zero memory regardless of how large the file is.

## Summary
The overarching theme is **memory management**. The current implementation treats files as strings/byte arrays in memory, which works for small files but scales poorly. To make it production-ready on iOS, all workflows should be converted to pass **file paths** instead of file contents.
