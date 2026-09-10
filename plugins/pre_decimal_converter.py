#!/usr/bin/env python3
import sys
import json
import re

def convert_pre_decimal_to_pence(face_value):
    if not face_value:
        return None
        
    face_value = face_value.strip()
    
    # Optional pound symbol £, followed by shillings, and pence
    # e.g., £2/10, 2'6, 1/-, 2/-
    match = re.match(r'^(£?)(\d+)[\'/](-|\d+)s?$', face_value)
    
    if match:
        has_pound = match.group(1) == '£'
        shillings = float(match.group(2))
        pence_str = match.group(3)
        
        if pence_str == '-':
            pence = 0.0
        else:
            pence = float(pence_str)
            
        total_pence = (shillings * 12.0) + pence
        if has_pound:
             # Wait, if it has pounds, £2/10 usually means £2, 10 shillings (0 pence).
             # Let's adjust math if it's £2/10
             # For £2/10: shillings=2, pence_str=10? No, that's Pounds and Shillings.
             # If someone types £2/10, it's 2 Pounds (480d) and 10 shillings (120d) = 600d
             total_pence = (shillings * 240.0) + (pence * 12.0)
             
        return total_pence, has_pound
        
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

    for item in items:
        item_id = item.get("id")
        face_value = item.get("faceValue")
        
        if not item_id or not face_value:
            continue
            
        calculated_pence, has_pound = convert_pre_decimal_to_pence(face_value)
        
        if calculated_pence is not None:
            updates = {
                "face_value_num": str(calculated_pence)
            }
            
            # Apply our prefix and suffix overrides!
            # If it's something like £2/10, we'll strip the £ from the string, 
            # save it as prefix, and set suffix to 's'.
            if has_pound:
                clean_value = face_value.replace("£", "").replace("s", "")
                updates["face_value"] = clean_value
                updates["_override_currency_prefix"] = "£"
                updates["_override_currency_suffix"] = "s"
            else:
                # Standard shillings/pence (e.g. 2'6 or 2/6)
                # Convert ' to / for a cleaner standardized look
                clean_value = face_value.replace("'", "/")
                updates["face_value"] = clean_value
                
                # As requested, suppress the prefix but set the suffix to 'd' (e.g. 2/6d)
                updates["_override_currency_prefix"] = ""
                updates["_override_currency_suffix"] = "d"

            bulk_updates[item_id] = updates
            converted_count += 1

    response = {
        "success": True,
        "action": "UPDATE_ITEMS",
        "bulkUpdates": bulk_updates,
        "displayMessage": f"Successfully converted and formatted {converted_count} pre-decimal items!"
    }
    
    print(json.dumps(response))

if __name__ == "__main__":
    main()
