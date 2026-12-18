<div align="center">

# 🛡️ FB V3.5 Pro

**Multi-Profile Facebook Anti-Detect Browser & Growth Controller for Android**

![Engine](https://img.shields.io/badge/Engine-Native%20Chromium%20WebView-00C48C?style=for-the-badge)
![Version](https://img.shields.io/badge/Release-FB%20V3.5%20Pro-1877F2?style=for-the-badge)
![Signing](https://img.shields.io/badge/APK%20Signed-v1%20%2B%20v2%20%2B%20v3-F6C95E?style=for-the-badge)
![Android](https://img.shields.io/badge/Android-9.0%2B%20(minSdk%2028)-38BDF8?style=for-the-badge)

</div>

---

## 📌 Overview

**FB V3.5 Pro** (`com.nexus.fbv3`) combines a **GoLogin / Telegram Glass** multi-profile manager with a fast, customizable **Via-style** browser powered by Android's native Chromium engine (`androidx.webkit`). Each active profile runs inside an isolated Android process (`:slot1` – `:slot10`) with its own physical cookie and storage directory (`WebView.setDataDirectorySuffix()`).

---

## ✨ Core Features

| Module | Highlights |
| :--- | :--- |
| **Isolated Multi-Profile Slots** | Up to 10 simultaneous isolated processes (`:slot1..:slot10`), zero cross-profile cookie mix, per-slot `ProxyController` (HTTP / HTTPS / SOCKS5 + Auth), and live proxy tester. |
| **Coherent Stealth & Desktop Mode** | Synchronizes User-Agent with Chromium C++ Client Hints (`UserAgentMetadata` / `Sec-CH-UA`), strips `; wv`, auto-redirects `m.facebook.com → web.facebook.com`, and switches 1-tap between **GoLogin Smart / Real Native / Strict PC**. |
| **Via Browser Experience** | 72 direct tools in a customizable **Spring-Snap Grid** (`3–5 cols × 3–6 rows`, default `4×5`), parent-child smart Back tab closing, frozen tab/mode restore, editable global bookmarks, blank start page, and Cookie Studio. |
| **Account & Growth Suite** | Full Credential + Email + Separate Email Notes + 2FA TOTP Vault, 5s Live FB UID Checker (list + in-browser alert), Bulk CSV / Combo / Portable Session ZIP Import & Export, and Bulk Video Folder Picker for Meta Business Suite. |
| **Clean-Hash Media Downloader** | Long-press any image or video to save into `Download/FB_V3/Images/` or `Videos/` with instant EXIF stripping & fresh MD5 hash, plus zero-width tracking-free text copy. |
| **3D Glass UI & Customization** | 30 themes (15 rich Chocolate themes + Telegram Glass, GoLogin Dark, Plush & Meta Light), 22 offline static Bold/Black fonts, live preview theme/color studio, 5,000 coherent Bengali motivations (30s popup + Android system notifications), and battery-optimized 90Hz Choreographer animations. |
| **Cloud Sync & AI Config** | Firebase Realtime DB + Supabase REST dual sync, Full Session ZIP backup, Bug & Crash Report Center, Secret Deep Console (long-press app title), and AI-Editable Master Config JSON with 1-tap Undo & Factory Reset. |

---

## 📂 Repository Architecture

```text
FB-V3/
├── .github/workflows/build-fb-v3.yml   # Automated Release Build + apksigner v1/v2/v3 + Source ZIP
├── app/
│   ├── build.gradle                    # AGP 8.9.1, SDK 36, minSdk 28, Java 17, androidx.webkit
│   └── src/main/
│       ├── AndroidManifest.xml         # 10 isolated browser slot processes (:slot1..:slot10)
│       ├── assets/
│       │   ├── fonts/                  # 22 offline static-weight Bold/Black/Bengali TTF fonts
│       │   ├── fb_bookmarks.json       # Default bookmarks (FB Mobile, Web, Biz, PixelScan FP)
│       │   ├── motivations_10k.txt     # 5,000 coherent Bengali focus & income motivations
│       │   └── personas_100m.json      # Offline multi-country persona & hook database
│       ├── java/com/nexus/fbv3/        # 48 modular Java classes
│       └── res/                        # Vector SVG icons, 3D glass drawables & XML layouts
├── AI_DEV_GUIDE.md                     # Safe-edit & crash-zone rules for future AI updates
├── FB_V3_Master_Config_Template.json   # Annotated 1-file config template
└── push_to_github.sh                   # Clean 1-command Termux GitHub push script
```

---

## 🚀 Build & Release (GitHub Actions)

1. Extract the project in Termux and push to your `FB-V3` repository:
   ```bash
   chmod +x push_to_github.sh && bash push_to_github.sh
   ```
2. GitHub Actions automatically compiles, page-aligns (`zipalign -p 4`), signs (`apksigner` v1+v2+v3), verifies signatures, and publishes both release assets:
   * **`FB-V3.apk`** — Direct-install verified release APK (no external re-signing needed).
   * **`FB-V3-Full-Source-For-AI.zip`** — Complete clean source archive for future updates.

---

## 📁 On-Device Storage Layout

All exports and downloads stay cleanly organized under one folder:

```text
Download/FB_V3/
├── Images/       # Clean-MD5 & EXIF-stripped images
├── Videos/       # Clean-MD5 MP4 videos
├── Pages/        # Offline saved HTML pages
├── Backups/      # Full & selected-profile portable session ZIPs
├── Sheets/       # CSV spreadsheet exports
├── Studio/       # Generated 1024px HD avatars & covers
├── Config/       # AI-editable Master Config JSON
└── BugReports/   # Diagnostic & crash reports
```
