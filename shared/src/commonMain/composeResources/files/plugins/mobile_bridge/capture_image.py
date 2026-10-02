#!/usr/bin/env python3
import sys
import os

# Ensure the directory of this script is in sys.path so omnix_bridge can be imported cleanly
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import json
import base64
import numpy as np
import cv2
import threading
from fastapi import FastAPI
from fastapi.responses import HTMLResponse
from pydantic import BaseModel
from omnix_bridge import start_bridge

app = FastAPI()
result_image_base64 = None
result_is_alt_image = False
server_instance = None
tunnel_process = None
ui_instance = None

class ImageData(BaseModel):
    image_b64: str

def process_image(image_bytes):
    import numpy as np
    import cv2
    try:
        nparr = np.frombuffer(image_bytes, np.uint8)
        img = cv2.imdecode(nparr, cv2.IMREAD_COLOR)
        if img is None:
            try:
                from PIL import Image
                import io
                pil_img = Image.open(io.BytesIO(image_bytes)).convert("RGB")
                img = cv2.cvtColor(np.array(pil_img), cv2.COLOR_RGB2BGR)
            except Exception:
                return None
        if img is None:
            return None
        orig = img.copy()
    
        # Downscale for performance
        ratio = img.shape[0] / 800.0
        width = int(img.shape[1] * (800.0 / img.shape[0]))
        resized = cv2.resize(img, (width, 800))
        
        gray = cv2.cvtColor(resized, cv2.COLOR_BGR2GRAY)
        blurred = cv2.GaussianBlur(gray, (5, 5), 0)
        edged = cv2.Canny(blurred, 30, 150)
        
        # Close small gaps in contours (crucial for high-res artwork lines)
        kernel = cv2.getStructuringElement(cv2.MORPH_RECT, (3, 3))
        edged = cv2.morphologyEx(edged, cv2.MORPH_CLOSE, kernel)
        
        contours, _ = cv2.findContours(edged, cv2.RETR_LIST, cv2.CHAIN_APPROX_SIMPLE)
        
        total_area = resized.shape[0] * resized.shape[1]
        img_h, img_w = resized.shape[:2]
        
        valid_for_outer = []
        for c in contours:
            area = cv2.contourArea(c)
            if (total_area * 0.01) < area < (total_area * 0.95):
                x, y, w, h = cv2.boundingRect(c)
                # Reject contours that touch the extreme edges (likely background cards due to hidden FoV)
                if x > 5 and y > 5 and (x + w) < (img_w - 5) and (y + h) < (img_h - 5):
                    valid_for_outer.append(c)
                    
        if not valid_for_outer:
            return img
            
        valid_for_outer_sorted = sorted(valid_for_outer, key=cv2.contourArea, reverse=True) # Largest first
        
        best_outer = None
        best_inner = None
        
        for outer_c in valid_for_outer_sorted:
            outer_area = cv2.contourArea(outer_c)
            
            # The inner artwork (printed design) takes up the vast majority of a vintage stamp (usually 50%-80%).
            # By setting the minimum to 40%, we ensure the Grey Card FAILS this check (because the stamp is too small inside it),
            # but the Stamp PASSES this check (because the red artwork is large inside it).
            candidates = [c for c in contours if (outer_area * 0.40) < cv2.contourArea(c) < (outer_area * 0.95)]
            candidates = sorted(candidates, key=cv2.contourArea, reverse=True) # Largest first
            
            inner_approx = None
            for c in candidates:
                peri = cv2.arcLength(c, True)
                for eps in np.linspace(0.01, 0.15, 30):
                    approx = cv2.approxPolyDP(c, eps * peri, True)
                    if len(approx) == 4:
                        inner_approx = approx
                        break
                if inner_approx is not None:
                    break
            
            if inner_approx is not None:
                best_outer = outer_c
                best_inner = inner_approx
                break
                
        if best_outer is not None:
            outer_c = best_outer
            inner_approx = best_inner
        else:
            outer_c = valid_for_outer_sorted[0] # Largest valid contour
            inner_approx = None
            
        angle = 0
        if inner_approx is not None:
            pts = inner_approx.reshape(4, 2)
        else:
            pts = cv2.boxPoints(cv2.minAreaRect(outer_c))
            
        s = pts.sum(axis=1)
        tl = pts[np.argmin(s)]
        diff = np.diff(pts, axis=1)
        tr = pts[np.argmin(diff)]
        
        delta_y = tr[1] - tl[1]
        delta_x = tr[0] - tl[0]
        if delta_x != 0:
            angle = np.degrees(np.arctan2(delta_y, delta_x))
        
        center = (orig.shape[1] // 2, orig.shape[0] // 2)
        M_rot = cv2.getRotationMatrix2D(center, angle, 1.0)
        rotated_img = cv2.warpAffine(orig, M_rot, (orig.shape[1], orig.shape[0]), borderMode=cv2.BORDER_REPLICATE)
        
        outer_pts = outer_c.reshape(-1, 2) * ratio
        ones = np.ones((outer_pts.shape[0], 1))
        outer_pts_3d = np.hstack([outer_pts, ones])
        rotated_outer_pts = M_rot.dot(outer_pts_3d.T).T
        
        x_coords = rotated_outer_pts[:, 0]
        y_coords = rotated_outer_pts[:, 1]
        x, y = int(np.min(x_coords)), int(np.min(y_coords))
        w, h = int(np.max(x_coords) - x), int(np.max(y_coords) - y)
        
        pad_x = int(w * 0.02)
        pad_y = int(h * 0.02)
        
        x1 = max(0, x - pad_x)
        y1 = max(0, y - pad_y)
        x2 = min(rotated_img.shape[1], x + w + pad_x)
        y2 = min(rotated_img.shape[0], y + h + pad_y)
        
        if (x2 - x1) > 50 and (y2 - y1) > 50:
            cropped = rotated_img[y1:y2, x1:x2]
            mask = np.zeros((y2 - y1, x2 - x1), dtype=np.uint8)
            shifted_pts = rotated_outer_pts - np.array([x1, y1])
            cv2.fillPoly(mask, [shifted_pts.astype(np.int32)], 255)
            final_img = cv2.bitwise_and(cropped, cropped, mask=mask)
            return final_img
            
        return img
    except Exception:
        return img

@app.get("/")
def get_ui():
    html_content = """
    <html>
      <head>
        <meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1, user-scalable=0">
        <meta http-equiv="Cache-Control" content="no-cache, no-store, must-revalidate">
        <meta http-equiv="Pragma" content="no-cache">
        <meta http-equiv="Expires" content="0">
      </head>
      <body style="font-family: sans-serif; text-align: center; margin: 0; padding: 0; background: #222; color: white;">
        
        <div id="video-container" style="position: fixed; top: 0; left: 0; width: 100%; height: 100%; z-index: 1;">
            <video id="video" autoplay playsinline style="width: 100%; height: 100%; object-fit: cover;"></video>
            
            <!-- Alignment Grid Overlay -->
            <div style="position: absolute; top: 0; left: 0; width: 100%; height: 100%; pointer-events: none; z-index: 5;">
                <!-- Rule of Thirds Grid -->
                <div style="position: absolute; top: 33.33%; left: 0; width: 100%; height: 1px; background: rgba(255,255,255,0.3);"></div>
                <div style="position: absolute; top: 66.66%; left: 0; width: 100%; height: 1px; background: rgba(255,255,255,0.3);"></div>
                <div style="position: absolute; left: 33.33%; top: 0; width: 1px; height: 100%; background: rgba(255,255,255,0.3);"></div>
                <div style="position: absolute; left: 66.66%; top: 0; width: 1px; height: 100%; background: rgba(255,255,255,0.3);"></div>
            </div>
            
            <!-- Spirit Level -->
            <div id="level-container" style="display: none; position: absolute; top: 50%; left: 50%; transform: translate(-50%, -50%); width: 60px; height: 60px; border: 2px solid rgba(255,255,255,0.5); border-radius: 50%; z-index: 6; pointer-events: none; box-shadow: 0 0 10px rgba(0,0,0,0.5);">
                <div id="level-cross-h" style="position: absolute; top: 50%; left: 10%; right: 10%; height: 1px; background: rgba(255,255,255,0.5);"></div>
                <div id="level-cross-v" style="position: absolute; left: 50%; top: 10%; bottom: 10%; width: 1px; background: rgba(255,255,255,0.5);"></div>
                <div id="level-bubble" style="position: absolute; top: 50%; left: 50%; transform: translate(-50%, -50%); width: 16px; height: 16px; background: rgba(255,255,255,0.8); border-radius: 50%; transition: top 0.1s, left 0.1s; box-shadow: 0 2px 4px rgba(0,0,0,0.5);"></div>
            </div>
        </div>
        
        <h3 id="title" style="position: fixed; top: 0; left: 0; width: 100%; margin: 0; padding: 15px; background: rgba(0,0,0,0.6); z-index: 10; box-sizing: border-box; display: flex; justify-content: space-between; align-items: center;">
            <span>Omnix Live Scanner</span>
            <button id="enable-level" style="padding: 5px 10px; font-size: 14px; background: #28a745; color: white; border: none; border-radius: 5px; font-weight: bold;">Enable Level</button>
        </h3>
        
        <canvas id="canvas" style="display:none;"></canvas>
        
        <div id="controls" style="position: fixed; bottom: 0; left: 0; width: 100%; padding: 20px; box-sizing: border-box; background: rgba(0,0,0,0.6); z-index: 10; padding-bottom: max(20px, env(safe-area-inset-bottom));">
            <button id="snap" style="width: 100%; padding: 15px; font-size: 18px; background: #007bff; color: white; border: none; border-radius: 8px; font-weight: bold; box-shadow: 0 4px 6px rgba(0,0,0,0.5);">Capture & Send</button>
            <h3 id="status" style="margin: 15px 0 0 0; font-size: 16px;"></h3>
        </div>
        
        <script>
          const video = document.getElementById('video');
          const canvas = document.getElementById('canvas');
          const snap = document.getElementById('snap');
          const status = document.getElementById('status');
          
          // Spirit Level Logic
          const levelBtn = document.getElementById('enable-level');
          const levelContainer = document.getElementById('level-container');
          const levelBubble = document.getElementById('level-bubble');
          
          function handleMotion(event) {
              let ag = event.accelerationIncludingGravity;
              if (!ag || ag.x === null) return;
              
              // Depending on OS, X and Y map to tilt. 
              // We constrain values and map to 0-100% for bubble position.
              let x = Math.max(-5, Math.min(5, ag.x));
              let y = Math.max(-5, Math.min(5, ag.y));
              
              let bx = 50 + (x * 10);
              let by = 50 + (y * -10);
              
              levelBubble.style.left = bx + '%';
              levelBubble.style.top = by + '%';
              
              // Turn green if perfectly level
              if (Math.abs(x) < 0.5 && Math.abs(y) < 0.5) {
                  levelBubble.style.background = '#00ff00';
                  levelContainer.style.borderColor = '#00ff00';
              } else {
                  levelBubble.style.background = 'rgba(255,255,255,0.8)';
                  levelContainer.style.borderColor = 'rgba(255,255,255,0.5)';
              }
          }
          
          levelBtn.addEventListener('click', () => {
              if (typeof DeviceMotionEvent !== 'undefined' && typeof DeviceMotionEvent.requestPermission === 'function') {
                  DeviceMotionEvent.requestPermission()
                      .then(permissionState => {
                          if (permissionState === 'granted') {
                              window.addEventListener('devicemotion', handleMotion);
                              levelContainer.style.display = 'block';
                              levelBtn.style.display = 'none';
                          }
                      }).catch(console.error);
              } else {
                  window.addEventListener('devicemotion', handleMotion);
                  levelContainer.style.display = 'block';
                  levelBtn.style.display = 'none';
              }
          });
          
          function handleFallbackUpload(evt) {
              const file = (evt.target && evt.target.files && evt.target.files[0]) || 
                           (document.getElementById('fallback-file') && document.getElementById('fallback-file').files && document.getElementById('fallback-file').files[0]);
              if (!file) return;
              
              const statusEl = document.getElementById('fallback-status') || status;
              const sizeKb = Math.round(file.size / 1024);
              if (statusEl) statusEl.innerHTML = `<span style="color: #ffc107;">Reading photo (${sizeKb} KB)...</span>`;

              function doUpload(b64Data) {
                  const b64Kb = Math.round(b64Data.length * 0.75 / 1024);
                  if (statusEl) statusEl.innerHTML = `<span style="color: #4CAF50;">Uploading to Omnix (${b64Kb} KB)...</span>`;
                  fetch('/upload_b64', {
                      method: 'POST',
                      headers: { 'Content-Type': 'application/json' },
                      body: JSON.stringify({ image_b64: b64Data })
                  })
                  .then(res => {
                      if (!res.ok) throw new Error("HTTP " + res.status);
                      return res.json();
                  })
                  .then(data => {
                      if (data.status === "error") throw new Error(data.message || "Upload processing error");
                      document.body.innerHTML = `
                          <div style="display: flex; flex-direction: column; align-items: center; justify-content: center; min-height: 100vh; background: #111; color: white; padding: 24px; box-sizing: border-box; text-align: center;">
                              <h1 style="color: #4CAF50; font-size: 64px; margin: 0;">✅</h1>
                              <h2 style="margin-top: 20px;">Success!</h2>
                              <p style="color: #888; margin-top: 10px;">The image has been securely transferred to Omnix.</p>
                              <p style="color: #888;">You can now safely close this tab.</p>
                          </div>
                      `;
                  })
                  .catch(err => {
                      if (statusEl) statusEl.innerHTML = "<span style='color: #ff5252; font-weight: bold;'>Upload error: " + err.message + "</span><br><br><small>Tap button to try again.</small>";
                  });
              }

              try {
                  const reader = new FileReader();
                  reader.onerror = function() {
                      if (statusEl) statusEl.innerHTML = "<span style='color: #ff5252;'>Error reading file. Please try again.</span>";
                  };
                  reader.onload = function(e) {
                      const rawDataUrl = e.target.result;
                      if (statusEl) statusEl.innerHTML = `<span style="color: #ffc107;">Optimizing photo...</span>`;
                      const img = new Image();
                      img.onload = function() {
                          try {
                              const maxDim = 1280;
                              let w = img.naturalWidth || img.width;
                              let h = img.naturalHeight || img.height;
                              if (w > maxDim || h > maxDim) {
                                  if (w > h) {
                                      h = Math.round(h * (maxDim / w));
                                      w = maxDim;
                                  } else {
                                      w = Math.round(w * (maxDim / h));
                                      h = maxDim;
                                  }
                              }
                              const c = document.createElement('canvas');
                              c.width = w;
                              c.height = h;
                              const ctx = c.getContext('2d');
                              ctx.drawImage(img, 0, 0, w, h);
                              const resizedDataUrl = c.toDataURL("image/jpeg", 0.88);
                              doUpload(resizedDataUrl);
                          } catch (canvasErr) {
                              doUpload(rawDataUrl);
                          }
                      };
                      img.onerror = function() {
                          doUpload(rawDataUrl);
                      };
                      img.src = rawDataUrl;
                  };
                  reader.readAsDataURL(file);
              } catch (err) {
                  if (statusEl) statusEl.innerHTML = "<span style='color: #ff5252;'>Error: " + err.message + "</span>";
              }
          }

          function showFallbackInput(msg) {
              document.body.innerHTML = `
                  <div style="display: flex; flex-direction: column; align-items: center; justify-content: center; min-height: 100vh; padding: 24px; box-sizing: border-box; text-align: center; background: #1a1a1a; color: white;">
                      <div style="font-size: 64px; margin-bottom: 16px;">📷</div>
                      <h2 style="margin: 0 0 12px 0; font-size: 24px;">Omnix Camera Capture</h2>
                      <p style="color: #aaa; margin: 0 0 28px 0; font-size: 15px; line-height: 1.5; max-width: 320px;">
                          Tap below to snap a photo with your phone camera. Omnix will automatically deskew and search the catalog.
                      </p>
                      <label style="background: #007bff; color: white; padding: 18px 36px; border-radius: 12px; font-size: 20px; font-weight: bold; cursor: pointer; display: inline-block; box-shadow: 0 4px 14px rgba(0,123,255,0.45); user-select: none; -webkit-tap-highlight-color: transparent; position: relative;">
                          📷 Take Photo
                          <input type="file" id="fallback-file" accept="image/*" capture="environment" style="position: absolute; opacity: 0; pointer-events: none; width: 1px; height: 1px;">
                      </label>
                      <p id="fallback-status" style="margin-top: 24px; font-size: 15px; color: #888;"></p>
                  </div>
              `;
              const fileInput = document.getElementById('fallback-file');
              if (fileInput) {
                  fileInput.addEventListener('change', handleFallbackUpload);
              }
              if (snap) snap.style.display = 'none';
          }

          if (navigator.mediaDevices && navigator.mediaDevices.getUserMedia) {
              navigator.mediaDevices.getUserMedia({ 
                  video: { 
                      facingMode: "environment",
                      width: { ideal: 1920 },
                      height: { ideal: 1080 }
                  } 
              })
                .then(stream => { video.srcObject = stream; })
                .catch(err => { showFallbackInput("Live camera stream unavailable."); });
          } else {
              showFallbackInput("Direct camera stream unsupported.");
          }
            
          snap.addEventListener("click", () => {
             status.innerHTML = "Processing...";
             
             // Check if browser is hiding a sideways video stream via CSS
             let vWidth = video.videoWidth;
             let vHeight = video.videoHeight;
             let isScreenPortrait = window.innerHeight > window.innerWidth;
             let isVideoLandscape = vWidth > vHeight;
             
             if (isScreenPortrait && isVideoLandscape) {
                 // The camera stream is sideways! We must rotate it back to match the screen.
                 canvas.width = vHeight;
                 canvas.height = vWidth;
                 let ctx = canvas.getContext('2d');
                 ctx.translate(vHeight / 2, vWidth / 2);
                 ctx.rotate(90 * Math.PI / 180);
                 ctx.drawImage(video, -vWidth / 2, -vHeight / 2, vWidth, vHeight);
             } else if (!isScreenPortrait && !isVideoLandscape) {
                 // Screen is landscape but video is portrait
                 canvas.width = vHeight;
                 canvas.height = vWidth;
                 let ctx = canvas.getContext('2d');
                 ctx.translate(vHeight / 2, vWidth / 2);
                 ctx.rotate(-90 * Math.PI / 180);
                 ctx.drawImage(video, -vWidth / 2, -vHeight / 2, vWidth, vHeight);
             } else {
                 // Matches
                 canvas.width = vWidth;
                 canvas.height = vHeight;
                 canvas.getContext('2d').drawImage(video, 0, 0, vWidth, vHeight);
             }
             
             const dataURL = canvas.toDataURL("image/jpeg", 0.95); // High quality
             
             fetch('/upload_b64', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ image_b64: dataURL })
             }).then(() => {
                // Hard kill the camera
                if (video.srcObject) {
                    video.srcObject.getTracks().forEach(t => t.stop());
                    video.srcObject = null;
                }
                
                // Nuke the entire UI and show a massive success screen
                document.body.innerHTML = `
                    <div style="display: flex; flex-direction: column; align-items: center; justify-content: center; height: 100vh; background: #111;">
                        <h1 style="color: #4CAF50; font-size: 64px; margin: 0;">✅</h1>
                        <h2 style="color: white; margin-top: 20px;">Success!</h2>
                        <p style="color: #888; margin-top: 10px;">The image has been securely transferred.</p>
                        <p style="color: #888;">You can now safely close this tab.</p>
                    </div>
                `;
             }).catch(err => { status.innerHTML = "Upload failed: " + err; });
          });
        </script>
      </body>
    </html>
    """
    return HTMLResponse(
        content=html_content,
        headers={
            "Cache-Control": "no-store, no-cache, must-revalidate, max-age=0",
            "Pragma": "no-cache",
            "Expires": "0"
        }
    )

@app.post("/upload_b64")
async def upload_b64(data: ImageData):
    global result_image_base64, result_is_alt_image, ui_instance
    
    if ui_instance:
        ui_instance.root.after(0, lambda: ui_instance.set_status("Processing Image..."))
    
    header, encoded = data.image_b64.split(",", 1)
    image_bytes = base64.b64decode(encoded)
    
    processed_img = process_image(image_bytes)
    if processed_img is None:
        import numpy as np
        nparr = np.frombuffer(image_bytes, np.uint8)
        processed_img = cv2.imdecode(nparr, cv2.IMREAD_COLOR)
    if processed_img is None:
        raise ValueError("Could not decode image")
    
    import numpy as np
    b, g, r = cv2.split(processed_img)
    rgb_min = np.minimum(np.minimum(r, g), b)
    rgb_max = np.maximum(np.maximum(r, g), b)
    diff = rgb_max.astype(np.int16) - rgb_min.astype(np.int16)
    color_pixels = np.sum(diff > 20)
    total_pixels = processed_img.shape[0] * processed_img.shape[1]
    color_ratio = color_pixels / total_pixels
    result_is_alt_image = bool(color_ratio < 0.1)
    
    _, buffer = cv2.imencode('.jpg', processed_img)
    result_image_base64 = base64.b64encode(buffer).decode('utf-8')
    
    if ui_instance:
        ui_instance.root.after(0, lambda: ui_instance.set_status("Done! Saving..."))
        # Close UI after a brief delay
        ui_instance.root.after(500, ui_instance.close)
        
    return {"status": "ok"}

def main():
    global server_instance, tunnel_process, ui_instance
    input_data = sys.stdin.read().strip()
    
    try:
        parsed_data = json.loads(input_data) if input_data else {}
        if isinstance(parsed_data, dict):
            items = [parsed_data]
        elif isinstance(parsed_data, list):
            items = parsed_data
        else:
            items = []
    except Exception:
        items = []
        
    server_instance, thread, tunnel_process, ui_instance = start_bridge(app)
    
    # Run the Tkinter mainloop (blocks until closed)
    ui_instance.start()
    
    server_instance.should_exit = True
    thread.join()
    
    # tunnel_process is now a list container so we can pass it from background thread
    if isinstance(tunnel_process, list):
        if len(tunnel_process) > 0 and tunnel_process[0]:
            tunnel_process[0].kill()
    elif tunnel_process:
        tunnel_process.kill()
    
    if not result_image_base64:
        response = {
            "success": False,
            "errorMessage": "Mobile camera capture cancelled or timed out."
        }
    else:
        bulk_updates = {}
        for item in items:
            item_id = item.get("id")
            if not item_id:
                continue
                
            bulk_updates[item_id] = {
                "new_image_base64": result_image_base64,
                "new_image_is_alt_image": "1" if result_is_alt_image else "0"
            }
        
        response = {
            "success": True,
            "action": "UPDATE_ITEMS",
            "bulkUpdates": bulk_updates,
            "displayMessage": "Image captured seamlessly!"
        }
    
    print(json.dumps(response))
    sys.stdout.flush()

if __name__ == "__main__":
    main()
