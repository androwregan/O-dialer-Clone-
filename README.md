# O-Dialer Clone for Xiaomi / Redmi (MIUI & HyperOS)

A lightweight, native Android (Kotlin) dialer designed as an ODialer-style replacement for stock Xiaomi / Redmi phones running MIUI or HyperOS.

## Features
- **Default Dialer Replacement**: Registers with Android's Telecom `InCallService` framework.
- **Individual Call Log Deletion**: Lists every call entry individually (never forcing grouped deletions) so you can delete a single call record by its unique ID.
- **T9 Dialpad & Contact Search**: Clean ODialer-style numeric keypad with live contact filtering.
- **Custom In-Call Screen**: Works over the lock screen with Answer, Decline, Mute, Speaker, Hold, DTMF Keypad, and local Call Recording (`.m4a` saved to `Android/data/com.custom.odialer/files/Music/ODialerRecordings/`).
- **Built-in MIUI / HyperOS Setup Helper**: Direct shortcut to App Info for enabling Autostart, Lock Screen display, and Background Pop-ups.

## How to Build & Download the APK (No PC Setup Needed)
1. Create a free repository on [GitHub](https://github.com/new) (e.g., `odialer-clone`).
2. Extract this ZIP file on your computer or phone.
3. Upload all extracted files (including the `.github` folder) to your GitHub repository.
   - *Tip:* If uploading via the GitHub web interface, make sure hidden files/folders like `.github/workflows/build-apk.yml` are included. You can also create `.github/workflows/build-apk.yml` directly in GitHub using **Add file -> Create new file**.
4. Open the **Actions** tab in your GitHub repository.
5. Wait ~2–3 minutes for **Build ODialer Clone APK** to finish with a green checkmark.
6. Click the completed workflow run and download **ODialerClone-APK** under **Artifacts**.
7. Unzip the downloaded artifact on your Xiaomi/Redmi phone and install `app-debug.apk`.

## Required MIUI / HyperOS Permissions After Install
1. Open **O-Dialer Clone** and accept the prompt to set it as your **Default Phone App**.
2. Tap the **gear icon** in the top-right corner to open App Info, then enable:
   - **Autostart**: ON
   - **Other Permissions -> Show on Lock screen**: Allow
   - **Other Permissions -> Display pop-up windows while running in the background**: Allow
   - **Battery Saver**: No restrictions
