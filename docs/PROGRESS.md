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
- Compose BOM (`androidx.compose:compose-bom`): `2026.06.01`
- Compose Material 3 Adaptive (`adaptive`, `adaptive-layout`, `adaptive-navigation`): `1.2.0`
- `androidx.core:core-ktx`: `1.18.0`
- `androidx.core:core-splashscreen`: `1.2.0`
- `androidx.activity:activity-compose`: `1.13.0`
- `androidx.lifecycle:lifecycle-runtime-compose`, `lifecycle-viewmodel-compose`, `lifecycle-service`: `2.10.0`
- `androidx.navigation:navigation-compose`: `2.9.8`
- `androidx.graphics:graphics-shapes`: `1.1.0`
- `org.jetbrains.kotlinx:kotlinx-serialization-json`: `1.13.0`
- `org.jetbrains.kotlinx:kotlinx-coroutines-android`: `1.11.0`
- `com.google.dagger:hilt-android`, `hilt-compiler`: `2.61`
- `androidx.hilt:hilt-lifecycle-viewmodel-compose`: `1.3.0`

### Deviations from the spec
- Pinned `compose-bom` to `2026.06.01` (Compose UI `1.11.4`), `core-ktx` to `1.18.0`, `lifecycle` to `2.10.0`, `navigation-compose` to `2.9.8`, `adaptive` to `1.2.0`, and `hilt-lifecycle-viewmodel-compose` to `1.3.0` instead of the `2026.09.00`+ / latest releases because those newer releases require `compileSdk = 37`, whereas `BULLDM.md` 2.1 pins `compileSdk / targetSdk = 36 / 36`.

### Lint warnings left and why
- `OldTargetApi` (1), `AndroidGradlePluginVersion` (1), `GradleDependency` (11), `NewerVersionAvailable` (2): `compileSdk`/`targetSdk` is fixed at `36` per `BULLDM.md` 2.1, and newer AndroidX/AGP versions target SDK 37.
- `UnusedAttribute` (1): `android:enableOnBackInvokedCallback="true"` in `AndroidManifest.xml` (API 33+ attribute, required by `BULLDM.md` 5.3).
- `ObsoleteSdkInt` (1): `mipmap-anydpi-v26` folder naming from the standard Android Studio template.
- `MonochromeLauncherIcon` (2): launcher icon resources are kept untouched as generated by the standard Android Studio template per Standing Order ("No logo").

### Known issues
- None.

### Spec concerns
- `BULLDM.md` 2.1 pins `compileSdk / targetSdk` to `36 / 36`, while 2.2 requires `androidx.compose:compose-bom` `2026.09.00 or newer stable`. Starting with `2026.08.00` (`ui 1.12.0`), Compose BOM and recent AndroidX libraries require `compileSdk = 37` in their AAR metadata, causing `checkDebugAarMetadata` to fail when `compileSdk = 36`.
