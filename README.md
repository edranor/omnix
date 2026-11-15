# Omnix

Omnix is a cross-platform (Android, Desktop, iOS) application designed for collectors to manage stamps, coins, banknotes, and more.

Omnix stands out by offering a powerful, unified experience tailored to the needs of serious collectors:

- **Modern & Cross-Platform:** Built with Kotlin Multiplatform, Omnix runs natively on Windows, Linux, macOS, iOS and Android. You are never locked into a single operating system or legacy desktop environment.
- **Vast Data Ecosystem:** Quickly populate your catalog by importing data directly from the massive, community-driven Colnect database, saving you from tedious manual data entry or paid proprietary updates.
- **Built-in Page Sets & Direct PDF Generation**: Design digital album pages using the native Omnix Page DSL and compile professional, high-resolution printable PDF pages directly in-process via OpenPDF, with optional AlbumEasy script export compatibility.
- **Templated Reporting & Static Website Creator**: Generate professional portfolio valuations, audit checklists, want lists, gain/loss accounting summaries, and CSV spreadsheets, or publish complete standalone web showcases and Astro/Hugo static site generator directory bundles with automated privacy sanitization.
- **Dynamic & Universal:** Whether you collect stamps, coins, or postcards, Omnix’s dynamic database schema and highly customizable UI layouts adapt perfectly to any collectible type.

[![Omnix Catalog Table View](screenshots/catalog_table_view.png)](screenshots/catalog_table_view.png)

## Features

- **Clean & Scalable Architecture**: Built on Clean Architecture principles with decoupled Domain Use Cases, pure repository interfaces across all 13 domains, Koin DI, and high-performance SQLDelight database views (`reference_item_view`, `inventory_item_location_view`, `inventory_item_view`, `category_summary_view`, `printable_page_element_view`, `country_summary_view`, `publisher_summary_view`, `location_view`, `saved_dataset_view`, `report_definition_view`).
- **Custom Layouts & Blueprints**: Fully customizable view-specific UI tables, cards, and drag-and-drop form builders (for Details and Edit views) with exportable JSON blueprints, compiled factory defaults (`SysCategoryDefaults`), and smart runtime fallback merging. Gallery views support three configurable, formula-capable caption slots.
- **Isolated Workspaces**: Optionally create separate SQLite databases for different collections.
- **Reference Data**: Centrally manage categories, countries, condition grades, currencies, certification services, and catalogs. New databases are seeded with starter locations from built-in factory defaults (`SysReferenceDataDefaults`), tailorable via `*_reference_data.json` override profiles and an in-app Import Overrides editor.
- **Dynamic Schemas**: Each category defines its own dynamic catalog *and* inventory field schemas with validation rules, which can be easily exported and imported to share configurations.
- **Catalog Management & Bulk Operations**: View your collection with an advanced Sort Builder, declarative `DynamicQueryBuilder` (powered by `QueryColumnRegistry`, supporting Unix shell `GLOB` wildcards, used by both catalog and inventory search), continuous scrolling, intelligent autocompletion (`AutocompleteSource`), and hierarchical Variant tracking (`VariantType`). Perform bulk additions to inventory or wishlists, bulk custom tool runs, and one-tap mounting to printable page sets.
- **Editing Items**: Comprehensive edit screens with automatic schema validation, image reordering, and tag management.
- **Dual-Layer Image Management**: Differentiates between official catalog reference photos (`reference_item_image`) and physical copy inventory photos (`inventory_item_image`). Features image captions on both layers with smart fallback caption synthesis from original filenames, centered caption styling, single-image filesystem export from gallery cards and full-screen lightbox, unified gallery viewing with segmented filter chips (`All`, `Catalog`, `Inventory`), provenance badges (`Cat.` vs `Inv: [Condition] • [Location]`), full-screen lightbox inspection, inventory copy thumbnail previews, and in-dialog catalog reference preview for specimen-to-standard comparison.
- **First-Class Thematics & Topical Collecting**: Organize and curate collections by topical themes (e.g., Space, Fauna, Ships, Aviation). Features dedicated Geographic vs. Thematic sidebar navigation modes, live thematic completion progress (`owned/total items, %`), a relational Theme Editor in Reference Data, 1-click theme assignment with smart metadata tag suggestions in Item Details, batch addition to themes, and thematic scoping in digital album creation.
- **Set & Collection Valuation**: Group items into definitive series, commemorative issues, or custom thematic sets. Track completeness percentages, automatically discover sets based on Series attributes or same-day commemorative emissions with a candidate review queue, record set-level valuations, and compute pro-rata allocated values across member items with exact-cent remainder reconciliation.
- **Financial & Disposition Tracking**: Full collector-centric lifecycle management with acquisition source/dealer tracking (`acquired_from`), market valuation (`current_value`), multi-currency cost basis, certification tracking, automated unrealized gain/loss calculation, and realized disposition tracking (`sold_price`, `sold_date`, `disposition_notes`, realized gain/loss) for `SOLD` and `TRADED` items with relaxed location requirements for disposed copies. Includes bulk status and location transfer tools.
- **Templated Reporting & Static Website Creator**: ODSL-driven reporting and publishing engine supporting single-file exports (HTML with customizable themes and presentation shells, CSV, Markdown, JSON, PDF, Text) as well as external plugin exporters (such as the bundled interactive React TSX component generator) and multi-file directory bundles (Astro/Hugo static site generator bundles with image assets and manifest metadata). Features curated supported formats per report with runtime format selection, and automated privacy filtering for public web publishing. Pre-seeded with 16 built-in templates (Insurance Valuation, Location Audit Checklist, Want List, Financial Performance Gain/Loss, CSV Spreadsheet, Self-Contained Web Showcase with lightbox, Astro/Hugo SSG Bundle, Interactive Digital Exhibit, Graded & Certified Census Schedule, Duplicates & Traders Sheet, Executive Collection KPI Dashboard, Album & Stockbook Index Sheet, Catalog Completion Gap Checklist, Tax & Capital Gains Disposal Schedule, JSON Data Interchange, and Stock Book Row & Pocket Labels).
- **Data Transfer & QuickJS Importers**: Import and export native JSON snapshots with embedded images, or CSV files for spreadsheet curation. Autodetect and ingest e-commerce store feeds via the Omnix Common Format (OCF, `"omnix_common_v1"` / `"omnix_catalog_v1"`), or run user-defined JavaScript parsing scripts directly inside the app with the embedded QuickJS engine to import data from any source, creating catalog reference types and physical inventory specimens (with optional `"Include sold inventory items"` opt-in and automatic buyer PII stripping).
- **Local Wi-Fi Mobile Sync**: Fast, peer-to-peer collection synchronization between Desktop and iOS/iPadOS/Android mobile companions over your local Wi-Fi network. Powered by transactional delta change logs (`sync_delta_log`) and bidirectional conflict resolution, keeping your active inventory, wishlist, and condition grades in sync for shows and bourses with zero cloud dependencies.
- **Embedded API Server & Mobile Camera Bridge**: Lightweight embedded local HTTP API server (`/camera`) with QR code pairing for zero-setup smartphone camera photo capture and visual catalog search directly over local Wi-Fi without third-party services.
- **Native Visual Similarity Search & Plugins**: Identify unknown items using high-speed perceptual hashes (DCT pHash, dHash, color histograms, and ORB descriptors) with pure Kotlin matching, or extend functionality with external tools and scripts via a two-way JSON IPC pipeline.

## Screenshots

### Catalog Browsing & Layouts

| Table View with Active Selection Bar | Multi-Column Card View |
| :---: | :---: |
| [![Catalog Table View](screenshots/catalog_table_view.png)](screenshots/catalog_table_view.png) | [![Catalog Card View](screenshots/catalog_card_view.png)](screenshots/catalog_card_view.png) |

| Gallery / Grid View | Thematic Catalog Browsing |
| :---: | :---: |
| [![Catalog Gallery View](screenshots/catalog_gallery_view.png)](screenshots/catalog_gallery_view.png) | [![Thematic Catalog View](screenshots/catalog_thematic_view.png)](screenshots/catalog_thematic_view.png) |

| Advanced Search Query Builder | Navigation Sidebar & Scope Toggle |
| :---: | :---: |
| [![Advanced Search Dialog](screenshots/advanced_search_dialog.png)](screenshots/advanced_search_dialog.png) | [![Navigation Sidebar](screenshots/catalog_navigation_sidebar.png)](screenshots/catalog_navigation_sidebar.png) |

### Item Details & Physical Inventory

| Item Specifications & Details | Dual-Layer Image Gallery |
| :---: | :---: |
| [![Item Details View](screenshots/item_details_view.png)](screenshots/item_details_view.png) | [![Item Details Images](screenshots/item_details_images.png)](screenshots/item_details_images.png) |

| Thematic Topic Assignment | Physical Inventory Allocations |
| :---: | :---: |
| [![Item Details Themes](screenshots/item_details_themes.png)](screenshots/item_details_themes.png) | [![Item Details Inventory](screenshots/item_details_inventory.png)](screenshots/item_details_inventory.png) |

| Inventory Table View | Physical Specimen Allocation |
| :---: | :---: |
| [![Inventory Table View](screenshots/inventory_table_view.png)](screenshots/inventory_table_view.png) | [![Inventory Allocation Dialog](screenshots/inventory_allocation_dialog.png)](screenshots/inventory_allocation_dialog.png) |

### Configuration & Reference Data

| Countries & Reference Data | Thematic Reference Data Editor |
| :---: | :---: |
| [![Reference Data Countries](screenshots/reference_data_countries_overview.png)](screenshots/reference_data_countries_overview.png) | [![Theme Editor](screenshots/reference_data_theme_editor.png)](screenshots/reference_data_theme_editor.png) |

| Dynamic Category Schema Editor | Data Import & Transformations |
| :---: | :---: |
| [![Category Schema Editor](screenshots/reference_data_category_editor.png)](screenshots/reference_data_category_editor.png) | [![Data Import](screenshots/data_import.png)](screenshots/data_import.png) |

### Digital Album Page Design & Generation

| Album Page Editor & Layout | Live WYSIWYG Page Preview |
| :---: | :---: |
| [![Album Page Editor](screenshots/album_page_editor.png)](screenshots/album_page_editor.png) | [![Live Page Preview](screenshots/album_page_live_preview.png)](screenshots/album_page_live_preview.png) |

| Thematic & Geographic Album Scoping | Interactive Item Picker Dialog |
| :---: | :---: |
| [![Page Set Thematic Scoping](screenshots/pageset_thematic_scoping.png)](screenshots/pageset_thematic_scoping.png) | [![Pick Items for Page Dialog](screenshots/pick_items_for_page_dialog.png)](screenshots/pick_items_for_page_dialog.png) |

## Documentation

- [**User Guide**](docs/USER_GUIDE.md): Essential guide to cataloging, inventory tracking, sets, digital album creation, and everyday collection workflows.
- [**Advanced User Manual**](docs/ADVANCED_USER_GUIDE.md): In-depth reference for custom ODSL templates, static website generator bundles, automated triggers, formula engines, QuickJS plugins, and database architecture.
- [**Developer & Architecture Guide**](docs/DEVELOPER_GUIDE.md): In-depth guide to Clean Architecture, KMP structure, SQLDelight database views, and coding conventions.
- [**Pre-Release System Test Checklist**](docs/SYSTEM_TEST_CHECKLIST.md): Standardized 12-step smoke test and comprehensive pre-release verification audit.

## System Requirements & Sizing Guidelines

Omnix uses on-demand pagination and lazy image loading, allowing SQLite databases to comfortably exceed system RAM. However, physical memory and storage speed dictate how large catalogs perform:

### Desktop (Windows, macOS, Linux)

| Component | Minimum | Recommended | Power Users (Large Catalogs) |
|---|---|---|---|
| **Memory (RAM)** | **8 GB** | **16 GB** | **32 GB or greater** |
| **Target Scale** | Up to ~50,000 items with images | ~100,000 – 250,000 items with images | 500,000 – 1,000,000+ items with images |
| **Storage** | SSD with 5–10 GB free space | Fast NVMe SSD with 20–40 GB free space | NVMe SSD with 100+ GB free space |
| **OS** | Windows 10/11, macOS 12+, Linux | Windows 10/11, macOS 13+, Linux | Windows 10/11, macOS 14+, Linux |

> [!TIP]
> **Storage Recommendation**: An **SSD / NVMe drive** is strongly recommended. Omnix stores image blobs inside the local SQLite database; on mechanical HDDs, random seek times can cause visible hitching when scrolling rapidly through large collections.

### Apple iPad & iOS

Omnix runs natively via Kotlin/Native on Apple Silicon, taking full advantage of iPadOS hardware acceleration and integrated NVMe flash storage:

| Tier | iPad Models | RAM | Target Catalog Scale | User Experience |
|---|---|:---:|---|---|
| **Minimum** | **iPad 9th / 10th Gen**, **iPad mini 6**, **iPad Air 4** (A13–A15) | **3 – 4 GB** | Up to ~25,000 – 40,000 items with images (~3–4 GB DB) | Smooth browsing; keep imports to batches of 500–1,000 items to respect iOS memory limits. |
| **Recommended** | **iPad Air (M1 / M2)**, **iPad Pro 11" / 13" (M1–M4)** (128GB–512GB) | **8 GB** | ~100,000 – 250,000 items with images (~10–25 GB DB) | **Optimal experience**: Instant visual search (<5 ms), seamless multitasking (Stage Manager / Split View). |
| **Power User** | **iPad Pro (M1–M4)** (1 TB / 2 TB models) | **16 GB** | 500,000+ items with images (50+ GB DB) | Complete worldwide catalogs with desktop-equivalent database headroom. |

* **Storage**: We recommend devices with at least **128 GB or 256 GB** storage to comfortably store large image-heavy collections alongside iPadOS system files.
* **OS Version**: Requires **iPadOS 16.0** or later (iPadOS 17.0+ recommended). ProMotion 120Hz displays on iPad Pro provide ultra-smooth scrolling.

## Project Structure

* [/iosApp](./iosApp/iosApp) contains the iOS application entry point.
* [/shared](./shared/src) is for shared business logic and Compose Multiplatform UI code.
  - [commonMain](./shared/src/commonMain/kotlin) is for code common to all targets.
  - [iosMain](./shared/src/iosMain/kotlin) contains iOS specific implementations.
  - [jvmMain](./shared/src/jvmMain/kotlin) contains Desktop (JVM) specific implementations.

## Building & Packaging

> [!IMPORTANT]
> **End-User vs. Developer Requirements**:
> The JDK, build tools, and development libraries listed below are **only required if you are compiling or packaging Omnix from source**.
>
> If you are an end-user installing **pre-built release packages** (`.deb`, `.rpm`, `.dmg`, `.msi`), **no Java runtime (JRE/JDK) or build tools are required on the host system**. Omnix installers are completely self-contained and bundle their own dedicated, stripped-down Java runtime via `jlink`.

### Prerequisites by Platform

Before compiling or packaging Omnix from source, ensure your environment has JDK 21 and the required system packaging and graphics libraries installed:

#### Ubuntu / Debian
```bash
sudo apt-get update && sudo apt-get install -y \
    openjdk-21-jdk \
    fakeroot dpkg-dev \
    libgl1-mesa-dev libxcursor-dev libxi-dev libxrandr-dev libxinerama-dev \
    libxext-dev libxrender-dev fontconfig libasound2
```
*Note: `fakeroot` is required by `jpackage` to generate `.deb` packages.*

#### Fedora / RHEL / Rocky Linux

> [!NOTE]
> **Check Available Java Versions**: Fedora releases frequently advance their default OpenJDK packages. For example, Fedora 44+ provides `java-25-openjdk-devel`, while earlier releases and RHEL 9 package `java-21-openjdk-devel`. Check which versions are available in your repositories before installing:
> ```bash
> dnf list 'java-*-openjdk-devel'
> ```
> *Always install the `-devel` package to ensure `jpackage` is included.*

```bash
# Substitute java-25-openjdk-devel or java-21-openjdk-devel according to your release:
sudo dnf install -y \
    java-25-openjdk-devel \
    rpm-build \
    mesa-libGL-devel libXcursor-devel libXi-devel libXrandr-devel libXinerama-devel \
    libXext-devel libXrender-devel fontconfig alsa-lib-devel
```
*Note: `rpm-build` is required by `jpackage` to generate `.rpm` packages.*

#### macOS
1. **JDK 21**: Install via Homebrew:
   ```bash
   brew install openjdk@21
   sudo ln -sfn $(brew --prefix openjdk@21)/libexec/openjdk.jdk /Library/Java/JavaVirtualMachines/openjdk-21.jdk
   export JAVA_HOME=$(/usr/libexec/java_home -v 21)
   ```
2. **Xcode Command Line Tools**:
   ```bash
   xcode-select --install
   ```

#### Windows
1. **JDK 21**: Install OpenJDK 21 via winget:
   ```cmd
   winget install Microsoft.OpenJDK.21
   ```
   Set `JAVA_HOME` pointing to your JDK installation (e.g., `C:\Program Files\Microsoft\jdk-21.x.y`) and add `%JAVA_HOME%\bin` to your `PATH`.
2. **WiX Toolset 3.11+** (required by `jpackage` for `.msi` installers):
   ```cmd
   winget install WiX.Toolset
   ```
   Ensure `candle.exe` and `light.exe` (e.g., `C:\Program Files (x86)\WiX Toolset v3.11\bin`) are in your system `PATH`.
3. **Microsoft Visual C++ Redistributable**:
   ```cmd
   winget install Microsoft.VCRedist.2015+.x64
   ```

---

### Desktop Self-Contained Executables & Installers

Omnix uses Compose Multiplatform to produce fully self-contained native desktop distributions bundled with a dedicated runtime (via `jlink`), requiring no pre-installed Java on the target machine:

- **Standalone Executable Directory** (bundled JRE runtime + native launcher, no installer needed):
  ```bash
  ./gradlew :desktopApp:createDistributable
  ```
  *Output:* `desktopApp/build/compose/binaries/main/app/Omnix/` (executable at `bin/Omnix` on Linux/macOS, or `Omnix.exe` on Windows).

- **Native Installer Package for Current OS** (`.deb` on Linux, `.dmg` on macOS, `.msi` on Windows):
  ```bash
  ./gradlew :desktopApp:packageDistributionForCurrentOS
  # Or for release builds:
  ./gradlew :desktopApp:packageReleaseDistributionForCurrentOS
  ```
  *Output:* `desktopApp/build/compose/binaries/main/deb/` (or `rpm/`, `dmg/`, `msi/`).

  > [!TIP]
  > **Building DEB only on Ubuntu / Debian (Skipping RPM)**:
  > By default, `packageDistributionForCurrentOS` on Linux attempts to build both `.deb` and `.rpm`. If you only have Debian tools (`fakeroot`/`dpkg`) installed and not `rpm-build`, you can either:
  > 1. Run the dedicated DEB task directly:
  >    ```bash
  >    ./gradlew :desktopApp:packageDeb          # Debug
  >    ./gradlew :desktopApp:packageReleaseDeb   # Release
  >    ```
  > 2. Or exclude the RPM task when using `packageDistributionForCurrentOS`:
  >    ```bash
  >    ./gradlew :desktopApp:packageDistributionForCurrentOS -x :desktopApp:packageRpm
  >    # Or for release builds:
  >    ./gradlew :desktopApp:packageReleaseDistributionForCurrentOS -x :desktopApp:packageReleaseRpm
  >    ```

- **Format-Specific Installer Tasks**:
  - Linux DEB: `./gradlew :desktopApp:packageDeb` (or `:desktopApp:packageReleaseDeb`)
  - Linux RPM: `./gradlew :desktopApp:packageRpm` (or `:desktopApp:packageReleaseRpm`)
  - macOS DMG: `./gradlew :desktopApp:packageDmg` (or `:desktopApp:packageReleaseDmg`)
  - macOS PKG: `./gradlew :desktopApp:packagePkg` (or `:desktopApp:packageReleasePkg`)
  - Windows MSI: `./gradlew :desktopApp:packageMsi` (or `:desktopApp:packageReleaseMsi`)

- **Single Executable Fat JAR**:
  ```bash
  ./gradlew :desktopApp:packageUberJarForCurrentOS
  ```
  *Output:* `desktopApp/build/compose/jars/` (runs via `java -jar <jar-file>`).

### Mobile Targets

- **Android Release APK**: `./gradlew :androidApp:assembleRelease`
- **iOS App**: Build scheme in Xcode or via `xcodebuild` in `/iosApp`

## Running from Source

Run directly from the project source tree during development:

- **Desktop app**: `./gradlew :desktopApp:run`
- **Android app**: `./gradlew :androidApp:assembleDebug` (or run from Android Studio)
- **iOS app**: Open the `/iosApp` directory in Xcode.

## Running tests

- Android tests: `./gradlew :androidApp:test`
- Desktop tests: `./gradlew :shared:jvmTest`
- iOS tests: `./gradlew :shared:iosSimulatorArm64Test`
- Full test suite & static analysis: `./gradlew check`

For manual end-to-end verification and release sign-offs, follow the [Pre-Release System Test Checklist](docs/SYSTEM_TEST_CHECKLIST.md).

## Acknowledgments & Credits

Omnix would not be possible without the foundational work of the open-source community and several key projects:

- **Kotlin & Compose Multiplatform** by JetBrains
- **SQLDelight** by Cash App
- **Koin** by Insert-Koin
- **QuickJS Engine** by Fabrice Bellard (powering the Colnect importer)
- **OpenPDF** (powering the native in-process PDF Page compiler)
- **AlbumEasy** by Colin Bogle (inspiring digital album syntax and layout interchange)
- **Colnect** for providing the massive, community-driven collectibles database that users can import.

## License

This project is dual-licensed:

- **Open Source**: The source code in this repository is licensed under the [GNU General Public License v3.0 (GPLv3)](LICENSE).
- **Commercial/App Stores**: Official distributions of this application on platforms like the Apple App Store are distributed under a proprietary license to comply with platform Terms of Service.

If you would like to contribute to this project, please read the [CONTRIBUTING.md](CONTRIBUTING.md) which includes details on our Contributor License Agreement (CLA) required to maintain this dual-licensing model.
