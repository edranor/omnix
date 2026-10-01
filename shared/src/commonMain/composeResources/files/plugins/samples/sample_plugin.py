#!/usr/bin/env python3
"""
Omnix Python Plugin Sample

This script reads a ReferenceItemModel JSON (either a single object or an array of objects)
from standard input (stdin), processes them, and writes a PluginResponse JSON to standard output (stdout).
"""
import sys
import json
import datetime

def main():
    # 1. Read input JSON from stdin
    input_data = sys.stdin.read().strip()
    if not input_data:
        print(json.dumps({"success": False, "errorMessage": "No input provided"}), file=sys.stderr)
        sys.exit(1)

    try:
        parsed_data = json.loads(input_data)
        if isinstance(parsed_data, dict):
            items = [parsed_data]
        elif isinstance(parsed_data, list):
            items = parsed_data
        else:
            items = []
        
        bulk_updates = {}

        # 2. Process each item in the payload
        for item in items:
            item_id = item.get("id")
            if not item_id:
                continue
                
            title = item.get("title", "Unknown Item")
            country = item.get("countryName", "Unknown Country")
            
            # 3. Perform your custom logic here!
            now = datetime.datetime.now().strftime("%Y-%m-%d %H:%M:%S")

            # Construct the mutated properties to be updated
            # Return only the fields in `details` (or core mappings) you want to change.
            updates = {
                "PluginTest": f"Python Sample Plugin run at {now}"
            }
            
            bulk_updates[item_id] = updates

        # 4. Construct the output response
        response = {
            "success": True,
            "action": "UPDATE_ITEMS",
            "bulkUpdates": bulk_updates,
            "displayMessage": f"Successfully processed {len(bulk_updates)} item(s) using Python!"
        }
        
        # 5. Output the result to stdout
        print(json.dumps(response))
        sys.exit(0)
        
    except json.JSONDecodeError as e:
        print(json.dumps({"success": False, "errorMessage": f"Invalid JSON: {e}"}))
        sys.exit(1)
    except Exception as e:
        print(json.dumps({"success": False, "errorMessage": str(e)}))
        sys.exit(1)

if __name__ == "__main__":
    main()
