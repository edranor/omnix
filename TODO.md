# TODO - Code Smells & Tech Debt

Ranked by Priority:

## High Priority

### 1. Missing Indexes on Query Targets
**The Smell:** Columns heavily used in `WHERE` clauses (e.g., `minor_variant_root_colnect_id`, `major_variant_root_colnect_id`, `colnect_id`) lack indexes in `Collectibles.sq`.
**Why it's bad:** Queries against these columns will trigger Full Table Scans, leading to severe performance degradation as the database grows.
**How to fix:** Add `CREATE INDEX` statements for these key query targets.

### 2. Data Fetching via Callbacks in Lazy Lists (Performance)
**The Smell:** UI components like `CatalogTableRow` or `CatalogCard` may still be orchestrating or triggering data loading (e.g., variant fetching) during composition inside a `LazyColumn`.
**Why it's bad:** Firing off network/DB fetches from individual items during scrolling leads to recomposition loops, stuttering, and poor UI performance.
**How to fix:** Ensure all data (including variants) is pre-fetched, cached in the ViewModel, or loaded using a dedicated Paging library rather than per-item triggers.

## Medium Priority

### 3. Lack of Pagination Safeguards
**The Smell:** Queries like `getAllCategories`, `getAllCountries`, and variant lookups do not implement `LIMIT`/`OFFSET` safeguards.
**Why it's bad:** Pulling unbounded tables entirely into memory will eventually cause Out-Of-Memory (OOM) crashes on mobile clients once the dataset grows large enough.
**How to fix:** Enforce pagination on any list queries that can grow unboundedly.

### 4. Magic Numbers and Hardcoded Dimensions
**The Smell:** Various hardcoded padding sizes, elevation values, and layout constants are scattered throughout the UI components instead of using the central `Dimens` object.
**Why it's bad:** Makes the UI brittle and harder to maintain consistently.
**How to fix:** Replace hardcoded `dp` and `sp` values with tokens from `Dimens` or `MaterialTheme`.

---

*Note: The hybrid JSON database approach and the omission of foreign keys for variant references are intentional design choices based on product requirements, and are therefore omitted from this code smells list.*
