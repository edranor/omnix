#!/usr/bin/env python3
import sys
import json
import urllib.parse
import urllib.request
import re
import statistics

def main():
    # 1. Read input JSON from stdin
    input_data = sys.stdin.read().strip()
    if not input_data:
        print(json.dumps({"success": False, "errorMessage": "No input provided"}))
        sys.exit(1)

    try:
        item = json.loads(input_data)
        
        # 2. Extract needed fields to build a search query
        title = item.get("title", "")
        country = item.get("countryName", "")
        catalog_code = item.get("catalogCode", "")
        
        if country and catalog_code:
            query = f"{country} {catalog_code}"
        else:
            query = f"{country} {title}"
            
        if not query.strip():
            print(json.dumps({"success": False, "errorMessage": "Not enough data to form a search query."}))
            sys.exit(1)
            
        # 3. Fetch data from HipStamp
        url = f"https://www.hipstamp.com/search?keyword={urllib.parse.quote(query)}"
        req = urllib.request.Request(
            url, 
            headers={'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36'}
        )
        
        with urllib.request.urlopen(req) as response:
            html = response.read().decode('utf-8')
            
        # 4. Extract prices
        matches = re.findall(r'class="[^"]*price[^"]*".*?>\s*(?:US\s*)?\$?([0-9,]+\.[0-9]{2})\s*<', html, re.IGNORECASE)
        prices = []
        for m in matches:
            try:
                val = float(m.replace(',', ''))
                prices.append(val)
            except ValueError:
                pass
                
        if not prices:
            print(json.dumps({
                "success": False, 
                "errorMessage": f"No listings found on HipStamp for '{query}'"
            }))
            sys.exit(0)
            
        # 5. Calculate realistic market value
        prices.sort()
        
        if len(prices) >= 5:
            # Active listings are *asking* prices, which are often inflated dealer retail prices.
            # They also often include highly graded copies, blocks, or sets that skew the average up.
            # To get a realistic "street value" for a standard copy, we use the 30th percentile 
            # (which drops the top 70% of premium/overpriced listings)
            target_index = int(len(prices) * 0.30)
            estimate = prices[target_index]
        else:
            estimate = statistics.median(prices)
            
        # We also format a nice display message
        msg = f"Analyzed {len(prices)} listings for '{query}'. Estimated street value: ${estimate:.2f}"
        
        # 6. Construct the output response
        response = {
            "success": True,
            "action": "UPDATE_ITEM",
            "updates": {
                "Market Value": f"${estimate:.2f}"
            },
            "displayMessage": msg,
            "errorMessage": None
        }
        
        print(json.dumps(response))
        sys.exit(0)
        
    except urllib.error.URLError as e:
        print(json.dumps({"success": False, "errorMessage": f"Network Error: {e}"}))
        sys.exit(1)
    except json.JSONDecodeError as e:
        print(json.dumps({"success": False, "errorMessage": f"Invalid JSON: {e}"}))
        sys.exit(1)
    except Exception as e:
        print(json.dumps({"success": False, "errorMessage": str(e)}))
        sys.exit(1)

if __name__ == "__main__":
    main()
