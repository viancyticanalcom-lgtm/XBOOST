# XBOOST

**Android app manager focused on safe, user-controlled force-stop automation.**

XBOOST is based on the MIT-licensed Stop Apps project by gogibeta. The original project and its license are preserved in the source tree. XBOOST will adapt its functionality and interface for Android 12 devices, including Infinix XOS.

## Implemented app functions
- Automate Android's own **Force stop** flow for apps selected by the user.
- Persist the selection so the home-screen widget can run the same cleanup directly, without opening the main activity.
- Provide an optional floating quick-clean bar. It is started only when the user enables it and uses a low-priority foreground notification while visible.
- Exclude the app currently in the foreground from widget and floating-bar cleanup when Usage Access is available. This protects the active game from being selected.
- Show an animated RAM gauge and the battery temperature reported by Android. Battery temperature is not CPU temperature.
- Use a dark, premium interface with reactive lime accents and a custom XBOOST launcher icon.
- Require the user to enable Accessibility and, for the floating bar, Android's Display over other apps permission manually.
- No ads, accounts, analytics, or runtime network requirement.

## Important Android limitations
A normal third-party app cannot silently force-stop other apps. XBOOST uses an Accessibility service to navigate the system App info screen and press the system's Force stop confirmation. The user must explicitly enable that service.

The widget and floating bar do not open the XBOOST main screen. They start the same cleanup engine directly. Android still requires the system App info screens during the operation, so the foreground game is excluded from the target list but may briefly pause while Android displays those screens. XBOOST returns to the previous app afterward. No third-party app can guarantee uninterrupted gameplay while force-stopping other apps without privileged system access.

The widget cleans the last selection saved in XBOOST. After a successful direct cleanup, that selection is cleared to prevent accidental repeat runs. This project is intended for sideloaded personal use and must not be represented as a Play Store-compliant accessibility tool.

## How to use the quick controls
1. Open XBOOST and select the apps you want to clean. The selection is saved for the widget and floating bar.
2. Add **XBOOST Reactor** from Android's home-screen widget picker. Tap **LIMPIAR SELECCIÓN** to run the cleanup directly.
3. In XBOOST, tap the floating-control button in the top bar. If needed, XBOOST opens Android's **Display over other apps** permission page; when you return, the floating control starts automatically.
4. The floating control begins as a small translucent draggable X bubble. Tap it once to run the saved cleanup directly; long-press it to expand the panel. Drag it to a comfortable screen position. The expanded panel has a clean button and an × button to close the control.
5. The active foreground app is excluded when Usage Access is granted. A successful direct cleanup clears the saved selection, so select a new batch before the next run.

The RAM and battery-temperature gauges update while XBOOST is open. The temperature reading is the battery sensor exposed by Android; devices may not expose a reading.

## Compatibility target
- Android 8.0+ baseline inherited from upstream.
- Android 12 / API 31 device validation is required.
- Infinix XOS compatibility is not claimed until tested on a physical device.

## Attribution
Original project: https://github.com/gogibeta/stop-apps-public  
License: MIT. See [LICENSE](LICENSE).

## Build
The Android APK is built by GitHub Actions. A green CI build does not replace testing on the target Infinix device.
