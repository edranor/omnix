#!/usr/bin/env python3
"""
Omnix Desktop Plugin: Stamp Data Sanitizer
==========================================
Executes philatelic sanitization and standardization rules on stamp items in two modes:
1. Manual / Batch UI Mode (JSON IPC via stdin -> stdout)
2. Lifecycle Event Hook Mode (ON_ITEM_UPDATED / ON_ITEM_IMPORTED via CLI args + SQLite db_path)
"""

import json
import os
import sqlite3
import sys
from pathlib import Path

plugin_dir = Path(__file__).parent.resolve()
sys.path.insert(0, str(plugin_dir))

try:
    from stamp_sanitizer import StampSanitizer
except ImportError as e:
    sys.stderr.write(f"Error importing StampSanitizer: {e}\n")
    print(json.dumps({"success": False, "errorMessage": f"Failed to import stamp_sanitizer module: {e}"}))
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


def _is_philatelic_category(cat_id: str, cat_name: str) -> bool:
    cid = (cat_id or "").strip().lower()
    cname = (cat_name or "").strip().lower()
    if not cid and not cname:
        return True
    tokens = ("stamp", "postage", "philatel", "cover", "fdc", "postal")
    return any(t in cid or t in cname for t in tokens)


def run_event_hook_mode(item_id: str, db_path: str) -> int:
    """Executes StampSanitizer directly against the active SQLite database."""
    if not item_id or not db_path or not os.path.exists(db_path):
        print(
            json.dumps(
                {
                    "success": False,
                    "errorMessage": f"Invalid hook arguments: item_id={item_id}, db_path={db_path}",
                }
            )
        )
        return 0

    conn = sqlite3.connect(db_path, timeout=10.0)
    conn.row_factory = sqlite3.Row
    try:
        has_cat_table = _has_table(conn, "category_schema")
        has_cnt_table = _has_table(conn, "country")
        has_sec_table = _has_table(conn, "catalog_section")
        has_den_table = _has_table(conn, "denomination")
        has_sec_col = _has_column(conn, "reference_item", "section_id")
        has_den_col = _has_column(conn, "reference_item", "denomination_id")
        has_subject_col = _has_column(conn, "reference_item", "subject")
        has_add_col = _has_column(conn, "reference_item", "additional_text")
        has_fv_num_col = _has_column(conn, "reference_item", "face_value_num")
        has_fv_inscr_col = _has_column(conn, "reference_item", "face_value_inscription")

        cat_join = "LEFT JOIN category_schema cat ON r.category_id = cat.id" if has_cat_table else ""
        cat_select = "cat.name AS category_name," if has_cat_table else "NULL AS category_name,"
        cnt_join = "LEFT JOIN country cnt ON r.country_id = cnt.id" if has_cnt_table else ""
        cnt_select = "cnt.name AS country_name," if has_cnt_table else "NULL AS country_name,"
        sec_join = "LEFT JOIN catalog_section sec ON r.section_id = sec.id" if (has_sec_table and has_sec_col) else ""
        sec_select = "COALESCE(sec.display_name, sec.name) AS section_name," if (has_sec_table and has_sec_col) else "NULL AS section_name,"
        den_join = "LEFT JOIN denomination den ON r.denomination_id = den.id" if (has_den_table and has_den_col) else ""
        den_select = (
            "den.name AS denomination_name, den.symbol AS denomination_symbol, den.display_name AS denomination_display_name,"
            if (has_den_table and has_den_col)
            else "NULL AS denomination_name, NULL AS denomination_symbol, NULL AS denomination_display_name,"
        )
        subj_select = "r.subject," if has_subject_col else "NULL AS subject,"
        add_select = "r.additional_text," if has_add_col else "NULL AS additional_text,"
        fv_num_select = "r.face_value_num," if has_fv_num_col else "NULL AS face_value_num,"
        fv_inscr_select = "r.face_value_inscription," if has_fv_inscr_col else "NULL AS face_value_inscription,"

        query = f"""
            SELECT r.id, r.category_id, {cat_select}
                   r.country_id, {cnt_select}
                   {sec_select}
                   {den_select}
                   r.title, {subj_select} r.issue_year,
                   r.face_value, {fv_num_select} {fv_inscr_select} {add_select} r.details
            FROM reference_item r
            {cat_join}
            {cnt_join}
            {sec_join}
            {den_join}
            WHERE r.id = ?
        """
        row = conn.execute(query, (item_id,)).fetchone()
        if not row:
            print(json.dumps({"success": True, "displayMessage": f"Item {item_id} not found; skipping."}))
            return 0

        cat_id = row["category_id"] or os.environ.get("OMNIX_CATEGORY_ID") or ""
        cat_name = row["category_name"] or ""
        if not _is_philatelic_category(cat_id, cat_name):
            print(json.dumps({"success": True, "displayMessage": f"Skipping non-philatelic item {item_id}."}))
            return 0

        details_dict = {}
        if row["details"]:
            try:
                parsed_details = json.loads(row["details"])
                if isinstance(parsed_details, dict):
                    details_dict = parsed_details
            except Exception:
                details_dict = {}

        item_payload = {
            "id": row["id"],
            "title": row["title"],
            "subject": row["subject"],
            "countryName": row["country_name"],
            "sectionName": row["section_name"],
            "denominationName": row["denomination_name"],
            "denominationSymbol": row["denomination_symbol"],
            "denominationDisplayName": row["denomination_display_name"],
            "issueYear": row["issue_year"],
            "faceValue": row["face_value"],
            "faceValueNum": row["face_value_num"],
            "faceValueInscription": row["face_value_inscription"],
            "additionalText": row["additional_text"],
            "details": dict(details_dict),
        }

        cleaned, changes = StampSanitizer.sanitize_item(item_payload)
        if not changes:
            print(json.dumps({"success": True, "displayMessage": f"Stamp {item_id} already sanitized."}))
            return 0

        new_title = cleaned.get("title")
        new_title = str(new_title).strip() if new_title and str(new_title).strip() else None
        new_subject = cleaned.get("subject")
        new_subject = str(new_subject).strip() if new_subject and str(new_subject).strip() else None
        new_fv = cleaned.get("faceValue") if "faceValue" in cleaned else row["face_value"]
        new_fv_num = cleaned.get("faceValueNum") if "faceValueNum" in cleaned else row["face_value_num"]
        new_fv_inscr = cleaned.get("faceValueInscription") if "faceValueInscription" in cleaned else row["face_value_inscription"]
        new_additional = cleaned.get("additionalText") if "additionalText" in cleaned else row["additional_text"]
        new_details = cleaned.get("details") if isinstance(cleaned.get("details"), dict) else dict(details_dict)

        set_clauses = ["title = ?", "face_value = ?", "details = ?"]
        params = [new_title, new_fv, json.dumps(new_details, ensure_ascii=False)]

        if has_subject_col:
            set_clauses.append("subject = ?")
            params.append(new_subject)
        if has_add_col:
            set_clauses.append("additional_text = ?")
            params.append(new_additional)
        if has_fv_num_col:
            set_clauses.append("face_value_num = ?")
            params.append(new_fv_num)
        if has_fv_inscr_col:
            set_clauses.append("face_value_inscription = ?")
            params.append(new_fv_inscr)
        if _has_column(conn, "reference_item", "updated_at"):
            set_clauses.append("updated_at = CURRENT_TIMESTAMP")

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
                    "displayMessage": f"Sanitized stamp {item_id} via hook ({len(changes)} change(s)).",
                }
            )
        )
        return 0
    finally:
        conn.close()


def _build_item_updates(item: dict, cleaned: dict) -> dict:
    item_updates = {}

    clean_title = cleaned.get("title")
    orig_title = item.get("title")
    if clean_title != orig_title:
        item_updates["title"] = clean_title if clean_title is not None else ""

    clean_subject = cleaned.get("subject")
    orig_subject = item.get("subject")
    if clean_subject != orig_subject:
        item_updates["subject"] = clean_subject if clean_subject is not None else ""

    clean_fv = cleaned.get("faceValue") if "faceValue" in cleaned else cleaned.get("face_value")
    orig_fv = item.get("faceValue") if "faceValue" in item else item.get("face_value")
    if clean_fv and clean_fv != orig_fv:
        item_updates["face_value"] = str(clean_fv)

    clean_fv_num = cleaned.get("faceValueNum") if "faceValueNum" in cleaned else cleaned.get("face_value_num")
    orig_fv_num = item.get("faceValueNum") if "faceValueNum" in item else item.get("face_value_num")
    if clean_fv_num is not None and clean_fv_num != orig_fv_num:
        item_updates["face_value_num"] = str(clean_fv_num)

    clean_fv_inscr = (
        cleaned.get("faceValueInscription")
        if "faceValueInscription" in cleaned
        else cleaned.get("face_value_inscription")
    )
    orig_fv_inscr = (
        item.get("faceValueInscription")
        if "faceValueInscription" in item
        else item.get("face_value_inscription")
    )
    if clean_fv_inscr and clean_fv_inscr != orig_fv_inscr:
        item_updates["face_value_inscription"] = str(clean_fv_inscr)

    orig_additional = item.get("additionalText") if "additionalText" in item else item.get("additional_text")
    clean_additional = cleaned.get("additionalText") if "additionalText" in cleaned else cleaned.get("additional_text")
    if clean_additional != orig_additional:
        item_updates["additional_text"] = clean_additional if clean_additional is not None else ""

    orig_details = item.get("details") if isinstance(item.get("details"), dict) else {}
    clean_details = cleaned.get("details") if isinstance(cleaned.get("details"), dict) else {}
    for k, v in clean_details.items():
        if orig_details.get(k) != v:
            item_updates[k] = str(v) if v is not None else ""
    for k in orig_details:
        if k not in clean_details:
            item_updates[k] = ""

    return item_updates


def main():
    try:
        hook_name = os.environ.get("OMNIX_HOOK_NAME") or os.environ.get("OMNIX_EVENT_NAME")
        hook_item_id = os.environ.get("OMNIX_ITEM_ID") or (sys.argv[1] if len(sys.argv) > 1 else None)
        hook_db_path = (
            sys.argv[2]
            if len(sys.argv) > 2
            else (sys.argv[1] if len(sys.argv) == 2 and sys.argv[1].endswith(".db") else None)
        )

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

        for item in items:
            if not isinstance(item, dict):
                continue
            cat_id = str(item.get("categoryId") or item.get("categoryCode") or "")
            cat_name = str(item.get("categoryName") or item.get("category") or "")
            if (cat_id or cat_name) and not _is_philatelic_category(cat_id, cat_name):
                continue

            item_id = item.get("id") or item.get("sku")
            cleaned, changes = StampSanitizer.sanitize_item(item)
            if changes:
                item_updates = _build_item_updates(item, cleaned)
                if item_updates:
                    modified_count += 1
                    if item_id:
                        bulk_updates[str(item_id)] = item_updates
                    single_updates = item_updates

        if modified_count > 0:
            msg = f"Successfully sanitized {modified_count} stamp(s)."
        else:
            msg = "All selected stamp data is already sanitized."

        action = "UPDATE_ITEMS" if is_list else "UPDATE_ITEM"
        print(
            json.dumps(
                {
                    "success": True,
                    "action": action,
                    "updates": single_updates,
                    "bulkUpdates": bulk_updates,
                    "displayMessage": msg,
                }
            )
        )
    except Exception as e:
        print(json.dumps({"success": False, "errorMessage": f"Error running stamp sanitizer plugin: {e}"}))


if __name__ == "__main__":
    main()
