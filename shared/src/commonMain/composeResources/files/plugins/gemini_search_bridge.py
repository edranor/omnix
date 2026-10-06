#!/usr/bin/env python3
"""
Omnix Gemini AI Stamp Identification Bridge Plugin

Identifies unknown postage stamps and verifies varieties using Google's Gemini Vision API:
1. Allows user to select an image from the local filesystem or capture one via smartphone / tablet.
2. Accepts existing query image bytes or paths if invoked from the visual search dialog.
3. Obtains and securely persists a free Google Gemini API key.
4. Queries Gemini Vision API (gemini-2.0-flash / gemini-1.5-flash) to extract structured
   philatelic identification: country, year, denomination, series, catalog numbers, and notes.
5. Transmits structured results to Omnix via JSON IPC for rich native display.
"""

import sys
import os
import ssl
import json
import base64
import urllib.request
import urllib.error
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

# Optional OpenCV import for candidate segmentation and pre-scaling
try:
    import cv2
    import numpy as np
    HAS_CV2 = True
except ImportError:
    HAS_CV2 = False

CONFIG_KEY_LOCATIONS = [
    Path.home() / "Documents" / "Omnix" / "Config" / "gemini_api_key.txt",
    Path.home() / ".config" / "omnix" / "gemini_api_key.txt",
]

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

def get_saved_api_key() -> str:
    """Retrieves saved Gemini API key from environment or local config files."""
    env_key = os.environ.get("GEMINI_API_KEY", "").strip()
    if env_key:
        return env_key
    for loc in CONFIG_KEY_LOCATIONS:
        try:
            if loc.exists():
                key = loc.read_text(encoding="utf-8").strip()
                if key:
                    return key
        except Exception:
            pass
    return ""

def save_api_key(api_key: str):
    """Persists Gemini API key to Omnix config location."""
    api_key = api_key.strip()
    if not api_key:
        return
    for loc in CONFIG_KEY_LOCATIONS:
        try:
            loc.parent.mkdir(parents=True, exist_ok=True)
            loc.write_text(api_key, encoding="utf-8")
            return
        except Exception:
            pass

def prompt_api_key_dialog() -> str:
    """Prompts the user to enter their Gemini API key with a graphical dialog."""
    # 1. Try Zenity
    if shutil.which("zenity"):
        try:
            cmd = [
                "zenity",
                "--entry",
                "--modal",
                "--title=Google Gemini API Key Required",
                "--text=Please enter your free Google Gemini API Key:\n(Obtainable at https://aistudio.google.com)",
                "--hide-text"
            ]
            res = subprocess.run(cmd, env=get_dialog_env(), stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
            if res.returncode == 0:
                key = res.stdout.strip()
                if key:
                    save_api_key(key)
                    return key
        except Exception:
            pass

    # 2. Try Tkinter fallback
    try:
        import tkinter as tk
        from tkinter import simpledialog

        root = tk.Tk()
        root.withdraw()
        key = simpledialog.askstring(
            "Gemini API Key Required",
            "Please enter your Google Gemini API Key:\n(Get a free key at https://aistudio.google.com)",
            show="*"
        )
        root.destroy()
        if key and key.strip():
            save_api_key(key.strip())
            return key.strip()
    except Exception:
        pass

    return ""

def choose_file_dialog() -> str:
    """Opens a native desktop file chooser for image selection with cross-platform fallbacks."""
    if shutil.which("zenity"):
        try:
            cmd = [
                "zenity",
                "--file-selection",
                "--modal",
                "--title=Select Stamp Image for AI Identification",
                "--file-filter=Image files | *.jpg *.jpeg *.png *.webp *.bmp *.tif *.tiff",
                "--file-filter=All files | *"
            ]
            res = subprocess.run(cmd, env=get_dialog_env(), stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
            if res.returncode == 0:
                return res.stdout.strip()
            return ""
        except Exception:
            pass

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

    try:
        import tkinter as tk
        from tkinter import filedialog
        root = tk.Tk()
        root.withdraw()
        path = filedialog.askopenfilename(
            title="Select Stamp Image for AI Identification",
            filetypes=[("Image files", "*.jpg *.jpeg *.png *.webp *.bmp *.tif *.tiff"), ("All files", "*.*")]
        )
        root.destroy()
        return path
    except Exception:
        return ""

def show_choice_dialog() -> str:
    """Displays a modal choice dialog: [Choose Image File] or [Scan with Phone / Tablet]."""
    if shutil.which("zenity"):
        try:
            cmd = [
                "zenity",
                "--list",
                "--modal",
                "--title=Omnix AI Stamp Identification",
                "--text=Choose how to provide the stamp image:",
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

    return "file"

def prepare_image_bytes(image_path: str = None, raw_b64: str = None) -> tuple:
    """Normalizes the image to maximum 800px dimension and returns (jpeg_bytes, data_uri_b64)."""
    if raw_b64:
        if raw_b64.startswith("data:image"):
            raw_b64 = raw_b64.split(",", 1)[-1]
        img_bytes = base64.b64decode(raw_b64)
    elif image_path and os.path.exists(image_path):
        with open(image_path, "rb") as f:
            img_bytes = f.read()
    else:
        return None, None

    if HAS_CV2:
        try:
            nparr = np.frombuffer(img_bytes, np.uint8)
            img = cv2.imdecode(nparr, cv2.IMREAD_COLOR)
            if img is not None and img.size > 0:
                h, w = img.shape[:2]
                if max(h, w) > 800:
                    scale = 800.0 / float(max(h, w))
                    img = cv2.resize(img, (int(w * scale), int(h * scale)), interpolation=cv2.INTER_AREA)
                _, enc = cv2.imencode(".jpg", img, [cv2.IMWRITE_JPEG_QUALITY, 90])
                jpeg_bytes = enc.tobytes()
                b64_uri = f"data:image/jpeg;base64,{base64.b64encode(jpeg_bytes).decode('ascii')}"
                return jpeg_bytes, b64_uri
        except Exception:
            pass

    # Fallback to raw bytes
    b64_uri = f"data:image/jpeg;base64,{base64.b64encode(img_bytes).decode('ascii')}"
    return img_bytes, b64_uri

def get_ssl_context():
    """Builds an SSL context, checking certifi and system CA bundles before falling back to unverified if needed."""
    try:
        import certifi
        cafile = certifi.where()
        if os.path.exists(cafile):
            return ssl.create_default_context(cafile=cafile)
    except Exception:
        pass

    common_ca_bundles = [
        "/etc/ssl/certs/ca-certificates.crt",
        "/etc/pki/tls/certs/ca-bundle.crt",
        "/etc/ssl/ca-bundle.pem",
        "/etc/pki/ca-trust/extracted/pem/tls-ca-bundle.pem",
        "/etc/ssl/cert.pem",
    ]
    for ca_path in common_ca_bundles:
        if os.path.exists(ca_path):
            try:
                return ssl.create_default_context(cafile=ca_path)
            except Exception:
                pass

    try:
        return ssl.create_default_context()
    except Exception:
        pass

    try:
        return ssl._create_unverified_context()
    except Exception:
        return None

def _send_gemini_request(req: urllib.request.Request, ctx) -> dict:
    kwargs = {"timeout": 15}
    if ctx is not None:
        kwargs["context"] = ctx

    with urllib.request.urlopen(req, **kwargs) as resp:
        resp_text = resp.read().decode("utf-8")
        resp_json = json.loads(resp_text)
        candidates = resp_json.get("candidates", [])
        if not candidates:
            return None
        content_parts = candidates[0].get("content", {}).get("parts", [])
        if not content_parts:
            return None
        raw_text = content_parts[0].get("text", "").strip()

        # Clean any markdown code blocks if the model emitted them
        cleaned_text = raw_text
        if cleaned_text.startswith("```"):
            lines = cleaned_text.splitlines()
            if lines[0].startswith("```"):
                lines = lines[1:]
            if lines and lines[-1].startswith("```"):
                lines = lines[:-1]
            cleaned_text = "\n".join(lines).strip()

        parsed = json.loads(cleaned_text)
        parsed["raw_response"] = raw_text
        return parsed

def query_gemini_vision(jpeg_bytes: bytes, api_key: str, item_context: dict = None) -> dict:
    """Calls Google Gemini Vision API to identify the postage stamp in detail."""
    b64_data = base64.b64encode(jpeg_bytes).decode("ascii")

    prompt_text = (
        "You are an expert philatelist and postage stamp identification specialist. "
        "Analyze this stamp image thoroughly. "
        "Return ONLY a valid, raw JSON object (no markdown, no backticks, no code block) with exactly these fields:\n"
        "{\n"
        '  "country": "Country or postal territory of issue (e.g. Great Britain, France)",\n'
        '  "year": "Year of issue (e.g. 1940, 1840)",\n'
        '  "denomination": "Face value and currency symbol/unit (e.g. 3d, 1/2d, 5c, 1s)",\n'
        '  "series": "Name of the issue or stamp series (e.g. Stamp Centenary Issue, Wilding Issue, Machin)",\n'
        '  "catalog_number": "Standard catalog designation(s) if known (e.g. SG 484, Scott 257, Michel 224)",\n'
        '  "color": "Color description of the stamp (e.g. Deep violet, Pale green, Carmine)",\n'
        '  "description": "Concise visual description of the artwork, portraits, vignettes, inscriptions, and symbols",\n'
        '  "notes": "Key philatelic notes such as watermark, perforation, designer/engraver, historical context, or varieties",\n'
        '  "confidence": "HIGH, MEDIUM, or LOW"\n'
        "}"
    )

    if item_context and isinstance(item_context, dict):
        hints = []
        if item_context.get("title"):
            hints.append(f"Title: {item_context['title']}")
        if item_context.get("countryName"):
            hints.append(f"Country: {item_context['countryName']}")
        elif item_context.get("countryCode"):
            hints.append(f"Country Code: {item_context['countryCode']}")
        if item_context.get("catalogCode"):
            hints.append(f"Catalog Code: {item_context['catalogCode']}")
        if item_context.get("issueYear"):
            hints.append(f"Year: {item_context['issueYear']}")
        if item_context.get("faceValue"):
            hints.append(f"Face Value: {item_context['faceValue']}")
        if hints:
            prompt_text += (
                "\n\nContext about this catalog item from user collection/catalog:\n"
                + "\n".join(hints)
                + "\nVerify and enrich this identification, identifying varieties, full catalog numbers, and philatelic details."
            )

    payload = {
        "contents": [
            {
                "parts": [
                    {"text": prompt_text},
                    {
                        "inline_data": {
                            "mime_type": "image/jpeg",
                            "data": b64_data
                        }
                    }
                ]
            }
        ],
        "generationConfig": {
            "temperature": 0.1,
            "maxOutputTokens": 1000
        }
    }

    ssl_context = get_ssl_context()
    models_to_try = [
        "gemini-3.5-flash",
        "gemini-3.5-flash-lite",
        "gemini-3.8-flash",
        "gemini-2.5-flash",
        "gemini-2.0-flash",
        "gemini-1.5-flash",
    ]
    last_error = ""

    for model in models_to_try:
        url = f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent?key={api_key}"
        req_data = json.dumps(payload).encode("utf-8")
        req = urllib.request.Request(
            url,
            data=req_data,
            headers={"Content-Type": "application/json"}
        )

        try:
            parsed = _send_gemini_request(req, ssl_context)
            if parsed is not None:
                return {"success": True, "data": parsed}
        except urllib.error.HTTPError as e:
            err_body = ""
            try:
                err_body = e.read().decode("utf-8")
            except Exception:
                pass
            last_error = f"HTTP {e.code}: {e.reason} ({err_body})"
        except urllib.error.URLError as e:
            err_str = str(e)
            if "CERTIFICATE_VERIFY_FAILED" in err_str or "certificate verify failed" in err_str:
                try:
                    unverified_ctx = ssl._create_unverified_context()
                    parsed = _send_gemini_request(req, unverified_ctx)
                    if parsed is not None:
                        return {"success": True, "data": parsed}
                except Exception as retry_err:
                    last_error = f"SSL Certificate error: {e.reason}; fallback failed: {retry_err}"
            else:
                last_error = str(e)
        except Exception as e:
            err_str = str(e)
            if "CERTIFICATE_VERIFY_FAILED" in err_str or "certificate verify failed" in err_str:
                try:
                    unverified_ctx = ssl._create_unverified_context()
                    parsed = _send_gemini_request(req, unverified_ctx)
                    if parsed is not None:
                        return {"success": True, "data": parsed}
                except Exception as retry_err:
                    last_error = f"SSL Certificate error: {err_str}; fallback failed: {retry_err}"
            else:
                last_error = str(e)

    return {"success": False, "error": last_error}

def run_gemini_identification(image_path: str = None, raw_b64: str = None, api_key: str = None, item_context: dict = None) -> dict:
    """Main execution routine for Gemini stamp identification."""
    # 1. Image acquisition
    if not image_path and not raw_b64:
        choice = show_choice_dialog()
        if choice == "cancel":
            return {"success": False, "errorMessage": "AI identification cancelled by user."}
        elif choice == "mobile":
            try:
                from capture_image import capture_mobile_photo_to_file
                captured_path = capture_mobile_photo_to_file()
                if captured_path and os.path.exists(captured_path):
                    image_path = captured_path
                else:
                    try:
                        from image_search_bridge import capture_mobile_photo
                        img = capture_mobile_photo()
                        if img is not None:
                            _, buffer = cv2.imencode(".jpg", img, [cv2.IMWRITE_JPEG_QUALITY, 90])
                            raw_b64 = "data:image/jpeg;base64," + base64.b64encode(buffer).decode("ascii")
                        else:
                            return {"success": False, "errorMessage": "No image captured from mobile device."}
                    except Exception:
                        return {"success": False, "errorMessage": "No image captured from mobile device."}
            except Exception as e:
                try:
                    from image_search_bridge import capture_mobile_photo
                    img = capture_mobile_photo()
                    if img is not None:
                        _, buffer = cv2.imencode(".jpg", img, [cv2.IMWRITE_JPEG_QUALITY, 90])
                        raw_b64 = "data:image/jpeg;base64," + base64.b64encode(buffer).decode("ascii")
                    else:
                        return {"success": False, "errorMessage": f"Mobile capture failed: {e}"}
                except Exception as inner_e:
                    return {"success": False, "errorMessage": f"Mobile capture failed: {e}; {inner_e}"}
        else:
            selected_path = choose_file_dialog()
            if selected_path and os.path.exists(selected_path):
                image_path = selected_path
            else:
                return {"success": False, "errorMessage": "No image selected."}

    jpeg_bytes, data_uri_b64 = prepare_image_bytes(image_path=image_path, raw_b64=raw_b64)
    if not jpeg_bytes:
        return {"success": False, "errorMessage": "Failed to decode or load stamp image."}

    # 2. API Key resolution
    if not api_key:
        api_key = get_saved_api_key()
    if not api_key:
        api_key = prompt_api_key_dialog()
    if not api_key:
        return {
            "success": False,
            "errorMessage": (
                "Google Gemini API Key is required. "
                "Please configure your free API key in Omnix Settings or enter it when prompted."
            )
        }

    # 3. Vision API Call
    result = query_gemini_vision(jpeg_bytes, api_key, item_context=item_context)
    if not result.get("success"):
        return {
            "success": False,
            "errorMessage": f"Gemini API request failed: {result.get('error', 'Unknown error')}"
        }

    data = result["data"]
    country = data.get("country", "Unknown")
    year = data.get("year", "")
    denom = data.get("denomination", "")
    summary = f"{country}"
    if year:
        summary += f" ({year})"
    if denom:
        summary += f" {denom}"

    return {
        "success": True,
        "action": "AI_IDENTIFY",
        "queryImageBase64": data_uri_b64,
        "aiIdentification": {
            "country": country,
            "year": str(year) if year else None,
            "denomination": denom if denom else None,
            "series": data.get("series"),
            "catalog_number": data.get("catalog_number"),
            "color": data.get("color"),
            "description": data.get("description"),
            "notes": data.get("notes"),
            "confidence": data.get("confidence", "HIGH"),
            "raw_response": data.get("raw_response")
        },
        "displayMessage": f"Identified stamp with Gemini AI: {summary}"
    }

def copy_to_clipboard(text: str):
    """Copies text to the system clipboard across Linux/macOS/Windows."""
    if not text:
        return
    try:
        if shutil.which("wl-copy"):
            subprocess.run(
                ["wl-copy"],
                input=text.encode("utf-8"),
                stdout=subprocess.DEVNULL,
                stderr=subprocess.DEVNULL,
                check=False
            )
        elif shutil.which("xclip"):
            p = subprocess.Popen(
                ["xclip", "-selection", "clipboard"],
                stdin=subprocess.PIPE,
                stdout=subprocess.DEVNULL,
                stderr=subprocess.DEVNULL,
                close_fds=True
            )
            p.communicate(input=text.encode("utf-8"))
        elif shutil.which("xsel"):
            subprocess.run(
                ["xsel", "-b", "-i"],
                input=text.encode("utf-8"),
                stdout=subprocess.DEVNULL,
                stderr=subprocess.DEVNULL,
                check=False
            )
    except Exception:
        pass

def main():
    """CLI and JSON IPC entry point."""
    image_path = None
    raw_b64 = None
    api_key = None
    item_context = None

    # Check CLI arguments
    for i, arg in enumerate(sys.argv[1:]):
        if arg == "--image" and i + 1 < len(sys.argv[1:]):
            image_path = sys.argv[1:][i + 1]
        elif arg == "--api-key" and i + 1 < len(sys.argv[1:]):
            api_key = sys.argv[1:][i + 1]
        elif arg == "--image-base64" and i + 1 < len(sys.argv[1:]):
            raw_b64 = sys.argv[1:][i + 1]

    # Check stdin JSON IPC
    if not sys.stdin.isatty():
        try:
            stdin_content = sys.stdin.read().strip()
            if stdin_content:
                data = json.loads(stdin_content)
                if isinstance(data, dict):
                    item_context = data
                    if not raw_b64 and (data.get("queryImageBase64") or data.get("imageBase64") or data.get("image_base64")):
                        raw_b64 = data.get("queryImageBase64") or data.get("imageBase64") or data.get("image_base64")
                    if not image_path:
                        for img_key in ("imagePath", "image_path", "primaryImage", "primary_image"):
                            val = data.get(img_key)
                            if val and isinstance(val, str) and not val.startswith("db://"):
                                if os.path.exists(val):
                                    image_path = val
                                    break
                    if not api_key and (data.get("geminiApiKey") or data.get("apiKey")):
                        api_key = data.get("geminiApiKey") or data.get("apiKey")
        except Exception:
            pass

    response = run_gemini_identification(
        image_path=image_path,
        raw_b64=raw_b64,
        api_key=api_key,
        item_context=item_context
    )
    error_msg = response.get("errorMessage")
    if not response.get("success") and error_msg:
        if "cancel" not in error_msg.lower() and "no image" not in error_msg.lower():
            copy_to_clipboard(error_msg)
    print(json.dumps(response))
    if not response.get("success"):
        sys.exit(1)

if __name__ == "__main__":
    main()
