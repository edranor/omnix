# Omnix Onboarding — Video 1: Platform Overview

**Target Duration:** 6 – 8 minutes  
**Format:** Screen recording with studio voiceover dub  
**Showcase Opening:** Great Britain King George VI "Arms" High Values (1939–1948)  
**Demo Dataset:** Great Britain King George VI Definitives & Commemoratives  
**Document Location:** Project Root (`VIDEO_OVERVIEW_SCRIPT.md`)

---

## 1. Pre-Recording Setup Checklist

Before launching OBS Studio to record your screen:

- [ ] **Display Scaling:** Keep GNOME display scaling at **100%**, and in Omnix **Settings $\rightarrow$ General**, set **Display Font Scale** to **1.2x or 1.3x** (avoids Wayland fractional scaling glitches and ensures crisp native 1080p recording).
- [ ] **Initial Populated State:** Have Omnix open to a populated database displaying the vibrant **King George VI Arms / Square High Values** (2s 6d green, 5s red, 10s dark blue, £1 brown).
- [ ] **Clean Demo Database Prepared:** Have a blank database profile ready to switch to (e.g. `Demo_KGVI`).
- [ ] **Demo Asset Folder:** Prepare a folder on your Desktop (e.g. `Demo_KGVI/`) containing:
  - `gb_kgvi.csv` (sample dataset of Great Britain King George VI).
  - A subfolder of matching specimen photos (e.g. `colnect-*-front.jpg`).
- [ ] **Chrome with Omnix Clipper:** Have Chrome open with the **Omnix Clipper extension** pinned, showing an auction, dealer, or archive page with a crisp specimen scan (e.g. KGVI high value).
- [ ] **Local API Server Active:** Ensure **Settings → APIs → Local API & Clipper Receiver** is enabled in Omnix.
- [ ] **Mobile Companion:** Have your phone/tablet ready on the same local Wi-Fi with Omnix Companion installed.
- [ ] **Mouse & Cursor:** Move the mouse smoothly; pause for 2–3 seconds on key screens to let viewers absorb the visual layout.

---

## 2. Step-by-Step Cue Sheet & Shot List

```mermaid
flowchart TD
    S1["1. Opening Hook (0:00 - 0:45)<br/>Populated KGVI Arms Showcase & Welcome"] --> S2["2. Fresh DB, Import & Images (0:45 - 2:00)<br/>CSV Ingest, Bulk Images & Chrome Clipper"]
    S2 --> S3["3. Catalog Views (2:00 - 2:45)<br/>Grid, Table & Spec Details"]
    S3 --> S4["4. Creating Sets (2:45 - 3:30)<br/>Definitive & Commem Series"]
    S4 --> S5["5. Want List (3:30 - 4:05)<br/>Targeting Missing High Values"]
    S5 --> S6["6. Adding to Inventory (4:05 - 4:55)<br/>Condition, Cost & Stockbooks"]
    S6 --> S7["7. Companion Wi-Fi Sync (4:55 - 5:55)<br/>QR Pairing & Snapshot Sync"]
    S7 --> S8["8. Album Page Creation (5:55 - 7:00)<br/>WYSIWYG, Checklist & PDF"]
    S8 --> S9["9. Reports & Outro (7:00 - 7:45)<br/>Collection Metrics & Call to Action"]
```

---

### Step 1: The Visual Hook — KGVI Arms Showcase & Welcome (0:00 – 0:45)
* **On Screen:** 
  * Omnix opens displaying the **King George VI "Arms" High Values** (1939–1948) in rich, vibrant color (the 2s 6d green, 5s red, 10s dark blue, and £1 brown).
  * Click the **10s Dark Blue** or **£1 Brown** to reveal the detailed metadata panel with high-res scan, watermark, and catalog values.
* **Voiceover Talking Points:**
  * *"Welcome to Omnix — a modern, open-source, local-first collectibles manager built specifically for collectors."*
  * *"Whether you collect classic stamps, coins, banknotes, or medals, Omnix gives you complete control over your collection without forced cloud subscriptions or proprietary lock-in."*
  * *"Your data lives 100% on your own computer in a high-speed local database."*
  * *"Here you can see a fully cataloged set of Great Britain King George VI High Value Arms stamps in all their color and detail."*
  * *"Now, let’s see how effortless this is to set up from scratch. I’ll switch to a brand new, empty collection..."*

---

### Step 2: Fresh Database, Ingest & Images (0:45 – 2:00)
* **On Screen:** 
  * Click **Database** $\rightarrow$ **Switch Database** (or open clean `Demo_KGVI` profile).
  * Go to **Database** $\rightarrow$ **Import Data...**, select `gb_kgvi.csv`, and click **Import**.
  * Watch the progress indicator and see the catalog instantly populate.
  * Go to **Database** $\rightarrow$ **Bulk Import Images...**, select the `Demo_KGVI/images/` folder, and import. Specimen photos map to catalog items immediately.
  * **Omnix Clipper Demo**:
    * Click an item that needs a reference photo (e.g. *1940 Stamp Centenary* or a high-value auction specimen).
    * Switch to Google Chrome displaying an auction listing or dealer web page.
    * Click the **Omnix Clipper** extension icon (or right-click $\rightarrow$ *Clip Image to Omnix*).
    * Alt-Tab back to Omnix: the clipped high-res image attaches instantly to the active item card via the embedded local API server!
* **Voiceover Talking Points:**
  * *"Notice that Omnix supports multiple independent collections and databases."*
  * *"Nobody enjoys typing in hundreds of items manually. Omnix makes onboarding fast."*
  * *"Here we import a standard CSV list exported from community catalogs like Colnect for Great Britain King George VI."*
  * *"In seconds, Omnix automatically builds the taxonomy: countries, sections, issue dates, and catalog references."*
  * *"Next, with the Bulk Image Importer, your local specimen photos link straight to your catalog numbers automatically."*
  * *"And when you find a specimen online, the Omnix Clipper Chrome extension lets you clip high-res photos directly from auction listings or dealer websites straight into the active item in one click—no manual saving or file renaming required."*

---

### Step 3: Exploring Catalog Views (2:00 – 2:45)
* **On Screen:** 
  * Toggle between **Grid View** (visual thumbnail cards) and **Table/List View** (compact spreadsheet columns).
  * Click an item (e.g. *1948 £1 Silver Wedding*) to open the detail panel.
* **Voiceover Talking Points:**
  * *"Omnix adapts to how you prefer to browse."*
  * *"The Grid View provides high-resolution visual cards, while the Table View offers dense, sortable columns for fast searching."*
  * *"Clicking any item reveals full technical specifications: issue dates, perforations, watermarks, face values, and reference values."*

---

### Step 4: Creating & Managing Sets (2:45 – 3:30)
* **On Screen:** 
  * Show the 1937–1947 Definitive Series grouped into a cohesive Set.
  * Point out the set completion progress indicator.
* **Voiceover Talking Points:**
  * *"Collectors don't just collect individual stamps; we collect series and sets."*
  * *"Omnix lets you assemble items into definitive or commemorative sets."*
  * *"This makes tracking set completion effortless and sets up our digital album pages later."*

---

### Step 5: Adding to the Want List (3:30 – 4:05)
* **On Screen:** 
  * Right-click a missing high-value stamp $\rightarrow$ select **Add to Want List**.
  * Switch to the **Want List** tab to show the targeted item with priority and notes.
* **Voiceover Talking Points:**
  * *"Spotting gaps in your collection is simple."*
  * *"Right-click any unowned item to send it straight to your Want List."*
  * *"You can set target buy prices and condition criteria so you're ready when browsing dealer tables."*

---

### Step 6: Adding to Inventory & Stockbook Locations (4:05 – 4:55)
* **On Screen:** 
  * Select an item $\rightarrow$ click **Acquire / Add to Inventory**.
  * Choose condition grade (e.g. *Mint Never Hinged*).
  * Enter purchase cost and select physical location: *Stockbook 1 > Page 3*.
  * *(Optional)* Briefly demonstrate pro-rata lot costing for bulk purchases.
* **Voiceover Talking Points:**
  * *"In Omnix, there is a clear distinction between the general catalog reference and your actual physical specimen."*
  * *"When you acquire an item, you record its specific physical condition grade, what you paid, and exactly where it lives."*
  * *"Locations can represent physical albums, stockbooks, or safe boxes, so you can always locate your specimen in real life."*
  * *"And if you buy a bundle or auction lot, Omnix can automatically distribute the purchase cost pro-rata across all items."*

---

### Step 7: Companion Wi-Fi Sync — The "Magic Moment" (4:55 – 5:55)
* **On Screen:** 
  * On Desktop: Click **Mobile Sync** to reveal the local QR code panel.
  * On Mobile (screen capture or picture-in-picture): Open **Omnix Companion**, tap **Pair**, scan the QR code.
  * Tap **Download**; show the KGVI collection appearing instantly on the phone.
  * Show a quick field acquisition logged on mobile, then pushed back to desktop.
* **Voiceover Talking Points:**
  * *"Here is one of Omnix's standout features: the two-way Companion mobile sync."*
  * *"No third-party cloud accounts, no data leaks. Desktop and phone sync directly across your home Wi-Fi."*
  * *"Simply scan the QR code to pull your entire database and want list to your phone or tablet."*
  * *"When you're out at a stamp show, you have full offline access. Record what you buy on the bourse floor, and when you get home, push your changes back to the desktop in seconds."*

---

### Step 8: Designing & Printing Album Pages (5:55 – 7:00)
* **On Screen:** 
  * Open **Page Sets** $\rightarrow$ select the KGVI album.
  * Showcase the **Live WYSIWYG preview**: stamp mount boxes, denominations, titles, and borders.
  * Toggle **Checklist Mode**: show owned stamps in full color and missing stamps in desaturated monochrome.
  * Click **Compile PDF**; open the generated PDF ready for binder printing.
* **Voiceover Talking Points:**
  * *"For physical collectors who mount their stamps, Omnix includes a built-in album page publisher."*
  * *"It uses an intuitive layout system to arrange stamp mount boxes, borders, and typography automatically."*
  * *"In Checklist Mode, owned items appear in full color while missing stamps render in subtle monochrome—giving you a visual roadmap of your collection."*
  * *"One click compiles a print-ready PDF formatted to your exact paper size, with full bidirectional support for AlbumEasy."*

---

### Step 9: Quick Look at Reports & Outro (7:00 – 7:45)
* **On Screen:** 
  * Briefly open the **Reports** tab (visual completion progress bars, category breakdown).
  * Return to the main catalog screen.
* **Voiceover Talking Points:**
  * *"Finally, the Reports section gives you clear visual analytics on your collection's progress and financial value."*
  * *"Omnix is 100% free, open-source, and runs on Windows, macOS, and Linux."*
  * *"In our next video, we'll walk through installing Omnix on your computer from pre-built binaries."*
  * *"Links to the project and release downloads are in the description below. Thanks for watching!"*

---

## 3. Post-Recording Production Tips

1. **Split Recording (The Two-Pass Method):**
   * Record the screen first in OBS Studio without worrying about speech.
   * Edit out any hesitation, slow typing, or misclicks in **Kdenlive**.
   * Then, put on your headphones and record the voiceover tracks in comfortable sections while watching the edited video play back.
2. **Audio Levels:**
   * Keep voice peaks around **-6 dB to -3 dB** on your master meter.
   * Use Kdenlive's limiter set to `-1.0 dB` to eliminate clipping.
3. **YouTube Description & Chapters:**
   * When uploading, paste the timestamps from this script directly into your YouTube video description so viewers can click directly to specific features.
