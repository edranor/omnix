#!/usr/bin/env python3
import json
import sys
import os

def log_error(msg):
    print(f"❌ {msg}", file=sys.stderr)

def log_warn(msg):
    print(f"⚠️ {msg}")

def validate_omnix_json(file_path):
    if not os.path.exists(file_path):
        log_error(f"File not found: {file_path}")
        return False

    try:
        with open(file_path, 'r', encoding='utf-8') as f:
            data = json.load(f)
    except json.JSONDecodeError as e:
        log_error(f"Error parsing JSON: {e}")
        return False
    except Exception as e:
        log_error(f"Error reading file: {e}")
        return False

    is_valid = True

    if data.get("source") != "Omnix":
        log_error("Root property 'source' must be exactly 'Omnix'")
        is_valid = False
    
    if not data.get("version"):
        log_warn("Root property 'version' is missing. Recommended: '1.0'")
    
    if not data.get("categoryName"):
        log_warn("Root property 'categoryName' is missing.")
    
    items = data.get("items")
    if not isinstance(items, list):
        log_error("Root property 'items' must be an array")
        return False

    print(f"✅ File parsed successfully. Checking {len(items)} items...")

    item_errors = 0
    for index, export_item in enumerate(items):
        if not isinstance(export_item, dict) or "item" not in export_item or export_item["item"] is None:
            log_error(f"Item at index {index} is missing the core 'item' property (ReferenceItemModel)")
            item_errors += 1
            continue
        
        item = export_item["item"]

        # Required ReferenceItemModel fields
        if not item.get("id"):
            log_error(f"Item [{index}] is missing 'id' (uuid)")
        if not item.get("title"):
            log_error(f"Item [{index}] is missing 'title'")
        if not item.get("categoryId"):
            log_error(f"Item [{index}] is missing 'categoryId'")
        
        # Denomination warnings/checks
        denomination = export_item.get("denomination")
        if denomination:
            if not denomination.get("id"):
                log_error(f"Item [{index}] denomination is missing 'id'")
            if not denomination.get("countryId"):
                log_error(f"Item [{index}] denomination is missing 'countryId'")
            
            # Check if denominationId in the item matches
            item_denom_id = item.get("denominationId")
            if item_denom_id != denomination.get("id"):
                log_warn(f"Item [{index}] 'item.denominationId' ({item_denom_id}) does not match 'denomination.id' ({denomination.get('id')}). Omnix will use the generated ID upon import, but it is recommended they match.")
        
        # Country checks
        country = export_item.get("country")
        if country and not country.get("name"):
            log_error(f"Item [{index}] country is missing 'name'")

    if item_errors > 0 or not is_valid:
        print(f"\n❌ Validation FAILED with {item_errors} item errors.")
        return False
    else:
        print("\n✅ Validation PASSED! The JSON is ready for Omnix import.")
        return True

if __name__ == "__main__":
    if len(sys.argv) < 2:
        print("Usage: python3 omnix_json_validator.py <path_to_json_file>")
        sys.exit(1)
    
    file_path = sys.argv[1]
    success = validate_omnix_json(file_path)
    sys.exit(0 if success else 1)
