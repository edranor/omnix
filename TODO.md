# TODO





## 6. God ViewModel (Blob Pattern) in CatalogViewModel
**The Smell:** The `CatalogViewModel` does too much. It handles data fetching, search, pagination, AND managing a massive list of UI preferences (grid vs. table, column alignments, spacing, weights).
**How to fix:** Split the responsibilities. Create a dedicated `CatalogLayoutViewModel` or hoisted state object for UI layout preference management, leaving the main ViewModel to handle only domain data fetching.
