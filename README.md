<div align="center">
  <h1>HomeSwap</h1>
  <p><strong>Switch between lightweight, zero-root Android OS-inspired launchers from one hub.</strong></p>

  <!-- Live GitHub badges: require a PUBLIC repo named K3Soft-Hard/HomeSwap and at least 1 published Release -->
  <p>
    <a href="[https://github.com/K3Soft-Hard/HomeSwap/stargazers](https://github.com/K3Soft-Hard/HomeSwap/stargazers)">
      <img src="[https://img.shields.io/github/stars/K3Soft-Hard/HomeSwap?style=flat-square&logo=github&logoColor=white&label=Stars&color=111111&labelColor=000000&v=2](https://img.shields.io/github/stars/K3Soft-Hard/HomeSwap?style=flat-square&logo=github&logoColor=white&label=Stars&color=111111&labelColor=000000&v=2)" alt="GitHub Stars" />
    </a>
    <a href="[https://github.com/K3Soft-Hard/HomeSwap/releases](https://github.com/K3Soft-Hard/HomeSwap/releases)">
      <img src="[https://img.shields.io/github/v/release/K3Soft-Hard/HomeSwap?style=flat-square&logo=github&logoColor=white&label=Releases&color=2E7D32&labelColor=000000&v=2](https://img.shields.io/github/v/release/K3Soft-Hard/HomeSwap?style=flat-square&logo=github&logoColor=white&label=Releases&color=2E7D32&labelColor=000000&v=2)" alt="Latest Release" />
    </a>
    <a href="[https://github.com/K3Soft-Hard/HomeSwap/releases](https://github.com/K3Soft-Hard/HomeSwap/releases)">
      <img src="[https://img.shields.io/github/downloads/K3Soft-Hard/HomeSwap/total?style=flat-square&label=Downloads&color=111111&labelColor=000000&v=2](https://img.shields.io/github/downloads/K3Soft-Hard/HomeSwap/total?style=flat-square&label=Downloads&color=111111&labelColor=000000&v=2)" alt="Total Downloads" />
    </a>
    <a href="[https://github.com/K3Soft-Hard/HomeSwap/issues](https://github.com/K3Soft-Hard/HomeSwap/issues)">
      <img src="[https://img.shields.io/github/issues/K3Soft-Hard/HomeSwap?style=flat-square&label=Issues&color=555555&labelColor=000000&v=2](https://img.shields.io/github/issues/K3Soft-Hard/HomeSwap?style=flat-square&label=Issues&color=555555&labelColor=000000&v=2)" alt="Open Issues" />
    </a>
  </p>

  <p>
    <img src="[https://img.shields.io/badge/Android-10%2B-111111?style=flat-square&logo=android&logoColor=white&labelColor=000000](https://img.shields.io/badge/Android-10%2B-111111?style=flat-square&logo=android&logoColor=white&labelColor=000000)" alt="Android 10+" />
    <img src="[https://img.shields.io/badge/Root-Not%20Required-2E7D32?style=flat-square&labelColor=000000](https://img.shields.io/badge/Root-Not%20Required-2E7D32?style=flat-square&labelColor=000000)" alt="Zero Root" />
    <img src="[https://img.shields.io/badge/Shizuku-Not%20Required-2E7D32?style=flat-square&labelColor=000000](https://img.shields.io/badge/Shizuku-Not%20Required-2E7D32?style=flat-square&labelColor=000000)" alt="No Shizuku" />
    <img src="[https://img.shields.io/badge/Status-Experimental-B71C1C?style=flat-square&labelColor=000000](https://img.shields.io/badge/Status-Experimental-B71C1C?style=flat-square&labelColor=000000)" alt="Experimental" />
    <img src="[https://img.shields.io/badge/License-Apache%202.0-555555?style=flat-square&labelColor=000000](https://img.shields.io/badge/License-Apache%202.0-555555?style=flat-square&labelColor=000000)" alt="License" />
  </p>

  <p>
    <a href="#why-homeswap-exists">Why HomeSwap</a> •
    <a href="#overview">Overview</a> •
    <a href="#homeswap-hub">HomeSwap Hub</a> •
    <a href="#os-list">OS List</a> •
    <a href="#how-it-works">How It Works</a> •
    <a href="#privacy--permissions">Permissions</a> •
    <a href="#installation">Install</a> •
    <a href="#build-from-source">Build</a>
  </p>

</div>

---

## Why HomeSwap Exists

Most people who want to experience **Nothing OS**, **Pixel**, or **LineageOS** don't have a spare phone and the usual workarounds come with real downsides:

* **Root & container ROMs** can break banking apps, Play Integrity, and risk your personal data (photos, accounts, documents) on a daily driver.
* **Shizuku / Wireless Debugging** often disconnects when you walk away from home Wi-Fi or reboot your phone, making it unreliable for an everyday launcher.
* **Free "OS clone" launchers** are frequently abandoned on newer Android versions, packed with ads and trackers, or lock basic customization behind paywalls.

**HomeSwap** is a free, open-source, offline-first launcher hub built to solve that: switch between clean, lightweight, software-only takes on popular phone OSs in a single tap-while keeping your real Android system, apps, and security untouched.

---

## Disclaimer & Experimental Warning

> **Experimental Software. Use at Your Own Risk.**
>
> This project is still in active, early development. Even though it runs inside standard Android sandboxes without root or system changes, experimental builds can still have bugs, crashes, or UI glitches. In rare cases, a broken launcher could leave your home screen stuck until you switch back in Android Settings. Always keep your stock launcher installed and test on a secondary device if possible.

* **Not affiliated with Google, Nothing, or any phone brand:** HomeSwap and its launchers have no connection to Google LLC, Nothing Technology Limited, or any OEM. All styles are independent fan-made recreations.
* **Not real OS ROMs or system APKs:** These are launchers only. They do not replace your operating system, install real manufacturer system APKs, or modify system partitions. A few built-in views (like Quick Settings) are recreated strictly inside the launcher.
* **Works on any Android 10+ device:** Built to run across standard phones and tablets regardless of brand. More OS-inspired launchers are planned in the future.

---

## Overview

**HomeSwap** is a modular, zero-root launcher hub built with **Kotlin** and **Jetpack Compose**. Instead of relying on root access, Shizuku, or overlay permissions, HomeSwap downloads standalone OS-inspired launchers from this repo and switches them using Android's native default-home selector (`RoleManager` / `Settings.ACTION_HOME_SETTINGS`).

* Zero root and zero Shizuku required.
* No "Appear on Top" (`SYSTEM_ALERT_WINDOW`) overlays.
* Standalone Jetpack Compose builds.
* More OS launchers planned later.

---

## HomeSwap Hub

<p align="center">
  <img src="homeswap-1.jpg" width="32%" alt="HomeSwap Hub 1" />
  <img src="homeswap-2.jpg" width="32%" alt="HomeSwap Hub 2" />
</p>

---

## OS List

### 1. Nothing OS Launcher

* **Version:** `v8.4.0` (Experimental)
* **APK Size:** ~2.9 MB (R8 release build)
* **Info:** Flat dark launcher inspired by Nothing OS. Includes Black & White and Nothing Red (`#D71921`) color schemes, a monochrome icon pack, ~50 built-in widgets, a Weather app clone, an Essential Space clone powered by a small AI model, custom Glyph Matrix widgets & editor, an in-launcher Quick Settings overlay with a live media volume slider, an optional hidden corner trigger, and a tile editor.

<p align="center">
  <img src="nothing-1.jpg" width="30%" alt="Nothing OS Screenshot 1" />
  <img src="nothing-2.jpg" width="30%" alt="Nothing OS Screenshot 2" />
</p>

#### Nothing OS: My Clone vs. Real OS

> **Legend:** `✅` Good · `🟡` Slightly worse · `🟠` Partial · `❌` Just not

| Feature | My Clone | Real Nothing OS |
| :--- | :--- | :--- |
| Home screen & app drawer | ✅ Custom Jetpack Compose launcher | ✅ Native system launcher |
| Launcher settings | ✅ Dedicated built-in settings hub (grid, icons, themes, layout) | ✅ Built-in launcher customization settings |
| App hiding | ✅ Built-in hidden apps list (accessible via launcher settings) | ✅ Native hidden icons drawer (swipe right in app drawer) |
| App drawer search | ✅ Fast local search for installed apps | ✅ Native app drawer search |
| Resizable folders | ✅ Enlargeable folders that snap to `1×1` circles matching app icons | ✅ Native Nothing enlargeable folders |
| Real Android widgets | ✅ Supports real third-party widgets via `AppWidgetHost` | ✅ Full native `AppWidgetHost` support |
| Color schemes | ✅ Black & White and Nothing Red (`#D71921`) | ✅ System-wide theme engine |
| Monochrome icon pack | ✅ Built-in monochrome icon pack | ✅ Native Nothing monochrome icon pack |
| Built-in widgets | ✅ ~50 built-in Nothing-style widgets | ✅ Built-in Nothing widgets |
| Weather app | ✅ Built-in Weather app clone | ✅ Native Nothing Weather app |
| Quick Settings tile editor | ✅ Reorder and edit launcher tiles | ✅ System-wide tile editor |
| Essential Space | 🟡 Custom clone using a small local AI model (no system-wide integration) | ✅ Official Essential Space app & system integration |
| Glyph Matrix widgets & editor | 🟡 Software-only dot-matrix widgets (animations, image-to-glyph, PNG & JSON export/import; no physical LEDs) | ✅ Hardware Glyph Interface & LED controls |
| Nothing Quick Settings tiles | 🟡 In-launcher only (corner tap or swipe-in; live media volume, flashlight, shortcuts) | ✅ Global pull-down shade across all apps with direct toggles |
| Nothing Community app | 🟠 Opens the web app only (no native downloads or offline features) | ✅ Native Nothing Community app |
| Nothing Playground | 🟠 Opens the web app only (no native integration) | ✅ Native Nothing Playground integration |
| System Settings app | 🟠 Opens your phone's built-in Settings (`ACTION_SETTINGS`) | ✅ Native Nothing Settings app |
| Lock screen & Always-On Display | 🟠 Uses your phone's built-in system lock screen | ✅ Native Nothing lock screen & AOD |
| System gestures & recents | 🟠 Uses your phone's built-in system recents & gestures | ✅ Native recents overview & animations |
| Global notification shade | 🟠 Uses your phone's built-in notification shade | ✅ Full system notification panel |
| Built-in hardware Glyph controls | ❌ Not included (requires physical LED hardware) | ✅ Built-in physical LED controls |

---

### 2. Pixel Home

* **Status:** Under development
* **Version:** TBA
* **APK Size:** TBA
* **Info:** Under development. Screenshots and feature comparison will be added when the first build is ready.

---

### 3. More OS Launchers

Additional OS-inspired launchers are planned for future releases.

---

## Repository Structure

* `main-src/` — HomeSwap app selector / hub source code
* `src-os/` — OS launcher source code

---

## How It Works

1. Open **HomeSwap** and pick a launcher from the list.
2. Download and install the standalone APK using Android's native package installer.
3. Switch launchers through Android's default-home selector (`RoleManager.ROLE_HOME` on Android 10+, with fallback to `Settings.ACTION_HOME_SETTINGS`).
4. Return anytime using the **HomeSwap** tile inside the launcher's Quick Settings overlay or Settings menu.

---

## Privacy & Permissions

HomeSwap and its launchers do not use `libsu`, `Shizuku`, `Quickstep`, `SYSTEM_ALERT_WINDOW`, or `BIND_NOTIFICATION_LISTENER_SERVICE`.

| Permission | Used By | Purpose |
| :--- | :--- | :--- |
| `QUERY_ALL_PACKAGES` | Launchers | Lists installed apps inside the app drawer |
| `INTERNET` | Hub & Weather (optional) | Fetches the launcher registry JSON and weather data |
| `ACCESS_COARSE_LOCATION` | Optional | Auto-detects location when enabled |
| `READ_MEDIA_IMAGES` | Nothing OS (optional) | Optional image/screenshot feature on supported Android versions |

---

## Installation

1. Download the latest **HomeSwap** APK from the [Releases](https://github.com/K3Soft-Hard/HomeSwap/releases) page.
2. Pick a launcher, tap **More** and **Download**, then install the APK.
3. In the app, select the launcher you downloaded and tap **More**, then **Switch**.
4. Tap **Open** or **Set as Default**. For now, **Open** is recommended because the launchers can be buggy, though for everyday use **Set as Default** is better (use at your own risk).

---

## Build From Source

```bash
git clone https://github.com/K3Soft-Hard/HomeSwap.git
cd HomeSwap

# Build the HomeSwap app selector / hub
cd main-src
./gradlew assembleDebug

# Build an OS launcher (from repo root)
cd ../src-os
./gradlew assembleDebug
