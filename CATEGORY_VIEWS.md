# Recommended Field Displays per Category

This document outlines the most useful fields to display across different views (Table, Card, and Detail) for the most popular collectible categories in the system: Stamps, Coins, and Banknotes.

These recommendations serve as the blueprint for Omnix's compiled factory defaults in `SysCategoryDefaults.kt` (`STAMP_CATEGORY_SCHEMA_DEFAULT`, `COIN_CATEGORY_SCHEMA_DEFAULT`, `BANKNOTE_CATEGORY_SCHEMA_DEFAULT`, and `FACTORY_LAYOUT_BLUEPRINTS`). In the application, views can be customized per category using the visual Layout Editors, supporting custom column weights, configurable card label column widths, and automatic vertical colon alignment.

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
