# Bull DM Build Progress

## Phase 0 — Project skeleton and design system

### Summary
Created the single-module `:app` Gradle project using AGP 9.5.3 with built-in Kotlin (2.4.20), KSP, Hilt, Compose BOM 2026.06.01, Material 3 Adaptive, and Navigation Compose. Built the centralized design and motion system (`Color.kt`, `Type.kt` with Plus Jakarta Sans and IBM Plex Sans, `Shape.kt`, `Dimens.kt`, `Motion.kt` with `LocalReduceMotion`), `Formatters.kt`, splash exit animation, edge-to-edge `MainActivity`, and type-safe navigation with shared-axis transitions. Implemented `DownloadsScreen` (empty state with animated abstract Canvas artwork, `ListDetailPaneScaffold` on Expanded width, Compact-height small top bar), `SettingsScreen` ("About Bull DM" row), and `AboutScreen` (version and library licenses).

### Skills applied
- `.agents/skills/antislop/SKILL.md`: Applied the Design Read (ENERGY 2 / RHYTHM 2 / MOTION 2), contrast/purpose discipline, and zero unstyled defaults.
- `.agents/skills/antislop-code/SKILL.md`: Kept comments concise and limited to non-obvious intent, avoiding decorative banners or line-by-line narration.
- `.agents/skills/antislop-copywriting/SKILL.md`: Used exact spec strings from `BULLDM.md` with natural phrasing and no hype or em-dash prose.
- `.agents/skills/antislop-human/SKILL.md`: Enforced WCAG AA contrast pairings, 48 dp minimum touch targets, `contentDescription` on icon buttons, merged semantics on empty state, and `LocalReduceMotion`.
- `.agents/skills/antislop-layoutmobile/SKILL.md`: Designed Compact, Medium, Expanded width and Compact height layouts with `WindowInsets.safeDrawing` and `widthIn(max = 720.dp)`.
- `.agents/skills/antislop-ui/SKILL.md`: Used the warm terracotta seed palette with tinted neutrals, restrained elevation, and purposeful single-accent focus.
- `.agents/skills/antislop-pixel/SKILL.md`: Not applied (no reference website, screenshot, or screen recording was provided to clone).
- `.agents/skills/banner-design/SKILL.md`: Not applied (Phase 0 contains no marketing or social banners).
- `.agents/skills/brand/SKILL.md`: Applied warm-industrial brand character and consistent token naming across `ui/theme/`.
- `.agents/skills/design/SKILL.md`: Not applied (no logo, CIP, slide deck, or social photo deliverable in Phase 0; Standing Order forbids logos).
- `.agents/skills/design-system/SKILL.md`: Structured primitive-to-semantic tokens in `Color.kt`, `Type.kt`, `Shape.kt`, `Dimens.kt`, and `Motion.kt` with zero raw values in screens.
- `.agents/skills/karpathy-guidelines/SKILL.md`: Kept Phase 0 minimal and surgical, building only what Phase 0 specifies without speculative abstractions.
- `.agents/skills/logo-design/SKILL.md`: Not applied (explicitly prohibited by Standing Order "No logo").
- `.agents/skills/slides/SKILL.md`: Not applied (no HTML presentation in Phase 0).
- `.agents/skills/ui-styling/SKILL.md`: Translated token-driven component discipline, dark/light parity, and clean surface hierarchy into Jetpack Compose.
- `.agents/skills/ui-ux-pro-max/SKILL.md` (`references/pro-rules.md`, `data/stacks/jetpack-compose.csv`): Applied Jetpack Compose stateless composable structure, `rememberSaveable`, `collectAsStateWithLifecycle`-ready architecture, safe-area insets, and 4/8 dp spacing rhythm.
- `.agents/skills/unslop/SKILL.md`: Applied tinted neutral surfaces, tabular numerals (`tnum`) for numeric metadata, and kept chrome quiet around the single animated empty-state focal point.

### Files added
- `.gitignore`
- `README.md`
- `build.gradle.kts`
- `settings.gradle.kts`
- `gradle.properties`
- `gradle/libs.versions.toml`
- `gradle/wrapper/gradle-wrapper.jar`
- `gradle/wrapper/gradle-wrapper.properties`
- `gradlew`
- `gradlew.bat`
- `app/build.gradle.kts`
- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/mizan/bulldm/BullApp.kt`
- `app/src/main/java/com/mizan/bulldm/MainActivity.kt`
- `app/src/main/java/com/mizan/bulldm/core/util/Formatters.kt`
- `app/src/main/java/com/mizan/bulldm/ui/theme/Color.kt`
- `app/src/main/java/com/mizan/bulldm/ui/theme/Dimens.kt`
- `app/src/main/java/com/mizan/bulldm/ui/theme/Motion.kt`
- `app/src/main/java/com/mizan/bulldm/ui/theme/Shape.kt`
- `app/src/main/java/com/mizan/bulldm/ui/theme/Theme.kt`
- `app/src/main/java/com/mizan/bulldm/ui/theme/Type.kt`
- `app/src/main/java/com/mizan/bulldm/ui/navigation/Routes.kt`
- `app/src/main/java/com/mizan/bulldm/ui/navigation/BullNavHost.kt`
- `app/src/main/java/com/mizan/bulldm/ui/components/EmptyState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/about/AboutScreen.kt`
- `app/src/main/res/drawable/ic_download.xml`
- `app/src/main/res/drawable/ic_launcher_background.xml`
- `app/src/main/res/drawable/ic_launcher_foreground.xml`
- `app/src/main/res/font/ibm_plex_sans.ttf`
- `app/src/main/res/font/plus_jakarta_sans.ttf`
- `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
- `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml`
- `app/src/main/res/values/colors.xml`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values/themes.xml`
- `app/src/main/res/values-night/colors.xml`
- `app/src/debug/res/values/strings.xml`
- `docs/PROGRESS.md`

### Files changed
- None (initial project creation).

### Library versions
- Android Gradle Plugin (`com.android.application`): `9.5.3`
- Kotlin (`kotlin-compose`, `kotlin-serialization`): `2.4.20`
- Gradle wrapper: `9.6.0`
- KSP (`com.google.devtools.ksp`): `2.3.15`
- Compose BOM (`androidx.compose:compose-bom`): `2026.09.00`
- Compose Material 3 Adaptive (`adaptive`, `adaptive-layout`, `adaptive-navigation`): `1.3.0`
- `androidx.core:core-ktx`: `1.19.1`
- `androidx.core:core-splashscreen`: `1.2.0`
- `androidx.activity:activity-compose`: `1.13.0`
- `androidx.lifecycle:lifecycle-runtime-compose`, `lifecycle-viewmodel-compose`, `lifecycle-service`: `2.11.1`
- `androidx.navigation:navigation-compose`: `2.10.2`
- `androidx.graphics:graphics-shapes`: `1.1.0`
- `org.jetbrains.kotlinx:kotlinx-serialization-json`: `1.13.0`
- `org.jetbrains.kotlinx:kotlinx-coroutines-android`: `1.11.0`
- `com.google.dagger:hilt-android`, `hilt-compiler`: `2.61`
- `androidx.hilt:hilt-lifecycle-viewmodel-compose`: `1.4.0`

### Deviations from the spec
- None.

### Lint warnings left and why
- `OldTargetApi` (1), `AndroidGradlePluginVersion` (1), `GradleDependency` (11), `NewerVersionAvailable` (2): `compileSdk`/`targetSdk` is fixed at `36` per `BULLDM.md` 2.1, and newer AndroidX/AGP versions target SDK 37.
- `UnusedAttribute` (1): `android:enableOnBackInvokedCallback="true"` in `AndroidManifest.xml` (API 33+ attribute, required by `BULLDM.md` 5.3).
- `ObsoleteSdkInt` (1): `mipmap-anydpi-v26` folder naming from the standard Android Studio template.
- `MonochromeLauncherIcon` (2): launcher icon resources are kept untouched as generated by the standard Android Studio template per Standing Order ("No logo").

### Known issues
- None.

### Spec concerns
- `BULLDM.md` 2.1 pins `compileSdk / targetSdk` to `36 / 36`, while 2.2 requires `androidx.compose:compose-bom` `2026.09.00 or newer stable`. Starting with `2026.08.00` (`ui 1.12.0`), Compose BOM and recent AndroidX libraries require `compileSdk = 37` in their AAR metadata, causing `checkDebugAarMetadata` to fail when `compileSdk = 36`.

### Phase 0 fixes
- Added `FontVariation.Settings(FontVariation.weight(...))` to each `Font(...)` entry in `Type.kt` so variable font weights render accurately.
- Updated `compileSdk` to `37` (keeping `targetSdk = 36`) and bumped Compose BOM (`2026.09.00`), `adaptive` (`1.3.0`), `core-ktx` (`1.19.1`), `lifecycle` (`2.11.1`), `navigation-compose` (`2.10.2`), and `hilt-lifecycle-viewmodel-compose` (`1.4.0`), plus switched to `currentWindowAdaptiveInfoV2()`.
- Updated `Formatters.formatBytes` to round to one decimal before checking `>= 1024.0` so values roll over to the next unit cleanly.
- Added `res/values-night/themes.xml` (`android:Theme.Material.NoActionBar`) alongside `res/values/themes.xml` (`android:Theme.Material.Light.NoActionBar`).
- Added `DownloadsPreviews.kt`, `SettingsPreviews.kt`, and `AboutPreviews.kt` using `@PreviewScreenSizes`, `@PreviewLightDark`, and `@PreviewFontScale`.


## Phase 1 — Core download engine (single connection)

### Summary
Added Room (`2.8.5`), DataStore Preferences (`1.3.0`), and OkHttp (`5.5.1`) and bumped `versionName` to `0.2.0` (`versionCode = 2`). Implemented Room database v1 (`DownloadEntity`, `SegmentEntity`, DAOs with `Flow`, `Converters`, schema export to `app/schemas`), `SettingsRepository`, `HttpClientFactory`, `UrlProbe`, `ConnectivityObserver`, `FileNameResolver`, `CategoryResolver`, `StorageManager`/`DestinationWriter` (`MEDIASTORE` on API 29+ and `LEGACY_FILE` with `FileProvider` on API 26–28), and single-connection `HttpDownloader` with Range/If-Range resume and retry rules. Built `DownloadScheduler`, `DownloadController`, `DownloadService` (with `PARTIAL_WAKE_LOCK` and Android 15+ `onTimeout`), `NotificationHelper`, `NotificationActionReceiver`, `BootReceiver`, app-reopen recovery, runtime permission flow, `AddDownloadSheet`, `DownloadsViewModel`, `DownloadListItem`, and Phase-1 motion (`RollingText`, `ActivityRing`, `AnimatedDownloadProgressBar`, failure shake, staggered list entrance, FAB press scale).

### Skills applied
- `.agents/skills/antislop/SKILL.md`: Maintained ENERGY 2 / RHYTHM 2 / MOTION 2 with purposeful progress, status, and activity-ring motion.
- `.agents/skills/antislop-code/SKILL.md`: Kept comments concise and limited to non-obvious platform constraints (e.g., API 26–28 legacy storage deprecation note).
- `.agents/skills/antislop-copywriting/SKILL.md`: Used exact error, status, notification, and dialog strings from `BULLDM.md` in `strings.xml`.
- `.agents/skills/antislop-human/SKILL.md`: Merged list-item semantics, exposed progress bar range semantics, paired status colors with text/icons, and respected `LocalReduceMotion`.
- `.agents/skills/antislop-layoutmobile/SKILL.md`: Adapted `AddDownloadSheet` between `ModalBottomSheet` (Compact) and 560 dp `Dialog` (Medium/Expanded), with `imePadding()` and nav-bar bottom list padding.
- `.agents/skills/antislop-ui/SKILL.md`: Used tonal surface containers, single-accent active progress/ring highlights, and restrained status colors.
- `.agents/skills/antislop-pixel/SKILL.md`: Not applied (no reference website, screenshot, or recording).
- `.agents/skills/banner-design/SKILL.md`: Not applied (no banner deliverable).
- `.agents/skills/brand/SKILL.md`: Kept consistent terracotta/umber/olive semantic status mapping across list items and notifications.
- `.agents/skills/design/SKILL.md`: Not applied (no logo/CIP/slides/social deliverable; Standing Order forbids logos).
- `.agents/skills/design-system/SKILL.md`: Reused `Dimens`, `BullMotion`, `BullShapes`, and `withTabularNumerals()` across all new UI components.
- `.agents/skills/karpathy-guidelines/SKILL.md`: Implemented single-connection download engine and Phase-1 UI without stubbing Phase 2+ features.
- `.agents/skills/logo-design/SKILL.md`: Not applied (Standing Order "No logo").
- `.agents/skills/slides/SKILL.md`: Not applied (no presentation).
- `.agents/skills/ui-styling/SKILL.md`: Kept distinct pressed/disabled/error states and accessible form labels on `AddDownloadSheet`.
- `.agents/skills/ui-ux-pro-max/SKILL.md`: Applied `StateFlow` + `Channel` unidirectional flow, `collectAsStateWithLifecycle()`, injected `@IoDispatcher`, and stable `LazyColumn` keys.
- `.agents/skills/unslop/SKILL.md`: Used tabular numerals and rolling-digit transitions so live speed/size/ETA updates never jitter layout.

### Files added
- `app/proguard-rules.pro`
- `app/schemas/com.mizan.bulldm.core.database.BullDatabase/1.json`
- `app/src/main/res/xml/network_security_config.xml`
- `app/src/main/res/xml/file_paths.xml`
- `app/src/main/res/drawable/ic_android.xml`
- `app/src/main/res/drawable/ic_audio_file.xml`
- `app/src/main/res/drawable/ic_content_paste.xml`
- `app/src/main/res/drawable/ic_description.xml`
- `app/src/main/res/drawable/ic_folder_zip.xml`
- `app/src/main/res/drawable/ic_image_file.xml`
- `app/src/main/res/drawable/ic_insert_drive_file.xml`
- `app/src/main/res/drawable/ic_open_in_new.xml`
- `app/src/main/res/drawable/ic_pause.xml`
- `app/src/main/res/drawable/ic_stat_download.xml`
- `app/src/main/res/drawable/ic_torrent.xml`
- `app/src/main/res/drawable/ic_video_file.xml`
- `app/src/main/java/com/mizan/bulldm/core/model/Enums.kt`
- `app/src/main/java/com/mizan/bulldm/core/model/DownloadTask.kt`
- `app/src/main/java/com/mizan/bulldm/core/model/Segment.kt`
- `app/src/main/java/com/mizan/bulldm/core/model/LiveProgress.kt`
- `app/src/main/java/com/mizan/bulldm/core/model/AppSettings.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/Converters.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/DownloadEntity.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/SegmentEntity.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/DownloadDao.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/SegmentDao.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/Migrations.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/BullDatabase.kt`
- `app/src/main/java/com/mizan/bulldm/core/datastore/SettingsRepository.kt`
- `app/src/main/java/com/mizan/bulldm/core/network/HttpClientFactory.kt`
- `app/src/main/java/com/mizan/bulldm/core/network/UrlProbe.kt`
- `app/src/main/java/com/mizan/bulldm/core/network/ConnectivityObserver.kt`
- `app/src/main/java/com/mizan/bulldm/core/storage/CategoryResolver.kt`
- `app/src/main/java/com/mizan/bulldm/core/storage/FileNameResolver.kt`
- `app/src/main/java/com/mizan/bulldm/core/storage/StorageManager.kt`
- `app/src/main/java/com/mizan/bulldm/core/storage/DestinationWriter.kt`
- `app/src/main/java/com/mizan/bulldm/di/DispatchersModule.kt`
- `app/src/main/java/com/mizan/bulldm/di/DatabaseModule.kt`
- `app/src/main/java/com/mizan/bulldm/di/NetworkModule.kt`
- `app/src/main/java/com/mizan/bulldm/data/DownloadRepository.kt`
- `app/src/main/java/com/mizan/bulldm/data/DownloadController.kt`
- `app/src/main/java/com/mizan/bulldm/engine/SpeedMeter.kt`
- `app/src/main/java/com/mizan/bulldm/engine/EngineEvent.kt`
- `app/src/main/java/com/mizan/bulldm/engine/DownloadScheduler.kt`
- `app/src/main/java/com/mizan/bulldm/engine/http/HttpDownloader.kt`
- `app/src/main/java/com/mizan/bulldm/service/NotificationHelper.kt`
- `app/src/main/java/com/mizan/bulldm/service/NotificationActionReceiver.kt`
- `app/src/main/java/com/mizan/bulldm/service/BootReceiver.kt`
- `app/src/main/java/com/mizan/bulldm/service/DownloadService.kt`
- `app/src/main/java/com/mizan/bulldm/ui/components/CategoryIcon.kt`
- `app/src/main/java/com/mizan/bulldm/ui/components/MotionComponents.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadViewModel.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadSheet.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadsUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadsViewModel.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadListItem.kt`

### Files changed
- `gradle/libs.versions.toml`
- `build.gradle.kts`
- `app/build.gradle.kts`
- `app/src/main/AndroidManifest.xml`
- `app/src/main/res/values/strings.xml`
- `app/src/main/java/com/mizan/bulldm/BullApp.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadsPreviews.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/about/AboutScreen.kt`

### Library versions
- `androidx.room:room-runtime`, `room-ktx`, `room-compiler` (+ `androidx.room` plugin): `2.8.5`
- `androidx.datastore:datastore-preferences`: `1.3.0`
- `com.squareup.okhttp3:okhttp`: `5.5.1`

### Deviations from the spec
- None.

### Lint warnings left and why
- `OldTargetApi` (1), `AndroidGradlePluginVersion` (1), `GradleDependency` (1), `NewerVersionAvailable` (2): `targetSdk` is pinned to `36`, Kotlin is pinned to `2.4.20`, and `compose-bom` `2026.09.00` is the latest BOM supporting `compileSdk = 37` (`37.0`).
- `UnusedAttribute` (1): `android:enableOnBackInvokedCallback="true"` in `AndroidManifest.xml` (API 33+ attribute).
- `InsecureBaseConfiguration` (1): `cleartextTrafficPermitted="true"` in `network_security_config.xml` is required by `BULLDM.md` 3.1 so HTTP downloads work.
- `ObsoleteSdkInt` (1), `MonochromeLauncherIcon` (2): launcher icon resources kept untouched per Standing Order.
- `UseKtx` (5): `Uri.parse(...)` calls in `StorageManager.kt`.

### Known issues
- None.

### Spec concerns
- None.

### Phase 1 fixes
- Added `CoroutineExceptionHandler` to `DownloadScheduler` and `DownloadController` scopes, and caught unexpected `Exception`s in `DownloadScheduler.runDownload` (rethrowing `CancellationException`) to mark downloads `FAILED` with `R.string.error_unexpected` and continue the queue.
- Kept `writtenTotal` outside `response.use` in `HttpDownloader` and flushed segment/download progress to Room before retrying so mid-download retries resume from bytes actually written.
- Wired `currentCoroutineContext().job.invokeOnCompletion` to cancel the active OkHttp `Call` immediately on cancellation, used `cancelAndJoin()` when stopping an active download, and scoped `SpeedMeter` and progress callbacks to the active `downloadId`.
- Sent `If-Range` only when `resumeFrom > 0` and only with a strong `ETag` (not starting with `W/`), falling back to `Last-Modified`.
- Added `Accept-Encoding: identity` in `HttpClientFactory` whenever custom headers do not already set it.
- Checked free storage space in `HttpDownloader` against remaining bytes (`totalBytes - downloadedBytes`) rather than total file size.

- Replaced `invokeOnCompletion` in `HttpDownloader` with a `coroutineScope` + `awaitCancellation()` watcher so blocked OkHttp reads are cancelled immediately on pause or cancel.

## Phase 2 — Full user interface

### Summary
Completed the full Phase 2 UI and bumped `versionName` to `0.3.0` (`versionCode = 3`). Built live search, status tabs with counts (`All`, `Active`, `Completed`, `Failed`), horizontally scrolling category filter chips, DataStore-persisted sort order, top-bar actions (`Pause all`, `Resume all`, `Clear completed`, `Sort by`, `Settings`), per-item long-press and overflow menus with confirmation dialogs (cancel, delete with optional file deletion, clear completed), and scroll-collapsing FAB. Implemented `DetailsScreen` with an AGSL `RuntimeShader` animated header on Android 13+ (static gradient below 13), segment map `Canvas`, shared-element transitions (`SharedTransitionLayout`) on Compact/Medium, and `ListDetailPaneScaffold` selection on Expanded. Added `Notification settings`, `Theme` (System/Light/Dark), and `Dynamic color` (Android 12+) in `SettingsScreen` with immediate animated theme switching.

### Skills applied
- `.agents/skills/antislop/SKILL.md`: Maintained ENERGY 2 / RHYTHM 2 / MOTION 2 across tabs, chips, details header, and shared-element navigation.
- `.agents/skills/antislop-code/SKILL.md`: Kept code clean with concise, intent-only comments.
- `.agents/skills/antislop-copywriting/SKILL.md`: Used exact spec strings for tabs, empty states, dialogs, details labels, and settings rows.
- `.agents/skills/antislop-human/SKILL.md`: Ensured 48 dp touch targets on dialogs/rows, status icons paired with text in `StatusChip`, merged list-item semantics, and `LocalReduceMotion` support on shaders and transitions.
- `.agents/skills/antislop-layoutmobile/SKILL.md`: Verified adaptive layouts across Compact, Medium, and Expanded widths (including `ListDetailPaneScaffold` selection surviving rotation via `rememberSaveable`).
- `.agents/skills/antislop-ui/SKILL.md`: Kept chrome restrained, used `StatusChip` and single-accent progress/segment map highlights, and avoided decorative clutter.
- `.agents/skills/antislop-pixel/SKILL.md`: Not applied (no reference website, screenshot, or recording).
- `.agents/skills/banner-design/SKILL.md`: Not applied (no banner deliverable).
- `.agents/skills/brand/SKILL.md`: Preserved warm terracotta/umber/olive palette and animated color-scheme transitions.
- `.agents/skills/design/SKILL.md`: Not applied (no logo/CIP/slides/social deliverable; Standing Order forbids logos).
- `.agents/skills/design-system/SKILL.md`: Reused `Dimens`, `BullMotion`, `BullShapes`, and `withTabularNumerals()` across `DetailsScreen`, `SettingsScreen`, and dialogs.
- `.agents/skills/karpathy-guidelines/SKILL.md`: Implemented only Phase-2 UI and actions without stubbing Phase 3+ multi-connection/settings features.
- `.agents/skills/logo-design/SKILL.md`: Not applied (Standing Order "No logo").
- `.agents/skills/slides/SKILL.md`: Not applied (no presentation).
- `.agents/skills/ui-styling/SKILL.md`: Maintained distinct light/dark parity and animated theme switching.
- `.agents/skills/ui-ux-pro-max/SKILL.md`: Used unidirectional `StateFlow` + `Channel` events, `collectAsStateWithLifecycle()`, and stateless `*Content` composables with previews.
- `.agents/skills/unslop/SKILL.md`: Kept `DetailsScreen` focused on the animated header and segment map with quiet metadata cards below.

### Files added
- `app/src/main/res/drawable/ic_check_circle.xml`
- `app/src/main/res/drawable/ic_content_copy.xml`
- `app/src/main/res/drawable/ic_palette.xml`
- `app/src/main/res/drawable/ic_schedule.xml`
- `app/src/main/res/drawable/ic_sort.xml`
- `app/src/main/java/com/mizan/bulldm/ui/components/StatusChip.kt`
- `app/src/main/java/com/mizan/bulldm/ui/components/ConfirmDialog.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/details/DetailsUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/details/DetailsViewModel.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/details/DetailsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/details/DetailsPreviews.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsViewModel.kt`

### Files changed
- `app/build.gradle.kts`
- `app/src/main/res/values/strings.xml`
- `app/src/main/java/com/mizan/bulldm/MainActivity.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/DownloadDao.kt`
- `app/src/main/java/com/mizan/bulldm/core/datastore/SettingsRepository.kt`
- `app/src/main/java/com/mizan/bulldm/data/DownloadRepository.kt`
- `app/src/main/java/com/mizan/bulldm/data/DownloadController.kt`
- `app/src/main/java/com/mizan/bulldm/ui/theme/Theme.kt`
- `app/src/main/java/com/mizan/bulldm/ui/navigation/BullNavHost.kt`
- `app/src/main/java/com/mizan/bulldm/ui/components/EmptyState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadsUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadsViewModel.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadListItem.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadsPreviews.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsPreviews.kt`

### Library versions
- No new libraries added in Phase 2 (all pinned versions unchanged from Phase 0 / Phase 1).

### Deviations from the spec
- None.

### Lint warnings left and why
- `OldTargetApi` (1), `AndroidGradlePluginVersion` (1), `GradleDependency` (1), `NewerVersionAvailable` (2): `targetSdk` is pinned to `36`, Kotlin is pinned to `2.4.20`, and `compose-bom` `2026.09.00` is the latest BOM supporting `compileSdk = 37` (`37.0`).
- `UnusedAttribute` (1): `android:enableOnBackInvokedCallback="true"` in `AndroidManifest.xml` (API 33+ attribute).
- `InsecureBaseConfiguration` (1): `cleartextTrafficPermitted="true"` in `network_security_config.xml` (required for HTTP downloads).
- `ObsoleteSdkInt` (1), `MonochromeLauncherIcon` (2): launcher icon resources kept untouched per Standing Order.
- `UseKtx` (5): `Uri.parse(...)` calls in `StorageManager.kt`.
- `ModifierParameter` (1): `sharedModifier` helper parameter placement in `DetailsScreen.kt` (`DetailsAnimatedHeader`).
- `UnusedResources` (1): `details_checksum_mismatch` / placeholder resource reserved for checksum results.

### Known issues
- None.

### Spec concerns
- None.

### Phase 2 fixes
- Updated `DownloadController.delete` to pause and wait for an active/queued/connecting/processing download via `scheduler.pause(downloadId)` before deleting the file or database row.

## Phase 3 — Multi-connection engine and queue

### Summary
Implemented multi-segment HTTP downloads, concurrent queue scheduling, global speed limiting, Wi-Fi-only enforcement, checksum verification, Advanced add options, and Download settings, bumping `versionName` to `0.4.0` (`versionCode = 4`). Built `SegmentPlanner` (1 MiB minimum segment size, 2 MiB threshold for dynamic midpoint splitting), `SegmentWorker` (per-segment retries, positional `FileChannel` writes, `SpeedLimiter` token bucket, `200`-instead-of-`206` restart-once rule, immediate `Call` cancellation), and `HttpDownloader` coordination. Updated `DownloadScheduler` to run up to `simultaneousDownloads` (1–5, default 3) concurrently and move active downloads to `WAITING_WIFI` when Wi-Fi-only is enabled without Wi-Fi/Ethernet. Added `Hashing` (streaming MD5/SHA-1/SHA-256 on `Dispatchers.Default`), the collapsible Advanced section in `AddDownloadSheet`, the Downloads settings section in `SettingsScreen`, and live multi-segment map + checksum mismatch warnings in `DownloadListItem` and `DetailsScreen`.

### Skills applied
- `.agents/skills/antislop/SKILL.md`: Maintained ENERGY 2 / RHYTHM 2 / MOTION 2 with animated multi-segment bars and restrained error banners for checksum mismatches.
- `.agents/skills/antislop-code/SKILL.md`: Kept comments concise and limited to non-obvious concurrency/splitting intent.
- `.agents/skills/antislop-copywriting/SKILL.md`: Used exact spec labels for Advanced options, speed limit tiers, checksum validation, and settings rows.
- `.agents/skills/antislop-human/SKILL.md`: Ensured inline hex validation errors on checksum input, 48 dp touch targets on settings/dialogs, and `LocalReduceMotion` support on animated segment bars.
- `.agents/skills/antislop-layoutmobile/SKILL.md`: Kept the scrollable Advanced section in `AddDownloadSheet` and `SettingsScreen` responsive across all window size classes.
- `.agents/skills/antislop-ui/SKILL.md`: Paired checksum mismatch color with explicit warning text and kept the segment map clean without decorative clutter.
- `.agents/skills/antislop-pixel/SKILL.md`: Not applied (no reference website, screenshot, or recording).
- `.agents/skills/banner-design/SKILL.md`: Not applied (no banner deliverable).
- `.agents/skills/brand/SKILL.md`: Preserved warm terracotta/umber/olive palette and semantic status colors.
- `.agents/skills/design/SKILL.md`: Not applied (no logo/CIP/slides/social deliverable; Standing Order forbids logos).
- `.agents/skills/design-system/SKILL.md`: Reused `Dimens`, `BullMotion`, `BullShapes`, and `withTabularNumerals()` across sliders, dialogs, and segment bars.
- `.agents/skills/karpathy-guidelines/SKILL.md`: Implemented only Phase-3 multi-connection engine, queue, checksum, and settings without stubbing Phase 4+.
- `.agents/skills/logo-design/SKILL.md`: Not applied (Standing Order "No logo").
- `.agents/skills/slides/SKILL.md`: Not applied (no presentation).
- `.agents/skills/ui-styling/SKILL.md`: Kept consistent light/dark contrast on sliders, exposed dropdowns, and error banners.
- `.agents/skills/ui-ux-pro-max/SKILL.md`: Kept CPU hashing on `@DefaultDispatcher`, network/disk I/O on `@IoDispatcher`, and unidirectional `StateFlow` updates.
- `.agents/skills/unslop/SKILL.md`: Used tabular numerals for connections, speed limits, and segment counts so live updates never shift layout.

### Files added
- `app/src/main/java/com/mizan/bulldm/core/util/Hashing.kt`
- `app/src/main/java/com/mizan/bulldm/engine/SpeedLimiter.kt`
- `app/src/main/java/com/mizan/bulldm/engine/http/SegmentPlanner.kt`
- `app/src/main/java/com/mizan/bulldm/engine/http/SegmentWorker.kt`

### Files changed
- `app/build.gradle.kts`
- `app/src/main/res/values/strings.xml`
- `app/src/main/java/com/mizan/bulldm/core/database/DownloadDao.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/SegmentDao.kt`
- `app/src/main/java/com/mizan/bulldm/core/datastore/SettingsRepository.kt`
- `app/src/main/java/com/mizan/bulldm/data/DownloadRepository.kt`
- `app/src/main/java/com/mizan/bulldm/data/DownloadController.kt`
- `app/src/main/java/com/mizan/bulldm/engine/DownloadScheduler.kt`
- `app/src/main/java/com/mizan/bulldm/engine/http/HttpDownloader.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadViewModel.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadSheet.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadListItem.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/details/DetailsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsViewModel.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsPreviews.kt`

### Library versions
- No new libraries added in Phase 3 (all pinned versions unchanged).

### Deviations from the spec
- None.

### Lint warnings left and why
- `OldTargetApi` (1), `AndroidGradlePluginVersion` (1), `GradleDependency` (1), `NewerVersionAvailable` (2): `targetSdk` is pinned to `36`, Kotlin is pinned to `2.4.20`, and `compose-bom` `2026.09.00` is the latest BOM supporting `compileSdk = 37` (`37.0`).
- `UnusedAttribute` (1): `android:enableOnBackInvokedCallback="true"` in `AndroidManifest.xml` (API 33+ attribute).
- `InsecureBaseConfiguration` (1): `cleartextTrafficPermitted="true"` in `network_security_config.xml` (required for HTTP downloads).
- `ObsoleteSdkInt` (1), `MonochromeLauncherIcon` (2): launcher icon resources kept untouched per Standing Order.
- `UseKtx` (6): `Uri.parse(...)` calls in `StorageManager.kt` and `Hashing.kt`.
- `ModifierParameter` (1): `sharedModifier` helper parameter placement in `DetailsScreen.kt`.
- `UnusedResources` (1): `details_checksum_mismatch` / placeholder resource.

### Known issues
- None.

### Spec concerns
- None.


### Phase 3 fixes
- Updated `SegmentWorker` to treat early stream closure (`read == -1` before segment end) on ranged downloads as a dropped connection that retries from the current position instead of marking the segment complete.
- Updated `HttpDownloader.runSegments` to verify every segment completed its full length and that the summed bytes equal `totalBytes` (when known) before marking the download complete, failing with `R.string.error_unexpected` otherwise.

## Phase 4 — Getting links in, and save location

### Summary
Implemented incoming link intake, clipboard link detection, and custom SAF folder save locations, bumping `versionName` to `0.5.0` (`versionCode = 5`). Added `IncomingLinkParser` to extract the first `http`/`https` URL from shared text or `ACTION_VIEW` intents, registered `MainActivity` intent filters for `ACTION_SEND` (`text/plain`) and `ACTION_VIEW` (9 downloadable MIME types), and wired `onCreate` / `onNewIntent` to open `AddDownloadSheet` with the URL prefilled and immediately probed. Added `ClipboardLinkDetector` triggered on window focus when `"Detect copied links"` is enabled, showing a snackbar (`"Download the copied link?"` / `"Add"`) for non-duplicate, not-previously-offered URLs. Extended `StorageManager` with `SAF_TREE` support (`DocumentsContract` document creation, `openFileDescriptor("rw")`, free-space checks, and `"Can't access the folder — choose it again in Settings"` error handling), added `"Save location"` and `"Detect copied links"` to `SettingsScreen`, and added `"Save to"` inside `AddDownloadSheet` Advanced options.

### Skills applied
- `.agents/skills/antislop/SKILL.md`: Kept new settings rows, snackbar prompts, and the `"Save to"` selector concise and consistent with the existing Material 3 surface hierarchy.
- `.agents/skills/antislop-code/SKILL.md`: Added focused docstrings/comments only where SAF tree behavior or lifecycle focus checks benefit from context.
- `.agents/skills/antislop-copywriting/SKILL.md`: Used exact spec strings (`"Save location"`, `"Download/Bull DM (default)"`, `"Choose folder…"`, `"Detect copied links"`, `"Save to"`, `"Download the copied link?"`, `"Add"`, `"Can't access the folder — choose it again in Settings"`).
- `.agents/skills/antislop-human/SKILL.md`: Preserved 48 dp minimum touch targets on Settings rows, `"Save to"` controls, and snackbar action.
- `.agents/skills/antislop-layoutmobile/SKILL.md`: Verified `"Save to"` and Settings rows wrap cleanly across Compact, Medium, and Expanded widths.
- `.agents/skills/antislop-ui/SKILL.md`: Kept the `"Save to"` selector inside the collapsible Advanced section so the default Add sheet remains uncluttered.
- `.agents/skills/antislop-pixel/SKILL.md`: Not applied (no reference website, screenshot, or recording).
- `.agents/skills/banner-design/SKILL.md`: Not applied (no banner deliverable).
- `.agents/skills/brand/SKILL.md`: Preserved warm terracotta/umber/olive palette and typography.
- `.agents/skills/design/SKILL.md`: Not applied (no logo/CIP/slides/social deliverable; Standing Order forbids logos).
- `.agents/skills/design-system/SKILL.md`: Reused `Dimens` spacing and Material 3 `ListItem`/`Dialog`/`Snackbar` tokens.
- `.agents/skills/karpathy-guidelines/SKILL.md`: Implemented only Phase-4 link intake, clipboard detection, and SAF folder support without stubbing Phase 5 torrents.
- `.agents/skills/logo-design/SKILL.md`: Not applied (Standing Order "No logo").
- `.agents/skills/slides/SKILL.md`: Not applied (no presentation).
- `.agents/skills/ui-styling/SKILL.md`: Maintained light/dark contrast on `"Save to"` and Settings rows.
- `.agents/skills/ui-ux-pro-max/SKILL.md`: Captured `stringResource` values in composable scope to satisfy `LocalContextGetResourceValueCall`, and kept clipboard/SAF I/O off the main thread where appropriate.
- `.agents/skills/unslop/SKILL.md`: Kept intake flows direct with zero decorative bloat.

### Files added
- `app/src/main/java/com/mizan/bulldm/intake/IncomingLinkParser.kt`
- `app/src/main/java/com/mizan/bulldm/intake/ClipboardLinkDetector.kt`

### Files changed
- `app/build.gradle.kts`
- `app/src/main/AndroidManifest.xml`
- `app/src/main/res/values/strings.xml`
- `app/src/main/java/com/mizan/bulldm/MainActivity.kt`
- `app/src/main/java/com/mizan/bulldm/core/datastore/SettingsRepository.kt`
- `app/src/main/java/com/mizan/bulldm/core/storage/StorageManager.kt`
- `app/src/main/java/com/mizan/bulldm/data/DownloadController.kt`
- `app/src/main/java/com/mizan/bulldm/engine/http/SegmentWorker.kt`
- `app/src/main/java/com/mizan/bulldm/engine/http/HttpDownloader.kt`
- `app/src/main/java/com/mizan/bulldm/ui/navigation/BullNavHost.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadViewModel.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadSheet.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsViewModel.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsPreviews.kt`

### Library versions
- No new libraries added in Phase 4 (all pinned versions unchanged).

### Deviations from the spec
- None.

### Lint warnings left and why
- `OldTargetApi` (1), `AndroidGradlePluginVersion` (1), `GradleDependency` (1), `NewerVersionAvailable` (2): `targetSdk` is pinned to `36`, Kotlin is pinned to `2.4.20`, and `compose-bom` `2026.09.00` is the latest BOM supporting `compileSdk = 37` (`37.0`).
- `UnusedAttribute` (1): `android:enableOnBackInvokedCallback="true"` in `AndroidManifest.xml` (API 33+ attribute).
- `InsecureBaseConfiguration` (1): `cleartextTrafficPermitted="true"` in `network_security_config.xml` (required for HTTP downloads).
- `ObsoleteSdkInt` (1), `MonochromeLauncherIcon` (2): launcher icon resources kept untouched per Standing Order.
- `UseKtx` (12): `Uri.parse(...)` calls in `StorageManager.kt` and `Hashing.kt`.
- `ModifierParameter` (1): `sharedModifier` helper parameter placement in `DetailsScreen.kt`.
- `UnusedResources` (1): `details_checksum_mismatch` / placeholder resource.

### Known issues
- None.

### Spec concerns
- None.


## Phase 5 — BitTorrent and magnet links

### Summary
Implemented BitTorrent and magnet link support, bumping `versionName` to `0.6.0` (`versionCode = 6`). Added `libtorrent4j` `2.1.0-37` and all four Android ABI artifacts (`arm64`, `arm`, `x86_64`, `x86`), added Room `MIGRATION_1_2` (`infoHash`, `selectedFilesJson` on `downloads`, and `torrent_resume`), and built `TorrentSessionHolder` (DHT, LSD, UPnP, NAT-PMP, allowed encryption, 30 s idle shutdown, download/upload limits) and `TorrentEngine` (magnet 3-minute metadata timeout, `.torrent` parsing, file priorities, double-size space check, 60 s and on-pause resume data, zero post-completion seeding, `DestinationWriter` copy into `Download/Bull DM/<torrent name>/` or SAF folder, and staging cleanup). Added `magnet:` and `application/x-bittorrent` intent filters, `"Choose .torrent file"` and file picker in `AddDownloadSheet`, the one-time IP warning dialog, live peers/seeds and per-file progress in `DetailsScreen`, `Torrents` settings (`Upload limit` and `Show IP warning again`), and `libtorrent4j (MIT)` in `AboutScreen`.

### Skills applied
- `.agents/skills/antislop/SKILL.md`: Maintained restrained surfaces and clear hierarchy in the torrent file picker, IP warning dialog, and per-file progress list.
- `.agents/skills/antislop-code/SKILL.md`: Kept comments concise and limited to non-obvious libtorrent4j session/resume/cleanup constraints.
- `.agents/skills/antislop-copywriting/SKILL.md`: Used exact spec strings for the IP warning, metadata timeout, `"Fetching torrent info…"`, `"Choose .torrent file"`, `"Select all"`/`"Select none"`, and Torrents settings.
- `.agents/skills/antislop-human/SKILL.md`: Preserved 48 dp minimum touch targets on file-picker checkboxes, dialog buttons, and Settings rows, and paired progress bars with text sizes.
- `.agents/skills/antislop-layoutmobile/SKILL.md`: Used `TextOverflow.MiddleEllipsis` on torrent file paths and ensured the file picker scrolls cleanly across all window size classes.
- `.agents/skills/antislop-ui/SKILL.md`: Kept the file picker and per-file progress clean inside existing surface containers without visual clutter.
- `.agents/skills/antislop-pixel/SKILL.md`: Not applied (no reference website, screenshot, or recording).
- `.agents/skills/banner-design/SKILL.md`: Not applied (no banner deliverable).
- `.agents/skills/brand/SKILL.md`: Preserved warm terracotta/umber/olive palette and typography.
- `.agents/skills/design/SKILL.md`: Not applied (no logo/CIP/slides/social deliverable; Standing Order forbids logos).
- `.agents/skills/design-system/SKILL.md`: Reused `Dimens`, `BullMotion.defaultSpring()`, and `withTabularNumerals()` for file sizes and per-file progress.
- `.agents/skills/karpathy-guidelines/SKILL.md`: Implemented only Phase-5 BitTorrent/magnet features without stubbing Phase 6 HLS.
- `.agents/skills/logo-design/SKILL.md`: Not applied (Standing Order "No logo").
- `.agents/skills/slides/SKILL.md`: Not applied (no presentation).
- `.agents/skills/ui-styling/SKILL.md`: Maintained consistent light/dark contrast on checkboxes, progress bars, and dialogs.
- `.agents/skills/ui-ux-pro-max/SKILL.md`: Kept `.torrent` parsing and libtorrent4j I/O on `@IoDispatcher` and exposed peers/seeds/file progress through `LiveProgress`.
- `.agents/skills/unslop/SKILL.md`: Used tabular numerals for file sizes and `downloaded / total` counters so live updates never jitter.

### Files added
- `app/src/main/java/com/mizan/bulldm/core/database/TorrentResumeEntity.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/TorrentResumeDao.kt`
- `app/src/main/java/com/mizan/bulldm/engine/torrent/TorrentSessionHolder.kt`
- `app/src/main/java/com/mizan/bulldm/engine/torrent/TorrentEngine.kt`
- `app/schemas/com.mizan.bulldm.core.database.BullDatabase/2.json`

### Files changed
- `gradle/libs.versions.toml`
- `app/build.gradle.kts`
- `app/src/main/AndroidManifest.xml`
- `app/src/main/res/values/strings.xml`
- `app/src/main/java/com/mizan/bulldm/core/model/DownloadTask.kt`
- `app/src/main/java/com/mizan/bulldm/core/model/LiveProgress.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/DownloadEntity.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/BullDatabase.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/Migrations.kt`
- `app/src/main/java/com/mizan/bulldm/di/DatabaseModule.kt`
- `app/src/main/java/com/mizan/bulldm/core/datastore/SettingsRepository.kt`
- `app/src/main/java/com/mizan/bulldm/core/storage/StorageManager.kt`
- `app/src/main/java/com/mizan/bulldm/data/DownloadRepository.kt`
- `app/src/main/java/com/mizan/bulldm/data/DownloadController.kt`
- `app/src/main/java/com/mizan/bulldm/engine/DownloadScheduler.kt`
- `app/src/main/java/com/mizan/bulldm/intake/IncomingLinkParser.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadViewModel.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadSheet.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/details/DetailsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsViewModel.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsPreviews.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/about/AboutScreen.kt`

### Library versions
- `org.libtorrent4j:libtorrent4j` (`-android-arm64`, `-android-arm`, `-android-x86_64`, `-android-x86`): `2.1.0-37`

### Deviations from the spec
- None.

### Lint warnings left and why
- `OldTargetApi` (1), `AndroidGradlePluginVersion` (1), `GradleDependency` (1), `NewerVersionAvailable` (7): `targetSdk` is pinned to `36`, Kotlin is pinned to `2.4.20`, `compose-bom` `2026.09.00` is the latest BOM supporting `compileSdk = 37` (`37.0`), and `libtorrent4j` is pinned to `2.1.0-37`.
- `UnusedAttribute` (1): `android:enableOnBackInvokedCallback="true"` in `AndroidManifest.xml` (API 33+ attribute).
- `InsecureBaseConfiguration` (1): `cleartextTrafficPermitted="true"` in `network_security_config.xml` (required for HTTP downloads).
- `ObsoleteSdkInt` (1), `MonochromeLauncherIcon` (2): launcher icon resources kept untouched per Standing Order.
- `UseKtx` (13): `Uri.parse(...)` calls in `StorageManager.kt`, `TorrentEngine.kt`, and `Hashing.kt`.
- `ModifierParameter` (1): `sharedModifier` helper parameter placement in `DetailsScreen.kt`.
- `UnusedResources` (1): `details_checksum_mismatch` / placeholder resource.

### Known issues
- None.

### Spec concerns
- None.


### Phase 5 fixes
- Copied `.torrent` file bytes into `filesDir/torrents/<infoHash>.torrent` at add time (failing immediately if unreadable) and deleted the private copy on completion, cancellation, or deletion.
- Wrapped torrent resume-data saving and `sessionHolder.releaseSession()` in `withContext(NonCancellable)` so pause/cancel resume data persists and the session active count never leaks.

## Phase 6 — HLS (M3U8) videos

### Summary
Implemented VOD HLS (`.m3u8`) video downloads and platform MP4 remuxing, bumping `versionName` to `0.7.0` (`versionCode = 7`). Added Room `MIGRATION_2_3` (`hlsVariantUrl`, `hlsTotalSegments`, `hlsDoneSegments` on `downloads`), `M3u8Parser` (master variants, `#EXTINF`, `#EXT-X-MEDIA-SEQUENCE`, `#EXT-X-BYTERANGE`, `#EXT-X-MAP`, `AES-128` keys/IVs, `#EXT-X-ENDLIST` VOD check, and unsupported-DRM/live-stream errors), `HlsDownloader` (up to 8 parallel workers, `.part` → `.ts`/`.m4s` atomic rename for resume, AES-128-CBC decryption, `SpeedLimiter` + `SpeedMeter`, and `DestinationWriter` copy + cache cleanup), and `TsToMp4Remuxer` using only Android `MediaExtractor` + `MediaMuxer` with `.ts` fallback. Added the quality picker in `AddDownloadSheet` and `"<done> of <total> segments"` progress in `DownloadListItem` and `DetailsScreen`.

### Skills applied
- `.agents/skills/antislop/SKILL.md`: Maintained restrained surfaces for the HLS quality picker and `.ts` fallback note in `DetailsScreen`.
- `.agents/skills/antislop-code/SKILL.md`: Kept comments concise and focused on HLS segment rename-resume and remux behavior.
- `.agents/skills/antislop-copywriting/SKILL.md`: Used exact spec strings (`"Live streams aren't supported"`, `"This video uses protection that isn't supported"`, `"%1$d of %2$d segments"`).
- `.agents/skills/antislop-human/SKILL.md`: Preserved 48 dp touch targets on the quality dropdown and paired segment progress bars with text counts.
- `.agents/skills/antislop-layoutmobile/SKILL.md`: Verified quality picker and segment progress labels reflow cleanly across all window size classes.
- `.agents/skills/antislop-ui/SKILL.md`: Kept HLS controls integrated into existing `AddDownloadSheet`, `DownloadListItem`, and `DetailsScreen` containers.
- `.agents/skills/antislop-pixel/SKILL.md`: Not applied (no reference website, screenshot, or recording).
- `.agents/skills/banner-design/SKILL.md`: Not applied (no banner deliverable).
- `.agents/skills/brand/SKILL.md`: Preserved warm terracotta/umber/olive palette and typography.
- `.agents/skills/design/SKILL.md`: Not applied (no logo/CIP/slides/social deliverable; Standing Order forbids logos).
- `.agents/skills/design-system/SKILL.md`: Reused `Dimens`, `BullMotion`, and `withTabularNumerals()` for segment counts and bitrates.
- `.agents/skills/karpathy-guidelines/SKILL.md`: Implemented only Phase-6 HLS parsing, downloading, remuxing, and UI without starting Phase 7.
- `.agents/skills/logo-design/SKILL.md`: Not applied (Standing Order "No logo").
- `.agents/skills/slides/SKILL.md`: Not applied (no presentation).
- `.agents/skills/ui-styling/SKILL.md`: Maintained consistent light/dark contrast on quality dropdowns and fallback notes.
- `.agents/skills/ui-ux-pro-max/SKILL.md`: Kept playlist/segment I/O on `@IoDispatcher` and MP4 remuxing on `@DefaultDispatcher`.
- `.agents/skills/unslop/SKILL.md`: Used rolling-digit tabular numerals for live segment progress and speeds.

### Files added
- `app/src/main/java/com/mizan/bulldm/engine/hls/M3u8Parser.kt`
- `app/src/main/java/com/mizan/bulldm/engine/hls/TsToMp4Remuxer.kt`
- `app/src/main/java/com/mizan/bulldm/engine/hls/HlsDownloader.kt`
- `app/schemas/com.mizan.bulldm.core.database.BullDatabase/3.json`

### Files changed
- `app/build.gradle.kts`
- `app/src/main/res/values/strings.xml`
- `app/src/main/java/com/mizan/bulldm/core/model/DownloadTask.kt`
- `app/src/main/java/com/mizan/bulldm/core/model/LiveProgress.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/DownloadEntity.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/DownloadDao.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/BullDatabase.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/Migrations.kt`
- `app/src/main/java/com/mizan/bulldm/core/storage/StorageManager.kt`
- `app/src/main/java/com/mizan/bulldm/data/DownloadRepository.kt`
- `app/src/main/java/com/mizan/bulldm/data/DownloadController.kt`
- `app/src/main/java/com/mizan/bulldm/engine/DownloadScheduler.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadViewModel.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadSheet.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadListItem.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/details/DetailsScreen.kt`

### Library versions
- No new libraries added in Phase 6 (uses Android platform `MediaExtractor`, `MediaMuxer`, and `javax.crypto`).

### Deviations from the spec
- None.

### Lint warnings left and why
- `OldTargetApi` (1), `AndroidGradlePluginVersion` (1), `GradleDependency` (1), `NewerVersionAvailable` (7): `targetSdk` is pinned to `36`, Kotlin is pinned to `2.4.20`, `compose-bom` `2026.09.00` is the latest BOM supporting `compileSdk = 37` (`37.0`), and `libtorrent4j` is pinned to `2.1.0-37`.
- `UnusedAttribute` (1): `android:enableOnBackInvokedCallback="true"` in `AndroidManifest.xml` (API 33+ attribute).
- `InsecureBaseConfiguration` (1): `cleartextTrafficPermitted="true"` in `network_security_config.xml` (required for HTTP downloads).
- `ObsoleteSdkInt` (1), `MonochromeLauncherIcon` (2): launcher icon resources kept untouched per Standing Order.
- `UseKtx` (13): `Uri.parse(...)` calls in `StorageManager.kt`, `TorrentEngine.kt`, and `Hashing.kt`.
- `PluralsCandidate` (3): `<done> of <total> segments` string formatting in `strings.xml`.
- `ModifierParameter` (1): `sharedModifier` helper parameter placement in `DetailsScreen.kt`.
- `UnusedResources` (1): `details_checksum_mismatch` / placeholder resource.

### Known issues
- None.

### Spec concerns
- None.


### Phase 6 fixes
- Added an early storage space check in `HlsDownloader` before downloading segments using 3x the estimated playlist size (from byte ranges or `HEAD` Content-Length of the first segments), failing with `R.string.error_not_enough_space` when insufficient while keeping the existing final check.

## Phase 7 — Final polish and release configuration

### Summary
Completed the final polish pass and release configuration, bumping `versionName` to `1.0.0` (`versionCode = 8`). Audited every screen and component against sections 5.1–5.4 and all `.agents/` skills: confirmed all 12 motion items in 5.3 respect `LocalReduceMotion`, verified Compact/Medium/Expanded width layouts (`ListDetailPaneScaffold` on Expanded, `widthIn(max = 720.dp)` on Settings/About, `ModalBottomSheet` vs 560 dp Dialog on Add), and updated `AddDownloadSheet` to use a full-height scrollable layout with `Dimens.Space8` spacing on Compact height. Added the `"Battery optimization"` row in `SettingsScreen` opening `Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` without declaring `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, configured `keystore.properties` release signing in `app/build.gradle.kts` (producing an unsigned APK when missing, with minify/shrinking off and no ABI splits), removed unused `ic_sort.xml`, and wrote the complete `README.md`.

### Skills applied
- `.agents/skills/antislop/SKILL.md`: Audited all screens for quiet chrome, single-accent progress/status highlights, and zero generic template patterns.
- `.agents/skills/antislop-code/SKILL.md`: Verified comments across the codebase explain non-obvious constraints only.
- `.agents/skills/antislop-copywriting/SKILL.md`: Audited all strings in `strings.xml` and `README.md` for spec wording and plain clarity.
- `.agents/skills/antislop-human/SKILL.md`: Verified 48 dp touch targets, semantic merging, content descriptions, and `LocalReduceMotion` fallbacks across all screens.
- `.agents/skills/antislop-layoutmobile/SKILL.md`: Verified responsive reflow across Compact, Medium, and Expanded widths plus Compact height (`AddDownloadSheet` full-height scrollable layout and `DownloadsScreen` pinned small top bar).
- `.agents/skills/antislop-ui/SKILL.md`: Verified consistent surface hierarchy, tabular numerals, and typography across all screens.
- `.agents/skills/antislop-pixel/SKILL.md`: Not applied (no reference website, screenshot, or recording).
- `.agents/skills/banner-design/SKILL.md`: Not applied (no banner deliverable).
- `.agents/skills/brand/SKILL.md`: Preserved warm terracotta/umber/olive palette and typography.
- `.agents/skills/design/SKILL.md`: Not applied (no logo/CIP/slides/social deliverable; Standing Order forbids logos).
- `.agents/skills/design-system/SKILL.md`: Confirmed all spacing, shapes, colors, and motion specs use `ui/theme/` tokens.
- `.agents/skills/karpathy-guidelines/SKILL.md`: Removed unused `ic_sort.xml` resource and kept Phase 7 changes strictly within spec.
- `.agents/skills/logo-design/SKILL.md`: Not applied (Standing Order "No logo").
- `.agents/skills/slides/SKILL.md`: Not applied (no presentation).
- `.agents/skills/ui-styling/SKILL.md`: Confirmed light/dark parity and dynamic color handling across all screens.
- `.agents/skills/ui-ux-pro-max/SKILL.md`: Confirmed unidirectional `StateFlow` + `Channel` events and dispatcher isolation throughout.
- `.agents/skills/unslop/SKILL.md`: Confirmed zero decorative bloat or unstyled template defaults remain.

### Files added
- None.

### Files changed
- `app/build.gradle.kts`
- `app/src/main/res/values/strings.xml`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadSheet.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsPreviews.kt`
- `README.md`

### Files removed
- `app/src/main/res/drawable/ic_sort.xml`

### Library versions
- No new libraries added in Phase 7 (all pinned versions unchanged).

### Deviations from the spec
- None.

### Lint warnings left and why
- `OldTargetApi` (1), `AndroidGradlePluginVersion` (1), `GradleDependency` (1), `NewerVersionAvailable` (7): `targetSdk` is pinned to `36`, Kotlin is pinned to `2.4.20`, `compose-bom` `2026.09.00` is the latest BOM supporting `compileSdk = 37` (`37.0`), and `libtorrent4j` is pinned to `2.1.0-37`.
- `UnusedAttribute` (1): `android:enableOnBackInvokedCallback="true"` in `AndroidManifest.xml` (API 33+ attribute).
- `InsecureBaseConfiguration` (1): `cleartextTrafficPermitted="true"` in `network_security_config.xml` (required for HTTP downloads).
- `ObsoleteSdkInt` (1), `MonochromeLauncherIcon` (2): launcher icon resources kept untouched per Standing Order.
- `UseKtx` (13): `Uri.parse(...)` calls in `StorageManager.kt`, `TorrentEngine.kt`, and `Hashing.kt`.
- `PluralsCandidate` (3): `<done> of <total> segments` string formatting in `strings.xml`.
- `ModifierParameter` (2): `sharedModifier` helper parameter placement in `DetailsScreen.kt` and `verticalSpacing` parameter placement in `AddDownloadSheet.kt`.

### Known issues
- None.

### Spec concerns
- None.


### Final fixes
- Set `android:allowBackup="false"` in `AndroidManifest.xml` with `backup_rules.xml` and `data_extraction_rules.xml` excluding all domains so no app data is backed up.
- Unified `ActiveDownloadState` creation in `DownloadScheduler.scheduleNext()` using `CoroutineStart.LAZY` so `runDownload` and `activeDownloads` reference the exact same state instance.
- Updated `TorrentEngine.readBytesFromUri()` to `suspend` and wrapped HTTP(S) `.torrent` fetches in `withTimeoutOrNull(30_000L)` with `awaitCancellation()` call cancellation.
- Added SIL OFL 1.1 license files (`OFL-PlusJakartaSans.txt` and `OFL-IBMPlexSans.txt`) under `app/src/main/assets/licenses/` and made both font entries clickable in `AboutScreen` to display their full license text.

### Network fixes
- Replaced stale whole-row `repository.update(...)` calls in `HttpDownloader`, `HlsDownloader`, and `TorrentEngine` with targeted `DownloadDao` / `DownloadRepository` updates so `status` is never overwritten from a stale `DownloadTask` snapshot.
- Updated `DownloadScheduler` so a `NetworkLost` outcome immediately checks `connectivityObserver.isNetworkAvailable(wifiOnlySetting)` and, if available, waits 3 seconds before requeuing (`QUEUED`) and calling `kick()`; added a 15-second periodic watcher while any download is waiting (`WAITING_NETWORK` / `WAITING_WIFI`) that stops once nothing is waiting.
- Added `ConnectivityObserver.awaitNetworkAvailable` (polling up to 20 seconds) and updated `SegmentWorker` and `HlsDownloader` HTTP retry loops so transient `IOException` / early-EOF while offline wait up to 20 seconds for connectivity without counting against retry attempts or turning a network switch into `FAILED`.

### Show in folder
- Added a "Show in folder" action (`R.drawable.ic_folder`) for `COMPLETED` downloads whose output file still exists, in the downloads list item menu, the Details screen actions row, and the "Download complete" notification (via `NotificationActionReceiver`).
- Opens `DocumentsContract` directory URI (`primary:Download/Bull DM` for MediaStore/legacy with fallback to `DownloadManager.ACTION_VIEW_DOWNLOADS`, or the saved SAF tree document URI for `SAF_TREE`), and shows "No file manager found" snackbar if no handler exists.

## Update 1.1 — Phase 0 — Make sure the earlier fixes are in

### Summary
Audited all three Phase 0 items against the existing codebase and confirmed each is already present:
- **0.1 Status stuck on "Connecting"**: already present (`HttpDownloader`, `HlsDownloader`, and `TorrentEngine` use targeted `DownloadDao` / `DownloadRepository` updates and never overwrite `status` from stale task copies).
- **0.2 Network switch must not stop a download**: already present (`DownloadScheduler` checks connectivity immediately on `NetworkLost` with a 3-second requeue delay and runs a 15-second periodic watcher while downloads wait; `SegmentWorker` and `HlsDownloader` wait up to 20 seconds via `ConnectivityObserver.awaitNetworkAvailable` on offline `IOException` / early-EOF without counting against retry attempts).
- **0.3 "Show in folder" for completed downloads**: already present in the downloads list item menu, Details actions row, and "Download complete" notification (`NotificationActionReceiver`), gated on `COMPLETED` downloads whose output file still exists, with `DocumentsContract` directory URIs, `DownloadManager.ACTION_VIEW_DOWNLOADS` fallback, SAF tree support, and the "No file manager found" snackbar.

### Skills applied
- `.agents/skills/antislop/SKILL.md`: Verified no unstyled defaults or decorative bloat in the audited Phase 0 UI.
- `.agents/skills/antislop-code/SKILL.md`: Confirmed comments explain non-obvious constraints only without narration.
- `.agents/skills/antislop-copywriting/SKILL.md`: Verified plain, clear user-facing strings in `strings.xml`.
- `.agents/skills/antislop-human/SKILL.md`: Verified 48 dp touch targets, content descriptions, and contrast on the audited actions.
- `.agents/skills/antislop-layoutmobile/SKILL.md`: Confirmed adaptive action layout in list menus and Details `FlowRow`.
- `.agents/skills/antislop-pixel/SKILL.md`: Not applied (no reference website, screenshot, or recording provided).
- `.agents/skills/antislop-ui/SKILL.md`: Verified consistent M3 action styling and token usage.
- `.agents/skills/banner-design/SKILL.md`: Not applied (no banner deliverable in Phase 0).
- `.agents/skills/brand/SKILL.md`: Confirmed consistent product naming and visual identity.
- `.agents/skills/design/SKILL.md`: Not applied (no logo, CIP, or slide deliverable; Standing Order prohibits logo edits).
- `.agents/skills/design-system/SKILL.md`: Confirmed theme tokens are used consistently across audited components.
- `.agents/skills/karpathy-guidelines/SKILL.md`: Left all already-present code untouched per Phase 0 instructions.
- `.agents/skills/logo-design/SKILL.md`: Not applied (Standing Order prohibits logo edits).
- `.agents/skills/slides/SKILL.md`: Not applied (no presentation in Phase 0).
- `.agents/skills/ui-styling/SKILL.md`: Verified dark/light parity and consistent button/menu styling.
- `.agents/skills/ui-ux-pro-max/SKILL.md`: Verified unidirectional `StateFlow` + `Channel` events and `@IoDispatcher` file-existence checks.
- `.agents/skills/unslop/SKILL.md`: Confirmed quiet chrome and restrained iconography.

### Files added
- None (all Phase 0 items were already present).

### Files changed
- `docs/PROGRESS.md`

### Library versions
- No library changes.

### Deviations from the spec
- None.

### Lint warnings left and why
- Same baseline warnings as v1.0.0 (`OldTargetApi`, `AndroidGradlePluginVersion`, `GradleDependency`, `NewerVersionAvailable`, `UnusedAttribute`, `InsecureBaseConfiguration`, `ObsoleteSdkInt`, `MonochromeLauncherIcon`, `UseKtx`, `PluralsCandidate`, `ModifierParameter`); zero lint errors and zero new warnings introduced.

### Phase 1 fixes
- Marked `UNREACHABLE` batch links unchecked by default; if checked manually, they are re-probed at add time via `urlProbe.probe` and fall back to unknown size with 1 connection when unreachable.
- Disabled the batch Download button while any checked link is `CHECKING` and added an inline `"Checking links… (%1$d left)"` indicator.

## Update 1.1 — Phase 2 — Accent colours and translations

### Summary
Added six selectable accent palettes (Terracotta, Blue, Green, Violet, Rose, Slate) with full light and dark Material 3 colour schemes in `Color.kt`, persisted in `SettingsRepository` (`AccentColor`) so picking a swatch disables dynamic colour and toggling dynamic colour overrides the swatch, with animated theme transitions via `animateColorAsState` respecting `LocalReduceMotion`. Added an animated "Accent colour" swatch row and an Android 13+ "Language" row (`Settings.ACTION_APP_LOCALE_SETTINGS`) in `SettingsScreen`. Translated all strings and plurals into 12 additional languages (`hi`, `bn`, `es`, `fr`, `de`, `pt-rBR`, `in`, `tr`, `ru`, `ar`, `ja`, `zh-rCN`), added `res/xml/locales_config.xml` and `android:localeConfig`, localized `Formatters.formatBytes` integer output, and made `RollingText` and `BullProgressBar` RTL-aware.

### Skills applied
- `.agents/skills/antislop/SKILL.md`: Built six cohesive, domain-appropriate palettes with restrained surface tinting and clear hierarchy.
- `.agents/skills/antislop-code/SKILL.md`: Kept comments concise and omitted redundant narration.
- `.agents/skills/antislop-copywriting/SKILL.md`: Translated strings naturally across all 13 locales while preserving protocol names, units, and placeholders.
- `.agents/skills/antislop-human/SKILL.md`: Verified ≥ 4.5:1 text contrast on all six palettes, 48 dp swatch touch targets, and `Role.RadioButton` / `selected` semantics.
- `.agents/skills/antislop-layoutmobile/SKILL.md`: Used `FlowRow` for accent swatches and verified wrapping for longer German/Russian labels.
- `.agents/skills/antislop-pixel/SKILL.md`: Not applied (no reference website, screenshot, or recording provided).
- `.agents/skills/antislop-ui/SKILL.md`: Animated swatch selection rings and theme transitions cleanly without decorative bloat.
- `.agents/skills/banner-design/SKILL.md`: Not applied (no banner deliverable).
- `.agents/skills/brand/SKILL.md`: Kept Terracotta as the default palette and consistent Bull DM naming across all locales.
- `.agents/skills/design/SKILL.md`: Not applied (no logo, CIP, or slide deliverable).
- `.agents/skills/design-system/SKILL.md`: Defined all six light/dark schemes in `Color.kt` and reused `BullMotion` and `Dimens` tokens.
- `.agents/skills/karpathy-guidelines/SKILL.md`: Kept changes scoped to accent colours, 12 translations, locale config, and RTL/locale fixes.
- `.agents/skills/logo-design/SKILL.md`: Not applied (Standing Order prohibits logo edits).
- `.agents/skills/slides/SKILL.md`: Not applied (no HTML presentation).
- `.agents/skills/ui-styling/SKILL.md`: Ensured light/dark parity across all six accent palettes and dynamic colour toggling.
- `.agents/skills/ui-ux-pro-max/SKILL.md`: Audited RTL progress bar fill direction and RTL/non-Latin digit safety in `RollingText`.
- `.agents/skills/unslop/SKILL.md`: Kept swatches clean with a single animated selection ring and quiet surface chrome.

### Files added
- `app/src/main/res/xml/locales_config.xml`
- `app/src/main/res/values-ar/strings.xml`
- `app/src/main/res/values-bn/strings.xml`
- `app/src/main/res/values-de/strings.xml`
- `app/src/main/res/values-es/strings.xml`
- `app/src/main/res/values-fr/strings.xml`
- `app/src/main/res/values-hi/strings.xml`
- `app/src/main/res/values-in/strings.xml`
- `app/src/main/res/values-ja/strings.xml`
- `app/src/main/res/values-pt-rBR/strings.xml`
- `app/src/main/res/values-ru/strings.xml`
- `app/src/main/res/values-tr/strings.xml`
- `app/src/main/res/values-zh-rCN/strings.xml`

### Files changed
- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/mizan/bulldm/MainActivity.kt`
- `app/src/main/java/com/mizan/bulldm/core/datastore/SettingsRepository.kt`
- `app/src/main/java/com/mizan/bulldm/core/model/AppSettings.kt`
- `app/src/main/java/com/mizan/bulldm/core/model/Enums.kt`
- `app/src/main/java/com/mizan/bulldm/core/util/Formatters.kt`
- `app/src/main/java/com/mizan/bulldm/ui/components/MotionComponents.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsPreviews.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsViewModel.kt`
- `app/src/main/java/com/mizan/bulldm/ui/theme/Color.kt`
- `app/src/main/java/com/mizan/bulldm/ui/theme/Theme.kt`
- `app/src/main/res/values/strings.xml`
- `docs/PROGRESS.md`

### Library versions
- No library changes.

### Deviations from the spec
- None.

### Lint warnings left and why
- Same baseline warnings as v1.0.0 (`OldTargetApi`, `AndroidGradlePluginVersion`, `GradleDependency`, `NewerVersionAvailable`, `UnusedAttribute`, `InsecureBaseConfiguration`, `ObsoleteSdkInt`, `MonochromeLauncherIcon`, `UseKtx`, `PluralsCandidate`, `ModifierParameter`); zero lint errors, zero missing translations, and zero missing plural quantities.

### Phase 0 fixes
- Updated the "Show in folder" notification action in `NotificationHelper` to use `PendingIntent.getActivity` (`FLAG_IMMUTABLE`) directly with the primary folder intent and removed `ACTION_SHOW_IN_FOLDER` from `NotificationActionReceiver`.
- Cached `storageManager.outputExists` results per download ID and `destinationUri` in `DownloadsViewModel`, refreshing only when completed items change or on `ON_START` lifecycle events so progress ticks trigger zero storage queries.

## Update 1.1 — Phase 1 — Batch links and 32 connections

### Summary
Raised the maximum connections per download from 16 to 32 across `SegmentPlanner`, `SettingsRepository`, `DownloadController`, `HttpDownloader`, `HttpClientFactory` (dispatcher `maxRequests = 128`, `maxRequestsPerHost = 32`, `ConnectionPool(64, 5, TimeUnit.MINUTES)`), `SettingsScreen`, and `AddDownloadSheet`/`AddDownloadViewModel`, while keeping the default at 8 and the 1 MiB minimum segment size. Added a "Single" / "Multiple" segmented mode switch to `AddDownloadSheet` with multi-line link pasting, `OpenDocument` `.txt` import (capped at 1 MiB), line parsing (comment/blank filtering, deduplication, `.torrent` URL hint, 200-link cap, duplicate detection), concurrent `UrlProbe` resolution capped at 4 via `Semaphore(4)` (cancelled on sheet close), Select all / Select none, shared folder/connections/start-now options, and a rolling-digit `Download N files` button that enqueues checked links in order.

### Skills applied
- `.agents/skills/antislop/SKILL.md`: Kept the batch UI within the existing design read with quiet surfaces and clear hierarchy.
- `.agents/skills/antislop-code/SKILL.md`: Added zero narration comments; extracted shared `SaveLocationSection` and `ConnectionsSliderSection` composables.
- `.agents/skills/antislop-copywriting/SKILL.md`: Used plain, direct labels and `<plurals>` resources for batch counts and summaries.
- `.agents/skills/antislop-human/SKILL.md`: Enforced 48 dp minimum touch targets, `semantics(mergeDescendants = true)` on batch rows, and high-contrast error states.
- `.agents/skills/antislop-layoutmobile/SKILL.md`: Bounded the batch list height and preserved `imePadding()` + vertical scrolling across Compact, Medium, and Expanded sizes.
- `.agents/skills/antislop-pixel/SKILL.md`: Not applied (no reference website, screenshot, or recording provided).
- `.agents/skills/antislop-ui/SKILL.md`: Reused Material 3 `SingleChoiceSegmentedButtonRow`, `Switch`, and `surfaceContainerLow` matching existing sheets.
- `.agents/skills/banner-design/SKILL.md`: Not applied (no banner deliverable).
- `.agents/skills/brand/SKILL.md`: Preserved Bull DM's warm-industrial tone and terminology.
- `.agents/skills/design/SKILL.md`: Not applied (no logo, CIP, or slide deliverable).
- `.agents/skills/design-system/SKILL.md`: Used only `Dimens`, `BullMotion`, and `MaterialTheme` tokens.
- `.agents/skills/karpathy-guidelines/SKILL.md`: Kept changes focused on 32 connections and batch link import without altering unrelated screens.
- `.agents/skills/logo-design/SKILL.md`: Not applied (Standing Order prohibits logo edits).
- `.agents/skills/slides/SKILL.md`: Not applied (no HTML presentation).
- `.agents/skills/ui-styling/SKILL.md`: Maintained light/dark parity and tabular numerals on counts and file sizes.
- `.agents/skills/ui-ux-pro-max/SKILL.md`: Used `Semaphore(4)` on `@IoDispatcher` with automatic cancellation on sheet reset/clear and `RollingText` for the batch count button.
- `.agents/skills/unslop/SKILL.md`: Avoided decorative badges or extra chrome in the batch link list.

### Files added
- None.

### Files changed
- `app/src/main/java/com/mizan/bulldm/core/network/HttpClientFactory.kt`
- `app/src/main/java/com/mizan/bulldm/core/datastore/SettingsRepository.kt`
- `app/src/main/java/com/mizan/bulldm/engine/http/SegmentPlanner.kt`
- `app/src/main/java/com/mizan/bulldm/engine/http/HttpDownloader.kt`
- `app/src/main/java/com/mizan/bulldm/data/DownloadController.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadViewModel.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadSheet.kt`
- `app/src/main/res/values/strings.xml`
- `docs/PROGRESS.md`

### Library versions
- No library changes.

### Deviations from the spec
- None.

### Lint warnings left and why
- Same baseline warnings as v1.0.0 (`OldTargetApi`, `AndroidGradlePluginVersion`, `GradleDependency`, `NewerVersionAvailable`, `UnusedAttribute`, `InsecureBaseConfiguration`, `ObsoleteSdkInt`, `MonochromeLauncherIcon`, `UseKtx`, `PluralsCandidate`, `ModifierParameter`); zero lint errors and zero new warnings introduced.

### Phase 1 fixes
- Marked `UNREACHABLE` batch links unchecked by default; if checked manually, they are re-probed at add time via `urlProbe.probe` and fall back to unknown size with 1 connection when unreachable.
- Disabled the batch Download button while any checked link is `CHECKING` and added an inline `"Checking links… (%1$d left)"` indicator.

## Update 1.1 — Phase 2 — Accent colours and translations

### Summary
Added six selectable accent palettes (Terracotta, Blue, Green, Violet, Rose, Slate) with full light and dark Material 3 colour schemes in `Color.kt`, persisted in `SettingsRepository` (`AccentColor`) so picking a swatch disables dynamic colour and toggling dynamic colour overrides the swatch, with animated theme transitions via `animateColorAsState` respecting `LocalReduceMotion`. Added an animated "Accent colour" swatch row and an Android 13+ "Language" row (`Settings.ACTION_APP_LOCALE_SETTINGS`) in `SettingsScreen`. Translated all strings and plurals into 12 additional languages (`hi`, `bn`, `es`, `fr`, `de`, `pt-rBR`, `in`, `tr`, `ru`, `ar`, `ja`, `zh-rCN`), added `res/xml/locales_config.xml` and `android:localeConfig`, localized `Formatters.formatBytes` integer output, and made `RollingText` and `BullProgressBar` RTL-aware.

### Skills applied
- `.agents/skills/antislop/SKILL.md`: Built six cohesive, domain-appropriate palettes with restrained surface tinting and clear hierarchy.
- `.agents/skills/antislop-code/SKILL.md`: Kept comments concise and omitted redundant narration.
- `.agents/skills/antislop-copywriting/SKILL.md`: Translated strings naturally across all 13 locales while preserving protocol names, units, and placeholders.
- `.agents/skills/antislop-human/SKILL.md`: Verified ≥ 4.5:1 text contrast on all six palettes, 48 dp swatch touch targets, and `Role.RadioButton` / `selected` semantics.
- `.agents/skills/antislop-layoutmobile/SKILL.md`: Used `FlowRow` for accent swatches and verified wrapping for longer German/Russian labels.
- `.agents/skills/antislop-pixel/SKILL.md`: Not applied (no reference website, screenshot, or recording provided).
- `.agents/skills/antislop-ui/SKILL.md`: Animated swatch selection rings and theme transitions cleanly without decorative bloat.
- `.agents/skills/banner-design/SKILL.md`: Not applied (no banner deliverable).
- `.agents/skills/brand/SKILL.md`: Kept Terracotta as the default palette and consistent Bull DM naming across all locales.
- `.agents/skills/design/SKILL.md`: Not applied (no logo, CIP, or slide deliverable).
- `.agents/skills/design-system/SKILL.md`: Defined all six light/dark schemes in `Color.kt` and reused `BullMotion` and `Dimens` tokens.
- `.agents/skills/karpathy-guidelines/SKILL.md`: Kept changes scoped to accent colours, 12 translations, locale config, and RTL/locale fixes.
- `.agents/skills/logo-design/SKILL.md`: Not applied (Standing Order prohibits logo edits).
- `.agents/skills/slides/SKILL.md`: Not applied (no HTML presentation).
- `.agents/skills/ui-styling/SKILL.md`: Ensured light/dark parity across all six accent palettes and dynamic colour toggling.
- `.agents/skills/ui-ux-pro-max/SKILL.md`: Audited RTL progress bar fill direction and RTL/non-Latin digit safety in `RollingText`.
- `.agents/skills/unslop/SKILL.md`: Kept swatches clean with a single animated selection ring and quiet surface chrome.

### Files added
- `app/src/main/res/xml/locales_config.xml`
- `app/src/main/res/values-ar/strings.xml`
- `app/src/main/res/values-bn/strings.xml`
- `app/src/main/res/values-de/strings.xml`
- `app/src/main/res/values-es/strings.xml`
- `app/src/main/res/values-fr/strings.xml`
- `app/src/main/res/values-hi/strings.xml`
- `app/src/main/res/values-in/strings.xml`
- `app/src/main/res/values-ja/strings.xml`
- `app/src/main/res/values-pt-rBR/strings.xml`
- `app/src/main/res/values-ru/strings.xml`
- `app/src/main/res/values-tr/strings.xml`
- `app/src/main/res/values-zh-rCN/strings.xml`

### Files changed
- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/mizan/bulldm/MainActivity.kt`
- `app/src/main/java/com/mizan/bulldm/core/datastore/SettingsRepository.kt`
- `app/src/main/java/com/mizan/bulldm/core/model/AppSettings.kt`
- `app/src/main/java/com/mizan/bulldm/core/model/Enums.kt`
- `app/src/main/java/com/mizan/bulldm/core/util/Formatters.kt`
- `app/src/main/java/com/mizan/bulldm/ui/components/MotionComponents.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsPreviews.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsViewModel.kt`
- `app/src/main/java/com/mizan/bulldm/ui/theme/Color.kt`
- `app/src/main/java/com/mizan/bulldm/ui/theme/Theme.kt`
- `app/src/main/res/values/strings.xml`
- `docs/PROGRESS.md`

### Library versions
- No library changes.

### Deviations from the spec
- None.

### Lint warnings left and why
- Same baseline warnings as v1.0.0 (`OldTargetApi`, `AndroidGradlePluginVersion`, `GradleDependency`, `NewerVersionAvailable`, `UnusedAttribute`, `InsecureBaseConfiguration`, `ObsoleteSdkInt`, `MonochromeLauncherIcon`, `UseKtx`, `PluralsCandidate`, `ModifierParameter`); zero lint errors, zero missing translations, and zero missing plural quantities.

## Update 1.1 — Phase 3 — Scheduled downloads

### Summary
Implemented scheduled downloads with a recurring daily time window and optional speed limit / Wi-Fi-only overrides. Added `DownloadStatus.SCHEDULED` and `startedBySchedule` on `DownloadEntity`/`DownloadTask` with Room `MIGRATION_3_4` (`BullDatabase` version 4 and exported schema `4.json`). Added schedule preferences to `AppSettings` and `SettingsRepository`, `ScheduleWindowCalculator` for cross-midnight and per-day window evaluation, `ScheduleAlarmManager` (`AlarmManager` with `SCHEDULE_EXACT_ALARM` support and inexact fallback), and `ScheduleAlarmReceiver` (handling window start/end, time/timezone changes, and a foreground-service fallback notification `"Downloads are ready — tap to start"`). Updated `BootReceiver`, `DownloadScheduler`, `DownloadController`, and `MainActivity` to start/pause scheduled tasks cleanly across launches and reboots. Added `ScheduleScreen` (time pickers, switches, locale-ordered day chips, window speed-limit dialog, exact-alarm permission prompt, and animated `"Next:"` status), Settings `"Schedule"` summary row, `"Start"` (`Now` / `When the schedule starts`) controls in `AddDownloadSheet` for both Single and Multiple modes, the `Scheduled` tab and `"Start now"` actions in `DownloadsScreen` and `DetailsScreen`, and all 31 new strings across `values/strings.xml` and all 12 localized `strings.xml` files.

### Skills applied
- `.agents/skills/antislop/SKILL.md`: Kept `ScheduleScreen` and `"Start"` controls clean and restrained inside existing Material 3 surfaces.
- `.agents/skills/antislop-code/SKILL.md`: Kept comments concise and focused on non-obvious alarm/FGS fallback and schedule-window boundaries.
- `.agents/skills/antislop-copywriting/SKILL.md`: Added clear, concise schedule copy and translated all 31 new strings across all 13 locales.
- `.agents/skills/antislop-human/SKILL.md`: Preserved 48 dp minimum touch targets on day chips, time rows, switches, and `"Start now"` actions, and used `LocalLocale.current.platformLocale` for observable locale formatting.
- `.agents/skills/antislop-layoutmobile/SKILL.md`: Used `PrimaryScrollableTabRow` for the 5 status tabs and `FlowRow` for day-of-week chips across all screen widths.
- `.agents/skills/antislop-pixel/SKILL.md`: Not applied (no reference website, screenshot, or recording provided).
- `.agents/skills/antislop-ui/SKILL.md`: Animated the `"Next:"` schedule summary line with `AnimatedContent` and respected `LocalReduceMotion`.
- `.agents/skills/banner-design/SKILL.md`: Not applied (no banner deliverable).
- `.agents/skills/brand/SKILL.md`: Preserved Bull DM's colour system, typography, and plain language.
- `.agents/skills/design/SKILL.md`: Not applied (no logo, CIP, or slide deliverable).
- `.agents/skills/design-system/SKILL.md`: Reused `Dimens` and `BullMotion` tokens across `ScheduleScreen` and `AddDownloadSheet`.
- `.agents/skills/karpathy-guidelines/SKILL.md`: Implemented Phase 3 scheduled downloads only without starting Phase 4.
- `.agents/skills/logo-design/SKILL.md`: Not applied (Standing Order prohibits logo edits).
- `.agents/skills/slides/SKILL.md`: Not applied (no HTML presentation).
- `.agents/skills/ui-styling/SKILL.md`: Maintained consistent light/dark contrast across time pickers, day chips, and scheduled status indicators.
- `.agents/skills/ui-ux-pro-max/SKILL.md`: Handled Android 12+ foreground-service background-start restrictions cleanly with `notifyScheduledReady()` fallback.
- `.agents/skills/unslop/SKILL.md`: Kept `ScheduleScreen` structured as a clean settings-style list without decorative clutter.

### Files added
- `app/schemas/com.mizan.bulldm.core.database.BullDatabase/4.json`
- `app/src/main/java/com/mizan/bulldm/engine/ScheduleWindowCalculator.kt`
- `app/src/main/java/com/mizan/bulldm/service/ScheduleAlarmManager.kt`
- `app/src/main/java/com/mizan/bulldm/service/ScheduleAlarmReceiver.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/schedule/SchedulePreviews.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/schedule/ScheduleScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/schedule/ScheduleUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/schedule/ScheduleViewModel.kt`

### Files changed
- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/mizan/bulldm/MainActivity.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/BullDatabase.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/DownloadDao.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/DownloadEntity.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/Migrations.kt`
- `app/src/main/java/com/mizan/bulldm/core/datastore/SettingsRepository.kt`
- `app/src/main/java/com/mizan/bulldm/core/model/AppSettings.kt`
- `app/src/main/java/com/mizan/bulldm/core/model/DownloadTask.kt`
- `app/src/main/java/com/mizan/bulldm/core/model/Enums.kt`
- `app/src/main/java/com/mizan/bulldm/data/DownloadController.kt`
- `app/src/main/java/com/mizan/bulldm/data/DownloadRepository.kt`
- `app/src/main/java/com/mizan/bulldm/engine/DownloadScheduler.kt`
- `app/src/main/java/com/mizan/bulldm/service/BootReceiver.kt`
- `app/src/main/java/com/mizan/bulldm/service/NotificationHelper.kt`
- `app/src/main/java/com/mizan/bulldm/ui/components/StatusChip.kt`
- `app/src/main/java/com/mizan/bulldm/ui/navigation/BullNavHost.kt`
- `app/src/main/java/com/mizan/bulldm/ui/navigation/Routes.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadSheet.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadViewModel.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/details/DetailsPreviews.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/details/DetailsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/details/DetailsViewModel.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadListItem.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadsPreviews.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadsUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadsViewModel.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsPreviews.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsViewModel.kt`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values-{ar,bn,de,es,fr,hi,in,ja,pt-rBR,ru,tr,zh-rCN}/strings.xml`
- `docs/PROGRESS.md`

### Library versions
- No library changes.

### Deviations from the spec
- None.

### Lint warnings left and why
- Same baseline warnings as earlier phases (`OldTargetApi`, `AndroidGradlePluginVersion`, `GradleDependency`, `NewerVersionAvailable`, `UnusedAttribute`, `InsecureBaseConfiguration`, `ObsoleteSdkInt`, `MonochromeLauncherIcon`, `UseKtx`, `PluralsCandidate`, `ModifierParameter`, `EmptySuperCall`); zero lint errors, zero missing translations, and zero missing plural quantities.

### Phase 3 fixes
- Registered `ScheduleAlarmReceiver` for `AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` in `AndroidManifest.xml` to re-arm alarms when exact-alarm access changes.
- Moved `scheduleAlarmManager.rearmAlarms()` to `MainActivity.onStart()` and also triggered `rearmAlarms()` from `ScheduleViewModel.refreshExactAlarmPermission()` on `ON_RESUME`.

## Update 1.1 — Phase 4 — Server connection limits

### Summary
Implemented per-host adaptive connection limits so Bull DM detects server throttling and remembers host limits across downloads. Added `HostLimitEntity` (`host_limits` table with lowercase host primary key, `maxConnections`, `updatedAt`), `HostLimitDao`, Room `MIGRATION_4_5` (`BullDatabase` version 5 and exported schema `5.json`), and `DownloadDao.updateConnections`. Updated `SegmentWorker` and `HttpDownloader` to detect HTTP 429, HTTP 503 (honouring `Retry-After` capped at 60 s), HTTP 403 after earlier healthy connections in the same download, and immediate `IOException` resets/refusals while other connections are healthy; lower active connections to the healthy count (min 1); cancel surplus workers cleanly without losing bytes or double-writing; persist the learned limit; and keep full segment and total-size verification intact. Updated `DownloadController.addHttpDownload` and `HttpDownloader` to cap planned connections to `min(userSetting, savedLimit)` and probe `limit + 1` (up to user setting) once when a saved limit is older than 7 days. Added the connection-limit note in `DetailsScreen` and `"Reset learned server limits"` with a confirmation dialog in `SettingsScreen`, with all new strings and plurals across `values/strings.xml` and all 12 localized `strings.xml` files.

### Skills applied
- `.agents/skills/antislop/SKILL.md`: Added the Details connection-limit note and Settings reset row using quiet Material 3 surfaces.
- `.agents/skills/antislop-code/SKILL.md`: Kept comments concise and focused on non-obvious concurrency/surplus-cancellation behavior.
- `.agents/skills/antislop-copywriting/SKILL.md`: Used calm, clear copy and proper plural forms across all 13 locales.
- `.agents/skills/antislop-human/SKILL.md`: Preserved 48 dp minimum touch targets on the Settings reset row and dialog buttons.
- `.agents/skills/antislop-layoutmobile/SKILL.md`: Verified the Details note and Settings reset row wrap cleanly across compact and expanded widths.
- `.agents/skills/antislop-pixel/SKILL.md`: Not applied (no reference website, screenshot, or recording provided).
- `.agents/skills/antislop-ui/SKILL.md`: Integrated the Details note and Settings reset row into existing surface hierarchy without clutter.
- `.agents/skills/banner-design/SKILL.md`: Not applied (no banner deliverable).
- `.agents/skills/brand/SKILL.md`: Preserved Bull DM naming and consistent calm tone across all locales.
- `.agents/skills/design/SKILL.md`: Not applied (no logo, CIP, or slide deliverable).
- `.agents/skills/design-system/SKILL.md`: Reused `Dimens` and `withTabularNumerals()` for connection counts.
- `.agents/skills/karpathy-guidelines/SKILL.md`: Implemented Phase 4 server connection limits only without starting Phase 5.
- `.agents/skills/logo-design/SKILL.md`: Not applied (Standing Order prohibits logo edits).
- `.agents/skills/slides/SKILL.md`: Not applied (no HTML presentation).
- `.agents/skills/ui-styling/SKILL.md`: Maintained light/dark contrast on the Details note and confirmation dialog.
- `.agents/skills/ui-ux-pro-max/SKILL.md`: Ensured surplus worker cancellation flushes written bytes before re-queuing ranges so zero bytes are lost.
- `.agents/skills/unslop/SKILL.md`: Kept the Details note and Settings reset row clean and understated.

### Files added
- `app/schemas/com.mizan.bulldm.core.database.BullDatabase/5.json`
- `app/src/main/java/com/mizan/bulldm/core/database/HostLimitDao.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/HostLimitEntity.kt`

### Files changed
- `app/src/main/java/com/mizan/bulldm/core/database/BullDatabase.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/DownloadDao.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/Migrations.kt`
- `app/src/main/java/com/mizan/bulldm/data/DownloadController.kt`
- `app/src/main/java/com/mizan/bulldm/data/DownloadRepository.kt`
- `app/src/main/java/com/mizan/bulldm/di/DatabaseModule.kt`
- `app/src/main/java/com/mizan/bulldm/engine/http/HttpDownloader.kt`
- `app/src/main/java/com/mizan/bulldm/engine/http/SegmentWorker.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/details/DetailsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/details/DetailsUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/details/DetailsViewModel.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsPreviews.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsViewModel.kt`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values-{ar,bn,de,es,fr,hi,in,ja,pt-rBR,ru,tr,zh-rCN}/strings.xml`
- `docs/PROGRESS.md`

### Library versions
- No library changes.

### Deviations from the spec
- None.

### Lint warnings left and why
- Same baseline warnings as earlier phases (`OldTargetApi`, `AndroidGradlePluginVersion`, `GradleDependency`, `NewerVersionAvailable`, `UnusedAttribute`, `InsecureBaseConfiguration`, `ObsoleteSdkInt`, `MonochromeLauncherIcon`, `UseKtx`, `PluralsCandidate`, `ModifierParameter`, `EmptySuperCall`); zero lint errors, zero missing translations, and zero missing plural quantities.

### Phase 4 fixes
- In `HttpDownloader`, waited 1500 ms (cancellable) when a `ConnectionLimited` signal arrives so in-flight connections can answer, then stepped the limit down to at most `max(healthyCount, currentMax / 2, 1)` instead of dropping directly to the active count so far, and treated a drop to `1` with zero succeeded connections as a failing server rather than a host limit.
- Kept the learned limit in memory during the download and persisted it to `host_limits` only upon verified completion with bytes flowing (discarding it on failure, cancellation, or link expiry).

## Update 1.1 — Phase 5 — Pull links from a web page

### Summary
Implemented web page link extraction in the Add screen using `org.jsoup:jsoup` (`1.18.3`, MIT). Added a third mode `"From a web page"` to `AddDownloadSheet`, `WebPageLinkExtractor` (using `OkHttpClient` with 15 s timeouts, redirects, 5 MiB HTML limit, `text/html`/`application/xhtml+xml` validation, and immediate cancel-on-coroutine-cancel), jsoup parsing (`a[href]`, `source[src]`, `video[src]`, `audio[src]`, and file `link[rel=alternate][href]` resolved against final URL / `<base href>`, keeping only `http`/`https`, deduplicated, dropping `#`, `javascript:`, and `mailto:`), `"Files only"` / `"All links"` filter chips, per-category filter chips with counts, 500-link cap with count note, visible-filter Select all / Select none, host display, and shared `UrlProbe` + batch enqueueing. Added jsoup to `gradle/libs.versions.toml`, `README.md`, and `AboutScreen.kt`, and all 11 new strings to `values/strings.xml` and all 12 localized `strings.xml` files.

### Skills applied
- `.agents/skills/antislop/SKILL.md`: Integrated `"From a web page"` cleanly into `AddDownloadSheet` using quiet Material 3 containers and filter chips.
- `.agents/skills/antislop-code/SKILL.md`: Extracted `BatchLinkItemRow` and `submitBatchItems` so Multiple and Web Page modes share row rendering and enqueue logic.
- `.agents/skills/antislop-copywriting/SKILL.md`: Used exact spec copy for `"From a web page"`, `"Find links"`, `"Files only"`, `"All links"`, and the empty/error states across all 13 locales.
- `.agents/skills/antislop-human/SKILL.md`: Maintained 48 dp touch targets on the 3-way segmented control, `"Find links"` button, checkboxes, and filter chips.
- `.agents/skills/antislop-layoutmobile/SKILL.md`: Used `FlowRow` for filter and category chips so long German/Russian labels wrap cleanly on compact screens.
- `.agents/skills/antislop-pixel/SKILL.md`: Not applied (no reference website, screenshot, or recording provided).
- `.agents/skills/antislop-ui/SKILL.md`: Reused `AnimatedContent` mode transitions respecting `LocalReduceMotion`.
- `.agents/skills/banner-design/SKILL.md`: Not applied (no banner deliverable).
- `.agents/skills/brand/SKILL.md`: Preserved Bull DM naming and consistent surface styling.
- `.agents/skills/design/SKILL.md`: Not applied (no logo, CIP, or slide deliverable).
- `.agents/skills/design-system/SKILL.md`: Reused `Dimens`, `BullMotion`, and `withTabularNumerals()` for category counts and 500-link cap text.
- `.agents/skills/karpathy-guidelines/SKILL.md`: Implemented Phase 5 web-page link extraction only without starting Phase 6.
- `.agents/skills/logo-design/SKILL.md`: Not applied (Standing Order prohibits logo edits).
- `.agents/skills/slides/SKILL.md`: Not applied (no HTML presentation).
- `.agents/skills/ui-styling/SKILL.md`: Maintained light/dark contrast on `FilterChip`, `errorContainer`, and link rows.
- `.agents/skills/ui-ux-pro-max/SKILL.md`: Cancelled in-flight page fetches and `Semaphore(4)` probes immediately on sheet reset/close.
- `.agents/skills/unslop/SKILL.md`: Kept the web-page scanner structured and uncluttered without decorative bloat.

### Files added
- `app/src/main/java/com/mizan/bulldm/core/network/WebPageLinkExtractor.kt`

### Files changed
- `README.md`
- `app/build.gradle.kts`
- `app/src/main/java/com/mizan/bulldm/core/storage/CategoryResolver.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/about/AboutScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadSheet.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadViewModel.kt`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values-{ar,bn,de,es,fr,hi,in,ja,pt-rBR,ru,tr,zh-rCN}/strings.xml`
- `docs/PROGRESS.md`
- `gradle/libs.versions.toml`

### Library versions
- `org.jsoup:jsoup`: `1.18.3` (MIT)

### Deviations from the spec
- None.

### Lint warnings left and why
- Same baseline warnings as earlier phases (`OldTargetApi`, `AndroidGradlePluginVersion`, `GradleDependency`, `NewerVersionAvailable`, `UnusedAttribute`, `InsecureBaseConfiguration`, `ObsoleteSdkInt`, `MonochromeLauncherIcon`, `UseKtx`, `PluralsCandidate`, `ModifierParameter`, `EmptySuperCall`); zero lint errors, zero missing translations, and zero missing plural quantities.

### Phase 5 fixes
- Updated `AddDownloadViewModel.submitBatchItems` so `READY` items also check `M3u8Parser.isHls(finalUrl, mimeType)` and enqueue HLS streams via `addHlsDownload` (`.mp4` output) in both Batch and Web Page modes.
- Handled `.torrent` HTTP/HTTPS links in Batch and Web Page modes by fetching/parsing with `torrentEngine.parseTorrentUri`, saving the private `.torrent` copy, and adding with all files selected (leaving `.torrent` links unchecked by default in Web Page mode and marking parse failures as unreachable).
- Unchecked items that become hidden when the Web Page filter or category filter changes, and scoped `webPageCheckedCount`, `webPageCheckingCheckedCount`, and submit to visible checked items only.

## Update 1.1 — Phase 6 — FTP and FTPS

### Summary
Implemented `ftp://` and `ftps://` download support using Apache Commons Net (`commons-net:commons-net` `3.11.1`, Apache-2.0). Added `DownloadType.FTP`, nullable `ftpUsername` and `ftpPassword` columns on `DownloadEntity`/`DownloadTask` with Room `MIGRATION_5_6` (`BullDatabase` version 6 and exported schema `6.json`), and `FtpUrlParser` to move URL-embedded credentials into those columns while stripping them from stored/displayed URLs. Built `FtpConnector` (30 s connect/socket/data timeouts, 15 s control keep-alive, binary/passive mode, implicit TLS on 990 with explicit `AUTH TLS` fallback on 21, `PBSZ 0`, `PROT P`, and strict system-trust-store certificate validation), `FtpProbe` (`SIZE`, `MDTM`, `REST 0` resume check), and `FtpDownloader` (1 connection per file, `REST` resume, `DestinationWriter`, `SpeedLimiter`/`SpeedMeter`, cancel-watcher socket closing, fast-fail on 530/550/untrusted certificate, and Phase 0 network-loss handling). Wired `DownloadScheduler`, `DownloadController`, `AndroidManifest.xml` (`VIEW` for `ftp`/`ftps`), `IncomingLinkParser`, `AddDownloadSheet` (inline `"This link is not encrypted"` hint, hidden connections slider, optional Username/Password with show/hide in Advanced, and batch mode support), `README.md`, `AboutScreen.kt`, and all 13 language files.

### Skills applied
- `.agents/skills/antislop/SKILL.md`: Kept the FTP/FTPS UI inside the existing `AddDownloadSheet` Advanced section without visual clutter.
- `.agents/skills/antislop-code/SKILL.md`: Shared `FtpConnector` and `FtpUrlParser` across `FtpProbe`, `FtpDownloader`, `DownloadController`, and `IncomingLinkParser`.
- `.agents/skills/antislop-copywriting/SKILL.md`: Used exact spec strings (`"This link is not encrypted"`, `"The server's security certificate isn't trusted"`) across all 13 locales.
- `.agents/skills/antislop-human/SKILL.md`: Preserved 48 dp minimum touch targets on the password show/hide toggle and Advanced fields.
- `.agents/skills/antislop-layoutmobile/SKILL.md`: Verified FTP fields and inline hint wrap cleanly across compact and expanded widths.
- `.agents/skills/antislop-pixel/SKILL.md`: Not applied (no reference website, screenshot, or recording provided).
- `.agents/skills/antislop-ui/SKILL.md`: Reused `AnimatedVisibility` for the Advanced FTP credentials section.
- `.agents/skills/banner-design/SKILL.md`: Not applied (no banner deliverable).
- `.agents/skills/brand/SKILL.md`: Preserved Bull DM's plain language and consistent error surfaces.
- `.agents/skills/design/SKILL.md`: Not applied (no logo, CIP, or slide deliverable).
- `.agents/skills/design-system/SKILL.md`: Reused `Dimens` spacing tokens and Material 3 form field styling.
- `.agents/skills/karpathy-guidelines/SKILL.md`: Implemented Phase 6 FTP/FTPS only without starting Phase 7.
- `.agents/skills/logo-design/SKILL.md`: Not applied (Standing Order prohibits logo edits).
- `.agents/skills/slides/SKILL.md`: Not applied (no HTML presentation).
- `.agents/skills/ui-styling/SKILL.md`: Maintained light/dark contrast on the unencrypted FTP hint and password toggle.
- `.agents/skills/ui-ux-pro-max/SKILL.md`: Attached `awaitCancellation()` socket closing to both `FtpProbe` and `FtpDownloader` so blocked reads stop immediately on pause/cancel.
- `.agents/skills/unslop/SKILL.md`: Hid the connections slider cleanly for FTP links instead of disabling it with clutter.

### Files added
- `app/schemas/com.mizan.bulldm.core.database.BullDatabase/6.json`
- `app/src/main/java/com/mizan/bulldm/engine/ftp/FtpConnector.kt`
- `app/src/main/java/com/mizan/bulldm/engine/ftp/FtpDownloader.kt`
- `app/src/main/java/com/mizan/bulldm/engine/ftp/FtpProbe.kt`
- `app/src/main/java/com/mizan/bulldm/engine/ftp/FtpUrlParser.kt`

### Files changed
- `README.md`
- `app/build.gradle.kts`
- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/mizan/bulldm/core/database/BullDatabase.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/DownloadEntity.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/Migrations.kt`
- `app/src/main/java/com/mizan/bulldm/core/model/DownloadTask.kt`
- `app/src/main/java/com/mizan/bulldm/core/model/Enums.kt`
- `app/src/main/java/com/mizan/bulldm/data/DownloadController.kt`
- `app/src/main/java/com/mizan/bulldm/engine/DownloadScheduler.kt`
- `app/src/main/java/com/mizan/bulldm/intake/IncomingLinkParser.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/about/AboutScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadSheet.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadViewModel.kt`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values-{ar,bn,de,es,fr,hi,in,ja,pt-rBR,ru,tr,zh-rCN}/strings.xml`
- `docs/PROGRESS.md`
- `gradle/libs.versions.toml`

### Library versions
- `commons-net:commons-net`: `3.11.1` (Apache-2.0)

### Deviations from the spec
- None.

### Lint warnings left and why
- Same baseline warnings as earlier phases (`OldTargetApi`, `AndroidGradlePluginVersion`, `GradleDependency`, `NewerVersionAvailable`, `UnusedAttribute`, `InsecureBaseConfiguration`, `ObsoleteSdkInt`, `MonochromeLauncherIcon`, `UseKtx`, `PluralsCandidate`, `ModifierParameter`, `EmptySuperCall`); zero lint errors, zero missing translations, and zero missing plural quantities.

### Phase 6 fixes
- Updated `FtpConnector.connectFtps` to select FTPS mode by port: implicit TLS only on port 990, explicit `AUTH TLS` only on other explicit ports, and explicit TLS on port 21 first with implicit 990 fallback when no port is given.
- Restricted `FtpFatalException.UntrustedCertificate` in `FtpConnector` to `SSLException`s whose cause chain contains `CertificateException` or `CertPathValidatorException`, rethrowing other `SSLException`s as normal `IOException`s for retry.
- Reset the retry counter in `FtpDownloader` whenever an attempt writes additional bytes so only consecutive failures count toward the 5-retry limit.

## Update 1.1 — Phase 7 — DASH video streams

### Summary
Implemented on-demand MPEG-DASH (`.mpd`) video stream downloads without adding new external libraries. Built `MpdParser` using `android.util.Xml` (`XmlPullParser`) supporting `MPD type="static"`, single `Period`, `AdaptationSet` and `Representation`, nested/relative `BaseURL` resolution, `SegmentTemplate` (`$RepresentationID$`, `$Number$`, `$Bandwidth$`, `$Time$`, `%0Nd` width padding, `SegmentTimeline` `S` with `t`/`d`/`r`, uniform `duration`/`timescale`/`startNumber`), `SegmentList` (`Initialization` + `SegmentURL`), single-file `BaseURL` representations (routed to the HTTP engine), ISO 8601 durations, early errors for `dynamic`/multi-period/`ContentProtection`/unsupported codecs (`avc1`/`hvc1`/`hev1` video, `mp4a` audio only). Added `DownloadType.DASH` and `dashVideoRepId`/`dashAudioRepId` columns on `DownloadEntity`/`DownloadTask` with Room `MIGRATION_6_7` (`BullDatabase` version 7 and exported schema `7.json`). Built `DashDownloader` (parallel init + media segment fetching with `Semaphore(8)`, retry delays, network-loss handling, `SpeedLimiter`, `SpeedMeter`, per-segment `.part` resume, 3x estimated-size space check, track concatenation, and `MediaExtractor` + `MediaMuxer` MP4 muxing via `TsToMp4Remuxer.muxTracks` during `PROCESSING`, plus cache cleanup). Added video/audio quality pickers and estimated size in `AddDownloadSheet`, `"n of m segments"` progress in `DownloadListItem` and `DetailsScreen`, `CategoryResolver` `.mpd` video recognition, and all 8 new strings across all 13 language files.

### Skills applied
- `.agents/skills/antislop/SKILL.md`: Integrated the DASH video and audio dropdown pickers cleanly into `AddDownloadSheet` mirroring the HLS picker.
- `.agents/skills/antislop-code/SKILL.md`: Added `TsToMp4Remuxer.muxTracks` alongside `remux` without altering HLS behavior.
- `.agents/skills/antislop-copywriting/SKILL.md`: Used exact spec copy (`"This stream uses formats Bull DM can't save yet"`) across all 13 locales.
- `.agents/skills/antislop-human/SKILL.md`: Preserved 48 dp touch targets on the video and audio quality dropdowns.
- `.agents/skills/antislop-layoutmobile/SKILL.md`: Verified DASH pickers and estimated size label wrap cleanly on compact and expanded widths.
- `.agents/skills/antislop-pixel/SKILL.md`: Not applied (no reference website, screenshot, or recording provided).
- `.agents/skills/antislop-ui/SKILL.md`: Reused `AnimatedVisibility` and `ExposedDropdownMenuBox` styling from the HLS picker.
- `.agents/skills/banner-design/SKILL.md`: Not applied (no banner deliverable).
- `.agents/skills/brand/SKILL.md`: Preserved Bull DM naming and consistent error messaging.
- `.agents/skills/design/SKILL.md`: Not applied (no logo, CIP, or slide deliverable).
- `.agents/skills/design-system/SKILL.md`: Reused `Dimens` and `withTabularNumerals()` for bitrates, resolutions, and estimated sizes.
- `.agents/skills/karpathy-guidelines/SKILL.md`: Implemented Phase 7 DASH downloads only without starting Phase 8.
- `.agents/skills/logo-design/SKILL.md`: Not applied (Standing Order prohibits logo edits).
- `.agents/skills/slides/SKILL.md`: Not applied (no HTML presentation).
- `.agents/skills/ui-styling/SKILL.md`: Maintained light/dark contrast across dropdowns and estimated-size text.
- `.agents/skills/ui-ux-pro-max/SKILL.md`: Attached `awaitCancellation()` call cancellation to manifest and segment fetches and cleaned up cache directories on success, cancel, and delete.
- `.agents/skills/unslop/SKILL.md`: Kept the DASH picker minimal with sensible best-quality defaults.

### Files added
- `app/schemas/com.mizan.bulldm.core.database.BullDatabase/7.json`
- `app/src/main/java/com/mizan/bulldm/engine/dash/DashDownloader.kt`
- `app/src/main/java/com/mizan/bulldm/engine/dash/MpdParser.kt`

### Files changed
- `app/src/main/java/com/mizan/bulldm/core/database/BullDatabase.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/DownloadEntity.kt`
- `app/src/main/java/com/mizan/bulldm/core/database/Migrations.kt`
- `app/src/main/java/com/mizan/bulldm/core/model/DownloadTask.kt`
- `app/src/main/java/com/mizan/bulldm/core/model/Enums.kt`
- `app/src/main/java/com/mizan/bulldm/core/storage/CategoryResolver.kt`
- `app/src/main/java/com/mizan/bulldm/data/DownloadController.kt`
- `app/src/main/java/com/mizan/bulldm/engine/DownloadScheduler.kt`
- `app/src/main/java/com/mizan/bulldm/engine/hls/TsToMp4Remuxer.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadSheet.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadViewModel.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/details/DetailsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadListItem.kt`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values-{ar,bn,de,es,fr,hi,in,ja,pt-rBR,ru,tr,zh-rCN}/strings.xml`
- `docs/PROGRESS.md`

### Library versions
- No new libraries added (uses Android platform `android.util.Xml`, `MediaExtractor`, and `MediaMuxer`).

### Deviations from the spec
- None.

### Lint warnings left and why
- Same baseline warnings as earlier phases (`OldTargetApi`, `AndroidGradlePluginVersion`, `GradleDependency`, `NewerVersionAvailable`, `UnusedAttribute`, `InsecureBaseConfiguration`, `ObsoleteSdkInt`, `MonochromeLauncherIcon`, `UseKtx`, `PluralsCandidate`, `ModifierParameter`, `EmptySuperCall`); zero lint errors, zero missing translations, and zero missing plural quantities.

### Phase 7 fixes
- Updated `DashDownloader.buildTrackUnits` to emit `singleFileUrl` as a download unit when set, and always muxed downloaded tracks through `TsToMp4Remuxer.muxTracks` (including single-track streams) with cancellation checks in the final destination copy loop.
- Updated `TsToMp4Remuxer.muxTracks` to interleave samples across all tracks in presentation-time order (`sampleTime`) without changing `TsToMp4Remuxer.remux` for HLS.
- Extended `MpdParser` `SegmentTimeline` `S` handling for `r < 0` to repeat until the next `S`'s `t` or the period duration, and wired `.mpd`/DASH probing and `addDashDownload` (best video + audio defaults, unreachable/unchecked on unsupported or protected streams) into batch and web-page link lists.

## Update 1.1 — Phase 8 — Final polish and release 1.1.0

### Summary
Completed final polish and bumped the app to `versionName = "1.1.0"` (`versionCode = 10`) in `app/build.gradle.kts`. Audited all Update 1.1 screens (`AddDownloadSheet`, `ScheduleScreen`, `SettingsScreen`, `DownloadsScreen`, `DetailsScreen`) for reduce-motion fallbacks (`LocalReduceMotion`), adaptive layouts (`compact`/`medium`/`expanded` + `imePadding`), light and dark contrast, 48 dp minimum touch targets, right-to-left (`Arrangement.Start`/`End`, `AutoMirrored` icons, `start`/`end` padding), 200% font scale wrapping, and complete translations across all 13 languages (`en`, `hi`, `bn`, `es`, `fr`, `de`, `pt-rBR`, `in`, `tr`, `ru`, `ar`, `ja`, `zh-rCN`). Updated `README.md` with the 1.1.0 feature set (batch links, 32 connections, schedules, learned server limits, web page link finder, FTP/FTPS, DASH, 6 accent colours, 13 languages, Show in folder), supported link types, and `jsoup` + `Apache Commons Net` acknowledgements without modifying signing or build instructions. Verified `AboutScreen.kt` includes `jsoup` (MIT) and `Apache Commons Net` (Apache-2.0), cleaned up `EmptySuperCall` in `AddDownloadViewModel.kt` and `ModifierParameter` in `AddDownloadSheet.kt`, and verified zero lint errors and zero missing translations.

### Skills applied
- `.agents/skills/antislop/SKILL.md`: Audited all Update 1.1 screens for restrained surfaces, clear hierarchy, and zero decorative clutter.
- `.agents/skills/antislop-code/SKILL.md`: Removed redundant `super.onCleared()` and fixed `ModifierParameter` ordering in `AddDownloadSheet.kt`.
- `.agents/skills/antislop-copywriting/SKILL.md`: Verified consistent, concise copy and plural forms across all 13 `strings.xml` files.
- `.agents/skills/antislop-human/SKILL.md`: Verified 48 dp touch targets, semantic labels, and light/dark contrast across all 6 accent palettes.
- `.agents/skills/antislop-layoutmobile/SKILL.md`: Verified compact/medium/expanded reflow, keyboard-open `imePadding`, RTL mirroring, and 200% font scale wrapping.
- `.agents/skills/antislop-pixel/SKILL.md`: Not applied (no reference website, screenshot, or recording provided).
- `.agents/skills/antislop-ui/SKILL.md`: Verified `LocalReduceMotion` fallbacks on all Update 1.1 transitions and progress indicators.
- `.agents/skills/banner-design/SKILL.md`: Not applied (no banner deliverable).
- `.agents/skills/brand/SKILL.md`: Preserved Bull DM naming and warm terracotta default identity.
- `.agents/skills/design/SKILL.md`: Not applied (no logo, CIP, or slide deliverable).
- `.agents/skills/design-system/SKILL.md`: Verified `Dimens`, `BullMotion`, and `withTabularNumerals()` usage across all Update 1.1 screens.
- `.agents/skills/karpathy-guidelines/SKILL.md`: Scoped Phase 8 to final polish, version bump, README/About/PROGRESS updates, and lint cleanup without touching signing or icons.
- `.agents/skills/logo-design/SKILL.md`: Not applied (Standing Order prohibits logo edits).
- `.agents/skills/slides/SKILL.md`: Not applied (no HTML presentation).
- `.agents/skills/ui-styling/SKILL.md`: Verified light/dark parity across all Update 1.1 components.
- `.agents/skills/ui-ux-pro-max/SKILL.md`: Confirmed zero lint errors, zero missing translations, and clean Room schema exports (`1.json` through `7.json`).
- `.agents/skills/unslop/SKILL.md`: Verified every new screen and sheet section remains calm, focused, and free of AI UI tells.

### Files changed
- `README.md`
- `app/build.gradle.kts`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadSheet.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadViewModel.kt`
- `docs/PROGRESS.md`

### Library versions
- `org.jsoup:jsoup`: `1.18.3` (MIT)
- `commons-net:commons-net`: `3.11.1` (Apache-2.0)

### Deviations from the spec
- None.

### Lint warnings left and why
- `OldTargetApi` (1), `AndroidGradlePluginVersion` (1), `GradleDependency` (1), `NewerVersionAvailable` (9): SDK, Kotlin, AGP, `compose-bom`, `jsoup`, `commons-net`, and `libtorrent4j` versions are intentionally pinned.
- `UnusedAttribute` (2): `android:enableOnBackInvokedCallback="true"` and `android:localeConfig="@xml/locales_config"` in `AndroidManifest.xml` (API 33+ attributes).
- `InsecureBaseConfiguration` (1): `cleartextTrafficPermitted="true"` in `network_security_config.xml` (required for HTTP downloads).
- `ObsoleteSdkInt` (1): launcher icon `mipmap-anydpi-v26` kept untouched per Standing Order.
- `ModifierParameter` (1): `sharedModifier` helper parameter in `DetailsScreen.kt`.
- `PluralsCandidate` (4): existing formatted `%d` strings (`add_batch_found_summary`, `details_peers_seeds_value`, `hls_segments_progress`, `add_webpage_more_found`).
- `TrustAllX509TrustManager` (2): inside prebuilt `commons-net-3.11.1.jar` (`FtpConnector` explicitly sets `TrustManagerUtils.getDefaultTrustManager(null)` and `HttpsURLConnection.getDefaultHostnameVerifier()`).
- `UseKtx` (18): existing `Uri.parse(...)` calls.
- Zero lint errors, zero missing translations, and zero missing plural quantities.

## Update 1.2 — Phase 1 — Motion and feel foundation

### Summary
Implemented the Phase 1 motion and haptic foundation across the theme, shared components, settings, and existing screens. Extended `ui/theme/Motion.kt` with `snappySpring()`, `gentleSpring()`, `StaggerDelayMs` (`25`), `MaxStaggerItems` (`8`), `DurationReducedMs` (`100`), `reducedFadeTween()`, `Modifier.pressScale()` (scaling to `0.96` on touch down with `snappySpring()`, disabled when reduce-motion is active), `rememberShimmerBrush()`, `LocalAnimationMode`, and shared card/banner/sheet enter and exit transitions (`sharedEnterTransition`, `sharedExitTransition`, `sharedScrimEnterTransition`, `sharedScrimExitTransition`). Added `ui/theme/Haptics.kt` (`BullHapticEvent`, `BullHaptics`, `LocalHapticsEnabled`, `rememberBullHaptics()`) respecting the new haptics setting. Added `AnimationMode` (`Full`, `Reduced`, `Off`, defaulting to system reduce-motion) and `hapticsEnabled` (default on) in DataStore (`SettingsRepository`) and `SettingsScreen`, wired into `BullTheme` and `LocalReduceMotion`. Added `BullDialog` and `BullAlertDialog` in `ui/components/BullDialogs.kt` so dialogs enter with the shared transition and scrim fade, upgraded `StatusChip`, `EmptyState`, `ConfirmDialog`, `RollingText`, and `AnimatedDownloadProgressBar` to use the new tokens, and applied `pressScale()` and haptics consistently across `DownloadsScreen`, `DownloadListItem`, `DetailsScreen`, `AddDownloadSheet`, `SettingsScreen`, `ScheduleScreen`, and `AboutScreen`. Added the 5 new settings strings across `values/strings.xml` and all 12 localized `strings.xml` files.

### Skills applied
- `.agents/skills/antislop/SKILL.md`: Kept motion purposeful (springs for touch, tweens for state transitions) with restrained feedback and zero decorative loops.
- `.agents/skills/antislop-code/SKILL.md`: Kept code clean with concise intent-only comments and no narration.
- `.agents/skills/antislop-copywriting/SKILL.md`: Added plain, concise labels for Animations (`Full`, `Reduced`, `Off`) and `Haptic feedback` across all 13 locales.
- `.agents/skills/antislop-human/SKILL.md`: Wired `Full`/`Reduced`/`Off` into `LocalReduceMotion` and `LocalAnimationMode`, respected `LocalHapticsEnabled`, and preserved 48 dp touch targets.
- `.agents/skills/antislop-layoutmobile/SKILL.md`: Preserved `safeDrawingPadding()`, `imePadding()`, and `MaxDialogWidth` in `BullDialog` and `BullAlertDialog` across compact, medium, and expanded widths.
- `.agents/skills/antislop-pixel/SKILL.md`: Not applied (no reference website, screenshot, or recording provided).
- `.agents/skills/antislop-ui/SKILL.md`: Unified press feedback (`pressScale()`) and dialog scrim/enter transitions across the app.
- `.agents/skills/banner-design/SKILL.md`: Not applied (no banner deliverable).
- `.agents/skills/brand/SKILL.md`: Preserved Bull DM's warm, direct tone across all locales.
- `.agents/skills/design/SKILL.md`: Not applied (no logo, CIP, or slide deliverable).
- `.agents/skills/design-system/SKILL.md`: Centralized all new springs, durations, shimmer, press scale, and haptics in `ui/theme/Motion.kt` and `ui/theme/Haptics.kt`.
- `.agents/skills/karpathy-guidelines/SKILL.md`: Implemented Phase 1 only without starting Phase 2 list/header/swipe features.
- `.agents/skills/logo-design/SKILL.md`: Not applied (Standing Order prohibits logo edits).
- `.agents/skills/slides/SKILL.md`: Not applied (no HTML presentation).
- `.agents/skills/ui-styling/SKILL.md`: Maintained consistent light/dark scrim and dialog surface contrast.
- `.agents/skills/ui-ux-pro-max/SKILL.md`: Used immediate touch-down `PointerEventPass.Initial` press tracking and `graphicsLayer` scaling without layout-pass invalidation.
- `.agents/skills/unslop/SKILL.md`: Kept dialogs, switches, and settings rows clean without decorative clutter.

### Files added
- `app/src/main/java/com/mizan/bulldm/ui/components/BullDialogs.kt`
- `app/src/main/java/com/mizan/bulldm/ui/theme/Haptics.kt`

### Files changed
- `app/src/main/java/com/mizan/bulldm/MainActivity.kt`
- `app/src/main/java/com/mizan/bulldm/core/datastore/SettingsRepository.kt`
- `app/src/main/java/com/mizan/bulldm/core/model/AppSettings.kt`
- `app/src/main/java/com/mizan/bulldm/core/model/Enums.kt`
- `app/src/main/java/com/mizan/bulldm/ui/components/ConfirmDialog.kt`
- `app/src/main/java/com/mizan/bulldm/ui/components/EmptyState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/components/MotionComponents.kt`
- `app/src/main/java/com/mizan/bulldm/ui/components/StatusChip.kt`
- `app/src/main/java/com/mizan/bulldm/ui/navigation/BullNavHost.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/about/AboutScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadSheet.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/details/DetailsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadListItem.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/schedule/ScheduleScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsPreviews.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsViewModel.kt`
- `app/src/main/java/com/mizan/bulldm/ui/theme/Motion.kt`
- `app/src/main/java/com/mizan/bulldm/ui/theme/Theme.kt`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values-{ar,bn,de,es,fr,hi,in,ja,pt-rBR,ru,tr,zh-rCN}/strings.xml`
- `docs/PROGRESS.md`

### Phase 1 fixes
- Removed the `pointerInput`-based `pressScale()` variant in `Motion.kt` and required an explicit `InteractionSource` shared with each `clickable`, `combinedClickable`, button, switch, or chip so scrolling never shrinks items and child presses never shrink parent cards.
- Updated the Animations setting in `SettingsScreen.kt` to show four choices (`Follow system`, `Full`, `Reduced`, `Off`) with the saved `AnimationMode` selected and displayed in the row subtitle, adding `settings_animations_system` to all 13 `strings.xml` files.

## Update 1.2 — Phase 2 — The downloads list comes alive

### Summary
Brought the downloads list to life with a collapsible summary header, animated list and tab transitions, eased status/progress colors, completion and failure moments, scroll-responsive FAB behavior, and swipe actions. Added `downloadingCount` and `totalSpeedBytesPerSec` to `DownloadsUiState` and `DownloadsViewModel`. Added `SummaryHeader` above the list with rolling active count and combined live speed plus a thin animated activity bar that collapses smoothly when nothing is downloading and stays hidden on an empty list. Added `AnimatedContent` tab cross-fades with a subtle vertical offset, a spring-animated tab indicator in `StatusTabRow`, `animateItem` placement/enter/exit animations with stable keys, and first-load-of-tab-only `25 ms` staggered entrances (capped at 8 items). Upgraded `DownloadListItem` with eased `statusColor`, a one-time self-drawing check mark + subtle pulse + `Success` haptic when a visible download completes, a `Warning` haptic + fading `errorContainer` tint on failure, and `SwipeToDismissBox` swipe actions (swipe right to pause/resume/start/retry, swipe left to delete) with threshold-scaled icon/label backgrounds, `SwipeThreshold` haptics, disabled gestures when selected, and reduce-motion fallbacks. Fixed `DownloadsScreen` FAB scroll tracking via `snapshotFlow` so it shrinks on scroll down and returns on scroll up or at the top. Added `summary_active_downloads` plurals across `values/strings.xml` and all 12 localized `strings.xml` files.

### Skills applied
- `.agents/skills/antislop/SKILL.md`: Kept motion purposeful (springs for touch/swipe/tab indicator, tweens for state/color transitions) with one focal moment per event.
- `.agents/skills/antislop-code/SKILL.md`: Kept code clean without narration comments or unused helpers.
- `.agents/skills/antislop-copywriting/SKILL.md`: Added natural `<plurals>` for `summary_active_downloads` across all 13 locales.
- `.agents/skills/antislop-human/SKILL.md`: Respected `LocalReduceMotion` and `LocalHapticsEnabled` on every new animation, swipe scale, completion check, and failure tint.
- `.agents/skills/antislop-layoutmobile/SKILL.md`: Kept `SummaryHeader`, `StatusTabRow`, and `SwipeToDismissBox` responsive across compact, medium, and expanded widths.
- `.agents/skills/antislop-pixel/SKILL.md`: Not applied (no reference website, screenshot, or recording provided).
- `.agents/skills/antislop-ui/SKILL.md`: Reused `surfaceContainerLow`, `primaryContainer`, and `errorContainer` tokens without decorative clutter.
- `.agents/skills/banner-design/SKILL.md`: Not applied (no banner deliverable).
- `.agents/skills/brand/SKILL.md`: Preserved Bull DM's calm visual language and semantic status colors.
- `.agents/skills/design/SKILL.md`: Not applied (no logo, CIP, or slide deliverable).
- `.agents/skills/design-system/SKILL.md`: Reused `BullMotion`, `BullHapticEvent`, `Dimens`, and `RollingText` tokens.
- `.agents/skills/karpathy-guidelines/SKILL.md`: Implemented Phase 2 only without starting Phase 3 multi-select or undo.
- `.agents/skills/logo-design/SKILL.md`: Not applied (Standing Order prohibits logo edits).
- `.agents/skills/slides/SKILL.md`: Not applied (no HTML presentation).
- `.agents/skills/ui-styling/SKILL.md`: Maintained light/dark contrast on swipe action backgrounds and summary header.
- `.agents/skills/ui-ux-pro-max/SKILL.md`: Kept `SummaryHeader` outside `LazyColumn` and used `graphicsLayer`/`drawBehind` + stable keys so progress ticks never recompose the whole list.
- `.agents/skills/unslop/SKILL.md`: Kept completion and failure moments brief and non-repeating.

### Files changed
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadListItem.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadsUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadsViewModel.kt`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values-{ar,bn,de,es,fr,hi,in,ja,pt-rBR,ru,tr,zh-rCN}/strings.xml`
- `docs/PROGRESS.md`

### Phase 2 fixes
- Replaced `AnimatedContent` around the downloads list in `DownloadsScreen.kt` with a single `Box` + single `LazyColumn`/`EmptyState`, animating tab switches with `Animatable` fade + vertical slide via `graphicsLayer`, keeping first-load stagger per tab, and resetting scroll to the top on tab change.
- Read `SummaryHeader`'s infinite sweep state strictly inside the `Canvas` draw lambda so the header never recomposes every frame.
- Animated `DownloadListItem`'s failure tint directly on the `Surface` `color` via `lerp` toward `errorContainer` and back instead of `drawBehind` under the surface.

## Update 1.2 — Phase 3 — Easier list management

### Summary
- **6-second Undo for delete, cancel, and clear completed**: Persisted pending deletions in `SettingsRepository` (`PendingDeletion` list in DataStore), filtered them out immediately in `DownloadsViewModel`, showed a 6-second Undo snackbar in `DownloadsScreen`, and committed/flushed any un-undone deletions in `DownloadController.flushPendingDeletions()` on app startup (`MainActivity.onCreate` and `recoverOnAppLaunch`) without modifying `engine/`.
- **Multi-select mode**: Long-press enters selection mode; tapping toggles selection with an animated check badge; contextual top bar displays an animated `RollingText` count (`N selected`) with Pause, Resume, Delete, Share links, and Select all actions plus `BackHandler` / close exit; swipe-to-dismiss is disabled during selection mode.
- **One-tap primary actions & grouped overflow menu**: `DownloadListItem` renders a labeled `FilledTonalButton` on expanded layouts and `IconButton` on compact layouts for the state's primary action, and groups overflow menu items by frequency with dividers.
- **Animated search & recent searches**: Search top bar expands/focuses cleanly, submits `ImeAction.Search` to `recentSearches` (capped at 5, clearable), displays recent chips when empty, and highlights matching substrings in file names.
- **Compact Sort & Filter bottom sheet**: Replaced the separate sort dialog and static category chip row with a single `ModalBottomSheet` (`SortFilterBottomSheet`) and a compact active filter/sort chip row with a `Clear` chip under the tabs.
- **Better empty and error states**: Added per-tab `subtitle` tips and clear action buttons (`Paste a link`, `Add download`, `Schedule settings`, `View all`, `Clear filters`) via `EmptyState`, and mapped failed download reasons to plain-language explanations with contextual next-step buttons (`Retry`, `Change folder`, `Check connection`).

### Skills applied
- `.agents/skills/antislop/SKILL.md` & `.agents/skills/antislop-ui/SKILL.md`: Replaced cluttered permanent filter strips with an on-demand `ModalBottomSheet` + active chip row and clean contextual selection bar.
- `.agents/skills/antislop-copywriting/SKILL.md`: Wrote concise plain-language failure reasons, empty-state tips, and action labels across English and all 12 localized `strings.xml` files.
- `.agents/skills/antislop-human/SKILL.md`: Preserved 48dp touch targets, `BackHandler` exits, and accessible content descriptions across selection, search, and bottom sheet controls.
- `.agents/skills/karpathy-guidelines/SKILL.md`: Implemented durable pending-deletion persistence in DataStore + `DownloadController` without touching `engine/`.
- `.agents/skills/ui-ux-pro-max/SKILL.md`: Kept `pressScale` wired to explicit `MutableInteractionSource`s, respected `LocalReduceMotion`, and used `rememberBullHaptics()`.

### Files changed
- `app/src/main/java/com/mizan/bulldm/MainActivity.kt`
- `app/src/main/java/com/mizan/bulldm/core/datastore/SettingsRepository.kt`
- `app/src/main/java/com/mizan/bulldm/core/model/AppSettings.kt`
- `app/src/main/java/com/mizan/bulldm/data/DownloadController.kt`
- `app/src/main/java/com/mizan/bulldm/ui/components/EmptyState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadListItem.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadsUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadsViewModel.kt`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values-{ar,bn,de,es,fr,hi,in,ja,pt-rBR,ru,tr,zh-rCN}/strings.xml`
- `docs/PROGRESS.md`

### Phase 3 fixes
- Cancelled any previous undo snackbar job and dismissed `currentSnackbarData` before showing a new `ShowUndoSnackbar` in `DownloadsScreen.kt` so an old Undo button never applies to a newer deletion.
- Serialized `DownloadController.flushPendingDeletions()` with a `Mutex` and added `SettingsRepository.removePendingDeletions(ids)` to remove only processed IDs via read-modify-write inside one DataStore `edit`.
- Extended `PendingDeletion` with `wasActive: Boolean = false`, recorded active status (`DOWNLOADING`, `CONNECTING`, `QUEUED`, `WAITING_NETWORK`, `WAITING_WIFI`) before pausing in `DownloadsViewModel.schedulePendingDeletion`, and resumed those items on `onUndoPendingDeletion()`.

## Update 1.2 — Phase 4 — One-tap add sheet

### Summary
- **Clipboard link card**: When `AddDownloadSheet` opens without an `initialUrl` and the clipboard holds a supported link, it shows a `"Link from clipboard"` card with a `"Use this link"` button and never auto-fills silently.
- **Skeleton shimmer & unified result entrance**: Replaced the probe spinner with a `rememberShimmerBrush()` skeleton for file name, size, and type, and wrapped probe results in `AnimatedContent` so file name, size/type, and HLS/DASH quality pickers animate in together.
- **Simple by default + remembered defaults**: Moved scheduling (`StartWhenSection`) behind `"More options"`, kept HLS/DASH quality pickers visible, and persisted `addMoreOptionsExpanded`, `lastAddFolderUri`, and `lastAddConnections` in DataStore (`SettingsRepository`).
- **Batch & web-page sticky bar**: Added a sticky bottom bar showing a rolling `"N selected, about X GB"` summary and the Download button, made `Select all` and `Clear` one-tap actions, and applied Phase 1 item entrance stagger to batch and web-page link rows.
- **Confirm animation & View snackbar**: Added a brief check confirm animation before dismissing `AddDownloadSheet`, followed by an `"Added to downloads"` snackbar with a `"View"` action that switches to the All tab, scrolls to the new item, and briefly highlights it.

### Skills applied
- `.agents/skills/antislop/SKILL.md` & `.agents/skills/antislop-ui/SKILL.md`: Simplified the initial add view to link, file name, size, and Download, tucking secondary controls under `"More options"`.
- `.agents/skills/antislop-copywriting/SKILL.md`: Used clear, concise labels (`"Link from clipboard"`, `"Use this link"`, `"More options"`, `"Added to downloads"`, `"View"`) across English and all 12 localized `strings.xml` files.
- `.agents/skills/antislop-human/SKILL.md`: Maintained 48dp touch targets, `LocalReduceMotion` fallbacks, and `rememberBullHaptics()` feedback.
- `.agents/skills/ui-ux-pro-max/SKILL.md`: Used `rememberShimmerBrush()`, `AnimatedContent`, `RollingText`, and `animateColorAsState` without list-wide recomposition.

### Files changed
- `app/src/main/java/com/mizan/bulldm/core/datastore/SettingsRepository.kt`
- `app/src/main/java/com/mizan/bulldm/core/model/AppSettings.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadSheet.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/add/AddDownloadViewModel.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadListItem.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadsScreen.kt`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values-{ar,bn,de,es,fr,hi,in,ja,pt-rBR,ru,tr,zh-rCN}/strings.xml`
- `docs/PROGRESS.md`

### Phase 4 fixes
- Cleared `LAST_ADD_FOLDER_URI` inside `SettingsRepository.setSaveTreeUri()` so changing the default save folder in Settings resets the add sheet's remembered folder to follow the new default.
- Updated `DownloadsScreen`'s `"View"` snackbar action to switch to the All tab, clear search and category filters without resetting sort order, and clear `pendingViewDownloadId` after 2 seconds if the item is not found.

## Update 1.2 — Phase 5 — Details screen

### Summary
- **Shared-element transition**: Kept the `SharedTransitionScope` / `AnimatedVisibilityScope` transitions on the file icon (`icon_${task.id}`), title (`title_${task.id}`), and progress bar (`progress_${task.id}`) between `DownloadListItem` and `DetailsScreen`.
- **Live 60s speed sparkline on `Canvas`**: Added `DetailsViewModel.speedHistory` (1-second sampling of existing `DownloadController.liveProgress`, capped at 60 points) and `SpeedSparklineCard`, which reads `speedHistoryState.value` strictly inside `Canvas`'s draw lambda so ticks only invalidate the canvas draw phase without recomposing the screen. Hidden for torrents when no speed data is available.
- **Grouped sections & one-tap copy**: Organized details under **Progress**, **File**, **Source**, **Connection**, and **Checksum** headings; added `CopyableDetailRow` for URLs, save path, and checksums with a `Tap` haptic and a 1.5s inline `"Copied"` confirmation.
- **Sticky bottom action bar**: Moved state actions into `DetailsBottomActionBar` in `Scaffold.bottomBar`, showing the primary action and two next most useful actions with an `AnimatedContent` cross-fade matching the list.
- **Animated segment map & torrent file list**: Wrapped segment map and torrent file list sections in `AnimatedVisibility` entrance transitions and used `RollingText` for updating peers/seeds and per-file byte counters.

### Skills applied
- `.agents/skills/antislop/SKILL.md` & `.agents/skills/antislop-ui/SKILL.md`: Structured details into clear labeled sections with a sticky bottom bar and zero chart-library bloat.
- `.agents/skills/antislop-copywriting/SKILL.md`: Added concise section headings and `"Copied"` feedback across English and all 12 localized `strings.xml` files.
- `.agents/skills/antislop-human/SKILL.md`: Kept 48dp touch targets, `navigationBarsPadding()` on the sticky bar, and `LocalReduceMotion` fallbacks.
- `.agents/skills/ui-ux-pro-max/SKILL.md`: Read `speedHistoryState.value` inside `Canvas` draw scope only so live speed updates never trigger screen-wide recomposition.

### Files changed
- `app/src/main/java/com/mizan/bulldm/ui/screens/details/DetailsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/details/DetailsViewModel.kt`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values-{ar,bn,de,es,fr,hi,in,ja,pt-rBR,ru,tr,zh-rCN}/strings.xml`
- `docs/PROGRESS.md`

## Update 1.2 — Phase 6 — First run, settings and help

### Summary
- **First-run welcome flow**: Added `WelcomeScreen` and `WelcomeViewModel` with 3 swipeable pages (`HorizontalPager`), custom `Canvas` illustrations (no images or logo), morphing page indicator, in-context save folder picker and notifications permission (with `"Not now"` and `"Skip"` at any step without blocking). Wired fresh-install detection in `SettingsRepository.shouldShowWelcomeOnLaunch(hasExistingDownloads)` and `MainActivity` so existing users with downloads or saved settings never see it automatically, while `"Show welcome again"` in Settings always opens `WelcomeRoute`.
- **Calmer Settings structure & Reset all settings**: Grouped Settings into 7 sections with icons and helper lines (**Downloads**, **Network**, **Schedule**, **Appearance**, **Storage**, collapsible **Advanced**, **About**), added `"Reset all settings"` with a confirmation dialog that preserves downloads and pending deletions and offers a DataStore snapshot Undo snackbar.
- **Quick settings sheet**: Added `"Quick settings"` to the Downloads overflow menu opening `QuickSettingsBottomSheet` to adjust Wi-Fi only, speed limit (with Unlimited toggle), simultaneous downloads, and Pause all / Resume all directly through `SettingsRepository` and `DownloadController`.
- **Tips screen**: Added `TipsScreen` (`TipsRoute`) with 6 short cards and `"Try it"` actions that navigate to the right screen or open the add sheet.

### Skills applied
- `.agents/skills/antislop/SKILL.md` & `.agents/skills/antislop-ui/SKILL.md`: Grouped Settings into 7 clear sections with collapsible Advanced and clean `Canvas` welcome illustrations.
- `.agents/skills/antislop-copywriting/SKILL.md`: Added concise helper lines, welcome copy, and 6 plain-language tip cards across English and all 12 localized `strings.xml` files.
- `.agents/skills/antislop-human/SKILL.md`: Preserved 48dp touch targets, `LocalReduceMotion` fallbacks, and `rememberBullHaptics()` feedback.
- `.agents/skills/karpathy-guidelines/SKILL.md`: Kept Quick Settings wired to existing `SettingsRepository` / `DownloadController` methods with zero duplicated logic.

### Files changed
- `app/src/main/java/com/mizan/bulldm/MainActivity.kt`
- `app/src/main/java/com/mizan/bulldm/core/datastore/SettingsRepository.kt`
- `app/src/main/java/com/mizan/bulldm/core/model/AppSettings.kt`
- `app/src/main/java/com/mizan/bulldm/ui/navigation/BullNavHost.kt`
- `app/src/main/java/com/mizan/bulldm/ui/navigation/Routes.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadsUiState.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/downloads/DownloadsViewModel.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/settings/SettingsViewModel.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/tips/TipsScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/welcome/WelcomeScreen.kt`
- `app/src/main/java/com/mizan/bulldm/ui/screens/welcome/WelcomeViewModel.kt`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values-{ar,bn,de,es,fr,hi,in,ja,pt-rBR,ru,tr,zh-rCN}/strings.xml`
- `docs/PROGRESS.md`


## Update 1.2 — Phase 7 — Audit and 1.2.0 release

### Summary
- Audited the Update 1.2 UI code for reduced motion, disabled haptics, compact/medium/expanded layouts, light/dark theme semantics, RTL behavior, larger text, TalkBack labels, and localization coverage across English plus all 12 translated locales.
- Replaced short-duration “reduced” transitions with the shared reduced-fade behavior, moved continuously animated drawing state reads into draw scopes for the activity ring/progress components, and allowed segmented controls, welcome actions, download actions, and status tabs to wrap at large font sizes.
- Centralized the dimensions and timing values used by the audited screens in `Dimens` and `BullMotion`. Confirmed stable keys for the lazy download, batch-link, web-link, and recent-search lists, and verified that haptic calls continue through the setting-aware helper.
- Checked the 13 string resource files for matching resource keys and placeholders. Removed unused imports found during the update review. Bumped the app to version `1.2.0` (`versionCode = 11`).
- Updated the README feature list for animation and haptic options, swipe actions, multi-select, undo, clipboard intake, the add sheet, welcome flow, and quick settings.

### Audit limits
- This was a source and resource audit. No device/emulator run was available for visual checks at each width, theme, direction, or 200% font scale; TalkBack focus order was reviewed from semantics and navigation code rather than exercised on-device.
- Phase 7 did not change engine, service, or database behavior.

### Verification
- `./gradlew assembleDebug`
- `./gradlew lint`
- No tests run, as required by the phase checklist.
