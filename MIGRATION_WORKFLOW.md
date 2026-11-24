# Omnix Drupal Migration Workflow

End-to-end workflow for extracting legacy catalog, inventory, customer, and order data from the Drupal 7 / Ubercart site (`coins_app`), sanitizing it into strict `omnix_common_v1` feeds, and importing it into Omnix Desktop, Omnix BackOffice, and optional catalog enrichment.

## Overview

```
Drupal 7 + Ubercart (coins_app Docker)
  │
  ▼  Step 1: PHP Extraction (/home/robert/PhpstormProjects/coins/scripts/export_drupal_to_omnix.php)
Raw OCF JSONs (/home/robert/PhpstormProjects/coins/export/)
  ├── coins_{coins,banknotes,stamps,medals_tokens}.json
  ├── coinsonabudget_backoffice_orders.json
  └── archive/ (coins_orders.db, CSV reports, index.html)
  │
  ▼  Step 2: Pre-Import Sanitization (tools/clean_migration_json.py + tools/coin_sanitizer.py)
Clean Pre-Sanitized omnix_common_v1 Feeds (PII-free, scoped sections/sets, exact counts)
  │
  ├──► Step 3: Omnix Desktop Import (OcfQuickJsImporter -> OcfScript -> OmnixJsonImporter)
  │      └── Fail-fast validation + 1:1 SQLite catalog, inventory (active + SOLD), and SOLD storefront SKU links
  │
  ├──► Step 4: Omnix BackOffice Import (coinsonabudget_backoffice_orders.json)
  │      └── Customers, addresses & historical orders (linked by SKU to Omnix SOLD inventory_item_id)
  │
  └──► Step 5: Optional Post-Import Enrichment (tools/enrich_catalog.py)
         └── Spink / KM# codes, composition, weight, diameter & mintage
```

---

## Step 1 & Step 2: Extract and Sanitize (`tools/run_migration_pipeline.sh`)

Run the end-to-end migration and sanitization script from the repository root (`/home/robert/IdeaProjects/omnix`):

```bash
./tools/run_migration_pipeline.sh
```

`tools/run_migration_pipeline.sh` executes two stages automatically:

### 1. Drupal Extraction

If the `coins_app` Docker container is running, the script runs `php scripts/export_drupal_to_omnix.php` inside `coins_app` (if the container is not running, it skips extraction and sanitizes existing OCF files in `/home/robert/PhpstormProjects/coins/export/`).

Outputs written to `/home/robert/PhpstormProjects/coins/export/`:

- `coins_coins.json`
- `coins_banknotes.json`
- `coins_stamps.json`
- `coins_medals_tokens.json`
- `coinsonabudget_backoffice_orders.json` (historical customers and Ubercart orders)
- `archive/` (`coins_orders.db`, CSV accounting reports, and offline `index.html`)

### 2. Pre-Import OCF Sanitization

Each of the four category OCF files (`coins_coins.json`, `coins_banknotes.json`, `coins_stamps.json`, `coins_medals_tokens.json`) is cleaned atomically in-place (via temporary file + atomic `os.replace`) by `tools/clean_migration_json.py` and `tools/coin_sanitizer.py`:

- **Item normalization (`CoinSanitizer.sanitize_batch`):** Resolves real countries and removes legacy pseudo-countries (`COIN SETS / CASED ITEMS`, `BULK LOTS`, `BULK COLLECTIONS`), normalizes denominations, face values, inscriptions, and years, keeps `GB_MONARCH_SECTIONS` scoped to `Great Britain` in `Coins`, maps sets and bulk lots to `Coins`-only specialty sections (`Proof & Mint Sets`, `Bulk Lots & Accumulations`), and clears spurious monarch or specialty section assignments on non-GB or non-Coin items.
- **Zero-price guard:** Downgrades `FOR_SALE` items with missing or `<= 0` `sell_price` to `OWNED`.
- **Unconditional PII scrubbing (`scrub_item_pii`):** Removes buyer PII keys (`buyer_*`, `customer_*`, `email`, `phone`, `*_address`, `postcode`, `postal_code`, `zip`, `recipient`, `ip_address`) from top-level item objects, nested `inventory` objects, and `custom_attributes`, and sets `sold_to` to `null`.
- **Section, set, and condition integrity:**
  - Strips foreign-category `sections` and `sets`.
  - Materializes global (`applies_to_all_countries: true`, `country: null`, `section_type: "SPECIALTY"`) `Proof & Mint Sets` and `Bulk Lots & Accumulations` sections when referenced by items.
  - Materializes `SERIES` / `LOT` records into `sets[]` and prunes dangling `member_skus` not present in the cleaned item list.
  - Appends `"CIRC"` (`Circulated`) to `conditions[]` only when an item in the feed actually uses `"CIRC"`.
- **Envelope & header counts:** Rebuilds `countries[]` and writes exact `header` counts (`total_items`, `active_items`, `sold_items`, `countries_count`, `sections_count`, `sets_count`, `conditions_count`) under `"format": "omnix_common_v1"`.

### Single-File & Dry-Run CLI Usage

To sanitize or preview an individual OCF file outside the full Drupal export:

```bash
# Sanitize a single OCF file
python3 tools/clean_migration_json.py --input raw.json --output clean.json

# Validate and preview Native Omnix JSON transformation without writing to SQLite
# (includes SOLD inventory & storefront SKU links by default; pass --exclude-sold to omit them)
node tools/ocf_to_omnix.js --input clean.json --output native_preview.json
```

Or pass explicit file arguments to `tools/run_migration_pipeline.sh`:

```bash
./tools/run_migration_pipeline.sh <input.json> [output.json] [omnix_active.json] [backoffice_orders.json]
```

---

## Step 3: Import Catalog & Inventory into Omnix Desktop

1. **Start from a clean database** in Omnix Desktop (create or select a fresh `.db` file so stale un-sanitized sections or sets from earlier imports do not persist).
2. Open **Menu (☰) -> Database -> Import Data...** (`SelectFileDialog.kt` -> `ImportOrchestrator.kt`). *(Note: **Settings -> Importers** manages Custom JavaScript Import Scripts, whereas JSON/OCF and Colnect CSV files are imported via **Database -> Import Data...**.)*
3. Select the 4 sanitized category feeds from `/home/robert/PhpstormProjects/coins/export/`:
   - `coins_coins.json`
   - `coins_banknotes.json`
   - `coins_stamps.json`
   - `coins_medals_tokens.json`
   > **Note:** Do not import `coinsonabudget_backoffice_orders.json` in Omnix Desktop catalog mode; the OCF validator rejects commerce-only archives with no `items` array.
4. **Choose whether to enable "Include sold inventory items":**
   - **Checked (Default & Recommended):** Creates `SOLD` `inventory_item` records (with `sold_price`, `sold_date`, and `purchase_price` / `acquisition_date` when present, buyer PII stripped, and non-PII `Order #<id>` kept in `dispositionNotes`) plus matching `inventory_item_storefront` rows (`sku`, `storefront_listing_id` from Drupal NID / OCF `listingId`, `listing_status = 'SOLD'`, `asking_price`) so Omnix BackOffice order imports link directly by SKU.
   - **Unchecked:** Imports all items (active + sold) into the reference catalog (`reference_item`), while creating physical `inventory_item` records only for active stock (`FOR_SALE`, `OWNED`, etc.).
5. **Strict validation & 1:1 ingestion pipeline:**
   - **Format detection (`OcfQuickJsImporter.isOcfFormat`, `SelectFileDialog.detectOcfFileFast`):** Requires explicit `"format"` (`"omnix_common_v1"` or `"omnix_catalog_v1"`) and rejects native Omnix archives containing `dbSchemaVersion`.
   - **Fail-fast OCF validation (`OcfScript.kt` / `tools/ocf_to_omnix.js`):** Validates header counts, unique trimmed item IDs (`sku`, `source_ref`, `drupal_nid`, `id`, plus `catalog_codes` exception for `src_colnect`), item identifiability, absence of pseudo-countries, valid integer years (`1000..9999`), valid ISO dates (`YYYY-MM-DD`), valid inventory statuses, non-negative prices, `quantity >= 1`, matching categories on `sections`/`sets`, declared section/set references, and valid `member_skus`. Any validation error aborts that file before writing any rows to SQLite and surfaces the error list in `ImportResult.errors`.
   - **1:1 database import (`OmnixJsonImporter.kt`):**
     - Resolves default catalog publishers from `default_catalogs` first (e.g., `SPINK` for Great Britain Coins, `KM` for world Coins, `P` for Banknotes, `SG`/`Sn` for Stamps), without forcing default publishers onto unrecognized categories such as `Medals & Tokens`.
     - Saves `Great Britain` monarch `TEMPORAL` sections with country scope and specialty sections (`Proof & Mint Sets`, `Bulk Lots & Accumulations`) with `All Countries` (`countryId = null`) scope, deduplicated per category.
     - Synchronizes declared category `conditions` without auto-injecting undeclared grades.
     - Preserves titles, `additionalText`/notes, and inventory storage locations verbatim. `FOR_SALE` items missing required sale fields or images (when the archive uses images) are held in `FOR_SALE_INVALID` for manual review rather than discarded.
     - Rejects unrecognized `InventoryStatus` values instead of defaulting to `OWNED`, and logs section/set category or membership errors.

*(For ad-hoc post-import cleanup of individual items inside Omnix Desktop, the matching Python sanitizer is also bundled at `shared/src/commonMain/composeResources/files/plugins/coin_sanitizer.py`.)*

---

## Step 4: Import Customers & Orders into Omnix BackOffice

1. Open **Omnix BackOffice -> Settings -> External & Legacy Data Import (OCF)**.
2. Select `/home/robert/PhpstormProjects/coins/export/coinsonabudget_backoffice_orders.json`.
3. Import customer profiles, addresses, and historical orders into BackOffice separately from the Omnix Desktop catalog database. When the 4 category feeds have been imported into Omnix Desktop with **"Include sold inventory items"** enabled, BackOffice matches each order line item case-insensitively by SKU against `inventory_item_storefront` and links it directly to the corresponding Omnix `SOLD` `inventory_item_id`.

---

## Step 5: Optional Post-Import Catalog Enrichment

Enrich imported reference coins with Spink / KM# catalog references, metal composition, weight, diameter, edge, and mintage using `tools/enrich_catalog.py`:

```bash
# Fast offline concordance pass (no external API calls)
python3 tools/enrich_catalog.py --db ~/Documents/Omnix/Data/Databases/coins.db --offline-only
```

Omit `--offline-only` (or add `--dry-run` first) to query and cache remote catalog metadata politely with rate limiting and backoff.
