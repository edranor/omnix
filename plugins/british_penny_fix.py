#!/usr/bin/env python3
import sys
import json

def main():
    try:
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
            print(json.dumps({"success": False, "errorMessage": "Invalid JSON received"}))
            return

        bulk_updates = {}
        converted_count = 0

        for item in items:
            item_id = item.get("id")
            if not item_id:
                continue

            issue_year = item.get("issueYear")
            denom_name = item.get("denominationName")
            country = item.get("countryName") or ""
            country_short = item.get("countryShortName") or ""
            title = item.get("title") or ""
            catalog_code = item.get("catalogCode") or ""
            all_catalogs = item.get("allCatalogs") or []

            is_uk = ("Great Britain" in country or "United Kingdom" in country or "UK" in country or 
                     country_short in ["GB", "GBR", "UK"])

            is_penny = False
            if denom_name:
                dl = denom_name.lower()
                if "penny" in dl or "pence" in dl or dl in ["d", "p"]:
                    is_penny = True
            
            title_lower = title.lower()
            if "penny" in title_lower or "pence" in title_lower:
                is_penny = True

            year_val = None
            if issue_year is not None:
                try:
                    year_val = int(issue_year)
                except (ValueError, TypeError):
                    year_val = None

            # Collect catalog codes safely (allCatalogs is a list of CatalogReference objects)
            cat_codes = [catalog_code.lower()]
            if isinstance(all_catalogs, list):
                for cat in all_catalogs:
                    if isinstance(cat, dict):
                        val = cat.get("value") or cat.get("code") or ""
                        if val:
                            cat_codes.append(str(val).lower())
                    elif isinstance(cat, str):
                        cat_codes.append(cat.lower())
            elif isinstance(all_catalogs, dict):
                for val in all_catalogs.values():
                    if val:
                        cat_codes.append(str(val).lower())

            # Detect transitional decimal coins (e.g. 1968 5p/10p KM#911/912, 1969 50p KM#913)
            is_new_decimal = False
            if "(new)" in title_lower or "new pence" in title_lower or "new penny" in title_lower:
                is_new_decimal = True
            elif any(c in title_lower for c in ["5 pence", "10 pence", "50 pence"]):
                is_new_decimal = True
            elif any(code in cat_codes for code in ["km911", "km912", "km913", "km#911", "km# 911", "km#912", "km# 912", "km#913", "km# 913"]):
                is_new_decimal = True

            if is_penny and is_uk and year_val is not None:
                target_name = "British new pence" if (year_val >= 1971 or is_new_decimal) else "British penny"
                target_symbol = "p" if (year_val >= 1971 or is_new_decimal) else "d"
                current_symbol = item.get("denominationSymbol") or ""

                if denom_name != target_name or (current_symbol and current_symbol != target_symbol):
                    bulk_updates[item_id] = {
                        "denomination_name": target_name,
                        "denomination_symbol": target_symbol
                    }
                    converted_count += 1

        if converted_count > 0:
            msg = f"Successfully mapped {converted_count} pennies to pre/post decimal denominations!"
        else:
            msg = "All British penny denominations are already up to date."

        response = {
            "success": True,
            "action": "UPDATE_ITEMS",
            "bulkUpdates": bulk_updates,
            "displayMessage": msg
        }
        
        print(json.dumps(response))

    except Exception as e:
        print(json.dumps({"success": False, "errorMessage": f"Plugin error: {str(e)}"}))

if __name__ == "__main__":
    main()
