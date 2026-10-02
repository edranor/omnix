import os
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
            self._init_fallback()

    def _init_tk(self):
        self.is_tk = True
        self.root = tk.Tk()
        self.root.title("Omnix Mobile Bridge")
        self.root.geometry("400x500")
        self.root.eval('tk::PlaceWindow . center')
        
        self.label_status = tk.Label(self.root, text="Starting secure tunnel...", font=("Arial", 16, "bold"))
        self.label_status.pack(pady=20)
        
        self.label_url = tk.Label(self.root, text="Please wait...", font=("Arial", 10), fg="#555")
        self.label_url.pack(pady=5)
        
        self.qr_label = tk.Label(self.root)
        self.qr_label.pack(pady=10)
        
        self.tk_img = None

    def _init_fallback(self):
        self.is_tk = False
        self.root = DummyBridgeRoot()
        self._close_event = threading.Event()
        self.dialog_proc = None
        self.image_proc = None

    def set_qr(self, url, img_path, local_url=None):
        if self.is_tk:
            self.label_status.config(text="Scan with Phone")
            disp_text = f"Local Wi-Fi: {local_url}" if local_url else ""
            if url and url != local_url:
                disp_text += f"\nTunnel: {url}"
            self.label_url.config(text=disp_text)
            
            img = Image.open(img_path)
            self.tk_img = ImageTk.PhotoImage(img)
            self.qr_label.config(image=self.tk_img)
            self.root.update_idletasks()
        else:
            # Terminate any previously opened processes
            for p in (self.dialog_proc, self.image_proc):
                if p and p.poll() is None:
                    try:
                        p.terminate()
                    except Exception:
                        pass
            try:
                subprocess.run(["pkill", "-f", "eog.*qrcode"], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
            except Exception:
                pass

            # 1. Display QR code in desktop image viewer
            if shutil.which("xdg-open"):
                try:
                    self.image_proc = subprocess.Popen(["xdg-open", img_path])
                except Exception:
                    pass

            # 2. Display Zenity modal with instructions, local URL and cloud URL
            if shutil.which("zenity"):
                try:
                    tunnel_info = f"\n• <b>Cloud Tunnel (4G/5G):</b>\n  <span foreground='blue'><u>{url}</u></span>\n" if (url and url != local_url) else ""
                    msg = (
                        f"<b>Omnix Mobile Camera Bridge</b>\n\n"
                        f"Scan the QR code on your screen with your smartphone:\n\n"
                        f"• <b>Local Wi-Fi (Recommended):</b>\n  <span foreground='blue'><u>{local_url}</u></span>\n"
                        f"{tunnel_info}\n"
                        f"Waiting for photo capture from your device..."
                    )
                    cmd = [
                        "zenity", "--question",
                        "--title=Omnix Mobile Bridge",
                        f"--text={msg}",
                        "--ok-label=Open Local in Browser",
                        "--cancel-label=Cancel",
                        "--width=500"
                    ]
                    if url and url != local_url:
                        cmd.append(f"--extra-button=Open Tunnel in Browser")

                    self.dialog_proc = subprocess.Popen(cmd, stdout=subprocess.PIPE, text=True)

                    def monitor_dialog():
                        res = self.dialog_proc.communicate()[0].strip()
                        if res == "Open Tunnel in Browser" and url:
                            webbrowser.open(url)
                        elif self.dialog_proc.returncode == 0:
                            webbrowser.open(local_url)
                        else:
                            self._close_event.set()

                    threading.Thread(target=monitor_dialog, daemon=True).start()
                except Exception:
                    pass
            else:
                try:
                    webbrowser.open(local_url or url)
                except Exception:
                    pass

    def set_status(self, text):
        if self.is_tk:
            self.label_status.config(text=text)
            self.root.update_idletasks()

    def close(self):
        if self.is_tk:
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
            except Exception:
                pass
            self._close_event.set()

    def start(self):
        if self.is_tk:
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
    """Generates a composite side-by-side QR code image for Local Wi-Fi and Cloud Tunnel."""
    import time, glob
    from PIL import ImageDraw
    tmp_dir = os.path.expanduser("~/Documents/Omnix/tmp")
    os.makedirs(tmp_dir, exist_ok=True)
    for old in glob.glob(os.path.join(tmp_dir, "qrcode_*.png")):
        try:
            os.remove(old)
        except Exception:
            pass

    qr_local = qrcode.make(local_url).resize((260, 260))

    if tunnel_url and tunnel_url != local_url:
        qr_tunnel = qrcode.make(tunnel_url).resize((260, 260))
        canvas = Image.new("RGB", (600, 360), "#ffffff")
        draw = ImageDraw.Draw(canvas)
        canvas.paste(qr_local, (25, 45))
        draw.text((35, 18), "1. Local Wi-Fi (Recommended)", fill="#000000")
        draw.text((35, 315), local_url, fill="#555555")

        canvas.paste(qr_tunnel, (315, 45))
        draw.text((325, 18), "2. Cloud Tunnel (4G/5G)", fill="#000000")
        draw.text((325, 315), tunnel_url[:36], fill="#555555")
    else:
        canvas = Image.new("RGB", (320, 360), "#ffffff")
        draw = ImageDraw.Draw(canvas)
        canvas.paste(qr_local, (30, 45))
        draw.text((40, 18), "Local Wi-Fi (Scan with Phone)", fill="#000000")
        draw.text((40, 315), local_url, fill="#555555")

    img_path = os.path.join(tmp_dir, f"qrcode_{int(time.time())}.png")
    canvas.save(img_path)
    return img_path

def ensure_firewall_port(port):
    """If firewalld is active, opens the bridge port for LAN access."""
    if shutil.which("firewall-cmd"):
        try:
            subprocess.run(["firewall-cmd", f"--add-port={port}/tcp"], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        except Exception:
            pass

def start_bridge(app):
    port = 8000
    ensure_firewall_port(port)
    config = uvicorn.Config(app, host="0.0.0.0", port=port, log_level="error")
    server = uvicorn.Server(config)
    
    server_thread = threading.Thread(target=server.run, daemon=True)
    server_thread.start()
    
    ui = BridgeUI()
    tunnel_proc_container = []
    
    def background_tunnel():
        try:
            # 1. Determine local network IP
            s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
            try:
                s.connect(('10.255.255.255', 1))
                local_ip = s.getsockname()[0]
            except Exception:
                local_ip = '127.0.0.1'
            finally:
                s.close()
            local_url = f"http://{local_ip}:{port}"

            # 2. Establish cloud tunnel (Pinggy port 443 with fast connect timeout)
            url, tunnel_proc = start_tunnel(port)
            if tunnel_proc:
                tunnel_proc_container.append(tunnel_proc)
            
            # 3. Present dual QR code (or local Wi-Fi if tunnel unavailable)
            dual_img = generate_dual_qr(local_url, url)
            ui.root.after(0, ui.set_qr, url or local_url, dual_img, local_url)
        except Exception:
            try:
                local_url = f"http://127.0.0.1:{port}"
                dual_img = generate_dual_qr(local_url, None)
                ui.root.after(0, ui.set_qr, local_url, dual_img, local_url)
            except Exception:
                pass
        
    tunnel_thread = threading.Thread(target=background_tunnel, daemon=True)
    tunnel_thread.start()
    
    return server, server_thread, tunnel_proc_container, ui
