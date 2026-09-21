@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.catalog.domain

@Suppress("LargeClass")
object SysCategoryDefaults {
    val GENERIC_LAYOUTS = """{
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
    },
    {
      "scope": "CATALOG_LIST_GALLERY",
      "template": []
    },
    {
      "scope": "INVENTORY_LIST_TABLE",
      "template": []
    },
    {
      "scope": "INVENTORY_LIST_CARD",
      "template": []
    },
    {
      "scope": "INVENTORY_LIST_GALLERY",
      "template": []
    },
    {
      "scope": "INVENTORY_DETAILS",
      "template": []
    },
    {
      "scope": "INVENTORY_EDIT",
      "template": []
    }
  ],
  "schemaDefinition": "[{\"name\":\"Catalog Ref\",\"label\":\"Catalog Ref\",\"core_mapping\":\"catalog_code\"},{\"name\":\"Country\",\"label\":\"Country\",\"core_mapping\":\"country\"},{\"name\":\"Data Source\",\"label\":\"Data Source\",\"core_mapping\":\"data_source\"},{\"name\":\"Data Source Code\",\"core_mapping\":\"data_source_code\"},{\"name\":\"Data Source Item ID\",\"label\":\"Data Source Item ID\",\"core_mapping\":\"data_source_item_id\"},{\"name\":\"Description\"},{\"name\":\"Height\"},{\"name\":\"Images\",\"label\":\"Images\",\"type\":\"image\",\"core_mapping\":\"image\"},{\"name\":\"Issue Date\",\"label\":\"Issued\",\"type\":\"text\",\"core_mapping\":\"issued\"},{\"name\":\"Issue Year\",\"label\":\"Issue Year\",\"type\":\"number\",\"core_mapping\":\"issue_year\"},{\"name\":\"Publisher\",\"label\":\"Publisher\",\"core_mapping\":\"publisher\"},{\"name\":\"Title\",\"label\":\"Title\",\"core_mapping\":\"title\"},{\"name\":\"Width\"}]"
}"""

    val COINS_LAYOUT_BLUEPRINTS = """{
  "layouts": [
    {
      "scope": "CATALOG_LIST_TABLE",
      "template": [
        {
          "name": "Images",
          "weight": 0.6426471
        },
        {
          "name": "Country Code",
          "alignment": "Center",
          "weight": 0.56441176
        },
        {
          "name": "Catalog Ref",
          "alignment": "Center"
        },
        {
          "name": "Issue Date",
          "alignment": "Center",
          "weight": 0.54794115
        },
        {
          "name": "Country",
          "visible": false
        },
        {
          "name": "Face Value",
          "alignment": "Center"
        },
        {
          "name": "Composition",
          "alignment": "Center"
        },
        {
          "name": "Display Name",
          "visible": false
        },
        {
          "name": "Issue Year",
          "visible": false
        },
        {
          "name": "Category",
          "visible": false
        },
        {
          "name": "Data Source Item ID",
          "visible": false
        },
        {
          "name": "Item UUID",
          "visible": false
        },
        {
          "name": "Data Source",
          "visible": false
        },
        {
          "name": "Data Source Code",
          "visible": false
        },
        {
          "name": "Publisher",
          "visible": false
        },
        {
          "name": "Face Value Num",
          "visible": false
        },
        {
          "name": "Denomination",
          "visible": false
        },
        {
          "name": "Variant",
          "visible": false,
          "weight": 0.5
        },
        {
          "name": "Title",
          "weight": 2.0
        },
        {
          "name": "Major Variant",
          "visible": false
        },
        {
          "name": "Minor Variant",
          "visible": false
        },
        {
          "name": "Overprint",
          "visible": false
        },
        {
          "name": "Description",
          "visible": false
        },
        {
          "name": "Width",
          "visible": false
        },
        {
          "name": "Height",
          "visible": false
        },
        {
          "name": "EdgeVariety",
          "visible": false
        },
        {
          "name": "Orientation",
          "visible": false
        },
        {
          "name": "Shape",
          "visible": false
        },
        {
          "name": "Rim",
          "visible": false
        },
        {
          "name": "Weight",
          "visible": false
        },
        {
          "name": "Thickness",
          "visible": false
        },
        {
          "name": "Known mintage",
          "visible": false
        },
        {
          "name": "Mints",
          "visible": false
        },
        {
          "name": "Inscriptions",
          "visible": false
        },
        {
          "name": "Themes",
          "visible": false
        },
        {
          "name": "Colors",
          "weight": 1.7132353
        },
        {
          "name": "Size"
        },
        {
          "name": "Perforation"
        },
        {
          "name": "Watermark",
          "visible": false
        },
        {
          "name": "Format",
          "visible": false
        },
        {
          "name": "Gum",
          "visible": false
        },
        {
          "name": "Printers",
          "visible": false
        },
        {
          "name": "Emission",
          "visible": false
        },
        {
          "name": "Accuracy",
          "visible": false
        },
        {
          "name": "Score",
          "visible": false
        },
        {
          "name": "Ord Sg",
          "visible": false
        },
        {
          "name": "Ord Yt",
          "visible": false
        },
        {
          "name": "Ord Sn",
          "visible": false
        },
        {
          "name": "Ord Mi",
          "visible": false
        },
        {
          "name": "Print run",
          "visible": false
        }
      ],
      "properties": {
        "abbreviations": "Catalog Ref:Catalog,Country Code:Country,Issue Date:Issued"
      }
    },
    {
      "scope": "CATALOG_LIST_CARD",
      "template": [
        {
          "name": "Images",
          "visible": false
        },
        {
          "name": "Title"
        },
        {
          "name": "Country"
        },
        {
          "name": "Country Code",
          "visible": false
        },
        {
          "name": "Display Name",
          "visible": false
        },
        {
          "name": "Issue Year",
          "visible": false
        },
        {
          "name": "Category",
          "visible": false
        },
        {
          "name": "Catalog Ref",
          "alignment": "Center"
        },
        {
          "name": "Issue Date",
          "alignment": "Center"
        },
        {
          "name": "Data Source Item ID",
          "visible": false
        },
        {
          "name": "Item UUID",
          "visible": false
        },
        {
          "name": "Data Source",
          "visible": false
        },
        {
          "name": "Data Source Code",
          "visible": false
        },
        {
          "name": "Publisher",
          "visible": false
        },
        {
          "name": "Face Value",
          "alignment": "Center"
        },
        {
          "name": "Face Value Num",
          "visible": false
        },
        {
          "name": "Denomination",
          "visible": false
        },
        {
          "name": "Composition"
        },
        {
          "name": "Variant Note"
        },
        {
          "name": "Variant"
        },
        {
          "name": "Major Variant",
          "visible": false
        },
        {
          "name": "Minor Variant",
          "visible": false
        },
        {
          "name": "Overprint",
          "visible": false
        },
        {
          "name": "Description",
          "wrap": true
        },
        {
          "name": "EdgeVariety",
          "visible": false
        },
        {
          "name": "Height",
          "visible": false
        },
        {
          "name": "Inscriptions",
          "visible": false
        },
        {
          "name": "Known mintage",
          "visible": false
        },
        {
          "name": "Mints",
          "visible": false
        },
        {
          "name": "Orientation",
          "visible": false
        },
        {
          "name": "Rim",
          "visible": false
        },
        {
          "name": "Shape",
          "visible": false
        },
        {
          "name": "Themes",
          "visible": false
        },
        {
          "name": "Thickness",
          "visible": false
        },
        {
          "name": "Weight",
          "visible": false
        },
        {
          "name": "Width",
          "visible": false
        },
        {
          "name": "Colors",
          "weight": 1.7132353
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
          "name": "Gum",
          "visible": false
        },
        {
          "name": "Printers",
          "visible": false
        },
        {
          "name": "Emission"
        },
        {
          "name": "Accuracy",
          "visible": false
        },
        {
          "name": "Score",
          "visible": false
        },
        {
          "name": "Ord Sg",
          "visible": false
        },
        {
          "name": "Ord Yt",
          "visible": false
        },
        {
          "name": "Ord Sn",
          "visible": false
        },
        {
          "name": "Ord Mi",
          "visible": false
        },
        {
          "name": "Print run",
          "visible": false
        }
      ],
      "properties": {
        "titleFieldCount": "2",
        "labelWidth": "118.32167",
        "columnWidth": "360.6556",
        "columnSpacing": "40.846153"
      }
    },
    {
      "scope": "CATALOG_LIST_GALLERY",
      "template": [],
      "properties": {
        "captionFieldId": "Catalog Ref",
        "captionFieldId2": "Issue Date"
      }
    },
    {
      "scope": "CATALOG_DETAILS",
      "template": [],
      "properties": {
        "layoutElements": "[{\"type\":\"section\",\"id\":\"a6eaf6cc-5aa5-40a2-9f12-3f7dbf8a7556\",\"name\":\"${'$'}{Catalog Ref} ${'$'}{Title}\"},{\"type\":\"field\",\"id\":\"Country\",\"width\":\"small\",\"alignment\":\"start\",\"reserveSpace\":true},{\"type\":\"image\",\"id\":\"image_gallery\",\"width\":\"large\",\"alignment\":\"right\"},{\"type\":\"field\",\"id\":\"Issue Date\",\"width\":\"small\",\"alignment\":\"start\",\"wrap\":false,\"reserveSpace\":true},{\"type\":\"field\",\"id\":\"Face Value\",\"width\":\"small\",\"alignment\":\"start\",\"wrap\":false,\"reserveSpace\":true},{\"type\":\"field\",\"id\":\"Composition\",\"width\":\"small\",\"alignment\":\"start\",\"reserveSpace\":true},{\"type\":\"field\",\"id\":\"EdgeVariety\",\"width\":\"small\",\"alignment\":\"start\",\"reserveSpace\":true},{\"type\":\"field\",\"id\":\"Orientation\",\"width\":\"small\",\"alignment\":\"start\",\"reserveSpace\":true},{\"type\":\"field\",\"id\":\"Shape\",\"width\":\"small\",\"alignment\":\"start\",\"reserveSpace\":true},{\"type\":\"field\",\"id\":\"Inscriptions\",\"width\":\"x-large\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Rim\",\"width\":\"full\",\"alignment\":\"start\",\"reserveSpace\":true},{\"type\":\"field\",\"id\":\"Weight\",\"width\":\"full\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Thickness\",\"width\":\"full\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Mints\",\"width\":\"full\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Known mintage\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Description\",\"width\":\"full\",\"alignment\":\"start\"},{\"type\":\"field\",\"id\":\"Variant Note\",\"width\":\"small\",\"wrap\":false},{\"type\":\"section\",\"id\":\"1a90e5bd-8fe4-4176-9d03-24c034dbd8da\",\"name\":\"Reference Information\"},{\"type\":\"field\",\"id\":\"Data Source\",\"width\":\"full\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Data Source Item ID\",\"width\":\"full\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"id\",\"wrap\":false,\"editable\":false}]",
        "variantSubHeadingExpression": "${'$'}{Variant Note}"
      }
    },
    {
      "scope": "CATALOG_EDIT",
      "template": [],
      "properties": {
        "layoutElements": "[{\"type\": \"section\", \"id\": \"42d64ffe-6b7a-4eeb-bec6-a103125f787b\", \"name\": \"{catalog_ref} {title}\"}, {\"type\": \"field\", \"id\": \"country\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"title\", \"labelOverride\": null, \"width\": \"large\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"27222fd0-2e73-42f2-a392-6e5faf8c58a5\", \"name\": \"Technical Details\"}, {\"type\": \"field\", \"id\": \"issued\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"issue_year\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"face_value\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Composition\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"EdgeVariety\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Orientation\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Shape\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Rim\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Weight\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Thickness\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Known mintage\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Mints\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Inscriptions\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"ac6d7532-ba5e-4926-b604-6f0404eb2ada\", \"name\": \"Description\"}, {\"type\": \"field\", \"id\": \"Description\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"446d57e1-448c-43f2-9a6e-cb204699fdd3\", \"name\": \"Reference Information\"}, {\"type\": \"field\", \"id\": \"publisher\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Themes\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"start\", \"wrap\": true, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"data_source\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"data_source_item_id\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}]"
      }
    },
    {
      "scope": "INVENTORY_LIST_TABLE",
      "template": []
    },
    {
      "scope": "INVENTORY_LIST_CARD",
      "template": []
    },
    {
      "scope": "INVENTORY_LIST_GALLERY",
      "template": []
    },
    {
      "scope": "INVENTORY_DETAILS",
      "template": []
    },
    {
      "scope": "INVENTORY_EDIT",
      "template": []
    }
  ],
  "schemaDefinition": "[{\"name\":\"Catalog Ref\",\"label\":\"Catalog Ref\",\"core_mapping\":\"catalog_code\"},{\"name\":\"Category\",\"label\":\"Category\",\"core_mapping\":\"category\"},{\"name\":\"Composition\"},{\"name\":\"Country\",\"label\":\"Country\",\"core_mapping\":\"country\"},{\"name\":\"Data Source\",\"label\":\"Data Source\",\"core_mapping\":\"data_source\"},{\"name\":\"Data Source Code\",\"label\":\"Data Source Code\",\"core_mapping\":\"data_source_code\"},{\"name\":\"Data Source Item ID\",\"label\":\"Data Source Item ID\",\"core_mapping\":\"data_source_item_id\"},{\"name\":\"Denomination\",\"label\":\"Denomination\",\"core_mapping\":\"denomination\"},{\"name\":\"Description\"},{\"name\":\"EdgeVariety\",\"label\":\"Edge\"},{\"name\":\"Face Value\",\"label\":\"Face Value\",\"core_mapping\":\"face_value\"},{\"name\":\"Height\"},{\"name\":\"Images\",\"label\":\"Images\",\"type\":\"image\",\"core_mapping\":\"image\"},{\"name\":\"Inscriptions\"},{\"name\":\"Issue Date\",\"label\":\"Issued\",\"core_mapping\":\"issued\"},{\"name\":\"Known mintage\",\"label\":\"Known Mintage\"},{\"name\":\"Mints\"},{\"name\":\"Orientation\"},{\"name\":\"Publisher\",\"label\":\"Publisher\",\"core_mapping\":\"publisher\"},{\"name\":\"Rim\"},{\"name\":\"Shape\"},{\"name\":\"Themes\",\"type\":\"tags\"},{\"name\":\"Thickness\"},{\"name\":\"Title\",\"label\":\"Title\",\"core_mapping\":\"title\"},{\"name\":\"Variant Note\"},{\"name\":\"Weight\"},{\"name\":\"Width\"},{\"name\":\"Issue Year\",\"label\":\"Year\",\"type\":\"number\",\"core_mapping\":\"issue_year\"}]"
}"""

    val STAMPS_LAYOUT_BLUEPRINTS = """{
  "layouts": [
    {
      "scope": "CATALOG_LIST_TABLE",
      "template": [
        {
          "name": "Images",
          "weight": 0.7085295
        },
        {
          "name": "Country",
          "visible": false
        },
        {
          "name": "Country Code",
          "visible": false
        },
        {
          "name": "Display Name",
          "visible": false
        },
        {
          "name": "Issue Year",
          "visible": false
        },
        {
          "name": "Category",
          "visible": false
        },
        {
          "name": "Catalog Ref",
          "alignment": "Center"
        },
        {
          "name": "Issue Date",
          "alignment": "Center",
          "weight": 0.9391176
        },
        {
          "name": "Data Source Item ID",
          "visible": false
        },
        {
          "name": "Item UUID",
          "visible": false
        },
        {
          "name": "Data Source",
          "visible": false
        },
        {
          "name": "Data Source Code",
          "visible": false
        },
        {
          "name": "Publisher",
          "visible": false
        },
        {
          "name": "Face Value",
          "alignment": "Center"
        },
        {
          "name": "Face Value Num",
          "visible": false
        },
        {
          "name": "Denomination",
          "visible": false
        },
        {
          "name": "Variant",
          "visible": false,
          "weight": 0.5
        },
        {
          "name": "Major Variant",
          "visible": false
        },
        {
          "name": "Minor Variant",
          "visible": false
        },
        {
          "name": "Overprint",
          "visible": false
        },
        {
          "name": "Description",
          "visible": false
        },
        {
          "name": "Width",
          "visible": false
        },
        {
          "name": "Height",
          "visible": false
        },
        {
          "name": "Colors",
          "weight": 1.7132353
        },
        {
          "name": "Size"
        },
        {
          "name": "Perforation",
          "alignment": "Center"
        },
        {
          "name": "Title",
          "weight": 2.0
        },
        {
          "name": "Watermark",
          "visible": false
        },
        {
          "name": "Format",
          "visible": false
        },
        {
          "name": "Gum",
          "visible": false
        },
        {
          "name": "Printers",
          "visible": false
        },
        {
          "name": "Emission",
          "visible": false
        },
        {
          "name": "Accuracy",
          "visible": false
        },
        {
          "name": "Score",
          "visible": false
        },
        {
          "name": "Ord Sg",
          "visible": false
        },
        {
          "name": "Ord Yt",
          "visible": false
        },
        {
          "name": "Themes",
          "visible": false
        },
        {
          "name": "Ord Sn",
          "visible": false
        },
        {
          "name": "Ord Mi",
          "visible": false
        },
        {
          "name": "Print run",
          "visible": false
        }
      ],
      "properties": {
        "abbreviations": "Catalog Ref:Catalog,Issue Date:Issued,Face Value:FV",
        "imageBackground": "white"
      }
    },
    {
      "scope": "CATALOG_LIST_CARD",
      "template": [
        {
          "name": "Catalog Ref",
          "alignment": "Center"
        },
        {
          "name": "Title"
        },
        {
          "name": "Images",
          "visible": false,
          "weight": 0.7085295
        },
        {
          "name": "Country"
        },
        {
          "name": "Country Code",
          "visible": false
        },
        {
          "name": "Display Name",
          "visible": false
        },
        {
          "name": "Issue Year",
          "visible": false
        },
        {
          "name": "Category",
          "visible": false
        },
        {
          "name": "Issue Date",
          "alignment": "Center",
          "weight": 0.9391176
        },
        {
          "name": "Data Source Item ID",
          "visible": false
        },
        {
          "name": "Item UUID",
          "visible": false
        },
        {
          "name": "Data Source",
          "visible": false
        },
        {
          "name": "Data Source Code",
          "visible": false
        },
        {
          "name": "Publisher",
          "visible": false
        },
        {
          "name": "Face Value",
          "alignment": "Center"
        },
        {
          "name": "Face Value Num",
          "visible": false
        },
        {
          "name": "Denomination",
          "visible": false
        },
        {
          "name": "Variant"
        },
        {
          "name": "Major Variant",
          "visible": false
        },
        {
          "name": "Minor Variant",
          "visible": false
        },
        {
          "name": "Overprint",
          "visible": false
        },
        {
          "name": "Width",
          "visible": false
        },
        {
          "name": "Height",
          "visible": false
        },
        {
          "name": "Colors",
          "weight": 1.7132353
        },
        {
          "name": "Size"
        },
        {
          "name": "Perforation",
          "alignment": "Center"
        },
        {
          "name": "Watermark"
        },
        {
          "name": "Format"
        },
        {
          "name": "Gum",
          "visible": false
        },
        {
          "name": "Printers",
          "visible": false
        },
        {
          "name": "Emission"
        },
        {
          "name": "Description"
        },
        {
          "name": "Accuracy",
          "visible": false
        },
        {
          "name": "Score",
          "visible": false
        },
        {
          "name": "Ord Sg",
          "visible": false
        },
        {
          "name": "Ord Yt",
          "visible": false
        },
        {
          "name": "Themes",
          "visible": false
        },
        {
          "name": "Ord Sn",
          "visible": false
        },
        {
          "name": "Ord Mi",
          "visible": false
        },
        {
          "name": "Print run",
          "visible": false
        }
      ],
      "properties": {
        "titleFieldCount": "2",
        "labelWidth": "89.720276",
        "columnWidth": "242.07169",
        "showImages": "true"
      }
    },
    {
      "scope": "CATALOG_LIST_GALLERY",
      "template": [],
      "properties": {
        "captionFieldId": "Catalog Ref",
        "captionFieldId2": "Issue Date",
        "itemSize": "132.27274",
        "imageBackground": "white",
        "breakRowOnShapeChange": "true",
        "forceSquareAspect": "false",
        "showImages": "true",
        "rowSpacing": "24.596155",
        "columnSpacing": "12.134615"
      }
    },
    {
      "scope": "CATALOG_DETAILS",
      "template": [],
      "properties": {
        "layoutElements": "[{\"type\":\"section\",\"id\":\"67d2dfe2-9090-4cd1-9967-5d2ba70fbd6a\",\"name\":\"{catalog_ref} {title}\"},{\"type\":\"field\",\"id\":\"Country\",\"width\":\"small\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"image\",\"id\":\"image_gallery\",\"width\":\"large\"},{\"type\":\"field\",\"id\":\"Issue Date\",\"width\":\"small\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Issue Year\",\"width\":\"small\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Face Value\",\"width\":\"small\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Colors\",\"width\":\"small\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Size\",\"width\":\"small\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Perforation\",\"width\":\"small\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Watermark\",\"width\":\"full\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Format\",\"width\":\"full\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Emission\",\"width\":\"small\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Gum\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Printers\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"section\",\"id\":\"f09cfc99-ce71-4db9-8514-f7ffe0ecc69c\",\"name\":\"Description\"},{\"type\":\"field\",\"id\":\"Description\",\"width\":\"full\",\"alignment\":\"start\"},{\"type\":\"section\",\"id\":\"50aa37b6-3780-4ba2-9137-f7b16c5bbbc7\",\"name\":\"Reference Information\"},{\"type\":\"field\",\"id\":\"Data Source\",\"width\":\"x-small\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Data Source Item ID\",\"width\":\"x-small\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"id\",\"wrap\":false,\"editable\":false}]"
      }
    },
    {
      "scope": "CATALOG_EDIT",
      "template": [],
      "properties": {
        "layoutElements": "[{\"type\": \"section\", \"id\": \"1c37e39a-d442-419b-94a6-070b61cd0d39\", \"name\": \"{catalog_ref} {title}\"}, {\"type\": \"field\", \"id\": \"country\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"title\", \"labelOverride\": null, \"width\": \"large\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"25d60d96-eccf-4f66-b884-5d77cb69a038\", \"name\": \"Technical Details\"}, {\"type\": \"field\", \"id\": \"issued\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"issue_year\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"face_value\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Colors\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Size\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Perforation\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Watermark\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Format\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Gum\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Printers\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"59887672-594d-460b-b47b-ac73285c9ca8\", \"name\": \"Description\"}, {\"type\": \"field\", \"id\": \"Description\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"a887134c-32bb-4885-a156-5a80984ef244\", \"name\": \"Reference Information\"}, {\"type\": \"field\", \"id\": \"publisher\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Themes\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"start\", \"wrap\": true, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"data_source\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"data_source_item_id\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}]"
      }
    },
    {
      "scope": "INVENTORY_LIST_TABLE",
      "template": [
        {
          "name": "Images",
          "weight": 0.43264705
        },
        {
          "name": "Catalog Ref",
          "alignment": "Center",
          "weight": 0.56441176
        },
        {
          "name": "Face Value",
          "alignment": "Center",
          "weight": 0.5932353
        },
        {
          "name": "Colors"
        },
        {
          "name": "Location",
          "weight": 0.61382353
        },
        {
          "name": "Quantity",
          "alignment": "Center",
          "weight": 0.63029414
        },
        {
          "name": "Inventory Status",
          "weight": 0.44911763
        },
        {
          "name": "Condition Code",
          "alignment": "Center",
          "weight": 0.56441176
        },
        {
          "name": "Title",
          "visible": false
        },
        {
          "name": "Country",
          "visible": false
        },
        {
          "name": "Country Code",
          "visible": false
        },
        {
          "name": "Display Name",
          "visible": false
        },
        {
          "name": "Issue Year",
          "visible": false
        },
        {
          "name": "Category",
          "visible": false
        },
        {
          "name": "Issue Date",
          "visible": false
        },
        {
          "name": "Data Source Item ID",
          "visible": false
        },
        {
          "name": "Item UUID",
          "visible": false
        },
        {
          "name": "Data Source",
          "visible": false
        },
        {
          "name": "Data Source Code",
          "visible": false
        },
        {
          "name": "Publisher",
          "visible": false
        },
        {
          "name": "Face Value Num",
          "visible": false
        },
        {
          "name": "Denomination",
          "visible": false
        },
        {
          "name": "Variant",
          "visible": false
        },
        {
          "name": "Major Variant",
          "visible": false
        },
        {
          "name": "Minor Variant",
          "visible": false
        },
        {
          "name": "Overprint",
          "visible": false
        },
        {
          "name": "Purchase Price",
          "visible": false
        },
        {
          "name": "Acquisition Date",
          "visible": false
        },
        {
          "name": "Condition",
          "visible": false
        },
        {
          "name": "Condition Name",
          "visible": false
        },
        {
          "name": "Notes",
          "visible": false
        },
        {
          "name": "Accuracy",
          "visible": false
        },
        {
          "name": "ColnectGroupId",
          "visible": false
        },
        {
          "name": "ColnectMajorVariantGroupId",
          "visible": false
        },
        {
          "name": "Description",
          "visible": false
        },
        {
          "name": "Emission",
          "visible": false
        },
        {
          "name": "Format",
          "visible": false
        },
        {
          "name": "Gum",
          "visible": false
        },
        {
          "name": "Height",
          "visible": false
        },
        {
          "name": "Link",
          "visible": false
        },
        {
          "name": "Ord Mi",
          "visible": false
        },
        {
          "name": "Ord Sg",
          "visible": false
        },
        {
          "name": "Ord Sn",
          "visible": false
        },
        {
          "name": "Ord Yt",
          "visible": false
        },
        {
          "name": "Overprint Variant",
          "visible": false
        },
        {
          "name": "Parent Item",
          "visible": false
        },
        {
          "name": "Perforation",
          "visible": false
        },
        {
          "name": "Print run",
          "visible": false
        },
        {
          "name": "Printers",
          "visible": false
        },
        {
          "name": "Printing",
          "visible": false
        },
        {
          "name": "Score",
          "visible": false
        },
        {
          "name": "Series",
          "visible": false
        },
        {
          "name": "Size",
          "visible": false
        },
        {
          "name": "Source",
          "visible": false
        },
        {
          "name": "Themes",
          "visible": false
        },
        {
          "name": "Watermark",
          "visible": false
        },
        {
          "name": "Width",
          "visible": false
        },
        {
          "name": "ZstStampDesigner",
          "visible": false
        },
        {
          "name": "ZstStampPrinter",
          "visible": false
        },
        {
          "name": "Centering",
          "visible": false
        },
        {
          "name": "Faults",
          "visible": false
        }
      ],
      "properties": {
        "abbreviations": "Condition Code:Condition,Catalog Ref:Catalog,Face Value:FV"
      }
    },
    {
      "scope": "INVENTORY_LIST_CARD",
      "template": [
        {
          "name": "Catalog Ref",
          "alignment": "Center",
          "weight": 0.56441176
        },
        {
          "name": "Title"
        },
        {
          "name": "Face Value",
          "alignment": "Center",
          "weight": 0.5932353
        },
        {
          "name": "Colors"
        },
        {
          "name": "Watermark"
        },
        {
          "name": "Perforation"
        },
        {
          "name": "Size"
        },
        {
          "name": "Location",
          "weight": 0.61382353
        },
        {
          "name": "Quantity",
          "alignment": "Center",
          "weight": 0.63029414
        },
        {
          "name": "Inventory Status",
          "weight": 0.44911763
        },
        {
          "name": "Condition"
        },
        {
          "name": "Acquired From"
        },
        {
          "name": "Acquisition Date"
        },
        {
          "name": "Images",
          "visible": false,
          "weight": 0.43264705
        },
        {
          "name": "Country",
          "visible": false
        },
        {
          "name": "Country Code",
          "visible": false
        },
        {
          "name": "Short Name",
          "visible": false
        },
        {
          "name": "Issue Year",
          "visible": false
        },
        {
          "name": "Category",
          "visible": false
        },
        {
          "name": "Issue Date",
          "visible": false
        },
        {
          "name": "Data Source Item ID",
          "visible": false
        },
        {
          "name": "Item UUID",
          "visible": false
        },
        {
          "name": "Data Source",
          "visible": false
        },
        {
          "name": "Data Source Code",
          "visible": false
        },
        {
          "name": "Publisher",
          "visible": false
        },
        {
          "name": "Face Value Num",
          "visible": false
        },
        {
          "name": "Denomination",
          "visible": false
        },
        {
          "name": "Variant",
          "visible": false
        },
        {
          "name": "Major Variant",
          "visible": false
        },
        {
          "name": "Minor Variant",
          "visible": false
        },
        {
          "name": "Overprint",
          "visible": false
        },
        {
          "name": "Purchase Price",
          "visible": false
        },
        {
          "name": "Condition Code",
          "visible": false,
          "alignment": "Center",
          "weight": 0.56441176
        },
        {
          "name": "Condition Name",
          "visible": false
        },
        {
          "name": "Notes",
          "visible": false
        },
        {
          "name": "Accuracy",
          "visible": false
        },
        {
          "name": "ColnectGroupId",
          "visible": false
        },
        {
          "name": "ColnectMajorVariantGroupId",
          "visible": false
        },
        {
          "name": "Description",
          "visible": false
        },
        {
          "name": "Emission",
          "visible": false
        },
        {
          "name": "Format",
          "visible": false
        },
        {
          "name": "Gum",
          "visible": false
        },
        {
          "name": "Height",
          "visible": false
        },
        {
          "name": "Link",
          "visible": false
        },
        {
          "name": "Ord Mi",
          "visible": false
        },
        {
          "name": "Ord Sg",
          "visible": false
        },
        {
          "name": "Ord Sn",
          "visible": false
        },
        {
          "name": "Ord Yt",
          "visible": false
        },
        {
          "name": "Overprint Variant",
          "visible": false
        },
        {
          "name": "Parent Item",
          "visible": false
        },
        {
          "name": "Print run",
          "visible": false
        },
        {
          "name": "Printers",
          "visible": false
        },
        {
          "name": "Printing",
          "visible": false
        },
        {
          "name": "Score",
          "visible": false
        },
        {
          "name": "Series",
          "visible": false
        },
        {
          "name": "Source",
          "visible": false
        },
        {
          "name": "Themes",
          "visible": false
        },
        {
          "name": "Width",
          "visible": false
        },
        {
          "name": "ZstStampDesigner",
          "visible": false
        },
        {
          "name": "ZstStampPrinter",
          "visible": false
        },
        {
          "name": "Centering",
          "visible": false
        },
        {
          "name": "Faults",
          "visible": false
        },
        {
          "name": "Current Value",
          "visible": false
        },
        {
          "name": "Sold Price",
          "visible": false
        },
        {
          "name": "Sold Date",
          "visible": false
        },
        {
          "name": "Disposition Notes",
          "visible": false
        },
        {
          "name": "Gain / Loss",
          "visible": false
        },
        {
          "name": "Unrealized Gain / Loss",
          "visible": false
        }
      ],
      "properties": {
        "titleFieldCount": "2",
        "labelWidth": "103.77623",
        "columnWidth": "258.01572",
        "abbreviations": "Acquisition Date:Aquired"
      }
    },
    {
      "scope": "INVENTORY_LIST_GALLERY",
      "template": [],
      "properties": {
        "captionFieldId": "${'$'}{Catalog Ref} ${'$'}{Condition Code}",
        "captionFieldId2": "${'$'}{Status} ${'$'}{Quantity}",
        "captionFieldId3": "${'$'}{Location}"
      }
    },
    {
      "scope": "INVENTORY_DETAILS",
      "template": []
    },
    {
      "scope": "INVENTORY_EDIT",
      "template": []
    }
  ],
  "schemaDefinition": "[{\"name\":\"Accuracy\"},{\"name\":\"Catalog Ref\",\"label\":\"Catalog Ref\",\"core_mapping\":\"catalog_code\"},{\"name\":\"Category\",\"label\":\"Category\",\"core_mapping\":\"category\"},{\"name\":\"ColnectGroupId\"},{\"name\":\"ColnectMajorVariantGroupId\"},{\"name\":\"Colors\"},{\"name\":\"Country\",\"label\":\"Country\",\"core_mapping\":\"country\"},{\"name\":\"Data Source\",\"label\":\"Data Source\",\"core_mapping\":\"data_source\"},{\"name\":\"Data Source Code\",\"label\":\"Data Source Code\",\"core_mapping\":\"data_source_code\"},{\"name\":\"Data Source Item ID\",\"label\":\"Data Source Item ID\",\"core_mapping\":\"data_source_item_id\"},{\"name\":\"Denomination\",\"label\":\"Denomination\",\"core_mapping\":\"denomination\"},{\"name\":\"Description\"},{\"name\":\"Emission\",\"type\":\"list\"},{\"name\":\"Face Value\",\"label\":\"Face Value\",\"core_mapping\":\"face_value\"},{\"name\":\"Face Value Num\",\"label\":\"Face Value Num\",\"type\":\"number\",\"core_mapping\":\"face_value_num\"},{\"name\":\"Format\",\"type\":\"list\"},{\"name\":\"Gum\"},{\"name\":\"Height\"},{\"name\":\"Images\",\"label\":\"Images\",\"type\":\"image\",\"core_mapping\":\"image\"},{\"name\":\"Issue Date\",\"label\":\"Issued\",\"core_mapping\":\"issued\"},{\"name\":\"Item UUID\",\"label\":\"Item UUID\",\"import_aliases\":[\"id\",\"uuid\",\"item_uuid\",\"item uuid\",\"item id\",\"item_id\"],\"read_only\":true,\"core_mapping\":\"id\"},{\"name\":\"Link\"},{\"name\":\"Major Variant\",\"label\":\"Major Variant\",\"core_mapping\":\"major_variant\"},{\"name\":\"Minor Variant\",\"label\":\"Minor Variant\",\"core_mapping\":\"minor_variant\"},{\"name\":\"Ord Mi\",\"read_only\":true},{\"name\":\"Ord Sg\"},{\"name\":\"Ord Sn\"},{\"name\":\"Ord Yt\"},{\"name\":\"Overprint\",\"label\":\"Overprint\",\"core_mapping\":\"overprint\"},{\"name\":\"Overprint Variant\"},{\"name\":\"Parent Item\"},{\"name\":\"Perforation\"},{\"name\":\"Print run\"},{\"name\":\"Printers\"},{\"name\":\"Printing\"},{\"name\":\"Publisher\",\"label\":\"Publisher\",\"core_mapping\":\"publisher\"},{\"name\":\"Score\"},{\"name\":\"Series\"},{\"name\":\"Size\"},{\"name\":\"Source\"},{\"name\":\"Themes\",\"type\":\"tags\"},{\"name\":\"Title\",\"label\":\"Title\",\"core_mapping\":\"title\"},{\"name\":\"Variant\",\"label\":\"Variant\",\"core_mapping\":\"variant\"},{\"name\":\"Watermark\"},{\"name\":\"Width\"},{\"name\":\"Issue Year\",\"label\":\"Year\",\"type\":\"number\",\"core_mapping\":\"issue_year\"},{\"name\":\"ZstStampDesigner\"},{\"name\":\"ZstStampPrinter\"},{\"name\":\"Country Code\",\"label\":\"ISO Code\",\"ignored\":true,\"core_mapping\":\"country.code\"},{\"name\":\"Short Name\",\"label\":\"Short Name\",\"ignored\":true,\"core_mapping\":\"country.short_name\"}]"
}"""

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
          "alignment": "Center"
        },
        {
          "name": "Issue Date",
          "alignment": "Center",
          "weight": 0.5
        },
        {
          "name": "Face Value",
          "alignment": "Center",
          "weight": 0.7785294
        },
        {
          "name": "Printers"
        },
        {
          "name": "Size"
        },
        {
          "name": "Title",
          "weight": 2.0
        },
        {
          "name": "Country",
          "visible": false
        },
        {
          "name": "Country Code",
          "visible": false
        },
        {
          "name": "Display Name",
          "visible": false
        },
        {
          "name": "Issue Year",
          "visible": false
        },
        {
          "name": "Category",
          "visible": false
        },
        {
          "name": "Data Source Item ID",
          "visible": false
        },
        {
          "name": "Item UUID",
          "visible": false
        },
        {
          "name": "Data Source",
          "visible": false
        },
        {
          "name": "Data Source Code",
          "visible": false
        },
        {
          "name": "Publisher",
          "visible": false
        },
        {
          "name": "Face Value Num",
          "visible": false
        },
        {
          "name": "Denomination",
          "visible": false
        },
        {
          "name": "Variant",
          "visible": false,
          "weight": 0.7085295
        },
        {
          "name": "Major Variant",
          "visible": false
        },
        {
          "name": "Minor Variant",
          "visible": false
        },
        {
          "name": "Overprint",
          "visible": false
        },
        {
          "name": "Description",
          "visible": false
        },
        {
          "name": "Width",
          "visible": false
        },
        {
          "name": "Height",
          "visible": false
        },
        {
          "name": "Composition",
          "visible": false
        },
        {
          "name": "Signatures",
          "visible": false
        },
        {
          "name": "Distribution",
          "visible": false
        },
        {
          "name": "Themes",
          "visible": false
        },
        {
          "name": "Colors",
          "weight": 1.7132353
        },
        {
          "name": "Perforation"
        },
        {
          "name": "Watermark",
          "visible": false
        },
        {
          "name": "Format",
          "visible": false
        },
        {
          "name": "Gum",
          "visible": false
        },
        {
          "name": "Emission",
          "visible": false
        },
        {
          "name": "Accuracy",
          "visible": false
        },
        {
          "name": "Score",
          "visible": false
        },
        {
          "name": "Ord Sg",
          "visible": false
        },
        {
          "name": "Ord Yt",
          "visible": false
        },
        {
          "name": "Ord Sn",
          "visible": false
        },
        {
          "name": "Ord Mi",
          "visible": false
        },
        {
          "name": "Print run",
          "visible": false
        }
      ],
      "properties": {
        "abbreviations": "Catalog Ref:Catalog,Issue Date:Issued"
      }
    },
    {
      "scope": "CATALOG_LIST_CARD",
      "template": [
        {
          "name": "Catalog Ref",
          "alignment": "Center"
        },
        {
          "name": "Title"
        },
        {
          "name": "Images",
          "visible": false
        },
        {
          "name": "Country"
        },
        {
          "name": "Country Code",
          "visible": false
        },
        {
          "name": "Display Name",
          "visible": false
        },
        {
          "name": "Issue Year",
          "visible": false
        },
        {
          "name": "Category",
          "visible": false
        },
        {
          "name": "Issue Date",
          "alignment": "Center"
        },
        {
          "name": "Data Source Item ID",
          "visible": false
        },
        {
          "name": "Item UUID",
          "visible": false
        },
        {
          "name": "Data Source",
          "visible": false
        },
        {
          "name": "Data Source Code",
          "visible": false
        },
        {
          "name": "Publisher",
          "visible": false
        },
        {
          "name": "Face Value",
          "alignment": "Center",
          "weight": 0.7785294
        },
        {
          "name": "Face Value Num",
          "visible": false
        },
        {
          "name": "Denomination",
          "visible": false
        },
        {
          "name": "Variant",
          "weight": 0.7085295
        },
        {
          "name": "Major Variant",
          "visible": false
        },
        {
          "name": "Minor Variant",
          "visible": false
        },
        {
          "name": "Overprint",
          "visible": false
        },
        {
          "name": "Width",
          "visible": false
        },
        {
          "name": "Height",
          "visible": false
        },
        {
          "name": "Colors",
          "weight": 1.7132353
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
          "name": "Gum",
          "visible": false
        },
        {
          "name": "Printers",
          "visible": false
        },
        {
          "name": "Emission"
        },
        {
          "name": "Description",
          "wrap": true
        },
        {
          "name": "Accuracy",
          "visible": false
        },
        {
          "name": "Score",
          "visible": false
        },
        {
          "name": "Ord Sg",
          "visible": false
        },
        {
          "name": "Ord Yt",
          "visible": false
        },
        {
          "name": "Themes",
          "visible": false
        },
        {
          "name": "Ord Sn",
          "visible": false
        },
        {
          "name": "Ord Mi",
          "visible": false
        },
        {
          "name": "Print run",
          "visible": false
        }
      ],
      "properties": {
        "titleFieldCount": "2",
        "labelWidth": "88.601395",
        "columnWidth": "312.82343",
        "columnSpacing": "16.272728"
      }
    },
    {
      "scope": "CATALOG_LIST_GALLERY",
      "template": [],
      "properties": {
        "captionFieldId": "Catalog Ref",
        "captionFieldId2": "Issue Date",
        "itemSize": "158.91608"
      }
    },
    {
      "scope": "CATALOG_DETAILS",
      "template": [],
      "properties": {
        "layoutElements": "[{\"type\":\"section\",\"id\":\"cb193a5c-0d08-42bc-a665-ec2468b85f80\",\"name\":\"{catalog_ref} {title}\"},{\"type\":\"field\",\"id\":\"Country\",\"width\":\"small\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"image\",\"id\":\"image_gallery\",\"width\":\"large\"},{\"type\":\"field\",\"id\":\"Issue Date\",\"width\":\"small\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Issue Year\",\"width\":\"small\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Face Value\",\"width\":\"small\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Size\",\"width\":\"small\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Printers\",\"width\":\"small\",\"alignment\":\"start\",\"wrap\":false,\"reserveSpace\":true},{\"type\":\"field\",\"id\":\"Composition\",\"width\":\"small\",\"alignment\":\"start\",\"wrap\":false,\"reserveSpace\":true},{\"type\":\"field\",\"id\":\"Signatures\",\"width\":\"small\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Distribution\",\"width\":\"small\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Description\",\"width\":\"full\",\"alignment\":\"start\"},{\"type\":\"section\",\"id\":\"638d654c-dd0e-4458-a16c-ff851f67d096\",\"name\":\"Reference Information\"},{\"type\":\"field\",\"id\":\"Data Source\",\"width\":\"small\",\"alignment\":\"start\",\"wrap\":false},{\"type\":\"field\",\"id\":\"Data Source Item ID\",\"width\":\"small\",\"alignment\":\"start\",\"wrap\":false}]"
      }
    },
    {
      "scope": "CATALOG_EDIT",
      "template": [],
      "properties": {
        "layoutElements": "[{\"type\": \"section\", \"id\": \"1ccbe7ad-8e9a-4d1c-a06f-17432063ccb0\", \"name\": \"{catalog_ref} {title}\"}, {\"type\": \"field\", \"id\": \"country\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"title\", \"labelOverride\": null, \"width\": \"large\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"d59b08f6-07ee-464a-9b10-a8306b56ed70\", \"name\": \"Technical Details\"}, {\"type\": \"field\", \"id\": \"issued\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"issue_year\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"face_value\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Size\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Printers\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Composition\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Signatures\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Distribution\", \"labelOverride\": null, \"width\": \"medium\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"6891cf03-92c8-4a98-add6-35f7553cf5c5\", \"name\": \"Description\"}, {\"type\": \"field\", \"id\": \"Description\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"section\", \"id\": \"c6d7bac4-7901-4838-b7a7-1e4092a36830\", \"name\": \"Reference Information\"}, {\"type\": \"field\", \"id\": \"publisher\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"Themes\", \"labelOverride\": null, \"width\": \"full\", \"alignment\": \"start\", \"wrap\": true, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"data_source\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}, {\"type\": \"field\", \"id\": \"data_source_item_id\", \"labelOverride\": null, \"width\": \"small\", \"alignment\": \"left\", \"wrap\": false, \"reserveSpace\": false}]"
      }
    },
    {
      "scope": "INVENTORY_LIST_TABLE",
      "template": []
    },
    {
      "scope": "INVENTORY_LIST_CARD",
      "template": []
    },
    {
      "scope": "INVENTORY_LIST_GALLERY",
      "template": []
    },
    {
      "scope": "INVENTORY_DETAILS",
      "template": []
    },
    {
      "scope": "INVENTORY_EDIT",
      "template": []
    }
  ],
  "schemaDefinition": "\n[\n  {\n    \"name\": \"Country\",\n    \"label\": \"Country\",\n    \"core_mapping\": \"country\"\n  },\n  {\n    \"name\": \"Issue Date\",\n    \"label\": \"Issued\",\n    \"type\": \"text\",\n    \"core_mapping\": \"issued\"\n  },\n  {\n    \"name\": \"Issue Year\",\n    \"label\": \"Issue Year\",\n    \"type\": \"number\",\n    \"core_mapping\": \"issue_year\"\n  },\n  {\n    \"name\": \"Description\"\n  },\n  {\n    \"name\": \"Catalog Ref\",\n    \"label\": \"Catalog Ref\",\n    \"core_mapping\": \"catalog_code\"\n  },\n  {\n    \"name\": \"Publisher\",\n    \"label\": \"Publisher\",\n    \"core_mapping\": \"publisher\"\n  },\n  {\n    \"name\": \"Data Source Item ID\",\n    \"label\": \"Data Source Item ID\",\n    \"core_mapping\": \"data_source_item_id\"\n  },\n  {\n    \"name\": \"Title\",\n    \"label\": \"Title\",\n    \"core_mapping\": \"title\"\n  },\n  {\n    \"name\": \"Width\"\n  },\n  {\n    \"name\": \"Height\"\n  },\n  {\n    \"name\": \"Face Value\",\n    \"label\": \"Face Value\",\n    \"core_mapping\": \"face_value\"\n  },\n  {\n    \"name\": \"Denomination\",\n    \"label\": \"Denomination\",\n    \"core_mapping\": \"denomination\"\n  },\n  {\n    \"name\": \"Size\"\n  },\n  {\n    \"name\": \"Printers\"\n  },\n  {\n    \"name\": \"Composition\"\n  },\n  {\n    \"name\": \"Signatures\"\n  },\n  {\n    \"name\": \"Distribution\"\n  },\n  {\n    \"name\": \"Themes\",\n    \"type\": \"tags\"\n  },\n  {\n    \"name\": \"Images\",\n    \"label\": \"Images\",\n    \"type\": \"image\",\n    \"core_mapping\": \"image\"\n  },\n  {\n    \"name\": \"Category\",\n    \"label\": \"Category\",\n    \"core_mapping\": \"category\"\n  },\n  {\n    \"name\": \"Data Source\",\n    \"label\": \"Data Source\",\n    \"core_mapping\": \"data_source\"\n  },\n  {\n    \"name\": \"Data Source Code\",\n    \"core_mapping\": \"data_source_code\"\n  }\n]\n"
}"""

    val FACTORY_LAYOUT_BLUEPRINTS =
        mapOf(
            "coins" to COINS_LAYOUT_BLUEPRINTS,
            "stamps" to STAMPS_LAYOUT_BLUEPRINTS,
            "banknotes" to BANKNOTES_LAYOUT_BLUEPRINTS,
            "generic" to GENERIC_LAYOUTS,
        )
}
