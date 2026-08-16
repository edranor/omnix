# Implementation Plan for Reports and Album Pages

## Goal Description

Implement a Reports feature for Timbrix, focusing on:

1. **Inventory Report Export**: Allow exporting the currently visible, sorted, and filtered rows from the `InventoryListScreen` to CSV, HTML, and Markdown formats (PDF for inventory lists can be added later if needed, but HTML is universally printable).
2. **Album Pages Generation**: Provide a template-based approach to design album pages. Users will define album/page dimensions, margins, spacing, and mount sizes. They can then add a list of items (both owned Inventory Items and unowned Reference Items) to an album page. The application will compute the layout using the item dimensions and export these pages into the `albumeasy` `.txt` format, automatically running the local AlbumEasy executable to generate a final PDF.

## Database Schema Updates

We will need to modify the existing `printable_album`, `printable_page`, and `page_placement` tables.

#### [MODIFY] `shared/src/commonMain/sqldelight/org/edranor/timbrix/database/Collectibles.sq`

- **printable_album**: Add `horizontal_spacing`, `vertical_spacing`, and `mount_border_size`. Add `default_header`, `default_sub_header`, and `default_footer` to serve as album-wide defaults.
- **printable_page**: Add `header`, `sub_header`, and `footer`. If these are set, they will override the album's defaults for this specific page.
- **page_element** (rename from `page_placement`):
  - `element_type` (e.g., 'ITEM', 'LINE_BREAK', 'SPACER', 'TEXT')
  - `sequence` (integer for ordering)
  - `width` (for spacers)
  - `text_content` (for TEXT elements)
  - `text_alignment` (e.g., 'LEFT', 'CENTER', 'RIGHT' for TEXT elements)
  - Remove the strict `CHECK` constraint that required an item ID, since spacers, line breaks, and text areas won't have one.

## Proposed Changes

---

### Core Data & Settings

We will add settings to store the AlbumEasy executable path.

#### [MODIFY] `shared/src/commonMain/kotlin/org/edranor/timbrix/feature/settings/presentation/SettingsViewModel.kt`

- Add `albumEasyPath` StateFlow and update methods.
- Save this path to the system settings database.

#### [MODIFY] `shared/src/commonMain/kotlin/org/edranor/timbrix/feature/settings/ui/SettingsScreen.kt`

- Add a text field and directory/file picker for the "AlbumEasy Executable Location".

---

### Inventory Report Export

We will add export capabilities directly to the `InventoryListScreen`.

#### [MODIFY] `shared/src/commonMain/kotlin/org/edranor/timbrix/feature/inventory/presentation/InventoryListViewModel.kt`

- Add a function to export the current data set.
- Implement CSV, HTML, and Markdown generation.

#### [MODIFY] `shared/src/commonMain/kotlin/org/edranor/timbrix/feature/inventory/ui/InventoryListScreen.kt`

- Add an "Export" action button to the TopAppBar.
- Create an `ExportInventoryDialog` allowing the user to select the output format (CSV, HTML, Markdown).

---

### Album Pages (Data Layer)

We will create repositories to interface with the SQLDelight tables.

#### [NEW] `shared/src/commonMain/sqldelight/org/edranor/timbrix/database/Albums.sq`

- Queries for `printable_album`, `printable_page`, and `page_element`.

#### [NEW] `shared/src/commonMain/kotlin/org/edranor/timbrix/feature/reports/data/AlbumRepository.kt`

- Wrap `Albums.sq` queries into a Repository class.

---

### Album Pages (Domain & AlbumEasy Engine)

This is the core logic that transforms our sequential database representation into AlbumEasy commands. Because AlbumEasy natively supports flow layouts, we will let it do the heavy lifting of coordinate math.

#### [NEW] `shared/src/commonMain/kotlin/org/edranor/timbrix/feature/reports/domain/AlbumEasyGenerator.kt`

- Iterates through the ordered list of `page_element`s for a page.
- Emits AlbumEasy commands. For example:
  - Converts an 'ITEM' into `STAMP_ADD_BLANK` (fetching dimensions from `reference_item.details` and adding `mount_border_size`).
  - Converts a 'LINE_BREAK' into ending the current row and starting a new one (`ROW_START...`).
  - Converts a 'SPACER' into adding horizontal space commands.

#### [NEW] `shared/src/commonMain/kotlin/org/edranor/timbrix/feature/reports/domain/AlbumEasyRunner.kt`

- An `expect`/`actual` class to execute the AlbumEasy binary.
- On Desktop (`jvmMain`), it will use `java.lang.ProcessBuilder` to run `[albumEasyPath] [generated_txt_file]`, which produces a PDF.

---

### Album Pages (UI)

The management screens for template-based album generation.

#### [NEW] `shared/src/commonMain/kotlin/org/edranor/timbrix/feature/reports/ui/AlbumListScreen.kt`

- Shows all saved albums.
- Button to create a new album (specifying dimensions, margins, spacing, mounts).

#### [NEW] `shared/src/commonMain/kotlin/org/edranor/timbrix/feature/reports/ui/AlbumEditorScreen.kt`

- Displays the settings for an album (margins, dimensions, etc).
- Contains a list of pages in the album.
- For a page, allows selecting `ReferenceItem`s (from catalog) or `InventoryItem`s to add to the page.
- Button to "Auto-Layout" the items on the page (calls `AlbumAutoLayoutEngine`).
- Button to "Generate & View PDF" which calls `AlbumEasyRunner`.

#### [MODIFY] `shared/src/commonMain/kotlin/org/edranor/timbrix/App.kt`

- Add `AppDestination.Reports` (or Albums).
- Add NavigationDrawer item for "Reports / Albums".
- Add routing to `AlbumListScreen` and `AlbumEditorScreen`.

## Verification Plan

### Automated Tests

- Unit tests for `AlbumAutoLayoutEngine` to ensure items are wrapped correctly to the next row when exceeding page width, and dimensions are parsed from `details` correctly.
- Unit tests for `AlbumEasyGenerator` to ensure output `.txt` syntax is valid.

### Manual Verification

1. **Inventory Export**: Go to Inventory, click Export, and verify the CSV, HTML, and Markdown files.
2. **Settings**: Verify the AlbumEasy path can be selected and saved.
3. **Album Auto-Layout**: Create an album page, add several reference items of varying sizes, click "Auto-Layout", and verify the generated `v_position` and `h_position` values.
4. **AlbumEasy Generation**: Click "Generate PDF" and verify the output.
