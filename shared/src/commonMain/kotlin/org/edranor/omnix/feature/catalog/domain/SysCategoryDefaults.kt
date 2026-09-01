@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.catalog.domain

object SysCategoryDefaults {
    val GENERIC_FORM_LAYOUT_TEMPLATE = """
[
  {
    "name": "{catalog_ref} {title}",
    "type": "section",
    "scopes": {
      "detail": {
        "width": "full"
      },
      "edit": {
        "visible": false,
        "width": "full"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "country",
    "label": "Country",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "small",
        "alignment": "start"
      },
      "edit": {
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Source Info",
    "type": "derived",
    "template": "{Data Source}:{Source ref}",
    "read_only": true,
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "small",
        "alignment": "start"
      },
      "edit": {
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "image_gallery",
    "label": "Images",
    "type": "image",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "small"
      },
      "edit": {
        "visible": false,
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "issued",
    "label": "Issue Date",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "small",
        "alignment": "start"
      },
      "edit": {
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "issue_year",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "x-small",
        "alignment": "start"
      },
      "edit": {
        "width": "x-small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Description",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false,
        "width": "large",
        "alignment": "start",
        "show_if_empty": true,
        "wrap": true
      },
      "edit": {
        "width": "large",
        "multi_line": true
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Catalog Ref",
    "read_only": true,
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false,
        "width": "small"
      },
      "edit": {
        "visible": false,
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "publisher",
    "label": "Publisher",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false,
        "width": "small"
      },
      "edit": {
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Tags",
    "type": "tags",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false,
        "width": "full"
      },
      "edit": {
        "visible": false,
        "width": "full"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Source",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "source_ref",
    "label": "Source Ref",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "title",
    "label": "Title",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Width",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Height",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "image",
    "label": "Image",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "data_source",
    "label": "Data Source",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Data Source Code",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  }
]
"""

    val BASE_FORM_LAYOUT_TEMPLATE = """
[
  {
    "name": "{catalog_ref} {title}",
    "type": "section",
    "scopes": {
      "detail": {
        "width": "full"
      },
      "edit": {
        "visible": false,
        "width": "full"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "country",
    "label": "Country",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "small",
        "alignment": "start"
      },
      "edit": {
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Source Info",
    "type": "derived",
    "template": "{Data Source}:{Source ref}",
    "read_only": true,
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "small",
        "alignment": "start"
      },
      "edit": {
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "image_gallery",
    "label": "Images",
    "type": "image",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "small"
      },
      "edit": {
        "visible": false,
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "issued",
    "label": "Issue Date",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "small",
        "alignment": "start"
      },
      "edit": {
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "issue_year",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "x-small",
        "alignment": "start"
      },
      "edit": {
        "width": "x-small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Description",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false,
        "width": "large",
        "alignment": "start",
        "show_if_empty": true,
        "wrap": true
      },
      "edit": {
        "width": "large",
        "multi_line": true
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Catalog Ref",
    "read_only": true,
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false,
        "width": "small"
      },
      "edit": {
        "visible": false,
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "publisher",
    "label": "Publisher",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false,
        "width": "small"
      },
      "edit": {
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Tags",
    "type": "tags",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false,
        "width": "full"
      },
      "edit": {
        "visible": false,
        "width": "full"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Source",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "source_ref",
    "label": "Source Ref",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "title",
    "label": "Title",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Width",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Height",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "image",
    "label": "Image",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "data_source",
    "label": "Data Source",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Data Source Code",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  }
]
"""

    val STAMP_FORM_LAYOUT_TEMPLATE = """
[
  {
    "name": "{catalog_ref} {title}",
    "type": "section",
    "scopes": {
      "detail": {
        "width": "full"
      },
      "edit": {
        "visible": false,
        "width": "full"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "country",
    "label": "Country",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "small",
        "alignment": "start"
      },
      "edit": {
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Source Info",
    "type": "derived",
    "template": "{Data Source}:{Source ref}",
    "read_only": true,
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "small",
        "alignment": "start"
      },
      "edit": {
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "image_gallery",
    "label": "Images",
    "type": "image",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "small"
      },
      "edit": {
        "visible": false,
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "issued",
    "label": "Issue Date",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "small",
        "alignment": "start"
      },
      "edit": {
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "issue_year",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "x-small",
        "alignment": "start"
      },
      "edit": {
        "width": "x-small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "face_value",
    "label": "Face Value",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "x-small",
        "alignment": "start"
      },
      "edit": {
        "width": "x-small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Description",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false,
        "width": "large",
        "alignment": "start",
        "show_if_empty": true,
        "wrap": true
      },
      "edit": {
        "width": "large",
        "multi_line": true
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Catalog Ref",
    "read_only": true,
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false,
        "width": "small"
      },
      "edit": {
        "visible": false,
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "publisher",
    "label": "Publisher",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false,
        "width": "small"
      },
      "edit": {
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Tags",
    "type": "tags",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false,
        "width": "full"
      },
      "edit": {
        "visible": false,
        "width": "full"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Source",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "source_ref",
    "label": "Source Ref",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Printers",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "title",
    "label": "Title",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "denomination",
    "label": "Denomination",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Width",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Height",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Format",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Emission",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "minor_variant",
    "label": "Minor Variant",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "overprint",
    "label": "Overprint",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Accuracy",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Score",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Ord Sg",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Ord Yt",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Themes",
    "type": "tags",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Ord Sn",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Ord Mi",
    "read_only": true,
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "image",
    "label": "Image",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "major_variant",
    "label": "Major Variant",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "category",
    "label": "Category",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "data_source",
    "label": "Data Source",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "variant",
    "label": "Variant",
    "import_aliases": [
      "Variant"
    ],
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Print run",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Data Source Code",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Colors",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Size",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Perforation",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Watermark",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Gum",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  }
]
"""

    val COIN_FORM_LAYOUT_TEMPLATE = """
[
  {
    "name": "{catalog_ref} {title}",
    "type": "section",
    "scopes": {
      "detail": {
        "width": "full"
      },
      "edit": {
        "visible": false,
        "width": "full"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "country",
    "label": "Country",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "small",
        "alignment": "start"
      },
      "edit": {
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Source Info",
    "type": "derived",
    "template": "{Data Source}:{Source ref}",
    "read_only": true,
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "small",
        "alignment": "start"
      },
      "edit": {
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "image_gallery",
    "label": "Images",
    "type": "image",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "small"
      },
      "edit": {
        "visible": false,
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "issued",
    "label": "Issue Date",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "small",
        "alignment": "start"
      },
      "edit": {
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "issue_year",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "x-small",
        "alignment": "start"
      },
      "edit": {
        "width": "x-small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "face_value",
    "label": "Face Value",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "x-small",
        "alignment": "start"
      },
      "edit": {
        "width": "x-small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Description",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false,
        "width": "large",
        "alignment": "start",
        "show_if_empty": true,
        "wrap": true
      },
      "edit": {
        "width": "large",
        "multi_line": true
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Catalog Ref",
    "read_only": true,
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false,
        "width": "small"
      },
      "edit": {
        "visible": false,
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "publisher",
    "label": "Publisher",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false,
        "width": "small"
      },
      "edit": {
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Tags",
    "type": "tags",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false,
        "width": "full"
      },
      "edit": {
        "visible": false,
        "width": "full"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Source",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "source_ref",
    "label": "Source Ref",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "title",
    "label": "Title",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "denomination",
    "label": "Denomination",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Width",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Height",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "minor_variant",
    "label": "Minor Variant",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "overprint",
    "label": "Overprint",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Themes",
    "type": "tags",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "image",
    "label": "Image",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "major_variant",
    "label": "Major Variant",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "category",
    "label": "Category",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "data_source",
    "label": "Data Source",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "variant",
    "label": "Variant",
    "import_aliases": [
      "Variant"
    ],
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Data Source Code",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Composition",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "EdgeVariety",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Orientation",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Shape",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Rim",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Weight",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Thickness",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Known mintage",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Mints",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Inscriptions",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  }
]
"""

    val BANKNOTE_FORM_LAYOUT_TEMPLATE = """
[
  {
    "name": "{catalog_ref} {title}",
    "type": "section",
    "scopes": {
      "detail": {
        "width": "full"
      },
      "edit": {
        "visible": false,
        "width": "full"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "country",
    "label": "Country",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "small",
        "alignment": "start"
      },
      "edit": {
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Source Info",
    "type": "derived",
    "template": "{Data Source}:{Source ref}",
    "read_only": true,
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "small",
        "alignment": "start"
      },
      "edit": {
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "image_gallery",
    "label": "Images",
    "type": "image",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "small"
      },
      "edit": {
        "visible": false,
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "issued",
    "label": "Issue Date",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "small",
        "alignment": "start"
      },
      "edit": {
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "issue_year",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "x-small",
        "alignment": "start"
      },
      "edit": {
        "width": "x-small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "face_value",
    "label": "Face Value",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "width": "x-small",
        "alignment": "start"
      },
      "edit": {
        "width": "x-small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Description",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false,
        "width": "large",
        "alignment": "start",
        "show_if_empty": true,
        "wrap": true
      },
      "edit": {
        "width": "large",
        "multi_line": true
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Catalog Ref",
    "read_only": true,
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false,
        "width": "small"
      },
      "edit": {
        "visible": false,
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "publisher",
    "label": "Publisher",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false,
        "width": "small"
      },
      "edit": {
        "width": "small"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Tags",
    "type": "tags",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false,
        "width": "full"
      },
      "edit": {
        "visible": false,
        "width": "full"
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Source",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "source_ref",
    "label": "Source Ref",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Printers",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "title",
    "label": "Title",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "denomination",
    "label": "Denomination",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Width",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Height",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "minor_variant",
    "label": "Minor Variant",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "overprint",
    "label": "Overprint",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Themes",
    "type": "tags",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "image",
    "label": "Image",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "major_variant",
    "label": "Major Variant",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "category",
    "label": "Category",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "data_source",
    "label": "Data Source",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "variant",
    "label": "Variant",
    "import_aliases": [
      "Variant"
    ],
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Data Source Code",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Composition",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Size",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Signatures",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  },
  {
    "name": "Distribution",
    "section": "{catalog_ref} {title}",
    "scopes": {
      "detail": {
        "visible": false
      },
      "edit": {
        "visible": false
      },
      "list": {
        "visible": false
      },
      "inventory": {
        "visible": false
      }
    }
  }
]
"""

    val FACTORY_LAYOUT_BLUEPRINTS =
        mapOf(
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
      "template": []
    },
    {
      "scope": "CATALOG_EDIT",
      "template": []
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
      "template": []
    },
    {
      "scope": "CATALOG_EDIT",
      "template": []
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
      "template": []
    },
    {
      "scope": "CATALOG_EDIT",
      "template": []
    }
  ]
}""",
        )
}
