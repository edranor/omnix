# Timbrix User Manual

Welcome to **Timbrix** — a modern, flexible, and cross-platform application for managing collectibles (stamps, coins, banknotes, and more). Timbrix allows you to store, organize, and export your entire collection securely using standard SQLite databases.

This manual will guide you through the core features of the application.

---

## Table of Contents
1. [Databases (Workspaces)](#databases-workspaces)
2. [Reference Data](#reference-data)
3. [Catalog & Items](#catalog--items)
4. [Data Export & Import (JSON & CSV)](#data-export--import-json--csv)
5. [Transformation Rules](#transformation-rules)
6. [Settings](#settings)

---

## Databases (Workspaces)

Timbrix allows you to create multiple isolated environments for your collections, known as **Databases**. Each database is stored locally as an independent SQLite `.db` file on your device.

- **Create Database**: Click the **New Database** button, enter a name (press *Enter* to save), and Timbrix will generate a fresh environment.
- **Switch Database**: You can seamlessly switch between different databases at any time. When opening the app, it automatically reconnects to the last used database.
- **Delete Database**: From the database selection screen, you can permanently delete a database to free up space. (Note: Deleting a database permanently removes all data within it).

---

## Reference Data

To maintain a clean and standardized catalog, Timbrix uses **Reference Data**. Reference Data acts as building blocks for your collection items. You can manage Reference Data in their respective tabs.

- **Categories**: Define what types of items you are collecting (e.g., Stamps, Coins). Categories are incredibly powerful because they support custom **UI Schemas** and **Validation Schemas**. This allows you to define custom dynamic fields specifically for that category. You can also assign a **Global Default Catalog** (e.g., Michel, Scott) for the category.
- **Countries**: Define the countries or territories of origin for your items. Countries can also store their own default catalog overrides.
- **Denominations**: Define currencies and values (e.g., Cents, Francs, Pence).
- **Conditions**: Standardize item conditions (e.g., Mint Never Hinged, Used, Fine).
- **Data Sources**: Record where you acquired the data or items.
- **Catalogs/Publishers**: Keep track of official reference catalogs (e.g., Michel, Yvert et Tellier).

*Tip: When creating or editing Reference Data, the first input field is focused automatically. You can quickly save changes by pressing the **Enter** key!*

---

## Catalog & Items

The **Catalog** is where you store your actual collection. 

- **Dynamic Fields**: Because categories define their own UI Schemas, a Stamp might show fields like "Watermark" or "Perforation", whereas a Coin might show "Weight" and "Diameter".
- **Catalog Codes**: Items can be linked to official publisher catalogs (e.g., Scott: #456, Michel: #123).

You can easily navigate through your catalog using the intuitive list and table views, sorting and filtering items based on their properties.
- **Advanced Sort Builder**: Create complex, multi-field sorting rules with the visual Sort Builder. It automatically handles both standard properties and dynamic custom fields.
- **Datasets**: Save your current Search and Sort queries as a "Dataset" so you can instantly return to a specific view of your collection later. 

A sticky status bar at the bottom of the screen keeps you oriented by displaying your active database, category, and dataset context, along with current item counts and centralized pagination controls.

### Viewing and Editing Items
Clicking on an item in the catalog will open the **Item Details Screen**, providing a comprehensive view of the item across several tabs:
- **Details**: Displays standard and dynamic properties based on the category's UI schema.
- **Images**: View and manage images associated with the item.
- **Tags**: Assign and remove custom tags to organize your collection.
- **Variants**: Explore related items (major, minor, and overprint variants). When a variant group's base item is missing from your database, Timbrix will explicitly indicate that the root item could not be found to help explain flat hierarchies.

You can edit an item by clicking the Edit (pencil) icon from the Item Details Screen. The **Edit Item Dialog** allows you to seamlessly modify item properties, upload or delete images, manage catalog references, and organize tags. It features built-in validation based on the category schema to ensure data integrity.

---

## Data Transfer & Security (Import/Export vs Backup/Restore)

Timbrix handles your data through two distinct paradigms: **Backup/Restore** and **Data Import/Export**. Understanding the difference is key to keeping your data safe and shareable.

### 1. Backup / Restore (Security & Snapshots)
- **Destructive/Overwrite**: Restoring from a backup will **completely replace and destroy** your current database.
- **Purpose**: To secure your entire database against loss or corruption.
- **What it includes**: Everything. A backup is a 1:1 clone of your SQLite `.db` file. It includes all catalog reference data, all system settings, and **all of your personal, user-related inventory data** (e.g., quantities owned, purchase prices, private notes, wishlists).
- **Use case**: Moving your entire collection state safely from an old computer to a new computer, or saving a snapshot before making bulk changes.

### 2. JSON & CSV Import / Export (Sharing & Curation)
- **Non-Destructive/Merge**: Importing a JSON or CSV will safely **merge** with your existing database—adding new rows and updating existing ones without destroying unrelated data.
- **Purpose**: To transfer *catalog* data and *layouts* between machines or with other collectors, **without leaking your personal inventory**.
- **What it includes**: The catalog definitions (items, categories, countries), and importantly, your **System Settings** (like custom column layouts and transformation rules). It explicitly *excludes* private inventory data.
- **Use case**: You've created a beautifully curated catalog for a specific set of stamps with custom data columns, and you want to share that catalog structure with a friend.

#### Exporting to JSON (Highly Recommended)
JSON is the native and most powerful format for data transfers in Timbrix.
- **Images Included**: Unlike CSVs, exporting to JSON seamlessly embeds all your item images directly into the file. When you or a friend imports this JSON, the images are automatically recreated and linked!
- **System Settings**: Your custom rules and table layouts are automatically embedded within the file structure.
- **Data Integrity**: JSON perfectly preserves complex hierarchical structures (like Reference Data) without any risk of spreadsheet formatting errors.

#### Exporting to CSV
When you export a category to a CSV, Timbrix writes all standard properties along with all dynamic details defined by your UI schemas.
- **Images Not Included**: Due to format limitations, CSV exports cannot contain your item images.
- **System Settings**: Custom rules and table layouts are embedded as a JSON string in the CSV header. (Tip: You can even export an *empty* dataset just to share your custom settings!)
- **Metadata**: Timbrix seamlessly embeds its own JSON serialization representations of your Reference Data right into the CSV. These columns are grouped at the very end of the row so they don't clutter your view when editing in Excel. 

#### Importing Data
- **Timbrix JSON & CSV**: When you import a native Timbrix file, the app intelligently scans the metadata tags and rebuilds the exact database structure. If your categories, countries, or default catalogs don't exist in the current database, Timbrix will recreate them perfectly. You will also be prompted to optionally import any custom **System Settings** found in the file.
- **Colnect CSVs**: If you have exported data from Colnect, you can import that CSV directly. Timbrix will detect that it is not a native file and map the fields accordingly.

---

## Transformation Rules

When importing items from external systems (like Colnect), the incoming data might be split across multiple fields that you want combined. **Transformation Rules** let you automate the creation of calculated fields based on string templates.

You can create rules to automatically concatenate or calculate new fields from existing ones (e.g., combining a "Width" field and a "Height" field into a single "Size" field using the format `${Width}x${Height}mm`).

---

## Settings

The **Settings** menu lets you configure application-wide preferences. 
- **Auto-save**: Customize how frequently Timbrix saves your workspace state.
- **Theme**: Customize the visual appearance of your application.

---

*Thank you for using Timbrix!*
