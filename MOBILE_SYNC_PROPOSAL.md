# Omnix Mobile Sync Proposal

## Executive Summary
This document proposes the architecture for syncing the Omnix desktop collection data with the Omnix mobile companion app (`androidApp` / `iosApp`). The primary goal is to provide a robust, **offline-first** experience for collectors attending stamp fairs or conventions where internet connectivity is often poor or unavailable.

By leveraging the existing Kotlin Multiplatform (KMP) architecture, the mobile apps can utilize the exact same `shared` SQLite database scheme and domain models, meaning the "sync" process primarily revolves around transporting the database file or a delta payload between the PC and the mobile device.

---

## The Two Sync Strategies

### Strategy A: Cloud Folder Sync (Google Drive / Dropbox)
In this approach, a third-party cloud storage provider acts as the intermediary between the PC and the mobile device. 

**How it works:**
1. **Export:** The Omnix PC app includes a background worker (or manual button) that periodically exports a compressed copy of the SQLite database (or a structured JSON backup) to a designated folder in the user's local Google Drive, Dropbox, or iCloud directory.
2. **Cloud Replication:** The cloud provider's native desktop client handles the heavy lifting of securely uploading that file to the cloud.
3. **Import:** The Omnix mobile app authenticates with the cloud provider's API (e.g., Google Drive REST API). It checks the modified timestamp of the sync file, downloads it if it's newer than the local copy, and replaces the local SQLite database.

**Pros:**
* **Anywhere Sync:** The mobile app can pull the latest update even if the user is already at the fair (assuming they have at least a momentary cellular signal).
* **Zero Network Configuration:** No dealing with firewalls, IP addresses, or port forwarding.
* **Automatic Backups:** The user inherently gets an off-site backup of their collection.

**Cons:**
* **API Complexity:** Requires integrating OAuth2 authentication and cloud provider APIs in the KMP `shared` module.
* **Storage Limits:** Users with massive collections (including hundreds of megabytes of high-res images) might eat into their free cloud storage limits.

---

### Strategy B: Local WiFi Sync (Direct Peer-to-Peer)
In this approach, the PC and the mobile device communicate directly over the user's home Local Area Network (LAN). 

**How it works:**
1. **Discovery:** The Omnix PC app runs a lightweight embedded HTTP server (e.g., Ktor Server) and broadcasts its presence on the local network using mDNS (Bonjour/ZeroConf).
2. **Pairing:** The user opens the Omnix mobile app while connected to their home WiFi. The app discovers the PC automatically. (Alternatively, the PC app can display a QR code containing its local IP address for the phone to scan).
3. **Transfer:** The mobile app makes a direct HTTP request to the PC app to download the latest `.db` file or image assets.

**Pros:**
* **Blazing Fast:** Transferring large databases or hundreds of images over a local WiFi network is instantaneous compared to uploading/downloading from the cloud.
* **No APIs or Third Parties:** Complete privacy. No reliance on Google or Dropbox APIs, and no OAuth flows to maintain.
* **No Storage Limits:** Completely bypasses cloud storage quotas.

**Cons:**
* **Proximity Requirement:** The user *must* remember to sync their phone while at home on the same WiFi network before leaving for the fair. 
* **Firewall Issues:** Windows Defender or third-party PC firewalls might occasionally block the local Ktor server, requiring the user to manually "Allow" the connection.

---

## Recommendation & Phased Approach

Given the pros and cons, the optimal path is to implement **Local WiFi Sync** first, followed by Cloud Sync as a future enhancement. 

WiFi Sync is the most "Omnix-native" approach. Because the PC app and mobile app share the Kotlin Ktor networking libraries, creating a local server/client relationship is highly straightforward and keeps the user's data completely private. Furthermore, it easily supports syncing heavy image assets without worrying about cloud storage limits.

### Phased Implementation Roadmap

* **Phase 1: QR Code Local Sync (The MVP)**
  * PC App starts a Ktor server on a random port and displays a QR code containing `http://<Local-IP>:<Port>/sync`.
  * Mobile App scans the QR code, makes an HTTP GET request, and downloads the SQLite `.db` file.
* **Phase 2: Automated Discovery (mDNS)**
  * Replace the QR code with mDNS broadcasting so the mobile app automatically finds the PC app on the network and prompts "Sync with Desktop?".
* **Phase 3: Asset Syncing**
  * Extend the HTTP endpoints to allow the mobile app to request image thumbnails that are missing from its local cache.
* **Phase 4: Cloud Fallback (Optional)**
  * Implement the Google Drive API for users who prefer "set it and forget it" background syncing.
