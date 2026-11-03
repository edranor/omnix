# Beginner's Guide: Video Recording with OBS Studio & Editing with Kdenlive

**Target Workflow:** Software screen capture with voiceover narration for YouTube  
**Operating System:** openSUSE Tumbleweed (GNOME) with Focusrite Audio Interface  
**Document Location:** Project Root (`OBS_KDENLIVE_GUIDE.md`)

---

## 1. Quick Concept Overview

Do not try to make your video in one single "live" take. Use the two-stage studio workflow:

```mermaid
flowchart LR
    Step1["Stage 1: OBS Studio<br/>Record clean screen + casual guide audio"] --> Step2["Stage 2: Kdenlive<br/>Trim pauses, edit timeline, and record voiceover"]
    Step2 --> Step3["Stage 3: Export<br/>Render clean MP4 for YouTube"]
```

---

## 2. OBS Studio Setup (Screen Recording)

### A. First-Time Configuration (Settings)
Open OBS Studio and click **Settings** (bottom right):

1. **Video Tab:**
   * **Base (Canvas) Resolution:** Set to `1920x1080` (or match your monitor).
   * **Output (Scaled) Resolution:** Set to `1920x1080`.
   * **Common FPS Values:** Set to `30` or `60` (30 fps is ideal and creates smaller files).
2. **Output Tab (Recording Section):**
   * **Output Mode:** Simple (to start).
   * **Recording Quality:** High Quality, Medium File Size.
   * **Recording Format:** **`mkv`** (Always record to `.mkv`. If OBS or your PC hiccups, an `.mkv` file is safe and won't corrupt. OBS has an automatic *File > Remux Recordings* tool to turn it into `.mp4` instantly).
   * **Encoder:** Software (x264) or Hardware (VA-API / NVENC if available).
3. **Audio Tab:**
   * Under **Global Audio Devices**, set **Mic/Auxiliary Audio** to your **Focusrite USB Interface**.

---

### B. Setting Up Your Screen Scene
In the main OBS window:

1. Under **Sources** (bottom panel), click the **`+`** (plus) icon.
2. Select **Screen Capture (PipeWire)** (recommended for GNOME Wayland) or **Window Capture**.
3. Choose your display or the Omnix window.
4. Check the **Audio Mixer** bar at the bottom: when you speak into your Focusrite mic, the green meter should bounce comfortably into the yellow zone (around **-12 dB to -6 dB**).
   * *Tip:* Click the three dots beside your Mic in the Audio Mixer $\rightarrow$ **Filters** $\rightarrow$ add **Noise Suppression** (RNNoise - Good Quality) to eliminate PC fan noise automatically.

---

### C. Recording Your Screen Run
1. Open Omnix and have your `gb_kgvi.csv` and photos ready.
2. **Keep your desktop display scaling at 100% in GNOME Settings** (avoid fractional scaling like 125% or 133%, which causes Xwayland/Java DPI scaling glitches that shrink fonts and cause recording blur).
3. In Omnix, go to **Settings $\rightarrow$ General $\rightarrow$ Display Font Scale** and set it to **1.2x or 1.3x** (Omnix will remember this setting permanently so all text is comfortably large and sharp for YouTube 1080p recording).
4. In OBS, click **Start Recording**.
4. Go through your demo at a calm, steady pace:
   * Speak casually as you click (*"scratch track"*) to remind yourself what you did.
   * If you make a mistake or pause, **do not stop recording!** Just wait 3 seconds, redo the action correctly, and continue. You will trim the error in Kdenlive in seconds.
5. When finished, click **Stop Recording**.

---

## 3. Kdenlive Setup & Editing (Flatpak)

### A. Installing & First Launch
Install via Flatpak if not already installed:
```bash
flatpak install flathub org.kde.kdenlive
```
When Kdenlive opens:
1. Click **File > New**.
2. Select Video Profile: **1080p 30 fps** (or matching your OBS recording).
3. Under **Tracks**, you will see video tracks on top (V1, V2) and audio tracks below (A1, A2).

---

### B. Trimming the Screen Recording
1. Drag your recorded OBS `.mkv` (or remuxed `.mp4`) file from your file manager straight into the **Project Bin** (top-left window).
2. Drag the clip from the Project Bin onto **Track V1** on the timeline.
3. **Essential Editing Shortcuts:**
   * **Spacebar:** Play / Pause.
   * **Left / Right Arrows:** Step forward/backward frame by frame.
   * **X (or Razor Tool):** Cut the clip at the cursor line.
   * **Shift + Del (or Ripple Delete):** Deletes a cut segment and automatically closes the gap.
4. Cut out all long waiting pauses, mouse hesitations, or typing mistakes until the screen actions flow smoothly.

---

### C. Recording Clean Studio Voiceover (Dubbing)
This is where your radio experience shines:

1. Right-click an empty audio track (e.g. **Track A2**) $\rightarrow$ select **Track Options** or look for the small **Microphone icon** on the track header.
2. Click the **Microphone icon** to "arm" the track for recording.
3. In Kdenlive Settings (*Settings > Configure Kdenlive > Capture*), ensure Audio Capture Device is set to your **Focusrite**.
4. Click the **Record** button (or hit **Spacebar** with the track armed).
5. Watch your edited video play on the preview screen and speak your script into the mic!
6. When you stop, your new voice recording clip drops directly onto Track A2, perfectly aligned with the video.
7. Once your studio voiceover is recorded, click the **Mute icon (speaker)** on Track A1 to silence your rough "scratch track."

---

### D. Polishing the Audio Sound
1. Select your recorded voice track (A2).
2. Go to the **Effects** tab in Kdenlive and search for:
   * **Volume (Keyframeable):** Adjust overall voice level so speech peaks comfortably between **-6 dB and -3 dB**.
   * **Limiter:** Set to `-1.0 dB` to guarantee your audio never distorts or clips.

---

### E. Optional Polish: Zooming in on Small UI Details
If you want to zoom in on a small menu, dialog, or QR code:
1. Cut the clip on Track V1 just before and after the moment you want to zoom (press **X**).
2. Drag the **Transform** effect onto that cut segment.
3. In the effect properties panel, increase **Size** to `130%` or `150%` and adjust **X/Y position** to frame the button or dialog.

---

## 4. Exporting (Rendering) for YouTube

1. In Kdenlive, click the **Render** button (top toolbar) or press **Ctrl + Enter**.
2. Select **MP4 (H264 / AAC)**.
3. Choose your output file path (e.g. `Omnix_Video_1_Overview.mp4`).
4. Click **Render to File**.
5. In a few minutes, you have a crisp, high-definition, radio-quality video ready for YouTube!

---

## 5. Handy Cheat Sheet of Shortcuts

| Action | OBS Studio | Kdenlive |
| :--- | :--- | :--- |
| **Start / Stop Recording** | Hotkey configurable in Settings | N/A |
| **Play / Pause Timeline** | N/A | **Spacebar** |
| **Cut Clip at Cursor (Razor)**| N/A | **X** (or **Shift + R**) |
| **Selection Tool** | N/A | **S** |
| **Delete Gap (Ripple Delete)**| N/A | **Shift + Delete** |
| **Undo Mistake** | **Ctrl + Z** | **Ctrl + Z** |
| **Zoom In/Out on Timeline** | N/A | **Ctrl + Mouse Wheel** |
