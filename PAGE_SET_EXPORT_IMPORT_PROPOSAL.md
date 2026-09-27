# Omnix Page Set Export & Import Architecture Proposal

> [!NOTE]
> **Implementation Status: Proposed / In Backlog**
> This proposal outlines the portable architecture for exporting and importing printable Page Sets (`.omnix-pageset.json` and `.omnix-pageset-bundle.json`) while resolving database reference item UIDs.

## Executive Summary
This document proposes the architecture and technical design for the **Omnix Page Set Export & Import** system.

Omnix enables collectors to design custom album pages and printable layouts (Page Sets) that arrange catalog collectibles, custom text blocks, spacers, and image mounts using AlbumEasy and digital visual rendering.

Currently, visual item elements placed on a page store a local SQLite primary key (`page_element.reference_item_id`). When sharing album layouts with other collectors, moving page sets between workspaces, or restoring layouts after database recreation, local UIDs fail to resolve.

This proposal establishes a **decoupled, portable Page Set exchange architecture** that:
1. Replaces raw local UIDs with multi-attribute **Portable Item Locators** (Colnect source ID, publisher catalog codes, and natural item descriptors).
2. Performs **multi-tier item resolution** upon import to automatically map items to the target database.
3. Provides a **graceful unlinked fallback** so imported page layouts remain visually complete, intact, and printable even if referenced catalog items are not yet present in the local database.
4. Supports a dual-mode export format: lightweight **Layout-Only** (`.omnix-pageset.json`) or a self-contained **Full Bundle** (`.omnix-pageset-bundle.json`) embedding catalog items and deduplicated images.
5. Implements **automatic name collision suffixing** (`(Imported)`, `(Imported 2)`).

---

## 1. Motivation & Problem Statement

### The Problem
In the Omnix database schema:
* `page_element` stores `reference_item_id TEXT`, referencing `reference_item(id)`.
* `reference_item.id` is a local database-generated UID (UUID or sequential identifier).
* When User A exports an album page set and shares it with User B (or imports it into a second computer/workspace):
  - User B's database does not have an item with User A's internal UID.
  - Simply copying `reference_item_id` results in broken foreign keys or missing items.
  - Stripping item references without fallback causes boxes to lose titles, dimensions, and visual metadata.

### The Solution: Portable Page Set Architecture
Rather than treating a page set as a raw database table dump, exported page sets are defined as **portable document specifications**:
* **Geometry and Layout Independence**: Each visual item box retains its explicit or resolved dimensions (`width`, `height`), mount border sizes, and cached text (`title`, `face_value`, `year`).
* **Portable Item Descriptors**: Elements store natural catalog locators that allow any Omnix installation to find or recreate the item.
* **Non-Destructive Import**: Page set, page, and element IDs are regenerated as fresh UUIDs on import, ensuring zero risk of primary key collision with existing local sets.

---

## 2. Architecture & Data Flow

```mermaid
flowchart TD
    subgraph Export ["Export Page Set Flow"]
        PSE["Page Set + Pages + Elements"] --> LOC["Generate Portable Item Locators\n(Colnect ID, Catalog Codes, Natural Key)"]
        LOC --> BUNDLE{"'Include catalog items & images' checked?"}
        BUNDLE -- "Unchecked (Layout Only)" --> OUT1["Export .omnix-pageset.json\n(Layout + Item Locators)"]
        BUNDLE -- "Checked (Full Bundle)" --> OUT2["Export .omnix-pageset-bundle.json\n(Layout + OmnixExportItems + Base64 Images)"]
    end

    subgraph Import ["Import Page Set Flow"]
        IN["Select File"] --> PARSE["Parse PageSetExportBundle"]
        PARSE --> CHECK_NAME{"Name collision in DB?"}
        CHECK_NAME -- "Yes" --> ADD_SUFFIX["Append '(Imported)' suffix to Page Set name"]
        CHECK_NAME -- "No" --> KEEP_NAME["Keep original name"]
        
        ADD_SUFFIX --> HAS_ITEMS{"Bundle has embedded items?"}
        KEEP_NAME --> HAS_ITEMS

        HAS_ITEMS -- "Yes" --> PROCESS_ITEMS["Process Bundled Data & Images"]
        HAS_ITEMS -- "No" --> RESOLVE["Resolve Elements to Local Database"]

        subgraph ItemProcessing ["What happens to Data & Images on Import?"]
            PROCESS_ITEMS --> ITEM_EXISTS{"Does item exist in DB?\n(Colnect ID / Catalog code)"}
            ITEM_EXISTS -- "Already Exists" --> REUSE["Reuse existing item UID\nPreserve local user customizations\nDeduplicate images via SHA-256 hash"]
            ITEM_EXISTS -- "New Item" --> INSERT_ITEM["Insert item into catalog\n(Category, Country, Publisher Codes)\nDecode & insert images into images table\nGenerate local reference_item_id"]
        end

        REUSE --> RESOLVE
        INSERT_ITEM --> RESOLVE

        RESOLVE --> T1["1. Local UID Match"]
        T1 -- "Found" --> LINK["Link to Local reference_item_id"]
        T1 -- "No" --> T2["2. Source ID Match (Colnect ID)"]
        T2 -- "Found" --> LINK
        T2 -- "No" --> T3["3. Publisher Code Match (Scott/Michel)"]
        T3 -- "Found" --> LINK
        T3 -- "No" --> T4["4. Natural Match (Country + Year + Title)"]
        T4 -- "Found" --> LINK
        T4 -- "No" --> FALLBACK["5. Unlinked Box\n(Preserve geometry, title, face value)"]

        LINK --> SAVE["Save New Page Set, Pages & Elements"]
        FALLBACK --> SAVE
    end
```

---

## 3. Data Transfer Specifications

### 3.1 `PageSetExportBundle` Schema
```kotlin
package org.edranor.omnix.feature.reports.domain

import kotlinx.serialization.Serializable
import org.edranor.omnix.exporter.OmnixExportItem

@Serializable
data class PageSetExportBundle(
    val format: String = "OmnixPageSet",
    val version: String = "1.0",
    val exportedAt: String,
    val pageSet: PageSetExportData,
    val pages: List<PageExportData>,
    val embeddedItems: List<OmnixExportItem>? = null,
)

@Serializable
data class PageSetExportData(
    val name: String,
    val templateFilename: String? = null,
    val pageWidth: Double? = null,
    val pageHeight: Double? = null,
    val topMargin: Double? = null,
    val bottomMargin: Double? = null,
    val leftMargin: Double? = null,
    val rightMargin: Double? = null,
    val horizontalSpacing: Double? = null,
    val verticalSpacing: Double? = null,
    val mountBorderSize: Double? = null,
    val defaultHeader: String? = null,
    val defaultSubHeader: String? = null,
    val defaultFooter: String? = null,
    val header: String? = null,
    val headerFont: String? = "TB",
    val headerFontSize: Double? = 24.0,
    val mountColor: String? = "Black",
)

@Serializable
data class PageExportData(
    val sequence: Long,
    val name: String?,
    val datasetName: String? = null,
    val templateFilename: String? = null,
    val rowSpacing: Double? = null,
    val colSpacing: Double? = null,
    val fontFamily: String? = null,
    val fontSize: Double? = null,
    val pageWidth: Double? = null,
    val pageHeight: Double? = null,
    val elements: List<PageElementExportData>,
)

@Serializable
data class PageElementExportData(
    val sequence: Long,
    val elementType: String,
    val width: Double? = null,
    val height: Double? = null,
    val textContent: String? = null,
    val textAlignment: String? = null,
    val hPosition: Double? = null,
    val vPosition: Double? = null,
    val padding: Double? = null,
    val vspace: Double? = null,
    val rightPadding: Double? = null,
    val fontFamily: String? = null,
    val fontSize: Double? = null,
    val imagePath: String? = null,
    val imageCaption: String? = null,
    val showBorder: Boolean = false,
    val itemLocator: PageItemLocator? = null,
)

@Serializable
data class PageItemLocator(
    val originalReferenceItemId: String? = null,
    val dataSourceId: String? = null,
    val dataSourceItemId: String? = null,
    val catalogCodes: List<CatalogCodeExportData> = emptyList(),
    val categoryCode: String? = null,
    val categoryName: String? = null,
    val countryCode: String? = null,
    val countryName: String? = null,
    val title: String? = null,
    val issueYear: Long? = null,
    val issueDate: String? = null,
    val faceValue: String? = null,
    val primaryImagePath: String? = null,
)

@Serializable
data class CatalogCodeExportData(
    val publisherCode: String,
    val publisherName: String,
    val codeValue: String,
)
```

---

## 4. Item Resolution & Import Lifecycle

### 4.1 What Happens to Data and Images on Import?

When a bundle containing data and images is imported into Omnix:

1. **Catalog Reference Verification**:
   - The importer verifies that the required `category_schema` (e.g. `stamps`, `coins`) and `country` records exist. Missing categories or countries are auto-created using standard reference initialization.
   - Denominations and symbols are matched or registered.

2. **Item Deduplication & Matching**:
   - **Existing Items**: If an item already exists in the target database (matched via `(data_source_id, data_source_item_id)` or primary catalog publisher code), the importer links the page element to the existing item without overwriting personal notes or custom fields.
   - **New Items**: If an item does not exist, the record is inserted into `reference_item` with newly assigned publisher codes in `reference_item_publisher_code`. It immediately becomes accessible in the general catalog view and inventory screens.

3. **Image Deduplication**:
   - Omnix uses content-addressable storage:
     `CREATE TABLE images (hash TEXT PRIMARY KEY, image_data BLOB NOT NULL, ...)`
   - Bundled Base64 images are decoded and checked against existing image SHA-256 hashes.
   - If the image hash already exists, no duplicate BLOB is written.
   - If new, the image is stored in `images` and linked to `reference_item_image`.

4. **Graceful Fallback for Unlinked Elements**:
   - If an imported page set references items that are neither in the bundle nor found in the local catalog:
     - The page element is saved with `reference_item_id = null`.
     - The box preserves its exact millimeter dimensions (`width`, `height`), `referenceTitle`, `referenceFaceValue`, and `referenceYear`.
     - AlbumEasy generator and Compose preview render the mount box and title seamlessly without errors.
     - A future "Re-link Page Elements" action can resolve these once the user imports the corresponding catalog data.

### 4.2 Name Collision Resolution
If a page set with the same name already exists in the target database:
* First collision: `<Name> (Imported)`
* Subsequent collisions: `<Name> (Imported 2)`, `<Name> (Imported 3)`, etc.

---

## 5. UI Integration Plan

1. **Page Set List Screen (`PageSetListScreen`)**:
   - **Top Bar**: Add "Import Page Set" icon (`Icons.Outlined.FileOpen`).
   - **Card Action**: Add "Export" icon (`Icons.Outlined.FileDownload`) to `PageSetCard`.
2. **Page Set Editor Screen (`PageSetEditorScreen`)**:
   - **Top Bar**: Add "Export Page Set" button.
3. **Export Dialog (`ExportPageSetDialog`)**:
   - Display page set name, page count, and item count.
   - Checkbox: `[x] Include catalog items & images in export bundle`.
   - File output selection via platform file handler.
4. **Import Confirmation Dialog (`ImportPageSetConfirmationDialog`)**:
   - Preview of page set metadata, page count, total items, and collision-renamed title.
   - If bundle contains new items: Checkbox `[x] Import missing catalog items into database`.
   - Completion snackbar displaying: `"Imported '...' (4 pages, 38 items linked, 2 unlinked)"`.

---

## 6. Verification Strategy

### Automated Unit Tests
* **`PageSetExportImportTest.kt`**:
  1. *Round-trip layout test*: Export page set, import into fresh repository, verify page count, sequences, dimensions, margins, and template settings.
  2. *Colnect ID resolution test*: Verify elements resolve to local items sharing `(data_source_id, data_source_item_id)`.
  3. *Catalog code resolution test*: Verify elements resolve using publisher catalog code (e.g. Scott code).
  4. *Name collision suffix test*: Verify duplicate names resolve to `... (Imported)`.
  5. *Unlinked fallback test*: Verify missing items preserve box dimensions and labels without throwing exceptions.
  6. *Bundle import test*: Verify missing catalog items and images are inserted into the database and deduplicated by hash.

### Manual Verification
1. Export a multi-page album with mixed items, spacers, and headers.
2. Import the layout into a clean/secondary workspace.
3. Validate AlbumEasy PDF generation against the imported page set.
