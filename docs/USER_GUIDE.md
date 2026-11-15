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
   - [Adding Items Manually](#adding-items-manually)
   - [Importing from Colnect](#importing-from-colnect)
   - [Importing Spreadsheets (CSV / JSON)](#importing-spreadsheets-csv--json)
   - [Adding Photos & Images](#adding-photos--images)
5. [Managing Your Physical Inventory](#5-managing-your-physical-inventory)
   - [Owned Items vs. Want List](#owned-items-vs-want-list)
   - [Quick Status Filtering (Owned, Wanted, Sold, Traded)](#quick-status-filtering-owned-wanted-sold-traded)
   - [Managing Multiple Specimens & Duplicates](#managing-multiple-specimens--duplicates)
   - [Condition, Grading & Certification](#condition-grading--certification)
   - [Physical Locations & Storage](#physical-locations--storage)
   - [Financial Tracking: Cost, Value & Sales](#financial-tracking-cost-value--sales)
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
9. [Running Reports & Want Lists](#9-running-reports--want-lists)
   - [Inventory Manifests & Insurance Audits](#inventory-manifests--insurance-audits)
   - [Exporting Your Want List](#exporting-your-want-list)
   - [Viewing & Exporting Report Files](#viewing--exporting-report-files)
10. [Safeguarding Your Data (Backup & Restore)](#10-safeguarding-your-data-backup--restore)
    - [Creating a Backup](#creating-a-backup)
    - [Restoring from a Backup](#restoring-from-a-backup)
11. [Settings & Preferences](#11-settings--preferences)
    - [Currency & Measurement Units](#currency--measurement-units)
    - [Configuring Physical Locations](#configuring-physical-locations)
    - [Data Transformation & Formatting Rules](#data-transformation--formatting-rules)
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
Omnix stores all your collection data in local, self-contained database files (`.db`). You can create separate databases for different collections (for example, *British Stamps* vs. *Ancient Roman Coins*).

1. Open the side navigation drawer by clicking the **Menu icon (☰)** in the top-left corner.
2. Under **Database**, select **Switch Database...**.
3. To create a new database, click **New Database**, type a name, and press **Enter**.
4. To switch to an existing database, simply click its card in the list.

### Navigating the App
The navigation drawer gives you one-click access to all primary sections:

| Section | What You Do There |
| :--- | :--- |
| **Catalog** | Explore your master reference library, add new items, or import catalog data. |
| **Inventory** | View and manage everything you physically own, track values, and check your want list. |
| **Sets** | Group related items into definitive series, commemorative issues, or annual sets. |
| **Page Sets** | Assemble digital album pages and generate printable PDFs for physical albums. |
| **Reports** | Run inventory manifests, financial gain/loss summaries, and export want lists. |
| **Settings** | Configure currencies, storage locations, external tools, and system preferences. |
| **Configuration > Advanced** | Manage data transformation rules, category schemas, and core taxonomy definitions. |

### Desktop Ergonomics & Keyboard Accelerators
Omnix adheres to desktop ergonomics standards with responsive modal containers, pinned action footers, and native keyboard accelerators:
- <kbd>Esc</kbd>: Instantly dismisses or cancels open dialogs, inspectors, and full-screen lightboxes.
- <kbd>Ctrl</kbd> + <kbd>Enter</kbd> (or <kbd>Cmd</kbd> + <kbd>Enter</kbd> on macOS): Instantly saves or confirms dialog actions without requiring mouse interaction.
- **Sidebar Dialogs**: High-density editors (such as **Edit Item** and **Edit Inventory Item**) feature an integrated left navigation rail, allowing you to jump directly between general specifications, condition/grading, and photos without vertical scrolling fatigue.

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

You can populate your collection using three convenient methods:

### Adding Items Manually
If you have unique items, unlisted varieties, or prefer typing your own descriptions:
1. Navigate to **Catalog**.
2. Click the floating **+ Add Item** button in the bottom-right corner.
3. Fill in the core details:
   - **Title**: A clear description (e.g., *1936 KGV 1d Scarlet*).
   - **Country & Year**: The issuing country and year.
   - **Denomination & Face Value**: e.g., `1d` or `$1.50`.
   - **Catalog Code & Section**: Your preferred reference code (e.g. `SG 457`, `Scott 230`, `KM #12`) and optional direct section assignment (or let it match temporal date ranges automatically).
4. Click **Save**.

### Importing Data (Colnect, Omnix Backups & Spreadsheets)

Omnix provides several pathways to bring collection data into your catalog:

1. **Colnect Imports**:
   - On [Colnect](https://colnect.com), navigate to your category and export your list (or want list) as a CSV file.
   - In Omnix, place the CSV in your Imports folder (`~/Documents/Omnix/Data/Imports/`) or open **Database > Import Data...**.
   - **Custom Folder Override**: While the import dialog defaults to your standard Imports folder, you can click **Browse...** (or **Choose Folder...** if empty) to select and import files from any custom directory on your system.
   - Omnix automatically parses Colnect headers, creating reference items, countries, categories, and catalog codes with full metadata.
   - **Multi-Selection**: When selecting files from the import list, you can click individual files to toggle them, **Shift+Click** to select a contiguous range of years or batches (e.g. *GB 1937* through *GB 1952*), or **Ctrl/Cmd+Click** to toggle specific items.

2. **Omnix Data Exports (JSON / CSV)**:
   - CSV or JSON files previously exported from Omnix (`Source:Omnix`) can be imported directly back into any Omnix database, fully preserving custom attributes, references, and system settings.

3. **Custom Spreadsheets (Excel / Google Sheets / Auction Catalogs)**:
   - Because spreadsheets from Excel or external clubs use widely different column layouts and field names, Omnix uses lightweight **Custom JavaScript Importers** powered by an embedded QuickJS engine.
   - If your spreadsheet does not match the Colnect or Omnix export format, you can register a parsing script under **Settings > Importers** (or select one from the **Custom JS Importer** dropdown in the import dialog) to map your spreadsheet's unique columns into Omnix catalog fields.

4. **Omnix Common Format (OCF / E-Commerce Feeds)**:
   - For web stores or external catalog databases (such as Shopify, WooCommerce, or Drupal/Ubercart exports), Omnix automatically recognizes the **Omnix Common Format (OCF)** (`"omnix_common_v1"`, as well as legacy `"omnix_catalog_v1"`).
   - When importing an OCF `.json` file, Omnix Desktop processes catalog & inventory entries (`items[]`), creating catalog reference entries (monarch/period sections, series sets, item specifications) and active physical inventory specimens (`FOR_SALE`), while cleanly ignoring storefront-only sections (`customers[]`, `orders[]`, `pages`) and stripping buyer PII (`Sold To`, `Buyer`, `Email`, `Phone`, etc.).
   - By default, sold items do not create inventory records in Omnix Desktop; check **"Include sold inventory items"** in the import dialog when selecting an OCF `.json` file to include `SOLD` specimens (with non-PII references like `Order #...` preserved and buyer PII omitted).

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
- **Drag and Drop (Desktop)**: Drag image files directly from your computer file manager and drop them onto any item card in Gallery view, row in Table view, or the image area in Item Details.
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

### Quick Status Filtering (Owned, Wanted, Sold, Traded)
Located prominently in the top bar of the **Inventory** screen, quick status filter chips provide 1-click dataset filtering without requiring manual search tokens:
- **All**: Displays your entire inventory collection.
- **Owned**: Filters exclusively to items currently in your physical possession.
- **Wanted**: Filters to items on your active want list.
- **Sold**: Displays records of copies you have sold or deaccessioned.
- **Traded**: Displays records of copies transferred via collector trades.

### Managing Multiple Specimens & Duplicates
If you own multiple copies of the same collectible (for example, a mint never hinged copy in an album, a used copy in a duplicate stockbook, and a third copy for trading):
1. Open the catalog item.
2. Click **+ Add Another Copy**.
3. Assign each copy its own independent condition, storage location, and purchase cost.

### Condition, Grading & Certification
Accurate condition tracking is vital for collectors:
- **Condition State**: Choose from standard grades (e.g., *Mint Never Hinged (MNH)*, *Mint Hinged (MH)*, *Used*, *Fine*, *Extra Fine*, *Uncirculated*).
- **Grading & Certification**: Record third-party grading certificates (e.g., *PCGS*, *NGC*, *PSE*, *BPA*) along with certificate numbers and assigned grades.

### Physical Locations & Storage
Keep track of exactly where your collectibles live:
- Create a hierarchy of physical locations under **Settings > Locations** (for example: `Living Room Safe > Album 1 > Page 12` or `Bank Vault > Box B`).
- When allocating an inventory item, select its location from the dropdown.
- When you want to find an item in real life, filter the Inventory screen by location to see everything stored in that album, box, or drawer.

### Financial Tracking: Cost, Value & Sales
Omnix helps you monitor your collection’s financial health:
- **Purchase Tracking**: Record the purchase price, purchase date, and vendor/auction house.
- **Current Valuation**: Update current market values to track appreciation over time.
- **Sales & Dispositions**: When you sell, trade, or gift an item, mark its status as **Disposed / Sold**, enter the sale price and date, and Omnix will automatically compute your realized capital gain or loss.

---

## 6. Sets & Series (Tracking Completeness)

A great joy of collecting is completing sets — whether that means all denominations of a commemorative stamp issue or an entire year of circulating coinage.

### Viewing and Creating Sets
1. Open the navigation drawer and select **Collections > Sets**.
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
Under **Reference Data > Themes** in the navigation drawer, you can manage your master list of topical themes:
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
1. In the navigation drawer, select **Collections > Page Sets**.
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

Omnix includes a versatile reporting and publishing engine designed to audit, value, and share your collection. With 16 pre-seeded templates, you can generate everything from printable insurance schedules and inventory audit sheets to web showcases and interactive web components.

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
- **Cancellation (Stop)**: Reports can be cancelled immediately while running by clicking the **Stop** button.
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

---

## 11. Settings & Preferences

Customize Omnix to match your collecting habits by visiting **Settings** in the navigation drawer:

### Currency & Measurement Units
- **Primary Currency**: Set your preferred display currency (e.g., `USD ($)`, `GBP (£)`, `EUR (€)`). All valuations, costs, and profit calculations will display in this currency.
- **Measurement Units**: Choose between millimeters (`mm`) and inches (`in`) for stamp and coin dimensions.

### Embedded Local API Server
Under **Settings > General**, you can configure Omnix's embedded HTTP server:
- **Enable Local API Server**: Enables local background communication for the smartphone camera capture bridge, visual search, and browser extensions.
- **Server Port**: Configures the TCP listening port (default `8765`).

### Custom Fonts
Under **Settings > General**, the **Custom Fonts** panel allows you to register custom TrueType (`.ttf`) or OpenType (`.otf`) fonts with two-letter aliases (e.g. `MY`, `G1`). These custom fonts immediately appear in typography selectors across Page Set and Page editors.

### Configuring Physical Locations
Under **Settings > Locations**, you can build a customized tree of your storage spaces (e.g. *Safe*, *Bookshelf A*, *Lighthouse Binder 1*). These locations become instantly selectable when adding items to your inventory.

### External Tools & Built-in Plugins
Under **Settings > Tools**, you can configure external applications, web searches, and Python plugins. Omnix includes bundled built-in plugins—including Visual Image Search, Image Feature Indexer, Event Hook Tester, and Pre-Decimal Currency Converters—ready for 1-click activation via the **Install Built-in Plugin** button.

### Data Transformation & Formatting Rules
Located under **Configuration > Advanced** in the navigation drawer, you can inspect, customize, and re-apply automated transformation and parsing rules (e.g. normalizing denomination notation, extracting dimensions, or standardizing catalog aliases). Clicking **Re-apply Formatting Rules** recalculates formatted fields across existing collection items based on your latest rule definitions.

---

## Next Steps & Advanced Features

Once you have mastered the basics of cataloging and inventory tracking, Omnix offers powerful features for power users:

- **Custom Omnix Page DSL Templates**: Create tailored album page layouts using the readable Omnix Page DSL (`.omnix` files).
- **Omnix DSL Reporting Templates & Static Website Generator (SSG)**: Turn your collection into valuations, want lists, or standalone searchable HTML websites and Astro/Hugo SSG bundles.
- **Automated Report Triggers**: Automatically update website exhibits or inventory manifests whenever items are added or edited.
- **Custom JavaScript Importers**: Write custom QuickJS import scripts to parse bespoke auction catalogs and spreadsheets.
- **Two-Way Tool Plugins**: Connect Python scripts, image scanners, and currency converters directly into the item menu.

To explore these capabilities in depth, read the [**Omnix Advanced User Manual**](ADVANCED_USER_GUIDE.md).
