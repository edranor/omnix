# Omnix External Valuation Web Service Proposal

**Status:** Draft Proposal  
**Date:** October 2026  
**Document Location:** Project Root (`VALUATION_SERVICE_PROPOSAL.md`)

---

## 1. Executive Summary

This proposal outlines the architecture, pipeline, and deployment strategy for the **Omnix Valuation Web Service** (`omnix-valuation-service`)—an independent backend service designed to handle the heavy lifting of gathering, cleaning, and aggregating market price data for collectibles (stamps, coins, banknotes, medals, and related categories).

By establishing a dedicated backend service:
* **The Omnix client remains fast, lightweight, and clean**, avoiding heavy browser runtimes, scraping dependencies, and brittle marketplace parsers.
* **Anti-bot and scraping churn is isolated** to the backend, where scrapers and API adapters can be updated without shipping new versions of Omnix desktop or mobile apps.
* **Shared caching and rate limiting** protect external marketplace endpoints, eliminate IP bans, and allow instantaneous (<50ms) lookups for popular catalog items across the user base.
* **Rigorous statistical cleaning and NLP filtering** strip out reproductions, lot mixtures, and extreme outlier prices before values reach user catalog references.

```mermaid
flowchart TD
    subgraph Marketplaces["Online Sources & Marketplaces"]
        Ebay["eBay Sold & Completed"]
        Hip["HipStamp / Delcampe"]
        Auctions["Heritage / CoinArchives / GreatCollections"]
        Guides["Online Price Guides & Catalogs"]
    end

    subgraph Service["Omnix Valuation Service Architecture"]
        direction TB
        subgraph Ingestion["Ingestion Layer"]
            Scheduler["Crawl Scheduler & Queue"]
            Adapters["Marketplace Adapters<br/>(Rate Limits & Proxy Rotation)"]
        end

        subgraph Pipeline["Data Processing Pipeline"]
            NLP["NLP Normalizer & Title Classifier<br/>(Exclude forgeries, lots, reprints)"]
            CurConv["Currency Normalizer<br/>(ECB / Forex Rates)"]
            Outlier["Statistical Outlier Filter<br/>(IQR / MAD Trimming)"]
            Aggregator["Range & Confidence Calculator<br/>(Low, High, Median, Confidence)"]
        end

        subgraph Storage["Storage & Cache"]
            Redis[("Redis Cache<br/>(Hot Ranges, 7-14 Day TTL)")]
            DB[("Persistent Database<br/>(Historical Sales & Samples)")]
        end

        subgraph Gateway["API Gateway"]
            Router["REST API Router"]
            Auth["API Key & Rate Limiter"]
        end
    end

    subgraph Clients["Omnix Clients"]
        Desktop["Omnix Desktop"]
        Mobile["Omnix Companion Mobile"]
    end

    Marketplaces --> Adapters
    Scheduler --> Adapters
    Adapters --> NLP --> CurConv --> Outlier --> Aggregator
    Aggregator <--> Storage
    Router <--> Storage
    Auth --> Router
    Clients -->|"POST /api/v1/valuation/query<br/>POST /api/v1/valuation/batch"| Auth
```

---

## 2. Core Responsibilities & System Boundaries

| Concern | Handled by External Service | Handled by Omnix Client |
| :--- | :---: | :---: |
| Web scraping & anti-bot evasion | **Yes** | No |
| Marketplace API keys & credentials | **Yes** | No |
| Filtering fake/lot/reprint listings | **Yes** | No |
| Statistical Low / High range calculation | **Yes** | No |
| Multi-marketplace aggregation | **Yes** | No |
| Shared multi-user caching | **Yes** | No |
| Storing reference item valuation range | No | **Yes** |
| Condition grade weighting & interpolation | No | **Yes** |
| User portfolio & inventory item valuation | No | **Yes** |
| Private collection data storage | No | **Yes** (Strict privacy) |

> [!IMPORTANT]
> **User Privacy:** Omnix clients never send personal inventory details, acquisition costs, or collection ownership to the valuation service. The client only queries public catalog identifiers (e.g. Category: `stamps`, Country: `Great Britain`, Year: `1840`, SG Number: `1`).

---

## 3. Technology Stack Recommendation

* **Runtime & Framework:** **Node.js (TypeScript)** with **Fastify** or **Python** with **FastAPI**.
  * *Why Fastify/TypeScript or FastAPI:* High throughput, asynchronous I/O for concurrent network scraping, excellent typed JSON serialization, and extensive libraries for scraping and statistics.
* **Ingestion & Scraping Engine:**
  * **Crawlee** / **Playwright** (for headless JavaScript-rendered pages where necessary).
  * **Undici / HTTPX** (for direct REST API queries with connection pooling).
  * **Rotating Proxies:** Integration with standard proxy pool providers (e.g. Bright Data, ScraperAPI) to bypass rate limits and geographic restrictions.
* **Task Queue & Scheduling:** **BullMQ** (Redis-backed) or **Celery**.
  * Queues background crawling tasks and throttles requests per target domain to comply with robots.txt and fair-use guidelines.
* **Storage Layer:**
  * **Redis:** Fast cache for compiled valuation ranges and request rate-limiting.
  * **PostgreSQL / SQLite:** Persistent storage of raw observed sales (price, date, condition, title, source URL) for historical trend analysis.
* **Deployment:** Docker & Docker Compose; deployable as a standalone microservice or self-hosted instance.

---

## 4. Ingestion Pipeline & Marketplace Adapters

### 4.1 Modular Adapter Architecture
The service uses a pluggable adapter model (`MarketplaceAdapter`):

```typescript
interface MarketplaceAdapter {
  readonly name: string;
  readonly supportedCategories: string[];
  searchCompletedSales(query: CatalogItemQuery): Promise<RawSaleRecord[]>;
}
```

#### Key Planned Adapters:
1. **eBay Completed & Sold Adapter:**
   - Queries eBay Finding/Browse API or completed sold listings.
   - Extracts: Sold price, shipping, date ended, listing title, listing condition (`Used`, `Mint`, `Ungraded`).
2. **Philatelic Marketplace Adapter (HipStamp / Delcampe):**
   - Tailored specifically to stamp catalog numbers (Stanley Gibbons, Scott, Michel, Yvert).
   - High data quality for European and worldwide postal issues.
3. **Numismatic Auction Adapter (CoinArchives / Heritage / GreatCollections):**
   - For high-value coins, medals, and banknotes where third-party grading (PCGS, NGC, PMG) is common.
4. **Colnect & Online Catalog Guides:**
   - Baseline reference estimates used when market sales volume is low.

---

## 5. Cleaning, NLP & Outlier Filtering Pipeline

Raw marketplace data is notoriously noisy. The data pipeline cleans every incoming record before aggregation:

```mermaid
flowchart LR
    Raw["Raw Listings<br/>from Adapters"] --> NLP["1. Negative Keywords & NLP<br/>(Exclude copies, fakes, lots)"]
    NLP --> NumMatch["2. Catalog # & Denomination Match<br/>(Verify SG/Scott & Face Value)"]
    NumMatch --> Forex["3. Forex Normalization<br/>(Convert to Target Currency)"]
    Forex --> Stat["4. Statistical Outlier Filter<br/>(IQR / MAD Trimming)"]
    Stat --> Clean["Verified Sale Samples"]
```

### 5.1 Negative Keyword & Intent Classification
Listings matching any of the following patterns are automatically discarded:
* **Reproductions / Copies:** `reprint`, `facsimile`, `forgery`, `replica`, `copy`, `faux`, `tribute`.
* **Bulk Lots & Mixtures:** `lot of`, `collection`, `mixture`, `kiloware`, `album`, `stockbook`, `binder`, `x100`, `bundle`, `sheets of`.
* **Accessories & Literature:** `catalog`, `catalogue`, `album pages`, `mounts`, `magnifier`, `reference book`.

### 5.2 Specificity & Catalog Number Verification
* Ensures the listing actually corresponds to the requested catalog issue.
* For example, a search for *Great Britain SG 1* must match "Penny Black", "1d", "1840", and verify that "SG 14" or "SG 1b" are not mistakenly bundled unless requested.

### 5.3 Statistical Outlier Rejection
To prevent distorted valuation ranges from extreme values:
1. Normalize all prices to the requested target currency (e.g. `GBP`) using daily ECB exchange rates.
2. Group sales into price points and calculate the **Interquartile Range (IQR)**:
   $$\text{IQR} = Q_3 - Q_1$$
   Discard listings where:
   $$\text{Price} < Q_1 - 1.5 \times \text{IQR} \quad \text{or} \quad \text{Price} > Q_3 + 1.5 \times \text{IQR}$$
3. For small sample sizes ($N < 5$), apply Median Absolute Deviation (MAD) or fallback to catalog price guide ranges.

---

## 6. Range Calculation & Confidence Scoring

### 6.1 Range Formulation
* **`valuation_low` (Baseline / Used / Lower Grade):**
  * Calculated as the **15th percentile** of verified clean sales (or the median of listings marked *Used/Fine*).
* **`valuation_high` (Top Grade / Mint / MNH):**
  * Calculated as the **90th percentile** of verified clean sales (or the median of listings marked *Mint Never Hinged / Uncirculated*).
* **`valuation_median`:**
  * 50th percentile (midpoint indicator).

### 6.2 Confidence Scoring Engine
The service assigns a confidence rating based on sample quality:

| Confidence | Criteria |
| :--- | :--- |
| **`HIGH`** | $\ge 15$ verified sales in the last 12 months across $\ge 2$ independent sources; low variance ($IQR / Median < 0.40$). |
| **`MEDIUM`** | $5$ to $14$ verified sales; or high sample count from a single source. |
| **`LOW`** | $1$ to $4$ sales observed; wide price dispersion. |
| **`ESTIMATED`** | Zero market sales found; valuation is derived from catalog guide base price or heuristic extrapolation. |

---

## 7. Service API Specification

### 7.1 Single Item Valuation Lookup
`POST /api/v1/valuation/query`

#### Request Body
```json
{
  "category": "stamps",
  "country": "Great Britain",
  "year": 1840,
  "title": "Penny Black 1d",
  "denomination": "1d",
  "catalog_numbers": {
    "sg": "1",
    "scott": "1"
  },
  "preferred_currency": "GBP",
  "max_cache_age_days": 14
}
```

#### Response (200 OK)
```json
{
  "status": "success",
  "item_key": "stamps:gb:1840:sg1",
  "valuation": {
    "low": 85.00,
    "high": 350.00,
    "median": 160.00,
    "currency": "GBP",
    "confidence": "HIGH",
    "sample_count": 34,
    "price_range_by_condition": {
      "used_fine": { "low": 85.00, "high": 140.00 },
      "used_very_fine": { "low": 140.00, "high": 220.00 },
      "mint_hinged": { "low": 200.00, "high": 280.00 },
      "mint_unhinged": { "low": 280.00, "high": 350.00 }
    },
    "sources": [
      { "name": "eBay Sold", "sample_count": 26, "weight": 0.75 },
      { "name": "HipStamp", "sample_count": 8, "weight": 0.25 }
    ],
    "last_updated": "2026-10-21T18:00:00Z",
    "cache_expires_at": "2026-11-04T18:00:00Z"
  }
}
```

### 7.2 Batch Valuation Lookup
`POST /api/v1/valuation/batch`

Accepts up to 100 item descriptors. Returns a key-value dictionary mapping `item_key` to its respective valuation object. Ideal for refreshing an entire country or catalog section in Omnix.

### 7.3 Historical Price Trend Endpoint
`GET /api/v1/valuation/history?item_key=stamps:gb:1840:sg1&months=24`

Returns quarterly/monthly price medians for visualizing valuation trends over time.

---

## 8. Caching & Performance Strategy

1. **Layer 1: Redis Key-Value Cache**
   - Keys: `val:{category}:{country}:{catalog_key}:{currency}`
   - TTL: 14 days by default for common catalog items; 30 days for rare/low-velocity items.
   - Cache hit latency: **< 15ms**.
2. **Layer 2: Background Refresh (Stale-While-Revalidate)**
   - When a requested item’s cache is within 48 hours of expiration, the cached value is returned immediately while a background BullMQ job re-indexes market sales.
3. **Rate Limiting & Protection**
   - Omnix client rate limits (e.g. 100 requests per minute per API key) prevent abuse while allowing fast batch processing.
   - Target marketplace scrapers run through rate-limited token bucket dispatchers with domain-level delay intervals.

---

## 9. Deployment Architecture

```mermaid
flowchart TD
    subgraph Host["Docker Host / Cloud Server"]
        Nginx["Nginx / Cloudflare<br/>(TLS Termination & Edge Caching)"]
        
        subgraph App["App Container"]
            Web["Fastify / FastAPI Web API"]
            Worker["Background Crawl Worker"]
        end
        
        subgraph Data["Data Containers"]
            RedisSrv[("Redis Cache")]
            PgSrv[("PostgreSQL DB")]
        end
    end
    
    Internet["Omnix Desktop & Mobile Clients"] --> Nginx
    Nginx --> Web
    Web <--> RedisSrv
    Web <--> PgSrv
    Worker <--> RedisSrv
    Worker <--> PgSrv
    Worker -->|"Outbound Requests (via Proxies)"| Marketplaces["Marketplace APIs & Websites"]
```

### Deployment Configuration (`docker-compose.yml`)
* **`api` service:** Lightweight web server exposing the REST endpoints.
* **`worker` service:** Scalable background worker running scheduled scrapers and cache warmers.
* **`redis` service:** In-memory cache and task queue broker.
* **`postgres` service:** Persistent raw sales archive.

---

## 10. Phased Implementation Plan

### Phase A: Core Architecture & Mock Engine
- Initialize service repository (`omnix-valuation-service`).
- Set up Docker environment, Fastify/FastAPI server, OpenAPI / Swagger documentation, and Redis caching.
- Build Mock Adapter returning realistic sample data for local Omnix client development.

### Phase B: eBay Ingestion & Outlier Pipeline
- Implement eBay completed/sold sales adapter.
- Implement NLP cleaner (forgery/lot/reprint exclusion).
- Implement statistical IQR outlier trimming and Low/High/Median calculation.
- Implement currency conversion using live forex rates.

### Phase C: Dedicated Collectibles Adapters
- Build HipStamp and Delcampe adapters for stamps.
- Build Numismatic adapters (CoinArchives / Heritage) for coins and banknotes.
- Implement multi-source weighted combination and confidence scoring.

### Phase D: Historical Archiving & Trend Analytics
- Set up PostgreSQL schema for archiving individual sale samples.
- Expose `/history` endpoint for price trend charts in Omnix.

### Phase E: Omnix Client Production Integration
- Connect Omnix Desktop and Mobile to the live valuation service URL.
- Test end-to-end catalog valuation, batch queries, and condition-based inventory pricing.
