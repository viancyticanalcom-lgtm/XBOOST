# XBOOST

**Android app manager focused on safe, user-controlled force-stop automation.**

XBOOST is based on the MIT-licensed Stop Apps project by gogibeta. The original project and its license are preserved in the source tree. XBOOST will adapt its functionality and interface for Android 12 devices, including Infinix XOS.

## What it aims to do
- Automate the system's own **Force stop** flow for apps selected by the user.
- Keep a strict safety exclusion list for critical Android and OEM components.
- Require the user to enable the Accessibility service manually in Android Settings.
- Start no permanent background cleaner; work only during a requested run.
- Keep the interface lightweight, private, and ad-free.

## Important Android limitation
A normal third-party app cannot silently force-stop other apps. XBOOST uses an Accessibility service to navigate the system App info screen and press the system's Force stop confirmation. The user must explicitly enable that service. This project is intended for sideloaded personal use and must not be represented as a Play Store-compliant accessibility tool.

## Compatibility target
- Android 8.0+ baseline inherited from upstream.
- Android 12 / API 31 device validation is required.
- Infinix XOS compatibility is not claimed until tested on a physical device.

## Attribution
Original project: https://github.com/gogibeta/stop-apps-public  
License: MIT. See [LICENSE](LICENSE).

## Build
The Android APK is built by GitHub Actions. A green CI build does not replace testing on the target Infinix device.
