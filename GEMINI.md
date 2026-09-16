# Omnix Agent Guidelines

## Strict Unit Testing Requirement
Whenever you or a delegated subagent fix a data transformation, parsing, or business logic bug, you MUST write or update a corresponding unit test to lock the behavior in place and prevent regressions.

Do not consider a bug fix complete until a test confirms it. UI/Visual bugs (e.g., Compose rendering issues) are exempt from this requirement unless specifically requested.

## Importer Scripts Synchronization
Whenever changes are made to the Colnect import parsing or transformation logic, you MUST update both:
1. The external standalone script: `tools/colnect_to_omnix.js`
2. The internal embedded script: `shared/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectScript.kt`

Both entry points (`processColnectCsvContents` and `processCsvContents`) must always remain in sync.
