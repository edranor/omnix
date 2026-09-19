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
- **Issue Year**
- **Face Value** / **Denomination**
- **Composition**
- **Weight**
- **Thickness** / **Shape**
- **Rim** & **EdgeVariety**
- **Orientation**
- **Known mintage** & **Mints**
- **Inscriptions**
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
- **Issue Year**
- **Face Value** / **Denomination**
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
- **Status** (`Owned`, `Wanted`, `In Transit`, `Sold`, `Traded`)
- **Location** (Full storage path, e.g. `Safe > Box 2 > Tray A`)
- **Quantity**
- **Purchase Price**
- **Current Value** (Market replacement valuation)
- **Unrealized Gain / Loss** (Auto-computed: `Current Value - Purchase Price`)
- **Acquired From** (Vendor, dealer, auction house)
- **Realized Disposition Fields** (When status is `Sold` or `Traded`):
  - **Sold Price / Trade Credit**
  - **Sold / Trade Date**
  - **Realized Gain / Loss** (Auto-computed: `Sold Price - Purchase Price`)
  - **Buyer / Counterparty Notes**

### Item Details Multi-Layer View
- **Images Tab**: Displays both official catalog reference photos and owned copy photos side-by-side with segmented filter chips (`All`, `Catalog Reference`, `Owned Copies`), provenance badges (`Catalog Reference` vs `Owned Copy: [Condition] • [Location]`), image captions, and full-screen lightbox zoom/pan inspection.
- **Inventory Tab**: Card-based list of all owned, wanted, and disposed physical copies with specimen photo thumbnails, condition grades, locations, acquisition sources, and color-coded gain/loss badges.
