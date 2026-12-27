# Omnix Decoupling Plan: Core/Daemon + Compose GUI

> **Status:** Phase 1 Implemented (In-Process Service Boundary Complete); Phases 2–5 Deferred (Post-1.0 Remote Transport Roadmap)  
> **Goal:** Decouple the Omnix Warehouse database and domain logic from the Compose GUI behind a `WarehouseEngine` port—matching the `:backoffice-daemon` architecture—while keeping **local-first SQLite** as the zero-setup default and adding an **optional remote server mode** (NAS / Home Server / Cloud VPS over HTTPS/Tailscale).

```mermaid
flowchart LR
    UI["Omnix Compose UI (:shared / :desktopApp / :androidApp / iosApp)"]
    Port["WarehouseEngine Port (:omnix-core)"]
    Local["LocalWarehouseEngine (SQLDelight + Local SQLite)"]
    Remote["RemoteWarehouseEngine (Ktor Client + Disk Image Cache)"]
    Daemon[":omnix-daemon (JVM Headless Server)"]
    DB["Warehouse SQLite DBs (WAL + Content-Addressed Image BLOBs)"]
    BO[":backoffice-daemon (Co-located)"]

    UI --> Port
    Port --> Local
    Port --> Remote
    Local --> DB
    Remote -->|"HTTPS / Tailscale (RPC + Binary Media + SSE)"| Daemon
    Daemon --> DB
    BO -->|"Fast local access"| DB
```

---

## Scope & Timing Guidance

- **Phase 1 (Implemented):** Extracting headless `:omnix-core` (zero Compose dependencies) and routing all GUI/presentation access through the `WarehouseEngine` port (`LocalWarehouseEngine`) provides immediate clean-architecture compile-time enforcement with zero ongoing dual-mode maintenance tax.
- **Phases 2–5 (Deferred):** Best triggered once `:backoffice-daemon` NAS/VPS hosting or multi-device live editing (Desktop + Laptop + iPad) becomes an active day-to-day need, as `RemoteWarehouseEngine` introduces ongoing dual-mode maintenance (local SQLite vs. RPC + SSE + network resiliency).

---

## Codebase Audit Baseline

- **Clean UI/Core boundary:** Only `shared/src/commonMain/kotlin/org/edranor/omnix/core/utils/ImageMemoryCache.kt` and `ImageBitmapUtils.kt` import `androidx.compose` inside non-UI packages; both stay in `:shared`.
- **Direct `OmnixDatabase` UI leaks eliminated (0 remaining in `shared/src/commonMain/kotlin/`):** The 3 legacy UI leaks (`SettingsScreen.kt`, `StorefrontInventoryPanel.kt`, `SettingsStorefrontTab.kt`) have been refactored off `OmnixDatabase` and now route through repositories / `WarehouseEngine`.
- **Synchronous repository methods (partially migrated):** `ImageRepository.getImageByOriginalFilename` has been converted to `suspend`, while `getImagesListForReferenceItem`, `insertImage`, and several `ReferenceItemsRepository` sync helpers remain non-`suspend` and would block threads in a future remote Ktor client.
- **Content-addressed image BLOBs:** `omnix-core/src/commonMain/sqldelight/org/edranor/omnix/database/Collectibles.sq` already stores `images(hash, image_data BLOB, rights_status)` keyed by SHA-256 `hash` (alongside `image_index` visual search BLOBs).
- **Multi-database workspace:** `desktopApp/src/main/kotlin/org/edranor/omnix/AppOrchestrator.kt` manages multiple `.db` files in a workspace directory, including Storefront deletion locks (`inventory_item_storefront`).
- **Existing embedded HTTP surface:** `shared/src/jvmMain/kotlin/org/edranor/omnix/feature/api/JvmEmbeddedApiServer.kt` already exposes `/api/status`, `/api/clip-image`, `/api/upload-photo`, `/camera`, `/api/identify-stamp`, `/api/visual-search`, `/api/sync/*`, `/api/open-item`, `/api/active-item/next`, `/api/active-item/prev`, `/api/colnect/lookup`, and `/api/colnect/clip-item`.

---

## Phase 1 — Extract Headless `:omnix-core` & Define the `WarehouseEngine` Port (Implemented)

**Goal:** Separate pure domain models, DTOs, SQLDelight database, migrations, and repository/workflow implementations from Compose UI, and make every repository boundary async-safe.

1. **Eliminate UI-to-DB leaks:**
   - Refactor `SettingsScreen.kt`, `StorefrontInventoryPanel.kt`, and `SettingsStorefrontTab.kt` to remove `koinInject<OmnixDatabase>()` and go through `StorefrontRepository` / `WarehouseEngine`.
2. **Make repository contracts remote-safe (`suspend` / `Flow`) — Partially Implemented:**
   - `ImageRepository.getImageByOriginalFilename` is now `suspend`, while `getImagesListForReferenceItem`, `insertImage`, and several `ReferenceItemsRepository` sync helpers remain non-`suspend`; remaining sync methods should be converted to `suspend` or internalized inside server-side batch commands before enabling Phase 3 remote transport.
3. **Create `:omnix-core` (KMP: `jvm`, `android`, `iosArm64`, `iosSimulatorArm64` — zero Compose dependencies):**
   - Move `OmnixDatabase` (`.sq` schemas), `DatabaseMigrationManager.kt`, domain models, `domain/query`, `core/eventbus`, `core/serialization`, `importer`/`exporter`, and all 26 repository interfaces + SQLDelight implementations into `:omnix-core`.
   - Keep Compose-dependent `ImageMemoryCache.kt` and `ImageBitmapUtils.kt` in `:shared`.
4. **Define `WarehouseEngine` port & coarse-grained batch commands in `:omnix-core`:**
   - Expose cohesive accessors for Catalog, Inventory, Reference Data, Notes, Storefront, Reports, and Media/Images, plus lifecycle (`open`, `close`, `health`, `capabilities`) and **workspace/multi-DB management** (list, create, switch, backup, delete with `inventory_item_storefront` lock checks).
   - Model heavy batch workflows (**Colnect/OCF imports**, **CSV/JSON exports**, **visual search indexing/matching**) as coarse-grained `WarehouseEngine` commands so they run directly next to SQLite instead of issuing thousands of client-side round-trips.
   - Implement `LocalWarehouseEngine` backed by `OmnixDatabase`.
5. **Wire `:shared` against `WarehouseEngine`:**
   - `:shared` depends on `:omnix-core` and binds repositories/facades in `AppModule.kt` from the active `WarehouseEngine`.
6. **Verification:** Full `jvmTest` suite passes (`:omnix-core:jvmTest`, `:shared:jvmTest`, `:desktopApp:test`); `:desktopApp`, `:androidApp` (`full` & `companion`), and `iosApp` compile cleanly in default local-first mode.

> [!NOTE]
> **Phase 1 Implementation Details:**
> - **Compose-free resource loading:** Introduced `BundledResources` (`omnix-core/src/commonMain/kotlin/org/edranor/omnix/core/resources/BundledResources.kt`) with a JVM classpath fallback for headless tests/daemons; `:shared` registers `Res.readBytes` at startup (`App.kt`, `CompanionApp.kt`, `OmnixApplication.kt`, `MainViewController.kt`).
> - **Headless blob cache:** Split raw byte-array caching into `BlobMemoryCache` in `:omnix-core`, with Compose's `ImageMemoryCache` in `:shared` delegating blob operations to it.
> - **Workspace port:** `AppOrchestrator` implements `WarehouseWorkspaceService`, providing multi-DB listing, Storefront deletion lock checks, and safe deletion through `WarehouseEngine.workspace`.
> - **Headless test suite:** `:omnix-core` hosts 175 headless test suites (`commonTest` + `jvmTest`, including `LocalWarehouseEngineTest`), running with zero Compose runtime.

---

## Phase 2 — Wire Protocol & Headless `:omnix-daemon` (JVM)

**Goal:** Build a standalone headless server process that owns the single SQLite writer per warehouse DB in a workspace directory.

1. **Define versioned wire protocol in `:omnix-core` (`/api/v1/...`):**
   - **Typed RPC / Command-Query endpoint** (`POST /api/v1/warehouses/{db}/rpc`) using shared `@Serializable` request/response envelopes in `:omnix-core` — avoids maintaining 200+ hand-written REST routes across 26 repositories while keeping compile-time type safety.
   - **Warehouse workspace endpoints** (`/api/v1/warehouses` — list, create, backup, restore, delete with active Storefront listing lock checks).
   - **Dedicated binary media endpoints** (`/api/v1/warehouses/{db}/images/...` — detailed in Phase 4).
   - **Change-feed stream** (`GET /api/v1/warehouses/{db}/events` via SSE) emitting domain invalidation topics so connected GUIs refresh reactive `Flow`s when another client or `:backoffice-daemon` writes.
   - **Auth & Health:** Bearer token auth (suitable for Tailscale or HTTPS reverse-proxy deployments) and `/api/v1/health` + `/api/v1/capabilities`.
2. **Create `:omnix-daemon` (JVM executable / Docker-friendly):**
   - Depends on `:omnix-core` and manages a workspace directory of SQLite warehouses (`LocalWarehouseEngine` per open DB, enforcing SQLite WAL mode and single-writer discipline).
   - **Unify existing `JvmEmbeddedApiServer` routes:** Host `/api/status`, `/api/clip-image`, `/api/upload-photo`, `/camera`, `/api/identify-stamp`, `/api/visual-search`, `/api/sync/*`, `/api/open-item`, `/api/active-item/next`, `/api/active-item/prev`, `/api/colnect/lookup`, and `/api/colnect/clip-item` inside `:omnix-daemon` so mobile cameras, Chrome Clipper, and mobile sync pair directly with the always-on server (while desktop in Local mode keeps its embedded server unchanged).
   - Designed to run co-located with `:backoffice-daemon` on the same host so BackOffice retains fast local SQLite access.
3. **Verification:** Integration test suite spinning up `:omnix-daemon` against temp warehouse DBs and exercising RPC, warehouse management, SSE events, and migrated `ApiServer` routes.

---

## Phase 3 — `RemoteWarehouseEngine` Client & Mode Switching

**Goal:** Allow Omnix Desktop, Android, and iOS GUIs to operate as thin clients against `:omnix-daemon`.

1. **Implement `RemoteWarehouseEngine` using Ktor Client** (already configured for JVM, Android, and iOS in `shared/build.gradle.kts`):
   - Implements `WarehouseEngine` and all 26 repository interfaces over `/api/v1/warehouses/{db}/rpc`.
   - Subscribes to the daemon SSE change-feed (with automatic reconnect + cursor catch-up) to re-emit affected `Flow`s transparently to ViewModels.
   - Delegates batch imports, exports, and visual search directly to the daemon.
2. **Connection Mode & Warehouse Picker UI:**
   - Add a **Connection Mode** setting: `Local SQLite (Offline Default)` vs. `Remote Omnix Server` (server URL, bearer token, test-connection check, and remote warehouse selector).
   - Switch Koin's active `WarehouseEngine` cleanly (extending the hot-reload pattern in `AppOrchestrator.kt`).
   - In Remote mode, disable/suppress the desktop's local embedded `ApiServer` (or point camera/clipper QR codes at the remote daemon URL).
3. **Verification:** Shared contract test suite executed against both `LocalWarehouseEngine` and `RemoteWarehouseEngine` (backed by an in-process test `:omnix-daemon`), verifying identical semantics.

---

## Phase 4 — Content-Addressed Binary Image Streaming & Two-Tier Caching

**Goal:** Keep specimen/catalog photos fast and responsive over LAN/Tailscale by exploiting the existing SHA-256 content-addressed BLOB schema.

1. **Daemon Media Endpoints (`/api/v1/warehouses/{db}/images`):**
   - `POST /api/v1/warehouses/{db}/images`: `multipart/form-data` streaming upload; computes SHA-256 hash, deduplicates against `images(hash, image_data)`, and returns hash + metadata.
   - `GET /api/v1/warehouses/{db}/images/{hash}?variant=thumb|full`: Serves binary bytes directly with `Cache-Control: public, max-age=31536000, immutable` (no ETag round-trips needed because SHA-256 hashes are immutable). Server generates and caches thumbnails on demand.
2. **Client-Side Two-Tier Image Cache:**
   - **Tier 1 (Disk, raw `ByteArray`):** Platform cache directory (Desktop/Android/iOS) keyed by `{hash}_{variant}` with bounded LRU eviction inside `RemoteWarehouseEngine`'s `ImageRepository`.
   - **Tier 2 (Memory, decoded `ImageBitmap`):** Existing `ImageMemoryCache.kt` in `:shared`.
   - Grids request `variant=thumb`; detail/inspection views fetch `variant=full` on demand.
3. **Verification:** Unit and integration tests covering multipart upload deduplication, immutable cache headers, thumbnail vs. full variant retrieval, and disk-cache hit/eviction behavior.

---

## Phase 5 — Offline-First Guarantees, Packaging & Deployment

**Goal:** Preserve rock-solid offline usability (e.g., at coin shows) while making NAS/Home Server/VPS deployment turnkey.

1. **Offline-First UX & Resiliency:**
   - `Local SQLite` remains the zero-setup default for new and existing installs.
   - In `Remote` mode, display clear connection/reconnecting status banners, retry queues for transient drops, and clean switching back to a local warehouse when offline (with optional `feature/sync` delta merge from a local show-floor DB into the remote daemon).
2. **Packaging & Operations:**
   - Package `:omnix-daemon` as a standalone JVM distribution (`distTar`/fat JAR), `Dockerfile`, and sample `docker-compose.yml` running `:omnix-daemon` alongside `:backoffice-daemon` against a shared warehouse volume.
   - Keep `:desktopApp` native installers (`dmg`, `deb`, `rpm`, `msi`) fully self-contained with zero daemon required in Local mode.
3. **Verification:** End-to-end smoke test: Desktop + mobile client connected to `:omnix-daemon` over LAN/Tailscale, verifying multi-warehouse switching, photo upload/caching, live SSE updates across clients, co-located `:backoffice-daemon` safety, and reconnect recovery.
