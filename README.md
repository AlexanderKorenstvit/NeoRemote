# NeoRemote

> **Current version: v1.1 (2026-12-05), debug build, not yet tested on a device.**
> One app, one page. The phone is the remote for Android TV / Google TV over Wi-Fi and for any TV or PC over Bluetooth, and the app picks the method per device.

| Version | Date | Notes |
|---|---|---|
| v1.1 | 2026-12-05 | Bluetooth rebuilt on the flow that works in open-source apps: small HID-only manager (no BLE GATT / RFCOMM / auto un-pairing), pair from the TV/PC or from the phone (system settings or by MAC address), clear HID-profile check, answers host report requests, typed text over Bluetooth (awaiting device test) |
| v1.0 | 2026-12-04 | One unified app: one device list, one light single-page remote, automatic Wi-Fi or Bluetooth per device, phone stays discoverable for Bluetooth pairing, no Bluetooth scan, Hebrew / Russian / English (awaiting device test) |
| v0.8 | 2026-12-04 | New default screen: Wi-Fi Android TV Remote v2 (discovery, 6-char pairing code, simple remote). Bluetooth mode kept as secondary (awaiting device test) |
| v0.7 | 2026-12-04 | Connection self-repair: merge duplicate devices by name, Reset Bluetooth connection (Settings > Diagnostics), clearer recovery messages (awaiting device test) |
| v0.6 | 2026-12-04 | Connect: auto-forget stale pairing and re-pair, honest failure instead of fake connected, LE-address hint (awaiting device test) |
| v0.5 | 2026-12-04 | Pairing: stop scan before pairing, show the system's failure reason, Hebrew guidance (awaiting device test) |
| v0.4 | 2026-12-04 | Pairing no longer spins forever: detects refused/unanswered pairing and tells what to do on the TV (awaiting device test) |
| v0.3 | 2026-12-04 | Connect fix: waits for HID app registration, retries, no false failure after v0.2 (awaiting device test) |
| v0.2 | 2026-12-04 | Mouse and Bluetooth scan fixes, UI overlap fixes (awaiting device test) |
| v0.1 | 2026-11-30 | First debug build |

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![minSdk](https://img.shields.io/badge/minSdk-24-green)

## How it works

- **One device row.** TVs found on your Wi-Fi (mDNS) and Bluetooth hosts that paired with the phone appear as chips in a single row. A TV known by both methods is one chip. Tap a chip to connect. Long press removes it.
- **Wi-Fi (Android TV Remote Protocol v2).** First time: type the 6-character code shown on the TV. After that it reconnects by itself. Also supports typing text, app shortcuts (YouTube, Netflix, Prime, Disney+) and key hold-to-repeat.
- **Bluetooth (HID).** The phone is a Bluetooth keyboard, mouse and media remote (Bluetooth Classic HID Device profile). Three ways to link, all from the Bluetooth button: (1) the phone is visible and the TV/PC pairs to it, (2) pair from the phone in the system Bluetooth settings (best for TVs, as in BtRemote) and tap the host in the row, (3) enter the TV's Bluetooth address. The app never removes a pairing by itself. If the phone offers no HID profile (some makers, or the Developer options switch "Disable Bluetooth HID Device Profile") the app says so.
- **If Wi-Fi fails and the same device is also paired over Bluetooth, the app tries Bluetooth.**
- **One screen:** D-pad, back / home / menu, volume and channel, mute, power. Keyboard, numbers, media and (Bluetooth only) touchpad open from quick tiles.
- **Languages:** Hebrew (RTL), Russian, English.

Many phone makers disable the Bluetooth HID device profile. If pairing from the TV never finds the phone or fails, Wi-Fi is the reliable path for Android TV.

## Status of testing

Built and checked by the compiler only. Not yet tested on a real phone, TV or PC. Test status per version is in the table above ("awaiting device test") and gets updated after real-device feedback.

## Open source credits (learned from, no code copied)

| Project | License | Used for |
|---|---|---|
| tronikos/androidtvremote2 | Apache-2.0 | Android TV Remote v2 protocol reference |
| louis49/androidtv-remote | MIT | Protocol reference |
| raghavk92/Kontroller | Apache-2.0 | Host-initiated Bluetooth HID pairing flow |
| Atharok/BtRemote (GitLab) | GPL-3.0 | Learned the working flow (pair first, then HID connect, MAC entry). Nothing copied |
| levhakobyan/OpenTV-Remote | MIT | Layout inspiration |
| BouncyCastle (dependency) | MIT-style | Client certificate for pairing |

`jqssun/android-bt-remote` is GPL-3.0 and was only read for ideas, nothing copied.

## Project layout

| Path | What it does |
|---|---|
| `MainActivity.kt` | Entry point, permissions, "make visible" request, RTL |
| `app/NeoApp.kt` | The single light page and its sheets |
| `app/NeoViewModel.kt` | Merges Wi-Fi and Bluetooth devices, picks the method, settings |
| `atv/AtvClient.kt` | Android TV Remote v2 client (discovery, pairing, keys) |
| `bluetooth/BluetoothRemoteManager.kt` | Bluetooth HID device, RFCOMM and GATT, command dispatch |
| `model/` | Remote commands and device models |
| `localization/AppLanguage.kt` | Supported languages |

## Build

The APK is built by GitHub Actions (`.github/workflows/build-apk.yml`) and attached to the `debug-latest` release as `NeoRemote-v<version>-<date>-debug.apk`. Locally: JDK 17, Android SDK 36, Gradle 9.3.1, then `gradle assembleDebug` (needs a `debug.keystore`, the workflow shows how to create one).

## License

Debug builds for personal testing. Not for Google Play.
