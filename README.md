# NEXUS // SYSTEM CONSOLE

Futuristic Android utility dashboard built with Kotlin and Jetpack Compose.

## Modules
- CORE: device, battery, storage, and connection overview.
- RECON: local IPv4/gateway/DNS details, authorized private-LAN discovery (limited to the current /24, checking only common web/camera service ports), and hostname DNS lookup.
- TOOLS: flashlight, countdown timer, unit converter.
- TERMINAL: clearly labeled simulated command sandbox.
- EXTRAS: QR generation, file picker, throughput test, paired Bluetooth inventory.
- SYSTEMS: Wi-Fi diagnostics, live traffic rates, QR scanner, optional notification inbox.
- VAULT: encrypted local notes with device authentication.
- CONFIG: persistent HUD preferences and privacy controls.

## Network recon safety and limitations
LAN discovery is user-initiated and limited to the connected private IPv4 /24. It performs short TCP connection checks to ports 80, 443, 554, and 8080; it does not exploit devices, attempt credentials, or change network settings. Only use it on networks you own or are authorized to assess. Android/OEM firewall behavior may hide devices. Android may restrict access to some network details.

DNS lookup uses the device resolver. No data is uploaded to a NEXUS server. The terminal is simulated and does not execute shell commands or require root.

## Build
Open this folder in Android Studio with a compatible Android Gradle Plugin/Kotlin setup, sync Gradle, then Build > Build Bundle(s) / APK(s) > Build APK(s).

Minimum SDK: 26 (Android 8.0). Compile/target SDK: 35.


## v1.2 additions

- QR Forge: generate QR codes locally with ZXing.
- File Portal: open a user-selected document through Android Storage Access Framework.
- Link Throughput: optional 1 MB Cloudflare download test; may use mobile data.
- Bluetooth Inventory: inspect already-paired devices only; no nearby discovery or connection attempts.

Network reconnaissance remains limited to authorized private LAN connectivity checks. Android version and manufacturer restrictions may limit available device/network information. The app has not been compiled or tested on a physical device in this environment.

## v1.3 additions

- SYSTEMS: current Wi-Fi signal/link diagnostics, device-wide RX/TX rate monitor, Google Play services QR scanner, and optional notification inbox.
- VAULT: local encrypted notes using an Android Keystore AES-GCM key, with biometric/device-credential gating in the UI.
- HUD CUSTOMIZER: persistent animation/alert toggles and selectable accent profile.
- Boot sequence: short NEXUS startup overlay.
- Notification listener service: only receives notifications after the user explicitly enables NEXUS in Android's Notification Access settings; keeps up to 30 recent notification summaries locally. Disable access in Android settings at any time.

## Platform notes and privacy

Wi-Fi RSSI/frequency/link-speed readings depend on Android/OEM API behavior; SSID/BSSID and nearby scan data are intentionally not collected. Traffic rates are device-wide `TrafficStats` deltas, not per-app accounting. QR scanning launches Google's Code Scanner UI and requires compatible Google Play services. Notification access is optional and can expose sensitive notification text; it is off until the user explicitly grants it. The vault encrypts stored entries with Android Keystore AES-GCM and asks for device biometric or screen-lock authentication before showing them. It is a convenience secure-notes feature, not an independently audited password manager. App removal or clearing app data can make vault entries unrecoverable.

The project is source code, not a prebuilt APK. It has not been compiled or tested on a physical Android device in this environment. Open the project in Android Studio, allow Gradle sync and dependency downloads, then build an APK. Review the requested permissions and test on the target device before relying on it.
