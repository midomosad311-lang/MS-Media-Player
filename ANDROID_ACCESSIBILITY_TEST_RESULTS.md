# M S Media Player 4.1 (Android) — Accessibility Test Results

**Application:** `com.msmedia.player` v4.1 (`versionCode = 41`)  
**Scope:** Android accessibility audit, regression tests, Compose semantics tests, and live Android 16 (API 36) emulator verification  
**Date:** December 2026  

---

## 1. Test Execution Summary (Separated by Verification Method)

| Test Category | Verification Type | Tool / Suite | Result | Details |
| :--- | :--- | :--- | :---: | :--- |
| **JVM Unit Tests** | Automated (JVM) | `:app:testDebugUnitTest` | **PASS (`87 / 87`)** | `0` failures, `0` errors, `0` skipped (+5 new accessibility & spoken-duration tests vs. `82` baseline) |
| **Compose Semantics Instrumented Tests** | Automated (API 36 Emulator) | `AccessibilitySemanticsTest` (`AndroidJUnitRunner`) | **PASS (`8 / 8`)** | All 8 Compose semantics regression tests passed (`42.7s`, exit code `0`) |
| **Android Static Lint** | Static Analysis | `:app:lintDebug` | **PASS (`0` Errors)** | `0` Errors, `0` Fatals, `0` `NewApi`, `0` `InlinedApi` (`56` warnings, `4` hints) |
| **7-Language Catalog Parity** | Automated (JVM) | `BackupAndFeatureTest` + `AccessibilityCatalogTest` | **PASS (`659 × 7`)** | `0` missing keys, `0` blank strings, `0` placeholder mismatches, `0` hex leaks across `ar, en, es, fr, it, pt, tr` |
| **Build, SDK & Dual APK Signing** | Static / Build | `:app:assembleRelease`, `apksigner`, `aapt2` | **PASS** | `minSdk=23`, `compileSdk=37`, `targetSdk=37`, `desugar_jdk_libs_nio:2.1.5`, v1 (JAR) + v2 signed, `4,969,918` bytes (`SHA-256: d61cba25...6d`) |
| **Live Release APK Node & Focus Audit** | Emulator (API 36) | `uiautomator` + `adb` on `Pixel_API_Test` | **PASS (22 states)** | `0` true unlabeled interactive app controls, `0` app-level English/hex leaks in Arabic, keyboard `KEYCODE_TAB` RTL order verified |
| **Keyboard Dialog & Sheet Focus Restoration** | Emulator (API 36) | Hardware `KEYCODE_TAB` / `KEYCODE_BACK` / `KEYCODE_ENTER` | **PASS (`5 / 5` keyboard paths)** | Exact focus return (`restored_exact=True`) on `LanguageSwitcherDialog` (`BACK` & `ENTER` on Cancel), `BrowseMediaSheet` (`BACK` & `ENTER` on Close), and `PlayerMoreOptionsSheet` (`BACK`). Touch-tap dismissal enters Android touch mode (`focused=None`, expected) |
| **200% System Font Scale + Larger Controls** | Emulator (API 36) | `font_scale=2.0` + `Larger controls` ON (`uiautomator` + visual review) | **PASS (22 AR/EN views)** | `0` horizontal overflows, `0` unlabeled app clickables, `0` crashes/ANRs; `54.1dp` outer & `70.1dp` Play/Pause transport buttons; stacked time/speed/seek rows; all 8 feature dialogs verified scrollable |
| **Live 7-Language UI Switching** | Emulator (API 36) | Signed Release APK on Android 16 (API 36) | **PASS (`7 / 7`)** | `ar`, `en`, `fr`, `es`, `it`, `pt`, `tr` all switched live without restart or crash |
| **Live `TalkBackService` Binding & Stability** | Emulator (API 36) | `dumpsys accessibility` + `logcat` on API 36 | **PASS (Service Bound)** | `TalkBackService` bound, `touchExplorationEnabled=true`, `0` `FATAL EXCEPTION`, `0` app ANRs |
| **Screenshot Integrity & Accuracy Audit** | Automated + Visual | Pillow + SHA-256 + Direct Visual Review | **PASS (`70 / 70`)** | `13_settings_accessibility_ar.png` corrected; `0` invalid PNGs, `0` duplicates, `0` Windows screenshots |
| **Real TalkBack Spoken Audio (AR RTL & EN LTR)** | Physical Device (Human) | Google TalkBack audio on physical Android phone | **NOT VERIFIED** | No physical Android device attached; step-by-step blind-accessible checklist in `ANDROID_MANUAL_ACCEPTANCE_CHECKLIST.md` Suite A |
| **Live TalkBack Cursor Focus Restoration** | Physical Device (Human) | TalkBack green accessibility cursor on dialog/sheet close | **NOT VERIFIED** | Keyboard focus verified on emulator (`PASS`), but live TalkBack touch accessibility-focus cursor return requires physical testing (Checklist Suite B) |
| **200% Font Scale + Larger Controls Under Live TalkBack** | Physical Device (Human) | Physical phone + TalkBack swipe/scroll & Explore-by-Touch | **NOT VERIFIED** | Emulator layout/bounds verified (`PASS`), but physical TalkBack swipe-scroll ergonomics remain pending (Checklist Suite C) |
| **Android 6.0 (API 23) Live Emulator Runtime** | Emulator (API 23 — `Pixel_API23`) | Signed Release APK + `AccessibilitySemanticsTest` (`ro.build.version.release=6.0`, `sdk=23`) | **PASS (Emulator — 2 bugs fixed)** | **`8 / 8` Compose Semantics PASS**, v1 JAR Release install PASS, `7 / 7` live languages, MediaStore Audio/Video + thumbnails + Favorite/Queue, Audio + `4 / 4` Speeds (`0.75×`–`2.0×`), live H.264 Video Portrait & Fullscreen (`error_card=False`), `BrowseMediaSheet` & `PlayerMoreOptionsSheet` (`unlab=0`, fixed via `AppModalBottomSheet`), YouTube Search (**18 results**, fixed via `desugar_jdk_libs_nio:2.1.5`), History 12h AM/PM, Settings Accessibility, `200%` font scale (`overflow=0`, `unlab=0`), **`0` FATAL/ANR** *(Note: Google TalkBack APK is not preinstalled in API 23 emulator image; physical API 23 device remains `NOT VERIFIED`)* |
| **Android 6.0 (API 23) Physical Device Runtime** | Physical Device (API 23) | Real Android 6.0 phone | **NOT VERIFIED** | Emulator runtime passed above; physical Android 6.0 TalkBack & hardware playback remain pending physical hardware (Checklist `MT-D01`–`MT-D02`) |
| **Android 17 (API 37) Live Emulator Runtime** | Emulator (API 37 — `Pixel_API37`) | Signed Release APK + `AccessibilitySemanticsTest` (`ro.build.version.release=17`, `sdk=37`) | **PASS (Emulator)** | **`8 / 8` Compose Semantics PASS**, Release install + 4 granular permissions, `7 / 7` languages, Library Favorite/Queue, Audio + Speeds (`0.75×`–`2.0×`), Fullscreen UI (`إنهاء ملء الشاشة`), `4 / 4` Predictive Back routes, History 12h AM/PM, YouTube (`20` results), `200%` font scale (`overflow=0`, `unlab=0`), `TalkBackService` bound, `0` FATAL/ANR *(Note: virtual `c2.goldfish.h264.decoder` errored gracefully under `-gpu swiftshader_indirect`; physical Android 17 device remains `NOT VERIFIED`)* |
| **Android 17 (API 37) Physical Device Runtime** | Physical Device (API 37) | Real Android 17 hardware | **NOT VERIFIED** | Emulator runtime passed above; physical Android 17 spoken TalkBack & hardware video decoding remain pending physical hardware (Checklist `MT-D03`–`MT-D04`) |

---

## 2. JVM Unit Test Breakdown (`87 / 87 PASS`)

Executed via `.\gradlew.bat :app:testDebugUnitTest --console=plain`:

| Test Suite | Tests | Failures | Errors | Focus |
| :--- | :---: | :---: | :---: | :--- |
| `AccessibilityCatalogTest` *(NEW)* | 3 | 0 | 0 | All 36 new accessibility keys present/non-blank/placeholder-safe across all 7 languages; distinct color names with zero `#` hex leaks; Arabic uses localized units and non-Latin A/B labels |
| `TimeFormatTest` *(UPDATED)* | 11 | 0 | 0 | Includes 2 new tests for `spokenDuration(0, ...)` across all 7 languages (regression for French `"0 secondes"` / Portuguese `"0 segundos"`) and singular/plural forms |
| `BackupAndFeatureTest` | 11 | 0 | 0 | Full `659`-key parity across all 7 JSON catalogs, backup round-trip, audio/video separation, delay processor |
| `AudioSpeedAndDelayTest` | 4 | 0 | 0 | Playback speed clamping, pitch preservation, PCM delay processor integrity |
| `HistoryAndIncompleteTest` | 6 | 0 | 0 | Independent history operations, 12-hour formatting, incomplete content completion auto-removal |
| `MediaLibraryFilterTest` | 3 | 0 | 0 | Video/audio filtering, sorting, folder grouping |
| `ModelsTest` | 11 | 0 | 0 | Data serialization and custom quick-skip parser validation |
| `PlaylistIOTest` | 7 | 0 | 0 | M3U/M3U8 import/export |
| `ResumePositionTest` | 7 | 0 | 0 | Resume offset policy and completion clearing |
| `SubtitleExporterTest` | 7 | 0 | 0 | TXT, SRT, DOCX, PDF export |
| `SubtitleParserTest` | 11 | 0 | 0 | SRT, WebVTT, ASS/SSA parsing & encoding |
| `YouTubeSearchServiceTest` | 6 | 0 | 0 | YouTube search parsing & fallback behavior |
| **Total** | **87** | **0** | **0** | **100% PASS** |

---

## 3. Jetpack Compose Instrumented Semantics Tests (`8 / 8 PASS`)

Executed on **Android 16 (API 36)** emulator (`sdk_gphone64_x86_64`, `1080×2400`, `420dpi`) via:
```text
adb shell am instrument -w -r -e class com.msmedia.player.AccessibilitySemanticsTest com.msmedia.player.test/androidx.test.runner.AndroidJUnitRunner
```

| # | Test Method | Result | Verified Semantics Behavior |
| :---: | :--- | :---: | :--- |
| 1 | `paletteDialogs_announceHumanColorNamesNotHexCodes` | **PASS** | Zero `#` hex codes in `PaletteDialog` (`ColorPalette + BackgroundPalette`); Arabic `"أبيض"` and `"شفاف"` announced cleanly |
| 2 | `disabledPlaybackButton_isAnnouncedAsDisabled_andPlayPauseExposesState` | **PASS** | Disabled `PlaybackIconButton` exposes `Disabled`; Play/Pause exposes `StateDescription = "Playing"` with no duplicated `OnClick` label |
| 3 | `abLoopDialog_clearEnabledWhenPointSet` | **PASS** | Point A announces spoken `"Point A: 5 seconds"`, Point B announces `"Point B: Not set"`, Clear button enabled |
| 4 | `selectableChip_supportsTabRoleAndSelectedState` | **PASS** | `SelectableChip` exposes `Role.Tab`, `Selected = true`, and no duplicated `OnClick` label |
| 5 | `libraryMediaCard_exposesPlayFavoriteAndQueueAsIndependentNodes` | **PASS** | Regression for `A11Y-01`: Play row (with spoken duration `"2 minutes, 5 seconds"`), Favorite (`ToggleableState.On`), and Add to Queue are 3 independent clickable sibling nodes |
| 6 | `youTubeResultCard_exposesPlayAndOpenExternalButtons` | **PASS** | Regression for `A11Y-01`: `Play: Demo Video` and `Open in YouTube: Demo Video` are independent clickable buttons + spoken duration `"1 minute, 1 second"` |
| 7 | `audioDelayDialog_arabicUsesLocalizedUnitsAndDescriptiveStepButtons` | **PASS** | Zero `"ms"` strings in Arabic; `"مللي ثانية"`, descriptive decrease/increase step buttons, and `Heading` on dialog title verified |
| 8 | `abLoopDialog_arabicHasNoLatinPlaceholdersAndClearIsDisabledWhenUnset` | **PASS** | Zero `"—"` or `"A:"` in Arabic; `"النقطة أ: غير محددة"`, `"النقطة ب: غير محددة"`, and Clear button `isNotEnabled()` verified |

---

## 4. Live Release APK Accessibility Audit on Android 16 (API 36)

Tested directly on the signed Release APK (`M S Media Player 4.1 Release.apk`, `SHA-256: 9f5d23b0973c7707100394d6f25f3f308109968dca9b144d8955901fc07122c0`):

| Audited Screen / Dialog | Lang | Clickables | True Unlabeled | App Leaks | Key Checks Verified |
| :--- | :---: | :---: | :---: | :---: | :--- |
| Home Screen | `ar` | 11 | 0 | 0 | All interactive bounds `>= 48dp`; `KEYCODE_TAB` RTL traversal walked 6 items in logical order (`البحث` → `تصفح الوسائط` → `المكتبة` → `المحتوى غير المكتمل` → `السجل` → recent audio) |
| Browse Media Sheet | `ar` | 7 | 0 | 0 | `Drag handle` eliminated (`False`); localized Close button `"إغلاق"` present & dismissed sheet (note: 1 M3 internal OS-locale scrim string `Close sheet` observed on English-OS emulator) |
| Library — Video Tab | `ar` | 28 | 0 | 0 | `Favorite=5`, `AddToQueue=5` independent sibling buttons confirmed live |
| Library — Folders Tab | `ar` | 18 | 0 | 0 | `Play-folder=5` independent sibling buttons confirmed live |
| Library — Audio Tab | `ar` | 29 | 0 | 0 | `Favorite=5` (with `checkable=True`), `AddToQueue=5` confirmed live |
| Audio Player Screen | `ar` | 9 | 0 | 0 | `SeekBar` (`موضع التشغيل`), Speed `Spinner`, Volume `SeekBar`, Play/Pause `Button`, `المزيد من الخيارات` last at bottom |
| More Options Sheet (Audio) | `ar` | 13 | 0 | 0 | Localized Close button, `"تكرار أ-ب"` shows `"متوقف"`, video tools strictly hidden for audio |
| Audio Delay Dialog | `ar` | 5 | 0 | 0 | `localized_ms=True` (`0 مللي ثانية`), `decrease_desc=True`, `increase_desc=True`, zero `"ms"` |
| A-B Loop Dialog | `ar` | 4 | 0 | 0 | `point_a_ar=True`, `point_b_ar=True`, `clear_disabled=True`, zero `"A: —"` |
| Video Player (Portrait) | `ar` | 14 | 0 | 0 | Single Fullscreen button (`count = 1`, duplicate removed) |
| More Options Sheet (Video) | `ar` | 15 | 0 | 0 | Video & Subtitles tools shown cleanly |
| Subtitles Dialog (Video) | `ar` | 10 | 0* | 0 | Human Arabic color name `"أبيض"` confirmed, zero `#FF` hex codes (*1 edge-clipped scroll item at dialog bottom viewport boundary) |
| Video Player (Fullscreen Landscape) | `ar` | 14 | 0 | 0 | `exit_fullscreen_label_found=True` (`إنهاء ملء الشاشة`), physical-LTR 5-button transport bar (`48×48dp` each), `SeekBar` (`موضع التشغيل`) |
| Playlists Screen | `ar` | 16 | 0 | 0 | Item-qualified Smart Playlist buttons (`تشغيل: أُضيف حديثًا`, `إضافة إلى القائمة: أُضيف حديثًا`) |
| History Screen | `ar` | 17 | 0 | 0 | Item-qualified Play/Remove buttons, merged HeroStat |
| Incomplete Content Screen | `ar` | 17 | 0 | 0 | Decorative progress bar hidden from TalkBack; spoken summary + title-qualified actions |
| Settings Overview | `ar` | 16 | 0 | 0 | All section cards cleanly labeled |
| Settings — Subtitles | `ar` | 16 | 0 | 0 | Human Arabic color names (`أبيض`, `أسود داكن شبه شفاف`) verified visually & in tree |
| Settings — Accessibility | `ar` | 12 | 0 | 0 | Header `"الإتاحة"`, `"دعم قارئ الشاشة"` + `"مفعّل دائمًا"`, all 3 switches confirmed (`13_settings_accessibility_ar.png` fixed) |
| Home Screen | `en` | 17 | 0 | 0 | Complete English LTR layout and labels |
| Settings — Accessibility | `en` | 12 | 0 | 0 | Header `"Accessibility"`, `"Screen reader support"` + `"Always enabled..."`, all 3 switches confirmed (`14_settings_accessibility_en.png`) |
| 7-Language Live Switch | `fr,es,it,pt,tr,ar` | — | — | — | `6 / 6` live switches (+ `en` = `7 / 7`) verified immediately on screen with zero crashes |

### Live `TalkBackService` Check
- Enabled `com.google.android.marvin.talkback/com.google.android.marvin.talkback.TalkBackService` via `settings put secure`.
- `dumpsys accessibility` confirmed:
  - `touchExplorationEnabled=true`
  - `Bound services: Service[label=TalkBack, feedbackType[FEEDBACK_SPOKEN, FEEDBACK_HAPTIC, FEEDBACK_AUDIBLE]]`
- Sent hardware navigation events (`KEYCODE_TAB`, `KEYCODE_DPAD_DOWN`, `KEYCODE_DPAD_RIGHT`) while app process (`PID 6294`) remained responsive with **`0` `FATAL EXCEPTION`** and **`0` app ANRs** in `logcat`.

### Phase 1 Live Release-Readiness Checks on Android 16 (API 36) Emulator

Executed directly on the signed Release APK (`M S Media Player 4.1 Release.apk`, raw log archived in QA package as `test_logs/android_phase1_font200_focus_log.txt`; no physical Android device attached and only API 36 emulator installed locally):

#### A. Hardware Keyboard Dialog & Bottom-Sheet Focus Restoration (`KEYCODE_TAB` / `KEYCODE_BACK` / `KEYCODE_ENTER`)

| Dialog / Bottom Sheet | Dismissal Method | Trigger Before Open | Focused Node After Dismiss | Exact Focus Restored? | Next `KEYCODE_TAB` Target | Result |
| :--- | :--- | :--- | :--- | :---: | :--- | :---: |
| `LanguageSwitcherDialog` (`AlertDialog`, AR) | `KEYCODE_BACK` | `تغيير اللغة` (`Button`) | `تغيير اللغة` (`Button`) | **Yes** | `البحث` (`Button`) | **PASS (Keyboard)** |
| `LanguageSwitcherDialog` (`AlertDialog`, EN) | `KEYCODE_ENTER` on `Cancel` | `Switch language` (`Button`) | `Switch language` (`Button`) | **Yes** | `Search` (`Button`) | **PASS (Keyboard)** |
| `BrowseMediaSheet` (`ModalBottomSheet`, AR) | `KEYCODE_BACK` | `تصفح الوسائط...` (`View`) | `تصفح الوسائط...` (`View`) | **Yes** | `المكتبة...` (`View`) | **PASS (Keyboard)** |
| `BrowseMediaSheet` (`ModalBottomSheet`, AR) | `KEYCODE_ENTER` on `إغلاق` | `تصفح الوسائط...` (`View`) | `تصفح الوسائط...` (`View`) | **Yes** | `المكتبة...` (`View`) | **PASS (Keyboard)** |
| `PlayerMoreOptionsSheet` (`ModalBottomSheet`, AR) | `KEYCODE_BACK` | `المزيد من الخيارات` (`View`) | `المزيد من الخيارات` (`View`) | **Yes** | `رجوع` (`Button`) | **PASS (Keyboard)** |
| `LanguageSwitcherDialog` / `BrowseMediaSheet` | Touch tap (`input tap`) on Cancel/Close | Trigger focused | `None` (Android touch mode entered) | N/A (Touch mode) | Logical Home item | **Expected Android Behavior** |

> **Honest Scope Boundary:** The table above verifies Android **hardware keyboard input focus** restoration on the API 36 emulator. Live **Google TalkBack green accessibility-cursor focus restoration** on a physical phone remains **`NOT VERIFIED`** and is covered in `ANDROID_MANUAL_ACCEPTANCE_CHECKLIST.md` Suite B.

#### B. 200% System Font Scaling (`font_scale = 2.0`) + Larger Controls (`أزرار أكبر` ON) Audit

| Audited Screen / Dialog at `font_scale = 2.0` + Larger Controls | Lang | Clickables | Horizontal Overflows | True Unlabeled App Controls | Visual & Layout Verification | Result |
| :--- | :---: | :---: | :---: | :---: | :--- | :---: |
| Home Screen | `ar`, `en` | 11 / 10 | 0 | 0 | Quick actions cleanly adapt to 1 full-width column; blue focus ring crisp; bottom tabs ellipsize cleanly visually while keeping full TalkBack labels | **PASS (Emulator)** |
| Library — Video & Audio Tabs | `ar`, `en` | 21 / 30 | 0 | 0 | All media rows, Favorite toggles, and Add-to-Queue buttons readable without horizontal clipping (note: scrollable `LazyColumn` cards scroll cleanly behind fixed `MiniPlayer` as expected in M3 `Scaffold`) | **PASS (Emulator)** |
| Audio Player (Top, Controls, Bottom) | `ar` | 3 / 9 / 9 | 0 | 0 | Elapsed/Remaining/Total stack into 3 vertical rows; Speed (`351.2×89.1dp`) & Seek Step (`351.2×102.9dp`) stack full-width; 5-button LTR transport bar fits cleanly (`54.1×54.1dp` outer buttons, `70.1×70.1dp` Play/Pause) | **PASS (Emulator)** |
| Video Player (Portrait) | `ar` | 13 | 0 | 0 | Video viewport, controls, and bottom `More options` clean with zero clipping | **PASS (Emulator)** |
| More Options Sheet (Audio & Video) | `ar`, `en` | 9 / 13 | 0 | 0 | All options scroll cleanly; `0` app leaks (`1` M3 internal scrim node already documented in `A11Y-04`) | **PASS (Emulator)** |
| Audio Delay, Sleep Timer, A-B Loop, Equalizer, Subtitles Dialogs | `ar` | 4–6 | 0 | 0 | `FlowRow` wraps step buttons cleanly; `SleepTimerDialog` stacks custom minutes input vertically; all dialogs verified in Kotlin source to use `.verticalScroll(rememberScrollState())` so bottom controls stay reachable by scrolling | **PASS (Emulator)** |
| Playlists, History, Incomplete Content, Settings Overview, Settings Accessibility | `ar`, `en` | 8–14 | 0 | 0 | `Larger controls` switch visually ON in both AR and EN; `0` overflows, `0` crashes, `0` ANRs (`logcat` FATAL/ANR = `0`) | **PASS (Emulator)** |

---

## 5. Build, SDK & Signing Verification

- **No APK rebuild was required** during Phase 1 release-readiness verification because zero new Android source defects were discovered.
- **Signed Release APK:** `android/release/M S Media Player 4.1 Release.apk` (also in `android/dist/`)
  - Size: `4,953,544` bytes (`4.72 MiB`)
  - SHA-256: `9f5d23b0973c7707100394d6f25f3f308109968dca9b144d8955901fc07122c0`
  - `apksigner verify`: **v1 (JAR) = `true`**, **v2 = `true`**, `Number of signers: 1`
  - `aapt2 dump badging`: `package='com.msmedia.player'`, `versionCode='41'`, `versionName='4.1'`, `minSdkVersion='23'`, `targetSdkVersion='37'`, `compileSdkVersion='37'`
- **Debug APK:** `android/dist/M S Media Player 4.1 Debug.apk`
  - Size: `21,444,128` bytes (`20.45 MiB`)
  - SHA-256: `0327ff081015371bbc6a8a1cd72cba440b2c8ee565053da2d7becd399f072357`

---

## 6. Remaining Manual Testing Requirements (`NOT VERIFIED`)

Complete, blind-tester-accessible step-by-step instructions (containing exact navigation paths, expected Arabic and English TalkBack announcements, focus criteria, `PASS`/`FAIL`/`NOT VERIFIED` rules, and defect recording forms — with zero reliance on visual screenshots) are documented in **`ANDROID_MANUAL_ACCEPTANCE_CHECKLIST.md`**.

The 4 remaining `NOT VERIFIED` physical-device suites are:

1. **Suite A — Real TalkBack Spoken-Audio Verification (Arabic RTL & English LTR, `MT-A01`–`MT-A10`):** Physical Android phone with Google TalkBack audio enabled, verifying actual Arabic & English spoken phrasing, pause rhythm, slider scrubbing, audio speed clarity, and zero duplicate action speech.
2. **Suite B — Interactive TalkBack Accessibility-Cursor Focus Restoration (`MT-B01`–`MT-B05`):** Physical-device verification that TalkBack's green accessibility cursor enters dialog/sheet headings on open and returns cleanly to the launching control after Close/Cancel double-tap and Back gesture dismissal.
3. **Suite C — Physical-Device 200% System Font Scaling & Larger Controls Under Live TalkBack (`MT-C01`–`MT-C04`):** Physical-device swipe-to-scroll and Explore-by-Touch confirmation complementing the passed Android 16 emulator `font_scale = 2.0` audit.
4. **Suite D — Android 6.0 (API 23) & Android 17 (API 37) Physical/Live Runtime (`MT-D01`–`MT-D04`):** Live installation and runtime testing on an actual Android 6.0 (API 23) device (`READ_EXTERNAL_STORAGE`, v1 JAR signing, audio/video/TalkBack) and an Android 17 (API 37) device or official API 37 emulator image (`READ_MEDIA_VISUAL_USER_SELECTED`, Predictive Back, large-screen orientation behavior, TalkBack).
