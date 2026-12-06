<p align="center">
  <a href="https://github.com/builtbyhand/Bull-download-manager">
    <img src="./docs/assets/bull-dm-logo.png" alt="Bull DM Logo" width="120" height="120">
  </a>
</p>

<div align="center">

# Bull DM

### Modern Android download manager for HTTP/HTTPS files, BitTorrent & magnet links, and VOD HLS streams. Multi-segment acceleration, queue control, and privacy-first local storage powered by Kotlin, Jetpack Compose, and Material 3.

<br/>

<a href="#-quick-start"><img src="https://img.shields.io/badge/Docs-Quickstart-9C4A1A?style=for-the-badge&logo=gitbook&logoColor=white" alt="Docs"></a>
<a href="https://github.com/builtbyhand/Bull-download-manager/releases"><img src="https://img.shields.io/badge/Download-Releases-f0f0f0?style=for-the-badge&logoColor=000000" alt="Releases"></a>
<a href="https://github.com/builtbyhand/Bull-download-manager/discussions"><img src="https://img.shields.io/badge/Community-Discussions-9C4A1A?style=for-the-badge&logo=github&logoColor=white" alt="Discussions"></a>

<a href="#-quick-start"><img src="https://img.shields.io/badge/Android-8.0%2B_(API_26%2B)-341000?style=for-the-badge&logo=android&logoColor=white" alt="Android 8.0+"></a>
<a href="#-tech-stack--architecture"><img src="https://img.shields.io/badge/Kotlin-2.4.20-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin"></a>
<a href="#-tech-stack--architecture"><img src="https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose"></a>

<a href="https://github.com/builtbyhand/Bull-download-manager/stargazers"><img src="https://img.shields.io/github/stars/builtbyhand/Bull-download-manager?style=flat-square" alt="GitHub Stars"></a>
<a href="https://square.github.io/okhttp/"><img src="https://img.shields.io/badge/OkHttp-5.5.1-000000?style=flat-square" alt="OkHttp"></a>
<a href="https://github.com/aldenml/libtorrent4j"><img src="https://img.shields.io/badge/libtorrent4j-2.1.0--37-9C4A1A?style=flat-square" alt="libtorrent4j"></a>
<a href="https://developer.android.com/jetpack/androidx/releases/room"><img src="https://img.shields.io/badge/Room-2.8.5-3DDC84?style=flat-square" alt="Room"></a>

</div>

> [!TIP]
> **100% Local & Private!** Bull DM runs entirely on your device with zero analytics, zero ads, zero accounts, and zero background network calls you didn't start. [Get started in under a minute](#-quick-start).

---

## Bull DM Overview

Bull DM is an independent, native Android download manager built with **Kotlin**, **Jetpack Compose**, **Material 3**, **OkHttp 5**, **Room**, and **libtorrent4j**. Designed for speed, reliability, and calm visual clarity, it handles multi-connection HTTP/HTTPS downloads, BitTorrent/magnet links, and VOD HLS (`.m3u8`) streams in one unified queue.

All download state, segment checkpoints, torrent resume data, and preferences remain strictly on-device, with durable recovery across pauses, network switches, app kills, and device reboots.

**Key Capabilities:**

- **Multi-Segment HTTP/HTTPS Engine** — Up to 16 parallel connections per file with dynamic midpoint splitting, `If-Range` / `200`-restart safety, `Retry-After` backoff, and positional `FileChannel` writes
- **BitTorrent & Magnet Downloads** — Powered by `libtorrent4j` with DHT, LSD, UPnP, NAT-PMP, per-file selection, 60-second & on-pause resume snapshots, upload rate limiting, and zero post-completion seeding
- **HLS (`.m3u8`) Video Streams** — Quality variant picker, parallel segment downloading with `.part` → `.ts`/`.m4s` atomic resume, `AES-128` decryption, and platform `MediaExtractor` + `MediaMuxer` MP4 remuxing (with `.ts` fallback)
- **Queue, Speed & Network Controls** — Configurable simultaneous downloads (1–5), global download speed cap, Wi-Fi-only mode (`WAITING_WIFI` / `WAITING_NETWORK`), and foreground service notifications with pause/resume/cancel/retry actions
- **Flexible Storage & Link Intake** — Save to public `Download/Bull DM/` (MediaStore on Android 10+, FileProvider on Android 8–9) or any user-picked SAF folder, plus Android Share, "Open with", copied-link snackbar detection, `.torrent` files, and `magnet:` URIs
- **Checksum Verification & Adaptive UI** — Streaming `MD5` / `SHA-1` / `SHA-256` verification, live segment map, rolling-digit tabular counters, Material You dynamic color, and responsive layouts across phones, foldables, tablets, and Chromebooks

<div align="center">
  <pre>
┌───────────────────────────────┬─────────────────────────────────────────────────┐
│  ⚡ Multi-Engine Core         │  🎨 Material 3 Adaptive UI                      │
│   • HTTP (1–16 segments)      │    [Compose + WindowSizeClass]                  │
│   • BitTorrent & Magnet       │       ├── Single-Pane (Compact / Medium)        │
│   • HLS (.m3u8 → .mp4)        │       └── List-Detail Two-Pane (Expanded)       │
├───────────────────────────────┼─────────────────────────────────────────────────┤
│  🔒 Privacy & Durability      │  📁 Storage & Intake                            │
│   • Zero telemetry or ads     │    • MediaStore / Legacy / SAF Tree             │
│   • Room + DataStore state    │    • Share, Open With, Clipboard, .torrent      │
└───────────────────────────────┴─────────────────────────────────────────────────┘
  </pre>
</div>

---

## Download Lifecycle & Processing Flow

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant UI as Compose UI (Add / Downloads)
    participant Ctrl as DownloadController
    participant Sched as DownloadScheduler & Service
    participant Eng as HTTP / Torrent / HLS Engine
    participant Store as StorageManager & DestinationWriter

    User->>UI: Paste URL, open .torrent, or share link
    UI->>Ctrl: Enqueue download (HTTP / TORRENT / HLS)
    Ctrl->>Sched: Persist task in Room & start DownloadService
    Sched->>Eng: Dispatch when queue slot & network rules match
    loop Every 500 ms
        Eng-->>Sched: Update speed, ETA, segment / file progress
        Sched-->>UI: Emit LiveProgress StateFlow
    end
    Eng->>Store: Write / copy output to Download/Bull DM or SAF folder
    Store-->>Ctrl: Mark COMPLETED & post completion notification
```

---

## Use Cases

- **Large File Transfers** — Accelerate ISO images, archives, and APKs across up to 16 parallel connections with automatic resume
- **Torrent & Magnet Downloads** — Pick only the files you want from a `.torrent` or `magnet:` link without seeding after completion
- **Offline HLS Video Saving** — Download VOD `.m3u8` streams in your chosen resolution and remux cleanly to `.mp4`
- **Metered-Friendly Queues** — Pause automatically when leaving Wi-Fi and resume automatically when Wi-Fi returns

---

## 🚀 Quick Start

**Prerequisites:**
- **JDK:** 17
- **Android SDK:** Compile SDK 37, Target SDK 36, Min SDK 26 (Android 8.0+)
- **Gradle:** Included via `./gradlew` wrapper

### Clone & Build Debug APK

```bash
# 1. Clone the repository
git clone https://github.com/builtbyhand/Bull-download-manager.git
cd Bull-download-manager

# 2. Build the debug APK
./gradlew assembleDebug
```

The debug APK will be generated under `app/build/outputs/apk/debug/`.

---

## 📄 Core Workspaces & Capabilities

- **Downloads Home** — Live search, status tabs with counts (`All`, `Active`, `Completed`, `Failed`), category filter chips, persistent sort order, scroll-collapsing FAB, and per-item action menus.
- **Add Download Sheet** — Automatic URL probing (600 ms debounce), file name & category detection, duplicate warning, HLS quality picker, `.torrent` file picker with Select All/None, custom headers (`Referer`, `Cookie`, `User-Agent`), checksum input, and per-download `"Save to"` folder override.
- **Details Screen** — Animated AGSL shader header (Android 13+), live segment map `Canvas`, torrent peers/seeds & per-file progress, HLS segment count, checksum verification result, and quick Open/Share/Copy actions.
- **Settings & About** — Simultaneous downloads, connections per download, speed limit, Wi-Fi only, resume on app open, save location (SAF), copied-link detection, torrent upload limit & IP warning toggle, notification & battery optimization shortcuts, theme & dynamic color, and open-source licenses.

---

## 🛠️ Tech Stack & Architecture

```text
Compose UI ➔ ViewModel (StateFlow + Channel) ➔ DownloadController & Repository
                                                        │
                                          DownloadService & DownloadScheduler
                                                        │
                              ┌─────────────────────────┼─────────────────────────┐
                              ▼                         ▼                         ▼
                       HttpDownloader             TorrentEngine             HlsDownloader
                    (OkHttp 5 + Segments)       (libtorrent4j 2.1)       (M3u8 + MediaMuxer)
```

| Layer | Technologies | Purpose |
|---|---|---|
| **UI & Navigation** | Jetpack Compose, Material 3, Adaptive (`ListDetailPaneScaffold`), Navigation Compose | Responsive single/two-pane layouts and shared-element transitions |
| **DI & Async** | Dagger Hilt, Kotlin Coroutines & Flow | Scoped dispatchers (`@IoDispatcher`, `@DefaultDispatcher`) and lifecycle-aware state |
| **Persistence** | Room (`2.8.5`), DataStore Preferences (`1.3.0`) | Durable downloads, segments, torrent resume blobs, and user settings |
| **Networking** | OkHttp (`5.5.1`), `ConnectivityManager` | Connection pooling, range probes, custom headers, and Wi-Fi-only enforcement |
| **BitTorrent** | `libtorrent4j` (`2.1.0-37`) | Magnet metadata, `.torrent` parsing, DHT/LSD/UPnP/NAT-PMP, rate limits |
| **HLS & Media** | `MediaExtractor`, `MediaMuxer`, `javax.crypto` | Native Android `.ts` → `.mp4` remuxing and AES-128 decryption |

---

## 📁 Project Structure

```text
app/src/main/java/com/mizan/bulldm/
├── BullApp.kt                 # @HiltAndroidApp entry point
├── MainActivity.kt            # Single activity, edge-to-edge, intent & clipboard intake
├── core/
│   ├── database/              # Room database, entities, DAOs, Migrations (v1 → v3)
│   ├── datastore/             # SettingsRepository (DataStore Preferences)
│   ├── model/                 # Domain models (DownloadTask, Segment, LiveProgress, AppSettings)
│   ├── network/               # HttpClientFactory, UrlProbe, ConnectivityObserver
│   ├── storage/               # StorageManager (MediaStore, Legacy, SAF), DestinationWriter
│   └── util/                  # Formatters, Hashing (MD5, SHA-1, SHA-256)
├── data/                      # DownloadRepository, DownloadController
├── di/                        # Hilt modules (Database, Network, Dispatchers)
├── engine/
│   ├── DownloadScheduler.kt   # Queue manager, SpeedLimiter, SpeedMeter
│   ├── http/                  # HttpDownloader, SegmentPlanner, SegmentWorker
│   ├── torrent/               # TorrentSessionHolder, TorrentEngine
│   └── hls/                   # M3u8Parser, HlsDownloader, TsToMp4Remuxer
├── intake/                    # IncomingLinkParser, ClipboardLinkDetector
├── service/                   # DownloadService, NotificationHelper, BootReceiver
└── ui/                        # Theme, Motion, Navigation, Screens (Downloads, Add, Details, Settings, About)
```

---

## 📦 Packaging & Release Signing

Create a git-ignored `keystore.properties` file in the project root:

```properties
storeFile=/path/to/release.keystore
storePassword=your_store_password
keyAlias=your_key_alias
keyPassword=your_key_password
```

Then build the release APK:

```bash
./gradlew assembleRelease
```

If `keystore.properties` is absent, `./gradlew assembleRelease` produces an unsigned release APK.

---

## Verification

Run the full debug/release build and Android Lint check:

```bash
./gradlew clean assembleDebug assembleRelease lintDebug
```

---

## 🛡️ Reliability & Data Integrity

- **Zero Backup Exposure:** `android:allowBackup="false"` with explicit `backup_rules.xml` and `data_extraction_rules.xml` exclusions keeps download metadata private to the device.
- **Cancellable Network & Storage Safety:** OkHttp calls cancel immediately on pause/cancel via `awaitCancellation()`, torrent resume snapshots save inside `NonCancellable`, and free storage is checked before transfers begin.
- **No Post-Completion Seeding:** Completed torrents are immediately removed from the libtorrent session after copying selected files to the destination folder.

---

## Contributing

Contributions are welcome:

1. Fork the repository
2. Create your feature branch (`git checkout -b feature/your-feature`)
3. Commit your changes (`git commit -m 'Add your feature'`)
4. Push to the branch (`git push origin feature/your-feature`)
5. Open a Pull Request

---

## Support the Project

**Enjoying Bull DM?** Give us a ⭐ on [GitHub](https://github.com/builtbyhand/Bull-download-manager)!

---

## Acknowledgements

- [AndroidX & Jetpack Compose](https://developer.android.com/jetpack/compose) — Apache-2.0
- [Dagger Hilt](https://dagger.dev/hilt/) — Apache-2.0
- [Kotlin Coroutines & Serialization](https://kotlinlang.org/) — Apache-2.0
- [OkHttp](https://square.github.io/okhttp/) — Apache-2.0
- [jsoup](https://jsoup.org/) — MIT
- [Apache Commons Net](https://commons.apache.org/proper/commons-net/) — Apache-2.0
- [libtorrent4j](https://github.com/aldenml/libtorrent4j) — MIT
- [Plus Jakarta Sans](https://github.com/tokotype/PlusJakartaSans) & [IBM Plex Sans](https://github.com/IBM/plex) — SIL OFL 1.1
