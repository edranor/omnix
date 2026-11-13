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
4. **Publishing Friction:** Manually recreating catalog items before listing physical inventory items for sale on Omnix Storefront.

### The EZEntry Mission
**EZEntry** is a streamlined, rapid intake module that makes cataloging and listing collectibles as simple and bulletproof as possible. It enforces a strict **"Hierarchy of Truth"** so that every physical inventory item (`inventory_item`) is linked to an authoritative catalog reference entry (`reference_item`) before being published to Omnix Storefront via the single **`DIRECT`** channel.

Crucially, EZEntry recognizes a fundamental reality of human data entry: **where free-text fields exist, users will inevitably enter unstructured shorthand or garbage.** Rather than fighting the user with aggressive blocking error dialogs, EZEntry pairs every input with a **live, reactive Storefront Gallery Card preview ("showing the effects of their folly")**. As fields are populated, the user watches their card render in real time—instantly seeing how unstructured shorthand degrades their listing, while clean structured data snaps into prestigious, authoritative card typography.

```mermaid
flowchart TD
    Start["User starts EZEntry (e.g. 'eliz 2 1979 20p')"] --> SearchLocal["Stage 1: Tokenized Local Search (IntakeQueryTokenizer + Catalog Query)"]
    SearchLocal -->|Found| LinkCatalog["Link to Existing Reference Item"]
    SearchLocal -->|Not Found| SearchPlugin["Stage 2: External / Offline Reference Resolver (British Concordance / Numista Ktor Client)"]

    SearchPlugin -->|Found| ImportPlugin["Import Standardized Metadata (Catalog #, Metal, Weight, Denom, Year Context)"]
    SearchPlugin -->|Not Found| ManualEntry["Stage 3: Guided Sanitized Manual Entry (Kotlin IntakeSanitizer)"]

    ImportPlugin --> CreateRef["Auto-create Standard Reference Item in Omnix Catalog"]
    ManualEntry --> CreateRef

    LinkCatalog --> FastInventory["Stage 4: Quick Inventory Form (Asking Price, Category Condition, Sticky Location & Lot, Specimen Photos)"]
    CreateRef --> FastInventory

    FastInventory --> SaveChoice{"Save Action"}
    SaveChoice -->|Save| SaveLocal["Saved Locally (Inventory OWNED/FOR_SALE + Storefront DRAFT)"]
    SaveChoice -->|Save & Publish| PushStorefront["Pre-validate & Publish to Omnix Storefront (DIRECT Channel via POST /api/v1/listings)"]
```

---

## 2. Modular Architecture: Core Workflow + Pluggable Reference Resolvers

While the intake workflow is identical across all collectibles (Search $\rightarrow$ Resolve $\rightarrow$ Price/Grade/Photos $\rightarrow$ Publish), external catalog sources differ by category. EZEntry separates the **generic `commonMain` intake engine** from **pluggable Kotlin reference resolvers** and **pure-Kotlin category sanitizers**.

```mermaid
flowchart LR
    subgraph Core ["Omnix Core: Generic EZEntry Engine (commonMain Compose UI)"]
        Search["1. IntakeQueryTokenizer & Local Search"]
        ResolverDispatcher["2. Resolver Dispatcher"]
        InventoryForm["3. Fast Inventory Form"]
        Validator["4. Pure-Kotlin IntakeSanitizer & Image Hygiene Validator"]
        StorefrontSync["5. Direct Storefront Publisher (StorefrontPayloadBuilder + StorefrontApiClient)"]
    end

    subgraph Resolvers ["Pluggable Reference Resolvers (Kotlin Ktor / Offline Concordance)"]
        GBConcordance["BritishCoinConcordanceResolver<br/>(Offline Zero-Latency GB Coins)"]
        Numista["NumistaReferenceResolver<br/>(Ktor Client: api.numista.com/api/v3)"]
        Colnect["ColnectReferenceResolver<br/>(Contingent on Partner API Keys; CSV via ColnectQuickJsImporter)"]
        FutureApi["Future Specialized APIs<br/>(e.g. Discogs, Scryfall)"]
    end

    subgraph Sanitizers ["Pure-Kotlin Category Sanitizers (commonMain)"]
        CoinSanitizer["CoinIntakeSanitizer<br/>(Extends FaceValueFormatter & ReferenceItemsRepository.resolveSectionId)"]
        StampSanitizer["StampIntakeSanitizer<br/>(Perforations, Watermarks, Scott/SG #)"]
        GeneralSanitizer["GeneralIntakeSanitizer<br/>(General Hygiene Rules)"]
    end

    ResolverDispatcher -->|GB Coins Offline First| GBConcordance
    ResolverDispatcher -->|Category == Coins / Banknotes| Numista
    ResolverDispatcher -->|Category == Stamps / Cards| Colnect
    ResolverDispatcher -->|Other Categories| FutureApi

    Validator -->|Category == Coins| CoinSanitizer
    Validator -->|Category == Stamps| StampSanitizer
    Validator -->|Fallback| GeneralSanitizer
```

### Architectural Principles:
1. **Category-Agnostic Core (`commonMain` Compose Multiplatform):** The dialog UI, `StorefrontCardPreview`, specimen image acquisition, category-driven condition pickers, asking-price entry, and `DIRECT` Storefront publishing pipeline live in shared Compose Multiplatform (`shared/src/commonMain/kotlin/org/edranor/omnix/`).
2. **Pluggable Reference Resolvers (Kotlin Ktor & Offline Concordances):**
   - **`BritishCoinConcordanceResolver`:** Zero-latency offline British coin matcher ported to Kotlin from `tools/enrich_catalog.py` (`BRITISH_COIN_CONCORDANCE`), resolving Spink/KM numbers, composition, weight, and diameter instantaneously without network calls.
   - **`NumistaReferenceResolver`:** Native Kotlin Ktor HTTP client querying `https://api.numista.com/api/v3/types` and `/types/{id}` using a `numista_api_key` configured in `SettingsApisTab.kt`, mapping responses into `ReferenceItemModel`.
   - **`ColnectReferenceResolver`:** Contingent on Colnect partner REST API credentials (Omnix currently supports Colnect via offline CSV/QuickJS import in `ColnectQuickJsImporter`), alongside future category APIs such as Discogs or Scryfall.
3. **Pure-Kotlin Sanitizers in `commonMain`:**
   - External Python scripts (such as `tools/coin_sanitizer.py`, invoked on desktop via OS subprocess) cannot run per keystroke in Compose UI or on mobile targets (Android/iPad).
   - EZEntry defines a pure-Kotlin `IntakeSanitizer` contract (`CoinIntakeSanitizer`, `StampIntakeSanitizer`, `GeneralIntakeSanitizer`) running in-memory on every keystroke, building directly on Omnix's existing [`FaceValueFormatter.kt`](./shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/FaceValueFormatter.kt) (`GB_INSCRIPTIONS`, pre-decimal formatting, `parseFaceValueNum`) and [`ReferenceItemsRepository.kt`](./shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/data/ReferenceItemsRepository.kt) (`resolveSectionId`).

---

## 3. Detailed Step-by-Step Workflow

### Step 1: Rapid Tokenized Search (`Ctrl+E` / `Cmd+E`)
The user activates EZEntry via keyboard shortcut `Ctrl+E` / `Cmd+E` (currently unbound in [`NavigationKeyHandler.kt`](./shared/src/commonMain/kotlin/org/edranor/omnix/ui/navigation/NavigationKeyHandler.kt)) or top-level navigation button and types an informal search string, e.g.:
> `"eliz 2 1979 20p"` or `"morgan 1889 cc"` or `"victoria penny 1851"`

- **Why `DynamicQueryBuilder` Alone Is Insufficient:** Omnix's existing [`DynamicQueryBuilder.kt`](./shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/data/DynamicQueryBuilder.kt) is a SQL `WHERE` compiler whose bare `TextSearch` (`TEXT_SEARCH_COLUMNS`) only checks `title`, `issue_year`, `country_name`, and `catalog_code` (plus `set`, `Series`, and `theme`). It does not search `section_name` (monarch/ruler), `face_value`, `face_value_inscription`, `denomination_name`, or `additional_text`, and does no shorthand expansion. For sanitized non-commemorative coins where `title IS NULL`, a raw `TextSearch` for `"eliz 2 1979 20p"` returns **0 rows**.
- **Kotlin `IntakeQueryTokenizer`:**
  - Decomposes informal input into structured search hints before querying local SQLite:
    - Ruler / Section aliases: `"eliz 2"` $\rightarrow$ `Elizabeth II` (`section_name` / `details.Ruler`)
    - Country aliases: `"gb"` / `"uk"` $\rightarrow$ `Great Britain` (`country_name` / `country_code`)
    - Year: `1979` (`issue_year`)
    - Denomination / Face Value: `"20p"` $\rightarrow$ `face_value = "20p"` / `face_value_inscription = "Twenty Pence"` / `denomination_name`
  - Executes a ranked local catalog query across `section_name`, `face_value`, `face_value_inscription`, `denomination_name`, `additional_text`, `title`, `catalog_code`, `issue_year`, and `country_name`.
- Matches from the local Omnix catalog appear in a lightweight visual selection list showing thumbnail, `displayTitle`, `displayFaceValueInscription`, and `catalogCode`.

### Step 2: One-Click External & Offline Resolution
If the item is not present in the local catalog:
1. **Offline Concordance First (Coins):** `BritishCoinConcordanceResolver` checks the in-memory GB concordance immediately with zero network latency.
2. **External API Resolution:** A prominent action button appears: **"Find on Numista"** (dynamically titled based on the active category's registered `CollectibleReferenceResolver`).
   - The resolver queries the external API (e.g., `api.numista.com/api/v3/types`) using normalized search tokens.
   - Results display thumbnail previews, catalog numbers (`KM#`, `Spink`), country, composition, and mintage year ranges.
   - **Type-to-Issue Year Granularity:** External catalog APIs like Numista return multi-year coin *types* (e.g., `1954–1970 Half Crown`), whereas Omnix `reference_item` rows catalog specific dated issues (`issue_year = 1958`). When the user selects a type, `fetchReferenceDetails(externalId, yearContext, mintContext)` applies the parsed `issueYear` (or prompts a quick year/mint selector if unspecified) and resolves `section_id` via `ReferenceItemsRepository.resolveSectionId`.
   - **Copyright Tagging of Reference Thumbnails:** Any stock image downloaded from an external resolver into `images` and `reference_item_image` MUST be tagged `rights_status = 'THIRD_PARTY_RESTRICTED'` so it can never be published to the public Storefront.

### Step 3: Guided Sanitized Manual Entry (Fallback)
If neither the local catalog nor an external resolver provides a match, the user completes a streamlined 3-field reference creation form:
1. **Country:** Auto-complete dropdown restricted to canonical records in Omnix's seeded `country` table (preserving historical numismatic and philatelic issuers such as `Prussia`, `Straits Settlements`, `British West Africa`, and `German States`—not limited to modern ISO-3166 countries) with fuzzy alias matching (`Sloakia` $\rightarrow$ `Slovakia`, `Sanmarino` $\rightarrow$ `San Marino`).
2. **Face Value & Denomination (3-Field Canonical Split):** Auto-normalizing input backed by `CoinIntakeSanitizer` and `FaceValueFormatter`. Typing `20p` populates Omnix's canonical fields cleanly:
   - `face_value`: `"20p"`
   - `face_value_num`: `20.0`
   - `face_value_inscription`: `"Twenty Pence"`
   - `denomination_id`: matched `country_denomination` record
3. **Issue Year & Historical Calendars:** Gregorian year (`1000..9999`, matching the `CHECK (issue_year >= 1000 AND issue_year <= 9999)` constraint in [`Collectibles.sq`](./shared/src/commonMain/sqldelight/org/edranor/omnix/database/Collectibles.sq#L104)) with calendar conversion helpers (Buddhist Era BE, Islamic Hijri AH, Minguo YR). Undated (`ND`) or pre-1000 CE / BCE specimens store `issue_year = NULL` with descriptive era/date text in `issue_date` and `details`.
- **Optional Fields:** Commemorative/variety qualifier stored in `additional_text` (keeping `title = NULL` when redundant) and publisher catalog code (`reference_item_publisher_code`).
- **Null-Safe Natural-Key Deduplication:** When persisting or deduplicating a reference item via `getReferenceItemIdByNaturalKey`, `title` comparison MUST be `NULL`-safe (`COALESCE(lower(trim(ri.title)), '') = COALESCE(lower(trim(:title)), '')`) so sanitized items with `title IS NULL` do not bypass deduplication.

### Step 4: Fast Inventory Details
Once the `reference_item` is established, the user completes the physical copy (`inventory_item`) specifics:
1. **Asking Price & Currency:** Clean decimal input with currency selector (defaulting to seller's base currency, e.g., `GBP`), stored in `inventory_item_storefront.asking_price` and `currency` (and optionally mirrored to `inventory_item_financial.current_value`).
2. **Category-Driven Condition / Grade & Optional Certification:**
   - 1-click segmented chip picker populated dynamically from `condition_grade` filtered by active `category_id` (e.g., `Good`, `Fine`, `VF`, `EF`, `UNC`, `BU`, `Proof` for Coins; `MNH`, `MH`, `Used`, `CTO` for Stamps) with keyboard arrow navigation.
   - Optional collapsible **Certification** row (`PCGS` / `NGC` / `PMG`, cert number, cert grade) persisted to `inventory_item_certification`.
3. **Sticky Session Context (Location & Acquisition Lot):**
   - **Storage Location (Sticky, Optional):** Drawer / box / album identifier (`inventory_item_location_quantity`). Sticky across consecutive items in the session, but optional so rapid intake does not block if left unset.
   - **Acquisition Lot & Purchase Cost (Sticky, Optional):** Optional sticky `inventory_lot` selector (`lot_id`) plus optional `purchase_price` (`inventory_item_financial`) so sellers intaking a newly purchased dealer or auction lot preserve cost basis and realized P&L (`realized_gain_loss`).
4. **Specimen Photos (`inventory_item_image`):** Seller-captured physical photographs via multi-file drag-and-drop, clipboard paste, or Wi-Fi `/camera` bridge (see Section 5).

### Step 5: Save vs. Save & Publish (`DIRECT` Channel Only & Rapid-Fire Loop)
- **Action A: "Save" (`Ctrl+Enter` — Draft / Stockroom Only)**
  - Pre-validates data integrity via `IntakeSanitizer`.
  - Commits `reference_item` (if newly created) and `inventory_item` (`status = 'OWNED'` or `'FOR_SALE'`) to local SQLite, and upserts an `inventory_item_storefront` record with `target_channel = 'DIRECT'`, `listing_status = 'DRAFT'`, `asking_price`, `currency`, and a sequential `sku` via `generateSku` (e.g., `COIN-10001`).
- **Action B: "Save & Publish" (`Ctrl+Shift+Enter` — Stockroom to Omnix Storefront)**
  - Pre-validates data integrity, positive `asking_price`, and **Strict Specimen Image Hygiene** (requires at least one seller-owned `inventory_item_image` photo; blocks publishing if only `THIRD_PARTY_RESTRICTED` catalog images exist).
  - **Single Storefront Channel (`DIRECT` Only):** Always publishes with `target_channel = 'DIRECT'` (`StorefrontTargetChannel.DIRECT`)—with no channel picker and no country-to-channel routing logic.
  - Deduplicates and uploads missing specimen SHA-256 blobs (`POST /api/v1/images/check` $\rightarrow$ `POST /api/v1/images`), constructs a `ListingPayload` via `StorefrontPayloadBuilder`, and posts to `POST /api/v1/listings` (falling back automatically to `?mode=queue` / `StorefrontListingStatus.QUEUED` via `StorefrontApiClient`).
  - Sets `inventory_item.status = 'FOR_SALE'` and `inventory_item_storefront.listing_status = 'ACTIVE'` (or `'QUEUED'`) with `storefront_listing_id` and `showcase_url`.
- **Non-Blocking Batch Intake Loop:**
  - After **Save** or **Save & Publish**, EZEntry stays open for rapid-fire entry: item-specific fields and photos clear, sticky `Category`, `Location`, and `Lot` remain selected, cursor focus snaps back to the search input, and a non-blocking **"Last Added" footer strip** shows the assigned `SKU`, clickable `showcase_url`, and an expandable QR code.

---

## 4. Real-Time Storefront Card Preview: "Showing the Effects of Folly"

A core architectural tenet of EZEntry is acknowledging user behavior: **when given free-text fields, users will inevitably find a way to enter unstructured shorthand or garbage.** Rigid blocking dialogs create user resentment, whereas quiet backend data truncation leaves sellers surprised later when buyers view their store.

EZEntry solves this with **instant, self-correcting visual feedback**. Alongside the data entry form, a **live Storefront Gallery Card** renders in real time as the user types.

```text
+------------------------------------------+------------------------------+
| EZEntry Form                             | Live Storefront Card Preview |
+------------------------------------------+------------------------------+
| Quick Paste:   [ 1953 Eliz 2/- Brass   ] | +--------------------------+ |
|                                          | | [COINS]  [UNC]           | |
| Country:       [ Great Britain         ] | |                          | |
| Face Value:    [ 2/-                   ] | |     [Specimen Photo]     | |
| Inscription:   [ TWO SHILLINGS         ] | |                          | |
| Year:          [ 1953                  ] | | GREAT BRITAIN            | |
| Additional:    [ Brass 12-Sided        ] | | TWO SHILLINGS            | |
| Condition:     [ UNC                   ] | | 1953                     | |
| Asking Price:  [ 4.50            ] GBP | | [Brass 12-Sided]         | |
|                                          | | ------------------------ | |
|                                          | | £4.50                    | |
|                                          | +--------------------------+ |
+------------------------------------------+------------------------------+
```

### The Psychology of Visual Cause-and-Effect
1. **The Garbage Entry (Self-Correcting Friction):**
   - If the user types `GREEK TWO DRACMAI 1959 CIRC` into a generic `title` / `additional_text` field without populating structured fields:
     - **Line 1:** `GREECE`
     - **Line 2:** *(Blank / Missing Face Value Inscription)*
     - **Line 3:** `1959`
     - **Pill Bar:** An awkward, repetitive pill `[ GREEK TWO DRACMAI 1959 CIRC ]` is forced to the bottom of the card.
   - The user doesn't need an error dialog—their own eyes immediately tell them: *"That card looks unbalanced and sloppy."*
2. **The Clean Entry (Instant Aesthetic Reward):**
   - The moment `face_value` / `face_value_inscription` (`2 Drachmai`) is populated and `title` is nulled:
     - The card snaps into crisp, authoritative 3-line card typography:
       - **Line 1:** `GREECE`
       - **Line 2:** `2 DRACHMAI`
       - **Line 3:** `1959`
     - The redundant pill disappears completely.
     - The listing instantly looks like a professional museum auction lot.

### Interactive Preview Features in EZEntry:
- **Exact Storefront Typography:** Uses the design system tokens from Omnix Storefront (monospace/serif numismatic denominations, `h-5` pill sizing, price rule divider).
- **Live Sanitizer Assist ("Quick Parse"):** As the user types into the top quick-paste box (or pastes from an invoice), the in-memory Kotlin `IntakeSanitizer` + `FaceValueFormatter` runs on every keystroke, splitting tokens into Country, Face Value, Inscription, Year, and genuine `additional_text` notes, assembling the card in real time across Desktop and Mobile.
- **Storefront Layout Preview Switcher:** A segmented toggle above the preview card lets the seller switch between Omnix Storefront views:
  - **Gallery Card:** Standard 3-line grid storefront card.
  - **List Row:** Compact horizontal Storefront list/table row.
- **Strict Specimen Image Hygiene in Preview:** `StorefrontCardPreview` displays only seller-attached `inventory_item_image` photos (or `OWNED` specimen images) and **never** falls back to `THIRD_PARTY_RESTRICTED` `reference_item_image` thumbnails. If no specimen photo is attached, a subtle dashed ghost placeholder (`[Drop Obverse Photo]`) nudges capture without misleading the seller.
- **Ghost Outlines for Missing Essentials:** If vital listing elements are missing (e.g. `face_value_inscription` or `asking_price`), subtle dashed placeholder lines appear (`[Select Face Value]`, `[Set Asking Price]`), nudging completion without blocking progress.

---

## 5. Hardware & Media Intake Support

High-velocity sellers cannot afford to fiddle with file dialogs for every coin. EZEntry supports three primary cross-platform / zero-JNI image intake pipelines, plus an optional deferred desktop hardware extension:

```mermaid
flowchart TD
    subgraph Intake ["Image Intake Channels"]
        Disk["1. Multi-File Dropzone & Picker<br/>(Simultaneous Obverse + Reverse Drop >= 1600px)"]
        Clipboard["2. System Clipboard<br/>(Ctrl+V / Cmd+V from Snipping Tool)"]
        CameraBridge["3. Wi-Fi Phone Camera Bridge<br/>(Existing JvmEmbeddedApiServer /camera -> inventory_item_image)"]
        Hardware["4. Optional Desktop Hardware (Phase 4 Deferred)<br/>(Scanner SANE/TWAIN or USB Microscope)"]
    end

    subgraph Processing ["Fast In-Dialog Image Pre-Processing"]
        AutoCrop["1:1 Square / Circular Auto-Crop"]
        Rotate["90° Quick Rotation Buttons"]
        Order["Obverse (PRIMARY_OBVERSE) / Reverse (REVERSE) Ordering"]
    end

    Disk --> Processing
    Clipboard --> Processing
    CameraBridge --> Processing
    Hardware --> Processing
    Processing --> Attach["SHA-256 Deduplicate & Attach to inventory_item_image (OWNED)"]
```

1. **Multi-File Drag-and-Drop & File Picker:**
   - Upgrade Omnix's existing desktop [`ExternalImageDrop.kt`](./shared/src/jvmMain/kotlin/org/edranor/omnix/feature/catalog/ui/ExternalImageDrop.kt) (which currently processes only `files.first()` and caps images at `800px`) to accept **multiple dropped files simultaneously** (auto-assigning `PRIMARY_OBVERSE` and `REVERSE`) and preserve **≥1600–2000px** resolution for zoomable Storefront specimen viewing.
2. **System Clipboard Pasting (`Ctrl+V` / `Cmd+V`):**
   - Platform `expect`/`actual` clipboard image reader (`DataFlavor.imageFlavor` on JVM) allowing sellers using screen capture tools (`Win+Shift+S`, `macOS Cmd+Shift+4`, Linux screenshot tools) to paste directly into EZEntry without saving temporary files.
3. **Local Wi-Fi Phone Camera Bridge (`/camera`):**
   - Reuse Omnix's existing embedded HTTP server ([`JvmEmbeddedApiServer.kt`](./shared/src/jvmMain/kotlin/org/edranor/omnix/feature/api/JvmEmbeddedApiServer.kt) `/camera` and `/api/upload-photo`) with an EZEntry target mode so mobile phone captures stream directly into EZEntry's `inventory_item_image` buffer instead of `reference_item_image`.
4. **Desktop Scanner & USB Microscope Integration (Deferred Phase 4):**
   - Flatbed scanners (SANE/TWAIN/WIA) and USB coin microscopes (OpenCV/V4L2) are isolated in an optional desktop-only module so `commonMain` remains free of native JNI dependencies.
5. **1-Click Pre-Processing:**
   - Quick 90° clockwise/counter-clockwise rotation buttons, Obverse/Reverse swap, and 1:1 square framing for uniform Storefront card presentation.

---

## 6. Built-in Data Quality Guardrails

EZEntry locks in data cleanliness by enforcing the following rules prior to saving:

| Rule | Implementation | Prevented Issue |
| :--- | :--- | :--- |
| **Live WYSIWYG Card Feedback** | Reactive `StorefrontCardPreview` rendered alongside the form. | Shows the user the "effects of folly" instantly, motivating clean structured entry without blocking modal errors. |
| **Strict Country Resolution** | Dropdown mapped to canonical `country` table (including historical issuers) with fuzzy alias matcher. | Prevents typos like `SLOAKIA`, `SANMARINO`, `Unkown Country` while preserving `Prussia`, `Straits Settlements`, etc. |
| **Standardized 3-Field Denominations** | Pure-Kotlin `IntakeSanitizer` + `FaceValueFormatter` populating `face_value`, `face_value_num`, `face_value_inscription`, and `denomination_id`. | Prevents irregular notations (`1/4dol`, `50c`, `pence20`, `dracmai`) and aligns with `ReferenceItemModel` display logic. |
| **Redundant Title Nulling + Null-Safe Deduplication** | `CoinIntakeSanitizer` sets `title = NULL` when redundant; `getReferenceItemIdByNaturalKey` uses `COALESCE`-safe matching. | Eliminates redundant Storefront headers (`UNITED STATES 1 CENT 1943D`) without creating duplicate catalog rows. |
| **Additional Text Validity Judge** | Residual word analysis strips country demonyms, denomination words, and dates from `additional_text`. | Prevents repeating full coin headers inside commemorative pills (`GREEK TWO DRACMAI 1959`). |
| **Dual Calendar & Era Verification** | Star dates (`1975 (*78)`), BE dates (`2520`), AH dates (`1397`), plus `issue_year = NULL` fallback for `ND` / pre-1000 CE items. | Respects the `issue_year` `1000..9999` SQL `CHECK` constraint while preserving historical markings in `issue_date` / `details`. |
| **Strict Image Copyright Guardrail** | External resolver images marked `THIRD_PARTY_RESTRICTED`; publish requires seller-owned (`OWNED`) `inventory_item_image` photos. | Guarantees third-party catalog stock images never leak onto public Storefront listings. |
| **Price & SKU Sanity Check** | Positive decimal `asking_price` in `inventory_item_storefront` + unique sequential SKU via `generateSku`. | Eliminates zero-price typos and guarantees unique commercial identifiers (`COIN-10001`). |

---

## 7. Implementation Roadmap

### Phase 1: Core EZEntry Dialog, Pure-Kotlin Sanitizer & Local Search
- Implement `IntakeQueryTokenizer` and pure-Kotlin `IntakeSanitizer` (`CoinIntakeSanitizer` extending `FaceValueFormatter` + `ReferenceItemsRepository.resolveSectionId`) in `commonMain` with full unit tests.
- Update `getReferenceItemIdByNaturalKey` in [`Collectibles.sq`](./shared/src/commonMain/sqldelight/org/edranor/omnix/database/Collectibles.sq#L1275-L1297) for `NULL`-safe `title` matching.
- Build `EZEntryDialog.kt` and `StorefrontCardPreview.kt` in `shared/src/commonMain/kotlin/org/edranor/omnix/feature/inventory/ui/` and bind `Ctrl+E` / `Cmd+E` in [`NavigationKeyHandler.kt`](./shared/src/commonMain/kotlin/org/edranor/omnix/ui/navigation/NavigationKeyHandler.kt) and [`App.kt`](./shared/src/commonMain/kotlin/org/edranor/omnix/App.kt).
- Implement category-driven `condition_grade` chips, optional certification row, sticky `Location` & `Lot` selectors, clipboard paste (`Ctrl+V`), upgraded multi-file high-resolution [`ExternalImageDrop.kt`](./shared/src/jvmMain/kotlin/org/edranor/omnix/feature/catalog/ui/ExternalImageDrop.kt), and `/camera` Wi-Fi bridge routing to `inventory_item_image`.

### Phase 2: Pluggable Reference Resolver Contract & Numista Integration
- Define the `CollectibleReferenceResolver` contract in Kotlin:
  ```kotlin
  interface CollectibleReferenceResolver {
      val supportedCategory: String
      suspend fun searchExternal(query: String): List<ExternalReferenceSummary>
      suspend fun fetchReferenceDetails(
          externalId: String,
          yearContext: Int? = null,
          mintContext: String? = null,
      ): ReferenceItemModel
  }
  ```
- Port `BRITISH_COIN_CONCORDANCE` to Kotlin as `BritishCoinConcordanceResolver` (zero-latency offline GB matching).
- Implement Ktor-based `NumistaReferenceResolver` (marking any downloaded reference images `THIRD_PARTY_RESTRICTED`), add Numista API key configuration to [`SettingsApisTab.kt`](./shared/src/commonMain/kotlin/org/edranor/omnix/feature/settings/ui/tabs/SettingsApisTab.kt), and wire **"Find on Numista"** into EZEntry search.

### Phase 3: Direct Storefront Publishing (`DIRECT` Channel) & Rapid-Fire Loop
- Implement **Save** (`InventoryStatus.OWNED` / `FOR_SALE` + `StorefrontListingStatus.DRAFT`) and **Save & Publish** (`InventoryStatus.FOR_SALE` + `StorefrontListingStatus.ACTIVE` / `QUEUED`, always `target_channel = 'DIRECT'`) via [`StorefrontPayloadBuilder.kt`](./shared/src/commonMain/kotlin/org/edranor/omnix/feature/storefront/domain/StorefrontPayloadBuilder.kt), `generateSku`, and [`StorefrontApiClient.kt`](./shared/src/commonMain/kotlin/org/edranor/omnix/feature/storefront/data/StorefrontApiClient.kt) (`POST /api/v1/images/check`, `POST /api/v1/images`, `POST /api/v1/listings`).
- Enforce `THIRD_PARTY_RESTRICTED` image blocking prior to publishing so unowned reference images are never exported.
- Add `Ctrl+Enter` / `Ctrl+Shift+Enter` rapid-fire intake loop (retaining sticky `Category`, `Location`, and `Lot`, resetting item fields, and refocusing search) with a non-blocking **"Last Added" footer strip** showing SKU, clickable `showcase_url`, and QR code.

### Phase 4: Optional Desktop Hardware Capture (Deferred)
- Add optional desktop-only SANE/TWAIN flatbed scanner and OpenCV/V4L2 USB coin microscope capture adapters outside `commonMain`.
