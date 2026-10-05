import os
import sys
import socket
import threading
import qrcode
import uvicorn
import subprocess
import re
import shutil
import webbrowser

from PIL import Image

try:
    import tkinter as tk
    from PIL import ImageTk
    HAS_TKINTER = True
except ImportError:
    HAS_TKINTER = False
    tk = None
    ImageTk = None

def find_tkinter_python():
    """Returns the path to a python executable that has working tkinter, or None."""
    candidates = [
        sys.executable,
        "/usr/bin/python3",
        "/usr/local/bin/python3",
        shutil.which("python3"),
        shutil.which("python"),
    ]
    seen = set()
    for cand in candidates:
        if cand and cand not in seen and os.path.isfile(cand) and os.access(cand, os.X_OK):
            seen.add(cand)
            try:
                res = subprocess.run(
                    [cand, "-c", "import tkinter; tk = tkinter.Tk(); tk.destroy()"],
                    stdout=subprocess.DEVNULL,
                    stderr=subprocess.DEVNULL,
                    timeout=2,
                )
                if res.returncode == 0:
                    return cand
            except Exception:
                pass
    return None

TK_SUBPROCESS_SCRIPT = r"""
import sys, os, tkinter as tk, threading

root = tk.Tk()
root.title("Omnix Mobile Bridge")
root.geometry("420x540")
try:
    root.eval('tk::PlaceWindow . center')
except Exception:
    pass

label_status = tk.Label(root, text="Starting Live Scanner...", font=("Arial", 16, "bold"))
label_status.pack(pady=12)

label_url = tk.Label(root, text="Connecting secure tunnel for live viewfinder & spirit level...", font=("Arial", 10), fg="#555")
label_url.pack(pady=4)

qr_label = tk.Label(root)
qr_label.pack(pady=8)

img_ref = None

def update_ui(status, url, img_path):
    global img_ref
    if status:
        label_status.config(text=status)
    if url:
        formatted_url = url.replace(" -- ", "\n")
        label_url.config(text=formatted_url)
    if img_path and os.path.exists(img_path):
        try:
            img_ref = tk.PhotoImage(file=img_path)
            qr_label.config(image=img_ref)
        except Exception:
            pass

def check_stdin():
    for line in sys.stdin:
        line = line.strip()
        if not line:
            continue
        if line.startswith("QR:"):
            parts = line[3:].split("|", 2)
            if len(parts) == 3:
                img_path, status, url = parts
                root.after(0, lambda s=status, u=url, p=img_path: update_ui(s, u, p))
        elif line.startswith("STATUS:"):
            s = line[7:]
            root.after(0, lambda text=s: update_ui(text, None, None))
        elif line == "QUIT":
            root.after(0, root.destroy)
            return

def on_close():
    root.destroy()
    sys.exit(0)

root.protocol("WM_DELETE_WINDOW", on_close)
threading.Thread(target=check_stdin, daemon=True).start()
root.mainloop()
"""

class DummyBridgeRoot:
    """Provides a minimal Tk-compatible event dispatcher interface when Tkinter is absent."""
    def after(self, delay_ms, callback, *args):
        if delay_ms <= 0:
            callback(*args)
        else:
            threading.Timer(delay_ms / 1000.0, lambda: callback(*args)).start()

class BridgeUI:
    def __init__(self):
        if HAS_TKINTER:
            self._init_tk()
        else:
            py_tk = find_tkinter_python()
            if py_tk:
                self._init_tk_subprocess(py_tk)
            else:
                self._init_fallback()

    def _init_tk(self):
        self.is_tk = True
        self.is_subprocess = False
        self.root = tk.Tk()
        self.root.title("Omnix Mobile Bridge")
        self.root.geometry("420x540")
        try:
            self.root.eval('tk::PlaceWindow . center')
        except Exception:
            pass
        
        self.label_status = tk.Label(self.root, text="Starting Live Scanner...", font=("Arial", 16, "bold"))
        self.label_status.pack(pady=12)
        
        self.label_url = tk.Label(self.root, text="Connecting secure tunnel for live viewfinder & spirit level...", font=("Arial", 10), fg="#555")
        self.label_url.pack(pady=4)
        
        self.qr_label = tk.Label(self.root)
        self.qr_label.pack(pady=8)
        
        self.tk_img = None

    def _init_tk_subprocess(self, py_tk):
        self.is_tk = True
        self.is_subprocess = True
        self.root = DummyBridgeRoot()
        self._close_event = threading.Event()
        self.tk_proc = subprocess.Popen([py_tk, "-c", TK_SUBPROCESS_SCRIPT], stdin=subprocess.PIPE, text=True)

        def monitor_proc():
            self.tk_proc.wait()
            self._close_event.set()

        threading.Thread(target=monitor_proc, daemon=True).start()

    def _init_fallback(self):
        self.is_tk = False
        self.is_subprocess = False
        self.root = DummyBridgeRoot()
        self._close_event = threading.Event()
        self.dialog_proc = None
        self.image_proc = None
        self._is_replacing_dialog = False

    def set_qr(self, url, img_path, local_url=None):
        if self.is_tk:
            if url and url != local_url:
                status = "Scan with Phone (Live Scanner)"
                disp_text = f"Live Viewfinder with Grid & Spirit Level:\n{url}"
            else:
                status = "Scan with Phone (Offline Mode)"
                disp_text = f"Local Wi-Fi (Offline Cam):\n{local_url}"

            if self.is_subprocess:
                try:
                    if self.tk_proc and self.tk_proc.poll() is None:
                        safe_disp = disp_text.replace("\n", " -- ")
                        self.tk_proc.stdin.write(f"QR:{img_path}|{status}|{safe_disp}\n")
                        self.tk_proc.stdin.flush()
                except Exception:
                    pass
            else:
                self.label_status.config(text=status)
                self.label_url.config(text=disp_text)
                img = Image.open(img_path)
                self.tk_img = ImageTk.PhotoImage(img)
                self.qr_label.config(image=self.tk_img)
                self.root.update_idletasks()
        else:
            # Safely terminate any previously opened processes without triggering early close
            self._is_replacing_dialog = True
            for p in (self.dialog_proc, self.image_proc):
                if p and p.poll() is None:
                    try:
                        p.terminate()
                    except Exception:
                        pass
            try:
                subprocess.run(["pkill", "-f", "eog.*qrcode"], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
                subprocess.run(["pkill", "-f", "feh.*qrcode"], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
            except Exception:
                pass

            # 1. Display Zenity modal with instructions, local URL and cloud URL
            if shutil.which("zenity"):
                try:
                    tunnel_info = f"\n• <b>QR 1: Live Scanner (Grid &amp; Spirit Level) [Recommended]:</b>\n  <span foreground='blue'><u>{url}</u></span>\n\n" if (url and url != local_url) else ""
                    local_info = f"• <b>QR 2: Local Wi-Fi (Offline / Native Cam):</b>\n  <span foreground='blue'><u>{local_url}</u></span>\n" if local_url else ""
                    msg = (
                        f"<b>Omnix Mobile Camera Bridge</b>\n\n"
                        f"Scan the QR code on your screen with your smartphone:\n\n"
                        f"{tunnel_info}"
                        f"{local_info}\n"
                        f"Scan QR 1 for the live camera viewfinder, alignment grid, and spirit level.\n"
                        f"Waiting for photo capture from your device..."
                    )
                    cmd = [
                        "zenity", "--question",
                        "--title=Omnix Mobile Bridge",
                        f"--text={msg}",
                        "--ok-label=Open Live Scanner in Browser" if (url and url != local_url) else "--ok-label=Open Local in Browser",
                        "--cancel-label=Cancel",
                        "--width=520"
                    ]
                    if url and url != local_url:
                        cmd.append(f"--extra-button=Open Local in Browser")

                    proc = subprocess.Popen(cmd, stdout=subprocess.PIPE, stderr=subprocess.DEVNULL, text=True)
                    self.dialog_proc = proc
                    self._is_replacing_dialog = False

                    def monitor_dialog():
                        res = proc.communicate()[0].strip()
                        if self._is_replacing_dialog:
                            return
                        if res == "Open Local in Browser" and local_url:
                            webbrowser.open(local_url)
                        elif proc.returncode == 0:
                            webbrowser.open(url or local_url)
                        else:
                            self._close_event.set()

                    threading.Thread(target=monitor_dialog, daemon=True).start()
                except Exception:
                    self._is_replacing_dialog = False
            else:
                self._is_replacing_dialog = False
                try:
                    webbrowser.open(url or local_url)
                except Exception:
                    pass

            # 2. Display QR code in desktop image viewer AFTER dialog launch so it is in front and not concealed
            # If feh is available, display offset in the corner so it never overlaps with the center Zenity dialog.
            if shutil.which("feh"):
                try:
                    self.image_proc = subprocess.Popen(
                        ["feh", "--title", "Omnix QR Code", "--geometry", "360x420-50+100", img_path],
                        stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL
                    )
                except Exception:
                    pass
            elif shutil.which("xdg-open"):
                try:
                    self.image_proc = subprocess.Popen(["xdg-open", img_path], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
                except Exception:
                    pass

    def set_status(self, text):
        if self.is_tk:
            if self.is_subprocess:
                try:
                    if self.tk_proc and self.tk_proc.poll() is None:
                        self.tk_proc.stdin.write(f"STATUS:{text}\n")
                        self.tk_proc.stdin.flush()
                except Exception:
                    pass
            else:
                self.label_status.config(text=text)
                self.root.update_idletasks()

    def close(self):
        if self.is_tk:
            if self.is_subprocess:
                try:
                    if self.tk_proc and self.tk_proc.poll() is None:
                        self.tk_proc.stdin.write("QUIT\n")
                        self.tk_proc.stdin.flush()
                        self.tk_proc.terminate()
                except Exception:
                    pass
                self._close_event.set()
            else:
                self.root.quit()
                self.root.destroy()
        else:
            for p in (self.dialog_proc, self.image_proc):
                if p and p.poll() is None:
                    try:
                        p.terminate()
                    except Exception:
                        pass
            try:
                subprocess.run(["pkill", "-f", "eog.*qrcode"], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
                subprocess.run(["pkill", "-f", "feh.*qrcode"], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
            except Exception:
                pass
            self._close_event.set()

    def start(self):
        if self.is_tk and not self.is_subprocess:
            self.root.mainloop()
        else:
            self._close_event.wait()

def start_tunnel(port):
    """Establishes an HTTPS reverse tunnel via Pinggy or Localhost.run."""
    # 1. Try Pinggy (clean HTTPS port 443 with TLS termination)
    try:
        proc = subprocess.Popen(
            [
                'ssh', '-o', 'StrictHostKeyChecking=no',
                '-o', 'ConnectTimeout=3',
                '-o', 'ServerAliveInterval=5',
                '-o', 'ServerAliveCountMax=3',
                '-p', '443', f'-R0:localhost:{port}',
                'a.pinggy.io'
            ],
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            text=True
        )
        for _ in range(50):
            line = proc.stdout.readline()
            match = re.search(r'https://[a-zA-Z0-9.-]+(?:\.pinggy-free\.link|\.pinggy\.net|\.pinggy\.link)', line)
            if match:
                def drain():
                    try:
                        for _ in proc.stdout: pass
                    except Exception: pass
                threading.Thread(target=drain, daemon=True).start()
                return match.group(0), proc
        proc.kill()
    except Exception:
        pass

    # 2. Fallback to localhost.run
    try:
        proc = subprocess.Popen(
            [
                'ssh', '-o', 'StrictHostKeyChecking=no',
                '-o', 'ConnectTimeout=3',
                '-o', 'ServerAliveInterval=5',
                '-o', 'ServerAliveCountMax=3',
                '-o', 'ExitOnForwardFailure=yes',
                '-R', f'80:localhost:{port}',
                'nokey@localhost.run'
            ],
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            text=True
        )
        for _ in range(50):
            line = proc.stdout.readline()
            match = re.search(r'https://[a-zA-Z0-9.-]+\.lhr\.life', line)
            if match:
                def drain():
                    try:
                        for _ in proc.stdout: pass
                    except Exception: pass
                threading.Thread(target=drain, daemon=True).start()
                return match.group(0), proc
        proc.kill()
    except Exception:
        pass

    return None, None

def generate_dual_qr(local_url, tunnel_url=None):
    """Generates the primary QR code: Secure Tunnel (Live Scanner) if available, otherwise Local Wi-Fi."""
    import time, glob
    from PIL import ImageDraw
    tmp_dir = os.path.expanduser("~/Documents/Omnix/tmp")
    os.makedirs(tmp_dir, exist_ok=True)
    for old in glob.glob(os.path.join(tmp_dir, "qrcode_*.png")):
        try:
            os.remove(old)
        except Exception:
            pass

    target_url = tunnel_url if (tunnel_url and tunnel_url != local_url) else local_url
    qr_img = qrcode.make(target_url).resize((280, 280))

    canvas = Image.new("RGB", (360, 420), "#ffffff")
    draw = ImageDraw.Draw(canvas)
    canvas.paste(qr_img, (40, 50))

    if tunnel_url and tunnel_url != local_url:
        draw.text((32, 18), "Live Scanner (Grid & Spirit Level)", fill="#000000")
        draw.text((35, 345), tunnel_url[:36], fill="#0056b3")
        draw.text((35, 375), f"Local Wi-Fi: {local_url}", fill="#777777")
    else:
        draw.text((45, 18), "Local Wi-Fi (Offline Mode)", fill="#000000")
        draw.text((45, 350), local_url, fill="#555555")

    img_path = os.path.join(tmp_dir, f"qrcode_{int(time.time())}.png")
    canvas.save(img_path)
    return img_path

def find_available_port(start_port=8000, max_port=8050):
    for p in range(start_port, max_port):
        with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as s:
            try:
                s.bind(('0.0.0.0', p))
                return p
            except OSError:
                continue
    return start_port

def start_bridge(app):
    port = find_available_port(8000)
    config = uvicorn.Config(app, host="0.0.0.0", port=port, log_level="error")
    server = uvicorn.Server(config)
    
    server_thread = threading.Thread(target=server.run, daemon=True)
    server_thread.start()
    
    ui = BridgeUI()
    tunnel_proc_container = []
    
    # 1. Determine local network IP immediately
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        s.connect(('10.255.255.255', 1))
        local_ip = s.getsockname()[0]
    except Exception:
        local_ip = '127.0.0.1'
    finally:
        s.close()
    local_url = f"http://{local_ip}:{port}"

    # 2. Establish cloud tunnel in background for secure Live Scanner (Grid & Spirit Level)
    def background_tunnel():
        try:
            url, tunnel_proc = start_tunnel(port)
            if tunnel_proc:
                tunnel_proc_container.append(tunnel_proc)
            if url:
                app.state.tunnel_url = url
                dual_img = generate_dual_qr(local_url, url)
                ui.root.after(0, ui.set_qr, url, dual_img, local_url)
            else:
                local_img = generate_dual_qr(local_url, None)
                ui.root.after(0, ui.set_qr, local_url, local_img, local_url)
        except Exception:
            try:
                local_img = generate_dual_qr(local_url, None)
                ui.root.after(0, ui.set_qr, local_url, local_img, local_url)
            except Exception:
                pass
        
    tunnel_thread = threading.Thread(target=background_tunnel, daemon=True)
    tunnel_thread.start()
    
    return server, server_thread, tunnel_proc_container, ui
