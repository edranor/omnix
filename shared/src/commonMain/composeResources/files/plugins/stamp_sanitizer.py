#!/usr/bin/env python3
"""
Omnix Philatelic Data Sanitization Engine
=========================================
Standalone, reusable engine for cleaning, normalizing, and standardizing stamp data.

Responsibilities:
  1. Text / HTML / BBCode hygiene across core fields and philatelic details.
  2. Perforation, color/theme list, and pre-decimal / unicode fraction face-value normalization.
  3. Routing messy stamp titles into core `subject` and `additionalText` while clearing
     redundant `title` overrides so `derivedTitle` (<year> <face_value_inscription>) works cleanly.
"""

import html
import re
from typing import Any, Dict, List, Optional, Tuple


class StampSanitizer:
    """Core normalization rules for philatelic titles, subjects, face values, and metadata."""

    KNOWN_EMISSIONS: Dict[str, str] = {
        "postage due": "Postage Due",
        "to pay": "Postage Due",
        "definitive": "Definitive",
        "commemorative": "Commemorative",
        "air mail": "Air Mail",
        "airmail": "Air Mail",
        "official": "Official",
        "semi-postal": "Semi-Postal",
        "parcel post": "Parcel Post",
        "newspaper": "Newspaper",
        "express": "Express",
        "special delivery": "Special Delivery",
        "registration": "Registration",
        "war tax": "War Tax",
        "revenue": "Revenue",
    }

    PRESERVED_ICONIC_TITLES = frozenset({
        "penny black",
        "two pence blue",
        "twopence blue",
        "penny red",
        "inverted jenny",
        "mauritius post office",
        "british guiana 1c magenta",
        "treskilling yellow",
        "basel dove",
        "bull's eye",
        "penny mauve",
    })

    # Precompiled regex patterns
    _HTML_BR_RE = re.compile(r"<br\s*/?>", re.IGNORECASE)
    _HTML_TAG_RE = re.compile(r"<[^>]*>")
    _BBCODE_RE = re.compile(
        r"\[/?(?:b|i|u|url|img|color|size|font|quote|code|list|\*)(?:=[^\]]+)?\]",
        re.IGNORECASE,
    )
    _MULTI_SPACE_RE = re.compile(r"\s{2,}")
    _PAREN_OPEN_SPACE_RE = re.compile(r"\(\s+")
    _PAREN_CLOSE_SPACE_RE = re.compile(r"\s+\)")
    _SPLIT_ADD_RE = re.compile(r"\s*[;|]\s*")
    _SERIES_ERA_RE = re.compile(r"\b(?:pre-?decimal|decimal)\s+", re.IGNORECASE)

    # Face value patterns (require currency symbol, unit, or fraction so years like "- 1966" are preserved)
    _FV_CORE_PAT = (
        r"(?:(?:£|\$|€)\s*\d+(?:[.,]\d+|\s+\d+/\d+|/\d+|[½¼¾⅓⅔])?"
        r"|\d+\s+\d+\s*/\s*\d+\s*(?:d|p|c|ct|cts|s|f|fr|pf|kr)?"
        r"|\d+\s*/\s*\d+(?:\s*(?:d|p|s))?"
        r"|[½¼¾⅓⅔]\s*(?:d|p|c|s)?"
        r"|\d+(?:[.,]\d+|[½¼¾⅓⅔])?\s*(?:d|p|c|ct|cts|s|f|fr|pf|kr|st|nd))"
    )
    _FV_TRAILING_RE = re.compile(r"\s*[-–—,:]\s*" + _FV_CORE_PAT + r"\s*$", re.IGNORECASE)
    _FV_LEADING_DASH_RE = re.compile(r"^" + _FV_CORE_PAT + r"\s*[-–—,:]\s+", re.IGNORECASE)
    _FV_LEADING_SPACE_RE = re.compile(r"^" + _FV_CORE_PAT + r"\s+", re.IGNORECASE)
    _FV_PURE_RE = re.compile(r"^" + _FV_CORE_PAT + r"$", re.IGNORECASE)
    _ERA_PREFIX_RE = re.compile(r"^(?:pre-?decimal|decimal)\s+", re.IGNORECASE)
    _MONARCH_PREFIX_RE = re.compile(
        r"^(?:(?:king\s+)?(?:george\s+(?:vi|v|iv|iii|ii|i)|edward\s+(?:viii|vii|vi)|william\s+iv|charles\s+iii)|"
        r"(?:queen\s+)?(?:elizabeth\s+ii|victoria))\s*[-–—:]\s+",
        re.IGNORECASE,
    )
    _FV_APOSTROPHE_RE = re.compile(r"^£?(\d+)['’‘´](\d+(?:[½¼¾]|\.\d+|/\d+)?)[sSdD]?$")
    _FV_SLASH_S_RE = re.compile(r"^£?(\d+)/(\d+(?:[½¼¾]|\.\d+|/\d+)?)[sS]$")
    _FV_SHILLING_PENCE_RE = re.compile(r"^£?(\d+)/(\d+(?:[½¼¾]|\.\d+)?)[sSdD]?$")
    _STANDALONE_UNICODE_FRACTION_RE = re.compile(r"^(£?)([½¼¾⅓⅔⅕⅖⅗⅘⅙⅚⅛⅜⅝⅞])([sSdD]?)$")
    _UNICODE_FRACTION_TO_SLASH: Dict[str, str] = {
        "½": "1/2",
        "¼": "1/4",
        "¾": "3/4",
        "⅓": "1/3",
        "⅔": "2/3",
        "⅕": "1/5",
        "⅖": "2/5",
        "⅗": "3/5",
        "⅘": "4/5",
        "⅙": "1/6",
        "⅚": "5/6",
        "⅛": "1/8",
        "⅜": "3/8",
        "⅝": "5/8",
        "⅞": "7/8",
    }
    _FRACTION_DECIMAL: Dict[str, float] = {"½": 0.5, "¼": 0.25, "¾": 0.75}
    _FV_FRACTION_SUBS: Tuple[Tuple[re.Pattern, str], ...] = (
        (re.compile(r"(\d+)\s+1/2(?=\s*(?:d|p|c|s|f|fr|pf|kr|\b))", re.IGNORECASE), r"\1½"),
        (re.compile(r"(\d+)\s+1/4(?=\s*(?:d|p|c|s|f|fr|pf|kr|\b))", re.IGNORECASE), r"\1¼"),
        (re.compile(r"(\d+)\s+3/4(?=\s*(?:d|p|c|s|f|fr|pf|kr|\b))", re.IGNORECASE), r"\1¾"),
        (re.compile(r"(?<!\d/)1/2(?=\s*(?:d|p|c|s|f|fr|pf|kr|\b))", re.IGNORECASE), "½"),
        (re.compile(r"(?<!\d/)1/4(?=\s*(?:d|p|c|s|f|fr|pf|kr|\b))", re.IGNORECASE), "¼"),
        (re.compile(r"(?<!\d/)3/4(?=\s*(?:d|p|c|s|f|fr|pf|kr|\b))", re.IGNORECASE), "¾"),
    )

    # Leaked philatelic condition grades & catalog numbers in free-text titles
    _LEAKED_GRADE_RE = re.compile(
        r"(?:^|[\s,/|])(?:MNH|UMM|MLH|MVLH|MH|VFU|FU|CTO|OG|NG|Mint\s+NH|Fine\s+Used|Very\s+Fine\s+Used|Used)(?=$|[\s,/|])",
        re.IGNORECASE,
    )
    _LEAKED_CATALOG_RE = re.compile(
        r"(?:^|[\s,/|])(?:SG|Sc|Scott|Mi|Michel|Yt|Yvert)\.?#?\s*[A-Za-z]{0,3}\d+[A-Za-z0-9./-]*(?=$|[\s,/|])",
        re.IGNORECASE,
    )

    # Technical/variety keywords shared by parenthetical and dash-suffix extractors (word-bounded to avoid false positives like Blue Gum / Woodblock / Perfect / Soldier)
    _VARIETY_KEYWORDS_PAT = (
        r"\b(?:watermark(?:ed)?|wmk\.?|phosphor(?:ized)?|graphite|perf(?:oration)?\.?(?=\s*\d|\b)|imperf(?:orate|\.)?|"
        r"overprint(?:ed)?|ovpt\.?|surcharg(?:e|ed)|booklet\s+pane|coil\s+(?:strip|join|leader|stamp)|"
        r"mini(?:ature)?\s*sheet|se-tenant|gutter\s+(?:pair|block)|plate\s*\d+|die\s+[ivx\d]+|"
        r"type\s+[ivx\d]+|sideways\s+watermark|inverted\s+(?:watermark|overprint|center|frame)|"
        r"upright\s+watermark|chalky\s+paper|ordinary\s+paper|glazed\s+paper|"
        r"(?:original|mint|no|arabic|pva|dextrin|tropical)\s+gum|fluorescent\s+paper|"
        r"tête-bêche|tete-beche|(?:horizontal|vertical|gutter|se-tenant|coil|imperforate)\s+pair|"
        r"block\s+of\s+\d+|strip\s+of\s+\d+|fdc|bisect(?:ed)?|half\s+on\s+cover|on\s+cover|on\s+piece)\b"
    )
    _VARIETY_PAREN_RE = re.compile(r"\(\s*([^()]*" + _VARIETY_KEYWORDS_PAT + r"[^()]*)\s*\)", re.IGNORECASE)
    _VARIETY_TRAILING_DASH_RE = re.compile(
        r"(?:\s+[-–—]\s+|\s*[–—]\s*)([^-–—]*" + _VARIETY_KEYWORDS_PAT + r"[^-–—]*)\s*$",
        re.IGNORECASE,
    )

    # Technical / overprint / surcharge phrases that describe production/variety rather than pictorial subject
    _TECHNICAL_SUBJECT_RE = re.compile(
        r"^(?:overprint(?:ed)?|ovpt\.?|surcharg(?:e|ed)|provisional|specimen|perfin|precancel(?:led|ed)?|"
        r"watermark(?:ed)?|wmk\.?|perforat(?:ion|ed)|imperforate|booklet\s+pane|mini(?:ature)?\s*sheet|"
        r"se-tenant|gutter\s+pair|tête-bêche|tete-beche|bisect(?:ed)?|half\s+on\s+cover|diagonal\s+half\s+on\s+cover|"
        r"inverted\s+(?:overprint|watermark)|double\s+overprint|sideways\s+watermark|"
        r"black\s+overprint|red\s+overprint|blue\s+overprint)\b",
        re.IGNORECASE,
    )

    # Perforation normalization patterns
    _PERF_FRACTIONS: Tuple[Tuple[re.Pattern, str], ...] = (
        (re.compile(r"(\d+)\s+1/2\b"), r"\1½"),
        (re.compile(r"(\d+)\s+1/4\b"), r"\1¼"),
        (re.compile(r"(\d+)\s+3/4\b"), r"\1¾"),
        (re.compile(r"(\d+)\s+1/3\b"), r"\1⅓"),
        (re.compile(r"(\d+)\s+2/3\b"), r"\1⅔"),
    )
    _PERF_X_RE = re.compile(r"(\d+(?:[.,]\d+|[½¼¾⅓⅔])?)\s*[xX]\s*(\d+(?:[.,]\d+|[½¼¾⅓⅔])?)")
    _PERF_PREFIXES: Tuple[Tuple[re.Pattern, str], ...] = (
        (re.compile(r"^imperforate\b", re.IGNORECASE), "Imperforate"),
        (re.compile(r"^imperf(?:\.|\b)", re.IGNORECASE), "Imperforate"),
        (re.compile(r"^comb\b", re.IGNORECASE), "Comb"),
        (re.compile(r"^line\b", re.IGNORECASE), "Line"),
        (re.compile(r"^harrow\b", re.IGNORECASE), "Harrow"),
        (re.compile(r"^roulette\b", re.IGNORECASE), "Roulette"),
        (re.compile(r"^serpentine\b", re.IGNORECASE), "Serpentine"),
        (re.compile(r"^die\s*cut\b", re.IGNORECASE), "Die Cut"),
        (re.compile(r"^syncopated\b", re.IGNORECASE), "Syncopated"),
        (re.compile(r"^pin\b", re.IGNORECASE), "Pin"),
    )

    @classmethod
    def clean_text_hygiene(cls, text: Optional[str]) -> str:
        """Decodes HTML entities, strips HTML/BBCode tags, normalizes quotes and whitespace."""
        if not text:
            return ""
        s = html.unescape(str(text))
        s = cls._HTML_BR_RE.sub(" ", s)
        s = cls._HTML_TAG_RE.sub("", s)
        s = cls._BBCODE_RE.sub("", s)
        s = s.replace("\u00a0", " ")
        s = s.replace("’", "'").replace("‘", "'").replace("“", '"').replace("”", '"')
        s = cls._PAREN_OPEN_SPACE_RE.sub("(", s)
        s = cls._PAREN_CLOSE_SPACE_RE.sub(")", s)
        s = s.strip().lstrip("%")
        s = cls._MULTI_SPACE_RE.sub(" ", s).strip()
        return s

    @classmethod
    def normalize_perforation(cls, raw_perf: Optional[str]) -> str:
        """Normalizes philatelic perforation strings (e.g., 'comb<i> 15 x 14</i>' -> 'Comb 15 × 14')."""
        perf = cls.clean_text_hygiene(raw_perf)
        if not perf:
            return ""
        for pat, repl in cls._PERF_FRACTIONS:
            perf = pat.sub(repl, perf)
        perf = cls._PERF_X_RE.sub(r"\1 × \2", perf)
        for pat, repl in cls._PERF_PREFIXES:
            perf = pat.sub(repl, perf)
        return cls._MULTI_SPACE_RE.sub(" ", perf).strip()

    @classmethod
    def normalize_comma_list(cls, raw_list: Optional[str]) -> str:
        """Trims and case-insensitively deduplicates comma-separated lists (Colors, Themes, Tags)."""
        cleaned = cls.clean_text_hygiene(raw_list)
        if not cleaned:
            return ""
        seen = set()
        out: List[str] = []
        for token in cleaned.split(","):
            t = token.strip()
            if not t:
                continue
            key = t.lower()
            if key not in seen:
                seen.add(key)
                out.append(t)
        return ", ".join(out)

    @classmethod
    def is_shilling_denomination(
        cls,
        denomination_symbol: Optional[str] = None,
        denomination_name: Optional[str] = None,
        denomination_display_name: Optional[str] = None,
    ) -> bool:
        """Returns True if the denomination represents British/Commonwealth shillings."""
        if denomination_symbol and str(denomination_symbol).strip().lower() == "s":
            return True
        for val in (denomination_name, denomination_display_name):
            if val and "shilling" in str(val).strip().lower():
                return True
        return False

    @classmethod
    def parse_shilling_pence_to_pence(cls, face_value: Optional[str]) -> Optional[float]:
        """Parses shilling/pence notation (e.g. '1/6', '2/6½') into numeric pence (e.g. 18.0, 30.5)."""
        if not face_value:
            return None
        m = cls._FV_SHILLING_PENCE_RE.match(str(face_value).strip())
        if not m:
            return None
        shillings = float(m.group(1))
        pence_str = m.group(2)
        if pence_str[-1] in cls._FRACTION_DECIMAL:
            whole = float(pence_str[:-1]) if pence_str[:-1] else 0.0
            pence = whole + cls._FRACTION_DECIMAL[pence_str[-1]]
        else:
            pence = float(pence_str)
        return (shillings * 12.0) + pence

    @classmethod
    def normalize_face_value(
        cls,
        raw_fv: Optional[str],
        denomination_symbol: Optional[str] = None,
        denomination_name: Optional[str] = None,
        denomination_display_name: Optional[str] = None,
    ) -> Optional[str]:
        """Normalizes stamp face values (2'6 -> 2/6, 1/2d -> ½d, 2 1/2d -> 2½d) while preserving NVI/surcharges.

        When the denomination is shillings, repairs mis-converted Unicode vulgar fractions
        (e.g. '⅙' or '⅙s' -> '1/6', '⅓' -> '1/3') and preserves slash notation like '1/4', '3/4', '1/6'.
        """
        if raw_fv is None:
            return None
        fv = cls.clean_text_hygiene(str(raw_fv))
        if not fv:
            return None

        is_shilling = cls.is_shilling_denomination(
            denomination_symbol=denomination_symbol,
            denomination_name=denomination_name,
            denomination_display_name=denomination_display_name,
        )
        if is_shilling:
            m_uni = cls._STANDALONE_UNICODE_FRACTION_RE.match(fv)
            if m_uni:
                slash = cls._UNICODE_FRACTION_TO_SLASH[m_uni.group(2)]
                fv = f"{m_uni.group(1)}{slash}{m_uni.group(3)}"

        m_apos = cls._FV_APOSTROPHE_RE.match(fv)
        if m_apos:
            fv = f"{m_apos.group(1)}/{m_apos.group(2)}"
        else:
            m_slash_s = cls._FV_SLASH_S_RE.match(fv)
            if m_slash_s:
                fv = f"{m_slash_s.group(1)}/{m_slash_s.group(2)}"

        if is_shilling and cls._FV_SHILLING_PENCE_RE.match(fv):
            m_sp = cls._FV_SHILLING_PENCE_RE.match(fv)
            return f"{m_sp.group(1)}/{m_sp.group(2)}"

        # Convert whole+fraction and standalone 1/2, 1/4, 3/4 to unicode fractions
        # (careful NOT to touch shilling/pence like 2/6, 1/3)
        for pat, repl in cls._FV_FRACTION_SUBS:
            fv = pat.sub(repl, fv)
        return cls._MULTI_SPACE_RE.sub(" ", fv).strip()

    @classmethod
    def _strip_noise_and_extract_varieties(cls, text: str) -> Tuple[str, List[str]]:
        """Extracts technical/variety qualifiers and strips leaked grades, catalog codes, and redundant prefixes/suffixes."""
        varieties: List[str] = []
        for match in cls._VARIETY_PAREN_RE.finditer(text):
            var_text = match.group(1).strip()
            if var_text:
                varieties.append(var_text)
        work = cls._VARIETY_PAREN_RE.sub("", text)
        work = cls._LEAKED_CATALOG_RE.sub(" ", work)
        work = cls._LEAKED_GRADE_RE.sub(" ", work)
        work = cls._MULTI_SPACE_RE.sub(" ", work).strip(" -–—,:/|")

        # Extract trailing dash-separated variety clauses (e.g. "King George VI - Inverted Watermark")
        m_var = cls._VARIETY_TRAILING_DASH_RE.search(work)
        if m_var:
            before = work[: m_var.start()].strip()
            var_tail = m_var.group(1).strip()
            if before and var_tail:
                varieties.append(var_tail)
                work = before

        # Strip leading monarch prefix when followed by a specific subject (e.g. "King George VI - HMS Victory")
        m_monarch = cls._MONARCH_PREFIX_RE.match(work)
        if m_monarch:
            remainder = work[m_monarch.end() :].strip()
            if remainder:
                work = remainder

        # Strip leading face-value prefix (e.g. "1d - Gathering Vraic", "2 1/2d - Islanders...", "1 1/2d Predecimal Wilding")
        m_lead_dash = cls._FV_LEADING_DASH_RE.match(work)
        if m_lead_dash:
            remainder = work[m_lead_dash.end() :].strip()
            if remainder:
                work = remainder
        else:
            m_lead_sp = cls._FV_LEADING_SPACE_RE.match(work)
            if m_lead_sp:
                remainder = work[m_lead_sp.end() :].strip()
                if remainder:
                    work = cls._ERA_PREFIX_RE.sub("", remainder).strip() or remainder

        # Strip trailing face-value clauses (e.g. "King George VI - 1/2d", "Fly Agaric - 10p")
        stripped = cls._FV_TRAILING_RE.sub("", work).strip()
        if stripped:
            work = stripped
        return work, varieties

    @classmethod
    def _merge_additional_text(cls, existing: Optional[str], extras: List[str]) -> Optional[str]:
        parts: List[str] = []
        seen = set()
        if existing:
            for chunk in cls._SPLIT_ADD_RE.split(cls.clean_text_hygiene(existing)):
                c = chunk.strip()
                if c and c.lower() not in seen:
                    seen.add(c.lower())
                    parts.append(c)
        for ex in extras:
            c = cls.clean_text_hygiene(ex).strip(" -–—,;")
            if c and c.lower() not in seen:
                seen.add(c.lower())
                parts.append(c)
        return "; ".join(parts) if parts else None

    @classmethod
    def _is_redundant_with_series(cls, candidate: str, series: Optional[str], section: Optional[str] = None) -> bool:
        cand_l = candidate.strip().lower()
        if not cand_l:
            return False
        if section:
            sec_l = cls.clean_text_hygiene(section).lower()
            if sec_l and (cand_l == sec_l or cand_l == f"king {sec_l}" or cand_l == f"queen {sec_l}"):
                return True
        if not series:
            return False
        ser_l = cls.clean_text_hygiene(series).lower()
        if not ser_l:
            return False
        ser_no_era = cls._SERIES_ERA_RE.sub("", ser_l)
        return any(
            s == cand_l
            or s.startswith(cand_l + " -")
            or s.startswith(cand_l + " –")
            or s.startswith(cand_l + ":")
            or s.endswith("- " + cand_l)
            or s.endswith("– " + cand_l)
            for s in (ser_l, ser_no_era)
        )

    @classmethod
    def _strip_redundant_prefixes(
        cls,
        text: str,
        country: Optional[str],
        year: Optional[int],
        face_value: Optional[str],
    ) -> str:
        s = text
        if country:
            c_clean = cls.clean_text_hygiene(country)
            if c_clean:
                s = re.sub(r"(?i)^" + re.escape(c_clean) + r"(?:\s*[-–—,:]\s*|\s+)", "", s).strip()
        if year:
            s = re.sub(r"^" + str(year) + r"(?:\s*[-–—,:]\s*|\s+)", "", s).strip()
        if face_value:
            fv_clean = cls.clean_text_hygiene(face_value)
            if fv_clean:
                s = re.sub(r"(?i)^" + re.escape(fv_clean) + r"(?:\s*[-–—,:]\s*|\s+)", "", s).strip()
        return s.strip(" -–—,:")

    @classmethod
    def _classify_stamp_text(
        cls,
        raw_text: str,
        country_name: Optional[str],
        issue_year: Optional[int],
        eff_fv: Optional[str],
        series: Optional[str],
        section_name: Optional[str],
        emission: Optional[str],
    ) -> Tuple[str, Optional[str], List[str], Optional[str]]:
        """
        Cleans and classifies a stamp title/subject candidate into:
        (kind, cleaned_text, extracted_varieties, inferred_emission)
        where kind is one of: 'empty', 'emission', 'redundant', 'technical', 'subject'.
        """
        work, varieties = cls._strip_noise_and_extract_varieties(raw_text)
        work = cls._strip_redundant_prefixes(work, country_name, issue_year, eff_fv)
        work = cls._MULTI_SPACE_RE.sub(" ", work).strip(" -–—,:/|")

        cand_lower = work.lower()
        if (
            not work
            or cand_lower == "unknown item"
            or bool(cls._FV_PURE_RE.match(work))
            or (eff_fv is not None and cand_lower == eff_fv.lower())
        ):
            return "empty", None, varieties, None

        emission_lower = cls.clean_text_hygiene(emission).lower() if emission else ""
        if (emission_lower and cand_lower == emission_lower) or (cand_lower in cls.KNOWN_EMISSIONS):
            return "emission", None, varieties, cls.KNOWN_EMISSIONS.get(cand_lower)

        if cls._is_redundant_with_series(work, series, section_name):
            return "redundant", None, varieties, None

        if cls._TECHNICAL_SUBJECT_RE.match(work):
            return "technical", work, varieties, None

        return "subject", work, varieties, None

    @classmethod
    def sanitize_item(cls, item: Dict[str, Any]) -> Tuple[Dict[str, Any], List[str]]:
        """
        Sanitizes a single stamp dictionary (from Omnix plugin stdin or SQLite hook).
        Returns: (sanitized_item_dict, list_of_applied_changes)
        """
        changes: List[str] = []
        cleaned = dict(item)

        orig_details = item.get("details")
        details: Dict[str, Any] = dict(orig_details) if isinstance(orig_details, dict) else {}
        details_changed = False

        # 1. Clean philatelic details
        for key in list(details.keys()):
            val = details[key]
            if not isinstance(val, str):
                continue
            if key == "Perforation":
                norm = cls.normalize_perforation(val)
            elif key in ("Colors", "Themes", "Tags"):
                norm = cls.normalize_comma_list(val)
            else:
                norm = cls.clean_text_hygiene(val)
            if norm != val:
                if norm:
                    details[key] = norm
                    changes.append(f"Normalized details['{key}']: '{val}' -> '{norm}'")
                else:
                    details.pop(key, None)
                    changes.append(f"Removed empty details['{key}']")
                details_changed = True

        # 2. Promote legacy details['Subject'] / details['subject'] into core subject
        orig_subject = item.get("subject")
        curr_subject = cls.clean_text_hygiene(orig_subject) if isinstance(orig_subject, str) else None
        if curr_subject == "":
            curr_subject = None
        if isinstance(orig_subject, str) and curr_subject != orig_subject:
            cleaned["subject"] = curr_subject
            changes.append(f"Cleaned subject text hygiene: '{orig_subject}' -> '{curr_subject}'")

        for subj_key in ("Subject", "subject"):
            if subj_key in details:
                det_subj = cls.clean_text_hygiene(details.pop(subj_key))
                details_changed = True
                if det_subj and not curr_subject:
                    curr_subject = det_subj
                    cleaned["subject"] = curr_subject
                    changes.append(f"Promoted details['{subj_key}'] to core subject: '{curr_subject}'")
                else:
                    changes.append(f"Removed duplicate details['{subj_key}']")

        # 3. Normalize face value (denomination-aware for pre-decimal shilling/pence)
        denom_symbol = item.get("denominationSymbol") or item.get("denomination_symbol")
        denom_name = item.get("denominationName") or item.get("denomination_name")
        denom_display_name = item.get("denominationDisplayName") or item.get("denomination_display_name")
        orig_fv = item.get("faceValue") if "faceValue" in item else item.get("face_value")
        norm_fv = cls.normalize_face_value(
            orig_fv,
            denomination_symbol=denom_symbol,
            denomination_name=denom_name,
            denomination_display_name=denom_display_name,
        )
        if norm_fv and norm_fv != orig_fv:
            cleaned["faceValue"] = norm_fv
            if "face_value" in item:
                cleaned["face_value"] = norm_fv
            changes.append(f"Normalized face value: '{orig_fv}' -> '{norm_fv}'")

            # If we repaired a shilling/pence face value (e.g. '⅙' -> '1/6'), also repair
            # faceValueNum and any corrupted faceValueInscription (e.g. '⅙s' -> '1/6').
            if cls.is_shilling_denomination(denom_symbol, denom_name, denom_display_name):
                repaired_pence = cls.parse_shilling_pence_to_pence(norm_fv)
                if repaired_pence is not None:
                    orig_fv_num = item.get("faceValueNum") if "faceValueNum" in item else item.get("face_value_num")
                    if orig_fv_num != repaired_pence:
                        cleaned["faceValueNum"] = repaired_pence
                        if "face_value_num" in item:
                            cleaned["face_value_num"] = repaired_pence
                        changes.append(f"Updated faceValueNum: '{orig_fv_num}' -> '{repaired_pence}'")
                orig_inscr = (
                    item.get("faceValueInscription")
                    if "faceValueInscription" in item
                    else item.get("face_value_inscription")
                )
                if orig_inscr and (
                    str(orig_inscr).strip() in {str(orig_fv).strip(), f"{str(orig_fv).strip()}s"}
                    or cls._STANDALONE_UNICODE_FRACTION_RE.match(str(orig_inscr).strip())
                ):
                    cleaned["faceValueInscription"] = norm_fv
                    if "face_value_inscription" in item:
                        cleaned["face_value_inscription"] = norm_fv
                    changes.append(f"Updated faceValueInscription: '{orig_inscr}' -> '{norm_fv}'")
        eff_fv = norm_fv or (str(orig_fv).strip() if orig_fv else None)

        # 4. Clean existing additionalText
        orig_additional = item.get("additionalText") if "additionalText" in item else item.get("additional_text")
        curr_additional = cls.clean_text_hygiene(orig_additional) if isinstance(orig_additional, str) else None
        if curr_additional == "":
            curr_additional = None
        extracted_varieties: List[str] = []

        # 5. Clean and route messy title -> subject / additionalText / Emission
        orig_title = item.get("title")
        country_name = item.get("countryName") or item.get("country_name") or item.get("country")
        section_name = item.get("sectionDisplayName") or item.get("sectionName") or item.get("section_name") or details.get("Section")
        issue_year = item.get("issueYear") or item.get("issue_year") or item.get("year")
        series = details.get("Series")
        emission = details.get("Emission")

        subject_set_from_title = False
        has_derived_components = bool(issue_year or eff_fv)

        if isinstance(orig_title, str) and orig_title.strip():
            work = cls.clean_text_hygiene(orig_title)
            if work.lower() in cls.PRESERVED_ICONIC_TITLES:
                if work != orig_title:
                    cleaned["title"] = work
                    changes.append(f"Cleaned iconic title hygiene: '{orig_title}' -> '{work}'")
            else:
                kind, classified_text, title_varieties, inferred_emission = cls._classify_stamp_text(
                    work, country_name, issue_year, eff_fv, series, section_name, emission
                )
                extracted_varieties.extend(title_varieties)

                if kind == "empty":
                    if has_derived_components:
                        cleaned["title"] = None
                        changes.append(f"Cleared redundant title: '{orig_title}'")
                elif kind == "emission":
                    if not details.get("Emission") and inferred_emission:
                        details["Emission"] = inferred_emission
                        details_changed = True
                        changes.append(f"Inferred details['Emission'] = '{inferred_emission}' from title")
                    if has_derived_components:
                        cleaned["title"] = None
                        changes.append(f"Cleared emission-only title: '{orig_title}'")
                elif kind == "redundant":
                    if has_derived_components:
                        cleaned["title"] = None
                        changes.append(f"Cleared series/section-redundant title: '{orig_title}'")
                elif kind == "technical" and has_derived_components and classified_text:
                    extracted_varieties.append(classified_text)
                    cleaned["title"] = None
                    changes.append(f"Moved technical/overprint title '{classified_text}' to additionalText and cleared title")
                elif has_derived_components and classified_text:
                    if not curr_subject:
                        curr_subject = classified_text
                        cleaned["subject"] = curr_subject
                        subject_set_from_title = True
                        changes.append(f"Moved title subject '{classified_text}' to core subject and cleared title")
                    else:
                        changes.append(f"Cleared redundant title '{orig_title}' (subject already set)")
                    cleaned["title"] = None
                elif classified_text and classified_text != orig_title:
                    cleaned["title"] = classified_text
                    changes.append(f"Cleaned title: '{orig_title}' -> '{classified_text}'")

        # 6. Clean & classify pre-existing core subject (skip if Step 5 just set it)
        if curr_subject and not subject_set_from_title:
            kind, classified_text, subj_varieties, inferred_emission = cls._classify_stamp_text(
                curr_subject, country_name, issue_year, eff_fv, series, section_name, emission
            )
            extracted_varieties.extend(subj_varieties)
            if kind in ("empty", "redundant"):
                changes.append(f"Cleared redundant subject: '{curr_subject}'")
                curr_subject = None
                cleaned["subject"] = None
            elif kind == "emission":
                if not details.get("Emission") and inferred_emission:
                    details["Emission"] = inferred_emission
                    details_changed = True
                changes.append(f"Cleared emission-only subject '{curr_subject}'")
                curr_subject = None
                cleaned["subject"] = None
            elif kind == "technical" and classified_text:
                extracted_varieties.append(classified_text)
                changes.append(f"Moved technical/overprint subject '{classified_text}' to additionalText and cleared subject")
                curr_subject = None
                cleaned["subject"] = None
            elif classified_text != curr_subject:
                changes.append(f"Cleaned core subject: '{curr_subject}' -> '{classified_text}'")
                curr_subject = classified_text
                cleaned["subject"] = curr_subject

        # 7. Merge extracted varieties into additionalText
        merged_additional = cls._merge_additional_text(curr_additional, extracted_varieties)
        if merged_additional != orig_additional:
            cleaned["additionalText"] = merged_additional
            if "additional_text" in item:
                cleaned["additional_text"] = merged_additional
            if extracted_varieties:
                changes.append(f"Moved variety note(s) to additionalText: {', '.join(extracted_varieties)}")
            elif orig_additional is not None:
                changes.append("Cleaned additionalText hygiene")

        if details_changed:
            cleaned["details"] = details

        return cleaned, changes
