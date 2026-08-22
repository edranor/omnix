#!/usr/bin/env python3
"""
Omnix Python Plugin Sample

This script reads a ReferenceItemModel JSON from standard input (stdin),
processes it, and writes a PluginResponse JSON to standard output (stdout).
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
        item = json.loads(input_data)
        
        # 2. Extract needed fields
        title = item.get("title", "Unknown Item")
        country = item.get("countryName", "Unknown Country")
        
        # 3. Perform your custom logic here!
        now = datetime.datetime.now().strftime("%Y-%m-%d %H:%M:%S")
        message = f"Successfully processed '{title}' from {country} using Python!"

        # 4. Construct the output response
        response = {
            "success": True,
            "action": "UPDATE_ITEM",
            "updates": {
                "PluginTest": f"Python Sample Plugin run at {now}"
            },
            "displayMessage": message,
            "errorMessage": None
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
