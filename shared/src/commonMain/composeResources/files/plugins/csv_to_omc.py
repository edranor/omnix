#!/usr/bin/env python3
"""
Omnix Bundled Plugin: Generic CSV / TSV -> OMC Converter
========================================================
Universal spreadsheet-to-OMC converter for any collector's CSV/TSV export
(Excel, Google Sheets, local auction house spreadsheets, club sales, or
custom exports).

Auto-detects delimiter (comma, tab, semicolon) and common column aliases,
supports explicit column-name overrides, and falls back to extracting catalog
codes, countries, and grades from the description when dedicated columns are
omitted. Uses only the Python 3 standard library (zero external dependencies).
"""

from __future__ import annotations

import argparse
import csv
from datetime import datetime, timezone
import json
import os
import re
import sys
from typing import Any

_PLUGIN_DIR = os.path.dirname(os.path.abspath(__file__))
if _PLUGIN_DIR not in sys.path:
    sys.path.insert(0, _PLUGIN_DIR)

from ebay_catalog_common import clean_whitespace  # noqa: E402
from omc_common import (  # noqa: E402
    build_omc_envelope,
    classify_coin_scope,
    classify_stamp_scope,
    collect_input_files,
    detect_coin_faults,
    detect_coin_state,
    detect_country,
    detect_stamp_faults,
    detect_stamp_state,
    extract_coin_catalog_ref,
    extract_stamp_catalog_ref,
    parse_non_negative_float,
    parse_price_and_currency,
    parse_sale_date,
    run_standard_omc_ipc,
)

GENERATOR_NAME = "omnix-csv-to-omc/1.0"
COIN_SYSTEMS = {"KM", "Spink", "RIC", "Crawford", "Sear", "Pick", "Fr", "Y", "Dav"}
COIN_CONTEXT_RE = re.compile(
    r"\b(?:coin|shilling|florin|crown|sovereign|farthing|penny|cent|dollar|franc|mark|"
    r"banknote|km#?|spink|ric|pick|proof|unc|ms\s*\d{2}|ngc|pcgs)\b",
    re.IGNORECASE,
)

COLUMN_ALIASES: dict[str, tuple[str, ...]] = {
    "title": ("title", "description", "lot_description", "item", "name", "subject"),
    "price": ("sale_price", "sold_price", "realized", "hammer", "price", "amount", "result", "value"),
    "currency": ("currency", "curr", "ccy"),
    "date": ("sale_date", "sold_date", "auction_date", "date", "end_date"),
    "catalog_system": ("catalog_system", "catalog", "catalogue", "publisher", "system"),
    "catalog_code": ("catalog_code", "catalog_number", "catalogue_number", "cat_no", "code", "number", "sg", "scott", "km", "reference"),
    "country": ("country", "territory", "issuer", "nation"),
    "grade": ("market_state", "grade", "condition", "state", "quality"),
    "lot": ("lot_number", "lot", "lot_no", "item_id", "id"),
    "url": ("source_url", "url", "link"),
    "source": ("source_name", "source", "auction_house", "venue", "platform"),
}


def _norm_header(header: str) -> str:
    return re.sub(r"[\s\-]+", "_", clean_whitespace(header).lower()).strip("_")


def _pick_column(
    row_norm: dict[str, str],
    field_name: str,
    explicit_col: str = "",
) -> str:
    if explicit_col:
        key = _norm_header(explicit_col)
        if key in row_norm and row_norm[key]:
            return row_norm[key]
    for alias in COLUMN_ALIASES.get(field_name, ()):
        if row_norm.get(alias):
            return row_norm[alias]
    return ""


def _read_delimited_rows(path: str) -> list[dict[str, str]]:
    with open(path, "r", encoding="utf-8-sig", errors="replace") as fh:
        sample = fh.read(4096)
        fh.seek(0)
        try:
            dialect = csv.Sniffer().sniff(sample, delimiters=",\t;")
        except csv.Error:
            dialect = csv.excel_tab if path.lower().endswith(".tsv") else csv.excel
        reader = csv.DictReader(fh, dialect=dialect)
        rows: list[dict[str, str]] = []
        for row in reader:
            norm = {_norm_header(k): clean_whitespace(v or "") for k, v in row.items() if k}
            if any(norm.values()):
                rows.append(norm)
        return rows


def _is_coin_row(asset_type: str, pub_sys: str, title: str) -> bool:
    mode = asset_type.strip().lower()
    if mode in ("coin", "coins", "banknote", "banknotes"):
        return True
    if mode in ("stamp", "stamps"):
        return False
    if pub_sys in COIN_SYSTEMS:
        return True
    return bool(COIN_CONTEXT_RE.search(title))


def build_omc_document(
    input_path: str,
    default_country: str = "",
    default_catalog_system: str = "SG",
    default_currency: str = "GBP",
    source_name_override: str = "",
    event_date_override: str = "",
    buyers_premium_pct: float = 0.0,
    asset_type: str = "auto",
    column_overrides: dict[str, str] | None = None,
) -> tuple[dict[str, Any], dict[str, Any], list[str]]:
    files = collect_input_files(input_path)
    if not files:
        raise FileNotFoundError(f"No supported CSV/TSV files found at: {input_path}")

    overrides = column_overrides or {}
    all_rows: list[dict[str, str]] = []
    for fpath in files:
        all_rows.extend(_read_delimited_rows(fpath))

    fallback_currency = default_currency.strip().upper() or "GBP"
    fallback_source = clean_whitespace(source_name_override) or "CSV Market Comps"

    comps: list[dict[str, Any]] = []
    warnings: list[str] = []
    seen_keys: set[str] = set()
    currency_counts: dict[str, int] = {}
    parsed_dates: list[str] = []
    source_names: list[str] = []
    skipped_unsold = 0
    skipped_no_price = 0
    skipped_no_code = 0
    skipped_duplicates = 0
    skipped_non_comparable = 0

    for idx, row in enumerate(all_rows, start=1):
        title = _pick_column(row, "title", overrides.get("title", ""))
        price_raw = _pick_column(row, "price", overrides.get("price", ""))
        cat_code_hint = _pick_column(row, "catalog_code", overrides.get("code", ""))
        cat_sys_hint = _pick_column(row, "catalog_system", overrides.get("system", ""))
        country_hint = _pick_column(row, "country", overrides.get("country", ""))
        grade_hint = _pick_column(row, "grade", overrides.get("grade", ""))
        date_raw = _pick_column(row, "date", overrides.get("date", ""))
        currency_hint = _pick_column(row, "currency", overrides.get("currency", ""))
        lot_num = _pick_column(row, "lot", overrides.get("lot", ""))
        url = _pick_column(row, "url", overrides.get("url", ""))
        row_source = _pick_column(row, "source", "")
        if row_source:
            source_names.append(row_source)

        if not title and cat_code_hint:
            title = f"{country_hint} {cat_sys_hint or default_catalog_system} {cat_code_hint}".strip()
        if not price_raw:
            skipped_no_price += 1
            continue

        row_cur = currency_hint.strip().upper() or fallback_currency
        price, currency, is_unsold = parse_price_and_currency(price_raw, default_currency=row_cur)
        if is_unsold:
            skipped_unsold += 1
            continue
        if price is None or price <= 0:
            skipped_no_price += 1
            continue
        if buyers_premium_pct > 0.0:
            price = round(price * (1.0 + buyers_premium_pct / 100.0), 2)

        dedup_key = lot_num or f"{title.lower()}|{cat_code_hint.lower()}|{price:.2f}|{currency}|{date_raw}"
        if dedup_key in seen_keys:
            skipped_duplicates += 1
            continue
        seen_keys.add(dedup_key)

        is_coin = _is_coin_row(asset_type, cat_sys_hint or default_catalog_system, title)
        r_start: str | None = None
        r_end: str | None = None
        if is_coin:
            lot_scope = classify_coin_scope(title)
            if lot_scope != "single":
                skipped_non_comparable += 1
                continue
            pub_sys, cat_code = extract_coin_catalog_ref(
                title=title,
                default_catalog_system=default_catalog_system,
                explicit_system=cat_sys_hint,
                explicit_code=cat_code_hint,
            )
            market_state, grade_label = detect_coin_state(title, grade_hint)
            fault_tags = detect_coin_faults(f"{title} {grade_hint}")
        else:
            pub_sys, cat_code, r_start, r_end, is_range, is_multi_comma = extract_stamp_catalog_ref(
                title=title,
                default_catalog_system=default_catalog_system,
                explicit_system=cat_sys_hint,
                explicit_code=cat_code_hint,
                allow_hash_codes=True,
            )
            lot_scope = classify_stamp_scope(title, is_range=is_range, is_multi_comma=is_multi_comma)
            if lot_scope not in ("single", "set"):
                skipped_non_comparable += 1
                continue
            market_state, grade_label = detect_stamp_state(title, grade_hint)
            fault_tags = detect_stamp_faults(f"{title} {grade_hint}")

        if not cat_code:
            skipped_no_code += 1
            continue

        country = country_hint or detect_country(title, default_country=default_country)
        sale_date = parse_sale_date(date_raw) or parse_sale_date(event_date_override)
        if sale_date:
            parsed_dates.append(sale_date)
        currency_counts[currency] = currency_counts.get(currency, 0) + 1

        entry: dict[str, Any] = {
            "lot_number": lot_num or str(idx),
            "country": country,
            "catalog_system": pub_sys,
            "catalog_code": cat_code,
            "lot_scope": lot_scope,
            "market_state": market_state,
            "sale_price": price,
            "currency": currency,
            "has_faults": bool(fault_tags),
            "fault_tags": fault_tags,
            "description": title,
        }
        if sale_date:
            entry["sale_date"] = sale_date
        if grade_label:
            entry["grade_label"] = grade_label
        if url:
            entry["source_url"] = url
        if r_start and r_end:
            entry["range_start"] = r_start
            entry["range_end"] = r_end
        comps.append(entry)

    if skipped_unsold > 0:
        warnings.append(f"Skipped {skipped_unsold} unsold row(s).")
    if skipped_no_code > 0:
        warnings.append(f"Skipped {skipped_no_code} row(s) with no recognizable catalog code.")
    if not all_rows:
        warnings.append("No data rows were found in the CSV/TSV file.")

    primary_currency = max(currency_counts.items(), key=lambda kv: kv[1])[0] if currency_counts else fallback_currency
    event_date = (
        parse_sale_date(event_date_override)
        or (max(parsed_dates) if parsed_dates else datetime.now(timezone.utc).strftime("%Y-%m-%d"))
    )
    resolved_source = clean_whitespace(source_name_override) or (source_names[0] if source_names else fallback_source)
    summary = {
        "source_name": resolved_source,
        "event_date": event_date,
        "files_processed": len(files),
        "rows_parsed": len(all_rows),
        "emitted_comps": len(comps),
        "single_item_lots": sum(1 for c in comps if c["lot_scope"] == "single"),
        "set_lots": sum(1 for c in comps if c["lot_scope"] == "set"),
        "skipped_unsold": skipped_unsold,
        "skipped_no_price": skipped_no_price,
        "skipped_no_catalog_code": skipped_no_code,
        "skipped_duplicates": skipped_duplicates,
        "skipped_non_comparable": skipped_non_comparable,
    }
    doc = build_omc_envelope(
        generator_name=GENERATOR_NAME,
        source_name=resolved_source,
        source_type="auction",
        event_date=event_date,
        primary_currency=primary_currency,
        buyers_premium_pct=buyers_premium_pct,
        default_catalog_system=default_catalog_system,
        summary=summary,
        comps=comps,
    )
    return doc, summary, warnings


def describe_plugin() -> dict[str, Any]:
    return {
        "name": "Generic CSV / TSV to OMC Converter",
        "description": (
            "Converts any custom sold-prices spreadsheet (.csv / .tsv) into an Omnix Market Comps "
            "(.omc.json) feed with automatic header detection and optional column overrides."
        ),
        "inputs": [
            {
                "key": "input_path",
                "label": "Sold Prices CSV / TSV File",
                "type": "file",
                "required": True,
                "placeholder": "/path/to/sold-prices.csv",
            },
            {
                "key": "output_path",
                "label": "Output .omc.json File",
                "type": "output_file",
                "required": True,
                "placeholder": "/path/to/sold-prices.omc.json",
                "suggestFromKey": "input_path",
                "suggestExtension": ".omc.json",
            },
            {
                "key": "source_name",
                "label": "Source / Auction House Name (optional)",
                "type": "text",
                "required": False,
                "placeholder": "Spink / Club Auction / Spreadsheet",
            },
            {
                "key": "default_country",
                "label": "Default Country (optional)",
                "type": "text",
                "required": False,
                "placeholder": "Great Britain",
            },
            {
                "key": "default_catalog_system",
                "label": "Default Catalog System",
                "type": "text",
                "required": False,
                "defaultValue": "SG",
                "placeholder": "SG or KM",
            },
            {
                "key": "default_currency",
                "label": "Default Currency",
                "type": "text",
                "required": False,
                "defaultValue": "GBP",
                "placeholder": "GBP",
            },
            {
                "key": "buyers_premium_pct",
                "label": "Buyer's Premium % (optional)",
                "type": "text",
                "required": False,
                "defaultValue": "0",
                "placeholder": "0",
            },
        ],
    }


def run_ipc() -> int:
    return run_standard_omc_ipc(
        lambda req: build_omc_document(
            input_path=str(req.get("input_path") or "").strip(),
            default_country=str(req.get("default_country") or "").strip(),
            default_catalog_system=str(req.get("default_catalog_system") or "SG").strip() or "SG",
            default_currency=str(req.get("default_currency") or "GBP").strip() or "GBP",
            source_name_override=str(req.get("source_name") or "").strip(),
            event_date_override=str(req.get("event_date") or "").strip(),
            buyers_premium_pct=parse_non_negative_float(req.get("buyers_premium_pct"), 0.0),
            asset_type=str(req.get("asset_type") or "auto").strip() or "auto",
            column_overrides={
                "title": str(req.get("title_col") or "").strip(),
                "price": str(req.get("price_col") or "").strip(),
                "code": str(req.get("code_col") or "").strip(),
                "date": str(req.get("date_col") or "").strip(),
                "country": str(req.get("country_col") or "").strip(),
                "grade": str(req.get("grade_col") or "").strip(),
                "currency": str(req.get("currency_col") or "").strip(),
            },
        )
    )


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Convert a generic sold-prices CSV/TSV file into Omnix Market Comps (.omc.json)."
    )
    parser.add_argument("--describe", action="store_true")
    parser.add_argument("--ipc", action="store_true")
    parser.add_argument("--input", "-i", help="Input CSV/TSV file or directory.")
    parser.add_argument("--output", "-o", help="Output .omc.json file path.")
    parser.add_argument("--country", default="")
    parser.add_argument("--catalog-system", default="SG")
    parser.add_argument("--currency", default="GBP")
    parser.add_argument("--source-name", default="")
    parser.add_argument("--event-date", default="")
    parser.add_argument("--buyers-premium-pct", type=float, default=0.0)
    parser.add_argument("--asset-type", default="auto", choices=("auto", "stamps", "coins"))
    parser.add_argument("--title-col", default="")
    parser.add_argument("--price-col", default="")
    parser.add_argument("--code-col", default="")
    parser.add_argument("--date-col", default="")
    parser.add_argument("--country-col", default="")
    parser.add_argument("--grade-col", default="")
    parser.add_argument("--currency-col", default="")
    args = parser.parse_args(argv)

    if args.describe:
        print(json.dumps(describe_plugin(), indent=2))
        return 0
    if args.ipc:
        return run_ipc()
    if not args.input:
        parser.error("--input is required in CLI mode (or pass --ipc / --describe).")

    output_path = args.output or f"{os.path.splitext(args.input)[0]}.omc.json"
    doc, summary, warnings = build_omc_document(
        input_path=args.input,
        default_country=args.country,
        default_catalog_system=args.catalog_system,
        default_currency=args.currency,
        source_name_override=args.source_name,
        event_date_override=args.event_date,
        buyers_premium_pct=args.buyers_premium_pct,
        asset_type=args.asset_type,
        column_overrides={
            "title": args.title_col,
            "price": args.price_col,
            "code": args.code_col,
            "date": args.date_col,
            "country": args.country_col,
            "grade": args.grade_col,
            "currency": args.currency_col,
        },
    )
    parent = os.path.dirname(os.path.abspath(output_path))
    if parent:
        os.makedirs(parent, exist_ok=True)
    with open(output_path, "w", encoding="utf-8") as fh:
        json.dump(doc, fh, indent=2, ensure_ascii=False)
    print(f"Wrote {summary['emitted_comps']} comps to {output_path}")
    for w in warnings:
        print(f"Warning: {w}", file=sys.stderr)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
