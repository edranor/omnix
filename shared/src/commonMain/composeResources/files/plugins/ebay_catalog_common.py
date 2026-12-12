"""
Omnix Shared Catalog & Country Helpers for eBay Valuation Plugins
=================================================================
Pure Python 3 standard-library module shared by `ebay_to_omc.py` and
`ebay_sold_search.py` so publisher aliases, country normalization, and
protected catalog series prefixes stay in sync across both plugins.
"""

from __future__ import annotations

import re

# Preferred publisher ordering when an item has multiple catalog entries
PREFERRED_PUBLISHERS: tuple[str, ...] = ("SG", "Sc", "Mi", "YT", "KM", "Spink")

# Publisher aliases -> canonical OMC catalog_system code
PUBLISHER_ALIASES: dict[str, str] = {
    "sg": "SG",
    "s.g": "SG",
    "s.g.": "SG",
    "gibbons": "SG",
    "stanley gibbons": "SG",
    "stanley gibbons concise": "SG",
    "sc": "Sc",
    "sc.": "Sc",
    "scott": "Sc",
    "mi": "Mi",
    "mi.": "Mi",
    "michel": "Mi",
    "yt": "YT",
    "y&t": "YT",
    "yvert": "YT",
    "yvert et tellier": "YT",
    "yvert & tellier": "YT",
    "km": "KM",
    "km#": "KM",
    "krause": "KM",
    "krause mishler": "KM",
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

# Catalog series prefixes that must NOT be stripped as a 2-letter ISO country prefix
PROTECTED_SERIES_PREFIXES: frozenset[str] = frozenset(
    {"ms", "sb", "pp", "fd", "bk", "pd", "os", "sg", "sc", "mi", "yt", "sn", "km"}
)

GREAT_BRITAIN_ALIASES: frozenset[str] = frozenset(
    {
        "great britain",
        "united kingdom",
        "united kingdom of great britain and northern ireland",
        "united kingdom of great britain & northern ireland",
        "uk",
        "gb",
    }
)

UNITED_STATES_ALIASES: frozenset[str] = frozenset(
    {
        "united states",
        "united states of america",
        "usa",
        "us",
    }
)

COUNTRY_SEARCH_TERMS: dict[str, str] = {
    **{alias: '(GB,"Great Britain")' for alias in GREAT_BRITAIN_ALIASES},
    **{alias: '(US,USA,"United States")' for alias in UNITED_STATES_ALIASES},
}

COUNTRY_RESEARCH_TOKENS: dict[str, str] = {
    **{alias: "GB" for alias in GREAT_BRITAIN_ALIASES},
    **{alias: "USA" for alias in UNITED_STATES_ALIASES},
}

# Common countries for title detection (ordered longest-first to avoid partial matches)
COUNTRY_PATTERNS: list[tuple[re.Pattern[str], str]] = [
    (
        re.compile(
            r"\b(?:great\s+britain|united\s+kingdom|grande[\s\-]+bretagne|royaume[\s\-]+uni|gro(?:ss|ß)britannien|england|g\.?b\.?|u\.?k\.?)\b",
            re.IGNORECASE,
        ),
        "Great Britain",
    ),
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


def clean_whitespace(text: str) -> str:
    return re.sub(r"\s+", " ", text or "").strip()


def canonicalize_publisher(token: str) -> str:
    """Maps a publisher alias token (e.g. 'Stanley Gibbons', 'S.G.', 'KM#') to its canonical OMC code."""
    norm = clean_whitespace(token).lower().rstrip("#")
    return PUBLISHER_ALIASES.get(norm, PUBLISHER_ALIASES.get(norm.rstrip("."), token.strip()))


def normalize_publisher_code(raw_code: str, raw_name: str = "") -> str:
    """Normalizes an Omnix catalog code/name pair to a canonical publisher code, ignoring UUIDs/internal IDs."""
    for candidate in (raw_code, raw_name):
        norm = clean_whitespace(candidate).lower().rstrip("#")
        if not norm:
            continue
        if norm in PUBLISHER_ALIASES:
            return PUBLISHER_ALIASES[norm]
        stripped = norm.rstrip(".")
        if stripped in PUBLISHER_ALIASES:
            return PUBLISHER_ALIASES[stripped]
        for alias, canon in PUBLISHER_ALIASES.items():
            if len(alias) >= 4 and alias in norm:
                return canon
    c = clean_whitespace(raw_code)
    # Ignore UUIDs or internal IDs like pub_1234
    if c and len(c) <= 6 and re.fullmatch(r"[A-Za-z]+", c):
        return c
    return ""
