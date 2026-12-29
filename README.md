<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png" width="112" height="112" alt="AniX Drive Logo" />

# AniX Drive

**Multi-Cloud Google Drive & Cloudflare Index Explorer, Media3 Video Player, Cross-Account Cloner, Offline Office/PDF Editor, and Hardware-Accelerated CAD Suite for Android**

[![Android](https://img.shields.io/badge/Android-SDK%2024%20--%2036-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Media3](https://img.shields.io/badge/Media3%20%2B%20FFmpeg-1.11.1-FF6D00?style=for-the-badge&logo=ffmpeg&logoColor=white)](https://developer.android.com/media/media3)
[![Rust Engine](https://img.shields.io/badge/Artefact%20Engine-Rust%20NDK%20(arm64)-DEA584?style=for-the-badge&logo=rust&logoColor=black)](engine/)

Package ID: `com.animesh.anix.drive`

</div>

---

## Overview

**AniX Drive** combines a full-featured multi-account Google Drive client and Cloudflare Index Worker browser with a built-in native document/CAD productivity suite and hardware/software Media3 video player—so you can browse, clone, download, watch, inspect, and edit files without leaving the app.

### Key Capabilities

| Area | What It Does |
|---|---|
| **Multi-Account Cloud Explorer** | Manage multiple Google Drive accounts (`My Drive`, `Shared Drives`, Starred, Recent, Trash, Storage quota pools) plus **Cloudflare Index Workers** and an **All Workers (Merged)** view. |
| **Cross-Account Cloner** | Server-side / batch clone files and folders between Google Drive accounts with live logs (`CloneLogsDialog`), collision handling, and WorkManager background reliability. |
| **Download Manager & History** | Configurable download destinations (`App / AniXDrive`, `Downloads / AniXDrive`, or custom SAF folder), parallel download concurrency (`1–8`), full-filename wrap controls, unified **History** bottom tab with multi-select, and **Sync to Google Drive** directly from Offline / Worker / Drive history. |
| **Video Player** | Built-in **Video Player** powered by Jetpack Media3 (`1.11.1`) + NextLib FFmpeg software/hardware decoder fallback, PiP mode, gesture brightness/volume/seek controls, background service notification controls, and external player handoff. |
| **Theming & Customization** | Dynamic Material 3 Day / Night / AMOLED themes and per-viewer Day / Night / Sepia modes synced with the app's primary accent color. |

---

## Built-in Document, Spreadsheet, Presentation & CAD Suite

Powered by the embedded Rust NDK [Artefact](engine/) engine (`libartefact.so`) plus an offline WebView/Canvas engine:

| Viewer Brand | Supported Formats | Editing & Inspection Capabilities | Export / Save As |
|---|---|---|---|
| **AniX PDF** | `.pdf` (including encrypted PDFs) | Native text editing across **all pages** (`Continuous` & `Pager` modes), ink/highlight/box/note/stamp annotations, form filling & reset, handwritten & P12 digital signatures, page organizer (rotate, move, duplicate, delete, insert blank), password protection, undo/redo | `.pdf`, optimized `.pdf`, PNG/ZIP, `.txt` |
| **AniX Doc** | `.docx`, `.docm`, `.dotx`, `.doc`, `.odt`, `.rtf`, `.md`, `.txt` | Real-time keystroke cursor typing (`\u200B` live stream), on-page blue selection highlights, docked **Cut / Copy / Paste** synced with Android clipboard, formatting & paragraph alignment, `Insert → Picture` with resize/rotate tools, 24-swatch text & 12-swatch highlight palettes, tables, links | `.docx`, `.odt`, `.rtf`, `.html`, `.md`, `.txt`, `.pdf` |
| **AniX Excel** | `.xlsx`, `.xlsm`, `.xlsb`, `.xls`, `.ods`, `.csv`, `.tsv` | High-density sheet canvas, **Data Validation dropdowns** with viewport-clamped `▾` buttons + formula-bar `Lists (N) ▾` jump navigator, right-edge draggable vertical scrollbar (`Row N`), color-coded formula reference boxes, 30-swatch Fill/Font grids, Drag AutoFill, hide/unhide tracks, freeze panes | `.xlsx`, `.csv`, `.pdf` |
| **AniX Slides** | `.pptx`, `.ppsx`, `.potx`, `.ppt`, `.odp` | Slide renderer, speaker notes sheet, fullscreen presentation mode, cross-slide text search, password unlock | `.pptx`, `.pdf` |
| **AniX CAD** | `.dxf`, `.dwg` | `5000x` max zoom hardware-accelerated canvas, `BLOCKS`/`INSERT`/`DIMENSION` expansion, outlier-resistant survey cluster bounds, LibreDWG WASM bridge fallback, typed **OSNAP** (**Corner, Midpoint, Endpoint, Center, Quadrant, Intersection**) with geometric snap markers, 3-decimal (`%.3f`) coordinate readouts, distance/polyline/area/angle measurement tools, drawing tools, and toggleable color-coded on-drawing arrow callouts | `.dxf`, PNG |
| **AniX Code / Text / Image / Archive / Audio** | Source code, JSON/XML/YAML, PNG/JPG/WebP, ZIP/CBZ, MP3/FLAC/AAC | Syntax-highlighted code editor, plain text editor, image crop/annotate/adjustments, archive entry preview & extract, built-in audio player | Original / edited formats |

---

## Required Login & Account Setup Process

AniX Drive keeps credentials encrypted locally (`EncryptedSharedPreferences` / Security Crypto) and does **not** expose your isolated sessions to Chrome history or system settings unless you choose the Phone Account picker.

Full Drive access uses scope:
```text
https://www.googleapis.com/auth/drive
```

### Method 1: Phone Google Account (1-Tap Chooser)
Best when the Gmail account is already logged in on your Android device.
1. Open **Accounts → Connect Google Drive**.
2. Tap **Sign in with Google** (uses Credential Manager / Google Play Services).
3. Select the Google account and grant Drive permission.
4. **Developer Error 10 Troubleshooting (Custom Builds / Sideload APKs):**
   - If Google Play Services rejects the signature with **Error 10**, open **View App Package & SHA-1** inside **Connect Google Drive**.
   - In **Google Cloud Console → APIs & Services → Credentials**, create an **Android OAuth 2.0 Client ID** with:
     - **Package name:** `com.animesh.anix.drive`
     - **SHA-1 fingerprint:** Copy the exact installed APK SHA-1 shown in the dialog (e.g. from your debug or upload keystore).
   - Ensure **Google Drive API** is enabled in that Cloud project and your Gmail account is listed as a Test User if the OAuth consent screen is in Testing mode.

### Method 2: In-App Isolated Browser OAuth (PKCE Client ID) — Recommended for Sideloading
Works on any device without matching Play Services APK signing keys, and keeps logins inside AniX Drive.
1. Create a Google Cloud Project and enable the **Google Drive API**.
2. Under **Credentials → Create Credentials → OAuth client ID**, choose one of:
   - **Desktop app** *(recommended)*: Generates a `Client ID` (`*.apps.googleusercontent.com`) and `Client Secret` (`GOCSPX-...`). AniX Drive uses an ephemeral loopback server (`http://127.0.0.1:<port>/oauth2redirect`) with PKCE S256.
   - **Android / Custom Scheme**: Register custom redirect URI `com.animesh.anix.drive:/oauth2redirect`.
3. Paste your **Client ID** (and **Client Secret** for Desktop clients) into **2. In-App Login (Client ID)** and tap **Save & Sign in**.

### Method 3: Direct OAuth Access / Refresh Token
Under **3. Enter Access Token Directly**, paste a temporary Google Drive OAuth2 access token (`ya29...`) generated from Google OAuth Playground or CLI for quick access or automated testing.

### Method 4: Cloudflare Index Worker
Browse public or private Google Drive Index Workers directly without Google OAuth:
1. Go to **Accounts → Add Cloudflare Worker**.
2. Enter a display label, your Worker base URL (`https://your-worker.workers.dev`), optional root prefix (`0:`, `1:`, etc.), and optional **Admin Key** or **Username / Password** if the node uses Protected Auth.
3. Tap **Test Connection** to auto-discover Worker nodes and save. Add 2+ Workers to unlock **All Workers (Merged)**.

---

## Requirements & Building from Source

### Prerequisites
- **Android Studio** (Ladybug / Meerkat or newer) with **AGP 9.1.1**
- **JDK 11+**
- **Android SDK:** `compileSdk 36`, `minSdk 24`, `targetSdk 36` (`arm64-v8a` ABI)
- **Optional (only if modifying Rust engine in `engine/`):** Rust toolchain + `cargo-ndk` + Android NDK

### Setup & Build
1. Clone the repository:
   ```bash
   git clone https://github.com/SIESTAANI2002/AniX-Drive.git
   cd AniX-Drive
   ```
2. *(Optional)* Copy `.env.example` to `.env` if configuring Secrets Gradle Plugin variables.
3. Build the Debug APK:
   ```bash
   ./gradlew :app:assembleDebug
   ```
4. Run unit & Robolectric UI tests:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
5. *(Optional)* Rebuild the native Rust document engine (`app/src/main/jniLibs/arm64-v8a/libartefact.so`):
   ```bash
   cd engine
   cargo ndk -t arm64-v8a --platform 24 -o ../app/src/main/jniLibs build --release -p artefact-mobile
   ```

> **Note:** Keystores (`*.jks`, `*.keystore`), `local.properties`, `.env`, and Firebase config files (`google-services.json`, `firebase-applet-config.json`) are excluded by `.gitignore`. Debug builds automatically fall back to Android's default debug signing configuration when `debug.keystore` is absent in the root directory.
