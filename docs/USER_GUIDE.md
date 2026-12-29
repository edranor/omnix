# Omnix User Guide

Welcome to **Omnix** — an intuitive, modern, and flexible application for organizing, cataloging, and enjoying your collectibles (stamps, coins, banknotes, postcards, and more).

Whether you manage a focused topical collection or a multi-volume worldwide archive, Omnix keeps your data safe, structured, and easy to explore.

> [!TIP]
> **Need advanced technical details?**
> If you are looking for custom Omnix DSL (ODSL) templating code, Static Site Generation (SSG) bundles, embedded JavaScript plugins, SQLite schema internals, or automated report trigger hooks, please consult the [**Omnix Advanced User Manual**](ADVANCED_USER_GUIDE.md).

---

## Table of Contents
1. [Core Concepts: Catalog vs. Inventory](#1-core-concepts-catalog-vs-inventory)
2. [Getting Started & Workspaces](#2-getting-started--workspaces)
   - [System Requirements & Sizing](#system-requirements--sizing)
   - [Creating or Switching Databases](#creating-or-switching-databases)
   - [Navigating the App](#navigating-the-app)
   - [Desktop Ergonomics & Keyboard Accelerators](#desktop-ergonomics--keyboard-accelerators)
3. [Browsing & Finding Items](#3-browsing--finding-items)
   - [View Modes: Table, Cards, and Gallery](#view-modes-table-cards-and-gallery)
   - [Searching, Filtering & Active Selection Bar](#searching-filtering--active-selection-bar)
   - [Geographic & Thematic Sidebar Navigation](#geographic--thematic-sidebar-navigation)
   - [Visual Image Search](#visual-image-search)
4. [Adding Items to Your Catalog](#4-adding-items-to-your-catalog)
   - [EZEntry Quick Add (Ctrl+E / Cmd+E)](#ezentry-quick-add-ctrle--cmde)
   - [Adding Items Manually](#adding-items-manually)
   - [Importing Data (Colnect, OCF, Omnix Backups & Spreadsheets)](#importing-data-colnect-ocf-omnix-backups--spreadsheets)
   - [Adding Photos & Images](#adding-photos--images)
5. [Managing Your Physical Inventory](#5-managing-your-physical-inventory)
   - [Owned Items vs. Want List](#owned-items-vs-want-list)
   - [Quick Status Filtering](#quick-status-filtering)
   - [Managing Multiple Specimens, Lots & Duplicates](#managing-multiple-specimens-lots--duplicates)
   - [Condition, Grading & Certification](#condition-grading--certification)
   - [Physical Locations & Storage](#physical-locations--storage)
   - [Financial Tracking: Cost, Value & Sales](#financial-tracking-cost-value--sales)
   - [Valuation Assistant](#valuation-assistant)
6. [Sets & Series (Tracking Completeness)](#6-sets--series-tracking-completeness)
   - [Viewing and Creating Sets](#viewing-and-creating-sets)
   - [Monitoring Completion Progress](#monitoring-completion-progress)
   - [Heuristic Auto-Discovery](#heuristic-auto-discovery)
7. [Thematics & Topical Collecting](#7-thematics--topical-collecting)
   - [What are Thematics?](#what-are-thematics)
   - [Thematic Sidebar & Completion Metrics](#thematic-sidebar--completion-metrics)
   - [Assigning Items to Themes](#assigning-items-to-themes)
   - [Bulk Adding Items to Themes](#bulk-adding-items-to-themes)
   - [Managing Themes in Reference Data](#managing-themes-in-reference-data)
8. [Designing & Printing Album Pages](#8-designing--printing-album-pages)
   - [Page Sets (Digital Albums)](#page-sets-digital-albums)
   - [Geographic & Thematic Album Scoping](#geographic--thematic-album-scoping)
   - [Adding Items to Pages](#adding-items-to-pages)
   - [Page Templates & Built-In Default](#page-templates--built-in-default)
   - [Compiling Printable PDFs](#compiling-printable-pdfs)
9. [Running Reports & Publishing Collections](#9-running-reports--publishing-collections)
   - [Curated Formats & Runtime Selection](#curated-formats--runtime-selection)
   - [HTML Reports, Shells & Themes](#html-reports-shells--themes)
   - [Viewing, Exporting & Report Controls](#viewing-exporting--report-controls)
10. [Safeguarding Your Data (Backup & Restore)](#10-safeguarding-your-data-backup--restore)
    - [Creating a Backup](#creating-a-backup)
    - [Automatic Backup on Application Exit](#automatic-backup-on-application-exit)
    - [Restoring from a Backup](#restoring-from-a-backup)
    - [Exporting Data & Copyright Redaction](#exporting-data--copyright-redaction)
11. [Settings & Preferences](#11-settings--preferences)
    - [Financials (Currencies & Exchange Rates)](#financials-currencies--exchange-rates)
    - [Valuation Defaults, Metal Spot Rates & Marketplace Links](#valuation-defaults-metal-spot-rates--marketplace-links)
    - [Embedded Local API Server & AI Keys](#embedded-local-api-server--ai-keys)
    - [Custom Fonts](#custom-fonts)
    - [Workspace Folders vs. Physical Storage Locations](#workspace-folders-vs-physical-storage-locations)
    - [External Tools & Built-in Plugins](#external-tools--built-in-plugins)
    - [Data Transformation & Formatting Rules](#data-transformation--formatting-rules)
12. [Companion Mode & Wi-Fi Mobile Sync](#12-companion-mode--wi-fi-mobile-sync)
13. [Selling via Omnix BackOffice & Storefront](#13-selling-via-omnix-backoffice--storefront)
    - [Next Steps & Advanced Features](#next-steps--advanced-features)

---

## 1. Core Concepts: Catalog vs. Inventory

The most important concept to understand in Omnix is the distinction between **Catalog Items** and **Inventory Specimens**:

```mermaid
flowchart LR
    CatalogItem["Catalog Item (The Reference)<br/>• Title: Penny Black (1840)<br/>• Country: Great Britain<br/>• Denomination: 1d<br/>• Catalog Code: SG 1"]
    
    InventoryItem1["Specimen #1 (Owned)<br/>• Condition: Used (Plate 1b)<br/>• Location: Binder 1, Page 3<br/>• Paid: £120.00<br/>• Value: £180.00"]
    InventoryItem2["Specimen #2 (Owned - Duplicate)<br/>• Condition: Mint No Gum<br/>• Location: Safe Deposit Box<br/>• Paid: £350.00"]
    InventoryItem3["Specimen #3 (Want List)<br/>• Condition Target: Very Fine Mint<br/>• Target Price: < £800"]
    
    CatalogItem -->|Has One or More| InventoryItem1
    CatalogItem -->|Has One or More| InventoryItem2
    CatalogItem -->|Has One or More| InventoryItem3
```

- **Catalog Item (The Encyclopedia Reference)**: Represents the collectible as issued by the postal authority, mint, or publisher. It holds universal reference data: country, year of issue, series name, face value, dimensions, watermark, perforation, or mint mark.
- **Inventory Specimen (Your Physical Copy)**: Represents an actual item you own, have sold, or wish to acquire. It tracks your personal ownership details: condition grade, physical storage location, purchase date, purchase price, current valuation, and custom photos.

> [!NOTE]
> This separation means you only define the reference item once. If you own three copies of the same 1966 World Cup stamp in different conditions, they all link back to that single reference catalog entry.

---

## 2. Getting Started & Workspaces

### System Requirements & Sizing
Omnix uses on-demand pagination and lazy image loading, allowing databases to comfortably exceed system RAM. Memory and storage drive performance across collection sizes:

#### Desktop (Windows, macOS, Linux)

| Component | Minimum | Recommended | Power Users (Large Catalogs) |
|---|---|---|---|
| **Memory (RAM)** | **8 GB** | **16 GB** | **32 GB or greater** |
| **Target Scale** | Up to ~50,000 items with images | ~100,000 – 250,000 items with images | 500,000 – 1,000,000+ items with images |
| **Storage** | SSD with 5–10 GB free space | Fast NVMe SSD with 20–40 GB free space | NVMe SSD with 100+ GB free space |
| **OS** | Windows 10/11, macOS 12+, Linux | Windows 10/11, macOS 13+, Linux | Windows 10/11, macOS 14+, Linux |

> [!TIP]
> **SSD Recommendation**: An **SSD or NVMe drive** is strongly recommended over mechanical hard drives. Because images are stored as binary records inside the local SQLite database, fast random read speeds ensure instantaneous thumbnail rendering when scrolling rapidly.

#### Apple iPad & iOS

| Tier | iPad Models | RAM | Target Catalog Scale | User Experience |
|---|---|:---:|---|---|
| **Minimum** | **iPad 9th / 10th Gen**, **iPad mini 6**, **iPad Air 4** (A13–A15) | **3 – 4 GB** | Up to ~25,000 – 40,000 items with images (~3–4 GB DB) | Smooth browsing; keep imports to batches of 500–1,000 items to respect iOS memory limits. |
| **Recommended** | **iPad Air (M1 / M2)**, **iPad Pro 11" / 13" (M1–M4)** (128GB–512GB) | **8 GB** | ~100,000 – 250,000 items with images (~10–25 GB DB) | **Optimal experience**: Instant visual search (<5 ms), seamless multitasking (Stage Manager / Split View). |
| **Power User** | **iPad Pro (M1–M4)** (1 TB / 2 TB models) | **16 GB** | 500,000+ items with images (50+ GB DB) | Complete worldwide catalogs with desktop-equivalent database headroom. |

* **Storage**: We recommend devices with at least **128 GB or 256 GB** storage to comfortably store large image-heavy collections alongside iPadOS system files.
* **OS Version**: Requires **iPadOS 16.0** or later (iPadOS 17.0+ recommended). ProMotion 120Hz displays on iPad Pro provide ultra-smooth scrolling.

### Creating or Switching Databases
Omnix stores all your collection data in local, self-contained database files (`.db`). You can create separate databases for different collections (for example, *British Stamps* vs. *Ancient Roman Coins*). Both **Switch Database...** and **Delete Database...** are supported on **Desktop** as well as **iOS/iPadOS**.

1. Open the side navigation drawer by clicking the **Menu icon (☰)** in the top-left corner.
2. Under **Database**, select **Switch Database...**.
3. To create a new database, click **New Database**, type a name, and press **Enter**.
4. To switch to an existing database, simply click its card in the list.
5. To remove an unused database, select **Database > Delete Database...** and confirm (databases containing active, reserved, or queued Storefront listings are protected from deletion).

### Navigating the App
The navigation drawer gives you one-click access to all primary sections:

| Section | What You Do There |
| :--- | :--- |
| **Catalog** | Explore your master reference library, add new items, or import catalog data. |
| **Inventory** | View and manage everything you physically own, track values, check your want list, or bulk-publish for sale. |
| **EZEntry Quick Add** | Launch the high-speed specimen & reference intake workbench (`Ctrl+E` / `Cmd+E`). |
| **Companion Mode** | Switch into the streamlined 4-tab mobile/bourse shell directly on your local database. |
| **Organize (Sets / Sections / Themes / Locations)** | Group catalog items into sets, eras/sections, and topical themes, and manage physical storage locations. |
| **Album Pages (Page Sets / Page Templates)** | Design printable album pages and manage `.omnix` page layout templates. |
| **Reports** | Run inventory manifests, financial gain/loss summaries, web showcases, and want lists. |
| **Valuation Assistant** | Research market comps, maintain state catalog baselines, run batch valuation rules, and track portfolio value trends. |
| **Database** | Import/export data, bulk import images, back up/restore `.db` files, switch/delete databases, or run **Sync to Mobile...** (Desktop) / **Pull from Desktop...** (Mobile). |
| **Configuration (Reference Data / Grading Schemas / Advanced)** | Curate Reference Data and Grading Schemas, or expand **Advanced** for Layout Blueprints, Default Item Fields, Import Overrides, and Transformation Rules. |
| **Settings** | Configure General, Financials, Valuation, Reports, Selling, Locations, Tools & Plugins, Report Triggers, APIs, Importers, and Transformation Rules. |

### Desktop Ergonomics & Keyboard Accelerators
Omnix adheres to desktop ergonomics standards with responsive modal containers, pinned action footers, and native keyboard accelerators:
- <kbd>Ctrl</kbd>/<kbd>Cmd</kbd> + <kbd>E</kbd>: Instantly opens **EZEntry Quick Add** from anywhere in the main shell.
- <kbd>Ctrl</kbd>/<kbd>Cmd</kbd> + <kbd>1</kbd>–<kbd>5</kbd> (or <kbd>F1</kbd>, <kbd>F2</kbd>, <kbd>F4</kbd>, <kbd>F5</kbd>, <kbd>F6</kbd>, configurable in **Settings > General**): Jump directly between **Catalog**, **Inventory**, **Sets**, **Page Sets**, and **Reports**.
- <kbd>Esc</kbd>: Instantly dismisses or cancels open dialogs, inspectors, and full-screen lightboxes.
- <kbd>Ctrl</kbd> + <kbd>Enter</kbd> (or <kbd>Cmd</kbd> + <kbd>Enter</kbd> on macOS): Instantly saves or confirms dialog actions without requiring mouse interaction.
- **Sidebar Dialogs**: High-density editors (such as **Edit Item** and **Edit Inventory Item**) feature an integrated left navigation rail, allowing you to jump directly between general specifications, condition/grading, financials, selling, notes, and photos without vertical scrolling fatigue.

---

## 3. Browsing & Finding Items

### View Modes: Table, Cards, and Gallery
In both the Catalog and Inventory views, you can switch between three display styles using the view selector in the top toolbar:

- **Table View**: A compact spreadsheet-like grid ideal for reviewing large quantities of data, comparing values, and sorting columns.
- **Cards View**: Informative cards showcasing key attributes, condition badges, and preview thumbnails.
- **Gallery View**: An image-first visual grid ideal for photo-heavy collections and visual browsing.

### Searching, Filtering & Active Selection Bar
- **Top Toolbar Ergonomics**: The top toolbar provides fast access to key filters:
  - **Category Selector**: Switch categories (e.g. *Stamps*, *Coins*). Automatically hides when only one category is present.
  - **Sets & Series Selector**: Positioned prominently to the left of the filter chip, allowing you to instantly narrow your view to a specific series or set. For catalogs with many sets, clicking **Browse All Sets...** opens the searchable virtualized Set Picker Dialog.
  - **Saved Filters & Datasets**: Select saved filter queries (e.g. *Missing Only*, *High Values*, *Imperforates*) or save your current ad-hoc search query as a reusable filter.
- **Sticky Active Selection Bar**:
  - Located directly beneath the search bar, the Active Selection Bar dynamically displays dismissible chips for all currently active navigational selections and search filters:
    - **Scope Chips**: `Country: <Name>`, `Group: <Name>`, `Section: <Name>`, `Set: <Name>`, and `Theme: <Name>`.
    - **Filter Chip**: `Filter: <Dataset Name or Search Query>`.
  - **Dynamic Header Indicator**: Clearly indicates whether the current view is driven by navigational scope (`Selection:`), a search query (`Filter:`), or a combined state (`Active:`).
  - **1-Click Dismissal & Clear All**: Click the `✕` on any individual chip to dismiss that criteria without clearing others. When two or more criteria are active, a **Clear All** button appears on the right to reset all selections and search filters in a single click.
  - **Toggle Selection Bar Button**: Use the **Layers** toggle button in the top bar actions to collapse or show the active selection bar. When no selections or filters are active (the bar is empty), the toggle button automatically disables to prevent empty state ambiguity.

### Geographic & Thematic Sidebar Navigation
Click the **Sidebar Toggle** icon in the top toolbar to reveal the collapsible navigation tree on the left side of the catalog:
- **Mode Switcher**: At the top of the sidebar, toggle between two primary collecting dimensions:
  - **Geographic Mode (Globe icon)**: Browse by geographic hierarchy—Country Groups, Countries, and chronological Catalog Sections (e.g., *British CW > Great Britain > King George VI 1936–1952*).
  - **Thematics Mode (Palette icon)**: Browse by topical hierarchy—all defined topical themes and sub-themes (e.g., *Ships > Sailing*, *Space Exploration*, *Fauna*).
- **Searchable Trees**: Filter the tree in real time using the quick search field at the top of the sidebar.
- Selecting any node in either tree updates your catalog results instantaneously, displaying the corresponding scope chip in the Active Selection Bar.

### Visual Image Search
Omnix includes an integrated **Visual Similarity Search** engine that lets you identify unknown items by photo:
1. Click the **Camera / Visual Search** icon in the catalog toolbar.
2. Choose to **Select an Image File** from your computer or use the **Mobile Camera Bridge** (scan the on-screen QR code with your smartphone camera to connect over local Wi-Fi with zero setup) to snap a photo with your smartphone.
3. Omnix automatically corrects orientation, removes dark scanner backgrounds or album pages using adaptive contour segmentation, and matches visual features (perceptual hashes, color distribution, and spatial keypoint patterns) against your catalog database in milliseconds.
4. Review ranked candidate matches with similarity percentages, and click any match to navigate directly to the catalog item.

---

## 4. Adding Items to Your Catalog

You can populate your collection using EZEntry rapid intake, manual entry, or automated imports:

### EZEntry Quick Add (Ctrl+E / Cmd+E)
For fast cataloging of new coins, stamps, or specimens into your collection (and optionally staging them for sale):
1. Press <kbd>Ctrl</kbd>/<kbd>Cmd</kbd> + <kbd>E</kbd> (or click **EZEntry Quick Add** in the drawer / bolt icon in Inventory).
2. Type a shorthand line such as `gb 1953 crown vf £5` (supports historical calendar years, pre-decimal denominations like `2/6`, `KM#`/`Spink#`/`SG#` codes, and shorthand monarchs like `gv`, `gvi`, `qe2`).
3. Omnix matches against local catalog items, built-in **British Coin Concordance**, or **Numista** (when configured under **Settings > APIs**), pre-filling specifications and previewing a live **Storefront Direct** card on the right.
4. Attach specimen photos from four channels: **drag-and-drop** files, **clipboard paste**, **Wi-Fi smartphone camera** (`/camera`), or a connected **SANE/WIA flatbed scanner**, with 1-click 90° rotation, 1:1 center-square crop, and Obverse/Reverse swap.
5. Press <kbd>Ctrl</kbd>/<kbd>Enter</kbd> to save to inventory (staying ready for the next item) or <kbd>Ctrl</kbd>+<kbd>Shift</kbd>+<kbd>Enter</kbd> to save and mark for **Direct** publishing when Selling is enabled.

### Adding Items Manually
If you have unique items, unlisted varieties, or prefer typing your own descriptions:
1. Navigate to **Catalog** and select the target category (and optionally filter to a country/section to pre-fill them).
2. Click the **More options (`⋮`)** button in the top-right corner of the Catalog toolbar and select **Add Catalog Item...**.
3. Fill in the core details:
   - **Title (Optional / Override)**: Leave **Title** blank to use Omnix's auto-derived title (synthesized automatically from fields such as issue date and face value), or enter custom text to act as an explicit override (**Title (Override)**).
   - **Subject**: Record the core depiction or commemorative subject (e.g., *Coronation*, *Queen Elizabeth II*, *Britannia*).
   - **Country & Issue Date**: The issuing country and year/date.
   - **Denomination & Face Value**: e.g., `1d` or `$1.50`.
   - **Catalog Code & Section**: Your preferred reference code (in the **Catalogs** tab, e.g. `SG 457`, `Scott 230`, `KM #12`) and optional direct section assignment (or let it match temporal date ranges automatically).
   - **Images, Tags & Variants**: Optionally attach reference images (including by drag-and-drop), tags/themes, or variant links in their respective tabs.
4. Click **Add Item**.

### Importing Data (Colnect, OCF, Omnix Backups & Spreadsheets)

Omnix provides several pathways to bring collection data into your catalog:

1. **Colnect Imports**:
   - On [Colnect](https://colnect.com), navigate to your category and export your list (or want list) as a CSV file.
   - In Omnix, place the CSV in your Imports folder (`~/Documents/Omnix/Data/Imports/`) or open **Database > Import Data...**.
   - **Custom Folder Override**: While the import dialog defaults to your standard Imports folder, you can click **Change Folder...** (or **Choose Different Folder...** if empty) to select and import files from any custom directory on your system.
   - Omnix automatically parses Colnect headers, creating reference items, countries, categories, and catalog codes with full metadata.
   - **Multi-Selection**: When selecting files from the import list, you can click individual files to toggle them, **Shift+Click** to select a contiguous range of years or batches (e.g. *GB 1937* through *GB 1952*), or **Ctrl/Cmd+Click** to toggle specific items.
   - **Import Checkboxes**:
     - **Include variants** *(checked by default)*: Uncheck to import only one main entry per Colnect item, skipping year, proof, and minor variants.
     - **Skip existing items** *(unchecked by default)*: Keeps already-imported catalog items untouched so sanitizer output and manual edits are preserved.
     - **Include sold inventory items** *(shown when an OCF `.json` file is selected; checked by default)*: Imports `SOLD` stock history into Inventory without buyer personal data.
   - **Preconfigured Reference Data Overrides (Optional / Advanced)**: Omnix ships with built-in reference data defaults (such as `colnect_reference_data.json` and `stamps_reference_data.json`) that automatically configure default catalogs, short country names/codes, denominations, and starter locations on import. You can override any of these defaults by placing a matching `*_reference_data.json` file in `~/Documents/Omnix/Config/ReferenceData/` or using **Configuration > Advanced > Import Overrides (Global)…** — see the [Advanced User Guide](ADVANCED_USER_GUIDE.md#best-practices-for-setting-up-a-new-database) for details.

2. **Omnix Data Exports (JSON / CSV)**:
   - CSV or JSON files previously exported from Omnix (`Source:Omnix`) can be imported directly back into any Omnix database, fully preserving custom attributes, references, and system settings.

3. **Custom Spreadsheets (Excel / Google Sheets / Auction Catalogs)**:
   - Because spreadsheets from Excel or external clubs use widely different column layouts and field names, Omnix uses lightweight **Custom JavaScript Importers** powered by an embedded QuickJS engine.
   - If your spreadsheet does not match the Colnect or Omnix export format, you can register a parsing script under **Settings > Importers** (or select one from the **Custom JS Importer** dropdown in the import dialog) to map your spreadsheet's unique columns into Omnix catalog fields.
   - A ready-to-use, commented starter template for personal stamp spreadsheets (supporting both catalog columns and optional inventory/condition/location/price columns) is provided at [`tools/custom_stamp_csv_importer.js`](../tools/custom_stamp_csv_importer.js).

4. **Omnix Common Format (OCF / Pre-Sanitized E-Commerce Feeds)**:
   - Omnix automatically recognizes pre-sanitized **Omnix Common Format (OCF)** files explicitly declaring `"format": "omnix_common_v1"` (or legacy `"omnix_catalog_v1"`).
   - For legacy Drupal 7 / Ubercart migrations, run `./tools/run_migration_pipeline.sh` first so data is cleaned and buyer PII is scrubbed before import (see [Migration Workflow](MIGRATION_WORKFLOW.md)). OCF imports validate header counts, SKUs, categories, dates, and sections fail-fast before writing to SQLite; incomplete `FOR_SALE` items missing required fields or photos are held in `FOR_SALE_INVALID` for review.
   - When importing an OCF `.json` file, Omnix Desktop processes catalog & inventory entries (`items[]`), creating catalog reference entries (monarch/period sections, series sets, item specifications) and active physical inventory specimens, while cleanly ignoring storefront-only sections (`customers[]`, `orders[]`, `pages`) and stripping buyer PII.
   - By default, **"Include sold inventory items"** is checked when selecting an OCF `.json` file so historical `SOLD` specimens create `SOLD` inventory records (with `sold_price`, `sold_date`, and `purchase_price` / `acquisition_date` if present, non-PII references like `Order #...` preserved, and buyer PII omitted) plus matching `SOLD` `inventory_item_storefront` SKU rows for seamless Omnix BackOffice order linking; uncheck it to omit `SOLD` inventory rows.

### Data Cleansing & Filtering at Import (`cleanItem`)

External catalogs (such as Colnect) frequently contain inconsistent metadata, irregular face value notations, or unwanted records. Rather than manually editing items after import or needing external Python scripts, Omnix lets you hook directly into the import process with a simple JavaScript function: `cleanItem(item)`.

Because Omnix includes an embedded **QuickJS engine**, `cleanItem` runs **directly in-process across all platforms—including iPad, Mac, Linux, and Windows—with zero external software or Python installations required**.

#### How to Add a Cleansing Script:
1. Navigate to **Settings > Importers** and click **Add Script** (or edit an existing one).
2. Write (or load from a `.js` file) a simple `cleanItem` function:
   ```javascript
   /**
    * Cleansing hook called for each item during CSV import.
    * Modify the item fields directly, or return null to filter/drop the item.
    */
   function cleanItem(item) {
       // 1. Fix irregular British pre-decimal face values (e.g. 2'6s -> 2/6)
       if (item.faceValue && item.faceValue.endsWith('s') && item.faceValue.includes("'")) {
           item.faceValue = item.faceValue.replace("'", "/").replace(/s$/, '');
       }

       // 2. Drop unwanted items (e.g. filter out specimens you do not collect)
       if (item.condition === 'Damaged' || item.title.includes('Specimen')) {
           return null; // returning null or false skips this item completely
       }

       // 3. Return the cleansed item
       return item;
   }
   ```
3. Give your script a friendly name (e.g., *British Pre-Decimal Cleanser* or *Milk Bottle Top Normalizer*) and click **Save**.
4. When importing your CSV via **Database > Import Data...**, select your script from the **Custom Script** dropdown. Omnix uses the full built-in Colnect parser automatically, running your `cleanItem` hook on every parsed item before writing it to the database!

### Adding Photos & Images
High-resolution photos can be attached to any item:
- **Drag and Drop (Desktop)**: Drag image files directly from your computer file manager and drop them onto any item card in **Gallery** or **Card** view, any row in **Table** view, across the **Item Details** screen (which highlights with drop-target border feedback), or directly inside modal dialogs (**Edit Item** and **Add Catalog Item**).
- **Single Item**: Open the item's detail view, click the photo placeholder or **Add Photo**, and select an image file from your computer.
- **Smartphone Camera Capture**: In the Item Details screen, tap the camera icon to reveal a pairing QR code. Scanning it with any smartphone on your local Wi-Fi opens an instant camera interface to snap high-resolution specimen photos and upload them directly to the active item without cables or app installations.
- **Bulk Image Import**: If you have a folder of downloaded or scanned specimen photos named following the data source pattern `<source_name>-<source_ref>-<original_filename>.<ext>` (e.g. `colnect-12345678-front.jpg`), open **Database > Bulk Import Images...**.
  - **Conflict Options**: Choose between **Ignore** (preserves existing photos when duplicates are encountered) or **Replace** (updates existing photo binaries with incoming files).
  - **Real-Time Progress**: An integrated progress bar and item counter (`X of Y (Z%)`) track the import live as images are processed.
  - **Clear Outcome Reporting**: Rather than treating unmatched items or skipped duplicates as errors, each file displays its exact outcome: `✅` **Imported**, `🔄` **Updated**, `⏭️` **Duplicate (skipped)**, `🔍` **Unmatched reference**, or `❌` **Error**. A comprehensive summary displays the final count breakdown upon completion.

---

## 5. Managing Your Physical Inventory

### Owned Items vs. Want List
Every catalog item can have one or more physical specimen records attached to it:
- **Owned**: An item you physically possess. You can record what you paid, its current estimated value, its condition, and where it is stored.
- **Want List**: An item you are looking to acquire. It appears in your want list reports and shopping checklists with your target purchase price.

To allocate an item to your inventory:
1. Click any item in the **Catalog** to open its details.
2. Click **+ Add to Inventory** (or **Add to Want List**).
3. Specify your acquisition details and click **Save**.

### Quick Status Filtering
Located prominently in the top bar of the **Inventory** screen, quick status filter chips provide 1-click dataset filtering without requiring manual search tokens:
- **All**: Displays your entire inventory collection.
- **Owned**: Items currently in your physical possession.
- **For Sale** & **For Sale (Invalid)**: Items staged or published for sale (with `For Sale (Invalid)` flagging imported items missing required sale fields or photos).
- **Reserved**: Items currently on hold for a buyer inquiry or active Storefront checkout lock.
- **Wanted**: Items on your active want list.
- **In Transit**: Purchased or incoming items awaiting arrival.
- **Sold**, **Traded**, & **Disposal**: Disposed copies retained for financial history and gain/loss reporting.

### Managing Multiple Specimens, Lots & Duplicates
If you own multiple copies of the same collectible (for example, a mint never hinged copy in an album, a used copy in a duplicate stockbook, and a third copy for trading):
1. Open the catalog item.
2. Click **+ Add Another Copy**.
3. Assign each copy its own independent condition, storage location, and purchase cost.

- **Inventory Lots (`Purchase as Lot...`)**: When acquiring bulk auction lots or mixed collections, group multiple inventory copies into a shared **Inventory Lot** (`inventory_lot`) so acquisition cost allocates pro-rata across member specimens.

### Condition, Grading & Certification
Accurate condition tracking is vital for collectors:
- **Condition State**: Choose from standard grades (e.g., *Mint Never Hinged (MNH)*, *Mint Hinged (MH)*, *Used*, *Fine*, *Extra Fine*, *Uncirculated*).
- **Grading & Certification**: Record third-party grading certificates (e.g., *PCGS*, *NGC*, *PSE*, *BPA*) along with certificate numbers and assigned grades.

### Physical Locations & Storage
Keep track of where your collectibles live:
- Manage your physical storage hierarchy under **Organize > Locations** (or via inline location creation in the Inventory Allocation / Bulk Add dialogs and EZEntry), for example `Living Room Safe > Album 1 > Page 12` or `Bank Vault > Box B`. *(Note: **Settings > Locations** configures filesystem folders on disk for databases, backups, templates, and plugins.)*
- When allocating a single item (**Inventory Allocation** dialog) or multiple items (**Bulk Add to Inventory** dialog), pick an existing location from the dropdown or click the inline **`+` (New Location)** button beside it to create a new storage location on the spot without leaving the dialog. **Quantity** sits cleanly in its own row directly beneath **Location** and displays integer counts.
- Filter the Inventory screen by location whenever you want to inspect everything stored in a specific album, box, or tray.

### Financial Tracking: Cost, Value & Sales
Omnix helps you monitor your collection’s financial health:
- **Purchase Tracking**: Record the purchase price, purchase date, and vendor/auction house.
- **Resale & Replacement Valuation**: Track both realistic **Resale / Market Value** (`current_value`) for portfolio gain/loss and **Replacement / Insurance Value** (via an optional per-item override or automatic derivation) for insurance schedules.
- **Sales & Dispositions**: When you sell, trade, or gift an item, mark its status as **Disposed / Sold**, enter the sale price and date, and Omnix will automatically compute your realized capital gain or loss.

### Valuation Assistant
Omnix includes an offline-first **Valuation Assistant** that helps you research, calculate, and maintain realistic values across stamps, coins, banknotes, and other collectibles without needing to key in catalog prices for every item.

#### How Valuation Works: Catalog Data vs. Physical Specimens
- **Catalog (Reference) Items** hold **shared market evidence** grouped by condition/market state (e.g., `Used`, `MH`, `MNH`, `UNC`): published **State Catalog Baselines**, logged **Comparable Sales**, and precious-metal specs. If you own multiple copies of the same issue, you only record market data once.
- **Inventory Items (Your Physical Copies)** hold your **actual appraisals**:
  - **Resale / Market Value** (`current_value`): What you could realistically sell the copy for—used for portfolio totals and unrealized gain/loss.
  - **Replacement / Insurance Override** (`replacement_value`, optional): An exact insured/retail figure for key pieces. When left blank, Omnix derives replacement value automatically as the **higher of**:
    1. **Configurable % of the matching State Catalog Baseline** (when *Use % of Catalog Baseline* is enabled and a baseline is logged; e.g., `30%` for stamps or `100%` by default), optionally clamped to the **Minimum Retail Floor** when *Apply minimum retail floor to Catalog %* is enabled (default ON). When an item lacks a direct catalog baseline for its own market state (for example, a *Mint Hinged (MH)* copy where only a *Mint Never Hinged (MNH)* catalog value is published) and a matching cross-state rule points to that source baseline state, Omnix falls back to the source baseline and scales the catalog replacement % proportionally by your configured rule ratio (e.g., `MH % ÷ MNH %`) when a matching source-state % rule exists, and
    2. **`max(Resale Value × Multiplier, Minimum Retail Floor)`** (used on its own when no baseline exists or whenever *Use % of Catalog Baseline* is disabled; built-in defaults `100%` catalog / `1.5×` resale / `0.10` floor / `0.05` rounding step; configure app-wide defaults in **Settings > Valuation**, database-wide overrides—plus a read-only overview of all categories with 1-click **Edit** links—in **Reference Data → Valuation Defaults**, and per-category overrides in **Reference Data → Categories**).
  - **Calculated Price Rounding Step**: Auto-calculated valuation figures (percentage rules, comparable sales medians, melt floors, and derived replacement values) are rounded to the configured increment (`0.01`, `0.05`, `0.10`, `0.25`, `0.50`, or `1.00`; default `0.05`). Manual overrides, purchase prices, catalog baselines, and fixed bulk floors remain exact.
  - **Condition Quality Multipliers & Market State Mapping**: Each condition grade in **Reference Data → Conditions** carries an optional **Valuation Quality Multiplier** (default `1.0×`) and an optional explicit **Valuation Market State** (default `Auto`, which infers from the condition code/description). Setting e.g. `1.25×` for Superb, `0.7×` for Fine, or `0.15×` for Faulty/Spacefiller scales catalog-based resale rules and catalog-% replacement values without affecting manual overrides, fixed bulk floors, melt floors, or double-discounting resale-derived replacement values; setting an explicit Market State ensures custom condition names (such as `Spacefiller` or localized grades) reliably match catalog baselines, rules, and comparable sales.
  - **Certification & Slabbed Grading Integration**: When a specimen carries third-party certification (`PCGS`, `NGC`, `PMG`, `ANACS`, `ICG`, `PSA`, `BGS`, `CGC`, `SGC`, `CAC`) without an explicit condition market-state override (and outside philatelic stamp states), Omnix automatically resolves its market state to `Graded (PCGS/NGC)`, appends the certification service and grade to **Research Live Sales** queries, and surfaces **Certified Comps** matched specifically to your slab grade (e.g., `PCGS MS-65`) ahead of broader state medians.
  - **Intact Multiples / Specimen Format**: On the **Valuation** tab of any inventory specimen, choose a **Specimen Format** (`Single`, `Pair`, `Strip`, `Block of 4`, `Plate / Cylinder Block`, `Booklet Pane`, `Full Sheet / Sheetlet`, `Coin Roll`, `Lot / Packet`) with customizable **Units** and **Format Multiplier** (e.g., `4 units × 1.25×` for a plate block). Valuation suggestions, batch rules, and catalog-based replacement values automatically scale by `units × format multiplier` while keeping `quantity` strictly for the number of separate physical blocks/rolls owned.
  - **Low-Value / Key Item Threshold, Bulk Lot Liquidation % & Complete-Set Bonus**: Configure the **Low-Value / Key Item Threshold** (default `5.00` in your base currency; configurable app-wide in **Settings > Valuation**, per database in **Reference Data → Valuation Defaults**, and per category in **Reference Data → Categories**; set to `0.00` to disable). Uncertified items valued below this threshold are treated as common/bulk items: `Bulk Floor` and older (>5y) catalog rules show **Medium confidence** instead of red **Low confidence**, **Research Live Sales** stays collapsed by default, they stay out of **Needs Attention → Low Confidence**, and they receive the optional **Bulk Lot Liquidation %** discount (default `100%` off; e.g., `25%` for common stamp lots) to display a realistic **Est. Lot Sale** figure (`Key + Bulk × Liquidation %`) in the Portfolio Summary without altering individual item prices. For collectible sets that trade at a premium when complete, set **Complete Set Bonus (%)** in the Set editor—when a set reaches 100% ownership, Omnix surfaces a separate **Complete Sets** bonus line item in the Portfolio Summary (automatically deduplicating overlapping sets so no item is double-counted).
  - **Valuation Confidence / Evidence Quality Indicator**: Every valued specimen is automatically classified into **High** (locked appraisals, precious-metal melt floors, recent comparable sales ≤24 months, or recently reviewed manual appraisals), **Medium** (catalog rules backed by editions ≤5 years old, purchase price, face value, pro-rata set allocations, older manual appraisals, or uncertified low-value items below your **Low-Value / Key Item Threshold** valued via bulk floor or older catalog rules), or **Low** (key-value or certified items backed by bulk floor estimates or catalog editions >5 years old, plus stale comparable sales >24 months). Confidence badges appear in the item editor's **Specimen Valuation** panel, aggregate as a **Confidence (H/M/L)** breakdown in the Valuation Assistant summary strip, and are exposed as `valuationConfidence` in reports.
  - **Demonetized Face Value Guard**: **Face Value Floor** suggestions are automatically suppressed for used/canceled postage (`Used`, `CTO`, `On Cover`), obsolete/pre-Euro currency codes (such as `DEM`, `FRF`, `ITL`), pre-decimal issues (e.g., pre-1971 `GBP`, `½d`, `2/6`, `10/-`), and any item whose attributes mark it as demonetized or withdrawn (e.g., `demonetized = true` or `valid_postage = false`, such as non-barcoded UK definitives). Explicit `valid_postage = true` or `legal_tender = true` attributes override the heuristic guard when needed.

#### The Three Valuation Surfaces
1. **Reference Item Market Research (`Catalogs` tab — or inline in `Details` — → Market Data & Comparable Sales):**
   - **Research Live Sales:** Launches concise, editable pre-filled searches across all matching marketplaces (**eBay Sold**, **Delcampe**, plus **HipStamp** for stamps/covers, **CoinArchives** / **Numista** for coins/banknotes, and **Heritage Auctions**). Switch in one click between **Catalog #** mode (shortened country name + your preferred publisher catalog code such as `SG 462` instead of Colnect `GB 462`) and **Title & Year** mode, tweak the visible search query bar before launching, and rely on automatic regional eBay defaults (`GBP` → `ebay.co.uk`, `AUD` → `ebay.com.au`, `CAD` → `ebay.ca`) unless you explicitly customize templates in **Settings > Valuation → Marketplace Research Links**.
   - **Precious Metal Melt Floor:** Automatically shown for coins and medals with weight and fineness specs when spot rates are set in **Settings > Valuation**.
   - **State Catalog Baselines:** Log published catalog values separated by market state (e.g., `Used`, `CTO`, `Mint Hinged (MH)`, `Mint Never Hinged (MNH)`, `On Cover`, `UNC`, or any custom state). State Catalog Baselines are the single source of truth for published catalog prices across the Valuation Assistant, Item Details, Companion view, Sets & Lots pro-rata value allocation, and Valuation/Insurance Reports. When multiple catalogs or editions exist for the same market state (e.g., `Stanley Gibbons 2015`, `Stanley Gibbons 2016`, `AFA 2026`), Omnix deterministically selects the country/category default catalog first and then the most recent edition year.
   - **Comparable Sales Notebook:** Record actual realized sale prices (with shipping, date pre-filled to today, state/grade, source auto-filled from your last-clicked marketplace link, and optional URL). Omnix groups sales by market state, prioritizes sales within the trailing 24 months for medians (flagging **Stale (>24m)** groups), and lets you **Pin** key references or **Exclude** outliers without deleting them.
2. **Specimen Valuation on Owned Copies (Inventory Editor → `Valuation` tab):**
   - Leads directly with actionable valuation suggestions (with 1-click **Apply** buttons) derived from your copy's resolved market state: **Comparable Sales** medians (prioritizing trailing 24-month sales with a **Stale (>24m)** badge when all logged comps are older), **Catalog Rules / Baselines**, **Melt Value Floor**, **Face Value**, and **Cost Basis**.
   - Click **Quick Prices** to log multiple observed sold prices at once (e.g. `12.50, 14.00, 11.50`) dated today and attributed to your last-clicked marketplace so the median updates immediately, or click **Log Sale** / **Add Baseline** for full details.
   - Expand **Research Live Sales** below the suggestions (auto-expanded whenever suggestions are missing or confidence is Low/Unvalued, and neatly collapsed otherwise) to switch between **Catalog #** and **Title & Year** queries, edit the search text directly, and open any configured marketplace.
   - Click **Apply** to set the **Resale / Market Value** and stamp its valuation basis and review date, optionally enter a **Replacement / Insurance Override** (the placeholder previews the auto-derived figure), toggle **Lock** to protect hand-priced items from batch updates, and audit past changes in **Valuation History**.
3. **Collection-Wide Tools (Navigation Drawer → Valuation Assistant):**
   - **Portfolio Summary Strip, Getting-Started Guide & Trend Chart:** Displays valuation coverage, **Est. Resale** (with a **Key** vs. **Bulk** breakdown split at your configured **Low-Value / Key Item Threshold**, default `5.00`), **Est. Replacement**, **Cost Basis**, **Unrealized** gain/loss, locked count, and melt/stale alert counts in your base currency. When your collection has no valuations yet, a dismissible 3-step **How Valuation Assistant Works** card provides 1-click jumps to Catalog Pricing, Sold Prices, and Valuation Rules (and hides automatically once your first item is valued). Click **Trend** to expand the interactive **Portfolio Value Trend** chart—automatically recording daily portfolio snapshots (overall and per category) as you open the workbench or apply batch/spot updates, plus a manual **Record Snapshot** button for custom milestones. Filter by category, time window (`3M`, `6M`, `1Y`, `All`), and toggle **Resale**, **Replacement**, and **Cost Basis** lines to separate organic re-valuation from new acquisitions.
   - **Needs Attention:** Surfaces the highest-impact items needing review with inline actions — *High-Value Unvalued* (inline value entry), *Below Melt Floor* (1-click **Apply Melt** and **Apply All Melt Floors**), *Low Confidence* (unlocked key-value or certified items backed by old catalogs >5y, stale comps >24m, or bulk floors, with inline value confirmation/edit or **Inspect**), *Stale Review* (1-click **Still Valid**), and *Bulk Floor Candidates* (shortcut to **Rules & Batch Apply**).
   - **Rules & Batch Apply:** Create priority-ordered **% of Catalog** realization rules and **Bulk Floor** rules scoped by Category, Country, Year Range, Market State, optional **Source Baseline State** (e.g., value *Mint Hinged (MH)* copies as a percentage of the *Mint Never Hinged (MNH)* catalog baseline when no MH column is published), and optional **Catalog Filter** (e.g., apply different realization percentages to *Stanley Gibbons* vs. *Scott*). Every rule change updates a live **Pre-Flight Diff** where you can check/uncheck individual items before clicking **Apply**. Locked items and items with `ACTIVE`, `RESERVED`, or `QUEUED` Storefront listings are always skipped automatically.
   - **Catalog Pricing:** Rapidly enter state catalog baselines inline (single-state or **Side-by-Side** dual-state mode such as *Used* + *MNH*) with Publisher, Edition, Currency, thumbnails, prior-edition hints, Enter-key row navigation, and batch saving. Defaults to your active category. Click **Import / Scan Page** to bulk-import baselines from a CSV/JSON file, pasted text, or **Scan Page Image** (photograph a catalog column via your phone camera QR code, choose an image file, or paste a screenshot; the bundled `catalog_page_extractor.py` plugin auto-orients and cleans the image, extracts prices via **Google Gemini**, **Local Ollama**, or **OpenCode Go / Zen** with live model discovery and Stanley Gibbons GBP pence/pounds normalization, optionally saves a JSON/CSV archive copy, and opens the selective pre-flight matching preview).
   - **Comparable Sales & Spot:** View and fetch live precious-metal spot rates online alongside a collection-wide overview of logged comparable sales, prioritizing sales within the trailing 24 months for medians, flagging **Stale (>24m)** comp groups, and highlighting items whose logged sales disagree with their current valuation with 1-click **Apply Median**.
     - **Search eBay Sold:** When the bundled **eBay Multi-Item Sold Search** plugin is installed, launch grouped eBay Sold Boolean OR searches (240/page, with automatic 1-tab HTML batch checklists for large sets) directly for your current **Catalog Pricing Filter**, **Owned Missing Comps**, or **Stale Comps (>24m)** — or jump straight from Catalog/Inventory `⋮` menus via **Valuation Assistant (Sold Prices)**.
     - **Convert Auction / eBay File:** Run any enabled sold-price converter plugin (bundled 1-click converters for **eBay Sold HTML/CSV**, **UPA Auction PDFs**, **StampAuctionNetwork (SAN)**, **Delcampe Closed Sales**, **NumisBids**, **Sixbid**, and **Generic CSV/TSV**) and hand the generated `.omc.json` feed straight into the importer.
     - **Import Sold Prices:** Load or paste an **Omnix Market Comps (`.omc.json`, `omnix_market_comps_v1`)** feed, review matched single-item comps and complete `CollectibleSet` lots (with strict country + publisher catalog-reference matching, duplicate detection, and fault-cue flagging), and selectively apply updated `COMPS_MEDIAN` and `SET_PRORATA` valuations directly to owned inventory items while skipping locked or Storefront-protected specimens.

> [!TIP]
> **Choosing an AI Vision Model for Page Scanning**
> Page scan accuracy depends significantly on the AI model selected—especially on dense catalog layouts with indented varieties, bold design-type numbers, or narrow price columns:
> - **Use a vision (multimodal) model**: Text-only models cannot read images and will return empty or hallucinated results. For local Ollama setups, Omnix sorts vision-capable models to the top and badges each model as **Vision** or **Text-only**.
> - **Prefer newer-generation, document/OCR-strong models**: Newer multimodal generations handle dense tables, fine print, and punctuation (such as centered decimal dots or daggers) noticeably better than older or very small vision models.
> - **Balance accuracy, speed, and hardware**: Hosted cloud vision models (Gemini or OpenCode) typically provide the highest accuracy on complex pages with minimal latency. When running locally via Ollama for offline privacy, pick the newest vision-capable model that fits comfortably in your GPU's VRAM—larger models generally make fewer column-alignment mistakes, while mid-sized models run faster.
> - **Always verify in the pre-flight preview**: If a model skips rows or misreads catalog numbers, try switching to another vision model or taking a tighter, evenly lit crop of a single column.

#### Recommended 80/20 Workflow (Minimal Effort)
1. **Fetch Metal Spot Rates** (for coins/bullion): Open **Comparable Sales & Spot** → **Fetch Online**, then use **Needs Attention → Apply All Melt Floors**.
2. **Appraise & Lock Your Key Items**: Focus on the top 10–20% of items (certified pieces or high-cost purchases under **Needs Attention → High-Value Unvalued**). Log 1–3 realized sales, apply the median, optionally set a **Replacement / Insurance Override**, and toggle **Lock** on.
3. **Cover Common Items with Bulk Floor Rules**: In **Rules & Batch Apply**, create `BULK_FLOOR` rules (for example, `£0.01` for common *Used* stamps and `£0.05` for common *MNH* stamps), review the **Pre-Flight Diff**, and apply in one click—no catalog lookup required.
4. **Maintain Periodically**: Check **Needs Attention** for stale reviews or items that fell below melt value, and use **Portfolio Valuation & Insurance** reports (which expose both `currentValue` and `replacementValue` / `totalReplacementValue`).

---

## 6. Sets & Series (Tracking Completeness)

A great joy of collecting is completing sets — whether that means all denominations of a commemorative stamp issue or an entire year of circulating coinage.

### Viewing and Creating Sets
1. Open the navigation drawer and select **Organize > Sets**.
2. Click **New Set**, give it a name (e.g., *1953 Queen Elizabeth II Coronation Issue*), and select its category.
3. Click **Add Items** to pick the items that comprise the complete set.

### Monitoring Completion Progress
Each set card clearly displays your completion status:
- A progress bar showing the percentage completed (e.g. `8 / 10 Owned — 80%`).
- Missing items highlighted so you can immediately see what you need to look for at upcoming shows or auctions.
- Total invested cost vs. total market valuation for the set as a whole.

### Parent Sets & Sub-Sets (Hierarchical Grouping)
Complex definitive series often span multiple paper types, printings, or perforation variations across different years (e.g. *1902–1910 De La Rue Printings* having *1902–1904 Ordinary Paper* and *1904–1910 Chalk-Surfaced Paper* varieties). Omnix supports **1-level nested sets**:
- **Creating a Sub-Set**: In the Set Editor dialog, open the **Parent Set (Optional)** dropdown to assign a parent set.
- **Roll-Up Completeness**: A parent set automatically aggregates member item counts and owned inventory items from all of its child sub-sets. The parent set's card reflects your overall series completeness without needing to manually link items twice.
- **Visual Indentation**: Child sub-sets appear directly below their parent set with a `↳` indentation symbol on the Sets screen, the top bar sets dropdown, and the Add to Set dialog.
- **Cascade Deletion**: Deleting a parent set automatically removes its child sub-sets after a confirmation warning.

### Heuristic Auto-Discovery
If you have imported a large catalog from Colnect or a CSV spreadsheet, you do not need to build sets by hand:
1. On the **Sets** screen, click **Discover Sets**.
2. Omnix scans your catalog for common series names, release dates, and commemorative titles, grouping matching items into proposed sets.
3. Review the proposals in the **Review Queue** and click **Accept** to add them to your active sets library.

### Filtering by Sets in Catalog and Inventory
You can quickly focus on any set while working in the Catalog or Inventory:
- Click the **Set** chip in the top toolbar to open the wide sets dropdown menu showing all sets available for your current country and category.
- When viewing **All Sections**, sets are grouped under collapsible section headers (e.g. *King George V*, *Queen Elizabeth II*) with sub-sets indented beneath their parent sets.
- Selecting a **parent set** automatically displays items from both the parent set and all of its child sub-sets. Selecting an individual **sub-set** scopes strictly to that specific sub-set's items.
- For collections with dozens or hundreds of sets, click **Browse All Sets...** in the dropdown to open the full **Set Picker Dialog**. The dialog allows real-time text searching across names, codes, and sections, plus horizontal section filter chips for fast navigation.
- To view all items again, choose **All Sets** from the chip dropdown or picker dialog.

### Item Details Sets Tab
When inspecting any item in the **Item Details** screen, switch to the dedicated **Sets** tab to review all parent sets and series that contain the item. The tab displays overall set completeness percentages, roll-up status across sub-sets, and the item's pro-rata allocated value. You can also quickly add the item to additional sets or edit existing set memberships directly from this tab.

---

## 7. Thematics & Topical Collecting

Collecting often crosses geopolitical borders to focus on a particular motif, subject, or narrative—such as *Space Exploration*, *Birds & Fauna*, *Sailing Ships*, *Aviation*, or *Olympic Games*. Omnix provides a first-class, relational **Thematics** subsystem designed specifically for topical curation.

### What are Thematics?
Unlike generic tags, themes in Omnix are structured entities that support hierarchical nesting (e.g., *Vehicles > Ships > Sailing*), dedicated progress metrics, automated catalog suggestions, and direct scoping in printable album pages.

### Thematic Sidebar & Completion Metrics
When exploring your catalog:
1. Open the navigation sidebar and click the **Thematics** icon (the palette symbol) at the top of the rail.
2. The sidebar displays your complete topical hierarchy:
   - Root topics (e.g. *Fauna*, *Transport*, *History*).
   - Nested sub-themes indented beneath their parent themes.
3. **Live Progress Badges**: Beside each theme name, Omnix displays real-time inventory completion statistics formatted as:
   `Theme Name (owned / total distinct items, completion %)`
   *(For example: `Sailing (12/51 owned, 23%)`)*.
4. Clicking any theme immediately scopes the catalog view, displaying the active theme pill in the **Active Selection Bar**.

### Assigning Items to Themes
To associate catalog items with thematic topics:
1. Open any item in the **Item Details** inspector screen.
2. Click the **Themes** tab in the left tab strip.
3. Review **Assigned Themes**: Currently linked themes are shown as dismissible chips with a 1-click `✕` remove button.
4. **Smart Tag Suggestions**: Omnix analyzes the item's catalog tags, keywords, and description and presents candidate topics under **Suggested from Catalog Tags** (e.g. `+ Ships`, `+ Aquatic Sports`). Clicking any suggestion immediately links it as a first-class theme.
5. Click **+ Add to Theme...** to open the theme picker dialog, allowing you to select an existing theme or type a new one on the fly.

### Bulk Adding Items to Themes
When curating dozens or hundreds of items:
1. In the Catalog view, filter or select the items you wish to group.
2. From the top bar extension menu (or item context menu), choose **Add to Theme...**.
3. In the **Add to Theme Dialog**, choose an **Existing Theme** or create a **+ New Theme** (specifying its parent topic and optional description).
4. Click **Add Items** to link all matching items in a single operation.

### Managing Themes in Reference Data
Under **Organize > Themes** in the navigation drawer, you can manage your master list of topical themes:
- Add, rename, or re-parent themes in your hierarchy.
- Provide descriptive scope notes or historical context.
- Inspect total catalog item associations across the database.

---

## 8. Designing & Printing Album Pages

Omnix includes integrated digital album creation featuring native in-process PDF compilation, visual WYSIWYG previews, and bidirectional compatibility with AlbumEasy.

```mermaid
flowchart LR
    SelectItems["1. Pick Catalog Items<br/>(Country, Year, Series)"]
    AssemblePages["2. Assemble Pages<br/>(Arrange rows, frames & captions)"]
    CompilePDF["3. Compile PDF<br/>(Built-in direct export)"]
    PrintAlbum["4. Print Album Pages<br/>(Ready for physical binder)"]
    
    SelectItems --> AssemblePages --> CompilePDF --> PrintAlbum
```

### Page Sets (Digital Albums)
1. In the navigation drawer, select **Album Pages > Page Sets**.
2. Click **New Page Set** (e.g., *Great Britain Commemoratives 1970–1979* or *Space Exploration 1960–1969*).
3. Choose your paper size (e.g. *A4*, *US Letter*, *Custom Scott/Lighthouse Album dimensions*).

### Sub-Tabbed Inspector Layout
When creating or editing a Page Set or individual Page, the editor uses a clean, two-tabbed inspector layout to keep all controls visible without excessive vertical scrolling:
- **General & Layout**:
  - **Left column**: Name, Header text, Geographic or Thematic scoping rules, Default Layout Hint (e.g. `3x2`, `2,3,2`, or `3x2, 2`), and default album template (`default.omnix`).
  - **Right column**: Paper presets, exact page width and height dimensions, and margin settings (Left, Right, Top, Bottom).
- **Typography & Mounts / Spacing**:
  - **Left column**: 3-tier typography hierarchy (Header Font, Page Text Font, and Item Font with compact 140dp input fields).
  - **Right column**: Mount borders, element spacing, and row/column gaps.

### 3-Tier Typography Hierarchy
Typography is organized into three distinct tiers:
1. **Header Font**: Controls the album/page header text at the top of the sheet.
2. **Page Text Font**: Controls standalone descriptive text elements and paragraphs on the page.
3. **Item Font**: Controls stamp box titles, captions, denominations, and catalog codes.

Individual pages can also define font family and font size overrides under **Page Attributes** (**Typography & Spacing** tab) without altering the global Page Set defaults.

### Page Options & Layout Hints
Omnix gives you fine-grained control over how stamps and captions appear on each page:
- **Page-Level Layout Hint**: While the Page Set defines a default layout pattern, each page can specify an override in the **General & Layout** tab (e.g. `3x2` for two rows of three, `2,3,2` for staggered rows, `balanced`, or `size` to group by physical dimensions).
- **Group by Size Layout Strategy**: Specifying `size` (or `group-by-size`, with optional maximum items per row such as `size, 4`) groups stamps with matching physical dimensions into dedicated, uniform rows rather than mixing stamps of disparate heights/widths on the same row.
- **Show Catalog Code & Show Issue Year**: Configured per page under **Page Options**, these toggles let you choose whether catalog references and/or issue years appear beneath the stamp mounts on that specific page.
- **Centered Single Footers**: When only one item is displayed below a stamp (e.g. only the catalog code is shown, or an item has no recorded year), Omnix automatically centers the label directly beneath the mount box for a balanced, symmetrical appearance.

### Multi-Page Auto-Pagination & Continuation Pages
When populating items from a set, running auto-layout, or changing layout hints, the number of stamps may exceed what can physically fit on a single page:
- **Automatic Multi-Page Overflow**: Omnix automatically calculates usable page height (considering margins, title, subtitle, section title/intro, and footnotes). If items exceed available vertical space, the engine distributes overflowing rows across subsequent pages, automatically generating continuation pages in sequence as needed.
- **Continuation Page Inheritance**: Continuation pages automatically inherit all layout geometry, typography, custom margins, item display toggles (`show_catalog_code`, `show_issue_year`), and selection criteria (`setId`, filters) from the originating page.
- **Section Header & Title Continuation Suffix**: Continuation pages automatically append `(continued)` to the section header (`section_title`) and page title (e.g. *"Machin Definitives (continued)"*).
- **Narrative Flow & Concluding Summary**: Opening narrative paragraphs (`section_intro`) remain on the first page, while the concluding technical section summary (`section_summary`) automatically migrates to the final continuation page where the section concludes, with full bottom clearance reserved so text is never cropped.
- **Visual Overflow Indicators & Boundary**: If stamps overflow the page height during manual arrangement, Omnix displays a red dashed **Page Limit (Overflow)** boundary line on the canvas, flags overflowing item boxes with warning badges, and displays a warning banner with a **Move to Next Page** action button.

### Interactive Live Page Preview & Progress Mode
The Page Editor and Page dialog include an interactive WYSIWYG preview toolbar:
- **Preview Loading Indicator**: When switching between pages in the Preview tab, a clean loading spinner and indicator prevent abrupt flashing of placeholder content while the page's stamps and catalog details are loaded.
- **Progress Mode Toggle (Checklist icon)**: Instantly visualize album progress directly inside the page preview without opening the designer. Owned items render in full color (displaying personal specimen photos if available), while missing items render in desaturated monochrome grayscale.
- **Hide Stamp Photos (Photo icon)**: Toggle photos on or off to inspect stamp mount placeholders showing centered denomination, colors, and title text as they appear in an empty album.
- **Detached Preview Window**: Pop the preview out into an expandable separate window for high-resolution inspection.

### Geographic & Thematic Album Scoping
When creating or editing a page set, you can tailor its scoping mode:
- **Album Scope Mode**:
  - **Geographic Mode**: Standard chronological album scoped by Country and Catalog Section (e.g., *Great Britain > King George VI*).
  - **Thematic Mode**: Topic-driven album scoped by a chosen Theme (e.g., *Sailing Ships*), with an optional secondary country filter (e.g. *Sailing Ships of Great Britain*).
- In the Page Sets list, use the tree filter chips (**All**, **Geo**, **Theme**) to filter albums by scoping mode.

### Adding Items to Pages
1. Open your page set and click **+ Add Page**.
2. Use the **Item Picker** to search your catalog and select the items to display on this page.
3. Choose a layout arrangement (single stamp, rows of two or three, blocks, or souvenir sheets).
4. Omnix automatically calculates stamp box borders based on the actual physical dimensions of each item, complete with descriptive captions, catalog numbers, and issue dates.

### Page Templates & Built-In Default
Album page sets use layout templates written in the Omnix Page DSL (`.omnix`) to define typography, margins, and stamp arrangements:
- **Internal Default Template**: The standard default template (`default.omnix`) is built directly into Omnix and runs internally from memory, keeping your computer's folders clean without auto-generating unnecessary template files.
- **Preview & Copy Actions**: In the **Template Manager** (Document icon) in the Page Sets view, `default.omnix` provides two actions: **Preview** (renders a sample page preview) and **Copy** (creates a new customizable copy, e.g. `default-copy-1.omnix`, in your Templates folder and opens it in your configured external text editor).
- **Managing Custom Templates**: All user templates in your Templates folder support four actions: **Preview**, **Edit**, **Copy**, and **Delete**.

### Compiling Printable PDFs
1. In the Page Set view or Page Editor toolbar, click **Generate PDF** (PictureAsPdf icon).
2. Omnix renders the pages directly in-process using its native Direct PDF engine, producing a clean, high-resolution vector PDF.
3. Click **Open PDF** to review the result in your default PDF reader and send it to your printer.

> [!TIP]
> **Standalone PDF Generation**: PDF compilation is entirely self-contained within Omnix—no external third-party software or compilers are required.
>
> **Optional AlbumEasy Integration**: If you wish to inspect or tweak raw scripts in the external AlbumEasy desktop application, click **Open in AlbumEasy** (Book icon). Omnix exports the layout as an AlbumEasy script, copies the path to your clipboard, and launches AlbumEasy.

---

## 9. Running Reports & Publishing Collections

Omnix includes a versatile reporting and publishing engine designed to audit, value, and share your collection. With 15 pre-seeded templates, you can generate everything from printable insurance schedules and inventory audit sheets to web showcases and interactive web components.

### Curated Formats & Runtime Selection
Every report supports curated output formats tailored to its data structure:
- **Built-in Formats**: **HTML** (with responsive CSS themes), **PDF** (print-ready vector documents), **CSV** (spreadsheet curation), **JSON** (data interchange), **Markdown**, and **Plain Text**.
- **Plugin Exporters**: Extend report output using external tools, such as the bundled **React TSX Component** exporter that compiles report data into a standalone, interactive React TypeScript component.

When running a report:
1. Open the navigation drawer and click **Reports**.
2. Select any report card (e.g. *Portfolio Valuation & Insurance*, *Web Showcase*, or *Complete Inventory Manifest*).
3. Click **Run Report** to generate using the template's default format, or click **Configure & Run** to customize options:
   - **Dataset Override**: Scope the report to a specific dataset (or all items).
   - **Format Selector**: Click between the curated format chips (e.g., switch from **HTML** to **PDF** or **React TSX Component**).
4. Click **Run Report**. Omnix compiles the report according to the chosen format and displays generation statistics (item count, execution time, and file size).

### HTML Reports, Shells & Themes
HTML reports are rendered using responsive presentation shells and themes:
- **Themes**: Switch between aesthetic visual themes like **Executive Navy**, **Modern Dark**, **Classic Parchment**, and **Compact Ledger**.
- **Responsive Layout**: Reports dynamically adjust between desktop widescreen layouts and compact mobile views.
- **Client-Side Interactivity**: Web showcases and exhibit reports feature real-time client-side search, category filters, and thumbnail lightbox popups.
- **Print Optimization**: Click your browser's Print command (`Ctrl+P` / `Cmd+P`) for clean page breaks and printer-friendly styling with dark backgrounds automatically inverted.

### Viewing, Exporting & Report Controls
From the report execution dialog (`RunReportDialog`), you can:
- **View in Browser**: Instantly preview HTML reports in your system browser (or an in-app full-screen browser on iPadOS/iOS).
- **View PDF / View Report**: Open PDF or single-file exports (CSV, JSON, Plain Text) in your native viewer or QuickLook preview on iPadOS/iOS.
- **Show in Folder**: Reveal the generated file or directory bundle in your system's file manager.
- **Copy Path & Copy Output**: Quickly copy the generated file path or raw report output directly to your clipboard.
- **Large Report Safety Warning**: Running a report with Global/All Items scope (≥ 100 items) or large match queries (≥ 500 items) prompts a confirmation dialog with estimated item counts, preventing accidental runaway processing.
- **Cancellation (Stop)**: Reports can be canceled immediately while running by clicking the **Stop** button.
- All generated reports are saved into your local **Generated Files** folder (`~/Documents/Omnix/Data/Generated/`).

---

## 10. Safeguarding Your Data (Backup & Restore)

Because Omnix stores your data locally on your device rather than in a cloud subscription, you have full ownership and privacy. Making regular backups ensures your collection records are always protected.

### Creating a Backup
1. In the navigation drawer, select **Database > Backup Database...**.
2. Choose where to save your backup file (or accept the default `~/Documents/Omnix/Data/Backups/` folder).
3. Omnix creates a safe snapshot copy of your entire SQLite database.

Upon successful completion of a database backup, export archive, or data transfer, a confirmation dialog appears with an **Open Folder** button, allowing you to instantly reveal and inspect the saved file in your operating system's native file manager.

> [!IMPORTANT]
> Always create a backup before performing large batch imports, bulk deletions, or major category restructuring.

### Automatic Backup on Application Exit
Under **Settings > General**, enable the **Backup on Exit** toggle. Whenever you close Omnix, a timestamped snapshot copy (`<database>_backup_YYYYMMDD.HHmmssSSS.db`) will be automatically created in your backups folder.

### Restoring from a Backup
If you move to a new computer or wish to roll back changes:
1. In the navigation drawer, select **Database > Restore Database...**.
2. Select your previously saved `.db` backup file.
3. Confirm the restoration. Omnix will load your backup data immediately.

### Exporting Data & Copyright Redaction
To share catalog data with another collector or transfer items between Omnix databases without exposing your personal inventory holdings:
1. In the navigation drawer, select **Database > Export Data...**.
2. Choose your **Export Scope** (**Current View** for your active country/section/search filter, or **All Items in \<Category\>**) and **Format**:
   - **JSON** *(structured archive)*: Preserves full catalog metadata, reference data, layouts, and optional archive extras via **JSON Archive Options** (**Include Images**, **Include Saved Filters**, **Include Relevant Sets**, and **Include Section Definitions**).
   - **CSV** *(tabular spreadsheet)*: Produces a spreadsheet-friendly file compatible with Excel, Google Sheets, or re-import into Omnix (images are not embedded in CSV).
3. Review the **Copyright & Third-Party Data** toggles (all checked by default for full personal backups; applies to both JSON and CSV):
   - **Include Catalog References**: Third-party catalog numbers (Scott, SG, Michel, KM, etc.).
   - **Include External Source References**: Colnect IDs and external source URLs. When unchecked, Omnix replaces external IDs with opaque Omnix UUIDs so variant links remain intact for exported parents.
   - **Include Descriptions & Notes**: Editorial prose descriptions and notes from third-party sources.
   - **Include Catalog Guide Valuations** *(JSON only)*: Third-party catalog price baselines.
4. For public sharing, click the one-click **Public Share Preset** button (which toggles to **Include All** when active) to exclude all copyright-sensitive third-party fields (plus images in JSON) at once.
5. **Filename Cues**: Full exports keep standard names (`omnix_<category>_<scope>_<timestamp>.<ext>`), partially redacted exports append `_redacted`, and fully public-safe exports append `_public` so you can tell shareable files apart from personal archives at a glance.

---

## 11. Settings & Preferences

Customize Omnix to match your collecting habits by visiting **Settings** in the navigation drawer, organized into **Core** (**General**, **Financials**, **Valuation**, **Reports**, **Selling**) and **Advanced** (**Locations**, **Tools & Plugins**, **Report Triggers**, **APIs**, **Importers**, **Transformation Rules**) sections:

### Financials (Currencies & Exchange Rates)
Under **Settings > Financials**, set your preferred base currency (e.g., `USD ($)`, `GBP (£)`, `EUR (€)`) so all valuations, costs, and profit calculations convert consistently. You can refresh live exchange rates or configure custom QuickJS exchange-rate parsers.

### Valuation Defaults, Metal Spot Rates & Marketplace Links
Under **Settings > Valuation**, configure app-wide **Replacement / Insurance Valuation Defaults** (catalog baseline %, resale multiplier, minimum retail floor, rounding step, low-value/key item threshold, and default catalog edition year), customize **Marketplace Research Links**, and manage **Precious Metal Spot Rates (per Troy Oz)** for Gold (`XAU`), Silver (`XAG`), Platinum (`XPT`), and Palladium (`XPD`) used by the Valuation Assistant and Needs Attention queue to calculate melt-value floors:
- Click **Fetch Online** to pull live spot prices automatically (defaults to the keyless `https://api.gold-api.com/price/{metal}` endpoint, or configure any custom per-metal `{metal}` / batch JSON URL).
- Fetched quotes are automatically converted into your default/base currency using your configured exchange rates, and you can manually edit, save, or clear any metal rate at any time.

### Embedded Local API Server & AI Keys
Under **Settings > APIs**, configure Omnix's embedded HTTP server (default port `8765`), which powers smartphone `/camera` photo capture, visual search, Wi-Fi Mobile Sync, local bridge item opening (`/api/open-item`), and browser clipper workflows (stepping through the active queue synced with Item Details via `/api/active-item/next` and `/api/active-item/prev`, plus Colnect lookup/single-item clipping via `/api/colnect/lookup` and `/api/colnect/clip-item`). You can also select your **Active Vision Provider** (`Auto`, **Google Gemini**, **Local Ollama**, or **OpenCode Go**) for both **Item Image Search** and **Catalog Page Scanning**, enter API keys and default vision models (with live model dropdowns for Ollama—badged **Vision** vs. **Text-only**—and OpenCode), and manage **Numista API** credentials for EZEntry lookups. Recognition and page-scan accuracy depend on the chosen model; always select a vision-capable model suited to document/table reading (see [Choosing an AI Vision Model for Page Scanning](#valuation-assistant)).

### Custom Fonts
Under **Settings > Reports**, the **AlbumEasy / Page Typography & Custom Fonts** controls let you register TrueType (`.ttf`) or OpenType (`.otf`) fonts with two-letter aliases (`MY`, `G1`, etc.) for use across digital album pages, alongside report themes and confirmations.

### Workspace Folders vs. Physical Storage Locations
- **Settings > Locations** (under *Advanced*) configures **filesystem folders** on disk for Databases, Backups, Imports, Exports, Generated PDFs/Reports, UI Layouts, Templates, Reference Data, and Plugins. Expand the optional **Workflow Overrides** subsection inside *Data Locations* to set dedicated folders for **Catalog Scans Location** (saved page-scan JSON/CSV and phone photos) and **Market Comps / Downloads Location** (default folder for sold-price converters and `.omc.json` imports; both inherit *Incoming Imports Location* when left blank).
- **Physical storage locations** (safes, binders, boxes, trays) are managed in **Configuration > Reference Data** or inside the **Inventory** screen.

### External Tools & Built-in Plugins
Under **Settings > Tools & Plugins** (under *Advanced*), configure web searches, external binaries, and two-way JSON plugins. Omnix includes `manifest.json`-registered bundled plugins—including **Coin Data Sanitizer**, **Stamp Data Sanitizer**, **Catalog & Numista Enricher**, **Image Feature Indexer**, **Image Disk Exporter**, **Catalog Page Image Extractor**, **eBay Multi-Item Sold Search**, and standalone sold-price OMC converters for **eBay Sold**, **UPA**, **StampAuctionNetwork (SAN)**, **Delcampe**, **NumisBids**, **Sixbid**, and **Generic CSV/TSV**—ready for 1-click installation via **Plugin Library**.
- **Category Scoping (`Applies to Categories`)**: Scope any tool to specific categories (e.g., *Stamps* or *Coins*) or leave it set to *All Categories* so menus stay uncluttered.
- **Keyboard Shortcuts**: Assign optional custom keyboard shortcuts (e.g., `Alt+B`, `Ctrl+Shift+G`, or `F8`) to launch tools quickly from item views, alongside the built-in **`Alt+O`** shortcut for **"Open in Browser"**.

### Data Transformation & Formatting Rules
Located under **Settings > Transformation Rules** (or **Configuration > Advanced** in the drawer), you can inspect, customize, and re-apply automated formatting and parsing rules across existing collection items.

---

## 12. Companion Mode & Wi-Fi Mobile Sync

Taking your collection to a coin fair or stamp bourse works in two ways without any cloud server:
1. **In-App Companion Mode:** Toggle **Companion Mode** in the navigation drawer to switch any Omnix instance (especially iPad/Android) into a streamlined 4-tab field shell (**Catalog**, **Want List**, **Identify**, **Sync**) operating directly on the local database.
2. **Peer-to-Peer Wi-Fi Sync (`Database > Sync to Mobile...`):**
   - Enable the Local API Server under **Settings > APIs** on Desktop, open **Menu (☰) -> Database -> Sync to Mobile...**, and pair via the QR code (saving a persistent pairing key so you do not need to re-scan every time).
   - On Mobile Companion, tap **Sync** to pull an atomic snapshot over local Wi-Fi, browse offline at the show, log new acquisitions or want-list finds, and merge deltas back to Desktop afterward.

---

## 13. Selling via Omnix BackOffice & Storefront

To list excess stock or run an online shop from your desktop catalog without exposing private collector data:
1. Enable **Enable Selling Integration** under **Settings > Selling**, configure your **Primary BackOffice URL** (default local daemon `http://127.0.0.1:8090`), optional **Alternate Publish Queue URL** (e.g. your public Omnix Storefront `/api/v1/listings?mode=queue`), API token, and sync interval, then click **Test Connection**.
2. Use the **Selling** tab when editing an inventory specimen (or select rows in **Inventory** and choose **Bulk Publish to Storefront**) to assign a SKU, asking price, Best Offer bounds, and sales channel (`Direct Showcase` / `Colnect`). Restricted jurisdictions route automatically to Direct only.
3. Click **Open Omnix BackOffice** from **Settings > Selling** to manage commercial inquiries, print A4 Packing Slips / Commercial Invoices / 4"×6" Shipping Labels, configure Storefront themes & pages, and reconcile completed sales back into your inventory. Note that databases containing `ACTIVE`, `RESERVED`, or `QUEUED` listings cannot be deleted until listings are settled.

---

## Next Steps & Advanced Features

Once you have mastered the basics of cataloging and inventory tracking, Omnix offers powerful capabilities for power users:

- **Custom Omnix Page DSL Templates**: Create tailored album page layouts using the readable Omnix Page DSL (`.omnix` files).
- **Omnix DSL Reporting Templates & Static Website Generator (SSG)**: Turn your collection into valuations, want lists, or standalone searchable HTML websites and Astro/Hugo SSG bundles.
- **Automated Report Triggers**: Configure automatic report execution on domain events in **Settings > Report Triggers**.
- **Custom JavaScript Importers**: Write custom QuickJS import scripts under **Settings > Importers** to parse bespoke auction catalogs and spreadsheets.
- **Two-Way Tool Plugins**: Connect Python scripts, image scanners, and currency converters directly into the item menu.

To explore these capabilities in depth, read the [**Omnix Advanced User Manual**](ADVANCED_USER_GUIDE.md).
