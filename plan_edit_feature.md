# Implementation Plan: Reference Item Edit Feature (Dynamic)

## Goal Description
The goal is to allow users to edit catalog items (`ReferenceItemModel`) directly from the `ReferenceItemDetailsScreen`. Because items have flexible, sparse attributes stored in a `details` JSON column, the edit form must be dynamic.

To prevent data corruption, structural references (like source IDs and variant groupings) must be protected from manual editing.

This change accomplishes the following:
1. Adds a dynamic Edit Dialog that provides fixed fields for core columns (Title, Year, Face Value) AND dynamically generates text fields for every key-value pair in the `details` JSON.
2. Defines a `readOnlyKeys` safeguard to render critical external references (like URLs or Source IDs) as disabled, read-only fields.
3. Allows users to add brand new arbitrary fields to the JSON.
4. Automatically fixes "derived" fields (like `Size`) because the underlying JSON dependencies are edited directly.
5. Makes the "Tags" chips interactive, allowing users to toggle tags on and off (which maps to the editable `Themes` JSON key).
6. Adds a "Show Raw Data" toggle to the Details tab to view all hidden JSON fields.

## Proposed Changes

---

### Database Layer
**1. Add Update Query**
#### [MODIFY] `shared/src/commonMain/sqldelight/org/edranor/timbrix/database/Collectibles.sq`
Add a query to update the reference item.
```sql
updateReferenceItem:
UPDATE reference_item 
SET title = ?, issue_year = ?, face_value = ?, details = ?, updated_at = CURRENT_TIMESTAMP
WHERE id = ?;
```

---

### Data Repository
**1. Expose Update Functionality**
#### [MODIFY] `shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/data/ReferenceItemsRepository.kt`
```kotlin
suspend fun updateReferenceItem(
    id: String, 
    title: String, 
    issueYear: Long?, 
    faceValue: String?, 
    detailsJson: String
) {
    withContext(Dispatchers.IO) {
        queries.updateReferenceItem(
            title = title,
            issue_year = issueYear,
            face_value = faceValue,
            details = detailsJson,
            id = id
        )
    }
}
```

---

### Presentation (ViewModel)
**1. Add Dynamic Update Logic**
#### [MODIFY] `shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/presentation/ItemDetailsViewModel.kt`
Add functions to save dynamic details and toggle tags.
```kotlin
fun updateItemDetails(title: String, issueYear: Long?, faceValue: String?, updatedDetailsMap: Map<String, String>) {
    val currentItem = _item.value ?: return
    
    // Create new JSON object from the dynamic map
    val updatedDetails = buildJsonObject {
        updatedDetailsMap.forEach { (key, value) -> 
            if (value.isNotBlank()) put(key, JsonPrimitive(value)) 
        }
    }

    viewModelScope.launch {
        referenceItemsRepository.updateReferenceItem(
            id = currentItem.id,
            title = title,
            issueYear = issueYear,
            faceValue = faceValue,
            detailsJson = updatedDetails.toString()
        )
        loadItem(currentItem.id) 
    }
}

fun toggleTag(tag: String, assign: Boolean) {
    val currentItem = _item.value ?: return
    val currentTagsStr = currentItem.details["Themes"]?.jsonPrimitive?.content ?: ""
    val tagsList = currentTagsStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
    
    if (assign) tagsList.add(tag) else tagsList.remove(tag)
    
    val updatedDetails = buildJsonObject {
        currentItem.details.forEach { (key, value) -> put(key, value) }
        put("Themes", JsonPrimitive(tagsList.joinToString(", ")))
    }

    viewModelScope.launch {
        referenceItemsRepository.updateReferenceItem(
            id = currentItem.id,
            title = currentItem.title,
            issueYear = currentItem.issueYear,
            faceValue = currentItem.faceValue,
            detailsJson = updatedDetails.toString()
        )
        loadItem(currentItem.id)
    }
}
```

---

### UI Layer
#### [MODIFY] `shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/ui/ReferenceItemDetailsScreen.kt`
**1. Dynamic Edit Dialog**
* Create an `EditItemDialog` composable.
* Include static, editable fields for Title, Issue Year, and Face Value. (Note: Structural IDs like `source_ref` are excluded entirely).
* Include a list that iterates through the JSON keys.
* Apply a `readOnlyKeys` filter (e.g., `listOf("url", "Colnect ID")`). If a key is in this list, render its `OutlinedTextField` with `enabled = false` (read-only). 
* "Themes" will NOT be in the read-only list; users can edit the comma-separated string directly here, or via the interactive tag chips.
* Add an "Add Field" button that creates a blank key/value row in the editor state.

**2. Tags Integration**
* Update the `TagsTab` to call `viewModel.toggleTag(tag, assign)` in the `onClick` handler of the `FilterChip`s.

**3. Display Raw Data**
* In the `DetailsTab`, add an "Advanced / Raw Data" expandable section that loops through `item.details` and prints the raw key-value pairs to expose hidden fields.

## Verification Plan

### Manual Verification
1. Navigate to a Reference Item Details screen.
2. Click the new **Edit** button.
3. Verify that URLs or external source IDs are displayed as disabled (read-only) text fields.
4. Verify that "Themes" is fully editable.
5. Change the Title. Edit an existing dynamic field (e.g., `Width`). Add a brand new field (e.g., `Custom Field` = `123`).
6. Save and verify that the UI updates immediately (and derived fields like `Size` update correctly).
7. Go to the **Tags** tab and toggle a tag. Verify it moves between assigned/unassigned lists and persists.
