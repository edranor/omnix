# Timbrix Database Design Architecture

This document outlines the architectural decisions and design patterns used in the Timbrix database (`Collectibles.sq`), which is powered by SQLDelight in a Kotlin Multiplatform environment.

## 1. The Hybrid Document-Relational Model

Timbrix manages a diverse catalog of collectibles (e.g., stamps, coins, banknotes). Each category of collectible has drastically different properties:
- **Stamps** require fields like `perforation`, `watermark`, and `gum_type`.
- **Coins** require `metal`, `edge_type`, and `weight`.
- **Banknotes** require `signature`, `security_thread`, and `prefix`.

### Design Choice: JSON Blobs for Dynamic Attributes
To avoid the classic **Entity-Attribute-Value (EAV)** anti-pattern—which leads to an explosion of sparse tables and complex, slow `JOIN` operations—Timbrix employs a **Hybrid Document-Relational Model**. 

Category-specific and highly variable attributes are stored as JSON blobs in a standard SQLite `TEXT` column (e.g., the `details` column in `catalog_item` and `custom_attributes` in `physical_item`).

### Rules for the Hybrid Model
1. **Searchable/Common Fields are Relational:** Fields that apply to almost all items and are frequently used for filtering or sorting (like `issue_year`, `title`, `face_value`) are promoted to standard, structured database columns.
2. **Category Quirks are Documents:** Everything else is packed into the JSON `details` column.
3. **Targeted JSON Extraction:** When a specific dynamic field is needed frequently (e.g., sorting by year from a JSON blob), SQLite's `json_extract` function is used, optionally backed by an index (like `idx_catalog_item_year`).

## 2. "Loose References" for Variants

The schema explicitly omits standard `FOREIGN KEY` constraints for variant relationships:
- `major_variant_root_colnect_id`
- `minor_variant_root_colnect_id`
- `overprint_root_colnect_id`

### Design Choice: Intentional Omission of Constraints
This is **by design**. Timbrix imports its catalog data incrementally from external sources (like Colnect). Because of this asynchronous, piecemeal data ingestion, a variant might be imported into the local database *before* its root parent item is downloaded.

If strict `FOREIGN KEY` constraints were enforced, SQLite would reject the variant insertion, breaking the import process. Loose references allow the system to gracefully handle incomplete local catalogs while preserving the relational link for when the parent item is eventually fetched.

### Indexing Strategy
Even though the references are loose, they are heavily indexed (e.g., `idx_catalog_item_minor_variant`). This guarantees that when an item *is* present in the local database, looking up its variants remains instantaneous and avoids O(n) full table scans.

## 3. Schema Layering Strategy

The database is logically divided into four distinct layers to enforce separation of concerns:

1. **Catalog Layer:** The abstract definitions and rules. This represents the global, immutable knowledge base (e.g., `catalog_item`, `country`, `category_schema`).
2. **Inventory Layer:** The user's actual, physical collections. This tracks ownership, condition, purchase price, and location (`physical_item`, `container`).
3. **Presentation Layer:** The Album Engine. This manages the physical layouts for printing or viewing specific layouts (`printable_album`, `printable_page`, `page_placement`).
4. **Settings Layer:** Key-Value storage for dynamic app configurations, data-driven rules (like transformation rules), and UI preferences that should travel with the user's data (`system_settings`). Local, device-specific settings (like window bounds) remain outside the database in a standard properties file to form a Hybrid Settings Architecture.

## Summary
The Timbrix database deliberately trades some traditional strict relational normalization (like absolute referential integrity and strict column definitions) for the flexibility required to build an offline-capable, incrementally synced app dealing with highly heterogeneous data types.
