"""
Omnix Shared Market Comps (OMC) Parsing & Document Utilities
============================================================
Pure Python 3 standard-library helper shared by Omnix bundled OMC converter
plugins (`san_to_omc.py`, `delcampe_to_omc.py`, `numisbids_to_omc.py`,
`sixbid_to_omc.py`, and `csv_to_omc.py`).
"""

from __future__ import annotations

from dataclasses import dataclass
from datetime import datetime, timezone
import json
import os
import re
import sys
from typing import Any, Callable

_PLUGIN_DIR = os.path.dirname(os.path.abspath(__file__))
if _PLUGIN_DIR not in sys.path:
    sys.path.insert(0, _PLUGIN_DIR)

from ebay_catalog_common import (  # noqa: E402
    COUNTRY_PATTERNS,
    canonicalize_publisher,
    clean_whitespace,
)

OMC_FORMAT_VERSION = "omnix_market_comps_v1"
SUPPORTED_EXTENSIONS = {".html", ".htm", ".csv", ".tsv", ".txt"}

MONTH_MAP: dict[str, int] = {
    "jan": 1, "january": 1, "januar": 1, "janvier": 1,
    "feb": 2, "february": 2, "februar": 2, "fev": 2, "fév": 2, "fevrier": 2, "février": 2,
    "mar": 3, "march": 3, "marz": 3, "märz": 3, "mars": 3,
    "apr": 4, "april": 4, "avr": 4, "avril": 4,
    "may": 5, "mai": 5,
    "jun": 6, "june": 6, "juni": 6, "juin": 6,
    "jul": 7, "july": 7, "juli": 7, "juil": 7, "juillet": 7,
    "aug": 8, "august": 8, "aout": 8, "août": 8,
    "sep": 9, "sept": 9, "september": 9, "septembre": 9,
    "oct": 10, "october": 10, "okt": 10, "oktober": 10, "octobre": 10,
    "nov": 11, "november": 11, "novembre": 11,
    "dec": 12, "december": 12, "dez": 12, "dezember": 12, "decembre": 12, "décembre": 12,
}

PREFIX_PRICE_RE = re.compile(
    r"(US\s*\$|CA\s*\$|AU\s*\$|NZ\s*\$|CHF|EUR|GBP|USD|CAD|AUD|NZD|£|\$|€)\s*([\d.,'\u2019]+)",
    re.IGNORECASE,
)
SUFFIX_PRICE_RE = re.compile(
    r"([\d.,'\u2019]+)\s*(€|£|\$|EUR|GBP|USD|CHF|CAD|AUD|NZD)\b",
    re.IGNORECASE,
)
UNSOLD_RE = re.compile(
    r"\b(?:unsold|passed|withdrawn|no\s+sale|not\s+sold|non\s+vendu|invendu|nicht\s+verkauft|zurückgezogen)\b",
    re.IGNORECASE,
)

ISO_DATE_RE = re.compile(r"\b(\d{4})-(\d{2})-(\d{2})\b")
DMY_TEXT_DATE_RE = re.compile(r"\b(\d{1,2})[\s.\-/]+([A-Za-zÀ-ÿ]{3,10})\.?[\s,\-/]+(\d{2,4})\b")
MDY_TEXT_DATE_RE = re.compile(r"\b([A-Za-zÀ-ÿ]{3,10})\.?\s+(\d{1,2}),?\s+(\d{2,4})\b")
SLASH_DATE_RE = re.compile(r"\b(\d{1,2})/(\d{1,2})/(\d{2,4})\b")

# Philatelic publisher + code patterns
STAMP_PUB_TOKEN = (
    r"(?:Stanley\s+Gibbons|S\.?G\.?|Gibbons|Scott|Sc\.?|Unitrade|Michel|Mi\.?|"
    r"Yvert(?:\s*(?:et|&)\s*Tellier)?|Y&T|YT)"
)
# Numismatic publisher + code patterns
COIN_PUB_TOKEN = (
    r"(?:KM#?|Krause|Spink|SCBC|Seaby|S\.|RIC|Crawford|Cr\.|Sear|Pick|P-|Friedberg|Fr\.|Yeoman|Y#?|Davenport|Dav\.)"
)
ANY_PUB_TOKEN = rf"(?:{STAMP_PUB_TOKEN}|{COIN_PUB_TOKEN})"
CODE_TOKEN_PATTERN = r"(?:[A-Za-z]{0,4}\d+[A-Za-z]{0,4}(?:\.\d+)?)"

STAMP_COMMA_LIST_RE = re.compile(
    rf"\b({STAMP_PUB_TOKEN})\s*\.?\s*#?\s*({CODE_TOKEN_PATTERN})\s*(?:,|&|\+)\s*(?:({STAMP_PUB_TOKEN})\s*\.?\s*#?\s*)?({CODE_TOKEN_PATTERN})\b",
    re.IGNORECASE,
)
FOUR_DIGIT_YEAR_RE = re.compile(r"^(?:18[4-9]\d|19\d\d|20[0-3]\d)$")
STAMP_RANGE_RE = re.compile(
    rf"\b({STAMP_PUB_TOKEN})\s*\.?\s*#?\s*([A-Za-z]{{0,4}})(\d+)([A-Za-z]{{0,3}})\s*(?:-|/|to)\s*(?:{STAMP_PUB_TOKEN}\s*\.?\s*#?\s*)?([A-Za-z]{{0,4}})(\d+)([A-Za-z]{{0,3}})\b",
    re.IGNORECASE,
)
STAMP_SINGLE_RE = re.compile(
    rf"\b({STAMP_PUB_TOKEN})\s*\.?\s*#?\s*([A-Za-z]{{0,4}}\d+[A-Za-z]{{0,4}})\b",
    re.IGNORECASE,
)
NUM_THEN_PUB_RANGE_RE = re.compile(
    rf"(?:\bn°|\bno\.?|#)\s*([A-Za-z]{{0,4}})(\d+)([A-Za-z]{{0,3}})\s*(?:-|/|to)\s*([A-Za-z]{{0,4}})(\d+)([A-Za-z]{{0,3}})\s*({STAMP_PUB_TOKEN})\b",
    re.IGNORECASE,
)
NUM_THEN_PUB_SINGLE_RE = re.compile(
    rf"(?:\bn°|\bno\.?|#)\s*([A-Za-z]{{0,4}}\d+[A-Za-z]{{0,4}})\s*({STAMP_PUB_TOKEN})\b",
    re.IGNORECASE,
)
COIN_SINGLE_RE = re.compile(
    rf"\b({COIN_PUB_TOKEN})\s*#?\s*([A-Za-z]{{0,3}}\d+[A-Za-z]{{0,4}}(?:\.\d+)?)\b",
    re.IGNORECASE,
)
HASH_RANGE_RE = re.compile(r"(?:^|[\s(])#([A-Za-z]{0,3})(\d+)([A-Za-z]{0,2})\s*[-/]\s*([A-Za-z]{0,3})(\d+)([A-Za-z]{0,2})\b")
HASH_SINGLE_RE = re.compile(r"(?:^|[\s(])#([A-Za-z]{0,3}\d+[A-Za-z]{0,3})\b")
STANDALONE_RANGE_RE = re.compile(r"^#?([A-Za-z]{0,4})(\d+)([A-Za-z]{0,3})\s*[-/]\s*#?([A-Za-z]{0,4})(\d+)([A-Za-z]{0,3})$")
STANDALONE_SINGLE_RE = re.compile(r"^#?[A-Za-z]{0,4}\d+[A-Za-z]{0,4}(?:\.\d+)?$")

CAT_VALUE_RE = re.compile(
    r"\b(?:SG|Scott|Sc|Mi|YT|KM)?\s*(?:Cat\.?|CV|Cote|Cat\s+Val(?:ue)?)\s*[:.]?\s*(?:£|\$|€|CHF)?\s*([\d,]+(?:\.\d{1,2})?)",
    re.IGNORECASE,
)

# Extra numismatic publisher aliases beyond ebay_catalog_common
NUMISMATIC_PUBLISHER_ALIASES: dict[str, str] = {
    "unitrade": "Sc",
    "scbc": "Spink",
    "seaby": "Spink",
    "s.": "Spink",
    "s": "Spink",
    "ric": "RIC",
    "crawford": "Crawford",
    "cr.": "Crawford",
    "cr": "Crawford",
    "sear": "Sear",
    "pick": "Pick",
    "p-": "Pick",
    "friedberg": "Fr",
    "fr.": "Fr",
    "fr": "Fr",
    "yeoman": "Y",
    "y": "Y",
    "y#": "Y",
    "davenport": "Dav",
    "dav.": "Dav",
    "dav": "Dav",
}

# Stamp non-comparable & fault rules (multilingual: EN / FR / DE)
STAMP_COLLECTION_RE = re.compile(
    r"\b(?:job\s*lot|mixture|kiloware|collection|coll\.?|accumulation|remainder|stockbook|stock\s*book|"
    r"album\s*pages?|on\s+leaves|assortment|mixed\s+lot|estate\s+lot|bulk\s+lot|group\s+lot|"
    r"lot\s+de\s+\d+|ensemble\s+de|vrac|sammlung|posten|nachlass)\b",
    re.IGNORECASE,
)
STAMP_PARTIAL_SET_RE = re.compile(
    r"\b(?:short\s+set|part\s+set|part\s+of\s+set|incomplete\s+set|missing\s+(?:the|one|two|high|top)|"
    r"série\s+incomplète|serie\s+incomplete|teilsatz)\b",
    re.IGNORECASE,
)
STAMP_MULTIPLE_RE = re.compile(
    r"\b(?:horiz(?:ontal)?\.?\s+pair|vert(?:ical)?\.?\s+pair|imperf\.?\s+pair|se-?tenant\s+pair|"
    r"\bpair\b|\bpaire\b|\bpaar\b|block\s+of\s+\d|blocks?\s+of|bloc\s+de\s+\d|plate\s+block|"
    r"corner\s+block|strip\s+of\s+\d|strips\s+of\s+\d|bande\s+de\s+\d|tete-?beche\s+pair|"
    r"complete\s+sheet|full\s+sheet|feuille\s+complète|booklet\s+pane|\bpane\b)\b",
    re.IGNORECASE,
)
SPECIMEN_RE = re.compile(r"\b(?:specimen|spécimen|muster)\b", re.IGNORECASE)
NON_GENUINE_RE = re.compile(
    r"\b(?:reprint|forgery|fake|facsimile|reproduction|counterfeit|electrotype|faux|fälschung|neudruck|cinderella)\b",
    re.IGNORECASE,
)

STAMP_FAULT_PATTERNS: list[tuple[str, re.Pattern[str]]] = [
    ("thin", re.compile(r"\b(?:thin(?:ned|ning)?|amincis?|amincissement|dünn(?:e\s+stelle)?)\b", re.IGNORECASE)),
    ("crease", re.compile(r"\b(?:creas(?:e|ed|ing)|pli(?:ure|é)?|bug|knitter|falte)\b", re.IGNORECASE)),
    ("tear", re.compile(r"\b(?:tear|torn|déchirure|dechirure|einriss|riss)\b", re.IGNORECASE)),
    ("short_perf", re.compile(r"\b(?:short\s+perf|pulled\s+perf|clipped\s+perf|dent\s+courte|zahnfehler|kurzer\s+zahn)\b", re.IGNORECASE)),
    ("toning", re.compile(r"\b(?:ton(?:ed|ing)|rust\s+spot|fox(?:ed|ing)|rousseur|rostfleck|stockfleck)\b", re.IGNORECASE)),
    ("stain", re.compile(r"\b(?:stain(?:ed|ing)?|tache|fleck)\b", re.IGNORECASE)),
    ("repaired", re.compile(r"\b(?:repaired|regummed|re-?gummed|reperforated|réparé|regommé|nachgummiert|repariert)\b", re.IGNORECASE)),
    ("heavy_cancel", re.compile(r"\b(?:heavy\s+(?:cancel|postmark|pmk)|smudged)\b", re.IGNORECASE)),
    ("spacefiller", re.compile(r"\b(?:space\s*filler|faulty|defective|damaged|défaut|mängel)\b", re.IGNORECASE)),
]

STAMP_STATE_RULES: list[tuple[re.Pattern[str], str, str]] = [
    (re.compile(r"\b(?:fdc|first\s+day\s+cover|premier\s+jour|ersttagsbrief)\b", re.IGNORECASE), "on_cover", "FDC"),
    (re.compile(r"\b(?:on\s+cover|on\s+piece|postal\s+history|sur\s+lettre|sur\s+pli|auf\s+brief|\bcover\b)\b", re.IGNORECASE), "on_cover", "On Cover"),
    (re.compile(r"\b(?:cto|cancelled\s+to\s+order|canceled\s+to\s+order|gefälligkeitsstempel)\b", re.IGNORECASE), "cto", "CTO"),
    (re.compile(r"\b(?:mnh|m\.n\.h\.|nh\b|mint\s+never\s+hinged|never\s+hinged|neuf\s+sans\s+charni[èe]re|sans\s+charni[èe]re|postfrisch)\b", re.IGNORECASE), "mint_unhinged", "MNH"),
    (re.compile(r"\b(?:u/?m/?m|u/?mint|u/?m|u\.m\.|unmounted\s+mint|unmounted)\b", re.IGNORECASE), "mint_unhinged", "U/M"),
    (re.compile(r"(?<!\*)\*\*(?!\*)"), "mint_unhinged", "MNH"),
    (re.compile(r"\b(?:mng|ng\b|mint\s+no\s+gum|unused\s+no\s+gum|no\s+gum|without\s+gum|sans\s+gomme|ohne\s+gummi)\b", re.IGNORECASE), "mint_no_gum", "No Gum"),
    (re.compile(r"\b(?:vlmm|vlm|lmm|l\.m\.m\.|lh\b|vlh\b|very\s+lightly\s+hinged|lightly\s+hinged|lightly\s+mounted|tr[èe]s\s+l[ée]g[èe]re\s+charni[èe]re)\b", re.IGNORECASE), "mint_hinged", "LH"),
    (re.compile(r"\b(?:m/?m|m\.m\.|mounted\s+mint|m/?h|m\.h\.|mint\s+hinged|hinged\s+mint|hinged|mounted|avec\s+charni[èe]re|neuf\s+charni[èe]re|mit\s+falz|falz|ungebraucht)\b", re.IGNORECASE), "mint_hinged", "MH"),
    (re.compile(r"(?:^|\s|neufs?)\*(?:\s|$|,|\.)", re.IGNORECASE), "mint_hinged", "MH"),
    (re.compile(r"\b(?:vfu|v\.f\.u\.|very\s+fine\s+used|superb\s+used|xf\s+used)\b", re.IGNORECASE), "used", "VFU"),
    (re.compile(r"\b(?:f/?u|f\.u\.|fine\s+used)\b", re.IGNORECASE), "used", "FU"),
    (re.compile(r"\b(?:cds|c\.d\.s\.|postally\s+used|used|cancelled|canceled|oblit[ée]r[ée]s?|usag[ée]s?|gestempelt)\b", re.IGNORECASE), "used", "Used"),
]
GENERIC_MINT_RE = re.compile(r"\b(?:mint|neuf|unused)\b", re.IGNORECASE)

# Numismatic non-comparable, grade, and fault rules (EN / DE / FR)
COIN_COLLECTION_RE = re.compile(
    r"\b(?:group\s+lot|mixed\s+lot|bulk\s+lot|lot\s+of\s+\d+|collection|accumulation|hoard\s+lot|"
    r"sammlung|posten|nachlass|lot\s+de\s+\d+|ensemble\s+de\s+\d+)\b",
    re.IGNORECASE,
)

COIN_FAULT_PATTERNS: list[tuple[str, re.Pattern[str]]] = [
    ("cleaned", re.compile(r"\b(?:cleaned|harshly\s+cleaned|polished|gereinigt|berieben|nettoy[ée]e?)\b", re.IGNORECASE)),
    ("holed", re.compile(r"\b(?:holed|pierced|plugged|gelocht|gestopft|trou[ée]e?)\b", re.IGNORECASE)),
    ("mounted", re.compile(r"\b(?:mounted|ex-?jewel(?:ry|lery)|henkelspur|fassungsspur|mont[ée]e?)\b", re.IGNORECASE)),
    ("scratched", re.compile(r"\b(?:scratched|scratch(?:es)?|graffiti|kratzer|rayures?)\b", re.IGNORECASE)),
    ("rim_knock", re.compile(r"\b(?:rim\s+knock|edge\s+knock|rim\s+bruise|edge\s+bruise|randfehler|randkerbe|coup\s+sur\s+la\s+tranche)\b", re.IGNORECASE)),
    ("bent", re.compile(r"\b(?:bent|warped|verbogen|pli[ée]e?)\b", re.IGNORECASE)),
    ("corrosion", re.compile(r"\b(?:corrosion|corroded|verdigris|environmental\s+damage|korrosion|grünspan)\b", re.IGNORECASE)),
    ("repaired", re.compile(r"\b(?:repaired|tooled|smoothed|re-?engraved|repariert|geglättet|bearbeitet)\b", re.IGNORECASE)),
    ("details_grade", re.compile(r"\b(?:ngc|pcgs)\s+details\b|\bdetails\s+grade\b", re.IGNORECASE)),
]

COIN_STATE_RULES: list[tuple[re.Pattern[str], str, str]] = [
    (re.compile(r"\b(?:proof|pf\s*\d{2}|pr\s*\d{2}|polierte\s+platte|\bpp\b|belle\s+[ée]preuve)\b", re.IGNORECASE), "proof", "Proof"),
    (re.compile(r"\b(?:brilliant\s+uncirculated|\bbu\b|\bunc\b|uncirculated|mint\s+state|ms\s*\d{2}|\bfdc\b|fleur\s+de\s+coin|stempelglanz|\bstgl\b|prägefrisch)\b", re.IGNORECASE), "unc", "UNC"),
    (re.compile(r"\b(?:extremely\s+fine|\bgef\b|\bef\+?\b|\bxf\+?\b|\bau\b|au\s*\d{2}|about\s+uncirculated|vorzüglich|\bvz\b|superbe|\bsup\b|\bspl\b)\b", re.IGNORECASE), "ef", "EF"),
    (re.compile(r"\b(?:very\s+fine|\bgvf\b|\bvf\+?\b|sehr\s+schön|\bss\b|\bttb\b)\b", re.IGNORECASE), "vf", "VF"),
    (re.compile(r"\b(?:good\s+fine|\bgf\b|\bfine\b|schön|\btb\b)\b", re.IGNORECASE), "fine", "Fine"),
    (re.compile(r"\b(?:very\s+good|\bvg\b|\bgood\b|\bfair\b|sehr\s+gut\s+erhalten|\bsge\b)\b", re.IGNORECASE), "vg", "VG"),
]


@dataclass
class RawLotRecord:
    title: str
    price_text: str
    lot_number: str = ""
    date_text: str = ""
    source_url: str = ""
    currency_hint: str = ""
    country_hint: str = ""
    catalog_system_hint: str = ""
    catalog_code_hint: str = ""
    condition_hint: str = ""
    notes: str = ""


def canonicalize_any_publisher(token: str) -> str:
    norm = clean_whitespace(token).lower().rstrip("#")
    if norm in NUMISMATIC_PUBLISHER_ALIASES:
        return NUMISMATIC_PUBLISHER_ALIASES[norm]
    if norm.rstrip(".") in NUMISMATIC_PUBLISHER_ALIASES:
        return NUMISMATIC_PUBLISHER_ALIASES[norm.rstrip(".")]
    return canonicalize_publisher(token)


def parse_number(raw_num: str) -> float | None:
    """Parses `1,250.50`, `1.250,50`, `12,50`, `1'250.00` (Swiss), or `450` cleanly."""
    s = raw_num.strip().replace("'", "").replace("\u2019", "").replace(" ", "")
    if not s:
        return None
    if "," in s and "." in s:
        if s.rfind(",") > s.rfind("."):
            s = s.replace(".", "").replace(",", ".")
        else:
            s = s.replace(",", "")
    elif "," in s:
        parts = s.split(",")
        if len(parts) == 2 and len(parts[1]) in (1, 2):
            s = s.replace(",", ".")
        else:
            s = s.replace(",", "")
    elif "." in s:
        parts = s.split(".")
        # European thousands dot e.g. 1.250 or 12.500 (3 digits after dot, no comma)
        if len(parts) >= 2 and all(len(p) == 3 for p in parts[1:]):
            s = s.replace(".", "")
    try:
        return float(s)
    except ValueError:
        return None


def map_currency_symbol(sym_raw: str, default_currency: str) -> str:
    sym = re.sub(r"\s+", "", sym_raw).upper()
    if sym in ("£", "GBP"):
        return "GBP"
    if sym in ("$", "US$", "USD"):
        return "USD"
    if sym in ("€", "EUR"):
        return "EUR"
    if sym == "CHF":
        return "CHF"
    if sym in ("CA$", "CAD"):
        return "CAD"
    if sym in ("AU$", "AUD"):
        return "AUD"
    if sym in ("NZ$", "NZD"):
        return "NZD"
    return default_currency


def parse_price_and_currency(raw: str, default_currency: str = "USD") -> tuple[float | None, str, bool]:
    """Returns `(amount, currency_code, is_unsold)`."""
    text = clean_whitespace(raw)
    if not text:
        return None, default_currency, False
    if UNSOLD_RE.search(text):
        return None, default_currency, True

    m_pre = PREFIX_PRICE_RE.search(text)
    if m_pre:
        val = parse_number(m_pre.group(2))
        if val is not None and val > 0:
            return round(val, 2), map_currency_symbol(m_pre.group(1), default_currency), False

    m_suf = SUFFIX_PRICE_RE.search(text)
    if m_suf:
        val = parse_number(m_suf.group(1))
        if val is not None and val > 0:
            return round(val, 2), map_currency_symbol(m_suf.group(2), default_currency), False

    m_plain = re.search(r"([\d.,'\u2019]+)", text)
    if m_plain:
        val = parse_number(m_plain.group(1))
        if val is not None and val > 0:
            return round(val, 2), default_currency, False

    return None, default_currency, False


def parse_sale_date(raw: str) -> str | None:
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

    m_slash = SLASH_DATE_RE.search(text)
    if m_slash:
        p1, p2, year = int(m_slash.group(1)), int(m_slash.group(2)), int(m_slash.group(3))
        if year < 100:
            year += 2000
        if p1 > 12 and 1 <= p2 <= 12:
            day, month = p1, p2
        elif p2 > 12 and 1 <= p1 <= 12:
            month, day = p1, p2
        else:
            day, month = p1, p2
        if 1 <= month <= 12 and 1 <= day <= 31:
            return f"{year:04d}-{month:02d}-{day:02d}"
    return None


def expand_abbreviated_end(start_str: str, end_str: str) -> str:
    if len(end_str) >= len(start_str):
        return end_str
    prefix_len = len(start_str) - len(end_str)
    candidate = start_str[:prefix_len] + end_str
    if int(candidate) >= int(start_str):
        return candidate
    next_prefix = int(start_str[:prefix_len]) + 1
    return f"{next_prefix}{end_str}"


def is_stamp_multi_comma_list(title: str) -> bool:
    for m in STAMP_COMMA_LIST_RE.finditer(title):
        pub1, code1, pub2, code2 = m.groups()
        if pub2:
            if canonicalize_any_publisher(pub1).lower() == canonicalize_any_publisher(pub2).lower():
                return True
            continue
        if FOUR_DIGIT_YEAR_RE.match(code2):
            num1_m = re.search(r"\d+", code1)
            if not num1_m or abs(int(code2) - int(num1_m.group(0))) > 200:
                continue
        return True
    return False


def extract_stamp_catalog_ref(
    title: str,
    default_catalog_system: str,
    explicit_system: str = "",
    explicit_code: str = "",
    allow_hash_codes: bool = True,
) -> tuple[str, str, str | None, str | None, bool, bool]:
    """Returns `(catalog_system, catalog_code, range_start, range_end, is_range, is_multi_comma)`."""
    if explicit_code:
        code_clean = clean_whitespace(explicit_code).lstrip("#")
        sys_clean = canonicalize_any_publisher(explicit_system) if explicit_system else default_catalog_system
        m_sr = STANDALONE_RANGE_RE.match(code_clean)
        if m_sr:
            p1, n1, s1, p2, n2, s2 = m_sr.groups()
            end_num = expand_abbreviated_end(n1, n2)
            r_start = f"{p1}{n1}{s1}"
            r_end = f"{p2 or p1}{end_num}{s2}"
            return sys_clean, f"{r_start}-{r_end}", r_start, r_end, True, False
        if STANDALONE_SINGLE_RE.match(code_clean):
            return sys_clean, code_clean, None, None, False, False

    if is_stamp_multi_comma_list(title):
        return default_catalog_system, "", None, None, False, True

    m_range = STAMP_RANGE_RE.search(title)
    if m_range:
        pub_raw, p1, n1, s1, p2, n2, s2 = m_range.groups()
        if s2.lower() in ("mnh", "um", "mm", "mh", "lh", "vfu", "fu"):
            s2 = ""
        end_num = expand_abbreviated_end(n1, n2)
        r_start = f"{p1}{n1}{s1}"
        r_end = f"{p2 or p1}{end_num}{s2}"
        return canonicalize_any_publisher(pub_raw), f"{r_start}-{r_end}", r_start, r_end, True, False

    m_single = STAMP_SINGLE_RE.search(title)
    if m_single:
        return canonicalize_any_publisher(m_single.group(1)), m_single.group(2), None, None, False, False

    m_np_range = NUM_THEN_PUB_RANGE_RE.search(title)
    if m_np_range:
        p1, n1, s1, p2, n2, s2, pub_raw = m_np_range.groups()
        end_num = expand_abbreviated_end(n1, n2)
        r_start = f"{p1}{n1}{s1}"
        r_end = f"{p2 or p1}{end_num}{s2}"
        return canonicalize_any_publisher(pub_raw), f"{r_start}-{r_end}", r_start, r_end, True, False

    m_np_single = NUM_THEN_PUB_SINGLE_RE.search(title)
    if m_np_single:
        return canonicalize_any_publisher(m_np_single.group(2)), m_np_single.group(1), None, None, False, False

    if allow_hash_codes:
        m_hr = HASH_RANGE_RE.search(title)
        if m_hr:
            p1, n1, s1, p2, n2, s2 = m_hr.groups()
            end_num = expand_abbreviated_end(n1, n2)
            r_start = f"{p1}{n1}{s1}"
            r_end = f"{p2 or p1}{end_num}{s2}"
            return default_catalog_system, f"{r_start}-{r_end}", r_start, r_end, True, False

        m_hs = HASH_SINGLE_RE.search(title)
        if m_hs:
            return default_catalog_system, m_hs.group(1), None, None, False, False

    return default_catalog_system, "", None, None, False, False


def extract_coin_catalog_ref(
    title: str,
    default_catalog_system: str,
    explicit_system: str = "",
    explicit_code: str = "",
) -> tuple[str, str]:
    """Extracts `(catalog_system, catalog_code)` for coins & banknotes."""
    if explicit_code:
        code_clean = clean_whitespace(explicit_code).lstrip("#")
        sys_clean = canonicalize_any_publisher(explicit_system) if explicit_system else default_catalog_system
        if code_clean:
            return sys_clean, code_clean

    m_coin = COIN_SINGLE_RE.search(title)
    if m_coin:
        return canonicalize_any_publisher(m_coin.group(1)), m_coin.group(2)

    return default_catalog_system, ""


def detect_country(text: str, default_country: str = "") -> str:
    for pattern, canonical in COUNTRY_PATTERNS:
        if pattern.search(text):
            return canonical
    return default_country


def detect_stamp_state(title: str, condition_hint: str = "") -> tuple[str, str | None]:
    combined = f"{title} {condition_hint}".strip()
    for pattern, state, label in STAMP_STATE_RULES:
        if pattern.search(combined):
            return state, label
    if GENERIC_MINT_RE.search(combined):
        return "mint_hinged", "Mint"
    return "used", None


def detect_coin_state(title: str, condition_hint: str = "") -> tuple[str, str | None]:
    combined = f"{title} {condition_hint}".strip()
    for pattern, state, label in COIN_STATE_RULES:
        if pattern.search(combined):
            return state, label
    return "vf", None


def detect_stamp_faults(text: str) -> list[str]:
    return [tag for tag, pat in STAMP_FAULT_PATTERNS if pat.search(text)]


def detect_coin_faults(text: str) -> list[str]:
    return [tag for tag, pat in COIN_FAULT_PATTERNS if pat.search(text)]


def classify_stamp_scope(title: str, is_range: bool, is_multi_comma: bool) -> str:
    if NON_GENUINE_RE.search(title):
        return "other"
    if SPECIMEN_RE.search(title):
        return "specimen"
    if STAMP_COLLECTION_RE.search(title):
        return "collection"
    if STAMP_PARTIAL_SET_RE.search(title):
        return "partial_set"
    if STAMP_MULTIPLE_RE.search(title):
        return "multiple"
    if is_multi_comma:
        return "other"
    if is_range:
        return "set"
    return "single"


def classify_coin_scope(title: str) -> str:
    if NON_GENUINE_RE.search(title):
        return "other"
    if COIN_COLLECTION_RE.search(title):
        return "collection"
    return "single"


def collect_input_files(input_path: str) -> list[str]:
    if os.path.isdir(input_path):
        found = [
            os.path.join(input_path, name)
            for name in sorted(os.listdir(input_path))
            if os.path.splitext(name)[1].lower() in SUPPORTED_EXTENSIONS
        ]
        return [p for p in found if os.path.isfile(p)]
    if os.path.isfile(input_path):
        return [input_path]
    return []


def parse_non_negative_float(value: Any, default: float = 0.0) -> float:
    try:
        return max(0.0, float(str(value).strip()))
    except (TypeError, ValueError):
        return default


def run_standard_omc_ipc(
    build_fn: Callable[[dict[str, Any]], tuple[dict[str, Any], dict[str, Any], list[str]]],
) -> int:
    """Shared stdin->stdout JSON IPC runner for Omnix OMC converter plugins."""
    raw = sys.stdin.read().strip()
    if not raw:
        print(json.dumps({"status": "error", "message": "Empty JSON request on stdin."}))
        return 1
    try:
        req = json.loads(raw)
    except json.JSONDecodeError as exc:
        print(json.dumps({"status": "error", "message": f"Invalid JSON request: {exc}"}))
        return 1
    if not isinstance(req, dict):
        print(json.dumps({"status": "error", "message": "Expected a JSON object on stdin."}))
        return 1

    input_path = str(req.get("input_path") or "").strip()
    if not input_path:
        print(json.dumps({"status": "error", "message": "Missing required field: input_path"}))
        return 1

    output_path = str(req.get("output_path") or "").strip()
    if not output_path:
        base = os.path.splitext(input_path)[0] if os.path.isfile(input_path) else input_path.rstrip("/\\")
        output_path = f"{base}.omc.json"

    try:
        doc, summary, warnings = build_fn(req)
        parent = os.path.dirname(os.path.abspath(output_path))
        if parent:
            os.makedirs(parent, exist_ok=True)
        with open(output_path, "w", encoding="utf-8") as fh:
            json.dump(doc, fh, indent=2, ensure_ascii=False)
    except Exception as exc:  # noqa: BLE001
        print(json.dumps({"status": "error", "message": str(exc)}))
        return 1

    resp: dict[str, Any] = {
        "status": "ok",
        "message": (
            f"Extracted {summary['emitted_comps']} comparable sale(s) "
            f"({summary.get('single_item_lots', 0)} single, {summary.get('set_lots', 0)} set) "
            f"from {summary['source_name']}."
        ),
        "output_path": output_path,
        "summary": summary,
        "warnings": warnings,
    }
    if not bool(req.get("omit_inline_json", False)):
        resp["omc_json"] = json.dumps(doc, ensure_ascii=False)
    print(json.dumps(resp, ensure_ascii=False))
    return 0


def build_omc_envelope(
    generator_name: str,
    source_name: str,
    source_type: str,
    event_date: str,
    primary_currency: str,
    buyers_premium_pct: float,
    default_catalog_system: str,
    summary: dict[str, Any],
    comps: list[dict[str, Any]],
) -> dict[str, Any]:
    return {
        "format": OMC_FORMAT_VERSION,
        "generator": generator_name,
        "generated_at": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "source_name": source_name,
        "source_type": source_type,
        "event_date": event_date,
        "currency": primary_currency,
        "buyers_premium_pct": round(buyers_premium_pct, 2),
        "default_catalog_system": default_catalog_system,
        "summary": summary,
        "comps": comps,
    }
