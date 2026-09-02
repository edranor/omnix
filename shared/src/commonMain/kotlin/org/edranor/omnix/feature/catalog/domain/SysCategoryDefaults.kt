@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.catalog.domain

object SysCategoryDefaults {
    val GENERIC_FORM_LAYOUT_TEMPLATE = """
[
  {
    "name": "{catalog_ref} {title}",
    "type": "section"
  },
  {
    "name": "Country",
    "label": "Country"
  },
  {
    "name": "Image Gallery",
    "label": "Gallery",
    "type": "image"
  },
  {
    "name": "Issue Date",
    "label": "Issued",
    "type": "text"
  },
  {
    "name": "Issue Year",
    "label": "Issue Year",
    "type": "number"
  },
  {
    "name": "Description"
  },
  {
    "name": "Catalog Ref"
  },
  {
    "name": "Publisher",
    "label": "Publisher"
  },
  {
    "name": "Tags",
    "type": "tags"
  },
  {
    "name": "Source"
  },
  {
    "name": "Source ID",
    "label": "Source ID"
  },
  {
    "name": "Title",
    "label": "Title"
  },
  {
    "name": "Width"
  },
  {
    "name": "Height"
  },
  {
    "name": "Images",
    "label": "Images",
    "type": "image"
  },
  {
    "name": "Data Source",
    "label": "Data Source"
  },
  {
    "name": "Data Source Code"
  }
]
"""

    val BASE_FORM_LAYOUT_TEMPLATE = """
[
  {
    "name": "{catalog_ref} {title}",
    "type": "section"
  },
  {
    "name": "Country",
    "label": "Country"
  },
  {
    "name": "Image Gallery",
    "label": "Gallery",
    "type": "image"
  },
  {
    "name": "Issue Date",
    "label": "Issued",
    "type": "text"
  },
  {
    "name": "Issue Year",
    "label": "Issue Year",
    "type": "number"
  },
  {
    "name": "Description"
  },
  {
    "name": "Catalog Ref"
  },
  {
    "name": "Publisher",
    "label": "Publisher"
  },
  {
    "name": "Tags",
    "type": "tags"
  },
  {
    "name": "Source"
  },
  {
    "name": "Source ID",
    "label": "Source ID"
  },
  {
    "name": "Title",
    "label": "Title"
  },
  {
    "name": "Width"
  },
  {
    "name": "Height"
  },
  {
    "name": "Images",
    "label": "Images",
    "type": "image"
  },
  {
    "name": "Data Source",
    "label": "Data Source"
  },
  {
    "name": "Data Source Code"
  }
]
"""

    val STAMP_FORM_LAYOUT_TEMPLATE = """
[
  {
    "name": "{catalog_ref} {title}",
    "type": "section"
  },
  {
    "name": "Country",
    "label": "Country"
  },
  {
    "name": "Image Gallery",
    "label": "Gallery",
    "type": "image"
  },
  {
    "name": "Issue Date",
    "label": "Issued",
    "type": "text"
  },
  {
    "name": "Issue Year",
    "label": "Issue Year",
    "type": "number"
  },
  {
    "name": "Description"
  },
  {
    "name": "Catalog Ref"
  },
  {
    "name": "Publisher",
    "label": "Publisher"
  },
  {
    "name": "Tags",
    "type": "tags"
  },
  {
    "name": "Source"
  },
  {
    "name": "Source ID",
    "label": "Source ID"
  },
  {
    "name": "Title",
    "label": "Title"
  },
  {
    "name": "Width"
  },
  {
    "name": "Height"
  },
  {
    "name": "Face Value",
    "label": "Face Value"
  },
  {
    "name": "Denomination",
    "label": "Denomination"
  },
  {
    "name": "Colors"
  },
  {
    "name": "Size"
  },
  {
    "name": "Perforation"
  },
  {
    "name": "Watermark"
  },
  {
    "name": "Format"
  },
  {
    "name": "Gum"
  },
  {
    "name": "Printers"
  },
  {
    "name": "Emission"
  },
  {
    "name": "minor_variant",
    "label": "Minor Variant"
  },
  {
    "name": "overprint",
    "label": "Overprint"
  },
  {
    "name": "Accuracy"
  },
  {
    "name": "Score"
  },
  {
    "name": "Ord Sg"
  },
  {
    "name": "Ord Yt"
  },
  {
    "name": "Themes",
    "type": "tags"
  },
  {
    "name": "Ord Sn"
  },
  {
    "name": "Ord Mi",
    "read_only": true
  },
  {
    "name": "Images",
    "label": "Images",
    "type": "image"
  },
  {
    "name": "major_variant",
    "label": "Major Variant"
  },
  {
    "name": "Category",
    "label": "Category"
  },
  {
    "name": "Data Source",
    "label": "Data Source"
  },
  {
    "name": "variant",
    "label": "Variant",
    "import_aliases": [
      "Variant"
    ]
  },
  {
    "name": "Print run"
  },
  {
    "name": "Data Source Code"
  }
]
"""

    val COIN_FORM_LAYOUT_TEMPLATE = """
[
  {
    "name": "{catalog_ref} {title}",
    "type": "section"
  },
  {
    "name": "Country",
    "label": "Country"
  },
  {
    "name": "Image Gallery",
    "label": "Gallery",
    "type": "image"
  },
  {
    "name": "Issue Date",
    "label": "Issued",
    "type": "text"
  },
  {
    "name": "Issue Year",
    "label": "Issue Year",
    "type": "number"
  },
  {
    "name": "Description"
  },
  {
    "name": "Catalog Ref"
  },
  {
    "name": "Publisher",
    "label": "Publisher"
  },
  {
    "name": "Tags",
    "type": "tags"
  },
  {
    "name": "Source"
  },
  {
    "name": "Source ID",
    "label": "Source ID"
  },
  {
    "name": "Title",
    "label": "Title"
  },
  {
    "name": "Width"
  },
  {
    "name": "Height"
  },
  {
    "name": "Face Value",
    "label": "Face Value"
  },
  {
    "name": "Denomination",
    "label": "Denomination"
  },
  {
    "name": "Composition"
  },
  {
    "name": "EdgeVariety",
    "label": "Edge"
  },
  {
    "name": "Orientation"
  },
  {
    "name": "Shape"
  },
  {
    "name": "Rim"
  },
  {
    "name": "Weight"
  },
  {
    "name": "Thickness"
  },
  {
    "name": "Known mintage",
    "label": "Known Mintage"
  },
  {
    "name": "Mints"
  },
  {
    "name": "Inscriptions"
  },
  {
    "name": "minor_variant",
    "label": "Minor Variant"
  },
  {
    "name": "overprint",
    "label": "Overprint"
  },
  {
    "name": "Themes",
    "type": "tags"
  },
  {
    "name": "Images",
    "label": "Images",
    "type": "image"
  },
  {
    "name": "major_variant",
    "label": "Major Variant"
  },
  {
    "name": "Category",
    "label": "Category"
  },
  {
    "name": "Data Source",
    "label": "Data Source"
  },
  {
    "name": "variant",
    "label": "Variant",
    "import_aliases": [
      "Variant"
    ]
  },
  {
    "name": "Data Source Code"
  }
]
"""

    val BANKNOTE_FORM_LAYOUT_TEMPLATE = """
[
  {
    "name": "{catalog_ref} {title}",
    "type": "section"
  },
  {
    "name": "Country",
    "label": "Country"
  },
  {
    "name": "Image Gallery",
    "label": "Gallery",
    "type": "image"
  },
  {
    "name": "Issue Date",
    "label": "Issued",
    "type": "text"
  },
  {
    "name": "Issue Year",
    "label": "Issue Year",
    "type": "number"
  },
  {
    "name": "Description"
  },
  {
    "name": "Catalog Ref"
  },
  {
    "name": "Publisher",
    "label": "Publisher"
  },
  {
    "name": "Tags",
    "type": "tags"
  },
  {
    "name": "Source"
  },
  {
    "name": "Source ID",
    "label": "Source ID"
  },
  {
    "name": "Title",
    "label": "Title"
  },
  {
    "name": "Width"
  },
  {
    "name": "Height"
  },
  {
    "name": "Face Value",
    "label": "Face Value"
  },
  {
    "name": "Denomination",
    "label": "Denomination"
  },
  {
    "name": "Size"
  },
  {
    "name": "Printers"
  },
  {
    "name": "Composition"
  },
  {
    "name": "Signatures"
  },
  {
    "name": "Distribution"
  },
  {
    "name": "minor_variant",
    "label": "Minor Variant"
  },
  {
    "name": "overprint",
    "label": "Overprint"
  },
  {
    "name": "Themes",
    "type": "tags"
  },
  {
    "name": "Images",
    "label": "Images",
    "type": "image"
  },
  {
    "name": "major_variant",
    "label": "Major Variant"
  },
  {
    "name": "Category",
    "label": "Category"
  },
  {
    "name": "Data Source",
    "label": "Data Source"
  },
  {
    "name": "variant",
    "label": "Variant",
    "import_aliases": [
      "Variant"
    ]
  },
  {
    "name": "Data Source Code"
  }
]
"""

    val GENERIC_LAYOUTS = """
{
  "layouts": [
    {
      "scope": "CATALOG_LIST_TABLE",
      "template": [
        {
          "fieldId": "fix_image",
          "weight": 0.5
        },
        {
          "fieldId": "fix_catalog",
          "weight": 1.0
        },
        {
          "fieldId": "fix_title",
          "weight": 2.0
        },
        {
          "fieldId": "fix_issued",
          "weight": 0.5
        }
      ]
    },
    {
      "scope": "CATALOG_LIST_CARD",
      "template": [
        {
          "fieldId": "fix_image",
          "weight": 1.0
        },
        {
          "fieldId": "fix_title",
          "weight": 1.0
        }
      ]
    },
    {
      "scope": "CATALOG_DETAILS",
      "template": [],
      "properties": {
        "layoutElements": "[{\"type\": \"section\", \"id\": \"1d1deda9-84cc-4654-a208-0cf76bad5e8d\", \"name\": \"{catalog_ref} {title}\"}, {\"type\": \"field\", \"id\": \"country\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"image\", \"id\": \"image_gallery\", \"width\": \"full\", \"alignment\": \"center\"}, {\"type\": \"section\", \"id\": \"ba39c4ec-3625-4d71-b82a-d05171a64e52\", \"name\": \"Technical Details\"}, {\"type\": \"field\", \"id\": \"issued\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"issue_year\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"98ef90f1-39fe-439a-83fd-175c30493f05\", \"name\": \"Description\"}, {\"type\": \"field\", \"id\": \"Description\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"start\", \"wrap\": true, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"03e846e0-0b7f-472b-b93e-c4f7a7ad95c1\", \"name\": \"Reference Information\"}, {\"type\": \"field\", \"id\": \"Catalog Ref\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"publisher\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Themes\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"start\", \"wrap\": true, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Source\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"source_ref\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}]"
      }
    },
    {
      "scope": "CATALOG_EDIT",
      "template": [],
      "properties": {
        "layoutElements": "[{\"type\": \"section\", \"id\": \"46fa962f-a95e-498b-8f5d-a4f0360e9d7f\", \"name\": \"{catalog_ref} {title}\"}, {\"type\": \"field\", \"id\": \"country\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"title\", \"labelOverride\": null, \"width\": \"large\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"321af301-387a-4b94-8217-1cb089d65e21\", \"name\": \"Technical Details\"}, {\"type\": \"field\", \"id\": \"issued\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"issue_year\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"91038a2a-b25c-4384-ac53-584d4f88b5ba\", \"name\": \"Description\"}, {\"type\": \"field\", \"id\": \"Description\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"00f39c6a-1165-462a-ae33-158a8889b7cd\", \"name\": \"Reference Information\"}, {\"type\": \"field\", \"id\": \"publisher\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Themes\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"start\", \"wrap\": true, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Source\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"source_ref\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}]"
      }
    }
  ]
}
"""

    val FACTORY_LAYOUT_BLUEPRINTS = mapOf(
        "coins" to """{
  "layouts": [
    {
      "scope": "CATALOG_LIST_TABLE",
      "template": [
        {
          "fieldId": "fix_image",
          "weight": 0.5
        },
        {
          "fieldId": "fix_catalog",
          "weight": 1.0
        },
        {
          "fieldId": "fix_title",
          "weight": 2.0
        },
        {
          "fieldId": "fix_issued",
          "weight": 0.5
        },
        {
          "fieldId": "dyn_variant",
          "weight": 0.5
        }
      ]
    },
    {
      "scope": "CATALOG_LIST_CARD",
      "template": [
        {
          "fieldId": "fix_image",
          "weight": 1.0
        },
        {
          "fieldId": "fix_title",
          "weight": 1.0
        },
        {
          "fieldId": "dyn_variant",
          "weight": 1.0
        }
      ]
    },
    {
      "scope": "CATALOG_DETAILS",
      "template": [],
      "properties": {
        "layoutElements": "[{\"type\": \"section\", \"id\": \"a6eaf6cc-5aa5-40a2-9f12-3f7dbf8a7556\", \"name\": \"{catalog_ref} {title}\"}, {\"type\": \"field\", \"id\": \"country\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"image\", \"id\": \"image_gallery\", \"width\": \"full\", \"alignment\": \"center\"}, {\"type\": \"section\", \"id\": \"b21b2599-2038-455d-a08e-58483d9c6530\", \"name\": \"Technical Details\"}, {\"type\": \"field\", \"id\": \"issued\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"issue_year\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"face_value\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Composition\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"EdgeVariety\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Orientation\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Shape\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Rim\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Weight\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Thickness\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Known mintage\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Mints\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Inscriptions\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"f2d1f422-9987-4405-935e-90f34dd6b47b\", \"name\": \"Description\"}, {\"type\": \"field\", \"id\": \"Description\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"start\", \"wrap\": true, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"1a90e5bd-8fe4-4176-9d03-24c034dbd8da\", \"name\": \"Reference Information\"}, {\"type\": \"field\", \"id\": \"Catalog Ref\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"publisher\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Themes\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"start\", \"wrap\": true, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Source\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"source_ref\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}]"
      }
    },
    {
      "scope": "CATALOG_EDIT",
      "template": [],
      "properties": {
        "layoutElements": "[{\"type\": \"section\", \"id\": \"42d64ffe-6b7a-4eeb-bec6-a103125f787b\", \"name\": \"{catalog_ref} {title}\"}, {\"type\": \"field\", \"id\": \"country\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"title\", \"labelOverride\": null, \"width\": \"large\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"27222fd0-2e73-42f2-a392-6e5faf8c58a5\", \"name\": \"Technical Details\"}, {\"type\": \"field\", \"id\": \"issued\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"issue_year\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"face_value\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Composition\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"EdgeVariety\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Orientation\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Shape\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Rim\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Weight\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Thickness\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Known mintage\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Mints\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Inscriptions\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"ac6d7532-ba5e-4926-b604-6f0404eb2ada\", \"name\": \"Description\"}, {\"type\": \"field\", \"id\": \"Description\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"446d57e1-448c-43f2-9a6e-cb204699fdd3\", \"name\": \"Reference Information\"}, {\"type\": \"field\", \"id\": \"publisher\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Themes\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"start\", \"wrap\": true, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Source\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"source_ref\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}]"
      }
    }
  ]
}""",
        "stamps" to """{
  "layouts": [
    {
      "scope": "CATALOG_LIST_TABLE",
      "template": [
        {
          "fieldId": "fix_image",
          "weight": 0.5
        },
        {
          "fieldId": "fix_catalog",
          "weight": 1.0
        },
        {
          "fieldId": "fix_title",
          "weight": 2.0
        },
        {
          "fieldId": "fix_issued",
          "weight": 0.5
        },
        {
          "fieldId": "dyn_variant",
          "weight": 0.5
        }
      ]
    },
    {
      "scope": "CATALOG_LIST_CARD",
      "template": [
        {
          "fieldId": "fix_image",
          "weight": 1.0
        },
        {
          "fieldId": "fix_title",
          "weight": 1.0
        },
        {
          "fieldId": "dyn_variant",
          "weight": 1.0
        }
      ]
    },
    {
      "scope": "CATALOG_DETAILS",
      "template": [],
      "properties": {
        "layoutElements": "[{\"type\": \"section\", \"id\": \"67d2dfe2-9090-4cd1-9967-5d2ba70fbd6a\", \"name\": \"{catalog_ref} {title}\"}, {\"type\": \"field\", \"id\": \"country\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"image\", \"id\": \"image_gallery\", \"width\": \"full\", \"alignment\": \"center\"}, {\"type\": \"section\", \"id\": \"e09fb1d5-02ae-4bc2-a464-b5558b71a912\", \"name\": \"Technical Details\"}, {\"type\": \"field\", \"id\": \"issued\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"issue_year\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"face_value\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Colors\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Size\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Perforation\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Watermark\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Format\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Gum\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Printers\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"f09cfc99-ce71-4db9-8514-f7ffe0ecc69c\", \"name\": \"Description\"}, {\"type\": \"field\", \"id\": \"Description\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"start\", \"wrap\": true, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"50aa37b6-3780-4ba2-9137-f7b16c5bbbc7\", \"name\": \"Reference Information\"}, {\"type\": \"field\", \"id\": \"Catalog Ref\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"publisher\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Themes\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"start\", \"wrap\": true, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Source\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"source_ref\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}]"
      }
    },
    {
      "scope": "CATALOG_EDIT",
      "template": [],
      "properties": {
        "layoutElements": "[{\"type\": \"section\", \"id\": \"1c37e39a-d442-419b-94a6-070b61cd0d39\", \"name\": \"{catalog_ref} {title}\"}, {\"type\": \"field\", \"id\": \"country\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"title\", \"labelOverride\": null, \"width\": \"large\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"25d60d96-eccf-4f66-b884-5d77cb69a038\", \"name\": \"Technical Details\"}, {\"type\": \"field\", \"id\": \"issued\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"issue_year\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"face_value\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Colors\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Size\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Perforation\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Watermark\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Format\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Gum\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Printers\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"59887672-594d-460b-b47b-ac73285c9ca8\", \"name\": \"Description\"}, {\"type\": \"field\", \"id\": \"Description\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"a887134c-32bb-4885-a156-5a80984ef244\", \"name\": \"Reference Information\"}, {\"type\": \"field\", \"id\": \"publisher\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Themes\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"start\", \"wrap\": true, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Source\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"source_ref\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}]"
      }
    }
  ]
}""",
        "banknotes" to """{
  "layouts": [
    {
      "scope": "CATALOG_LIST_TABLE",
      "template": [
        {
          "fieldId": "fix_image",
          "weight": 0.5
        },
        {
          "fieldId": "fix_catalog",
          "weight": 1.0
        },
        {
          "fieldId": "fix_title",
          "weight": 2.0
        },
        {
          "fieldId": "fix_issued",
          "weight": 0.5
        },
        {
          "fieldId": "dyn_variant",
          "weight": 0.5
        }
      ]
    },
    {
      "scope": "CATALOG_LIST_CARD",
      "template": [
        {
          "fieldId": "fix_image",
          "weight": 1.0
        },
        {
          "fieldId": "fix_title",
          "weight": 1.0
        },
        {
          "fieldId": "dyn_variant",
          "weight": 1.0
        }
      ]
    },
    {
      "scope": "CATALOG_DETAILS",
      "template": [],
      "properties": {
        "layoutElements": "[{\"type\": \"section\", \"id\": \"cb193a5c-0d08-42bc-a665-ec2468b85f80\", \"name\": \"{catalog_ref} {title}\"}, {\"type\": \"field\", \"id\": \"country\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"image\", \"id\": \"image_gallery\", \"width\": \"full\", \"alignment\": \"center\"}, {\"type\": \"section\", \"id\": \"e6228e5a-5ee8-44cf-922d-94a2d8fd99ed\", \"name\": \"Technical Details\"}, {\"type\": \"field\", \"id\": \"issued\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"issue_year\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"face_value\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Size\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Printers\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Composition\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Signatures\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Distribution\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"52be5bf6-a7a9-46ea-99cd-0f799c7edb77\", \"name\": \"Description\"}, {\"type\": \"field\", \"id\": \"Description\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"start\", \"wrap\": true, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"638d654c-dd0e-4458-a16c-ff851f67d096\", \"name\": \"Reference Information\"}, {\"type\": \"field\", \"id\": \"Catalog Ref\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"publisher\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Themes\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"start\", \"wrap\": true, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Source\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"source_ref\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}]"
      }
    },
    {
      "scope": "CATALOG_EDIT",
      "template": [],
      "properties": {
        "layoutElements": "[{\"type\": \"section\", \"id\": \"1ccbe7ad-8e9a-4d1c-a06f-17432063ccb0\", \"name\": \"{catalog_ref} {title}\"}, {\"type\": \"field\", \"id\": \"country\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"title\", \"labelOverride\": null, \"width\": \"large\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"d59b08f6-07ee-464a-9b10-a8306b56ed70\", \"name\": \"Technical Details\"}, {\"type\": \"field\", \"id\": \"issued\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"issue_year\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"face_value\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Size\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Printers\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Composition\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Signatures\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Distribution\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"6891cf03-92c8-4a98-add6-35f7553cf5c5\", \"name\": \"Description\"}, {\"type\": \"field\", \"id\": \"Description\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"c6d7bac4-7901-4838-b7a7-1e4092a36830\", \"name\": \"Reference Information\"}, {\"type\": \"field\", \"id\": \"publisher\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Themes\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"start\", \"wrap\": true, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Source\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"source_ref\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}]"
      }
    }
  ]
}""",
    )
}
