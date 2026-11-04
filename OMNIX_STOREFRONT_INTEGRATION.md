# Omnix Desktop: Storefront Integration Specification

**Status:** Deferred to Post-v1 Release (Schema Frozen for v1)  
**Date:** October 2026  
**Target Module:** `shared/src/commonMain/kotlin/org/edranor/omnix/feature/storefront/`  
**Companion Documents:**  
- [`OMNIX_STOREFRONT_PROPOSAL.md`](../omnix-storefront/OMNIX_STOREFRONT_PROPOSAL.md) (Standalone `omnix-storefront` Web Service Specification)  
- [`BACKOFFICE_IMPLEMENTATION_PLAN.md`](../omnix-backoffice/BACKOFFICE_IMPLEMENTATION_PLAN.md) (`omnix-backoffice` Service & Commerce Operations Specification — supersedes Storefront CMS in `Omnix | Settings`)

---

## 1. Executive Summary & v1 Release Boundary

This document specifies how **Omnix Desktop** integrates as a client to the **Omnix Storefront** service (`omnix-storefront`) to publish inventory items for sale, manage storefront branding and policy pages, discover external store capabilities (eBay, Colnect, Web Showcase), and pull asynchronous sale/inquiry updates.

> [!IMPORTANT]
> **v1 Schema Freeze Decision:**  
> No storefront tables or columns will be added to Omnix prior to the **v1.0 release**.
> 1. **Core Readiness:** Omnix's existing `inventory_item` and `inventory_item_financial` tables already include all necessary sales primitives (`status IN ('FOR_SALE', 'SOLD')`, `sold_date`, `sold_to`, `sold_price`).
> 2. **Zero Speculation:** Deferring the desktop extension table until after the `omnix-storefront` SvelteKit service is built guarantees that the desktop schema reflects proven API contracts rather than guesswork.
> 3. **Zero-Risk Additive Upgrade:** Because Storefront metadata is stored in an isolated extension table (`inventory_item_storefront`), introducing it in Omnix v1.1+ requires **zero alterations** to existing user tables or queries.

---

## 2. Domain Mapping: What Gets Sold in Omnix?

Omnix separates abstract catalog definitions from physical copies:
* **`reference_item` (Catalog Layer):** The abstract collectible definition (e.g., *1902 Great Britain Edward VII Sovereign, KM# 805*).
* **`inventory_item` (Physical Copy):** The specific physical piece owned by the collector.

A collector sells a specific **`inventory_item`**. When assembling a `ListingPayload` for the Storefront API, Omnix combines data from both layers:

> [!WARNING]
> **Image Hygiene & Copyright Guardrail (`inventory_item_image` Only):**  
> Omnix separates reference stock images (`reference_item_image`, often downloaded from external catalogs for personal reference) from physical copy photos (`inventory_item_image`, taken by the collector of the actual item owned).  
> `StorefrontPayloadBuilder` must **exclusively export `inventory_item_image`** and never fall back to `reference_item_image`. This protects users from accidentally publishing third-party reference images to the public web and complies with marketplace rules (e.g. eBay's requirement that pre-owned collectibles show photos of the actual physical piece being sold).

```mermaid
flowchart LR
    subgraph CatalogLayer ["Catalog Layer (reference_item)"]
        RefTitle["title, issue_year, face_value"]
        RefCountry["country (code, name)"]
        RefCategory["category_schema (code)"]
        RefCodes["reference_item_publisher_code (KM, Spink, SG)"]
        RefSource["data_source_id + data_source_item_id (e.g. COLNECT #149823)"]
        RefDetails["details JSON (metal, weight, diameter, monarch)"]
    end

    subgraph InventoryLayer ["Physical Copy Layer (inventory_item)"]
        InvGrade["condition_grade (code, name)"]
        InvCert["inventory_item_certification (PCGS/NGC, cert_number)"]
        InvPhotos["inventory_item_image -> images (SHA-256 BLOBs)"]
        InvStore["inventory_item_storefront (asking_price, channel, best_offer)"]
    end

    CatalogLayer --> Builder["StorefrontPayloadBuilder"]
    InventoryLayer --> Builder
    Builder -->|POST /api/v1/listings| StorefrontAPI["omnix-storefront API"]
```

---

## 3. Database Schema Additions (Post-v1)

### 1. Existing Native Columns Leveraged (No Changes Needed)
In [`Collectibles.sq`](file:///home/robert/IdeaProjects/omnix/shared/src/commonMain/sqldelight/org/edranor/omnix/database/Collectibles.sq):
* `inventory_item.status`: Already supports `'OWNED'`, `'FOR_SALE'`, and `'SOLD'`.
* `inventory_item`: Already has `sold_date`, `sold_date_num`, `sold_to`, and `disposition_notes`.
* `inventory_item_financial`: Already has `sold_price`, `currency`, `purchase_price`, and `cost_additional`.
* `images`: Already keys all image binaries by their **SHA-256 `hash`**, matching the Storefront's content-addressed deduplication endpoint (`/api/v1/images/check`).

### 2. New Extension Table: `Storefront.sq`
Following the modular pattern of `inventory_item_financial` and `inventory_item_certification`, a dedicated SQLDelight file (`shared/src/commonMain/sqldelight/org/edranor/omnix/database/Storefront.sq`) will be added in Omnix v1.1+:

```sql
CREATE TABLE IF NOT EXISTS inventory_item_storefront (
    inventory_item_id TEXT PRIMARY KEY REFERENCES inventory_item(id) ON DELETE CASCADE,
    storefront_listing_id TEXT,            -- Remote ID assigned by omnix-storefront (e.g. lst_01J9...)
    target_channel TEXT NOT NULL DEFAULT 'SHOWCASE' CHECK (target_channel IN ('SHOWCASE', 'EBAY', 'COLNECT')),
    external_listing_id TEXT,              -- Marketplace ID (e.g. eBay Item #123456789012)
    external_listing_url TEXT,             -- Direct URL to live external listing
    showcase_url TEXT,                     -- Direct URL on public showcase
    listing_status TEXT NOT NULL DEFAULT 'DRAFT' CHECK (listing_status IN ('DRAFT', 'ACTIVE', 'SOLD', 'ENDED', 'ERROR')),
    asking_price REAL CHECK (asking_price IS NULL OR asking_price >= 0),
    currency TEXT NOT NULL DEFAULT 'GBP',
    allow_best_offer INTEGER NOT NULL DEFAULT 0 CHECK (allow_best_offer IN (0, 1)),
    auto_accept_price REAL,
    minimum_offer_price REAL,
    listing_title_override TEXT,           -- Optional custom marketplace title
    seller_notes TEXT,                     -- Public description notes for buyers
    last_error_message TEXT,               -- Populated if LISTING_ERROR event received
    last_synced_at TEXT,
    created_at TEXT DEFAULT CURRENT_TIMESTAMP,
    updated_at TEXT DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_storefront_status ON inventory_item_storefront(listing_status);
CREATE INDEX IF NOT EXISTS idx_storefront_ext_id ON inventory_item_storefront(external_listing_id);
```

### 3. Settings & Sync Cursor Keys
Stored in the existing `SettingsRepository` / `DatabaseSettingsRepository`:
* `storefront.url`: Base URL of the user's `omnix-storefront` instance (e.g. `https://coins.example.co.uk`).
* `storefront.api_token`: Bearer token (`omnix_sk_...`).
* `storefront.sync_interval_minutes`: Integer (`0` = Off, `5`, `15`, `30`, `60`).
* `storefront.last_sync_cursor`: Last acknowledged ULID event cursor (e.g. `evt_01J90045`).
* `storefront.capabilities_cache_json`: Cached JSON from `GET /api/v1/adapters/capabilities`.

### 4. Migration Safety
In [`DatabaseMigrationManager.kt`](file:///home/robert/IdeaProjects/omnix/shared/src/commonMain/kotlin/org/edranor/omnix/database/DatabaseMigrationManager.kt), `ensureStorefrontSchemaExists(driver)` will execute the `CREATE TABLE IF NOT EXISTS` statement on startup. Existing user catalogs upgrade in place without touching a single existing table.

---

## 4. Client Sync Architecture & Kotlin Models

### Three-Trigger Outbound Polling Worker (`StorefrontSyncOrchestrator`)
Because Omnix Desktop runs behind NAT/firewalls and cannot accept incoming webhooks from the internet, all synchronization is outbound from Omnix Desktop:

1. **On Startup:** Triggered once after database initialization if `storefront.url` is configured. Fetches fresh `StoreCapabilities` and pulls any `sync/updates` that occurred while the PC was off.
2. **On Configurable Interval:** A background coroutine (`viewModelScope` / application scope) that wakes up every `N` minutes (`delay(intervalMinutes.minutes)`) to poll `GET /api/v1/sync/updates?since={cursor}`.
3. **On Demand ("Sync Now"):** Triggered manually by the user via the status bar sync indicator or before editing/withdrawing a listing.

### Automated Event Reconciliation
When `GET /api/v1/sync/updates` returns events, `StorefrontSyncOrchestrator` processes them inside a single SQLite transaction before calling `POST /api/v1/sync/ack`:

| Event Type | Local Database Action in Omnix | UI Notification |
| :--- | :--- | :--- |
| `ITEM_SOLD` | 1. `UPDATE inventory_item SET status = 'SOLD', sold_date = event.date, sold_to = event.buyerHandle`<br/>2. `UPDATE inventory_item_financial SET sold_price = event.soldPrice, currency = event.currency`<br/>3. `UPDATE inventory_item_storefront SET listing_status = 'SOLD'` | Toast & Notification Drawer:<br/>*"1902 Sovereign sold on eBay for £470.00. Inventory updated."* |
| `INQUIRY_RECEIVED` | If `inventoryItemId != null`, append buyer inquiry note to `inventory_item_note` with sender name, email, and message. Always surface in the Storefront Inquiries inbox/drawer (including general inquiries submitted via `/contact` where `inventoryItemId == null`). | Toast & Notification Drawer:<br/>*"New inquiry from Arthur Pendelton on 1902 Sovereign"* (or *"New general contact inquiry from Arthur Pendelton"*). |
| `LISTING_ERROR` | `UPDATE inventory_item_storefront SET listing_status = 'ERROR', last_error_message = event.error` | Warning badge on item & toast alert. |

### Kotlin Domain Contracts (`feature/storefront/domain/`)

```kotlin
package org.edranor.omnix.feature.storefront.domain

import kotlinx.serialization.Serializable

@Serializable
enum class ListingFormat { FIXED_PRICE, BEST_OFFER, AUCTION }

@Serializable
enum class StoreFeature {
    AUTO_DELIST_ON_SOLD,
    OFFERS_ENABLED,
    BUYER_INQUIRY,
    CATALOG_TIED_LISTING,
    SWAP_ENABLED,
}

@Serializable
data class ImagePolicy(
    val maxPhotos: Int,
    val maxFileSizeBytes: Long,
    val allowedMimeTypes: List<String>,
)

@Serializable
data class AttributeRequirement(
    val key: String,
    val label: String,
    val categoryCodes: List<String>,
    val required: Boolean,
)

@Serializable
data class StoreCapabilities(
    val adapterId: String,
    val displayName: String,
    val isConfigured: Boolean,
    val listingFormats: Set<ListingFormat>,
    val imagePolicy: ImagePolicy,
    val descriptionFormat: String,
    val supportedCurrencies: Set<String>,
    val features: Set<StoreFeature>,
    val requiredDataSource: String? = null,
    val requiredItemSpecifics: List<AttributeRequirement> = emptyList(),
)

@Serializable
data class StorefrontBranding(
    val storeName: String,
    val tagline: String = "",
    val logoImageHash: String? = null,
    val heroBannerImageHash: String? = null,
    val themePreset: String = "HERITAGE_GOLD",
    val accentColorHex: String = "#B45309",
)

@Serializable
data class StorefrontContactPage(
    val headline: String = "Contact the Seller",
    val bodyMarkdown: String = "",
    val publicEmail: String? = null,
    val locationSummary: String? = null,
    val enableGeneralInquiryForm: Boolean = true,
)

@Serializable
data class StorefrontTermsPage(
    val headline: String = "Terms & Conditions of Sale",
    val termsMarkdown: String = "",
    val shippingAndReturnsMarkdown: String = "",
    val requireTermsAcknowledgementOnInquiry: Boolean = true,
)

@Serializable
data class StorefrontConfigPayload(
    val branding: StorefrontBranding,
    val contactPage: StorefrontContactPage,
    val termsPage: StorefrontTermsPage,
)
```

---

## 5. Omnix Desktop UI & UX Flow

### 1. Settings -> Storefront & Channels Tab (`SettingsStorefrontTab.kt`)
* **Connection & Sync Controls:**
  * Storefront Base URL and API Bearer Token.
  * **"Test Connection & Refresh Capabilities" Button:** Calls `/api/v1/health` and `/api/v1/adapters/capabilities`, displaying which adapters are configured and active on the server (e.g., `🔒 Omnix Storefront Showcase (Mandatory)`, `✅ eBay UK`, `⚪ Colnect (Not Configured)`).
  * **Sync Interval Dropdown:** `[Manual Only, Every 5 mins, Every 15 mins (Recommended), Every 30 mins, Every 60 mins]`.
* **Storefront Branding, Terms & Conditions, and Contact Editor (`PUT /api/v1/storefront`):**
  * **Branding Section:** Configure **Store Name**, **Tagline**, **Logo / Banner Image** (uploaded via content-addressed `/api/v1/images`), and **Theme Preset / Accent Colour**. Includes a read-only preview note indicating that **Omnix Storefront co-branding** (*"Omnix Storefront"* / *"Powered by Omnix Storefront"*) is mandatory and always displayed on the storefront.
  * **Terms & Conditions (`/terms`) Editor:** Markdown editor (pre-seeded with a collector's starter template) for customising Terms of Sale, Authenticity Guarantees, Grading Standards, and Insured Shipping & Returns policies, plus a toggle for *"Require buyers to acknowledge Terms & Conditions before sending an inquiry"*.
  * **Contact Page (`/contact`) Editor:** Markdown editor for seller introduction, trade association memberships, coin/stamp fair schedules, public contact details, and a toggle to enable the general collector inquiry form.
  * **"Publish Storefront Settings" Button:** Uploads any changed logo/banner hashes and pushes `StorefrontConfigPayload` to `PUT /api/v1/storefront`.

### 2. Status Bar Sync Pill
* Positioned in the bottom/top bar when Storefront is enabled.
* Displays *"Storefront: Synced 4m ago"* (or badge count if new inquiries/sales arrived) with a one-click **"Sync Now"** icon.

### 3. Inventory Item Editor: "Storefront" Panel
Driven dynamically by the cached `StoreCapabilities`:
* **Mandatory Omnix Storefront + Optional External Checkout Channel:**
  * `[✓] Publish to Omnix Storefront Web Showcase` *(Mandatory — locked on for all published listings)*
  * **External Transactional Channel (Single Active Channel):**
    * `(o) Direct Showcase Inquiry Only (No External Marketplace)`
    * `( ) eBay` *(disabled if `isConfigured == false`)*
    * `( ) Colnect Marketplace` *(automatically checks if `reference_item.data_source_id == "COLNECT"` because `requiredDataSource == "COLNECT"`)*
* **Dynamic Pricing & Offer Controls:**
  * Asking Price & Currency (restricted to `capabilities.supportedCurrencies`).
  * If `StoreFeature.OFFERS_ENABLED` is present in the selected channel's capabilities: shows *"Allow Best Offer"*, *"Auto-Accept Price"*, and *"Minimum Offer Price"*.
* **Pre-Flight Validation Banner:**
  * Checks image count against `capabilities.imagePolicy.maxPhotos` and verifies any `requiredItemSpecifics` before enabling the **"Publish Listing"** button.
* **Live Links & Actions:**
  * Once active, displays clickable external links (*"View on Storefront"*, *"View on eBay #123456789012"*), **"Update Listing"**, and **"Withdraw / End Listing"**.

---

## 6. Post-v1 Implementation Checklist

- [x] **Step 1: Database & Migration**
  - Create `shared/src/commonMain/sqldelight/org/edranor/omnix/database/Storefront.sq`.
  - Add `ensureStorefrontSchemaExists(driver)` in `DatabaseMigrationManager.kt`.
  - Write unit tests in `DatabaseSchemaTest.kt` verifying additive table creation.
- [x] **Step 2: API Client & Payload Builder**
  - Implement `StorefrontPayloadBuilder` (combining `ReferenceItemModel` + `InventoryItemModel`) with unit tests.
  - Implement `StorefrontApiClient` using Ktor client (handling SHA-256 image deduplication `/api/v1/images/check` + `/api/v1/listings` + `/api/v1/storefront`).
- [x] **Step 3: Sync Orchestrator & Sale Reconciliation**
  - Implement `StorefrontSyncOrchestrator` supporting Startup, Interval, and On-Demand triggers.
  - Write unit tests verifying that `ITEM_SOLD` events transition `InventoryItemModel` to `SOLD` and populate `FinancialDetails.soldPrice`.
- [x] **Step 4: Compose UI**
  - Add `SettingsStorefrontTab.kt` in Settings screen.
  - Add Storefront listing panel to the Inventory Item edit dialog/screen.
  - Add status bar sync indicator and notification toast handler.
