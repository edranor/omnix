import json
import os

BLUEPRINTS_DIR = os.path.expanduser("~/Documents/Omnix/Blueprints")
OUTPUT_FILE = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt"

# Extracted from original BASE_FORM_LAYOUT_TEMPLATE, updated to use "scopes" instead of "visibility"
ORIGINAL_FIELDS = [
  {"name": "{catalog_ref} {title}", "type": "section", "scopes": {"detail": {"width": "full"}, "edit": {"visible": False, "width": "full"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "country", "label": "Country", "section": "{catalog_ref} {title}", "scopes": {"detail": {"width": "small", "alignment": "start"}, "edit": {"width": "small"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Source Info", "type": "derived", "template": "{Data Source}:{Source ref}", "read_only": True, "section": "{catalog_ref} {title}", "scopes": {"detail": {"width": "small", "alignment": "start"}, "edit": {"width": "small"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "image_gallery", "label": "Images", "type": "image", "section": "{catalog_ref} {title}", "scopes": {"detail": {"width": "small"}, "edit": {"visible": False, "width": "small"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "issued", "label": "Issue Date", "section": "{catalog_ref} {title}", "scopes": {"detail": {"width": "small", "alignment": "start"}, "edit": {"width": "small"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "issue_year", "section": "{catalog_ref} {title}", "scopes": {"detail": {"width": "x-small", "alignment": "start"}, "edit": {"width": "x-small"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "face_value", "label": "Face Value", "section": "{catalog_ref} {title}", "scopes": {"detail": {"width": "x-small", "alignment": "start"}, "edit": {"width": "x-small"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Description", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False, "width": "large", "alignment": "start", "show_if_empty": True, "wrap": True}, "edit": {"width": "large", "multi_line": True}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Catalog Ref", "read_only": True, "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False, "width": "small"}, "edit": {"visible": False, "width": "small"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "publisher", "label": "Publisher", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False, "width": "small"}, "edit": {"width": "small"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Tags", "type": "tags", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False, "width": "full"}, "edit": {"visible": False, "width": "full"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Source", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "source_ref", "label": "Source Ref", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Printers", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "title", "label": "Title", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "denomination", "label": "Denomination", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Width", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Height", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Format", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Emission", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "minor_variant", "label": "Minor Variant", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "overprint", "label": "Overprint", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Accuracy", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Score", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Ord Sg", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Ord Yt", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Themes", "type": "tags", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Ord Sn", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "ColnectVariantGroupId", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Ord Mi", "read_only": True, "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "image", "label": "Image", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "major_variant", "label": "Major Variant", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "category", "label": "Category", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "data_source", "label": "Data Source", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "variant", "label": "Variant", "import_aliases": ["Variant"], "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "ColnectMajorVariantGroupId", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Print run", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Data Source Code", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}}
]

def build_schema(allowed_fields):
    schema = []
    # Add fields from original list if they match
    for f in ORIGINAL_FIELDS:
        if f["name"] in allowed_fields or allowed_fields == "*":
            schema.append(f)
    # Add fields that were not in original list
    existing = set([f["name"] for f in schema])
    if allowed_fields != "*":
        for fn in allowed_fields:
            if fn not in existing:
                schema.append({
                    "name": fn,
                    "section": "{catalog_ref} {title}",
                    "scopes": {
                        "detail": {"visible": False},
                        "edit": {"visible": False},
                        "list": {"visible": False},
                        "inventory": {"visible": False}
                    }
                })
    return json.dumps(schema, indent=2)

CORE_FIELDS = [
    "{catalog_ref} {title}", "country", "Source Info", "image_gallery", "issued", "issue_year",
    "Description", "Catalog Ref", "publisher", "Tags", "Source", "source_ref", "title",
    "Width", "Height", "image", "data_source", "Data Source Code"
]

STAMP_FIELDS = CORE_FIELDS + ["face_value", "denomination", "variant", "overprint", "major_variant", "minor_variant", "category", "Colors", "Size", "Perforation", "Watermark", "Format", "Emission", "Gum", "Themes", "Printers", "Print run", "Accuracy", "Score", "Ord Sg", "Ord Yt", "Ord Sn", "Ord Mi"]
COIN_FIELDS = CORE_FIELDS + ["face_value", "denomination", "variant", "overprint", "major_variant", "minor_variant", "category", "Composition", "EdgeVariety", "Orientation", "Shape", "Rim", "Weight", "Thickness", "Themes", "Known mintage", "Mints", "Inscriptions"]
BANKNOTE_FIELDS = CORE_FIELDS + ["face_value", "denomination", "variant", "overprint", "major_variant", "minor_variant", "category", "Composition", "Size", "Themes", "Printers", "Signatures", "Distribution"]

GENERIC_FORM_LAYOUT_TEMPLATE_STR = build_schema(CORE_FIELDS)
BASE_FORM_LAYOUT_TEMPLATE_STR = build_schema(CORE_FIELDS)
STAMP_FORM_LAYOUT_TEMPLATE_STR = build_schema(STAMP_FIELDS)
COIN_FORM_LAYOUT_TEMPLATE_STR = build_schema(COIN_FIELDS)
BANKNOTE_FORM_LAYOUT_TEMPLATE_STR = build_schema(BANKNOTE_FIELDS)

def generate_kotlin_file():
    layouts = {}
    if os.path.exists(BLUEPRINTS_DIR):
        for filename in os.listdir(BLUEPRINTS_DIR):
            if filename.endswith("_layouts.json"):
                cat_name = filename.replace("_layouts.json", "")
                with open(os.path.join(BLUEPRINTS_DIR, filename), "r") as fd:
                    content = fd.read().strip()
                    parsed = json.loads(content)
                    if cat_name == "stamps":
                        parsed.pop("formLayoutTemplate", None)
                    elif cat_name == "coins":
                        parsed.pop("formLayoutTemplate", None)
                    elif cat_name == "banknotes":
                        parsed.pop("formLayoutTemplate", None)

                    layouts[cat_name] = json.dumps(parsed, indent=2)

    kt_code = '@file:Suppress("ktlint:standard:max-line-length")\n\npackage org.edranor.omnix.feature.catalog.domain\n\nobject SysCategoryDefaults {\n'
    
    kt_code += '    val GENERIC_FORM_LAYOUT_TEMPLATE = """\n' + GENERIC_FORM_LAYOUT_TEMPLATE_STR + '\n"""\n\n'
    kt_code += '    val BASE_FORM_LAYOUT_TEMPLATE = """\n' + BASE_FORM_LAYOUT_TEMPLATE_STR + '\n"""\n\n'
    kt_code += '    val STAMP_FORM_LAYOUT_TEMPLATE = """\n' + STAMP_FORM_LAYOUT_TEMPLATE_STR + '\n"""\n\n'
    kt_code += '    val COIN_FORM_LAYOUT_TEMPLATE = """\n' + COIN_FORM_LAYOUT_TEMPLATE_STR + '\n"""\n\n'
    kt_code += '    val BANKNOTE_FORM_LAYOUT_TEMPLATE = """\n' + BANKNOTE_FORM_LAYOUT_TEMPLATE_STR + '\n"""\n\n'

    kt_code += '    val FACTORY_LAYOUT_BLUEPRINTS = mapOf(\n'
    
    for cat_name, json_str in layouts.items():
        kt_code += '        "' + cat_name + '" to """' + json_str + '""",\n'
    
    kt_code += '    )\n}\n'

    with open(OUTPUT_FILE, "w") as fd:
        fd.write(kt_code)
    
    print("Successfully baked " + str(len(layouts)) + " layout(s) into " + OUTPUT_FILE)

if __name__ == "__main__":
    generate_kotlin_file()
