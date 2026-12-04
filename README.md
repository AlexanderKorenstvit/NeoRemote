# NeoRemote

> **Current version: v0.8 (2026-12-04), debug build, not yet tested on a device.**
> New: Wi-Fi TV mode using the Android TV Remote Protocol v2 (the same protocol as the Google TV phone app): no Bluetooth pairing. Pick the TV (auto-discovered or by IP), type the 6-character code shown on the TV, and use a simple remote screen. The old Bluetooth screens remain available from a link at the bottom of the Wi-Fi screen.

| Version | Date | Notes |
|---|---|---|
| v0.8 | 2026-12-04 | New default screen: Wi-Fi Android TV Remote v2 (discovery, 6-char pairing code, simple remote). Bluetooth mode kept as secondary (awaiting device test) |
| v0.7 | 2026-12-04 | Connection self-repair: merge duplicate devices by name, Reset Bluetooth connection (Settings > Diagnostics), clearer recovery messages (awaiting device test) |
| v0.6 | 2026-12-04 | Connect: auto-forget stale pairing and re-pair, honest failure instead of fake connected, LE-address hint (awaiting device test) |
| v0.5 | 2026-12-04 | Pairing: stop scan before pairing, show the system's failure reason, Hebrew guidance (awaiting device test) |
| v0.4 | 2026-12-04 | Pairing no longer spins forever: detects refused/unanswered pairing and tells what to do on the TV (awaiting device test) |
| v0.3 | 2026-12-04 | Connect fix: waits for HID app registration, retries, no false failure after v0.2 (awaiting device test) |
| v0.2 | 2026-12-04 | Mouse and Bluetooth scan fixes, UI overlap fixes (awaiting device test) |
| v0.1 | 2026-11-30 | First debug build |

**Turn your Android phone into a complete smart TV remote.**

NeoRemote connects to Android TV, Google TV, Fire TV, smart projectors and generic Bluetooth HID receivers over Bluetooth Classic HID, Bluetooth LE (HOGP) or your local WiFi network, and gives you every key a real remote has, plus a trackpad, a keyboard and quick app shortcuts.

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![minSdk](https://img.shields.io/badge/minSdk-24-green)
![targetSdk](https://img.shields.io/badge/targetSdk-36-brightgreen)

## Features

### Full remote control
- **Navigation tab** with D-pad, Back, Home, Menu, power, input source (HDMI 1/2), volume and channel rockers
- **Trackpad tab** with adjustable pointer sensitivity, left/right click and scroll
- **Media tab** with play/pause, rewind/fast-forward, next/previous track and stop
- **Keypad tab** with digits, dot and the four Android TV color buttons (A/B/C/D)
- **Apps tab** with quick-launch shortcuts for installed TV apps
- **On-device keyboard** to type text straight into TV search fields
- Every command carries its standard HID usage code: voice assistant, search, EPG guide, subtitles/CC, audio track, aspect ratio, info/OSD, sleep and more

### Three ways to connect
| Mode | How it works |
|---|---|
| **Bluetooth Classic HID** | The phone registers as a standard HID keyboard/mouse/remote (SDP record) and pairs like any Bluetooth remote |
| **Bluetooth LE (HOGP)** | GATT server exposing a HID-over-GATT report characteristic |
| **WiFi network bridge** | Automatic subnet scan discovers TVs by their service port: Android TV (5555), Roku (8060), Samsung (8001), LG webOS (3000), or enter the TV's IP directly |

Device discovery recognizes Android TV, Google TV, Fire TV, smart projectors, tablets and generic HID receivers, and keeps a history of previously connected devices.

### Link verification and diagnostics
- Guided onboarding walks through pairing step by step
- After connecting, NeoRemote sends a test key and asks you to confirm the TV reacted, then reports round-trip **latency**
- **Command history** and a last-command indicator, with optional **haptic feedback**

### Virtual TV screen
A simulated TV HUD mirrors what your commands do (volume bar, current app, input, channel), so the remote can be tried and demoed end to end before a real TV is connected.

### Personalization
- Interface in **Hebrew (RTL)**, **Russian** and **English**
- Dark / light / system theme with four neon accent colors (Cyan, Amber, Emerald, Violet)

## Tech stack

| Layer | Choice |
|---|---|
| Language | Kotlin 2.2.10 (Java 11 target) |
| UI | Jetpack Compose, Material 3, edge-to-edge, RTL support |
| Architecture | MVVM, single activity, StateFlow-driven state |
| Bluetooth | `BluetoothHidDevice` (SDP + report descriptor for keyboard/mouse/consumer control), GATT server, RFCOMM/SPP fallback |
| WiFi | Raw socket probing and TCP bridge, semaphore-limited subnet scanner |
| Data / network | Room, Retrofit, OkHttp, Moshi |
| AI (optional) | Firebase AI (Gemini) through a `GEMINI_API_KEY` secret, App Check |
| Build | AGP 9.1.1, KSP, Secrets Gradle plugin, Google services plugin (warns when `google-services.json` is absent) |
| Requirements | minSdk 24, targetSdk / compileSdk 36 |

## Project layout

| Path | What it does |
|---|---|
| `app/src/main/java/com/example/MainActivity.kt` | Entry point, RTL + theme setup |
| `model/RemoteCommand.kt` | Every supported key with its HID usage code |
| `model/BluetoothDeviceItem.kt` | Device model, connection status, tabs, TV simulation state |
| `bluetooth/BluetoothRemoteManager.kt` | HID registration, GATT server, RFCOMM, verification flow, command dispatch |
| `wifi/WifiTvManager.kt` | Subnet scan, port probing, WiFi connection |
| `viewmodel/RemoteViewModel.kt` | Screen state and all command entry points |
| `ui/RemoteMainScreen.kt`, `ui/components/` | Tabs, D-pad, trackpad, device sheet, dialogs |
| `ui/theme/` | Neon "cyber" theme and accent palettes |
| `localization/` | Hebrew / Russian / English string tables |

## Build

Requirements: Android Studio (latest stable), JDK 11+, Android SDK 36.

1. Clone the repo and open it in Android Studio.
2. Create the debug signing key in the repo root (git-ignored, required by the debug build):
   ```
   keytool -genkeypair -v -keystore debug.keystore -alias androiddebugkey \
     -storepass android -keypass android -keyalg RSA -keysize 2048 -validity 10000
   ```
3. Optional: drop in `google-services.json` (the build only warns without it) and a `.env` with `GEMINI_API_KEY` for AI features (see `.env.example`).
4. Build and test. The Gradle wrapper scripts (`gradlew`/`gradlew.bat`) are not committed, so build from Android Studio (Gradle sync runs automatically) or with a local Gradle install:
   ```
   gradle assembleDebug
   gradle test
   ```
   To restore the wrapper, run `gradle wrapper` once and commit the generated scripts.

## Project status

Working prototype, not yet published. Known gaps are tracked as GitHub issues: the package is still the AI Studio template (`com.example` namespace, generated applicationId), the Room/Retrofit layers are declared but not yet used, and real-device interoperability testing across TV brands is the next milestone.



## Wi-Fi TV mode (v0.8)

Independent Kotlin implementation of the Android TV Remote Protocol v2: pairing on TCP 6467 (TLS, client certificate, 6-character code shown on the TV), remote keys on TCP 6466 (length-prefixed protobuf), TVs found via mDNS `_androidtvremote2._tcp`.
Protocol knowledge from the public descriptions and from the open-source projects tronikos/androidtvremote2 (Apache-2.0) and louis49/androidtv-remote (MIT). No code copied. Uses BouncyCastle (MIT-style license) to create the client certificate.
