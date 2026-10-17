# Omnix Mobile Sync Proposal & Architecture Blueprint

**Document Version:** 2.3  
**Initial Draft:** September 7, 2026  
**Last Updated:** October 17, 2026 (Updated to formalize the Dual iPad Strategy: Standalone Companion App + In-App Companion Mode)  
**Status:** Approved Architecture & Implementation Plan  

---

## 1. Executive Summary

This proposal defines the synchronization architecture connecting the **Omnix Desktop Application** with its mobile ecosystem: both the **Full Omnix on iPad** (Tablet Workstation) and the **Omnix Companion** (available as a standalone app on iPhone, iPad, and Android).

The primary mission is to empower collectors with high-performance, **offline-first** portability across devices:
1. **Full Omnix on iPad (Tablet Workstation):** A spacious, touch-native catalog and collection workspace for home study, club meetings, and portable cataloging. Retains multi-column browsing, detailed item inspection, and in-process QuickJS data imports with custom JavaScript data cleansing (`cleanItem`). In addition, it includes a one-tap **"Companion Mode" toggle** in its top bar to instantly switch into a distraction-free bourse lookup interface using the existing local database.
2. **Omnix Companion (Standalone App for iPad, iPhone & Android):** A dedicated, lightweight companion app. Ideal for collectors who keep their master database on a desktop PC and want a fast, focused companion on their mobile device (phone or iPad) without the heavier catalog-authoring footprint. Focuses on instant *"Do I own this?"* checks, want lists, condition verification, and quick field acquisition logging with camera specimen capture.

Both targets leverage the exact same underlying synchronization architecture:
* An embedded local HTTP API server (`JvmEmbeddedApiServer`) running natively on the desktop.
* Atomic, non-blocking database snapshotting via SQLite's `VACUUM INTO`.
* In-app QR code pairing infrastructure (`QrCodeGenerator` via ZXing) for zero-configuration Wi-Fi sync.
* Content-addressed image storage in SQLite (SHA-256 hash deduplication in the `images` table).
* Shared Kotlin Multiplatform (KMP) data, domain, and networking layers (`ktor-client`) across Desktop, iPadOS, iOS, and Android.

---

## 2. Three-Tier Ecosystem & Dual iPad Strategy

Omnix adopts an intentional, three-tier device model tailored to screen geometry, user context, and platform capabilities:

```mermaid
flowchart TD
    subgraph Tier1["Tier 1: Desktop Master Workstation"]
        D_UI["Multi-window Compose Desktop"]
        D_Pub["Album Page Visual Editor & PDF Compiler"]
        D_Ext["External Python Plugins & Tool Launcher"]
        D_SRV["JvmEmbeddedApiServer (Port 8765)"]
    end

    subgraph Tier2["Tier 2: Full Omnix on iPad (Tablet Workstation)"]
        IP_UI["Spacious Multi-Column Tablet UI"]
        IP_Cat["Full Catalog & Inventory Management"]
        IP_QJS["QuickJS CSV Import + cleanItem Cleansing"]
        IP_Mode["In-App 'Companion Mode' Toggle"]
        IP_Sync["Wi-Fi Sync (Full Snapshot & Deltas)"]
    end

    subgraph Tier3["Tier 3: Omnix Companion (Standalone App: iPad, iPhone, Android)"]
        C_UI["4-Tab Bourse Shell (Catalog, Want List, Camera, Sync)"]
        C_Look["Rapid Bourse Lookups & Want Lists"]
        C_Cam["Camera Specimen Capture & Visual Search"]
        C_Sync["Wi-Fi Sync (Scan & Go)"]
    end

    D_SRV <==>|Local Wi-Fi Sync| IP_Sync
    D_SRV <==>|Local Wi-Fi Sync| C_Sync
    IP_Sync <-.->|Peer / Hotspot Sync| C_Sync
```

### The Dual iPad Strategy: Flexibility for All Users

On iPad, collectors have two seamless options depending on their personal workflow:

1. **Option A: Full Omnix with Built-in "Companion Mode" (All-in-One)**
   * The user installs **Omnix** on their iPad.
   * At home or in club meetings, they use the full tablet workspace: multi-column catalog tree, inventory grids, schema editors, and QuickJS imports.
   * When walking around a bourse or auction, tapping the **"Companion Mode" (Phone icon)** in the top bar switches the interface into the distraction-free 4-tab companion view.
   * **Key Advantage:** Operates on the exact same local SQLite database—zero syncing required between two apps on the same physical iPad!

2. **Option B: Standalone "Omnix Companion" App on iPad**
   * The user installs the standalone **Omnix Companion** on their iPad.
   * Designed for users whose desktop PC is their sole collection master. They want their iPad to serve strictly as a lightweight, fast lookup device at shows without the heavier authoring UI.
   * Syncs with Desktop via QR code pairing over Wi-Fi just like the phone companion.

### Feature Scope Comparison

| Capability | Desktop (Master Workstation) | Full Omnix on iPad (Tablet) | Omnix Companion (iPad / Phone) |
| :--- | :---: | :---: | :---: |
| **Primary Form Factor** | Multi-monitor / Mouse & Keyboard | 10–13" Touch Tablet (iPadOS) | 10–13" Tablet or 6" Phone |
| **Catalog Browsing & Search** | Full multi-column view & filters | Spacious touch list & gallery view | Compact list with rapid filter chips |
| **High-Res Reference Images** | Full-screen gallery & side-by-side | Full-screen pinch-to-zoom viewer | Full-screen pinch-to-zoom viewer |
| **Inventory & Want Lists** | Advanced tabular tracking & valuations | Comprehensive copy & grading management | Instant *"Do I own this?"* lookup & want list checks |
| **Field Acquisition Logging** | Full dialog forms & bulk imports | Complete item & specimen creation forms | Quick log: price, condition, dealer, & camera photo |
| **Specimen Camera Capture** | Web bridge receiver & webcam input | Native iPad camera capture | Native device camera capture |
| **Data Import & Cleansing** | QuickJS CSV + JS `cleanItem` + Python | QuickJS CSV + JS `cleanItem` (in-process) | **Out of Scope** (Synced from Desktop/iPad) |
| **Album Page Visual Editor** | Interactive visual editor & grid aligner | **Out of Scope** | **Out of Scope** |
| **Direct PDF Generation** | Native PDF generator & metric fonts | **Out of Scope** | **Out of Scope** |
| **AlbumEasy & Page DSL** | Compiler, previewer, & template editor | **Out of Scope** | **Out of Scope** |
| **Companion Mode Toggle** | N/A | **Yes** (1-tap switch in top bar) | Always in Companion Mode |
| **Database Workspace Admin** | Multi-DB directory management & backups | Workspace switch & sync receiver | Automatic sync receiver & local replica |

### Mobile Shells: Tablet vs. Phone

1. **Full iPad Shell (with Companion Toggle):**
   * Leverages generous screen real estate with adaptive split-pane layouts (Category/Country tree on the left, responsive item card grid or table on the right).
   * Detailed inspector panels for full reference metadata, dynamic attributes, and copy-specific specimen notes.
   * Includes the **Settings > Importers** panel and **Import Data...** flow for running in-process QuickJS imports with `cleanItem(item)` data cleansing directly on iPad.
   * Top bar toggle smoothly transitions into the 4-tab Companion Shell and back.

2. **Omnix Companion Shell (Phone & Tablet):**
   * Optimized for fast, single-handed or tablet bourse navigation via a 4-tab bottom navigation bar:
     * 🔍 **Catalog Tab:** Rapid search by Country $\rightarrow$ Section $\rightarrow$ Year $\rightarrow$ Code (SG, Scott, Michel) with zoomable reference photos.
     * 📋 **Inventory & Want List Tab:** Instant bourse check: *"Do I already have this stamp, in what condition, and what did I pay?"* with one-tap purchase logging.
     * 📷 **Camera / Visual Search Tab:** Match unidentified stamps using on-device visual similarity; snap specimen photos directly into local storage.
     * 🔄 **Sync Tab:** Status dashboard showing last sync time, item counts, and a **"Scan & Sync"** button that pairs with desktop over Wi-Fi.

## 3. Current Architecture & Technical Foundations

Understanding the current codebase state is essential for designing the sync pipeline:

| Subsystem | Desktop Implementation | Mobile Implementation | Sync Implications |
| :--- | :--- | :--- | :--- |
| **Database Engine** | SQLite via SQLDelight `JdbcSqliteDriver` | SQLite via SQLDelight `AndroidSqliteDriver` (Android) & `NativeSqliteDriver` (iOS) | Both platforms run identical SQLDelight schemas and tables. The `.db` file format is 100% binary compatible across platforms. |
| **Database Workspace** | Multi-database support (`~/Documents/Omnix/Data/Databases/`), dynamic switching via `SettingsRepository` & `AppOrchestrator` | Single active database file (`omnix.db`) in internal app storage | The sync protocol identifies which database is being synced and allows switching databases on mobile if the collector maintains multiple collections. |
| **Journal Mode** | `PRAGMA journal_mode = WAL;` (Write-Ahead Logging) | Standard SQLite WAL / rollback journal | Direct file copying while the desktop database is open will corrupt or omit uncommitted WAL frames. Must use transactional snapshotting (`VACUUM INTO`). |
| **Image Storage** | Content-addressed binary BLOBs in the SQLite `images` table (`hash TEXT PRIMARY KEY, image_data BLOB NOT NULL`) | Same SQLDelight `images` table | Images travel inside the database itself. Syncing the database naturally syncs all imagery without loose file management. |
| **Embedded Server** | `JvmEmbeddedApiServer` using JVM `com.sun.net.httpserver.HttpServer` on port `8765` (configurable) | Client only | No heavy third-party server framework is needed on desktop; the lightweight native server is already active and tested. |
| **Networking Client** | Native JVM | Ktor Client (`ktor-client-core` in `commonMain`, `ktor-client-okhttp` in `androidMain`, `ktor-client-darwin` in `iosMain`) | Ktor Client is already configured in the shared build and ready to consume desktop sync endpoints. |
| **Pairing & QR** | `QrCodeGenerator` (ZXing core `3.5.3`), `MobileCameraDialog` | Camera / QR scanner | QR generation is already implemented and shared. |
| **Entity Keys** | Universally Unique Identifiers (UUID strings) | Universally Unique Identifiers (UUID strings) | Eliminates auto-increment ID collision risks during two-way merges. |

---

## 4. Core Sync Topologies

We consider three transport strategies, with a clear focus on the Omnix-native peer-to-peer approach.

```mermaid
flowchart TD
    subgraph Desktop["Omnix Desktop (Master Workspace)"]
        DB[("SQLite Database<br/>(WAL Mode)")]
        Vac["Snapshot Engine<br/>(VACUUM INTO)"]
        Server["JvmEmbeddedApiServer<br/>(Port 8765)"]
        QR["QR Code Pairing<br/>(One-Time Token)"]
        DB --> Vac
        Vac --> Server
        QR -. Provides IP & Token .-> Server
    end

    subgraph Transport["Transport Layer"]
        Wifi["Local Wi-Fi / Hotspot<br/>(Direct HTTP Transfer)"]
        Cloud["Cloud Folder / Drive<br/>(Encrypted File Export)"]
        USB["Manual File / USB<br/>(SAF / Document Picker)"]
    end

    subgraph Mobile["Mobile Clients (iPadOS & Android/iOS)"]
        Scanner["Camera QR Scanner"]
        Client["Ktor HTTP Client"]
        MDB[("Mobile SQLite DB<br/>(Internal Storage)")]
        Scanner --> Client
        Client --> MDB
    end

    Server <==>|Primary: Fast & Private| Wifi <==> Client
    Vac -.->|Secondary: Asynchronous| Cloud -.-> MDB
    Vac -.->|Fallback: Offline Cable / AirDrop| USB -.-> MDB
```

### Strategy A: Direct Local Wi-Fi Sync (Primary / Omnix-Native)
The primary and recommended approach. The desktop and mobile companion communicate directly over the local network (home Wi-Fi or mobile phone hotspot).

* **How It Works:**
  1. User opens **Settings > Mobile Sync** (or clicks a "Sync to Mobile" action in the desktop toolbar).
  2. The desktop prepares a consistent snapshot of the active database using SQLite's `VACUUM INTO` command into a temporary staging file.
  3. The desktop displays a pairing QR code containing the server's LAN IP, port, and a cryptographically secure, short-lived session token (e.g. `http://192.168.1.100:8765/api/sync?token=a8f9c1...&db=stamps.db`).
  4. The user taps **Scan & Sync** in the Omnix mobile companion.
  5. The mobile companion connects over HTTP using Ktor Client, streams the database snapshot with progress reporting, performs integrity verification, and swaps the active database connection.
* **Pros:**
  * **Blazing Fast:** 50–200 MB databases with high-res stamp images transfer in seconds over local Wi-Fi.
  * **Zero Cloud Dependence & Total Privacy:** No Google/Dropbox account required, no third-party API keys, and no risk of credentials expiring.
  * **Zero Storage Cost:** Avoids cloud quota consumption for image-heavy databases.
* **Cons:** Requires both devices to be on the same local network during the initial sync before leaving for an event.

### Strategy B: Cloud Storage & Folder Sync (Secondary / Remote Fallback)
A cloud storage provider (Google Drive, iCloud Drive, Nextcloud, or Dropbox) serves as an asynchronous file repository.

* **How It Works:**
  1. Desktop exports an automated backup snapshot into the user's local cloud sync directory.
  2. The desktop cloud client synchronizes the file to the cloud.
  3. The mobile companion accesses the file either via native OS Storage Access Framework (SAF on Android / Document Picker on iOS) or direct cloud REST APIs.
* **Pros:** Allows updating the mobile companion remotely if the collector forgot to sync at home and has cellular connectivity at the fair.
* **Cons:** Cloud API OAuth token management, upload/download latency, and mobile data usage.

### Strategy C: Manual File Transfer (Offline Fallback)
Direct file import/export using USB connection, SD card, or AirDrop.
* Omnix desktop exports the database via **File > Backup / Export Database**.
* Mobile companion uses Android SAF / iOS Files to import the `.db` file directly.

---

## 5. Technical Specifications & Architecture

### 5.1 Database Consistency: Overcoming SQLite WAL Locking
In desktop Omnix, SQLite runs with `PRAGMA journal_mode = WAL;`. Directly copying or serving the raw `.db` file while queries are executing can result in missing transactions from `omnix.db-wal` or serving corrupted data.

**The Solution: Atomic Snapshotting via `VACUUM INTO`**
Before serving a sync request, `AppOrchestrator` executes:
```sql
VACUUM INTO '/tmp/omnix_sync_snapshot_<timestamp>.db';
```
* **Atomicity:** SQLite creates a clean, fully checkpointed, single-file snapshot without requiring WAL auxiliary files.
* **Compaction:** `VACUUM` removes fragmented pages and deleted space, minimizing download size over the network.
* **Non-blocking:** The main desktop UI remains fully responsive; read and write operations continue unhindered.

### 5.2 Security & Authentication
Because `JvmEmbeddedApiServer` binds to `0.0.0.0` (all network interfaces) to permit mobile LAN access, unauthenticated endpoints could allow unauthorized devices on a shared network to download personal collection data.

* **Pairing Protocol:**
  1. Desktop generates an ephemeral 128-bit random pairing token (`pairingToken`) valid for 5 minutes.
  2. Desktop encodes the token into the QR code:
     `http://<LAN_IP>:<PORT>/api/sync/download?token=<TOKEN>&db=<DB_NAME>`
  3. `JvmEmbeddedApiServer` validates the token before streaming the payload and revokes it immediately upon completed transfer or expiry.
  4. Header verification (`X-Omnix-Device-Id`, `X-Omnix-Client-Version`) ensures compatibility.

### 5.3 Image Handling Strategy

Because Omnix stores images in the `images` table as content-addressed BLOBs, databases can reach hundreds of megabytes.

We adopt a two-tier approach:

1. **Full Snapshot Mode (Default):**
   * Transmits the entire `.db` file including the `images` table.
   * Simple, atomic, and guarantees 100% offline image availability immediately.
   * GZIP compression on the HTTP stream typically reduces the transfer footprint by 30–50%.
2. **Selective / Incremental Image Fetching (Optional Optimization for Large Databases):**
   * If a collection exceeds 500 MB, the desktop can produce a "lean" snapshot (excluding large image BLOBs).
   * The mobile companion queries `GET /api/sync/missing-images` with a list of missing hashes, and fetches images incrementally on-demand or during an overnight background sync.

### 5.4 Two-Way Synchronization & Conflict Resolution

Syncing is divided into two distinct interaction modes:

```
[Desktop Master]  --- (Full Snapshot / Catalog Push) --->  [iPad Tablet / Phone Companion]
[Desktop Master]  <-- (Acquisitions, Edits & Deltas) ----  [iPad Tablet / Phone Companion]
```

#### Mode 1: Desktop to Mobile (Replica Provisioning)
* **Semantics:** Desktop acts as the baseline source of truth for reference data, catalog classifications, album page sets, and initial inventory.
* **Mechanism:** The mobile client (iPad or Phone) replaces or updates its local database copy with the incoming atomic snapshot (`VACUUM INTO`).

#### Mode 2: Mobile to Desktop (Field & Tablet Delta Merge)
Collectors make changes across both types of mobile devices while away from their desktop:
* **On Phone Companion (Bourses & Auctions):**
  * Adding new `inventory_item` records (field purchases made at dealer tables).
  * Capturing specimen photos via camera (`inventory_item_image` + `images` BLOBs).
  * Updating status on want list items (marking items as acquired).
  * Adding quick notes to `reference_item_note`.
* **On iPad Extension (Study & Cataloging):**
  * All phone actions above, plus:
  * Ingesting new catalog CSVs via in-process QuickJS imports (using custom `cleanItem` cleansing hooks).
  * Entering detailed specimen grading, centering, and condition notes.
  * Creating or modifying custom catalog reference items and variants.

**Conflict-Free Delta Protocol:**
1. Omnix entities use UUID keys (`id = UUID.randomUUID().toString()`), eliminating primary key collisions between desktop, iPad, and phone.
2. Mobile clients record transactions in a local `sync_delta_log` table:
   * Action type (`INSERT`, `UPDATE`, `DELETE`)
   * Entity type (`inventory_item`, `inventory_item_image`, `images`, `reference_item`, `reference_item_note`, `catalog_code`)
   * Timestamp & serialized JSON payload
3. When the collector returns home and connects to Wi-Fi:
   * iPad or Phone pushes the delta batch to `POST /api/sync/merge-deltas`.
   * Desktop applies the delta transactionally inside a single SQLite transaction and notifies open UI components via `AppEventBus`.

---

## 6. REST API Endpoints Specification

These endpoints will be added to the existing `JvmEmbeddedApiServer`:

### `GET /api/sync/info`
Returns server capabilities, available databases, active database name, schema version, and sync status.
* **Response (JSON):**
  ```json
  {
    "status": "READY",
    "activeDatabase": "stamps.db",
    "availableDatabases": ["stamps.db", "coins.db"],
    "schemaVersion": 7,
    "appVersion": "0.9.0-beta.1",
    "itemCount": 4210,
    "inventoryCount": 1850,
    "databaseSizeBytes": 84521000
  }
  ```

### `GET /api/sync/download`
Streams the consistent database snapshot to the mobile companion.
* **Query Parameters:**
  * `token`: The ephemeral pairing token from the QR code.
  * `db`: (Optional) The specific database name to download (defaults to active).
  * `includeImages`: `true` (default) or `false` for lean snapshot.
* **Headers:**
  * `Content-Type`: `application/x-sqlite3` (or `application/gzip` if compressed).
  * `Content-Disposition`: `attachment; filename="stamps.db"`.
  * `X-Omnix-Database-Hash`: SHA-256 checksum of the prepared snapshot for integrity verification.

### `POST /api/sync/merge-deltas`
Uploads mobile field acquisitions back to the desktop master.
* **Request Body (JSON):**
  ```json
  {
    "token": "pairing_token_here",
    "deviceId": "pixel-8-pro",
    "timestamp": "2026-10-17T14:30:00Z",
    "inventoryAdditions": [...],
    "newImages": [
      {
        "hash": "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
        "base64Data": "..."
      }
    ],
    "notes": [...]
  }
  ```
* **Response (JSON):**
  ```json
  {
    "success": true,
    "mergedRecords": 14,
    "message": "Field acquisitions successfully imported."
  }
  ```

---

## 7. Phased Implementation Roadmap

```mermaid
gantt
    title Omnix Mobile Companion & Sync Roadmap
    dateFormat  YYYY-MM-DD
    section Phase 1: MVP Snapshot
    VACUUM Snapshot Engine             :done, 2026-10-20, 3d
    GET /api/sync/download Endpoint     :done, 2026-10-23, 2d
    Desktop Pairing QR Dialog           :active, 2026-10-25, 3d
    Mobile Ktor Download & DB Swap      :2026-10-28, 4d
    section Phase 2: Companion Shell
    Mobile Bottom Navigation Shell      :2026-11-02, 3d
    Catalog & Want List Touch Views     :2026-11-05, 4d
    Mobile Sync Tab & QR Scanner        :2026-11-09, 3d
    section Phase 3: Field Acquisitions
    Mobile Delta Tracker Table          :2026-11-14, 4d
    POST /api/sync/merge-deltas Engine  :2026-11-18, 5d
    Desktop Acquisition Merge Review    :2026-11-23, 3d
    section Phase 4: Discovery & Automation
    mDNS / Network Service Discovery    :2026-11-28, 4d
    Auto-Prompt Sync on Home Wi-Fi      :2026-12-02, 3d
```

### Phase 1: One-Way Desktop-to-Mobile Snapshot (The MVP)
* **Goal:** Enable a user to scan a QR code on their desktop screen and pull their entire collection (catalog, want list, images) to their iPad or Android/iOS phone.
* **Deliverables:**
  * Implement `VACUUM INTO` snapshot helper in `AppOrchestrator`.
  * Add `/api/sync/download` and `/api/sync/info` to `JvmEmbeddedApiServer`.
  * Extend `MobileCameraDialog` or create dedicated `MobileSyncDialog` displaying the pairing QR code.
  * In `shared` (iOS/iPadOS & Android), build a `SyncScreen` with a QR scanner and a download worker that streams the DB into place and swaps the connection.

### Phase 2: Distinct Mobile Shells (Phone Companion & iPad Extension)
* **Goal:** Polish the user experience according to form factor: provide the dedicated 4-tab mobile shell for phones, while refining the spacious multi-column adaptive layout for iPad.
* **Deliverables:**
  * Implement `MobileCompanionApp` composable with Material 3 Bottom Navigation bar for phones.
  * Adapt `CatalogScreen` and `InventoryListScreen` for compact vertical viewports with filter chips and touch targets on phones.
  * Ensure iPad continues to leverage the adaptive multi-column split-pane layout with full item inspection and in-process QuickJS CSV importing.
  * Embed touch-friendly full-screen zoomable image viewer across both tablet and phone.

### Phase 3: Two-Way Field & Tablet Synchronization
* **Goal:** Allow collectors to record purchases at fairs on phones or catalog/import new items on iPad, then sync those deltas back to the desktop master.
* **Deliverables:**
  * Local delta journal in mobile `OmnixDatabase`.
  * `POST /api/sync/merge-deltas` endpoint in `JvmEmbeddedApiServer`.
  * Desktop review & confirmation dialog displaying newly merged inventory items, photos, and tablet catalog additions.

### Phase 4: Seamless Network Discovery (mDNS / ZeroConf)
* **Goal:** Remove the need to scan a QR code every time.
* **Deliverables:**
  * Desktop broadcasts service using mDNS (e.g. `_omnix-sync._tcp.local.`).
  * iPad and mobile companion automatically detect the running desktop app on the home Wi-Fi and prompt: *"Omnix Desktop found on network. Sync stamps.db now?"*.

### Phase 5: Cloud & File-Based Fallbacks (Optional)
* **Goal:** Support remote syncing when away from home Wi-Fi.
* **Deliverables:**
  * Android Storage Access Framework (SAF) and iOS Document Picker integration to import/export `.db` files directly from Google Drive, iCloud, or Nextcloud folders.

---

## 8. Summary & Recommendation

The evolution of Omnix over the past month has dramatically simplified this architecture. Rather than introducing heavy external frameworks or complex third-party cloud APIs, Omnix already possesses the exact building blocks required:
1. A rock-solid, zero-dependency embedded HTTP server (`JvmEmbeddedApiServer`).
2. An integrated QR code generation engine (`QrCodeGenerator`).
3. Content-addressed image storage directly inside the SQLite schema.
4. Identical SQLDelight database schemas shared natively across Desktop, iPadOS, and Android.

By executing **Phase 1 (One-Way Snapshot Sync via `VACUUM INTO` and QR pairing)**, both iPad and Phone clients immediately gain seamless, blazing-fast collection synchronization with Desktop. Phase 2 then tailors the experience—delivering a streamlined 4-tab pocket companion on phones and a rich, spacious catalog extension on iPad.
