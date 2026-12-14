#!/usr/bin/env python3
"""
Omnix Image Disk Exporter Plugin

Exports images stored in the Omnix SQLite database to an external filesystem directory
using their original filenames (e.g. <source>-<source_ref>-<colnect_filename>.<ext>).

Key Features:
1. Reactive Hook Support: Triggered automatically by Omnix on `ON_IMAGE_CHANGED`
   to mirror newly clipped or updated images immediately to disk.
2. Batch Mode: Pass `--all` to export all images across the entire catalog.
3. Content Hash Verification:
   - If the destination file already exists with an identical SHA-256 hash, write is skipped (noop).
   - If the file exists with a DIFFERENT hash, handles conflict according to `--conflict`:
     * `overwrite`: Replaces the file on disk with the new image version.
     * `backup`: Renames the existing file with a hash suffix (e.g. `stem_backup_a1b2c3d4.ext`)
       before writing the new image.
     * `skip`: Keeps the existing disk file untouched and skips writing.
"""

import os
import re
import sys
import sqlite3
import hashlib
import json
import argparse
from pathlib import Path
from typing import Dict, Optional, List, Tuple


def calculate_sha256(data: bytes) -> str:
    """Computes the lowercase hexadecimal SHA-256 hash of byte data."""
    return hashlib.sha256(data).hexdigest().lower()


def calculate_file_sha256(file_path: Path) -> Optional[str]:
    """Computes the SHA-256 hash of an existing file on disk."""
    if not file_path.is_file():
        return None
    hasher = hashlib.sha256()
    with open(file_path, "rb") as f:
        while chunk := f.read(65536):
            hasher.update(chunk)
    return hasher.hexdigest().lower()


def export_single_image(
    export_dir: Path,
    filename: str,
    image_bytes: bytes,
    db_hash: str,
    conflict_mode: str,
    verbose: bool = False,
) -> str:
    """
    Exports a single image to export_dir with hash check and conflict resolution.
    Returns a status string: 'CREATED', 'IDENTICAL', 'OVERWRITTEN', 'BACKED_UP', or 'SKIPPED'.
    """
    dest_path = export_dir / filename
    norm_db_hash = db_hash.lower()

    if dest_path.exists():
        existing_hash = calculate_file_sha256(dest_path)
        if existing_hash == norm_db_hash:
            if verbose:
                print(f"[SKIP] '{filename}' already exists with identical content.")
            return "IDENTICAL"

        # Content differs!
        if conflict_mode == "skip":
            print(f"[CONFLICT-SKIP] '{filename}' exists with different hash. Skipping write.")
            return "SKIPPED"
        elif conflict_mode == "backup":
            short_hash = existing_hash[:8] if existing_hash else "old"
            backup_name = f"{dest_path.stem}_backup_{short_hash}{dest_path.suffix}"
            backup_path = export_dir / backup_name
            # If backup path also exists, append counter
            counter = 1
            while backup_path.exists():
                backup_name = f"{dest_path.stem}_backup_{short_hash}_{counter}{dest_path.suffix}"
                backup_path = export_dir / backup_name
                counter += 1

            dest_path.rename(backup_path)
            print(f"[BACKUP] Renamed existing '{filename}' -> '{backup_name}' (hash mismatch)")

            dest_path.write_bytes(image_bytes)
            print(f"[WRITE] Saved updated image to '{filename}'")
            return "BACKED_UP"
        else:  # overwrite
            dest_path.write_bytes(image_bytes)
            print(f"[OVERWRITE] Updated '{filename}' with new version (hash mismatch)")
            return "OVERWRITTEN"
    else:
        dest_path.write_bytes(image_bytes)
        print(f"[NEW] Exported '{filename}'")
        return "CREATED"


def resolve_database_path(args_db: Optional[str], positional_args: List[str]) -> Optional[Path]:
    """Resolves SQLite database path from CLI flags, positional args, environment, or default workspace directories."""
    candidates = []
    if args_db:
        candidates.append(args_db)

    # Omnix passes dbPath as the last positional argument when dispatching hooks
    for arg in reversed(positional_args):
        if arg.endswith((".db", ".sqlite")) or os.path.isfile(arg):
            candidates.append(arg)
            break

    # Environment variables
    for env_key in ("OMNIX_DB_PATH", "OMNIX_DATABASE_PATH"):
        env_val = os.environ.get(env_key)
        if env_val:
            candidates.append(env_val)

    for cand in candidates:
        expanded = Path(os.path.expanduser(cand))
        if expanded.is_file():
            return expanded

    # Canonical Omnix desktop workspace database paths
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
            return p

    # Check if any .db or .sqlite exists in ~/Documents/Omnix/Data/Databases (sort newest first)
    databases_dir = home / "Documents" / "Omnix" / "Data" / "Databases"
    if databases_dir.is_dir():
        db_files = [f for f in databases_dir.iterdir() if f.suffix.lower() in (".db", ".sqlite") and f.is_file()]
        if db_files:
            db_files.sort(key=lambda f: f.stat().st_mtime, reverse=True)
            return db_files[0]

    return None


def detect_extension(data: bytes, existing_name: str) -> str:
    """Detects image file extension from filename or binary signature."""
    ext = Path(existing_name or "").suffix.lower()
    if ext in (".jpg", ".jpeg", ".png", ".webp", ".gif"):
        return ext
    if data.startswith(b"\xff\xd8\xff"):
        return ".jpg"
    elif data.startswith(b"\x89PNG\r\n\x1a\n"):
        return ".png"
    elif data.startswith(b"RIFF") and len(data) >= 12 and data[8:12] == b"WEBP":
        return ".webp"
    return ".jpg"


def format_export_filename(
    raw_filename: Optional[str],
    source_name: Optional[str],
    source_ref: Optional[str],
    image_bytes: bytes,
    item_id: Optional[str] = None,
) -> str:
    """
    Formats the export filename to match Omnix's Bulk Image Import standard:
    <source_name>-<source_ref>-<descriptive_name>.<ext>

    Always guarantees that when source_name and source_ref are known, the exported
    filename starts with `<source_name>-<source_ref>` (stripping stale `omnix-<uuid>-`
    or mismatched `<source_name>-<other_ref>-` prefixes so re-importing into a fresh
    database always matches the item).
    """
    clean_ref = (source_ref or "").strip().strip("'\"")
    clean_source = (source_name or "").strip()
    name = (raw_filename or "").strip()

    ext = detect_extension(image_bytes, name)
    base_name = Path(name).stem if Path(name).suffix.lower() in (".jpg", ".jpeg", ".png", ".webp", ".gif") else name
    base_name = base_name.strip()

    if clean_source and clean_ref:
        expected_prefix = f"{clean_source}-{clean_ref}".lower()
        base_lower = base_name.lower()
        if base_lower == expected_prefix or base_lower.startswith(expected_prefix + "-"):
            final_stem = base_name
        else:
            # Strip stale `<source>-<other_ref>-` or `omnix-<id>-` prefix if present
            stripped = base_name
            src_prefix_re = re.compile(rf"^{re.escape(clean_source)}-[^-]+-(.+)$", re.IGNORECASE)
            m = src_prefix_re.match(stripped)
            if m:
                stripped = m.group(1)
            else:
                omnix_prefix_re = re.compile(r"^omnix-[0-9a-f-]{8,36}-(.+)$", re.IGNORECASE)
                m2 = omnix_prefix_re.match(stripped)
                if m2:
                    stripped = m2.group(1)
                elif stripped.lower().startswith(clean_source.lower() + "-"):
                    stripped = stripped[len(clean_source) + 1 :]
            stripped = stripped.lstrip("-").strip()
            final_stem = f"{clean_source}-{clean_ref}-{stripped}" if stripped else f"{clean_source}-{clean_ref}"
    elif clean_ref:
        clean_base = base_name.lstrip("-").strip()
        if clean_base.lower() == clean_ref.lower() or clean_base.lower().startswith(clean_ref.lower() + "-"):
            final_stem = clean_base
        else:
            final_stem = f"{clean_ref}-{clean_base}" if clean_base else clean_ref
    elif base_name.lower().startswith("omnix-"):
        final_stem = base_name
    elif item_id and item_id.strip():
        clean_item_id = item_id.strip()
        clean_base = base_name.lstrip("-").strip()
        final_stem = f"omnix-{clean_item_id}-{clean_base}" if clean_base else f"omnix-{clean_item_id}"
    else:
        final_stem = base_name.lstrip("-").strip() or "image"

    return f"{final_stem}{ext}"


def _deduplicate_export_entries(rows) -> List[Tuple[str, bytes, str]]:
    """
    Formats DB rows into `(filename, blob, hash)` tuples.
    Skips exact `(filename, hash)` duplicates, and disambiguates filename collisions
    between distinct image blobs with `-2`, `-3`, etc. so no image is silently dropped.
    """
    results: List[Tuple[str, bytes, str]] = []
    seen_files: Dict[str, str] = {}  # lower(filename) -> lower(hash)
    for row in rows:
        raw_fname, blob, img_hash, src_name, src_ref, item_id = row
        if not blob:
            continue
        norm_hash = (img_hash or calculate_sha256(blob)).lower()
        formatted_fname = format_export_filename(raw_fname, src_name, src_ref, blob, item_id)
        key = formatted_fname.lower()

        if key in seen_files:
            if seen_files[key] == norm_hash:
                continue
            stem = Path(formatted_fname).stem
            suffix = Path(formatted_fname).suffix
            counter = 2
            while True:
                candidate = f"{stem}-{counter}{suffix}"
                cand_key = candidate.lower()
                if cand_key not in seen_files:
                    formatted_fname = candidate
                    key = cand_key
                    break
                if seen_files[cand_key] == norm_hash:
                    formatted_fname = None
                    break
                counter += 1
            if formatted_fname is None:
                continue

        seen_files[key] = norm_hash
        results.append((formatted_fname, blob, norm_hash))
    return results


def get_images_table_info(conn: sqlite3.Connection) -> Tuple[str, str]:
    """
    Returns (table_name, blob_column_name) matching the SQLite schema.
    Omnix uses table 'images' with column 'image_data' (with 'image_blobs'/'blob' fallback).
    """
    cursor = conn.cursor()
    cursor.execute("SELECT name FROM sqlite_master WHERE type='table' AND name IN ('images', 'image_blobs')")
    tables = [r[0] for r in cursor.fetchall()]
    if "images" in tables:
        return ("images", "image_data")
    elif "image_blobs" in tables:
        return ("image_blobs", "blob")
    return ("images", "image_data")


def fetch_images_for_hash(conn: sqlite3.Connection, target_hash: str) -> List[Tuple[str, bytes, str]]:
    """
    Finds all formatted filenames and raw image blob for a given SHA-256 hash.
    """
    cursor = conn.cursor()
    norm_hash = target_hash.lower()
    table_name, blob_col = get_images_table_info(conn)

    query = f"""
        SELECT DISTINCT
            r.original_filename,
            b.{blob_col},
            b.hash,
            ds.name,
            ri.data_source_item_id,
            r.reference_item_id
        FROM {table_name} b
        JOIN reference_item_image r ON lower(r.image_hash) = lower(b.hash)
        LEFT JOIN reference_item ri ON ri.id = r.reference_item_id
        LEFT JOIN data_source ds ON ds.id = ri.data_source_id
        WHERE lower(b.hash) = ?
        UNION
        SELECT DISTINCT
            i.original_filename,
            b.{blob_col},
            b.hash,
            ds.name,
            ri.data_source_item_id,
            coalesce(inv.reference_item_id, i.inventory_item_id)
        FROM {table_name} b
        JOIN inventory_item_image i ON lower(i.image_hash) = lower(b.hash)
        LEFT JOIN inventory_item inv ON inv.id = i.inventory_item_id
        LEFT JOIN reference_item ri ON ri.id = inv.reference_item_id
        LEFT JOIN data_source ds ON ds.id = ri.data_source_id
        WHERE lower(b.hash) = ?
    """
    cursor.execute(query, (norm_hash, norm_hash))
    rows = cursor.fetchall()
    if not rows:
        # Fallback to direct blob query if no reference item link
        cursor.execute(f"SELECT {blob_col} FROM {table_name} WHERE lower(hash) = ?", (norm_hash,))
        blob_row = cursor.fetchone()
        if blob_row and blob_row[0]:
            return [(f"image_{norm_hash[:12]}.jpg", blob_row[0], norm_hash)]
        return []

    results = []
    for row in rows:
        raw_fname, blob, img_hash, src_name, src_ref, item_id = row
        if blob:
            formatted_fname = format_export_filename(raw_fname, src_name, src_ref, blob, item_id)
            results.append((formatted_fname, blob, img_hash))
    return results


def fetch_all_images(conn: sqlite3.Connection) -> List[Tuple[str, bytes, str]]:
    """
    Fetches all unique image files formatted with their original names and references.
    """
    cursor = conn.cursor()
    table_name, blob_col = get_images_table_info(conn)
    query = f"""
        SELECT DISTINCT
            r.original_filename,
            b.{blob_col},
            b.hash,
            ds.name,
            ri.data_source_item_id,
            r.reference_item_id
        FROM {table_name} b
        JOIN reference_item_image r ON lower(r.image_hash) = lower(b.hash)
        LEFT JOIN reference_item ri ON ri.id = r.reference_item_id
        LEFT JOIN data_source ds ON ds.id = ri.data_source_id
        UNION
        SELECT DISTINCT
            i.original_filename,
            b.{blob_col},
            b.hash,
            ds.name,
            ri.data_source_item_id,
            coalesce(inv.reference_item_id, i.inventory_item_id)
        FROM {table_name} b
        JOIN inventory_item_image i ON lower(i.image_hash) = lower(b.hash)
        LEFT JOIN inventory_item inv ON inv.id = i.inventory_item_id
        LEFT JOIN reference_item ri ON ri.id = inv.reference_item_id
        LEFT JOIN data_source ds ON ds.id = ri.data_source_id
    """
    cursor.execute(query)
    return _deduplicate_export_entries(cursor.fetchall())


def fetch_images_for_items(conn: sqlite3.Connection, item_ids: List[str]) -> List[Tuple[str, bytes, str]]:
    """
    Fetches all images associated with the specified reference item IDs.
    """
    if not item_ids:
        return []
    cursor = conn.cursor()
    table_name, blob_col = get_images_table_info(conn)
    placeholders = ",".join("?" for _ in item_ids)
    query = f"""
        SELECT DISTINCT
            r.original_filename,
            b.{blob_col},
            b.hash,
            ds.name,
            ri.data_source_item_id,
            r.reference_item_id
        FROM {table_name} b
        JOIN reference_item_image r ON lower(r.image_hash) = lower(b.hash)
        LEFT JOIN reference_item ri ON ri.id = r.reference_item_id
        LEFT JOIN data_source ds ON ds.id = ri.data_source_id
        WHERE r.reference_item_id IN ({placeholders})
        UNION
        SELECT DISTINCT
            i.original_filename,
            b.{blob_col},
            b.hash,
            ds.name,
            ri.data_source_item_id,
            coalesce(inv.reference_item_id, i.inventory_item_id)
        FROM {table_name} b
        JOIN inventory_item_image i ON lower(i.image_hash) = lower(b.hash)
        LEFT JOIN inventory_item inv ON inv.id = i.inventory_item_id
        LEFT JOIN reference_item ri ON ri.id = inv.reference_item_id
        LEFT JOIN data_source ds ON ds.id = ri.data_source_id
        WHERE i.inventory_item_id IN ({placeholders})
    """
    cursor.execute(query, item_ids + item_ids)
    return _deduplicate_export_entries(cursor.fetchall())


def main():
    parser = argparse.ArgumentParser(
        description="Omnix Image Disk Exporter - Exports images to disk with original filenames and hash validation."
    )
    parser.add_argument(
        "--export-dir",
        default=os.path.expanduser("~/OmnixImages"),
        help="Target folder where images will be exported (default: ~/OmnixImages)",
    )
    parser.add_argument(
        "--conflict",
        choices=["overwrite", "backup", "skip"],
        default="overwrite",
        help="Action when a file exists with a DIFFERENT hash: 'overwrite', 'backup', or 'skip' (default: overwrite)",
    )
    parser.add_argument(
        "--all",
        action="store_true",
        help="Export all catalog images from the database (default when run manually or from table menu)",
    )
    parser.add_argument(
        "--selected-only",
        action="store_true",
        help="Only export images for item IDs piped on stdin (instead of the full database)",
    )
    parser.add_argument(
        "--hash",
        help="Specific image SHA-256 hash to export (defaults to OMNIX_IMAGE_HASH environment variable)",
    )
    parser.add_argument(
        "--db",
        help="Path to the Omnix SQLite database file",
    )
    parser.add_argument(
        "-v", "--verbose",
        action="store_true",
        help="Enable detailed logging",
    )
    parser.add_argument(
        "positional_args",
        nargs="*",
        help="Optional positional arguments (e.g. database path passed automatically by Omnix hooks)",
    )

    args = parser.parse_args()

    # Detect piped stdin input from Omnix
    stdin_item_ids = []
    is_interactive = sys.stdin.isatty()
    if not is_interactive:
        try:
            raw_input = sys.stdin.read().strip()
            if raw_input:
                parsed = json.loads(raw_input)
                if isinstance(parsed, list):
                    stdin_item_ids = [item["id"] for item in parsed if isinstance(item, dict) and "id" in item]
                elif isinstance(parsed, dict) and isinstance(parsed.get("items"), list):
                    stdin_item_ids = [item["id"] for item in parsed["items"] if isinstance(item, dict) and "id" in item]
                elif isinstance(parsed, dict) and "id" in parsed:
                    stdin_item_ids = [parsed["id"]]
        except Exception:
            pass

    export_dir = Path(os.path.expanduser(args.export_dir))
    export_dir.mkdir(parents=True, exist_ok=True)

    db_path = resolve_database_path(args.db, args.positional_args)
    if not db_path:
        error_msg = "Error: Could not locate Omnix database file. Checked default paths like ~/Documents/Omnix/Data/Databases/omnix.db."
        if not is_interactive:
            print(json.dumps({"success": False, "errorMessage": error_msg, "displayMessage": error_msg}))
        else:
            print(error_msg, file=sys.stderr)
        sys.exit(1)

    if args.verbose:
        print(f"Connecting to database: {db_path}")
        print(f"Export directory: {export_dir}")
        print(f"Conflict strategy: {args.conflict}")

    conn = sqlite3.connect(str(db_path))

    try:
        target_hash = args.hash or os.environ.get("OMNIX_IMAGE_HASH")
        stats = {"CREATED": 0, "IDENTICAL": 0, "OVERWRITTEN": 0, "BACKED_UP": 0, "SKIPPED": 0}

        if target_hash:
            images = fetch_images_for_hash(conn, target_hash)
            if not images:
                print(f"Warning: No image found for hash '{target_hash}' in database.", file=sys.stderr)
                sys.exit(0)
        elif args.all:
            # Explicit full catalog export requested
            images = fetch_all_images(conn)
        elif stdin_item_ids and (args.selected_only or len(stdin_item_ids) == 1):
            # Single-item row/detail export or explicit --selected-only subset
            images = fetch_images_for_items(conn, stdin_item_ids)
        else:
            # Table-context / default action: export ALL images across the database
            # (Omnix's table view is paginated, so stdin only contains the loaded page)
            images = fetch_all_images(conn)

        if not images:
            msg = "No images found to export."
            if not is_interactive:
                print(json.dumps({"success": True, "displayMessage": msg}))
            else:
                print(msg)
            return

        if is_interactive or args.verbose:
            print(f"Exporting {len(images)} images to '{export_dir}'...")

        for fname, blob, img_hash in images:
            st = export_single_image(export_dir, fname, blob, img_hash, args.conflict, args.verbose)
            stats[st] = stats.get(st, 0) + 1

        summary = (
            f"Export complete: {stats['CREATED']} created, {stats['IDENTICAL']} unchanged, "
            f"{stats['OVERWRITTEN']} overwritten, {stats['BACKED_UP']} backed up, {stats['SKIPPED']} skipped."
        )

        if not is_interactive:
            # Omnix plugin response protocol
            response = {
                "success": True,
                "action": "NONE",
                "displayMessage": f"Image Exporter: {summary} (Destination: {export_dir})",
                "stats": stats,
            }
            print(json.dumps(response))
        else:
            print(f"\n{summary}\nDestination: {export_dir}")

    finally:
        conn.close()


if __name__ == "__main__":
    main()
