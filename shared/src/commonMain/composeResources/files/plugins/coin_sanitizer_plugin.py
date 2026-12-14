#!/usr/bin/env python3
"""
Omnix Desktop Plugin: Coin Data Sanitizer
=========================================
Executes numismatic sanitization and standardization rules on items in two modes:
1. Manual / Batch UI Mode (JSON IPC via stdin -> stdout)
2. Lifecycle Event Hook Mode (ON_ITEM_UPDATED / ON_ITEM_IMPORTED via CLI args + SQLite db_path)
"""

import json
import os
import re
import sqlite3
import sys
from pathlib import Path

# Add current directory and tools directory to Python module path
plugin_dir = Path(__file__).parent.resolve()
sys.path.insert(0, str(plugin_dir))

tools_dir = plugin_dir.parent.parent.parent.parent.parent.parent / "tools"
if tools_dir.exists():
    sys.path.insert(0, str(tools_dir))

try:
    from coin_sanitizer import CoinSanitizer
except ImportError as e:
    sys.stderr.write(f"Error importing CoinSanitizer: {e}\n")
    print(json.dumps({"success": False, "errorMessage": f"Failed to import coin_sanitizer module: {e}"}))
    sys.exit(0)


def _has_column(conn: sqlite3.Connection, table_name: str, column_name: str) -> bool:
    cur = conn.execute(f"PRAGMA table_info({table_name})")
    return any(str(row[1]).lower() == column_name.lower() for row in cur.fetchall())


def _has_table(conn: sqlite3.Connection, table_name: str) -> bool:
    cur = conn.execute(
        "SELECT 1 FROM sqlite_master WHERE type = 'table' AND LOWER(name) = LOWER(?) LIMIT 1",
        (table_name,),
    )
    return cur.fetchone() is not None


def _resolve_or_create_denomination_id(conn: sqlite3.Connection, country_id: str, denom_name: str) -> str:
    trimmed = denom_name.strip()
    cur = conn.execute(
        "SELECT id FROM country_denomination WHERE country_id = ? AND LOWER(TRIM(name)) = LOWER(TRIM(?)) LIMIT 1",
        (country_id, trimmed),
    )
    row = cur.fetchone()
    if row and row[0]:
        return str(row[0])

    slug = re.sub(r"[^a-z0-9]+", "_", f"{country_id}_{trimmed}".lower()).strip("_")
    new_id = f"den_{slug[:24]}"
    if _has_column(conn, "country_denomination", "display_name"):
        conn.execute(
            "INSERT OR IGNORE INTO country_denomination (id, country_id, name, display_name) VALUES (?, ?, ?, ?)",
            (new_id, country_id, trimmed, trimmed),
        )
    else:
        conn.execute(
            "INSERT OR IGNORE INTO country_denomination (id, country_id, name) VALUES (?, ?, ?)",
            (new_id, country_id, trimmed),
        )
    return new_id


def _resolve_or_create_country_id(conn: sqlite3.Connection, country_name: str) -> str:
    trimmed = country_name.strip()
    cur = conn.execute(
        "SELECT id FROM country WHERE LOWER(TRIM(name)) = LOWER(TRIM(?)) LIMIT 1",
        (trimmed,),
    )
    row = cur.fetchone()
    if row and row[0]:
        return str(row[0])

    slug = re.sub(r"[^a-z0-9]+", "_", trimmed.lower()).strip("_")
    new_id = f"cnt_{slug[:20]}"
    iso_code = re.sub(r"[^A-Za-z]", "", trimmed).upper()[:2].ljust(2, "X")
    if _has_column(conn, "country", "iso_code"):
        conn.execute(
            "INSERT OR IGNORE INTO country (id, iso_code, name) VALUES (?, ?, ?)",
            (new_id, iso_code, trimmed),
        )
    else:
        conn.execute(
            "INSERT OR IGNORE INTO country (id, name) VALUES (?, ?)",
            (new_id, trimmed),
        )
    return new_id


def _is_numismatic_category(cat_id: str, cat_name: str) -> bool:
    cid = (cat_id or "").strip().lower()
    cname = (cat_name or "").strip().lower()
    if not cid and not cname:
        return True
    return (
        cid in ("cat_coins", "coins", "cat_medals", "medals", "cat_tokens", "tokens")
        or "coin" in cid
        or "coin" in cname
        or "medal" in cid
        or "medal" in cname
        or "token" in cid
        or "token" in cname
    )


def run_event_hook_mode(item_id: str, db_path: str) -> int:
    """
    Executes CoinSanitizer directly against the active SQLite database when triggered
    by ON_ITEM_UPDATED or ON_ITEM_IMPORTED.
    """
    if not item_id or not db_path or not os.path.exists(db_path):
        print(json.dumps({"success": False, "errorMessage": f"Invalid hook arguments: item_id={item_id}, db_path={db_path}"}))
        return 0

    conn = sqlite3.connect(db_path, timeout=10.0)
    conn.row_factory = sqlite3.Row
    try:
        has_cat_table = _has_table(conn, "category")
        has_cnt_table = _has_table(conn, "country")
        has_denom_table = _has_table(conn, "country_denomination")
        has_insc_col = _has_column(conn, "reference_item", "face_value_inscription")
        has_add_col = _has_column(conn, "reference_item", "additional_text")
        has_date_col = _has_column(conn, "reference_item", "issue_date")
        has_denom_col = _has_column(conn, "reference_item", "denomination_id")

        cat_join = "LEFT JOIN category cat ON r.category_id = cat.id" if has_cat_table else ""
        cat_select = "cat.name AS category_name," if has_cat_table else "NULL AS category_name,"
        cnt_join = "LEFT JOIN country cnt ON r.country_id = cnt.id" if has_cnt_table else ""
        cnt_select = "cnt.name AS country_name," if has_cnt_table else "NULL AS country_name,"
        denom_join = (
            "LEFT JOIN country_denomination d ON r.denomination_id = d.id"
            if (has_denom_table and has_denom_col)
            else ""
        )
        has_denom_sym_col = has_denom_table and _has_column(conn, "country_denomination", "symbol")
        denom_sym_expr = "d.symbol AS denomination_symbol," if has_denom_sym_col else "NULL AS denomination_symbol,"
        denom_select = (
            f"r.denomination_id, d.name AS denomination_name, {denom_sym_expr}"
            if (has_denom_table and has_denom_col)
            else (
                "r.denomination_id, NULL AS denomination_name, NULL AS denomination_symbol,"
                if has_denom_col
                else "NULL AS denomination_id, NULL AS denomination_name, NULL AS denomination_symbol,"
            )
        )
        insc_select = "r.face_value_inscription," if has_insc_col else "NULL AS face_value_inscription,"
        add_select = "r.additional_text," if has_add_col else "NULL AS additional_text,"
        date_select = "r.issue_date," if has_date_col else "NULL AS issue_date,"

        query = f"""
            SELECT r.id, r.category_id, {cat_select}
                   r.country_id, {cnt_select}
                   {denom_select}
                   r.title, r.issue_year, {date_select}
                   r.face_value, {insc_select} {add_select} r.details
            FROM reference_item r
            {cat_join}
            {cnt_join}
            {denom_join}
            WHERE r.id = ?
        """
        row = conn.execute(query, (item_id,)).fetchone()
        if not row:
            print(json.dumps({"success": True, "displayMessage": f"Item {item_id} not found; skipping."}))
            return 0

        cat_id = row["category_id"] or os.environ.get("OMNIX_CATEGORY_ID") or ""
        cat_name = row["category_name"] or ""
        if not _is_numismatic_category(cat_id, cat_name):
            print(json.dumps({"success": True, "displayMessage": f"Skipping non-numismatic item {item_id}."}))
            return 0

        raw_details = row["details"]
        details_dict = {}
        if raw_details:
            try:
                parsed_details = json.loads(raw_details)
                if isinstance(parsed_details, dict):
                    details_dict = parsed_details
            except Exception:
                details_dict = {}

        item_payload = {
            "id": row["id"],
            "title": row["title"],
            "countryName": row["country_name"],
            "denominationName": row["denomination_name"],
            "denominationSymbol": row["denomination_symbol"],
            "issueYear": row["issue_year"],
            "issueDate": row["issue_date"],
            "faceValue": row["face_value"],
            "faceValueInscription": row["face_value_inscription"],
            "additionalText": row["additional_text"],
            "details": dict(details_dict),
        }

        cleaned, changes = CoinSanitizer.sanitize_item(item_payload)
        if not changes:
            print(json.dumps({"success": True, "displayMessage": f"Coin {item_id} already sanitized."}))
            return 0

        new_title = cleaned.get("title")
        new_fv = cleaned.get("faceValue") if "faceValue" in cleaned else cleaned.get("face_value")
        new_fv_insc = (
            cleaned.get("faceValueInscription")
            if "faceValueInscription" in cleaned
            else cleaned.get("face_value_inscription", row["face_value_inscription"])
        )
        new_additional = (
            cleaned.get("additionalText")
            if "additionalText" in cleaned
            else cleaned.get("additional_text", row["additional_text"])
        )
        new_year = cleaned.get("issueYear") if "issueYear" in cleaned else cleaned.get("year", row["issue_year"])
        new_country_name = cleaned.get("countryName") or cleaned.get("country") or row["country_name"]
        new_denom_name = cleaned.get("denominationName") or cleaned.get("denomination") or row["denomination_name"]

        country_id = row["country_id"]
        orig_country_unknown = not row["country_name"] or str(row["country_name"]).strip().lower() in (
            "unknown",
            "unknown country",
        )
        if orig_country_unknown and new_country_name and has_cnt_table:
            country_id = _resolve_or_create_country_id(conn, str(new_country_name))

        denom_id = row["denomination_id"]
        if (
            new_denom_name
            and str(new_denom_name) != str(row["denomination_name"] or "")
            and country_id
            and has_denom_table
            and has_denom_col
        ):
            denom_id = _resolve_or_create_denomination_id(conn, str(country_id), str(new_denom_name))

        new_details = cleaned.get("details") if isinstance(cleaned.get("details"), dict) else dict(details_dict)
        if "Derived Title" in new_details:
            if new_title:
                new_details["Derived Title"] = str(new_title)
            else:
                parts = [
                    str(p).strip()
                    for p in (new_country_name, new_fv or new_denom_name, new_year)
                    if p is not None and str(p).strip()
                ]
                if parts:
                    new_details["Derived Title"] = " ".join(parts)

        set_clauses = ["title = ?", "face_value = ?", "issue_year = ?", "details = ?"]
        params = [new_title, new_fv, new_year, json.dumps(new_details, ensure_ascii=False)]

        if has_insc_col:
            set_clauses.append("face_value_inscription = ?")
            params.append(new_fv_insc)
        if has_add_col:
            set_clauses.append("additional_text = ?")
            params.append(new_additional)
        if has_date_col and new_year is not None and row["issue_date"] != str(new_year):
            set_clauses.append("issue_date = ?")
            params.append(str(new_year))
        if country_id != row["country_id"]:
            set_clauses.append("country_id = ?")
            params.append(country_id)
        if has_denom_col and denom_id != row["denomination_id"]:
            set_clauses.append("denomination_id = ?")
            params.append(denom_id)

        params.append(item_id)
        conn.execute(
            f"UPDATE reference_item SET {', '.join(set_clauses)} WHERE id = ?",
            tuple(params),
        )
        conn.commit()

        print(
            json.dumps(
                {
                    "success": True,
                    "displayMessage": f"Sanitized coin {item_id} via hook ({len(changes)} change(s)).",
                }
            )
        )
        return 0
    finally:
        conn.close()


def main():
    try:
        # Detect Event Hook Execution Mode (triggered by PluginHookCoordinator)
        hook_name = os.environ.get("OMNIX_HOOK_NAME") or os.environ.get("OMNIX_EVENT_NAME")
        hook_item_id = os.environ.get("OMNIX_ITEM_ID") or (sys.argv[1] if len(sys.argv) > 1 else None)
        hook_db_path = sys.argv[2] if len(sys.argv) > 2 else (sys.argv[1] if len(sys.argv) == 2 and sys.argv[1].endswith(".db") else None)

        if (hook_name or sys.stdin.isatty()) and hook_item_id and hook_db_path:
            run_event_hook_mode(hook_item_id, hook_db_path)
            return

        input_data = sys.stdin.read().strip()
        if not input_data:
            if hook_item_id and hook_db_path:
                run_event_hook_mode(hook_item_id, hook_db_path)
                return
            print(json.dumps({"success": False, "errorMessage": "Plugin received empty input from stdin."}))
            return

        try:
            parsed = json.loads(input_data)
        except json.JSONDecodeError as e:
            print(json.dumps({"success": False, "errorMessage": f"Invalid JSON received from Omnix: {e}"}))
            return

        if isinstance(parsed, dict) and "item" in parsed and isinstance(parsed["item"], dict):
            items = [parsed["item"]]
            is_list = False
        elif isinstance(parsed, dict) and "items" in parsed and isinstance(parsed["items"], list):
            items = parsed["items"]
            is_list = True
        elif isinstance(parsed, list):
            items = parsed
            is_list = True
        else:
            items = [parsed]
            is_list = False

        bulk_updates = {}
        single_updates = {}
        modified_count = 0
        all_change_messages = []

        for item in items:
            if not isinstance(item, dict):
                continue
            cat_id = str(item.get("categoryId") or item.get("categoryCode") or "")
            cat_name = str(item.get("categoryName") or item.get("category") or "")
            if (cat_id or cat_name) and not _is_numismatic_category(cat_id, cat_name):
                continue

            item_id = item.get("id") or item.get("drupal_nid") or item.get("sku")
            cleaned, changes = CoinSanitizer.sanitize_item(item)
            if changes:
                modified_count += 1
                item_updates = {}

                # Title: if cleaned to None (redundant), send "" so ToolUpdateHelper clears it to null
                clean_title = cleaned.get("title")
                orig_title = item.get("title")
                if clean_title != orig_title:
                    item_updates["title"] = clean_title if clean_title is not None else ""

                # Denomination
                clean_denom = cleaned.get("denominationName") or cleaned.get("denomination")
                orig_denom = item.get("denominationName") or item.get("denomination")
                if clean_denom and clean_denom != orig_denom:
                    item_updates["denomination_name"] = str(clean_denom)

                # Face Value
                clean_fv = cleaned.get("faceValue") or cleaned.get("face_value")
                orig_fv = item.get("faceValue") or item.get("face_value")
                if clean_fv and clean_fv != orig_fv:
                    item_updates["face_value"] = str(clean_fv)

                # Face Value Inscription
                clean_fv_insc = cleaned.get("faceValueInscription") or cleaned.get("face_value_inscription")
                orig_fv_insc = item.get("faceValueInscription") or item.get("face_value_inscription")
                if clean_fv_insc and clean_fv_insc != orig_fv_insc:
                    item_updates["face_value_inscription"] = str(clean_fv_insc)

                # Face Value Num
                clean_fv_num = cleaned.get("faceValueNum") or cleaned.get("face_value_num")
                orig_fv_num = item.get("faceValueNum") or item.get("face_value_num")
                if clean_fv_num is not None and clean_fv_num != orig_fv_num:
                    item_updates["face_value_num"] = str(clean_fv_num)

                # Country
                clean_country = cleaned.get("countryName") or cleaned.get("country")
                orig_country = item.get("countryName") or item.get("country")
                if clean_country and clean_country != orig_country:
                    item_updates["country_name"] = str(clean_country)

                # Year
                clean_year = cleaned.get("issueYear") or cleaned.get("year")
                orig_year = item.get("issueYear") or item.get("year")
                if clean_year is not None and clean_year != orig_year:
                    item_updates["issue_year"] = str(clean_year)
                    item_updates["issue_date"] = str(clean_year)

                # Additional Text & Notes consolidation
                orig_details = item.get("details") if isinstance(item.get("details"), dict) else {}
                orig_additional = item.get("additionalText") if "additionalText" in item else item.get("additional_text")
                clean_additional = cleaned.get("additionalText") if "additionalText" in cleaned else cleaned.get("additional_text")
                if clean_additional != orig_additional:
                    item_updates["additional_text"] = clean_additional if clean_additional is not None else ""

                if "Notes" in orig_details or "notes" in orig_details:
                    item_updates["Notes"] = ""
                    item_updates["notes"] = ""

                if item_id:
                    bulk_updates[str(item_id)] = item_updates
                single_updates = item_updates
                all_change_messages.extend(changes)

        if modified_count > 0:
            msg = f"Successfully sanitized {modified_count} coin(s)."
        else:
            msg = "All selected coin data is already sanitized."

        action = "UPDATE_ITEMS" if is_list else "UPDATE_ITEM"
        response = {
            "success": True,
            "action": action,
            "updates": single_updates,
            "bulkUpdates": bulk_updates,
            "displayMessage": msg,
        }
        print(json.dumps(response))

    except Exception as e:
        print(json.dumps({"success": False, "errorMessage": f"Error running coin sanitizer plugin: {e}"}))


if __name__ == "__main__":
    main()
