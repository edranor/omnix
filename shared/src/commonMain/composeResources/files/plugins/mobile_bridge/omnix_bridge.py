import os
import socket
import threading
import qrcode
import uvicorn
import subprocess
import re
import shutil
import webbrowser

try:
    import tkinter as tk
    from PIL import ImageTk, Image
    HAS_TKINTER = True
except ImportError:
    HAS_TKINTER = False
    tk = None
    ImageTk = None
    Image = None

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
            disp_text = f"Tunnel: {url}"
            if local_url and local_url != url:
                disp_text += f"\nLocal: {local_url}"
            self.label_url.config(text=disp_text)
            
            img = Image.open(img_path)
            img = img.resize((300, 300), Image.Resampling.LANCZOS)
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

            # 1. Display QR code in desktop image viewer
            if shutil.which("xdg-open"):
                try:
                    self.image_proc = subprocess.Popen(["xdg-open", img_path])
                except Exception:
                    pass

            # 2. Display Zenity modal with instructions and URLs
            if shutil.which("zenity"):
                try:
                    local_info = f"\n• <b>Local Wi-Fi:</b> <span foreground='blue'><u>{local_url}</u></span>" if (local_url and local_url != url) else ""
                    msg = (
                        f"<b>Mobile Camera Bridge Active</b>\n\n"
                        f"Scan the QR code on screen with your phone or visit:\n"
                        f"• <b>Tunnel:</b> <span foreground='blue'><u>{url}</u></span>"
                        f"{local_info}\n\n"
                        f"Waiting for photo capture from phone..."
                    )
                    cmd = [
                        "zenity", "--question",
                        "--title=Omnix Mobile Bridge",
                        f"--text={msg}",
                        "--ok-label=Open URL in Browser",
                        "--cancel-label=Cancel",
                        "--width=480"
                    ]
                    self.dialog_proc = subprocess.Popen(cmd)

                    def monitor_dialog():
                        if self.dialog_proc.wait() == 0:
                            webbrowser.open(url)
                        else:
                            self._close_event.set()

                    threading.Thread(target=monitor_dialog, daemon=True).start()
                except Exception:
                    pass
            else:
                try:
                    webbrowser.open(url)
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
            self._close_event.set()

    def start(self):
        if self.is_tk:
            self.root.mainloop()
        else:
            self._close_event.wait()

def start_tunnel(port):
    try:
        proc = subprocess.Popen(
            [
                'ssh', '-o', 'StrictHostKeyChecking=no',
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
        url = None
        for _ in range(50):
            line = proc.stdout.readline()
            if not line:
                break
            match = re.search(r'https://[a-zA-Z0-9.-]+\.lhr\.life', line)
            if match:
                url = match.group(0)
                break

        # Keep draining stdout in background so pipe buffer never stalls the tunnel
        def drain():
            try:
                for _ in proc.stdout:
                    pass
            except Exception:
                pass
        threading.Thread(target=drain, daemon=True).start()

        return url, proc
    except Exception:
        return None, None

def generate_qr(url):
    import time, glob
    tmp_dir = os.path.expanduser("~/Documents/Omnix/tmp")
    os.makedirs(tmp_dir, exist_ok=True)
    # Clean up older temporary qr codes
    for old in glob.glob(os.path.join(tmp_dir, "qrcode_*.png")):
        try:
            os.remove(old)
        except Exception:
            pass

    qr = qrcode.QRCode()
    qr.add_data(url)
    qr.make(fit=True)
    img = qr.make_image(fill_color="black", back_color="#f0f0f0")
    img_path = os.path.join(tmp_dir, f"qrcode_{int(time.time())}.png")
    img.save(img_path)
    return img_path

def start_bridge(app):
    port = 8000
    config = uvicorn.Config(app, host="0.0.0.0", port=port, log_level="error")
    server = uvicorn.Server(config)
    
    server_thread = threading.Thread(target=server.run, daemon=True)
    server_thread.start()
    
    ui = BridgeUI()
    
    tunnel_proc_container = []
    
    def background_tunnel():
        # Determine local network IP
        s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        try:
            s.connect(('10.255.255.255', 1))
            local_ip = s.getsockname()[0]
        except Exception:
            local_ip = '127.0.0.1'
        finally:
            s.close()
        local_url = f"http://{local_ip}:{port}"

        # Start public tunnel with keepalives
        url, tunnel_proc = start_tunnel(port)
        tunnel_proc_container.append(tunnel_proc)
        
        target_url = url if url else local_url
        img_path = generate_qr(target_url)
        ui.root.after(0, ui.set_qr, target_url, img_path, local_url)
        
    tunnel_thread = threading.Thread(target=background_tunnel, daemon=True)
    tunnel_thread.start()
    
    return server, server_thread, tunnel_proc_container, ui
