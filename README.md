# Video Editor App Image Editor App (FrameStudio)

**वीडियो एडिटर ऐप इमेज एडिटर ऐप** — A dark-mode Kotlin & Jetpack Compose Android studio app for creating and editing video banners, thumbnails, posters, short videos, and AI visuals on mobile.

---

## Overview

FrameStudio gives creators a fast, touch-friendly workspace built around a spacious interactive canvas. Start from ready-to-edit templates or custom dimensions, layer stylized headlines, stickers, and photos, edit video clips with Media3, generate artwork with Gemini AI, sync designs to the cloud with Google Sign-In, and export crisp high-resolution PNG, JPG, or MP4 files.

---

## Key Features

- **Flexible Aspect Ratios:** Switch instantly between `16:9` (Video Banner / Landscape Poster), `1:1` (Square Post), `9:16` (Vertical Cover / Reel), `4:3`, or custom pixel dimensions (`320–3840 px`).
- **Interactive Multi-Layer Canvas:** Drag, resize, rotate, snap to center guides, reorder (`Forward` / `Backward`), `Duplicate`, `Delete`, and `Undo` / `Redo` edits across text, stickers, and photo layers.
- **Typography & Headline Editor:** Customize text with bundled display and editorial fonts, bold/uppercase styling, text color palettes, background highlight boxes, outlines/strokes, and drop shadows.
- **Templates, Media & Stickers:** Ready-made templates across Gaming/Action, Cinematic/Drama, Music/Vibe, and Creator/Vlog categories, alongside solid/gradient backgrounds, system Photo Picker uploads, and vector stickers.
- **High-Resolution Export:** Save finished designs in lossless **PNG** or high-quality **JPG** (`1x` or `2x` resolution) directly to `Pictures/FrameStudio` or share right away.
- **Video Studio (Media3):** Trim videos, mute audio, adjust rotation, apply visual filters/brightness/contrast, add text overlays, and export H.264 MP4 clips.
- **Gemini AI Studio:** Generate images and AI-powered storyboard videos directly in the app.
- **Google Sign-In, Cloud Sync & Creator Channels:** Authenticate with Google Sign-In, save/load canvas projects via Cloud Firestore, and open linked creator **Instagram** and **YouTube** channels in one tap.

---

## Build & Install the APK via GitHub Actions

This repository includes an automated workflow at `.github/workflows/build-apk.yml` that builds a debug APK and publishes it to GitHub Releases.

1. **Trigger a Build:**
   - Push changes to the `main` branch, **or**
   - Open the **Actions** tab on GitHub, select **Build & Release Android APK**, and click **Run workflow**.
2. **Download on Your Phone:**
   - Once the workflow finishes, open the repository's **Releases** section on your mobile browser.
   - Download the attached `.apk` file (e.g., `FrameStudio-v1.0.<run>-debug.apk`).
3. **Install on Android:**
   - Tap the downloaded `.apk` file and allow installation from your browser ("Install unknown apps") if prompted.

### Local Command-Line Build

If building locally with **JDK 21** and the **Android SDK (API 36.1)**:

```bash
chmod +x ./gradlew
./gradlew assembleDebug --stacktrace
```

The generated APK will be located at `app/build/outputs/apk/debug/app-debug.apk`.

---

## Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose, Material Design 3
- **Build System:** Gradle (`9.3.1`), Android Gradle Plugin (`9.1.1`), Kotlin Version Catalog (`gradle/libs.versions.toml`)
- **Video & Media:** AndroidX Media3 (`ExoPlayer`, `Transformer`, `Effect`)
- **Auth, Cloud & AI:** Firebase Auth + Jetpack Credential Manager (Google Sign-In), Cloud Firestore, Firebase AI Logic, Firebase App Check
