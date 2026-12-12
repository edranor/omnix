#!/usr/bin/env python3
"""
Omnix Bundled Plugin: StampAuctionNetwork (SAN) Prices Realized -> OMC Converter
================================================================================
Converts saved StampAuctionNetwork (SAN) Prices Realized HTML pages or CSV/TSV
exports into an Omnix Market Comps (`omnix_market_comps_v1`) JSON feed (`.omc.json`).

Uses only the Python 3 standard library (zero external dependencies).
"""

from __future__ import annotations

import argparse
import csv
from datetime import datetime, timezone
from html.parser import HTMLParser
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
    CAT_VALUE_RE,
    RawLotRecord,
    build_omc_envelope,
    classify_stamp_scope,
    collect_input_files,
    detect_country,
    detect_stamp_faults,
    detect_stamp_state,
    extract_stamp_catalog_ref,
    parse_non_negative_float,
    parse_number,
    parse_price_and_currency,
    parse_sale_date,
    run_standard_omc_ipc,
)

GENERATOR_NAME = "omnix-san-to-omc/1.0"


class _SanHtmlParser(HTMLParser):
    """Parses StampAuctionNetwork Prices Realized HTML tables (`<tr>` rows)."""

    def __init__(self) -> None:
        super().__init__(convert_charrefs=True)
        self.page_title: str = ""
        self._in_title = False
        self._in_ignored = False
        self._ignored_tag = ""
        self._in_tr = False
        self._in_cell = False
        self._is_header_row = False
        self._cell_parts: list[str] = []
        self._row_cells: list[str] = []
        self._row_url: str = ""
        self._headers: list[str] = []
        self.lots: list[RawLotRecord] = []

    def handle_starttag(self, tag: str, attrs: list[tuple[str, str | None]]) -> None:
        tag = tag.lower()
        attr_map = {k.lower(): (v or "") for k, v in attrs}
        if tag in ("script", "style", "noscript", "svg"):
            self._in_ignored = True
            self._ignored_tag = tag
            return
        if self._in_ignored:
            return
        if tag == "title":
            self._in_title = True
        elif tag == "tr":
            self._in_tr = True
            self._row_cells = []
            self._row_url = ""
            self._is_header_row = False
        elif self._in_tr and tag in ("td", "th"):
            self._in_cell = True
            self._cell_parts = []
            if tag == "th":
                self._is_header_row = True
        elif self._in_tr and tag == "a" and not self._row_url:
            href = attr_map.get("href", "")
            if href and ("stampauctionnetwork" in href.lower() or "lot" in href.lower()):
                self._row_url = href

    def handle_data(self, data: str) -> None:
        if self._in_ignored:
            return
        if self._in_title:
            self.page_title += data
        elif self._in_cell:
            self._cell_parts.append(data)

    def handle_endtag(self, tag: str) -> None:
        tag = tag.lower()
        if self._in_ignored:
            if tag == self._ignored_tag:
                self._in_ignored = False
                self._ignored_tag = ""
            return
        if tag == "title":
            self._in_title = False
        elif self._in_cell and tag in ("td", "th"):
            self._row_cells.append(clean_whitespace(" ".join(self._cell_parts)))
            self._in_cell = False
            self._cell_parts = []
        elif self._in_tr and tag == "tr":
            self._flush_row()
            self._in_tr = False

    def _flush_row(self) -> None:
        non_empty = [c for c in self._row_cells if c]
        if len(non_empty) < 2:
            return
        if self._is_header_row:
            self._headers = [c.lower() for c in self._row_cells]
            return

        lot_num = ""
        cat_code = ""
        title = ""
        price = ""
        date_text = ""

        if self._headers and len(self._headers) == len(self._row_cells):
            for h, val in zip(self._headers, self._row_cells):
                if not val:
                    continue
                if any(k in h for k in ("lot", "no", "#")) and not lot_num:
                    lot_num = val
                elif any(k in h for k in ("scott", "sg", "cat", "number")) and not cat_code:
                    cat_code = val
                elif any(k in h for k in ("realized", "price", "sold", "hammer", "result")):
                    price = val
                elif "date" in h and not date_text:
                    date_text = val
                elif any(k in h for k in ("desc", "title", "item", "country")):
                    title = f"{title} {val}".strip() if title else val
        else:
            if re.fullmatch(r"(?:lot\s*)?\d+[A-Za-z]?", self._row_cells[0], re.IGNORECASE):
                lot_num = re.sub(r"^lot\s*", "", self._row_cells[0], flags=re.IGNORECASE).strip()
                rest = self._row_cells[1:]
            else:
                rest = self._row_cells
            if len(rest) >= 2:
                price = rest[-1]
                title = " ".join(c for c in rest[:-1] if c)

        if title and price:
            self.lots.append(
                RawLotRecord(
                    title=title,
                    price_text=price,
                    lot_number=lot_num,
                    date_text=date_text,
                    source_url=self._row_url,
                    catalog_code_hint=cat_code,
                )
            )


def parse_san_html(path: str) -> tuple[list[RawLotRecord], str]:
    with open(path, "r", encoding="utf-8", errors="replace") as fh:
        content = fh.read()
    parser = _SanHtmlParser()
    parser.feed(content)
    return parser.lots, clean_whitespace(parser.page_title)


def parse_san_csv(path: str) -> list[RawLotRecord]:
    with open(path, "r", encoding="utf-8-sig", errors="replace") as fh:
        sample = fh.read(4096)
        fh.seek(0)
        try:
            dialect = csv.Sniffer().sniff(sample, delimiters=",\t;")
        except csv.Error:
            dialect = csv.excel_tab if path.lower().endswith(".tsv") else csv.excel
        reader = csv.DictReader(fh, dialect=dialect)
        lots: list[RawLotRecord] = []
        for row in reader:
            norm = {clean_whitespace(k).lower(): clean_whitespace(v or "") for k, v in row.items() if k}

            def pick(*keys: str) -> str:
                for k in keys:
                    if norm.get(k):
                        return norm[k]
                return ""

            title = pick("description", "title", "lot_description", "item")
            price = pick("realized", "sale_price", "sold_price", "price", "hammer", "result")
            if not title or not price:
                continue
            lots.append(
                RawLotRecord(
                    title=title,
                    price_text=price,
                    lot_number=pick("lot", "lot_number", "lot_no"),
                    date_text=pick("sale_date", "auction_date", "date"),
                    source_url=pick("url", "source_url", "link"),
                    currency_hint=pick("currency", "curr"),
                    country_hint=pick("country", "territory"),
                    catalog_system_hint=pick("catalog_system", "catalog", "publisher"),
                    catalog_code_hint=pick("catalog_code", "catalog_number", "cat_no", "scott", "sg", "code"),
                    condition_hint=pick("grade", "condition", "state"),
                )
            )
        return lots


def build_omc_document(
    input_path: str,
    default_country: str = "",
    default_catalog_system: str = "Sc",
    default_currency: str = "USD",
    source_name_override: str = "",
    event_date_override: str = "",
    buyers_premium_pct: float = 0.0,
) -> tuple[dict[str, Any], dict[str, Any], list[str]]:
    files = collect_input_files(input_path)
    if not files:
        raise FileNotFoundError(f"No supported HTML/CSV/TSV files found at: {input_path}")

    raw_lots: list[RawLotRecord] = []
    for fpath in files:
        ext = os.path.splitext(fpath)[1].lower()
        if ext in (".html", ".htm"):
            lots, _ = parse_san_html(fpath)
            raw_lots.extend(lots)
        else:
            raw_lots.extend(parse_san_csv(fpath))

    fallback_currency = default_currency.strip().upper() or "USD"
    source_name = clean_whitespace(source_name_override) or "StampAuctionNetwork"

    comps: list[dict[str, Any]] = []
    warnings: list[str] = []
    seen_keys: set[str] = set()
    currency_counts: dict[str, int] = {}
    parsed_dates: list[str] = []
    skipped_unsold = 0
    skipped_no_code = 0
    skipped_duplicates = 0
    skipped_non_comparable = 0

    for idx, lot in enumerate(raw_lots, start=1):
        lot_cur = lot.currency_hint.strip().upper() or fallback_currency
        price, currency, is_unsold = parse_price_and_currency(lot.price_text, default_currency=lot_cur)
        if is_unsold:
            skipped_unsold += 1
            continue
        if price is None or price <= 0:
            continue
        if buyers_premium_pct > 0.0:
            price = round(price * (1.0 + buyers_premium_pct / 100.0), 2)

        dedup_key = lot.lot_number or f"{lot.title.lower()}|{price:.2f}|{currency}"
        if dedup_key in seen_keys:
            skipped_duplicates += 1
            continue
        seen_keys.add(dedup_key)

        pub_sys, cat_code, r_start, r_end, is_range, is_multi_comma = extract_stamp_catalog_ref(
            title=lot.title,
            default_catalog_system=default_catalog_system,
            explicit_system=lot.catalog_system_hint,
            explicit_code=lot.catalog_code_hint,
            allow_hash_codes=True,
        )
        lot_scope = classify_stamp_scope(lot.title, is_range=is_range, is_multi_comma=is_multi_comma)
        if lot_scope not in ("single", "set"):
            skipped_non_comparable += 1
            continue
        if not cat_code:
            skipped_no_code += 1
            continue

        country = lot.country_hint or detect_country(lot.title, default_country=default_country)
        market_state, grade_label = detect_stamp_state(lot.title, lot.condition_hint)
        fault_tags = detect_stamp_faults(lot.title)
        sale_date = parse_sale_date(lot.date_text) or parse_sale_date(event_date_override)
        if sale_date:
            parsed_dates.append(sale_date)
        currency_counts[currency] = currency_counts.get(currency, 0) + 1

        cat_val_m = CAT_VALUE_RE.search(lot.title)
        catalog_value = parse_number(cat_val_m.group(1)) if cat_val_m else None

        entry: dict[str, Any] = {
            "lot_number": lot.lot_number or str(idx),
            "country": country,
            "catalog_system": pub_sys,
            "catalog_code": cat_code,
            "lot_scope": lot_scope,
            "market_state": market_state,
            "sale_price": price,
            "currency": currency,
            "has_faults": bool(fault_tags),
            "fault_tags": fault_tags,
            "description": lot.title,
        }
        if sale_date:
            entry["sale_date"] = sale_date
        if grade_label:
            entry["grade_label"] = grade_label
        if catalog_value is not None:
            entry["catalog_value"] = round(catalog_value, 2)
        if lot.source_url:
            entry["source_url"] = lot.source_url
        if r_start and r_end:
            entry["range_start"] = r_start
            entry["range_end"] = r_end
        comps.append(entry)

    if skipped_unsold > 0:
        warnings.append(f"Skipped {skipped_unsold} unsold / passed lot(s).")
    if skipped_no_code > 0:
        warnings.append(f"Skipped {skipped_no_code} lot(s) with no recognizable catalog number.")
    if not raw_lots:
        warnings.append("No StampAuctionNetwork lots were detected in the input file.")

    primary_currency = max(currency_counts.items(), key=lambda kv: kv[1])[0] if currency_counts else fallback_currency
    event_date = (
        parse_sale_date(event_date_override)
        or (max(parsed_dates) if parsed_dates else datetime.now(timezone.utc).strftime("%Y-%m-%d"))
    )
    summary = {
        "source_name": source_name,
        "event_date": event_date,
        "files_processed": len(files),
        "lots_parsed": len(raw_lots),
        "emitted_comps": len(comps),
        "single_item_lots": sum(1 for c in comps if c["lot_scope"] == "single"),
        "set_lots": sum(1 for c in comps if c["lot_scope"] == "set"),
        "skipped_unsold": skipped_unsold,
        "skipped_no_catalog_code": skipped_no_code,
        "skipped_duplicates": skipped_duplicates,
        "skipped_non_comparable": skipped_non_comparable,
    }
    doc = build_omc_envelope(
        generator_name=GENERATOR_NAME,
        source_name=source_name,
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
        "name": "StampAuctionNetwork (SAN) to OMC Converter",
        "description": (
            "Converts saved StampAuctionNetwork (SAN) Prices Realized pages (.html / .csv / .tsv) "
            "into an Omnix Market Comps (.omc.json) feed."
        ),
        "inputs": [
            {
                "key": "input_path",
                "label": "SAN Prices Realized HTML / CSV File",
                "type": "file",
                "required": True,
                "placeholder": "/path/to/san-prices-realized.html",
            },
            {
                "key": "output_path",
                "label": "Output .omc.json File",
                "type": "output_file",
                "required": True,
                "placeholder": "/path/to/san-prices-realized.omc.json",
                "suggestFromKey": "input_path",
                "suggestExtension": ".omc.json",
            },
            {
                "key": "default_country",
                "label": "Default Country (optional)",
                "type": "text",
                "required": False,
                "placeholder": "United States",
            },
            {
                "key": "default_catalog_system",
                "label": "Default Catalog System",
                "type": "text",
                "required": False,
                "defaultValue": "Sc",
                "placeholder": "Sc",
            },
            {
                "key": "buyers_premium_pct",
                "label": "Buyer's Premium % (optional, e.g. 18)",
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
            default_catalog_system=str(req.get("default_catalog_system") or "Sc").strip() or "Sc",
            default_currency=str(req.get("default_currency") or "USD").strip() or "USD",
            source_name_override=str(req.get("source_name") or "").strip(),
            event_date_override=str(req.get("event_date") or "").strip(),
            buyers_premium_pct=parse_non_negative_float(req.get("buyers_premium_pct"), 0.0),
        )
    )


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Convert StampAuctionNetwork (SAN) Prices Realized HTML/CSV into Omnix Market Comps (.omc.json)."
    )
    parser.add_argument("--describe", action="store_true")
    parser.add_argument("--ipc", action="store_true")
    parser.add_argument("--input", "-i", help="Input SAN HTML/CSV/TSV file or directory.")
    parser.add_argument("--output", "-o", help="Output .omc.json file path.")
    parser.add_argument("--country", default="")
    parser.add_argument("--catalog-system", default="Sc")
    parser.add_argument("--currency", default="USD")
    parser.add_argument("--source-name", default="")
    parser.add_argument("--event-date", default="")
    parser.add_argument("--buyers-premium-pct", type=float, default=0.0)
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
