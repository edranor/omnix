#!/usr/bin/env python3
"""
Omnix Bundled Plugin: Sixbid Auction Archive -> OMC Converter
=============================================================
Converts saved Sixbid (`sixbid.com`) Coin & Banknote Auction Archive pages
(.html / .csv / .tsv) into an Omnix Market Comps (`omnix_market_comps_v1`)
JSON feed (`.omc.json`).

Supports KM#, Spink/Seaby, RIC, Crawford, Sear, Pick (banknotes), Friedberg,
Yeoman, and Davenport references, European/Swiss price formats (`1.250 €`,
`CHF 1'400`), multilingual grading (EN/DE/FR), numismatic fault tags, and
optional buyer's premium.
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
    RawLotRecord,
    build_omc_envelope,
    classify_coin_scope,
    collect_input_files,
    detect_coin_faults,
    detect_coin_state,
    detect_country,
    extract_coin_catalog_ref,
    parse_non_negative_float,
    parse_price_and_currency,
    parse_sale_date,
    run_standard_omc_ipc,
)

GENERATOR_NAME = "omnix-sixbid-to-omc/1.0"
LOT_NUMBER_RE = re.compile(r"\b(?:Lot|Los)\s*#?\s*(\d+[A-Za-z]?)\b", re.IGNORECASE)
REALIZED_EXTRACT_RE = re.compile(
    r"(?:realized|hammer|result|ergebnis|zuschlag|sold\s+for)\s*[:.]?\s*([^\n|;]+)",
    re.IGNORECASE,
)


class _SixbidHtmlParser(HTMLParser):
    """Parses Sixbid auction archive lot cards (`auction-lot`, `lot-card`, `lot-item`, `data-lot-id`)."""

    def __init__(self) -> None:
        super().__init__(convert_charrefs=True)
        self._in_ignored = False
        self._ignored_tag = ""
        self._in_lot = False
        self._lot_depth = 0
        self._lot_id = ""
        self._lot_num_parts: list[str] = []
        self._desc_parts: list[str] = []
        self._price_parts: list[str] = []
        self._date_parts: list[str] = []
        self._url = ""
        self._in_lot_num_depth = 0
        self._in_desc_depth = 0
        self._in_price_depth = 0
        self._in_date_depth = 0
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

        is_lot_root = (
            not self._in_lot
            and tag in ("div", "li", "article")
            and (
                bool(attr_map.get("data-lot-id"))
                or any(tok in cls_tokens for tok in ("auction-lot", "lot-card", "lot-item", "sixbid-lot", "search-result-lot"))
            )
        )
        if is_lot_root:
            self._in_lot = True
            self._lot_depth = 1
            self._lot_id = attr_map.get("data-lot-id", "")
            self._lot_num_parts = []
            self._desc_parts = []
            self._price_parts = []
            self._date_parts = []
            self._url = ""
            self._in_lot_num_depth = 0
            self._in_desc_depth = 0
            self._in_price_depth = 0
            self._in_date_depth = 0
            return

        if not self._in_lot:
            return

        if not self._is_void(tag):
            self._lot_depth += 1

        if tag == "a" and href and not self._url and ("sixbid" in href.lower() or "lot" in href.lower()):
            self._url = href

        if self._in_lot_num_depth > 0 and not self._is_void(tag):
            self._in_lot_num_depth += 1
        elif any(k in cls for k in ("lot-number", "lot-no", "lotnum")):
            self._in_lot_num_depth = 1

        if self._in_desc_depth > 0 and not self._is_void(tag):
            self._in_desc_depth += 1
        elif any(k in cls for k in ("lot-description", "lot-title", "item-description", "description")):
            self._in_desc_depth = 1

        if self._in_price_depth > 0 and not self._is_void(tag):
            self._in_price_depth += 1
        elif any(k in cls for k in ("hammer-price", "realized-price", "result-price", "price-realized", "result")):
            self._in_price_depth = 1

        if self._in_date_depth > 0 and not self._is_void(tag):
            self._in_date_depth += 1
        elif any(k in cls for k in ("auction-date", "sale-date", "lot-date")):
            self._in_date_depth = 1

    def handle_data(self, data: str) -> None:
        if self._in_ignored or not self._in_lot:
            return
        if self._in_lot_num_depth > 0:
            self._lot_num_parts.append(data)
        if self._in_desc_depth > 0:
            self._desc_parts.append(data)
        if self._in_price_depth > 0:
            self._price_parts.append(data)
        if self._in_date_depth > 0:
            self._date_parts.append(data)

    def handle_endtag(self, tag: str) -> None:
        tag = tag.lower()
        if self._in_ignored:
            if tag == self._ignored_tag:
                self._in_ignored = False
                self._ignored_tag = ""
            return
        if not self._in_lot:
            return
        if self._in_lot_num_depth > 0:
            self._in_lot_num_depth -= 1
        if self._in_desc_depth > 0:
            self._in_desc_depth -= 1
        if self._in_price_depth > 0:
            self._in_price_depth -= 1
        if self._in_date_depth > 0:
            self._in_date_depth -= 1
        self._lot_depth -= 1
        if self._lot_depth <= 0:
            self._flush_lot()
            self._in_lot = False

    def _flush_lot(self) -> None:
        desc = clean_whitespace(" ".join(self._desc_parts))
        price_raw = clean_whitespace(" ".join(self._price_parts))
        if not desc or not price_raw:
            return
        m_real = REALIZED_EXTRACT_RE.search(price_raw)
        price_text = m_real.group(1).strip() if m_real else price_raw

        lot_raw = clean_whitespace(" ".join(self._lot_num_parts))
        m_lot = LOT_NUMBER_RE.search(lot_raw)
        lot_num = (m_lot.group(1) if m_lot else lot_raw.strip("# ")) or self._lot_id

        self.lots.append(
            RawLotRecord(
                title=desc,
                price_text=price_text,
                lot_number=lot_num,
                date_text=clean_whitespace(" ".join(self._date_parts)),
                source_url=self._url,
            )
        )


def parse_sixbid_html(path: str) -> list[RawLotRecord]:
    with open(path, "r", encoding="utf-8", errors="replace") as fh:
        content = fh.read()
    parser = _SixbidHtmlParser()
    parser.feed(content)
    return parser.lots


def parse_sixbid_csv(path: str) -> list[RawLotRecord]:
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

            title = pick("description", "title", "lot_description", "coin", "item")
            price = pick("hammer", "realized", "result", "ergebnis", "sale_price", "price")
            if not title or not price:
                continue
            lots.append(
                RawLotRecord(
                    title=title,
                    price_text=price,
                    lot_number=pick("lot", "lot_number", "los", "id"),
                    date_text=pick("auction_date", "sale_date", "date", "datum"),
                    source_url=pick("url", "source_url", "link"),
                    currency_hint=pick("currency", "währung", "curr"),
                    country_hint=pick("country", "issuer", "land"),
                    catalog_system_hint=pick("catalog_system", "catalog", "reference_system"),
                    catalog_code_hint=pick("catalog_code", "reference", "km", "spink", "ric", "pick", "code"),
                    condition_hint=pick("grade", "condition", "erhaltung", "state"),
                )
            )
        return lots


def build_omc_document(
    input_path: str,
    default_country: str = "",
    default_catalog_system: str = "KM",
    default_currency: str = "EUR",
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
            raw_lots.extend(parse_sixbid_html(fpath))
        else:
            raw_lots.extend(parse_sixbid_csv(fpath))

    fallback_currency = default_currency.strip().upper() or "EUR"
    source_name = clean_whitespace(source_name_override) or "Sixbid Archive"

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

        lot_scope = classify_coin_scope(lot.title)
        if lot_scope != "single":
            skipped_non_comparable += 1
            continue

        pub_sys, cat_code = extract_coin_catalog_ref(
            title=lot.title,
            default_catalog_system=default_catalog_system,
            explicit_system=lot.catalog_system_hint,
            explicit_code=lot.catalog_code_hint,
        )
        if not cat_code:
            skipped_no_code += 1
            continue

        country = lot.country_hint or detect_country(lot.title, default_country=default_country)
        market_state, grade_label = detect_coin_state(lot.title, lot.condition_hint)
        fault_tags = detect_coin_faults(lot.title)
        sale_date = parse_sale_date(lot.date_text) or parse_sale_date(event_date_override)
        if sale_date:
            parsed_dates.append(sale_date)
        currency_counts[currency] = currency_counts.get(currency, 0) + 1

        entry: dict[str, Any] = {
            "lot_number": lot.lot_number or str(idx),
            "country": country,
            "catalog_system": pub_sys,
            "catalog_code": cat_code,
            "lot_scope": "single",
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
        if lot.source_url:
            entry["source_url"] = lot.source_url
        comps.append(entry)

    if skipped_unsold > 0:
        warnings.append(f"Skipped {skipped_unsold} unsold / passed Sixbid lot(s).")
    if skipped_no_code > 0:
        warnings.append(f"Skipped {skipped_no_code} lot(s) with no recognizable coin/banknote catalog reference.")
    if not raw_lots:
        warnings.append("No Sixbid auction lots were detected in the input file.")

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
        "single_item_lots": len(comps),
        "set_lots": 0,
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
        "name": "Sixbid Auction Archive to OMC Converter",
        "description": (
            "Converts saved Sixbid coin & banknote auction archive pages (.html / .csv / .tsv) "
            "into an Omnix Market Comps (.omc.json) feed."
        ),
        "inputs": [
            {
                "key": "input_path",
                "label": "Sixbid Archive HTML / CSV File",
                "type": "file",
                "required": True,
                "placeholder": "/path/to/sixbid-archive.html",
            },
            {
                "key": "output_path",
                "label": "Output .omc.json File",
                "type": "output_file",
                "required": True,
                "placeholder": "/path/to/sixbid-archive.omc.json",
                "suggestFromKey": "input_path",
                "suggestExtension": ".omc.json",
            },
            {
                "key": "default_country",
                "label": "Default Country (optional)",
                "type": "text",
                "required": False,
                "placeholder": "Germany",
            },
            {
                "key": "default_catalog_system",
                "label": "Default Catalog System",
                "type": "text",
                "required": False,
                "defaultValue": "KM",
                "placeholder": "KM",
            },
            {
                "key": "buyers_premium_pct",
                "label": "Buyer's Premium % (optional, e.g. 20)",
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
            default_catalog_system=str(req.get("default_catalog_system") or "KM").strip() or "KM",
            default_currency=str(req.get("default_currency") or "EUR").strip() or "EUR",
            source_name_override=str(req.get("source_name") or "").strip(),
            event_date_override=str(req.get("event_date") or "").strip(),
            buyers_premium_pct=parse_non_negative_float(req.get("buyers_premium_pct"), 0.0),
        )
    )


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Convert Sixbid auction archive HTML/CSV into Omnix Market Comps (.omc.json)."
    )
    parser.add_argument("--describe", action="store_true")
    parser.add_argument("--ipc", action="store_true")
    parser.add_argument("--input", "-i", help="Input Sixbid HTML/CSV/TSV file or directory.")
    parser.add_argument("--output", "-o", help="Output .omc.json file path.")
    parser.add_argument("--country", default="")
    parser.add_argument("--catalog-system", default="KM")
    parser.add_argument("--currency", default="EUR")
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
