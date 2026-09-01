@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.catalog.domain

object SysCategoryDefaults {
    val GENERIC_SCHEMA = """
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

    val BASE_SCHEMA = """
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

    val FALLBACKS =
        mapOf(
            "coins" to """{"layouts":[{"categoryId":"7f0d9650-6739-4945-a56d-f9df71e1368a","scope":"CATALOG_LIST_TABLE","fields":[{"fieldId":"fix_image"},{"fieldId":"fix_catalog"},{"fieldId":"fix_issued"},{"fieldId":"fix_title"},{"fieldId":"fix_variant"},{"fieldId":"fix_face_value"},{"fieldId":"fix_denomination"},{"fieldId":"fix_source_ref"},{"fieldId":"fix_country","visible":false},{"fieldId":"fix_issue_year","visible":false},{"fieldId":"fix_data_source","visible":false},{"fieldId":"fix_publisher","visible":false},{"fieldId":"fix_category","visible":false},{"fieldId":"fix_major_variant","visible":false},{"fieldId":"fix_minor_variant","visible":false},{"fieldId":"fix_overprint","visible":false},{"fieldId":"fix_country","visible":false},{"fieldId":"dyn_Source Info","visible":false},{"fieldId":"dyn_secondary_images","visible":false},{"fieldId":"fix_issued","visible":false},{"fieldId":"fix_face_value","visible":false},{"fieldId":"dyn_Description","visible":false},{"fieldId":"fix_catalog_code","visible":false},{"fieldId":"dyn_Default CatRef","visible":false},{"fieldId":"fix_publisher","visible":false},{"fieldId":"dyn_Tags","visible":false},{"fieldId":"dyn_Source","visible":false},{"fieldId":"fix_source_ref","visible":false},{"fieldId":"dyn_Printers","visible":false},{"fieldId":"fix_title","visible":false},{"fieldId":"fix_denomination","visible":false},{"fieldId":"dyn_Width","visible":false},{"fieldId":"dyn_Height","visible":false},{"fieldId":"dyn_Format","visible":false},{"fieldId":"dyn_Emission","visible":false},{"fieldId":"fix_minor_variant","visible":false},{"fieldId":"fix_overprint","visible":false},{"fieldId":"dyn_Accuracy","visible":false},{"fieldId":"dyn_Score","visible":false},{"fieldId":"dyn_Ord Sg","visible":false},{"fieldId":"dyn_Ord Yt","visible":false},{"fieldId":"dyn_Themes","visible":false},{"fieldId":"dyn_Ord Sn","visible":false},{"fieldId":"dyn_ColnectVariantGroupId","visible":false},{"fieldId":"dyn_Ord Mi","visible":false},{"fieldId":"fix_image","visible":false},{"fieldId":"fix_major_variant","visible":false},{"fieldId":"fix_category","visible":false},{"fieldId":"fix_data_source","visible":false},{"fieldId":"fix_variant","visible":false},{"fieldId":"dyn_ColnectMajorVariantGroupId","visible":false},{"fieldId":"dyn_Print run","visible":false},{"fieldId":"dyn_Data Source Code","visible":false},{"fieldId":"dyn_Series","visible":false},{"fieldId":"dyn_Last issue date","visible":false},{"fieldId":"dyn_Distribution","visible":false},{"fieldId":"dyn_Composition","visible":false},{"fieldId":"dyn_EdgeVariety","visible":false},{"fieldId":"dyn_Orientation","visible":false},{"fieldId":"dyn_Shape","visible":false},{"fieldId":"dyn_Rim","visible":false},{"fieldId":"dyn_Weight","visible":false},{"fieldId":"dyn_Thickness","visible":false},{"fieldId":"dyn_Ord Wc","visible":false},{"fieldId":"dyn_Known mintage","visible":false},{"fieldId":"dyn_Mints","visible":false},{"fieldId":"dyn_Inscriptions","visible":false},{"fieldId":"dyn_Link","visible":false},{"fieldId":"dyn_Variant Year","visible":false},{"fieldId":"dyn_Variant Note","visible":false},{"fieldId":"dyn_ColnectGroupId","visible":false}]},{"scope":"CATALOG_LIST_CARD","fields":[{"fieldId":"fix_image","alignment":"Start","weight":0.5108824},{"fieldId":"fix_catalog","alignment":"Center","weight":0.46558827},{"fieldId":"fix_issued","alignment":"Center","weight":0.5808823},{"fieldId":"fix_face_value","alignment":"Left","weight":0.2},{"fieldId":"dyn_Colors","alignment":"Start","weight":0.79088235},{"fieldId":"dyn_Size","alignment":"Start","weight":0.46558827},{"fieldId":"dyn_Perforation","alignment":"Start","weight":0.597353},{"fieldId":"dyn_Watermark","alignment":"Start","weight":1.1079412}]},{"scope":"CATALOG_LIST_GALLERY","fields":[]},{"scope":"CATALOG_DETAILS","fields":[]},{"scope":"CATALOG_EDIT","fields":[]},{"categoryId":"7f0d9650-6739-4945-a56d-f9df71e1368a","scope":"INVENTORY_LIST_TABLE","fields":[]},{"scope":"INVENTORY_LIST_CARD","fields":[{"fieldId":"fix_image","alignment":"Start","weight":0.5108824},{"fieldId":"fix_catalog","alignment":"Center","weight":0.46558827},{"fieldId":"fix_issued","alignment":"Center","weight":0.5808823},{"fieldId":"fix_face_value","alignment":"Left","weight":0.2},{"fieldId":"dyn_Colors","alignment":"Start","weight":0.79088235},{"fieldId":"dyn_Size","alignment":"Start","weight":0.46558827},{"fieldId":"dyn_Perforation","alignment":"Start","weight":0.597353},{"fieldId":"dyn_Watermark","alignment":"Start","weight":1.1079412}]},{"scope":"INVENTORY_LIST_GALLERY","fields":[]},{"scope":"INVENTORY_DETAILS","fields":[]},{"scope":"INVENTORY_EDIT","fields":[]}]}""",
        )
}
