# Omnix Item Valuation Architecture & Implementation Proposal

**Document Version:** 1.0  
**Draft Date:** October 21, 2026  
**Status:** Architecture Proposal & Implementation Blueprint  
**Target:** Desktop Workstation & Mobile Companion Ecosystem  

---

## 1. Executive Summary

Valuation is a foundational pillar of collection stewardship, insurance compliance, estate planning, and financial tracking in **Omnix**. Unlike generic inventory systems that rely strictly on historical purchase cost or static MSRP, collectible markets (philatelic, numismatic, ephemera) require a **multi-tiered, dynamic, and explainable valuation model**.

Catalog values fluctuate between annual catalog editions (Stanley Gibbons, Scott, Michel, Yvert), real-world market realizations differ dramatically from catalog list prices (often 20%–60% of catalog value), and condition grades (Mint Never Hinged vs. Used; Faults vs. Superb) drastically shift a specimen's true fair market value.

This proposal establishes a unified **Item Valuation Architecture** for Omnix:
1. **Explainable Multi-Tiered Valuation Engine:** Transparent resolution cascade from certified appraisals and set pro-rata allocations down to catalog-derived market estimates and inflation-adjusted cost bases.
2. **Catalog-to-Market Realization Mapping:** Configurable realization multipliers per publisher, category, and condition grade to bridge retail catalog benchmarks with true market value.
3. **Multi-Currency Normalization:** Seamless conversion between item purchase currency, catalog publisher currency, and portfolio base currency via Omnix's real-time exchange rate engine.
4. **Historical Audit Trail & Snapshots:** Fine-grained tracking in `inventory_item_valuation_history` and aggregated periodic roll-ups in `portfolio_snapshot`.
5. **Interactive Batch Revaluation Wizard:** Safe, diff-previewable bulk revaluations across categories, countries, or albums.
6. **Cross-Platform Integration:** Full workstation desktop inspection paired with lightweight valuation lookup and quick acquisition assessment on the Omnix Companion app.

---

## 2. Core Architecture & Valuation Hierarchy

A specimen's valuation must be deterministic, reproducible, and explainable. The engine resolves an item's current valuation through an explicit priority cascade:

```mermaid
flowchart TD
    subgraph S1["Tier 1: Certified / Manual Appraisal"]
        T1["Certified Grade & Third-Party Appraisal<br/>(e.g., PF, PSE, SGC, Professional Appraiser)"]
    end

    subgraph S2["Tier 2: Set & Lot Pro-Rata Valuation"]
        T2["Inherited Pro-Rata Valuation<br/>(Catalog Ratio, Face Value Ratio, Equal Split)"]
    end

    subgraph S3["Tier 3: Catalog-Derived Fair Market Value"]
        T3["Latest Catalog Benchmark<br/>&times; Condition Multiplier &times; Market Realization Factor"]
    end

    subgraph S4["Tier 4: Cost Basis Fallback"]
        T4["Historical Purchase Cost Basis<br/>(Purchase Price + Additional Costs)"]
    end

    Input["Inventory Item Specimen"] --> Decision{"Valuation Strategy"}
    Decision -->|"Appraisal Present"| T1
    Decision -->|"Member of Valued Set/Lot"| T2
    Decision -->|"Catalog Reference Available"| T3
    Decision -->|"Default / Fallback"| T4

    T1 --> Engine["ItemValuationEngine<br/>(Multi-Currency Conversion & Normalization)"]
    T2 --> Engine
    T3 --> Engine
    T4 --> Engine

    Engine --> Store["Database Persistence<br/>• inventory_item_financial.current_value<br/>• inventory_item_valuation_history<br/>• portfolio_snapshot"]
    Engine --> UI["UI & Reports<br/>• Inspector Valuation Card<br/>• Valuation Trend Chart<br/>• Insurance & Capital Gains Reports"]
```

### Hierarchy Tier Definitions

1. **Tier 1: Certified / Manual Appraisal (Highest Precedence)**
   * Explicitly set by the collector or imported from a professional appraisal certificate.
   * Records appraiser name, certificate number, date, and purpose (`INSURANCE_APPRAISAL`, `REVALUATION`, `PURCHASE`, `OFFER`).
   * Never overwritten by automatic catalog batch revaluations without explicit collector consent.

2. **Tier 2: Set & Lot Pro-Rata Valuation**
   * If an item belongs to a curated `collectible_set` or an acquired `inventory_lot` with an established total valuation, the item can derive its value via the existing `LotValuationEngine` pro-rata allocation:
     * **Catalog Price Ratio:** Proportional to relative catalog values of set members.
     * **Face Value Ratio:** Proportional to postal face values.
     * **Equal Split:** Uniform distribution with deterministic remainder cent reconciliation.

3. **Tier 3: Catalog-Derived Fair Market Value (Automated Dynamic Engine)**
   * Calculated dynamically from `reference_item_price_history` using the collector's preferred catalog publisher (e.g., Stanley Gibbons for Great Britain/Commonwealth; Scott for USA/Worldwide; Michel for Germany/Europe).
   * Adjusted by specimen **Condition Grade** (e.g., Mint Never Hinged vs. Fine-Very Fine vs. Faults).
   * Scaled by a configurable **Market Realization Factor** ($M_f$).

4. **Tier 4: Cost Basis Fallback (Baseline)**
   * When no catalog prices or appraisals exist, the item's valuation falls back to:
     $$\text{Cost Basis} = \text{purchase\_price} + \text{cost\_additional}$$
   * Converted to base currency at the historical acquisition rate or current rate based on user preference.

---

## 3. Mathematical Valuation Models & Formulas

### 3.1 Catalog-Derived Valuation Formula

$$\text{Current Value} = P_{\text{cat}}(pub, cond, date) \times C_m(cond) \times M_f(cat, pub) \times R_{\text{base}}(curr)$$

Where:
* $P_{\text{cat}}$: Latest price recorded in `reference_item_price_history` matching publisher $pub$, condition benchmark, and catalog currency $curr$.
* $C_m(cond)$: **Condition Adjustment Multiplier** reflecting the physical specimen's grade relative to the catalog's base condition assumption.
* $M_f(cat, pub)$: **Market Realization Factor** (defaulting to e.g. $0.40$ for stamps typically selling at 40% of catalog list price).
* $R_{\text{base}}(curr)$: Real-time exchange rate to the portfolio base currency (`rate_to_base`).

### 3.2 Condition Adjustment Multiplier Matrix ($C_m$)

Standard stamp catalog values assume a baseline condition (typically Very Fine [VF] for classic issues, or Mint Never Hinged [MNH] for modern issues). Specimen condition adjusts the effective benchmark:

| Specimen Condition / Grade | Multiplier ($C_m$) | Philatelic Context |
| :--- | :---: | :--- |
| **Superb / Gem (95–100)** | **$2.50\times$ – $5.00\times$** | Extraordinary centering, original gum, pristine margins |
| **Extra Fine (XF 90)** | **$1.50\times$ – $2.00\times$** | Superior centering and freshness |
| **Very Fine (VF 80) [Catalog Base]** | **$1.00\times$** | Industry standard catalog baseline |
| **Fine-Very Fine (F-VF 75)** | **$0.70\times$ – $0.80\times$** | Slight off-centering, sound condition |
| **Fine (F 70)** | **$0.40\times$ – $0.50\times$** | Noticeable off-centering touching perforations |
| **Very Good (VG 50)** | **$0.20\times$ – $0.30\times$** | Perforations cut into design, light crease |
| **Poor / Faults (Space Filler)** | **$0.05\times$ – $0.10\times$** | Thin, tear, missing perfs, heavy cancellation |

*Note: Multipliers are fully customizable by the user per Category Schema in Settings.*

### 3.3 Financial Metrics & Return Calculations

* **Cost Basis (Base Currency):**
  $$\text{Cost Basis} = (\text{purchase\_price} + \text{cost\_additional}) \times R_{\text{base}}(curr_{\text{purchase}})$$
* **Unrealized Capital Gain/Loss:**
  $$\text{Unrealized Gain/Loss} = \text{Current Value} - \text{Cost Basis}$$
  $$\text{Unrealized Return \%} = \frac{\text{Current Value} - \text{Cost Basis}}{\text{Cost Basis}} \times 100$$
* **Realized Capital Gain/Loss (Upon Disposition):**
  $$\text{Realized Gain/Loss} = (\text{sold\_price} \times R_{\text{base}}(curr_{\text{sold}})) - \text{Cost Basis}$$

---

## 4. Database Schema & SQLDelight Evolution

The database already includes foundational tables: `currency_rate`, `reference_item_price_history`, `inventory_item_valuation_history`, `inventory_item_financial`, and `portfolio_snapshot`. To support policy-driven automated valuations and batch updates, the following additions are proposed:

### 4.1 Valuation Policy & Configuration Table

```sql
CREATE TABLE valuation_policy (
    id TEXT PRIMARY KEY,
    category_id TEXT REFERENCES category_schema(id) ON DELETE CASCADE,
    preferred_publisher_id TEXT REFERENCES publisher(id) ON DELETE SET NULL,
    default_market_factor REAL NOT NULL DEFAULT 0.40 CHECK (default_market_factor > 0 AND default_market_factor <= 2.0),
    auto_revalue_on_catalog_update INTEGER NOT NULL DEFAULT 0 CHECK (auto_revalue_on_catalog_update IN (0, 1)),
    created_at TEXT DEFAULT CURRENT_TIMESTAMP,
    updated_at TEXT DEFAULT CURRENT_TIMESTAMP
);
```

### 4.2 Condition Grade Multiplier Override Table

```sql
CREATE TABLE condition_valuation_multiplier (
    condition_id INTEGER PRIMARY KEY REFERENCES condition_grade(id) ON DELETE CASCADE,
    multiplier REAL NOT NULL DEFAULT 1.0 CHECK (multiplier > 0),
    notes TEXT
);
```

### 4.3 Key SQLDelight Queries to Implement

```sql
-- Retrieve the latest price for a reference item from preferred or fallback publisher
getLatestReferencePrice:
SELECT ph.*, c.rate_to_base
FROM reference_item_price_history ph
JOIN currency_rate c ON ph.currency = c.code
WHERE ph.reference_item_id = :referenceItemId
  AND (:publisherId IS NULL OR ph.publisher_id = :publisherId)
ORDER BY ph.price_date_num DESC
LIMIT 1;

-- Batch insert a valuation snapshot across active inventory items
insertItemValuationHistory:
INSERT OR REPLACE INTO inventory_item_valuation_history (
    id, inventory_item_id, valuation_date, valuation_date_num, value, currency, valuation_type, notes
) VALUES (?, ?, ?, ?, ?, ?, ?, ?);

-- Aggregate portfolio totals for snapshot generation
calculatePortfolioSnapshotTotals:
SELECT 
    COUNT(i.id) AS total_items,
    COALESCE(SUM(f.purchase_price * c_pur.rate_to_base), 0.0) AS total_purchase_cost,
    COALESCE(SUM(f.current_value * c_val.rate_to_base), 0.0) AS total_valuation
FROM inventory_item i
JOIN inventory_item_financial f ON i.id = f.inventory_item_id
JOIN currency_rate c_pur ON f.currency = c_pur.code
JOIN currency_rate c_val ON COALESCE(f.original_currency, f.currency) = c_val.code
WHERE i.status = 'OWNED'
  AND (:categoryId IS NULL OR i.reference_item_id IN (
      SELECT id FROM reference_item WHERE category_id = :categoryId
  ));
```

---

## 5. Domain Engine Design: `ItemValuationEngine`

A shared Kotlin Multiplatform service situated in `shared/src/commonMain/kotlin/org/edranor/omnix/feature/inventory/domain/`:

```kotlin
/**
 * Detailed explanation of how an item's valuation was computed.
 */
data class ValuationBreakdown(
    val sourceTier: ValuationSourceTier,
    val rawAmount: Double,
    val sourceCurrency: String,
    val rateToBase: Double,
    val normalizedAmount: Double,
    val publisherName: String? = null,
    val catalogPrice: Double? = null,
    val conditionGrade: String? = null,
    val conditionMultiplier: Double = 1.0,
    val marketRealizationFactor: Double = 1.0,
    val explanationText: String,
)

enum class ValuationSourceTier {
    MANUAL_APPRAISAL,
    SET_PRO_RATA,
    CATALOG_DERIVED,
    COST_BASIS,
}

interface ItemValuationEngine {
    /**
     * Calculates the fair market valuation for a given inventory item.
     */
    suspend fun computeValuation(itemId: String): Result<ValuationBreakdown>

    /**
     * Previews a batch revaluation across a set of items matching criteria.
     */
    suspend fun previewBatchRevaluation(
        filter: ValuationFilter,
        targetPublisherId: String?,
        marketFactor: Double,
    ): List<ValuationPreviewItem>

    /**
     * Applies a batch revaluation and generates an audit snapshot.
     */
    suspend fun applyBatchRevaluation(
        previews: List<ValuationPreviewItem>,
        valuationType: String = "REVALUATION",
        snapshotNotes: String? = null,
    ): BatchRevaluationResult
}
```

---

## 6. User Interface & Workflow Design

### 6.1 Desktop Inventory Inspector: Valuation Card
In the item detail panel on Desktop, the **Ownership & Financials** section will feature an enhanced Valuation Card:

* **Current Value Display:** Prominent display in portfolio base currency (e.g., `£125.00`), with secondary currency quote if foreign (e.g., `[$166.25 USD]`).
* **Gain/Loss Pill:** Color-coded chip displaying `+£45.00 (+56.2%)` in green or `-£12.00 (-8.8%)` in red.
* **Valuation Source Badge:** Indicates `[Catalog: SG 2026 @ 40%]`, `[Appraisal: PF #48291]`, or `[Cost Basis]`.
* **"Explain Valuation" Popover:** Clicking the source badge opens a clear breakdown showing the formula components:
  $$\text{Catalog (£250.00)} \times \text{VF (1.0)} \times \text{Market Factor (40\%)} \times \text{FX (1.0)} = \mathbf{£100.00}$$
* **Historical Valuation Timeline:** Mini-sparkline chart and collapsible table showing dates, values, and reasons (`2024 Purchase`, `2025 Revaluation`, `2026 Catalog Update`).
* **"Revalue Now..." Action:** Opens a quick dialog allowing the collector to enter a manual valuation or sync to the latest catalog benchmark.

### 6.2 Desktop Batch Revaluation Wizard
Accessed via **Tools > Batch Revalue Inventory...**:

```
+--------------------------------------------------------------------------+
|  Batch Inventory Revaluation Wizard                                   [X]|
+--------------------------------------------------------------------------+
| Scope: [Category: Stamps - Great Britain  v]  Status: [Owned Only    v]  |
| Benchmark: [Stanley Gibbons 2026 v]   Market Factor: [ 40 % ]            |
| Condition Scaling: [X] Apply Grade Multipliers                           |
+--------------------------------------------------------------------------+
| Proposed Changes Preview: 42 Items                                       |
| Code     Description               Old Value    New Value    Diff        |
| ------------------------------------------------------------------------ |
| SG 43    1d Penny Black (Pl. 1b)   £280.00      £320.00      +£40 (+14%) |
| SG 166   1d Venetian Red           £12.50       £14.00       +£1.5 (+12%)|
| SG 403   £1 Seahorse Waterlow      £650.00      £620.00      -£30 (-4.6%)|
| ...                                                                      |
| ------------------------------------------------------------------------ |
| Portfolio Total: £8,420.00  -->  £8,950.00  (+£530.00 / +6.3%)           |
+--------------------------------------------------------------------------+
| [X] Save as Portfolio Snapshot ("2026 Annual SG Catalog Revaluation")    |
|                                         [ Cancel ]  [ Apply Revaluation ]|
+--------------------------------------------------------------------------+
```

### 6.3 Mobile Companion Experience
On the **Omnix Companion** (phone and iPad):
* In the **Ownership & Valuation Card**, the estimated value and gain/loss are visible at a glance while browsing at shows.
* During **Quick Acquisition Logging**, the companion automatically pulls the catalog benchmark and calculates the recommended buy price range based on the user's market factor (e.g., *"Catalog £100 -> Fair Buy: £35–£45"*), aiding instant bourse purchase decisions.

---

## 7. Reporting & Portfolio Analytics Integration

The valuation engine directly powers existing and new templates in Omnix's **Templated Reporting System**:

1. **Insurance Appraisal Schedule (`INSURANCE_APPRAISAL.html` / PDF):**
   * Filtered by items with valuation $> \text{threshold}$ (e.g., all items $> £100$).
   * Lists certificate numbers, provenance photos, condition grades, and current replacement values.
   * Formatted for submission to insurance underwriters.
2. **Capital Gains & Tax Disposition Manifest (`TAX_DISPOSITIONS.csv` / HTML):**
   * Itemizes sold and traded items with acquisition dates, cost bases, disposal proceeds, and net realized capital gains.
3. **Portfolio Net Worth & Historical Growth Report (`PORTFOLIO_PERFORMANCE.html`):**
   * Visualizes aggregate portfolio trajectory over time utilizing `portfolio_snapshot` entries.
   * Categorizes growth by Country, Era, and Category.

---

## 8. Implementation Roadmap & Phased Execution

```mermaid
flowchart LR
    P1["Phase 1:<br/>Domain Engine &<br/>Catalog Linkage"] --> P2["Phase 2:<br/>Inspector UI &<br/>Historical Timeline"]
    P2 --> P3["Phase 3:<br/>Batch Revaluation<br/>Wizard & Snapshots"]
    P3 --> P4["Phase 4:<br/>Mobile Sync &<br/>Insurance Reports"]
```

### Phase 1: Core Domain Engine & Policies (Target: 1.5 Sprints)
* Implement `ItemValuationEngine` and `ValuationBreakdown`.
* Add SQLDelight queries in `Collectibles.sq` for latest reference price resolution with condition and publisher weighting.
* Connect multi-currency conversion using existing `CurrenciesRepository` and `ExchangeRateService`.
* Unit test coverage locking in mathematical formulas, condition scaling, and currency conversion.

### Phase 2: Item Detail UI & Historical Timeline (Target: 1 Sprint)
* Update `InventoryItemDetailScreen` (Desktop) and `CompanionItemDetailScreen` (Mobile) with Valuation card.
* Display real-time gain/loss pills, valuation source badges, and formula explanations.
* Enable manual valuation entry and appraisal logging into `inventory_item_valuation_history`.

### Phase 3: Batch Revaluation Wizard & Snapshots (Target: 1.5 Sprints)
* Build the multi-step `BatchRevaluationDialog` with scope filters (Country, Category, Album).
* Implement side-by-side diff preview and net portfolio change summary.
* Generate automatic historical audit records and aggregate `portfolio_snapshot` records.

### Phase 4: Reports, Analytics & Mobile Companion Sync (Target: 1 Sprint)
* Update built-in Compose report templates with new valuation fields.
* Ensure valuation snapshots sync cleanly across Desktop and Companion via SQLite snapshot sync.
* End-to-end verification against real-world philatelic and numismatic portfolios.

---

## 9. Verification & Safety Guarantees

In accordance with Omnix development guidelines:
* **Precision Integrity:** All financial and valuation calculations will maintain double-precision internal math with deterministic rounding to 2 decimal places (cents/pence) at UI and database boundaries.
* **Auditability:** Automated revaluations will never erase past appraisal records or historical valuation entries; each revaluation appends a new entry to `inventory_item_valuation_history`.
* **Zero Disruption to Sync:** All schema modifications leverage SQLite-compatible nullable columns and views, maintaining backwards compatibility with the existing local Wi-Fi mobile sync architecture.
