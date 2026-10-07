#!/usr/bin/env python3
"""
Omnix Visual Image Search Bridge Plugin

Provides the user workflow for visual image searching:
1. Allows user to select an image from the local filesystem.
2. Extracts OpenCV perceptual features (pHash, dHash, thumbnail).
3. Transmits visual features to Omnix via JSON IPC for fast in-app Kotlin matching.
"""

import sys
import os
import json
import base64
import subprocess
import shutil
from pathlib import Path

# Add plugins dir to sys.path
SCRIPT_DIR = Path(__file__).resolve().parent
if str(SCRIPT_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPT_DIR))

import numpy as np
import cv2

# Import feature extractors from image_indexer
try:
    from image_indexer import (
        compute_phash,
        compute_dhash,
        extract_features,
        compute_color_histogram,
        compute_orb_features,
        auto_orient_stamp,
        compute_stamp_cartouche_hashes,
        segment_collectible_item,
        extract_stamp_text,
        extract_stamp_candidates,
        process_query_image,
    )
except ImportError:
    from .image_indexer import (
        compute_phash,
        compute_dhash,
        extract_features,
        compute_color_histogram,
        compute_orb_features,
        auto_orient_stamp,
        compute_stamp_cartouche_hashes,
        segment_collectible_item,
        extract_stamp_text,
        extract_stamp_candidates,
        process_query_image,
    )

def get_dialog_env() -> dict:
    """Provides custom GTK3/GTK4 environment with pronounced window borders and drop-shadows."""
    custom_env = os.environ.copy()
    try:
        import tempfile
        tmp_gtk_dir = os.path.join(tempfile.gettempdir(), "omnix_gtk_dialog")
        for gtk_ver in ("gtk-4.0", "gtk-3.0"):
            v_dir = os.path.join(tmp_gtk_dir, gtk_ver)
            os.makedirs(v_dir, exist_ok=True)
            css_path = os.path.join(v_dir, "gtk.css")
            with open(css_path, "w") as f:
                f.write("""
window, dialog, .dialog {
    border: 2px solid #5f6368;
    border-radius: 12px;
    box-shadow: 0 16px 40px rgba(0, 0, 0, 0.45);
}
headerbar {
    border-bottom: 1px solid #d0d7de;
}
""")
        custom_env["XDG_CONFIG_HOME"] = tmp_gtk_dir
    except Exception:
        pass
    return custom_env

def choose_file_dialog() -> str:
    """Opens a native desktop file chooser for image selection with cross-platform fallbacks."""
    # 1. Try Zenity (standard on GNOME / Ubuntu / Linux desktops)
    if shutil.which("zenity"):
        try:
            cmd = [
                "zenity",
                "--file-selection",
                "--modal",
                "--title=Select Image for Visual Search",
                "--file-filter=Image files | *.jpg *.jpeg *.png *.webp *.bmp *.tif *.tiff",
                "--file-filter=All files | *"
            ]
            res = subprocess.run(cmd, env=get_dialog_env(), stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
            if res.returncode == 0:
                return res.stdout.strip()
            return ""
        except Exception:
            pass

    # 2. Try KDialog (KDE desktops)
    if shutil.which("kdialog"):
        try:
            cmd = [
                "kdialog",
                "--getopenfilename",
                os.path.expanduser("~"),
                "*.jpg *.jpeg *.png *.webp *.bmp *.tif *.tiff | Image files\n* | All files"
            ]
            res = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
            if res.returncode == 0:
                return res.stdout.strip()
            return ""
        except Exception:
            pass

    # 3. Try Tkinter (Windows, macOS, or systems with python-tk installed)
    try:
        import tkinter as tk
        from tkinter import filedialog

        root = tk.Tk()
        root.withdraw()
        root.attributes("-topmost", True)
        file_path = filedialog.askopenfilename(
            title="Select Image for Visual Search",
            filetypes=[
                ("Image files", "*.jpg *.jpeg *.png *.webp *.bmp *.tif *.tiff"),
                ("All files", "*.*")
            ]
        )
        root.destroy()
        return file_path
    except Exception:
        pass

    return ""

def main():
    args = sys.argv[1:]

    # Direct file specification (useful for automated testing or scripting)
    file_path = None
    if "--file" in args:
        idx = args.index("--file")
        if idx + 1 < len(args):
            file_path = args[idx + 1]
    elif args and not args[0].startswith("-"):
        file_path = args[0]

    def emit_json(data: dict):
        print(json.dumps(data))
        sys.stdout.flush()

    if file_path:
        if not os.path.exists(file_path):
            emit_json({"success": False, "errorMessage": f"File not found: {file_path}"})
            sys.exit(1)
        img = cv2.imread(file_path)
        if img is None:
            emit_json({"success": False, "errorMessage": f"Unable to decode image: {file_path}"})
            sys.exit(1)
        result = process_query_image(img)
        emit_json(result)
        sys.exit(0)

    # Interactive UI mode: prompt user to select an image from disk
    chosen_path = choose_file_dialog()
    if not chosen_path:
        emit_json({"success": False, "action": "NONE", "displayMessage": "Visual search cancelled."})
        sys.exit(0)
    img = cv2.imread(chosen_path)
    if img is None:
        emit_json({"success": False, "errorMessage": f"Could not read selected image: {chosen_path}"})
        sys.exit(1)
    result = process_query_image(img)
    emit_json(result)

if __name__ == "__main__":
    main()
