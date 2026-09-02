import json
import os
import uuid

BLUEPRINTS_DIR = os.path.expanduser("~/Documents/Omnix/Blueprints")
OUTPUT_FILE = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt"

if os.path.exists("../shared"):
    OUTPUT_FILE = "../" + OUTPUT_FILE

ORIGINAL_FIELDS = [
  {"name": "{catalog_ref} {title}", "type": "section", "scopes": {"detail": {"width": "full"}, "edit": {"visible": False, "width": "full"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "country", "label": "Country", "section": "{catalog_ref} {title}", "scopes": {"detail": {"width": "small", "alignment": "start"}, "edit": {"width": "small"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Source Info", "label": "Source", "type": "derived", "template": "{data_source} : {source_ref}", "section": "{catalog_ref} {title}", "scopes": {"detail": {"width": "small", "alignment": "start"}, "edit": {"visible": False, "width": "small"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "image_gallery", "label": "Gallery", "type": "image", "section": "{catalog_ref} {title}", "scopes": {"detail": {"width": "full", "alignment": "center"}, "edit": {"visible": False, "width": "full"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "issued", "label": "Issued", "type": "text", "section": "Technical Details", "scopes": {"detail": {"width": "small", "alignment": "start"}, "edit": {"width": "small"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "issue_year", "label": "Issue Year", "type": "number", "section": "Technical Details", "scopes": {"detail": {"width": "small", "alignment": "start"}, "edit": {"width": "small"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Description", "section": "Description", "scopes": {"detail": {"width": "full", "alignment": "start", "wrap": True}, "edit": {"width": "full", "multi_line": True}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Catalog Ref", "section": "Reference Information", "scopes": {"detail": {"width": "small", "alignment": "start"}, "edit": {"visible": False, "width": "small"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "publisher", "label": "Publisher", "section": "Reference Information", "scopes": {"detail": {"width": "small", "alignment": "start"}, "edit": {"width": "small"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Tags", "type": "tags", "section": "Reference Information", "scopes": {"detail": {"width": "full", "alignment": "start", "wrap": True}, "edit": {"width": "full"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Source", "section": "Reference Information", "scopes": {"detail": {"width": "small", "alignment": "start"}, "edit": {"width": "small"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "source_ref", "label": "Source ID", "section": "Reference Information", "scopes": {"detail": {"width": "small", "alignment": "start"}, "edit": {"width": "small"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "title", "label": "Title", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False, "width": "large", "alignment": "start"}, "edit": {"width": "large"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Width", "section": "Technical Details", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Height", "section": "Technical Details", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "face_value", "label": "Face Value", "section": "Technical Details", "scopes": {"detail": {"width": "small", "alignment": "start"}, "edit": {"width": "small"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "denomination", "label": "Denomination", "section": "Technical Details", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Colors", "section": "Technical Details", "scopes": {"detail": {"width": "medium", "alignment": "start"}, "edit": {"width": "medium"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Size", "section": "Technical Details", "scopes": {"detail": {"width": "medium", "alignment": "start"}, "edit": {"width": "medium"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Perforation", "section": "Technical Details", "scopes": {"detail": {"width": "medium", "alignment": "start"}, "edit": {"width": "medium"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Watermark", "section": "Technical Details", "scopes": {"detail": {"width": "medium", "alignment": "start"}, "edit": {"width": "medium"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Format", "section": "Technical Details", "scopes": {"detail": {"width": "medium", "alignment": "start"}, "edit": {"width": "medium"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Gum", "section": "Technical Details", "scopes": {"detail": {"width": "medium", "alignment": "start"}, "edit": {"width": "medium"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Printers", "section": "Technical Details", "scopes": {"detail": {"width": "medium", "alignment": "start"}, "edit": {"width": "medium"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Composition", "section": "Technical Details", "scopes": {"detail": {"width": "medium", "alignment": "start"}, "edit": {"width": "medium"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "EdgeVariety", "label": "Edge", "section": "Technical Details", "scopes": {"detail": {"width": "medium", "alignment": "start"}, "edit": {"width": "medium"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Orientation", "section": "Technical Details", "scopes": {"detail": {"width": "medium", "alignment": "start"}, "edit": {"width": "medium"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Shape", "section": "Technical Details", "scopes": {"detail": {"width": "medium", "alignment": "start"}, "edit": {"width": "medium"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Rim", "section": "Technical Details", "scopes": {"detail": {"width": "medium", "alignment": "start"}, "edit": {"width": "medium"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Weight", "section": "Technical Details", "scopes": {"detail": {"width": "medium", "alignment": "start"}, "edit": {"width": "medium"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Thickness", "section": "Technical Details", "scopes": {"detail": {"width": "medium", "alignment": "start"}, "edit": {"width": "medium"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Known mintage", "label": "Known Mintage", "section": "Technical Details", "scopes": {"detail": {"width": "medium", "alignment": "start"}, "edit": {"width": "medium"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Mints", "section": "Technical Details", "scopes": {"detail": {"width": "medium", "alignment": "start"}, "edit": {"width": "medium"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Inscriptions", "section": "Technical Details", "scopes": {"detail": {"width": "medium", "alignment": "start"}, "edit": {"width": "medium"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Signatures", "section": "Technical Details", "scopes": {"detail": {"width": "medium", "alignment": "start"}, "edit": {"width": "medium"}, "list": {"visible": False}, "inventory": {"visible": False}}},
  {"name": "Distribution", "section": "Technical Details", "scopes": {"detail": {"width": "medium", "alignment": "start"}, "edit": {"width": "medium"}, "list": {"visible": False}, "inventory": {"visible": False}}},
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
    for f in ORIGINAL_FIELDS:
        if f["name"] in allowed_fields or allowed_fields == "*":
            new_f = f.copy()
            new_f.pop("section", None)
            new_f.pop("scopes", None)
            new_f.pop("image_background", None)
            schema.append(new_f)
            
    existing = set([f["name"] for f in schema])
    if allowed_fields != "*":
        for fn in allowed_fields:
            if fn not in existing:
                schema.append({"name": fn})
    return json.dumps(schema, indent=2)

def build_layout_elements(allowed_fields, scope_type):
    fields_by_section = {}
    default_section = "General Information"
    section_names = []
    
    for f in ORIGINAL_FIELDS:
        if f["name"] in allowed_fields or allowed_fields == "*":
            type_val = f.get("type", "text")
            if type_val == "section":
                section_names.append(f["name"])
            
            scopes = f.get("scopes", {})
            scope_data = scopes.get(scope_type, {})
            visible = scope_data.get("visible", True)
            ignored = f.get("ignored", False)
            
            if type_val != "section" and type_val != "spacer" and visible and not ignored:
                sec = f.get("section")
                if not sec or not sec.strip():
                    sec = default_section
                
                if sec not in fields_by_section:
                    fields_by_section[sec] = []
                fields_by_section[sec].append(f)
                
    ordered_sections = []
    for sn in section_names:
        if sn.lower() != default_section.lower():
            ordered_sections.append(sn)
            
    if len(section_names) > 0 or default_section in fields_by_section:
        ordered_sections.append(default_section)
        
    for s in fields_by_section.keys():
        if s not in ordered_sections:
            ordered_sections.append(s)
            
    nodes = []
    for sec in ordered_sections:
        sec_fields = fields_by_section.get(sec, [])
        if not sec_fields:
            continue
            
        nodes.append({
            "type": "section",
            "id": str(uuid.uuid4()),
            "name": sec
        })
        
        for f in sec_fields:
            type_val = f.get("type", "text")
            scope_data = f.get("scopes", {}).get(scope_type, {})
            
            if type_val == "image":
                nodes.append({
                    "type": "image",
                    "id": f["name"],
                    "width": scope_data.get("width", "full"),
                    "alignment": scope_data.get("alignment", "center")
                })
            else:
                nodes.append({
                    "type": "field",
                    "id": f["name"],
                    "labelOverride": scope_data.get("label", None),
                    "width": scope_data.get("width", "medium"),
                    "alignment": scope_data.get("alignment", "start" if scope_type == "detail" else "left"),
                    "wrap": scope_data.get("wrap", False),
                    "reserveSpace": scope_data.get("show_if_empty", False)
                })
                
    return json.dumps(nodes)

CORE_FIELDS = [
    "{catalog_ref} {title}", "country", "image_gallery", "issued", "issue_year",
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

FIELD_LISTS = {
    "stamps": STAMP_FIELDS,
    "coins": COIN_FIELDS,
    "banknotes": BANKNOTE_FIELDS,
}

# Generate generic layouts to use as fallback for missing categories
generic_layouts_dict = {
  "layouts": [
    {
      "scope": "CATALOG_LIST_TABLE",
      "template": [
        {"fieldId": "fix_image", "weight": 0.5},
        {"fieldId": "fix_catalog", "weight": 1.0},
        {"fieldId": "fix_title", "weight": 2.0},
        {"fieldId": "fix_issued", "weight": 0.5},
      ]
    },
    {
      "scope": "CATALOG_LIST_CARD",
      "template": [
        {"fieldId": "fix_image", "weight": 1.0},
        {"fieldId": "fix_title", "weight": 1.0}
      ]
    },
    {
      "scope": "CATALOG_DETAILS",
      "template": [],
      "properties": {
          "layoutElements": build_layout_elements(CORE_FIELDS, "detail")
      }
    },
    {
      "scope": "CATALOG_EDIT",
      "template": [],
      "properties": {
          "layoutElements": build_layout_elements(CORE_FIELDS, "edit")
      }
    }
  ]
}

def generate_kotlin_file():
    layouts = {}
    if os.path.exists(BLUEPRINTS_DIR):
        for filename in os.listdir(BLUEPRINTS_DIR):
            if filename.endswith("_layouts.json"):
                cat_name = filename.replace("_layouts.json", "")
                with open(os.path.join(BLUEPRINTS_DIR, filename), "r") as fd:
                    content = fd.read().strip()
                    parsed = json.loads(content)
                    
                    if cat_name in ["stamps", "coins", "banknotes"]:
                        parsed.pop("formLayoutTemplate", None)
                        
                        for layout in parsed.get("layouts", []):
                            if layout.get("scope") == "CATALOG_DETAILS":
                                if "properties" not in layout:
                                    layout["properties"] = {}
                                layout["properties"]["layoutElements"] = build_layout_elements(FIELD_LISTS[cat_name], "detail")
                            elif layout.get("scope") == "CATALOG_EDIT":
                                if "properties" not in layout:
                                    layout["properties"] = {}
                                layout["properties"]["layoutElements"] = build_layout_elements(FIELD_LISTS[cat_name], "edit")

                    layouts[cat_name] = json.dumps(parsed, indent=2)

    kt_code = '@file:Suppress("ktlint:standard:max-line-length")\n\npackage org.edranor.omnix.feature.catalog.domain\n\nobject SysCategoryDefaults {\n'
    
    kt_code += '    val GENERIC_FORM_LAYOUT_TEMPLATE = """\n' + GENERIC_FORM_LAYOUT_TEMPLATE_STR + '\n"""\n\n'
    kt_code += '    val BASE_FORM_LAYOUT_TEMPLATE = """\n' + BASE_FORM_LAYOUT_TEMPLATE_STR + '\n"""\n\n'
    kt_code += '    val STAMP_FORM_LAYOUT_TEMPLATE = """\n' + STAMP_FORM_LAYOUT_TEMPLATE_STR + '\n"""\n\n'
    kt_code += '    val COIN_FORM_LAYOUT_TEMPLATE = """\n' + COIN_FORM_LAYOUT_TEMPLATE_STR + '\n"""\n\n'
    kt_code += '    val BANKNOTE_FORM_LAYOUT_TEMPLATE = """\n' + BANKNOTE_FORM_LAYOUT_TEMPLATE_STR + '\n"""\n\n'
    
    kt_code += '    val GENERIC_LAYOUTS = """\n' + json.dumps(generic_layouts_dict, indent=2) + '\n"""\n\n'

    kt_code += '    val FACTORY_LAYOUT_BLUEPRINTS = mapOf(\n'
    
    for cat_name, json_str in layouts.items():
        kt_code += '        "' + cat_name + '" to """' + json_str + '""",\n'
    
    kt_code += '    )\n}\n'

    with open(OUTPUT_FILE, "w") as fd:
        fd.write(kt_code)
    
    print("Successfully baked " + str(len(layouts)) + " layout(s) into " + OUTPUT_FILE)

if __name__ == "__main__":
    generate_kotlin_file()
