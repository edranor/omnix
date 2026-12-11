#!/usr/bin/env python3
"""
Omnix Bundled Plugin: UPA Auction PDF -> Omnix Market Comps (OMC) Preprocessor
==============================================================================
Converts Universal Philatelic Auctions (UPA) Catalogue PDF and Prices Realised
PDF into an Omnix Market Comps (`omnix_market_comps_v1`) JSON file (`.omc.json`).

Supports two execution modes:
1. Standalone CLI:
   python3 upa_to_omc.py \
       --catalogue UPA103-Catalogue.pdf \
       --results UPA103-PricesRealised.pdf \
       --output UPA103.omc.json

2. Omnix Plugin JSON IPC (stdin -> stdout):
   Reads a JSON request from stdin:
   {
     "catalogue_pdf": "/path/to/UPA103-Catalogue.pdf",
     "results_pdf": "/path/to/UPA103-PricesRealised.pdf",
     "output_path": "/optional/path/to/UPA103.omc.json",
     "default_catalog_system": "SG"
   }
   Writes a JSON response to stdout containing `status`, `omc_json`, `summary`,
   `output_path`, and `warnings`.
"""

from __future__ import annotations

import argparse
from dataclasses import dataclass
from datetime import datetime, timezone
import json
import os
import re
import shutil
import subprocess
import sys
from typing import Any
import xml.etree.ElementTree as ET

OMC_FORMAT_VERSION = "omnix_market_comps_v1"
GENERATOR_NAME = "omnix-upa-to-omc/1.0"

# Brace-tag mapping for UPA catalogue descriptions
UPA_TAG_TO_STATE = {
    "UM": "mint_unhinged",
    "MH": "mint_hinged",
    "U": "used",
    "C": "on_cover",
}

NON_COMPARABLE_TAGS = {
    "CC": "collection",
    "MX": "collection",
    "S": "specimen",
    "BK": "other",
    "PS": "other",
    "P": "other",
    "PF": "other",
    "E": "other",
    "F": "other",
    "R": "other",
    "L": "other",
    "T": "other",
    "D": "other",
    "B": "other",
    "X": "other",
}

# Preserve known acronyms when normalizing ALL-CAPS UPA country headings
UPPERCASE_WORDS = {
    "GB", "UK", "USA", "U.S.A.", "UAE", "U.A.E.", "USSR", "U.S.S.R.",
    "UN", "U.N.", "PNG", "BWI", "B.W.I.", "BAT", "BIOT", "KUT", "K.U.T.",
    "QV", "KEVII", "KGV", "KGVI", "QEII", "QE2", "BEF", "MEF", "EAF", "BMA",
    "GPO", "PO", "A", "B", "II", "III", "IV", "V", "VI", "VII", "VIII",
}
LOWERCASE_WORDS = {"of", "and", "the", "in", "on", "to", "for", "de", "du", "des", "la", "le", "et"}

# Regexes
LOT_NUM_RE = re.compile(r"^\d{1,6}$")
RESULTS_PAIR_RE = re.compile(r"(?<!\d)(\d{1,6})\s+£([\d,]+\.\d{2})")
RESULTS_HEADER_AUCTION_RE = re.compile(r"\b(UPA\s*\d+[A-Za-z]?)\b", re.IGNORECASE)
RESULTS_HEADER_DATE_RE = re.compile(r"\b(\d{2})/(\d{2})/(\d{4})\b")
CAT_VALUE_RE = re.compile(r"\bCat\.?\s*£\s*([\d,]+(?:\.\d{1,2})?)", re.IGNORECASE)
ESTIMATE_RE = re.compile(r"£\s*([\d,]+(?:\.\d{1,2})?)\s*$")
BRACE_TAG_RE = re.compile(r"\{([A-Za-z0-9/]+)\}")
ITEM_COUNT_RE = re.compile(
    r"(?:\((\d{1,3})\s*v?\.?\)|\bset\s+of\s+(\d{1,3})\s*v?\b|\b(\d{1,3})\s*values?\b)",
    re.IGNORECASE,
)
SINGLE_CAT_RE = re.compile(r"^[A-Za-z]{0,4}\d+[A-Za-z]{0,4}$")
RANGE_CAT_RE = re.compile(r"^([A-Za-z]{0,4})(\d+)([A-Za-z]{0,3})\s*[-/]\s*([A-Za-z]{0,4})(\d+)([A-Za-z]{0,3})$")
COMMA_CAT_RE = re.compile(r",|&|\+")
DOT_LEADER_RE = re.compile(r"(?:\s*\.){3,}\s*£[\d,]+(?:\.\d{1,2})?\s*$")

# Indicators that a lot is NOT a clean complete set or single stamp
COLLECTION_DESC_RE = re.compile(
    r"\b(?:collection|coll\.?|accumulation|remainder|mixture|stockbook|stock\s+book|"
    r"album\s+pages?|on\s+leaves|selection|seln\.?|useful\s+range|duplicated\s+.*range|"
    r"group\s+of|quantity\s+of|about\s+\d+\s+covers?|lucky\s+dip|assortment|mixed\s+lot|"
    r"carton|box\s+of|binder|folder\s+of)\b",
    re.IGNORECASE,
)
PARTIAL_SET_DESC_RE = re.compile(
    r"\b(?:short\s+set|part\s+set|part\s+of|incomplete|missing\s+(?:the|sg\s*\d+[a-z]?|\d+|one|two|three|value|high|low)|"
    r"ex\.?\s+\d+|excl\.?|excluding|less\s+the|lower\s+\d+|higher\s+\d+|top\s+\d+|"
    r"plus\s+extra|with\s+extra|plus\s+additional|additional\s+settings?|extra\s+shade|"
    r"plus\s+a\s+single|plus\s+SG)\b",
    re.IGNORECASE,
)
MULTIPLE_DESC_RE = re.compile(
    r"\b(?:horiz(?:ontal)?\.?\s+pair|vert(?:ical)?\.?\s+pair|imperf\.?\s+pair|"
    r"se-?tenant\s+pair|block\s+of\s+\d|blocks\s+of|strips?\s+of\s+\d|gutter\s+pair|"
    r"tete-?beche\s+pair|plate\s+block|corner\s+block|marginal\s+block|"
    r"complete\s+sheet|full\s+sheet|half\s+sheet|pane\s+of|\bx\s*[2-9]\b|\bx\s*\d{2,}\b)\b",
    re.IGNORECASE,
)
SPECIMEN_DESC_RE = re.compile(r"\bSPECIMEN\b", re.IGNORECASE)
MULTI_COVER_DESC_RE = re.compile(r"\b(?:\d+\s+covers?|covers\s+to|covers\s+from|collection\s+of\s+.*covers)\b", re.IGNORECASE)

FAULT_PATTERNS: list[tuple[str, re.Pattern[str]]] = [
    ("thin", re.compile(r"\b(?:thin|thinned|thinning|surface\s+thin)\b", re.IGNORECASE)),
    ("crease", re.compile(r"\b(?:crease|creased|creasing|corner\s+bend|gum\s+bend|light\s+bend)\b", re.IGNORECASE)),
    ("tear", re.compile(r"\b(?:tear|torn|closed\s+tear|nick|split)\b", re.IGNORECASE)),
    ("repair", re.compile(r"\b(?:repair|repaired|re-?backed|reperforated|re-?perforated)\b", re.IGNORECASE)),
    ("perf_fault", re.compile(r"\b(?:short(?:ish)?\s+perf|pulled\s+perf|blunted\s+perf|missing\s+perf|nibbled\s+perf|clipped\s+perf|rough\s+perf)\b", re.IGNORECASE)),
    ("toning", re.compile(r"\b(?:toned|toning|tone\s+spot|foxing|rust\s+spot|yellowed\s+gum|gum\s+yellowing|light\s+yellowing)\b", re.IGNORECASE)),
    ("stain", re.compile(r"\b(?:stain|stained|soiled|dirty|ink\s+mark|crayon|blue\s+crayon|pencil\s+mark)\b", re.IGNORECASE)),
    ("pinhole", re.compile(r"\b(?:pinhole|pin\s+hole|pin-?hole)\b", re.IGNORECASE)),
    ("gum_fault", re.compile(r"\b(?:regummed|re-?gummed|disturbed\s+gum|patchy\s+gum|streaky\s+gum|sweated\s+gum|adherence|gum\s+adherence)\b", re.IGNORECASE)),
    ("heavy_cancel", re.compile(r"\b(?:heavy(?:ish)?\s+.*cancel|heavy\s+pmk|smudged\s+cancel|cancellation\s+covers\s+most)\b", re.IGNORECASE)),
    ("cut_into", re.compile(r"\b(?:cut\s+into|touched\s+at|shaved|clipped\s+margin)\b", re.IGNORECASE)),
    ("general_fault", re.compile(r"\b(?:faults?|spacefiller|space\s+filler|damaged|defective|seconds?)\b", re.IGNORECASE)),
]
NEGATED_FAULT_RE = re.compile(r"\b(?:no|without|free\s+(?:of|from))\s+(?:visible\s+)?(?:faults?|thins?|creases?|tears?|toning)\b", re.IGNORECASE)

GRADE_PATTERNS: list[tuple[str, re.Pattern[str]]] = [
    ("Superb", re.compile(r"\bsuperb\b", re.IGNORECASE)),
    ("VFU", re.compile(r"\b(?:v\.?f\.?u\.?|very\s+fine\s+(?:cds\s+)?used)\b", re.IGNORECASE)),
    ("FU", re.compile(r"\b(?:f\.?u\.?|fine\s+(?:cds\s+)?used)\b", re.IGNORECASE)),
    ("VGU", re.compile(r"\b(?:v\.?g\.?u\.?|very\s+good\s+used)\b", re.IGNORECASE)),
    ("GU", re.compile(r"\b(?:g\.?u\.?|good\s+used)\b", re.IGNORECASE)),
    ("VFM", re.compile(r"\b(?:v\.?f\.?m\.?|very\s+fine\s+mint)\b", re.IGNORECASE)),
    ("FM", re.compile(r"\b(?:f\.?m\.?|fine\s+mint)\b", re.IGNORECASE)),
    ("LMM", re.compile(r"\b(?:v\.?l\.?m\.?m\.?|l\.?m\.?m\.?|lightly\s+mounted\s+mint)\b", re.IGNORECASE)),
    ("UMM", re.compile(r"\b(?:u\.?m\.?m\.?|u\.?m\.?|unmounted\s+mint|never\s+hinged)\b", re.IGNORECASE)),
    ("MM", re.compile(r"\b(?:m\.?m\.?|mounted\s+mint)\b", re.IGNORECASE)),
]


@dataclass
class WordBox:
    text: str
    x_min: float
    y_min: float
    x_max: float
    y_max: float


@dataclass
class CatalogueLot:
    lot_number: str
    country: str
    section: str | None
    raw_cat_no: str
    description: str
    estimate: float | None
    page_number: int


def run_pdftotext(pdf_path: str, extra_args: list[str]) -> str:
    pdftotext = shutil.which("pdftotext")
    if not pdftotext:
        raise RuntimeError(
            "pdftotext (poppler-utils) is required to parse UPA PDF files, "
            "but was not found on PATH."
        )
    cmd = [pdftotext, *extra_args, pdf_path, "-"]
    proc = subprocess.run(cmd, capture_output=True, text=True, check=False)
    if proc.returncode != 0:
        err = (proc.stderr or "").strip()
        raise RuntimeError(f"pdftotext failed on '{pdf_path}' (exit {proc.returncode}): {err}")
    return proc.stdout


def parse_results_pdf(results_pdf: str) -> tuple[dict[str, float], str | None, str | None]:
    """Parses UPA Prices Realised PDF -> ({lot_number: realized_price}, source_name, event_date_iso)."""
    text = run_pdftotext(results_pdf, ["-layout"])
    source_name: str | None = None
    event_date: str | None = None

    header_chunk = "\n".join(text.splitlines()[:10])
    m_auction = RESULTS_HEADER_AUCTION_RE.search(header_chunk)
    if m_auction:
        source_name = re.sub(r"\s+", " ", m_auction.group(1).strip().upper())
    m_date = RESULTS_HEADER_DATE_RE.search(header_chunk)
    if m_date:
        dd, mm, yyyy = m_date.group(1), m_date.group(2), m_date.group(3)
        event_date = f"{yyyy}-{mm}-{dd}"

    realized: dict[str, float] = {}
    for m in RESULTS_PAIR_RE.finditer(text):
        lot_no = m.group(1)
        price_str = m.group(2).replace(",", "")
        try:
            price = float(price_str)
        except ValueError:
            continue
        if price >= 0.0:
            realized[lot_no] = price

    return realized, source_name, event_date


def _smart_title_case(text: str) -> str:
    cleaned = re.sub(r"\s+", " ", text).strip()
    if not cleaned:
        return cleaned
    # Only re-case if the string is predominantly ALL-CAPS
    letters = [c for c in cleaned if c.isalpha()]
    if not letters or sum(1 for c in letters if c.isupper()) / len(letters) < 0.85:
        return cleaned

    tokens = cleaned.split(" ")
    out: list[str] = []
    for idx, tok in enumerate(tokens):
        upper_tok = tok.upper()
        if upper_tok in UPPERCASE_WORDS:
            out.append(upper_tok)
        elif idx > 0 and tok.lower() in LOWERCASE_WORDS:
            out.append(tok.lower())
        elif "-" in tok:
            parts = tok.split("-")
            out.append(
                "-".join(
                    p.upper() if p.upper() in UPPERCASE_WORDS else p.capitalize()
                    for p in parts
                )
            )
        else:
            out.append(tok.capitalize())
    return " ".join(out)


# Sub-heading suffixes that denote an era/category section within the same country
# (rather than a distinct stamp-issuing entity like "Aden - Kathiri State of Seiyun").
ERA_OR_SECTION_SUBHEAD_RE = re.compile(
    r"^(?:QV|KEVII|KGV|KGVI|QEII|QE2|Pre-?Stamp|Line\s+Engraved|Surface\s+Printed|"
    r"Embossed|Postage\s+Dues?|Officials?|Booklets?|Covers?|Postal\s+History|"
    r"Postal\s+Stationery|Airmails?|Air\s+Mails?|Commemoratives?|Definitives?|"
    r"Collections?|Mixtures?|Revenues?|Fiscals?|Cinderellas?|Regionals?|"
    r"Channel\s+Islands|Machins?|Wildings?|Castles?|High\s+Values?|Specimens?|"
    r"Proofs?|Essays?|Errors?|Varieties|Modern|Early|Classic|19\d\d|18\d\d|20\d\d|"
    r"Miscellaneous|Back\s+of\s+(?:the\s+)?Book|Express|Parcel\s+Post|Charity|"
    r"Semi-?Postals?|Occupation|Overprints?|Controls?|Cylinders?|First\s+Day\s+Covers?)\b",
    re.IGNORECASE,
)


def parse_country_and_section(raw_heading: str) -> tuple[str, str | None]:
    """
    Splits a UPA column/inline heading into (country, optional_section).

    Preserves distinct stamp-issuing entities (e.g. `Aden - Kathiri State of Seiyun`)
    as the country name so their SG numbers never collide with the parent entity, while
    splitting era/category sub-headings (e.g. `Great Britain - QV (Line Engraved)` ->
    country=`Great Britain`, section=`QV (Line Engraved)`).
    """
    heading = re.sub(r"\s*[-–—]\s*continued\s*$", "", raw_heading, flags=re.IGNORECASE)
    heading = re.sub(r"\s*\(continued\)\s*$", "", heading, flags=re.IGNORECASE)
    heading = re.sub(r"\s+", " ", heading).strip(" -–—:")
    if not heading:
        return "", None

    is_gallery = False
    if re.match(r"^Gallery\s*[-–—]\s*", heading, flags=re.IGNORECASE):
        is_gallery = True
        heading = re.sub(r"^Gallery\s*[-–—]\s*", "", heading, flags=re.IGNORECASE).strip()

    parts = [p.strip() for p in re.split(r"\s+[-–—]\s+", heading) if p.strip()]
    if not parts:
        return "", None

    country_parts = [_smart_title_case(parts[0])]
    section_parts: list[str] = []
    in_section = False
    for part in parts[1:]:
        titled = _smart_title_case(part)
        if in_section or ERA_OR_SECTION_SUBHEAD_RE.match(part):
            in_section = True
            section_parts.append(titled)
        else:
            country_parts.append(titled)

    country = " - ".join(country_parts)
    if is_gallery:
        section_parts = ["Gallery", *section_parts]
    section = " - ".join(section_parts) if section_parts else None
    return country, section


def _strip_ns(tag: str) -> str:
    if "}" in tag:
        return tag.split("}", 1)[1]
    return tag


def _group_words_into_lines(words: list[WordBox], y_tolerance: float = 3.0) -> list[list[WordBox]]:
    if not words:
        return []
    sorted_words = sorted(words, key=lambda w: (w.y_min, w.x_min))
    lines: list[list[WordBox]] = []
    current_line: list[WordBox] = [sorted_words[0]]
    current_y = sorted_words[0].y_min

    for w in sorted_words[1:]:
        if abs(w.y_min - current_y) <= y_tolerance:
            current_line.append(w)
        else:
            current_line.sort(key=lambda item: item.x_min)
            lines.append(current_line)
            current_line = [w]
            current_y = w.y_min
    current_line.sort(key=lambda item: item.x_min)
    lines.append(current_line)
    return lines


def _detect_column_geometry(page_words: list[WordBox], page_width: float) -> list[tuple[float, float, float, float, float]]:
    """
    Detects 1 or 2 catalogue columns on a page by finding the `Lot` / `Description`
    header words aligned on the same baseline (supporting both normal pages and
    section-opener pages with top banners).
    Returns a list of `(col_x_min, lot_max_x, cat_max_x, col_x_max, header_y)` tuples.
    """
    lot_candidates = [w for w in page_words if w.text == "Lot" and w.y_min < 350.0]
    desc_candidates = [w for w in page_words if w.text == "Description" and w.y_min < 350.0]

    matched_pairs: list[tuple[WordBox, WordBox]] = []
    for lot_w in sorted(lot_candidates, key=lambda w: (w.y_min, w.x_min)):
        same_row_desc = [
            d for d in desc_candidates
            if abs(d.y_min - lot_w.y_min) <= 3.5 and 35.0 <= (d.x_min - lot_w.x_min) <= 90.0
        ]
        if same_row_desc:
            same_row_desc.sort(key=lambda d: d.x_min)
            matched_pairs.append((lot_w, same_row_desc[0]))

    if not matched_pairs:
        return []

    # Sort columns left-to-right; keep the topmost header per horizontal slot
    matched_pairs.sort(key=lambda pair: (pair[0].x_min, pair[0].y_min))
    deduped: list[tuple[WordBox, WordBox]] = []
    for pair in matched_pairs:
        if not deduped or abs(pair[0].x_min - deduped[-1][0].x_min) > 40.0:
            deduped.append(pair)

    columns: list[tuple[float, float, float, float, float]] = []
    for idx, (lot_w, desc_w) in enumerate(deduped):
        col_x_min = max(0.0, lot_w.x_min - 8.0)
        if idx + 1 < len(deduped):
            col_x_max = deduped[idx + 1][0].x_min - 6.0
        else:
            col_x_max = page_width

        # Lot numbers are strictly left-aligned with the `Lot` header (`x_min ~= lot_w.x_min`),
        # whereas wide centered Cat Nos can start as early as `lot_w.x_min + 18`.
        lot_max_x = lot_w.x_min + 10.0
        cat_max_x = desc_w.x_min - 3.5
        columns.append((col_x_min, lot_max_x, cat_max_x, col_x_max, lot_w.y_min))

    return columns


def _is_footer_or_header_line(y_min: float, header_y: float, page_height: float, line_text: str) -> bool:
    if y_min <= header_y + 8.0:
        return True
    if y_min > page_height - 32.0:
        return True
    upper = line_text.upper()
    if "UPASTAMPAUCTIONS.CO.UK" in upper or "NO BUYER" in upper or "REDUCING ESTIMATE" in upper:
        return True
    if upper in ("LOT NO CAT NO DESCRIPTION ESTIMATE", "LOT CAT DESCRIPTION ESTIMATE"):
        return True
    return False


def _is_heading_line(
    line_words: list[WordBox],
    lot_words: list[WordBox],
    cat_words: list[WordBox],
    desc_words: list[WordBox],
    desc_start_x: float,
    col_x_max: float,
    y_min: float,
    header_y: float,
) -> bool:
    if lot_words or cat_words or not desc_words:
        return False
    text = " ".join(w.text for w in desc_words).strip()
    if not text:
        return False
    # Top-of-column continued heading (sits directly under column header, ~12..25pt below header_y)
    if y_min < header_y + 25.0:
        if text.lower() in ("no", "no no"):
            return False
        if "£" in text or "{" in text:
            return False
        return True
    # Inline country/section heading: centered inside the description area, no £ price, no brace tag
    if "£" in text or "{" in text or "}" in text or "..." in text:
        return False
    first_x = desc_words[0].x_min
    last_x = desc_words[-1].x_max
    if first_x >= desc_start_x + 12.0 and last_x <= col_x_max - 12.0 and len(text) <= 65:
        if text.endswith(".") and not text.upper().endswith("U.S.A.") and not text.upper().endswith("ST."):
            return False
        letters = [c for c in text if c.isalpha()]
        if not letters:
            return False
        upper_ratio = sum(1 for c in letters if c.isupper()) / len(letters)
        is_all_caps = upper_ratio >= 0.85
        is_titled = text[0].isupper() and (" - " in text or "continued" in text.lower() or len(text.split()) <= 5)
        return is_all_caps or is_titled
    return False


def parse_catalogue_pdf(catalogue_pdf: str) -> tuple[list[CatalogueLot], list[str]]:
    """Parses UPA Catalogue PDF using exact word bounding boxes from `pdftotext -bbox-layout`."""
    xml_text = run_pdftotext(catalogue_pdf, ["-bbox-layout"])
    warnings: list[str] = []

    # Strip illegal XML 1.0 control characters that pdftotext can emit from raw PDF glyph streams
    xml_text = re.sub(r"[\x00-\x08\x0b\x0c\x0e-\x1f]", "", xml_text)

    try:
        root = ET.fromstring(xml_text)
    except ET.ParseError as exc:
        raise RuntimeError(f"Failed to parse pdftotext bbox XML for '{catalogue_pdf}': {exc}") from exc

    lots: list[CatalogueLot] = []
    current_country = ""
    current_section: str | None = None
    active_lot: CatalogueLot | None = None
    active_desc_parts: list[str] = []
    active_cat_parts: list[str] = []

    def flush_active_lot() -> None:
        nonlocal active_lot, active_desc_parts, active_cat_parts
        if active_lot is None:
            return
        full_desc = re.sub(r"\s+", " ", " ".join(active_desc_parts)).strip()
        estimate: float | None = None
        m_est = ESTIMATE_RE.search(full_desc)
        if m_est:
            try:
                estimate = float(m_est.group(1).replace(",", ""))
            except ValueError:
                estimate = None
        # Strip trailing dot-leader + estimate from clean description
        clean_desc = DOT_LEADER_RE.sub("", full_desc).strip()
        if estimate is not None and clean_desc == full_desc:
            clean_desc = ESTIMATE_RE.sub("", clean_desc).rstrip(" .")

        raw_cat = re.sub(r"\s+", " ", " ".join(active_cat_parts)).strip()
        active_lot.raw_cat_no = raw_cat
        active_lot.description = clean_desc
        active_lot.estimate = estimate
        lots.append(active_lot)
        active_lot = None
        active_desc_parts = []
        active_cat_parts = []

    page_index = 0
    for elem in root.iter():
        if _strip_ns(elem.tag) != "page":
            continue
        page_index += 1
        page_width = float(elem.attrib.get("width", "595.276"))
        page_height = float(elem.attrib.get("height", "841.89"))

        page_words: list[WordBox] = []
        for sub in elem.iter():
            if _strip_ns(sub.tag) == "word":
                txt = (sub.text or "").strip()
                if not txt:
                    continue
                page_words.append(
                    WordBox(
                        text=txt,
                        x_min=float(sub.attrib["xMin"]),
                        y_min=float(sub.attrib["yMin"]),
                        x_max=float(sub.attrib["xMax"]),
                        y_max=float(sub.attrib["yMax"]),
                    )
                )

        columns = _detect_column_geometry(page_words, page_width)
        if not columns:
            # Cover / editorial / photo plate page
            continue

        for col_x_min, lot_max_x, cat_max_x, col_x_max, header_y in columns:
            desc_start_x = cat_max_x + 3.5
            col_words = [
                w for w in page_words
                if w.x_min >= col_x_min and w.x_min < col_x_max
            ]
            lines = _group_words_into_lines(col_words, y_tolerance=3.2)

            for line in lines:
                line_y = line[0].y_min
                line_text = " ".join(w.text for w in line)
                if _is_footer_or_header_line(line_y, header_y, page_height, line_text):
                    continue

                lot_words = [w for w in line if w.x_min < lot_max_x]
                cat_words = [w for w in line if lot_max_x <= w.x_min < cat_max_x]
                desc_words = [w for w in line if w.x_min >= cat_max_x]

                # Skip the "No No" sub-header row under "Lot Cat"
                if line_y < header_y + 24.0 and all(w.text == "No" for w in (lot_words + cat_words)) and not desc_words:
                    continue

                if _is_heading_line(line, lot_words, cat_words, desc_words, desc_start_x, col_x_max, line_y, header_y):
                    heading_text = " ".join(w.text for w in desc_words).strip()
                    country, section = parse_country_and_section(heading_text)
                    if country:
                        # Top-of-column "- continued" heading can appear while a lot wraps across columns!
                        is_continued = "continued" in heading_text.lower()
                        if not is_continued:
                            flush_active_lot()
                        current_country = country
                        current_section = section
                    continue

                lot_token = "".join(w.text for w in lot_words).strip()
                if lot_token and LOT_NUM_RE.match(lot_token):
                    flush_active_lot()
                    active_lot = CatalogueLot(
                        lot_number=lot_token,
                        country=current_country,
                        section=current_section,
                        raw_cat_no="",
                        description="",
                        estimate=None,
                        page_number=page_index,
                    )
                    if cat_words:
                        active_cat_parts.append(" ".join(w.text for w in cat_words))
                    if desc_words:
                        active_desc_parts.append(" ".join(w.text for w in desc_words))
                elif active_lot is not None:
                    # Continuation line of active lot (occasionally cat_no wraps across 2 lines)
                    if cat_words:
                        active_cat_parts.append(" ".join(w.text for w in cat_words))
                    if desc_words:
                        active_desc_parts.append(" ".join(w.text for w in desc_words))

    flush_active_lot()
    return lots, warnings


def expand_catalog_range(raw_cat_no: str) -> tuple[str, str] | None:
    """
    Expands abbreviated SG catalog ranges into (range_start, range_end).
    Examples:
      "118-28"   -> ("118", "128")
      "118/128"  -> ("118", "128")
      "136/7"    -> ("136", "137")
      "143-53"   -> ("143", "153")
      "157-167b" -> ("157", "167b")
      "O12-18"   -> ("O12", "O18")
    """
    m = RANGE_CAT_RE.match(raw_cat_no.strip())
    if not m:
        return None
    p1, n1, s1, p2, n2, s2 = m.groups()
    if not p2 and p1:
        p2 = p1
    if p1.upper() != p2.upper():
        return None
    # Handle shorthand end digits (e.g. "118-28" -> "128", "136/7" -> "137", "98-05" -> "105")
    if len(n2) < len(n1):
        expanded_n2 = n1[: len(n1) - len(n2)] + n2
        if int(expanded_n2) < int(n1):
            prefix_int = int(n1[: len(n1) - len(n2)]) + 1
            expanded_n2 = f"{prefix_int}{n2}"
        n2 = expanded_n2
    elif len(n2) == len(n1) and n2.startswith("0") and int(n2) < int(n1):
        n2 = f"1{n2}"
    if int(n2) < int(n1):
        return None
    return f"{p1}{n1}{s1}", f"{p2}{n2}{s2}"


def detect_faults(description: str) -> list[str]:
    cleaned = NEGATED_FAULT_RE.sub("", description)
    found: list[str] = []
    for tag, pattern in FAULT_PATTERNS:
        if pattern.search(cleaned):
            found.append(tag)
    return found


def detect_grade_label(description: str) -> str | None:
    for label, pattern in GRADE_PATTERNS:
        if pattern.search(description):
            return label
    return None


def extract_catalog_value(description: str) -> float | None:
    m = CAT_VALUE_RE.search(description)
    if not m:
        return None
    try:
        return float(m.group(1).replace(",", ""))
    except ValueError:
        return None


def extract_item_count(description: str) -> int | None:
    m = ITEM_COUNT_RE.search(description)
    if not m:
        return None
    raw = m.group(1) or m.group(2) or m.group(3)
    try:
        val = int(raw)
        return val if val > 0 else None
    except (TypeError, ValueError):
        return None


def classify_lot(lot: CatalogueLot) -> dict[str, Any]:
    """Classifies a UPA catalogue lot into normalized OMC comp fields."""
    desc = lot.description
    raw_cat = lot.raw_cat_no.strip()
    # Normalize "SG 127" or "SG127" if present in cat_no column
    clean_cat = re.sub(r"^SG\s*\.?\s*", "", raw_cat, flags=re.IGNORECASE).strip()

    tags = [t.upper() for t in BRACE_TAG_RE.findall(desc)]
    primary_tag = tags[-1] if tags else None

    # Determine market_state
    market_state = UPA_TAG_TO_STATE.get(primary_tag or "", "")
    desc_lower = desc.lower()

    if market_state == "mint_hinged" and (
        "no gum" in desc_lower or "m.n.g." in desc_lower or "without gum" in desc_lower
    ):
        market_state = "mint_no_gum"
    elif market_state == "used" and re.search(r"\bc\.?t\.?o\.?\b", desc, re.IGNORECASE):
        market_state = "cto"
    elif market_state == "mint_hinged":
        # Guard against occasional UPA tag typos (e.g. description says "Fine used" with no mint mention, tagged {MH})
        has_used = bool(re.search(r"\b(?:fine\s+used|v\.?f\.?u\.?|very\s+fine\s+used|cds\s+used)\b", desc, re.IGNORECASE))
        has_mint = bool(re.search(r"\b(?:mint|m\.?m\.?|u\.?m\.?|o\.?g\.?|gum)\b", desc, re.IGNORECASE))
        if has_used and not has_mint:
            market_state = "used"
    elif not market_state:
        if re.search(r"\b(?:u\.?m\.?m\.?|u\.?m\.?|unmounted\s+mint|never\s+hinged)\b", desc, re.IGNORECASE):
            market_state = "mint_unhinged"
        elif re.search(r"\b(?:m\.?n\.?g\.?|no\s+gum|unused\s+no\s+gum)\b", desc, re.IGNORECASE):
            market_state = "mint_no_gum"
        elif re.search(r"\b(?:m\.?m\.?|l\.?m\.?m\.?|v\.?f\.?m\.?|mounted\s+mint|fine\s+mint|o\.?g\.?)\b", desc, re.IGNORECASE):
            market_state = "mint_hinged"
        elif re.search(r"\b(?:f\.?u\.?|v\.?f\.?u\.?|g\.?u\.?|v\.?g\.?u\.?|used)\b", desc, re.IGNORECASE):
            market_state = "used"
        else:
            market_state = "used"

    # Determine lot_scope and range endpoints
    range_bounds = expand_catalog_range(clean_cat) if clean_cat else None
    item_count = extract_item_count(desc)
    lot_scope = "other"

    if primary_tag in NON_COMPARABLE_TAGS:
        lot_scope = NON_COMPARABLE_TAGS[primary_tag]
    elif SPECIMEN_DESC_RE.search(desc):
        lot_scope = "specimen"
    elif not clean_cat or COLLECTION_DESC_RE.search(desc):
        lot_scope = "collection"
    elif primary_tag == "C" and MULTI_COVER_DESC_RE.search(desc):
        lot_scope = "collection"
    elif COMMA_CAT_RE.search(clean_cat):
        lot_scope = "partial_set"
    elif range_bounds is not None:
        if re.search(r"\bpart\b", clean_cat, re.IGNORECASE) or PARTIAL_SET_DESC_RE.search(desc):
            lot_scope = "partial_set"
        elif MULTIPLE_DESC_RE.search(desc):
            lot_scope = "multiple"
        else:
            lot_scope = "set"
    elif SINGLE_CAT_RE.match(clean_cat):
        if clean_cat.lower().endswith("var") or clean_cat.lower().endswith("s"):
            # Specimen suffix like "37s" or unnamed variety "46var"
            lot_scope = "specimen" if SPECIMEN_DESC_RE.search(desc) else "other"
        elif MULTIPLE_DESC_RE.search(desc):
            lot_scope = "multiple"
        elif item_count is not None and item_count > 1:
            lot_scope = "partial_set"
        else:
            lot_scope = "single"
    else:
        # e.g. "41-49 part", "279-a", "37s/40s", "SG Spec. As66h"
        if re.search(r"\bpart\b", clean_cat, re.IGNORECASE):
            lot_scope = "partial_set"
        else:
            lot_scope = "other"

    fault_tags = detect_faults(desc)
    grade_label = detect_grade_label(desc)
    catalog_value = extract_catalog_value(desc)

    entry: dict[str, Any] = {
        "lot_number": lot.lot_number,
        "country": lot.country,
        "section": lot.section,
        "catalog_system": "SG",
        "catalog_code": clean_cat or None,
        "range_start": range_bounds[0] if range_bounds else None,
        "range_end": range_bounds[1] if range_bounds else None,
        "item_count": item_count,
        "lot_scope": lot_scope,
        "market_state": market_state,
        "estimate": lot.estimate,
        "catalog_value": catalog_value,
        "has_faults": len(fault_tags) > 0,
        "fault_tags": fault_tags,
        "grade_label": grade_label,
        "upa_tag": primary_tag,
        "description": desc,
    }
    return entry


def build_omc_document(
    catalogue_pdf: str,
    results_pdf: str,
    default_catalog_system: str = "SG",
    include_non_comparable: bool = False,
) -> tuple[dict[str, Any], dict[str, Any], list[str]]:
    """Builds the Omnix Market Comps (`omnix_market_comps_v1`) JSON document."""
    realized_by_lot, source_name, event_date = parse_results_pdf(results_pdf)
    catalogue_lots, warnings = parse_catalogue_pdf(catalogue_pdf)

    if not source_name:
        base = os.path.basename(catalogue_pdf)
        m = RESULTS_HEADER_AUCTION_RE.search(base)
        source_name = re.sub(r"\s+", " ", m.group(1).upper()) if m else os.path.splitext(base)[0]

    if not event_date:
        event_date = datetime.now(timezone.utc).strftime("%Y-%m-%d")
        warnings.append("Could not detect auction closing date in results PDF; defaulted to today.")

    lots_by_number: dict[str, CatalogueLot] = {}
    duplicate_lot_numbers = 0
    for lot in catalogue_lots:
        if lot.lot_number in lots_by_number:
            duplicate_lot_numbers += 1
        lots_by_number[lot.lot_number] = lot

    if duplicate_lot_numbers > 0:
        warnings.append(f"Encountered {duplicate_lot_numbers} duplicate lot number(s) in catalogue PDF.")

    comps: list[dict[str, Any]] = []
    missing_in_catalogue = 0
    scope_counts: dict[str, int] = {}

    for lot_number, sale_price in sorted(realized_by_lot.items(), key=lambda kv: int(kv[0])):
        lot = lots_by_number.get(lot_number)
        if lot is None:
            missing_in_catalogue += 1
            continue

        entry = classify_lot(lot)
        entry["sale_price"] = round(sale_price, 2)
        entry["shipping_cost"] = 0.0
        entry["currency"] = "GBP"
        entry["sale_date"] = event_date
        if default_catalog_system:
            entry["catalog_system"] = default_catalog_system

        scope = entry["lot_scope"]
        scope_counts[scope] = scope_counts.get(scope, 0) + 1

        if include_non_comparable or scope in ("single", "set"):
            comps.append(entry)

    if missing_in_catalogue > 0:
        warnings.append(
            f"{missing_in_catalogue} sold lot(s) in results PDF were not found in the catalogue PDF."
        )

    summary = {
        "source_name": source_name,
        "event_date": event_date,
        "catalogue_lots_parsed": len(catalogue_lots),
        "results_lots_parsed": len(realized_by_lot),
        "joined_sold_lots": len(realized_by_lot) - missing_in_catalogue,
        "emitted_comps": len(comps),
        "single_item_lots": scope_counts.get("single", 0),
        "set_lots": scope_counts.get("set", 0),
        "partial_set_lots": scope_counts.get("partial_set", 0),
        "multiple_lots": scope_counts.get("multiple", 0),
        "collection_lots": scope_counts.get("collection", 0),
        "specimen_lots": scope_counts.get("specimen", 0),
        "other_lots": scope_counts.get("other", 0),
    }

    document = {
        "format": OMC_FORMAT_VERSION,
        "generator": GENERATOR_NAME,
        "generated_at": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "source_name": source_name,
        "source_type": "auction",
        "auction_house": "Universal Philatelic Auctions",
        "event_date": event_date,
        "currency": "GBP",
        "buyers_premium_pct": 0.0,
        "default_catalog_system": default_catalog_system,
        "summary": summary,
        "comps": comps,
    }
    return document, summary, warnings


def describe_plugin() -> dict[str, Any]:
    """Returns declarative input metadata for Omnix Settings > Tools standalone plugin runner."""
    return {
        "name": "UPA Auction PDF to OMC Preprocessor",
        "description": (
            "Converts Universal Philatelic Auctions (UPA) Catalogue and Prices Realised PDFs "
            "into an Omnix Market Comps (.omc.json) feed."
        ),
        "inputs": [
            {
                "key": "catalogue_pdf",
                "label": "UPA Catalogue PDF",
                "type": "file",
                "required": True,
                "placeholder": "/path/to/UPA-Catalogue.pdf",
            },
            {
                "key": "results_pdf",
                "label": "UPA Prices Realised PDF",
                "type": "file",
                "required": True,
                "placeholder": "/path/to/UPA-PricesRealised.pdf",
            },
            {
                "key": "output_path",
                "label": "Output .omc.json File",
                "type": "output_file",
                "required": True,
                "placeholder": "/path/to/UPA.omc.json",
                "suggestFromKey": "catalogue_pdf",
                "suggestExtension": ".omc.json",
            },
            {
                "key": "default_catalog_system",
                "label": "Default Catalog System",
                "type": "text",
                "required": False,
                "defaultValue": "SG",
                "placeholder": "SG",
            },
        ],
    }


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
            "UPA Auction PDF to OMC Preprocessor expects a JSON object with 'catalogue_pdf' and 'results_pdf', "
            "not a list of catalog items. Run it from Settings > Tools > Run instead of an item/table menu."
        )
        print(json.dumps({"success": False, "status": "error", "error": err, "errorMessage": err}))
        return 1

    catalogue_pdf = str(req.get("catalogue_pdf") or "").strip()
    results_pdf = str(req.get("results_pdf") or "").strip()
    output_path = str(req.get("output_path") or "").strip() or None
    default_catalog_system = str(req.get("default_catalog_system") or "SG").strip() or "SG"
    include_non_comparable = bool(req.get("include_non_comparable", False))
    omit_inline_json = bool(req.get("omit_inline_json", False))

    if not catalogue_pdf or not os.path.isfile(catalogue_pdf):
        print(json.dumps({"status": "error", "error": f"Catalogue PDF not found: {catalogue_pdf}"}))
        return 1
    if not results_pdf or not os.path.isfile(results_pdf):
        print(json.dumps({"status": "error", "error": f"Prices Realised PDF not found: {results_pdf}"}))
        return 1

    try:
        doc, summary, warnings = build_omc_document(
            catalogue_pdf=catalogue_pdf,
            results_pdf=results_pdf,
            default_catalog_system=default_catalog_system,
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
            f"{summary['source_name']} ({summary['event_date']}): "
            f"{summary['single_item_lots']} single + {summary['set_lots']} set lots "
            f"parsed from {summary['joined_sold_lots']} sold lots"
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
        description="Convert UPA Catalogue + Prices Realised PDFs into Omnix Market Comps (.omc.json)."
    )
    parser.add_argument("--describe", action="store_true", help="Print JSON input schema for Omnix plugin runner.")
    parser.add_argument("--ipc", action="store_true", help="Run in Omnix JSON stdin/stdout IPC mode.")
    parser.add_argument("--catalogue", "-c", help="Path to UPA Catalogue PDF.")
    parser.add_argument("--results", "-r", help="Path to UPA Prices Realised PDF.")
    parser.add_argument("--output", "-o", help="Path to write .omc.json output (defaults to stdout).")
    parser.add_argument("--catalog-system", default="SG", help="Default catalog system code (default: SG).")
    parser.add_argument(
        "--include-all",
        action="store_true",
        help="Include collections, multiples, specimens, and partial sets in output.",
    )
    args = parser.parse_args(argv)

    if args.describe:
        print(json.dumps(describe_plugin(), ensure_ascii=False))
        return 0

    if args.ipc or (not args.catalogue and not args.results and not sys.stdin.isatty()):
        return run_ipc_mode()

    if not args.catalogue or not args.results:
        parser.error("--catalogue and --results are required in CLI mode.")

    doc, summary, warnings = build_omc_document(
        catalogue_pdf=args.catalogue,
        results_pdf=args.results,
        default_catalog_system=args.catalog_system,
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
            f"from {summary['source_name']} ({summary['event_date']}) to {args.output}",
            file=sys.stderr,
        )
        for w in warnings:
            print(f"Warning: {w}", file=sys.stderr)
    else:
        print(omc_json)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
