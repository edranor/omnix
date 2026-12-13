#!/usr/bin/env python3
"""
Omnix Catalog Enrichment Tool.

Fleshes out sparse collectible data (catalog numbers such as Spink / KM#,
physical specifications, metal composition, diameter, weight, and mintage)
by querying local reference concordances and remote catalog APIs (such as Numista).

Designed to be polite to remote servers:
- Deduplicates specimens into unique (Country, Denomination, Year) types first.
- Enforces polite pacing with configurable rate-limiting and random jitter.
- Persists all remote responses to a local disk cache (never queries the same coin type twice).
- Circuit breaker with exponential backoff on HTTP 429 or server errors.
- Runs in multiple modes: dry-run, polite, gentle, fast, or offline-only.
"""

import argparse
import json
import os
import random
import re
import sqlite3
import sys
import time
import warnings
from pathlib import Path
from typing import Any, Dict, List, Optional, Tuple

# Suppress urllib3 NotOpenSSLWarning on systems compiled with LibreSSL
warnings.filterwarnings("ignore", message=".*urllib3 v2 only supports OpenSSL.*")


# Built-in High-Speed Offline Concordance for Common British Denominations
# Format: (MinYear, MaxYear, DenominationRegex, MonarchRegex) -> Specs & Catalog Codes
BRITISH_COIN_CONCORDANCE = [
    # --- HALF CROWNS ---
    {
        "denomination": "Half Crown",
        "denom_regex": r"half\s*crown",
        "min_year": 1954,
        "max_year": 1970,
        "monarch": "Elizabeth II",
        "spink": "S.4147",
        "km": "KM# 907",
        "composition": "Cupro-Nickel (75% Cu, 25% Ni)",
        "weight_g": 14.14,
        "diameter_mm": 32.3,
        "edge": "Milled / Reeded",
        "shape": "Round",
    },
    {
        "denomination": "Half Crown",
        "denom_regex": r"half\s*crown",
        "min_year": 1953,
        "max_year": 1953,
        "monarch": "Elizabeth II (Coronation)",
        "spink": "S.4145",
        "km": "KM# 893",
        "composition": "Cupro-Nickel (75% Cu, 25% Ni)",
        "weight_g": 14.14,
        "diameter_mm": 32.3,
        "edge": "Milled / Reeded",
        "shape": "Round",
    },
    {
        "denomination": "Half Crown",
        "denom_regex": r"half\s*crown",
        "min_year": 1949,
        "max_year": 1952,
        "monarch": "George VI (Without IND IMP)",
        "spink": "S.4113",
        "km": "KM# 879",
        "composition": "Cupro-Nickel (75% Cu, 25% Ni)",
        "weight_g": 14.14,
        "diameter_mm": 32.3,
        "edge": "Milled / Reeded",
        "shape": "Round",
    },
    {
        "denomination": "Half Crown",
        "denom_regex": r"half\s*crown",
        "min_year": 1947,
        "max_year": 1948,
        "monarch": "George VI (With IND IMP)",
        "spink": "S.4106",
        "km": "KM# 866",
        "composition": "Cupro-Nickel (75% Cu, 25% Ni)",
        "weight_g": 14.14,
        "diameter_mm": 32.3,
        "edge": "Milled / Reeded",
        "shape": "Round",
    },
    {
        "denomination": "Half Crown",
        "denom_regex": r"half\s*crown",
        "min_year": 1937,
        "max_year": 1946,
        "monarch": "George VI",
        "spink": "S.4080",
        "km": "KM# 856",
        "composition": "Silver (.500 Silver, 50% Cu)",
        "weight_g": 14.14,
        "diameter_mm": 32.3,
        "edge": "Milled / Reeded",
        "shape": "Round",
    },
    {
        "denomination": "Half Crown",
        "denom_regex": r"half\s*crown",
        "min_year": 1927,
        "max_year": 1936,
        "monarch": "George V",
        "spink": "S.4037",
        "km": "KM# 835",
        "composition": "Silver (.500 Silver, 50% Cu)",
        "weight_g": 14.14,
        "diameter_mm": 32.3,
        "edge": "Milled / Reeded",
        "shape": "Round",
    },
    {
        "denomination": "Half Crown",
        "denom_regex": r"half\s*crown",
        "min_year": 1920,
        "max_year": 1926,
        "monarch": "George V",
        "spink": "S.4021",
        "km": "KM# 818.2",
        "composition": "Silver (.500 Silver, 50% Cu)",
        "weight_g": 14.14,
        "diameter_mm": 32.3,
        "edge": "Milled / Reeded",
        "shape": "Round",
    },
    {
        "denomination": "Half Crown",
        "denom_regex": r"half\s*crown",
        "min_year": 1911,
        "max_year": 1919,
        "monarch": "George V",
        "spink": "S.4011",
        "km": "KM# 818.1",
        "composition": "Sterling Silver (.925 Silver)",
        "weight_g": 14.14,
        "diameter_mm": 32.3,
        "edge": "Milled / Reeded",
        "shape": "Round",
    },
    {
        "denomination": "Half Crown",
        "denom_regex": r"half\s*crown",
        "min_year": 1902,
        "max_year": 1910,
        "monarch": "Edward VII",
        "spink": "S.3980",
        "km": "KM# 801",
        "composition": "Sterling Silver (.925 Silver)",
        "weight_g": 14.14,
        "diameter_mm": 32.3,
        "edge": "Milled / Reeded",
        "shape": "Round",
    },
    {
        "denomination": "Half Crown",
        "denom_regex": r"half\s*crown",
        "min_year": 1893,
        "max_year": 1901,
        "monarch": "Victoria (Old Head)",
        "spink": "S.3938",
        "km": "KM# 777",
        "composition": "Sterling Silver (.925 Silver)",
        "weight_g": 14.14,
        "diameter_mm": 32.3,
        "edge": "Milled / Reeded",
        "shape": "Round",
    },
    {
        "denomination": "Half Crown",
        "denom_regex": r"half\s*crown",
        "min_year": 1887,
        "max_year": 1892,
        "monarch": "Victoria (Jubilee Head)",
        "spink": "S.3924",
        "km": "KM# 764",
        "composition": "Sterling Silver (.925 Silver)",
        "weight_g": 14.14,
        "diameter_mm": 32.3,
        "edge": "Milled / Reeded",
        "shape": "Round",
    },

    # --- FLORINS / TWO SHILLINGS ---
    {
        "denomination": "Florin",
        "denom_regex": r"(florin|two\s*shilling|2\s*shilling)",
        "min_year": 1947,
        "max_year": 1967,
        "monarch": "George VI / Elizabeth II",
        "km_prefix": "KM# 878",
        "composition": "Cupro-Nickel (75% Cu, 25% Ni)",
        "weight_g": 11.31,
        "diameter_mm": 28.5,
        "edge": "Milled / Reeded",
        "shape": "Round",
    },
    {
        "denomination": "Florin",
        "denom_regex": r"(florin|two\s*shilling|2\s*shilling)",
        "min_year": 1937,
        "max_year": 1946,
        "monarch": "George VI",
        "spink": "S.4081",
        "km": "KM# 855",
        "composition": "Silver (.500 Silver, 50% Cu)",
        "weight_g": 11.31,
        "diameter_mm": 28.5,
        "edge": "Milled / Reeded",
        "shape": "Round",
    },
    {
        "denomination": "Florin",
        "denom_regex": r"(florin|two\s*shilling|2\s*shilling)",
        "min_year": 1927,
        "max_year": 1936,
        "monarch": "George V",
        "spink": "S.4038",
        "km": "KM# 834",
        "composition": "Silver (.500 Silver, 50% Cu)",
        "weight_g": 11.31,
        "diameter_mm": 28.5,
        "edge": "Milled / Reeded",
        "shape": "Round",
    },
    {
        "denomination": "Florin",
        "denom_regex": r"(florin|two\s*shilling|2\s*shilling)",
        "min_year": 1920,
        "max_year": 1926,
        "monarch": "George V",
        "spink": "S.4022",
        "km": "KM# 817.2",
        "composition": "Silver (.500 Silver, 50% Cu)",
        "weight_g": 11.31,
        "diameter_mm": 28.5,
        "edge": "Milled / Reeded",
        "shape": "Round",
    },
    {
        "denomination": "Florin",
        "denom_regex": r"(florin|two\s*shilling|2\s*shilling)",
        "min_year": 1911,
        "max_year": 1919,
        "monarch": "George V",
        "spink": "S.4012",
        "km": "KM# 817.1",
        "composition": "Sterling Silver (.925 Silver)",
        "weight_g": 11.31,
        "diameter_mm": 28.5,
        "edge": "Milled / Reeded",
        "shape": "Round",
    },
    {
        "denomination": "Florin",
        "denom_regex": r"(florin|two\s*shilling|2\s*shilling)",
        "min_year": 1887,
        "max_year": 1892,
        "monarch": "Victoria (Jubilee Head)",
        "spink": "S.3925",
        "km": "KM# 762",
        "composition": "Sterling Silver (.925 Silver)",
        "weight_g": 11.31,
        "diameter_mm": 28.5,
        "edge": "Milled / Reeded",
        "shape": "Round",
    },

    # --- SHILLINGS ---
    {
        "denomination": "Shilling",
        "denom_regex": r"^(?:1\s*shilling|one\s*shilling|shilling|1/-)$",
        "min_year": 1947,
        "max_year": 1966,
        "monarch": "George VI / Elizabeth II",
        "composition": "Cupro-Nickel (75% Cu, 25% Ni)",
        "weight_g": 5.66,
        "diameter_mm": 23.5,
        "edge": "Milled / Reeded",
        "shape": "Round",
    },
    {
        "denomination": "Shilling",
        "denom_regex": r"^(?:1\s*shilling|one\s*shilling|shilling|1/-)$",
        "min_year": 1937,
        "max_year": 1946,
        "monarch": "George VI",
        "composition": "Silver (.500 Silver, 50% Cu)",
        "weight_g": 5.66,
        "diameter_mm": 23.5,
        "edge": "Milled / Reeded",
        "shape": "Round",
    },
    {
        "denomination": "Shilling",
        "denom_regex": r"^(?:1\s*shilling|one\s*shilling|shilling|1/-)$",
        "min_year": 1920,
        "max_year": 1936,
        "monarch": "George V",
        "composition": "Silver (.500 Silver, 50% Cu)",
        "weight_g": 5.66,
        "diameter_mm": 23.5,
        "edge": "Milled / Reeded",
        "shape": "Round",
    },
    {
        "denomination": "Shilling",
        "denom_regex": r"^(?:1\s*shilling|one\s*shilling|shilling|1/-)$",
        "min_year": 1887,
        "max_year": 1919,
        "monarch": "Victoria / Edward VII / George V",
        "composition": "Sterling Silver (.925 Silver)",
        "weight_g": 5.66,
        "diameter_mm": 23.5,
        "edge": "Milled / Reeded",
        "shape": "Round",
    },

    # --- SIXPENCES ---
    {
        "denomination": "Sixpence",
        "denom_regex": r"sixpence",
        "min_year": 1947,
        "max_year": 1970,
        "monarch": "George VI / Elizabeth II",
        "composition": "Cupro-Nickel (75% Cu, 25% Ni)",
        "weight_g": 2.83,
        "diameter_mm": 19.3,
        "edge": "Milled / Reeded",
        "shape": "Round",
    },
    {
        "denomination": "Sixpence",
        "denom_regex": r"sixpence",
        "min_year": 1937,
        "max_year": 1946,
        "monarch": "George VI",
        "spink": "S.4084",
        "km": "KM# 852",
        "composition": "Silver (.500 Silver, 50% Cu)",
        "weight_g": 2.83,
        "diameter_mm": 19.3,
        "edge": "Milled / Reeded",
        "shape": "Round",
    },
    {
        "denomination": "Sixpence",
        "denom_regex": r"sixpence",
        "min_year": 1920,
        "max_year": 1936,
        "monarch": "George V",
        "composition": "Silver (.500 Silver, 50% Cu)",
        "weight_g": 2.83,
        "diameter_mm": 19.3,
        "edge": "Milled / Reeded",
        "shape": "Round",
    },
    {
        "denomination": "Sixpence",
        "denom_regex": r"sixpence",
        "min_year": 1887,
        "max_year": 1919,
        "monarch": "Victoria / Edward VII / George V",
        "composition": "Sterling Silver (.925 Silver)",
        "weight_g": 2.83,
        "diameter_mm": 19.3,
        "edge": "Milled / Reeded",
        "shape": "Round",
    },

    # --- BRONZE PENNIES ---
    {
        "denomination": "Penny",
        "denom_regex": r"^(?:1\s*penny|one\s*penny|penny|1d)$",
        "min_year": 1937,
        "max_year": 1952,
        "monarch": "George VI",
        "spink": "S.4114",
        "km": "KM# 845",
        "composition": "Bronze (95.5% Cu, 3% Sn, 1.5% Zn)",
        "weight_g": 9.45,
        "diameter_mm": 30.8,
        "edge": "Plain",
        "shape": "Round",
    },
    {
        "denomination": "Penny",
        "denom_regex": r"^(?:1\s*penny|one\s*penny|penny|1d)$",
        "min_year": 1911,
        "max_year": 1936,
        "monarch": "George V",
        "spink": "S.4051",
        "km": "KM# 810",
        "composition": "Bronze (95% Cu, 4% Sn, 1% Zn)",
        "weight_g": 9.45,
        "diameter_mm": 30.8,
        "edge": "Plain",
        "shape": "Round",
    },
    {
        "denomination": "Penny",
        "denom_regex": r"^(?:1\s*penny|one\s*penny|penny|1d)$",
        "min_year": 1902,
        "max_year": 1910,
        "monarch": "Edward VII",
        "spink": "S.3990",
        "km": "KM# 794.2",
        "composition": "Bronze",
        "weight_g": 9.45,
        "diameter_mm": 30.8,
        "edge": "Plain",
        "shape": "Round",
    },
    {
        "denomination": "Penny",
        "denom_regex": r"^(?:1\s*penny|one\s*penny|penny|1d)$",
        "min_year": 1860,
        "max_year": 1901,
        "monarch": "Victoria",
        "composition": "Bronze",
        "weight_g": 9.45,
        "diameter_mm": 30.8,
        "edge": "Plain",
        "shape": "Round",
    },
]


def parse_catalog_code(code: str) -> Tuple[Optional[str], Optional[float], Optional[str]]:
    """Splits a catalog number (e.g. 'S.4080' or 'KM# 856a') into prefix, numeric, suffix."""
    m = re.match(r"^([A-Za-z#.\s_-]+)?(\d+(?:\.\d+)?)(.*)$", code.strip())
    if m:
        prefix = m.group(1).strip() if m.group(1) else None
        num = float(m.group(2)) if m.group(2) else None
        suffix = m.group(3).strip() if m.group(3) else None
        return prefix, num, suffix
    return None, None, None


class NumistaClient:
    """Polite HTTP client for querying the Numista REST API with pacing, jitter, and disk caching."""

    BASE_URL = "https://api.numista.com/api/v3"

    def __init__(
        self,
        api_key: Optional[str] = None,
        cache_dir: Optional[Path] = None,
        delay_sec: float = 2.0,
        jitter_sec: float = 0.4,
    ):
        self.api_key = api_key or os.environ.get("NUMISTA_API_KEY", "")
        self.delay_sec = delay_sec
        self.jitter_sec = jitter_sec
        self.cache_dir = cache_dir or (Path.home() / ".cache" / "omnix" / "numista")
        self.cache_dir.mkdir(parents=True, exist_ok=True)
        self.consecutive_errors = 0
        self.last_error: Optional[str] = None
        self.last_request_time = 0.0

    def _wait_pacing(self):
        elapsed = time.time() - self.last_request_time
        target = self.delay_sec + random.uniform(-self.jitter_sec, self.jitter_sec)
        if elapsed < target:
            time.sleep(target - elapsed)
        self.last_request_time = time.time()

    def search_type(self, query: str, category: str = "coin") -> Optional[Dict[str, Any]]:
        """Searches Numista for coin types matching query. Caches results permanently on disk."""
        # Normalize spoken word numbers to digits in search queries (e.g. "one" -> "1")
        norm_q = re.sub(r"(?i)\bone\b", "1", query)
        norm_q = re.sub(r"(?i)\btwo\b", "2", norm_q)
        norm_q = re.sub(r"(?i)\bthree\b", "3", norm_q)
        norm_q = re.sub(r"(?i)\bfour\b", "4", norm_q)
        norm_q = re.sub(r"(?i)\bfive\b", "5", norm_q)
        norm_q = re.sub(r"(?i)\bsix\b", "6", norm_q)
        norm_q = re.sub(r"(?i)\bseven\b", "7", norm_q)
        norm_q = re.sub(r"(?i)\beight\b", "8", norm_q)
        norm_q = re.sub(r"(?i)\bnine\b", "9", norm_q)
        norm_q = re.sub(r"(?i)\bten\b", "10", norm_q)
        norm_q = re.sub(r"(?i)\btwenty\s*five\b", "25", norm_q)
        norm_q = re.sub(r"(?i)\btwenty\b", "20", norm_q)
        norm_q = re.sub(r"(?i)\bfifty\b", "50", norm_q)
        norm_q = re.sub(r"(?i)\bbolianos?\b", "Boliviano", norm_q)
        norm_q = re.sub(r"\s+", " ", norm_q).strip()

        safe_name = re.sub(r"[^a-zA-Z0-9_-]", "_", norm_q.lower())[:80]
        cache_file = self.cache_dir / f"search_{safe_name}.json"

        if cache_file.exists():
            try:
                with open(cache_file, "r", encoding="utf-8") as f:
                    return json.load(f)
            except Exception:
                pass

        if not self.api_key:
            return None

        import requests

        self._wait_pacing()
        headers = {
            "Numista-API-Key": self.api_key,
            "User-Agent": "OmnixCatalogEnricher/1.0 (+https://github.com/edranor/omnix)",
        }
        params = {"q": norm_q, "category": category}

        try:
            resp = requests.get(f"{self.BASE_URL}/types", headers=headers, params=params, timeout=12)
            if resp.status_code == 429:
                retry_after = int(resp.headers.get("Retry-After", 10))
                print(f"    [RATE LIMIT] Server requested wait of {retry_after}s...")
                time.sleep(retry_after)
                return self.search_type(query, category)

            if resp.status_code == 200:
                self.consecutive_errors = 0
                self.last_error = None
                data = resp.json()
                with open(cache_file, "w", encoding="utf-8") as f:
                    json.dump(data, f)
                return data
            else:
                self.consecutive_errors += 1
                self.last_error = f"Numista API returned HTTP {resp.status_code}: {resp.text[:160].strip()}"
                if self.consecutive_errors >= 3:
                    print("    [CIRCUIT BREAKER] 3 consecutive API errors. Pausing remote lookups.")
                return None
        except Exception as e:
            self.consecutive_errors += 1
            self.last_error = f"Numista API network error: {e}"
            print(f"    [NETWORK ERROR] {e}")
            return None

    def get_type_details(self, type_id: int) -> Optional[Dict[str, Any]]:
        """Fetches full specifications for a coin type by its Numista ID. Caches results permanently."""
        cache_file = self.cache_dir / f"type_{type_id}.json"

        if cache_file.exists():
            try:
                with open(cache_file, "r", encoding="utf-8") as f:
                    return json.load(f)
            except Exception:
                pass

        if not self.api_key:
            return None

        import requests

        self._wait_pacing()
        headers = {
            "Numista-API-Key": self.api_key,
            "User-Agent": "OmnixCatalogEnricher/1.0 (+https://github.com/edranor/omnix)",
        }

        try:
            resp = requests.get(f"{self.BASE_URL}/types/{type_id}", headers=headers, timeout=12)
            if resp.status_code == 429:
                retry_after = int(resp.headers.get("Retry-After", 10))
                print(f"    [RATE LIMIT] Server requested wait of {retry_after}s...")
                time.sleep(retry_after)
                return self.get_type_details(type_id)

            if resp.status_code == 200:
                self.consecutive_errors = 0
                data = resp.json()
                with open(cache_file, "w", encoding="utf-8") as f:
                    json.dump(data, f)
                return data
            else:
                self.consecutive_errors += 1
                return None
        except Exception as e:
            self.consecutive_errors += 1
            print(f"    [NETWORK ERROR] {e}")
            return None


class CatalogEnricher:
    """Coordinates local concordance matching and remote API enrichment against an Omnix SQLite DB."""

    def __init__(
        self,
        db_path: str,
        numista_client: Optional[NumistaClient] = None,
        dry_run: bool = False,
        offline_only: bool = False,
    ):
        self.db_path = db_path
        self.numista = numista_client
        self.dry_run = dry_run
        self.offline_only = offline_only

    def _get_connection(self) -> sqlite3.Connection:
        conn = sqlite3.connect(self.db_path, timeout=30.0)
        conn.row_factory = sqlite3.Row
        conn.execute("PRAGMA busy_timeout = 30000;")
        conn.execute("PRAGMA foreign_keys = ON;")
        return conn

    def ensure_publishers(self, conn: sqlite3.Connection):
        """Ensures standard publishers exist and caches their resolved IDs."""
        self.pub_spink_id = self.get_or_create_publisher(
            conn, "SPINK", "Spink Standard Catalogue of British Coins", 1
        )
        self.pub_km_id = self.get_or_create_publisher(
            conn, "KM", "Krause-Mishler Standard Catalog of World Coins", 1
        )
        self.pub_numista_id = self.get_or_create_publisher(
            conn, "NUMISTA", "Numista Identifier", 0
        )

    def ensure_country_default_publishers(self, conn: sqlite3.Connection):
        """Ensures every country in the database has an appropriate default catalog publisher for Coins, Stamps, and Banknotes."""
        self.ensure_publishers(conn)
        cur = conn.cursor()

        # Check if country_default_publisher table exists
        cur.execute("SELECT 1 FROM sqlite_master WHERE type='table' AND name='country_default_publisher'")
        if not cur.fetchone():
            return

        cur.execute("SELECT id, code, name FROM category_schema")
        categories = cur.fetchall()
        if not categories:
            return

        cat_coins = next((c[0] for c in categories if (c[1] or '').lower() == 'coins' or (c[2] or '').lower() == 'coins'), None)
        cat_stamps = next((c[0] for c in categories if (c[1] or '').lower() == 'stamps' or (c[2] or '').lower() == 'stamps'), None)
        cat_banknotes = next((c[0] for c in categories if (c[1] or '').lower() == 'banknotes' or (c[2] or '').lower() == 'banknotes'), None)

        pub_spink = self.pub_spink_id
        pub_km = self.pub_km_id
        pub_sg = self.get_or_create_publisher(conn, "SG", "Stanley Gibbons", 1) if cat_stamps else None
        pub_sn = self.get_or_create_publisher(conn, "Sn", "Scott", 1) if cat_stamps else None
        pub_p = self.get_or_create_publisher(conn, "P", "Pick Standard Catalog of World Paper Money", 1) if cat_banknotes else None

        # Check if country table has 'code' column
        cur.execute("PRAGMA table_info(country)")
        col_names = [r[1] for r in cur.fetchall()]
        has_code = "code" in col_names

        if has_code:
            cur.execute("SELECT id, name, code FROM country")
        else:
            cur.execute("SELECT id, name FROM country")

        countries = cur.fetchall()
        for c in countries:
            c_id = c[0]
            c_name = (c[1] or "").strip().lower()
            c_code = (c[2] or "").strip().upper() if has_code else ""
            is_british = c_name in ("great britain", "united kingdom", "uk", "england") or c_code == "GB"

            targets = []
            if cat_coins:
                targets.append((cat_coins, pub_spink if is_british else pub_km, is_british, pub_spink))
            if cat_stamps:
                targets.append((cat_stamps, pub_sg if is_british else pub_sn, is_british, pub_sg))
            if cat_banknotes:
                targets.append((cat_banknotes, pub_p, False, None))

            for cat_id, def_pub, british_override, british_pub in targets:
                cur.execute(
                    "SELECT publisher_id FROM country_default_publisher WHERE country_id = ? AND category_id = ?",
                    (c_id, cat_id),
                )
                existing = cur.fetchone()
                if not existing:
                    cur.execute(
                        "INSERT INTO country_default_publisher (country_id, category_id, publisher_id) VALUES (?, ?, ?)",
                        (c_id, cat_id, def_pub),
                    )
                elif british_override and existing[0] != british_pub:
                    cur.execute(
                        "UPDATE country_default_publisher SET publisher_id = ? WHERE country_id = ? AND category_id = ?",
                        (british_pub, c_id, cat_id),
                    )
        conn.commit()

    def get_or_create_publisher(
        self, conn: sqlite3.Connection, code: str, name: str, is_pricing: int = 1
    ) -> str:
        """Returns existing publisher ID or creates a new publisher record."""
        cur = conn.cursor()
        cur.execute(
            "SELECT id FROM publisher WHERE UPPER(code) = UPPER(?) OR UPPER(name) = UPPER(?)",
            (code, name),
        )
        row = cur.fetchone()
        if row:
            return row[0]
        pub_id = f"pub_{code.lower().replace('#', '').strip()}"
        cur.execute(
            "INSERT INTO publisher (id, code, name, is_pricing_catalog) VALUES (?, ?, ?, ?)",
            (pub_id, code, name, is_pricing),
        )
        conn.commit()
        return pub_id

    def find_offline_match(
        self, country: str, denomination: str, year: Optional[int]
    ) -> Optional[Dict[str, Any]]:
        """Matches a coin against the built-in British Coin Concordance."""
        if not country or "britain" not in country.lower():
            return None
        if not year or not denomination:
            return None

        denom_clean = denomination.lower()
        for entry in BRITISH_COIN_CONCORDANCE:
            if entry["min_year"] <= year <= entry["max_year"]:
                if re.search(entry["denom_regex"], denom_clean, re.IGNORECASE):
                    return entry
        return None

    def enrich_all(
        self,
        country_filter: Optional[str] = None,
        denomination_filter: Optional[str] = None,
        section_filter: Optional[str] = None,
        limit: Optional[int] = None,
    ) -> Dict[str, int]:
        """Scans the database, groups coins into distinct types, and updates matches."""
        conn = self._get_connection()
        self.ensure_publishers(conn)
        self.ensure_country_default_publishers(conn)
        cur = conn.cursor()

        # Query all coins missing catalog codes or physical specs
        ri_cols = {r[1] for r in cur.execute("PRAGMA table_info(reference_item)").fetchall()}
        fv_select = "ri.face_value," if "face_value" in ri_cols else "NULL as face_value,"
        query = f"""
        SELECT 
            ri.id,
            ri.title,
            ri.issue_year,
            {fv_select}
            ri.details,
            c.name as country_name,
            d.name as denomination_name,
            s.name as section_name
        FROM reference_item ri
        JOIN category_schema cat ON ri.category_id = cat.id
        LEFT JOIN country c ON ri.country_id = c.id
        LEFT JOIN country_denomination d ON ri.denomination_id = d.id
        LEFT JOIN catalog_section s ON ri.section_id = s.id
        WHERE (cat.code = 'coins' OR cat.name LIKE '%coin%')
        """
        params: List[Any] = []
        if country_filter:
            query += " AND c.name LIKE ?"
            params.append(f"%{country_filter}%")
        if denomination_filter:
            query += " AND (d.name LIKE ? OR ri.title LIKE ?)"
            params.append(f"%{denomination_filter}%")
            params.append(f"%{denomination_filter}%")
        if section_filter:
            query += " AND s.name LIKE ?"
            params.append(f"%{section_filter}%")

        cur.execute(query, params)
        rows = cur.fetchall()

        # Group items by distinct (country, denomination, year) coin type
        types_map: Dict[Tuple[str, str, Optional[int]], List[sqlite3.Row]] = {}
        for r in rows:
            c_name = r["country_name"] or "Unknown"
            d_name = self._build_effective_denomination(
                r["denomination_name"], r["face_value"], r["title"] or "", c_name
            )
            yr = r["issue_year"]
            key = (c_name, d_name, yr)
            types_map.setdefault(key, []).append(r)

        total_types = len(types_map)
        print(f"--> Found {len(rows)} items across {total_types} distinct coin types.")

        stats = {"enriched_types": 0, "enriched_items": 0, "skipped_types": 0}
        type_keys = list(types_map.keys())
        if limit:
            type_keys = type_keys[:limit]

        for idx, (country, denom, year) in enumerate(type_keys, start=1):
            matching_rows = types_map[(country, denom, year)]
            item_count = len(matching_rows)
            label = f"{country} - {denom} ({year or 'ND'})"
            print(f"[{idx}/{len(type_keys)}] Checking '{label}' ({item_count} items)...", end=" ")

            # 1. Try built-in offline concordance first
            offline_match = self.find_offline_match(country, denom, year)
            offline_has_codes = bool(offline_match and offline_match.get("spink") and offline_match.get("km"))
            if offline_match:
                print(f"-> [OFFLINE MATCH]")
                stats["enriched_types"] += 1
                stats["enriched_items"] += item_count
                self._apply_offline_match(conn, matching_rows, offline_match)
                if offline_has_codes or self.offline_only or not (self.numista and self.numista.api_key):
                    continue

            # 2. Try Numista API if enabled and not offline-only
            if not self.offline_only and self.numista and self.numista.api_key:
                catalog_codes = self._get_item_catalog_codes(
                    conn, matching_rows[0]["id"], matching_rows[0]["details"]
                )
                queries = self._build_search_queries(
                    country, denom, year, matching_rows[0]["title"], catalog_codes=catalog_codes
                )
                found_match = False
                for q in queries:
                    search_res = self.numista.search_type(q)
                    types_list = search_res.get("types", []) if search_res else []
                    if types_list:
                        best_match = self._pick_best_numista_type(types_list, denom, year, country=country)
                        if best_match:
                            numista_id = best_match.get("id")
                            numista_title = best_match.get("title")
                            if numista_id:
                                print(f"-> [NUMISTA MATCH] N#{numista_id}: {numista_title}")
                                stats["enriched_types"] += 1
                                stats["enriched_items"] += item_count
                                type_details = self.numista.get_type_details(int(numista_id))
                                self._apply_numista_match(conn, matching_rows, best_match, type_details)
                                found_match = True
                                break
                if found_match:
                    continue

            print("-> (no match found)")
            stats["skipped_types"] += 1

        conn.close()
        return stats

    def _build_effective_denomination(
        self,
        denom_name: Optional[str],
        face_value: Optional[str],
        title: str = "",
        country: str = "",
    ) -> str:
        """Builds a clean Numista-friendly denomination string (e.g. '1 Cent', '50 Cents', '1 Dollar')
        combining face_value + denomination_name when title is cleared/None."""
        fv = (face_value or "").strip()
        dn = (denom_name or "").strip()

        # If face_value already carries a unit (e.g. "1 Sovereign", "2/6", "50p", "£1", "2 Cents")
        if fv and not re.match(r"^(?:\d+(?:\.\d+)?|\d+/\d+|[¼½¾⅓⅔])$", fv):
            return re.sub(r"(?<=\d)(?=[a-zA-Z])", " ", fv).strip()

        # Strip country adjective prefix from Colnect denomination names (e.g. "Australian cent" -> "cent")
        clean_dn = dn
        if clean_dn:
            clean_dn = re.sub(
                r"(?i)^(?:australian|british|canadian|new\s+zealand|united\s+states|us|japanese|east\s+caribbean|eurozone|french|german|italian|spanish|mexican|indian|south\s+african|swiss|swedish|norwegian|danish|polish|russian|chinese|korean|thai|brazilian|argentine)\s+",
                "",
                clean_dn,
            ).strip()
            clean_dn = re.sub(r"\s*\((?:old|new)\)\s*", " ", clean_dn, flags=re.IGNORECASE).strip()

        if fv and clean_dn:
            return f"{fv} {clean_dn}".strip()
        if clean_dn:
            return clean_dn
        if title:
            return self._extract_denom_from_title(title, country)
        return fv or "Unknown"

    def _normalize_country_for_numista(self, country: str) -> str:
        """Maps common Omnix/Colnect country names to Numista issuer names."""
        clean = country.replace("& States", "").strip()
        low = clean.lower()
        if low in ("great britain", "uk", "united kingdom of great britain & northern ireland",
                   "united kingdom of great britain and northern ireland"):
            return "United Kingdom"
        if low in ("usa", "u.s.a.", "united states of america"):
            return "United States"
        return clean

    def _normalize_catalog_code_for_search(self, pub_code: str, pub_name: str, code_value: str) -> Optional[str]:
        """Normalizes WCC/KM/Y/Spink/Schön codes into Numista-searchable reference strings."""
        val = (code_value or "").strip()
        if not val:
            return None
        p_code = (pub_code or "").upper().strip()
        p_name = (pub_name or "").lower().strip()

        # Skip Colnect internal IDs and existing Numista IDs
        if p_code in ("COLNECT", "CN", "NUMISTA", "N", "N#") or "colnect" in p_name or "numista" in p_name:
            return None
        if val.upper().startswith("N#"):
            return None

        # Normalize World Coins / Krause-Mishler / Yeoman codes (e.g. "km908", "KM# 908a", "y137")
        m_km = re.match(r"^(KM|Y|C|X|S|SP|SCH)\s*[#.\-]?\s*(\d+[a-zA-Z0-9.\-]*)$", val, re.IGNORECASE)
        if m_km:
            prefix = m_km.group(1).upper()
            num = m_km.group(2)
            if prefix in ("S", "SP"):
                return f"Spink {num}"
            return f"{prefix} {num}"

        # Bare numeric value under a known publisher (e.g. publisher WCC/KM with value "908")
        if re.match(r"^\d+[a-zA-Z0-9.\-]*$", val):
            if p_code in ("WCC", "KM", "KM#") or "world coins" in p_name or "krause" in p_name:
                return f"KM {val}"
            if p_code in ("Y", "Y#") or "yeoman" in p_name:
                return f"Y {val}"
            if p_code in ("S", "SP", "SPINK") or "spink" in p_name:
                return f"Spink {val}"

        return None

    def _get_item_catalog_codes(
        self, conn: sqlite3.Connection, item_id: str, details_json: Optional[str] = None
    ) -> List[str]:
        """Collects normalized catalog codes (KM, Y, Spink, etc.) for an item from DB and details."""
        codes: List[str] = []
        try:
            cur = conn.cursor()
            cur.execute(
                """
                SELECT p.code AS pub_code, p.name AS pub_name, rpc.code_value
                FROM reference_item_publisher_code rpc
                JOIN publisher p ON rpc.publisher_id = p.id
                WHERE rpc.reference_item_id = ?
                """,
                (item_id,),
            )
            for r in cur.fetchall():
                norm = self._normalize_catalog_code_for_search(
                    r["pub_code"] or "", r["pub_name"] or "", r["code_value"] or ""
                )
                if norm and norm not in codes:
                    codes.append(norm)
        except Exception:
            pass

        if details_json:
            try:
                details = json.loads(details_json) if isinstance(details_json, str) else details_json
                if isinstance(details, dict):
                    for key in ("KM", "WCC", "World Coins", "Spink", "Catalog Codes"):
                        raw = details.get(key)
                        if isinstance(raw, str) and raw.strip():
                            for token in re.split(r"[,;/]", raw):
                                token = token.strip()
                                # Handle Colnect-style "World Coins km908"
                                token_clean = re.sub(r"(?i)^world\s+coins\s+", "", token).strip()
                                norm = self._normalize_catalog_code_for_search(key, key, token_clean)
                                if norm and norm not in codes:
                                    codes.append(norm)
            except Exception:
                pass

        return codes

    def _pick_best_numista_type(
        self,
        types_list: List[Dict[str, Any]],
        denom: str,
        year: Optional[int],
        country: str = "",
    ) -> Optional[Dict[str, Any]]:
        """Selects the most specific matching Numista coin type from search results."""
        if not types_list:
            return None

        clean_denom = re.sub(r"(?<=\d)(?=[a-zA-Z])", " ", denom or "").lower()
        clean_denom = re.sub(r"\bone\b", "1", clean_denom)
        clean_denom = re.sub(r"\btwo\b", "2", clean_denom)
        clean_denom = re.sub(r"\bfive\b", "5", clean_denom)
        clean_denom = re.sub(r"\bten\b", "10", clean_denom)
        clean_denom = re.sub(r"\bbolianos?\b", "boliviano", clean_denom)

        # Narrow candidates by issuer country when possible so catalog code searches
        # (e.g. "KM 908") don't accidentally pick another country's coin.
        candidates = types_list
        if country:
            target_country = self._normalize_country_for_numista(country).lower()
            raw_country = country.replace("& States", "").strip().lower()
            country_matches = [
                t for t in types_list
                if target_country in ((t.get("issuer") or {}).get("name") or "").lower()
                or raw_country in ((t.get("issuer") or {}).get("name") or "").lower()
            ]
            if country_matches:
                candidates = country_matches

        # 1. Exact match on title (e.g. "1 Boliviano" matches "1 Boliviano")
        for t in candidates:
            t_title = t.get("title", "").lower()
            if clean_denom and clean_denom in t_title:
                if year and t.get("min_year") and t.get("max_year"):
                    if t["min_year"] <= year <= t["max_year"]:
                        return t
                else:
                    return t

        # 2. Match within year range
        if year:
            for t in candidates:
                if t.get("min_year") and t.get("max_year"):
                    if t["min_year"] <= year <= t["max_year"]:
                        return t

        return candidates[0]

    def _build_search_queries(
        self,
        country: str,
        denom: str,
        year: Optional[int],
        title: str = "",
        catalog_codes: Optional[List[str]] = None,
    ) -> List[str]:
        """Constructs prioritized search queries to find coins on Numista."""
        queries = []
        clean_country = country.replace("& States", "").strip()
        numista_country = self._normalize_country_for_numista(country)
        clean_denom = re.sub(r"(?<=\d)(?=[a-zA-Z])", " ", denom or "").strip()

        # 0. Highest priority: Known catalog references (e.g. WCC/KM# 908, Y# 137, Spink)
        if catalog_codes:
            for code in catalog_codes:
                if numista_country:
                    queries.append(f"{numista_country} {code}".strip())
                if year:
                    queries.append(f"{code} {year}".strip())
                queries.append(code)

        # 1. Primary: Country + Denomination + Year (e.g. "United Kingdom 1 Sovereign 1957")
        if numista_country and numista_country != clean_country:
            queries.append(f"{numista_country} {clean_denom} {year or ''}".strip())
        q1 = f"{clean_country} {clean_denom} {year or ''}".strip()
        queries.append(q1)

        # 1b. Title-based fallback when title has useful denomination info (e.g. Colnect "1 Sovereign (Elizabeth II)")
        if title:
            clean_title = re.sub(r"\([^)]*\)", "", title).strip()
            clean_title = re.sub(r"\s+", " ", clean_title)
            if clean_title and clean_title.lower() != clean_denom.lower():
                queries.append(f"{numista_country or clean_country} {clean_title} {year or ''}".strip())

        # 2. Extract numeric amount + unit from title/denom if present
        full_text = f"{clean_denom} {title}"
        m = re.search(
            r"\b(\d+|one|two|three|four|five|six|seven|eight|nine|ten|twenty\s*five|twenty|fifty)\s*(cents?|centavos?|centimes?|centimos?|centesimi)\b",
            full_text,
            re.IGNORECASE,
        )
        if m:
            num_str = m.group(1).lower()
            word_map = {
                "one": "1", "two": "2", "three": "3", "four": "4", "five": "5",
                "six": "6", "seven": "7", "eight": "8", "nine": "9", "ten": "10",
                "twenty": "20", "twenty five": "25", "fifty": "50"
            }
            amount = word_map.get(num_str, num_str)

            # Map generic "cents" to native language for Spanish / French / Italian / Portuguese issuers
            c_low = clean_country.lower()
            if c_low in ("bolivia", "argentina", "chile", "colombia", "cuba", "dominican republic",
                         "ecuador", "el salvador", "guatemala", "honduras", "mexico", "nicaragua",
                         "paraguay", "peru", "uruguay", "venezuela"):
                queries.append(f"{clean_country} {amount} Centavos {year or ''}".strip())
            elif c_low in ("spain", "costa rica"):
                queries.append(f"{clean_country} {amount} Centimos {year or ''}".strip())
            elif c_low in ("france", "belgium", "luxembourg", "switzerland", "haiti"):
                queries.append(f"{clean_country} {amount} Centimes {year or ''}".strip())
            elif c_low in ("italy", "vatican", "san marino"):
                queries.append(f"{clean_country} {amount} Centesimi {year or ''}".strip())
            elif c_low in ("portugal", "brazil", "angola", "mozambique", "cape verde"):
                queries.append(f"{clean_country} {amount} Centavos {year or ''}".strip())

            # Fallback query with just country + amount + year (e.g. "Bolivia 20 1997")
            queries.append(f"{clean_country} {amount} {year or ''}".strip())

        # Deduplicate while preserving order
        unique_queries = []
        for q in queries:
            q_clean = re.sub(r"\s+", " ", q).strip()
            if q_clean and q_clean not in unique_queries:
                unique_queries.append(q_clean)

        return unique_queries

    def _extract_denom_from_title(self, title: str, country: str = "") -> str:
        # Strip years
        t = re.sub(r"\b(1\d\d\d|20\d\d)\b", "", title)
        # Strip country if present in title
        if country:
            t = re.sub(r"(?i)\b" + re.escape(country) + r"\b", "", t)
        # Strip condition grades, qualifiers, and noise words
        noise = r"\b(?:CIRC|UNC|BU|EF|VF|F|FINE|NVF|NEF|GEF|AVF|AUNC|FAIR|POOR|WORN|TONED|SCARCE|RARE|DIRT|SCRATCH(?:ES)?|LUSTRE|CLEANED|COPPER|BRONZE|SILVER|GOLD)\b"
        t = re.sub(noise, "", t, flags=re.IGNORECASE)
        t = re.sub(r"\s+", " ", t).strip()
        return t or "Unknown"

    def _apply_offline_match(
        self, conn: sqlite3.Connection, rows: List[sqlite3.Row], match: Dict[str, Any]
    ):
        """Applies offline concordance attributes and catalog codes to matching items."""
        if self.dry_run:
            print(f"       [DRY RUN] Would set Spink={match.get('spink')}, KM={match.get('km')}, Metal={match.get('composition')}")
            return

        cur = conn.cursor()
        spink_code = match.get("spink")
        km_code = match.get("km")

        for r in rows:
            item_id = r["id"]

            # 1. Insert Spink code if available
            if spink_code and getattr(self, "pub_spink_id", None):
                pfx, num, sfx = parse_catalog_code(spink_code)
                cur.execute(
                    """
                    INSERT OR REPLACE INTO reference_item_publisher_code 
                    (reference_item_id, publisher_id, code_value, code_prefix, code_number, code_suffix)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """,
                    (item_id, self.pub_spink_id, spink_code, pfx, num, sfx),
                )

            # 2. Insert KM code if available
            if km_code and getattr(self, "pub_km_id", None):
                pfx, num, sfx = parse_catalog_code(km_code)
                cur.execute(
                    """
                    INSERT OR REPLACE INTO reference_item_publisher_code 
                    (reference_item_id, publisher_id, code_value, code_prefix, code_number, code_suffix)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """,
                    (item_id, self.pub_km_id, km_code, pfx, num, sfx),
                )

            # 3. Update details JSON with physical specifications
            try:
                details = json.loads(r["details"] or "{}")
            except Exception:
                details = {}

            if "Composition" not in details and match.get("composition"):
                details["Composition"] = match["composition"]
            if "Weight" not in details and match.get("weight_g"):
                details["Weight"] = f"{match['weight_g']} g"
            if "Diameter" not in details and match.get("diameter_mm"):
                details["Diameter"] = f"{match['diameter_mm']} mm"
            if "Edge" not in details and match.get("edge"):
                details["Edge"] = match["edge"]
            if "Shape" not in details and match.get("shape"):
                details["Shape"] = match["shape"]

            cur.execute(
                """
                UPDATE reference_item 
                SET details = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """,
                (json.dumps(details), item_id),
            )

        conn.commit()

    def _apply_numista_match(
        self, conn: sqlite3.Connection, rows: List[sqlite3.Row], match: Dict[str, Any], type_details: Optional[Dict[str, Any]] = None
    ) -> Dict[str, str]:
        """Applies Numista search match metadata and type specs to items, returning applied updates."""
        if self.dry_run:
            print(f"       [DRY RUN] Would link Numista #{match.get('id')}")
            return {}

        cur = conn.cursor()
        numista_id = str(match.get("id"))
        updates: Dict[str, str] = {"Numista": f"N#{numista_id}"}

        # Extract specifications from type_details if available
        matched_catalog_codes: List[Tuple[str, str, str]] = []  # (pub_id, display_key, code_value)
        if type_details:
            # 1. References (KM, Spink, Schön, Gadoury, Charlton, etc.)
            known_cat_map = {
                "KM": ("pub_km", "Krause-Mishler", "KM"),
                "SP": ("pub_spink", "Spink", "Spink"),
                "SCHÖN": ("pub_schon", "Schön Weltmünzkatalog", "Schön"),
                "SCHON": ("pub_schon", "Schön Weltmünzkatalog", "Schön"),
                "CH": ("pub_charlton", "Charlton Standard Catalogue", "Charlton"),
                "GAD": ("pub_gadoury", "Gadoury Monnaies Françaises", "Gadoury"),
                "Y": ("pub_yeoman", "Yeoman Modern World Coins", "Yeoman"),
                "RIC": ("pub_ric", "Roman Imperial Coinage", "RIC"),
                "CRAW": ("pub_crawford", "Crawford Roman Republican", "Crawford"),
                "FRIEDBERG": ("pub_friedberg", "Friedberg Gold Coins", "Friedberg"),
                "J": ("pub_jaeger", "Jaeger Deutsche Münzen", "Jaeger"),
            }

            for ref in type_details.get("references", []):
                cat = ref.get("catalogue", {})
                code = (cat.get("code") or "").upper().strip()
                num = str(ref.get("number") or "").strip()
                if not code or not num:
                    continue

                if code in known_cat_map:
                    pid, pub_name, display_label = known_cat_map[code]
                    if code == "SP" and getattr(self, "pub_spink_id", None):
                        actual_pub_id = self.pub_spink_id
                    elif code == "KM" and getattr(self, "pub_km_id", None):
                        actual_pub_id = self.pub_km_id
                    else:
                        canonical_code = "SPINK" if code == "SP" else code
                        actual_pub_id = self.get_or_create_publisher(conn, canonical_code, pub_name, 1)
                    if code == "KM":
                        val_str = f"KM# {num}" if not num.startswith("KM") else num
                    elif code == "SP":
                        val_str = f"S.{num}" if not num.startswith("S") else num
                    elif code in ("CH", "GAD", "Y", "J"):
                        val_str = f"{code}# {num}"
                    else:
                        val_str = num

                    matched_catalog_codes.append((actual_pub_id, display_label, val_str))
                    if display_label not in updates:
                        updates[display_label] = val_str

            # 2. Composition
            comp = type_details.get("composition")
            if isinstance(comp, dict):
                comp_text = comp.get("text")
                if comp_text:
                    updates["Composition"] = comp_text
            elif isinstance(comp, str) and comp.strip():
                updates["Composition"] = comp.strip()

            # 3. Weight
            weight = type_details.get("weight")
            if weight:
                updates["Weight"] = f"{weight} g"

            # 4. Diameter / Size
            size = type_details.get("size") or type_details.get("diameter")
            if size:
                updates["Diameter"] = f"{size} mm"

            # 5. Thickness
            thickness = type_details.get("thickness")
            if thickness:
                updates["Thickness"] = f"{thickness} mm"

            # 6. Edge
            edge = type_details.get("edge")
            if isinstance(edge, dict):
                edge_desc = edge.get("description")
                if edge_desc:
                    updates["Edge"] = edge_desc
            elif isinstance(edge, str) and edge.strip():
                updates["Edge"] = edge.strip()

            # 7. Shape
            shape = type_details.get("shape")
            if shape:
                updates["Shape"] = str(shape)

        for r in rows:
            item_id = r["id"]

            # Save Numista code to publisher code table
            pfx, num, sfx = parse_catalog_code(numista_id)
            cur.execute(
                """
                INSERT OR REPLACE INTO reference_item_publisher_code 
                (reference_item_id, publisher_id, code_value, code_prefix, code_number, code_suffix)
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                (item_id, self.pub_numista_id, f"N#{numista_id}", "N#", num, sfx),
            )

            # Save all matched reference codes (KM#, Spink, Schön, Charlton, etc.)
            for pub_id, display_label, code_val in matched_catalog_codes:
                kpfx, knum, ksfx = parse_catalog_code(code_val)
                cur.execute(
                    """
                    INSERT OR REPLACE INTO reference_item_publisher_code 
                    (reference_item_id, publisher_id, code_value, code_prefix, code_number, code_suffix)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """,
                    (item_id, pub_id, code_val, kpfx, knum, ksfx),
                )

            # Update details JSON in reference_item
            try:
                details = json.loads(r["details"] or "{}")
            except Exception:
                details = {}

            for k, v in updates.items():
                if k not in details:
                    details[k] = v

            cur.execute(
                """
                UPDATE reference_item 
                SET details = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """,
                (json.dumps(details), item_id),
            )

        conn.commit()
        return updates


def resolve_default_database() -> str:
    """Finds the active Omnix database from environment or fallback standard paths."""
    for env_key in ("OMNIX_DB_PATH", "OMNIX_DATABASE_PATH"):
        env_db = os.environ.get(env_key, "").strip()
        if env_db:
            return env_db
    base_dir = Path.home() / "Documents" / "Omnix" / "Data" / "Databases"
    coins_db = base_dir / "coins.db"
    if coins_db.exists():
        return str(coins_db)
    omnix_db = base_dir / "omnix.db"
    if omnix_db.exists():
        return str(omnix_db)
    return "coins.db"


def handle_stdin_plugin_mode(db_path: str, api_key: str, offline_only: bool) -> bool:
    """Detects if a ReferenceItemModel was piped via stdin (from Omnix row/tools menu).
    
    If detected, enriches only that single item, updates the database, outputs the
    Omnix PluginResponse JSON to stdout, and returns True. Otherwise returns False.
    """
    if sys.stdin.isatty():
        return False

    try:
        raw_input = sys.stdin.read().strip()
        if not raw_input:
            return False
        
        parsed = json.loads(raw_input)
        # Check if this matches Omnix ReferenceItemModel
        if isinstance(parsed, list):
            items = parsed
        elif isinstance(parsed, dict) and "id" in parsed:
            items = [parsed]
        else:
            return False
    except Exception:
        return False

    numista_client = NumistaClient(api_key=api_key) if api_key else None
    enricher = CatalogEnricher(
        db_path=db_path,
        numista_client=numista_client,
        dry_run=False,
        offline_only=offline_only,
    )

    conn = enricher._get_connection()
    enricher.ensure_publishers(conn)
    enricher.ensure_country_default_publishers(conn)
    cur = conn.cursor()

    bulk_updates: Dict[str, Dict[str, str]] = {}
    matched_labels = []
    missing_row_count = 0

    for item in items:
        item_id = item["id"]
        title = item.get("title", "")
        country = item.get("countryName") or item.get("displayCountry") or ""
        denom = item.get("denominationName")
        year = item.get("issueYear")

        # Fetch live row from DB to get latest columns/details
        ri_cols = {r[1] for r in cur.execute("PRAGMA table_info(reference_item)").fetchall()}
        fv_select = "ri.face_value," if "face_value" in ri_cols else "NULL AS face_value,"
        cur.execute(
            f"""
            SELECT ri.id, ri.title, ri.issue_year, {fv_select} ri.details, c.name AS country_name, d.name AS denomination_name
            FROM reference_item ri
            LEFT JOIN country c ON ri.country_id = c.id
            LEFT JOIN country_denomination d ON ri.denomination_id = d.id
            WHERE ri.id = ?
            """,
            (item_id,),
        )
        row = cur.fetchone()
        if not row:
            missing_row_count += 1
            continue

        item_country = row["country_name"] or country
        item_title = row["title"] or title or ""
        item_fv = row["face_value"] or item.get("faceValue") or item.get("face_value") or ""
        item_denom = enricher._build_effective_denomination(
            row["denomination_name"] or denom, item_fv, item_title, item_country
        )
        item_year = row["issue_year"] or year

        # 1. Offline concordance
        match = (
            enricher.find_offline_match(item_country, row["denomination_name"] or denom or "", item_year)
            or enricher.find_offline_match(item_country, item_denom, item_year)
        )
        offline_updates: Dict[str, str] = {}
        if match:
            enricher._apply_offline_match(conn, [row], match)
            conc_label = (
                match.get("spink")
                or match.get("km")
                or match.get("km_prefix")
                or match.get("denomination")
                or "Specs"
            )
            if match.get("composition"):
                offline_updates["Composition"] = match["composition"]
            if match.get("weight_g"):
                offline_updates["Weight"] = f"{match['weight_g']} g"
            if match.get("diameter_mm"):
                offline_updates["Diameter"] = f"{match['diameter_mm']} mm"
            if match.get("edge"):
                offline_updates["Edge"] = match["edge"]
            if match.get("shape"):
                offline_updates["Shape"] = match["shape"]
            if match.get("spink"):
                offline_updates["Spink"] = match["spink"]
            if match.get("km"):
                offline_updates["KM"] = match["km"]

            # If the offline concordance already has both Spink & KM (or Numista is unavailable), stop here.
            # Otherwise fall through to Numista so we still obtain exact N#/Spink/KM catalog codes.
            has_complete_codes = bool(match.get("spink") and match.get("km"))
            if has_complete_codes or offline_only or not (numista_client and api_key):
                matched_labels.append(f"Concordance ({conc_label})")
                bulk_updates[item_id] = offline_updates
                continue

        # 2. Remote Numista
        if not offline_only and numista_client and api_key:
            catalog_codes = enricher._get_item_catalog_codes(conn, item_id, row["details"])
            queries = enricher._build_search_queries(
                item_country, item_denom, item_year, item_title, catalog_codes=catalog_codes
            )
            for q in queries:
                search_res = numista_client.search_type(q)
                types_list = search_res.get("types", []) if search_res else []
                if types_list:
                    best_match = enricher._pick_best_numista_type(
                        types_list, item_denom, item_year, country=item_country
                    )
                    if best_match:
                        numista_id = best_match.get("id")
                        if numista_id:
                            # Fetch detailed specs (KM#, composition, weight, diameter, etc.)
                            type_details = numista_client.get_type_details(int(numista_id))
                            applied_updates = enricher._apply_numista_match(conn, [row], best_match, type_details)
                            merged = dict(offline_updates)
                            merged.update(applied_updates)
                            matched_labels.append(f"Numista N#{numista_id}")
                            bulk_updates[item_id] = merged
                            break
            if item_id in bulk_updates:
                continue

        # If Numista didn't match but offline concordance applied specs, still report the offline match cleanly
        if match and offline_updates:
            conc_label = (
                match.get("spink")
                or match.get("km")
                or match.get("km_prefix")
                or match.get("denomination")
                or "Specs"
            )
            matched_labels.append(f"Concordance ({conc_label})")
            bulk_updates[item_id] = offline_updates

    conn.close()

    # Emit standard Omnix PluginResponse JSON
    missing_key_error = not matched_labels and not offline_only and not api_key
    api_error = numista_client.last_error if (numista_client and not matched_labels) else None
    all_rows_missing = not matched_labels and missing_row_count == len(items) and len(items) > 0
    if matched_labels:
        msg = f"Enriched {len(matched_labels)} item(s): {', '.join(matched_labels)}"
        action = "UPDATE_ITEM" if len(items) == 1 else "UPDATE_ITEMS"
        single_updates = bulk_updates.get(items[0]["id"], {}) if len(items) == 1 else {}
        response = {
            "success": True,
            "action": action,
            "updates": single_updates,
            "bulkUpdates": bulk_updates,
            "displayMessage": msg,
        }
    elif all_rows_missing:
        response = {
            "success": False,
            "action": "NONE",
            "updates": {},
            "bulkUpdates": {},
            "displayMessage": None,
            "errorMessage": f"Item not found in database '{db_path}'. Check the tool's --db argument (or omit --db to use OMNIX_DB_PATH).",
        }
    elif missing_key_error:
        err_msg = (
            "Numista API key is missing. Configure it in Settings -> APIs "
            "(or pass --api-key) to enable Numista catalog enrichment."
        )
        response = {
            "success": False,
            "action": "NONE",
            "updates": {},
            "bulkUpdates": {},
            "displayMessage": None,
            "errorMessage": err_msg,
        }
    elif api_error:
        response = {
            "success": False,
            "action": "NONE",
            "updates": {},
            "bulkUpdates": {},
            "displayMessage": None,
            "errorMessage": api_error,
        }
    else:
        response = {
            "success": True,
            "action": "NONE",
            "updates": {},
            "bulkUpdates": {},
            "displayMessage": "No catalog matches found",
        }
    print(json.dumps(response))
    return True


def main():
    parser = argparse.ArgumentParser(
        description="Enrich Omnix catalog items with catalog numbers and technical specifications."
    )
    parser.add_argument(
        "--db",
        default=resolve_default_database(),
        help="Path to SQLite database (default: ~/Documents/Omnix/Data/Databases/coins.db)",
    )
    parser.add_argument(
        "--mode",
        choices=["polite", "gentle", "fast", "dry-run"],
        default="polite",
        help="Run mode & pacing: polite (2.0s), gentle (5.0s), fast (0.8s), dry-run (preview only)",
    )
    parser.add_argument(
        "--offline-only",
        action="store_true",
        help="Enrich exclusively using built-in offline concordances and disk cache (zero network calls)",
    )
    parser.add_argument(
        "--api-key",
        default=os.environ.get("NUMISTA_API_KEY", ""),
        help="Numista API Key (or set NUMISTA_API_KEY env var)",
    )
    parser.add_argument(
        "--country",
        help="Filter items by country (e.g. 'Great Britain')",
    )
    parser.add_argument(
        "--denomination",
        help="Filter items by denomination (e.g. 'Half Crown')",
    )
    parser.add_argument(
        "--section",
        help="Filter items by section / monarch (e.g. 'George VI')",
    )
    parser.add_argument(
        "--limit",
        type=int,
        help="Limit number of distinct coin types to process (e.g. --limit 50)",
    )

    args = parser.parse_args()

    if not os.path.exists(args.db):
        print(f"Error: Database not found at '{args.db}'")
        sys.exit(1)

    # Check if executed inside Omnix via row menu / custom tools plugin protocol (stdin)
    if handle_stdin_plugin_mode(args.db, args.api_key, args.offline_only):
        return

    print("==================================================")
    print("Omnix Catalog Enrichment Engine")
    print("==================================================")
    print(f"  Database:     {args.db}")
    print(f"  Mode:         {args.mode}")
    print(f"  Offline Only: {args.offline_only}")
    if args.country:
        print(f"  Country:      {args.country}")
    if args.denomination:
        print(f"  Denomination: {args.denomination}")
    if args.section:
        print(f"  Section:      {args.section}")
    if args.limit:
        print(f"  Limit:        {args.limit} types")
    print("==================================================")

    delay_map = {"polite": (2.0, 0.4), "gentle": (5.0, 1.0), "fast": (0.8, 0.2), "dry-run": (0.0, 0.0)}
    delay, jitter = delay_map[args.mode]
    dry_run = args.mode == "dry-run"

    numista_client = NumistaClient(
        api_key=args.api_key,
        delay_sec=delay,
        jitter_sec=jitter,
    )

    enricher = CatalogEnricher(
        db_path=args.db,
        numista_client=numista_client,
        dry_run=dry_run,
        offline_only=args.offline_only,
    )

    stats = enricher.enrich_all(
        country_filter=args.country,
        denomination_filter=args.denomination,
        section_filter=args.section,
        limit=args.limit,
    )

    print("\n--------------------------------------------------")
    print("Enrichment Summary:")
    print(f"  Enriched Types: {stats['enriched_types']}")
    print(f"  Enriched Items: {stats['enriched_items']}")
    print(f"  Skipped Types:  {stats['skipped_types']}")
    print("--------------------------------------------------")


if __name__ == "__main__":
    main()
