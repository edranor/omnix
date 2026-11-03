#!/usr/bin/env python3
"""
Omnix Desktop Plugin: Coin Data Sanitizer
=========================================
Executes numismatic sanitization and standardization rules on selected items
directly within Omnix Desktop via the standard Omnix Tool JSON IPC protocol.
"""

import json
import sys
from pathlib import Path

# Add current directory and tools directory to Python module path
plugin_dir = Path(__file__).parent.resolve()
sys.path.insert(0, str(plugin_dir))

tools_dir = plugin_dir.parent.parent.parent.parent.parent.parent / "tools"
if tools_dir.exists():
    sys.path.insert(0, str(tools_dir))

try:
    from coin_sanitizer import CoinSanitizer
except ImportError as e:
    sys.stderr.write(f"Error importing CoinSanitizer: {e}\n")
    print(json.dumps({"success": False, "errorMessage": f"Failed to import coin_sanitizer module: {e}"}))
    sys.exit(0)


def main():
    try:
        input_data = sys.stdin.read().strip()
        if not input_data:
            print(json.dumps({"success": False, "errorMessage": "Plugin received empty input from stdin."}))
            return

        try:
            parsed = json.loads(input_data)
        except json.JSONDecodeError as e:
            print(json.dumps({"success": False, "errorMessage": f"Invalid JSON received from Omnix: {e}"}))
            return

        if isinstance(parsed, dict) and "item" in parsed and isinstance(parsed["item"], dict):
            items = [parsed["item"]]
            is_list = False
        elif isinstance(parsed, dict) and "items" in parsed and isinstance(parsed["items"], list):
            items = parsed["items"]
            is_list = True
        elif isinstance(parsed, list):
            items = parsed
            is_list = True
        else:
            items = [parsed]
            is_list = False

        bulk_updates = {}
        single_updates = {}
        modified_count = 0
        all_change_messages = []

        for item in items:
            item_id = item.get("id") or item.get("drupal_nid") or item.get("sku")
            cleaned, changes = CoinSanitizer.sanitize_item(item)
            if changes:
                modified_count += 1
                item_updates = {}

                # Title: if cleaned to None (redundant), send "" so ToolUpdateHelper clears it to null
                clean_title = cleaned.get("title")
                orig_title = item.get("title")
                if clean_title != orig_title:
                    item_updates["title"] = clean_title if clean_title is not None else ""

                # Denomination
                clean_denom = cleaned.get("denominationName") or cleaned.get("denomination")
                orig_denom = item.get("denominationName") or item.get("denomination")
                if clean_denom and clean_denom != orig_denom:
                    item_updates["denomination_name"] = str(clean_denom)

                # Face Value
                clean_fv = cleaned.get("faceValue") or cleaned.get("face_value")
                orig_fv = item.get("faceValue") or item.get("face_value")
                if clean_fv and clean_fv != orig_fv:
                    item_updates["face_value"] = str(clean_fv)

                # Face Value Num
                clean_fv_num = cleaned.get("faceValueNum") or cleaned.get("face_value_num")
                orig_fv_num = item.get("faceValueNum") or item.get("face_value_num")
                if clean_fv_num is not None and clean_fv_num != orig_fv_num:
                    item_updates["face_value_num"] = str(clean_fv_num)

                # Country
                clean_country = cleaned.get("countryName") or cleaned.get("country")
                orig_country = item.get("countryName") or item.get("country")
                if clean_country and clean_country != orig_country:
                    item_updates["country_name"] = str(clean_country)

                # Year
                clean_year = cleaned.get("issueYear") or cleaned.get("year")
                orig_year = item.get("issueYear") or item.get("year")
                if clean_year is not None and clean_year != orig_year:
                    item_updates["issue_year"] = str(clean_year)
                    item_updates["issue_date"] = str(clean_year)

                if item_id:
                    bulk_updates[str(item_id)] = item_updates
                single_updates = item_updates
                all_change_messages.extend(changes)

        if modified_count > 0:
            msg = f"Successfully sanitized {modified_count} coin(s)."
        else:
            msg = "All selected coin data is already sanitized."

        action = "UPDATE_ITEMS" if is_list else "UPDATE_ITEM"
        response = {
            "success": True,
            "action": action,
            "updates": single_updates,
            "bulkUpdates": bulk_updates,
            "displayMessage": msg,
        }
        print(json.dumps(response))

    except Exception as e:
        print(json.dumps({"success": False, "errorMessage": f"Error running coin sanitizer plugin: {e}"}))


if __name__ == "__main__":
    main()
