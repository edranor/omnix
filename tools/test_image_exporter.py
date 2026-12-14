#!/usr/bin/env python3
"""
Unit tests for image_exporter.py filename formatting, collision disambiguation,
and full-database vs single-item export behavior.
"""

import json
import sqlite3
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

PLUGINS_DIR = (
    Path(__file__).resolve().parent.parent
    / "shared"
    / "src"
    / "commonMain"
    / "composeResources"
    / "files"
    / "plugins"
)
sys.path.insert(0, str(PLUGINS_DIR))

import image_exporter  # noqa: E402

JPG_BYTES_A = b"\xff\xd8\xff\xe0AAAA"
JPG_BYTES_B = b"\xff\xd8\xff\xe0BBBB"
JPG_BYTES_C = b"\xff\xd8\xff\xe0CCCC"


class TestImageExporter(unittest.TestCase):
    def test_format_export_filename_preserves_matching_source_ref(self):
        out = image_exporter.format_export_filename(
            raw_filename="colnect-1061974-King-George-VI.jpg",
            source_name="Colnect",
            source_ref="1061974",
            image_bytes=JPG_BYTES_A,
            item_id="uuid-1",
        )
        self.assertEqual(out, "colnect-1061974-King-George-VI.jpg")

    def test_format_export_filename_rewrites_mismatched_source_ref_and_omnix_uuid(self):
        # Image clipped from another Colnect variant (286735) attached to item 586644
        out1 = image_exporter.format_export_filename(
            raw_filename="colnect-286735-Chaconia-back.jpg",
            source_name="Colnect",
            source_ref="586644",
            image_bytes=JPG_BYTES_A,
            item_id="uuid-1",
        )
        self.assertEqual(out1, "Colnect-586644-Chaconia-back.jpg")

        # Image with stale omnix-<uuid>- prefix on an item that has Colnect source_ref
        out2 = image_exporter.format_export_filename(
            raw_filename="omnix-7f1a584b-67c6-4ec0-ad63-909a697b6719-obverse.jpg",
            source_name="Colnect",
            source_ref="5591_1ca16ccf",
            image_bytes=JPG_BYTES_A,
            item_id="7f1a584b-67c6-4ec0-ad63-909a697b6719",
        )
        self.assertEqual(out2, "Colnect-5591_1ca16ccf-obverse.jpg")

        # Leading hyphen in raw_filename should not produce double-hyphen
        out3 = image_exporter.format_export_filename(
            raw_filename="-Penny-George-VI",
            source_name="Colnect",
            source_ref="5591_1ca16ccf",
            image_bytes=JPG_BYTES_A,
            item_id="uuid-2",
        )
        self.assertEqual(out3, "Colnect-5591_1ca16ccf-Penny-George-VI.jpg")

    def test_deduplicate_disambiguates_distinct_blobs_with_same_filename(self):
        rows = [
            (None, JPG_BYTES_A, image_exporter.calculate_sha256(JPG_BYTES_A), "Colnect", "586644", "item-1"),
            (None, JPG_BYTES_B, image_exporter.calculate_sha256(JPG_BYTES_B), "Colnect", "586644", "item-1"),
            # Exact duplicate (same filename + same hash) should still be skipped
            (None, JPG_BYTES_A, image_exporter.calculate_sha256(JPG_BYTES_A), "Colnect", "586644", "item-1"),
        ]
        entries = image_exporter._deduplicate_export_entries(rows)
        names = [e[0] for e in entries]
        self.assertEqual(names, ["Colnect-586644.jpg", "Colnect-586644-2.jpg"])

    def test_table_context_multi_item_stdin_exports_entire_database(self):
        script = PLUGINS_DIR / "image_exporter.py"
        with tempfile.TemporaryDirectory() as tmpdir:
            tmp = Path(tmpdir)
            db_path = tmp / "test.db"
            export_dir = tmp / "out"

            conn = sqlite3.connect(str(db_path))
            conn.execute("CREATE TABLE data_source (id TEXT PRIMARY KEY, name TEXT)")
            conn.execute("CREATE TABLE reference_item (id TEXT PRIMARY KEY, data_source_id TEXT, data_source_item_id TEXT)")
            conn.execute("CREATE TABLE images (hash TEXT PRIMARY KEY, image_data BLOB)")
            conn.execute("CREATE TABLE reference_item_image (id TEXT PRIMARY KEY, reference_item_id TEXT, image_hash TEXT, original_filename TEXT)")
            conn.execute("CREATE TABLE inventory_item (id TEXT PRIMARY KEY, reference_item_id TEXT)")
            conn.execute("CREATE TABLE inventory_item_image (id TEXT PRIMARY KEY, inventory_item_id TEXT, image_hash TEXT, original_filename TEXT)")

            conn.execute("INSERT INTO data_source VALUES ('ds_col', 'Colnect')")
            items = [
                ("item-1", "1001", "front.jpg", JPG_BYTES_A),
                ("item-2", "1002", "front.jpg", JPG_BYTES_B),
                ("item-3", "1003", "front.jpg", JPG_BYTES_C),
            ]
            for item_id, ref, fname, blob in items:
                h = image_exporter.calculate_sha256(blob)
                conn.execute("INSERT INTO reference_item VALUES (?, 'ds_col', ?)", (item_id, ref))
                conn.execute("INSERT INTO images VALUES (?, ?)", (h, blob))
                conn.execute("INSERT INTO reference_item_image VALUES (?, ?, ?, ?)", (f"img-{item_id}", item_id, h, fname))
            conn.commit()
            conn.close()

            # Simulate paginated table-context invocation (only 2 of 3 items piped on stdin, no --all flag)
            stdin_payload = json.dumps([{"id": "item-1"}, {"id": "item-2"}])
            proc = subprocess.run(
                [sys.executable, str(script), "--export-dir", str(export_dir), "--db", str(db_path)],
                input=stdin_payload,
                text=True,
                capture_output=True,
                check=True,
            )
            res = json.loads(proc.stdout.strip().splitlines()[-1])
            self.assertTrue(res["success"])
            exported_files = sorted(p.name for p in export_dir.iterdir())
            self.assertEqual(
                exported_files,
                [
                    "Colnect-1001-front.jpg",
                    "Colnect-1002-front.jpg",
                    "Colnect-1003-front.jpg",
                ],
            )


if __name__ == "__main__":
    unittest.main()
