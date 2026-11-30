# Recommended Field Displays per Category

This document outlines the most useful fields to display across different views (Table, Card, and Detail) for the most popular collectible categories in the system: Stamps, Coins, and Banknotes.

These recommendations serve as the blueprint for Omnix's compiled factory defaults in `SysCategoryDefaults.kt` (`FACTORY_LAYOUT_BLUEPRINTS` and `GENERIC_LAYOUTS`). In the application, views can be customized per category using the visual Layout Editors, supporting custom column weights, configurable card label column widths, and automatic vertical colon alignment.

## Stamps

### Table View

*Best for scanning and sorting through large lists.*

- **Image** (Thumbnail)
- **Catalog Ref**
- **Country**
- **Title**
- **Issue Date** (or Year)
- **Face Value** / **Denomination**
- **Colors**

### Card View

*Best for visual browsing in a grid/inventory layout.*

- **Image** (Prominent)
- **Catalog Ref**
- **Country**
- **Title**
- **Issue Year**
- **Face Value**

### Detail View

*Comprehensive view of a single item.*

- **Image Gallery**
- **Catalog Ref**
- **Title**
- **Country**
- **Issue Date**
- **Face Value** / **Denomination**
- **Colors**
- **Size**
- **Perforation**
- **Watermark**
- **Format** & **Emission**
- **Gum**
- **Themes** / **Tags**
- **Description**

---

## Coins

### Table View

*Best for scanning and sorting through large lists.*

- **Image** (Thumbnail)
- **Catalog Ref**
- **Country**
- **Title**
- **Issue Year**
- **Face Value**
- **Composition**

### Card View

*Best for visual browsing in a grid/inventory layout.*

- **Image** (Prominent)
- **Catalog Ref**
- **Country**
- **Title**
- **Issue Year**
- **Face Value**

### Detail View

*Comprehensive view of a single item.*

- **Image Gallery**
- **Catalog Ref**
- **Title**
- **Country**
- **Section** (Monarch / Ruler / Era or Specialty Section)
- **Issue Year**
- **Face Value** / **Face Value Inscription** / **Denomination**
- **Composition**
- **Weight**
- **Thickness** / **Shape**
- **Rim** & **EdgeVariety**
- **Orientation**
- **Known mintage** & **Mints**
- **Inscriptions**
- **Additional Text**
- **Themes** / **Tags**
- **Description**

---

## Banknotes

### Table View

*Best for scanning and sorting through large lists.*

- **Image** (Thumbnail)
- **Catalog Ref**
- **Country**
- **Title**
- **Issue Year**
- **Face Value**
- **Printers**

### Card View

*Best for visual browsing in a grid/inventory layout.*

- **Image** (Prominent)
- **Catalog Ref**
- **Country**
- **Title**
- **Issue Year**
- **Face Value**

### Detail View

*Comprehensive view of a single item.*

- **Image Gallery**
- **Catalog Ref**
- **Title**
- **Country**
- **Section** (Monarch / Ruler / Era or Specialty Section)
- **Issue Year**
- **Face Value** / **Face Value Inscription** / **Denomination**
- **Size**
- **Composition**
- **Printers**
- **Signatures**
- **Distribution**
- **Themes** / **Tags**
- **Description**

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
- **Header & Core Tabs**: Structured inspection across **`Details`**, **`Catalogs`**, **`Themes`**, **`Variants`**, **`Sets`**, **`Images`**, **`Inventory`**, and **`Notes`** (chronological specimen/inquiry notes).
- **Images Tab**: Displays both official catalog reference photos and owned copy photos side-by-side with segmented filter chips (`All`, `Catalog`, `Inventory`), provenance badges (`Cat.` vs `Inv: [Condition] • [Location]`), image captions, and full-screen lightbox zoom/pan inspection.
- **Inventory Tab**: Card-based list of all owned, for-sale, wanted, and disposed physical copies with specimen photo thumbnails, condition grades, locations, lot/certification details, selling status, and color-coded gain/loss badges.
