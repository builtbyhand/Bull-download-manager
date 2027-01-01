<p align="center">
  <a href="https://github.com/builtbyhand/Bull-download-manager">
    <img src="./docs/assets/bull-dm-logo.png" alt="Bull DM Logo" width="120" height="120">
  </a>
</p>

<div align="center">

# Bull DM

### Modern Android download manager for HTTP/HTTPS files, FTP/FTPS, BitTorrent & magnet links, and VOD HLS/DASH streams. Multi-segment acceleration, scheduled downloads, web page link extraction, and privacy-first local storage powered by Kotlin, Jetpack Compose, and Material 3.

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

Bull DM is an independent, native Android download manager built with **Kotlin**, **Jetpack Compose**, **Material 3**, **OkHttp 5**, **jsoup**, **Apache Commons Net**, **Room**, and **libtorrent4j**. Designed for speed, reliability, and calm visual clarity, it handles multi-connection HTTP/HTTPS downloads, FTP/FTPS transfers, BitTorrent/magnet links, and VOD HLS (`.m3u8`) & MPEG-DASH (`.mpd`) streams in one unified queue.

All download state, segment checkpoints, learned per-host limits, torrent resume data, and preferences remain strictly on-device, with durable recovery across pauses, network switches, app kills, and device reboots.

**Key Capabilities:**

- **Multi-Segment HTTP/HTTPS Engine** — Up to 32 parallel connections per file with dynamic midpoint splitting, `If-Range` / `200`-restart safety, `Retry-After` backoff, adaptive per-host connection limits, and positional `FileChannel` writes
- **FTP & FTPS Transfers** — Passive binary transfers with explicit/implicit TLS (`AUTH TLS`, `PBSZ 0`, `PROT P`), system trust store validation, `REST` resume, and optional credentials
- **BitTorrent & Magnet Downloads** — Powered by `libtorrent4j` with DHT, LSD, UPnP, NAT-PMP, per-file selection, 60-second & on-pause resume snapshots, upload rate limiting, and zero post-completion seeding
- **HLS (`.m3u8`) & DASH (`.mpd`) Video Streams** — Quality/audio pickers, parallel segment downloading with `.part` atomic resume, `AES-128` decryption (HLS), and platform `MediaExtractor` + `MediaMuxer` MP4 muxing
- **Batch Links & Web Page Link Finder** — Paste or import `.txt` lists, or scan any `http`/`https` web page to filter and select downloadable files by type or category
- **Quick Add & Download Controls** — Simple single, batch, and web-page add sheet; swipe to pause, resume, retry, or delete; multi-select actions; and Undo after resetting settings
- **Personalized, Accessible UI** — Full, reduced, or off animations; configurable haptics; clipboard link detection; first-run welcome flow; and quick settings for network, speed, concurrency, and queue controls
- **Queue, Schedules & Network Controls** — Configurable simultaneous downloads (1–5), daily download schedule window, global & window speed caps, Wi-Fi-only mode (`WAITING_WIFI` / `WAITING_NETWORK`), and foreground service notifications
- **Flexible Storage & Link Intake** — Save to public `Download/Bull DM/` or any SAF folder with "Show in folder", plus Android Share, "Open with", and copied-link detection for `http://`, `https://`, `ftp://`, `ftps://`, `magnet:`, `.torrent`, `.m3u8`, and `.mpd`
- **Checksum Verification, Themes & 13 Languages** — Streaming `MD5` / `SHA-1` / `SHA-256` verification, live segment map, 6 accent colours + Material You dynamic colour, full RTL support, and 13 languages

<div align="center">
  <pre>
┌───────────────────────────────┬─────────────────────────────────────────────────┐
│  ⚡ Multi-Engine Core         │  🎨 Material 3 Adaptive UI                      │
│   • HTTP (1–32) & FTP/FTPS    │    [Compose + WindowSizeClass + 6 Accents]      │
│   • BitTorrent & Magnet       │       ├── Single-Pane (Compact / Medium)        │
│   • HLS (.m3u8) & DASH (.mpd) │       └── List-Detail Two-Pane (Expanded)       │
├───────────────────────────────┼─────────────────────────────────────────────────┤
│  🔒 Privacy & Durability      │  📁 Storage & Intake                            │
│   • Zero telemetry or ads     │    • MediaStore / Legacy / SAF + Show in folder │
│   • Room + DataStore state    │    • Batch, Web Page Finder, Share, Clipboard   │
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
    participant Eng as HTTP / FTP / Torrent / HLS / DASH Engines
    participant Store as StorageManager & DestinationWriter

    User->>UI: Paste URL, open .torrent, or share link
    UI->>Ctrl: Enqueue download (HTTP / FTP / TORRENT / HLS / DASH)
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

- **Large File Transfers** — Accelerate ISO images, archives, and APKs across up to 32 parallel connections with automatic resume and learned host limits
- **Scheduled Overnight Downloads** — Queue downloads to start and stop automatically inside a daily time window with optional Wi-Fi-only and speed overrides
- **Web Page & Batch Link Grabbing** — Scan a web page or import a link list to queue multiple files, torrents, or streams in one tap
- **Torrent & Magnet Downloads** — Pick only the files you want from a `.torrent` or `magnet:` link without seeding after completion
- **Offline HLS & DASH Video Saving** — Download VOD `.m3u8` and `.mpd` streams in your chosen video/audio quality and mux cleanly to `.mp4`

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

- **Downloads Home** — Live search with recent searches, status tabs, category and sort filters, active-download summary, swipe actions, multi-select actions, undo for deletion, scroll-collapsing FAB, and per-item action menus.
- **Add Download Sheet** — Automatic URL probing, clipboard link card, file name and category detection, duplicate warning, HLS/DASH quality picker, `.torrent` file picker, batch and web-page link modes, custom headers, checksum input, and per-download `"Save to"` folder override.
- **Details Screen** — Live speed history, segment map, torrent peers/seeds and per-file progress, checksum verification result, shared-element transitions, and state-specific actions.
- **Settings, Schedule, Tips & About** — Simultaneous downloads, connections per download, speed limits, Wi-Fi only, recurring schedule windows, save location (SAF), copied-link detection, torrent upload limit and IP warning toggle, theme and dynamic color, animation and haptic settings, first-run welcome, usage tips, and open-source licenses.

---

## 🛠️ Tech Stack & Architecture

```text
Compose UI ➔ ViewModel (StateFlow + Channel) ➔ DownloadController & Repository
                                                        │
                                          DownloadService & DownloadScheduler
                                                        │
                              ┌──────────┬──────────┼──────────┬──────────┐
                              ▼          ▼          ▼          ▼          ▼
                           HTTP(S)    FTP(S)    BitTorrent     HLS       DASH
                           (OkHttp) (Commons Net) (libtorrent4j)   (MediaMuxer)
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
│   ├── ftp/                   # FTP/FTPS connection, probing, and transfers
│   ├── torrent/               # TorrentSessionHolder, TorrentEngine
│   ├── hls/                   # M3u8Parser, HlsDownloader, TsToMp4Remuxer
│   └── dash/                  # MpdParser and DashDownloader
├── intake/                    # IncomingLinkParser, ClipboardLinkDetector
├── service/                   # DownloadService, NotificationHelper, BootReceiver
└── ui/
    ├── components/            # Shared Compose components
    ├── navigation/             # Routes and NavHost
    ├── screens/                # Downloads, Add, Details, Schedule, Settings, Tips, Welcome, About
    └── theme/                  # Colors, typography, motion, and haptics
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
