# Omnix Local Plugins

Omnix supports an advanced **Two-Way Plugin Architecture**, allowing you to execute external scripts seamlessly from any item's detail view, or in bulk across multiple selected items.

> [!NOTE]
> **Two-Way Local Plugins vs. Custom Importer Plugins**:
> - **Two-Way Local Plugins** (described in this document) run as standalone external OS processes (Python, Node.js, Shell, etc.) communicating via `stdin`/`stdout` JSON pipes. They are used to enrich, inspect, or bulk-update existing catalog items.
> - **Custom Importer Plugins** (configured in **Settings > Importers**) are lightweight JavaScript scripts executed directly within Omnix's embedded **QuickJS runtime** to parse arbitrary CSV files into Omnix JSON during dataset imports.

Plugins can be written in any language (Python, Node.js, Bash, Rust, Go, etc.) as long as they can read JSON from standard input (`stdin`) and write a JSON response to standard output (`stdout`).

## The Data Protocol

When a plugin is executed, Omnix passes the selected item(s) to the plugin's `stdin`. To support both single-item and bulk execution uniformly, your plugin should be prepared to receive either a single JSON object (one item) or a JSON array of objects (multiple items).

### Expected Output Format

Your plugin must output a JSON response containing the updates. The recommended approach is to use the `UPDATE_ITEMS` action with the `bulkUpdates` dictionary, which maps item IDs to their respective updated fields.

```json
{
  "success": true,
  "action": "UPDATE_ITEMS",
  "displayMessage": "Successfully processed the items.",
  "bulkUpdates": {
    "item-uuid-1": {
      "face_value": "2/6",
      "PluginTest": "This goes into the details map."
    },
    "item-uuid-2": {
      "face_value": "1/2"
    }
  },
  "trigger_reports": [
    "WEB_SHOWCASE",
    "Self-Contained Web Showcase",
    {
      "report": "INVENTORY_JSON",
      "parameters": {
        "redact_financials": false
      }
    }
  ]
}
```

*Note: Any fields you return in the updates dictionary that match native core fields (like `face_value_num` or `face_value`) will update the native database columns. Any unrecognized fields will automatically be merged into the item's dynamic JSON `details` map.*

### Triggering Reports from Plugins
Plugins can request reports to be generated automatically upon completion by declaring `trigger_reports` (or `triggerReports`).
- Target reports can be specified by programmatic `code` (e.g. `"WEB_SHOWCASE"`), display `name`, or internal `id`.
- Reports can be parameterized individually via an object: `{"report": "CODE", "parameters": {...}}`.
- Target reports must have **Allow execution from plugins and scripts** enabled in their trigger configuration.

---

## Bundled Built-in Plugins (1-Click Enable)

Omnix comes bundled with core plugins stored in application resources. On application startup, Omnix automatically extracts them to your local `Documents/Omnix/Config/Plugins/` directory without overwriting local modifications.

To activate any of the plugins registered in `manifest.json`:
1. Open **Settings > Tools & Plugins** (under *Advanced*).
2. Click **Plugin Library**.
3. Click **Enable** next to the desired tool:
   - **Coin Data Sanitizer (`coin_sanitizer_plugin.py` / `coin_sanitizer.py`)**: Standardizes messy titles, corrects denomination typos (e.g. `pennyd` &rarr; `Penny`, `2'6` &rarr; `2/6`), scopes GB monarch/specialty sections, and calculates pre-decimal face values. Scoped to `coins`, `medals`, and `tokens`.
   - **Stamp Data Sanitizer (`stamp_sanitizer_plugin.py` / `stamp_sanitizer.py`, `builtin_stamp_sanitizer`)**: Cleans messy stamp titles into core Subject and Additional Text, strips leaked grades/catalog codes, and normalizes perforations, colors, and pre-decimal face values (`MANUAL` hook, scoped to `stamps`).
   - **Catalog & Numista Enricher (`enrich_catalog.py`, `builtin_catalog_enricher`)**: Enriches coins with Spink, KM#, and Numista N# catalog codes and technical specifications using offline concordances and the Numista API (`MANUAL` hook, scoped to `coins`, `medals`, and `tokens`).
   - **Event Hook Tester (`event_hook_tester.py`)**: Tests reactive event triggers (`ON_ITEM_UPDATED`) and inspects event metadata and database item records.
   - **Image Feature Indexer (`image_indexer.py`)**: Multi-threaded OpenCV feature extractor computing 64-bit DCT pHash, 64-bit gradient dHash, 64-bin 3D HSV color histograms, and ORB keypoint descriptors stored in SQLite (`image_index`). Automatically triggered on `ON_IMAGE_CHANGED`.
   - **Image Disk Exporter (`image_exporter.py`)**: Exports images stored in the SQLite database to an external folder (default: `~/OmnixImages`) with SHA-256 deduplication and configurable conflict handling (`--conflict=overwrite`, `backup`, or `skip`). Automatically triggered on `ON_IMAGE_CHANGED` (or run manually with `--all`).
   - **Sample Python Plugin (`samples/sample_plugin.py`)**: Clean boilerplate demonstrating `stdin`/`stdout` JSON IPC (`MANUAL` hook).
   - **React TSX Component (`react_exporter.js`)**: Exports report items as an interactive TypeScript React functional component (`.tsx`) via the `REPORT_EXPORTER` hook.
   - **Sync Listing Prices to Valuation (`sync_listing_valuations.py`)**: Copies Storefront listing asking prices (`inventory_item_storefront.asking_price`) into `inventory_item_financial.current_value` and logs entries in `inventory_item_valuation_history`. Respects `valuation_locked` items and fills unvalued items by default; customize via `--all`, `--multiplier 0.85`, `--overwrite`, `--lock`, or `--dry-run`.
   - **Catalog Page Image Extractor (`catalog_page_extractor.py`)**: Cleans photographed catalog pages and extracts state catalog baselines as JSON or CSV using Local Ollama, Google Gemini, or OpenCode Vision (`BASELINE_EXTRACTOR` hook).
   - **UPA Auction PDF to OMC Preprocessor (`upa_to_omc.py`)**: Converts Universal Philatelic Auctions (UPA) Catalogue and Prices Realised PDFs into an Omnix Market Comps (`.omc.json`) feed via the `OMC_EXTRACTOR` hook. Enable in **Settings > Tools & Plugins > Plugin Library** and run it either from **Settings > Tools & Plugins** or via **Valuation Assistant > Comparable Sales & Spot > Convert Auction / eBay File**.
   - **eBay Sold (HTML / CSV) to OMC Converter (`ebay_to_omc.py`, uses `ebay_catalog_common.py`)**: Converts saved eBay Sold search pages (`.html`), Seller Hub Product Research tables, or browser table-exporter `.csv`/`.tsv` files into an Omnix Market Comps (`.omc.json`) feed via the `OMC_EXTRACTOR` hook. Filters out job lots, multiples, price ranges, and hidden Best Offer prices automatically.
   - **eBay Multi-Item Sold Search (`ebay_sold_search.py`, uses `ebay_catalog_common.py`)**: Runs from Catalog/Inventory table/row menus (`MANUAL` hook) or directly from **Valuation Assistant > Comparable Sales & Spot > Search eBay Sold**. Builds compact eBay Boolean OR-group Sold searches (240/page) scoped by country, publisher, and eBay category (`_sacat=260` stamps / `_sacat=11116` coins), automatically falling back to a 1-tab HTML batch launcher when matched items exceed `--max-tabs` (default: 3). Customize flags in **Settings > Tools & Plugins** (`--site ebay.com`, `--publisher SG`, `--batch-size 15`, `--max-tabs 3`, `--mode research`, `--no-exclusions`).
   - **StampAuctionNetwork (SAN) to OMC Converter (`san_to_omc.py`, uses `omc_common.py` + `ebay_catalog_common.py`)**: Converts saved StampAuctionNetwork Prices Realized pages (`.html`/`.csv`/`.tsv`) into `.omc.json` feeds (`OMC_EXTRACTOR` hook) with Scott/Unitrade/SG/Michel/Yvert extraction, fault tagging, and optional buyer's premium.
   - **Delcampe Closed Sales to OMC Converter (`delcampe_to_omc.py`, uses `omc_common.py` + `ebay_catalog_common.py`)**: Converts saved Delcampe Closed Sales pages (`.html`/`.csv`/`.tsv`) into `.omc.json` feeds (`OMC_EXTRACTOR` hook) with English/French/German grade & fault detection and European decimal comma pricing (`18,50 €`).
   - **NumisBids Auction Results to OMC Converter (`numisbids_to_omc.py`, uses `omc_common.py` + `ebay_catalog_common.py`)**: Converts saved NumisBids coin & banknote auction results (`.html`/`.csv`/`.tsv`) into `.omc.json` feeds (`OMC_EXTRACTOR` hook) supporting KM#, Spink/Seaby, RIC, Crawford, Sear, Pick, Friedberg, Yeoman, and Davenport references, multilingual coin grading, and numismatic fault tags.
   - **Sixbid Auction Archive to OMC Converter (`sixbid_to_omc.py`, uses `omc_common.py` + `ebay_catalog_common.py`)**: Converts saved Sixbid coin & banknote archive pages (`.html`/`.csv`/`.tsv`) into `.omc.json` feeds (`OMC_EXTRACTOR` hook) with European/Swiss price formats (`1.250 €`, `CHF 1'400`), banknote `Pick` & coin catalog extraction, and optional buyer's premium.
   - **Generic CSV / TSV to OMC Converter (`csv_to_omc.py`, uses `omc_common.py` + `ebay_catalog_common.py`)**: Universal spreadsheet-to-OMC converter (`OMC_EXTRACTOR` hook) with automatic delimiter & header alias detection, explicit column-name overrides, and automatic stamp/coin fallback parsing.

### Additional Bundled Utility Scripts (Manual Tool Registration)
The following scripts are also extracted to `Documents/Omnix/Config/Plugins/` for manual configuration under **Settings > Tools & Plugins > Add Tool**:
- **`image_search_bridge.py`:** External Python visual search bridge using OpenCV feature extraction.
- **`british_penny_fix.py`:** Batch standardizer for British Queen Victoria penny denominations and catalog designations.
- **`pre_decimal_converter.py`:** Standalone normalizer for historical British notation (`2'6s` &rarr; `2/6`, `6p` &rarr; `6d`, `10s` &rarr; `10/-`) and numeric pence (`face_value_num`).

If you ever wish to revert any bundled scripts to factory defaults, click **Restore Default Files** in the **Plugin Library** dialog.

---

## Reactive Event Hooks & Environment Variables

When a plugin is assigned a lifecycle hook (`ON_ITEM_UPDATED`, `ON_IMAGE_CHANGED`, `ON_ITEM_IMPORTED`, `ON_REPORT_COMPLETED`, `ON_BACKUP_COMPLETED`), Omnix executes the plugin in the background when the corresponding domain event occurs.

### Environment Variables
Omnix sets the following environment variables for child processes:
- `OMNIX_EVENT_NAME`: Name of the triggering domain event (e.g. `ITEM_UPDATED`, `IMAGE_CHANGED`).
- `OMNIX_HOOK_NAME`: Name of the registered hook (e.g. `ON_ITEM_UPDATED`).
- `OMNIX_ITEM_ID`: Target item identifier (if applicable).
- `OMNIX_CATEGORY_ID`: Category identifier of the target item.
- `OMNIX_DB_PATH`: Path to the active SQLite database file.

### Argument Placeholders & Quoting
Command arguments support placeholder replacement:
- `--event {event}` &rarr; substituted with `OMNIX_EVENT_NAME`
- `--item {item_id}` &rarr; substituted with `OMNIX_ITEM_ID`
- `--hook {hook}` &rarr; substituted with `OMNIX_HOOK_NAME`

Omnix's argument tokenizer preserves single and double quotes, allowing arguments like `--dir "My Collection/Images"` to be passed safely without breaking on spaces.

---

## Included Samples
Inside the `samples/` directory and plugins root:
- `event_hook_tester.py` (Python 3): Tests reactive event-driven hooks.
- `samples/sample_plugin.py` (Python 3): Standard two-way JSON stdio plugin.
- `samples/sample_plugin.js` (Node.js): JavaScript two-way plugin.
- `samples/sample_plugin.sh` (Bash & jq): Shell two-way plugin.

---

## How to Configure a Custom Plugin Manually

To register your own custom plugin (such as the Node.js sample) manually:

1. **Open Omnix Settings**: Navigate to **Settings > Tools & Plugins**.
2. **Add a New Tool**: Click the **Add Tool** button.
3. **Configure the Tool**:
   - **Name**: Enter a human-readable name for your tool (e.g., `Node.js Sample Plugin`).
   - **Type**: Select **Local Plugin** from the dropdown menu.
   - **Executable Path**: Enter the path to your interpreter or executable (`/usr/bin/python3`, `/usr/bin/node`, etc.).
   - **Arguments**: Enter the script name or relative path inside `Documents/Omnix/Config/Plugins/` (e.g. `samples/sample_plugin.js` or `my_script.py`).
4. **Save**: Click **Save** to apply your changes.

## Testing Your Plugin
1. Navigate to the **Catalog** screen.
2. For single-item execution: Click an item and select the tool from the Details view toolbar (or row context menu).
3. For bulk execution: Check multiple items in the Table view, click the **Bulk Actions** menu, and select your plugin.

The Omnix UI displays a loading indicator while the script runs in the background. Once the script finishes, a notification appears with `displayMessage`, and the catalog/details view refreshes automatically.
