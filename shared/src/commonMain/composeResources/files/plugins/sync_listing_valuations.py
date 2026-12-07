#!/usr/bin/env python3
"""
Omnix Listing-to-Valuation Sync Plugin

Copies active Storefront listing asking prices (`inventory_item_storefront.asking_price`)
into inventory `current_value` (`inventory_item_financial`) and appends an auditable entry
to `inventory_item_valuation_history`.

By default:
- Only fills items where `current_value` is NULL (use `--overwrite` to update existing values).
- Always skips locked items (`valuation_locked = 1`) unless `--include-locked` is passed.
- Multiplies asking price by `--multiplier` (default `1.0`, e.g. `0.85` for net-of-fees valuation).
- When invoked from Omnix UI with selected reference item(s) on stdin, scopes to inventory
  copies of those reference items; pass `--all` (or omit stdin) to process the whole database.

Usage in Omnix Settings -> Tools -> Install Built-in Plugin:
- Executable: python3
- Arguments:  sync_listing_valuations.py
  (or e.g.:   sync_listing_valuations.py --all --multiplier 0.85 --overwrite)
"""

import argparse
import datetime
import json
import os
import sqlite3
import sys
import uuid
from pathlib import Path
from typing import Dict, List, Optional, Sequence, Set, Tuple

ACTIVE_INVENTORY_STATUSES = ("OWNED", "FOR_SALE", "IN_TRANSIT")
DEFAULT_LISTING_STATUSES = ("ACTIVE", "RESERVED", "QUEUED", "DRAFT")


def parse_args(argv: Sequence[str]) -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Sync Storefront listing asking prices to inventory current valuations."
    )
    parser.add_argument(
        "--db",
        dest="db_path",
        default=None,
        help="Path to the Omnix SQLite database (defaults to OMNIX_DB_PATH or trailing .db arg).",
    )
    parser.add_argument(
        "--multiplier",
        type=float,
        default=1.0,
        help="Multiplier applied to asking_price (default 1.0; e.g. 0.85 for net-of-fees).",
    )
    parser.add_argument(
        "--statuses",
        default=",".join(DEFAULT_LISTING_STATUSES),
        help="Comma-separated listing statuses to include (default: ACTIVE,RESERVED,QUEUED,DRAFT).",
    )
    parser.add_argument(
        "--overwrite",
        action="store_true",
        help="Overwrite existing unlocked current_value entries (default: fill NULL only).",
    )
    parser.add_argument(
        "--include-locked",
        action="store_true",
        help="Also update items with valuation_locked = 1 (default: skip locked items).",
    )
    parser.add_argument(
        "--lock",
        action="store_true",
        help="Set valuation_locked = 1 on items updated by this plugin.",
    )
    parser.add_argument(
        "--all",
        dest="process_all",
        action="store_true",
        help="Process all eligible inventory items in the database even if stdin provides a selection.",
    )
    parser.add_argument(
        "--dry-run",
        action="store_true",
        help="Preview how many items would be updated without writing to the database.",
    )
    parser.add_argument(
        "positional",
        nargs="*",
        help="Optional positional arguments (e.g. database path appended by Omnix).",
    )
    return parser.parse_args(argv)


def resolve_db_path(args: argparse.Namespace) -> Optional[str]:
    candidates: List[str] = []
    if args.db_path and args.db_path.strip() and args.db_path.strip() != "{db_path}":
        candidates.append(args.db_path.strip())
    for env_key in ("OMNIX_DB_PATH", "OMNIX_DATABASE_PATH"):
        env_val = os.environ.get(env_key)
        if env_val and env_val.strip():
            candidates.append(env_val.strip())
    for candidate in reversed(args.positional or []):
        if candidate.endswith((".db", ".sqlite")) or os.path.isfile(candidate):
            candidates.append(candidate)

    for cand in candidates:
        expanded = Path(os.path.expanduser(cand))
        if expanded.is_file():
            return str(expanded)

    # Fallback: check canonical Omnix desktop workspace database locations
    home = Path.home()
    script_dir = Path(__file__).resolve().parent
    default_paths = [
        home / "Documents" / "Omnix" / "Data" / "Databases" / "omnix.db",
        script_dir.parent.parent / "Data" / "Databases" / "omnix.db",
        home / "Documents" / "Omnix" / "omnix.db",
        home / ".local" / "share" / "omnix" / "omnix.db",
        Path.cwd() / "omnix.db",
        Path.cwd() / "desktopApp" / "omnix.db",
        Path.cwd() / "desktopApp" / "run" / "omnix.db",
    ]
    for p in default_paths:
        if p.is_file():
            return str(p)

    # Finally, pick the most recently modified .db/.sqlite in ~/Documents/Omnix/Data/Databases
    databases_dir = home / "Documents" / "Omnix" / "Data" / "Databases"
    if databases_dir.is_dir():
        db_files = [
            f for f in databases_dir.iterdir()
            if f.suffix.lower() in (".db", ".sqlite") and f.is_file()
        ]
        if db_files:
            db_files.sort(key=lambda f: f.stat().st_mtime, reverse=True)
            return str(db_files[0])

    return args.db_path or os.environ.get("OMNIX_DB_PATH")


def read_stdin_reference_ids() -> Set[str]:
    if sys.stdin is None or sys.stdin.isatty():
        return set()
    raw = sys.stdin.read().strip()
    if not raw:
        return set()
    try:
        parsed = json.loads(raw)
    except json.JSONDecodeError:
        return set()

    items = [parsed] if isinstance(parsed, dict) else (parsed if isinstance(parsed, list) else [])
    ref_ids: Set[str] = set()
    for item in items:
        if not isinstance(item, dict):
            continue
        ref_id = item.get("referenceItemId") or item.get("id")
        if isinstance(ref_id, str) and ref_id.strip():
            ref_ids.add(ref_id.strip())
    return ref_ids


def sync_listing_valuations(
    db_path: str,
    reference_item_ids: Optional[Set[str]] = None,
    multiplier: float = 1.0,
    listing_statuses: Sequence[str] = DEFAULT_LISTING_STATUSES,
    overwrite: bool = False,
    include_locked: bool = False,
    lock_updated: bool = False,
    dry_run: bool = False,
    today_iso: Optional[str] = None,
) -> Dict[str, object]:
    if multiplier <= 0:
        raise ValueError("Multiplier must be greater than 0")

    clean_statuses = [s.strip().upper() for s in listing_statuses if s.strip()]
    if not clean_statuses:
        clean_statuses = list(DEFAULT_LISTING_STATUSES)

    today = today_iso or datetime.date.today().isoformat()
    today_num = int(today.replace("-", "")[:8])

    conn = sqlite3.connect(db_path, timeout=15.0)
    conn.row_factory = sqlite3.Row
    try:
        conn.execute("PRAGMA foreign_keys = ON")

        status_placeholders = ",".join("?" for _ in clean_statuses)
        inv_status_placeholders = ",".join("?" for _ in ACTIVE_INVENTORY_STATUSES)

        query = f"""
            SELECT
                i.id AS inventory_item_id,
                i.reference_item_id AS reference_item_id,
                s.asking_price AS asking_price,
                s.currency AS listing_currency,
                s.listing_status AS listing_status,
                s.sku AS sku,
                f.inventory_item_id AS has_financial_row,
                f.currency AS fin_currency,
                f.current_value AS current_value,
                COALESCE(f.valuation_locked, 0) AS valuation_locked
            FROM inventory_item i
            INNER JOIN inventory_item_storefront s
                ON s.inventory_item_id = i.id
            LEFT JOIN inventory_item_financial f
                ON f.inventory_item_id = i.id
            WHERE i.status IN ({inv_status_placeholders})
              AND s.listing_status IN ({status_placeholders})
              AND s.asking_price IS NOT NULL
              AND s.asking_price > 0
        """
        params: List[object] = list(ACTIVE_INVENTORY_STATUSES) + clean_statuses

        if reference_item_ids:
            ref_list = sorted(reference_item_ids)
            ref_placeholders = ",".join("?" for _ in ref_list)
            query += f" AND i.reference_item_id IN ({ref_placeholders})"
            params.extend(ref_list)

        rows = conn.execute(query, params).fetchall()

        updated_count = 0
        skipped_locked = 0
        skipped_existing = 0
        skipped_unchanged = 0
        changes: List[Dict[str, object]] = []

        for row in rows:
            inv_id = row["inventory_item_id"]
            asking_price = float(row["asking_price"])
            listing_currency = (row["listing_currency"] or "GBP").strip().upper()
            sku = row["sku"]
            has_fin = row["has_financial_row"] is not None
            current_val = row["current_value"]
            is_locked = int(row["valuation_locked"] or 0) == 1

            if is_locked and not include_locked:
                skipped_locked += 1
                continue

            if current_val is not None and not overwrite:
                skipped_existing += 1
                continue

            target_value = round(asking_price * multiplier, 2)
            if current_val is not None and abs(float(current_val) - target_value) < 0.005:
                skipped_unchanged += 1
                continue

            target_currency = (row["fin_currency"] or listing_currency).strip().upper()
            if not has_fin:
                # Ensure currency exists in currency_rate; fallback to listing_currency if present
                exists = conn.execute(
                    "SELECT 1 FROM currency_rate WHERE code = ?", (target_currency,)
                ).fetchone()
                if not exists:
                    fallback = conn.execute(
                        "SELECT code FROM currency_rate ORDER BY is_base DESC LIMIT 1"
                    ).fetchone()
                    if fallback:
                        target_currency = fallback["code"]

            new_locked = 1 if (lock_updated or is_locked) else 0
            sku_note = f" (SKU {sku})" if sku else ""
            mult_note = f" × {multiplier:.2f}" if abs(multiplier - 1.0) >= 0.0001 else ""
            note = f"Synced from listing asking price{sku_note}{mult_note}"

            changes.append(
                {
                    "inventory_item_id": inv_id,
                    "old_value": current_val,
                    "new_value": target_value,
                    "currency": target_currency,
                    "sku": sku,
                }
            )

            if not dry_run:
                if has_fin:
                    conn.execute(
                        """
                        UPDATE inventory_item_financial
                        SET current_value = ?,
                            valuation_basis = 'MANUAL',
                            valuation_reviewed_at = ?,
                            valuation_locked = ?
                        WHERE inventory_item_id = ?
                        """,
                        (target_value, today, new_locked, inv_id),
                    )
                else:
                    conn.execute(
                        """
                        INSERT INTO inventory_item_financial (
                            inventory_item_id, currency, current_value,
                            valuation_basis, valuation_reviewed_at, valuation_locked
                        ) VALUES (?, ?, ?, 'MANUAL', ?, ?)
                        """,
                        (inv_id, target_currency, target_value, today, new_locked),
                    )

                conn.execute(
                    """
                    INSERT INTO inventory_item_valuation_history (
                        id, inventory_item_id, valuation_date, valuation_date_num,
                        value, currency, valuation_type, notes
                    ) VALUES (?, ?, ?, ?, ?, ?, 'MANUAL', ?)
                    """,
                    (
                        str(uuid.uuid4()),
                        inv_id,
                        today,
                        today_num,
                        target_value,
                        target_currency,
                        note,
                    ),
                )

            updated_count += 1

        if not dry_run:
            conn.commit()

        return {
            "db_name": os.path.basename(db_path),
            "scope": f"{len(reference_item_ids)} selected" if reference_item_ids else "all",
            "scanned": len(rows),
            "updated": updated_count,
            "skipped_locked": skipped_locked,
            "skipped_existing": skipped_existing,
            "skipped_unchanged": skipped_unchanged,
            "dry_run": dry_run,
            "changes": changes,
        }
    finally:
        conn.close()


def format_summary(stats: Dict[str, object]) -> str:
    verb = "Would sync" if stats["dry_run"] else "Synced"
    details = [f"db: {stats.get('db_name', '?')}", f"scope: {stats.get('scope', 'all')}", f"scanned {stats['scanned']}"]
    if stats["skipped_locked"]:
        details.append(f"{stats['skipped_locked']} locked")
    if stats["skipped_existing"]:
        details.append(f"{stats['skipped_existing']} already valued")
    if stats["skipped_unchanged"]:
        details.append(f"{stats['skipped_unchanged']} unchanged")
    msg = f"{verb} {stats['updated']} item(s) from listing asking prices ({', '.join(details)})."
    if stats["scanned"] == 0 and stats.get("scope") != "all":
        msg += " Tip: add --all to tool arguments to scan the entire database."
    return msg


def main(argv: Optional[Sequence[str]] = None) -> int:
    try:
        args = parse_args(sys.argv[1:] if argv is None else argv)
        db_path = resolve_db_path(args)
        if not db_path or not os.path.isfile(db_path):
            print(
                json.dumps(
                    {
                        "success": False,
                        "errorMessage": f"Omnix database not found: {db_path or '(not provided)'}",
                    }
                )
            )
            return 1

        ref_ids = None if args.process_all else (read_stdin_reference_ids() or None)
        statuses = [s.strip() for s in args.statuses.split(",") if s.strip()]

        stats = sync_listing_valuations(
            db_path=db_path,
            reference_item_ids=ref_ids,
            multiplier=args.multiplier,
            listing_statuses=statuses,
            overwrite=args.overwrite,
            include_locked=args.include_locked,
            lock_updated=args.lock,
            dry_run=args.dry_run,
        )

        print(
            json.dumps(
                {
                    "success": True,
                    "action": "NONE",
                    "displayMessage": format_summary(stats),
                    "stats": {k: v for k, v in stats.items() if k != "changes"},
                }
            )
        )
        return 0
    except Exception as exc:
        print(json.dumps({"success": False, "errorMessage": str(exc)}))
        return 1


if __name__ == "__main__":
    sys.exit(main())
