#!/usr/bin/env python3
"""
Omnix Bundled Plugin: eBay Sold (HTML / CSV) -> Omnix Market Comps (OMC) Converter
===================================================================================
Converts saved eBay Sold search pages (.html / .htm), saved eBay Seller Hub
Product Research (Terapeak) pages, or exported CSV/TSV files into an Omnix
Market Comps (`omnix_market_comps_v1`) JSON feed (`.omc.json`).

Uses only the Python 3 standard library (zero external dependencies).

Supports two execution modes:
1. Standalone CLI:
   python3 ebay_to_omc.py \
       --input ebay-sold-gb-kgvi.html \
       --output ebay-sold-gb-kgvi.omc.json \
       --country "Great Britain" \
       --catalog-system SG

2. Omnix Plugin JSON IPC (stdin -> stdout):
   Reads a JSON request from stdin:
   {
     "input_path": "/path/to/ebay-sold.html",
     "output_path": "/optional/path/to/ebay-sold.omc.json",
     "default_country": "Great Britain",
     "default_catalog_system": "SG",
     "skip_best_offer": true,
     "include_shipping": false,
     "omit_inline_json": true
   }
   Writes a JSON response to stdout containing `status`, `message`,
   `output_path`, `summary`, `warnings`, and (unless omitted) `omc_json`.
"""

from __future__ import annotations

import argparse
import csv
from dataclasses import dataclass
from datetime import datetime, timezone
from html.parser import HTMLParser
import io
import json
import os
import re
import sys
from typing import Any

OMC_FORMAT_VERSION = "omnix_market_comps_v1"
GENERATOR_NAME = "omnix-ebay-to-omc/1.0"

SUPPORTED_EXTENSIONS = {".html", ".htm", ".csv", ".tsv", ".txt"}

# Month lookup (English + common German/French eBay abbreviations)
MONTH_MAP: dict[str, int] = {
    "jan": 1, "january": 1, "januar": 1, "janvier": 1,
    "feb": 2, "february": 2, "februar": 2, "fev": 2, "fevrier": 2,
    "mar": 3, "march": 3, "marz": 3, "mars": 3,
    "apr": 4, "april": 4, "avr": 4, "avril": 4,
    "may": 5, "mai": 5,
    "jun": 6, "june": 6, "juni": 6, "juin": 6,
    "jul": 7, "july": 7, "juli": 7, "juil": 7, "juillet": 7,
    "aug": 8, "august": 8, "aout": 8,
    "sep": 9, "sept": 9, "september": 9, "septembre": 9,
    "oct": 10, "october": 10, "okt": 10, "oktober": 10, "octobre": 10,
    "nov": 11, "november": 11, "novembre": 11,
    "dec": 12, "december": 12, "dez": 12, "dezember": 12, "decembre": 12,
}

# Publisher prefix aliases -> canonical OMC catalog_system code
PUBLISHER_PREFIX_MAP: dict[str, str] = {
    "sg": "SG",
    "s.g": "SG",
    "s.g.": "SG",
    "gibbons": "SG",
    "stanley gibbons": "SG",
    "sc": "Sc",
    "sc.": "Sc",
    "scott": "Sc",
    "mi": "Mi",
    "mi.": "Mi",
    "michel": "Mi",
    "yt": "YT",
    "y&t": "YT",
    "yvert": "YT",
    "km": "KM",
    "km#": "KM",
    "krause": "KM",
    "spink": "Spink",
}

# Common countries for title detection (ordered longest-first to avoid partial matches)
COUNTRY_PATTERNS: list[tuple[re.Pattern[str], str]] = [
    (re.compile(r"\b(?:great\s+britain|united\s+kingdom|g\.?b\.?|u\.?k\.?)\b", re.IGNORECASE), "Great Britain"),
    (re.compile(r"\b(?:united\s+states|u\.?s\.?a\.?)\b", re.IGNORECASE), "United States"),
    (re.compile(r"\bfalkland\s+is(?:lands|\.)?\b", re.IGNORECASE), "Falkland Islands"),
    (re.compile(r"\bnew\s+zealand\b", re.IGNORECASE), "New Zealand"),
    (re.compile(r"\bsouth\s+africa\b", re.IGNORECASE), "South Africa"),
    (re.compile(r"\bhong\s+kong\b", re.IGNORECASE), "Hong Kong"),
    (re.compile(r"\bisle\s+of\s+man\b", re.IGNORECASE), "Isle of Man"),
    (re.compile(r"\bchannel\s+islands\b", re.IGNORECASE), "Channel Islands"),
    (re.compile(r"\bbechuanaland\b", re.IGNORECASE), "Bechuanaland"),
    (re.compile(r"\btrinidad\s+(?:&|and)\s+tobago\b", re.IGNORECASE), "Trinidad and Tobago"),
    (re.compile(r"\bturks\s+(?:&|and)\s+caicos\b", re.IGNORECASE), "Turks and Caicos Islands"),
    (re.compile(r"\bcayman\s+is(?:lands|\.)?\b", re.IGNORECASE), "Cayman Islands"),
    (re.compile(r"\bsolomon\s+is(?:lands|\.)?\b", re.IGNORECASE), "Solomon Islands"),
    (re.compile(r"\bst\.?\s+helena\b", re.IGNORECASE), "Saint Helena"),
    (re.compile(r"\bst\.?\s+lucia\b", re.IGNORECASE), "Saint Lucia"),
    (re.compile(r"\bst\.?\s+vincent\b", re.IGNORECASE), "Saint Vincent"),
    (re.compile(r"\baustralia\b", re.IGNORECASE), "Australia"),
    (re.compile(r"\bcanada\b", re.IGNORECASE), "Canada"),
    (re.compile(r"\bgermany\b", re.IGNORECASE), "Germany"),
    (re.compile(r"\bfrance\b", re.IGNORECASE), "France"),
    (re.compile(r"\bitaly\b", re.IGNORECASE), "Italy"),
    (re.compile(r"\bireland\b", re.IGNORECASE), "Ireland"),
    (re.compile(r"\bguernsey\b", re.IGNORECASE), "Guernsey"),
    (re.compile(r"\bjersey\b", re.IGNORECASE), "Jersey"),
    (re.compile(r"\bgibraltar\b", re.IGNORECASE), "Gibraltar"),
    (re.compile(r"\bmalta\b", re.IGNORECASE), "Malta"),
    (re.compile(r"\bcyprus\b", re.IGNORECASE), "Cyprus"),
    (re.compile(r"\bbermuda\b", re.IGNORECASE), "Bermuda"),
    (re.compile(r"\bbarbados\b", re.IGNORECASE), "Barbados"),
    (re.compile(r"\bbahamas\b", re.IGNORECASE), "Bahamas"),
    (re.compile(r"\bjamaica\b", re.IGNORECASE), "Jamaica"),
    (re.compile(r"\brhodesia\b", re.IGNORECASE), "Rhodesia"),
    (re.compile(r"\bindia\b", re.IGNORECASE), "India"),
    (re.compile(r"\bsingapore\b", re.IGNORECASE), "Singapore"),
    (re.compile(r"\bmalaya\b", re.IGNORECASE), "Malaya"),
    (re.compile(r"\bmalaysia\b", re.IGNORECASE), "Malaysia"),
    (re.compile(r"\bjapan\b", re.IGNORECASE), "Japan"),
    (re.compile(r"\bchina\b", re.IGNORECASE), "China"),
    (re.compile(r"\bswitzerland\b", re.IGNORECASE), "Switzerland"),
    (re.compile(r"\bnetherlands\b", re.IGNORECASE), "Netherlands"),
    (re.compile(r"\bbelgium\b", re.IGNORECASE), "Belgium"),
    (re.compile(r"\baustria\b", re.IGNORECASE), "Austria"),
    (re.compile(r"\bspain\b", re.IGNORECASE), "Spain"),
    (re.compile(r"\bportugal\b", re.IGNORECASE), "Portugal"),
    (re.compile(r"\bsweden\b", re.IGNORECASE), "Sweden"),
    (re.compile(r"\bnorway\b", re.IGNORECASE), "Norway"),
    (re.compile(r"\bdenmark\b", re.IGNORECASE), "Denmark"),
]

# Price & currency patterns
PRICE_RANGE_RE = re.compile(
    r"(?:£|\$|€|US\s*\$|AU\s*\$|A\$|C\s*\$|CA\s*\$|GBP|USD|EUR)\s*[\d,]+(?:\.\d{1,2})?"
    r"\s+to\s+"
    r"(?:£|\$|€|US\s*\$|AU\s*\$|A\$|C\s*\$|CA\s*\$|GBP|USD|EUR)?\s*[\d,]+(?:\.\d{1,2})?",
    re.IGNORECASE,
)
PRICE_TOKEN_RE = re.compile(
    r"(US\s*\$|AU\s*\$|A\$|C\s*\$|CA\s*\$|NZ\s*\$|GBP|USD|EUR|AUD|CAD|CHF|£|\$|€)\s*([\d,]+(?:\.\d{1,2})?)",
    re.IGNORECASE,
)
SHIPPING_FREE_RE = re.compile(r"\bfree\s+(?:postage|shipping|delivery|p&p|international)\b", re.IGNORECASE)
SHIPPING_COST_RE = re.compile(
    r"(?:\+\s*)?(US\s*\$|AU\s*\$|A\$|C\s*\$|CA\s*\$|GBP|USD|EUR|£|\$|€)\s*([\d,]+(?:\.\d{1,2})?)"
    r"\s*(?:postage|shipping|delivery|p&p|estimate)?",
    re.IGNORECASE,
)

# Date patterns
ISO_DATE_RE = re.compile(r"\b(\d{4})-(\d{2})-(\d{2})\b")
DMY_TEXT_DATE_RE = re.compile(
    r"\b(\d{1,2})[\s.\-/]+([A-Za-z]{3,9})\.?[\s,\-/]+(\d{2,4})\b"
)
MDY_TEXT_DATE_RE = re.compile(
    r"\b([A-Za-z]{3,9})\.?\s+(\d{1,2}),?\s+(\d{2,4})\b"
)
DMY_SLASH_DATE_RE = re.compile(r"\b(\d{1,2})/(\d{1,2})/(\d{2,4})\b")

# eBay item ID extraction
ITEM_URL_RE = re.compile(r"(https?://[^/\"'\s]+/itm/(?:[^/\"'\s]+/)?(\d{9,15}))", re.IGNORECASE)
ITEM_ID_ONLY_RE = re.compile(r"/itm/(?:[^/\"'\s]+/)?(\d{9,15})", re.IGNORECASE)
PURE_ITEM_ID_RE = re.compile(r"^\d{9,15}$")

# Catalog code extraction from eBay listing titles
# Supports publisher + range (e.g. "SG 509-512", "SG 509/12", "Scott 286-289")
# and publisher + single (e.g. "SG 509", "SG509a", "SG MS3272", "KM# 894a")
PUB_TOKEN_PATTERN = r"(?:Stanley\s+Gibbons|S\.?G\.?|Gibbons|Scott|Sc\.?|Michel|Mi\.?|Yvert|Y&T|YT|KM#?|Spink)"
CODE_TOKEN_PATTERN = r"(?:[A-Za-z]{0,4}\d+[A-Za-z]{0,4}(?:\.\d+)?)"

PUB_COMMA_LIST_RE = re.compile(
    rf"\b({PUB_TOKEN_PATTERN})\s*\.?\s*#?\s*({CODE_TOKEN_PATTERN})\s*(?:,|&|\+)\s*(?:({PUB_TOKEN_PATTERN})\s*\.?\s*#?\s*)?({CODE_TOKEN_PATTERN})\b",
    re.IGNORECASE,
)
FOUR_DIGIT_YEAR_RE = re.compile(r"^(?:18[4-9]\d|19\d\d|20[0-3]\d)$")
PUB_RANGE_RE = re.compile(
    rf"\b({PUB_TOKEN_PATTERN})\s*\.?\s*#?\s*([A-Za-z]{{0,4}})(\d+)([A-Za-z]{{0,3}})\s*(?:-|/|to)\s*(?:{PUB_TOKEN_PATTERN}\s*\.?\s*#?\s*)?([A-Za-z]{{0,4}})(\d+)([A-Za-z]{{0,3}})\b",
    re.IGNORECASE,
)
PUB_SINGLE_RE = re.compile(
    rf"\b({PUB_TOKEN_PATTERN})\s*\.?\s*#?\s*([A-Za-z]{{0,4}}\d+[A-Za-z]{{0,4}})\b",
    re.IGNORECASE,
)
STANDALONE_RANGE_RE = re.compile(r"^([A-Za-z]{0,4})(\d+)([A-Za-z]{0,3})\s*[-/]\s*([A-Za-z]{0,4})(\d+)([A-Za-z]{0,3})$")
STANDALONE_SINGLE_RE = re.compile(r"^[A-Za-z]{0,4}\d+[A-Za-z]{0,4}$")

CAT_VALUE_RE = re.compile(
    r"\b(?:SG\s+)?(?:Cat\.?|CV|Cat\s+Val(?:ue)?)\s*[:.]?\s*(?:£|\$|€)?\s*([\d,]+(?:\.\d{1,2})?)",
    re.IGNORECASE,
)
ITEM_COUNT_RE = re.compile(
    r"(?:\((\d{1,3})\s*(?:v\.?|vals?|values?|stamps?)?\)|\bset\s+of\s+(\d{1,3})\b|\b(\d{1,3})\s*(?:values?|stamps?)\b)",
    re.IGNORECASE,
)

# Non-comparable listing indicators
COLLECTION_RE = re.compile(
    r"\b(?:job\s*lot|mixture|kiloware|collection|coll\.?|accumulation|remainder|stockbook|stock\s*book|"
    r"album\s*pages?|on\s+leaves|assortment|mixed\s+lot|estate\s+lot|bulk\s+lot|mystery\s+lot|lucky\s+dip|"
    r"bundle|selection\s+of|packet\s+of|box\s+of|binder|folder\s+of|various\s+stamps|off\s+paper|on\s+paper\s+lot)\b",
    re.IGNORECASE,
)
PARTIAL_SET_RE = re.compile(
    r"\b(?:short\s+set|part\s+set|part\s+of\s+set|incomplete\s+set|missing\s+(?:the|one|two|high|top|sg\s*\d)|"
    r"ex\.?\s+\d+|excl\.?|excluding|odds\s+from|choose\s+your|pick\s+your|you\s+choose)\b",
    re.IGNORECASE,
)
MULTIPLE_RE = re.compile(
    r"\b(?:horiz(?:ontal)?\.?\s+pair|vert(?:ical)?\.?\s+pair|imperf\.?\s+pair|se-?tenant\s+pair|"
    r"mint\s+pair|used\s+pair|\bpair\b|block\s+of\s+\d|blocks?\s+of|corner\s+block|plate\s+block|"
    r"cylinder\s+block|traffic\s+light\s+block|control\s+block|marginal\s+block|gutter\s+pair|"
    r"\bblocks?\b|strip\s+of\s+\d|strips\s+of\s+\d|tete-?beche\s+pair|complete\s+sheet|full\s+sheet|"
    r"half\s+sheet|sheetlet|booklet\s+pane|\bpane\b|\bx\s*[2-9]\b|\bx\s*\d{2,}\b)\b",
    re.IGNORECASE,
)
SPECIMEN_RE = re.compile(r"\bspecimen\b", re.IGNORECASE)
NON_GENUINE_OR_OTHER_RE = re.compile(
    r"\b(?:reprint|forgery|fake|facsimile|replica|reproduction|fantasy|cinderella|poster\s+stamp|"
    r"empty\s+album|binder\s+only|catalogue\s+book|catalog\s+book|price\s+guide|\d+\s+covers?)\b",
    re.IGNORECASE,
)

# Fault indicators -> flagged with has_faults = True (kept as comps so Omnix shows them unchecked by default)
FAULT_PATTERNS: list[tuple[str, re.Pattern[str]]] = [
    ("spacefiller", re.compile(r"\b(?:space\s*filler|filler\s+copy|damaged|faulty|defective|poor\s+condition)\b", re.IGNORECASE)),
    ("thin", re.compile(r"\b(?:thin(?:ned|ning)?|paper\s+thin)\b", re.IGNORECASE)),
    ("crease", re.compile(r"\b(?:creas(?:e|ed|ing)|bend|folded)\b", re.IGNORECASE)),
    ("tear", re.compile(r"\b(?:tear|torn|nick(?:ed)?)\b", re.IGNORECASE)),
    ("short_perf", re.compile(r"\b(?:short\s+perf|pulled\s+perf|clipped\s+perf|blunt\s+perf|missing\s+perf|nibbed)\b", re.IGNORECASE)),
    ("toning", re.compile(r"\b(?:ton(?:ed|ing)|rust\s+spot|fox(?:ed|ing)|tropicali[sz]ed)\b", re.IGNORECASE)),
    ("stain", re.compile(r"\b(?:stain(?:ed|ing)?|ink\s+mark|soiled)\b", re.IGNORECASE)),
    ("heavy_cancel", re.compile(r"\b(?:heavy\s+(?:cancel|postmark|pmk)|smudged)\b", re.IGNORECASE)),
    ("repaired", re.compile(r"\b(?:repaired|regummed|re-?gummed|reperforated|re-?perf)\b", re.IGNORECASE)),
    ("cleaned", re.compile(r"\b(?:cleaned|harshly\s+cleaned|polished)\b", re.IGNORECASE)),
    ("holed", re.compile(r"\b(?:holed|pierced|pinhole|pin\s+hole)\b", re.IGNORECASE)),
    ("scratched", re.compile(r"\b(?:scratched|rim\s+knock|edge\s+knock)\b", re.IGNORECASE)),
]

# Market state & grade label rules (order matters: specific phrases before broad words)
STAMP_STATE_RULES: list[tuple[re.Pattern[str], str, str]] = [
    (re.compile(r"\b(?:fdc|first\s+day\s+cover)\b", re.IGNORECASE), "on_cover", "FDC"),
    (re.compile(r"\b(?:on\s+cover|on\s+piece|postal\s+history|\bcover\b)\b", re.IGNORECASE), "on_cover", "On Cover"),
    (re.compile(r"\b(?:cto|cancelled\s+to\s+order|canceled\s+to\s+order)\b", re.IGNORECASE), "cto", "CTO"),
    (re.compile(r"\b(?:mnh|m\.n\.h\.|mint\s+never\s+hinged|never\s+hinged)\b", re.IGNORECASE), "mint_unhinged", "MNH"),
    (re.compile(r"\b(?:u/?m/?m|u/?mint|u/?m|u\.m\.|unmounted\s+mint|unmounted)\b", re.IGNORECASE), "mint_unhinged", "U/M"),
    (re.compile(r"\b(?:mng|mint\s+no\s+gum|unused\s+no\s+gum|no\s+gum|without\s+gum)\b", re.IGNORECASE), "mint_no_gum", "No Gum"),
    (re.compile(r"\b(?:vlmm|vlm|very\s+lightly\s+mounted|lightly\s+mounted|lmm|l\.m\.m\.)\b", re.IGNORECASE), "mint_hinged", "LMM"),
    (re.compile(r"\b(?:m/?m|m\.m\.|mounted\s+mint|m/?h|m\.h\.|mint\s+hinged|hinged\s+mint|hinged|mounted)\b", re.IGNORECASE), "mint_hinged", "MM"),
    (re.compile(r"\b(?:vfu|v\.f\.u\.|very\s+fine\s+used|superb\s+used)\b", re.IGNORECASE), "used", "VFU"),
    (re.compile(r"\b(?:f/?u|f\.u\.|fine\s+used)\b", re.IGNORECASE), "used", "FU"),
    (re.compile(r"\b(?:good\s+used|g/?u)\b", re.IGNORECASE), "used", "GU"),
    (re.compile(r"\b(?:cds|c\.d\.s\.|postally\s+used|used|cancelled|canceled)\b", re.IGNORECASE), "used", "Used"),
]

COIN_STATE_RULES: list[tuple[re.Pattern[str], str, str]] = [
    (re.compile(r"\b(?:proof|pf\s*\d{2}|pr\s*\d{2})\b", re.IGNORECASE), "proof", "Proof"),
    (re.compile(r"\b(?:brilliant\s+uncirculated|\bbu\b|\bunc\b|uncirculated|ms\s*\d{2})\b", re.IGNORECASE), "unc", "UNC"),
    (re.compile(r"\b(?:extremely\s+fine|\bef\b|\bxf\b|\bau\b|au\s*\d{2}|about\s+uncirculated)\b", re.IGNORECASE), "ef", "EF"),
    (re.compile(r"\b(?:very\s+fine|\bvf\b)\b", re.IGNORECASE), "vf", "VF"),
    (re.compile(r"\b(?:very\s+good|\bvg\b)\b", re.IGNORECASE), "vg", "VG"),
]

COIN_CONTEXT_RE = re.compile(
    r"\b(?:coin|shilling|florin|halfcrown|half\s*crown|crown|sovereign|farthing|threepence|sixpence|"
    r"penny|cent|dollar|franc|mark|peso|silver|gold|bronze|cupro|km#?|spink|ngc|pcgs|bullion|proof|unc)\b",
    re.IGNORECASE,
)

GENERIC_MINT_RE = re.compile(r"\bmint\b", re.IGNORECASE)
BEST_OFFER_TEXT_RE = re.compile(r"\bbest\s+offer\s+accepted\b", re.IGNORECASE)
GHOST_TITLE_RE = re.compile(r"^\s*shop\s+on\s+ebay\s*$", re.IGNORECASE)
TITLE_NOISE_RE = re.compile(
    r"(?:^new\s+listing\s*[-:|]?\s*|opens\s+in\s+a\s+new\s+window\s+or\s+tab.*$|\bderosnops\b.*$)",
    re.IGNORECASE,
)


@dataclass
class RawEbayListing:
    title: str
    price_text: str
    shipping_text: str = ""
    date_text: str = ""
    item_id: str = ""
    source_url: str = ""
    currency_hint: str = ""
    condition_hint: str = ""
    country_hint: str = ""
    catalog_system_hint: str = ""
    catalog_code_hint: str = ""
    is_best_offer_unverified: bool = False
    from_product_research: bool = False


def clean_whitespace(text: str) -> str:
    return re.sub(r"\s+", " ", text or "").strip()


def clean_listing_title(raw: str) -> str:
    text = clean_whitespace(raw)
    text = TITLE_NOISE_RE.sub("", text).strip()
    text = TITLE_NOISE_RE.sub("", text).strip()
    return text


def parse_currency_and_amount(raw: str, default_currency: str = "GBP") -> tuple[float | None, str, bool]:
    """
    Parses a price token into `(amount, currency_code, is_range)`.
    Returns `(None, default_currency, True)` when a multi-variation range like `£1.99 to £14.99` is found.
    """
    text = clean_whitespace(raw)
    if not text:
        return None, default_currency, False
    if PRICE_RANGE_RE.search(text):
        return None, default_currency, True

    m = PRICE_TOKEN_RE.search(text)
    if m:
        sym = re.sub(r"\s+", "", m.group(1)).upper()
        val = float(m.group(2).replace(",", ""))
        if sym in ("£", "GBP"):
            cur = "GBP"
        elif sym in ("$", "US$", "USD"):
            cur = "USD"
        elif sym in ("€", "EUR"):
            cur = "EUR"
        elif sym in ("AU$", "A$", "AUD"):
            cur = "AUD"
        elif sym in ("C$", "CA$", "CAD"):
            cur = "CAD"
        elif sym in ("NZ$", "NZD"):
            cur = "NZD"
        elif sym == "CHF":
            cur = "CHF"
        else:
            cur = default_currency
        return val, cur, False

    plain = re.search(r"([\d,]+(?:\.\d{1,2})?)", text)
    if plain:
        return float(plain.group(1).replace(",", "")), default_currency, False
    return None, default_currency, False


def parse_shipping_cost(raw: str) -> float:
    text = clean_whitespace(raw)
    if not text or SHIPPING_FREE_RE.search(text):
        return 0.0
    m = SHIPPING_COST_RE.search(text)
    if m:
        try:
            return round(float(m.group(2).replace(",", "")), 2)
        except ValueError:
            return 0.0
    plain = re.fullmatch(r"\+?\s*([\d,]+(?:\.\d{1,2})?)", text)
    if plain:
        return round(float(plain.group(1).replace(",", "")), 2)
    return 0.0


def parse_sale_date(raw: str) -> str | None:
    """Parses eBay sold dates (`Sold 10 Dec 2026`, `Dec 10, 2026`, `2026-12-10`, `10/12/2026`) -> ISO YYYY-MM-DD."""
    text = clean_whitespace(raw)
    if not text:
        return None

    m_iso = ISO_DATE_RE.search(text)
    if m_iso:
        return f"{m_iso.group(1)}-{m_iso.group(2)}-{m_iso.group(3)}"

    m_dmy = DMY_TEXT_DATE_RE.search(text)
    if m_dmy:
        day = int(m_dmy.group(1))
        month = MONTH_MAP.get(m_dmy.group(2).lower().rstrip("."))
        year = int(m_dmy.group(3))
        if year < 100:
            year += 2000
        if month and 1 <= day <= 31:
            return f"{year:04d}-{month:02d}-{day:02d}"

    m_mdy = MDY_TEXT_DATE_RE.search(text)
    if m_mdy:
        month = MONTH_MAP.get(m_mdy.group(1).lower().rstrip("."))
        day = int(m_mdy.group(2))
        year = int(m_mdy.group(3))
        if year < 100:
            year += 2000
        if month and 1 <= day <= 31:
            return f"{year:04d}-{month:02d}-{day:02d}"

    m_slash = DMY_SLASH_DATE_RE.search(text)
    if m_slash:
        p1, p2, year = int(m_slash.group(1)), int(m_slash.group(2)), int(m_slash.group(3))
        if year < 100:
            year += 2000
        # Disambiguate DD/MM vs MM/DD: if p1 > 12 it must be day; if p2 > 12 it must be day; default DD/MM
        if p1 > 12 and 1 <= p2 <= 12:
            day, month = p1, p2
        elif p2 > 12 and 1 <= p1 <= 12:
            month, day = p1, p2
        else:
            day, month = p1, p2
        if 1 <= month <= 12 and 1 <= day <= 31:
            return f"{year:04d}-{month:02d}-{day:02d}"
    return None


def extract_item_id_and_url(raw_url: str, fallback_id: str = "") -> tuple[str, str]:
    url_str = (raw_url or "").strip()
    m = ITEM_URL_RE.search(url_str)
    if m:
        full_url = m.group(1)
        item_id = m.group(2)
        host_m = re.match(r"^(https?://[^/]+)", full_url)
        canonical = f"{host_m.group(1)}/itm/{item_id}" if host_m else full_url
        return item_id, canonical

    m_id = ITEM_ID_ONLY_RE.search(url_str)
    if m_id:
        item_id = m_id.group(1)
        return item_id, f"https://www.ebay.co.uk/itm/{item_id}"

    clean_fb = (fallback_id or "").strip()
    if PURE_ITEM_ID_RE.match(clean_fb):
        return clean_fb, url_str or f"https://www.ebay.co.uk/itm/{clean_fb}"
    return clean_fb, url_str


def canonicalize_publisher(token: str) -> str:
    norm = clean_whitespace(token).lower().rstrip("#")
    return PUBLISHER_PREFIX_MAP.get(norm, PUBLISHER_PREFIX_MAP.get(norm.rstrip("."), token.strip()))


def expand_abbreviated_end(start_str: str, end_str: str) -> str:
    if len(end_str) >= len(start_str):
        return end_str
    prefix_len = len(start_str) - len(end_str)
    candidate = start_str[:prefix_len] + end_str
    if int(candidate) >= int(start_str):
        return candidate
    next_prefix = int(start_str[:prefix_len]) + 1
    return f"{next_prefix}{end_str}"


def _is_multi_item_comma_list(title: str) -> bool:
    """
    Returns True when [title] lists multiple distinct catalog numbers separated by `,`, `&`, or `+`
    (e.g. `SG 465, 468` or `SG 465 & SG 468`), while ignoring:
    - a single code followed by a comma and a 4-digit issue year (`SG 509, 1951 Festival`), and
    - cross-catalog citations of the same item (`SG 509, Scott 286`).
    """
    for m in PUB_COMMA_LIST_RE.finditer(title):
        pub1, code1, pub2, code2 = m.groups()
        if pub2:
            if canonicalize_publisher(pub1).lower() == canonicalize_publisher(pub2).lower():
                return True
            continue
        if FOUR_DIGIT_YEAR_RE.match(code2):
            num1_m = re.search(r"\d+", code1)
            if not num1_m or abs(int(code2) - int(num1_m.group(0))) > 200:
                continue
        return True
    return False


def extract_catalog_reference(
    title: str,
    default_catalog_system: str,
    explicit_system: str = "",
    explicit_code: str = "",
) -> tuple[str | None, str | None, str | None, str | None, bool, bool]:
    """
    Returns `(catalog_system, catalog_code, range_start, range_end, is_range, is_multi_comma)`.
    """
    if explicit_code.strip():
        code_clean = clean_whitespace(explicit_code)
        sys_clean = canonicalize_publisher(explicit_system) if explicit_system.strip() else default_catalog_system
        rm = STANDALONE_RANGE_RE.match(code_clean)
        if rm:
            p1, n1, s1, p2, n2, s2 = rm.groups()
            p2 = p2 or p1
            if p1.lower() == p2.lower():
                n2_exp = expand_abbreviated_end(n1, n2)
                if int(n2_exp) >= int(n1):
                    return sys_clean, f"{p1}{n1}{s1}-{p2}{n2_exp}{s2}", f"{p1}{n1}{s1}", f"{p2}{n2_exp}{s2}", True, False
        if STANDALONE_SINGLE_RE.match(code_clean):
            return sys_clean, code_clean, None, None, False, False

    if _is_multi_item_comma_list(title):
        return default_catalog_system, None, None, None, False, True

    m_range = None
    for candidate in PUB_RANGE_RE.finditer(title):
        pub_raw, p1, n1, s1, p2, n2, s2 = candidate.groups()
        pub = canonicalize_publisher(pub_raw)
        p2 = p2 or p1
        if p1.lower() != p2.lower():
            continue
        n2_exp = expand_abbreviated_end(n1, n2)
        if int(n2_exp) <= int(n1):
            continue
        r_start = f"{p1}{n1}{s1}"
        r_end = f"{p2}{n2_exp}{s2}"
        resolved = (pub, f"{r_start}-{r_end}", r_start, r_end, True, False)
        if pub.lower() == default_catalog_system.lower():
            return resolved
        if m_range is None:
            m_range = resolved
    if m_range is not None:
        return m_range

    m_single = None
    for candidate in PUB_SINGLE_RE.finditer(title):
        pub = canonicalize_publisher(candidate.group(1))
        code = candidate.group(2)
        resolved = (pub, code, None, None, False, False)
        if pub.lower() == default_catalog_system.lower():
            return resolved
        if m_single is None:
            m_single = resolved
    if m_single is not None:
        return m_single

    return None, None, None, None, False, False


def detect_country(title: str, default_country: str = "", explicit_country: str = "") -> str:
    if explicit_country.strip():
        return explicit_country.strip()
    for pat, canonical in COUNTRY_PATTERNS:
        if pat.search(title):
            return canonical
    return default_country.strip()


def detect_market_state(
    title: str,
    condition_hint: str = "",
    default_mint_state: str = "mint_hinged",
) -> tuple[str, str | None]:
    combined = f"{title} {condition_hint}".strip()
    is_coin = bool(COIN_CONTEXT_RE.search(combined))

    if is_coin:
        for pat, state, grade in COIN_STATE_RULES:
            m = pat.search(combined)
            if m:
                return state, m.group(0).strip() if len(m.group(0).strip()) <= 8 else grade

    for pat, state, grade in STAMP_STATE_RULES:
        if pat.search(combined):
            return state, grade

    if not is_coin:
        for pat, state, grade in COIN_STATE_RULES:
            if pat.search(combined):
                return state, grade

    if GENERIC_MINT_RE.search(combined):
        return default_mint_state, "Mint"
    return "used", None


def detect_faults(title: str) -> list[str]:
    tags: list[str] = []
    for tag, pat in FAULT_PATTERNS:
        if pat.search(title):
            tags.append(tag)
    return tags


def classify_lot_scope(title: str, is_range: bool, is_multi_comma: bool) -> str:
    if SPECIMEN_RE.search(title):
        return "specimen"
    if COLLECTION_RE.search(title):
        return "collection"
    if NON_GENUINE_OR_OTHER_RE.search(title):
        return "other"
    if PARTIAL_SET_RE.search(title):
        return "partial_set"
    if MULTIPLE_RE.search(title):
        return "multiple"
    if is_multi_comma:
        return "other"
    if is_range:
        return "set"
    return "single"


def extract_item_count(title: str) -> int | None:
    m = ITEM_COUNT_RE.search(title)
    if not m:
        return None
    for g in m.groups():
        if g:
            val = int(g)
            if val >= 2:
                return val
    return None


def extract_catalog_value(title: str) -> float | None:
    m = CAT_VALUE_RE.search(title)
    if not m:
        return None
    try:
        return round(float(m.group(1).replace(",", "")), 2)
    except ValueError:
        return None


# ---------------------------------------------------------------------------
# HTML Parsers (eBay Sold Search s-item / s-card + Seller Hub Product Research)
# ---------------------------------------------------------------------------

VOID_HTML_TAGS = frozenset(
    {
        "area",
        "base",
        "br",
        "col",
        "embed",
        "hr",
        "img",
        "input",
        "link",
        "meta",
        "param",
        "source",
        "track",
        "wbr",
    }
)


class _EbaySearchHtmlParser(HTMLParser):
    """Extracts listing cards from saved eBay Sold Search HTML (supports both s-item and s-card markup)."""

    def __init__(self) -> None:
        super().__init__(convert_charrefs=True)
        self.listings: list[RawEbayListing] = []
        self._in_card = False
        self._card_depth = 0
        self._card_tag = ""
        self._card_id = ""
        self._card_url = ""
        self._title_parts: list[str] = []
        self._price_parts: list[str] = []
        self._shipping_parts: list[str] = []
        self._date_parts: list[str] = []
        self._all_text_parts: list[str] = []
        self._in_title_depth = 0
        self._in_price_depth = 0
        self._in_shipping_depth = 0
        self._in_date_depth = 0
        self._in_strike_depth = 0
        self._clipped_depth = 0
        self._price_strikethrough = False
        self._skip_depth = 0

    def handle_startendtag(self, tag: str, attrs: list[tuple[str, str | None]]) -> None:
        # Self-closing elements (e.g. <img .../>, <path .../>) do not change nesting depth.
        tag_lower = tag.lower()
        if tag_lower in VOID_HTML_TAGS or self._skip_depth > 0 or not self._in_card:
            return
        attr_map = {k.lower(): (v or "") for k, v in attrs}
        if not self._card_id and attr_map.get("data-listingid"):
            self._card_id = attr_map["data-listingid"]

    def handle_starttag(self, tag: str, attrs: list[tuple[str, str | None]]) -> None:
        tag_lower = tag.lower()
        if tag_lower in VOID_HTML_TAGS:
            return

        attr_map = {k.lower(): (v or "") for k, v in attrs}
        cls = attr_map.get("class", "")
        cls_tokens = set(cls.split())

        if tag_lower in ("script", "style", "noscript"):
            self._skip_depth += 1
            return
        if self._skip_depth > 0:
            return

        if not self._in_card:
            is_item_card = (
                (tag_lower in ("li", "div") and ("s-item" in cls_tokens or "s-card" in cls_tokens))
                or (tag_lower == "li" and bool(attr_map.get("data-listingid")))
            )
            if is_item_card:
                self._in_card = True
                self._card_depth = 1
                self._card_tag = tag_lower
                self._card_id = attr_map.get("data-listingid", "")
                self._card_url = ""
                self._title_parts = []
                self._price_parts = []
                self._shipping_parts = []
                self._date_parts = []
                self._all_text_parts = []
                self._in_title_depth = 0
                self._in_price_depth = 0
                self._in_shipping_depth = 0
                self._in_date_depth = 0
                self._in_strike_depth = 0
                self._clipped_depth = 0
                self._price_strikethrough = False
            return

        self._card_depth += 1

        if not self._card_id and attr_map.get("data-listingid"):
            self._card_id = attr_map["data-listingid"]

        if tag_lower == "a":
            href = attr_map.get("href", "")
            if "/itm/" in href and not self._card_url:
                self._card_url = href

        if self._clipped_depth > 0:
            self._clipped_depth += 1
        elif "clipped" in cls_tokens:
            self._clipped_depth = 1

        if self._in_strike_depth > 0:
            self._in_strike_depth += 1
        elif tag_lower in ("s", "del") or "strikethrough" in cls.lower():
            self._in_strike_depth = 1
        if self._in_strike_depth > 0 and self._in_price_depth > 0:
            self._price_strikethrough = True

        if self._in_title_depth > 0:
            self._in_title_depth += 1
        elif any(t in cls_tokens for t in ("s-item__title", "s-card__title")) or attr_map.get("role") == "heading":
            self._in_title_depth = 1

        if self._in_price_depth > 0:
            self._in_price_depth += 1
            if "STRIKETHROUGH" in cls or "strikethrough" in cls.lower() or tag_lower in ("s", "del"):
                self._price_strikethrough = True
        elif any(t in cls_tokens for t in ("s-item__price", "s-card__price")):
            self._in_price_depth = 1
            if "STRIKETHROUGH" in cls or "strikethrough" in cls.lower():
                self._price_strikethrough = True

        if self._in_shipping_depth > 0:
            self._in_shipping_depth += 1
        elif any(
            t in cls_tokens
            for t in ("s-item__shipping", "s-item__logisticsCost", "s-item__freeXDays", "s-card__shipping")
        ):
            self._in_shipping_depth = 1

        if self._in_date_depth > 0:
            self._in_date_depth += 1
        elif any(
            t in cls_tokens
            for t in ("s-item__title--tag", "s-item__caption--signal", "s-item__endedDate", "s-card__caption")
        ):
            self._in_date_depth = 1

    def handle_endtag(self, tag: str) -> None:
        tag_lower = tag.lower()
        if tag_lower in VOID_HTML_TAGS:
            return
        if tag_lower in ("script", "style", "noscript") and self._skip_depth > 0:
            self._skip_depth -= 1
            return
        if self._skip_depth > 0 or not self._in_card:
            return

        if self._in_title_depth > 0:
            self._in_title_depth -= 1
        if self._in_price_depth > 0:
            self._in_price_depth -= 1
        if self._in_shipping_depth > 0:
            self._in_shipping_depth -= 1
        if self._in_date_depth > 0:
            self._in_date_depth -= 1
        if self._in_strike_depth > 0:
            self._in_strike_depth -= 1
        if self._clipped_depth > 0:
            self._clipped_depth -= 1

        self._card_depth -= 1
        if self._card_depth <= 0:
            self._finalize_card()
            self._in_card = False

    def handle_data(self, data: str) -> None:
        if self._skip_depth > 0 or self._clipped_depth > 0 or not self._in_card:
            return
        text = data.strip()
        if not text:
            return
        self._all_text_parts.append(text)
        if self._in_title_depth > 0:
            self._title_parts.append(text)
        if self._in_price_depth > 0:
            self._price_parts.append(text)
            if self._in_strike_depth > 0:
                self._price_strikethrough = True
        if self._in_shipping_depth > 0:
            self._shipping_parts.append(text)
        if self._in_date_depth > 0:
            self._date_parts.append(text)

    def _finalize_card(self) -> None:
        title = clean_listing_title(" ".join(self._title_parts))
        if not title or GHOST_TITLE_RE.match(title):
            return

        full_text = " ".join(self._all_text_parts)
        price_text = clean_whitespace(" ".join(self._price_parts))
        if not price_text:
            # Fallback: find first currency amount in card text
            m = PRICE_TOKEN_RE.search(full_text)
            if m:
                price_text = m.group(0)
        if not price_text:
            return

        shipping_text = clean_whitespace(" ".join(self._shipping_parts))
        if not shipping_text:
            m_ship = re.search(
                r"(?:free\s+(?:postage|shipping|delivery)|\+\s*(?:£|\$|€|US\s*\$)\s*[\d,.]+\s*(?:postage|shipping|delivery)?)",
                full_text,
                re.IGNORECASE,
            )
            if m_ship:
                shipping_text = m_ship.group(0)

        date_text = clean_whitespace(" ".join(self._date_parts))
        if not date_text or not parse_sale_date(date_text):
            m_sold = re.search(
                r"\bsold\s+(?:\d{1,2}[\s.\-/]+[A-Za-z]{3,9}\.?[\s,\-/]+\d{2,4}|[A-Za-z]{3,9}\.?\s+\d{1,2},?\s+\d{2,4}|\d{4}-\d{2}-\d{2})",
                full_text,
                re.IGNORECASE,
            )
            if m_sold:
                date_text = m_sold.group(0)

        item_id, source_url = extract_item_id_and_url(self._card_url, self._card_id)
        is_bo = self._price_strikethrough or bool(BEST_OFFER_TEXT_RE.search(full_text))

        self.listings.append(
            RawEbayListing(
                title=title,
                price_text=price_text,
                shipping_text=shipping_text,
                date_text=date_text,
                item_id=item_id,
                source_url=source_url,
                is_best_offer_unverified=is_bo,
                from_product_research=False,
            )
        )


class _HtmlTableParser(HTMLParser):
    """Extracts rows from Seller Hub Product Research (Terapeak) rendered HTML tables."""

    def __init__(self) -> None:
        super().__init__(convert_charrefs=True)
        self.tables: list[tuple[list[str], list[tuple[list[str], str]]]] = []
        self._in_table = False
        self._in_row = False
        self._in_cell = False
        self._cell_is_header = False
        self._skip_depth = 0
        self._current_headers: list[str] = []
        self._current_rows: list[tuple[list[str], str]] = []
        self._row_cells: list[str] = []
        self._row_is_header = False
        self._row_url = ""
        self._cell_parts: list[str] = []

    def handle_starttag(self, tag: str, attrs: list[tuple[str, str | None]]) -> None:
        if tag in ("script", "style", "noscript"):
            self._skip_depth += 1
            return
        if self._skip_depth > 0:
            return
        attr_map = {k.lower(): (v or "") for k, v in attrs}
        if tag == "table":
            self._in_table = True
            self._current_headers = []
            self._current_rows = []
        elif self._in_table and tag == "tr":
            self._in_row = True
            self._row_cells = []
            self._row_is_header = False
            self._row_url = ""
        elif self._in_row and tag in ("th", "td"):
            self._in_cell = True
            self._cell_is_header = tag == "th"
            if self._cell_is_header:
                self._row_is_header = True
            self._cell_parts = []
        elif self._in_cell and tag == "a":
            href = attr_map.get("href", "")
            if "/itm/" in href and not self._row_url:
                self._row_url = href

    def handle_endtag(self, tag: str) -> None:
        if tag in ("script", "style", "noscript") and self._skip_depth > 0:
            self._skip_depth -= 1
            return
        if self._skip_depth > 0:
            return
        if tag in ("th", "td") and self._in_cell:
            self._row_cells.append(clean_whitespace(" ".join(self._cell_parts)))
            self._in_cell = False
        elif tag == "tr" and self._in_row:
            if self._row_cells:
                if self._row_is_header and not self._current_headers:
                    self._current_headers = self._row_cells
                else:
                    self._current_rows.append((self._row_cells, self._row_url))
            self._in_row = False
        elif tag == "table" and self._in_table:
            if self._current_headers and self._current_rows:
                self.tables.append((self._current_headers, self._current_rows))
            self._in_table = False

    def handle_data(self, data: str) -> None:
        if self._skip_depth > 0 or not self._in_cell:
            return
        text = data.strip()
        if text:
            self._cell_parts.append(text)


def _normalize_header(raw: str) -> str:
    return re.sub(r"[^a-z0-9]+", "_", raw.strip().lower()).strip("_")


def _rows_to_listings(
    headers: list[str],
    rows: list[tuple[list[str], str]],
    from_product_research: bool,
) -> list[RawEbayListing]:
    norm = [_normalize_header(h) for h in headers]

    def find_col(candidates: set[str]) -> int:
        for i, h in enumerate(norm):
            if h in candidates:
                return i
        for i, h in enumerate(norm):
            if any(c in h for c in candidates):
                return i
        return -1

    title_idx = find_col({"listing", "listing_title", "title", "item", "item_title", "name", "description"})
    price_idx = find_col({"avg_sold_price", "sold_price", "sale_price", "price", "sold", "amount", "final_price"})
    if title_idx < 0 or price_idx < 0:
        return []

    ship_idx = find_col({"avg_shipping", "shipping", "postage", "shipping_cost", "delivery"})
    date_idx = find_col({"date_last_sold", "date_sold", "sold_date", "sale_date", "date", "ended"})
    url_idx = find_col({"url", "link", "item_url", "source_url"})
    id_idx = find_col({"item_id", "ebay_id", "listing_id", "lot_number", "id"})
    cur_idx = find_col({"currency", "currency_code"})
    cond_idx = find_col({"condition", "market_state", "state", "grade"})
    country_idx = find_col({"country", "country_name"})
    sys_idx = find_col({"catalog_system", "publisher", "catalog"})
    code_idx = find_col({"catalog_code", "cat_no", "sg_number", "code"})
    format_idx = find_col({"format", "sale_format", "listing_type", "type"})

    is_pr = from_product_research or any("avg_sold" in h or "date_last_sold" in h for h in norm)

    out: list[RawEbayListing] = []
    for cells, row_url in rows:
        title = clean_listing_title(cells[title_idx] if title_idx < len(cells) else "")
        price_text = cells[price_idx].strip() if price_idx < len(cells) else ""
        if not title or not price_text or GHOST_TITLE_RE.match(title):
            continue
        raw_url = row_url or (cells[url_idx].strip() if 0 <= url_idx < len(cells) else "")
        raw_id = cells[id_idx].strip() if 0 <= id_idx < len(cells) else ""
        item_id, source_url = extract_item_id_and_url(raw_url, raw_id)
        fmt_text = cells[format_idx] if 0 <= format_idx < len(cells) else ""
        # On Product Research tables, Best Offer prices ARE actual accepted sale prices;
        # only flag unverified Best Offer if explicitly marked "best offer accepted" outside Product Research.
        is_bo_unverified = (not is_pr) and bool(BEST_OFFER_TEXT_RE.search(f"{price_text} {fmt_text}"))

        out.append(
            RawEbayListing(
                title=title,
                price_text=price_text,
                shipping_text=cells[ship_idx].strip() if 0 <= ship_idx < len(cells) else "",
                date_text=cells[date_idx].strip() if 0 <= date_idx < len(cells) else "",
                item_id=item_id,
                source_url=source_url,
                currency_hint=cells[cur_idx].strip().upper() if 0 <= cur_idx < len(cells) else "",
                condition_hint=cells[cond_idx].strip() if 0 <= cond_idx < len(cells) else "",
                country_hint=cells[country_idx].strip() if 0 <= country_idx < len(cells) else "",
                catalog_system_hint=cells[sys_idx].strip() if 0 <= sys_idx < len(cells) else "",
                catalog_code_hint=cells[code_idx].strip() if 0 <= code_idx < len(cells) else "",
                is_best_offer_unverified=is_bo_unverified,
                from_product_research=is_pr,
            )
        )
    return out


def parse_html_content(html_text: str) -> list[RawEbayListing]:
    search_parser = _EbaySearchHtmlParser()
    search_parser.feed(html_text)
    if search_parser.listings:
        return search_parser.listings

    table_parser = _HtmlTableParser()
    table_parser.feed(html_text)
    results: list[RawEbayListing] = []
    for headers, rows in table_parser.tables:
        results.extend(_rows_to_listings(headers, rows, from_product_research=True))
    return results


def parse_tabular_content(raw_text: str) -> list[RawEbayListing]:
    cleaned = raw_text.lstrip("\ufeff").strip()
    if not cleaned:
        return []
    first_line = cleaned.splitlines()[0]
    if "\t" in first_line:
        delimiter = "\t"
    else:
        try:
            dialect = csv.Sniffer().sniff(cleaned[:4096], delimiters=",;\t")
            delimiter = dialect.delimiter
        except csv.Error:
            delimiter = ","

    reader = csv.reader(io.StringIO(cleaned), delimiter=delimiter)
    all_rows = [r for r in reader if any(cell.strip() for cell in r)]
    if len(all_rows) < 2:
        return []
    headers = all_rows[0]
    body = [(r, "") for r in all_rows[1:]]
    return _rows_to_listings(headers, body, from_product_research=False)


def parse_input_file(file_path: str) -> list[RawEbayListing]:
    with open(file_path, "r", encoding="utf-8", errors="replace") as fh:
        content = fh.read()
    ext = os.path.splitext(file_path)[1].lower()
    if ext in (".html", ".htm") or "<html" in content[:1024].lower() or "<li" in content[:4096].lower():
        return parse_html_content(content)
    return parse_tabular_content(content)


def collect_input_files(input_path: str) -> list[str]:
    if os.path.isfile(input_path):
        return [input_path]
    if os.path.isdir(input_path):
        files = [
            os.path.join(input_path, name)
            for name in sorted(os.listdir(input_path))
            if os.path.isfile(os.path.join(input_path, name))
            and os.path.splitext(name)[1].lower() in SUPPORTED_EXTENSIONS
        ]
        return files
    return []


def build_omc_document(
    input_path: str,
    default_country: str = "",
    default_catalog_system: str = "SG",
    default_currency: str = "GBP",
    default_mint_state: str = "mint_hinged",
    skip_best_offer: bool = True,
    include_shipping: bool = False,
    include_non_comparable: bool = False,
) -> tuple[dict[str, Any], dict[str, Any], list[str]]:
    files = collect_input_files(input_path)
    if not files:
        raise FileNotFoundError(f"No supported HTML/CSV/TSV input files found at: {input_path}")

    raw_listings: list[RawEbayListing] = []
    for fp in files:
        raw_listings.extend(parse_input_file(fp))

    warnings: list[str] = []
    comps: list[dict[str, Any]] = []
    seen_item_ids: set[str] = set()
    scope_counts: dict[str, int] = {}
    currency_counts: dict[str, int] = {}
    parsed_dates: list[str] = []

    skipped_duplicates = 0
    skipped_best_offer = 0
    skipped_price_range = 0
    skipped_no_price = 0
    skipped_no_code = 0
    product_research_count = 0

    for idx, item in enumerate(raw_listings, start=1):
        if item.from_product_research:
            product_research_count += 1

        if item.item_id:
            if item.item_id in seen_item_ids:
                skipped_duplicates += 1
                continue
            seen_item_ids.add(item.item_id)

        if skip_best_offer and item.is_best_offer_unverified:
            skipped_best_offer += 1
            continue

        cur_fallback = item.currency_hint or default_currency
        amount, currency, is_price_range = parse_currency_and_amount(item.price_text, cur_fallback)
        if is_price_range:
            skipped_price_range += 1
            continue
        if amount is None or amount <= 0.0:
            skipped_no_price += 1
            continue

        shipping = parse_shipping_cost(item.shipping_text)
        final_price = round(amount, 2)
        emitted_shipping = shipping if include_shipping else 0.0

        cat_sys, cat_code, r_start, r_end, is_range, is_multi_comma = extract_catalog_reference(
            title=item.title,
            default_catalog_system=default_catalog_system,
            explicit_system=item.catalog_system_hint,
            explicit_code=item.catalog_code_hint,
        )

        lot_scope = classify_lot_scope(item.title, is_range=is_range, is_multi_comma=is_multi_comma)
        scope_counts[lot_scope] = scope_counts.get(lot_scope, 0) + 1

        if lot_scope in ("single", "set") and not cat_code:
            skipped_no_code += 1
            if not include_non_comparable:
                continue

        if not include_non_comparable and lot_scope not in ("single", "set"):
            continue

        sale_date = parse_sale_date(item.date_text)
        if sale_date:
            parsed_dates.append(sale_date)

        country = detect_country(item.title, default_country=default_country, explicit_country=item.country_hint)
        market_state, grade_label = detect_market_state(
            item.title,
            condition_hint=item.condition_hint,
            default_mint_state=default_mint_state,
        )
        fault_tags = detect_faults(item.title)
        catalog_value = extract_catalog_value(item.title)
        item_count = extract_item_count(item.title) if lot_scope == "set" else None

        lot_number = item.item_id or f"ebay-{idx}"
        currency_counts[currency] = currency_counts.get(currency, 0) + 1

        entry: dict[str, Any] = {
            "lot_number": lot_number,
            "country": country,
            "catalog_system": cat_sys or default_catalog_system,
            "catalog_code": cat_code,
            "lot_scope": lot_scope,
            "market_state": market_state,
            "sale_price": final_price,
            "shipping_cost": emitted_shipping,
            "currency": currency,
            "has_faults": bool(fault_tags),
            "fault_tags": fault_tags,
            "description": item.title,
        }
        if sale_date:
            entry["sale_date"] = sale_date
        if grade_label:
            entry["grade_label"] = grade_label
        if catalog_value is not None:
            entry["catalog_value"] = catalog_value
        if item.source_url:
            entry["source_url"] = item.source_url
        if r_start and r_end:
            entry["range_start"] = r_start
            entry["range_end"] = r_end
        if item_count is not None:
            entry["item_count"] = item_count

        comps.append(entry)

    if skipped_best_offer > 0:
        warnings.append(
            f"Skipped {skipped_best_offer} 'Best Offer Accepted' listing(s) whose actual accepted price is hidden by eBay."
        )
    if skipped_price_range > 0:
        warnings.append(
            f"Skipped {skipped_price_range} multi-variation listing(s) displaying a price range."
        )
    if skipped_no_code > 0:
        warnings.append(
            f"Skipped {skipped_no_code} listing(s) with no recognizable catalog code (e.g. SG/Scott/Michel/KM number)."
        )
    if not raw_listings:
        warnings.append("No eBay sold listings were detected in the input file.")

    primary_currency = (
        max(currency_counts.items(), key=lambda kv: kv[1])[0]
        if currency_counts
        else default_currency
    )
    event_date = max(parsed_dates) if parsed_dates else datetime.now(timezone.utc).strftime("%Y-%m-%d")
    source_name = (
        "eBay Product Research"
        if product_research_count > 0 and product_research_count == len(raw_listings)
        else "eBay Sold"
    )

    summary = {
        "source_name": source_name,
        "event_date": event_date,
        "files_processed": len(files),
        "listings_parsed": len(raw_listings),
        "emitted_comps": len(comps),
        "single_item_lots": sum(1 for c in comps if c["lot_scope"] == "single"),
        "set_lots": sum(1 for c in comps if c["lot_scope"] == "set"),
        "skipped_best_offer": skipped_best_offer,
        "skipped_price_range": skipped_price_range,
        "skipped_no_catalog_code": skipped_no_code,
        "skipped_duplicates": skipped_duplicates,
        "skipped_non_comparable": (
            scope_counts.get("collection", 0)
            + scope_counts.get("partial_set", 0)
            + scope_counts.get("multiple", 0)
            + scope_counts.get("specimen", 0)
            + scope_counts.get("other", 0)
        ),
    }

    document = {
        "format": OMC_FORMAT_VERSION,
        "generator": GENERATOR_NAME,
        "generated_at": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "source_name": source_name,
        "source_type": "marketplace",
        "event_date": event_date,
        "currency": primary_currency,
        "buyers_premium_pct": 0.0,
        "default_catalog_system": default_catalog_system,
        "summary": summary,
        "comps": comps,
    }
    return document, summary, warnings


def describe_plugin() -> dict[str, Any]:
    """Returns declarative input metadata for Omnix Settings > Tools & Valuation Assistant runner."""
    return {
        "name": "eBay Sold (HTML / CSV) to OMC Converter",
        "description": (
            "Converts saved eBay Sold search pages (.html) or Seller Hub Product Research / "
            "table-exporter files (.csv / .tsv) into an Omnix Market Comps (.omc.json) feed."
        ),
        "inputs": [
            {
                "key": "input_path",
                "label": "eBay Sold HTML / CSV File",
                "type": "file",
                "required": True,
                "placeholder": "/path/to/ebay-sold.html",
            },
            {
                "key": "output_path",
                "label": "Output .omc.json File",
                "type": "output_file",
                "required": True,
                "placeholder": "/path/to/ebay-sold.omc.json",
                "suggestFromKey": "input_path",
                "suggestExtension": ".omc.json",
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
                "placeholder": "SG",
            },
            {
                "key": "skip_best_offer",
                "label": "Skip Best Offer Accepted (unknown actual price)",
                "type": "boolean",
                "required": False,
                "defaultValue": "true",
            },
            {
                "key": "include_shipping",
                "label": "Include Postage / Shipping in Comp Value",
                "type": "boolean",
                "required": False,
                "defaultValue": "false",
            },
        ],
    }


def _parse_bool(val: Any, default: bool) -> bool:
    if isinstance(val, bool):
        return val
    if val is None:
        return default
    s = str(val).strip().lower()
    if s in ("true", "1", "yes", "y"):
        return True
    if s in ("false", "0", "no", "n"):
        return False
    return default


def run_ipc_mode() -> int:
    raw = sys.stdin.read().strip()
    if not raw:
        print(json.dumps({"status": "error", "error": "Empty JSON request on stdin."}))
        return 1
    try:
        req = json.loads(raw)
    except json.JSONDecodeError as exc:
        err = f"Invalid JSON request: {exc}"
        print(json.dumps({"success": False, "status": "error", "error": err, "errorMessage": err}))
        return 1

    if not isinstance(req, dict):
        err = (
            "eBay Sold to OMC Converter expects a JSON object with 'input_path', "
            "not a list of catalog items. Run it from Valuation Assistant > Run OMC Converter or Settings > Tools."
        )
        print(json.dumps({"success": False, "status": "error", "error": err, "errorMessage": err}))
        return 1

    input_path = str(req.get("input_path") or "").strip()
    output_path = str(req.get("output_path") or "").strip() or None
    default_country = str(req.get("default_country") or "").strip()
    default_catalog_system = str(req.get("default_catalog_system") or "SG").strip() or "SG"
    default_currency = str(req.get("default_currency") or "GBP").strip().upper() or "GBP"
    default_mint_state = str(req.get("default_mint_state") or "mint_hinged").strip() or "mint_hinged"
    skip_best_offer = _parse_bool(req.get("skip_best_offer"), True)
    include_shipping = _parse_bool(req.get("include_shipping"), False)
    include_non_comparable = _parse_bool(req.get("include_non_comparable"), False)
    omit_inline_json = _parse_bool(req.get("omit_inline_json"), False)

    if not input_path or not os.path.exists(input_path):
        print(json.dumps({"status": "error", "error": f"Input file or directory not found: {input_path}"}))
        return 1

    try:
        doc, summary, warnings = build_omc_document(
            input_path=input_path,
            default_country=default_country,
            default_catalog_system=default_catalog_system,
            default_currency=default_currency,
            default_mint_state=default_mint_state,
            skip_best_offer=skip_best_offer,
            include_shipping=include_shipping,
            include_non_comparable=include_non_comparable,
        )
        omc_json = json.dumps(doc, indent=2, ensure_ascii=False)
        written_path: str | None = None
        if output_path:
            written_path = os.path.abspath(output_path)
            os.makedirs(os.path.dirname(written_path), exist_ok=True)
            with open(written_path, "w", encoding="utf-8") as fh:
                fh.write(omc_json)

        message = (
            f"{summary['source_name']}: "
            f"{summary['single_item_lots']} single + {summary['set_lots']} set comps "
            f"extracted from {summary['listings_parsed']} listing(s)"
        )
        response: dict[str, Any] = {
            "status": "ok",
            "message": message,
            "output_path": written_path or output_path,
            "summary": summary,
            "warnings": warnings,
        }
        if not omit_inline_json:
            response["omc_json"] = omc_json

        print(json.dumps(response, ensure_ascii=False))
        return 0
    except Exception as exc:  # noqa: BLE001
        print(json.dumps({"status": "error", "error": str(exc)}))
        return 1


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Convert saved eBay Sold HTML or CSV/TSV exports into Omnix Market Comps (.omc.json)."
    )
    parser.add_argument("--describe", action="store_true", help="Print JSON input schema for Omnix plugin runner.")
    parser.add_argument("--ipc", action="store_true", help="Run in Omnix JSON stdin/stdout IPC mode.")
    parser.add_argument("--input", "-i", help="Path to saved eBay HTML/CSV/TSV file or directory of files.")
    parser.add_argument("--output", "-o", help="Path to write .omc.json output (defaults to stdout).")
    parser.add_argument("--country", default="", help="Default country when omitted from titles (e.g. 'Great Britain').")
    parser.add_argument("--catalog-system", default="SG", help="Default catalog system code (default: SG).")
    parser.add_argument("--currency", default="GBP", help="Default currency when symbol is absent (default: GBP).")
    parser.add_argument(
        "--default-mint-state",
        default="mint_hinged",
        help="Market state when a title only says 'Mint' (default: mint_hinged).",
    )
    parser.add_argument(
        "--include-best-offer",
        action="store_true",
        help="Include 'Best Offer Accepted' listings even though eBay hides the accepted price.",
    )
    parser.add_argument(
        "--include-shipping",
        action="store_true",
        help="Include postage/shipping in shipping_cost (default excludes postage so Omnix uses item price only).",
    )
    parser.add_argument(
        "--include-all",
        action="store_true",
        help="Include non-comparable lots (collections, multiples, specimens, no-code listings).",
    )
    args = parser.parse_args(argv)

    if args.describe:
        print(json.dumps(describe_plugin(), ensure_ascii=False))
        return 0

    if args.ipc or (not args.input and not sys.stdin.isatty()):
        return run_ipc_mode()

    if not args.input:
        parser.error("--input is required in CLI mode.")

    doc, summary, warnings = build_omc_document(
        input_path=args.input,
        default_country=args.country,
        default_catalog_system=args.catalog_system,
        default_currency=args.currency,
        default_mint_state=args.default_mint_state,
        skip_best_offer=not args.include_best_offer,
        include_shipping=args.include_shipping,
        include_non_comparable=args.include_all,
    )
    omc_json = json.dumps(doc, indent=2, ensure_ascii=False)

    if args.output:
        os.makedirs(os.path.dirname(os.path.abspath(args.output)), exist_ok=True)
        with open(args.output, "w", encoding="utf-8") as fh:
            fh.write(omc_json)
        print(
            f"Wrote {summary['emitted_comps']} OMC entries "
            f"({summary['single_item_lots']} single, {summary['set_lots']} set) "
            f"from {summary['listings_parsed']} listings to {args.output}",
            file=sys.stderr,
        )
        for w in warnings:
            print(f"Warning: {w}", file=sys.stderr)
    else:
        print(omc_json)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
