# Omnix Pre-Release System Test Checklist

This document provides a repeatable, sequential manual verification procedure to validate desktop builds of **Omnix** before tagging a release, merging significant feature branches, or publishing the repository.

While Omnix includes an extensive test suite (~3,370 automated tests: 3,200+ Kotlin + 167 Python) covering domain logic, parsers, and viewmodels, this system test checklist validates real-world desktop integration points:
- Native OS file pickers and dialogs
- SQLite dynamic connection swapping and file lifecycle
- Media rendering, lightbox interaction, and file exports
- Script sandboxing, plugin execution, and direct PDF generation

---

## Quick Reference & When to Use

| Test Tier | Estimated Time | When to Run | Focus Area |
| :--- | :--- | :--- | :--- |
| **Tier 1: Sequential Smoke Test** | ~10 minutes | After major PRs, UI refactors, or feature merges | End-to-end core loop (Import CSV $\rightarrow$ Search $\rightarrow$ Sets $\rightarrow$ Export JSON $\rightarrow$ Switch DB $\rightarrow$ Import JSON) |
| **Tier 2: Comprehensive Subsystem Audit** | ~30 minutes | Before version tags (`v1.1.0`), releases, or public publishing | Full subsystem regression check across databases, scripts, templates, and edge cases |

---

## Prerequisites Before Testing

1. Launch the desktop application:
   ```bash
   ./gradlew :desktopApp:run
   ```
2. Have a sample Colnect CSV file ready (e.g. a small test export of 5–15 stamps or coins).
3. Have at least one test image file (`.jpg` or `.png`) available on your local file system.

---

## Tier 1: 12-Step Sequential Smoke Test

> **Note on Counts**: The steps below walk through importing a sample CSV of UK Stamps (1937–1938, e.g. 39 items where `1937` Definite stamps yield 6 items before excluding 1 to leave 5) alongside creating a `1937 Definitives` 2-item set. Substitute your own exact test file numbers if using a different CSV sample.

### - [ ] Step 1: Clean Startup & Baseline Check
- **Actions**:
  1. Launch Omnix on desktop with no existing database.
- **Expected Results**:
  - [ ] Application window opens cleanly with no error dialogs.
  - [ ] Top bar displays Catalog.
  - [ ] Main screen contains `No items in the database yet.` and an Import CSV button.
  - [ ] Status bar displays `Database:omnix` and `Total: 0` (clean starting state).

---

### - [ ] Step 2: Import CSV
- **Actions**:
  1. Open menu: `Menu (☰) -> Database -> Import Data...` or click the Import CSV button.
  2. Verify the dialog shows the default import directory path and includes a `Browse...` button to choose an alternate directory if desired.
  3. Select Colnect CSV files for UK Stamps 1937 and 1938.
  4. Click `Import`.
- **Expected Results**:
  - [ ] The import dialog completes and reports the imported item count (`39 items` with the standard 1937–1938 UK sample).
  - [ ] Main Catalog screen updates immediately without requiring an application restart.
  - [ ] The status bar displays `Database:omnix › Stamps` and `Total: 39`.
  - [ ] All imported items are displayed in the catalog table or card grid.

---

### - [ ] Step 3: Import Images
- **Actions**:
  1. Open main menu and select `Database -> IMPORT & EXPORT -> Bulk Import Images...`.
  2. Select folder containing images for UK Stamps 1937 and 1938 and click Import on import screen.
  3. Observe the real-time progress bar and item counter (`Importing images: X of Y (Z%)`) as files are processed.
  4. Wait for import to finish and click Close. It is normal to see unmatched references (`🔍`) or skipped duplicates (`⏭️`) without flagging them as errors.
- **Expected Results**:
  - [ ] Live progress bar and completion percentage update smoothly during import.
  - [ ] Completion summary accurately reports counts of imported, updated, duplicate, unmatched, and error files.
  - [ ] Image thumbnails display images for the imported items.

---

### - [ ] Step 4: Item & Image Verification
- **Actions**:
  1. Double-click any item in the catalog table to open the **Item Details** screen.
  2. Confirm the thumbnail displays in the header.
  3. Click the `Images` tab.
  4. Click the image card to launch the **CatalogLightbox**.
  5. Verify enlarged view rendering and multi-image pager navigation (arrows / dots when multiple images exist).
  6. Click the quick-export download button on the image.
  7. Close the lightbox with the close button, clicking outside, or pressing <kbd>Esc</kbd>.
- **Expected Results**:
  - [ ] Header thumbnail and `Images` tab card display a visible image (not a gray or broken placeholder).
  - [ ] Lightbox opens displaying the enlarged, high-resolution fitted view.
  - [ ] Multi-image pager navigation operates smoothly when multiple images exist.
  - [ ] Quick-export saves an image file to disk; opening the exported file confirms it is a valid picture.
  - [ ] Lightbox closes cleanly and returns focus to the Details screen.

---

### - [ ] Step 5: Search Query & Saved Filter
- **Actions**:
  1. Return to the Catalog screen.
  2. In the search bar enter query `format = Stamp AND emission = Definitive AND year = 1937`
  3. Verify the matching items are displayed, then open the first row menu and click **Exclude from View**.
  4. Verify the narrowed count drops by 1 (e.g., 6 &rarr; 5 in the standard sample).
  5. Open the filter dropdown chip (or Catalog overflow menu), click `Save as Filter...` (or `Save Current Filter...`), name it `1937 Definitives`, and click `Save Filter`.
  6. Use the filter dropdown chip to switch between `All Items` and `1937 Definitives`.
- **Expected Results**:
  - [ ] Status bar displays `Database:omnix › Stamps › 1937 Definitives` and the filtered item count (`5 of 39 items` in the standard sample).
  - [ ] Saved filter `1937 Definitives` appears in the filter dropdown chip.
  - [ ] Selecting `1937 Definitives` shows only the saved subset.
  - [ ] Selecting `All Items` immediately restores all imported items (`39`).

---

### - [ ] Step 6: Sets & Valuation Verification
- **Actions**:
  1. Open the navigation drawer and navigate to **Sets**.
  2. Click `Create Set`, name it `1937 Definitives Set`.
  3. Add 2 items from your catalog into this set.
  4. Enter a catalog set valuation of `£50.00`.
  5. Return to the Catalog screen and open Item Details for one of those 2 member items.
- **Expected Results**:
  - [ ] The Sets screen displays the card `1937 Definitives Set` showing **2 items** and **Value: £50.00**.
  - [ ] Completeness indicator displays set status (e.g. "Complete" or "2/2 items").
  - [ ] On the member item's Details screen under the **Sets** tab, `1937 Definitives Set` appears with an allocated valuation estimate (e.g. `£25.00`).

---

### - [ ] Step 7: Add Items to Inventory
- **Actions**:
  1. In Catalog, open the extension menu (More options) or Item Details -> Inventory tab.
  2. Click `Add to Inventory...`.
  3. Open `1937 Definitives Set` in **Sets** and add a copy for members as `Owned`.
  4. Enter a quantity of `1`.
  5. Click `Save`.
- **Expected Results**:
  - [ ] The Inventory screen displays the added item with a quantity of `1` and status `Owned`.
  - [ ] The item's Details screen displays the added physical specimen under the **Inventory** tab.

---

### - [ ] Step 8: Export Data (JSON Archive & Copyright Controls)
- **Actions**:
  1. Open menu: `Menu (☰) -> Database -> Export Data...`.
  2. Select export format: **JSON** (`Structured archive`).
  3. Under **JSON Archive Options**, ensure all 4 checkboxes are present and selected for the full backup test:
     - [x] **Include Images**
     - [x] **Include Saved Filters**
     - [x] **Include Relevant Sets**
     - [x] **Include Section Definitions**
  4. Under **Copyright & Third-Party Data**, verify the 4 opt-out toggles (**Include Catalog References**, **Include External Source References**, **Include Descriptions & Notes**, and JSON-only **Include Catalog Guide Valuations**) and test the **Public Share Preset** button:
     - Click **Public Share Preset**; confirm it unchecks images and third-party fields, switches the button label to **Include All**, appends `_public` to the suggested filename, and shows the re-import notice explaining opaque UUID variant remapping when **Include External Source References** is unchecked.
     - Verify that unchecking only a subset of third-party fields appends `_redacted` to the suggested filename.
     - Temporarily toggle to **CSV** (`Tabular spreadsheet`) and confirm CSV stays isolated from the JSON-only **Include Images** setting (and hides JSON-only **Include Catalog Guide Valuations**).
     - Switch back to **JSON** and click **Include All** so all data is included for the Step 12 round-trip check.
  5. Choose destination file `omnix_test_backup.json` and click `Export`.
- **Expected Results**:
  - [ ] All 4 JSON Archive Options and all 4 Copyright & Third-Party Data toggles behave as described above, with accurate `_public` / `_redacted` filename cues, opaque UUID variant remapping notice, and CSV isolation from JSON `Include Images`.
  - [ ] Export progress completes with a success confirmation banner.
  - [ ] The file `omnix_test_backup.json` is created in your chosen folder.
  - [ ] File size is non-zero (typically several hundred KB or a few MB because images are embedded).

---

### - [ ] Step 9: Report Generation & Web Publishing
- **Actions**:
  1. Open the navigation drawer and select **Reports**.
  2. Select an existing report definition (e.g. *Self-Contained Web Showcase* or *HTML Catalog*).
  3. Click `Run Report` (or the Play button) to open the execution dialog.
  4. Optionally select a saved filter override or leave default (`All Items`).
  5. Click `Run Report` to execute the templated generation.
  6. Click `Open in Browser` (for HTML) or `Open Folder` to inspect the generated output.
- **Expected Results**:
  - [ ] The execution dialog completes and displays the generated item count matching your dataset.
  - [ ] The output destination path/directory is displayed.
  - [ ] Clicking `Open in Browser` opens the rendered HTML report in your default browser, or `Open Folder` opens the output directory containing the generated report files.

---

### - [ ] Step 10: Create New Database
- **Actions**:
  1. Open `Menu (☰) -> Database -> Switch Database...`.
  2. Click `Create New Database`.
  3. Enter the name `omnix_test_empty.db` and click `Create`.
- **Expected Results**:
  - [ ] Omnix switches active connection to `omnix_test_empty.db` without crashing or freezing.
  - [ ] Internal database tables and views initialize automatically.
  - [ ] The Catalog screen is completely fresh: displays **0 items**.
  - [ ] The Sets screen displays **No sets found**.
  - [ ] The filter dropdown chip contains no custom filters (only default `All Items`).

---

### - [ ] Step 11: Delete Original Database
- **Actions**:
  1. Open `Menu (☰) -> Database -> Delete Database...`.
  2. Select the original test database used in Steps 1–9 (ensure it has no active Storefront listings).
  3. Click `Delete Database` and confirm the prompt.
- **Expected Results**:
  - [ ] The original database file is removed from disk.
  - [ ] The deleted database disappears from the database selection list.
  - [ ] Omnix continues running smoothly on `omnix_test_empty.db` with zero SQLite errors or locks.

---

### - [ ] Step 12: Import JSON & Verification of Success Criteria
- **Actions**:
  1. Open menu: `Menu (☰) -> Database -> Import Data...`.
  2. Select the file `omnix_test_backup.json` created in Step 8.
  3. Confirm the import and wait for the completion dialog.

#### Criteria for Success (All 5 Must Pass):
- [ ] **1. Exact Item Count Restored**:
  - The Catalog header and category badge update from `0 items` back to **exact Step 2 count (e.g. `39 items`)**.
- [ ] **2. All Images Restored**:
  - Items display their picture thumbnails in both table and card views.
  - Opening an item's `Images` tab displays its pictures, and clicking them opens the full-screen `CatalogLightbox` without blank squares or error icons.
- [ ] **3. Saved Filters Restored & Working**:
  - The saved filter `1937 Definitives` reappears in the filter dropdown chip and in the *Manage Saved Filters...* dialog.
  - Selecting `1937 Definitives` immediately filters the catalog to the exact **5 items** saved in Step 5.
- [ ] **4. Sets & Valuations Restored**:
  - The Sets screen displays `1937 Definitives Set` with its **2 member items** and **£50.00 valuation**.
  - Member items show their allocated value on their Details screen.
- [ ] **5. Clean Log & Stability**:
  - No error popups, no database constraint errors, and no application freezes occur.

---

## Tier 2: Comprehensive Subsystem Audit

Run this comprehensive audit prior to tagging releases (`v1.1.0`) or publishing the repository.

### 1. Database & Persistence Management
- [ ] **Dynamic Connection Switching**: Switch between 3 different database files via `Database -> Switch Database...`; verify catalog items update immediately to reflect the chosen database.
- [ ] **Backup Database**: Click `Backup Database...` $\rightarrow$ save `.db.bak` file $\rightarrow$ verify file is written.
- [ ] **Restore Database**: Modify data in the active DB $\rightarrow$ click `Restore Database...` $\rightarrow$ choose `.db.bak` $\rightarrow$ verify original state is restored.
- [ ] **Concurrent File Locks**: Verify that opening native file pickers does not trigger `database is locked` or `busy` errors.

### 2. Ingestion Engines & Script Sandboxing
- [ ] **Colnect CSV Variations**: Import CSVs containing edge cases:
  - Items with parent/variant hierarchies.
  - Items with multiple catalog numbers (e.g. SG, Michel, Scott).
  - Items with fractional face values (e.g. `2'6` or `1/2d`).
- [ ] **Custom QuickJS Script Import**: Execute a custom JavaScript importer script (e.g. a sample script configured in **Settings > Importers**); verify the QuickJS sandbox executes securely without memory leaks.
- [ ] **OCF (`omnix_common_v1`) Migration & Fail-Fast Validation**: Import a pre-sanitized `coins_coins.json` OCF feed via **Menu (☰) -> Database -> Import Data...**; verify buyer PII stays redacted, GB monarch sections keep `Great Britain` scope, `"Proof & Mint Sets"` and `"Bulk Lots & Accumulations"` get `All Countries` scope, `Include sold inventory items` defaults to checked and creates `SOLD` `inventory_item` + `SOLD` `inventory_item_storefront` rows (exact SKU & listing ID) while unchecking omits both, and an invalid OCF feed (e.g., header count mismatch or pseudo-country) fails fast with `0` items written.
- [ ] **Standalone Filter Export & Import**:
  - In *Manage Saved Filters...*, export a saved filter bundle (`.json`).
  - Switch to a different database and import the filter bundle.
  - Verify saved filters appear and queries execute correctly.

### 3. Catalog, Navigation & Bulk Operations
- [ ] **Manual Catalog Item Creation**: Open the Catalog overflow menu (`⋮`) $\rightarrow$ `Add Catalog Item...`; verify creating an item with an optional Title (auto-deriving or allowing blank title), attaching draft images before saving, and confirming the new item and its images appear immediately in the Catalog.
- [ ] **View Modes**: Switch between **Table**, **Card**, and **Gallery** views under large collections ($1,000+$ items).
- [ ] **Infinite Scrolling & Pagination**: Scroll through large datasets; verify smooth rendering with no UI stutter or unbounded memory growth. Verify desktop vertical scrollbar appears in Table, Card, and Gallery views and supports dragging and position tracking.
- [ ] **Advanced Query Parser**: Test boolean queries with mixed operators:
  - `country: "United Kingdom" AND year >= 1940 AND year <= 1952`
  - `(emission: Definitive OR emission: Commemorative) AND denomination: "2'6"`
- [ ] **Bulk Operations**:
  - Multi-select 5 items in the Catalog.
  - Click `Bulk Add to Inventory` with condition "Very Fine" and location "Album 1".
  - Verify all 5 items appear in the Inventory screen with correct attributes.
  - Bulk delete: Select items, confirm deletion, verify items are removed.

### 4. Media & Lightbox Capabilities
- [ ] **Drag & Drop Images (Tabs & Modal Dialogs)**: Drag an image file from the desktop file manager onto an item's `Images` tab and onto open modal dialogs (such as `Add Catalog Item` / `Edit Item` or `Add/Edit Inventory`); verify external drag-and-drop attaches cleanly in both contexts.
- [ ] **Primary & Alternate Images**: Toggle primary image status and alternate image flags; verify badges update in gallery and table views.
- [ ] **Image Reordering**: Drag to reorder image cards in the `Edit Images` tab; verify order persists after re-opening.
- [ ] **Lightbox Inspection**:
  - Test keyboard arrow navigation (left/right chevrons).
  - Verify provenance pill overlay (e.g. "Catalog Reference" vs "Owned Copy").
  - Test lightbox background color selector (Default, Light, Dark).

### 5. Sets, Completeness & Valuation Engine
- [ ] **Candidate Discovery**: Run `Discover Sets` (or `Discover Sets Now` on the empty Sets state); verify heuristic grouping by series and commemorative issue dates.
- [ ] **Partial Set Valuation**: Create a set with 4 items where 3 are owned and 1 is missing. Set a full set catalog value and confirm partial set valuation reflects missing item deductions.
- [ ] **Pro-Rata Valuation Allocation**: Confirm individual member items display allocated values using the hierarchy:
  1. Catalog Price Ratio
  2. Face Value Ratio
  3. Equal Split (fallback)

### 6. Inventory, Grading & Storage Locations
- [ ] **Inventory Item Creation & Integer Quantity Display**: Add an item to inventory with condition, grading service, purchase price, purchase date, and seller notes; verify quantities display cleanly as integers (e.g. `1`, not `1.0`).
- [ ] **Storage Location Management & Inline Creation**: Create, rename, and assign items to storage locations (e.g. "Safe Box A", "Binder 3, Page 12"), and verify clicking the inline `+` (**New Location**) button inside both the Add/Edit Inventory dialog and the Bulk Add to Inventory dialog creates and immediately selects the new location.
- [ ] **Deaccession & Sale Recording**: Record sale price, sale date, and buyer; verify item marks as sold without removing catalog reference.

### 7. Reports & External Tooling
- [ ] **ODSL Template Customization**: Edit an existing report template or create a custom one; preview variable substitutions.
- [ ] **Direct PDF & Album Page Generation**: Open a Page Set; click **Generate PDF** and verify the in-process vector PDF renders and opens in the system viewer. Verify **Open in AlbumEasy** exports the `.txt` script.
- [ ] **External Image Viewer**: If an external image tool (e.g. ImageMagick or system viewer) is configured in **Settings > Tools & Plugins**, verify opening the external viewer succeeds.
- [ ] **Built-in Plugins, Category Scoping & Shortcuts**:
  - Verify bundled scripts (`image_indexer.py`, `image_search_bridge.py`, `event_hook_tester.py`, `stamp_sanitizer_plugin.py`, `enrich_catalog.py`, etc.) are auto-extracted to `Documents/Omnix/Config/Plugins/` on launch.
  - Open **Settings > Tools & Plugins > Plugin Library**; verify available plugins list (including `Stamp Data Sanitizer` and `Catalog & Numista Enricher`), `Active` status badges, and enabling a plugin with 1 click via **Enable**.
  - Click **Restore Default Files**; verify confirmation banner and factory restore behavior.
  - Verify category-scoped plugins (**Applies to Categories** in tool editor) appear only in matching categories (e.g., `Stamp Data Sanitizer` only for Stamps, `Coin Data Sanitizer` / `Catalog & Numista Enricher` for Coins/Medals/Tokens), verify custom tool keyboard shortcuts and built-in `Alt+O` (**Open in Browser**), and confirm the **Settings** top bar back button returns cleanly to the previous screen.
- [ ] **Embedded API Server, Clipper & Bridge Endpoints**:
  - In **Settings > APIs**, verify **Enable Local API Server** toggle, port setting (default `8765`), and active status display alongside Google Gemini, OpenCode Go / Zen, Local Ollama model defaults, and Numista API keys.
  - In Catalog toolbar, EZEntry dialog, or Item Details header, click the Camera icon; verify **Mobile Camera Dialog** renders a valid pairing QR code.
  - Navigate to `http://127.0.0.1:8765/camera` in a web browser; confirm responsive camera capture page loads cleanly.
  - Verify local bridge & clipper endpoints respond accurately: `GET /api/colnect/lookup`, `POST /api/colnect/clip-item`, `POST /api/active-item/next` & `POST /api/active-item/prev`, and `POST /api/open-item` (e.g. via the Storefront Bridge browser extension or local client).
- [ ] **Item Details Sets Tab**:
  - Open Item Details for an item belonging to one or more sets; select the **Sets** tab.
  - Confirm set membership cards display parent set names, member counts, completeness %, and pro-rata allocated valuation.
  - Test adding the item to another set via **Add to Set**.
- [ ] **Automated Report Triggers & Event Automation**:
  - In **Reports > Edit Report**, enable an event trigger (e.g., `ITEM_UPDATED`) and set trigger delay.
  - Modify an item in the Catalog; verify report generates automatically in background after the debounce window.
  - In **Settings > Report Triggers**, verify matrix view reflects the trigger association.
- [ ] **Plugin Report Triggers & Parameters**:
  - Execute a plugin returning `trigger_reports` (e.g. `"WEB_SHOWCASE"`).
  - Verify report execution succeeds if **Allow execution from plugins and scripts** is enabled, or is blocked if disabled.

### 8. EZEntry Rapid Intake (`Ctrl+E`)
- [ ] **Shorthand & Lookup**: Press `Ctrl+E` (or `Cmd+E` on macOS) to open EZEntry; enter a shorthand line (e.g., `gb 1953 crown vf £5`); verify country, year, face value, grade, price, and British Coin Concordance specs auto-populate cleanly.
- [ ] **Four-Channel Photo Capture & Editing**: Test drag-and-drop image attach, clipboard paste, Wi-Fi smartphone `/camera?mode=clip&itemId=__ezentry__`, and (if scanner hardware/test driver present) flatbed scan capture; test 90° rotation, 1:1 center-square crop, and Obverse/Reverse swap.
- [ ] **Rapid Save vs. Publish**: Confirm `Ctrl+Enter` saves as `OWNED` without closing the rapid-entry loop when pinned, and `Ctrl+Shift+Enter` marks for Storefront publishing (when Selling is enabled).

### 9. Companion Mode, Mobile (iOS/iPadOS) & Wi-Fi Sync
- [ ] **In-App Companion Mode**: Toggle `Companion Mode` in the navigation drawer; verify the 4-tab bourse UI (`Catalog`, `Want List`, `Identify`, `Sync`) opens on the same SQLite database without requiring sync.
- [ ] **Desktop <-> Mobile Wi-Fi Sync**: Open `Database > Sync to Mobile...`, scan the QR code or pair via `syncMobileKey`, pull the atomic `VACUUM INTO` snapshot over HTTP `Range`, log a bourse acquisition on mobile, and push deltas back via `POST /api/sync/merge-deltas`.
- [ ] **iOS / iPadOS Database Switching & Deletion**: On iOS/iPadOS builds, verify `Menu (☰) -> Database -> Switch Database...` (including `Create New Database`) and `Delete Database...` swap and remove local SQLite databases cleanly without app restart or file lock errors.

### 10. Selling, Storefront Integration & Lots
- [ ] **Opt-In & Bulk Publish**: Enable **Settings > Selling**, test connection against Omnix BackOffice (`127.0.0.1:8090`) or Storefront URL, bulk-publish selected items via **Inventory > Bulk Publish to Storefront**, and verify restricted OFAC jurisdictions route to `DIRECT`.
- [ ] **Database Deletion Guard**: Attempt to delete a database containing `ACTIVE`, `RESERVED`, or `QUEUED` Storefront listings via `Database > Delete Database...`; verify deletion is blocked with a warning.
- [ ] **Inventory Lots**: Use `Purchase as Lot...` on multiple inventory additions and verify cost allocation splits cleanly across member specimens.

---

## Sign-Off Template

When performing a release verification, copy and record the results:

```markdown
### Omnix Release Verification Sign-Off
- **Version / Commit**: ___________________________
- **Date**: ___________________________
- **Tester**: ___________________________
- **OS / Platform**: [ ] Linux (Ubuntu/Debian)  [ ] macOS  [ ] Windows

#### Results
- [ ] Tier 1 Smoke Test (Steps 1–12): PASSED
- [ ] Tier 2 Comprehensive Audit: PASSED
- [ ] Automated Gradle Tests (`./gradlew check`): PASSED

**Notes / Observations**:
__________________________________________________________________
```
