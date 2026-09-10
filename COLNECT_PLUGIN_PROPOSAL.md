# Seamless Colnect Importer (Hybrid Plugin Proposal)

## Executive Summary
Currently, the Colnect Importer is hardcoded directly into the core Kotlin codebase (`ColnectImporter.kt`) to parse CSV files exported from the Colnect website. This proposal outlines an architectural shift to extract this CSV-mapping logic into a **standalone CLI application** that is bundled with Omnix. This maintains a 100% seamless UI for the end-user, while completely decoupling the core app from third-party data formats and providing a reference architecture for community developers.

## The Problem
Colnect periodically updates its system, which can include changes to the columns, data formats, or structure of their CSV exports. When these changes occur, the native `ColnectImporter` can break. Because it is compiled into the core app, fixing it requires a full software update cycle (recompiling Desktop, Android, and iOS apps).

Furthermore, as users request importers for other sites (Numista, StampWorld, etc.), adding them all to the core codebase will cause immense feature creep.

## The Solution: The Hybrid Bundled Script
We will extract the Colnect-specific CSV parsing logic into a lightweight external script (e.g., Node.js) that accepts Colnect CSVs and outputs standard Omnix JSON. 

This script serves a dual purpose:
1. **A Standalone Reference App:** It can be run from the command line by anyone, serving as the "Gold Standard" example for developers wanting to build their own custom importers for other websites.
2. **A Bundled Background Plugin:** It will be shipped alongside the Omnix application, allowing the Omnix UI to silently orchestrate it.

### Architectural Flow

1. **Bundling (`default_plugins`)**
   Omnix will ship with `tools/colnect_to_omnix.js` in its default installation directory. 
2. **Native UI Trigger (No UX Change)**
   The user experience remains identical to today. The user clicks "Import from Colnect" in the Omnix UI and selects their downloaded Colnect CSV files from their transfer folder.
3. **Silent Orchestration**
   Instead of calling native Kotlin parsing logic, the ViewModel uses `ExternalToolsLauncher` to spawn a background process, passing the selected files as arguments:
   `node colnect_to_omnix.js --input file1.csv file2.csv --output temp.json`
4. **The Handoff (Standardization)**
   The script reads the CSVs, maps the Colnect columns to Omnix properties, and generates `temp.json`. Omnix then immediately passes `temp.json` to the generic `OmnixJsonImporter.kt` to merge the items into the local database.

## Key Benefits
* **Zero UX Degradation:** Non-technical users continue to use the simple UI they are accustomed to without ever opening a terminal.
* **Over-the-Air Updates:** If Colnect alters their CSV export format, you only need to distribute an updated `colnect_to_omnix.js` file to users. The core app doesn't need to be recompiled.
* **The Ultimate SDK / Reference App:** Community developers now have a fully functional reference application they can fork to build custom importers for other platforms.
* **Maintainable Core:** The core KMP codebase drops 20KB of brittle mapping logic, becoming purely a consumer of standardized Omnix JSON.

## Implementation Steps
1. **Extract to CLI:** Translate the existing `ColnectImporter.kt` CSV-mapping logic into a standalone Node.js CLI script that accepts `--input` and `--output` arguments.
2. **Test Standalone:** Verify the script accurately converts Colnect CSVs into valid Omnix JSON on the command line.
3. **Update ViewModel:** Modify the `ImportViewModel` to launch the script silently via `ExternalToolsLauncher` instead of invoking the native importer class.
4. **Deprecate:** Delete `ColnectImporter.kt` from the `shared` module.
