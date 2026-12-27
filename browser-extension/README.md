# Omnix Storefront Bridge (Browser Extension)

Adds one-click **Edit in Omnix** buttons to any `omnix-storefront` item page and catalog card, opening that item directly in **Omnix Desktop** without adding any dealer UI to the public storefront.

## Prerequisites

1. Run **Omnix Desktop** (`omnix`).
2. Ensure the **Local API Server** is enabled in **Settings > APIs** (under *Advanced*; default port `8765`).

## Install (Unpacked)

### Chrome / Brave / Edge
1. Open `chrome://extensions` (or `edge://extensions` / `brave://extensions`).
2. Enable **Developer mode** (top right).
3. Click **Load unpacked** and select this `browser-extension/` folder.

### Firefox
1. Open `about:debugging#/runtime/this-firefox`.
2. Click **Load Temporary Add-on…** and select `browser-extension/manifest.json`.
   - *Note:* `browser-extension/manifest.json` currently declares `background.service_worker` (Chromium MV3) without `background.scripts`, so loading it as a temporary add-on in Firefox requires a Firefox build with MV3 service worker support (or adding a `background.scripts` entry in `manifest.json`).

## Usage

- **Item page (`/item/[id]`):** Click the floating **Edit in Omnix** button (bottom-right) or press **`Alt+E`**.
- **Catalog grid / list:** Hover any item card and click the **Edit** pill (top-left).
- **Popup:** Click the extension icon to verify Omnix Desktop connectivity, change the local API port, or toggle catalog-card buttons.
