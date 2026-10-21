# Omnix Reference-Based Item Valuation Architecture Proposal

**Status:** Draft Proposal  
**Date:** October 2026  
**Document Location:** Project Root (`ITEM_VALUATION_PROPOSAL.md`)

---

## 1. Executive Summary

This proposal outlines the architecture for automated catalog valuation in Omnix using a **dedicated external web service** for marketplace aggregation.

Rather than embedding complex, brittle web scrapers or multiple marketplace SDKs directly inside the Omnix desktop/mobile client, all heavy lifting—web scraping, API querying, rate limiting, anti-bot handling, outlier filtering, and statistical aggregation—is delegated to an **External Valuation Service**. Omnix communicates with this service via a clean, lightweight REST API to retrieve consolidated Low–High valuation ranges for reference items, which are then applied to user inventory items based on individual physical condition grades.

```mermaid
flowchart TD
    subgraph Marketplaces["Online Marketplaces & Price Guides"]
        M1["eBay Sold Listings"]
        M2["HipStamp / Delcampe"]
        M3["Heritage / CoinArchives"]
        M4["Official Price Guides / Catalogs"]
    end

    subgraph Service["External Valuation Web Service"]
        Agg["Aggregator & Rate Limiter"]
        Clean["NLP Cleaner & Outlier Filter<br/>(Exclude joke listings, lot bundles)"]
        Stat["Statistical Aggregator<br/>(Low, High, Median, Confidence)"]
        Cache[("Valuation Cache DB")]
    end

    subgraph OmnixClient["Omnix Client (Desktop / Mobile)"]
        API["Valuation API Client"]
        RefCatalog["Reference Catalog Item<br/>(valuation_low, valuation_high, currency)"]
        Interp["Condition Interpolation Engine<br/>Low + (High - Low) × Condition Weight"]
        InvItem["Inventory Item<br/>(current_value)"]
    end

    Marketplaces --> Agg
    Agg --> Clean
    Clean --> Stat
    Stat <--> Cache
    Stat -->|"REST / JSON: { low, high, median, currency }"| API
    API --> RefCatalog
    RefCatalog --> Interp
    Interp --> InvItem
```

---

## 2. Key Architecture Principles

1. **Client Remains Lean and Resilient:**
   - Online marketplace HTML structures, APIs, and anti-scraping countermeasures change frequently.
   - With an external service, scrapers and parsers can be fixed, updated, or expanded on the server instantly without requiring Omnix client app releases or disrupting desktop/mobile users.
2. **Heavy Lifting Offloaded:**
   - Outlier detection (filtering out $0.99 lot sales or $99,999 scam listings).
   - Natural language matching (matching country, year, denomination, watermark, and catalog numbers against listing titles).
   - Currency normalization (converting EUR/USD/GBP sales into a consistent reference currency).
3. **Centralized Caching & Rate Limiting:**
   - Multiple Omnix users looking up the same popular stamp/coin (e.g. *UK Penny Black* or *US Morgan Dollar 1881-S*) share cached valuation results.
   - Prevents IP bans and adheres to external marketplace rate limits.
4. **Separation of Catalog Reference vs. Specimen Inventory:**
   - **Reference Item:** Represents the general market range (e.g. Fine to Mint: £8.00 – £35.00).
   - **Inventory Item:** Represents the specific physical specimen owned by the collector, valued within that range based on its **Condition Grade**.

---

## 3. External Valuation Service Contract (API Specification)

The service exposes a simple, authenticated REST API.

### 3.1 Single Reference Item Query
`POST /api/v1/valuation/query` (or `GET /api/v1/valuation/query?...`)

#### Request Payload
```json
{
  "category": "stamps",
  "country": "Great Britain",
  "year": 1840,
  "catalog_identifiers": {
    "sg": "1",
    "scott": "1",
    "colnect": "12345"
  },
  "title": "Penny Black 1d",
  "denomination": "1d",
  "preferred_currency": "GBP"
}
```

#### Response Payload (200 OK)
```json
{
  "status": "success",
  "data": {
    "item_key": "stamps:gb:sg:1",
    "valuation_low": 85.00,
    "valuation_high": 350.00,
    "valuation_median": 160.00,
    "currency": "GBP",
    "sample_count": 28,
    "confidence": "HIGH",
    "sources": [
      { "name": "eBay Sold", "samples": 22, "weight": 0.7 },
      { "name": "HipStamp", "samples": 6, "weight": 0.3 }
    ],
    "last_updated": "2026-10-21T18:30:00Z",
    "cache_expires_at": "2026-10-28T18:30:00Z"
  }
}
```

### 3.2 Batch Reference Item Query
`POST /api/v1/valuation/batch`

Enables syncing an entire country, category, or album section in a single network request.
- Accepts an array of item descriptors (up to 100 items per request).
- Returns a map of `item_key -> ValuationResult`.

---

## 4. Omnix Client Integration

### 4.1 Database Schema Additions

#### Reference Item Valuation Fields (`reference_item` table)
| Field | Type | Description |
| :--- | :--- | :--- |
| `valuation_low` | `REAL` | Lower bound of the market valuation range |
| `valuation_high` | `REAL` | Upper bound of the market valuation range |
| `valuation_currency` | `TEXT` | Currency code of the quote (e.g. `GBP`, `USD`) |
| `valuation_confidence` | `TEXT` | `HIGH`, `MEDIUM`, `LOW`, or `ESTIMATED` |
| `valuation_sample_count`| `INTEGER` | Number of market sales/samples analyzed |
| `valuation_updated_at` | `TEXT` | ISO-8601 timestamp of last update |
| `valuation_source` | `TEXT` | Provider name (e.g. `Omnix Valuation Cloud`) |

#### Condition Grade Weights (`condition_grade` table)
Each condition grade is assigned a normalized weight from `0.0` (Poorest) to `1.0` (Mint / Pristine):
| Condition Grade | Default Weight | Meaning in Valuation |
| :--- | :---: | :--- |
| **Poor / Space Filler (P/F)** | `0.00` | At or below `valuation_low` |
| **Good (G)** | `0.25` | 25% of the range |
| **Fine (F)** | `0.50` | Midpoint (50% of the range) |
| **Very Fine (VF)** | `0.75` | 75% of the range |
| **Extremely Fine (XF)** | `0.90` | 90% of the range |
| **Mint Unhinged / Gem (MNH)** | `1.00` | Full `valuation_high` |

*Weights are configurable in **Settings > Reference Data > Conditions**.*

---

### 4.2 Value Calculation Mechanics

When applying a reference valuation to an owned inventory item:

$$\text{Estimated Value} = \text{Low} + (\text{High} - \text{Low}) \times \text{Condition Weight}$$

**Currency Conversion:**
If `valuation_currency` differs from the inventory item's purchase/financial currency (or the user's base portfolio currency), Omnix converts the value using its built-in exchange rate provider (`rate_to_base`).

**Example:**
- Reference Range: Low = £20.00, High = £100.00 (GBP).
- Specimen Condition: *Very Fine* (weight = 0.75).
- Estimated Value = $£20.00 + (£100.00 - £20.00) \times 0.75 = £80.00$.
- Result written to `inventory_item_financial.current_value`.

---

## 5. User Experience & Interface

### 5.1 Settings & Service Configuration
- **Preferences > Online Services > Valuation Service:**
  - Service URL (e.g., `https://valuation.omnix.org` or a self-hosted URL).
  - API Key / Access Token (if required).
  - Cache TTL setting (e.g. treat valuations as fresh for 30 days).

### 5.2 Reference Catalog Inspector
- Shows a dedicated **Market Valuation** card:
  - Displays: **Low: £20.00 — High: £100.00 (GBP)**.
  - Confidence pill: `High (28 sales)` / `Updated: Oct 21, 2026`.
  - Actions:
    - **"Fetch Valuation"** (calls external service for this item).
    - **"Manual Override"** toggle (allows collector to type custom Low/High).

### 5.3 Inventory Item Financial Editor
- Next to the `Current Value` input field:
  - Button: **"Calculate from Reference"**.
  - Popover/Tooltip shows the calculation:
    $$\text{Ref Range: } £20 \text{ – } £100 \quad \times \quad \text{Condition (VF: 75\%)} \implies \mathbf{£80.00}$$
  - Clicking applies the value directly to `current_value`.

### 5.4 Batch Revaluation Tool
- Located in **Tools > Batch Valuation**:
  1. **Step 1: Fetch Catalog Ranges:** Queries the external service for all reference items in the current collection/filter lacking recent valuation data.
  2. **Step 2: Update Inventory Estimates:** Iterates through inventory items and updates `current_value` based on their condition grades.
  3. Displays a pre-flight comparison table (Old Value vs. New Estimated Value, Total Delta) before applying.

---

## 6. Implementation Roadmap

### Phase 1: Client Schema & Interpolation Engine (Desktop & Mobile)
- Add `valuation_*` columns to `reference_item` in `Collectibles.sq` with migration script.
- Add `weight` column to `condition_grade`.
- Implement `ReferenceValuationCalculator` domain service with currency conversion and unit tests.
- Add UI controls in Reference Item Inspector and Inventory Financial Editor.

### Phase 2: Valuation Service API Specification & Mock Server
- Publish OpenAPI / JSON Schema specification for the external valuation service.
- Implement a local lightweight mock/proxy server for development, testing, and CI.

### Phase 3: Omnix Client Service Connector
- Implement `ValuationServiceClient` in Omnix using Ktor HTTP Client.
- Add Settings screen for Valuation Service URL, API Key, and Cache policies.
- Wire single-item fetch and batch-fetch actions with progress reporting.

### Phase 4: Production External Service Deployment
- Deploy the external aggregator service (handling rate limits, marketplace connectors, and outlier pruning).
- Connect production endpoint in Omnix.
