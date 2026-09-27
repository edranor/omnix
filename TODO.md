# Omnix Roadmap & TODO List

## Active / Prospective Roadmap (Ranked by Priority)

- [ ] **Album Page Visual Progress Mode (Color Owned / Grayscale Missing)**: In the Page Editor and visual preview, add an interactive "Collection Progress" preview toggle that renders owned inventory items in full color (optionally displaying personal specimen photos) and unowned/missing reference items in desaturated monochrome grayscale, providing an instant visual progress board of collection completeness on album pages.
- [ ] **Investigate Visual Image Search**: Use OpenCV (JavaCV) feature matching (ORB/SIFT) to allow users to search the database using a phone photo of an item. Pre-calculate and store image feature descriptors in the SQLite database during import for fast matching.
- [ ] **Mobile Sync Engine**: Evaluate lightweight peer-to-peer / local network sync between desktop workspace databases and mobile clients (see `MOBILE_SYNC_PROPOSAL.md`).

## Completed Milestones

- [x] **Sets & Series (Valuation & Completeness Tracking)**: First-class set curation with definitive and commemorative issue grouping, heuristic auto-discovery review queue, completeness-driven set valuations (with partial set missing-item deductions), weighted pro-rata allocation engine (Catalog Price Ratio ➔ Face Value Ratio ➔ Equal Split) with remainder-cent reconciliation, tabbed detail views, and dedicated Collections drawer organization.
- [x] **Templated Reporting System & Static Website Creator**: Unified SQLite report definition schema (`report_definition_view`) and Pebble-based generation engine supporting single-file outputs (HTML, CSV, Markdown, JSON) and multi-file directory bundles (Astro/Hugo static site generator bundles with high-resolution image assets and `site.json` manifest). Pre-seeded with 15 built-in system reports loaded from `composeResources` (including Valuation, Audit Checklist, Want List, Financial Performance, Tax Dispositions, CSV/JSON Exports, Digital Exhibits, Certified Registry, Duplicates Sheet, and KPI Dashboards). Features format-tailored starter boilerplates, interactive template variable cheat sheet, native template file export/import, automated privacy sanitization, and categorized alphabetical report navigation.
- [x] **Static Website Publishing**: Static Markdown / Astro collection exporter for public web showcase realized as a first-class batch execution mode of the Templated Reporting System (see `STATIC_WEB_PUBLISHING_PROPOSAL.md`).
- [x] **Collector Inventory Lifecycle & Financials**: Added `current_value`, `acquired_from`, `sold_price`, `sold_date`, `disposition_notes`, unrealized gain/loss, and realized gain/loss calculations.
- [x] **Unified Dual-Layer Image Architecture**: Unified gallery viewing with filter chips (`All`, `Catalog Reference`, `Owned Copies`), provenance badges, captions, lightbox inspection, and specimen-to-standard comparison.
- [x] **Embedded QuickJS Importer Engine**: Integrated QuickJS runtime for custom user JavaScript parsing scripts and built-in Colnect CSV preprocessing.
- [x] **Page Sets Engine Decoupling**: Printable album generation decoupled from physical storage locations into flexible Page Sets with Jinja/Pebble templating, vertical spacers, and row alignment.
- [x] **Bulk Operations & Extension Menus**: Batch additions to inventory/wishlists, bulk status transitions, bulk location transfers, and bulk plugin execution.
- [x] **View-Specific Layout Editors & Blueprints**: Fine-grained column settings, card label widths, vertical colon alignment, and 3-tier blueprint hierarchy.
