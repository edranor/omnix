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
    )

def extract_stamp_candidates(img_bgr: np.ndarray) -> list:
    """Extracts candidate image crops (e.g. segmented stamp vs full frame).

    Relies on segment_collectible_item to isolate items on backgrounds (scanner lids,
    cards, cutting mats) while strictly preserving already-isolated stamps to avoid
    inadvertently slicing out internal high-contrast artwork (e.g. buildings, portraits).
    """
    candidates = [img_bgr]
    try:
        segmented = segment_collectible_item(img_bgr)
        if segmented is not img_bgr and segmented.size > 0 and segmented.shape != img_bgr.shape:
            candidates.append(segmented)
    except Exception:
        pass
    return candidates

def process_query_image(img_bgr: np.ndarray) -> dict:
    """Computes multi-orientation pHash, dHash, and a base64-encoded thumbnail for Omnix visual search."""
    if img_bgr is None or img_bgr.size == 0:
        return {"success": False, "errorMessage": "Empty image provided."}

    # Fast pre-scale normalization:
    # High-resolution camera/phone photos (e.g. 4000x3000) cause multi-orientation rotations
    # and feature extractors to take 2-3 seconds. Pre-scaling to 800px max dimension accelerates
    # query processing by ~6x (< 350ms) while retaining full philatelic detail and perforations.
    h_orig, w_orig = img_bgr.shape[:2]
    if max(h_orig, w_orig) > 800:
        scale_norm = 800.0 / float(max(h_orig, w_orig))
        img_bgr = cv2.resize(img_bgr, (int(w_orig * scale_norm), int(h_orig * scale_norm)), interpolation=cv2.INTER_AREA)

    candidates = extract_stamp_candidates(img_bgr)
    best_img = candidates[-1] if len(candidates) > 1 else img_bgr

    # Auto-orient sideways stamp if text / baseline orientation indicates rotation
    oriented = auto_orient_stamp(best_img)
    if oriented is not best_img:
        best_img = oriented
        candidates.append(best_img)

    query_phashes = []
    query_dhashes = []

    for c_img in candidates:
        c_gray = cv2.cvtColor(c_img, cv2.COLOR_BGR2GRAY)
        rot0 = c_gray
        rot90 = cv2.rotate(c_gray, cv2.ROTATE_90_CLOCKWISE)
        rot180 = cv2.rotate(c_gray, cv2.ROTATE_180)
        rot270 = cv2.rotate(c_gray, cv2.ROTATE_90_COUNTERCLOCKWISE)

        for rot in (rot0, rot90, rot180, rot270):
            p = compute_phash(rot)
            d = compute_dhash(rot)
            if p not in query_phashes:
                query_phashes.append(p)
            if d not in query_dhashes:
                query_dhashes.append(d)

    # Primary hashes (rot 0 of best image)
    primary_gray = cv2.cvtColor(best_img, cv2.COLOR_BGR2GRAY)
    primary_phash = compute_phash(primary_gray)
    primary_dhash = compute_dhash(primary_gray)

    # Generate a thumbnail (max 400px) of best_img for preview in Omnix results dialog
    h, w = best_img.shape[:2]
    aspect_ratio = round(float(w) / float(h), 4) if h > 0 else 1.0
    max_dim = 400
    if max(h, w) > max_dim:
        scale = max_dim / float(max(h, w))
        thumb = cv2.resize(best_img, (int(w * scale), int(h * scale)), interpolation=cv2.INTER_AREA)
    else:
        thumb = best_img

    _, buffer = cv2.imencode('.jpg', thumb, [int(cv2.IMWRITE_JPEG_QUALITY), 85])
    thumb_b64 = "data:image/jpeg;base64," + base64.b64encode(buffer).decode("ascii")

    # Generate HSV color histogram (4x4x4 bins, 64 float32 values, 256 bytes)
    try:
        color_hist_bytes = compute_color_histogram(best_img)
        color_hist_b64 = base64.b64encode(color_hist_bytes).decode("ascii")
    except Exception:
        color_hist_b64 = None

    # Extract ORB keypoints and descriptors at normalized 480px catalog scale
    try:
        if max(h, w) > 480:
            scale_orb = 480.0 / float(max(h, w))
            orb_img = cv2.resize(best_img, (int(w * scale_orb), int(h * scale_orb)), interpolation=cv2.INTER_AREA)
        else:
            orb_img = best_img
        orb_gray = cv2.cvtColor(orb_img, cv2.COLOR_BGR2GRAY)
        orb_kp_count, orb_des_bytes = compute_orb_features(orb_gray)
        orb_des_b64 = base64.b64encode(orb_des_bytes).decode("ascii") if orb_des_bytes is not None else None
    except Exception:
        orb_kp_count = 0
        orb_des_b64 = None

    # 5. Extract mathematical cartouche / value tablet hashes (bottom & top margins)
    try:
        cart_phash, cart_dhash = compute_stamp_cartouche_hashes(best_img)
    except Exception:
        cart_phash, cart_dhash = 0, 0

    # 6. Extract lightweight query text / denomination tokens using OCR
    try:
        query_text = extract_stamp_text(best_img)
    except Exception:
        query_text = None

    return {
        "success": True,
        "action": "IMAGE_SEARCH",
        "queryImageBase64": thumb_b64,
        "aspectRatio": aspect_ratio,
        "colorHistBase64": color_hist_b64,
        "orbDescriptorsBase64": orb_des_b64,
        "orbKeypointCount": orb_kp_count,
        "phash": primary_phash,
        "dhash": primary_dhash,
        "cartouchePhash": cart_phash,
        "cartoucheDhash": cart_dhash,
        "queryPhashes": query_phashes,
        "queryDhashes": query_dhashes,
        "queryText": query_text if query_text else None,
        "displayMessage": "Visual features extracted successfully."
    }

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
        bridge_app.get("/tunnel_url")(capture_image.get_tunnel_url)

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
                "--modal",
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
            res = subprocess.run(cmd, env=get_dialog_env(), stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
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
