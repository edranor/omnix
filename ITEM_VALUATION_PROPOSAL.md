# Omnix Reference-Based Item Valuation Proposal

**Status:** Draft Proposal  
**Date:** October 21, 2026  

---

## 1. Overview

The goal of this feature is a straightforward, practical valuation workflow:
1. **Fetch a Low–High Valuation Range from Online Sources:** Query an online source (marketplace sales/asking prices, price guide APIs, or custom script) for a reference catalog item and record its valuation range (e.g., Low: £5.00, High: £15.00).
2. **Store the Range on the Reference Item:** Maintain the valuation range (`low`, `high`, `currency`, `date`) at the catalog reference level.
3. **Calculate and Apply Estimated Value to Inventory Items based on Condition:** For each owned inventory item, use its physical condition grade to interpolate within the reference item's range and set its estimated `current_value`.

```mermaid
flowchart LR
    Online["Online Source<br/>(Marketplace / API / Script)"] -->|"Low - High Range"| RefItem["Reference Item<br/>(e.g., Low: £5.00, High: £15.00)"]
    RefItem --> Engine["Condition-Based Interpolation<br/>Low + (High - Low) &times; Condition Weight"]
    Grade["Inventory Item Condition<br/>(e.g., Very Fine = 0.75)"] --> Engine
    Engine -->|"Estimated Value: £12.50"| InvItem["Inventory Item<br/>(current_value = £12.50)"]
```

---

## 2. Core Mechanics

### 2.1 Reference Item Valuation Range
Each reference item holds:
* `valuation_low` (REAL): Low end of the market range (e.g. average used or lower-grade price).
* `valuation_high` (REAL): High end of the market range (e.g. pristine mint/uncirculated price).
* `valuation_currency` (TEXT): Currency of the quote (e.g., "GBP", "USD", "EUR").
* `valuation_date` (TEXT): Timestamp when the valuation was fetched.
* `valuation_source` (TEXT): Name or URL of the source (e.g., "HipStamp", "eBay Sold", "Price Guide").

### 2.2 Condition Weighting
Each `condition_grade` has a normalized weight between `0.0` (Low) and `1.0` (High):

| Condition Grade | Weight | Estimated Value Formula |
| :--- | :---: | :--- |
| **Poor / Faults** | `0.00` | $\text{Low}$ |
| **Good (G)** | `0.25` | $\text{Low} + 0.25 \times (\text{High} - \text{Low})$ |
| **Fine (F)** | `0.50` | $\text{Low} + 0.50 \times (\text{High} - \text{Low})$ (Midpoint) |
| **Very Fine (VF)** | `0.75` | $\text{Low} + 0.75 \times (\text{High} - \text{Low})$ |
| **Mint / Pristine (MNH/Gem)** | `1.00` | $\text{High}$ |

*Default weights can be pre-configured per category and customized in Reference Data > Conditions.*

### 2.3 Valuation Calculation
When applying valuation to an inventory item:
$$\text{Estimated Value} = \text{Low} + (\text{High} - \text{Low}) \times \text{Condition Weight}$$

If the reference item valuation currency differs from the inventory item's financial currency (or portfolio base currency), Omnix converts it using the real-time exchange rate table (`rate_to_base`).

The result is saved directly into `inventory_item_financial.current_value`.

---

## 3. Online Data Sources

Similar to the exchange rate parser architecture, online price retrieval can be flexible:
1. **Configurable Endpoint & JS Parser:**
   - Template URL (e.g. with `{catalog_number}` or `{id}`).
   - JavaScript parser in embedded QuickJS returning `{ low: Number, high: Number, currency: String }`.
2. **Supported Scenarios:**
   - Marketplace sold listings or price guide APIs.
   - Fallback to manual entry on the Reference Item if offline.

---

## 4. User Interface & Workflow

### 4.1 On the Reference Item (Catalog Screen)
* A **Valuation Range** section in the Reference Item Inspector:
  * Shows: **Low: £5.00 — High: £15.00 (GBP)** *(Updated 2026-10-21)*.
  * Button: **"Fetch Online Valuation"** (queries configured online source).
  * Editable fields to manually adjust Low and High values if desired.

### 4.2 On the Inventory Item (Specimen Screen)
* In the item's financial editor:
  * Next to `Current Value`, a button: **"Calculate from Reference"**.
  * Shows a preview: *"Condition: Very Fine (75%) -> Estimated Value: £12.50"*.
  * Clicking Apply sets `current_value = 12.50`.

### 4.3 Batch Revaluation Action
* In the Inventory / Collection view:
  * Option under **Tools > "Revalue Inventory from Reference Ranges"**.
  * Revalues all owned items linked to reference items that have a valuation range, based on each item's condition.
  * Shows a quick summary: *"Updated 48 items across collection."*

---

## 5. Implementation Steps

1. **Database Schema:**
   - Add `valuation_low`, `valuation_high`, `valuation_currency`, and `valuation_updated_at` to `reference_item` (or a linked 1:1 table).
   - Add a `weight` (0.0 to 1.0) column to `condition_grade`.
2. **Domain Logic:**
   - Create `ReferenceValuationCalculator` to interpolate value from Low, High, Condition Weight, and currency exchange rates.
3. **UI Integration:**
   - Reference Item screen: display and edit Low/High valuation range.
   - Inventory Item screen: "Calculate from Reference" one-click action.
   - Batch menu action to update inventory items.
4. **Online Fetcher:**
   - Add online source connector / QuickJS parser to fetch low/high range for reference items.
