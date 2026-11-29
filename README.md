# Naruto Share — Android project

A local-network file-sharing app with a Naruto-inspired orange/black UI.

## What is implemented
- Android device can start a local HTTP sharing server.
- QR code and IP:port link for joining from another phone or a PC browser.
- Web upload page supports multiple files.
- Shared files are listed and can be downloaded from the host.
- Either Android phone can host a session; swap host/client roles for reverse-direction sharing.
- Files are stored in the app's private external files directory under `NarutoShare`.

## Build the APK
1. Install Android Studio (Giraffe or newer) and Android SDK Platform 35.
2. Open this folder in Android Studio.
3. Allow Gradle sync and dependency downloads.
4. Select **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
5. Find the APK at `app/build/outputs/apk/debug/app-debug.apk`.

## How to use
1. Install the APK on both Android phones.
2. Connect both phones (or the PC and phone) to the same Wi-Fi / hotspot.
3. On the host phone tap **START SHARING**.
4. Scan its QR code with the other device or open `http://IP:8765`.
5. Upload files from the page and download files listed there.
6. For reverse transfer, start sharing on the other phone and join its link.

## Limitations and safety
- This is a local Wi-Fi/hotspot sharing design, not internet relay. Both devices must be on the same reachable network; some phone hotspot configurations isolate clients.
- Keep the app open during transfers. This first project does not yet run a foreground service.
- The host stores files in app-specific storage. Uninstalling the app may remove them.
- No authentication/encryption is included. Use only a trusted private network and stop sharing after use.
- QR code is generated locally. No Naruto copyrighted music or artwork is bundled.
- The project is source code; it must be built in Android Studio to produce an APK.
