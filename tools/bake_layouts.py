"""
bake_layouts.py

This script compiles custom JSON blueprints into the native Kotlin source code.

Usage:
    python3 tools/bake_layouts.py

Description:
    When a user customizes their layout in the Omnix UI and clicks "Save as Blueprint", 
    the app saves a JSON file (e.g. `coins_layouts.json`) to the `~/Documents/Omnix/Blueprints/` directory.
    This script reads all such `*_layouts.json` files from that directory and injects their 
    contents into `SysCategoryDefaults.kt` as a statically compiled `FALLBACKS` map.

    This is primarily useful for developers who want to update the default built-in layouts 
    for new users. You perfect the layout in the app, export it, run this script, and commit 
    the resulting Kotlin file.
"""
import os
import json
import re

BLUEPRINTS_DIR = os.path.expanduser("~/Documents/Omnix/Blueprints")
OUTPUT_FILE = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt"

# Base schema fallback
BASE_SCHEMA = """
[
  {
    "name": "{catalog_ref} {title}",
    "type": "section",
    "visibility": {
      "in_lists": false,
      "in_editor": false,
      "in_inventory": false,
      "editor_width": "full"
    }
  },
  {
    "name": "country",
    "label": "Country",
    "visibility": {
      "in_lists": false,
      "in_inventory": false,
      "editor_width": "small",
      "alignment": "start"
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "Source Info",
    "type": "derived",
    "template": "{Data Source}:{Source ref}",
    "read_only": true,
    "visibility": {
      "in_lists": false,
      "in_inventory": false,
      "editor_width": "small",
      "alignment": "start"
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "secondary_images",
    "label": "Images",
    "type": "image",
    "visibility": {
      "in_lists": false,
      "in_editor": false,
      "in_inventory": false,
      "editor_width": "small"
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "issued",
    "label": "Issue Date",
    "visibility": {
      "in_lists": false,
      "in_inventory": false,
      "editor_width": "small",
      "alignment": "start"
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "issue_year",
    "visibility": {
      "in_lists": false,
      "in_inventory": false,
      "editor_width": "x-small",
      "alignment": "start"
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "face_value",
    "label": "Face Value",
    "type": "number",
    "visibility": {
      "in_lists": false,
      "in_inventory": false,
      "editor_width": "x-small",
      "alignment": "start"
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "Description",
    "wrap": true,
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_inventory": false,
      "editor_width": "large",
      "alignment": "start",
      "show_if_empty": true
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "Catalog Ref",
    "read_only": true,
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false,
      "editor_width": "small"
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "publisher",
    "label": "Publisher",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_inventory": false,
      "editor_width": "small"
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "Tags",
    "type": "derived",
    "template": "{Themes}",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false,
      "editor_width": "full"
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "Source",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "source_ref",
    "label": "Source Ref",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "Printers",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "title",
    "label": "Title",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "denomination",
    "label": "Denomination",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "Width",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "Height",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "Format",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "Emission",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "minor_variant",
    "label": "Minor Variant",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "overprint",
    "label": "Overprint",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "Accuracy",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "Score",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "Ord Sg",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "Ord Yt",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "Themes",
    "type": "tags",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "Ord Sn",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "ColnectVariantGroupId",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "Ord Mi",
    "read_only": true,
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "image",
    "label": "Image",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "major_variant",
    "label": "Major Variant",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "category",
    "label": "Category",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "data_source",
    "label": "Data Source",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "variant",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "ColnectMajorVariantGroupId",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "Print run",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "Data Source Code",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  }
]
"""

def generate_kotlin_file():
    if not os.path.exists(BLUEPRINTS_DIR):
        print(f"Blueprints directory not found: {BLUEPRINTS_DIR}")
        return

    layouts = {}
    for filename in os.listdir(BLUEPRINTS_DIR):
        if filename.endswith("_layouts.json"):
            cat_name = filename.replace("_layouts.json", "")
            with open(os.path.join(BLUEPRINTS_DIR, filename), "r") as f:
                content = f.read().strip()
                # escape double quotes and dollar signs for Kotlin raw strings if necessary
                layouts[cat_name] = content

    GENERIC_SCHEMA = """
[
  {
    "name": "{catalog_ref} {title}",
    "type": "section",
    "visibility": {
      "in_lists": false,
      "in_editor": false,
      "in_inventory": false,
      "editor_width": "full"
    }
  },
  {
    "name": "country",
    "label": "Country",
    "visibility": {
      "in_lists": false,
      "in_inventory": false,
      "editor_width": "small",
      "alignment": "start"
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "secondary_images",
    "label": "Images",
    "type": "image",
    "visibility": {
      "in_lists": false,
      "in_editor": false,
      "in_inventory": false,
      "editor_width": "small"
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "issued",
    "label": "Issue Date",
    "visibility": {
      "in_lists": false,
      "in_inventory": false,
      "editor_width": "small",
      "alignment": "start"
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "issue_year",
    "visibility": {
      "in_lists": false,
      "in_inventory": false,
      "editor_width": "x-small",
      "alignment": "start"
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "Description",
    "wrap": true,
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_inventory": false,
      "editor_width": "large",
      "alignment": "start",
      "show_if_empty": true
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "Catalog Ref",
    "read_only": true,
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false,
      "editor_width": "small"
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "publisher",
    "label": "Publisher",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_inventory": false,
      "editor_width": "small"
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "Tags",
    "type": "tags",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false,
      "editor_width": "full"
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "source_ref",
    "label": "Source Ref",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "title",
    "label": "Title",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "Width",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "Height",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "image",
    "label": "Image",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "category",
    "label": "Category",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  },
  {
    "name": "data_source",
    "label": "Data Source",
    "visibility": {
      "in_lists": false,
      "in_details": false,
      "in_editor": false,
      "in_inventory": false
    },
    "section": "{catalog_ref} {title}"
  }
]
"""

kt_code = """@file:Suppress("ktlint:standard:max-line-length")\n\npackage org.edranor.omnix.feature.catalog.domain

object SysCategoryDefaults {
    val GENERIC_SCHEMA = \"\"\"""" + GENERIC_SCHEMA + """\"\"\"
    
    val BASE_SCHEMA = \"\"\"""" + BASE_SCHEMA + """\"\"\"

    val FALLBACKS = mapOf(
"""
    for cat_name, json_str in layouts.items():
        kt_code += f'        "{cat_name}" to """{json_str}""",\n'
    
    kt_code += """    )
}
"""

    with open(OUTPUT_FILE, "w") as f:
        f.write(kt_code)
    
    print(f"Successfully baked {len(layouts)} layout(s) into {OUTPUT_FILE}")

if __name__ == "__main__":
    generate_kotlin_file()
