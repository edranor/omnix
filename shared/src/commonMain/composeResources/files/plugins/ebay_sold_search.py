#!/usr/bin/env python3
"""
Omnix Bundled Plugin: eBay Multi-Item Sold Search Launcher
==========================================================
Runs from Omnix Catalog or Inventory (table menu, row menu, or item details).
Reads one or more ReferenceItemModel JSON records from stdin, builds compact
eBay Boolean OR-group Sold search URLs (up to 240 results/page) scoped by
country, publisher, and eBay category, and opens them in your default browser.

When the matched items exceed `--max-tabs` (default: 3), generates a clean,
self-contained local HTML launcher page with 1-click buttons for every batch
(both eBay Sold and Seller Hub 3-Year Product Research) so your browser is
never flooded with dozens of tabs.

Pairs directly with `ebay_to_omc.py`:
  1. Filter in Omnix Catalog/Inventory -> More Actions -> eBay Multi-Item Sold Search
  2. Save the opened eBay Sold page(s) (Ctrl+S -> Webpage, HTML Only)
  3. Valuation Assistant -> Run OMC Converter -> eBay Sold (HTML / CSV) to OMC Converter

Uses only the Python 3 standard library (zero external dependencies).
"""

from __future__ import annotations

import argparse
from dataclasses import dataclass, field
from datetime import datetime, timezone
import html
import json
import os
from pathlib import Path
import re
import sys
import tempfile
from typing import Any
from urllib.parse import quote_plus
import webbrowser

DEFAULT_SITE = "ebay.co.uk"
DEFAULT_BATCH_SIZE = 15
DEFAULT_MAX_TABS = 3
DEFAULT_MAX_QUERY_LEN = 280
DEFAULT_EXCLUSIONS = ("lot", "bundle", "collection", "mixture", "album", "reprint", "forgery")

SITE_TO_MARKETPLACE: dict[str, str] = {
    "ebay.co.uk": "EBAY-GB",
    "ebay.com": "EBAY-US",
    "ebay.de": "EBAY-DE",
    "ebay.fr": "EBAY-FR",
    "ebay.it": "EBAY-IT",
    "ebay.es": "EBAY-ES",
    "ebay.com.au": "EBAY-AU",
    "ebay.ca": "EBAY-CA",
}

CATEGORY_SACAT_MAP: dict[str, str] = {
    "stamps": "260",
    "stamp": "260",
    "postal_history": "260",
    "covers": "260",
    "coins": "11116",
    "coin": "11116",
    "banknotes": "11116",
    "banknote": "11116",
    "medals": "11116",
    "exonumia": "11116",
}

# Preferred publisher ordering when an item has multiple allCatalogs entries and no default catalogCode
PREFERRED_PUBLISHERS = ("SG", "Sc", "Mi", "YT", "KM", "Spink")

PUBLISHER_CODE_ALIASES: dict[str, str] = {
    "stanley gibbons": "SG",
    "stanley gibbons concise": "SG",
    "gibbons": "SG",
    "sg": "SG",
    "scott": "Sc",
    "sc": "Sc",
    "michel": "Mi",
    "mi": "Mi",
    "yvert": "YT",
    "yvert et tellier": "YT",
    "yvert & tellier": "YT",
    "yt": "YT",
    "krause": "KM",
    "krause mishler": "KM",
    "km": "KM",
    "spink": "Spink",
}

# Publisher codes that are meaningful as eBay search keywords
SEARCHABLE_PUBLISHER_CODES: dict[str, str] = {
    "SG": "SG",
    "Sc": "Scott",
    "Mi": "Michel",
    "YT": "Yvert",
    "KM": "KM",
    "Spink": "Spink",
}

COUNTRY_SEARCH_TERMS: dict[str, str] = {
    "great britain": '(GB,"Great Britain")',
    "united kingdom": '(GB,"Great Britain")',
    "united kingdom of great britain and northern ireland": '(GB,"Great Britain")',
    "united kingdom of great britain & northern ireland": '(GB,"Great Britain")',
    "uk": '(GB,"Great Britain")',
    "gb": '(GB,"Great Britain")',
    "united states": '(US,USA,"United States")',
    "united states of america": '(US,USA,"United States")',
    "usa": '(US,USA,"United States")',
    "us": '(US,USA,"United States")',
}

# Catalog series prefixes that must NOT be stripped as a 2-letter ISO country prefix
PROTECTED_SERIES_PREFIXES = {"ms", "sb", "pp", "fd", "bk", "pd", "os", "sg", "sc", "mi", "yt", "sn", "km"}
LEADING_COUNTRY_PREFIX_RE = re.compile(r"^([A-Za-z]{2,3}(?:-[A-Za-z]{2,4})?)[\s\-/]+([A-Za-z]{0,4}\d.*)$")
LEADING_PUB_PREFIX_RE = re.compile(r"^([A-Za-z]+)\s*\.?\s*#?\s*(\d.*)$")
NATURAL_SORT_RE = re.compile(r"(\d+)")


@dataclass
class ExtractedItemRef:
    item_id: str
    title: str
    country_display: str
    country_key: str
    category_key: str
    publisher_code: str
    catalog_code: str
    issue_year: int | None = None


@dataclass
class SearchBatch:
    label: str
    country_display: str
    category_key: str
    publisher_code: str
    codes: list[str]
    item_count: int
    sold_query: str
    sold_url: str
    research_query: str
    research_url: str
    sacat: str = ""


@dataclass
class SearchPlan:
    total_input_items: int
    processed_items: int
    skipped_unscoped_items: int
    batches: list[SearchBatch] = field(default_factory=list)
    broad_sweeps: list[SearchBatch] = field(default_factory=list)


def clean_whitespace(text: str) -> str:
    return re.sub(r"\s+", " ", text or "").strip()


def normalize_publisher_code(raw_code: str, raw_name: str = "") -> str:
    for candidate in (raw_code, raw_name):
        norm = clean_whitespace(candidate).lower()
        if not norm:
            continue
        if norm in PUBLISHER_CODE_ALIASES:
            return PUBLISHER_CODE_ALIASES[norm]
        for alias, canon in PUBLISHER_CODE_ALIASES.items():
            if len(alias) >= 4 and alias in norm:
                return canon
    c = clean_whitespace(raw_code)
    # Ignore UUIDs or internal IDs like pub_1234
    if c and len(c) <= 6 and re.fullmatch(r"[A-Za-z]+", c):
        return c
    return ""


def strip_prefixes_for_search(raw_code: str, publisher_code: str, country_code: str = "") -> str:
    """Strips redundant publisher and leading ISO country prefixes (e.g. 'GB 509' -> '509', keeping 'MS3272')."""
    cleaned = clean_whitespace(raw_code)
    if not cleaned:
        return ""

    # Strip explicit publisher prefix if duplicated inside the value (e.g. 'SG 509' -> '509')
    if publisher_code:
        m_pub = LEADING_PUB_PREFIX_RE.match(cleaned)
        if m_pub and m_pub.group(1).lower() == publisher_code.lower():
            cleaned = m_pub.group(2).strip()
        elif " " in cleaned:
            head, tail = cleaned.split(" ", 1)
            if head.rstrip(".#").lower() == publisher_code.lower():
                cleaned = tail.strip()

    # Strip leading country code prefix (e.g. 'GB 509' -> '509', 'GB MS3272' -> 'MS3272')
    m_co = LEADING_COUNTRY_PREFIX_RE.match(cleaned)
    if m_co:
        lead = m_co.group(1)
        rest = m_co.group(2).strip()
        lead_lower = lead.lower()
        matches_explicit = bool(country_code) and lead_lower == country_code.strip().lower()
        is_iso_country = len(lead) == 2 and lead.isupper() and lead_lower not in PROTECTED_SERIES_PREFIXES
        if matches_explicit or is_iso_country:
            cleaned = rest

    # Collapse internal spaces/slashes if code is compact like '509 a' -> '509a'
    cleaned = re.sub(r"\s+", "", cleaned).rstrip(".")
    return cleaned


def _natural_sort_key(code: str) -> list[Any]:
    return [int(part) if part.isdigit() else part.lower() for part in NATURAL_SORT_RE.split(code)]


def _extract_country_info(item: dict[str, Any]) -> tuple[str, str, str]:
    short_name = clean_whitespace(str(item.get("countryShortName") or ""))
    full_name = clean_whitespace(str(item.get("countryName") or ""))
    code = clean_whitespace(str(item.get("countryCode") or ""))
    display = short_name or full_name or code
    key = (full_name or short_name or code).lower()
    return display, key, code


def _extract_category_key(item: dict[str, Any]) -> str:
    for field_name in ("categoryCode", "categoryName", "categoryId"):
        raw = item.get(field_name)
        if isinstance(raw, dict):
            raw = raw.get("value", "")
        text = clean_whitespace(str(raw or "")).lower()
        if not text:
            continue
        if "stamp" in text or "postal" in text or "cover" in text:
            return "stamps"
        if "coin" in text or "banknote" in text or "medal" in text or "exonumia" in text:
            return "coins"
    return ""


def _resolve_publisher_and_code(
    item: dict[str, Any],
    preferred_publisher: str = "",
    country_code: str = "",
) -> tuple[str, str]:
    pref_norm = normalize_publisher_code(preferred_publisher, preferred_publisher) or preferred_publisher.strip()
    all_catalogs = item.get("allCatalogs") or []
    if not isinstance(all_catalogs, list):
        all_catalogs = []

    # 1. If user requested a specific publisher (e.g. --publisher SG), match strictly in allCatalogs first
    if pref_norm:
        for cat in all_catalogs:
            if not isinstance(cat, dict):
                continue
            c_code = str(cat.get("code") or "")
            c_name = str(cat.get("name") or "")
            c_val = str(cat.get("value") or "").strip()
            if not c_val:
                continue
            norm_pub = normalize_publisher_code(c_code, c_name)
            if (
                norm_pub.lower() == pref_norm.lower()
                or c_code.strip().lower() == pref_norm.lower()
                or c_name.strip().lower() == pref_norm.lower()
            ):
                pub = norm_pub or pref_norm
                return pub, strip_prefixes_for_search(c_val, pub, country_code)

        # Fallback to primary catalogCode only if default catalog or prefix matches requested publisher
        primary_code = clean_whitespace(str(item.get("catalogCode") or ""))
        default_pub = normalize_publisher_code(
            str(item.get("defaultCatalogName") or ""),
            str(item.get("defaultCatalogFullName") or ""),
        )
        if primary_code and (
            default_pub.lower() == pref_norm.lower()
            or primary_code.lower().startswith(pref_norm.lower())
        ):
            pub = default_pub or pref_norm
            return pub, strip_prefixes_for_search(primary_code, pub, country_code)
        return "", ""

    # 2. Otherwise use the item's primary default catalogCode + defaultCatalogName/FullName
    primary_code = clean_whitespace(str(item.get("catalogCode") or ""))
    default_pub = normalize_publisher_code(
        str(item.get("defaultCatalogName") or ""),
        str(item.get("defaultCatalogFullName") or ""),
    )
    if primary_code and default_pub:
        return default_pub, strip_prefixes_for_search(primary_code, default_pub, country_code)

    # 3. Prefer well-known philatelic/numismatic publishers from allCatalogs
    parsed_catalogs: list[tuple[str, str]] = []
    for cat in all_catalogs:
        if not isinstance(cat, dict):
            continue
        c_val = clean_whitespace(str(cat.get("value") or ""))
        if not c_val:
            continue
        pub = normalize_publisher_code(str(cat.get("code") or ""), str(cat.get("name") or ""))
        if pub:
            parsed_catalogs.append((pub, strip_prefixes_for_search(c_val, pub, country_code)))

    for pref in PREFERRED_PUBLISHERS:
        for pub, val in parsed_catalogs:
            if pub.lower() == pref.lower() and val:
                return pub, val

    if parsed_catalogs:
        return parsed_catalogs[0]

    # 4. Bare primary catalogCode fallback (detect inline prefix like 'SG 509')
    if primary_code:
        m = LEADING_PUB_PREFIX_RE.match(primary_code)
        if m:
            inferred_pub = normalize_publisher_code(m.group(1))
            if inferred_pub:
                return inferred_pub, strip_prefixes_for_search(primary_code, inferred_pub, country_code)
        return "", strip_prefixes_for_search(primary_code, "", country_code)

    return "", ""


def extract_item_ref(item: dict[str, Any], preferred_publisher: str = "") -> ExtractedItemRef:
    # Support InventoryItemModel wrappers that nest `referenceItem`
    ref = item.get("referenceItem") if isinstance(item.get("referenceItem"), dict) else item
    item_id = str(ref.get("id") or item.get("id") or "")
    title = clean_whitespace(str(ref.get("title") or ""))
    country_display, country_key, country_code = _extract_country_info(ref)
    category_key = _extract_category_key(ref)
    pub_code, cat_code = _resolve_publisher_and_code(ref, preferred_publisher, country_code)
    raw_year = ref.get("issueYear")
    issue_year: int | None = None
    if isinstance(raw_year, int):
        issue_year = raw_year
    elif isinstance(raw_year, str) and raw_year.strip().isdigit():
        issue_year = int(raw_year.strip())

    return ExtractedItemRef(
        item_id=item_id,
        title=title,
        country_display=country_display,
        country_key=country_key,
        category_key=category_key,
        publisher_code=pub_code,
        catalog_code=cat_code,
        issue_year=issue_year,
    )


def format_country_token(country_display: str, country_key: str) -> str:
    if not country_display:
        return ""
    mapped = COUNTRY_SEARCH_TERMS.get(country_key.strip().lower())
    if mapped:
        return mapped
    if " " in country_display:
        return f'"{country_display}"'
    return country_display


def format_research_country_token(country_display: str, country_key: str) -> str:
    key = country_key.strip().lower()
    if key in ("great britain", "united kingdom", "united kingdom of great britain and northern ireland",
               "united kingdom of great britain & northern ireland", "uk", "gb"):
        return "GB"
    if key in ("united states", "united states of america", "usa", "us"):
        return "USA"
    return country_display


def build_ebay_sold_url(query: str, site: str = DEFAULT_SITE, sacat: str = "") -> str:
    clean_site = site.strip().lower().removeprefix("https://").removeprefix("http://").removeprefix("www.").strip("/")
    if not clean_site:
        clean_site = DEFAULT_SITE
    params = [
        f"_nkw={quote_plus(query)}",
        "LH_Sold=1",
        "LH_Complete=1",
        "_ipg=240",
    ]
    if sacat:
        params.append(f"_sacat={sacat}")
    return f"https://www.{clean_site}/sch/i.html?" + "&".join(params)


def build_product_research_url(query: str, site: str = DEFAULT_SITE, day_range: int = 1095) -> str:
    clean_site = site.strip().lower().removeprefix("https://").removeprefix("http://").removeprefix("www.").strip("/")
    if not clean_site:
        clean_site = DEFAULT_SITE
    marketplace = SITE_TO_MARKETPLACE.get(clean_site, "EBAY-GB")
    params = [
        f"marketplace={marketplace}",
        f"keywords={quote_plus(query)}",
        f"dayRange={day_range}",
        "tabName=SOLD",
    ]
    return f"https://www.{clean_site}/sh/research?" + "&".join(params)


def _format_exclusions(use_exclusions: bool) -> str:
    if not use_exclusions:
        return ""
    return "-(" + ",".join(DEFAULT_EXCLUSIONS) + ")"


def _build_sold_query(
    country_display: str,
    country_key: str,
    publisher_code: str,
    codes: list[str],
    use_exclusions: bool,
) -> str:
    parts: list[str] = []
    co_tok = format_country_token(country_display, country_key)
    if co_tok:
        parts.append(co_tok)
    pub_tok = SEARCHABLE_PUBLISHER_CODES.get(publisher_code, publisher_code)
    if pub_tok:
        parts.append(pub_tok)
    if len(codes) == 1:
        parts.append(codes[0])
    elif len(codes) > 1:
        parts.append("(" + ",".join(codes) + ")")
    excl = _format_exclusions(use_exclusions)
    if excl:
        parts.append(excl)
    return " ".join(parts).strip()


def _build_research_query(
    country_display: str,
    country_key: str,
    publisher_code: str,
    codes: list[str],
) -> str:
    parts: list[str] = []
    co_tok = format_research_country_token(country_display, country_key)
    if co_tok:
        parts.append(co_tok)
    pub_tok = SEARCHABLE_PUBLISHER_CODES.get(publisher_code, publisher_code)
    if pub_tok:
        parts.append(pub_tok)
    if len(codes) == 1:
        parts.append(codes[0])
    elif len(codes) > 1:
        parts.append("(" + ",".join(codes[:10]) + ")")
    return " ".join(parts).strip()


def _chunk_codes(
    country_display: str,
    country_key: str,
    publisher_code: str,
    codes: list[str],
    batch_size: int,
    max_query_len: int,
    use_exclusions: bool,
) -> list[list[str]]:
    chunks: list[list[str]] = []
    current: list[str] = []
    effective_batch = max(1, batch_size)
    for code in codes:
        trial = current + [code]
        trial_query = _build_sold_query(country_display, country_key, publisher_code, trial, use_exclusions)
        if current and (len(trial) > effective_batch or len(trial_query) > max_query_len):
            chunks.append(current)
            current = [code]
        else:
            current = trial
    if current:
        chunks.append(current)
    return chunks


def _infer_era_hint(country_key: str, years: list[int]) -> str:
    if not years:
        return ""
    lo, hi = min(years), max(years)
    if lo == hi:
        return str(lo)
    if country_key in ("great britain", "united kingdom", "gb", "uk",
                       "united kingdom of great britain and northern ireland",
                       "united kingdom of great britain & northern ireland"):
        if 1937 <= lo and hi <= 1952:
            return "KGVI"
        if 1911 <= lo and hi <= 1936:
            return "KGV"
        if 1902 <= lo and hi <= 1910:
            return "KEVII"
        if 1840 <= lo and hi <= 1901:
            return "QV"
        if 1952 <= lo and hi <= 2022:
            return "QEII"
    return f"{lo}-{hi}" if hi - lo <= 5 else ""


def build_search_plan(
    raw_items: list[dict[str, Any]],
    site: str = DEFAULT_SITE,
    preferred_publisher: str = "",
    batch_size: int = DEFAULT_BATCH_SIZE,
    max_query_len: int = DEFAULT_MAX_QUERY_LEN,
    max_items: int = 0,
    use_exclusions: bool = True,
) -> SearchPlan:
    total_input = len(raw_items)
    sliced = raw_items[:max_items] if max_items > 0 else raw_items

    extracted = [extract_item_ref(item, preferred_publisher=preferred_publisher) for item in sliced]

    # Group items that have catalog codes by (country_key, category_key, publisher_code)
    grouped: dict[tuple[str, str, str], list[ExtractedItemRef]] = {}
    fallback_items: list[ExtractedItemRef] = []

    for ref in extracted:
        if ref.catalog_code:
            gkey = (ref.country_key, ref.category_key, ref.publisher_code)
            grouped.setdefault(gkey, []).append(ref)
        elif ref.title:
            fallback_items.append(ref)

    batches: list[SearchBatch] = []
    broad_sweeps: list[SearchBatch] = []
    skipped = 0

    for (country_key, category_key, publisher_code), refs in sorted(grouped.items()):
        country_display = next((r.country_display for r in refs if r.country_display), "")
        sacat = CATEGORY_SACAT_MAP.get(category_key, "")

        # Deduplicate codes and sort naturally
        unique_codes = sorted({r.catalog_code for r in refs}, key=_natural_sort_key)
        chunks = _chunk_codes(
            country_display=country_display,
            country_key=country_key,
            publisher_code=publisher_code,
            codes=unique_codes,
            batch_size=batch_size,
            max_query_len=max_query_len,
            use_exclusions=use_exclusions,
        )
        pub_label = publisher_code or "Catalog"
        for idx, chunk in enumerate(chunks, start=1):
            span = chunk[0] if len(chunk) == 1 else f"{chunk[0]}..{chunk[-1]}"
            co_prefix = f"{country_display} " if country_display else ""
            label = f"{co_prefix}{pub_label} {span} ({len(chunk)} code{'s' if len(chunk) != 1 else ''})"
            if len(chunks) > 1:
                label = f"Batch {idx}/{len(chunks)} — {label}"

            sold_q = _build_sold_query(country_display, country_key, publisher_code, chunk, use_exclusions)
            res_q = _build_research_query(country_display, country_key, publisher_code, chunk)
            batches.append(
                SearchBatch(
                    label=label,
                    country_display=country_display,
                    category_key=category_key,
                    publisher_code=publisher_code,
                    codes=chunk,
                    item_count=len(chunk),
                    sold_query=sold_q,
                    sold_url=build_ebay_sold_url(sold_q, site=site, sacat=sacat),
                    research_query=res_q,
                    research_url=build_product_research_url(res_q, site=site),
                    sacat=sacat,
                )
            )

        # Build a broad country/era sweep link when a group spans multiple batches
        if len(chunks) > 1:
            years = [r.issue_year for r in refs if r.issue_year is not None]
            era = _infer_era_hint(country_key, years)
            sweep_parts = [
                p
                for p in (
                    format_country_token(country_display, country_key),
                    era,
                    SEARCHABLE_PUBLISHER_CODES.get(publisher_code, publisher_code),
                    _format_exclusions(use_exclusions),
                )
                if p
            ]
            sweep_q = " ".join(sweep_parts).strip()
            res_sweep_parts = [
                p
                for p in (
                    format_research_country_token(country_display, country_key),
                    era,
                    SEARCHABLE_PUBLISHER_CODES.get(publisher_code, publisher_code),
                )
                if p
            ]
            res_sweep_q = " ".join(res_sweep_parts).strip()
            broad_sweeps.append(
                SearchBatch(
                    label=f"Broad Sweep: {country_display or 'All'} {era} {pub_label} ({len(unique_codes)} items)".replace("  ", " ").strip(),
                    country_display=country_display,
                    category_key=category_key,
                    publisher_code=publisher_code,
                    codes=[],
                    item_count=len(unique_codes),
                    sold_query=sweep_q,
                    sold_url=build_ebay_sold_url(sweep_q, site=site, sacat=sacat),
                    research_query=res_sweep_q,
                    research_url=build_product_research_url(res_sweep_q, site=site),
                    sacat=sacat,
                )
            )

    # Fallback for items without catalog codes (only if <= 5 items so we don't spam noise)
    if fallback_items and not batches and len(fallback_items) <= 5:
        for ref in fallback_items:
            sacat = CATEGORY_SACAT_MAP.get(ref.category_key, "")
            parts = [
                p
                for p in (
                    format_country_token(ref.country_display, ref.country_key),
                    str(ref.issue_year) if ref.issue_year else "",
                    ref.title,
                    _format_exclusions(use_exclusions),
                )
                if p
            ]
            sold_q = " ".join(parts).strip()
            res_q = " ".join(
                p
                for p in (
                    format_research_country_token(ref.country_display, ref.country_key),
                    str(ref.issue_year) if ref.issue_year else "",
                    ref.title,
                )
                if p
            ).strip()
            batches.append(
                SearchBatch(
                    label=f"{ref.country_display} {ref.title}".strip(),
                    country_display=ref.country_display,
                    category_key=ref.category_key,
                    publisher_code="",
                    codes=[],
                    item_count=1,
                    sold_query=sold_q,
                    sold_url=build_ebay_sold_url(sold_q, site=site, sacat=sacat),
                    research_query=res_q,
                    research_url=build_product_research_url(res_q, site=site),
                    sacat=sacat,
                )
            )
    else:
        skipped += len(fallback_items)

    return SearchPlan(
        total_input_items=total_input,
        processed_items=len(sliced),
        skipped_unscoped_items=skipped,
        batches=batches,
        broad_sweeps=broad_sweeps,
    )


def render_checklist_html(plan: SearchPlan, site: str) -> str:
    now_str = datetime.now(timezone.utc).strftime("%Y-%m-%d %H:%M UTC")
    cards_html: list[str] = []

    if plan.broad_sweeps:
        sweep_items = []
        for s in plan.broad_sweeps:
            sweep_items.append(
                f"""
                <div class="card sweep">
                  <div class="title">{html.escape(s.label)}</div>
                  <div class="query"><code>{html.escape(s.sold_query)}</code></div>
                  <div class="actions">
                    <a class="btn primary" href="{html.escape(s.sold_url)}" target="_blank" rel="noopener">Open eBay Sold (240/page)</a>
                    <a class="btn secondary" href="{html.escape(s.research_url)}" target="_blank" rel="noopener">Open Seller Hub 3-Year Research</a>
                  </div>
                </div>
                """
            )
        cards_html.append("<h2>Broad Country / Era Sweeps</h2>" + "\n".join(sweep_items))

    batch_items = []
    for b in plan.batches:
        codes_preview = ", ".join(b.codes) if b.codes else "(title search)"
        batch_items.append(
            f"""
            <div class="card">
              <div class="title">{html.escape(b.label)}</div>
              <div class="meta">Codes: {html.escape(codes_preview)}</div>
              <div class="query"><code>{html.escape(b.sold_query)}</code></div>
              <div class="actions">
                <a class="btn primary" href="{html.escape(b.sold_url)}" target="_blank" rel="noopener">Open eBay Sold (240/page)</a>
                <a class="btn secondary" href="{html.escape(b.research_url)}" target="_blank" rel="noopener">Open Seller Hub 3-Year Research</a>
              </div>
            </div>
            """
        )
    cards_html.append(f"<h2>Targeted Multi-Item Batches ({len(plan.batches)})</h2>" + "\n".join(batch_items))

    return f"""<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <title>Omnix — eBay Multi-Item Sold Search ({html.escape(site)})</title>
  <style>
    body {{ font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; margin: 28px auto; max-width: 960px; padding: 0 16px; color: #1c1f24; background: #f6f8fa; }}
    h1 {{ margin: 0 0 6px; font-size: 22px; }}
    h2 {{ margin: 24px 0 10px; font-size: 16px; color: #384152; }}
    .sub {{ color: #57606a; font-size: 13px; margin-bottom: 16px; }}
    .tip {{ background: #eef6ff; border: 1px solid #b6d4fe; border-radius: 8px; padding: 12px 14px; font-size: 13px; margin-bottom: 18px; }}
    .card {{ background: #fff; border: 1px solid #d0d7de; border-radius: 10px; padding: 14px 16px; margin-bottom: 12px; }}
    .card.sweep {{ border-color: #218bff; background: #f8fbff; }}
    .title {{ font-weight: 600; font-size: 15px; margin-bottom: 4px; }}
    .meta {{ font-size: 12px; color: #57606a; margin-bottom: 8px; }}
    .query {{ background: #f6f8fa; border-radius: 6px; padding: 6px 8px; font-size: 12px; overflow-x: auto; margin-bottom: 10px; }}
    .actions {{ display: flex; gap: 10px; flex-wrap: wrap; }}
    .btn {{ display: inline-block; padding: 7px 13px; border-radius: 6px; text-decoration: none; font-size: 13px; font-weight: 500; }}
    .btn.primary {{ background: #0969da; color: #fff; }}
    .btn.primary:hover {{ background: #0550ae; }}
    .btn.secondary {{ background: #eaeef2; color: #1c1f24; }}
    .btn.secondary:hover {{ background: #d8dee4; }}
  </style>
</head>
<body>
  <h1>Omnix — eBay Multi-Item Sold Search</h1>
  <div class="sub">Generated {html.escape(now_str)} • Site: <strong>{html.escape(site)}</strong> • {plan.processed_items} item(s) across {len(plan.batches)} batch(es)</div>
  <div class="tip">
    <strong>Workflow:</strong> Click any batch below to open eBay Sold results (240/page), press <strong>Ctrl+S</strong> (<em>Webpage, HTML Only</em>),
    then import into Omnix via <strong>Valuation Assistant → Comparable Sales &amp; Spot → Run OMC Converter → eBay Sold (HTML / CSV) to OMC Converter</strong>.
  </div>
  {"".join(cards_html)}
</body>
</html>
"""


def write_checklist_file(plan: SearchPlan, site: str) -> str:
    stamp = datetime.now(timezone.utc).strftime("%Y%m%d_%H%M%S")
    path = os.path.join(tempfile.gettempdir(), f"omnix_ebay_sold_search_{stamp}.html")
    with open(path, "w", encoding="utf-8") as fh:
        fh.write(render_checklist_html(plan, site=site))
    return path


def path_to_file_uri(file_path: str) -> str:
    return Path(file_path).resolve().as_uri()


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Build and open eBay Multi-Item Sold searches from Omnix catalog/inventory items."
    )
    parser.add_argument("--site", default=DEFAULT_SITE, help=f"eBay domain (default: {DEFAULT_SITE}).")
    parser.add_argument("--mode", choices=("sold", "research"), default="sold", help="Direct launch target (default: sold).")
    parser.add_argument("--publisher", default="", help="Preferred publisher code/name (e.g. SG, Scott, Michel, KM).")
    parser.add_argument("--batch-size", type=int, default=DEFAULT_BATCH_SIZE, help=f"Max catalog codes per query (default: {DEFAULT_BATCH_SIZE}).")
    parser.add_argument("--max-query-len", type=int, default=DEFAULT_MAX_QUERY_LEN, help=f"Max query character length (default: {DEFAULT_MAX_QUERY_LEN}).")
    parser.add_argument("--max-tabs", type=int, default=DEFAULT_MAX_TABS, help=f"Open checklist HTML instead of direct tabs above this count (default: {DEFAULT_MAX_TABS}).")
    parser.add_argument("--max-items", type=int, default=0, help="Optional cap on number of input items processed (0 = unlimited).")
    parser.add_argument("--no-exclusions", action="store_true", help="Do not append negative keywords like -(lot,bundle,...).")
    parser.add_argument("--checklist", action="store_true", help="Always open the local HTML checklist page instead of direct eBay tabs.")
    parser.add_argument("--dry-run", action="store_true", help="Return planned URLs in JSON without opening a browser.")
    args = parser.parse_args(argv)

    raw_stdin = sys.stdin.read().strip()
    if not raw_stdin:
        print(json.dumps({"success": False, "errorMessage": "No items provided on stdin. Run from Catalog or Inventory table/row menu."}))
        return 1

    try:
        parsed = json.loads(raw_stdin)
    except json.JSONDecodeError as exc:
        print(json.dumps({"success": False, "errorMessage": f"Invalid JSON input: {exc}"}))
        return 1

    if isinstance(parsed, dict):
        raw_items = [parsed]
    elif isinstance(parsed, list):
        raw_items = [x for x in parsed if isinstance(x, dict)]
    else:
        raw_items = []

    if not raw_items:
        print(json.dumps({"success": False, "errorMessage": "No valid catalog items found in selection."}))
        return 1

    plan = build_search_plan(
        raw_items=raw_items,
        site=args.site,
        preferred_publisher=args.publisher,
        batch_size=args.batch_size,
        max_query_len=args.max_query_len,
        max_items=args.max_items,
        use_exclusions=not args.no_exclusions,
    )

    if not plan.batches:
        msg = "No searchable catalog codes found in the matched items."
        if args.publisher:
            msg = f"No {args.publisher} catalog codes found in the matched items."
        print(json.dumps({"success": False, "errorMessage": msg}))
        return 1

    use_checklist = args.checklist or len(plan.batches) > max(1, args.max_tabs)
    opened_urls: list[str] = []
    checklist_path: str | None = None

    if use_checklist:
        if not args.dry_run:
            checklist_path = write_checklist_file(plan, site=args.site)
            webbrowser.open_new_tab(path_to_file_uri(checklist_path))
        display_msg = (
            f"Opened eBay Sold Search checklist ({len(plan.batches)} batches covering "
            f"{plan.processed_items} item(s)) to avoid flooding browser tabs. "
            f"Save each eBay Sold page (Ctrl+S) and import with eBay Sold to OMC."
        )
    else:
        for batch in plan.batches:
            url = batch.research_url if args.mode == "research" else batch.sold_url
            opened_urls.append(url)
            if not args.dry_run:
                webbrowser.open_new_tab(url)
        mode_label = "Seller Hub 3-Year Research" if args.mode == "research" else "eBay Sold"
        first_label = plan.batches[0].label
        if len(plan.batches) == 1:
            display_msg = (
                f"Opened {mode_label} for {first_label}. "
                f"Save page (Ctrl+S) and import via Run OMC Converter -> eBay Sold to OMC."
            )
        else:
            display_msg = (
                f"Opened {len(plan.batches)} {mode_label} tabs covering {plan.processed_items} item(s). "
                f"Save pages (Ctrl+S) and import via Run OMC Converter -> eBay Sold to OMC."
            )

    response: dict[str, Any] = {
        "success": True,
        "action": "NONE",
        "displayMessage": display_msg,
    }
    if args.dry_run:
        response["usedChecklist"] = use_checklist
        response["urls"] = [b.research_url if args.mode == "research" else b.sold_url for b in plan.batches]
        response["queries"] = [b.research_query if args.mode == "research" else b.sold_query for b in plan.batches]
        response["batchCount"] = len(plan.batches)
        response["broadSweepCount"] = len(plan.broad_sweeps)
    elif checklist_path:
        response["checklistPath"] = checklist_path

    print(json.dumps(response, ensure_ascii=False))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
