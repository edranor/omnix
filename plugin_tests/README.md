# Omnix Plugins & Test Suite

This directory contains the developer test harness and runners for Omnix local plugins.

## Architecture & Canonical Locations

To ensure zero-configuration, 1-click installation on desktop and consistent distribution across platforms:
- **Canonical Bundled Plugins**: Reside in [`shared/src/commonMain/composeResources/files/plugins/`](../shared/src/commonMain/composeResources/files/plugins/).
- **Automatic Deployment**: On startup, `BundledPluginsManager` unpacks bundled plugins into the user's local application directory (`~/Documents/Omnix/Config/Plugins/`).
- **Plugins Documentation**: See [`shared/src/commonMain/composeResources/files/plugins/README.md`](../shared/src/commonMain/composeResources/files/plugins/README.md) for the complete user & developer guide on Two-Way JSON stdio plugins, reactive event hooks, and report triggers.

## Directory Structure

```
plugin_tests/
├── README.md                          # This file
├── run_tests.py                       # Python test suite runner
└── tests/                             # Automated tests targeting canonical Compose Resources plugins
    ├── test_british_penny_fix.py
    ├── test_catalog_page_extractor.py
    ├── test_csv_to_omc.py
    ├── test_delcampe_to_omc.py
    ├── test_ebay_sold_search.py
    ├── test_ebay_to_omc.py
    ├── test_event_hook_tester.py
    ├── test_image_indexer.py
    ├── test_numisbids_to_omc.py
    ├── test_pre_decimal_converter.py
    ├── test_san_to_omc.py
    ├── test_sixbid_to_omc.py
    ├── test_sync_listing_valuations.py
    └── test_upa_to_omc.py
```

## Running Plugin Tests

Run all plugin unit tests using the test runner:

```bash
python3 plugin_tests/run_tests.py
```

Or run via `unittest` discovery directly:

```bash
python3 -m unittest discover -s plugin_tests/tests -p "test_*.py"
```

To point the 4 core plugin tests (`test_british_penny_fix.py`, `test_event_hook_tester.py`, `test_image_indexer.py`, and `test_pre_decimal_converter.py`) at an installed or custom plugins directory instead of Compose Resources:

```bash
OMNIX_PLUGINS_DIR="$HOME/Documents/Omnix/Config/Plugins" python3 plugin_tests/run_tests.py
```

*(Note: `OMNIX_PLUGINS_DIR` is currently honored by those 4 core tests; the remaining 10 tests in `plugin_tests/tests/` resolve plugins directly from `shared/src/commonMain/composeResources/files/plugins`.)*

Additional standalone tooling tests for `coin_sanitizer.py`, `clean_migration_json.py`, `enrich_catalog.py`, `image_exporter.py`, and `stamp_sanitizer.py` live under `tools/` (`python3 tools/test_coin_sanitizer.py`, `python3 tools/test_enrich_catalog.py`, `python3 tools/test_image_exporter.py`, `python3 tools/test_stamp_sanitizer.py`).
