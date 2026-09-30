#!/usr/bin/env python3
"""
Omnix Event-Driven Plugin Tester

This script is designed to test reactive, event-driven plugins in Omnix.
When triggered by an event hook (e.g., ToolHook.ON_IMAGE_CHANGED), Omnix invokes
the configured executable passing the active SQLite database path as an argument.

Features:
1. Logs each invocation with a timestamp and received arguments to 'omnix_events.log'.
2. Connects to the active Omnix SQLite database (WAL-safe) to verify database access.
3. Queries and logs current statistics (image counts, reference items, inventory holdings).
4. Dual-mode: Supports both background event triggers (CLI args) and manual UI execution (stdin/stdout JSON pipe).

Usage in Omnix Settings -> Custom Tools:
- Tool Type: Local Plugin
- Executable Path: python3 (or /usr/bin/python3)
- Arguments: event_hook_tester.py
- Lifecycle Hook: ON_IMAGE_CHANGED (or manual)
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

    # Check if a database path was passed in arguments
    # Omnix passes the database path as the last CLI argument
    db_path = None
    for arg in reversed(sys.argv[1:]):
        if arg.endswith(".db") or os.path.isfile(arg):
            db_path = arg
            break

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
                item_count = len(parsed) if isinstance(parsed, list) else 1
                log_event(f"Received stdin payload containing {item_count} item(s).")
                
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
