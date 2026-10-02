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
    def after(self, delay_ms, callback):
        threading.Timer(delay_ms / 1000.0, callback).start()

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
        self.proc = None

    def set_qr(self, url, img_path):
        if self.is_tk:
            self.label_status.config(text="Scan with Phone")
            self.label_url.config(text=f"Secure Tunnel: {url}")
            
            img = Image.open(img_path)
            img = img.resize((300, 300), Image.Resampling.LANCZOS)
            self.tk_img = ImageTk.PhotoImage(img)
            self.qr_label.config(image=self.tk_img)
            self.root.update_idletasks()
        else:
            if shutil.which("zenity"):
                try:
                    self.proc = subprocess.Popen([
                        "zenity", "--info",
                        "--title=Omnix Mobile Bridge",
                        f"--text=Scan QR Code or visit:\n{url}",
                        "--width=350"
                    ])
                except Exception:
                    pass
            elif shutil.which("xdg-open"):
                try:
                    self.proc = subprocess.Popen(["xdg-open", img_path])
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
            if self.proc and self.proc.poll() is None:
                try:
                    self.proc.terminate()
                except Exception:
                    pass
            self._close_event.set()

    def start(self):
        if self.is_tk:
            self.root.mainloop()
        else:
            self._close_event.wait()

def start_tunnel(port):
    proc = subprocess.Popen(
        ['ssh', '-o', 'StrictHostKeyChecking=no', '-R', f'80:localhost:{port}', 'nokey@localhost.run'],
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
    return url, proc

def generate_qr(url):
    qr = qrcode.QRCode()
    qr.add_data(url)
    qr.make(fit=True)
    img = qr.make_image(fill_color="black", back_color="#f0f0f0")
    img_path = os.path.expanduser("~/Documents/Omnix/tmp/qrcode.png")
    os.makedirs(os.path.dirname(img_path), exist_ok=True)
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
        url, tunnel_proc = start_tunnel(port)
        tunnel_proc_container.append(tunnel_proc)
        
        if not url:
            s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
            try:
                s.connect(('10.255.255.255', 1))
                ip = s.getsockname()[0]
            except Exception:
                ip = '127.0.0.1'
            finally:
                s.close()
            url = f"http://{ip}:{port}"
            
        img_path = generate_qr(url)
        ui.root.after(0, ui.set_qr, url, img_path)
        
    tunnel_thread = threading.Thread(target=background_tunnel, daemon=True)
    tunnel_thread.start()
    
    return server, server_thread, tunnel_proc_container, ui
