filepath = "USER_GUIDE.md"
with open(filepath, "r") as f:
    content = f.read()

import re

old_section = """### Best Practices for Setting Up a New Database
When you create a brand new database, it acts as a completely blank slate. To get the best experience, you should establish your Reference Data right away before importing large datasets:
1. **Define Categories & Countries**: Head to the **Reference Data** menu to create the primary Categories (e.g., Stamps, Coins) and Countries you intend to collect.
2. **Assign Default Catalogs**: In the Category and Country editors, you can assign a "Default Catalog" (e.g., Michel, Scott, Yvert). If you skip this step, the catalog reference codes in your table views may display as **"N/A"** because the app won't know which publisher's code to display by default.
3. **Use Short Names**: For countries with long official names (e.g., "United Kingdom of Great Britain and Northern Ireland"), use the **Short Name** field (e.g., "UK" or "GB"). The app will automatically use this short name in table views to save valuable screen space and prevent column crowding."""

new_section = """### Best Practices for Setting Up a New Database
When you create a brand new database, it acts as a completely blank slate. While you can manually create Reference Data, the recommended approach is to let the system dynamically construct it during data import:

1. **Dynamic Creation on Import**: Categories, Countries, and Data Sources will be automatically created on the fly when you import data (such as via CSV or from an external source like Colnect).
2. **Tailoring with Reference Data Blueprints**: Before importing, you can place a `[source]_reference_data.json` file (e.g., `colnect_reference_data.json`) in your Layouts/Blueprints directory. This file allows you to automatically tailor the imported reference data as it's created. For instance, you can:
    - Pre-assign **Default Catalogs** to specific categories or countries (preventing "N/A" codes in your views).
    - Map long country names to **Short Names** (e.g., mapping "United Kingdom of Great Britain and Northern Ireland" to "GB") to save valuable screen space in table views.
    - Set up **Denominations** and multipliers for currencies.
3. **Manual Tweaking**: If you do not use an import blueprint, you should visit the **Reference Data** menu post-import to assign a "Default Catalog" to your newly created Categories and Countries, and apply any preferred "Short Names" manually."""

content = content.replace(old_section, new_section)

with open(filepath, "w") as f:
    f.write(content)
print("Updated USER_GUIDE.md")
