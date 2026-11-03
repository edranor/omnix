# Omnix EZEntry: Bulletproof Collectibles Intake & Storefront Publishing

**Status:** Proposed Architectural Specification  
**Date:** November 2026  
**Document Location:** Project Root (`OMNIX_EZENTRY_PROPOSAL.md`)  
**Companion Documents:** [`OMNIX_COMMERCE_ARCHITECTURE_PROPOSAL.md`](./OMNIX_COMMERCE_ARCHITECTURE_PROPOSAL.md), [`OMNIX_STOREFRONT_INTEGRATION.md`](./OMNIX_STOREFRONT_INTEGRATION.md)

---

## 1. Executive Summary & Problem Statement

Omnix is designed with tremendous flexibility to accommodate complex numismatic, philatelic, and antique collections across dozens of countries, centuries, and currencies. However, **extreme data entry flexibility is a major liability during rapid inventory intake**. 

In historical catalog systems (such as legacy Drupal taxonomies), free-form user typing inevitably leads to:
1. **Catalog Drift:** Inconsistent country spellings (`Straights Settlement`, `Sanmarino`, `Sloakia`, `Unkown Country`).
2. **Denomination Collisions:** Redundant or fragmented units (`10 Haleru` vs `10 Halierov`, `50c` vs `50 Cents` vs `1/2 Dollar`).
3. **Redundant Titles:** Repeating the country, denomination, and year in the item title (`UNITED STATES 1 CENT 1943D`), creating search noise and cluttering storefront displays.
4. **Publishing Friction:** Manually recreating catalog items before listing physical inventory items for sale in Omnix Storefronts.

### The EZEntry Mission
**EZEntry** is a streamlined, rapid intake module that makes cataloging and listing collectibles as simple and bulletproof as possible. It enforces a strict **"Hierarchy of Truth"** so that every physical inventory item is linked to an authoritative reference entry before being published to commercial sales channels:

```mermaid
flowchart TD
    Start["User starts EZEntry (e.g. 'eliz 2 1979 20p')"] --> SearchLocal["Stage 1: Search Omnix Local Catalog"]
    SearchLocal -->|Found| LinkCatalog["Link to Existing Reference Item"]
    SearchLocal -->|Not Found| SearchPlugin["Stage 2: External Reference Resolver (e.g. Numista Plugin)"]
    
    SearchPlugin -->|Found| ImportPlugin["Import Standardized Metadata (KM#, Metal, Weight, Denom, Year)"]
    SearchPlugin -->|Not Found| ManualEntry["Stage 3: Guided Sanitized Manual Entry (Sanitizer Pre-validation)"]
    
    ImportPlugin --> CreateRef["Auto-create Standard Reference Item in Omnix Catalog"]
    ManualEntry --> CreateRef
    
    LinkCatalog --> FastInventory["Stage 4: Quick Inventory Form (Selling Price, Condition, Location, Photos)"]
    CreateRef --> FastInventory
    
    FastInventory --> SaveChoice{"Save Action"}
    SaveChoice -->|Save| SaveLocal["Saved to Inventory (Draft / Unlisted)"]
    SaveChoice -->|Save & Publish| PushStorefront["Pre-validate & Dispatch to Storefront Channel (Default by Country)"]
```

---

## 2. Modular Architecture: Core Workflow + Pluggable Reference Resolvers

While the intake workflow is identical across all collectibles (Search $\rightarrow$ Resolve $\rightarrow$ Price/Grade/Photos $\rightarrow$ Publish), external catalog sources differ by category. EZEntry separates the **generic intake engine** from **category-specific reference plugins**.

```mermaid
flowchart LR
    subgraph Core ["Omnix Core: Generic EZEntry Engine (Compose UI)"]
        Search["1. Tokenized Local Search"]
        ResolverDispatcher["2. Resolver Dispatcher"]
        InventoryForm["3. Fast Inventory Form"]
        Validator["4. Pre-Publish Validation"]
        StorefrontSync["5. Storefront Push"]
    end

    subgraph Plugins ["Category-Specific External Plugins"]
        Numista["Numista Plugin<br/>(Coins & Banknotes)"]
        Colnect["Colnect Plugin<br/>(Stamps, Cards, Comics)"]
        FutureApi["Future Specialized APIs<br/>(e.g. Discogs, Scryfall)"]
    end

    subgraph Sanitizers ["Category-Specific Sanitizers"]
        CoinSanitizer["CoinSanitizer<br/>(Pre-decimal, Star dates, BE/AH years)"]
        StampSanitizer["StampSanitizer<br/>(Perforations, Watermarks, Scott/SG #)"]
        GeneralSanitizer["General Hygiene Sanitizer"]
    end

    ResolverDispatcher -->|Category == Coins| Numista
    ResolverDispatcher -->|Category == Stamps| Colnect
    ResolverDispatcher -->|Other Categories| FutureApi

    Validator -->|Category == Coins| CoinSanitizer
    Validator -->|Category == Stamps| StampSanitizer
    Validator -->|Fallback| GeneralSanitizer
```

### Architectural Principles:
1. **Category Agnostic Core:** The user interface (dialog/screen), image acquisition tools, condition pickers, price entries, and storefront publishing channels are implemented in shared Compose Multiplatform.
2. **Pluggable Resolvers:** Category plugins handle external API calls and map raw external responses into Omnix’s canonical `ReferenceItemModel`.
3. **Pluggable Validators:** Intake data passes through category sanitizers (e.g. `CoinSanitizer.py`) before entering the database, guaranteeing zero schema or data degradation.

---

## 3. Detailed Step-by-Step Workflow

### Step 1: Rapid Tokenized Search
The user activates EZEntry (keyboard shortcut `Ctrl+E` / `Cmd+E` or top-level navigation button) and types an informal search string, e.g.:
> `"eliz 2 1979 20p"` or `"morgan 1889 cc"` or `"victoria penny 1851"`

- The search engine decomposes the string into structured tokens using `DynamicQueryBuilder`:
  - Ruler / Series: `Elizabeth II`
  - Year: `1979`
  - Denomination: `20p` / `Twenty Pence`
- Matches from the local Omnix catalog are presented in a lightweight visual selection list showing thumbnail, canonical title, denomination, and KM/reference code.

### Step 2: One-Click External Resolution (e.g. Numista Plugin)
If the coin is not present in the local database:
- An prominent action button appears: **"Find on Numista"** (dynamically titled based on active category, e.g. "Find on Colnect" for stamps).
- The plugin queries the external API (e.g. `api.numista.com`) using the parsed search tokens.
- Results display thumbnail previews, KM/catalog numbers, country, composition, and mintage years.
- When the user selects a result:
  - Omnix automatically creates the standard catalog reference entry with full metadata (composition, weight, diameter, ruler, mintage).
  - The workflow proceeds directly to inventory intake with zero manual typing.

### Step 3: Guided Sanitized Manual Entry (Fallback)
If neither the local catalog nor the external plugin provides a match:
- The user is presented with a streamlined 3-field reference creation form:
  1. **Country:** Auto-complete dropdown restricted to canonical ISO countries (preventing typos like `Sloakia` or `Unkown Country`).
  2. **Face Value / Denomination:** Auto-normalizing input running against `CoinSanitizer` (e.g. typing `20p` converts to canonical `Twenty Pence` / `50c` to `50 Cents` / `1/4 dol` to `1/4 Dollar`).
  3. **Issue Year:** Gregorian year or calendar conversion helper (Buddhist Era BE, Islamic Hijri AH, Minguo YR).
- Optional fields: Title Qualifier (e.g. commemorative theme) and Reference Number.

### Step 4: Fast Inventory Details
Once the reference item is established, the user completes the physical inventory specifics:
1. **Selling Price:** Clean decimal input with currency symbol.
2. **Condition / Grade:** 1-click segmented chip picker (`Good`, `Fine`, `VF`, `EF`, `UNC`, `BU`, `Proof`) with keyboard arrow navigation.
3. **Storage Location (Sticky):** Drawer / box / album identifier (e.g. `Box 4B`). Sticky setting keeps this value for subsequent coins in the same session.
4. **Photos / Images:** Multiple acquisition options (see Section 4).

### Step 5: Save vs. Save & Publish
- **Action A: "Save" (Draft / Stockroom Only)**
  - Pre-validates data integrity via `CoinSanitizer`.
  - Commits reference and inventory items to local SQLite database under status `OWNED` / `FOR_SALE` (unlisted).
- **Action B: "Save & Publish" (Stockroom to Shop Floor)**
  - Pre-validates data integrity.
  - Resolves default Storefront Channel based on country:
    - `Great Britain` / `Jersey` / `Guernsey` $\rightarrow$ British Sterling Channel
    - `United States` $\rightarrow$ US Dollar Channel
    - World countries $\rightarrow$ Default World Showcase Channel
  - Pushes payload to Omnix Storefront API (`/api/storefront/publish`).
  - Sets inventory status to `PUBLISHED` with active storefront URL.

---

## 4. Hardware & Media Intake Support

High-velocity sellers cannot afford to fiddle with file dialogs for every coin. EZEntry supports three optimized image intake pipelines:

```mermaid
flowchart TD
    subgraph Intake ["Image Intake Channels"]
        Disk["1. File Dropzone (Drag-and-Drop / File Picker)"]
        Clipboard["2. System Clipboard (Ctrl+V / Cmd+V from Snipping Tool)"]
        Hardware["3. Direct Hardware (Scanner TWAIN/SANE or USB Microscope Camera)"]
    end

    subgraph Processing ["Fast In-Dialog Image Pre-Processing"]
        AutoCrop["Circular / Square Auto-Crop"]
        Rotate["90° Quick Rotation Buttons"]
        Order["Obverse / Reverse Re-ordering"]
    end

    Disk --> Processing
    Clipboard --> Processing
    Hardware --> Processing
    Processing --> Attach["Attach to Inventory Record"]
```

1. **System Clipboard Pasting (Ctrl+V):**
   - Sellers using screen capture tools (or Windows Snipping Tool `Win+Shift+S`) can paste images directly into the EZEntry dialog without saving files to disk first.
2. **Scanner & Camera Integration:**
   - Desktop flatbed scanners (Epson / Canon) via desktop system CLI/bridge (SANE on Linux, TWAIN/WIA on Windows).
   - Live USB coin microscopes / overhead webcams via OpenCV/V4L2 for instant shutter capture of slabs and flips.
3. **1-Click Pre-Processing:**
   - Quick 90° clockwise/counter-clockwise rotation buttons.
   - 1:1 aspect ratio square framing to ensure uniform presentation on Storefront cards.

---

## 5. Built-in Data Quality Guardrails

EZEntry locks in data cleanliness by enforcing the following rules prior to saving:

| Rule | Implementation | Prevented Issue |
| :--- | :--- | :--- |
| **Strict Country Resolution** | Dropdown mapped to canonical names with fuzzy alias matcher. | Prevents typos like `SLOAKIA`, `SANMARINO`, `Unkown Country`. |
| **Standardized Denominations** | Input validated by `_extract_world_denomination`. | Prevents irregular notations (`1/4dol`, `50c`, `pence20`). |
| **Redundant Title Nulling** | `clean_redundant_title` runs before database insert. | If the title only contains Country + Denom + Year, it is set to `null` to avoid redundant storefront noise. |
| **Dual Calendar Verification** | Star dates (`1975 (*78)`), BE dates (`2520`), AH dates (`1397`). | Ensures Gregorian search year is stored correctly while historical calendar markings are preserved in metadata. |
| **Price Sanity Check** | Positive decimal check with localized currency formatting. | Eliminates zero-price or formatted typo errors on storefront listings. |

---

## 6. Implementation Roadmap

### Phase 1: Core EZEntry Dialog & Local Catalog Linkage
- Build `EZEntryDialog.kt` in `shared/src/commonMain/kotlin/org/edranor/omnix/feature/inventory/ui/`.
- Wire fast search against `DynamicQueryBuilder`.
- Implement inventory details input (Price, Grade chips, Sticky location).
- Implement clipboard paste (Ctrl+V) and drag-and-drop image dropzone.

### Phase 2: Category Resolver Plugin Contract
- Define `CollectibleReferenceResolver` interface:
  ```kotlin
  interface CollectibleReferenceResolver {
      val supportedCategory: String
      suspend fun searchExternal(query: String): List<ExternalReferenceSummary>
      suspend fun fetchReferenceDetails(externalId: String): ReferenceItemModel
  }
  ```
- Implement `NumistaReferenceResolver` using the existing Numista integration script.
- Wire "Find on Numista" fallback button in the search UI.

### Phase 3: Storefront Channel Auto-Dispatch
- Add country-to-channel mapping configuration in Storefront settings.
- Implement "Save & Publish" button executing atomic local save + background storefront dispatch.
- Show instant published URL link and QR code upon successful intake.
