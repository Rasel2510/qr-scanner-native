# QR (native)

A fast, minimal QR code scanner and generator for Android, written in Kotlin with Jetpack Compose.
The native version of [QRCraft](https://github.com/Rasel2510/flutter-qr-scanner): the same features in a ~2 MB APK.

## Features

- **Scan** with the camera (torch, light-on-dark codes) or from a picture in the gallery.
- **Act on the result**: open the link, send the email, call the number, or search the text; copy and share.
- **Wi-Fi codes**: see the network and password, and connect in one tap (Android shows its own confirmation from Android 11).
- **Create** URL, Text, Email, Phone and Wi-Fi codes; choose colours, size and error correction; save to Pictures/QR or share.
- **History** of everything scanned and created, filtered All / Created / Scanned.

## Build

```
./gradlew :app:assembleRelease
```

APKs for arm64-v8a, armeabi-v7a and a universal one land in `app/build/outputs/apk/release/`.
