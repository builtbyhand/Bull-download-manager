# Bull DM

Bull DM is an Android download manager for HTTP/HTTPS files, BitTorrent and magnet links, and VOD HLS (`.m3u8`) streams.

## Features

- HTTP and HTTPS downloads, single connection and multi-segment (up to 16 connections per file).
- Pause, resume, cancel, retry, delete (with or without the file), and re-download.
- Resume after app kill, phone reboot, and network loss.
- Download queue with a user-set maximum of simultaneous downloads (1–5).
- Global speed limit and Wi-Fi-only mode.
- Foreground service with progress notifications and notification actions.
- Saving to public `Download/Bull DM/` or a user-picked folder (SAF).
- Adding downloads by pasting a URL, Android share sheet, "Open with" from browsers, copied link detection, `.torrent` files, and `magnet:` links.
- Custom request headers (`Referer`, `Cookie`, `User-Agent`) per download.
- File categories (`Video`, `Audio`, `Image`, `Document`, `Archive`, `APK`, `Torrent`, `Other`) with filters and search.
- BitTorrent and magnet downloads with per-file selection and no post-completion seeding.
- HLS (`.m3u8`) video downloads, including AES-128 encrypted streams, saved as `.mp4`.
- Checksum verification (`MD5`, `SHA-1`, `SHA-256`).
- Settings screen, light/dark/system theme, and Material You dynamic color.
- Adaptive layout for phones, foldables, tablets, and Chromebooks in portrait and landscape.

## Supported Android Versions

- Android 8.0 (API 26) and higher.

## Build Instructions

```bash
./gradlew assembleDebug
```

To build the release APK:

```bash
./gradlew assembleRelease
```

## Release Signing

Create a git-ignored `keystore.properties` file in the project root:

```properties
storeFile=/path/to/release.keystore
storePassword=your_store_password
keyAlias=your_key_alias
keyPassword=your_key_password
```

If `keystore.properties` is not present, `./gradlew assembleRelease` produces an unsigned release APK.

## Libraries and Licenses

- AndroidX Activity Compose — Apache-2.0
- AndroidX Compose (UI, Material 3, Adaptive, Animation) — Apache-2.0
- AndroidX Core KTX & SplashScreen — Apache-2.0
- AndroidX DataStore — Apache-2.0
- AndroidX Graphics Shapes — Apache-2.0
- AndroidX Hilt Lifecycle ViewModel Compose — Apache-2.0
- AndroidX Lifecycle — Apache-2.0
- AndroidX Navigation Compose — Apache-2.0
- AndroidX Room — Apache-2.0
- Dagger Hilt — Apache-2.0
- Kotlin Coroutines — Apache-2.0
- Kotlinx Serialization — Apache-2.0
- libtorrent4j — MIT
- OkHttp — Apache-2.0
- Plus Jakarta Sans & IBM Plex Sans — SIL OFL 1.1
