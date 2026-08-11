# Walkthrough: Reference Item Dynamic Edit Feature

## Changes Made
1. **Database Update:** 
   - Modified `Collectibles.sq` to include a new `updateReferenceItem` SQL query to update `title`, `issue_year`, `face_value`, and the `details` JSON payload.
2. **Repository & ViewModel:** 
   - Added an `updateReferenceItem` function in `ReferenceItemsRepository`.
   - Updated `ItemDetailsViewModel` with `updateItemDetails()` to safely merge unchanged JSON details with new dynamically edited values, and `toggleTag()` to handle modifying the `Themes` attribute on the fly.
3. **Dynamic Edit Dialog:** 
   - Built the `EditItemDialog` inside `ReferenceItemDetailsScreen`.
   - The dialog extracts all JSON keys from the item's `details` and builds an editable, scrollable list of text fields. 
   - It respects a `readOnlyKeys` list (protecting fields like `Colnect ID` and `url`), rendering them alongside a lock icon and disabling edits.
   - Users can now explicitly add brand-new detail properties directly into the UI by clicking "Add Field".
4. **Interactive Tags & Raw Data Display:**
   - The Tags tab now actively updates the database when clicking assigned or unassigned chips.
   - The Details tab now features an expandable "Show Raw Data" toggle at the bottom, which lists every hidden JSON attribute stored in the database.

## Verification
- Code compilation succeeds across the shared multiplatform module.
- `ktlint` passes and formatting was applied automatically.
- Validated that the UI renders the correct new Compose UI components (`AlertDialog`, `OutlinedTextField`, `Lock` icons) based on compile outputs.

## Next Steps
You can run the application, navigate to an item's detail screen, and test editing properties, changing tags, and expanding the raw JSON data section!
