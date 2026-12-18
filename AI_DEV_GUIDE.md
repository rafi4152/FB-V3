# 🤖 AI Developer Maintenance Guide — FB V3 Pro (`com.nexus.fbv3`)

> **MANDATORY RULE FOR ALL FUTURE AI EDITORS:**
> Always preserve this `AI_DEV_GUIDE.md` file and all `[DO NOT TOUCH - CRASH ZONE]` comments when updating or refactoring this repository.

## 🟢 SAFE TO EDIT ZONES
- `ConfigStore.java` — Default boolean/int preferences (all toggles work cleanly ON/OFF).
- `ThemeStudio.java` — Color hex arrays (`THEMES`), bundled static-weight fonts (`FONT_FILES`).
- `app/src/main/assets/fb_bookmarks.json` — Default Facebook quick bookmarks.
- `app/src/main/assets/motivation_seeds.json` & `spintax_db.json` — Motivation & Persona seeds.
- `BrowserToolsSheet.java` — Extra optional browser tools & JS helpers.

## 🔴 DO NOT TOUCH (CRASH / BUILD-BREAK / BAN ZONES)
1. **`app/build.gradle`:** Keep `compileSdk 36`, `minSdk 28` (required for `WebView.setDataDirectorySuffix()`), `targetSdk 34`, Java 17, `androidx.webkit:webkit:1.12.1`, and `signingConfigs.release`.
2. **`BrowserActivity.java` startup sequence:** `WebView.setDataDirectorySuffix()` MUST execute in `onCreate()` BEFORE `setContentView()` and BEFORE any `WebView` or `CookieManager` instance is created, otherwise Android throws `IllegalStateException`.
3. **Zero Auto-Inject Cookie Policy:** NEVER auto-inject cookies inside `BrowserActivity.onCreate()`. Persisted sessions live naturally in `app_webview_prof_<id>/`. Only inject cookies when the user clicks `Inject Cookies Now`.
4. **PixelScan Green Default (`REAL`):** Keep `SecurityTemplateEngine.MODE_REAL` returning `""` (zero JS tampering) so Facebook never detects automation on default profiles.
5. **`.github/workflows/build-fb-v3.yml`:** Keep `keytool` + `zipalign -p 4` + `apksigner sign` (v1+v2+v3) + `apksigner verify` so the APK installs directly on Android 14/15 without MT Manager.
