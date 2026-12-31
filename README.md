# Day Dots

**A minimalist, monochromatic Android home-screen widget that visualizes every day of the year using only circular dots.**

No text. No year or date. No counters. No percentages. No borders. No shadows. No background services.

![Android](https://img.shields.io/badge/Android-8.0%20–%2016%20(API%2026–36)-333333?style=flat-square)
![Size](https://img.shields.io/badge/APK%20Size-50%20KB-7F7F7F?style=flat-square)
![Dependencies](https://img.shields.io/badge/Dependencies-Zero-D2D2D2?style=flat-square)
![License](https://img.shields.io/badge/License-MIT-000000?style=flat-square)

---

## Preview

| January 1 (365 days) | Mid-Year (July 2) | December 31 | Leap Year (Feb 29, 366 days) |
| :---: | :---: | :---: | :---: |
| ![Jan 1](assets/jan-01.png) | ![Mid-Year](assets/mid-year.png) | ![Dec 31](assets/dec-31.png) | ![Leap Year](assets/leap-year-feb-29.png) |

---

## Features

- **Timeless (all years, forever):** Automatically tracks the current year using `LocalDate.now(ZoneId.systemDefault())` and handles leap years (`365` vs `366` dots) via `LocalDate.lengthOfYear()`.
- **Strict minimalism:** The widget layout contains only a pure-black container and the dot grid — zero text, icons, labels, buttons, or borders.
- **5 × 3 default layout:** Designed specifically for a `5 × 3` home-screen footprint (`targetCellWidth="5"`, `targetCellHeight="3"`). Resizable while preserving square spacing and perfectly circular dots.
- **Automatic daily & yearly rollover:**
  - Single low-power local-midnight wakeup via `AlarmManager.setAndAllowWhileIdle` (no exact-alarm permission needed).
  - Instant updates on `DATE_CHANGED`, `TIME_SET`, `TIMEZONE_CHANGED`, `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, and widget resize.
  - Progress is computed directly from the device clock, so restarts never reset it.
- **Zero bloat:** Pure native Android framework APIs only — zero external dependencies, ~50 KB APK, minimal battery and memory footprint.
- **Android 16 compatible:** Built with `compileSdk 36`, `targetSdk 36`, `minSdk 26`.

---

## Grid & Colour Specification

| Property | Value |
| :--- | :--- |
| Grid layout | `25 columns × 15 rows` (equal horizontal & vertical spacing) |
| Normal year (365 days) | 14 full rows of 25 + **15** left-aligned dots on row 15 |
| Leap year (366 days) | 14 full rows of 25 + **16** left-aligned dots on row 15 |
| Background | `#000000` (pure black) |
| Past days | `#333333` (dark charcoal grey) |
| Current day | `#7F7F7F` (medium grey — exactly 1 dot) |
| Future days | `#D2D2D2` (light grey) |

---

## Download & Install on Your Phone

Download the pre-built, signed APK directly from [`releases/DayDots.apk`](releases/DayDots.apk)..

### Easiest ways to get it on your phone
1. **Direct download from GitHub:** Open this repository on your phone's browser → tap `releases/DayDots.apk` → tap **Download raw file**.
2. **Quick Share / Nearby Share:** Send `releases/DayDots.apk` wirelessly from Windows to Android.
3. **WhatsApp / Telegram:** Send `releases/DayDots.apk` to yourself (*Message Yourself* / *Saved Messages*), then tap it on your phone.
4. **Google Drive or USB cable:** Copy `releases/DayDots.apk` to your phone's **Download** folder.

### Step-by-step installation
1. Open **Files** / **My Files** and tap **`DayDots.apk`**.
2. If prompted, tap **Settings** → enable **Allow from this source**, then go back.
3. Tap **Install**. (If Google Play Protect shows a standard sideload warning, tap **More details → Install anyway**.)
4. Tap **Open** once so Android activates automatic midnight and boot updates.

### Adding the widget to your home screen
- **1-tap method:** Open **Day Dots** → tap **Add widget to home screen** → confirm **Add**.
- **Manual method:** Long-press an empty area on your home screen → **Widgets** → **Day Dots** → drag the **5 × 3** preview onto an empty space.

Once placed, you do not need to keep the app open.

---

## Architecture

<p align="center">
  <img src="assets/architecture.jpg" alt="Day Dots architecture diagram" width="700" />
</p>

---

## Project Structure

```text
.
├── .github/workflows/build.yml        # GitHub Actions CI (unit tests + Gradle build)
├── app/
│   ├── build.gradle                   # Android module config (API 26–36, zero deps)
│   ├── proguard-rules.pro
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/minimal/daydots/
│       │   ├── DotGridRenderer.java        # 25×15 geometry & Canvas renderer (365/366)
│       │   ├── DayDotsWidgetProvider.java  # AppWidgetProvider, broadcasts & midnight alarm
│       │   ├── DayDotsView.java            # Minimal preview View for companion screen
│       │   └── MainActivity.java           # 1-tap widget pin helper screen
│       └── res/
│           ├── drawable/ & drawable-v31/   # Pure-black backgrounds, icons & preview PNG
│           ├── layout/                     # Minimal widget XML (FrameLayout + ImageView only)
│           ├── mipmap-anydpi-v26/          # Adaptive monochromatic launcher icon
│           ├── values/ & values-v27/       # Monochrome colors, strings & styles
│           └── xml/day_dots_widget_info.xml
├── assets/                            # Preview screenshots & architecture diagram
├── gradle/wrapper/gradle-wrapper.properties
├── releases/DayDots.apk               # Signed, installable APK (v2.0.0)
├── scripts/build-apk.ps1              # Optional Windows SDK CLI build helper
├── tests/AllYearsTest.java            # Standalone date, rollover & leap-year tests
├── .editorconfig
├── .gitignore
├── CHANGELOG.md
├── CONTRIBUTING.md
├── keystore.properties.example        # Release signing config template (never commit keys)
├── LICENSE                            # MIT License
├── build.gradle
├── gradle.properties
├── README.md
└── settings.gradle
```

---

## Build from Source

### Option 1: Android Studio (recommended)
1. Open **Android Studio** (Meerkat 2024.3.1+ recommended for API 36).
2. Choose **Open** and select this repository folder.
3. Let Gradle sync, then click **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

### Option 2: Command line (Windows PowerShell, no Gradle needed)
```powershell
.\scripts\build-apk.ps1
```
Pass `-KeystorePath`, `-KeyAlias`, `-StorePass`, and `-KeyPass` to sign with your own release key (see [`keystore.properties.example`](keystore.properties.example) for Gradle signing).

### Run the logic tests
```bash
javac tests/AllYearsTest.java
java -cp tests AllYearsTest
```

---

## Permissions

| Permission | Reason |
| :--- | :--- |
| `RECEIVE_BOOT_COMPLETED` | Re-arms the lightweight daily local-midnight alarm after a phone restart. |

No internet, location, storage, notification, or exact-alarm permissions are requested.

---

## License

Released under the [MIT License](LICENSE).
