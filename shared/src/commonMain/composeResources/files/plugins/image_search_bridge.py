#!/usr/bin/env python3
"""
Omnix Visual Image Search Bridge Plugin

Provides the user workflow for visual image searching:
1. Allows user to select an image from the local filesystem or capture one via smartphone / tablet.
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

# Add plugins dir and mobile_bridge dir to sys.path
SCRIPT_DIR = Path(__file__).resolve().parent
if str(SCRIPT_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPT_DIR))
MOBILE_BRIDGE_DIR = SCRIPT_DIR / "mobile_bridge"
if str(MOBILE_BRIDGE_DIR) not in sys.path:
    sys.path.insert(0, str(MOBILE_BRIDGE_DIR))

import numpy as np
import cv2

# Import feature extractors from image_indexer
try:
    from image_indexer import compute_phash, compute_dhash, extract_features
except ImportError:
    from .image_indexer import compute_phash, compute_dhash, extract_features

def process_query_image(img_bgr: np.ndarray) -> dict:
    """Computes pHash, dHash, and a base64-encoded thumbnail for Omnix visual search."""
    gray = cv2.cvtColor(img_bgr, cv2.COLOR_BGR2GRAY)
    phash = compute_phash(gray)
    dhash = compute_dhash(gray)

    # Generate a thumbnail (max 400px) for preview in Omnix results dialog
    h, w = img_bgr.shape[:2]
    max_dim = 400
    if max(h, w) > max_dim:
        scale = max_dim / float(max(h, w))
        thumb = cv2.resize(img_bgr, (int(w * scale), int(h * scale)), interpolation=cv2.INTER_AREA)
    else:
        thumb = img_bgr

    _, buffer = cv2.imencode('.jpg', thumb, [int(cv2.IMWRITE_JPEG_QUALITY), 85])
    thumb_b64 = "data:image/jpeg;base64," + base64.b64encode(buffer).decode("ascii")

    return {
        "success": True,
        "action": "IMAGE_SEARCH",
        "queryImageBase64": thumb_b64,
        "phash": phash,
        "dhash": dhash,
        "displayMessage": "Visual features extracted successfully."
    }

def choose_file_dialog() -> str:
    """Opens a native desktop file chooser for image selection with cross-platform fallbacks."""
    # 1. Try Zenity (standard on GNOME / Ubuntu / Linux desktops)
    if shutil.which("zenity"):
        try:
            cmd = [
                "zenity",
                "--file-selection",
                "--title=Select Image for Visual Search",
                "--file-filter=Image files | *.jpg *.jpeg *.png *.webp *.bmp *.tif *.tiff",
                "--file-filter=All files | *"
            ]
            res = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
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

def capture_mobile_photo() -> np.ndarray:
    """Launches the Omnix mobile bridge to capture and deskew a photo from smartphone."""
    try:
        from fastapi import FastAPI
        from pydantic import BaseModel
        from omnix_bridge import start_bridge
        from capture_image import process_image

        bridge_app = FastAPI()
        captured_img = [None]

        class ImageData(BaseModel):
            image_b64: str

        # Import UI endpoint from capture_image
        import capture_image
        bridge_app.get("/")(capture_image.get_ui)

        @bridge_app.post("/upload_b64")
        async def upload_b64(data: ImageData):
            try:
                header, encoded = data.image_b64.split(",", 1)
                raw_bytes = base64.b64decode(encoded)
                deskewed = process_image(raw_bytes)
                if deskewed is None:
                    import cv2
                    nparr = np.frombuffer(raw_bytes, np.uint8)
                    deskewed = cv2.imdecode(nparr, cv2.IMREAD_COLOR)
                captured_img[0] = deskewed
                if capture_image.ui_instance:
                    capture_image.ui_instance.root.after(0, lambda: capture_image.ui_instance.set_status("Done! Matching..."))
                    capture_image.ui_instance.root.after(500, capture_image.ui_instance.close)
                return {"status": "ok"}
            except Exception as e:
                print(f"Error processing mobile upload: {e}", file=sys.stderr)
                return {"status": "error", "message": str(e)}

        server, thread, tunnel_process, ui = start_bridge(bridge_app)
        capture_image.ui_instance = ui
        ui.start()

        server.should_exit = True
        thread.join()

        if isinstance(tunnel_process, list):
            if len(tunnel_process) > 0 and tunnel_process[0]:
                tunnel_process[0].kill()
        elif tunnel_process:
            tunnel_process.kill()

        return captured_img[0]
    except Exception as e:
        print(f"Mobile bridge error: {e}", file=sys.stderr)
        return None

def show_choice_dialog() -> str:
    """Displays a modal choice dialog: [Choose Image File] or [Scan with Phone / Tablet]."""
    # 1. Try Zenity (Linux)
    if shutil.which("zenity"):
        try:
            cmd = [
                "zenity",
                "--list",
                "--title=Omnix Visual Search",
                "--text=Choose how to provide the query image:",
                "--column=Action",
                "--column=Method",
                "--hide-column=1",
                "--print-column=1",
                "--width=440",
                "--height=240",
                "file", "📁  Choose Image from Computer...",
                "mobile", "📱  Capture Photo with Phone / Tablet..."
            ]
            res = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
            if res.returncode == 0:
                val = res.stdout.strip()
                if val in ("file", "mobile"):
                    return val
            return "cancel"
        except Exception:
            pass

    # 2. Try KDialog (KDE)
    if shutil.which("kdialog"):
        try:
            cmd = [
                "kdialog",
                "--menu", "Omnix Visual Search: Choose how to provide the query image:",
                "file", "📁 Choose Image from Computer...",
                "mobile", "📱 Capture Photo with Phone / Tablet..."
            ]
            res = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
            if res.returncode == 0:
                val = res.stdout.strip()
                if val in ("file", "mobile"):
                    return val
            return "cancel"
        except Exception:
            pass

    # 3. Try Tkinter (macOS / Windows / Python-tk)
    try:
        import tkinter as tk

        root = tk.Tk()
        root.title("Omnix Visual Search")
        root.geometry("420x240")
        root.resizable(False, False)
        root.eval('tk::PlaceWindow . center')

        title_lbl = tk.Label(
            root,
            text="Visual Image Search",
            font=("Arial", 16, "bold"),
            pady=10
        )
        title_lbl.pack()

        sub_lbl = tk.Label(
            root,
            text="How would you like to provide the search image?",
            font=("Arial", 10),
            fg="#555"
        )
        sub_lbl.pack(pady=5)

        btn_frame = tk.Frame(root)
        btn_frame.pack(pady=15)

        choice = [None]

        def on_file():
            choice[0] = "file"
            root.destroy()

        def on_mobile():
            choice[0] = "mobile"
            root.destroy()

        def on_cancel():
            choice[0] = "cancel"
            root.destroy()

        btn_file = tk.Button(
            btn_frame,
            text="📁 Choose Image from Computer...",
            font=("Arial", 11),
            width=32,
            pady=6,
            command=on_file
        )
        btn_file.pack(pady=4)

        btn_mobile = tk.Button(
            btn_frame,
            text="📱 Capture Photo with Phone / Tablet...",
            font=("Arial", 11),
            width=32,
            pady=6,
            command=on_mobile
        )
        btn_mobile.pack(pady=4)

        btn_cancel = tk.Button(
            root,
            text="Cancel",
            font=("Arial", 9),
            command=on_cancel
        )
        btn_cancel.pack(pady=5)

        root.protocol("WM_DELETE_WINDOW", on_cancel)
        root.mainloop()
        return choice[0] or "cancel"
    except Exception:
        pass

    return "cancel"

def main():
    args = sys.argv[1:]

    # Direct file specification (useful for automated testing or scripting)
    file_path = None
    if "--file" in args:
        idx = args.index("--file")
        if idx + 1 < len(args):
            file_path = args[idx + 1]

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

    # Interactive UI mode
    choice = show_choice_dialog()
    if choice == "file":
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
    elif choice == "mobile":
        img = capture_mobile_photo()
        if img is None:
            emit_json({"success": False, "action": "NONE", "displayMessage": "Mobile camera capture cancelled or timed out."})
            sys.exit(0)
        result = process_query_image(img)
        emit_json(result)
    else:
        emit_json({"success": False, "action": "NONE", "displayMessage": "Visual search cancelled."})

if __name__ == "__main__":
    main()
