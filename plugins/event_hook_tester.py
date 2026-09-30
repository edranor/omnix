#!/usr/bin/env python3
"""
Omnix Event-Driven Plugin Tester

This script is designed to test reactive, event-driven plugins in Omnix.
When triggered by an event hook (e.g., ToolHook.ON_ITEM_SAVED, ToolHook.ON_IMAGE_CHANGED, etc.),
Omnix invokes the configured executable passing event context in environment variables,
CLI arguments, and the active SQLite database path as an argument.

Features:
1. Logs each invocation with a timestamp and received arguments to 'omnix_events.log'.
2. Extracts and displays comprehensive details of the event(s) that triggered the plugin:
   - Event Name (e.g. ITEM_UPDATED, ITEM_IMPORTED, REPORT_COMPLETED, BACKUP_COMPLETED, IMAGE_CHANGED)
   - Lifecycle Hook (e.g. ON_ITEM_SAVED, ON_ITEM_IMPORTED, ON_REPORT_COMPLETED, ON_BACKUP_COMPLETED, ON_IMAGE_CHANGED)
   - Triggering entity metadata: Item ID, Category ID, Image Hash, Report ID, Output Path, Backup Path, Backup Size
   - Environment variables (OMNIX_*)
   - Queries and displays the database record for the specific item that triggered the event
3. Connects to the active Omnix SQLite database (WAL-safe) to verify database access and log collection stats.
4. Dual-mode: Supports both background event triggers (CLI args / environment) and manual UI execution (stdin/stdout JSON pipe).

Usage in Omnix Settings -> Custom Tools:
- Tool Type: Local Plugin
- Executable Path: python3 (or /usr/bin/python3)
- Arguments: event_hook_tester.py (optional: --event {event})
- Lifecycle Hook: ON_ITEM_SAVED, ON_IMAGE_CHANGED, etc.
"""

import sys
import os
import json
import sqlite3
import datetime
from pathlib import Path

def get_log_file_path() -> Path:
    """Returns the path to the event log file, defaulting to the script's directory."""
    script_dir = Path(__file__).resolve().parent
    return script_dir / "omnix_events.log"

def log_event(message: str):
    """Appends a timestamped log entry to both stdout and omnix_events.log."""
    timestamp = datetime.datetime.now().strftime("%Y-%m-%d %H:%M:%S.%f")[:-3]
    entry = f"[{timestamp}] {message}"
    print(entry)
    
    try:
        log_file = get_log_file_path()
        with open(log_file, "a", encoding="utf-8") as f:
            f.write(entry + "\n")
    except Exception as e:
        print(f"Warning: Could not write to log file {log_file}: {e}", file=sys.stderr)

def extract_event_details(args: list) -> tuple:
    """Extracts triggering event details from environment variables, CLI arguments, and flags."""
    details = {
        "event_name": os.environ.get("OMNIX_EVENT_NAME"),
        "hook_name": os.environ.get("OMNIX_HOOK_NAME"),
        "item_id": os.environ.get("OMNIX_ITEM_ID"),
        "category_id": os.environ.get("OMNIX_CATEGORY_ID"),
        "image_hash": os.environ.get("OMNIX_IMAGE_HASH"),
        "report_id": os.environ.get("OMNIX_REPORT_ID"),
        "output_path": os.environ.get("OMNIX_OUTPUT_PATH"),
        "report_success": os.environ.get("OMNIX_REPORT_SUCCESS"),
        "backup_path": os.environ.get("OMNIX_BACKUP_PATH"),
        "backup_size": os.environ.get("OMNIX_BACKUP_SIZE"),
        "extra_args": [],
    }

    # Parse arguments for flags like --event <NAME>, -e <NAME>, --item <ID>, etc.
    i = 1
    positional = []
    while i < len(args):
        arg = args[i]
        if arg in ("--event", "-e") and i + 1 < len(args):
            details["event_name"] = args[i + 1]
            i += 2
        elif arg in ("--hook", "-h") and i + 1 < len(args):
            details["hook_name"] = args[i + 1]
            i += 2
        elif arg in ("--item", "--item-id") and i + 1 < len(args):
            details["item_id"] = args[i + 1]
            i += 2
        elif arg in ("--report", "--report-id") and i + 1 < len(args):
            details["report_id"] = args[i + 1]
            i += 2
        elif not arg.startswith("-"):
            positional.append(arg)
            i += 1
        else:
            i += 1

    # In positional args, the last argument ending with .db or .sqlite or being an existing file is typically the DB path
    db_candidates = [p for p in positional if p.endswith(".db") or p.endswith(".sqlite") or os.path.isfile(p)]
    db_path = db_candidates[-1] if db_candidates else None
    
    # Positional args before db_path are event-specific extraArgs passed by PluginHookCoordinator
    event_args = [p for p in positional if p != db_path]
    details["extra_args"] = event_args

    # Deduce details if not explicitly set by environment
    event_name = details["event_name"]
    if event_name:
        if event_name in ("ITEM_UPDATED", "ITEM_IMPORTED") and not details["item_id"] and event_args:
            details["item_id"] = event_args[0]
        elif event_name == "REPORT_COMPLETED" and not details["report_id"] and event_args:
            details["report_id"] = event_args[0]
            if len(event_args) > 1 and not details["output_path"]:
                details["output_path"] = event_args[1]
        elif event_name == "BACKUP_COMPLETED" and not details["backup_path"] and event_args:
            details["backup_path"] = event_args[0]
    elif event_args:
        # If no event name specified, infer from arguments if a single ID was passed
        if not details["item_id"] and len(event_args) == 1 and not event_args[0].endswith((".sqlite", ".db", ".html", ".csv", ".json", ".pdf")):
            details["item_id"] = event_args[0]

    return details, db_path

def query_item_details(db_path: str, item_id: str):
    """Queries and displays database record details for the specific item that triggered the event."""
    try:
        uri_path = f"file:{os.path.abspath(db_path)}?mode=ro"
        conn = sqlite3.connect(uri_path, uri=True, timeout=5.0)
        cursor = conn.cursor()

        cursor.execute("SELECT count(*) FROM sqlite_master WHERE type='view' AND name='reference_item_view'")
        if cursor.fetchone()[0] > 0:
            cursor.execute("SELECT id, title, catalog_code FROM reference_item_view WHERE id = ?", (item_id,))
            row = cursor.fetchone()
            if row:
                log_event(f"  • Trigger Item Record -> Title: '{row[1]}', Catalog Code: '{row[2] or 'N/A'}' (ID: {row[0]})")
            else:
                log_event(f"  • Trigger Item Record -> Item ID '{item_id}' not found in reference_item_view")
        else:
            cursor.execute("SELECT count(*) FROM sqlite_master WHERE type='table' AND name='reference_item'")
            if cursor.fetchone()[0] > 0:
                cursor.execute("PRAGMA table_info(reference_item)")
                cols = [c[1] for c in cursor.fetchall()]
                if "catalog_code" in cols:
                    cursor.execute("SELECT id, title, catalog_code FROM reference_item WHERE id = ?", (item_id,))
                else:
                    cursor.execute("SELECT id, title, NULL as catalog_code FROM reference_item WHERE id = ?", (item_id,))
                row = cursor.fetchone()
                if row:
                    log_event(f"  • Trigger Item Record -> Title: '{row[1]}', Catalog Code: '{row[2] or 'N/A'}' (ID: {row[0]})")
                else:
                    log_event(f"  • Trigger Item Record -> Item ID '{item_id}' not found in reference_item table")
        conn.close()
    except Exception as e:
        log_event(f"  • Warning: Failed to query item details for '{item_id}': {e}")

def print_event_details(details: dict, db_path: str = None):
    """Prints and logs structured information about the event(s) that triggered the plugin."""
    log_event("--- Triggering Event Details ---")
    event_name = details.get("event_name") or "UNKNOWN / UNSET"
    hook_name = details.get("hook_name") or "UNKNOWN / UNSET"
    log_event(f"  • Event Name: {event_name}")
    log_event(f"  • Lifecycle Hook: {hook_name}")

    if details.get("item_id"):
        log_event(f"  • Item ID: {details['item_id']}")
    if details.get("category_id"):
        log_event(f"  • Category ID: {details['category_id']}")
    if details.get("image_hash"):
        log_event(f"  • Image Hash: {details['image_hash']}")
    if details.get("report_id"):
        log_event(f"  • Report ID: {details['report_id']}")
    if details.get("output_path"):
        log_event(f"  • Report Output Path: {details['output_path']}")
    if details.get("report_success") is not None:
        log_event(f"  • Report Succeeded: {details['report_success']}")
    if details.get("backup_path"):
        log_event(f"  • Backup File Path: {details['backup_path']}")
    if details.get("backup_size"):
        try:
            size_kb = int(details["backup_size"]) / 1024.0
            log_event(f"  • Backup File Size: {details['backup_size']} bytes ({size_kb:.1f} KB)")
        except ValueError:
            log_event(f"  • Backup File Size: {details['backup_size']}")
    if details.get("extra_args"):
        log_event(f"  • Extra Positional Arguments: {details['extra_args']}")

    # Environment variables inspection
    omnix_env_vars = {k: v for k, v in os.environ.items() if k.startswith("OMNIX_")}
    if omnix_env_vars:
        log_event("  • Omnix Environment Variables:")
        for k, v in sorted(omnix_env_vars.items()):
            log_event(f"      {k} = {v}")

    # Query item in database if item_id is present
    if details.get("item_id") and db_path and os.path.exists(db_path):
        query_item_details(db_path, details["item_id"])

    log_event("--------------------------------")

def inspect_database(db_path: str):
    """Connects to the SQLite database and inspects collection metrics."""
    if not os.path.exists(db_path):
        log_event(f"Database file not found at path: {db_path}")
        return

    log_event(f"Inspecting active SQLite database: {db_path}")
    try:
        # Open in URI read-only mode with timeout to cooperate with WAL mode
        uri_path = f"file:{os.path.abspath(db_path)}?mode=ro"
        conn = sqlite3.connect(uri_path, uri=True, timeout=5.0)
        cursor = conn.cursor()

        # Query metrics
        cursor.execute("SELECT count(*) FROM sqlite_master WHERE type='table'")
        table_count = cursor.fetchone()[0]

        ref_items_count = 0
        cursor.execute("SELECT count(*) FROM sqlite_master WHERE type='table' AND name='reference_item'")
        if cursor.fetchone()[0] > 0:
            cursor.execute("SELECT count(*) FROM reference_item")
            ref_items_count = cursor.fetchone()[0]

        inv_items_count = 0
        cursor.execute("SELECT count(*) FROM sqlite_master WHERE type='table' AND name='inventory_item'")
        if cursor.fetchone()[0] > 0:
            cursor.execute("SELECT count(*) FROM inventory_item")
            inv_items_count = cursor.fetchone()[0]

        images_count = 0
        cursor.execute("SELECT count(*) FROM sqlite_master WHERE type='table' AND name='images'")
        if cursor.fetchone()[0] > 0:
            cursor.execute("SELECT count(*) FROM images")
            images_count = cursor.fetchone()[0]

        # Fetch latest updated item if available
        latest_item_info = "N/A"
        try:
            cursor.execute("SELECT count(*) FROM sqlite_master WHERE type='view' AND name='reference_item_view'")
            if cursor.fetchone()[0] > 0:
                cursor.execute("SELECT id, title, catalog_code FROM reference_item_view LIMIT 1")
                row = cursor.fetchone()
                if row:
                    latest_item_info = f"'{row[1]}' (Code: {row[2] or 'None'}, ID: {row[0]})"
            elif ref_items_count > 0:
                cursor.execute("SELECT id, title FROM reference_item LIMIT 1")
                row = cursor.fetchone()
                if row:
                    latest_item_info = f"'{row[1]}' (ID: {row[0]})"
        except Exception as ex:
            latest_item_info = f"Error: {ex}"

        conn.close()

        log_event(
            f"Database Stats -> Tables: {table_count} | Images: {images_count} | "
            f"Catalog Items: {ref_items_count} | Inventory Items: {inv_items_count} | "
            f"Latest Item: {latest_item_info}"
        )
    except sqlite3.Error as e:
        log_event(f"SQLite Inspection Error: {e}")

def main():
    log_file = get_log_file_path()
    log_event(f"=== Omnix Event Plugin Triggered (PID: {os.getpid()}) ===")
    log_event(f"Command-line arguments: {sys.argv}")
    log_event(f"Logging output to: {log_file}")

    # Extract event details and database path
    event_details, db_path = extract_event_details(sys.argv)

    # Print triggering event details
    print_event_details(event_details, db_path)

    # Inspect database if present
    if db_path:
        inspect_database(db_path)
    else:
        log_event("No database path argument detected in sys.argv.")

    # Check if stdin contains JSON data (for dual-compatibility with manual plugin invocations)
    if not sys.stdin.isatty():
        try:
            stdin_raw = sys.stdin.read().strip()
            if stdin_raw:
                parsed = json.loads(stdin_raw)
                items = parsed if isinstance(parsed, list) else [parsed]
                log_event(f"Received stdin payload containing {len(items)} item(s).")
                log_event("--- Stdin Event Item Details ---")
                for idx, it in enumerate(items[:10], start=1):
                    item_id = it.get("id") or it.get("reference_item_id") or "N/A"
                    title = it.get("title") or it.get("name") or "N/A"
                    code = it.get("catalog_code") or it.get("code") or "N/A"
                    log_event(f"  [{idx}] ID: {item_id} | Title: '{title}' | Code: '{code}'")
                if len(items) > 10:
                    log_event(f"  ... and {len(items) - 10} more item(s).")
                log_event("--------------------------------")
                
                # Output standard response for manual tool execution pipeline
                response = {
                    "success": True,
                    "action": "UPDATE_ITEMS",
                    "displayMessage": f"Event Hook Tester executed successfully. Log saved to {log_file.name}",
                    "bulkUpdates": {}
                }
                print(json.dumps(response))
        except Exception as e:
            log_event(f"Notice: Stdin processing ended: {e}")

    log_event("=== Plugin execution completed successfully ===\n")
    sys.exit(0)

if __name__ == "__main__":
    main()
