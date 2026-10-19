#!/usr/bin/env python3
import sys
import json
import re

def convert_pre_decimal_to_pence(face_value):
    if not face_value:
        return None, False

    face_value = face_value.strip().lower()
    
    # normalize fractions and typography
    normalized = face_value.replace('½', '.5').replace('¼', '.25').replace('¾', '.75')
    normalized = re.sub(r'[\'’‘´]', '/', normalized)
    
    if ' 1/2' in normalized:
        normalized = normalized.replace(' 1/2', '.5')
    elif normalized.startswith('1/2'):
        normalized = normalized.replace('1/2', '.5', 1)
    
    number_pattern = r'(?:\d*\.\d+|\d+)'
    
    m = re.match(rf'^£({number_pattern})$', normalized)
    if m: return float(m.group(1)) * 240.0, True

    m = re.match(rf'^({number_pattern})[dp]$', normalized)
    if m: return float(m.group(1)), False
        
    m = re.match(r'^(\d+)s$', normalized)
    if m: return float(m.group(1)) * 12.0, False
    
    m = re.match(r'^(\d+)/-$', normalized)
    if m: return float(m.group(1)) * 12.0, False

    m = re.match(rf'^(\d+)/({number_pattern})[sd]?$', normalized.replace(' ', ''))
    if m: return (float(m.group(1)) * 12.0) + float(m.group(2)), False
        
    m = re.match(rf'^(\d+)s({number_pattern})d?$', normalized.replace(' ', ''))
    if m: return (float(m.group(1)) * 12.0) + float(m.group(2)), False

    m = re.match(rf'^£(\d+)/(\d+)/({number_pattern})[sd]?$', normalized.replace(' ', ''))
    if m: return (float(m.group(1)) * 240.0) + (float(m.group(2)) * 12.0) + float(m.group(3)), True

    m = re.match(r'^£(\d+)/(\d+)(?:s|/-)?$', normalized.replace(' ', ''))
    if m: return (float(m.group(1)) * 240.0) + (float(m.group(2)) * 12.0), True

    return None, False

def main():
    input_data = sys.stdin.read()
    if not input_data:
        return

    try:
        parsed_data = json.loads(input_data)
        if isinstance(parsed_data, dict):
            items = [parsed_data]
        elif isinstance(parsed_data, list):
            items = parsed_data
        else:
            items = []
    except json.JSONDecodeError:
        print(json.dumps({"errorMessage": "Invalid JSON received from Omnix"}))
        return

    bulk_updates = {}
    converted_count = 0
    found_pre_decimal_items = False

    for item in items:
        item_id = item.get("id")
        face_value = item.get("faceValue") if item.get("faceValue") is not None else item.get("face_value")
        
        if not item_id or not face_value:
            continue
            
        calculated_pence, has_pound = convert_pre_decimal_to_pence(face_value)
        
        if calculated_pence is not None:
            found_pre_decimal_items = True
            updates = {
                "face_value_num": str(calculated_pence)
            }
            
            clean_value = re.sub(r'[\'’‘´]', '/', face_value)
            
            if has_pound:
                clean_value = clean_value.replace("£", "").strip()
                updates["face_value"] = clean_value
                updates["_override_currency_prefix"] = "£"
                
                if "/" in clean_value and not clean_value.endswith("/-"):
                    updates["_override_currency_suffix"] = "s"
                else:
                    updates["_override_currency_suffix"] = ""
            else:
                if clean_value.endswith("s") and ("/" in clean_value or " " in clean_value):
                    clean_value = clean_value[:-1]
                elif clean_value.lower().endswith("p") and "/" not in clean_value:
                    clean_value = clean_value[:-1]
                elif re.match(r'^\d+s$', clean_value, re.IGNORECASE):
                    clean_value = re.sub(r'[sS]$', '/-', clean_value)
                    
                updates["_override_currency_prefix"] = ""
                if clean_value.endswith("d") or clean_value.endswith("/-") or "/" in clean_value:
                    updates["face_value"] = clean_value
                    updates["_override_currency_suffix"] = ""
                else:
                    updates["face_value"] = clean_value
                    updates["_override_currency_suffix"] = "d"

            # Check if this item is already up to date
            current_face_value = item.get("faceValue") if item.get("faceValue") is not None else item.get("face_value")
            current_face_value_num = item.get("faceValueNum") if item.get("faceValueNum") is not None else item.get("face_value_num")
            details = item.get("details") or {}
            if not isinstance(details, dict):
                details = {}

            current_prefix = details.get("_override_currency_prefix", "")
            current_suffix = details.get("_override_currency_suffix", "")

            already_converted = True
            if updates.get("face_value") != current_face_value:
                already_converted = False
            try:
                if current_face_value_num is None or abs(float(current_face_value_num) - calculated_pence) > 1e-4:
                    already_converted = False
            except (ValueError, TypeError):
                already_converted = False
            if updates.get("_override_currency_prefix", "") != current_prefix:
                already_converted = False
            if updates.get("_override_currency_suffix", "") != current_suffix:
                already_converted = False

            if not already_converted:
                bulk_updates[item_id] = updates
                converted_count += 1

    if converted_count > 0:
        display_msg = f"Successfully converted and formatted {converted_count} pre-decimal items!"
    elif found_pre_decimal_items:
        display_msg = "All pre-decimal items are already up to date."
    else:
        display_msg = "No pre-decimal items found to convert."

    response = {
        "success": True,
        "action": "UPDATE_ITEMS",
        "bulkUpdates": bulk_updates,
        "displayMessage": display_msg
    }
    
    print(json.dumps(response))

if __name__ == "__main__":
    main()
