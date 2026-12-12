# M S Media Player — Android Compatibility & Verification Report (Android 6.0 through Android 17)

**Application:** M S Media Player (Android)  
**Package ID:** `com.msmedia.player`  
**Version:** `4.1` (`versionCode = 41`)  
**Compatibility Span:** Android 6.0 Marshmallow (`minSdk = 23`) through Android 17 (`compileSdk = 37`, `targetSdk = 37`)  
**Verification Date:** December 12, 2026 (Live-verified on Android 6.0 API 23, Android 16 API 36, and Android 17 API 37 emulators)  
**Signed Release Artifact:** `android/release/M S Media Player 4.1 Release.apk` (`4,969,918` bytes)  
**Release SHA-256:** `d61cba2517a47102e978750062e59171428533df57935f05049b8f4fb1f7c56d`

---

## 1. Executive Summary

M S Media Player for Android has been audited, upgraded, built, and verified for continuous compatibility from **Android 6.0 (API 23)** through **Android 17 (API 37)**:

- **Minimum SDK preserved and live-verified at Android 6.0 (`minSdk = 23`):** Lowered cleanly from API 24 to API 23 with zero library conflicts, NIO core library desugaring (`com.android.tools:desugar_jdk_libs_nio:2.1.5`), dual **v1 (JAR) + v2 APK Signature Schemes** (required for Android 6.0 installation verification), `AppModalBottomSheet` compatibility wrapper for API 23 R8 safety, and **0 `NewApi` / 0 `InlinedApi` Android Lint issues**.
- **Compiled and targeted against Android 17 (`compileSdk = 37`, `targetSdk = 37`):** Built directly against the locally installed Android 17 Platform SDK (`D:\AndroidDev\sdk\platforms\android-37.0`, `Platform.Version=17`, `IsBaseSdk=true`).
- **Deprecated APIs eliminated:** Replaced all 4 deprecated `View.announceForAccessibility(...)` calls with a Compose `AccessibilityLiveRegion` composable (`Modifier.semantics { liveRegion = LiveRegionMode.Polite }`) that functions identically from API 23 through API 37.
- **Android 16/17 platform hardening addressed:** Added large-screen (`smallestScreenWidthDp >= 600`) orientation-lock guards in `MainActivity.kt`, enabled Predictive Back (`android:enableOnBackInvokedCallback="true"`), respected Android 14–17 partial visual permission (`READ_MEDIA_VISUAL_USER_SELECTED`) on launch, and verified Media3 `MediaSessionService` foreground playback compliance for Android 17 Background Audio Hardening and bounded artwork decoding (`maxDim = 512px`) for RemoteViews/notification bitmap ceilings.
- **Automated & Live Verification Across Three Emulator API Levels (API 23 + API 36 + API 37):**
  - **Unit Tests (`:app:testDebugUnitTest`):** **87 / 87 PASS** (`0` failures, `0` errors, `0` skipped).
  - **Android Lint (`:app:lintDebug`):** **0 Errors, 0 Fatals, 0 `NewApi`, 0 `InlinedApi`** (`57` non-blocking warnings, `4` hints).
  - **Live Runtime Verification (Android 6.0 / API 23 Emulator — `Pixel_API23`, added Dec 12, 2026):** Installed `system-images/android-23/google_apis/x86_64`, created AVD `Pixel_API23` (`ro.build.version.release=6.0`, `sdk=23`, `codename=REL`), and live-tested the signed Release APK. Live testing uncovered and immediately fixed **two genuine Android 6.0–12 runtime defects** that static Lint could not detect:
    1. **`API23-01` (YouTube Search `NoSuchMethodError` on API 23–32):** `NewPipeExtractor v0.27.0` invokes `URLEncoder.encode(String, Charset)` (added in API 33); upgraded `coreLibraryDesugaring` from `desugar_jdk_libs:2.1.5` to **`desugar_jdk_libs_nio:2.1.5`**. Re-testing on `Pixel_API23` returned **18 real YouTube results** with rendered thumbnails and zero errors.
    2. **`API23-02` (`ModalBottomSheet` R8 Release Crash on API 23):** Material 3 `1.4.0`'s `ModalBottomSheet` threw `IllegalStateException: The offset was read before being initialized` (`AnchoredDraggableState.requireOffset`) under R8 on API 23. Added **`AppModalBottomSheet`** in `Common.kt` (preserving standard Material 3 `ModalBottomSheet` on API 24–37 and using an identically styled bottom-anchored Material 3 `Dialog` sheet on API 23). Re-testing confirmed `BrowseMediaSheet` (`open_file=True`, `localized_close=True`, `unlab=0`) and `PlayerMoreOptionsSheet` (`options_visible=True`, `localized_close=True`, `drag_leaked=False`, `unlab=0`) open cleanly with **`0` crashes**.
    - Full API 23 verification matrix: **`8 / 8` Compose `AccessibilitySemanticsTest` PASS**, v1 JAR Release APK install PASS, legacy `READ_EXTERNAL_STORAGE` grant PASS, **`7 / 7` live language switching**, MediaStore Audio/Video + thumbnails + independent Favorite/Queue buttons, Audio playback + **`4 / 4` Speed transitions** (`1.50×`, `2.0×`, `0.75×`, `1.0×`), **live H.264 Video Portrait & Fullscreen Landscape playback (`error_card=False`)**, History 12h AM/PM, Settings Accessibility, live YouTube Search (**18 results**), `200%` font scale (`overflow=0`, `unlab=0`), and **`0` `FATAL EXCEPTION` / `0` ANR** across the final rebuilt Release APK (`SHA-256: d61cba25...6d`).
  - **Live Runtime Verification (Android 16 / API 36 Emulator — `Pixel_API_Test`):** **`8 / 8` Compose `AccessibilitySemanticsTest` PASS**, 22 screen/dialog states audited, `5 / 5` keyboard dialog/sheet focus restoration PASS, `200%` font scale + Larger Controls PASS, `7 / 7` live languages, live `TalkBackService` binding, **70 unique verified PNG screenshots**, **`0` `FATAL EXCEPTION`, `0` app ANRs**.
  - **Live Runtime Verification (Android 17 / API 37 Emulator — `Pixel_API37`, added Dec 10, 2026):** Installed `system-images/android-37.0/google_apis/x86_64`, created AVD `Pixel_API37` (`ro.build.version.release=17`, `sdk=37`, `codename=REL`), and verified **`8 / 8` Compose `AccessibilitySemanticsTest` PASS**, granular permissions (`POST_NOTIFICATIONS`, `READ_MEDIA_AUDIO`, `READ_MEDIA_VIDEO`, `READ_MEDIA_VISUAL_USER_SELECTED`), **`7 / 7` live language switches**, Library Favorite/AddToQueue, Audio + Speeds (`1.50×`, `2.0×`, `0.75×`, `1.0×`), Video Fullscreen UI (`إنهاء ملء الشاشة`), **`4 / 4` Predictive Back routes**, History 12h AM/PM, live YouTube Search (**20 results**), `200%` font scale (`overflow=0`, `unlab=0`), live `TalkBackService` binding (`bound=True`), and **`0` `FATAL EXCEPTION` / `0` app ANRs**. *(Emulator codec note: under headless `-gpu swiftshader_indirect`, Android 17's virtual GPU decoder `c2.goldfish.h264.decoder` returned `ERROR_CODE_DECODING_FAILED` for `sample-long.mp4`, which the app handled gracefully with its localized error card and zero crashes.)*
  - **Honest Physical-Device Disclosure:** Live emulator runtime verification is now complete across **all three boundary API levels (`23`, `36`, `37`)**, while **physical Android hardware** human TalkBack spoken-audio listening and physical hardware video-decoder testing remain **`NOT VERIFIED`** pending execution on a real phone (`ANDROID_MANUAL_ACCEPTANCE_CHECKLIST.md`).

---

## 2. Binary & SDK Manifest Verification

Verified directly against `android/release/M S Media Player 4.1 Release.apk` using Android Build-Tools `36.0.0`:

### `aapt2 dump badging` Output Summary
| Attribute | Verified Value |
| :--- | :--- |
| `package` | `com.msmedia.player` |
| `versionCode` / `versionName` | `41` / `4.1` |
| `minSdkVersion` | `23` (Android 6.0 Marshmallow) |
| `targetSdkVersion` | `37` (Android 17) |
| `compileSdkVersion` | `37` (`platformBuildVersionName='17'`) |
| `android:supportsRtl` | `true` |
| `android:resizeableActivity` | `true` |
| `android:enableOnBackInvokedCallback` | `true` |
| `android:foregroundServiceType` | `mediaPlayback` (`PlaybackService`) |
| `application-label` locales | Default, `ar`, `es`, `fr`, `it`, `pt`, `tr` |

### `apksigner verify --verbose` Output Summary
| Check | Result | Significance |
| :--- | :--- | :--- |
| Overall Signature Status | **Verifies** | Valid release signature |
| v1 Scheme (JAR Signing) | **`true`** | **Mandatory for Android 6.0 (API 23)**, which predates v2 |
| v2 Scheme (APK Signature v2) | **`true`** | Required for fast whole-APK verification on Android 7.0–17 |
| Signer Key | RSA 2048-bit (`CN=Mohamed Mosad Abou El Naga`) | Matches release keystore |
| Release APK Size (R8 Shrunk) | `4,969,918` bytes (`4.74 MiB`) | Compact, resource-shrunk release (with `desugar_jdk_libs_nio:2.1.5` & `AppModalBottomSheet`) |

---

## 3. Code & Configuration Changes Applied for API 23–37 Compatibility

Every change preserved all existing functionality and introduced zero duplicate controls:

| File | Change Applied | Purpose / Target API |
| :--- | :--- | :--- |
| `android/app/build.gradle.kts` | Set `minSdk = 23`, `compileSdk = 37`, `targetSdk = 37`, and upgraded desugaring to `com.android.tools:desugar_jdk_libs_nio:2.1.5` | Full Android 6.0–17 span; fixes `NewPipeExtractor` `URLEncoder.encode(String, Charset)` `NoSuchMethodError` on API 23–32 |
| `android/app/src/main/java/com/msmedia/player/ui/components/Common.kt`, `OptionsMenu.kt`, `HomeScreen.kt`, `HistoryScreen.kt` | Added `AppModalBottomSheet` compatibility wrapper (uses Material 3 `ModalBottomSheet` on API 24–37; bottom-anchored Material 3 `Dialog` sheet on API 23) | Eliminates Material 3 `1.4.0` `AnchoredDraggableState.requireOffset()` R8 release crash on Android 6.0 while preserving exact behavior on Android 7.0–17 |
| `android/app/src/main/AndroidManifest.xml` | Updated `tools:targetApi="37"`, added `android:enableOnBackInvokedCallback="true"` | Predictive Back support on Android 13–17; clean manifest targeting API 37 |
| `android/app/src/main/java/com/msmedia/player/MainActivity.kt` | Added `isLargeScreen()` (`smallestScreenWidthDp >= 600`) guard and `runCatching` wrapper in `applyRequestedOrientation()` | Complies with Android 16/17 large-screen resizability & orientation rules (API 36/37 ignore fixed orientation locks on `sw >= 600dp`) while preserving landscape fullscreen on phones |
| `android/app/src/main/java/com/msmedia/player/MainActivity.kt` | Updated `requestMediaPermissionIfNeeded(forceFullAccess: Boolean = false)` to recognize `READ_MEDIA_VISUAL_USER_SELECTED` on API 34+ | Prevents repeated launch permission prompts on Android 14–17 when a user intentionally chooses partial visual access, while still allowing explicit full-access requests from Library/Settings |
| `android/app/src/main/java/com/msmedia/player/ui/components/Common.kt` | Added `AccessibilityLiveRegion(text, nonce)` composable using `Modifier.semantics { liveRegion = LiveRegionMode.Polite }` | Non-deprecated, TalkBack-compatible polite announcement mechanism working identically from API 23 through API 37 |
| `android/app/src/main/java/com/msmedia/player/ui/AppRoot.kt` | Replaced deprecated `rootView.announceForAccessibility(text)` (fullscreen snackbar fallback) with `AccessibilityLiveRegion` | Eliminates API 36/37 accessibility deprecation warning |
| `android/app/src/main/java/com/msmedia/player/ui/screens/PlayerScreen.kt` | Replaced all 3 deprecated `view.announceForAccessibility(...)` calls (position auto-announcement, portrait seek bar, fullscreen seek bar) with `AccessibilityLiveRegion` | Eliminates all remaining `announceForAccessibility` deprecations across the codebase |

---

## 4. Android Version-by-Version Compatibility Matrix (API 23 -> API 37)

| Android Version (API) | Platform Requirement / Behavior Change | Implementation Status in M S Media Player | Verification Method |
| :--- | :--- | :--- | :--- |
| **Android 6.0 (API 23)** | Runtime storage permissions (`READ_EXTERNAL_STORAGE`), v1 JAR APK signing, no `NotificationChannel`, no PiP, no `LocaleList`, Java 8–11 NIO/URLEncoder desugaring, Material 3 bottom sheet stability | `READ_EXTERNAL_STORAGE` requested on API `< 33`; `apksigner` v1=true; `createNotificationChannel()` guarded with `SDK_INT >= O`; PiP guarded with `SDK_INT >= N`; `desugar_jdk_libs_nio:2.1.5` backports `URLEncoder.encode(String, Charset)` for YouTube search; `AppModalBottomSheet` avoids Material 3 `1.4.0` R8 `AnchoredDraggableState` crash on API 23 | **Live-verified on Android 6.0 (API 23) emulator (`Pixel_API23`)**: `8/8` Compose Semantics PASS, v1 Release APK install, `7/7` languages, Audio + `4/4` Speeds, H.264 Video Portrait & Fullscreen, Browse & More Options sheets (`unlab=0`), YouTube (`18` results), `200%` font scale (`overflow=0`), `0` FATAL/ANR *(Physical API 23 device: Pending physical hardware)* |
| **Android 7.0–7.1 (API 24–25)** | Picture-in-Picture (basic), multi-window resizability, v2 APK signing | `enterPip()` guarded by `SDK_INT >= N` and `FEATURE_PICTURE_IN_PICTURE`; `resizeableActivity="true"`; `apksigner` v2=true | Code audit & Lint |
| **Android 8.0–8.1 (API 26–27)** | Notification channels required for foreground services; `PictureInPictureParams` with aspect ratio; adaptive launcher icons | `PlaybackService.createNotificationChannel()` creates `msmp_playback` channel (`IMPORTANCE_LOW`, `VISIBILITY_PUBLIC`) on `SDK_INT >= O`; `PictureInPictureParams.Builder().setAspectRatio(...)` guarded with `SDK_INT >= O`; `mipmap-anydpi-v26` + legacy mipmap densities provided | Code audit, Lint, Live API 36 |
| **Android 9 (API 28)** | Display cutout handling; cleartext traffic disabled by default; foreground service permission (`FOREGROUND_SERVICE`) | `windowLayoutInDisplayCutoutMode="shortEdges"` (`targetApi="o_mr1"`); `usesCleartextTraffic="true"` for local/LAN HTTP streams; `FOREGROUND_SERVICE` declared | Manifest & Live API 36 |
| **Android 10 (API 29)** | Scoped Storage; `MediaStore.VOLUME_EXTERNAL`; `BUCKET_DISPLAY_NAME`; `ContentResolver.loadThumbnail()` | `MediaLibraryRepository` guards `VOLUME_EXTERNAL` and `BUCKET_DISPLAY_NAME` with `SDK_INT >= Q`; `ThumbnailLoader` guards `loadThumbnail()` with `SDK_INT >= Q` and falls back to `MediaMetadataRetriever` on API 23–28; SAF (`OpenMultipleDocuments`, `OpenDocumentTree`, `CreateDocument`) used for all user-picked files & exports | Code audit & Live API 36 |
| **Android 11–12L (API 30–32)** | Scoped storage enforcement; `PendingIntent.FLAG_IMMUTABLE`; `dataExtractionRules` | `PlaybackService` uses `PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT`; `data_extraction_rules.xml` & `backup_rules.xml` configured; `READ_EXTERNAL_STORAGE` capped with `android:maxSdkVersion="32"` | Manifest, Lint, Live API 36 |
| **Android 13 (API 33)** | Granular media permissions (`READ_MEDIA_AUDIO`, `READ_MEDIA_VIDEO`); `POST_NOTIFICATIONS`; typed `Intent.getParcelableExtra(..., Class)`; Predictive Back opt-in | `MainActivity` & `MediaLibraryRepository` switch to `READ_MEDIA_AUDIO`/`READ_MEDIA_VIDEO` on `SDK_INT >= TIRAMISU`; requests `POST_NOTIFICATIONS`; typed `getParcelableExtra`/`getParcelableArrayListExtra` guarded by `SDK_INT >= TIRAMISU`; `enableOnBackInvokedCallback="true"` | Code audit & Live API 36 |
| **Android 14 (API 34)** | Mandatory foreground service type (`FOREGROUND_SERVICE_MEDIA_PLAYBACK`); Selected Photos Access (`READ_MEDIA_VISUAL_USER_SELECTED`) | `<uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" />` & `android:foregroundServiceType="mediaPlayback"` on `PlaybackService`; `READ_MEDIA_VISUAL_USER_SELECTED` declared and checked in both `MediaLibraryRepository` and `MainActivity` | Manifest, Code audit, Live API 36 |
| **Android 15 (API 35)** | Edge-to-edge enforced by default; 16 KB memory page-size readiness | `enableEdgeToEdge()` called in `MainActivity.onCreate()`; Compose `Scaffold` & `statusBarsPadding()` / `navigationBarsPadding()` consume insets cleanly; pure Kotlin/Media3 APK ships zero unaligned native `.so` libraries (`jniLibs.useLegacyPackaging = false`) | Build audit & Live API 36 |
| **Android 16 (API 36)** | Adaptive layout / large-screen orientation rules; deprecation of `View.announceForAccessibility`; predictive back default | Large-screen `sw >= 600dp` guard added around `requestedOrientation`; all 4 `announceForAccessibility` calls migrated to Compose `AccessibilityLiveRegion` (`LiveRegionMode.Polite`); Compose `BackHandler` integrates cleanly with predictive back | **Live-verified on Android 16 (API 36) emulator** |
| **Android 17 (API 37)** | **Background Audio Hardening** (background audio/focus restricted unless routed through compliant active UI or `MediaSession` + `mediaPlayback` FGS); **RemoteViews / Notification Bitmap Ceiling**; mandatory large-screen resizability (`sw >= 600dp`, no opt-out); `targetSdk = 37` | All playback executes inside `PlaybackService : MediaSessionService` (`foregroundServiceType="mediaPlayback"`) with ExoPlayer `setAudioAttributes(USAGE_MEDIA, handleAudioFocus = true)` and `DefaultMediaNotificationProvider`; artwork decoding bounded to `maxDim = 512px` (`PlayerViewModel.decodeBoundedArtwork`) and `maxDim = 256px/480px` (`ThumbnailLoader`); `resizeableActivity="true"` + `sw >= 600dp` orientation guard; compiled & targeted with `android-37.0` | **Live-verified on Android 17 (API 37) emulator (`Pixel_API37`)**: `8/8` Compose Semantics PASS, `7/7` languages, Audio + Speeds, `4/4` Predictive Back, YouTube 20 results, `200%` font scale, TalkBack bound, `0` FATAL/ANR *(Physical API 37 device & hardware H.264 decoder: Pending physical device)* |

---

## 5. Dependency & Toolchain Compatibility Audit

| Component | Version | Min SDK Requirement | Status |
| :--- | :--- | :--- | :--- |
| Android Gradle Plugin (AGP) | `9.0.1` | — | Builds cleanly with `compileSdk = 37` (emits non-blocking advisory that AGP 9.0.1 was tested up to 36.1) |
| Kotlin / Compose Compiler | `2.3.20` | JVM 17 | Clean compile (`0` errors) |
| `com.android.tools:desugar_jdk_libs_nio` | `2.1.5` | API 21+ | Backports `java.time`, `java.nio`, and `URLEncoder.encode(String, Charset)` safely on API 23–32 |
| `androidx.compose:compose-bom` | `2026.03.01` | API 21+ | Manifest merger succeeds cleanly at `minSdk = 23` |
| `androidx.core:core-ktx` | `1.18.0` | API 23 | Exact match for `minSdk = 23` |
| `androidx.activity:activity-compose` | `1.13.0` | API 23 | Exact match for `minSdk = 23` |
| `androidx.lifecycle:lifecycle-*` | `2.10.0` | API 23 | Exact match for `minSdk = 23` |
| `androidx.media3:media3-*` | `1.11.1` | API 23 | ExoPlayer, HLS, DASH, RTSP, SmoothStreaming, RTMP, OkHttp, UI, Session — all merge cleanly at `minSdk = 23` |
| `androidx.documentfile:documentfile` | `1.1.0` | API 21+ | SAF folder/tree access across API 23–37 |
| `com.squareup.okhttp3:okhttp` | `4.12.0` | API 21+ | TLS/HTTP streaming & YouTube data source |
| `com.github.TeamNewPipe:NewPipeExtractor` | `v0.27.0` | Desugared API 21+ | Live YouTube search & stream resolution verified on Android 16 |

---

## 6. Automated Test, Lint & Live Emulator Verification Results

### 6.1 Unit Tests (`:app:testDebugUnitTest`) — **82 / 82 PASS**
| Test Suite | Tests | Failures | Errors |
| :--- | :---: | :---: | :---: |
| `BackupAndFeatureTest` | 11 | 0 | 0 |
| `HistoryAndIncompleteTest` | 6 | 0 | 0 |
| `MediaLibraryFilterTest` | 3 | 0 | 0 |
| `ModelsTest` | 11 | 0 | 0 |
| `AudioSpeedAndDelayTest` | 4 | 0 | 0 |
| `ResumePositionTest` | 7 | 0 | 0 |
| `SubtitleExporterTest` | 7 | 0 | 0 |
| `SubtitleParserTest` | 11 | 0 | 0 |
| `PlaylistIOTest` | 7 | 0 | 0 |
| `TimeFormatTest` | 9 | 0 | 0 |
| `YouTubeSearchServiceTest` | 6 | 0 | 0 |
| **TOTAL** | **82** | **0** | **0** |

### 6.2 Android Lint (`:app:lintDebug`) — **0 Errors, 0 Fatals**
- **Errors:** `0` | **Fatals:** `0` | **`NewApi`:** `0` | **`InlinedApi`:** `0` | **`ScopedStorage`:** `0` | **`ForegroundServiceType`:** `0`
- **Non-blocking Advisories (`55` warnings, `4` hints):**
  - `PictureInPictureIssue` (`1`): recommends calling `setAutoEnterEnabled(true)` and `setSourceRectHint(...)` on API 31+ for smoother gesture PiP (current `onUserLeaveHint()` PiP remains functional across API 24–37).
  - `ConfigurationScreenWidthHeight` (`6`): advises migrating `LocalConfiguration.current.screenWidthDp` to `LocalWindowInfo.current.containerSize` in Compose.
  - Standard maintenance advisories (`GradleDependency`, `NewerVersionAvailable`, `UseKtx`, `MonochromeLauncherIcon`, `IntentFilterUniqueDataAttributes`, `AppLinkWarning`).

### 6.3 Localization Parity Check (All 7 Languages)
Verified across `android/app/src/main/assets/i18n/{ar,en,es,fr,it,pt,tr}.json`:
- **`627 / 627` keys present in every language**, `0` missing keys, `0` extra keys, `0` blank values.
- All 7 languages (`العربية` RTL, `English`, `Français`, `Italiano`, `Español`, `Português (Brasil)`, `Türkçe`) verified live on the Android 16 emulator with screenshots in `Android_Screenshots/Languages/`.

### 6.4 Live Runtime Testing on Android 16 (`Pixel_API_Test`, API 36)
All flows executed against the freshly built, signed API 23–37 Release APK (`M S Media Player 4.1 Release.apk`):
- **Home & Navigation:** Browse Media unified sheet (File, Folder, URL, YouTube), Library badge (`8 videos · 12 audio`), Incomplete Content badge, History quick action, MiniPlayer bar, persistent 5-tab bottom navigation — **PASS**.
- **Media Playback:** Real local audio (`tone120.wav`, `Very Long Audiobook Chapter 04...mp3` with embedded cover art, `qa_short_5s.wav`) and real local video (`sample-long.mp4` portrait & fullscreen landscape with translucent overlay controls) — **PASS**.
- **Pitch-Preserved Speed & Audio DSP:** Verified 1.25× live playback speed selection via Media3 `SonicAudioProcessor`, Equalizer dialog, Audio Delay (`±2000 ms`) dialog, Sleep Timer dialog, Bookmarks dialog, A-B Loop dialog, Custom Seek Step dialog — **PASS**.
- **History & Incomplete Content Lifecycle:** Verified independent operation recording for repeated plays of `tone120.wav` (`#1 4:02 AM`, `#2 4:04 AM` with 12-hour formatting and `"Other operations for this item"` sheet) and verified that playing 5-second `qa_short_5s.wav` to completion automatically removed it from Incomplete Content while keeping its History record intact — **PASS**.
- **Live YouTube Search:** Executed live YouTube search via built-in NewPipeExtractor returning `19 results` with rendered thumbnails and durations — **PASS**.
- **Visual Themes:** Verified Light, Dark, and High Contrast (pure-black surface with high-contrast outlines and gold accents) across Home, Settings, and Player — **PASS**.
- **Accessibility & Keyboard:** Verified visible keyboard Tab focus ring on Home tiles (`Home/05_home_keyboard_focus_indicator_ar.png`), verified live TalkBack service binding (`dumpsys accessibility` confirmed `TalkBackService` bound with `FEEDBACK_SPOKEN, FEEDBACK_HAPTIC, FEEDBACK_AUDIBLE`), and verified `AccessibilityLiveRegion` compiles/runs with zero crashes — **PASS**.
- **Stability (`logcat -d`):** **`0` `FATAL EXCEPTION`**, **`0` app ANRs** across the entire multi-screen test run — **PASS**.

---

## 7. Known Limitations & Untested Environments (Explicit Disclosure)

1. **Physical Android Hardware Verification (API 23 / 36 / 37) — NOT VERIFIED:** While live emulator runtime testing has now been completed and passed across all three boundary API levels (**Android 6.0 `Pixel_API23`**, **Android 16 `Pixel_API_Test`**, and **Android 17 `Pixel_API37`**), no physical Android phone was attached; live spoken TalkBack listening, tactile Explore-by-Touch ergonomics, and real physical hardware video decoding remain pending human testing (`ANDROID_MANUAL_ACCEPTANCE_CHECKLIST.md`).
2. **Android 17 Headless Emulator Virtual H.264 Decoder:** Under headless `-gpu swiftshader_indirect`, Android 17's virtual `c2.goldfish.h264.decoder` returned `ERROR_CODE_DECODING_FAILED` for `sample-long.mp4` (app displayed its localized error card gracefully with `0` crashes), whereas Android 6.0 (`Pixel_API23`) and Android 16 (`Pixel_API_Test`) decoded and rendered H.264 video live.
3. **AGP 9.0.1 Advisory for `compileSdk = 37`:** AGP `9.0.1` emits a non-blocking warning noting official testing up to `compileSdk 36.1`. Upgrading AGP to a release officially supporting API 37 once available will silence this warning.
4. **API 31+ Gesture Picture-in-Picture Enhancement (Optional):** Implementing `setAutoEnterEnabled(true)` and `setSourceRectHint(...)` in `MainActivity.kt` on API 31+ will resolve the remaining `PictureInPictureIssue` Lint warning and make swipe-up PiP transitions smoother.
5. **Compose `LocalWindowInfo.current.containerSize` Migration (Optional):** Updating the 6 `LocalConfiguration.current.screenWidthDp/HeightDp` reads flagged by Lint will further modernize multi-window/freeform resizing on tablets and desktop-mode Android 16/17 devices.
