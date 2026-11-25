#!/usr/bin/env python3
"""
Omnix Migration JSON Cleaner
============================
Batch sanitization script for cleaning raw coin JSON dumps produced by PHP/legacy migrations.

Usage:
    python3 tools/clean_migration_json.py --input raw_coins.json --output clean_coins.json
"""

import argparse
import hashlib
import json
import os
import re
import sys
from collections import Counter
from pathlib import Path

# Add script directory to module search path for coin_sanitizer import
sys.path.insert(0, str(Path(__file__).parent))
from coin_sanitizer import CoinSanitizer


def _normalize_cat_slug(val: str) -> str:
    return re.sub(r"[^a-z0-9]+", "_", str(val).strip().lower()).strip("_")


def _is_pseudo_country(val: str) -> bool:
    upper = str(val).strip().upper()
    if upper in ("TOKENS", "MEDALLIONS", "BANKNOTES", "BANKNOTE", "WORLD BANKNOTES", "WORLD BANKNOTE", "STAMPS", "STAMP", "WORLD STAMPS", "WORLD STAMP"):
        return True
    return any(
        token in upper
        for token in (
            "COIN SETS",
            "CASED ITEMS",
            "BULK COLLECTION",
            "BULK LOT",
            "COIN SET",
            "TOKENS/MEDALLIONS",
            "TOKENS/ MEDALLIONS",
            "TOKENS / MEDALLIONS",
            "TOKENS & MEDALLIONS",
            "TOKENS AND MEDALLIONS",
            "MEDALS & TOKENS",
            "MEDALS AND TOKENS",
            "MEDALS/TOKENS",
            "MEDALS / TOKENS",
            "MEDALS/ TOKENS",
        )
    )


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
    orig_titles_by_idx = [
        str(x.get("title") or "").strip() if isinstance(x, dict) else ""
        for x in items
    ]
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

    # Unconditionally scrub buyer PII from catalog & inventory item payloads before emitting omnix_common_v1
    pii_top_keys = (
        "sold_to",
        "soldTo",
        "buyer_name",
        "buyerName",
        "buyer_email",
        "buyerEmail",
        "customer_id",
        "customerId",
        "customer_email",
        "customerEmail",
        "customer_phone",
        "customerPhone",
        "billing_address",
        "shipping_address",
        "delivery_address",
        "postal_address",
    )
    pii_attr_keys = {
        "buyer",
        "buyer_name",
        "buyer_email",
        "email",
        "customer_id",
        "customer_email",
        "customer_phone",
        "phone",
        "billing_address",
        "shipping_address",
        "delivery_address",
        "postal_address",
        "postcode",
        "postal_code",
        "zip",
        "recipient",
        "ip_address",
        "sold_to",
    }

    def scrub_item_pii(obj):
        if not isinstance(obj, dict):
            return
        for pk in pii_top_keys:
            if pk in obj:
                obj[pk] = None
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
    raw_sections = data.get("sections", []) if isinstance(data, dict) else []
    raw_sets = data.get("sets", []) if isinstance(data, dict) else []

    allowed_cat_slugs = set()
    if isinstance(data, dict):
        top_cat = data.get("category") or (data.get("header", {}).get("category") if isinstance(data.get("header"), dict) else None)
        if isinstance(top_cat, str) and top_cat.strip():
            allowed_cat_slugs.add(_normalize_cat_slug(top_cat))
    for itm in cleaned_items:
        itm_cat = itm.get("category")
        if not itm_cat and isinstance(itm.get("item"), dict):
            itm_cat = itm["item"].get("categoryName") or itm["item"].get("categoryId")
        if isinstance(itm_cat, str) and itm_cat.strip():
            allowed_cat_slugs.add(_normalize_cat_slug(itm_cat))

    if isinstance(raw_sections, list) and allowed_cat_slugs:
        sections_list = [
            sec
            for sec in raw_sections
            if isinstance(sec, dict)
            and (
                not (sec.get("category") or sec.get("categoryId"))
                or _normalize_cat_slug(sec.get("category") or sec.get("categoryId")) in allowed_cat_slugs
            )
        ]
    else:
        sections_list = raw_sections if isinstance(raw_sections, list) else []

    existing_sec_names = {
        str(sec.get("name", "")).strip().lower()
        for sec in sections_list
        if isinstance(sec, dict) and sec.get("name")
    }
    specialty_defs = {
        "proof & mint sets": ("Proof & Mint Sets", "PROOF_MINT_SETS"),
        "bulk lots & accumulations": ("Bulk Lots & Accumulations", "BULK_LOTS"),
    }
    header_cat_name = (
        data.get("category")
        or (data.get("header", {}).get("category") if isinstance(data.get("header"), dict) else None)
        or "Coins"
    ) if isinstance(data, dict) else "Coins"
    for itm in cleaned_items:
        sec_val = itm.get("section_name") or itm.get("sectionName")
        if not isinstance(sec_val, str) or not sec_val.strip():
            continue
        sec_low = sec_val.strip().lower()
        if sec_low in specialty_defs and sec_low not in existing_sec_names:
            spec_name, spec_code = specialty_defs[sec_low]
            itm_cat = itm.get("category")
            if not itm_cat and isinstance(itm.get("item"), dict):
                itm_cat = itm["item"].get("categoryName")
            sec_cat = str(itm_cat or header_cat_name).strip() or "Coins"
            cat_slug = _normalize_cat_slug(sec_cat)
            sec_id = "sec_" + hashlib.md5(f"{spec_name}_global_{cat_slug}".encode("utf-8")).hexdigest()[:8]
            sections_list.append(
                {
                    "id": sec_id,
                    "name": spec_name,
                    "display_name": spec_name,
                    "country": None,
                    "category": sec_cat,
                    "code": spec_code,
                    "section_type": "SPECIALTY",
                    "applies_to_all_countries": True,
                    "sort_order": len(sections_list) + 1,
                }
            )
            existing_sec_names.add(sec_low)

    if isinstance(raw_sets, list) and allowed_cat_slugs:
        sets_list = [
            st
            for st in raw_sets
            if isinstance(st, dict)
            and (
                not (st.get("category") or st.get("categoryId"))
                or _normalize_cat_slug(st.get("category") or st.get("categoryId")) in allowed_cat_slugs
            )
        ]
    else:
        sets_list = raw_sets if isinstance(raw_sets, list) else []

    # Materialize LOT and Proof & Mint Sets entries in sets[] pre-import
    sec_id_by_name_low = {
        str(s.get("name", "")).strip().lower(): s.get("id")
        for s in sections_list
        if isinstance(s, dict) and s.get("name") and s.get("id")
    }
    existing_set_ids = {
        str(st.get("id"))
        for st in sets_list
        if isinstance(st, dict) and st.get("id")
    }
    for idx, itm in enumerate(cleaned_items):
        if not isinstance(itm, dict):
            continue
        sku = str(itm.get("sku") or itm.get("drupal_nid") or itm.get("id") or "").strip()
        set_title = str(itm.get("title") or orig_titles_by_idx[idx] or "").strip()
        sec_low = str(itm.get("section_name") or itm.get("sectionName") or "").strip().lower()
        if not sku or not set_title:
            continue
        itm_cat = itm.get("category") or (itm.get("item", {}).get("categoryName") if isinstance(itm.get("item"), dict) else None) or header_cat_name
        if itm.get("is_lot") or sec_low == "bulk lots & accumulations":
            lot_id = "lot_" + hashlib.md5(f"{set_title}_{sku}".encode("utf-8")).hexdigest()[:8]
            if lot_id not in existing_set_ids:
                sets_list.append(
                    {
                        "id": lot_id,
                        "name": set_title,
                        "code": sku,
                        "country": itm.get("country"),
                        "category": itm_cat,
                        "section_id": sec_id_by_name_low.get("bulk lots & accumulations"),
                        "set_type": "LOT",
                        "description": itm.get("additional_text") or "Bulk Lot / Collection",
                        "start_year": itm.get("year"),
                        "end_year": itm.get("year"),
                        "expected_items_count": itm.get("lot_count") or 1,
                        "member_skus": [sku],
                    }
                )
                existing_set_ids.add(lot_id)
        elif sec_low == "proof & mint sets":
            cset_id = "set_" + hashlib.md5(f"{set_title}_{sku}".encode("utf-8")).hexdigest()[:8]
            if cset_id not in existing_set_ids:
                m_cnt = re.search(r"\b(?:(\d+)\s*COIN|X\s*(\d+))\b", set_title, re.IGNORECASE)
                exp_cnt = int(m_cnt.group(1) or m_cnt.group(2)) if m_cnt else None
                sets_list.append(
                    {
                        "id": cset_id,
                        "name": set_title,
                        "code": sku,
                        "country": itm.get("country"),
                        "category": itm_cat,
                        "section_id": sec_id_by_name_low.get("proof & mint sets"),
                        "set_type": "SERIES",
                        "description": itm.get("additional_text") or "Proof / Mint Coin Set",
                        "start_year": itm.get("year"),
                        "end_year": itm.get("year"),
                        "expected_items_count": exp_cnt,
                        "member_skus": [sku],
                    }
                )
                existing_set_ids.add(cset_id)

    # Prune dangling member_skus from sets_list so sets only reference items present in cleaned_items
    valid_skus = {
        str(x.get("sku") or x.get("drupal_nid") or x.get("id") or "").strip()
        for x in cleaned_items
        if isinstance(x, dict)
    }
    valid_skus.discard("")
    for st in sets_list:
        if isinstance(st, dict) and isinstance(st.get("member_skus"), list):
            st["member_skus"] = [
                str(m).strip()
                for m in st["member_skus"]
                if str(m).strip() in valid_skus
            ]

    conditions_obj = data.get("conditions", []) if isinstance(data, dict) else []
    if isinstance(conditions_obj, list):
        has_circ = any(
            isinstance(c, dict) and str(c.get("code", "")).strip().upper() == "CIRC"
            for c in conditions_obj
        )
        circ_used_by_items = any(
            isinstance(itm, dict)
            and (
                str(itm.get("condition_grade") or "").strip().upper() == "CIRC"
                or (
                    isinstance(itm.get("inventory"), dict)
                    and str(itm["inventory"].get("condition_grade") or "").strip().upper() == "CIRC"
                )
            )
            for itm in cleaned_items
        )
        if not has_circ and circ_used_by_items:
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
                if not cname or _is_pseudo_country(cname):
                    continue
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

    for entry in sections_list + sets_list:
        if isinstance(entry, dict):
            ecname = entry.get("country")
            if isinstance(ecname, str) and ecname.strip() and not _is_pseudo_country(ecname):
                ecname = ecname.strip()
                if ecname.lower() not in countries_map:
                    eccode = entry.get("country_code") or entry.get("countryCode")
                    countries_map[ecname.lower()] = {
                        "name": ecname,
                        "code": eccode,
                        "displayName": ecname,
                        "shortName": eccode,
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
        if "sections" in data or sections_list:
            data["sections"] = sections_list
        if "sets" in data or sets_list:
            data["sets"] = sets_list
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
                    if extra_key == "sections":
                        output_data[extra_key] = sections_list
                    elif extra_key == "sets":
                        output_data[extra_key] = sets_list
                    else:
                        output_data[extra_key] = data[extra_key]
                elif extra_key == "sections" and sections_list:
                    output_data["sections"] = sections_list
                elif extra_key == "sets" and sets_list:
                    output_data["sets"] = sets_list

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
