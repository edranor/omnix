/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.feature.api

/**
 * Builds the standalone responsive HTML5/CSS/JavaScript mobile camera capture page
 * served by [JvmEmbeddedApiServer] at `/camera`.
 *
 * Uses native HTML file capture (accept="image" with capture="environment") which operates
 * 100% reliably over local HTTP without requiring SSL certificates or WebRTC handshake.
 */
internal object CameraWebPage {
    fun generateHtml(
        initialItemId: String,
        initialMode: String = "clip",
    ): String {
        val sanitizedItemId = initialItemId.replace("\"", "\\\"").replace("<", "").replace(">", "")
        val sanitizedMode = initialMode.replace("\"", "\\\"").replace("<", "").replace(">", "")
        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="utf-8">
              <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
              <title>Omnix Mobile Camera</title>
              <style>
                * { box-sizing: border-box; margin: 0; padding: 0; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif; }
                body {
                  background-color: #0f172a;
                  color: #f8fafc;
                  min-height: 100vh;
                  display: flex;
                  flex-direction: column;
                  align-items: center;
                  padding: 16px 12px 32px 12px;
                }
                .container {
                  width: 100%;
                  max-width: 460px;
                  display: flex;
                  flex-direction: column;
                  gap: 16px;
                }
                .header {
                  text-align: center;
                  padding: 8px 0 2px 0;
                }
                .brand {
                  display: inline-flex;
                  align-items: center;
                  gap: 8px;
                  font-size: 1.35rem;
                  font-weight: 800;
                  color: #38bdf8;
                  letter-spacing: -0.02em;
                }
                .brand-icon {
                  font-size: 1.5rem;
                }
                .subtitle {
                  font-size: 0.85rem;
                  color: #94a3b8;
                  margin-top: 4px;
                }
                .card {
                  background: #1e293b;
                  border: 1px solid #334155;
                  border-radius: 16px;
                  padding: 16px;
                  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.25);
                }
                .target-badge {
                  display: inline-block;
                  font-size: 0.72rem;
                  font-weight: 700;
                  text-transform: uppercase;
                  letter-spacing: 0.06em;
                  color: #38bdf8;
                  background: rgba(56, 189, 248, 0.12);
                  padding: 3px 8px;
                  border-radius: 6px;
                  margin-bottom: 6px;
                }
                .item-title {
                  font-size: 1.1rem;
                  font-weight: 700;
                  color: #f1f5f9;
                  word-break: break-word;
                  line-height: 1.3;
                }
                .item-meta {
                  font-size: 0.82rem;
                  color: #94a3b8;
                  margin-top: 4px;
                }
                .btn-camera-main {
                  display: flex;
                  align-items: center;
                  justify-content: center;
                  gap: 12px;
                  width: 100%;
                  padding: 20px 24px;
                  background: linear-gradient(135deg, #2563eb 0%, #1d4ed8 100%);
                  color: #ffffff;
                  border: none;
                  border-radius: 14px;
                  font-size: 1.15rem;
                  font-weight: 700;
                  cursor: pointer;
                  box-shadow: 0 6px 20px rgba(37, 99, 235, 0.45);
                  transition: all 0.15s ease-in-out;
                  -webkit-tap-highlight-color: transparent;
                }
                .btn-camera-main:active {
                  transform: scale(0.98);
                  opacity: 0.92;
                }
                .btn-camera-main svg {
                  width: 28px;
                  height: 28px;
                  fill: currentColor;
                }
                .btn-secondary {
                  display: flex;
                  align-items: center;
                  justify-content: center;
                  gap: 8px;
                  width: 100%;
                  padding: 12px 16px;
                  background: #334155;
                  color: #cbd5e1;
                  border: 1px solid #475569;
                  border-radius: 10px;
                  font-size: 0.9rem;
                  font-weight: 600;
                  cursor: pointer;
                  transition: background 0.15s;
                  -webkit-tap-highlight-color: transparent;
                }
                .btn-secondary:active {
                  background: #475569;
                }
                .btn-upload {
                  display: flex;
                  align-items: center;
                  justify-content: center;
                  gap: 10px;
                  width: 100%;
                  padding: 16px 20px;
                  background: linear-gradient(135deg, #16a34a 0%, #15803d 100%);
                  color: #ffffff;
                  border: none;
                  border-radius: 12px;
                  font-size: 1.05rem;
                  font-weight: 700;
                  cursor: pointer;
                  box-shadow: 0 4px 16px rgba(22, 163, 74, 0.4);
                  -webkit-tap-highlight-color: transparent;
                }
                .btn-upload:active {
                  transform: scale(0.98);
                }
                .btn-upload:disabled {
                  opacity: 0.55;
                  cursor: not-allowed;
                  transform: none;
                }
                .preview-box {
                  display: none;
                  flex-direction: column;
                  gap: 14px;
                  margin-top: 4px;
                }
                .preview-img-container {
                  width: 100%;
                  max-height: 380px;
                  background: #020617;
                  border-radius: 12px;
                  overflow: hidden;
                  display: flex;
                  align-items: center;
                  justify-content: center;
                  border: 1px solid #334155;
                }
                .preview-img-container img {
                  max-width: 100%;
                  max-height: 380px;
                  object-fit: contain;
                }
                .form-group {
                  display: flex;
                  flex-direction: column;
                  gap: 6px;
                }
                .form-group label {
                  font-size: 0.8rem;
                  font-weight: 600;
                  color: #94a3b8;
                }
                .form-control {
                  width: 100%;
                  padding: 12px 14px;
                  background: #0f172a;
                  border: 1px solid #475569;
                  border-radius: 8px;
                  color: #f8fafc;
                  font-size: 0.95rem;
                  outline: none;
                }
                .form-control:focus {
                  border-color: #38bdf8;
                }
                .banner {
                  display: none;
                  padding: 14px 16px;
                  border-radius: 12px;
                  font-size: 0.95rem;
                  font-weight: 600;
                  text-align: center;
                  line-height: 1.4;
                }
                .banner.success {
                  background: rgba(16, 185, 129, 0.15);
                  color: #6ee7b7;
                  border: 1px solid #059669;
                }
                .banner.error {
                  background: rgba(239, 68, 68, 0.15);
                  color: #fca5a5;
                  border: 1px solid #dc2626;
                }
                .spinner {
                  display: inline-block;
                  width: 20px;
                  height: 20px;
                  border: 3px solid rgba(255, 255, 255, 0.3);
                  border-radius: 50%;
                  border-top-color: #fff;
                  animation: spin 0.8s linear infinite;
                }
                @keyframes spin {
                  to { transform: rotate(360deg); }
                }
              </style>
            </head>
            <body>
              <div class="container">
                <div class="header">
                  <div class="brand">
                    <span class="brand-icon">⚡</span> Omnix Camera
                  </div>
                  <div class="subtitle">Direct Wi-Fi Mobile Capture Bridge</div>
                </div>

                <!-- Status Banner -->
                <div id="banner" class="banner"></div>

                <!-- Active Item Card -->
                <div class="card">
                  <div class="target-badge">Target Item</div>
                  <div id="itemTitle" class="item-title">Loading target item...</div>
                  <div id="itemMeta" class="item-meta">Connecting to Omnix Desktop...</div>
                </div>

                <!-- Initial Capture Section -->
                <div id="captureSection" class="card" style="display:flex; flex-direction:column; gap:12px;">
                  <!-- Hidden file inputs -->
                  <input type="file" id="cameraInput" accept="image/*" capture="environment" style="display:none;">
                  <input type="file" id="galleryInput" accept="image/*" style="display:none;">

                  <button id="btnCamera" class="btn-camera-main" type="button">
                    <svg viewBox="0 0 24 24">
                      <path d="M12 15.2a3.2 3.2 0 1 0 0-6.4 3.2 3.2 0 0 0 0 6.4z"/>
                      <path d="M9 2L7.17 4H4c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2h-3.17L15 2H9zm3 15c-2.76 0-5-2.24-5-5s2.24-5 5-5 5 2.24 5 5-2.24 5-5 5z"/>
                    </svg>
                    Take Photo
                  </button>

                  <button id="btnGallery" class="btn-secondary" type="button">
                    Choose from Library / Macro Lens
                  </button>
                </div>

                <!-- Image Preview & Crop Section -->
                <div id="previewBox" class="card preview-box">
                  <div id="cropWrapper" style="position:relative; width:100%; max-height:min(36vh, 260px); background:#020617; border-radius:12px; overflow:hidden; display:flex; align-items:center; justify-content:center; border:1px solid #334155; touch-action:none; user-select:none;">
                    <canvas id="cropCanvas" style="max-width:100%; max-height:min(36vh, 260px); display:block;"></canvas>
                    <div id="cropOverlay" style="position:absolute; border:2px solid #38bdf8; box-shadow:0 0 0 9999px rgba(0,0,0,0.60); border-radius:4px; display:none; touch-action:none;">
                      <div class="crop-handle" data-dir="nw" style="position:absolute; top:-12px; left:-12px; width:26px; height:26px; background:#38bdf8; border:2px solid #fff; border-radius:50%; cursor:nwse-resize; touch-action:none;"></div>
                      <div class="crop-handle" data-dir="ne" style="position:absolute; top:-12px; right:-12px; width:26px; height:26px; background:#38bdf8; border:2px solid #fff; border-radius:50%; cursor:nesw-resize; touch-action:none;"></div>
                      <div class="crop-handle" data-dir="sw" style="position:absolute; bottom:-12px; left:-12px; width:26px; height:26px; background:#38bdf8; border:2px solid #fff; border-radius:50%; cursor:nesw-resize; touch-action:none;"></div>
                      <div class="crop-handle" data-dir="se" style="position:absolute; bottom:-12px; right:-12px; width:26px; height:26px; background:#38bdf8; border:2px solid #fff; border-radius:50%; cursor:nwse-resize; touch-action:none;"></div>
                    </div>
                  </div>

                  <div id="cropToolbar" style="display:flex; justify-content:space-between; align-items:center; padding:2px 4px; gap:8px;">
                    <span id="cropHint" style="font-size:0.78rem; color:#94a3b8;">Drag corners to frame stamp</span>
                    <div style="display:flex; gap:6px; flex-shrink:0;">
                      <button id="btnAutoCrop" class="btn-secondary" style="padding:6px 10px; font-size:0.78rem; width:auto;" type="button" title="Detect stamp edges and frame automatically">Auto-Fit</button>
                      <button id="btnFullPhoto" class="btn-secondary" style="padding:6px 10px; font-size:0.78rem; width:auto;" type="button" title="Select entire captured photo without cropping">Full Photo</button>
                    </div>
                  </div>

                  <div style="display:flex; flex-direction:column; gap:8px; margin-top:2px;">
                    <button id="btnUpload" class="btn-upload" type="button">
                      Upload to Omnix
                    </button>
                    <button id="btnRetake" class="btn-secondary" type="button">
                      Retake Photo
                    </button>
                  </div>

                  <div id="metaFields" style="margin-top:2px;">
                    <details style="background:rgba(15,23,42,0.6); border:1px solid #334155; border-radius:8px; padding:8px 12px;">
                      <summary style="font-size:0.82rem; font-weight:600; color:#94a3b8; cursor:pointer;">Photo Role & Notes (Optional)</summary>
                      <div style="display:flex; flex-direction:column; gap:10px; margin-top:10px;">
                        <div class="form-group">
                          <label for="roleSelect">Photo Role / Type</label>
                          <select id="roleSelect" class="form-control">
                            <option value="Primary / Front" selected>Primary / Front</option>
                            <option value="Reverse / Back">Reverse / Back</option>
                            <option value="Detail / Macro">Detail / Macro</option>
                            <option value="Watermark / Hallmark">Watermark / Hallmark</option>
                            <option value="Packaging / Certificate">Packaging / Certificate</option>
                            <option value="Other">Other</option>
                          </select>
                        </div>
                        <div class="form-group">
                          <label for="captionInput">Caption / Notes</label>
                          <input type="text" id="captionInput" class="form-control" placeholder="e.g. Reverse centering, flaw on corner...">
                        </div>
                      </div>
                    </details>
                  </div>
                </div>
              </div>

              <script>
                let targetItemId = "$sanitizedItemId";
                let activeItemData = null;
                let preparedBase64 = null;

                const urlParams = new URLSearchParams(window.location.search);
                const currentMode = urlParams.get('mode') || "$sanitizedMode";
                const isIdentifyMode = currentMode === 'identify';
                const isVisualSearchMode = currentMode === 'visual-search';

                const bannerEl = document.getElementById('banner');
                const itemTitleEl = document.getElementById('itemTitle');
                const itemMetaEl = document.getElementById('itemMeta');
                const captureSection = document.getElementById('captureSection');
                const previewBox = document.getElementById('previewBox');
                const cropWrapper = document.getElementById('cropWrapper');
                const cropCanvas = document.getElementById('cropCanvas');
                const cropOverlay = document.getElementById('cropOverlay');
                const btnAutoCrop = document.getElementById('btnAutoCrop');
                const btnFullPhoto = document.getElementById('btnFullPhoto');
                const cameraInput = document.getElementById('cameraInput');
                const galleryInput = document.getElementById('galleryInput');
                const roleSelect = document.getElementById('roleSelect');
                const captionInput = document.getElementById('captionInput');
                const btnUpload = document.getElementById('btnUpload');
                const metaFields = document.getElementById('metaFields');

                if (isIdentifyMode) {
                  if (metaFields) metaFields.style.display = 'none';
                  const badge = document.querySelector('.target-badge');
                  if (badge) badge.textContent = 'Google Gemini Vision AI';
                  itemTitleEl.textContent = 'Identify Stamp';
                  itemMetaEl.textContent = 'Capture stamp photo to identify with Gemini AI';
                  btnUpload.innerHTML = '✨ Identify Stamp with Gemini AI';
                } else if (isVisualSearchMode) {
                  if (metaFields) metaFields.style.display = 'none';
                  const badge = document.querySelector('.target-badge');
                  if (badge) badge.textContent = 'Offline Visual Match';
                  itemTitleEl.textContent = 'Visual Similarity Search';
                  itemMetaEl.textContent = 'Photograph stamp to match against Omnix catalog images offline';
                  btnUpload.innerHTML = '🔍 Search Omnix Catalog';
                }

                function showBanner(type, message) {
                  if (!type) {
                    bannerEl.style.display = 'none';
                    return;
                  }
                  bannerEl.className = 'banner ' + type;
                  bannerEl.textContent = message;
                  bannerEl.style.display = 'block';
                }

                async function loadItemStatus() {
                  if (isIdentifyMode || isVisualSearchMode) return;
                  try {
                    const res = await fetch('/api/status');
                    if (!res.ok) return;
                    const data = await res.json();
                    if (data && data.activeItem) {
                      activeItemData = data.activeItem;
                      if (!targetItemId || targetItemId === '') {
                        targetItemId = activeItemData.id;
                      }
                      const displayTitle = activeItemData.title || activeItemData.catalogCode || 'Active Item';
                      itemTitleEl.textContent = displayTitle;
                      const metaParts = [];
                      if (activeItemData.catalogCode) metaParts.push(activeItemData.catalogCode);
                      if (activeItemData.countryName) metaParts.push(activeItemData.countryName);
                      if (activeItemData.categoryName) metaParts.push(activeItemData.categoryName);
                      itemMetaEl.textContent = metaParts.length > 0 ? metaParts.join(' • ') : 'Ready to receive photos';
                    } else if (targetItemId && targetItemId !== '') {
                      itemTitleEl.textContent = 'Item #' + targetItemId;
                      itemMetaEl.textContent = 'Linked via QR Code';
                    } else {
                      itemTitleEl.textContent = 'No Item Active in Omnix';
                      itemMetaEl.textContent = 'Open an item in Omnix Desktop, or scan its QR code';
                    }
                  } catch (err) {
                    if (targetItemId && targetItemId !== '') {
                      itemTitleEl.textContent = 'Target Item #' + targetItemId;
                      itemMetaEl.textContent = 'Ready for capture';
                    } else {
                      itemTitleEl.textContent = 'Connected to Omnix';
                      itemMetaEl.textContent = 'Server is running';
                    }
                  }
                }

                document.getElementById('btnCamera').addEventListener('click', () => {
                  cameraInput.click();
                });

                document.getElementById('btnGallery').addEventListener('click', () => {
                  galleryInput.click();
                });

                document.getElementById('btnRetake').addEventListener('click', () => {
                  previewBox.style.display = 'none';
                  captureSection.style.display = 'flex';
                  preparedBase64 = null;
                });

                let activeRawCanvas = null;
                let cropBox = { x: 0, y: 0, w: 100, h: 100 };
                let dragMode = null;
                let dragStart = { x: 0, y: 0 };
                let initialBox = { x: 0, y: 0, w: 100, h: 100 };

                function updateCropOverlayStyle() {
                  if (!cropOverlay || !cropCanvas) return;
                  const canvasRect = cropCanvas.getBoundingClientRect();
                  const wrapperRect = cropWrapper.getBoundingClientRect();
                  const offsetX = canvasRect.left - wrapperRect.left;
                  const offsetY = canvasRect.top - wrapperRect.top;

                  cropOverlay.style.left = (offsetX + cropBox.x) + 'px';
                  cropOverlay.style.top = (offsetY + cropBox.y) + 'px';
                  cropOverlay.style.width = Math.max(20, cropBox.w) + 'px';
                  cropOverlay.style.height = Math.max(20, cropBox.h) + 'px';
                  cropOverlay.style.display = 'block';
                }

                function autoDetectStampCrop(isUserInitiated = false) {
                  if (!cropCanvas) return;
                  const source = activeRawCanvas || cropCanvas;
                  const cw = source.width;
                  const ch = source.height;
                  const dw = cropCanvas.clientWidth;
                  const dh = cropCanvas.clientHeight;
                  if (!dw || !dh || !cw || !ch) {
                    setTimeout(() => autoDetectStampCrop(isUserInitiated), 60);
                    return;
                  }

                  const sampleW = 160;
                  const sampleH = Math.max(30, Math.round(160 * (ch / cw)));
                  const offCanvas = document.createElement('canvas');
                  offCanvas.width = sampleW;
                  offCanvas.height = sampleH;
                  const offCtx = offCanvas.getContext('2d');
                  offCtx.drawImage(source, 0, 0, sampleW, sampleH);
                  const imgData = offCtx.getImageData(0, 0, sampleW, sampleH).data;

                  const total = sampleW * sampleH;
                  const gray = new Float32Array(total);
                  for (let i = 0; i < total; i++) {
                    const p = i * 4;
                    gray[i] = 0.299 * imgData[p] + 0.587 * imgData[p + 1] + 0.114 * imgData[p + 2];
                  }

                  // Sample 4 border strips (thickness 4px) to interpolate local background illumination
                  const bThick = Math.min(4, Math.floor(sampleH / 6));
                  let topR = 0, botR = 0, leftR = 0, rightR = 0;
                  for (let x = 0; x < sampleW; x++) {
                    for (let t = 0; t < bThick; t++) {
                      topR += gray[t * sampleW + x];
                      botR += gray[(sampleH - 1 - t) * sampleW + x];
                    }
                  }
                  topR /= (sampleW * bThick);
                  botR /= (sampleW * bThick);

                  for (let y = 0; y < sampleH; y++) {
                    for (let t = 0; t < bThick; t++) {
                      leftR += gray[y * sampleW + t];
                      rightR += gray[y * sampleW + (sampleW - 1 - t)];
                    }
                  }
                  leftR /= (sampleH * bThick);
                  rightR /= (sampleH * bThick);

                  // Compute edge energy and local color contrast
                  const salient = new Uint8Array(total);
                  for (let y = 1; y < sampleH - 1; y++) {
                    const v = y / (sampleH - 1);
                    const bgY = (1 - v) * topR + v * botR;
                    for (let x = 1; x < sampleW - 1; x++) {
                      const u = x / (sampleW - 1);
                      const bgX = (1 - u) * leftR + u * rightR;
                      const expectedBg = (bgX + bgY) * 0.5;

                      const idx = y * sampleW + x;
                      const val = gray[idx];

                      const gx = (gray[idx + 1] - gray[idx - 1]) * 2 +
                                 (gray[idx - sampleW + 1] - gray[idx - sampleW - 1]) +
                                 (gray[idx + sampleW + 1] - gray[idx - sampleW - 1]);
                      const gy = (gray[idx + sampleW] - gray[idx - sampleW]) * 2 +
                                 (gray[idx + sampleW - 1] - gray[idx - sampleW - 1]) +
                                 (gray[idx + sampleW + 1] - gray[idx - sampleW + 1]);
                      const grad = Math.abs(gx) + Math.abs(gy);
                      const colorDiff = Math.abs(val - expectedBg);

                      if (grad > 32 || colorDiff > 25) {
                        salient[idx] = 1;
                      }
                    }
                  }

                  // 1D Projection profiles
                  const colCount = new Float32Array(sampleW);
                  const rowCount = new Float32Array(sampleH);
                  for (let y = 0; y < sampleH; y++) {
                    for (let x = 0; x < sampleW; x++) {
                      if (salient[y * sampleW + x]) {
                        colCount[x]++;
                        rowCount[y]++;
                      }
                    }
                  }

                  // 5-tap moving average filter on profiles
                  const smoothCol = new Float32Array(sampleW);
                  for (let x = 2; x < sampleW - 2; x++) {
                    smoothCol[x] = (colCount[x - 2] + colCount[x - 1] + colCount[x] + colCount[x + 1] + colCount[x + 2]) / 5;
                  }
                  const smoothRow = new Float32Array(sampleH);
                  for (let y = 2; y < sampleH - 2; y++) {
                    smoothRow[y] = (rowCount[y - 2] + rowCount[y - 1] + rowCount[y] + rowCount[y + 1] + rowCount[y + 2]) / 5;
                  }

                  let maxC = 0, maxR = 0;
                  for (let x = 0; x < sampleW; x++) if (smoothCol[x] > maxC) maxC = smoothCol[x];
                  for (let y = 0; y < sampleH; y++) if (smoothRow[y] > maxR) maxR = smoothRow[y];

                  let detected = false;
                  let cMinX = 0, cMaxX = sampleW, cMinY = 0, cMaxY = sampleH;

                  if (maxC >= sampleH * 0.12 && maxR >= sampleW * 0.12) {
                    const threshC = Math.max(sampleH * 0.08, maxC * 0.20);
                    const threshR = Math.max(sampleW * 0.08, maxR * 0.20);

                    let minX = 0, maxX = sampleW - 1;
                    while (minX < sampleW && smoothCol[minX] < threshC) minX++;
                    while (maxX > minX && smoothCol[maxX] < threshC) maxX--;

                    let minY = 0, maxY = sampleH - 1;
                    while (minY < sampleH && smoothRow[minY] < threshR) minY++;
                    while (maxY > minY && smoothRow[maxY] < threshR) maxY--;

                    const foundW = maxX - minX;
                    const foundH = maxY - minY;

                    if (foundW >= sampleW * 0.12 && foundW <= sampleW * 0.94 &&
                        foundH >= sampleH * 0.12 && foundH <= sampleH * 0.94) {
                      const padX = Math.round(foundW * 0.04);
                      const padY = Math.round(foundH * 0.04);
                      cMinX = Math.max(0, minX - padX);
                      cMaxX = Math.min(sampleW, maxX + padX);
                      cMinY = Math.max(0, minY - padY);
                      cMaxY = Math.min(sampleH, maxY + padY);
                      detected = true;
                    }
                  }

                  if (detected) {
                    cropBox.x = (cMinX / sampleW) * dw;
                    cropBox.y = (cMinY / sampleH) * dh;
                    cropBox.w = ((cMaxX - cMinX) / sampleW) * dw;
                    cropBox.h = ((cMaxY - cMinY) / sampleH) * dh;
                  } else {
                    cropBox.x = dw * 0.125;
                    cropBox.y = dh * 0.125;
                    cropBox.w = dw * 0.75;
                    cropBox.h = dh * 0.75;
                  }

                  if (isUserInitiated) {
                    cropOverlay.style.transition = 'all 0.25s cubic-bezier(0.2, 0.8, 0.2, 1)';
                    cropOverlay.style.boxShadow = '0 0 0 9999px rgba(0,0,0,0.60), 0 0 16px #38bdf8';
                    const hintEl = document.getElementById('cropHint');
                    if (hintEl) {
                      hintEl.innerHTML = detected
                        ? '<span style="color:#38bdf8; font-weight:700;">✓ Stamp auto-framed</span>'
                        : '<span style="color:#38bdf8; font-weight:700;">✓ Centered frame</span>';
                      setTimeout(() => {
                        hintEl.textContent = 'Drag corners to frame stamp';
                      }, 2500);
                    }
                    setTimeout(() => {
                      cropOverlay.style.transition = 'none';
                      cropOverlay.style.boxShadow = '0 0 0 9999px rgba(0,0,0,0.60)';
                    }, 300);
                  }

                  updateCropOverlayStyle();
                }

                function setFullPhotoCrop() {
                  const dw = cropCanvas.clientWidth;
                  const dh = cropCanvas.clientHeight;
                  cropOverlay.style.transition = 'all 0.25s cubic-bezier(0.2, 0.8, 0.2, 1)';
                  cropBox = { x: 0, y: 0, w: dw, h: dh };
                  updateCropOverlayStyle();

                  const hintEl = document.getElementById('cropHint');
                  if (hintEl) {
                    hintEl.innerHTML = '<span style="color:#cbd5e1; font-weight:700;">Full photo selected</span>';
                    setTimeout(() => {
                      hintEl.textContent = 'Drag corners to frame stamp';
                    }, 2500);
                  }
                  setTimeout(() => {
                    cropOverlay.style.transition = 'none';
                  }, 300);
                }

                if (btnAutoCrop) btnAutoCrop.addEventListener('click', () => autoDetectStampCrop(true));
                if (btnFullPhoto) btnFullPhoto.addEventListener('click', setFullPhotoCrop);

                function getPointerPos(e) {
                  const t = e.touches ? e.touches[0] : e;
                  return { x: t.clientX, y: t.clientY };
                }

                function onDragStart(e) {
                  const pos = getPointerPos(e);
                  const target = e.target;
                  if (target && target.classList.contains('crop-handle')) {
                    dragMode = target.getAttribute('data-dir');
                  } else if (target === cropOverlay || cropOverlay.contains(target)) {
                    dragMode = 'move';
                  } else {
                    return;
                  }
                  e.preventDefault();
                  dragStart = { x: pos.x, y: pos.y };
                  initialBox = { ...cropBox };
                }

                function onDragMove(e) {
                  if (!dragMode) return;
                  e.preventDefault();
                  const pos = getPointerPos(e);
                  const dx = pos.x - dragStart.x;
                  const dy = pos.y - dragStart.y;
                  const dw = cropCanvas.clientWidth;
                  const dh = cropCanvas.clientHeight;

                  if (dragMode === 'move') {
                    cropBox.x = Math.max(0, Math.min(dw - cropBox.w, initialBox.x + dx));
                    cropBox.y = Math.max(0, Math.min(dh - cropBox.h, initialBox.y + dy));
                  } else if (dragMode === 'se') {
                    cropBox.w = Math.max(30, Math.min(dw - initialBox.x, initialBox.w + dx));
                    cropBox.h = Math.max(30, Math.min(dh - initialBox.y, initialBox.h + dy));
                  } else if (dragMode === 'sw') {
                    const newX = Math.max(0, Math.min(initialBox.x + initialBox.w - 30, initialBox.x + dx));
                    cropBox.w = initialBox.x + initialBox.w - newX;
                    cropBox.x = newX;
                    cropBox.h = Math.max(30, Math.min(dh - initialBox.y, initialBox.h + dy));
                  } else if (dragMode === 'ne') {
                    const newY = Math.max(0, Math.min(initialBox.y + initialBox.h - 30, initialBox.y + dy));
                    cropBox.h = initialBox.y + initialBox.h - newY;
                    cropBox.y = newY;
                    cropBox.w = Math.max(30, Math.min(dw - initialBox.x, initialBox.w + dx));
                  } else if (dragMode === 'nw') {
                    const newX = Math.max(0, Math.min(initialBox.x + initialBox.w - 30, initialBox.x + dx));
                    const newY = Math.max(0, Math.min(initialBox.y + initialBox.h - 30, initialBox.y + dy));
                    cropBox.w = initialBox.x + initialBox.w - newX;
                    cropBox.h = initialBox.y + initialBox.h - newY;
                    cropBox.x = newX;
                    cropBox.y = newY;
                  }
                  updateCropOverlayStyle();
                }

                function onDragEnd() {
                  dragMode = null;
                }

                if (cropWrapper) {
                  cropWrapper.addEventListener('mousedown', onDragStart);
                  window.addEventListener('mousemove', onDragMove);
                  window.addEventListener('mouseup', onDragEnd);

                  cropWrapper.addEventListener('touchstart', onDragStart, { passive: false });
                  window.addEventListener('touchmove', onDragMove, { passive: false });
                  window.addEventListener('touchend', onDragEnd);
                }

                function getCroppedBase64() {
                  if (!activeRawCanvas) return preparedBase64;
                  const dw = cropCanvas.clientWidth;
                  const dh = cropCanvas.clientHeight;
                  if (!dw || !dh) return preparedBase64;

                  const scaleX = activeRawCanvas.width / dw;
                  const scaleY = activeRawCanvas.height / dh;

                  const sx = Math.max(0, Math.round(cropBox.x * scaleX));
                  const sy = Math.max(0, Math.round(cropBox.y * scaleY));
                  const sw = Math.min(activeRawCanvas.width - sx, Math.round(cropBox.w * scaleX));
                  const sh = Math.min(activeRawCanvas.height - sy, Math.round(cropBox.h * scaleY));

                  if (sw <= 20 || sh <= 20) return preparedBase64;

                  const outCanvas = document.createElement('canvas');
                  outCanvas.width = sw;
                  outCanvas.height = sh;
                  const outCtx = outCanvas.getContext('2d');
                  outCtx.drawImage(activeRawCanvas, sx, sy, sw, sh, 0, 0, sw, sh);
                  return outCanvas.toDataURL('image/jpeg', 0.90);
                }

                async function processSelectedFile(file) {
                  if (!file) return;
                  showBanner(null);

                  const reader = new FileReader();
                  reader.onload = (e) => {
                    const img = new Image();
                    img.onload = () => {
                      const maxDim = 2560;
                      let w = img.width;
                      let h = img.height;
                      if (w > maxDim || h > maxDim) {
                        if (w > h) {
                          h = Math.round(h * (maxDim / w));
                          w = maxDim;
                        } else {
                          w = Math.round(w * (maxDim / h));
                          h = maxDim;
                        }
                      }
                      const canvas = document.createElement('canvas');
                      canvas.width = w;
                      canvas.height = h;
                      const ctx = canvas.getContext('2d');
                      ctx.drawImage(img, 0, 0, w, h);
                      activeRawCanvas = canvas;
                      preparedBase64 = canvas.toDataURL('image/jpeg', 0.88);

                      cropCanvas.width = w;
                      cropCanvas.height = h;
                      const cropCtx = cropCanvas.getContext('2d');
                      cropCtx.drawImage(canvas, 0, 0);

                      captureSection.style.display = 'none';
                      previewBox.style.display = 'flex';

                      setTimeout(() => autoDetectStampCrop(false), 80);

                      cameraInput.value = '';
                      galleryInput.value = '';
                    };
                    img.src = e.target.result;
                  };
                  reader.readAsDataURL(file);
                }

                cameraInput.addEventListener('change', (e) => {
                  if (e.target.files && e.target.files[0]) {
                    processSelectedFile(e.target.files[0]);
                  }
                });

                galleryInput.addEventListener('change', (e) => {
                  if (e.target.files && e.target.files[0]) {
                    processSelectedFile(e.target.files[0]);
                  }
                });

                btnUpload.addEventListener('click', async () => {
                  const finalBase64 = getCroppedBase64() || preparedBase64;
                  if (!finalBase64) return;

                  if (isIdentifyMode) {
                    btnUpload.disabled = true;
                    btnUpload.innerHTML = '<span class="spinner"></span> Identifying with Gemini AI...';
                    showBanner(null);

                    try {
                      const payload = {
                        imageBase64: finalBase64
                      };

                      const response = await fetch('/api/identify-stamp', {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify(payload)
                      });

                      const text = await response.text();
                      let data = null;
                      try {
                        data = text ? JSON.parse(text) : null;
                      } catch (parseErr) {
                        const snippet = text ? text.replace(/[\r\n\t]+/g, ' ').slice(0, 100) : 'Empty response';
                        showBanner('error', 'Server error (' + response.status + '): ' + snippet);
                        return;
                      }

                      if (response.ok && data && data.success && data.aiIdentification) {
                        const id = data.aiIdentification;
                        const parts = [id.country, id.denomination, id.year ? '(' + id.year + ')' : ''].filter(Boolean);
                        const summary = parts.join(' ');
                        const catNum = id.catalogNumber ? ' [' + id.catalogNumber + ']' : '';
                        showBanner('success', '✓ Identified: ' + summary + catNum + ' — Sent to Omnix Desktop!');
                        if (navigator.vibrate) navigator.vibrate([60, 40, 60]);

                        previewBox.style.display = 'none';
                        captureSection.style.display = 'flex';
                        preparedBase64 = null;
                      } else {
                        showBanner('error', 'Identification failed: ' + (data && data.error ? data.error : ('HTTP ' + response.status)));
                      }
                    } catch (err) {
                      showBanner('error', 'Network error: ' + err.message);
                    } finally {
                      btnUpload.disabled = false;
                      btnUpload.innerHTML = '✨ Identify Stamp with Gemini AI';
                    }
                    return;
                  }

                  if (isVisualSearchMode) {
                    btnUpload.disabled = true;
                    btnUpload.innerHTML = '<span class="spinner"></span> Comparing features...';
                    showBanner(null);

                    try {
                      const payload = {
                        imageBase64: finalBase64
                      };

                      const response = await fetch('/api/visual-search', {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify(payload)
                      });

                      const text = await response.text();
                      let data = null;
                      try {
                        data = text ? JSON.parse(text) : null;
                      } catch (parseErr) {
                        const snippet = text ? text.replace(/[\r\n\t]+/g, ' ').slice(0, 100) : 'Empty response';
                        showBanner('error', 'Server error (' + response.status + '): ' + snippet);
                        return;
                      }

                      if (response.ok && data && data.success) {
                        const count = data.matchCount || 0;
                        showBanner('success', '✓ Visual search complete! ' + count + ' match(es) sent to Omnix Desktop!');
                        if (navigator.vibrate) navigator.vibrate([60, 40, 60]);

                        previewBox.style.display = 'none';
                        captureSection.style.display = 'flex';
                        preparedBase64 = null;
                      } else {
                        showBanner('error', 'Search failed: ' + (data && data.error ? data.error : ('HTTP ' + response.status)));
                      }
                    } catch (err) {
                      showBanner('error', 'Network error: ' + err.message);
                    } finally {
                      btnUpload.disabled = false;
                      btnUpload.innerHTML = '🔍 Search Omnix Catalog';
                    }
                    return;
                  }

                  btnUpload.disabled = true;
                  btnUpload.innerHTML = '<span class="spinner"></span> Uploading to Omnix...';
                  showBanner(null);

                  const selectedRole = roleSelect.value;
                  const enteredCaption = captionInput.value.trim();
                  const finalCaption = enteredCaption || selectedRole;
                  const roleSlug = selectedRole.toLowerCase().replace(/[^a-z0-9]/g, '-');
                  const filename = 'mobile-' + roleSlug + '-' + Date.now() + '.jpg';

                  try {
                    const payload = {
                      imageBase64: finalBase64,
                      filename: filename,
                      caption: finalCaption,
                      targetItemId: targetItemId || null
                    };

                    const response = await fetch('/api/upload-photo', {
                      method: 'POST',
                      headers: { 'Content-Type': 'application/json' },
                      body: JSON.stringify(payload)
                    });

                    const text = await response.text();
                    let data = null;
                    try {
                      data = text ? JSON.parse(text) : null;
                    } catch (parseErr) {
                      const snippet = text ? text.replace(/[\r\n\t]+/g, ' ').slice(0, 100) : 'Empty response';
                      showBanner('error', 'Server error (' + response.status + '): ' + snippet);
                      return;
                    }

                    if (response.ok && data && data.success) {
                      showBanner('success', '✓ Photo attached to Omnix successfully!');
                      if (navigator.vibrate) navigator.vibrate(60);

                      // Reset preview for next capture (e.g. reverse side)
                      previewBox.style.display = 'none';
                      captureSection.style.display = 'flex';
                      captionInput.value = '';
                      if (selectedRole.includes('Front') || selectedRole.includes('Primary')) {
                        roleSelect.value = 'Reverse / Back';
                      }
                      preparedBase64 = null;
                    } else {
                      showBanner('error', 'Upload failed: ' + (data && data.error ? data.error : ('HTTP ' + response.status)));
                    }
                  } catch (err) {
                    showBanner('error', 'Network error: ' + err.message);
                  } finally {
                    btnUpload.disabled = false;
                    btnUpload.innerHTML = 'Upload to Omnix';
                  }
                });

                loadItemStatus();
              </script>
            </body>
            </html>
            """.trimIndent()
    }
}
