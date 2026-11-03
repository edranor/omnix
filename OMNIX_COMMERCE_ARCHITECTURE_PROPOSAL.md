# Omnix Commerce Architecture: Stockroom, Shop Floor & Back Office Proposal

**Status:** Adopted Architectural Blueprint  
**Date:** November 2026  
**Document Location:** Project Root (`OMNIX_COMMERCE_ARCHITECTURE_PROPOSAL.md`)  
**Companion Documents:** [`OMNIX_STOREFRONT_INTEGRATION.md`](./OMNIX_STOREFRONT_INTEGRATION.md), [`OMNIX_STOREFRONT_PROPOSAL.md`](../omnix-storefront/OMNIX_STOREFRONT_PROPOSAL.md)

---

## 1. Executive Summary & Design Philosophy

As Omnix expands from a personal cataloging system into an ecosystem supporting commercial selling (web showcase, eBay, Colnect, and physical coin/stamp fairs), it faces a classic software engineering hazard: **feature sprawl and application bloat**.

If a single desktop application attempts to simultaneously be a numismatic/philatelic catalog, an active physical inventory manager, an e-commerce shopping engine, a customer CRM, and a mail-order shipping fulfillment platform:
1. **Core Bloat:** Pure collectors (the 95% majority) are burdened with dense commercial menus, order management pipelines, and carrier settings they never use.
2. **Data & Privacy Hazards (GDPR):** Private customer PII (names, delivery addresses, emails, order receipts) contaminates collection backups and leaks onto mobile devices during portable synchronization.
3. **Operational Friction:** The physical realities of handling physical collectibles (safes, trays, scales, label printers) become conflated with digital catalog browsing.

To solve this cleanly, the Omnix ecosystem adopts the **Retail Triad Model**:

> **"The Stockroom, The Shop Floor, and The Back Office."**

```mermaid
flowchart LR
    subgraph S1 ["1. The Stockroom (Omnix Desktop & Companion)"]
        direction TB
        Catalog["Catalog Layer<br/>(Reference Items, Sets, Research)"]
        Stock["Active Inventory<br/>(Physical Stock in Hand: OWNED, FOR_SALE)"]
    end

    subgraph S2 ["2. The Shop Floor (Omnix Storefront)"]
        direction TB
        Showcase["Public Web Showcase<br/>(/item/[slug], /terms, /contact)"]
        Channels["Marketplace Channels<br/>(eBay, Colnect P2P, Direct Inquiry)"]
        Sentinel["24/7 Cloud Sentinel<br/>(Instant Sold Locking)"]
    end

    subgraph S3 ["3. The Back Office (Omnix Back Office)"]
        direction TB
        Fulfillment["Order Desk & Packing<br/>(Pick, Pack, Thermal Labels)"]
        CRM["Customer Address Book<br/>(Private, Local PII)"]
        Ledger["Sales & Tax Ledger<br/>(A4 Invoices, P&L Accounting)"]
    end

    S1 -->|Push Listing (Asking Price & Photos)| S2
    S2 -->|Pull Order Event (Sale Captured)| S3
    S3 -->|Liquidation Notice (Item Dispatched)| S1
```

Each part is a **separate, decoupled system communicating over clean contracts**. Omnix Desktop does not need a storefront to function; Storefront does not depend on Omnix to display items; Back Office operates independently as the seller’s local desk engine.

---

## 2. The Three System Boundaries

### 2.1. The Stockroom: Omnix Desktop (`omnix`)
* **Primary Role:** The definitive reference catalog and active physical stock repository.
* **Scope of Selling:**
  - Mark an owned copy as **`For Sale`** (`InventoryStatus.FOR_SALE`).
  - Configure target channel (`SHOWCASE`, `EBAY`, `COLNECT`), asking price, optional best-offer parameters, and seller description.
  - Publish listing via standard REST (`POST /api/v1/listings`).
  - Strict **Image Hygiene Guardrail:** Exclusively exports physical specimen photos (`inventory_item_image`), strictly excluding reference stock images to protect copyright.
  - Strict **Privacy Guardrail:** Sanitizes internal details before export, ensuring private buyer names, emails, and past order records are never leaked to public marketplaces.
  - Receives order alert notifications via a subtle bottom status bar pill (`Storefront: 1 sold`).
  - When notified of physical dispatch, cleanly retires the item from active `inventory_item` and records permanent financial realization/provenance.
* **Exclusions from Omnix:**
  - ❌ No customer address books or buyer CRM.
  - ❌ No order status pipelines (*Processing, Packed, Dispatched*).
  - ❌ No courier label printing or invoice generation.
  - ❌ No customer PII in collection database (`coins.db`).

### 2.2. The Shop Floor: Omnix Storefront (`omnix-storefront`)
* **Primary Role:** The 24/7 public-facing web window, customer showcase, and marketplace bridge.
* **Architecture:** Standalone SvelteKit application deployable for **£0/month** on Cloudflare Pages + D1 + R2 or self-hosted via Docker.
* **Scope:**
  - Public specimen viewer with high-resolution image zoom (`/item/[slug]`).
  - Store policy pages (`/terms`), seller introduction (`/about`), and general contact form (`/contact`).
  - Marketplace adapters: eBay Inventory API direct checkout, Colnect 0% fee peer-to-peer linking, and Direct Showcase purchase inquiries.
  - **24/7 Cloud Sentinel:** Catches incoming orders or webhooks (e.g., eBay `ITEM_SOLD`) at any hour of the day or night, immediately marks the item **`SOLD`** on the public web page (striking through the price and disabling checkout), preventing double-selling.
  - Dispatches immediate seller email alert (*"New Order #104: 1902 Sovereign (£485.00)"*).
  - Appends order events to its secure pull queue (`GET /api/v1/sync/updates`) for desktop retrieval.
* **Exclusions from Storefront:**
  - ❌ No complex back-office ERP or shipping carrier integration.
  - ❌ No permanent storage of historical customer financial ledgers.

### 2.3. The Back Office: Omnix Back Office (`omnix-backoffice`)
* **Primary Role:** The seller’s local desktop order desk, packing station, and fulfillment manager.
* **Architecture:** Dedicated, lightweight desktop companion application (built with Kotlin + Compose Multiplatform, sharing shared data models with Omnix).
* **Scope:**
  - **Order Desk:** Pulls new orders from Storefront or records manual phone/fair sales.
  - **Customer CRM:** Local customer address book (names, emails, phone numbers, delivery addresses, lifetime spend).
  - **Fulfillment & Hardware Integration:**
    - Direct USB/LAN thermal label printing (Dymo, Zebra, Brother) for Royal Mail, DHL, DPD, FedEx.
    - PDF packing slip and A4 invoice generation.
    - Tracking number recording.
  - **Single Action Dispatch:** Clicking **"Mark as Dispatched"**:
    1. Permanently archives the sale in local `sales.db`.
    2. Sends dispatch and tracking updates to the Storefront.
    3. Emits a liquidation event to Omnix Desktop to clear the physical item from active inventory.
* **Data Sovereignty:**
  - All customer PII and accounting ledgers live strictly in a local SQLite file (`sales.db` or `<catalog>_sales.db`) on the seller's private machine.
  - Zero customer data on cloud servers; zero customer data inside the personal collection catalog.

---

## 3. The 4-Stage Item Lifecycle

The transition from private collection to completed sale follows a disciplined 4-stage progression:

```
[ OWNED ] ──> [ FOR_SALE ] ──> [ RESERVED ] ──> [ DISPATCHED / SOLD ]
 (In Hand)     (Published)       (Locked)          (Liquidated)
```

| Lifecycle Stage | Physical Location | Omnix Desktop State (`coins.db`) | Storefront State (`omnix-storefront`) | Back Office State (`sales.db`) |
| :--- | :--- | :--- | :--- | :--- |
| **1. In Hand** | Sitting in tray, album, or safe. | `status = 'OWNED'` | Not listed. | None. |
| **2. Listed for Sale** | Still in seller's custody. | `status = 'FOR_SALE'` | `status = 'ACTIVE'`, live on showcase & eBay. | None. |
| **3. Reserved / Sold** | Still physically at seller's desk, awaiting packing. | `status = 'RESERVED'` (locked against double-selling). | `status = 'SOLD'` (price struck through, checkout disabled). | `order_status = 'PENDING'` (Awaiting packing & label). |
| **4. Dispatched** | Handed to Royal Mail / courier; left premises. | **Item deleted from active `inventory_item`**; provenance recorded. | Listing archived / ended. | `order_status = 'COMPLETED'` (Tracking recorded, archived in `sales.db`). |

---

## 4. End-to-End User Experience Walkthrough

### Step 1: Listing from Omnix Desktop
1. The collector opens **Omnix Desktop**, navigates to a *1902 Edward VII Gold Sovereign*, and switches status to **For Sale**.
2. On the Storefront tab, sets asking price to `£485.00`, enables Best Offer, and clicks **Publish Listing**.
3. Omnix verifies photo hashes, pushes the listing, and displays the live status pill: `Active on Showcase [View ↗]`.
4. Omnix’s listing task is complete.

### Step 2: The Sale Occurs Online
1. A buyer purchases the sovereign on the web showcase or eBay.
2. The Storefront instantly locks the web page to `SOLD` and dispatches an automated notification email to the seller’s phone:
   > *"💰 New Order #ORD-2026-104: 1902 Sovereign (£485.00) paid by Ken Smith."*
3. The seller is aware of the sale immediately, even if their computer is powered off.

### Step 3: Desktop Notification & Handoff
1. When the seller sits at their desk and launches Omnix Desktop, the bottom status bar sync pill lights up:
   > `🟠 Storefront: 1 sold • Ready to pack`
2. Clicking the pill displays an order summary with a direct action button:
   > **[Launch Back Office to Pack ↗]**

### Step 4: Fulfillment in Back Office
1. Omnix Back Office opens directly to `Order #ORD-2026-104`.
2. The seller clicks **Print Packing Slip & Label** (thermal label prints instantly).
3. The seller packages the coin from the tray, applies the label, clicks **Mark Dispatched**, and enters the tracking number.
4. Back Office writes the completed order to `sales.db`.

### Step 5: Automatic Stockroom Liquidation in Omnix
1. Omnix Desktop receives the dispatch notification.
2. The physical item is **automatically removed from active `inventory_item`** (physical inventory count and valuation decrease by 1).
3. On the abstract catalog entry for *1902 Sovereign*, permanent financial realization is recorded:
   > *"Sold on 01/11/2026 for £485.00 (Order #ORD-2026-104). Realized profit: +£85.00."*
4. **Zero customer PII is stored in Omnix's database.**

---

## 5. Platform Division: Desktop vs. Mobile (iPad / Android)

| Platform | Permitted Applications | Operational Focus |
| :--- | :--- | :--- |
| **Desktop / Laptop** (Linux, macOS, Windows) | **Omnix Desktop** + **Omnix Back Office** | **The Full Operational Hub:** Collection research, active inventory, valuation reports, order fulfillment, thermal label printing, and private customer CRM. |
| **Mobile / Tablet** (iPad, Android) | **Omnix Companion** only | **Portable Lookup at Fairs & Conventions:** Fast offline reference to check stock, verify catalog numbers, and log in-person cash sales. Zero customer PII or mail-order fulfillment overhead. |
| **Web Browser** | **Omnix Storefront** | **The 24/7 Shop Floor:** Public customer showcase and buyer inquiries. |

---

## 6. Architectural Guarantees & Avoided Anti-Patterns

1. **No Microservice Bloat:**
   The architecture strictly limits distributed boundaries to what physical geography requires (Local Machine $\leftrightarrow$ Public Cloud). The "Shop Floor" is a single deployable web service; the "Stockroom" and "Back Office" are modular desktop tools communicating locally.
2. **Zero Omnix Monolith Bloat:**
   Omnix Desktop never acquires order queues, customer address books, or shipping label drivers. It remains the fastest, cleanest collection catalog on the market.
3. **GDPR by Design:**
   Customer personal data is physically isolated in `sales.db` on the desktop. It is never synchronized to mobile companions, never backed up with personal collections, and never exposed on public cloud servers.
4. **Resilient Offline Work:**
   Sellers can catalog items, price collections, view sales history, and fulfill orders entirely offline without mandatory internet connectivity.
