#!/usr/bin/env python3
"""
Omnix Bundled Plugin: Delcampe Closed Sales -> OMC Converter
============================================================
Converts saved Delcampe Closed / Sold search pages (.html / .csv / .tsv) into
an Omnix Market Comps (`omnix_market_comps_v1`) JSON feed (`.omc.json`).

Handles English, French, and German Delcampe listings, European decimal commas
(`18,50 €`), and Yvert / SG / Michel / Scott catalog references.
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
    UNSOLD_RE,
    RawLotRecord,
    build_omc_envelope,
    classify_stamp_scope,
    collect_input_files,
    detect_country,
    detect_stamp_faults,
    detect_stamp_state,
    extract_stamp_catalog_ref,
    parse_number,
    parse_price_and_currency,
    parse_sale_date,
    run_standard_omc_ipc,
)

GENERATOR_NAME = "omnix-delcampe-to-omc/1.0"
DELCAMPE_ITEM_URL_RE = re.compile(r"((?:https?://[^/\"'\s]*delcampe\.[^/\"'\s]+)?/[^\"'\s]+-(\d{6,12})\.html)", re.IGNORECASE)
DELCAMPE_ITEM_ID_ATTR_RE = re.compile(r"^item-(\d{6,12})$", re.IGNORECASE)


class _DelcampeHtmlParser(HTMLParser):
    """Parses Delcampe closed/sold search cards (`item-gallery`, `item-list`, `data-item-id`)."""

    def __init__(self) -> None:
        super().__init__(convert_charrefs=True)
        self._in_ignored = False
        self._ignored_tag = ""
        self._in_card = False
        self._card_depth = 0
        self._item_id = ""
        self._url = ""
        self._title_parts: list[str] = []
        self._price_parts: list[str] = []
        self._date_parts: list[str] = []
        self._status_parts: list[str] = []
        self._in_title_depth = 0
        self._in_price_depth = 0
        self._in_date_depth = 0
        self._in_status_depth = 0
        self.lots: list[RawLotRecord] = []

    def _is_void(self, tag: str) -> bool:
        return tag in ("img", "br", "hr", "input", "meta", "link", "source")

    def handle_starttag(self, tag: str, attrs: list[tuple[str, str | None]]) -> None:
        tag = tag.lower()
        attr_map = {k.lower(): (v or "") for k, v in attrs}
        cls = attr_map.get("class", "").lower()
        cls_tokens = set(cls.split())
        href = attr_map.get("href", "")

        if tag in ("script", "style", "noscript", "svg"):
            self._in_ignored = True
            self._ignored_tag = tag
            return
        if self._in_ignored:
            return

        elem_id = attr_map.get("id", "")
        m_elem_id = DELCAMPE_ITEM_ID_ATTR_RE.match(elem_id)
        is_card_root = (
            not self._in_card
            and tag in ("li", "div", "article")
            and (
                bool(m_elem_id)
                or bool(attr_map.get("data-item-id"))
                or any(tok in cls_tokens for tok in ("item-bloc", "item-gallery", "item-list", "item-card", "product-item", "delcampe-item"))
            )
        )
        if is_card_root:
            self._in_card = True
            self._card_depth = 1
            self._item_id = (m_elem_id.group(1) if m_elem_id else "") or attr_map.get("data-item-id", "")
            self._url = ""
            self._title_parts = []
            self._price_parts = []
            self._date_parts = []
            self._status_parts = []
            self._in_title_depth = 0
            self._in_price_depth = 0
            self._in_date_depth = 0
            self._in_status_depth = 0
            return

        if not self._in_card:
            return

        if not self._is_void(tag):
            self._card_depth += 1
        if tag == "a" and href:
            is_item_link = "item-link" in cls_tokens or "data-link-item-on-result" in attr_map
            m_del = DELCAMPE_ITEM_URL_RE.search(href)
            if (is_item_link or (m_del and not self._url)) and not href.lower().endswith((".jpg", ".jpeg", ".png", ".webp")):
                self._url = f"https://www.delcampe.net{href}" if href.startswith("/") else href
                if m_del and not self._item_id:
                    self._item_id = m_del.group(2)

        if self._in_title_depth > 0 and not self._is_void(tag):
            self._in_title_depth += 1
        elif any(tok in cls_tokens for tok in ("item-title", "product-title")):
            self._in_title_depth = 1

        if self._in_price_depth > 0 and not self._is_void(tag):
            self._in_price_depth += 1
        elif any(k in cls for k in ("item-price", "price-info", "sold-price", "price")):
            self._in_price_depth = 1

        if self._in_date_depth > 0 and not self._is_void(tag):
            self._in_date_depth += 1
        elif any(k in cls for k in ("item-date", "end-date", "sold-date", "closed-date")):
            self._in_date_depth = 1

        if self._in_status_depth > 0 and not self._is_void(tag):
            self._in_status_depth += 1
        elif any(k in cls for k in ("item-status", "sold-badge", "status-label")):
            self._in_status_depth = 1

    def handle_data(self, data: str) -> None:
        if self._in_ignored or not self._in_card:
            return
        if self._in_title_depth > 0:
            self._title_parts.append(data)
        if self._in_price_depth > 0:
            self._price_parts.append(data)
        if self._in_date_depth > 0:
            self._date_parts.append(data)
        if self._in_status_depth > 0:
            self._status_parts.append(data)

    def handle_endtag(self, tag: str) -> None:
        tag = tag.lower()
        if self._in_ignored:
            if tag == self._ignored_tag:
                self._in_ignored = False
                self._ignored_tag = ""
            return
        if not self._in_card:
            return
        if self._in_title_depth > 0:
            self._in_title_depth -= 1
        if self._in_price_depth > 0:
            self._in_price_depth -= 1
        if self._in_date_depth > 0:
            self._in_date_depth -= 1
        if self._in_status_depth > 0:
            self._in_status_depth -= 1
        self._card_depth -= 1
        if self._card_depth <= 0:
            self._flush_card()
            self._in_card = False

    def _flush_card(self) -> None:
        title = clean_whitespace(" ".join(self._title_parts))
        price = clean_whitespace(" ".join(self._price_parts))
        date_text = clean_whitespace(" ".join(self._date_parts))
        status_text = clean_whitespace(" ".join(self._status_parts))
        if not title or not price:
            return
        if status_text and UNSOLD_RE.search(status_text):
            price = f"{price} {status_text}"
        self.lots.append(
            RawLotRecord(
                title=title,
                price_text=price,
                lot_number=self._item_id,
                date_text=date_text,
                source_url=self._url,
            )
        )


def parse_delcampe_html(path: str) -> list[RawLotRecord]:
    with open(path, "r", encoding="utf-8", errors="replace") as fh:
        content = fh.read()
    parser = _DelcampeHtmlParser()
    parser.feed(content)
    return parser.lots


def parse_delcampe_csv(path: str) -> list[RawLotRecord]:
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

            title = pick("title", "description", "item", "titre")
            price = pick("sold_price", "sale_price", "price", "prix", "realized", "amount")
            if not title or not price:
                continue
            status = pick("status", "statut")
            if status and UNSOLD_RE.search(status):
                price = f"{price} {status}"
            lots.append(
                RawLotRecord(
                    title=title,
                    price_text=price,
                    lot_number=pick("item_id", "id", "lot", "lot_number"),
                    date_text=pick("end_date", "sold_date", "sale_date", "date"),
                    source_url=pick("url", "source_url", "link"),
                    currency_hint=pick("currency", "devise"),
                    country_hint=pick("country", "pays"),
                    catalog_system_hint=pick("catalog_system", "catalog", "publisher"),
                    catalog_code_hint=pick("catalog_code", "catalog_number", "yvert", "sg", "code"),
                    condition_hint=pick("condition", "grade", "state", "état", "etat"),
                )
            )
        return lots


def build_omc_document(
    input_path: str,
    default_country: str = "",
    default_catalog_system: str = "YT",
    default_currency: str = "EUR",
    event_date_override: str = "",
) -> tuple[dict[str, Any], dict[str, Any], list[str]]:
    files = collect_input_files(input_path)
    if not files:
        raise FileNotFoundError(f"No supported HTML/CSV/TSV files found at: {input_path}")

    raw_lots: list[RawLotRecord] = []
    for fpath in files:
        ext = os.path.splitext(fpath)[1].lower()
        if ext in (".html", ".htm"):
            raw_lots.extend(parse_delcampe_html(fpath))
        else:
            raw_lots.extend(parse_delcampe_csv(fpath))

    fallback_currency = default_currency.strip().upper() or "EUR"
    source_name = "Delcampe Closed Sales"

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
            allow_hash_codes=False,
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
        warnings.append(f"Skipped {skipped_unsold} unsold Delcampe listing(s).")
    if skipped_no_code > 0:
        warnings.append(f"Skipped {skipped_no_code} listing(s) with no recognizable catalog number.")
    if not raw_lots:
        warnings.append("No Delcampe closed listings were detected in the input file.")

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
        source_type="marketplace",
        event_date=event_date,
        primary_currency=primary_currency,
        buyers_premium_pct=0.0,
        default_catalog_system=default_catalog_system,
        summary=summary,
        comps=comps,
    )
    return doc, summary, warnings


def describe_plugin() -> dict[str, Any]:
    return {
        "name": "Delcampe Closed Sales to OMC Converter",
        "description": (
            "Converts saved Delcampe Closed Sales search pages (.html / .csv / .tsv) "
            "into an Omnix Market Comps (.omc.json) feed."
        ),
        "inputs": [
            {
                "key": "input_path",
                "label": "Delcampe Closed Sales HTML / CSV File",
                "type": "file",
                "required": True,
                "placeholder": "/path/to/delcampe-closed.html",
            },
            {
                "key": "output_path",
                "label": "Output .omc.json File",
                "type": "output_file",
                "required": True,
                "placeholder": "/path/to/delcampe-closed.omc.json",
                "suggestFromKey": "input_path",
                "suggestExtension": ".omc.json",
            },
            {
                "key": "default_country",
                "label": "Default Country (optional)",
                "type": "text",
                "required": False,
                "placeholder": "France",
            },
            {
                "key": "default_catalog_system",
                "label": "Default Catalog System",
                "type": "text",
                "required": False,
                "defaultValue": "YT",
                "placeholder": "YT",
            },
        ],
    }


def run_ipc() -> int:
    return run_standard_omc_ipc(
        lambda req: build_omc_document(
            input_path=str(req.get("input_path") or "").strip(),
            default_country=str(req.get("default_country") or "").strip(),
            default_catalog_system=str(req.get("default_catalog_system") or "YT").strip() or "YT",
            default_currency=str(req.get("default_currency") or "EUR").strip() or "EUR",
            event_date_override=str(req.get("event_date") or "").strip(),
        )
    )


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Convert Delcampe Closed Sales HTML/CSV into Omnix Market Comps (.omc.json)."
    )
    parser.add_argument("--describe", action="store_true")
    parser.add_argument("--ipc", action="store_true")
    parser.add_argument("--input", "-i", help="Input Delcampe HTML/CSV/TSV file or directory.")
    parser.add_argument("--output", "-o", help="Output .omc.json file path.")
    parser.add_argument("--country", default="")
    parser.add_argument("--catalog-system", default="YT")
    parser.add_argument("--currency", default="EUR")
    parser.add_argument("--event-date", default="")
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
        event_date_override=args.event_date,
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
