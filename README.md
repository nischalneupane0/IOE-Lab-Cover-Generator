<div align="center">
  <img src="logo.svg" alt="IOE Lab Cover Generator Logo" width="120" height="120" />
  <h1>IOE Lab Cover Generator</h1>
  <p>A fast, lightweight (<strong>1.37 MB</strong>), 100% offline Android app built with <strong>Kotlin & Jetpack Compose</strong> for generating print-ready <strong>Tribhuvan University / Institute of Engineering (IOE)</strong> A4 lab report cover pages.</p>
  <p>
    <a href="https://github.com/nischalneupane0/IOE-Lab-Cover-Generator/releases/latest">
      <img src="https://img.shields.io/badge/Download-Latest%20APK%20(1.37%20MB)-3B5FE0?style=for-the-badge&logo=android&logoColor=white" alt="Download Latest APK" />
    </a>
  </p>
</div>

---

## Features

- **Exact A4 Print-Ready Geometry (`595.32 × 841.92 pt`)**: Shared pure-Kotlin `CoverRenderer` draws directly onto `android.graphics.Canvas` for both the live preview and vector `PdfDocument` export — matching double border frames, official TU emblem, dynamic vertical rules, word/character wrapping, and horizontal glyph scaling.
- **Individual & Group Submissions (Separate Saved Drafts)**:
  - **Individual mode:** Switch between `Solo` (with lab number marker) and `Compiled` layouts.
  - **Group mode:** Supports up to 4 group members (auto-capitalized names + uppercase roll numbers) and teacher's name, defaulting to the `A LAB REPORT` heading.
  - Both modes save and restore completely **independent drafts** so fields never leak across modes.
- **Customizable Heading & Connector**: Edit both the report heading and the text after it (default `ON`, clear to hide).
- **All 5 Constituent & 10 Affiliated IOE Campuses**: Full department mappings for every constituent and affiliated college, with styled Material 3 dropdowns and automatic centered multi-line wrapping for long campus names.
- **Typography & Per-Section Font Scales**: 5 font families (`Cambria`, `Times New Roman`, `Georgia`, `Arial`, `Calibri`) and compact **`-` / `+` 5% steppers** (`50%`–`150%` + reset) for Institution, Report (old 90% baseline as 100%), Date, Submitted By, and Submitted To.
- **Interactive AD & BS Date Picker**: Monthly calendar dialog supporting both **Bikram Sambat (1978–2099 BS)** and **Gregorian (AD)** dates with year-grid jump, month navigation, Nepal timezone (`Asia/Kathmandu`) `Today` button, Saturday highlighting, live BS ↔ AD conversion, and dynamic date format toggle (`Poush 9, 2083` | `2083/09/09`).
- **Built-in Cover Library (`My Covers`) & Viewer**:
  - Every printed cover is automatically saved to `Downloads/LabCovers/` (replacing older copies of the same name).
  - Browse saved covers with preloaded/cached thumbnails, pinch-to-zoom / double-tap inside the built-in PDF viewer (no external browser needed), share, print, or delete.
- **Logo-Matched Light & Dark Themes**: Opens in **Light Mode** by default with a top-bar toggle and palette derived directly from `logo.svg` (`#3B5FE0`, `#2A1E7A`, `#A9B8E8`, `#FFD257`).
- **100% Offline & Lightweight**: No `INTERNET` permission required. Minified & resource-shrunk release APK is **1.37 MB** with fast cold startup and in-memory thumbnail/list caching.
- **Seamless Editing**: Instant switching between **Editor** and **Live A4 Preview** preserving scroll position and zoom, **Print** button shown only in preview, `BringIntoViewRequester` + `imePadding()` keyboard visibility on every text field, clean exit straight to Home on Back, and synchronous draft persistence across app exits and Recents clears.

## Download

Grab the latest installable APK from the [Releases](../../releases/latest) page.

- **Min Android Version:** Android 7.0 (API 24)
- **Target Android Version:** Android 15 (API 35)
- **APK Size:** ~1.36 MB

## Build from Source

### Requirements
- **Android Studio:** Ladybug (2024.2) or newer
- **JDK:** 17
- **Gradle:** 8.10+ (using `gradle/libs.versions.toml`)
- **Android SDK:** `compileSdk = 35`, `targetSdk = 35`, `minSdk = 24`

### Commands
```bash
# Build debug APK
gradle assembleDebug

# Build minified & resource-shrunk release APK
gradle assembleRelease

# Run unit tests (BsDateConverterTest)
gradle testDebugUnitTest
```

> **Note:** `app/build.gradle.kts` currently signs `release` builds with the default debug keystore for convenient local installs. Configure your own release keystore before publishing to a store.

## Project Structure
```
app/src/main/java/com/ioe/labcover/
├── MainActivity.kt               # Edge-to-edge setup, theme toggle, background preload & flush
├── model/CoverModels.kt          # UI state, IOE campuses/departments, font & scale models
├── render/
│   ├── CoverRenderer.kt          # Shared vector A4 renderer (preview + PDF export)
│   └── PdfExportManager.kt       # Native PdfDocument, PrintManager, Downloads export
├── ui/
│   ├── CoverGeneratorScreen.kt   # Editor & Live A4 Preview workspace
│   ├── MyCoversScreen.kt         # Saved covers library with cached thumbnails
│   ├── CoverPdfViewerScreen.kt   # Built-in pinch-to-zoom PDF viewer
│   ├── components/               # BS/AD date picker, preview pane, styled cards & dropdowns
│   └── theme/Theme.kt            # Light & Dark Material 3 color schemes
├── util/
│   ├── BsDateConverter.kt        # Offline BS ↔ AD converter (1978–2099 BS)
│   ├── CoverPreferences.kt       # SharedPreferences persistence with sync commit support
│   └── SavedCoversRepository.kt  # MediaStore / FileProvider listing & LRU bitmap cache
└── viewmodel/CoverViewModel.kt   # StateFlow-driven UI state management
```
