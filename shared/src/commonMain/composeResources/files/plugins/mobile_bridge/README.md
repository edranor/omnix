# Mobile Capture Plugin

The Mobile Capture Plugin (`mobile_bridge`) is an Omnix integration that allows users to seamlessly capture high-quality photos of collectible items (such as stamps or coins) directly from their smartphone and automatically transfer them to the desktop client.

## Components

The plugin consists of two main Python scripts:
1. `capture_image.py`: The entry point for the plugin. It initializes a FastAPI server, serves the mobile web UI, processes the captured image using OpenCV, and handles the plugin IPC standard (returning JSON to Omnix).
2. `omnix_bridge.py`: Manages the networking and desktop UI. It establishes a secure reverse SSH tunnel (via `localhost.run`), generates a QR code, and displays a Tkinter window on the desktop.

## How it Works

1. **Initialization:**
   When triggered by Omnix, `capture_image.py` starts a local FastAPI server on port 8000.
2. **Tunneling & QR Code:**
   `omnix_bridge.py` opens an SSH reverse tunnel to expose the local server to the internet using `localhost.run`. It then generates a QR code pointing to the tunnel's URL and displays it in a desktop Tkinter window.
3. **Mobile UI:**
   The user scans the QR code with their mobile device, opening a web app hosted by the FastAPI server. The web UI requests access to the phone's environment-facing camera (1080p).
   The mobile UI includes:
   - A live video feed.
   - A Rule of Thirds alignment grid.
   - A Spirit Level (using `DeviceMotionEvent`) to help the user hold their phone perfectly parallel to the item.
   - Orientation correction to ensure sideways captures are appropriately rotated.
4. **Capture & Upload:**
   When the user taps "Capture & Send", a high-quality frame is extracted from the video stream, converted to a base64 JPEG, and sent back to the desktop server via a `POST` request to `/upload_b64`.
5. **Image Processing:**
   Upon receiving the image, the desktop server utilizes OpenCV to process it:
   - **Preprocessing:** Grayscale, Gaussian Blur, Canny Edge Detection, and Morphological Closing.
   - **Contour Detection:** Identifies the item's outer boundaries and optionally inner artwork boundaries (tailored for stamps).
   - **Deskewing:** Calculates the angle of the item and performs an affine rotation to straighten it.
   - **Cropping:** Crops the image tightly around the detected boundaries.
6. **Completion:**
   The processed image is sent back to Omnix as a base64 string via a JSON response over `stdout`. The server, Tkinter window, and tunnel are then cleanly shut down.

## Requirements
- Python 3
- `fastapi`, `uvicorn`, `pydantic`
- `opencv-python` (`cv2`), `numpy`
- `Pillow`, `qrcode`
- Standard `tkinter` installation
- SSH client (for tunneling)
