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
from fastapi import FastAPI, Request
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
    if not image_bytes:
        return None
    img = None
    try:
        nparr = np.frombuffer(image_bytes, np.uint8)
        if len(nparr) > 0:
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
    
        # Downscale for performance and consistent contour detection
        ratio = img.shape[0] / 800.0
        width = int(img.shape[1] * (800.0 / img.shape[0]))
        resized = cv2.resize(img, (width, 800))
        
        gray = cv2.cvtColor(resized, cv2.COLOR_BGR2GRAY)
        blurred = cv2.GaussianBlur(gray, (5, 5), 0)
        edged = cv2.Canny(blurred, 30, 150)
        
        # Close small gaps in contours (crucial for perforated edges & artwork lines)
        kernel = cv2.getStructuringElement(cv2.MORPH_RECT, (3, 3))
        edged = cv2.morphologyEx(edged, cv2.MORPH_CLOSE, kernel)
        
        contours, _ = cv2.findContours(edged, cv2.RETR_LIST, cv2.CHAIN_APPROX_SIMPLE)
        
        total_area = resized.shape[0] * resized.shape[1]
        img_h, img_w = resized.shape[:2]
        
        valid_for_outer = []
        for c in contours:
            area = cv2.contourArea(c)
            # A photographed collectible takes at least 3% of the frame and at most 95%
            if (total_area * 0.03) < area < (total_area * 0.95):
                x, y, w, h = cv2.boundingRect(c)
                # Reject contours that touch the extreme edges (likely frame boundary)
                if x > 5 and y > 5 and (x + w) < (img_w - 5) and (y + h) < (img_h - 5):
                    valid_for_outer.append(c)
                    
        if not valid_for_outer:
            return img
            
        valid_for_outer_sorted = sorted(valid_for_outer, key=cv2.contourArea, reverse=True)
        outer_c = valid_for_outer_sorted[0]
        
        # If the largest candidate is a large backing card (> 55% of frame),
        # check if there is an inner stamp candidate on the card.
        # A separate stamp on a backing card takes <= 45% of the card area;
        # inner artwork/vignettes inside a stamp take >= 55% and must NOT trim the stamp's white border.
        if cv2.contourArea(outer_c) > (total_area * 0.55):
            inner_candidates = [
                c for c in valid_for_outer_sorted[1:] 
                if (total_area * 0.05) < cv2.contourArea(c) < (cv2.contourArea(outer_c) * 0.45)
            ]
            if inner_candidates:
                outer_c = inner_candidates[0]

        rect = cv2.minAreaRect(outer_c)
        pts = cv2.boxPoints(rect)
        
        s = pts.sum(axis=1)
        tl = pts[np.argmin(s)]
        diff = np.diff(pts, axis=1)
        tr = pts[np.argmin(diff)]
        
        delta_y = tr[1] - tl[1]
        delta_x = tr[0] - tl[0]
        angle = 0.0
        if delta_x != 0:
            angle = float(np.degrees(np.arctan2(delta_y, delta_x)))
            
        if abs(angle) > 45:
            angle = (angle + 45) % 90 - 45
            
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
        
        # Small padding (1%) to ensure perforations and borders are not clipped
        pad_x = int(w * 0.01)
        pad_y = int(h * 0.01)
        
        x1 = max(0, x - pad_x)
        y1 = max(0, y - pad_y)
        x2 = min(rotated_img.shape[1], x + w + pad_x)
        y2 = min(rotated_img.shape[0], y + h + pad_y)
        
        if (x2 - x1) > 80 and (y2 - y1) > 80:
            # Clean rectangular crop without black mask
            return rotated_img[y1:y2, x1:x2]
            
        return img
    except Exception:
        return img

@app.get("/")
def get_ui():
    html_content = """<!DOCTYPE html>
<html lang="en">
  <head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1, user-scalable=0, viewport-fit=cover">
    <meta http-equiv="Cache-Control" content="no-cache, no-store, must-revalidate">
    <meta http-equiv="Pragma" content="no-cache">
    <meta http-equiv="Expires" content="0">
    <title>Omnix Mobile Scanner</title>
    <style>
      * { box-sizing: border-box; margin: 0; padding: 0; }
      body {
        font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
        background-color: #121212;
        color: #f0f0f0;
        min-height: 100vh;
        min-height: -webkit-fill-available;
        display: flex;
        flex-direction: column;
        align-items: center;
        justify-content: center;
        text-align: center;
        overflow-x: hidden;
      }
      
      /* --- Native Camera Capture View (Offline & Local Wi-Fi HTTP) --- */
      #native-view {
        display: none;
        flex-direction: column;
        align-items: center;
        justify-content: center;
        min-height: 100vh;
        width: 100%;
        max-width: 440px;
        padding: 32px 24px;
        padding-bottom: max(32px, env(safe-area-inset-bottom));
        box-sizing: border-box;
      }
      .badge {
        display: inline-flex;
        align-items: center;
        gap: 8px;
        background: rgba(40, 167, 69, 0.16);
        border: 1px solid rgba(40, 167, 69, 0.45);
        color: #4cd964;
        font-size: 13px;
        font-weight: 600;
        padding: 6px 16px;
        border-radius: 24px;
        margin-bottom: 24px;
      }
      .badge-dot {
        width: 8px;
        height: 8px;
        border-radius: 50%;
        background: #4cd964;
        box-shadow: 0 0 8px #4cd964;
      }
      .icon-hero {
        font-size: 68px;
        margin-bottom: 16px;
        line-height: 1;
      }
      .title {
        font-size: 26px;
        font-weight: 700;
        letter-spacing: -0.5px;
        margin-bottom: 10px;
      }
      .subtitle {
        font-size: 15px;
        color: #a0a0a0;
        line-height: 1.5;
        margin-bottom: 32px;
        max-width: 320px;
      }
      .shutter-btn {
        background: linear-gradient(135deg, #007bff, #0056b3);
        color: white;
        padding: 18px 36px;
        border-radius: 16px;
        font-size: 20px;
        font-weight: 700;
        cursor: pointer;
        display: inline-flex;
        align-items: center;
        justify-content: center;
        gap: 12px;
        box-shadow: 0 8px 24px rgba(0, 123, 255, 0.4);
        user-select: none;
        -webkit-tap-highlight-color: transparent;
        transition: transform 0.12s, box-shadow 0.12s;
        width: 100%;
        max-width: 290px;
        position: relative;
      }
      .shutter-btn:active {
        transform: scale(0.97);
        box-shadow: 0 4px 12px rgba(0, 123, 255, 0.25);
      }
      .shutter-input {
        position: absolute;
        opacity: 0;
        pointer-events: none;
        width: 1px;
        height: 1px;
      }
      .status-box {
        margin-top: 24px;
        font-size: 15px;
        min-height: 24px;
        line-height: 1.4;
      }
      
      /* --- Live Viewfinder (Secure Context / HTTPS Tunnel) --- */
      #live-view {
        display: block;
        position: fixed;
        top: 0; left: 0; width: 100%; height: 100%;
        background: #000;
        z-index: 10;
      }
      #video {
        width: 100%; height: 100%; object-fit: cover;
      }
      .live-header {
        position: fixed; top: 0; left: 0; width: 100%;
        padding: 14px 18px;
        padding-top: max(14px, env(safe-area-inset-top));
        background: rgba(0, 0, 0, 0.6);
        backdrop-filter: blur(10px);
        display: flex; justify-content: space-between; align-items: center;
        z-index: 20;
        box-sizing: border-box;
      }
      .live-bottom-bar {
        position: fixed; bottom: 0; left: 0; width: 100%;
        padding: 20px;
        padding-bottom: max(20px, env(safe-area-inset-bottom));
        background: rgba(0, 0, 0, 0.65);
        backdrop-filter: blur(10px);
        z-index: 20;
        box-sizing: border-box;
        display: flex; flex-direction: column; align-items: center; gap: 12px;
      }
      .switch-mode-btn {
        background: rgba(255, 255, 255, 0.15);
        color: #fff;
        border: 1px solid rgba(255, 255, 255, 0.25);
        border-radius: 8px;
        padding: 6px 12px;
        font-size: 13px;
        cursor: pointer;
      }
    </style>
  </head>
  <body>

    <!-- 1. Live Stream Viewfinder View (Default Primary View) -->
    <div id="live-view">
      <video id="video" autoplay playsinline></video>
      
      <!-- Rule of Thirds Alignment Grid -->
      <div id="grid-overlay" style="position: absolute; top: 0; left: 0; width: 100%; height: 100%; pointer-events: none; z-index: 5;">
        <div style="position: absolute; top: 33.33%; left: 0; width: 100%; height: 1px; background: rgba(255,255,255,0.35);"></div>
        <div style="position: absolute; top: 66.66%; left: 0; width: 100%; height: 1px; background: rgba(255,255,255,0.35);"></div>
        <div style="position: absolute; left: 33.33%; top: 0; width: 1px; height: 100%; background: rgba(255,255,255,0.35);"></div>
        <div style="position: absolute; left: 66.66%; top: 0; width: 1px; height: 100%; background: rgba(255,255,255,0.35);"></div>
      </div>

      <!-- Spirit Level Overlay -->
      <div id="level-container" style="position: absolute; top: 50%; left: 50%; transform: translate(-50%, -50%); width: 70px; height: 70px; border: 2px solid rgba(255,255,255,0.5); border-radius: 50%; z-index: 6; pointer-events: none; box-shadow: 0 0 12px rgba(0,0,0,0.6);">
        <div style="position: absolute; top: 50%; left: 8%; right: 8%; height: 1px; background: rgba(255,255,255,0.5);"></div>
        <div style="position: absolute; left: 50%; top: 8%; bottom: 8%; width: 1px; background: rgba(255,255,255,0.5);"></div>
        <div id="level-bubble" style="position: absolute; top: 50%; left: 50%; transform: translate(-50%, -50%); width: 18px; height: 18px; background: rgba(255,255,255,0.85); border-radius: 50%; transition: top 0.08s, left 0.08s; box-shadow: 0 2px 5px rgba(0,0,0,0.6);"></div>
      </div>

      <!-- Live Header -->
      <div class="live-header">
        <span style="font-weight: 700; font-size: 16px;">Omnix Live Scanner</span>
        <div style="display: flex; gap: 8px; align-items: center;">
          <button id="enable-level" style="padding: 6px 12px; font-size: 13px; background: #28a745; color: white; border: none; border-radius: 8px; font-weight: 600; cursor: pointer;">📐 Level: ON</button>
          <button id="toggle-grid" style="padding: 6px 12px; font-size: 13px; background: rgba(255,255,255,0.2); color: white; border: 1px solid rgba(255,255,255,0.3); border-radius: 8px; font-weight: 600; cursor: pointer;">Grid: ON</button>
          <button id="switch-to-native" class="switch-mode-btn">Native Cam</button>
        </div>
      </div>

      <!-- Live Controls -->
      <div class="live-bottom-bar">
        <button id="snap" style="width: 100%; max-width: 320px; padding: 16px; font-size: 18px; background: #007bff; color: white; border: none; border-radius: 12px; font-weight: bold; box-shadow: 0 4px 12px rgba(0,0,0,0.5); cursor: pointer;">Capture & Send</button>
        <div id="live-status" style="font-size: 14px; min-height: 20px;"></div>
      </div>
    </div>

    <!-- 2. Native Camera Capture Fallback (Offline / Insecure Context) -->
    <div id="native-view" style="display: none;">
      <div class="badge">
        <span class="badge-dot"></span>
        <span>Local Wi-Fi Offline Mode</span>
      </div>
      <div class="icon-hero">📷</div>
      <h1 class="title">Omnix Camera Scanner</h1>
      <p class="subtitle">
        Connected to Omnix on your computer. Tap below to snap your collectible with your phone camera.
      </p>

      <label class="shutter-btn" id="main-shutter-btn">
        <span>📷</span>
        <span>Take Photo</span>
        <input type="file" id="camera-file-input" accept="image/*" capture="environment" class="shutter-input">
      </label>

      <button id="try-live-btn" style="margin-top: 14px; background: transparent; border: 1px solid rgba(255,255,255,0.25); color: #aaa; padding: 8px 16px; border-radius: 8px; font-size: 13px; cursor: pointer;">
        Try Live Viewfinder
      </button>

      <div class="status-box" id="upload-status"></div>
    </div>

    <canvas id="canvas" style="display:none;"></canvas>

    <script>
      const isSecure = window.isSecureContext === true;
      const nativeView = document.getElementById('native-view');
      const liveView = document.getElementById('live-view');
      const video = document.getElementById('video');
      const canvas = document.getElementById('canvas');
      const snap = document.getElementById('snap');
      const liveStatus = document.getElementById('live-status');
      const uploadStatus = document.getElementById('upload-status');
      const cameraInput = document.getElementById('camera-file-input');
      const switchToNativeBtn = document.getElementById('switch-to-native');
      const tryLiveBtn = document.getElementById('try-live-btn');

      function showNativeMode() {
        if (video.srcObject) {
          video.srcObject.getTracks().forEach(t => t.stop());
          video.srcObject = null;
        }
        liveView.style.display = 'none';
        nativeView.style.display = 'flex';
      }

      function showSuccessScreen() {
        document.body.innerHTML = `
          <div style="display: flex; flex-direction: column; align-items: center; justify-content: center; min-height: 100vh; padding: 24px; box-sizing: border-box; text-align: center; background: #121212; color: white;">
            <div style="font-size: 68px; margin-bottom: 16px; line-height: 1;">✅</div>
            <h1 style="font-size: 26px; font-weight: 700; margin-bottom: 10px;">Transferred to Omnix!</h1>
            <p style="color: #a0a0a0; font-size: 15px; line-height: 1.5; margin-bottom: 32px; max-width: 320px;">
              Your photo was successfully transferred and processed on your computer.
            </p>
            <label class="shutter-btn" style="max-width: 280px; margin-bottom: 20px;">
              <span>📷</span>
              <span>Take Another Photo</span>
              <input type="file" id="camera-file-input-again" accept="image/*" capture="environment" class="shutter-input">
            </label>
            <p style="color: #666; font-size: 13px;">You can now return to Omnix on your computer.</p>
          </div>
        `;
        const againInput = document.getElementById('camera-file-input-again');
        if (againInput) {
          againInput.addEventListener('change', handleFileInput);
        }
      }

      function uploadBase64(b64Data, statusEl) {
        if (statusEl) {
          const sizeKb = Math.round(b64Data.length * 0.75 / 1024);
          statusEl.innerHTML = `<span style="color: #4CAF50; font-weight: 600;">Uploading to Omnix (${sizeKb} KB)...</span>`;
        }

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
          if (data.status === "error") throw new Error(data.message || "Upload error");
          showSuccessScreen();
        })
        .catch(err => {
          if (statusEl) {
            statusEl.innerHTML = `<span style="color: #ff5252; font-weight: bold;">Upload error: ${err.message}</span><br><small style="color: #aaa;">Tap above to try again.</small>`;
          }
        });
      }

      function handleFileInput(evt) {
        const file = (evt.target && evt.target.files && evt.target.files[0]) ||
                     (cameraInput && cameraInput.files && cameraInput.files[0]);
        if (!file) return;

        const sizeMb = (file.size / (1024 * 1024)).toFixed(1);
        if (uploadStatus) {
          uploadStatus.innerHTML = `<span style="color: #ffc107;">Reading & optimizing photo (${sizeMb} MB)...</span>`;
        }

        const reader = new FileReader();
        reader.onerror = function() {
          if (uploadStatus) uploadStatus.innerHTML = `<span style="color: #ff5252;">Error reading photo. Please try again.</span>`;
        };
        reader.onload = function(e) {
          const rawDataUrl = e.target.result;
          const img = new Image();
          img.onload = function() {
            try {
              // High resolution scale preserving crisp philatelic detail (max 2560px)
              const maxDim = 2560;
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
              const optimizedDataUrl = c.toDataURL("image/jpeg", 0.90);
              uploadBase64(optimizedDataUrl, uploadStatus);
            } catch (err) {
              uploadBase64(rawDataUrl, uploadStatus);
            }
          };
          img.onerror = function() {
            uploadBase64(rawDataUrl, uploadStatus);
          };
          img.src = rawDataUrl;
        };
        reader.readAsDataURL(file);
      }

      if (cameraInput) {
        cameraInput.addEventListener('change', handleFileInput);
      }
      if (switchToNativeBtn) {
        switchToNativeBtn.addEventListener('click', showNativeMode);
      }

      function startLiveStream() {
        if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
          if (liveStatus) liveStatus.innerHTML = "<span style='color: #ff5252;'>Direct camera stream not supported in this browser.</span>";
          return;
        }
        const constraints = [
          { video: { facingMode: { ideal: "environment" }, width: { ideal: 1920 }, height: { ideal: 1080 } } },
          { video: { facingMode: "environment" } },
          { video: true }
        ];
        function tryStream(idx) {
          if (idx >= constraints.length) {
            if (liveStatus) liveStatus.innerHTML = "<span style='color: #ff5252;'>Camera error. Please ensure camera permissions are allowed.</span>";
            return;
          }
          navigator.mediaDevices.getUserMedia(constraints[idx])
            .then(stream => {
              video.srcObject = stream;
              video.play().catch(() => {});
            })
            .catch(err => {
              console.warn("Camera constraint " + idx + " failed:", err);
              tryStream(idx + 1);
            });
        }
        tryStream(0);
      }

      if (tryLiveBtn) {
        tryLiveBtn.addEventListener('click', () => {
          liveView.style.display = 'block';
          nativeView.style.display = 'none';
          startLiveStream();
        });
      }

      // Initialize based on Secure Context status
      if (!isSecure) {
        // Plain HTTP over local Wi-Fi -> Check if secure tunnel is available and redirect!
        fetch('/tunnel_url')
          .then(res => res.json())
          .then(data => {
            if (data && data.tunnel_url) {
              const urlParams = new URLSearchParams(window.location.search);
              if (urlParams.get('mode') !== 'native') {
                window.location.replace(data.tunnel_url);
                return;
              }
            }
            showNativeMode();
          })
          .catch(() => {
            showNativeMode();
          });
      } else {
        startLiveStream();
      }

      // Spirit Level & Grid Logic for Live Viewfinder
      const levelBtn = document.getElementById('enable-level');
      const levelContainer = document.getElementById('level-container');
      const levelBubble = document.getElementById('level-bubble');
      const gridBtn = document.getElementById('toggle-grid');
      const gridOverlay = document.getElementById('grid-overlay');
      let levelActive = false;
      let gridActive = true;

      if (gridBtn && gridOverlay) {
        gridBtn.addEventListener('click', () => {
          gridActive = !gridActive;
          gridOverlay.style.display = gridActive ? 'block' : 'none';
          gridBtn.textContent = gridActive ? 'Grid: ON' : 'Grid: OFF';
          gridBtn.style.opacity = gridActive ? '1' : '0.6';
        });
      }

      function handleMotion(event) {
        let ag = event.accelerationIncludingGravity;
        if (!ag || ag.x === null) return;
        let x = Math.max(-5, Math.min(5, ag.x));
        let y = Math.max(-5, Math.min(5, ag.y));
        let bx = 50 + (x * 10);
        let by = 50 + (y * -10);
        levelBubble.style.left = bx + '%';
        levelBubble.style.top = by + '%';
        if (Math.abs(x) < 0.5 && Math.abs(y) < 0.5) {
          levelBubble.style.background = '#00ff00';
          levelContainer.style.borderColor = '#00ff00';
          levelContainer.style.boxShadow = '0 0 14px #00ff00';
        } else {
          levelBubble.style.background = 'rgba(255,255,255,0.85)';
          levelContainer.style.borderColor = 'rgba(255,255,255,0.5)';
          levelContainer.style.boxShadow = '0 0 12px rgba(0,0,0,0.6)';
        }
      }

      function activateLevel() {
        levelActive = true;
        window.addEventListener('devicemotion', handleMotion);
        levelContainer.style.display = 'block';
        if (levelBtn) {
          levelBtn.textContent = '📐 Level: ON';
          levelBtn.style.background = '#28a745';
        }
      }

      function deactivateLevel() {
        levelActive = false;
        window.removeEventListener('devicemotion', handleMotion);
        levelContainer.style.display = 'none';
        if (levelBtn) {
          levelBtn.textContent = '📐 Level: OFF';
          levelBtn.style.background = 'rgba(255,255,255,0.2)';
        }
      }

      if (levelBtn) {
        levelBtn.addEventListener('click', () => {
          if (levelActive) {
            deactivateLevel();
          } else {
            if (typeof DeviceMotionEvent !== 'undefined' && typeof DeviceMotionEvent.requestPermission === 'function') {
              DeviceMotionEvent.requestPermission()
                .then(state => {
                  if (state === 'granted') {
                    activateLevel();
                  } else {
                    alert('Motion sensor permission was denied in your browser settings.');
                  }
                })
                .catch(err => {
                  console.error(err);
                  activateLevel();
                });
            } else {
              activateLevel();
            }
          }
        });

        // Automatically activate if no permission prompt required (e.g. Android Chrome)
        if (typeof DeviceMotionEvent !== 'undefined' && typeof DeviceMotionEvent.requestPermission !== 'function') {
          activateLevel();
        }
      }

      // Live Snap button
      if (snap) {
        snap.addEventListener("click", () => {
          if (liveStatus) liveStatus.innerHTML = "Processing capture...";
          let vWidth = video.videoWidth;
          let vHeight = video.videoHeight;
          let isScreenPortrait = window.innerHeight > window.innerWidth;
          let isVideoLandscape = vWidth > vHeight;

          if (isScreenPortrait && isVideoLandscape) {
            canvas.width = vHeight;
            canvas.height = vWidth;
            let ctx = canvas.getContext('2d');
            ctx.translate(vHeight / 2, vWidth / 2);
            ctx.rotate(90 * Math.PI / 180);
            ctx.drawImage(video, -vWidth / 2, -vHeight / 2, vWidth, vHeight);
          } else if (!isScreenPortrait && !isVideoLandscape) {
            canvas.width = vHeight;
            canvas.height = vWidth;
            let ctx = canvas.getContext('2d');
            ctx.translate(vHeight / 2, vWidth / 2);
            ctx.rotate(-90 * Math.PI / 180);
            ctx.drawImage(video, -vWidth / 2, -vHeight / 2, vWidth, vHeight);
          } else {
            canvas.width = vWidth;
            canvas.height = vHeight;
            canvas.getContext('2d').drawImage(video, 0, 0, vWidth, vHeight);
          }

          const dataURL = canvas.toDataURL("image/jpeg", 0.95);
          if (video.srcObject) {
            video.srcObject.getTracks().forEach(t => t.stop());
            video.srcObject = null;
          }
          uploadBase64(dataURL, liveStatus);
        });
      }
    </script>
  </body>
</html>"""
    return HTMLResponse(
        content=html_content,
        headers={
            "Cache-Control": "no-store, no-cache, must-revalidate, max-age=0",
            "Pragma": "no-cache",
            "Expires": "0"
        }
    )

@app.get("/tunnel_url")
def get_tunnel_url(request: Request = None):
    url = (getattr(request.app.state, "tunnel_url", None) if request and hasattr(request, "app") else None) or getattr(app.state, "tunnel_url", None)
    return {"tunnel_url": url}

@app.post("/upload_b64")
async def upload_b64(data: ImageData):
    global result_image_base64, result_is_alt_image, ui_instance
    try:
        if ui_instance:
            ui_instance.root.after(0, lambda: ui_instance.set_status("Processing Image..."))
        
        raw_str = data.image_b64.strip()
        if "," in raw_str:
            _, encoded = raw_str.split(",", 1)
        else:
            encoded = raw_str
        image_bytes = base64.b64decode(encoded)
        
        processed_img = process_image(image_bytes)
        if processed_img is None:
            import numpy as np
            nparr = np.frombuffer(image_bytes, np.uint8)
            processed_img = cv2.imdecode(nparr, cv2.IMREAD_COLOR)
        if processed_img is None:
            try:
                from PIL import Image
                import io
                pil_img = Image.open(io.BytesIO(image_bytes)).convert("RGB")
                processed_img = cv2.cvtColor(np.array(pil_img), cv2.COLOR_RGB2BGR)
            except Exception:
                pass
        if processed_img is None:
            raise ValueError("Could not decode image bytes")
        
        try:
            import numpy as np
            b, g, r = cv2.split(processed_img)
            rgb_min = np.minimum(np.minimum(r, g), b)
            rgb_max = np.maximum(np.maximum(r, g), b)
            diff = rgb_max.astype(np.int16) - rgb_min.astype(np.int16)
            color_pixels = np.sum(diff > 20)
            total_pixels = processed_img.shape[0] * processed_img.shape[1]
            color_ratio = color_pixels / total_pixels
            result_is_alt_image = bool(color_ratio < 0.1)
        except Exception:
            result_is_alt_image = False
        
        _, buffer = cv2.imencode('.jpg', processed_img)
        result_image_base64 = base64.b64encode(buffer).decode('utf-8')
        
        if ui_instance:
            ui_instance.root.after(0, lambda: ui_instance.set_status("Done! Saving..."))
            # Close UI after a brief delay
            ui_instance.root.after(500, ui_instance.close)
            
        return {"status": "ok"}
    except Exception as e:
        print(f"Error handling upload: {e}", file=sys.stderr)
        return {"status": "error", "message": str(e)}

def capture_mobile_photo_to_file():
    """
    Launches the Omnix mobile camera bridge, displays the QR code pairing UI,
    waits for the mobile device to capture and upload a photo, and returns
    the file path to the saved temporary image file (or None if cancelled).
    Does NOT read stdin and does NOT print JSON to stdout.
    """
    global server_instance, tunnel_process, ui_instance, result_image_base64, result_is_alt_image
    result_image_base64 = None
    result_is_alt_image = False

    server_instance, thread, tunnel_process, ui_instance = start_bridge(app)
    
    # Run the UI (blocks until photo received or closed by user)
    ui_instance.start()
    
    server_instance.should_exit = True
    thread.join()
    
    if isinstance(tunnel_process, list):
        if len(tunnel_process) > 0 and tunnel_process[0]:
            try:
                tunnel_process[0].kill()
            except Exception:
                pass
    elif tunnel_process:
        try:
            tunnel_process.kill()
        except Exception:
            pass
    
    temp_capture_path = None
    if result_image_base64:
        try:
            import tempfile, time
            temp_capture_path = os.path.join(tempfile.gettempdir(), f"omnix_mobile_{int(time.time())}.jpg")
            with open(temp_capture_path, "wb") as f:
                f.write(base64.b64decode(result_image_base64))
        except Exception:
            pass
            
    return temp_capture_path

def main():
    global result_image_base64, result_is_alt_image
    input_data = ""
    if not sys.stdin.isatty():
        try:
            input_data = sys.stdin.read().strip()
        except Exception:
            pass
    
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

    temp_capture_path = capture_mobile_photo_to_file()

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
    return temp_capture_path

if __name__ == "__main__":
    main()
