# Omnix User Guide

Welcome to **Omnix** — an intuitive, modern, and flexible application for organizing, cataloging, and enjoying your collectibles (stamps, coins, banknotes, postcards, and more).

Whether you manage a focused topical collection or a multi-volume worldwide archive, Omnix keeps your data safe, structured, and easy to explore.

> [!TIP]
> **Need advanced technical details?**
> If you are looking for custom Jinja/Pebble templating code, Static Site Generation (SSG) bundles, embedded JavaScript plugins, SQLite schema internals, or automated report trigger hooks, please consult the [**Omnix Advanced User Manual**](ADVANCED_USER_GUIDE.md).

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
   - [Searching, Filtering & Grouping](#searching-filtering--grouping)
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
7. [Designing & Printing Album Pages](#7-designing--printing-album-pages)
   - [Page Sets (Digital Albums)](#page-sets-digital-albums)
   - [Adding Items to Pages](#adding-items-to-pages)
   - [Compiling Printable PDFs with AlbumEasy](#compiling-printable-pdfs-with-albumeasy)
8. [Running Reports & Want Lists](#8-running-reports--want-lists)
   - [Inventory Manifests & Insurance Audits](#inventory-manifests--insurance-audits)
   - [Exporting Your Want List](#exporting-your-want-list)
   - [Viewing & Exporting Report Files](#viewing--exporting-report-files)
9. [Safeguarding Your Data (Backup & Restore)](#9-safeguarding-your-data-backup--restore)
   - [Creating a Backup](#creating-a-backup)
   - [Restoring from a Backup](#restoring-from-a-backup)
10. [Settings & Preferences](#10-settings--preferences)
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

### Searching, Filtering & Grouping
- **Search Bar**: Type any text to instantly filter by item title, catalog code, country, or description.
- **Category & Country Selectors**: Switch between categories (e.g. *Stamps*, *Coins*) or filter by country and country group. When only one category or country is defined, the selector chip automatically hides to save toolbar space.
- **Catalog Section Selector**: Filter items by reign, era, or defined catalog period (e.g., *King George VI 1936–1952*, *Queen Elizabeth II*). Defaults to **All Sections** so items outside specific sections (or spanning broader years) remain fully visible. You can also quick-add new sections directly from the dropdown.
- **Sets & Series Selector**: Instantly filter your catalog or inventory to items belonging to a specific collectible set (e.g. *1935 Silver Jubilee*).
  - When **All Sections** is active, sets in the dropdown are neatly organized under **collapsible section headers** with year ranges and member item counts.
  - In large catalogs (15+ sets), clicking **Browse All Sets...** opens a dedicated **Set Picker Dialog** featuring real-time search, quick section filter chips, and smooth virtualized scrolling.
- **Ownership Filter**: Quickly toggle between **All**, **Owned Only**, or **Want List** using the status filter chips.
- **Column Customization**: Click the **Columns** button in Table view to choose which fields to display and reorder them to match your preference.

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

## 7. Designing & Printing Album Pages

Omnix includes integrated digital album creation powered by the industry-standard **AlbumEasy** engine.

```mermaid
flowchart LR
    SelectItems["1. Pick Catalog Items<br/>(Country, Year, Series)"]
    AssemblePages["2. Assemble Pages<br/>(Arrange rows, frames & captions)"]
    CompilePDF["3. Compile PDF<br/>(One-click AlbumEasy export)"]
    PrintAlbum["4. Print Album Pages<br/>(Ready for physical binder)"]
    
    SelectItems --> AssemblePages --> CompilePDF --> PrintAlbum
```

### Page Sets (Digital Albums)
1. In the navigation drawer, select **Collections > Page Sets**.
2. Click **New Page Set** (e.g., *Great Britain Commemoratives 1970–1979*).
3. Choose your paper size (e.g. *A4*, *US Letter*, *Custom Scott/Lighthouse Album dimensions*).

### Adding Items to Pages
1. Open your page set and click **+ Add Page**.
2. Use the **Item Picker** to search your catalog and select the items to display on this page.
3. Choose a layout arrangement (single stamp, rows of two or three, blocks, or souvenir sheets).
4. Omnix automatically calculates stamp box borders based on the actual physical dimensions of each item, complete with descriptive captions, catalog numbers, and issue dates.

### Compiling Printable PDFs with AlbumEasy
1. In the Page Set view, click **Generate PDF**.
2. Omnix renders the pages and invokes AlbumEasy to compile a clean, high-resolution PDF.
3. Click **Open PDF** to review the result in your default PDF reader and send it to your printer.

> [!TIP]
> Make sure AlbumEasy is installed on your computer. You can configure the path to the AlbumEasy program in **Settings > AlbumEasy**.

---

## 8. Running Reports & Want Lists

Omnix includes a comprehensive reporting suite to help you audit, value, and share your collection.

### Inventory Manifests & Insurance Audits
1. Open the navigation drawer and click **Reports**.
2. Select **Complete Inventory Manifest**, **Valuation & Insurance Summary**, or **Stock Book Row & Pocket Labels** (formatted continuous strips and cards for physical stock books).
3. Choose your output format (e.g., **HTML** for an interactive browser view, or **CSV** to open in Microsoft Excel).
4. Click **Run Report**. Omnix compiles an itemized inventory list complete with purchase prices, current replacement values, and storage locations.

### Exporting Your Want List
Never forget what items you are hunting for when attending a stamp bourse or coin fair:
1. On the **Reports** screen, select the **Want List Report**.
2. Filter by category, country, or specific series.
3. Export the report as a PDF, print it out, or view it on your mobile device.

### Viewing & Exporting Report Files
All generated reports are saved into your local **Generated Files** folder (`~/Documents/Omnix/Data/Generated/`), allowing you to archive, email, or print them whenever needed.

---

## 9. Safeguarding Your Data (Backup & Restore)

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

## 10. Settings & Preferences

Customize Omnix to match your collecting habits by visiting **Settings** in the navigation drawer:

### Currency & Measurement Units
- **Primary Currency**: Set your preferred display currency (e.g., `USD ($)`, `GBP (£)`, `EUR (€)`). All valuations, costs, and profit calculations will display in this currency.
- **Measurement Units**: Choose between millimeters (`mm`) and inches (`in`) for stamp and coin dimensions.

### Embedded Local API Server
Under **Settings > General**, you can configure Omnix's embedded HTTP server:
- **Enable Local API Server**: Enables local background communication for the smartphone camera capture bridge, visual search, and browser extensions.
- **Server Port**: Configures the TCP listening port (default `8765`).

### Configuring Physical Locations
Under **Settings > Locations**, you can build a customized tree of your storage spaces (e.g. *Safe*, *Bookshelf A*, *Lighthouse Binder 1*). These locations become instantly selectable when adding items to your inventory.

### External Tools & Built-in Plugins
Under **Settings > Tools**, you can configure external applications, web searches, and Python plugins. Omnix includes bundled built-in plugins—including Visual Image Search, Image Feature Indexer, Event Hook Tester, and Pre-Decimal Currency Converters—ready for 1-click activation via the **Install Built-in Plugin** button.

### Data Transformation & Formatting Rules
Located under **Configuration > Advanced** in the navigation drawer, you can inspect, customize, and re-apply automated transformation and parsing rules (e.g. normalizing denomination notation, extracting dimensions, or standardizing catalog aliases). Clicking **Re-apply Formatting Rules** recalculates formatted fields across existing collection items based on your latest rule definitions.

---

## Next Steps & Advanced Features

Once you have mastered the basics of cataloging and inventory tracking, Omnix offers powerful features for power users:

- **Custom Pebble/Jinja Templates**: Create customized layouts and styling for printed album pages.
- **Static Website Generator (SSG)**: Turn your entire collection into a standalone, searchable HTML website ready for web hosting.
- **Automated Report Triggers**: Automatically update website exhibits or inventory manifests whenever items are added or edited.
- **Custom JavaScript Importers**: Write custom QuickJS import scripts to parse bespoke auction catalogs and spreadsheets.
- **Two-Way Tool Plugins**: Connect Python scripts, image scanners, and currency converters directly into the item menu.

To explore these capabilities in depth, read the [**Omnix Advanced User Manual**](ADVANCED_USER_GUIDE.md).
