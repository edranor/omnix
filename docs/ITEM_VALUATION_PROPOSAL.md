# Omnix Collector-Assisted Valuation Workbench Proposal

**Status:** Draft Proposal (Merged & Revised)  
**Date:** November 2026  
**Document Location:** `docs/ITEM_VALUATION_PROPOSAL.md`  
*(Supersedes and merges the earlier `ITEM_VALUATION_PROPOSAL.md` and `VALUATION_SERVICE_PROPOSAL.md` drafts.)*

---

## 1. Executive Summary & Design Philosophy

The general consensus among serious collectors is that **automated valuation in existing collectibles apps does not work well**. Black-box price estimates fail for predictable, structural reasons:

1. **Non-linear condition & state pricing:** Collectible values follow steep exponential curves rather than linear ranges, depend on discrete states (`Used`, `MH`, `MNH`, `On Cover`, `Raw` vs. `PCGS/NGC Slabbed`), and frequently invert (`Used > Mint` for many classic or postal issues).
2. **Common-item inflation:** Scraping individual eBay sales applies a ~$0.99 minimum listing floor to common items worth $0.01 in bulk—turning a $50 album of 5,000 common stamps into a fictional $10,000 portfolio.
3. **Variety & misattribution noise:** Marketplace titles routinely omit or misidentify watermarks, perforations, dies, and mintmarks. Statistical filtering (like IQR) across unstratified listings discards genuine high-grade sales as "outliers."
4. **Scraping fragility & licensing limits:** Copyrighted catalogs (Scott, Stanley Gibbons, Michel, Yvert) do not offer free price feeds, and maintaining Playwright/proxy scrapers against anti-bot-protected marketplaces is expensive, brittle, and legally risky.
5. **Trust deficit:** Collectors will not trust a bare number (`£80.00`) when they cannot audit *how* it was derived or exclude bad comparisons.

### Core Thesis
> **Omnix should provide tools that make value determination fast, transparent, and auditable for the collector—rather than pretending to determine the value automatically (and probably incorrectly).**

Instead of a heavy scraping backend and linear interpolation, Omnix implements an **offline-first Valuation Workbench** backed by:
- **1-click "Smart Comps" research launchers** (zero scraping),
- an auditable **Comparable Sales ("Comps") Notebook**,
- **objective value floors** where math is 100% factual (precious-metal melt value, face value, cost basis),
- **state-based catalog baselines** with user-controlled **realization % and bulk-floor rules**,
- **valuation provenance, history, and 80/20 triage tools**, and
- **optional, lightweight official feeds** (spot metals, forex, Numista v3 API, and optionally future opt-in anonymized community comps).

```mermaid
flowchart TD
    subgraph External["External Research & Lightweight Feeds"]
        Sites["Live Marketplaces (Browser Deep Links)<br/>eBay Sold • HipStamp • Delcampe • CoinArchives • Heritage"]
        Feeds["Official Lightweight APIs (Optional)<br/>Spot Metals • Forex • Numista v3"]
        Imports["User-Supplied Baselines<br/>CSV / OCF Price Sheets • Manual Catalog Entry"]
    end

    subgraph Workbench["Omnix Valuation Workbench (Offline-First Client)"]
        Launcher["Smart Comps Launcher<br/>(Pre-filtered Query & Negative Keywords)"]
        Comps["Comps Notebook<br/>(Observed Sales by State + Currency Normalization)"]
        Floors["Objective Floor Engine<br/>(Metal Melt Floor • Face Value • Cost Basis)"]
        Baselines["State-Based Catalog Baselines<br/>+ Realization % & Bulk-Floor Rules"]
        Resolver["Transparent Suggestion Resolver<br/>(Shows Evidence & Math — Collector Decides)"]
        Inv["Inventory Item Financial<br/>(current_value, basis, reviewed_at, lock, history)"]
    end

    Launcher -.->|"1-Click Research"| Sites
    Sites -.->|"Collector Logs Real Comps"| Comps
    Feeds --> Floors
    Feeds --> Baselines
    Imports --> Baselines

    Comps --> Resolver
    Floors --> Resolver
    Baselines --> Resolver
    Resolver -->|"Collector Confirms / Overrides"| Inv
```

---

## 2. Core Pillars of the Valuation Workbench

### 2.1 One-Click "Smart Comps" Launcher (Zero Scraping)
From any Reference Item or Inventory Item, Omnix provides a **Research Comps** button bar with configurable marketplace templates:
- **Stamps / Postal History:** eBay Sold Listings, HipStamp Sold/Active, Delcampe Closed/Active, StampWorld.
- **Coins / Banknotes / Medals:** eBay Sold Listings, CoinArchives, Heritage Auctions, Numista, PCGS/NGC Price Guide.

Omnix automatically builds clean search queries using the item's structured metadata:
- Country, year, denomination/face value, catalog number (`SG`, `Scott`, `Michel`, `KM`, `Pick`), and target state (`MNH`, `Used`, `PCGS`).
- Automatically appends **negative keywords** (e.g., `-lot -mixture -reprint -facsimile -replica -copy -album`) to strip noise before the page even loads.
- Templates are user-editable in **Settings > Valuation > Research Links**, allowing collectors to add regional auction houses or specialty dealers.

**Why this beats scraping:** Zero proxy costs, zero anti-bot breakage, zero ToS risk, and the collector sees actual photographs and realized prices in 2 seconds.

---

### 2.2 Comparable Sales ("Comps") Notebook
When the collector spots relevant realized sales, they can log them directly against the `reference_item` in a lightweight **Comps Notebook**:
- Fields: **Price**, **Shipping**, **Currency**, **Sale Date**, **Market State** (`Used`, `MH`, `MNH`, `On Cover`, `Raw Circulated`, `UNC`, `Graded`), **Grade / Cert** (optional, e.g., `VF`, `PCGS MS-64`), **Source**, **URL**, and **Notes**.
- Omnix automatically normalizes totals (`price + shipping`) into the user's base currency using the existing `ExchangeRateService`.
- Comps are grouped **by market state** (never mixing Used and MNH into one bucket) and display:
  - Sample count, median, low–high range, and most recent date.
  - Ability to **exclude** a stale/outlier comp without deleting it, or **pin** a gold-standard auction realization.
- One click applies a state's comp median (or a specific pinned comp) to an owned inventory item.

---

### 2.3 Objective Value Floors (Automate Only What Is Factual)
Omnix calculates deterministic floors that never hallucinate:
1. **Precious Metal Melt Floor (Coins / Medals / Bullion):**
   $$\text{Melt Value} = \text{Weight (g)} \times \text{Fineness} \times \frac{\text{Spot Price per Troy Oz}}{31.1034768}$$
   - Powered by a lightweight **Spot Metal Rate Service** (extending the existing `ExchangeRateService` + QuickJS parser pattern in **Settings > Financial**).
   - Flags any inventory item whose `current_value` has fallen below its current melt value.
2. **Face Value Floor:**
   - For valid mint postage or circulating legal tender, converts face value to base currency as an absolute floor.
3. **Cost Basis Reference:**
   - Displays the collector's own `purchase_price` (and date/source) directly beside the valuation input so they always have their real acquisition anchor in view.

---

### 2.4 State-Based Catalog Baselines & Transparent Realization Rules
Rather than a single `low..high` range with linear interpolation, Omnix models catalog baselines **by discrete market state**:
- Example states:
  - **Stamps:** `used`, `cto`, `mint_no_gum`, `mint_hinged`, `mint_unhinged`, `on_cover`
  - **Coins / Banknotes:** `g_vg`, `f_vf`, `xf_au`, `unc_raw`, `graded_ms_pf`
- Because each state holds its own baseline value, `Used > Mint` inversions work naturally and steep grade jumps are preserved accurately.

**Where baselines come from (no illegal scraping required):**
1. **User CSV / OCF Price-Sheet Import:** Import existing valuations from spreadsheets or migrations (StampManage, EZStamp, CoinManage, OpenNumismat, Numista exports) matching on catalog number + state.
2. **Numista v3 API (Coins/Banknotes):** Extends Omnix's existing Numista v3 integration (already used in EZEntry) to optionally populate grade-tiered estimates and metal weight/fineness.
3. **Fast Inline "Quick Pricing Grid":** For collectors with a physical or PDF catalog (Scott/SG/Michel) on their desk—tab rapidly through a country/year set to enter baselines for the 5–10% of items that carry real value.

**Transparent Realization & Bulk-Floor Rules:**
Collectors already think in terms of *"real market = X% of catalog"* and *"common stamps = bulk floor."* Omnix makes these rules explicit, editable, and scoped by category/country/era/state:
- Example Rule 1: `Stamps • Great Britain • 1840–1936 • Used` $\rightarrow$ `35% of SG Catalog`
- Example Rule 2: `Stamps • Worldwide • 1960–Present • Used (Catalog < £1.00)` $\rightarrow$ `£0.05 Bulk Floor` (eliminating $0.99 eBay inflation!)
- Example Rule 3: `Coins • Silver` $\rightarrow$ `max(Catalog × 60%, Melt Value)`

---

### 2.5 Valuation Provenance, Audit History & 80/20 Triage
Every owned specimen (`inventory_item_financial`) records **how** its value was determined and **when** it was last checked:
- **`valuation_basis`:** `MANUAL`, `COMPS_MEDIAN`, `CATALOG_RULE`, `MELT_FLOOR`, `FACE_VALUE`, `PURCHASE_PRICE`, `SET_PRORATA`, `BULK_FLOOR`.
- **`valuation_reviewed_at`:** ISO-8601 timestamp of last review.
- **`valuation_locked`:** Boolean flag preventing any batch rule recalculation from overwriting a collector's researched appraisal.
- **`inventory_valuation_history`:** Append-only log of value changes (date, old value, new value, basis, note) for tracking appreciation over time.

**80/20 Valuation Triage Queue (`Tools > Valuation Workbench`):**
Helps collectors spend time only where it moves the needle:
- **High-Priority Unvalued:** Owned items with `purchase_price > threshold` (or certified/graded) that have no valuation yet.
- **Below Melt Floor:** Silver/gold coins whose `current_value` is now below spot melt.
- **Stale Valuations:** High-value items not reviewed in > 12–24 months.
- **Bulk Floor Assignment:** Filter common low-value items and apply a bulk floor rule in one step.

---

### 2.6 Valuation Lenses (Portfolio & ODSL Reporting)
Different decisions require different numbers. Omnix's portfolio summaries and existing ODSL report templates (Insurance Valuation, Financial Performance, Executive KPI Dashboard) can compute or display three clear lenses:
1. **Market / Realized Estimate (Default):** The collector's `current_value` (derived from comps, rules, or manual appraisal).
2. **Replacement / Insurance Value:** Retail/catalog baseline (or `current_value` where manually appraised for insurance).
3. **Liquidation / Melt Floor:** Conservative floor (metal melt + high-liquidity items at realization discount, excluding common bulk filler).

Integrates cleanly with Omnix's existing `SetValuationEngine` and `LotValuationEngine` (pro-rata set/lot allocations become a recognized `valuation_basis`).

---

## 3. Database Schema Additions (SQLDelight — `1.0.0` Canonical Schema)

All valuation data lives locally in the workspace SQLite database (offline-first, strictly private). Consistent with `Collectibles.sq`, all entity primary and foreign keys use **`TEXT` UUID strings**, and currency codes align with `currency_rate(code)`.

New workbench tables live in a dedicated **`Valuation.sq`** file (mirroring `Storefront.sq`'s `CREATE TABLE IF NOT EXISTS` pattern) while keeping existing `reference_item_price_history` intact for `ReferenceItemPriceRepository` and `SetValuationEngine`. For existing local `1.0.0` databases (`PRAGMA user_version = 1`), `DatabaseMigrationManager.ensureValuationSchema(driver)` applies idempotent `CREATE TABLE IF NOT EXISTS`, `PRAGMA table_info` + `ALTER TABLE ADD COLUMN`, and `inventory_item_view` refresh checks at startup.

### 3.1 `reference_market_comp` (Comparable Sales Log)
| Column | Type | Description |
| :--- | :--- | :--- |
| `id` | `TEXT PK` | UUID string |
| `reference_item_id` | `TEXT FK` | Links to `reference_item(id) ON DELETE CASCADE` |
| `market_state` | `TEXT` | e.g., `used`, `mint_hinged`, `mint_unhinged`, `graded` |
| `grade_label` | `TEXT` | Optional grade/cert text (e.g., `VF`, `PCGS MS-64`) |
| `sale_price` | `REAL` | Realized item price |
| `shipping_cost` | `REAL` | Shipping cost (default `0.0`) |
| `currency_code` | `TEXT` | 3-letter ISO currency code aligned with `currency_rate(code)` |
| `sale_date` | `TEXT` | ISO-8601 date (`YYYY-MM-DD`) |
| `source_name` | `TEXT` | e.g., `eBay Sold`, `Heritage`, `HipStamp`, `Dealer` |
| `source_url` | `TEXT` | Optional link to listing/auction lot |
| `is_excluded` | `INTEGER` | `0` = included in stats, `1` = excluded outlier |
| `is_pinned` | `INTEGER` | `1` = highlighted reference comp |
| `notes` | `TEXT` | Optional collector note (e.g., *"4 margins, red MX"*) |
| `created_at` | `TEXT` | ISO-8601 timestamp |

### 3.2 `reference_catalog_baseline` (State-Based Catalog Values)
| Column | Type | Description |
| :--- | :--- | :--- |
| `id` | `TEXT PK` | UUID string |
| `reference_item_id` | `TEXT FK` | Links to `reference_item(id) ON DELETE CASCADE` |
| `market_state` | `TEXT` | Discrete state (`used`, `mint_hinged`, `mint_unhinged`, `unc`, etc.) |
| `catalog_value` | `REAL` | Catalog guide value |
| `currency_code` | `TEXT` | Currency of the catalog (e.g., `GBP`, `USD`, `EUR`) |
| `catalog_source` | `TEXT` | e.g., `SG 2026`, `Scott 2025`, `Numista`, `Custom CSV` |
| `updated_at` | `TEXT` | ISO-8601 timestamp |

*(Unique index on `(reference_item_id, market_state, catalog_source)`.)*

### 3.3 `valuation_rule` (Realization % & Bulk-Floor Rules)
| Column | Type | Description |
| :--- | :--- | :--- |
| `id` | `TEXT PK` | UUID string |
| `name` | `TEXT` | Human-readable rule name |
| `category_id` | `TEXT` | Optional scope filter (`category_schema.id`) |
| `country_id` | `TEXT` | Optional scope filter (`country.id`) |
| `year_from` / `year_to` | `INTEGER` | Optional era scope |
| `market_state` | `TEXT` | Optional state filter |
| `rule_type` | `TEXT` | `CATALOG_PERCENTAGE` or `BULK_FLOOR` |
| `multiplier` | `REAL` | e.g., `0.35` for 35% of catalog |
| `max_catalog_threshold`| `REAL` | Optional ceiling for bulk-floor rules (e.g., `< 1.00`) |
| `fixed_floor_value` | `REAL` | Fixed value for `BULK_FLOOR` rules |
| `currency_code` | `TEXT` | Currency of fixed floor / threshold |
| `priority` | `INTEGER` | Rule precedence when multiple rules match |
| `created_at` | `TEXT` | ISO-8601 timestamp |

### 3.4 Additions to `inventory_item_financial` & `inventory_item_valuation_history`
Add columns to existing `inventory_item_financial` (projected in `inventory_item_view` and preserved by `SyncMergeEngine`):
- `valuation_basis` (`TEXT NOT NULL DEFAULT 'MANUAL'`)
- `valuation_reviewed_at` (`TEXT`, nullable ISO-8601)
- `valuation_locked` (`INTEGER NOT NULL DEFAULT 0`)

Reuse and evolve the existing (previously unused) `inventory_item_valuation_history` table in `Collectibles.sq` as an append-only audit log (`id TEXT PK`, `inventory_item_id TEXT FK`, `valuation_date TEXT`, `valuation_date_num INTEGER`, `value REAL`, `currency TEXT`, `valuation_type TEXT`, `notes TEXT`, `created_at TEXT`), supporting all `valuation_basis` values without restrictive same-day uniqueness.

### 3.5 `metal_spot_rate` (Precious Metal Spot Cache)
- `metal_code TEXT PK` (`XAU`, `XAG`, `XPT`, `XPD`), `price_per_troy_oz REAL`, `currency_code TEXT`, `source_name TEXT`, `updated_at TEXT`.

---

## 4. Built-In Core vs. Pluggable Providers Architecture

Omnix uses a **Hybrid Built-In + Pluggable** architecture consistent with `ExchangeRateService` and QuickJS importers:

### Built-In (Core App — `1.0.0`)
- **Database schema, repositories, and provenance:** `Valuation.sq`, `inventory_item_financial` provenance columns, `inventory_item_valuation_history`, and `ValuationRepository`.
- **Deterministic domain engines:** `ResearchLinkBuilder`, `ValuationWorkbenchEngine`, `MeltValueCalculator`.
- **Core UI:** Valuation Workbench card in Reference Inspector, Assisted Value Picker / Lock / History in Inventory Financial Editor, Triage Queue, and Quick-Pricing Grid.
- **Why built-in:** `SetValuationEngine`, `LotValuationEngine`, ODSL reports, and iOS/Android Mobile Sync require first-class schema and offline-capable Kotlin logic.

### Pluggable (Templates, QuickJS Scripts, & External IPC Plugins — Added Incrementally)
- **Research Link Templates:** User-editable JSON/URL templates for marketplaces and regional auction houses.
- **QuickJS Feed & Importer Scripts:** Spot metal price parsers (mirroring `default_exchange_rate_parser.js`), CSV/OCF catalog baseline importers, and optional Numista v3 price fetchers.
- **External IPC Plugins:** Optional custom pricing models, API fetchers, or OCR catalog scanners feeding comps/baselines into `ValuationRepository` via Omnix's two-way JSON IPC pipeline.

### Optional Lightweight External Feeds (Replacing the Scraping Backend)

The earlier `VALUATION_SERVICE_PROPOSAL.md` proposed a dedicated Playwright + rotating proxy scraping server. Under the collector-assisted model, **a scraping farm is unnecessary and counterproductive**.

Instead, external connectivity is strictly **opt-in, legal, and lightweight**:

| Feed | Transport | Purpose | Privacy |
| :--- | :--- | :--- | :--- |
| **Forex Rates** *(already built)* | `ExchangeRateService` + QuickJS parser | Normalize comps, baselines, and melt values | No collection data sent |
| **Spot Metal Prices** | Same QuickJS / HTTP feed pattern under **Settings > Financial** | Exact gold/silver/platinum/palladium melt floors | No collection data sent |
| **Numista v3 API** *(already in EZEntry)* | Direct client call with user's API key | Grade-tiered coin/banknote baselines + metal weight/fineness | Public catalog IDs only |
| **Future: Opt-In Community Comps** *(Optional Phase 4)* | Lightweight REST service (`omnix-comps-service`) | Aggregate anonymized realized comps voluntarily contributed by Omnix users | Strictly opt-in; zero PII; k-anonymity ($N \ge 5$ contributors); stratified by state *before* IQR/MAD trimming with time-decay weighting |

### If the Optional Community Comps Service Is Built Later
Should Omnix later offer an opt-in anonymized comps endpoint (`POST /api/v1/comps/query`), it must obey three strict statistical rules learned from the earlier review:
1. **Stratify before filtering:** Separate comps by `market_state` (`used`, `mint_hinged`, `mint_unhinged`, `graded`) *before* applying IQR/MAD outlier rejection so high-grade sales are never discarded as outliers.
2. **Return evidence, not just a single number:** Return per-state medians, interquartile ranges, sample counts, and recency metadata—never a single flat `low..high` range.
3. **Time-decay weighting:** Weight recent realizations higher than 12-month-old sales.

---

## 5. User Experience & Interface

### 5.1 Reference Catalog Inspector — Valuation Workbench Card
- **Research Links Bar:** One-click buttons (`eBay Sold`, `HipStamp`, `Delcampe`, `CoinArchives`, etc.) pre-populated with clean catalog queries.
- **State Baselines Table:** Displays catalog baselines per state (`Used`, `MH`, `MNH`, etc.) with inline edit and source badge (`SG 2026`, `Numista`).
- **Comps Notebook:** Compact list of logged realized sales grouped by state, showing currency-normalized median + count, with **+ Log Comp** button (paste URL, enter price/date/state in < 10 seconds).
- **Objective Floors Strip:** Automatically shows Melt Value (for precious-metal items) and Face Value where applicable.

### 5.2 Inventory Financial Editor — Assisted Value Picker
Next to `Current Value`, an **Assist Valuation** popover presents every available signal side-by-side so the collector makes the final call:
- **Your Cost Basis:** `£42.00 (Bought Mar 2024)`
- **Melt / Face Floor:** `£24.80 (0.7734 oz Ag @ £32.07/oz)`
- **Logged Comps (Used):** `£68.00 median (4 comps, latest Oct 2026)` → **[Apply]**
- **Catalog Rule (35% of SG £200):** `£70.00` → **[Apply]**
- **Lock Valuation** toggle so future batch rule updates never overwrite this item.

### 5.3 Tools > Valuation Triage & Quick-Pricing Grid
- **Triage Tabs:** *High-Value Unvalued* | *Below Melt* | *Stale (> 12 mo)* | *Common Bulk Candidates*.
- **Quick-Pricing Grid:** Spreadsheet-like table for a filtered country/year to rapidly enter catalog baselines or log bulk floor values.
- **Import Price Sheet:** CSV/OCF mapper to import catalog baselines from external spreadsheets or legacy collector apps.
- **Rule Preview & Apply:** Pre-flight diff table showing Old Value vs. Suggested Value (skipping all locked items) before applying any realization or bulk-floor rule.

---

## 6. Phased Implementation Roadmap

### Phase 1: Provenance, History & Smart Comps Launcher (Pure Client)
- Add `valuation_basis`, `valuation_reviewed_at`, `valuation_locked` to `inventory_item_financial`, plus `inventory_valuation_history` table and migration.
- Build configurable **Smart Comps Launcher** (`ResearchLinkBuilder` + unit tests for query sanitization and negative keywords) in Reference and Inventory detail views.
- Expose valuation lock and history timeline in the Inventory Financial Editor.

### Phase 2: Comps Notebook, State Baselines & Realization Rules
- Add `reference_market_comp`, `reference_catalog_baseline`, and `valuation_rule` tables.
- Implement `ValuationWorkbenchEngine` domain service (state-grouped comp statistics, currency normalization via `ExchangeRateService`, rule evaluation, and unit tests).
- Add **Comps Notebook** UI, **Assisted Value Picker**, **Quick-Pricing Grid**, and **CSV/OCF Baseline Importer**.

### Phase 3: Objective Floors & 80/20 Triage Queue
- Add `metal_spot_rate` table and Spot Metal Rate syncing (reusing the QuickJS parser architecture from **Settings > Financial**).
- Implement `MeltValueCalculator` (with unit tests) and extend Numista v3 lookup to optionally populate state baselines and metal specs.
- Build **Tools > Valuation Triage** (unvalued high-cost, below-melt, stale reviews, bulk-floor batch apply).

### Phase 4: Portfolio Lenses, Reporting & Optional Community Comps
- Expose **Market / Replacement / Liquidation** lenses in portfolio summaries and ODSL report templates.
- *(Optional, future)* Design and deploy a lightweight, strictly opt-in anonymized comps aggregation service if community demand warrants it.
