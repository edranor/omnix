@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.catalog.domain

object SysCategoryDefaults {
    val GENERIC_CATEGORY_SCHEMA_DEFAULT = """
[
  {
    "name": "Country",
    "label": "Country"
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
    "name": "Data Source Item ID",
    "label": "Data Source Item ID"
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

    val BASE_CATEGORY_SCHEMA_DEFAULT = """
[
  {
    "name": "Country",
    "label": "Country"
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
    "name": "Data Source Item ID",
    "label": "Data Source Item ID"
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

    val STAMP_CATEGORY_SCHEMA_DEFAULT = """
[
  {
    "name": "Country",
    "label": "Country"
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
    "name": "Data Source Item ID",
    "label": "Data Source Item ID"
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
    "name": "Category",
    "label": "Category"
  },
  {
    "name": "Data Source",
    "label": "Data Source"
  },
  {
    "name": "Print run"
  },
  {
    "name": "Data Source Code"
  }
]
"""

    val COIN_CATEGORY_SCHEMA_DEFAULT = """
[
  {
    "name": "Country",
    "label": "Country"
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
    "name": "Data Source Item ID",
    "label": "Data Source Item ID"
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
    "name": "Themes",
    "type": "tags"
  },
  {
    "name": "Images",
    "label": "Images",
    "type": "image"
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
    "name": "Data Source Code"
  }
]
"""

    val BANKNOTE_CATEGORY_SCHEMA_DEFAULT = """
[
  {
    "name": "Country",
    "label": "Country"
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
    "name": "Data Source Item ID",
    "label": "Data Source Item ID"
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
    "name": "Themes",
    "type": "tags"
  },
  {
    "name": "Images",
    "label": "Images",
    "type": "image"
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
          "name": "Images",
          "weight": 0.5
        },
        {
          "name": "Catalog Ref",
          "weight": 1.0
        },
        {
          "name": "Title",
          "weight": 2.0
        },
        {
          "name": "Issue Date",
          "weight": 0.5
        }
      ]
    },
    {
      "scope": "CATALOG_LIST_CARD",
      "template": [
        {
          "name": "Images",
          "weight": 1.0
        },
        {
          "name": "Title",
          "weight": 1.0
        }
      ]
    },
    {
      "scope": "CATALOG_DETAILS",
      "template": [],
      "properties": {
        "layoutElements": "[{\"type\": \"section\", \"id\": \"1d1deda9-84cc-4654-a208-0cf76bad5e8d\", \"name\": \"{catalog_ref} {title}\"}, {\"type\": \"field\", \"id\": \"country\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"image\", \"id\": \"image_gallery\", \"width\": \"full\", \"alignment\": \"center\"}, {\"type\": \"section\", \"id\": \"ba39c4ec-3625-4d71-b82a-d05171a64e52\", \"name\": \"Technical Details\"}, {\"type\": \"field\", \"id\": \"issued\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"issue_year\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"98ef90f1-39fe-439a-83fd-175c30493f05\", \"name\": \"Description\"}, {\"type\": \"field\", \"id\": \"Description\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"start\", \"wrap\": true, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"03e846e0-0b7f-472b-b93e-c4f7a7ad95c1\", \"name\": \"Reference Information\"}, {\"type\": \"field\", \"id\": \"Catalog Ref\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"publisher\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Themes\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"start\", \"wrap\": true, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"data_source\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"data_source_item_id\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}]"
      }
    },
    {
      "scope": "CATALOG_EDIT",
      "template": [],
      "properties": {
        "layoutElements": "[{\"type\": \"section\", \"id\": \"46fa962f-a95e-498b-8f5d-a4f0360e9d7f\", \"name\": \"{catalog_ref} {title}\"}, {\"type\": \"field\", \"id\": \"country\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"title\", \"labelOverride\": null, \"width\": \"large\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"321af301-387a-4b94-8217-1cb089d65e21\", \"name\": \"Technical Details\"}, {\"type\": \"field\", \"id\": \"issued\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"issue_year\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"91038a2a-b25c-4384-ac53-584d4f88b5ba\", \"name\": \"Description\"}, {\"type\": \"field\", \"id\": \"Description\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"00f39c6a-1165-462a-ae33-158a8889b7cd\", \"name\": \"Reference Information\"}, {\"type\": \"field\", \"id\": \"publisher\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Themes\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"start\", \"wrap\": true, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"data_source\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"data_source_item_id\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}]"
      }
    }
  ]
}
"""

    val COINS_LAYOUT_BLUEPRINTS = """{
  "layouts": [
    {
      "scope": "CATALOG_LIST_TABLE",
      "template": [
        {
          "name": "Images",
          "weight": 0.5
        },
        {
          "name": "Catalog Ref",
          "weight": 1.0
        },
        {
          "name": "Title",
          "weight": 2.0
        },
        {
          "name": "Issue Date",
          "weight": 0.5
        },
        {
          "name": "variant",
          "weight": 0.5
        }
      ]
    },
    {
      "scope": "CATALOG_LIST_CARD",
      "template": [
        {
          "name": "Images",
          "weight": 1.0
        },
        {
          "name": "Title",
          "weight": 1.0
        },
        {
          "name": "variant",
          "weight": 1.0
        }
      ]
    },
    {
      "scope": "CATALOG_DETAILS",
      "template": [],
      "properties": {
        "layoutElements": "[{\"type\": \"section\", \"id\": \"a6eaf6cc-5aa5-40a2-9f12-3f7dbf8a7556\", \"name\": \"{catalog_ref} {title}\"}, {\"type\": \"field\", \"id\": \"country\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"image\", \"id\": \"image_gallery\", \"width\": \"full\", \"alignment\": \"center\"}, {\"type\": \"section\", \"id\": \"b21b2599-2038-455d-a08e-58483d9c6530\", \"name\": \"Technical Details\"}, {\"type\": \"field\", \"id\": \"issued\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"issue_year\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"face_value\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Composition\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"EdgeVariety\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Orientation\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Shape\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Rim\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Weight\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Thickness\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Known mintage\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Mints\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Inscriptions\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"f2d1f422-9987-4405-935e-90f34dd6b47b\", \"name\": \"Description\"}, {\"type\": \"field\", \"id\": \"Description\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"start\", \"wrap\": true, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"1a90e5bd-8fe4-4176-9d03-24c034dbd8da\", \"name\": \"Reference Information\"}, {\"type\": \"field\", \"id\": \"Catalog Ref\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"publisher\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Themes\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"start\", \"wrap\": true, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"data_source\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"data_source_item_id\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}]"
      }
    },
    {
      "scope": "CATALOG_EDIT",
      "template": [],
      "properties": {
        "layoutElements": "[{\"type\": \"section\", \"id\": \"42d64ffe-6b7a-4eeb-bec6-a103125f787b\", \"name\": \"{catalog_ref} {title}\"}, {\"type\": \"field\", \"id\": \"country\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"title\", \"labelOverride\": null, \"width\": \"large\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"27222fd0-2e73-42f2-a392-6e5faf8c58a5\", \"name\": \"Technical Details\"}, {\"type\": \"field\", \"id\": \"issued\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"issue_year\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"face_value\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Composition\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"EdgeVariety\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Orientation\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Shape\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Rim\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Weight\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Thickness\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Known mintage\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Mints\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Inscriptions\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"ac6d7532-ba5e-4926-b604-6f0404eb2ada\", \"name\": \"Description\"}, {\"type\": \"field\", \"id\": \"Description\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"446d57e1-448c-43f2-9a6e-cb204699fdd3\", \"name\": \"Reference Information\"}, {\"type\": \"field\", \"id\": \"publisher\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Themes\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"start\", \"wrap\": true, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"data_source\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"data_source_item_id\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}]"
      }
    }
  ]
}"""

    val STAMPS_LAYOUT_BLUEPRINTS = """{"layouts":[{"scope":"CATALOG_LIST_TABLE","template":[{"name":"Images","weight":0.5},{"name":"Country","visible":false},{"name":"Country Code","visible":false},{"name":"Short Name","visible":false},{"name":"Issue Year","visible":false},{"name":"Category","visible":false},{"name":"Catalog Ref","alignment":"Center"},{"name":"Issue Date","alignment":"Center","weight":0.5},{"name":"Data Source Item ID","visible":false},{"name":"Item UUID","visible":false},{"name":"Data Source","visible":false},{"name":"Data Source Code","visible":false},{"name":"Publisher","visible":false},{"name":"Face Value","alignment":"Center"},{"name":"Face Value Num","visible":false},{"name":"Denomination","visible":false},{"name":"Variant","visible":false,"weight":0.5},{"name":"Major Variant","visible":false},{"name":"Minor Variant","visible":false},{"name":"Overprint","visible":false},{"name":"Description","visible":false},{"name":"Width","visible":false},{"name":"Height","visible":false},{"name":"Colors","weight":1.7132353},{"name":"Size"},{"name":"Perforation"},{"name":"Title","weight":2.0},{"name":"Watermark","visible":false},{"name":"Format","visible":false},{"name":"Gum","visible":false},{"name":"Printers","visible":false},{"name":"Emission","visible":false},{"name":"Accuracy","visible":false},{"name":"Score","visible":false},{"name":"Ord Sg","visible":false},{"name":"Ord Yt","visible":false},{"name":"Themes","visible":false},{"name":"Ord Sn","visible":false},{"name":"Ord Mi","visible":false},{"name":"Print run","visible":false}],"properties":{"abbreviations":"Catalog Ref:Catelog,Issue Date:Issued,Face Value:FV"}},{"scope":"CATALOG_LIST_CARD","template":[{"name":"Catalog Ref","alignment":"Center"},{"name":"Title"},{"name":"Images","visible":false},{"name":"Country"},{"name":"Country Code","visible":false},{"name":"Short Name","visible":false},{"name":"Issue Year","visible":false},{"name":"Category","visible":false},{"name":"Issue Date","alignment":"Center"},{"name":"Data Source Item ID","visible":false},{"name":"Item UUID","visible":false},{"name":"Data Source","visible":false},{"name":"Data Source Code","visible":false},{"name":"Publisher","visible":false},{"name":"Face Value","alignment":"Center"},{"name":"Face Value Num","visible":false},{"name":"Denomination","visible":false},{"name":"Variant"},{"name":"Major Variant","visible":false},{"name":"Minor Variant","visible":false},{"name":"Overprint","visible":false},{"name":"Width","visible":false},{"name":"Height","visible":false},{"name":"Colors","weight":1.7132353},{"name":"Size"},{"name":"Perforation"},{"name":"Watermark"},{"name":"Format"},{"name":"Gum","visible":false},{"name":"Printers","visible":false},{"name":"Emission"},{"name":"Description"},{"name":"Accuracy","visible":false},{"name":"Score","visible":false},{"name":"Ord Sg","visible":false},{"name":"Ord Yt","visible":false},{"name":"Themes","visible":false},{"name":"Ord Sn","visible":false},{"name":"Ord Mi","visible":false},{"name":"Print run","visible":false}],"properties":{"titleFieldCount":"2"}},{"scope":"CATALOG_LIST_GALLERY","template":[],"properties":{"captionFieldId":"Catalog Ref","captionFieldId2":"Issue Date"}},{"scope":"CATALOG_DETAILS","template":[],"properties":{"layoutElements":"[{\"type\":\"section\",\"id\":\"67d2dfe2-9090-4cd1-9967-5d2ba70fbd6a\",\"name\":\"{catalog_ref} {title}\"},{\"type\":\"field\",\"id\":\"Country\",\"width\":\"small\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"image\",\"id\":\"image_gallery\",\"width\":\"large\"},{\"type\":\"field\",\"id\":\"Issue Date\",\"width\":\"small\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Issue Year\",\"width\":\"small\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Face Value\",\"width\":\"small\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Colors\",\"width\":\"small\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Size\",\"width\":\"small\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Perforation\",\"width\":\"small\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Watermark\",\"width\":\"full\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Format\",\"width\":\"full\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Emission\",\"width\":\"small\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Gum\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Printers\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"section\",\"id\":\"f09cfc99-ce71-4db9-8514-f7ffe0ecc69c\",\"name\":\"Description\"},{\"type\":\"field\",\"id\":\"Description\",\"width\":\"full\",\"alignment\":\"start\"},{\"type\":\"section\",\"id\":\"50aa37b6-3780-4ba2-9137-f7b16c5bbbc7\",\"name\":\"Reference Information\"},{\"type\":\"field\",\"id\":\"Data Source\",\"width\":\"x-small\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Data Source Item ID\",\"width\":\"x-small\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"id\",\"wrap\":false,\"editable\":false}]"}},{"scope":"CATALOG_EDIT","template":[],"properties":{"layoutElements":"[{\"type\": \"section\", \"id\": \"1c37e39a-d442-419b-94a6-070b61cd0d39\", \"name\": \"{catalog_ref} {title}\"}, {\"type\": \"field\", \"id\": \"country\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"title\", \"labelOverride\": null, \"width\": \"large\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"25d60d96-eccf-4f66-b884-5d77cb69a038\", \"name\": \"Technical Details\"}, {\"type\": \"field\", \"id\": \"issued\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"issue_year\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"face_value\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Colors\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Size\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Perforation\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Watermark\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Format\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Gum\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Printers\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"59887672-594d-460b-b47b-ac73285c9ca8\", \"name\": \"Description\"}, {\"type\": \"field\", \"id\": \"Description\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"a887134c-32bb-4885-a156-5a80984ef244\", \"name\": \"Reference Information\"}, {\"type\": \"field\", \"id\": \"publisher\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Themes\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"start\", \"wrap\": true, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"data_source\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"data_source_item_id\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}]"}},{"scope":"INVENTORY_LIST_TABLE","template":[]},{"scope":"INVENTORY_LIST_CARD","template":[]},{"scope":"INVENTORY_LIST_GALLERY","template":[]},{"scope":"INVENTORY_DETAILS","template":[]},{"scope":"INVENTORY_EDIT","template":[]}],"schemaDefinition":"[{\"name\":\"Accuracy\"},{\"name\":\"Catalog Ref\",\"label\":\"Catalog Ref\",\"core_mapping\":\"catalog_code\"},{\"name\":\"Category\",\"label\":\"Category\",\"core_mapping\":\"category\"},{\"name\":\"ColnectGroupId\"},{\"name\":\"ColnectMajorVariantGroupId\"},{\"name\":\"Colors\"},{\"name\":\"Country\",\"label\":\"Country\",\"core_mapping\":\"country\"},{\"name\":\"Data Source\",\"label\":\"Data Source\",\"core_mapping\":\"data_source\"},{\"name\":\"Data Source Code\",\"label\":\"Data Source Code\",\"core_mapping\":\"data_source_code\"},{\"name\":\"Data Source Item ID\",\"label\":\"Data Source Item ID\",\"core_mapping\":\"data_source_item_id\"},{\"name\":\"Denomination\",\"label\":\"Denomination\",\"core_mapping\":\"denomination\"},{\"name\":\"Description\"},{\"name\":\"Emission\",\"type\":\"list\"},{\"name\":\"Face Value\",\"label\":\"Face Value\",\"core_mapping\":\"face_value\"},{\"name\":\"Face Value Num\",\"label\":\"Face Value Num\",\"type\":\"number\",\"core_mapping\":\"face_value_num\"},{\"name\":\"Format\",\"type\":\"list\"},{\"name\":\"Gum\"},{\"name\":\"Height\"},{\"name\":\"Images\",\"label\":\"Images\",\"type\":\"image\",\"core_mapping\":\"image\"},{\"name\":\"Issue Date\",\"label\":\"Issued\",\"core_mapping\":\"issued\"},{\"name\":\"Item UUID\",\"label\":\"Item UUID\",\"import_aliases\":[\"id\",\"uuid\",\"item_uuid\",\"item uuid\",\"item id\",\"item_id\"],\"read_only\":true,\"core_mapping\":\"id\"},{\"name\":\"Link\"},{\"name\":\"Major Variant\",\"label\":\"Major Variant\",\"core_mapping\":\"major_variant\"},{\"name\":\"Minor Variant\",\"label\":\"Minor Variant\",\"core_mapping\":\"minor_variant\"},{\"name\":\"Ord Mi\",\"read_only\":true},{\"name\":\"Ord Sg\"},{\"name\":\"Ord Sn\"},{\"name\":\"Ord Yt\"},{\"name\":\"Overprint\",\"label\":\"Overprint\",\"core_mapping\":\"overprint\"},{\"name\":\"Overprint Variant\"},{\"name\":\"Parent Item\"},{\"name\":\"Perforation\"},{\"name\":\"Print run\"},{\"name\":\"Printers\"},{\"name\":\"Printing\"},{\"name\":\"Publisher\",\"label\":\"Publisher\",\"core_mapping\":\"publisher\"},{\"name\":\"Score\"},{\"name\":\"Series\"},{\"name\":\"Size\"},{\"name\":\"Source\"},{\"name\":\"Themes\",\"type\":\"tags\"},{\"name\":\"Title\",\"label\":\"Title\",\"core_mapping\":\"title\"},{\"name\":\"Variant\",\"label\":\"Variant\",\"core_mapping\":\"variant\"},{\"name\":\"Watermark\"},{\"name\":\"Width\"},{\"name\":\"Issue Year\",\"label\":\"Year\",\"type\":\"number\",\"core_mapping\":\"issue_year\"},{\"name\":\"ZstStampDesigner\"},{\"name\":\"ZstStampPrinter\"},{\"name\":\"Country Code\",\"label\":\"ISO Code\",\"ignored\":true,\"core_mapping\":\"country.code\"},{\"name\":\"Short Name\",\"label\":\"Short Name\",\"ignored\":true,\"core_mapping\":\"country.short_name\"}]"}"""

    val BANKNOTES_LAYOUT_BLUEPRINTS = """{
  "layouts": [
    {
      "scope": "CATALOG_LIST_TABLE",
      "template": [
        {
          "name": "Images",
          "weight": 0.5
        },
        {
          "name": "Catalog Ref",
          "weight": 1.0
        },
        {
          "name": "Title",
          "weight": 2.0
        },
        {
          "name": "Issue Date",
          "weight": 0.5
        },
        {
          "name": "variant",
          "weight": 0.5
        }
      ]
    },
    {
      "scope": "CATALOG_LIST_CARD",
      "template": [
        {
          "name": "Images",
          "weight": 1.0
        },
        {
          "name": "Title",
          "weight": 1.0
        },
        {
          "name": "variant",
          "weight": 1.0
        }
      ]
    },
    {
      "scope": "CATALOG_DETAILS",
      "template": [],
      "properties": {
        "layoutElements": "[{\"type\": \"section\", \"id\": \"cb193a5c-0d08-42bc-a665-ec2468b85f80\", \"name\": \"{catalog_ref} {title}\"}, {\"type\": \"field\", \"id\": \"country\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"image\", \"id\": \"image_gallery\", \"width\": \"full\", \"alignment\": \"center\"}, {\"type\": \"section\", \"id\": \"e6228e5a-5ee8-44cf-922d-94a2d8fd99ed\", \"name\": \"Technical Details\"}, {\"type\": \"field\", \"id\": \"issued\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"issue_year\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"face_value\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Size\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Printers\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Composition\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Signatures\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Distribution\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"52be5bf6-a7a9-46ea-99cd-0f799c7edb77\", \"name\": \"Description\"}, {\"type\": \"field\", \"id\": \"Description\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"start\", \"wrap\": true, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"638d654c-dd0e-4458-a16c-ff851f67d096\", \"name\": \"Reference Information\"}, {\"type\": \"field\", \"id\": \"Catalog Ref\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"publisher\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Themes\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"start\", \"wrap\": true, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"data_source\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"data_source_item_id\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"start\", \"wrap\": false, \"reserveSpace\": false}]"
      }
    },
    {
      "scope": "CATALOG_EDIT",
      "template": [],
      "properties": {
        "layoutElements": "[{\"type\": \"section\", \"id\": \"1ccbe7ad-8e9a-4d1c-a06f-17432063ccb0\", \"name\": \"{catalog_ref} {title}\"}, {\"type\": \"field\", \"id\": \"country\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"title\", \"labelOverride\": null, \"width\": \"large\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"d59b08f6-07ee-464a-9b10-a8306b56ed70\", \"name\": \"Technical Details\"}, {\"type\": \"field\", \"id\": \"issued\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"issue_year\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"face_value\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Size\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Printers\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Composition\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Signatures\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Distribution\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"6891cf03-92c8-4a98-add6-35f7553cf5c5\", \"name\": \"Description\"}, {\"type\": \"field\", \"id\": \"Description\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"c6d7bac4-7901-4838-b7a7-1e4092a36830\", \"name\": \"Reference Information\"}, {\"type\": \"field\", \"id\": \"publisher\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Themes\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"start\", \"wrap\": true, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"data_source\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"data_source_item_id\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}]"
      }
    }
  ]
}"""

    val FACTORY_LAYOUT_BLUEPRINTS =
        mapOf(
            "coins" to COINS_LAYOUT_BLUEPRINTS,
            "stamps" to STAMPS_LAYOUT_BLUEPRINTS,
            "banknotes" to BANKNOTES_LAYOUT_BLUEPRINTS,
        )
}
