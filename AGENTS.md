# Omnix Agent Guidelines

## Strict Unit Testing Requirement
Whenever you or a delegated subagent fix a data transformation, parsing, or business logic bug, you MUST write or update a corresponding unit test to lock the behavior in place and prevent regressions.

Do not consider a bug fix complete until a test confirms it. UI/Visual bugs (e.g., Compose rendering issues) are exempt from this requirement unless specifically requested.

## Importer Scripts Synchronization
Whenever changes are made to the Colnect or OCF import parsing or transformation logic, you MUST update both standalone and embedded scripts:
1. Colnect standalone script: `tools/colnect_to_omnix.js` <-> embedded script: `omnix-core/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectScript.kt` (`processColnectCsvContents`, `processCsvContents`, and `processColnectPageItem` entry points).
2. OCF standalone script: `tools/ocf_to_omnix.js` <-> embedded script: `omnix-core/src/commonMain/kotlin/org/edranor/omnix/importer/OcfScript.kt` (supporting `omnix_common_v1` and backward-compatible `omnix_catalog_v1`, stripping buyer PII from catalog/inventory outputs).

## UI Copy & Spelling Convention
Use **US English** (`Catalog`, `Color`, `Center`, `Organize`, `Customize`, `Canceled`, etc.) consistently for all default user-facing UI strings, documentation, and base `values/strings.xml` resources. Future regional locales (such as UK English via `values-en-rGB/strings.xml`) will override the base US English strings.

## Changelog Maintenance
You MUST update `CHANGELOG.md` (under `## [Unreleased]` in the appropriate `Added`, `Changed`, or `Fixed` section) on every commit. This requirement is also enforced by `.githooks/pre-commit`.
