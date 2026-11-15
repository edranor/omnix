#!/usr/bin/env python3
"""
Omnix Migration JSON Cleaner
============================
Batch sanitization script for cleaning raw coin JSON dumps produced by PHP/legacy migrations.

Usage:
    python3 tools/clean_migration_json.py --input raw_coins.json --output clean_coins.json
"""

import argparse
import json
import os
import sys
from collections import Counter
from pathlib import Path

# Add script directory to module search path for coin_sanitizer import
sys.path.insert(0, str(Path(__file__).parent))
from coin_sanitizer import CoinSanitizer


def clean_migration_file(input_path: str, output_path: str, verbose: bool = False):
    is_stdin = input_path == "-"
    is_stdout = output_path == "-"
    log = (lambda msg: sys.stderr.write(msg + "\n")) if is_stdout else print

    if is_stdin:
        log("Reading raw migration data from stdin...")
        try:
            data = json.load(sys.stdin)
        except json.JSONDecodeError as e:
            sys.stderr.write(f"Error parsing JSON from stdin: {e}\n")
            sys.exit(1)
    else:
        if not os.path.exists(input_path):
            print(f"Error: Input file '{input_path}' not found.")
            sys.exit(1)

        log(f"Reading raw migration data from '{input_path}'...")
        with open(input_path, "r", encoding="utf-8") as f:
            try:
                data = json.load(f)
            except json.JSONDecodeError as e:
                print(f"Error parsing JSON from '{input_path}': {e}")
                sys.exit(1)

    # Detect list vs wrapper object
    if isinstance(data, list):
        items = data
        wrapper_key = None
    elif isinstance(data, dict):
        if "items" in data and isinstance(data["items"], list):
            items = data["items"]
            wrapper_key = "items"
        elif "coins" in data and isinstance(data["coins"], list):
            items = data["coins"]
            wrapper_key = "coins"
        else:
            # Assume dict of id -> item
            items = list(data.values())
            wrapper_key = None
    else:
        log(f"Error: Unsupported JSON root structure")
        sys.exit(1)

    log(f"Processing and sanitizing {len(items)} items...")
    cleaned_items, stats = CoinSanitizer.sanitize_batch(items)

    # Ensure items with zero or missing asking price are not flagged as FOR_SALE on migration
    for itm in cleaned_items:
        sell_p = itm.get("sell_price")
        if sell_p is None and isinstance(itm.get("inventory"), dict):
            sell_p = itm.get("inventory", {}).get("sell_price")
        try:
            p_val = float(sell_p) if sell_p is not None else 0.0
        except (ValueError, TypeError):
            p_val = 0.0

        if itm.get("status") == "FOR_SALE" and p_val <= 0.0:
            itm["status"] = "OWNED"
            if isinstance(itm.get("inventory"), dict) and itm["inventory"].get("status") == "FOR_SALE":
                itm["inventory"]["status"] = "OWNED"

    has_explicit_commerce = isinstance(data, dict) and (
        (isinstance(data.get("customers"), list) and len(data["customers"]) > 0)
        or (isinstance(data.get("orders"), list) and len(data["orders"]) > 0)
    )
    if has_explicit_commerce or (isinstance(data, dict) and data.get("format") == "omnix_common_v1"):
        pii_top_keys = ("sold_to", "soldTo", "buyer_name", "buyerName", "buyer_email", "buyerEmail")
        pii_attr_keys = {
            "buyer",
            "buyer_name",
            "buyer_email",
            "email",
            "customer_email",
            "customer_phone",
            "phone",
            "shipping_address",
            "delivery_address",
            "postal_address",
            "sold_to",
        }

        def scrub_item_pii(obj):
            if not isinstance(obj, dict):
                return
            for pk in pii_top_keys:
                if pk in obj:
                    obj[pk] = None if pk in ("sold_to", "soldTo") else None
                    if pk != "sold_to":
                        obj.pop(pk, None)
            attrs = obj.get("custom_attributes")
            if isinstance(attrs, dict):
                for ak in list(attrs.keys()):
                    norm_ak = str(ak).strip().lower().replace(" ", "_").replace("-", "_")
                    if norm_ak in pii_attr_keys:
                        attrs.pop(ak, None)
                if not attrs:
                    obj["custom_attributes"] = None

        for itm in cleaned_items:
            scrub_item_pii(itm)
            if isinstance(itm.get("inventory"), dict):
                scrub_item_pii(itm["inventory"])

    active_items = sum(1 for itm in cleaned_items if itm.get("status") in ("FOR_SALE", "OWNED"))
    sold_items = sum(1 for itm in cleaned_items if itm.get("status") == "SOLD")
    sections_list = data.get("sections", []) if isinstance(data, dict) else []
    sets_list = data.get("sets", []) if isinstance(data, dict) else []
    conditions_obj = data.get("conditions", []) if isinstance(data, dict) else []
    if isinstance(conditions_obj, list):
        has_circ = any(
            isinstance(c, dict) and str(c.get("code", "")).strip().upper() == "CIRC"
            for c in conditions_obj
        )
        if not has_circ:
            conditions_obj.append(
                {
                    "code": "CIRC",
                    "name": "Circulated",
                    "description": "Circulated",
                }
            )
    conditions_count = len(conditions_obj) if isinstance(conditions_obj, list) else len(conditions_obj.keys())

    # Aggregate unique countries
    countries_map = {}
    if isinstance(data, dict) and isinstance(data.get("countries"), list):
        for c in data["countries"]:
            if isinstance(c, dict) and c.get("name"):
                cname = str(c["name"]).strip()
                countries_map[cname.lower()] = {
                    "name": cname,
                    "code": c.get("code"),
                    "displayName": c.get("displayName") or c.get("display_name") or c.get("shortName") or c.get("short_name") or cname,
                    "shortName": c.get("shortName") or c.get("short_name") or c.get("code")
                }

    for itm in cleaned_items:
        cname = itm.get("country") or itm.get("country_name") or (itm.get("item", {}).get("countryName") if isinstance(itm.get("item"), dict) else None)
        if cname and isinstance(cname, str) and cname.strip():
            cname = cname.strip()
            if cname.lower() not in countries_map:
                ccode = itm.get("country_code") or (itm.get("item", {}).get("countryCode") if isinstance(itm.get("item"), dict) else None)
                cdisp = itm.get("country_display_name") or itm.get("country_short_name") or cname
                countries_map[cname.lower()] = {
                    "name": cname,
                    "code": ccode,
                    "displayName": cdisp,
                    "shortName": itm.get("country_short_name") or ccode
                }
    countries_list = sorted(list(countries_map.values()), key=lambda c: c["name"])

    header = {
        "format": "omnix_common_v1",
        "source": data.get("source", "Coins on a Budget") if isinstance(data, dict) else "Omnix Catalog Feed",
        "category": data.get("category", "Coins") if isinstance(data, dict) else "Coins",
        "version": (data.get("version") or "1.0") if isinstance(data, dict) else "1.0",
        "exported_at": (data.get("exported_at") or data.get("exportedAt")) if isinstance(data, dict) else None,
        "total_items": len(cleaned_items),
        "active_items": active_items,
        "sold_items": sold_items,
        "countries_count": len(countries_list),
        "sections_count": len(sections_list),
        "sets_count": len(sets_list),
        "conditions_count": conditions_count,
    }

    # Prepare output data structure preserving native omnix_common_v1 sections
    if wrapper_key:
        data["format"] = "omnix_common_v1"
        data["version"] = data.get("version") or "1.0"
        data["header"] = header
        data["total_items"] = len(cleaned_items)
        data["active_items"] = active_items
        data["sold_items"] = sold_items
        data["countries"] = countries_list
        data[wrapper_key] = cleaned_items
        ordered = {
            "format": data["format"],
            "version": data["version"],
        }
        for k, v in data.items():
            if k not in ("format", "version"):
                ordered[k] = v
        output_data = ordered
    else:
        output_data = {
            "format": "omnix_common_v1",
            "version": (data.get("version") or "1.0") if isinstance(data, dict) else "1.0",
            "header": header,
            "total_items": len(cleaned_items),
            "active_items": active_items,
            "sold_items": sold_items,
            "countries": countries_list,
            "items": cleaned_items,
        }
        if isinstance(data, dict):
            for extra_key in ("summary", "customers", "orders", "pages", "sections", "sets", "conditions", "default_catalogs"):
                if extra_key in data:
                    output_data[extra_key] = data[extra_key]

    # Write cleaned output
    if is_stdout:
        try:
            json.dump(output_data, sys.stdout, indent=2, ensure_ascii=False)
            sys.stdout.flush()
        except BrokenPipeError:
            devnull = os.open(os.devnull, os.O_WRONLY)
            os.dup2(devnull, sys.stdout.fileno())
            sys.exit(0)
    else:
        log(f"Writing sanitized JSON to '{output_path}'...")
        tmp_path = f"{output_path}.tmp.{os.getpid()}"
        try:
            with open(tmp_path, "w", encoding="utf-8") as f:
                json.dump(output_data, f, indent=2, ensure_ascii=False)
                f.flush()
            os.replace(tmp_path, output_path)
        except Exception:
            if os.path.exists(tmp_path):
                os.unlink(tmp_path)
            raise

    # Print summary
    log("\n==================================================")
    log("Sanitization Migration Summary")
    log("==================================================")
    log(f"  Total Items Processed: {stats['total_items']}")
    log(f"  Items Modified:        {stats['modified_items']}")
    log(f"  Total Modifications:   {stats['total_modifications']}")
    log("==================================================")

    if verbose and stats["change_log"]:
        log("\nModification Log (first 25):")
        for entry in stats["change_log"][:25]:
            log(f"  - {entry}")
        if len(stats["change_log"]) > 25:
            log(f"  ... and {len(stats['change_log']) - 25} more items.")


def main():
    parser = argparse.ArgumentParser(
        description="Batch clean and sanitize raw coin JSON migration dumps."
    )
    parser.add_argument("--input", "-i", required=True, help="Path to raw JSON file from PHP")
    parser.add_argument("--output", "-o", default=None, help="Path to save sanitized JSON")
    parser.add_argument("--in-place", action="store_true", help="Sanitize the input file atomically in-place")
    parser.add_argument("--verbose", "-v", action="store_true", help="Print detailed modification log")

    args = parser.parse_args()
    if args.in_place and not args.output:
        output_path = args.input
    elif args.output:
        output_path = args.output
    else:
        parser.error("Must specify either --output or --in-place")

    clean_migration_file(args.input, output_path, args.verbose)


if __name__ == "__main__":
    main()
