# Omnix Advanced User Manual

> [!NOTE]
> **Looking for the everyday guide?**
> If you are getting started or looking for day-to-day collection management, cataloging, inventory tracking, and page generation workflows, please see the [**Omnix User Guide**](USER_GUIDE.md).

Welcome to the **Omnix Advanced User Manual** — an in-depth technical and architectural reference for power users, developers, and collectors who wish to leverage Omnix's extensibility. This manual covers advanced topic areas including:
- Custom SQLite schemas, database architectures, and data migration management.
- Omnix DSL (ODSL) reporting syntax, custom report design, presentation shells/themes, and Static Site Generation (SSG).
- Event-driven report automation triggers.
- Embedded QuickJS sandboxing and custom importer plugins.
- Dynamic data transformation rules, formula engines, and Omnix Page DSL layout blueprints.
- In-process vector PDF album generation and bidirectional AlbumEasy script interchange.

---

## Table of Contents
1. [Databases (Workspaces) & Application Navigation](#1-databases-workspaces--application-navigation)
   - [Application Navigation & Drawer Hierarchy](#application-navigation--drawer-hierarchy)
   - [Organizing Your Collections: Databases vs. Categories](#organizing-your-collections-databases-vs-categories)
   - [Best Practices for Setting Up a New Database](#best-practices-for-setting-up-a-new-database)
   - [Import Overrides Editor](#import-overrides-editor)
2. [Reference Data](#2-reference-data)
3. [Catalog & Items](#3-catalog--items)
   - [Catalog Extension Menu & Bulk Operations](#catalog-extension-menu--bulk-operations)
   - [Item Context Menu & "Exclude from View"](#item-context-menu--exclude-from-view)
   - [EZEntry Rapid Intake, Shorthand Grammar & Scanners](#ezentry-rapid-intake-shorthand-grammar--scanners)
   - [Advanced Search & Grouping](#advanced-search--grouping)
   - [View-Specific Layout Editors (Catalog vs Inventory)](#view-specific-layout-editors-catalog-vs-inventory)
   - [Layout Blueprints (Sharing & Syncing Layouts)](#layout-blueprints-sharing--syncing-layouts)
   - [Viewing and Editing Items](#viewing-and-editing-items)
4. [Sets & Series (Valuation & Completeness)](#4-sets--series-valuation--completeness)
   - [Set Types & Completeness Tracking](#set-types--completeness-tracking)
   - [Heuristic Auto-Discovery & The Review Queue](#heuristic-auto-discovery--the-review-queue)
   - [Completeness-Driven Set Valuations](#completeness-driven-set-valuations)
   - [Pro-Rata Allocation Hierarchy & Remainder Cent Reconciliation](#pro-rata-allocation-hierarchy--remainder-cent-reconciliation)
5. [Data Transfer & Security (Import/Export vs Backup/Restore)](#5-data-transfer--security-importexport-vs-backuprestore)
   - [Omnix Common Format (OCF) & Fail-Fast Migration Pipeline](#omnix-common-format-ocf--fail-fast-migration-pipeline)
   - [Embedded QuickJS & Custom Importer Scripts](#embedded-quickjs--custom-importer-scripts)
   - [Bulk Image Import](#bulk-image-import)
6. [Dynamic Data Mapping: Category Schema vs. Transformation Rules](#6-dynamic-data-mapping-category-schema-vs-transformation-rules)
7. [Page Sets & Printing](#7-page-sets--printing)
   - [Omnix Page DSL Engine](#omnix-page-dsl-engine)
   - [The Data Model](#the-data-model)
   - [4-Tier Text Hierarchy](#4-tier-text-hierarchy)
   - [Page Dimensions, Presets & Resolution Precedence](#page-dimensions-presets--resolution-precedence)
   - [Page Layout Philosophy & Element-Driven Layout](#page-layout-philosophy--element-driven-layout)
   - [Catalog Item Picker & Advanced Search](#catalog-item-picker--advanced-search)
   - [Template Management & Omnix Page DSL](#template-management--omnix-page-dsl)
   - [Managing Templates](#managing-templates)
8. [Templated Reporting System & Static Website Creator](#8-templated-reporting-system--static-website-creator)
   - [Built-In System Templates](#built-in-system-templates)
   - [Categorized & Alphabetical Group Navigation](#categorized--alphabetical-group-navigation)
   - [Running, Previewing & Customizing Reports](#running-previewing--customizing-reports)
9. [Inventory Allocation, Lifecycle & Physical Locations](#9-inventory-allocation-lifecycle--physical-locations)
   - [Digital Page Sets vs. Physical Storage](#digital-page-sets-vs-physical-storage)
   - [Allocating & Managing Inventory Items (`InventoryAllocationDialog`)](#allocating--managing-inventory-items-inventoryallocationdialog)
   - [Inventory Lots & Cost Allocation](#inventory-lots--cost-allocation)
   - [Selling, Storefront Integration & Omnix Commerce Ecosystem](#selling-storefront-integration--omnix-commerce-ecosystem)
   - [Inventory Bulk Operations & Schema Customization](#inventory-bulk-operations--schema-customization)
10. [Settings, External Tools & Mobile Sync](#10-settings--external-tools)
    - [Settings Categories (11 Sections)](#general-and-location-settings)
    - [External Tools & Custom Plugins](#external-tools--custom-plugins)
    - [Embedded Local API Server & Mobile Camera Bridge](#embedded-local-api-server--mobile-camera-bridge)
    - [Peer-to-Peer Mobile Sync & Companion Mode](#peer-to-peer-mobile-sync--companion-mode)
    - [Custom Importer Scripts Manager](#custom-importer-scripts-manager)
    - [Automated Report Triggers & Event Automation](#automated-report-triggers--event-automation)
11. [Appendix: Database Design Architecture](#11-appendix-database-design-architecture)
12. [Appendix: Formula Engine](#12-appendix-formula-engine)
13. [Appendix: Acknowledgments & Credits](#13-appendix-acknowledgments--credits)

---

## 1. Databases (Workspaces) & Application Navigation

Omnix allows you to create multiple isolated environments for your collections, known as **Databases**. Each database is stored locally as an independent SQLite `.db` file on your device. Database creation, switching (**Switch Database...**), and deletion (**Delete Database...**) are supported on both **Desktop** and **iOS/iPadOS**.

- **Create Database**: Click the **New Database** button, enter a name (press *Enter* to save), and Omnix will generate a fresh environment.
- **Switch Database**: You can seamlessly switch between different databases at any time on both Desktop and iOS/iPadOS. When opening the app, it automatically reconnects to the last used database.
- **Delete Database**: From **Database > Delete Database...** (or the database selection screen), you can permanently delete an unlocked database on Desktop or iOS/iPadOS to free up space. (Note: Deleting a database permanently removes all data within it and is blocked while active, reserved, or queued Storefront listings exist.)

### Application Navigation & Drawer Hierarchy

Omnix organizes its features into a clean, collapsible side navigation drawer accessible via the hamburger menu icon (☰) in the top-left corner of the main app bar:

[![Omnix Navigation Drawer](../screenshots/navigation_drawer.png)](../screenshots/navigation_drawer.png)
*Figure: Collapsible side navigation drawer providing unified access to Catalog, Inventory, Sets, Page Sets, Reports, Valuation Assistant, Database tools, Configuration, and Settings.*

| Menu Section | Destination / Action | Description |
| :--- | :--- | :--- |
| **Catalog** | Main Catalog Screen | Master encyclopedia and reference browsing (table, card, and gallery views). |
| **Inventory** | Inventory Screen | Master physical specimen registry, financial valuation, stock lots, and selling queues. |
| **EZEntry Quick Add** | EZEntry Workbench (`Ctrl+E` / `Cmd+E`) | Rapid shorthand intake, concordance/Numista lookup, 4-channel photo capture, and Storefront Direct preview. |
| **Companion Mode** | Field / Bourse Shell | 1-tap toggle into the compact 4-tab mobile/bourse shell operating directly on the local SQLite database. |
| **Organize** | ▾ *Collapsible* | |
| ↳ *Sets* | Sets Screen | Curate definitive series, commemorative issues, auto-discovery review queue, completeness-driven valuations, and pro-rata distributions. |
| ↳ *Sections* | Sections Screen | Define chronological eras, reigns, and nested sub-sections scoped to countries or country groups. |
| ↳ *Themes* | Themes Screen | Manage hierarchical topical themes for thematic collecting and sidebar completion tracking. |
| ↳ *Locations* | Locations Screen | Manage physical inventory storage hierarchies (albums, stockbooks, binders, boxes, safes). |
| **Album Pages** | ▾ *Collapsible* | |
| ↳ *Page Sets* | Page Sets Screen | Create and curate digital album pages and compile printable vector PDFs via Omnix's native Direct PDF engine. |
| ↳ *Page Templates* | Templates Screen | Manage Omnix Page DSL (`.omnix`) page layout templates for custom album styling. |
| **Reports** | Reports Screen | Run valuation, audit, want list, and gain/loss reports, or generate standalone web showcases and SSG directory bundles. |
| **Valuation Assistant** | Valuation Workbench | Collection-wide portfolio summary & trend chart, Needs Attention triage, batch valuation rules, Catalog Pricing (inline & AI page scan), and Comparable Sales & Spot. |
| **Database** | ▾ *Collapsible* | |
| *IMPORT & EXPORT* | *Section Header* | |
| ↳ *Import Data...* | File Picker / Import Dialog | Non-destructive import of OCF (`omnix_common_v1`), Omnix JSON, Colnect CSV, or QuickJS-parsed data. |
| ↳ *Bulk Import Images...* | Bulk Image Picker | Multi-threaded bulk matcher and importer for local image folders. |
| ↳ *Export Data...* | Export Dialog | Export active collections to standalone JSON (with optional images, saved filters, sets, sections, and redaction) or CSV. |
| *MANAGEMENT* | *Section Header* | |
| ↳ *Backup Database...* | Save Dialog | Create a full 1:1 security backup copy of the active SQLite database file. |
| ↳ *Restore Database...* | File Picker | Overwrite active workspace state from a previously saved backup file. |
| ↳ *Switch Database...* | Database Selection | Switch to another collection workspace without quitting the app (Desktop and iOS/iPadOS). |
| ↳ *Delete Database...* | Confirmation Dialog | Permanently remove an unlocked database file from your device (Desktop and iOS/iPadOS; blocked while active Storefront listings exist). |
| *SYNCHRONIZATION* | *Section Header* | |
| ↳ *Sync to Mobile...* / *Pull from Desktop...* | Wi-Fi Mobile Sync Dialog | Generate QR pairing code / monitor peer-to-peer `VACUUM INTO` snapshot & delta sync (Desktop shows *Sync to Mobile...*; Mobile shows *Pull from Desktop...*). |
| **Configuration** | ▾ *Collapsible* | |
| ↳ *Reference Data* | Reference Data Editor | Centrally curate Categories, Countries, Country Groups, Conditions, Currencies, Denominations, Certification Services, Data Sources, Publishers, and Valuation Defaults. |
| ↳ *Grading Schemas* | Grading Editor | Configure per-category condition codes and custom advanced grading fields. |
| ↳ *Advanced* | ▾ *Collapsible* | |
| ↳↳ *Import/Export UI Layouts* | Layouts Manager | Share and synchronize layout blueprint JSON files across workspaces. |
| ↳↳ *Default Item Fields...* | Core Schema Dialog | Customize display labels and default system column mappings. |
| ↳↳ *Import Overrides (Global)...* | Import Overrides Editor | Tailor `*_reference_data.json` profile mappings for automated seeding. |
| ↳↳ *Data Transformation Rules* | Transformation Rules Editor | Manage import-time field normalization rules and re-apply formatting. |
| **Settings** | Application Settings | Configure General, Financials, Valuation, Reports, Selling, Locations, Tools & Plugins, Report Triggers, APIs, Importers, and Transformation Rules. |
| **About** | About Dialog | App version info, license agreements, and system diagnostics. |
| **Exit Omnix** | Exit Action | Safely flush database buffers and exit the application (Desktop). |

### Organizing Your Collections: Databases vs. Categories

A foundational architectural design choice in Omnix is the distinct division of responsibilities between **Databases (Workspaces)** and **Categories**:

- **Databases for Macro Hobby Boundaries (Hobby Isolation):**
  In practice, collectors should create separate databases for distinct collectible hobbies (e.g. `Stamps.db`, `Coins.db`, `Banknotes.db`). Different collecting disciplines operate on completely different ontologies:
  - Catalog reference publishers differ entirely (e.g., Stanley Gibbons/Scott vs. Krause/RIC).
  - Condition grading systems are specialized (e.g., *Mint Never Hinged / Lightly Hinged* vs. *F/VF/XF/AU/MS strike luster*).
  - Physical albums, binder pages, and page layout configurations are independent.
  Keeping distinct hobbies in dedicated SQLite database files ensures workspaces remain lightweight, search queries execute instantaneously, and backups or exports remain clean and isolated. Seamless switching between databases is readily available from the side navigation drawer.

- **Categories for Sub-Genre Schema Specialization:**
  Within a single hobby database (such as `Stamps.db`), **Categories** allow collectors to handle the diverse sub-genres and formats that exist within that hobby. Rather than forcing all items into a generic, rigid catalog schema:
  - **Postage Stamps**: Track standard philatelic attributes like *Perforation*, *Watermark*, *Paper*, and *Gum Type*.
  - **First Day Covers (FDCs)**: Define custom dynamic fields for *Cachet Maker*, *Cancel Town/City*, *Postmark Date*, and *Addressed vs. Unaddressed*.
  - **Booklets & Panes**: Define specialized fields for *Cover Variety*, *Pane Configuration*, *Binding/Stitching*, and *Edition*.
  - **Postal Stationery & Aerogrammes**: Track envelope knife formats, stamped impressions, and postal paper dimensions.
  - **Presentation Packs**: Track pack serial numbers, outer packaging condition, and technical insert summaries.

  Because Omnix supports dynamic schemas and category-specific UI column blueprints, switching categories immediately adapts table columns, card layouts, and entry dialogs to display the relevant fields without cluttering standard stamp records.

### Best Practices for Setting Up a New Database
When you create a brand new database, it acts as a completely blank slate. While you can manually create Reference Data, the recommended approach is to let the system dynamically construct it during data import:

1. **Dynamic Creation on Import**: Categories, Countries, and Data Sources will be automatically created on the fly when you import data (such as via CSV or from an external source like Colnect).
2. **Clean Initial Slate**: A brand new database starts clean with no pre-defined locations.
3. **Tailoring with Reference Data Blueprints**: Before importing, you can place a `[source]_reference_data.json` file (e.g., `colnect_reference_data.json`) in your Reference Data directory (`~/Documents/Omnix/Config/ReferenceData/`). This file allows you to automatically tailor the imported reference data as it's created. For instance, you can:
    - Pre-assign **Default Catalogs** to specific categories or countries (preventing "N/A" codes in your views).
    - Map long country names to **Short Names** (e.g., mapping "United Kingdom of Great Britain and Northern Ireland" to "GB") to save valuable screen space in table views.
    - Set up **Denominations** and multipliers for currencies.
    - Define category-specific starter **Locations** in each category object (or at top level) seeded dynamically on import.

> [!IMPORTANT]
> **Colnect Reference Data & Plugin Setup**:
> 1. **Reference Data Blueprints**: Omnix bundles built-in reference data profiles in `shared/src/commonMain/composeResources/files/reference_data/` — including `colnect_reference_data.json` (publishers, default catalogs, country codes & short display names like `GB` / `Great Britain`, denominations, currencies, catalog aliases, and category starter locations), plus category/generic presets (`stamps_reference_data.json`, `coins_reference_data.json`, `banknotes_reference_data.json`, and `reference_data.json`). Any built-in profile can be overridden by placing a matching `*_reference_data.json` file in your local `Omnix/Config/ReferenceData` folder (default: `~/Documents/Omnix/Config/ReferenceData/`, configurable under **Settings → Locations**) or by editing it in **Configuration → Advanced → Import Overrides (Global)…**. Any lists omitted from a custom override file automatically fall back to the built-in defaults.
> 2. **Pre-decimal GB Stamps Converter Plugin**: For British (GB) stamps, Colnect often exports face values with irregular apostrophe, shilling, or pence notations (e.g., `2'6s`, `6p`, `10/-`, `1/2`, `£1`). Omnix bundles `pre_decimal_converter.py` inside compose resources and automatically extracts it on startup to `~/Documents/Omnix/Config/Plugins/pre_decimal_converter.py`. Register it under **Settings > Tools & Plugins > Add Tool** as a Local Plugin (`python3` with argument `pre_decimal_converter.py`), or use the cross-platform `cleanItem` QuickJS hook during CSV import. Running it against imported GB items:
>    - Fixes malformed strings (e.g., `2'6s` &rarr; `2/6`, `10s` &rarr; `10/-`, `6p` &rarr; `6d`) and injects explicit currency symbol prefix/suffix overrides (`_override_currency_prefix`, `_override_currency_suffix`), ensuring values display with their canonical currency symbols (`1d`, `2/6`, `10/-`, `£1`) in cards, tables, the page editor, and album page exports.
>    - Accurately computes the total numeric value in pence (`face_value_num`, converting 12d per shilling, 240d per pound, and fractions like `½` or `1/2`), allowing items to sort correctly by face value in catalog and inventory views.

4. **Manual Tweaking**: If you do not use an import blueprint, you should visit the **Reference Data** menu post-import to assign a "Default Catalog" to your newly created Categories and Countries, and apply any preferred "Short Names" manually.

### Import Overrides Editor
Instead of editing JSON files by hand, you can use the built-in **Import Overrides (Global)** editor, opened from the main menu drawer under **Configuration → Advanced → Import Overrides (Global)…** It lets you manage `*_reference_data.json` profiles (including the standard `reference_data.json` and `colnect_reference_data.json`) across six tabs: **Catalog Aliases, Publishers, Categories, Countries, Denominations, and Locations**. You can create new profiles via the **New Profile** button, and every change is saved to disk automatically.

When multiple sources define the same location name, the first one wins: your `reference_data.json`, then any other user override files, then Omnix's built-in factory defaults.

---

## 2. Reference Data

To maintain a clean and standardized catalog, Omnix uses **Reference Data**. Reference Data acts as building blocks for your collection items. You can manage Reference Data in their respective tabs.

| Countries & Geographical Data | Thematic Master Data Editor |
| :---: | :---: |
| [![Reference Data Countries](../screenshots/reference_data_countries_overview.png)](../screenshots/reference_data_countries_overview.png) | [![Reference Data Themes](../screenshots/reference_data_theme_editor.png)](../screenshots/reference_data_theme_editor.png) |
*Figure: Reference Data Editor for curating categories, countries, themes, conditions, denominations, locations, and publisher catalogs.*

- **Categories**: Define the specialized item types you are collecting within your database (e.g., *Postage Stamps*, *First Day Covers*, *Booklets*, *Postal Stationery*). Rather than mixing unrelated hobbies in a single database, categories allow you to tailor the data schema for different formats within a hobby. Categories are incredibly powerful because they support custom **UI Schemas** and **Validation Schemas**. This allows you to define custom dynamic fields specifically for that category (e.g. *Perforation* and *Watermark* for Stamps; *Cachet Maker* and *Cancel Town* for First Day Covers). You can also assign a **Global Default Catalog** (e.g., Michel, Scott, Stanley Gibbons) for each category, and **Import** or **Export** your schemas as JSON files to easily share or back up your configurations.
- **Countries**: Define the countries or territories of origin for your items. Countries can also store their own default catalog overrides.
- **Themes**: Define and organize first-class topical subjects (e.g. *Fauna*, *Space Exploration*, *Sailing Ships*, *Aviation*) with parent-child nesting, descriptive notes, keyword matching patterns, and active catalog item link tracking.
- **Denominations**: Define historical face values and currency units (e.g., Cents, Francs, Pence) linked to countries.
- **Currencies & Exchange Rates**: Track modern and historical transaction currencies (`currency_rate` table) with base currency flags, symbols (e.g. `USD ($)`, `GBP (£)`, `EUR (€)`, `CAD ($)`, `AUD ($)`, `CHF`), and exchange conversion rates used across multi-currency acquisition tracking.
- **Certification Services**: Standardize authentication and third-party grading authorities across US and UK/European markets (e.g., RPSL - Royal Philatelic Society London, BPA - British Philatelic Association, PCGS, NGC, SGC, CGC, PMG, ANACS).
- **Conditions & Grading**: Standardize overall item conditions (e.g., Mint Never Hinged, Used, Fine). For specific categories like Stamps and Coins, Omnix also supports **Advanced Grading Schemas** (e.g., specific dropdowns for Gum, Centering, or Strike) which are automatically seeded as factory defaults and dynamically appear when allocating inventory. *(Note: To clarify, the 'factory' default settings only come into effect when a category is created, either manually or via import. Once a category exists, the defaults are only used for a reset.)*
- **Data Sources**: Record where you acquired the data or items.
- **Catalogs/Publishers**: Keep track of official reference catalogs (e.g., Michel, Yvert et Tellier).

---

## 3. Catalog & Items

The **Catalog** is where you store your actual collection. 

- **Dynamic Fields**: Because categories define their own UI Schemas, a Stamp might show fields like "Watermark" or "Perforation", whereas a Coin might show "Weight" and "Diameter".
- **Catalog Codes**: Items can be linked to official publisher catalogs (e.g., Scott: #456, Michel: #123).

You can easily navigate through your catalog using the intuitive list and table views, sorting and filtering items based on their properties.
- **Advanced Sort Builder**: Create complex, multi-field sorting rules with the visual Sort Builder. It automatically handles both standard properties and dynamic custom fields.
- **Datasets**: Save your current Search and Sort queries as a "Dataset" so you can instantly return to a specific view of your collection later. 

| Table View with Active Selection Bar | Thematic Catalog Browsing |
| :---: | :---: |
| [![Catalog Table View](../screenshots/catalog_table_view.png)](../screenshots/catalog_table_view.png) | [![Thematic Catalog View](../screenshots/catalog_thematic_view.png)](../screenshots/catalog_thematic_view.png) |
*Figure: Catalog Table View with sticky active selection bar (left) and Thematic mode browsing (right).*

### Catalog Extension Menu & Bulk Operations

The top app bar in the Catalog screen provides an extension action menu (accessible via the three-dots icon `⋮`) with manual creation and batch workflows:

- **Add Catalog Item...**: Opens `CreateCatalogItemDialog` (wrapping `EditItemDialog` in create mode), pre-filling the active category, country, and section. **Title** is optional—leaving it blank displays Omnix's auto-derived title (`derivedTitle`), while entering text stores an explicit override (`Title (Override)`). Also supports the core **`subject`** field (depiction or commemorative subject), catalog codes, draft images (including drag-and-drop), tags, and variant links.
- **Bulk Add to Inventory...**: Add matching catalog items in bulk to your inventory. The dialog allows you to configure a shared **Status** (Owned, Wanted, or In Transit), destination **Storage Location** (with an inline **`+` / New Location** button backed by `QuickAddLocationDialog`), **Condition Grade**, default **Quantity** per item (integer counts), financials (**Purchase Price** and **Current Value** per item), acquisition source (**Acquired From**), and **Acquisition Date** (with a quick *Today* shortcut), rapidly populating your physical collection from catalog search results.
- **Bulk Add to Wishlist...**: Add selected reference items directly to your Wishlist with status `WANTED`, optionally setting priority or target purchase price parameters without requiring physical storage locations.
- **Bulk Add to Theme...**: Batch assign all matching or selected items to a designated topical theme via the **Add to Theme Dialog**, creating a new theme or linking to an existing topic.
- **Bulk Run Custom Tool / Plugin**: Execute any registered two-way JSON plugin or external tool across all selected items simultaneously. Omnix batches the selected item metadata into a single array payload for high-throughput batch processing (e.g., automated stamp identification or catalog pricing lookups).
- **Bulk Delete...**: Safely delete multiple selected catalog reference items and their associated records after a confirmation prompt.

### Item Context Menu & "Exclude from View"

Each item card and table row across both the **Catalog** and **Inventory** screens provides an item-level context action menu accessible by clicking the three-dots button (`⋮`) or right-clicking on the item.

Key item actions include:
- **Detail**: Opens the full Item Details screen for inspecting specifications, images, physical copies, catalog publisher codes, and variants.
- **Exclude from View**: Temporarily hides the item from the current browsing list without deleting or modifying any data in the database. Selecting this action appends or merges an `id NOT IN ('<uuid>')` exclusion clause directly into the active search query.
  - **Undo**: A transient snackbar notification (*"Excluded item from view"*) appears at the bottom of the screen with an **Undo** action button to immediately restore the excluded item.
  - **Smart Query Merging**: If multiple items are excluded successively, Omnix automatically consolidates them into a single, clean clause (such as `id NOT IN ('uuid1', 'uuid2')`) rather than cluttering the search bar with repeated `AND` statements.
  - **Interaction with Saved Datasets**: Because a Saved Dataset is defined by its exact saved query, adding an ad-hoc exclusion clause transitions the view into a custom queried subset of items. If you undo the exclusion or clear the exclusion clause from the search bar, the query matches the dataset again and the dataset name indicator reappears.
  - **Manual Query Editing**: You can also review, edit, or delete the `id NOT IN (...)` clause directly in the search text bar at any time to restore excluded items.
- **Add to Inventory / Add to Wishlist**: Quickly creates a new physical or wishlist instance from the catalog item.
- **Add to Page Set**: Adds the reference item to an album page layout.
- **Custom Tools & Plugins**: Executes registered external tools or scripts directly for the selected item.
- **Delete**: Permanently removes the item and associated records after confirmation.

### EZEntry Rapid Intake, Shorthand Grammar & Scanners

Opened from anywhere via <kbd>Ctrl</kbd>/<kbd>Cmd</kbd>+<kbd>E</kbd>, the navigation drawer (**EZEntry Quick Add**), or the Inventory toolbar bolt icon, the **EZEntry Workbench** (`EZEntryDialog.kt`) enables high-throughput intake:

- **Single-Line Shorthand Grammar (`IntakeSanitizer` & `IntakeQueryTokenizer`):**
  - Type natural shorthand such as `gb 1953 crown vf £5`, `gvi 2/6 xf`, or catalog refs like `KM# 907`, `S.4147`, `SG 462`, `Sc 230`, `Mi 120`, `Yt 88`.
  - Recognizes shorthand monarch tokens (`vic`, `ed7`/`edvii`, `gv`, `gvi`, `qe2`), British pre-decimal denominations (`2/6`, `2/-`, `1/2d`, `1d`), world currencies, condition grades, and asking/purchase prices.
  - **Calendar Normalization:** Automatically converts non-Gregorian issue dates (Thai Buddhist Era `BE`, Islamic Hijri `AH`, Iranian Solar Hijri `SH`, Taiwan `ROC`), Ancient `BC` dates, No-Date (`ND`), and starred/circa years.
- **Pluggable Reference Resolvers & Image Rights:**
  - **Local Catalog Search:** Ranked SQL matching over `reference_item_view`.
  - **British Coin Concordance (`BritishCoinConcordanceResolver`):** Instant 0ms offline lookup for standard UK coins (Spink, KM#, composition, weight, diameter, edge).
  - **Numista v3 API (`NumistaReferenceResolver`):** When a Numista key is configured in **Settings > APIs**, queries `api.numista.com/api/v3/types` for specifications. External reference photos fetched from Numista are automatically tagged `ImageRightsStatus.THIRD_PARTY_RESTRICTED` so they remain local reference previews and are never published to public storefronts.
- **Four-Channel Specimen Photography & Sticky Defaults:**
  - Attach copies via **drag-and-drop** (multi-file), **clipboard paste**, **Wi-Fi smartphone camera** (`/camera?mode=clip&itemId=__ezentry__`), or desktop **flatbed scanners** (Linux SANE `scanimage` and Windows WIA). Includes 90° clockwise rotation, 1:1 center-square crop, and Obverse/Reverse swap.
  - Persists sticky session defaults (`Category`, `Location` + inline location creation, `Lot`, `Currency`, `Scanner`, `DPI`).
- **Live Storefront Preview & Rapid-Fire Submission:** Preview renders the item strictly using `OWNED` specimen photos (`StorefrontCardPreview.kt`). Press <kbd>Ctrl</kbd>/<kbd>Enter</kbd> to save (`OWNED`) and stay open on a blank card for rapid-fire entry, or <kbd>Ctrl</kbd>+<kbd>Shift</kbd>+<kbd>Enter</kbd> to save and mark `DIRECT` for Storefront publishing (when Selling is enabled).

### Advanced Search & Grouping
Omnix supports powerful querying using both a visual **Advanced Search Dialog** and a text-based **Search Bar**.

- **Visual Query Builder**: Clicking the advanced search icon opens a visual builder where you can add conditions row by row (e.g., `Year >= 1950`, `Face Value IS NULL`, `ID NOT IN ('uuid1', 'uuid2')`, `Catalog Code GLOB "GB*[0-9]"`).
- **Supported Operators**: The query engine and visual builder support standard comparison operators (`=`, `!=`, `<`, `>`, `<=`, `>=`), string matching (`LIKE`, `NOT LIKE`, `STARTSWITH`, `ENDSWITH`, `INCLUDES`), Unix wildcard pattern matching (`GLOB`, `NOT GLOB`), existence (`IS NULL`, `IS NOT NULL`), and set membership:
  - **`IN`**: Matches items where the field value belongs to a list of options (e.g., `year IN (1937, 1938)`).
  - **`NOT IN`**: Excludes items matching a list of options (e.g., `id NOT IN ('uuid1', 'uuid2')`).
  - **`GLOB` / `NOT GLOB`**: Native pattern matching supporting Unix shell-style wildcards and character classes. Unlike `LIKE` (which uses SQL `%` and `_` wildcards and does not support regex character classes), `GLOB` supports:
    - `*`: Matches zero or more characters (e.g., `GB*`).
    - `?`: Matches exactly one character.
    - `[...]`: Matches any character enclosed in the brackets or character range (e.g., `[0-9]` for digits, `[a-z]` for lowercase letters).
    - `[^...]`: Inverts the character class to match any character NOT enclosed in the brackets (e.g., `[^0-9]`).
    - *Example*: `catalog.code GLOB "GB*[0-9]"` matches catalog codes starting with `GB` that end with a number (excluding letter suffix variants like `GB 463a`). Conversely, `catalog.code NOT GLOB "*[0-9]"` isolates items ending with letters (sub-types/variants). Note that `GLOB` is case-sensitive.
  - **`NOT LIKE`**: Excludes items whose field matches a SQL wildcard pattern (e.g., `title NOT LIKE "%Overprint%"`).
- **Grouping Limitation**: The visual query builder creates a *flat* list of conditions sequentially (`A AND B OR C`). It does **not** currently support nested logic or parentheses grouping.
- **Declarative Query Engine & Natural Aliases**: Under the hood, Omnix's `DynamicQueryBuilder` uses a declarative column registry (`QueryColumnRegistry`) to map intuitive field names (such as `id`, `uuid`, `country`, `year`, `face_value`, `publisher`, `format`, `series`, `color`, `composition`, `watermark`, `perforation`, `status`, `location`) directly to database columns and dynamic JSON paths, allowing natural queries without memorizing internal database column names.
- **Dual-Case Support (`snake_case` & `camelCase`)**: You can freely use either external database/SQL format (e.g. `catalog_code`, `issue_year`, `purchase_price`, `condition_code`) or developer/camelCase format (e.g. `catalogCode`, `issueYear`, `purchasePrice`, `conditionCode`) in the search bar and filter datasets. Both styles resolve to the same underlying columns identically.
- **Power User Text Queries**: If you need complex nested logic, you can type it directly into the main search text bar using parentheses. For example: `face_value IS NULL AND (catalog.code != "GB 504d" OR catalog.code IS NULL)`.
  - *Warning*: If you type a parenthesized query in the text bar and then open the visual query builder, the visual builder will flatten your query and strip the parentheses. Use the text bar exclusively for complex grouped queries.
- **Inventory Search Too**: The Inventory screen uses the same query engine, so advanced search, natural field aliases, and the Sort Builder all work there as well — including inventory-specific fields like `location`, `quantity`, `status`, and `catalog_code` (or `catalogCode`).

[![Advanced Search Query Builder](../screenshots/advanced_search_dialog.png)](../screenshots/advanced_search_dialog.png)
*Figure: Visual Query Builder with structured condition rows, operators, dynamic custom fields, and real-time match count.*

A sticky status bar at the bottom of the screen keeps you oriented by displaying your active database, category, and dataset context, along with current item counts. Navigating through large catalogs is effortless with continuous scrolling—just scroll down, and more items will automatically load. On desktop platforms, a dedicated vertical scrollbar provides immediate position feedback, mouse-wheel scrolling, and thumb dragging to rapidly jump through loaded items across Table, Card, and Gallery views.

### View-Specific Layout Editors (Catalog vs Inventory)
Omnix allows you to completely customize how your items are displayed by dragging and dropping UI elements. Layouts in Omnix have a **fine-grained scope**: your settings for the Catalog grid are completely separate from your settings for the Inventory grid.

To customize your workspace, click the **Layout Settings** (ViewQuilt) icon in the top app bar. This opens a dedicated layout editor for the screen you are currently viewing.

**1. Grid and Card Editors** (Accessed from the main Catalog/Inventory tabs)
From here, you can:
- **Toggle Visibility**: Show or hide specific standard and dynamic columns.
- **Reorder Columns**: Drag and drop columns to rearrange them.
- **Adjust Layouts**: Set column weights (widths), text alignments, and custom column header abbreviations.
- **Card View Specifics**:
  - **Configurable Label Width**: Adjust the exact width allocated to field labels (default 80dp). Expand this width to prevent long custom schema names from truncating, or shrink it for compact, high-density browsing.
  - **Vertical Colon Alignment**: Card field labels are automatically formatted and right-aligned with colons, creating a crisp, neat vertical alignment down the card.
  - **Spacing & Image Sizing**: Customize image sizes, image-to-field spacing, and body column separation.
  - **Compact Show Images Checkbox**: Toggle image display on cards to switch between photo-rich cards and dense, multi-column property sheets.
  - **Title Field Controls**: Choose how many fields appear in the title row and whether specific title fields should repeat in the card body.

[![Catalog Card View](../screenshots/catalog_card_view.png)](../screenshots/catalog_card_view.png)
*Figure: Catalog Card View showing multi-column layout, variant tags, and vertical colon alignment.*

- **Gallery View Specifics**:
  - **Three Caption Slots**: Configure a **Primary**, **Secondary**, and **Tertiary** caption shown under each gallery thumbnail. Each can be "None", any available column, or a **Custom Expression…** built with the formula editor.
  - **Caption Formulas**: Captions support `{Field}` interpolation with pipe fallbacks, e.g. `{Catalog Ref} - {Location|Unassigned} (Qty: {Quantity|1})` or `{Condition} • {Current Value|$0.00}`. Both catalog fields (Catalog Ref, Title, …) and inventory fields (Location, Quantity, Condition, Status, Purchase Price, Current Value, Acquired From, Sold Price, Sold Date, Realized Gain / Loss, Unrealized Gain / Loss) resolve automatically.
  - **Item Sizing, Spacing & Shape Breaks**: Configure independent sliders for **Item Size** (60–300dp), **Row Spacing** (4–48dp), and **Column Spacing** (4–48dp). Enable **Break Rows on Shape Change** to group stamps by geometry (portrait, square, landscape) with centered rows, shape-adaptive row heights, and aspect-matched stamp mounts.

[![Gallery Layout Options](../screenshots/gallery_layout_options.png)](../screenshots/gallery_layout_options.png)
*Figure: Gallery Layout Options panel with caption formula slots, dimension controls, and shape-adaptive row breaks.*

[![Catalog Gallery View](../screenshots/catalog_gallery_view.png)](../screenshots/catalog_gallery_view.png)
*Figure: Catalog Gallery View displaying thumbnail cards, catalog source badges, and customizable caption slots.*

**2. Details and Edit View Editors** (Accessed from inside an Item's Detail screen or Edit Dialog)
By clicking the Layout Settings icon while viewing or editing a specific item, you open a powerful drag-and-drop hierarchy builder:
- **View Directives**: You can directly inject visual layout elements into the UI:
  - **+Section**: Group related fields under a clear header.
  - **+Spacer**: Add vertical breathing room between elements.
  - **+Image**: Insert an image gallery exactly where you want it.
- **Drag and Drop**: Drag fields and directives up and down to construct your perfect form layout sequentially.
- **Schema Access**: If you need to add brand new data fields to your database, you can click "Open Global Schema Editor" directly from these view editors.

*Note: Visual elements like Spacers, Sections, and Images are purely view-related. They only exist in your Layout Settings, leaving your underlying database schema clean and strictly focused on raw data.*

### Layout Blueprints (Sharing & Syncing Layouts)
If you spend time perfectly arranging your table columns, gallery card sizes, and the exact arrangement of Sections and Fields inside the Item Details editor, you can save those settings as a **Layout Blueprint**. 

1. **Creating a Blueprint**: Open the **Layout Settings** side panel in the main Catalog/Inventory grid and click the **"Save as Layout Blueprint"** (floppy disk) icon. This bakes your entire configuration for that specific category (e.g. "Coins") into a standalone JSON file.
2. **Export Location**: The blueprint is immediately saved to your `Layouts` folder (by default, `~/Documents/Omnix/Config/Layouts/<category>_layouts.json`). This file contains the complete layout for all views (table, card, details, and editor forms) and your dynamic schema definitions.
3. **Resetting to Blueprints**: If you ever mess up your layout by hiding or moving too many columns, simply open the Layout Settings panel and click the **"Reset to Blueprint"** icon. This will instantly wipe your active session changes and reload the `<category>_layouts.json` file from your Layouts folder. If no file exists there, it will fall back to Omnix's smart built-in defaults.

**How it works under the hood (The 3-Tier Hierarchy & Smart Merging)**:
Layouts in Omnix aren't just one-time templates used at creation. Every time you open a category, Omnix determines how to display your tables and cards using a strict 3-tier fallback system:

1. **Local DB Overrides (Absolute Precedence)**: Omnix first checks your local database. If you have *manually* dragged a column, added a Section, or toggled a visibility switch in the UI, those specific tweaks are saved permanently in the database (`system_settings`) and take ultimate precedence. 
2. **The Blueprint JSON (Tier 2)**: If you haven't made manual tweaks (which happens when you **create a new category** or click "Reset to Blueprint"), Omnix checks your `~/Documents/Omnix/Config/Layouts/` folder for a file like `<category>_layouts.json`. 
3. **Compiled Factory Blueprints (Tier 3)**: If no JSON file exists in the Layouts folder, it falls safely back to the smart built-in factory defaults compiled into the application (`SysCategoryDefaults.FACTORY_LAYOUT_BLUEPRINTS` for Stamps, Coins, Banknotes, and Generic).

**Smart Fallback Merging:**
If your external blueprint JSON only specifies certain views (e.g., custom details view) or lacks a schema definition, Omnix's `LayoutDefaultsManager` automatically performs a non-destructive merge—preserving your customized views while automatically backfilling missing views or schemas from the built-in factory defaults.

> [!TIP]
> **Blueprints are for Seeding**
> Because your Local DB Overrides take absolute precedence, manually editing a Blueprint JSON file externally will *not* change a category you have already tweaked in the app. Blueprints are primarily invoked to cleanly seed the layout when a new category is imported or created.

### Viewing and Editing Items
You can view an item's details by clicking on it in the catalog, or by opening its context menu (via the three-dots icon) and selecting **Detail**. This opens the **Item Details Screen**, providing a comprehensive view of the item across several dedicated tabs:

[![Item Details Screen](../screenshots/item_details_view.png)](../screenshots/item_details_view.png)
*Figure: Item Details Screen displaying reference catalog properties, primary image with image counter, and reference metadata.*

- **Details**: Displays reference catalog properties formatted sequentially based on your custom Detail Layout (complete with Sections and Spacers). If the item belongs to one or more Sets & Series, a dedicated **Sets & Series Membership** card displays the parent set names, completeness percentages, and the item's pro-rata allocated value calculated from the latest set valuation.
- **Images (Unified Dual-Layer Gallery)**: Omnix features a unified image viewing experience that combines official catalog reference photos and high-resolution photos of your actual physical copies in one place:
  - **Segmented Filter Chips**: Quickly filter the gallery with chips for **All** (total count), **Catalog**, and **Inventory**.
  - **Provenance Badges**: Every photo card clearly indicates its origin using compact provenance badges: `Cat.` for official reference images, or `Inv: [Condition] • [Location]` (e.g., `Inv: VF • Safe Box 1`, or `Inv.` when no details are specified) for physical copy photos.
  - **Image Captions & Smart Fallback**: Both reference images and physical copy photos support rich captions describing specifics (e.g. centering notes, cancel details, or certificate info). When no explicit caption has been entered, Omnix intelligently synthesizes a clean, centered fallback caption from the original filename (e.g. converting bulk-imported `colnect-12345-front.jpg` into `"Front"` and `colnect-12345-watermark.png` into `"Watermark"`, while gracefully suppressing raw database identifiers and generic camera prefixes).
  - **Single Image Export to Disk**: Any database-stored image can be exported directly to the local filesystem without opening an edit session:
    - **Card Quick Export**: Click the download icon button on any card in the Images tab.
    - **Lightbox Export**: Click the download icon button in the top action bar of the full-screen Lightbox inspector.
    - **Smart File Naming**: Automatically infers the correct file extension from image binary data (JPEG, PNG, GIF, WEBP) and builds clean, sanitized default filenames based on catalog identifiers and captions.
  - **Interactive Lightbox**: Clicking any image opens a full-screen Lightbox inspector with smooth zooming, panning, image rotation, keyboard navigation, centered caption overlays, and provenance pill overlays.

[![Item Details Images](../screenshots/item_details_images.png)](../screenshots/item_details_images.png)
*Figure: Unified dual-layer image gallery with segmented filter chips (All, Catalog, Inventory).*

- **Catalogs**: Displays all catalog reference numbers and publisher codes linked to the item (e.g., Scott, Michel, Stanley Gibbons, Yvert).
- **Themes**: Review and curate assigned first-class topical themes (e.g. *Sailing Ships*, *Aviation*). Omnix analyzes item metadata and presents 1-click **Suggested from Catalog Tags** chips (e.g. `+ Ships`, `+ Sports`) to convert loose tags into structured themes instantly.

[![Item Details Themes](../screenshots/item_details_themes.png)](../screenshots/item_details_themes.png)
*Figure: Thematic assignment tab showing assigned themes and 1-click suggested themes from catalog tags.*

- **Variants**: Explore related items (major, minor, and overprint variants). When a variant group's base item is missing from your database, Omnix will explicitly indicate that the root item could not be found to help explain flat hierarchies.

[![Item Details Variants](../screenshots/item_details_variants.png)](../screenshots/item_details_variants.png)
*Figure: Variant tracking tab showing Major Variant Group hierarchy with stamp and watermark previews.*

- **Sets**: Review all parent collectible sets and series that include this item:
  - **Membership & Completeness**: View parent set titles, member item counts, completeness percentage badges, and roll-up status across 1-level child sub-sets.
  - **Pro-Rata Valuation**: Inspect this item's specific allocated financial valuation derived from the latest set market appraisal.
  - **Direct Management**: Click **Add to Set** to link the item to additional sets or modify existing set assignments immediately.

[![Item Details Sets](../screenshots/item_details_sets.png)](../screenshots/item_details_sets.png)
*Figure: Collectible sets and series membership tab with completion status and pro-rata allocated valuation.*

- **Inventory (Physical Copies & Financials)**: Displays all physical copies and instances allocated to this reference item:
  - **Copy Photo Thumbnails**: Each copy card displays a 64dp thumbnail preview of the copy's primary photo (or a camera placeholder if none has been attached yet).
  - **Lifecycle & Financial Summary**: Shows the item's current status (`Owned`, `Wanted`, `Sold`, `Traded`, `In Transit`), condition grade, storage location, quantity, acquisition date, acquisition vendor/source (`acquired_from`), purchase price, and current market valuation (`current_value`).
  - **Gain / Loss Displays**: Color-coded badges automatically display **Unrealized Gain / Loss** for active holdings or **Realized Gain / Loss** for disposed (`Sold`/`Traded`) items.
  - **Quick Actions**: Add another copy with **"Add to Collection"** or tap the Edit icon on any instance to open its allocation dialog.

[![Item Details Inventory](../screenshots/item_details_inventory.png)](../screenshots/item_details_inventory.png)
*Figure: Physical inventory instances allocated to the catalog item with condition, location, and acquisition details.*

To maintain a clean and focused interface, editing is accessed from within the detailed view (while manual creation is invoked via **Add Catalog Item...** in the Catalog overflow menu `⋮`):
- **Edit Item / Add Catalog Item Dialog**: Accessed by clicking the Edit (pencil) icon in the header of the Item Details Screen (or **Add Catalog Item...** in create mode). Allows you to modify catalog reference properties—including the optional **Title** override (leaving blank falls back to the auto-derived title) and the core **Subject** depiction field—using its dedicated Edit Layout configuration, upload/drag-and-drop, delete, reorder, or caption catalog reference images (`reference_item_image`), manage publisher catalog codes, and organize tags. It features built-in validation based on the category schema and intelligent autocompletion.
- **Inventory Allocation Dialog**: Accessed via "Add to Collection" / "Add to Wishlist" or by editing a specific inventory copy. Manages physical instance properties, financial tracking, storage allocation, disposition details, and dedicated specimen photos (`inventory_item_image`).

---

## 4. Sets & Series (Valuation & Completeness)

Collecting often revolves around completing cohesive groupings—such as definitive series, annual commemorative issues, or thematic sets. Omnix provides a first-class **Sets & Series** subsystem that tracks set completeness, discovers candidate groupings automatically, records holistic set market valuations, and calculates pro-rata allocated values down to individual catalog items.

### Set Types & Completeness Tracking
Sets are categorized into five distinct domain types:
- **Series (`SERIES`)**: Long-running definitive or thematic stamp or coin series spanning multiple denominations or years (e.g., *Great Britain Wilding Definitives 1952–1954*).
- **Commemorative Issue (`COMMEMORATIVE_ISSUE`)**: Groups of stamps or coins issued on the same day or commemorating an event (e.g., *1953 Coronation Issue*).
- **Thematic Set (`THEMATIC_SET`)**: Topic-oriented sets spanning disparate countries or dates (e.g., *Space Exploration 1969*).
- **Year Set (`YEAR_SET`)**: Complete annual emissions for a given country and category.
- **Custom / Other (`CUSTOM`)**: User-defined collectible groupings.

Each set maintains:
- Name, code, and optional description.
- Associated Category and Country.
- Start and end release years.
- Expected items count (`expected_items_count`) vs. confirmed member items count (`member_items_count`).
- Auto-discovery provenance flag (`is_auto_discovered`).

**Completeness Badges**:
Completeness is calculated as the ratio of owned items (items with at least one `OWNED` physical inventory copy) to the total expected or confirmed items:
- **Full (100%)**: Highlighted in green with a `Complete (100%)` badge.
- **Partial (> 0% and < 100%)**: Highlighted in amber showing exact item counts and percentage (e.g., `4 / 6 items (66.7%)`).
- **Unstarted (0%)**: Highlighted in gray with `0 / N items (0%)`.

### Nested Sets (1-Level Parent Set & Sub-Set Hierarchy)
Many philatelic and numismatic series feature technical subdivisions — such as a definitive contract spanning multiple printers, paper formulations, watermark types, or perforation variations (e.g. *1902–1910 De La Rue Printings* containing *1902–1904 Ordinary Paper*, *1904–1910 Chalk-Surfaced Paper*, and *1902 High Values*).

Omnix supports **1-level nested sets** (Parent Set &rarr; Child Sub-Sets):

- **Database Model & Foreign Key**: The `collectible_set` table includes an optional `parent_set_id TEXT REFERENCES collectible_set(id) ON DELETE CASCADE`.
- **Enforcing 1-Level Depth**: Sets are either top-level parent sets or 1-level sub-sets. In the **Edit Set Dialog**, the "Parent Set (Optional)" dropdown automatically excludes the current set and any existing sub-sets, strictly preventing circular references and nesting beyond one level.
- **Roll-Up Completeness & Member Counts**: The underlying `collectible_set_view` rolls up distinct member items and owned inventory copies from child sub-sets to the root parent set:
  $$\text{Parent Member Items} = \text{COUNT}(\text{DISTINCT } \text{items in parent} \cup \text{items in child sub-sets})$$
  This allows collectors to curate stamps directly into their granular technical sub-sets while the parent set card accurately reflects aggregate completeness, total invested cost, and market valuation for the entire series.
- **Visual Indentation (`↳`)**: Across the **Sets Screen**, the **Top Bar Set Selector Dropdown**, and the **Add to Set Dialog**, child sub-sets are rendered immediately beneath their parent set with a visual `↳` prefix and indentation.
- **Cascade Deletion**: Deleting a parent set triggers SQLite cascade deletion of its child sub-sets. The deletion dialog displays an explicit warning highlighting the number of child sub-sets that will be removed.
- **Dynamic Query Engine Integration**: The `DynamicQueryBuilder` transparently resolves parent-child relationships for `set:` and `set_id:` filters. Querying for a parent set (by exact name, `IN` list, or ID) automatically matches reference items belonging to the parent or any of its child sub-sets. Querying a child sub-set isolates strictly that sub-set's items.

### Heuristic Auto-Discovery & The Review Queue
Omnix features a non-intrusive heuristic discovery engine that inspects your reference catalog to detect sets:
1. **Series-Based Discovery**: Groups reference items where `details.Series` matches, requiring at least 2 items.
2. **Commemorative Same-Day Discovery**: Groups reference items sharing the same `issue_date` where `details.Emission == "Commemorative"`, requiring at least 2 items.

**The Candidate Review Queue**:
- Auto-discovered candidates are never forcibly merged into your catalog without confirmation.
- Clicking **"Auto-Discover"** in the Sets screen toolbar scans the selected category and presents candidate sets in an interactive **Candidate Review Queue** dialog.
- For each candidate, you can review its suggested name, detected date range, and member items.
- You can **Confirm** a candidate to promote it to a verified set, or **Dismiss** it to remove it from the review queue.
- Items already part of confirmed sets are automatically excluded to prevent duplicate prompts.

### Completeness-Driven Set Valuations
A set can have multiple historical valuations recorded (e.g., from catalog publisher listings, auction records, or dealer price lists). Omnix evaluates the net collection value for the set based on its current completeness:
- **At 100% Completeness**: The set is awarded its full aggregate set valuation (capturing the collector premium of possessing a complete intact set).
- **Under 100% Completeness**: If missing member items have catalog prices, the valuation is computed as `set_valuation - sum(missing_items_catalog_prices)`. If catalog prices are unavailable or the resulting value is negative, the engine cleanly falls back to the sum of known catalog prices of owned items.

### Pro-Rata Allocation Hierarchy & Remainder Cent Reconciliation
When a holistic valuation is recorded on a set (e.g., £90.00 for a definitive series), Omnix can distribute that lump-sum value across member items using an intelligent allocation hierarchy:
1. **Catalog Ratio (`CATALOG_RATIO`)**: Allocates value proportionally based on individual catalog reference prices (`catalog_price / total_catalog_price * set_price`).
2. **Face Value Ratio (`FACE_VALUE_RATIO`)**: If catalog prices are unavailable, allocates proportionally based on numeric face value (`face_value_num / total_face_value * set_price`).
3. **Equal Split (`EQUAL_SPLIT`)**: Divides the total value equally across all member items.
4. **Lump Sum Only (`LUMP_SUM_ONLY`)**: Keeps the valuation strictly at the set level without individual item distribution.
5. **Auto (`AUTO`)**: Automatically applies the first viable strategy (Catalog Ratio &rarr; Face Value Ratio &rarr; Equal Split).

**Exact-Cent Remainder Reconciliation**:
To prevent fractional cent drift, the valuation engine rounds each item's share down to the nearest integer cent (`floor(cents)`), sums the distributed cents, and attributes the remaining difference cent-by-cent to the highest-weight items in sequence order. The sum of allocated values always mathematically equals the total set valuation.

### Adding Items from Datasets & Publishing Valuations
- **Add Items from Saved Datasets**: Inside the **Set Details Dialog**, click the **Add from Dataset** button in the Member Reference Items section header to populate a set in bulk from any saved query/filter dataset. Omnix queries the saved filter criteria and adds all matching catalog reference items that aren't already members of the set.
- **Publish Allocated Values to Item Price History**: When a set has recorded valuations and member items, clicking **Publish Allocated Values to Item Price History** writes each member's pro-rata allocated valuation directly into the reference item's price history table (`ESTIMATE` price type, noting the set name and valuation date in `source_notes`). This seamlessly links set-level market valuations to individual item price tracking, reports, and portfolio valuation charts.

### Hierarchical Set Filtering & Large Collection Management
In addition to the dedicated **Sets** screen, collectors frequently filter the main **Catalog** and **Inventory** workspaces by set:
- **Top Bar Set Selector**: Positioned in the toolbar, the set selector chip allows instant scoping to any set. The dropdown menu provides a generous width (`widthIn(min = 380.dp, max = 560.dp)`) ensuring long series titles and indented sub-sets display cleanly. When a specific catalog section is selected (e.g. *King George VI*), only sets applicable to that section are presented.
- **Collapsible Section Grouping**: When **All Sections** is active, sets in the dropdown menu are automatically grouped under their resolved catalog sections (using the `SectionResolutionEngine`), complete with start/end year spans and member counts. Small set lists (≤ 15 sets) and the currently active set's section auto-expand; larger lists collapse cleanly to prevent overwhelming vertical scrolling.
- **In-Menu Instant Search**: Typing in the menu's search field filters across set names, catalog codes, and section titles in real time, automatically expanding matching sections.
- **Virtualized Set Picker Dialog**: For large libraries (≥ 15 sets), clicking **Browse All Sets...** in the dropdown launches a dedicated modal dialog (`SetPickerDialog`). The dialog features a desktop two-pane layout with a left sidebar navigation for Country and Section filtering (with instant item counts per section), combined with real-time text search and virtualized `LazyColumn` rendering (guaranteeing 60fps scrolling across thousands of sets).

---

## 5. Data Transfer & Security (Import/Export vs Backup/Restore)

Omnix handles your data through two distinct paradigms: **Backup/Restore** and **Data Import/Export**. Understanding the difference is key to keeping your data safe and shareable.

> **Note on Copyright:** When distributing database backups, exporting JSON data, or sending data to third-party services, please ensure you have the appropriate rights and permissions to share any copyrighted images contained within those files.

### 1. Backup / Restore (Security & Snapshots)
- **Destructive/Overwrite**: Restoring from a backup will **completely replace and destroy** your current database.
- **Purpose**: To secure your entire database against loss or corruption.
- **What it includes**: Everything. A backup is a 1:1 clone of your SQLite `.db` file. It includes all catalog reference data, all system settings, and **all of your personal, user-related inventory data** (e.g., quantities owned, purchase prices, private notes, wishlists).
- **Use case**: Moving your entire collection state safely from an old computer to a new computer, or saving a snapshot before making bulk changes.

### 2. JSON & CSV Import / Export (Sharing & Curation)
- **Non-Destructive/Merge**: Importing a JSON or CSV will safely **merge** with your existing database—adding new rows and updating existing ones without destroying unrelated data.
- **Purpose**: To transfer *catalog* data and *layouts* between machines or with other collectors, **without leaking your personal inventory**.
- **What it includes**: The catalog definitions (items, categories, countries), and importantly, your **System Settings** (like custom column layouts and transformation rules). It explicitly *excludes* private inventory data.
- **Use case**: You've created a beautifully curated catalog for a specific set of stamps with custom data columns, and you want to share that catalog structure with a friend.

#### Export Scope & Format Options (`ExportDialog`)
Opened from **Database > Export Data...**, the export dialog lets you control scope, archive contents, and third-party copyright redaction across both **JSON** and **CSV**:
- **Export Scope**: Choose between **Current View** (only items matching your active country, section, and search query) and **All Items in \<Category\>** (every record across all countries and sections in the active category).

#### Exporting to JSON (Highly Recommended)
JSON is the native and most powerful format for data transfers in Omnix.
- **JSON Archive Options**:
  - **Include Images** *(checked by default)*: Embeds specimen photos directly as Base64 so they are automatically recreated and linked on import.
  - **Include Saved Filters** *(checked by default)*: Bundles saved search filter definitions for the active category.
  - **Include Relevant Sets** *(checked by default)*: Bundles sets containing exported items (scoped to the current view or full category) along with member links.
  - **Include Section Definitions** *(checked by default)*: Bundles taxonomy section definitions referenced by exported items.
- **System Settings & Data Integrity**: Custom rules and table layouts are automatically embedded, and complex hierarchical structures (like Reference Data) are preserved without spreadsheet formatting issues.

#### Exporting to CSV
When you export a category to a CSV, Omnix writes all standard properties along with all dynamic details defined by your UI schemas.
- **Images Not Included (Isolated from JSON Toggle)**: CSV exports never embed binary images; CSV redaction and filename suffix calculation depend solely on CSV-applicable copyright toggles (`Include Catalog References`, `Include External Source References`, `Include Descriptions & Notes`) and are unaffected by the JSON-only **Include Images** checkbox (image detail keys are only stripped in CSV when **Public Share Preset** is active).
- **System Settings & Metadata**: Custom rules and table layouts configured for the category are embedded in the CSV header (for sharing layouts independently, use **Layout Blueprints**), and Omnix appends Reference Data metadata columns at the end of each row so they stay out of the way in spreadsheets.

#### Copyright & Third-Party Data Redaction (`ExportRedactionOptions` / `ExportItemSanitizer`)
Available for both **JSON** and **CSV** in the **Export Data** dialog (all flags default to checked for full-fidelity personal backups):
- **Include Catalog References**: Controls third-party publisher catalog numbers (`Scott`, `SG`, `Michel`, `KM`, etc.) and catalog-reference detail keys.
- **Include External Source References**: Controls external provenance, Colnect IDs, external URLs, and raw source variant group IDs.
  - **Opaque Omnix UUID Variant Remapping**: When unchecked, `ExportItemSanitizer` replaces third-party source identifiers (including item IDs containing `"colnect"`) with opaque Omnix UUIDs under `src_omnix` and remaps major/minor/overprint variant parent references to the parents' exported Omnix IDs. Bare group IDs and **self-referential variant roots** (where a root item points to its own `oldRef`) are recognized cleanly so root candidates remain intact, while dangling variant links pointing outside the exported batch are dropped. *Re-import note:* Variant hierarchies remain intact for exported parents, but importing into a database that already contains Colnect items will create duplicates and legacy Colnect-named bulk image matching will not apply.
- **Include Descriptions & Notes**: Controls editorial prose descriptions and notes from third-party sources.
- **Include Catalog Guide Valuations** *(JSON only)*: Controls third-party catalog guide price baselines.
- **One-Click Preset (`Public Share Preset` / `Include All`)**: Click **Public Share Preset** to uncheck all copyright-sensitive third-party fields (plus **Include Images** in JSON) in one click; when active, the button toggles to **Include All** to restore full export fidelity.
- **Filename Cues**: `ExportRedactionOptions.filenameSuffix` automatically appends a cue to generated filenames—full exports carry no suffix, partially redacted exports append `_redacted`, and fully public-safe exports append `_public` (e.g., `omnix_stamps_all_public_<timestamp>.json`).

#### Importing Data
Omnix provides an intelligent, multi-engine import pipeline:

- **Omnix JSON & CSV**: When you import a native Omnix file, the app intelligently scans the metadata tags and rebuilds the exact database structure. If your categories, countries, or default catalogs don't exist in the current database, Omnix will recreate them perfectly. You will also be prompted to optionally import any custom **System Settings** found in the file.
- **Import Directory & Folder Override**: When opening **Menu (☰) -> Database -> Import Data...**, Omnix defaults to your standard Imports directory (`~/Documents/Omnix/Data/Imports/`), and displays a **Change Folder...** button (or **Choose Different Folder...** when empty). Clicking this button lets you select any folder on your system and scans its supported CSV and JSON files (files > 2 MB are checked rapidly via `SelectFileDialog.detectOcfFileFast`).
- **Import Dialog Options (`SelectFileDialog`)**:
  - **Include variants** *(checked by default)*: Uncheck to import only one main entry per Colnect item, skipping year, proof, and minor variants.
  - **Skip existing items** *(unchecked by default)*: Keeps already-imported catalog items untouched so sanitizer results and manual edits are preserved.
  - **Include sold inventory items** *(shown when an OCF `.json` file is selected; checked by default)*: Imports `SOLD` stock history into Inventory without buyer personal data.
- **Built-in Colnect Importer (QuickJS)**: If you export CSV records from Colnect, Omnix uses its integrated embedded **QuickJS engine** to parse the raw CSV in-memory and convert it into high-fidelity catalog items, standardizing variant groups, publishers, and images automatically without external dependencies.
  > [!TIP]
  > **Pre-import Setup for Colnect**:
  > - **Reference Data Blueprint**: You can copy `shared/src/commonMain/composeResources/files/reference_data/colnect_reference_data.json` to your local `Omnix/Config/ReferenceData` folder (`~/Documents/Omnix/Config/ReferenceData/colnect_reference_data.json`) to inspect or customize defaults. This ensures that default catalogs, country display names, currency denominations, and starter inventory locations are automatically and accurately seeded during CSV import.
  > - **Pre-decimal GB Stamps Cleansing**: For British stamps, face values like `2'6s` or pre-decimal `6p` can be cleansed at import time using the cross-platform `cleanItem(item)` JavaScript hook (see below). On Desktop, the standalone Python plugin `pre_decimal_converter.py` is also available under `Omnix/Config/Plugins`.
- **Custom JavaScript Importers (QuickJS)**: Omnix allows collectors to import data from *any* external source, spreadsheet format, or auction export by writing lightweight JavaScript scripts. When you click **Import Data...**, a dropdown lets you select from your registered **Custom Importer Scripts** (configured in **Settings > Importers**). QuickJS executes the script safely in a background coroutine, parsing each CSV row and transforming it into Omnix's canonical JSON schema.

### Omnix Common Format (OCF) & Fail-Fast Migration Pipeline

Omnix supports importing pre-sanitized catalog and inventory feeds via **Omnix Common Format (`"format": "omnix_common_v1"` or legacy `"omnix_catalog_v1"`)**. For the complete Drupal 7 / Ubercart export, cleanup, BackOffice order import, and enrichment workflow, see [**Migration Workflow**](MIGRATION_WORKFLOW.md).

- **Pre-Import Sanitization (`tools/run_migration_pipeline.sh`):** Legacy dumps must be sanitized before Desktop import via `tools/clean_migration_json.py` + `tools/coin_sanitizer.py`. This keeps monarch sections scoped strictly to `Great Britain` in `Coins`, isolates specialty sections (`Proof & Mint Sets`, `Bulk Lots & Accumulations`) to `All Countries` (`countryId = null`), eliminates pseudo-countries, materializes `sets[]`, prunes dangling `member_skus`, downgrades zero-price `FOR_SALE` items to `OWNED`, and strips buyer PII unconditionally.
- **Strict Format Detection (`OcfQuickJsImporter.isOcfFormat`):** Payloads must explicitly specify `"format": "omnix_common_v1"` or `"omnix_catalog_v1"` (and must not carry native `dbSchemaVersion`).
- **Fail-Fast Validation (`tools/ocf_to_omnix.js` / `OcfScript.kt`):** Before modifying SQLite, OCF imports validate header counts (`total_items`, `sections_count`, `sets_count`, `conditions_count`), trimmed unique item identifiers (`sku`, `source_ref`, `drupal_nid`, `id`, with `src_colnect` `catalog_codes` fallback), item identifiability, pseudo-country rejection, valid integer years (`1000..9999`), valid ISO dates (`YYYY-MM-DD`), valid inventory statuses, non-negative prices, `quantity >= 1`, section/set category matching, declared section/set references, and valid `member_skus`. Any error aborts the file with `0` rows written and surfaces diagnostics in the UI.
- **1:1 Ingestion, Buyer PII Redaction, `SOLD` Storefront Linkage & `FOR_SALE_INVALID`:** Titles, notes/`additionalText`, declared conditions (no undeclared `CIRC` auto-injection), and storage locations are imported verbatim; default publishers are consulted from `default_catalogs`; buyer PII fields remain stripped (`soldTo: null`); **"Include sold inventory items"** (`excludeSoldInventory = false`) defaults to checked so historical `SOLD` items create `SOLD` `inventory_item` rows (`sold_price`, `sold_date`, plus `purchase_price`/`acquisition_date` if present) and matching `SOLD` `inventory_item_storefront` rows (`sku`, `storefront_listing_id`, `asking_price`) for direct BackOffice order linking; and `FOR_SALE` items missing required sale metadata or images (when the archive uses images) are held cleanly in `FOR_SALE_INVALID` for review.

### Embedded QuickJS & Custom Importer Scripts
Under the hood, Omnix embeds the ultra-fast QuickJS JavaScript runtime directly within the application:
1. **Zero External Runtime**: You do not need Node.js, Python, or external interpreters installed. It executes identically in-process on Desktop (JVM), iPad (iOS), and Android.
2. **Two Operating Modes**:
   - **Mode A: Lightweight Item Cleansing Hook (`cleanItem`)**: If your script only defines `function cleanItem(item)`, Omnix uses the complete built-in Colnect parser, calling your function for each mapped item right before it is staged into the database. You only need 5 to 10 lines of JavaScript!
   - **Mode B: Full Custom Importer (`processCsvContents`)**: If you need to import spreadsheets with completely custom column layouts (personal Excel/Google Sheets collections, auction manifests, club lists), your script defines `processCsvContents(inputStr)` to parse raw CSV text (`JSON.parse(inputStr)[0].content`) and return a JSON payload matching either Omnix's native schema or the simpler OCF format (`"format": "omnix_catalog_v1"`). See the ready-to-use template at [`tools/custom_stamp_csv_importer.js`](../tools/custom_stamp_csv_importer.js) for a complete working example.
3. **Interactive Editor**: You can create, edit, paste, or load script files from disk inside **Settings > Importers**, test them against your collection exports, and reuse them across imports.

#### Using the `cleanItem(item)` Cleansing Hook

The `cleanItem` hook gives collectors complete control over item data normalization and filtering during CSV import without needing to touch CSV parsing or regular expressions.

```javascript
/**
 * Hook invoked on every item parsed by the Colnect importer.
 * @param {Object} item - The mapped catalog item object.
 * @returns {Object|null} - Return the modified item, or null to discard the item.
 */
function cleanItem(item) {
    // 1. Clean irregular face value notation (e.g. 2'6s -> 2/6d)
    if (item.faceValue && item.faceValue.endsWith('s')) {
        item.faceValue = item.faceValue.replace("'", "/") + 'd';
    }

    // 2. Adjust or normalize descriptions
    if (item.description && item.description.includes('Specimen copy')) {
        item.subtitle = 'Specimen';
    }

    // 3. Drop unwanted items from import by returning null or false
    if (item.category === 'Milk Bottle Tops' && item.issueYear < 1950) {
        return null; // Omitted from final database import
    }

    // 4. Return the item to save it
    return item;
}
```

##### Item Object Structure Available to `cleanItem`:
| Field | Type | Description |
| :--- | :--- | :--- |
| `item.title` | `String` | Main item title |
| `item.faceValue` | `String` | Denomination string (e.g. `2/6d`, `10s`, `£1`) |
| `item.issueYear` | `Number` | Year of issuance (e.g. `1938`) |
| `item.description` | `String` | General description and notes |
| `item.color` | `String` | Color / shade metadata |
| `item.perforation` | `String` | Perforation gauge (for stamps) |
| `item.country` | `String` | Associated country or issuing territory |
| `item.category` | `String` | Target category name (e.g. `Stamps`, `Coins`) |
| `item.catalogCodes` | `Array` | Catalog reference numbers (e.g. `[{ publisher: 'SG', code: '462' }]`) |
| `item.itemDetails` | `Object` | Dynamic category-specific schema attributes |

### Bulk Image Import
Omnix features a powerful, multi-threaded Bulk Image Importer to help you quickly associate local image files with your catalog items. 
- **Naming Convention:** Images must be named following the pattern `<source_name>-<source_ref>-<original_filename>.<ext>` (e.g., `colnect-12345678-front.jpg` or `Colnect-12345-front.jpg`). The importer matches `<source_name>` (case-insensitively, e.g. `colnect`) to your registered data source, `<source_ref>` to the item's external reference identifier, and `<original_filename>` as the photo's descriptive label.
- **Workflow:** Navigate to the main menu and select the Bulk Image Import option. When the native file dialog opens, simply **select any single image** within your target folder—Omnix will automatically detect this and instantly import every valid image residing in that entire folder. (If you prefer to selectively import just a few files, you can `Ctrl+click` to select multiple specific images instead).
- **Conflict Resolution Options:** Before starting the import, select whether existing photos should be kept or replaced:
  - **Ignore:** Retains existing photos and skips duplicates.
  - **Replace:** Overwrites existing photos matching the filename with the new file binary.
- **Live Progress & Visual Feedback:** During processing, a linear progress bar and counter (`X of Y (Z%)`) indicate real-time status, with the active file displaying a spinner and completed files updating their indicators sequentially.
- **Granular Outcome Breakdown:** Normal non-fatal outcomes such as duplicate images (when *Ignore* is selected) or unmatched reference IDs are reported accurately with neutral icons (`⏭️` for duplicate skipped, `🔍` for unmatched reference) rather than misleading errors. When processing concludes, the dialog reports the total count of imported, updated, duplicate skipped, unmatched, and failed files.

---

## 6. Dynamic Data Mapping: Category Schema vs. Transformation Rules

Omnix is built to be extremely flexible. Because collectibles range wildly in their properties (a Stamp has a Watermark, a Coin has a Weight, a Banknote has a Signature), Omnix does not hardcode these properties into the database. 

Instead, Omnix provides two distinct but complementary systems to handle this: **Category Schema** (for defining how data is displayed) and **Transformation Rules** (for mapping and standardizing raw imported data).

### Category Schema & Derived Fields
The **Category Schema** dictates *how* item details should be presented in the user interface. You manage this in the **Reference Data > Categories** screen by clicking the "Edit Schema" (Gear) icon to open the **Visual Schema Editor** (Custom Fields Editor).

[![Category Schema Editor](../screenshots/reference_data_schema_editor.png)](../screenshots/reference_data_schema_editor.png)
*Figure: Custom Fields / Category Schema Editor for defining dynamic category attributes, data types, and presentation schemas.*

**Catalog vs Inventory Schemas**
The Schema Editor has two tabs: **Catalog Schema** (the encyclopedia-side fields of a reference item, like Watermark or Perforation) and **Inventory Schema** (the fields describing your *physical* copies, like Condition, Location, Quantity, Purchase Price, or Grading Company). Opening the editor from the Inventory screen jumps straight to the Inventory tab. Every category stores its own inventory schema, seeded with sensible defaults (Condition, Location, Quantity, Status, Purchase Price, Acquisition Date, Notes, etc.) when the category is created. When you add fields, Omnix suggests category-appropriate options (e.g., *Gum* and *Centering* for stamps; *Strike*, *Luster*, and *Eye Appeal* for coins). Inventory schema fields automatically become available as columns and caption sources in your Inventory layouts. Use **"Save as Blueprint"** on either tab to persist your field definitions for the category.

**A Unified Data View**
One of the most powerful features of the Visual Schema Editor is that it provides a single, unified list of all data available to a category. It seamlessly blends "fixed" core database fields (like Country, Title, and Issue Year) with highly specific dynamic fields (like Watermark or Composition). You don't have to think about where or how the data is stored in the database—you just see the data available to you and can easily control how each field behaves (e.g., setting it as read-only, making it required, or defining validation rules).

The visual builder allows you to effortlessly design the data properties of your category fields without writing any JSON. You can:
- Define the component type (e.g., text, tag, number).
- Control field visibility across different views (Lists, Details, Editor).
- Configure tooltips and map tags directly to data sources using import aliases.

> [!NOTE]
> **Schema vs. Layout**
> The Category Schema Editor is strictly for defining *what* data is available and how it behaves (data constraints). How that field is visually presented (such as its width, alignment, or ordering) is defined separately in the **Layout Editors**. This separation allows you to use the same underlying data structure while tailoring the visual presentation differently for list screens, detail views, and editing forms.

**Data Validation (Regex)**
You can optionally provide a Regular Expression (`regex`) for any field in your schema. When creating or editing items in the Catalog, the editor will validate your input against this pattern and flag any errors to prevent invalid data from being saved. This is perfect for strictly enforcing formatting rules (e.g., `^\d{4}$` for a 4-digit year, or `^Michel \d+$` for a specific catalog reference format).

**Derived Fields (Templates)**
The Category Schema is evaluated *every time an item is loaded in the UI*. This makes it incredibly powerful for creating **Derived Fields**—fields that don't actually exist in the database, but are dynamically constructed on the fly from other existing properties using templates.

*Example Use Case:* 
You want to display a unified "Size" field, but your database only stores "Width" and "Height".
In your Category Schema, you can create a derived field template:
`"{Width} x {Height} {Units|mm}"`

When an item is loaded, Omnix will instantly calculate this string. Notice the `|mm` syntax: this is a smart fallback where if the item does not have a "Units" property, it will automatically inject "mm". If the item has a "Units" property (e.g. "cm"), it will use that instead.

**When to use Category Schema (Derived Fields):**
- When you want to combine or format data *just for display purposes* without altering the underlying database.
- When you want the changes to instantly apply retroactively to every item in the category.

### Data Transformation Rules
While the Category Schema focuses heavily on display, **Transformation Rules** modify the raw data *at the time of import* (and can be reapplied retroactively). You can access this via **Settings > Transformation Rules** (or **Configuration > Advanced > Data Transformation Rules** in the navigation drawer).

When you import an item from an external system (like Colnect), the incoming data is often messy or doesn't match your preferred naming conventions. Transformation Rules let you automate the cleansing and creation of calculated fields *before* they are permanently saved into the Omnix database.

*Example Use Case:*
When importing from Colnect, the data might arrive with strange property names or missing defaults. You can define a Transformation Rule where:
- **Target Field**: `Units`
- **Expression**: `${Units|mm}`
- **Source ID**: `src_colnect`

Because this rule is configured specifically for `src_colnect`, whenever you import Colnect data, Omnix evaluates the rule. If the raw data lacks a "Units" field, it injects "mm" permanently into the item's database record. 

**When to use Transformation Rules:**
- When you want to permanently map, clean, or standardize data coming from a specific external Data Source.
- When you want to fix incorrect data across your entire database (Transformation Rules can be retroactively reapplied to all items from the Settings screen).

### Why the Difference in Database Storage?

While they serve different purposes, both systems ultimately ensure data is available for fast searching, but they do it in different ways:

1. **Category Schemas (Baked during Import + Dynamic UI Load)**: Since schemas are designed for presentation, they are evaluated on the fly whenever you view or edit an item. However, to ensure your database remains incredibly fast and searchable, the *initial* state of derived fields is also "baked" (saved) directly into the database during the import process. 
2. **Transformation Rules (Saved to DB)**: Transformation rules are physically run on the raw data to clean and normalize it. This resulting normalized data is permanently saved to the database. If you change your Transformation Rules, you can click "Re-apply Formatting Rules" in Settings to retroactively iterate through your entire catalog and save the updated calculations.

### How they Differ (Summary)
| Feature | When is it applied? | Is data saved to DB? | Best used for... |
|---------|---------------------|----------------------|------------------|
| **Category Schema** | During Import & Dynamically on UI load | Yes (Baked state for fast searching) | Formatting display fields, grouping UI components, instant visual retroactive changes. |
| **Transformation Rules** | During Import & Retroactively via Settings | Yes (Permanent record) | Data mapping, source-specific fallbacks, cleaning up messy external properties. |

## 7. Page Sets & Printing

Omnix includes a native, in-process vector PDF generation engine for digital album creation, backed by the human-readable **Omnix Page DSL** (`.omnix`) and a typed Abstract Syntax Tree (`OmnixAlbumAst`). Layout calculation evaluates rows, bounding boxes, text wrapping, baseline offsets, and multi-tier running bands with pixel-accurate preview in Compose Desktop and direct PDF compilation via Apache PDFBox. For external interoperability, Omnix also supports bidirectional export to AlbumEasy `.txt` scripts.

### Omnix Page DSL Engine
Album page templates are written in the **Omnix Page DSL** (`.omnix`), providing concise, declarative syntax with full support for loops, conditionals, pattern matching, string interpolation, and the spread operator (`...`).

When evaluating a template, Omnix injects your page set metadata and item details into the DSL execution context.

### The Data Model
The following objects and properties are accessible within your `.omnix` template:

- `page_set`: An object containing the page set's global properties and album defaults:
  - `page_set.name`: The identifier name of the page set.
  - `page_set.header`: Default running header text (Level 0, above page border).
  - `page_set.header_font`: Default running header font family (e.g. `"Times"`).
  - `page_set.header_font_size`: Default running header font size in points (e.g. `10.0`).
  - `page_set.title`: Default album title (Level 1, top inside page border).
  - `page_set.title_font`: Default album title font family (e.g. `"Times"`).
  - `page_set.title_font_size`: Default album title font size in points (e.g. `20.0`).
  - `page_set.subtitle`: Default album subtitle (Level 2, below title inside border).
  - `page_set.subtitle_font`: Default subtitle font family (e.g. `"Times"`).
  - `page_set.subtitle_font_size`: Default subtitle font size in points (e.g. `14.0`).
  - `page_set.section_title_font`: Default section title font family (e.g. `"Times"`).
  - `page_set.section_title_font_size`: Default section title font size in points (e.g. `12.0`).
  - `page_set.page_font`: Default page typography font family (defaults to `"Times"`).
  - `page_set.page_font_size`: Default page typography font size in points (defaults to `11.0`).
  - `page_set.item_font`: Default stamp caption font family (defaults to `"Helvetica"`).
  - `page_set.item_font_size`: Default stamp caption font size in points (defaults to `8.0`).
  - `page_set.width`: Global page width in millimeters (defaults to `215.9`).
  - `page_set.height`: Global page height in millimeters (defaults to `279.4`).
  - `page_set.mount_border`: The default mount border size in millimeters.
  - `page_set.mount_color`: Mount background color (`"black"` or `"transparent"`).
  - `page_set.horizontal_spacing` (or `page_set.h_spacing`): Horizontal item spacing in millimeters.
  - `page_set.vertical_spacing` (or `page_set.v_spacing`): Vertical row spacing in millimeters.
  - `page_set.left_margin`, `page_set.right_margin`, `page_set.top_margin`, `page_set.bottom_margin`: Margins in millimeters.
  - `page_set.layout_hint`: Global default layout hint string for arranging stamp rows across the album (e.g. `"3x2"`, `"2,3,2"`, or `"3x2, 2"`).
  - `page_set.template_filename`: The selected `.omnix` template filename.
  - `page_set.pages`: A list of all page objects in the page set.

- `pages` (or `page_set.pages`): The list of pages. Each `page` (often iterated as `p`) provides:
  - `p.id`: Unique page identifier.
  - `p.name`: The name of the page.
  - `p.sequence` (or `p.number`): The page sequence number (1-based index).
  - `p.header`: Page-specific running header override (Level 0, above border; blank string `""` suppresses).
  - `p.title`: Page-specific title override (Level 1, inside border; blank string `""` suppresses).
  - `p.subtitle`: Page-specific subtitle override (Level 2, inside border; blank string `""` suppresses).
  - `p.section_title`: Page-specific section/issue title (Level 3, inside border, e.g. `"Definitives 1939"`).
  - `p.section_intro`: Optional introductory text paragraph for the page/section.
  - `p.section_intro_spacing`: Vertical spacing in millimeters after the section introductory paragraph (e.g. `4.0`).
  - `p.show_catalog_code`: Boolean flag indicating whether catalog codes should be displayed below stamp mounts on this page (defaults to `true`).
  - `p.show_issue_year`: Boolean flag indicating whether issue years should be displayed below stamp mounts on this page (defaults to `true`).
  - `p.layout_hint`: Page-specific layout hint override for arranging stamp items into rows (e.g. `"3x2"`, `"2,3,2"`; falls back to `page_set.layout_hint`).
  - `p.width`: Page-specific width override in millimeters (falls back to `page_set.width`).
  - `p.height`: Page-specific height override in millimeters (falls back to `page_set.height`).
  - `p.horizontal_spacing`: Horizontal spacing override in millimeters.
  - `p.vertical_spacing`: Vertical spacing override in millimeters.
  - `p.page_font`: Page-specific font family override.
  - `p.item_font`: Page-specific item caption font override.
  - `p.template_filename`: Page-specific `.omnix` template override.
  - `p.elements`: A list of visual elements placed on the page.

- `custom_fonts`: A list of registered custom TrueType/OpenType fonts. Each font provides:
  - `f.alias`: Font alias identifier (used in `define_font`).
  - `f.family`: The font family name.

- `element`: An object inside `page.elements` (often iterated as `el`) representing a collectible stamp, row, text block, paragraph, spacer, vertical spacer, rule, or image:
  - `el.type`: Element type (`"item"`, `"row"`, `"text"`, `"paragraph"`, `"spacer"`, `"vspace"`, `"rule"`, `"image"`).
  - `el.title`: The title of the collectible (for `"item"`).
  - `el.width`: Mount width in millimeters.
  - `el.height`: Mount height in millimeters.
  - `el.face_value`: Formatted denomination string (e.g. `2/6d`, `10s`, `£1`).
  - `el.raw_face_value`: Unformatted raw face value.
  - `el.colors`: Color description string.
  - `el.catalog_code`: Primary catalog reference code (e.g. `SG 462`).
  - `el.issue_year`: Numerical issue year.
  - `el.issue_date`: Full issue date string.
  - `el.country`: Country name.
  - `el.category_name`: Category name.
  - `el.text_content`: Text content (for `"text"` or `"paragraph"`).
  - `el.text_alignment`: Alignment (`"left"`, `"center"`, `"right"`, `"justified"`, or for rows: `"fixed"`, `"spread"`, `"left"`).
  - `el.font_family`: Font family override.
  - `el.font_size`: Font size override in points.
  - `el.image_path`: Path to resolved image asset.
  - `el.image_caption`: Optional image caption.
  - `el.item`: The full `ReferenceItemModel` object, allowing custom field access via `el.item.details["FieldName"]`.

### 4-Tier Text Hierarchy
Omnix organizes album text into a structured four-tier hierarchy designed to eliminate repetitive page-by-page text placement:

| Level | Directive | Placement | Typical Usage | Default Styling | Page Override |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **0** | `default_header` / `header` | Above page border | Running band / version (e.g., `"v1 2026-10-14"`) | 10pt Times | `p.header` or `header "..."` |
| **1** | `default_title` / `title` | Inside border (top) | Album / nation title (e.g., `"Great Britain"`) | 20pt Bold Times | `p.title` or `title "..."` |
| **2** | `default_subtitle` / `subtitle` | Inside border (below title) | Reign / era subtitle (e.g., `"King George VI 1936-52"`) | 14pt Normal Times | `p.subtitle` or `subtitle "..."` |
| **3** | `default_section_title` / `section_title` | Inside border (below subtitle) | Page issue / section (e.g., `"Definitives 1939"`) | 12pt Normal Times | `p.section_title` or `section_title "..."` |

**Inheritance & Overrides Rules:**
- **Album-Level Defaults**: Defined once at the page set level (via UI dialogs or `default_header`, `default_title`, `default_subtitle`, `default_section_title` directives).
- **Per-Page Customization**: An individual page can override any tier with custom text (e.g. via `page ...p` or explicit `title "..."`), or suppress any tier by supplying an empty string (`""`).
- **Clean Expression Functions**: Use `not_empty(x)` or `empty(x)` in DSL conditionals to evaluate fields safely (`null`, `""`, and whitespace-only strings evaluate to empty).

### Page Dimensions, Presets & Resolution Precedence

Omnix provides full control over physical sheet dimensions both globally across an entire Page Set and individually per page.

#### Standard Page Size Presets
When editing Page Set settings or individual page attributes, you can select from industry-standard presets or enter custom dimensions. Standard presets automatically configure sheet dimensions and optimal binder/printing margins (loaded from `composeResources/files/presets/page_presets.json`):
- **Lighthouse / Leuchtturm:** 270.0 × 297.0 mm (Left: 25.0 mm, Right: 15.0 mm, Top/Bottom: 13.5 mm; usable area ~230 × 270 mm) — Turn-bar and springback album sheets.
- **A4:** 210.0 × 297.0 mm (Left: 20.0 mm, Right: 12.0 mm, Top/Bottom: 12.5 mm; usable area ~178 × 272 mm) — International standard.
- **US Letter:** 8.5" × 11" / 215.9 × 279.4 mm (Left: 22.0 mm, Right: 13.0 mm, Top/Bottom: 13.0 mm; usable area ~181 × 253 mm) — North American standard.
- **Davo:** 240.0 × 285.0 mm (Left: 25.0 mm, Right: 10.0 mm, Top/Bottom: 13.5 mm; usable area ~205 × 258 mm) — Standard Davo album sheets.
- **Schaubek:** 276.0 × 292.0 mm (Left: 28.0 mm, Right: 15.0 mm, Top/Bottom: 13.5 mm; usable area ~233 × 265 mm) — Screw-post and springback Schaubek album sheets.
- **Scott Specialty:** 10" × 11.5" / 254.0 × 292.0 mm (Left: 25.0 mm, Right: 13.0 mm, Top/Bottom: 13.5 mm) — Standard three-ring / 2-post binder album sheets.
- **US Legal:** 8.5" × 14" / 215.9 × 355.6 mm (Left: 22.0 mm, Right: 13.0 mm, Top/Bottom: 13.0 mm).
- **Custom:** Unlocks manual entry of custom Width (mm) and Height (mm).

#### Page Dimension Resolution Precedence
When rendering a page in the visual preview, layout calculator, or compiling PDFs, dimensions are resolved hierarchically:
1. **Page-Level Override (`page.page_width` / `page.page_height`):** Defined in the **Edit Page Attributes** dialog (**General & Layout** tab). If set, this overrides all global settings for that specific page.
2. **Page Set Global Setting (`page_set.page_width` / `page_set.page_height`):** Configured in the **Page Set Settings** dialog (**General & Layout** tab).
3. **Template-Defined Dimensions (`default_page_size width, height`):** Parsed from the template header if no database overrides are specified.
4. **Default Fallback:** US Letter (215.9 × 279.4 mm).

#### Margin Resolution Precedence
Page margins control the printable content area:
1. **Page Set Margins (`left_margin`, `right_margin`, `top_margin`, `bottom_margin`):** Configured in the Page Set Settings dialog.
2. **Template-Defined Margins (`default_margins left, right, top, bottom`):** Parsed directly from the active template or rendered markup if set.
3. **Default Fallback:** `10.0 mm` on all four edges.

#### Template Resolution Precedence
Each page set defines a global default template, but individual pages can optionally select an alternative template to accommodate specialized layouts (such as title pages, summary sheets, or custom exhibit layouts):
1. **Page-Level Template Override (`page.template_filename`):** Selected in the **Edit Page Attributes** dialog. When set, this template is evaluated and rendered exclusively for that page in both the visual preview and PDF generation.
2. **Page Set Default Template (`page_set.template_filename`):** Configured in the **Page Set Settings** dialog. Used whenever a page's template selection is set to `"Default (<Page Set Template>)"` (or left blank).
3. **Default Fallback:** `default.omnix`.

When exporting a multi-page PDF for an entire Page Set containing pages with individual template overrides, Omnix dynamically renders each page using its designated template while seamlessly preserving the overall album structure.

#### Layout Hint Resolution Precedence & Syntax
When automatically arranging stamp items into rows across an album page, the layout engine resolves the row structure using:
1. **Page-Level Override (`page.layout_hint`):** Configured in the **Edit Page Attributes** dialog (**General & Layout** tab).
2. **Page Set Album Default (`page_set.layout_hint`):** Configured in the **Page Set Settings** dialog (**General & Layout** tab).
3. **Auto-Layout Fallback:** When no hint is provided (or when the layout hint string is blank), Omnix's `PageSetAutoLayoutEngine` automatically calculates an aesthetically balanced grid based on total items and available printable height.

**Supported Layout Hint Syntax:**
- **Grid Pattern (`NxM`):** For example, `"3x2"` arranges up to 6 stamps as 2 rows of 3 stamps.
- **Comma-Separated Counts (`N1, N2, ...`):** For example, `"2, 3, 2"` creates three rows containing 2, 3, and 2 stamps respectively.
- **Repetition Format (`NxM, Remainder`):** For example, `"3x2, 2"` creates two rows of 3 stamps followed by a final row of 2 stamps (total 8 stamps).

#### Page Editor Toolbar & Live Template Evaluation
The Page Editor Top App Bar provides immediate control over template markup and layout settings:
- **Page Set Settings (Tune icon):** Configure the page set name, header, 3-tier typography (`Header Font`, `Page Text Font`, `Item Font`), physical page dimensions, margins, item spacing, mount borders, and template selection using the compact sub-tabbed inspector dialog (`General & Layout` and `Typography & Mounts`).
- **Reload Template (Refresh icon):** Instantly reloads the active template from disk and recomputes the rendered layout, immediately updating the visual preview with changes made in external text editors.
- **Page Attributes (Description icon):** Configure page-level attributes in a two-tabbed inspector dialog (`General & Layout` and `Typography & Spacing`), including page name, typography overrides (`Page Text Font` and `Item Font`), row and column spacing overrides, custom sheet dimensions, and page template override.
- **Edit Template (External & Internal):** Open the active template in your configured external text editor or edit it directly within Omnix.
- **Open in AlbumEasy (AutoStories/Book icon):** Instantly emit an AlbumEasy-compatible `.txt` script for the active page, copy the file path to your clipboard, and optionally launch the AlbumEasy GUI.
- **Generate PDF (PictureAsPdf icon):** Compile the current page directly to a vector PDF in-process using Omnix's native Direct PDF engine (Apache PDFBox) and launch it in your default PDF viewer.

| Page Editor: General & Layout | Page Editor: Typography & Spacing |
| :---: | :---: |
| [![Album Page Editor](../screenshots/album_page_editor.png)](../screenshots/album_page_editor.png) | [![Page Typography & Spacing](../screenshots/album_page_typography_spacing.png)](../screenshots/album_page_typography_spacing.png) |

| Live WYSIWYG Page Preview | Live Preview Detail Zoom |
| :---: | :---: |
| [![Live Page Preview](../screenshots/album_page_live_preview.png)](../screenshots/album_page_live_preview.png) | [![Live Preview Zoom Detail](../screenshots/album_page_preview_zoom.png)](../screenshots/album_page_preview_zoom.png) |

*Figure: Visual Page Editor sub-tabs showing layout configuration, typography overrides, and live WYSIWYG preview with specimen rendering.*

### Page Layout Philosophy & Element-Driven Layout

#### Omnix Page DSL & AST Engine
Omnix features a native, human-readable **Omnix Page DSL** (`.omnix`) that compiles into a typed Album Abstract Syntax Tree (`OmnixAlbumAst`). Layout calculation (`OmnixPageLayoutCalculator`) evaluates rows, bounding boxes, text wrapping, and baseline offsets in-process:
- **Direct Vector Rendering**: The AST is rendered directly by `DirectPdfGenerator` via Apache PDFBox for pixel-accurate printing matching the Compose preview.
- **Bidirectional Interchange**: The AST can also be emitted as standard AlbumEasy scripts via `AlbumEasyAstEmitter`, maintaining 100% interoperability with external AlbumEasy installations.
- **Justified Text & Paragraphs**: Multi-line paragraphs support `JUSTIFIED`, `LEFT`, `CENTER`, and `RIGHT` alignment rendered identically in preview and output PDF.

#### Top-to-Bottom Sequential Layout
Elements are processed sequentially from top to bottom within each page:
1. **Text & Paragraphs (`TEXT`, `PARAGRAPH`):** Headings, section notes, provenance descriptions, and justified text blocks positioned anywhere in the sequence with customizable font family, font size, and text alignment.
2. **Page Elements:** Rows of stamps (`ITEM`), blank spacers (`SPACER`), and vertical spacers (`VSPACER`) flow downward in element order.
3. **Vertical Spacers (`VSPACER`):** Use vertical spacers to add custom spacing between stamp rows or to position text blocks further down the page.

### Catalog Item Picker & Advanced Search

When designing pages in the Page Editor, clicking **Add Items** opens the **Catalog Picker Dialog**, equipped with high-efficiency curation tools:
- **Prominent Dataset Switcher:** Located at the top of the dialog, allowing you to instantly switch between active datasets (e.g. *Great Britain Definitive 1937–1952*) or browse *All Items*.
- **Structured Search Bar & Chips:** Filter items using interactive filter chips or raw search queries.
- **Advanced Query Builder:** Clicking the filter slider button opens the Query Builder with field autocomplete suggestions, operator selection (`=`, `!=`, `CONTAINS`, `>`, `<`), live item match counts, and dynamic custom field support.
- **Multi-Selection Grid:** Quickly select individual items or batch add stamps to the current page. Selected items maintain their original catalog metadata and dimensions.

[![Catalog Item Picker Dialog](../screenshots/pick_items_for_page_dialog.png)](../screenshots/pick_items_for_page_dialog.png)
*Figure: Interactive Item Picker Dialog with dataset filtering, dynamic query search, and thumbnail grid selection.*

### Template Management & Omnix Page DSL

Omnix maintains its canonical default album template (`default.omnix`) purely internally in memory. This keeps your local folders clean and uncluttered.

You can manage templates by clicking the **Manage Templates** (Document icon) button in the Top App Bar of the **Page Sets** screen:

- **Built-in Default Template**: `default.omnix` is always available in template dropdowns, AST evaluations, and PDF exports without requiring any file on disk. The built-in default supports two actions:
  - **Preview**: Generates a sample PDF demonstrating the template's layout.
  - **Copy**: Creates a new file named `default-copy-nnn.omnix` (e.g. `default-copy-1.omnix`) in your configured Templates directory and opens it in your configured external text editor.
- **Custom Templates**: Any `.omnix` files in your Templates directory provide four actions: **Preview**, **Edit** (opens in external editor), **Copy** (creates a sequential copy), and **Delete** (prompts for confirmation and deletes from disk).
- **Creating New Templates**: When creating a new template via the **+** button, you can enable the **"Use default template as starting point"** checkbox to pre-populate your new template with the built-in default layout.

Here is the canonical default template structure demonstrating the Omnix Page DSL:

```ruby
album title=page_set.name, mount_border=page_set.mount_border, mount_color=page_set.mount_color
default_page_size page_set.width, page_set.height
default_margins page_set.left_margin, page_set.right_margin, page_set.top_margin, page_set.bottom_margin
default_spacing page_set.horizontal_spacing, page_set.vertical_spacing
default_font page_set.page_font
default_item_font page_set.item_font
default_page_border 0.5, 0.1, 0.0, 1.0

for f in custom_fonts
    define_font f.alias, f.family
end

if not_empty(page_set.header)
    default_header page_set.header, font=page_set.header_font, align="center", offset=8
end

if not_empty(page_set.title)
    default_title page_set.title, font=page_set.title_font, align="center", offset=5
end

if not_empty(page_set.subtitle)
    default_subtitle page_set.subtitle, font=page_set.subtitle_font, align="center", offset=3
end

default_section_title font=page_set.section_title_font, align="center", offset=3

for p in page_set.pages
    page ...p

    if not_empty(p.section_intro)
        paragraph p.section_intro, font=page_set.page_font, align="justified", vspace=p.section_intro_spacing
    end

    for el in p.elements
        switch el.type
            case "item"
                set f_left = ""
                set f_center = ""
                set f_right = ""
                set has_cat = p.show_catalog_code and not_empty(el.catalog_code)
                set has_year = p.show_issue_year and not_empty(el.issue_year)
                if has_cat and has_year
                    set f_left = el.catalog_code
                    set f_right = el.issue_year
                elif has_cat
                    set f_center = el.catalog_code
                elif has_year
                    set f_center = el.issue_year
                end
                item ...el,
                    inside="{el.face_value}\n\n{el.colors}",
                    footer_left=f_left,
                    footer_center=f_center,
                    footer_right=f_right
            case "row"
                row ...el
            case "spacer"
                spacer ...el
            case "vspace"
                vspace ...el
            case "paragraph"
                paragraph ...el
            case "image"
                image ...el
            case "text"
                text ...el
        end
    end
end
```

| Geographic Album Scoping | Thematic Album Scoping |
| :---: | :---: |
| [![Geographic Album Scoping](../screenshots/pageset_geographic_scoping.png)](../screenshots/pageset_geographic_scoping.png) | [![Thematic Album Scoping](../screenshots/pageset_thematic_scoping.png)](../screenshots/pageset_thematic_scoping.png) |

*Figure: Geographic and thematic scoping options configured directly within Page Set properties.*

### Managing Templates
1. **Templates Directory**: Configure where your `.omnix` templates are stored under **Settings > Locations** (`Templates Directory`).
2. **Internal Built-in Default**: The standard template (`default.omnix`) runs entirely from memory without requiring any files in your Templates directory.
3. **Copy to Customize**: To create a personalized version of `default.omnix`, click **Copy Template** in the Template Manager; Omnix writes `default-copy-nnn.omnix` to your Templates directory and opens your preferred external text editor (configured under **Settings > General**; external launchers and plugins live under **Settings > Tools & Plugins** on desktop / **Settings > Tools** on mobile).
4. **Live Reloading**: While editing in an external editor, use the **Reload Template** button in the Page Editor toolbar to instantly re-evaluate your changes and update the visual preview.

---

## 8. Templated Reporting System & Static Website Creator

Omnix features an extensible, ODSL-based reporting and static website creator engine. Accessible directly from the top-level **Reports** item in the main navigation drawer (with Page Sets located under **Album Pages > Page Sets**), this system empowers collectors to generate formatted valuation documents, physical audit checklists, want lists, gain/loss accounting reports, spreadsheet exports, and even publish full static web showcases or Astro/Hugo static site generator bundles.

### Built-In System Templates
Omnix comes pre-seeded with fifteen production-ready templates dynamically loaded from app resources and stored in SQLite (`report_definition` and `report_definition_view`):

1. **Portfolio Valuation & Insurance Schedule (HTML / PDF / CSV / JSON)**:
   - A professional tabular valuation report grouping items by category and country.
   - Calculates aggregate purchase costs, current replacement valuations, and unrealized equity.
   - Ready to print or export to PDF directly from any modern web browser.
2. **Location & Inventory Audit Checklist (HTML / PDF / CSV / Markdown)**:
   - Formatted specifically for physical collection audits.
   - Includes interactive checkboxes, physical storage locations (e.g., binders, trays, vaults), quantities, condition grades, and blank space for manual notes.
3. **Want List / Acquisition Targets (HTML / PDF / CSV / Markdown)**:
   - Filtered specifically for items with status `WANTED`.
   - Displays target items, catalog references, condition requirements, and maximum target acquisition budgets.
4. **Financial Performance & Gain/Loss Summary (HTML / PDF / CSV / JSON)**:
   - Accounting schedule for sold or traded items.
   - Summarizes total capital invested, total realized gross proceeds, and total net profit/loss with percentage return calculations.
5. **Complete Inventory Manifest (CSV, JSON, Text)**:
   - Unified machine-readable and spreadsheet inventory manifest (`INVENTORY_MANIFEST`, consolidating legacy CSV and JSON inventory exports) containing item attributes, acquisition financials, valuation totals, certification attributes, and physical storage location paths.
   - Produces strict RFC 4180-compliant CSV (escaping double quotes for Excel, Google Sheets, and LibreOffice Calc), structured JSON for valuation APIs and custom analytics scripts, or Plain Text output.
6. **Self-Contained Web Showcase (HTML)**:
   - A modern, responsive CSS grid gallery with light/dark theme adaptation.
   - Features real-time client-side JavaScript search and filter pills.
   - Includes an interactive lightbox modal reading item metadata from `data-*` attributes (supporting item titles with special characters or apostrophes like *King's Head*).
7. **Astro / Hugo Static Site Bundle (Directory Bundle / Markdown)**:
   - Generates a full multi-page static site generator directory structure under `Documents/Omnix/Data/Generated/<slug>_bundle/`.
   - Writes individual Markdown files for each item with YAML frontmatter (`layout: collectible`), bundled images under `images/`, and a machine-readable `site.json` manifest.
8. **Interactive Digital Exhibit (HTML / PDF)**:
   - Transforms any curated digital **Page Set** from the Album Studio into a standalone, responsive web exhibit.
   - Preserves curated page order, sections, headers, and descriptive text while flowing catalog items into fluid CSS grids that look stunning on desktops, tablets, and mobile devices.
   - Includes an integrated click-to-zoom image lightbox modal for high-resolution specimen viewing.
9. **Graded & Certified Census Schedule (HTML / PDF / CSV / Markdown)**:
   - Specialized census registry dedicated to third-party encapsulated and graded collectibles (PCGS, NGC, PSE, PMG, CAC, ANACS).
   - Displays official certification agency badges, certificate verification numbers, certified grades, replacement valuations, cost basis, provenance history, and specimen thumbnail photos.
10. **Duplicates, Traders & Disposal Sheet (HTML / PDF / CSV / Text)**:
   - Surplus and trade inventory sheet prepared for stamp club meetings, bourses, coin shows, and swap meets.
   - Filters surplus copies (`quantity > 1`) and items flagged for disposal (`TRADED`, `FOR_SALE`), listing physical trade box locations, available quantities, condition grades, asking prices, and trade check-off boxes.
11. **Executive Collection KPI Dashboard (HTML / PDF / JSON)**:
   - Single-page executive collection intelligence overview for annual portfolio reviews, estate planning, and insurance brokers.
   - Displays top-line KPI summary cards (Total Items, Specimens, Portfolio Valuation, Cost Basis, Net Equity, ROI %), Crown Jewels Top 10 Most Valuable Items leaderboard, Country distribution breakdown with percentage share bars, and Condition grade distribution.
12. **Album & Stockbook Index Sheet (HTML / PDF / CSV / Text)**:
   - Compact physical binder insert sheet formatted specifically for standard A4 and Letter binder transparent front sleeves.
   - Groups items strictly by physical storage location hierarchy, listing index numbers, catalog reference codes, issue years, face values, and condition grades in a high-density, print-optimized table.
13. **Catalog Completion & Gap Checklist (HTML / PDF / CSV / Markdown)**:
   - Chronological reference checklist showing owned vs missing catalog items to track set and country completion.
   - Features an overall collection completion percentage progress bar, item status badges (`✓ OWNED` with best condition, `★ WANTED`, `○ MISSING`), face values, and target notes.
14. **Sales & Tax Disposition Schedule (HTML / PDF / CSV / JSON)**:
   - Comprehensive tax compliance and capital gains audit schedule for realized dispositions (`status = SOLD`).
   - Computes acquisition cost basis, gross proceeds, deductible expenses, net realized gains/losses, holding periods, and long-term vs. short-term capital gain classifications.
15. **Stock Book Row & Pocket Labels (HTML / PDF)**:
   - High-density printable continuous row strips and pocket labels sized to fit stock book pockets, approval pages, and dealer cards.
   - Features configurable row widths, pocket dimensions, catalog codes, country flags, issue years, condition grades, and purchase/retail pricing fields.

### Categorized & Alphabetical Group Navigation
Reports on the **Reports** dashboard are automatically organized into visual category sections:
- **Valuation & Insurance**: Asset appraisal, certified specimen census, and KPI dashboards.
- **Physical Inventory**: Location audit checklists, album index inserts, stock book row & pocket labels, duplicate sheets, and spreadsheet/JSON exports.
- **Want Lists**: Wishlists and acquisition targets.
- **Financial & Accounting**: ROI summaries and capital gains tax schedules.
- **Catalog Publishing & Web Showcases**: Self-contained web showcases, SSG directory bundles, and catalog completion gap checklists.
- **Digital Exhibits**: Interactive web exhibits compiled directly from digital Page Sets.

Within each group, reports are neatly listed alphabetically by title, accompanied by group item counts and visual dividers.

### Running, Previewing & Customizing Reports
From the **Reports Screen**, you can:
- **Filter by Category & Search**: Quickly find templates by title or category.
- **Run Report**: Click the direct **Run Report** button on any card to immediately generate the report, or click **Configure & Run** to select a dataset override, target PageSet, or choose an alternative output format before running.
- **Curated Supported Formats & Default Format**:
  - Each report definition can specify a curated list of supported formats in the **Edit Report** dialog under the **Supported Formats** tab.
  - You can select from built-in formats (**HTML**, **PDF**, **Markdown**, **CSV**, **JSON**, **Plain Text**) as well as registered external **Plugin Exporters** (such as the bundled **React TSX Component Exporter**).
  - The order of formats in the list determines precedence: the **first item** is automatically used as the default format when executing the report.
  - Curating formats ensures that only meaningful output types are exposed for each report (for example, pairing a valuation table with HTML, PDF, and CSV, or an interactive dashboard with HTML and React TSX).
- **Execution Actions & Format Override (`RunReportDialog`)**:
  - **Format Selector**: Before running, use the format selector chips to switch between any of the report's curated formats on the fly.
  - **Open in Browser**: Launches your default system browser to view and print HTML reports.
  - **Open Containing Folder**: Opens your system file manager to inspect generated files or directory bundles.
  - **Save As**: Export the generated report file or bundle directly to any location on your device.
- **Presentation Shells & HTML Theming**:
  - HTML reports leverage pluggable presentation shells (`standard_report.html` for clean tabular documents, `gallery_showcase.html` for image-rich exhibits) and responsive CSS themes (**Executive Navy**, **Modern Dark**, **Classic Parchment**, and **Compact Ledger**).
  - Themes provide responsive styling, automatic typography scaling, and print stylesheets optimized for clean physical printing.
- **Custom Template Authoring & Editing (`ReportTemplateEditorDialog`)**:
  - **Format-Tailored Boilerplates**: When creating a custom report, the editor offers format-aware starting code tailored to HTML, CSV, JSON, Markdown, or Plain Text via the **"Insert Boilerplate"** button.
  - **Template Variables Helper**: Click **"Template Variables"** to open an interactive cheat sheet listing all available variables grouped into Core Collectible Attributes, Financials, Grading & Media, Report Metadata, Aggregated Totals, and Control Flow logic, with one-click insertion into the editor. Both `camelCase` (e.g. `{{ item.catalogCode }}`) and `snake_case` (e.g. `{{ item.catalog_code }}`) are supported interchangeably.
  - **Export & Import Templates**: Easily share or backup custom ODSL templates using native file pickers via **"Export Template"** and **"Import Template"** (`.omnix`).
  - **Multiplatform Editor**: Full vertical scrolling support with smooth keyboard and mouse navigation across desktop and touch screens.

---

## 9. Inventory Allocation, Lifecycle & Physical Locations

Omnix provides a comprehensive system for managing your physical collection, tracking condition grades, recording financial metrics, managing storage locations, and curating photos of your actual specimens. Omnix completely decouples physical inventory storage from digital album layout templates (**Page Sets**).

[![Inventory Table View](../screenshots/inventory_table_view.png)](../screenshots/inventory_table_view.png)
*Figure: Inventory Screen showing physical copy tracking, storage locations, condition grades, and acquisition details.*

### Digital Page Sets vs. Physical Storage

- **Page Sets (Digital Layout Templates):** Page Sets are digital templates used to lay out catalog reference items on pages and compile printable vector PDFs using Omnix's Direct PDF engine (with optional AlbumEasy export). Digital page elements represent catalog items (`referenceItemId`), not physical inventory items. Designing pages does not create or alter physical locations.
- **Physical Hierarchical Locations:** Physical storage is managed independently in the **Manage Locations** screen. You can organize your storage into hierarchical trees (e.g., `Lighthouse Album 1 > Page 12 > Row 3` or `Storage Safe > Box A`).
  - When creating or editing locations, you can set a **Parent Location** (or "None (Top Level)").
  - Quick type presets are available: **Album**, **Page**, **Binder**, **Stockbook**, **Box**, **Shelf**, **Safe**.
  - Hierarchical paths are automatically resolved and displayed throughout the app (e.g. `Album 1 > Page 5`).

### Allocating & Managing Inventory Items (`InventoryAllocationDialog`)

When you add a physical item to your collection (via **"Add to Collection"**, **"Add to Wishlist"**, or by editing an existing copy in the **Inventory** tab or **Inventory screen**), Omnix presents the **Inventory Allocation Dialog**.

To provide a structured and consistent experience across editing workflows, the dialog organizes specimen fields across up to **7 tabs** (`Notes` appears when editing an existing inventory item, and `Selling` appears when editing an existing inventory item with selling integration enabled in **Settings > Selling**):
1. **Details**: Configure core lifecycle status, condition grading, category-specific dynamic custom attributes, storage location (with inline **`+` / New Location** creation via `QuickAddLocationDialog`), lot association, and copy quantity—placed on its own dedicated row directly below **Location** and formatted as integer counts.
2. **Financials**: Comprehensive multi-currency acquisition accounting, valuation equity, and disposition tracking.
3. **Valuation**: Embedded **Specimen Valuation** panel with comparable sales medians, catalog rules/baselines, melt/face value floors, specimen format & intact multiples (`Single`, `Pair`, `Block of 4`, etc.), replacement override preview, appraisal lock toggle, and append-only Valuation History.
4. **Certification**: Third-party authentication, certification serial numbers, numeric/text grades, and online verification links.
5. **Item Photos**: Manage high-resolution photos of your physical specimen with live side-by-side comparison against the official catalog reference image.
6. **Notes** *(when editing an existing inventory item)*: Chronological specimen and buyer/inquiry notes (`ItemNotes.sq`).
7. **Selling** *(when editing an existing inventory item and Storefront integration is enabled)*: Asking price, currency, Best Offer rules (`allowBestOffer`, `autoAcceptPrice`, `minimumOfferPrice`), listing title override, seller notes, and target channel (`DIRECT` / `COLNECT`).

[![Inventory Allocation Dialog](../screenshots/inventory_allocation_dialog.png)](../screenshots/inventory_allocation_dialog.png)
*Figure: Inventory Allocation Dialog ("Add to Collection") for configuring lifecycle status, condition grading, physical location, and acquisition financials.*

#### Collector Lifecycle Statuses
Omnix supports nine distinct lifecycle statuses for physical specimens:
- **`OWNED`**: Actively owned items in your collection.
- **`FOR_SALE`**: Priced and complete items staged or actively listed for sale.
- **`FOR_SALE_INVALID`**: Holding status for imported `FOR_SALE` items missing required sale fields (year/set, title/denomination, or required images) awaiting review.
- **`RESERVED`**: Physical copies placed on temporary hold via buyer inquiry or active Storefront checkout lock.
- **`WANTED`**: Wishlist items you are searching for or plan to acquire.
- **`IN_TRANSIT`**: Items purchased or incoming, not yet placed into final physical storage.
- **`SOLD`**: Items disposed of through a sale.
- **`TRADED`**: Items exchanged or traded with another collector.
- **`DISPOSAL`**: Gifted, written-off, or scrapped specimens.

#### Storage Location & Quantity Validation Rules
- **Active Physical Copies (`Owned`, `For Sale`, `For Sale (Invalid)`, `Reserved`, `In Transit`)**: A storage **Location** (e.g., a stockbook, box, or album page) and a **Quantity** greater than zero are **required**. Omnix validates this before saving to ensure your physical catalog never contains orphaned stock.
- **Wishlist Entries (`Wanted`)**: Location is not required, as you do not yet physically possess the item.
- **Disposed Copies (`Sold`, `Traded`, `Disposal`)**: Physical storage location is **optional**. Once an item is disposed of, its physical slot may be vacated while historical financial records are preserved.

### Inventory Lots & Cost Allocation
When acquiring bulk auction parcels or mixed bags (`Purchase as Lot...`), Omnix groups related `inventory_item` holdings under an `inventory_lot` parent and allocates the aggregate cost across individual items via `LotValuationEngine`.

### Selling, Storefront Integration & Omnix Commerce Ecosystem

Omnix participates cleanly in a decoupled four-application commerce architecture without poll-bloating or exposing private collector data:
- **Omnix Desktop (Catalog & Warehouse Stockroom):** Owns the offline master catalog, physical locations, and `inventory_item_storefront`.
- **Omnix BackOffice (`127.0.0.1:8090` / `--daemon`):** Commercial desk owning immutable SKUs (`COIN-10001`, ...), inquiry replies, PDF A4 packing slips/invoices/thermal labels, Margin VAT accounting, Storefront CMS, and real-time SSE synchronization (`backoffice.db` isolates buyer PII from `omnix.db`).
- **Omnix Storefront:** Public SvelteKit web showcase, image server, collector basket/checkout, and ULID event queue.
- **Omnix Pulse:** Read-only Android/iOS mobile monitor polling `GET /api/v1/pulse/health` via `omnix_pk_...`.

Key Desktop controls:
- **Opt-In Configuration (`Settings > Selling`):** Toggle **Enable Selling Integration**, configure **Primary BackOffice URL** (default `http://127.0.0.1:8090`), optional **Alternate Publish Queue URL** (`.../api/v1/listings?mode=queue`), Bearer token, and sync interval; test connectivity or focus BackOffice via **Open Omnix BackOffice** (`POST /api/v1/local/show-window`).
- **3-Tier Sales Channel Resolution (`SalesChannelRegistry`):** Resolves channels from (1) cached live `/api/v1/adapters/capabilities` &rarr; (2) user `<ReferenceDataDir>/sales_channels.json` &rarr; (3) bundled `files/reference_data/sales_channels.json`.
- **OFAC Restricted Jurisdictions (`BulkPublishStorefrontDialog`):** Restricted jurisdictions automatically route to `DIRECT` showcase-only publishing rather than third-party marketplace channels.
- **Copyright & DB Deletion Guards:** Only `inventory_item_image` (or local `isCoinOnABudget` stock photos) are eligible for public upload—reference images tagged `THIRD_PARTY_RESTRICTED` are never exported publicly; databases containing `ACTIVE`, `RESERVED`, or `QUEUED` listings cannot be deleted in `Database > Delete Database...`.

#### Financial Tracking & Unrealized Equity (`Financials` Tab)
For all active collection items, Omnix tracks comprehensive cost basis and market valuation metrics:
- **Currency**: Select transaction currency from your registered `currency_rate` list (e.g., USD, GBP, EUR).
- **Purchase Price**: Record the base acquisition price (or "Max Price" for wishlist targets).
- **Additional Costs**: Track shipping, auction buyer's premium fees, customs import duties, certification fees, or restoration costs.
- **Total Cost Readout**: Displays the combined total cost basis:
  $$\text{Total Cost} = \text{Purchase Price} + \text{Additional Costs}$$
- **Original Purchase Price & Original Currency**: For items acquired abroad or in historical currencies, record the original face amount and source currency before conversion.
- **Resale / Market Value**: Record the estimated realizable market value (`current_value`) used for net worth and unrealized gain/loss.
- **Replacement / Insurance Override**: Optionally record an explicit insured/retail replacement figure (`replacement_value`). When left blank, Omnix derives replacement value automatically as the higher of a configurable percentage of the matching state catalog baseline (when *Use % of Catalog Baseline* is enabled; e.g., `30%` for stamps or `100%` built-in default, optionally clamped to the **Minimum Retail Floor** when *Apply minimum retail floor to Catalog %* is enabled, default ON; when multiple catalogs/editions exist for the same state, Omnix deterministically prefers the country/category default catalog and then the latest edition year; scaled by the specimen's **Condition Quality Multiplier** configured in **Reference Data → Conditions**, default `1.0×`) and `max(multiplier × current_value, retail_floor)` (built-in defaults `1.5×`, `0.10` floor, and `0.05` calculated-price rounding step for percentage rules, comps medians, melt floors, and derived replacement values while keeping manual overrides and fixed bulk floors exact; app-wide defaults live in **Settings > Valuation**, database-wide overrides plus a category-overrides summary with 1-click **Edit** jumps in **Reference Data → Valuation Defaults**, and per-category overrides—including per-category source mode, catalog %, catalog floor toggle, and rounding step—in **Reference Data → Categories**, all database/category overrides stored in SQLite `system_settings`) consistently across the Valuation Assistant, Inventory Editor, and insurance reports (`{{ item.replacementValue }}`, `totalReplacementValue`).
- **Specimen Valuation, Locks & History**: The embedded **Specimen Valuation** panel suggests values from logged comparable sales medians, state catalog baselines/rules, and precious-metal melt floors; lets you **Log Sale** or **Add Baseline** inline; records provenance (`valuation_basis` and `valuation_reviewed_at`); provides a **Lock** switch to protect hand-appraised items from batch rules; and displays an append-only **Valuation History** audit trail. Shared reference research lives in **Market Data & Comparable Sales** on every catalog item (both in the `Catalogs` tab and when catalogs are shown inline in `Details`). Collection-wide **Needs Attention** (with inline value entry, **Still Valid**, and **Apply All Melt Floors**), **Rules & Batch Apply** (scoped by Category, Country, Year Range, Market State, optional cross-state **Source Baseline State** such as deriving MH from MNH baselines, and optional **Catalog Filter** per publisher, with selective Pre-Flight Diff and lock/Storefront safeguards), **Catalog Pricing** (single or **Side-by-Side** dual-state entry, defaulting to your active category, plus **Import / Scan Page** for bulk baseline ingestion in wide `catalog_code,mint,used` or long `catalog_code,market_state,catalog_value` formats—or **Scan Page Image** via phone `/camera` QR capture, image file, or clipboard paste powered by the bundled `catalog_page_extractor.py` `BASELINE_EXTRACTOR` plugin with Google Gemini, Local Ollama, or OpenCode Go / Zen vision models, live `/api/tags` & `/models` dropdowns, Stanley Gibbons GBP pence/pounds normalization, and optional JSON/CSV archival—all feeding the same pre-flight matching preview), and **Comparable Sales & Spot** (collection-wide sales drift summaries with trailing 24-month recency window & stale flagging + live spot rate fetching) alongside a **Key vs. Bulk** portfolio summary strip live under **Valuation Assistant** in the navigation drawer.
- **Unrealized Gain / Loss**: Omnix automatically calculates and displays the unrealized equity:
  $$\text{Unrealized Gain / Loss} = \text{Current Value} - \text{Total Cost}$$
  The dialog renders a real-time summary badge with clear positive (`+` green) or negative (`-` red) indicators.
- **Acquisition Source & Date**: Record vendor/dealer (`acquired_from`) and transaction date (`acquisition_date`).

#### Third-Party Grading & Authentication (`Certification` Tab)
For slabbed, graded, or authenticated specimens, the dedicated **Certification** tab records:
- **Certification Service**: Select from standardized grading authorities (e.g., RPSL, BPA, PCGS, NGC, SGC, CGC, PMG, ANACS).
- **Certification Number**: The unique serial / certificate number issued by the grading authority.
- **Grade**: The certified grade designation (e.g., `MS 65`, `VF 80`, `Cert #12345 Genuine`).
- **Verification URL**: Direct web link to the certification lookup page for one-click online verification.

#### Realized Disposition Tracking (`Sold` and `Traded`)
When an item is sold or exchanged, switching its status to **`Sold`** or **`Traded`** dynamically reveals dedicated disposition tracking fields in the **Financials** tab:
- **Sold Price / Trade Credit**: Enter the realized sale price (`sold_price`) or trade credit / realized value.
- **Sold Date / Trade Date**: Record the date of transaction (`sold_date`) in standard `YYYY-MM-DD` format.
- **Sold To**: Counterparty buyer or exchange partner name.
- **Disposition Notes**: Record buyer details, auction lot numbers, transaction IDs, or exchange counterparty notes (`disposition_notes`).
- **Realized Gain / Loss**: Omnix immediately calculates the realized profit or loss on the transaction:
  $$\text{Realized Gain / Loss} = \text{Sold Price} - \text{Total Cost}$$
  This is highlighted with a prominent container badge in the dialog, on the copy card in the Item Details Inventory tab, and across inventory views.

#### Dedicated Specimen Photos & Comparison View (`Item Photos` Tab)
Unlike catalog reference photos (which represent the ideal standard or stock image of an issue), collectors often need high-resolution photos of their specific physical copies to document centering, gum condition, cancel clarity, coin toning, or flaws.

- **Specimen Photos (`inventory_item_image`)**: Attach multiple photos directly to the inventory copy. Upload images, select the primary photo, reorder images, delete images, and add custom image captions.
- **Catalog Reference Preview Banner**: At the top of the "Item Photos" tab, Omnix displays an official reference preview banner showing the catalog reference photo and title. This allows immediate **specimen-to-standard visual comparison** directly while curating photos or grading the copy—without flipping back and forth between screens.
- **Thumbnail Previews in Lists**: The primary specimen photo automatically renders as a 64dp thumbnail preview on the copy's card in the **Inventory** tab of Item Details, as well as in the main Inventory browsing views.

### Inventory Bulk Operations & Schema Customization

In the main **Inventory Screen**, collectors can manage large volumes of allocated specimens using bulk actions and category schemas:

- **Inventory Extension Menu (`⋮`)**: When one or more inventory items are selected, open the header action menu to perform operations in bulk:
  - **Bulk Change Status...**: Move selected items between lifecycle states (`OWNED`, `WANTED`, `SOLD`, `TRADED`, `IN_TRANSIT`) simultaneously.
  - **Bulk Transfer Location...**: Reassign selected copies from one physical storage location to another (e.g., relocating an album box or transferring incoming items from `In Transit` into a designated `Vault` or `Safe`).
  - **Bulk Add to Page Set...**: Mount all selected specimens' reference catalog items into a chosen page set in one operation.
  - **Bulk Delete...**: Remove selected inventory copy records from the database after a confirmation prompt.
- **Category Inventory Schema Editor**: Click the Schema Editor icon in the Inventory screen header to jump directly into the category's **Inventory Schema** tab. Define custom attributes tracked on your physical specimens (such as *Grading Company*, *Certification Number*, *Centering*, or *Die Variety*), configure autocomplete options, and persist configurations via **"Save as Blueprint"**.

### Adding Catalog Items to Page Sets ("Add to Page Set")

To place catalog reference items onto digital pages for printing:
- Open the context menu (three-dots icon) on any item in the catalog **Table or Card view**, or on any row in the **Inventory** list, and choose **"Add to Page Set"**.
- The first time, a dialog asks you to select the target **Page Set** and **Page**.
- **One-Tap Confirm Mode**: Omnix remembers your last-used page set and page. Next time, the dialog simply shows "Add item to: *Page Set / Page*" for a single-click confirmation; use **"Change Page Set/Page"** to pick a different destination.
- In the Inventory screen, you can also select multiple items and choose **"Bulk Add to Page Set..."** from the action menu.

---

## 10. Settings & External Tools

The **Settings** screen (accessible via the navigation drawer or top menu) organizes application-wide preferences into **Core** (**General**, **Financials**, **Valuation**, **Reports**, **Selling**) and **Advanced** (**Locations**, **Tools & Plugins**, **Report Triggers**, **APIs**, **Importers**, **Transformation Rules**) sections.

### General and Location Settings

#### 1. General, Financials & Valuation Settings
- **General (`Settings > General`):** Theme (`Light`, `Dark`, `System`), auto-save interval, global UI font scaling, navigation keyboard shortcut mode (`Both`, `Ctrl/Cmd+1–5`, `F1/F2/F4/F5/F6`, `Disabled`), and automatic exit backup (`<db>_backup_YYYYMMDD.HHmmssSSS.db`).
- **Financials (`Settings > Financials`):** Default base currency, live exchange-rate refresh via `ExchangeRateService` with custom QuickJS parser (`default_exchange_rate_parser.js`), and multi-currency context.
- **Valuation (`Settings > Valuation`):** App-wide **Replacement / Insurance Valuation Defaults** (catalog baseline %, resale multiplier, minimum retail floor, rounding step, low-value/key item threshold, and default catalog edition year), **Precious Metal Spot Rates** (`XAU`, `XAG`, `XPT`, `XPD`) powered by `MetalSpotRateService` with 1-click **Fetch Online** (configurable `{metal}` / `{currency}` or batch JSON endpoint, defaulting to `https://api.gold-api.com/price/{metal}`), automatic conversion into your default/base currency via `ratesToBase`, manual overrides, and **Marketplace Research Links** templates.
- **Selling (`Settings > Selling`):** Opt-in BackOffice/Storefront URLs, API token, sync polling interval, connectivity check, and **Open Omnix BackOffice** launcher.
- **Reports & Custom Fonts (`Settings > Reports`):** HTML report styling/confirmation thresholds and **Custom Fonts** registration (TrueType `.ttf` / OpenType `.otf` font families with 2-letter aliases such as `MY`, `G1`, `FT` and system font discovery for Page Set & Page editors).

#### 2. Locations Settings
Configure default filesystem directories for all data and configuration operations, organized into two dedicated sections:

- **Data Locations**:
  - **Database Directory**: Root filesystem location where collection SQLite `.db` files are stored (default: `~/Documents/Omnix/Data/Databases/`).
  - **Backup Directory**: Folder for creating and restoring full SQLite snapshot backups (default: `~/Documents/Omnix/Data/Backups/`).
  - **Import Directory**: Staging folder for incoming CSV/JSON data files (default: `~/Documents/Omnix/Data/Imports/`).
  - **Export Directory**: Destination folder for exported CSV and JSON files (default: `~/Documents/Omnix/Data/Exports/`).
  - **Generated Files Directory**: Output directory where compiled PDF album pages and generated reports are saved (default: `~/Documents/Omnix/Data/Generated/`).
  - **Workflow Overrides (collapsible, optional)**: Per-workflow overrides that inherit *Incoming Imports Location* when left blank:
    - **Catalog Scans Location**: Folder for saved catalog page-scan baselines (JSON/CSV) and archived mobile photos.
    - **Market Comps / Downloads Location**: Default starting directory seeded into sold-price OMC converter dialogs (`OMC_EXTRACTOR` plugins) and the **Import Sold Prices** (`.omc.json`) picker (e.g. `~/Downloads`).

- **Configuration Locations**:
  - **UI Layouts Directory**: Folder containing Category UI Layout Blueprints (default: `~/Documents/Omnix/Config/Layouts/`).
  - **Templates Directory**: Folder containing Omnix Page DSL templates (`.omnix`) and reporting templates (default: `~/Documents/Omnix/Config/Templates/`).
  - **Reference Data Directory**: Folder for custom reference data profiles and seeding blueprints (default: `~/Documents/Omnix/Config/ReferenceData/`).
  - **Plugins Directory**: Folder containing external two-way plugin scripts (default: `~/Documents/Omnix/Config/Plugins/`).

### External Tools & Custom Plugins
Omnix supports an advanced **Two-Way Plugin Architecture**, allowing you to execute external scripts, applications, and web searches seamlessly from any item's detail view without bloating the core application. 

You can configure tools via **Settings > Tools & Plugins**:

1. **Web URL Tools**: Launch a web search using placeholders. Example: `https://ebay.com/search?q={title}`. (Supported on both Desktop and Mobile).
2. **Local App Tools**: Execute local binaries. Example: Launching an external image editor or a PDF generator, passing the `{id}` or `{image_path}` as a command-line argument. (Desktop only).
3. **Local Plugins (Two-Way JSON Pipeline)**: Omnix can spawn a background script (e.g., a Python script using OpenCV for Stamp Identification) and pipe the item's complete metadata to it as JSON over standard input (`stdin`). If the script outputs a formatted `PluginResponse` to standard output (`stdout`), Omnix will intercept it and update the item in the database (Desktop only).
    - **Plugin Response JSON Schema**:
      ```json
      {
        "success": true,
        "action": "UPDATE_ITEM",
        "updates": {
          "face_value": "2/6d",
          "details.total_pence": "30"
        },
        "displayMessage": "Normalized face value to pre-decimal format",
        "trigger_reports": [
          "INVENTORY_JSON",
          "Self-Contained Web Showcase",
          "sys_rep_inventory_json"
        ]
      }
      ```
    - **Triggering Reports from Plugins**: External plugins can declare a list of report references in `"trigger_reports"` (or camelCase `"triggerReports"`). Omnix supports referencing reports by their programmatic **`code`** (e.g. `"INVENTORY_JSON"`), display **`name`** (e.g. `"Self-Contained Web Showcase"`), internal **`id`**, or an object passing parameters: `{"report": "WEB_SHOWCASE", "parameters": {"redact_financials": false}}`. Target reports must have **Allow execution from plugins and scripts** enabled in their Triggers settings. Plugins can also return top-level `"report_parameters"` applied across all triggered reports.
    - **Lifecycle Event Name & Context in Plugins**: When plugins run from hooks (`ON_ITEM_UPDATED`, `ON_IMAGE_CHANGED`, etc.), Omnix sets `OMNIX_EVENT_NAME`, `OMNIX_HOOK_NAME`, and entity metadata (`OMNIX_ITEM_ID`, `OMNIX_REPORT_ID`, `OMNIX_BACKUP_PATH`, etc.) in the process environment. Tool argument templates support `{event}`, `{hook}`, and `{item_id}` token substitutions.
    - **Report Exporter Plugins (`REPORT_EXPORTER` Hook)**: Tools can register as specialized report format exporters using the `REPORT_EXPORTER` hook. Unlike item-level actions, report exporters are automatically excluded from item menus and instead surfaced in the **Supported Formats** selector when editing and running reports.
      - **IPC Protocol**: Omnix runs the plugin executable, streaming the report's canonical AST as a JSON payload directly into `stdin`.
      - **Output Destination**: Omnix appends `--out <filepath>` to the plugin command arguments. The plugin writes its output directly to the specified path.
      - **File Extension**: The tool definition specifies `outputExtension` (e.g. `".tsx"`), ensuring generated files are created with the correct format extension.
    - **Category Scoping & Keyboard Shortcuts**: In the Add/Edit Tool dialog (`CustomToolEditorDialog`), item-context tools support **Applies to Categories** multi-select filtering (defaulting to *All Categories*, or restricted to specific category codes such as `stamps` or `coins`, `medals`, `tokens` so irrelevant tools stay hidden from row, table, and detail menus) and an optional **Keyboard Shortcut (Optional)** field (modifier + key combinations such as `Alt+B`, `Ctrl+Shift+G`, or `F1`–`F12`, normalized with conflict warnings via `ToolShortcutParser`). The built-in **`Alt+O`** shortcut is reserved for **"Open in Browser"** on catalog items with an external URL.
    - **Bundled Core Plugins (1-Click Install):** Omnix bundles core plugins inside application resources and extracts them on startup to `Documents/Omnix/Config/Plugins/`. In **Settings > Tools & Plugins**, click **Plugin Library** to register any `manifest.json` plugin:
      - **Coin Data Sanitizer (`coin_sanitizer_plugin.py` / `coin_sanitizer.py`)**: Standardizes messy titles, denomination typos, GB monarch/specialty sections, and pre-decimal face values (`ON_ITEM_UPDATED`, scoped to `coins`, `medals`, `tokens`).
      - **Stamp Data Sanitizer (`stamp_sanitizer_plugin.py` / `stamp_sanitizer.py`)**: Cleans messy stamp titles into core `Subject` and `Additional Text`, strips leaked grades/catalog codes, and normalizes perforations, colors, and pre-decimal face values (`MANUAL`, scoped to `stamps`).
      - **Catalog & Numista Enricher (`enrich_catalog.py`)**: Enriches coins with Spink, KM#, and Numista N# catalog codes and technical specifications using offline concordances and the Numista API (`MANUAL`, scoped to `coins`, `medals`, `tokens`).
      - **Event Hook Tester (`event_hook_tester.py`)**: Diagnostic script testing reactive event triggers and logging event metadata (`ON_ITEM_UPDATED`).
      - **Image Feature Indexer (`image_indexer.py`)**: Multi-threaded OpenCV feature extractor computing 64-bit DCT pHash, 64-bit gradient dHash, 64-bin 3D HSV color histograms, and ORB descriptors stored in SQLite (`image_index`, `ON_IMAGE_CHANGED`).
      - **Image Disk Exporter (`image_exporter.py`)**: Exports images from SQLite with SHA-256 deduplication and conflict resolution (`ON_IMAGE_CHANGED`).
      - **Sample Python Plugin (`samples/sample_plugin.py`)**: Starter script illustrating the Omnix `stdin`/`stdout` JSON protocol (`MANUAL`).
      - **React TSX Component (`react_exporter.js`)**: Compiles report ASTs into standalone typed `.tsx` components (`REPORT_EXPORTER` hook).
      - **Sync Listing Prices to Valuation (`sync_listing_valuations.py`)**: Copies Storefront asking prices into inventory valuations while respecting locked items (`MANUAL` hook).
      - **Catalog Page Image Extractor (`catalog_page_extractor.py`)**: Auto-orients and cleans photographed catalog pages and extracts state catalog baselines using Gemini, Ollama, or OpenCode Vision (`BASELINE_EXTRACTOR` hook).
      - **eBay Multi-Item Sold Search (`ebay_sold_search.py`, uses `ebay_catalog_common.py`)**: Builds grouped eBay Sold Boolean OR searches (240/page) scoped by country, publisher, and category, with automatic 1-tab HTML batch checklists when batches exceed `--max-tabs` (default `3`, `MANUAL` hook; also wired directly into **Valuation Assistant → Comparable Sales & Spot → Search eBay Sold**).
      - **Sold-Price OMC Converters (`OMC_EXTRACTOR` hook)**: Zero-dependency stdlib Python converters surfaced under **Valuation Assistant → Comparable Sales & Spot → Convert Auction / eBay File** (sharing `omc_common.py` and `ebay_catalog_common.py`):
        - **eBay Sold (HTML / CSV)** (`ebay_to_omc.py`): Saved eBay Sold search pages, Seller Hub Product Research, or CSV/TSV exports.
        - **UPA Auction PDFs** (`upa_to_omc.py`): Universal Philatelic Auctions Catalogue + Prices Realised PDFs.
        - **StampAuctionNetwork (SAN)** (`san_to_omc.py`): Saved SAN Prices Realized HTML tables or CSV/TSV exports with optional buyer's premium.
        - **Delcampe Closed Sales** (`delcampe_to_omc.py`): Saved Delcampe Closed Sales HTML cards or CSV/TSV with EN/FR/DE grade & European price parsing.
        - **NumisBids Auction Results** (`numisbids_to_omc.py`): Saved NumisBids coin & banknote results (KM#, Spink, RIC, Crawford, Sear, Pick, Friedberg, Yeoman, Davenport).
        - **Sixbid Auction Archive** (`sixbid_to_omc.py`): Saved Sixbid coin & banknote archives with European/Swiss price formats (`1.250 €`, `CHF 1'400`).
        - **Generic CSV / TSV** (`csv_to_omc.py`): Any custom sold-prices spreadsheet with auto-delimiter/header normalization and column-name overrides.
      - *Additional extracted utilities for manual **Add Tool** registration:* `image_search_bridge.py`, `british_penny_fix.py`, and `pre_decimal_converter.py`.
      - *Note*: If you ever modify these scripts and wish to revert to factory versions, click **Restore Default Files** in the **Plugin Library** dialog.

### Embedded Local API Server & Mobile Camera Bridge

Omnix embeds a zero-dependency local HTTP server (`JvmEmbeddedApiServer`) built on Java's `HttpServer`, binding wildcard `0.0.0.0` (default port `8765`, configurable under **Settings > APIs**) so loopback desktop helpers and local-Wi-Fi phones/tablets can connect reliably:

- **API Server & Service Credentials (`Settings > APIs`):** Toggle **Enable Local API Server**, customize TCP port, view bound LAN IP/URL, select the **Active Vision Provider** (`Auto`, **Google Gemini**, **Local Ollama**, or **OpenCode Go**), configure **Google Gemini AI**, **OpenCode Go / Zen** (API key, Base URL defaulting to `https://opencode.ai/zen/go/v1`, live `/models` dropdown), **Local Ollama** (URL + live `/api/tags` dropdown), and **Numista API** keys.
- **QR Code Mobile Camera Bridge (`/camera`):** Clicking the Camera icon in the Catalog toolbar, Item Details header, or EZEntry opens a pairing QR code (`/camera` or `/camera?mode=clip&itemId=__ezentry__` with selectable LAN IP). Smartphones capture high-resolution photos over local HTTP without HTTPS certificates or companion installs.
- **Local REST Endpoints:**
  - `GET /api/status`: Server health, app version, LAN IP, active port, currently active/EZEntry target item metadata, and active browser-clipper queue position (`queuePosition`, `queueTotal`, `hasNext`, `hasPrev`).
  - `GET /camera`: Serves the HTML5 mobile camera interface (supports `?itemId=` and EZEntry clipboard mode).
  - `POST /api/clip-image` / `POST /api/upload-photo`: Ingests image data (URL, base64, or multipart binary) into the active item, target `itemId`, or EZEntry specimen clipboard.
  - `POST /api/visual-search`: Executes native visual similarity search against the active database and broadcasts ranked matches to the desktop UI.
  - `POST /api/identify-stamp`: Submits image data to the active `VisionAiService` provider (Google Gemini, Local Ollama, or OpenCode Go) for denomination, country, year, and catalog number identification.
  - `POST /api/open-item`: Local loopback bridge endpoint (non-web origin) that resolves an item by `inventoryItemId`, Storefront `sku`, or `referenceItemId`, brings Omnix to the foreground, and opens the item (optionally opening the edit dialog when `edit: true`).
  - `POST /api/active-item/next` & `POST /api/active-item/prev`: Advances or rewinds the active browser-clipper item queue (synced with the Item Details screen), with optional `skipWithImages` and `requireExternalUrl` filters.
  - `GET /api/colnect/lookup`: Local loopback bridge endpoint querying the active database by Colnect `url` or `colnectId` to check whether a Colnect item is already cataloged.
  - `POST /api/colnect/clip-item`: Local loopback bridge endpoint that ingests or merges a single Colnect item directly from a browser clipper payload via `ColnectQuickJsImporter` (including catalog codes and images) and focuses Omnix.
  - `GET /api/sync/info`, `GET /api/sync/download`, `POST /api/sync/merge-deltas`: Peer-to-peer collection sync endpoints (see below).

### Peer-to-Peer Mobile Sync & Companion Mode

Omnix supports field browsing and acquisition logging without cloud servers via two workflows:
1. **In-App Companion Mode ("Bourse"):** Toggle **Companion Mode** in the navigation drawer to switch into the 4-tab field interface (**Catalog**, **Want List**, **Identify**, **Sync**) running directly on the local SQLite database.
2. **Wi-Fi Peer-to-Peer Sync (`Database > Sync to Mobile...`):**
   - **Initial & Full Snapshot:** Desktop checkpoints WAL buffers and executes `VACUUM INTO` (`AppOrchestrator.createSnapshot`), then streams the consistent `.db` snapshot over HTTP `Range` (`206 Partial Content`, 4MB chunks) with `X-Omnix-Database-Hash` SHA-256 verification.
   - **Persistent Pairing Token (`syncMobileKey`):** Initial QR pairing authorizes the mobile device and optionally persists `syncDesktopAddress` + `syncMobileKey` for one-tap subsequent syncs.
   - **Bidirectional Delta Merge (`SyncMergeEngine`):** Field edits recorded in `sync_delta_log` (`SqliteSyncDeltaTracker`) are uploaded via `POST /api/sync/merge-deltas` and applied atomically on Desktop.

**Available Placeholders:**
- `{reference_item.id}`: Internal UUID
- `{reference_item.title}`: Item Title
- `{reference_item.catalog_code}`: Catalog Reference
- `{reference_item.display_country}`: Human-readable country name or code
- `{reference_item.country_id}`: Raw internal country ID
- `{reference_item.details.X}`: Fetches any dynamic schema field (e.g., `{reference_item.details.color}`)

To trigger a tool, click the **Wrench Icon** in the top-right corner of the Item Details screen, or select it from the Catalog bulk actions menu.

### Custom Importer Scripts Manager
The **Importers** tab allows you to configure custom JavaScript importer scripts powered by the embedded QuickJS engine:
- **Add / Edit Scripts**: Create new importer definitions with a human-readable name and JavaScript code.
- **File or Inline**: Write your script directly in the integrated editor or browse to load an external `.js` file from disk.
- **Execution in Imports**: Any script defined here immediately becomes selectable in the **Import Data...** dialog, allowing you to parse proprietary spreadsheet schemas, club auction sheets, or custom catalog exports with full control.

### Automated Report Triggers & Event Automation
Omnix includes an event-driven automation coordinator (`ReportsAutomationCoordinator`) that links application lifecycle events directly to report generation. Whenever items or inventory change, Omnix can automatically refresh static websites, update inventory manifests, or recompile valuation audits in the background.

#### Dual-Lens Configuration
Automated triggers can be wired in two convenient places:
1. **Contextual Lens (Report Editor)**: In **Reports > Edit Report**, use the **Automated Triggers (Run on Events)** checklist to attach the report directly to one or more events.
2. **Central Matrix Lens (Settings > Report Triggers)**: In **Settings > Report Triggers**, the **Automated Report Triggers** panel groups triggers by event type, allowing you to attach (`Add Report`) or detach (`[✕]`) reports across all categories at a glance.

#### Supported Trigger Events
- **Catalog Changed** (`CATALOG_CHANGED`): Fires whenever catalog items are imported or item metadata is edited.
- **Inventory Changed** (`INVENTORY_CHANGED`): Fires when specimens are acquired, disposed of, updated in status (e.g. `OWNED`, `WANT_LIST`), or relocated.
- **Import Completed** (`IMPORT_COMPLETED`): Fires at the conclusion of any bulk data import batch.
- **Images Changed** (`IMAGES_CHANGED`): Fires when item images or cover photos are updated.

#### Smart Debouncing & Anti-Recursion
The automation engine collects rapid successive events over a quiet window (default 2 seconds). If dozens of items are modified or imported in rapid succession, reports are debounced and generated only once at the conclusion of the activity. Recursive loops (e.g., reports generating reports) are automatically prevented.

#### Large Scope Thresholds & Cooperative Cancellation
- **Large Dataset Thresholds**: To prevent inadvertent memory pressure or prolonged rendering when generating global or wide-scope reports, `GenerateReportUseCase` evaluates item count before generation begins. Reports configured with Global/All-Sets scope containing &ge; 100 items, or any scope containing &ge; 500 items, trigger a confirmation dialog in the UI displaying the estimated count.
- **Cooperative Cancellation**: Long-running report execution runs cooperatively within a dedicated coroutine job. Clicking **Stop** immediately signals cancellation, which is polled at each item processing and image rendering boundary (`coroutineContext.ensureActive()`), cleanly releasing resources and discarding partial outputs without leaving corrupt files on disk.

---

## 11. Appendix: Database Design Architecture

This document outlines the architectural decisions and design patterns used in the Omnix database (`Collectibles.sq`), which is powered by SQLDelight in a Kotlin Multiplatform environment.

### 1. The Hybrid Document-Relational Model

Omnix manages a diverse catalog of collectibles (e.g., stamps, coins, banknotes). Each category of collectible has drastically different properties:
- **Stamps** require fields like `perforation`, `watermark`, and `gum_type`.
- **Coins** require `metal`, `edge_type`, and `weight`.
- **Banknotes** require `signature`, `security_thread`, and `prefix`.

#### Design Choice: JSON Blobs for Dynamic Attributes
To avoid the classic **Entity-Attribute-Value (EAV)** anti-pattern—which leads to an explosion of sparse tables and complex, slow `JOIN` operations—Omnix employs a **Hybrid Document-Relational Model**. 

Category-specific and highly variable attributes are stored as JSON blobs in a standard SQLite `TEXT` column (e.g., the `details` column in `reference_item` and `custom_attributes` in `inventory_item`).

#### Rules for the Hybrid Model
1. **Searchable/Common Fields are Relational:** Fields that apply to almost all items and are frequently used for filtering, financial tracking, or sorting (like `issue_year`, `title`, `subject`, `face_value`, `purchase_price`, `current_value`, `acquired_from`, `sold_price`, `sold_date`, `disposition_notes`) are promoted to standard, structured database columns.
2. **Category Quirks are Documents:** Dynamic, category-specific properties (e.g. gum condition, coin luster, grading certifications) are packed into the JSON `details` or `custom_attributes` columns.
3. **Targeted JSON Extraction:** When a specific dynamic field is needed frequently (e.g., sorting by year from a JSON blob), SQLite's `json_extract` function is used, optionally backed by an index (like `idx_reference_item_year`).

### 2. "Loose References" for Variants

The schema explicitly omits standard `FOREIGN KEY` constraints for variant relationships:
- `major_variant_root_source_ref`
- `minor_variant_root_source_ref`
- `overprint_root_source_ref`

#### Design Choice: Intentional Omission of Constraints
This is **by design**. Omnix imports its catalog data incrementally from external sources (like Colnect). Because of this asynchronous, piecemeal data ingestion, a variant might be imported into the local database *before* its root parent item is downloaded.

If strict `FOREIGN KEY` constraints were enforced, SQLite would reject the variant insertion, breaking the import process. Loose references allow the system to gracefully handle incomplete local catalogs while preserving the relational link for when the parent item is eventually fetched.

#### Indexing Strategy
Even though the references are loose, they are heavily indexed (e.g., `idx_reference_item_minor_variant`). This guarantees that when an item *is* present in the local database, looking up its variants remains instantaneous and avoids O(n) full table scans.

### 3. Schema Layering Strategy & Dual-Layer Image Architecture

The database is logically divided into distinct layers to enforce separation of concerns:

1. **Catalog Layer:** The abstract definitions and master reference catalog (`reference_item`, `country`, `category_schema`, `publisher`, `reference_item_publisher_code`).
   - Official reference imagery is stored in `reference_item_image` (`id`, `reference_item_id`, `image_hash`, `original_filename`, `caption`, `is_primary`, `is_alt_image`, `sort_order`, `created_at`).
2. **Inventory Layer:** The user's actual physical holdings (`inventory_item`, `inventory_item_location_quantity`, `location`, `condition_grade`).
   - Physical copy items (`inventory_item`) store lifecycle, condition, and financial data: `purchase_price`, `acquisition_date`, `current_value`, `acquired_from`, `sold_price`, `sold_date`, `disposition_notes`, and dynamic `custom_attributes`.
   - Dedicated physical copy imagery is stored in `inventory_item_image` (`id`, `inventory_item_id`, `image_hash`, `original_filename`, `caption`, `is_primary`, `sort_order`, `created_at`).
3. **Shared Deduplicated Image Store:** Both catalog reference photos and inventory copy photos link their `image_hash` to a single SHA-256 deduplicated blob table `images` (`hash`, `image_data`, `created_at`). If an inventory photo matches an existing catalog or duplicate image binary, the binary payload is stored only once.
4. **Presentation Layer:** The Page Set Engine (`page_set`, `printable_page`, `page_element`), completely decoupled from physical inventory.
5. **Reporting & SSG Publishing Layer:** The Templated Reporting Engine (`report_definition` and `report_definition_view`). Stores report definitions, SQL criteria, output format (`HTML`, `CSV`, `MARKDOWN`, `JSON`), and execution mode (`SINGLE_FILE`, `DIRECTORY_BUNDLE`).
6. **Market Valuation & Currencies Layer:** `currency_rate` (currency codes, names, symbols, base flags, and exchange rates), `reference_catalog_baseline` (single source of truth for state-based published catalog prices and set-allocated shares), `reference_market_comp` (logged comparable sales), `valuation_rule`, `metal_spot_rate`, and `inventory_item_valuation_history` (per-specimen appraisal audit trail).
7. **Sets & Series Valuation Layer:** `collectible_set`, `collectible_set_item`, and `collectible_set_valuation`. Tracks definitive series, commemorative issues, and custom sets with historical set valuations and pro-rata distribution modes.
8. **Visual Feature Indexing Layer (`image_index`):** Precomputed visual signatures for instant similarity lookup: 64-bit DCT perceptual hash (`phash`), 64-bit gradient difference hash (`dhash`), aspect ratio, 256-byte 3D HSV color histogram (`color_hist`), 36-byte packed spatial ORB descriptors with $(x, y)$ coordinates (`orb_descriptors`), and denomination/cartouche hashes.
9. **Settings Layer (Hybrid Architecture):** Data-driven configurations (transformation rules, UI blueprints) live in `system_settings`, while device-specific preferences live in OS-native storage.

### 4. High-Performance SQL Views

To eliminate redundant SQL joins and simplify query execution across screens, the database schema provides specialized, pre-compiled SQL views:
- **`reference_item_view`**: Joins reference items with category schemas, countries, publisher codes, catalog names, variant links, and derives `primary_image_path`.
- **`collectible_set_view`**: Denormalizes collectible sets with category and country metadata, calculates total member item count, and joins latest set market valuation details (`latest_valuation_price`, `currency`, `valuation_date`, and `distribution_mode`).
- **`inventory_item_location_view`**: Connects physical items and quantities directly with their physical storage locations.
- **`inventory_item_view`**: The master inventory browsing projection. Joins `inventory_item` with `condition_grade` and `reference_item_view`. Exposes financial metrics (`current_value`, `acquired_from`, `sold_price`, `sold_date`, `disposition_notes`) and calculates:
  - **`realized_gain_loss`**: Evaluated as `CASE WHEN sold_price IS NOT NULL AND purchase_price IS NOT NULL THEN sold_price - purchase_price ELSE NULL END`.
  - **`unrealized_gain_loss`**: Evaluated as `CASE WHEN current_value IS NOT NULL AND purchase_price IS NOT NULL THEN current_value - purchase_price ELSE NULL END`.
  - **`primary_image_path`**: Prioritizes the copy's own primary photo (`inventory_item_image`), falling back to the catalog reference image (`riv.primary_image_path`).
  - **`inventory_image_path`**: Path to the primary copy photo specifically (`db://image/{id}`).
  - **`all_inventory_images_string`**: Pipe-delimited list of all copy image URIs for fast list-level rendering.
  - Aggregated `quantity`, primary `location`, and a formatted `locations_string` (`location_id::location_name::quantity` delimited by `|||`).
- **`inventory_lot_view`**: Aggregates `inventory_lot` records with member specimen counts (`items_count`, `owned_count`, `sold_count`, `for_sale_count`) alongside `total_allocated_cost`, `total_realized_proceeds`, and `total_current_value`.
- **`category_summary_view`**: Summarizes total reference items, inventory items, owned counts, and wanted counts grouped per category.
- **`printable_page_element_view`**: Denormalizes digital page elements with catalog reference item details for visual preview and Direct PDF compilation.
- **`report_definition_view`**: Joins report definitions with category schemas to resolve human-readable category names, system template flags, and execution modes (`SINGLE_FILE`, `DIRECTORY_BUNDLE`).
- **`country_summary_view`**: Computes item counts and owned/wanted inventory statistics grouped per country.
- **`publisher_summary_view`**: Computes item counts and owned/wanted inventory statistics grouped per catalog publisher.
- **`location_view`**: Recursively resolves parent-child relationships into a full human-readable hierarchy path (`full_path`).
- **`saved_filter_view`**: Pairs saved search filters and sort queries (`CATALOG` or `INVENTORY` target) with category names and codes.

### 5. Schema Initialization & System Reports Seeding
 
Omnix manages SQLite initialization via `DatabaseMigrationManager`:
- **Clean Initialization**: On first run, SQLDelight executes the complete schema and view setup in one operation, writing the current schema version into `PRAGMA user_version`.
- **System Reports Seeding**: Built-in system reports (such as Web Showcase, Interactive Digital Exhibit, Tax Disposition, and Inventory Manifest) are seeded automatically into `report_definition` on database initialization.

### Summary
The Omnix database deliberately trades some traditional strict relational normalization (like absolute referential integrity and strict column definitions) for the flexibility required to build an offline-capable, incrementally synced app dealing with highly heterogeneous data types. (Note: While item data uses flexible JSON, the category schemas themselves are strictly enforced to prevent runaway data pollution.)

---

## 12. Appendix: Formula Engine

The Formula Engine allows you to create dynamically calculated fields across your catalog by using interpolation expressions like `${Field Name}`. The engine automatically maps your readable input variables directly into the internal SQL database model properties.

### Database Model Core Fields (`ReferenceItemModel`)

All items in the catalog are ultimately flattened into a single model called `ReferenceItemModel` before being sent to the UI. The model is composed of strictly-typed **core fields** (e.g. `issueDate`, `countryCode`) and a flexible `details` JSON payload containing any dynamic schema fields.

Here are the primary internal fields stored on the core model:

- `title`: Optional explicit title override for the item (when left blank, Omnix falls back to `derivedTitle`).
- `subject`: Core depiction or commemorative subject of the item (`reference_item.subject`).
- `derivedTitle`: Auto-synthesized title derived from core fields when `title` is omitted.
- `categoryName`: Name of the category (e.g. "Coins").
- `categoryCode`: Internal code for the category.
- `countryName`: Full country name (e.g. "United States").
- `countryDisplayName` (or `countryShortName`): Shortened/display country name (e.g. "USA").
- `countryCode`: The ISO code of the country.
- `issueYear`: Numeric year of issue.
- `issueDate`: Date string of issue.
- `faceValue`: The text representation of the face value.
- `denominationName`: The name of the denomination (e.g. "Dollars").
- `defaultCatalogFullName`: The full name of the primary catalog publisher.
- `defaultCatalogName`: The code/short name of the catalog publisher.
- `catalogCode`: The exact catalog reference code for the item.
- `sourceFullName`: The full name of the original data source (e.g. "Colnect").
- `sourceRef`: The item's unique identifier within its original data source.

### Formula Variable Aliases

To make formula creation intuitive, you do not need to memorize the internal model properties. Instead, the engine provides natural language aliases. When you wrap any of the following terms in `${...}`, they are automatically converted. The engine is **case-insensitive** and ignores underscores/spacing.

#### Titles & Subjects
- `${Title}` or `${Title Override}` → `title`
- `${Subject}` or `${Depiction}` → `subject`
- `${Derived Title}` → `derivedTitle`

#### Country
- `${Country}` or `${Country Name}` → `countryName`
- `${Country Display Name}` or `${Country Short Name}` → `countryDisplayName`
- `${Country Code}` or `${Country ISO Code}` → `countryCode`

#### Category
- `${Category}` or `${Category Name}` → `categoryName`
- `${Category Code}` → `categoryCode`

#### Dates
- `${Issue Year}` or `${Year}` → `issueYear`
- `${Issue Date}` or `${Date}` or `${Issued}` → `issueDate`

#### Values & Denominations
- `${Face Value}` → `faceValue`
- `${Denomination}` or `${Denomination Name}` → `denominationName`

#### Catalogs & Publishers
- `${Publisher}` or `${Publisher Name}` → `defaultCatalogFullName`
- `${Publisher Code}` → `defaultCatalogName`
- `${Catalog Code}` or `${Catalog Ref}` or `${Catalog}` → `catalogCode`

#### Sources
- `${Source}` or `${Source Name}` or `${Data Source}` → `sourceFullName`
- `${Source Ref}` → `sourceRef`

### Inventory & Financial Variable Aliases

When building gallery captions, card templates, or viewing physical inventory data, the expression resolver (`CoreFieldResolver`) provides natural aliases that dynamically extract physical copy properties and computed metrics:

#### Valuations & Equity
- `${Current Value}` or `${Catalog Value}` or `${Estimated Value}` or `${Value}` → Replacement / market valuation
- `${Purchase Price}` or `${Price}` → Acquisition cost basis
- `${Unrealized Gain / Loss}` or `${Unrealized Gain}` or `${Appreciation}` → Auto-computed equity (`current_value - purchase_price`)

#### Realized Dispositions
- `${Sold Price}` or `${Realized Value}` → Sale price or realized trade credit
- `${Sold Date}` or `${Disposition Date}` → Transaction date (`YYYY-MM-DD`)
- `${Disposition Notes}` or `${Buyer}` or `${Buyer Notes}` → Counterparty notes or lot reference
- `${Gain / Loss}` or `${Realized Gain / Loss}` or `${Realized Gain}` or `${Profit}` → Auto-computed realized gain/loss (`sold_price - purchase_price`)

#### Provenance & Acquisition
- `${Acquired From}` or `${Vendor}` or `${Seller}` → Dealer, auction house, or vendor source
- `${Acquisition Date}` or `${Date}` → Date specimen was acquired

#### Storage & Condition
- `${Location}` → Primary physical storage location path
- `${Quantity}` or `${Qty}` → Total copy quantity
- `${Status}` or `${Inventory Status}` → Lifecycle status (`OWNED`, `FOR_SALE`, `FOR_SALE_INVALID`, `RESERVED`, `WANTED`, `IN_TRANSIT`, `SOLD`, `TRADED`, `DISPOSAL`)
- `${Condition}` or `${Grade}` or `${Condition Name}` → Condition grade description
- `${Condition Code}` or `${Grade Code}` → Abbreviated grade code (e.g., `MNH`, `VF`)
- `${Notes}` or `${Remarks}` → Physical inventory notes

### Evaluating Formulas

When a schema defines a derived field, the formula is evaluated and the resulting string is materialized inside the `details` JSON payload on the item itself.

If the formula requests a field that does not map to a core property (for example, `${Color}`), the engine will look directly inside the item's `details` JSON payload to resolve the value natively.

---

## 13. Appendix: Acknowledgments & Credits

Omnix relies on the incredible work of the open-source community and third-party software developers. We proudly acknowledge the following projects:

- **Kotlin & Compose Multiplatform** (JetBrains)
- **SQLDelight** (Cash App)
- **Koin Dependency Injection** (Insert-Koin)
- **QuickJS Engine** (Fabrice Bellard) — Powering Colnect, OCF, custom JS importers, and exchange-rate parser scripts
- **Apache PDFBox** — Powering native in-process vector PDF album page compilation
- **AlbumEasy** (Bundu Technology Ltd.) — External interchange format support
- **Colnect** — Providing the massive, community-driven collectibles database that users can import.

---

*Thank you for using Omnix.*
