# Recommended Field Displays per Category

This document outlines the default fields displayed across different views (Table, Card, Gallery, and Detail) for Omnix's built-in collectible categories: Stamps, Coins, Banknotes, and Generic.

These layouts match Omnix's compiled factory defaults loaded by `SysCategoryDefaults.kt` (`FACTORY_LAYOUT_BLUEPRINTS` and `GENERIC_LAYOUTS`) from `shared/src/commonMain/composeResources/files/blueprints/` (`stamps_layouts.json`, `coins_layouts.json`, `banknotes_layouts.json`, and `generic_layouts.json`). In the application, views can be customized per category using the visual Layout Editors, supporting custom column weights, configurable card label column widths, and automatic vertical colon alignment.

## Stamps

*Blueprint: `shared/src/commonMain/composeResources/files/blueprints/stamps_layouts.json`*

### Table View (`CATALOG_LIST_TABLE`)

*Best for scanning and sorting through large lists.*

- **Images** (Thumbnail)
- **Catalog Ref** (abbreviated `Catalog`)
- **Issue Date** (abbreviated `Issued`)
- **Face Value** (abbreviated `FV`)
- **Colors**
- **Size**
- **Perforation**
- **Title**
- **Subject**

### Card View (`CATALOG_LIST_CARD`)

*Best for visual browsing in a grid/inventory layout (`showImages: true`, `titleFieldCount: 2`).*

- **Header:** **Catalog Ref**, **Title**
- **Body:** **Subject**, **Country**, **Issue Date**, **Face Value**, **Variant**, **Colors**, **Size**, **Perforation**, **Watermark**, **Format**, **Emission**, **Description**

### Gallery View (`CATALOG_LIST_GALLERY`)

- **Primary Caption:** `Catalog Ref`
- **Secondary Caption:** `Issue Date`

### Detail View (`CATALOG_DETAILS`)

*Comprehensive view of a single item.*

- **Header (`{catalog_ref} {title}`):** **Country**, **Section**, **Subject**, **Image Gallery**, **Issue Date**, **Issue Year**, **Face Value**, **Colors**, **Size**, **Perforation**, **Watermark**, **Format**, **Emission**, **Gum**, **Printers**
- **Description:** **Description**
- **Reference Information:** **Data Source**, **Data Source Item ID**, **Item UUID** (`id`, read-only)

---

## Coins

*Blueprint: `shared/src/commonMain/composeResources/files/blueprints/coins_layouts.json`*

### Table View (`CATALOG_LIST_TABLE`)

*Best for scanning and sorting through large lists.*

- **Images** (Thumbnail)
- **Country Code** (abbreviated `Country`)
- **Catalog Ref** (abbreviated `Catalog`)
- **Issue Date** (abbreviated `Issued`)
- **Face Value**
- **Composition**
- **Title**

### Card View (`CATALOG_LIST_CARD`)

*Best for visual browsing in a grid/inventory layout (`titleFieldCount: 2`).*

- **Header:** **Title**, **Country**
- **Body:** **Catalog Ref**, **Issue Date**, **Face Value**, **Composition**, **Variant Note**, **Variant**, **Description**

### Gallery View (`CATALOG_LIST_GALLERY`)

- **Primary Caption:** `Catalog Ref`
- **Secondary Caption:** `Issue Date`

### Detail View (`CATALOG_DETAILS`)

*Comprehensive view of a single item (variant sub-heading `${Variant Note}`).*

- **Header (`${Catalog Ref} ${Title}`):** **Country**, **Section**, **Image Gallery** (right-aligned), **Issue Date**, **Face Value**, **Composition**, **Edge** (`EdgeVariety`), **Orientation**, **Shape**, **Inscriptions**, **Rim**, **Weight**, **Thickness**, **Mints**, **Known Mintage** (`Known mintage`), **Description**, **Variant Note**
- **Reference Information:** **Data Source**, **Data Source Item ID**, **Item UUID** (`id`, read-only)

---

## Banknotes

*Blueprint: `shared/src/commonMain/composeResources/files/blueprints/banknotes_layouts.json`*

### Table View (`CATALOG_LIST_TABLE`)

*Best for scanning and sorting through large lists.*

- **Images** (Thumbnail)
- **Catalog Ref** (abbreviated `Catalog`)
- **Issue Date** (abbreviated `Issued`)
- **Face Value**
- **Printers**
- **Size**
- **Title**

### Card View (`CATALOG_LIST_CARD`)

*Best for visual browsing in a grid/inventory layout (`titleFieldCount: 2`).*

- **Header:** **Catalog Ref**, **Title**
- **Body:** **Country**, **Issue Date**, **Face Value**, **Variant**, **Size**, **Description**

### Gallery View (`CATALOG_LIST_GALLERY`)

- **Primary Caption:** `Catalog Ref`
- **Secondary Caption:** `Issue Date`

### Detail View (`CATALOG_DETAILS`)

*Comprehensive view of a single item.*

- **Header (`{catalog_ref} {title}`):** **Country**, **Section**, **Image Gallery**, **Issue Date**, **Issue Year**, **Face Value**, **Size**, **Printers**, **Composition**, **Signatures**, **Distribution**, **Description**
- **Reference Information:** **Data Source**, **Data Source Item ID**

---

## Generic

*Blueprint: `shared/src/commonMain/composeResources/files/blueprints/generic_layouts.json`*

### Table View (`CATALOG_LIST_TABLE`)

- **Images** (Thumbnail)
- **Catalog Ref**
- **Title**
- **Issue Date**

### Card View (`CATALOG_LIST_CARD`)

- **Images**
- **Title**

### Detail View (`CATALOG_DETAILS`)

- **Header (`{catalog_ref} {title}`):** **Country**, **Section**, **Image Gallery** (centered)
- **Technical Details:** **Issue Date** (`issued`), **Issue Year** (`issue_year`)
- **Description:** **Description**
- **Reference Information:** **Catalog Ref**, **Publisher**, **Themes**, **Data Source**, **Data Source Item ID**

---

## Inventory & Copy Views (All Categories)

Beyond reference catalog data, physical specimen tracking benefits from standard lifecycle, financial, and condition fields across all categories:

### Inventory Table / Card View
- **Specimen Photo** (Thumbnail preview from `inventory_item_image`)
- **Catalog Ref** & **Title**
- **Condition Grade** (e.g., MNH, VF, XF, Proof)
- **Status** (`Owned`, `For Sale`, `For Sale (Invalid)`, `Reserved`, `Wanted`, `In Transit`, `Sold`, `Traded`, `Disposal`)
- **Location** (Full storage path, e.g. `Safe > Box 2 > Tray A`)
- **Lot** (Optional parent acquisition/bulk lot reference)
- **Quantity**
- **Purchase Price** & **Additional Costs** (e.g., grading/auction fees)
- **Current Value** / **Asking Price** & **Selling Channel / SKU** (when published via Storefront/BackOffice)
- **Certification** (Grading service, numeric/letter grade, certificate number)
- **Unrealized Gain / Loss** (Auto-computed: `Current Value - Total Cost`)
- **Acquired From** (Vendor, dealer, auction house)
- **Realized Disposition Fields** (When status is `Sold`, `Traded`, or `Disposal`):
  - **Sold Price / Trade Credit**
  - **Sold / Trade Date**
  - **Realized Gain / Loss** (Auto-computed: `Sold Price - Total Cost`)
  - **Buyer / Counterparty Notes**

### Item Details Multi-Layer View
- **Header & Core Tabs**: Structured inspection across 9 sidebar tabs in `ReferenceItemDetailsScreen.kt` (in exact order): **`Details`**, **`Images`**, **`Catalogs`** *(conditional, when `showCatalogsAsTab` is enabled)*, **`Tags`**, **`Themes`**, **`Variants`**, **`Sets`**, **`Inventory`**, and **`Notes`** (chronological specimen/inquiry notes).
- **Images Tab**: Displays both official catalog reference photos and owned copy photos side-by-side with segmented filter chips (`All`, `Catalog`, `Inventory`), provenance badges (`Cat.` vs `Inv: [Condition] • [Location]`), image captions, and full-screen lightbox zoom/pan inspection.
- **Inventory Tab**: Card-based list of all owned, for-sale, wanted, and disposed physical copies with specimen photo thumbnails, condition grades, locations, lot/certification details, selling status, and color-coded gain/loss badges.
