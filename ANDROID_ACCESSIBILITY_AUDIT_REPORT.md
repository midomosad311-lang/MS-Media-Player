# M S Media Player 4.1 (Android) — Comprehensive TalkBack Accessibility Audit Report

**Application:** M S Media Player (Android)  
**Package / Version:** `com.msmedia.player` · Version `4.1` (`versionCode = 41`)  
**SDK Configuration:** `minSdk = 23` (Android 6.0), `compileSdk = 37` (Android 17), `targetSdk = 37`  
**Scope:** Android application ONLY (zero Windows files modified)  
**Audit Date:** December 2026  

---

## 1. Executive Summary

This report documents a line-by-line Jetpack Compose accessibility audit, real defect remediation, automated Compose semantics verification, and live Android 16 (API 36) emulator testing for **M S Media Player 4.1 (Android)**.

- **Total Distinct Accessibility & Localization Defects Found:** **22 code defects** (`4` Critical, `9` High, `6` Medium, `3` Low) + **1 QA Screenshot Discrepancy (`SCR-01`)**.
- **Defects Resolved in Code:** **22 / 22** code defects fixed across 14 Kotlin UI/utility files and all 7 language catalogs (`ar`, `en`, `es`, `fr`, `it`, `pt`, `tr` — `659 / 659` keys with 100% parity).
- **QA Screenshot Discrepancy Resolved:** Confirmed that `Android_Screenshots/Settings/13_settings_accessibility_ar.png` previously captured the Playlists screen due to bottom-bar tap hit-testing; confirmed that an Accessibility Settings screen (`SEC_ACCESSIBILITY`) genuinely exists, recaptured `13_settings_accessibility_ar.png` cleanly, added `14_settings_accessibility_en.png`, `15_settings_subtitles_ar.png`, and `14_subtitles_dialog_ar.png`, and refreshed 4 updated dialog/sheet captures (`70` total verified PNGs, `0` duplicates, `0` Windows screenshots).
- **Automated & Emulator Verification:**
  - **JVM Unit Tests:** `87 / 87 PASS` (`0` failures, `0` errors, `0` skipped — up from `82` baseline with 5 new accessibility & multilingual spoken-duration regression tests).
  - **Jetpack Compose Instrumented Semantics Tests (`AccessibilitySemanticsTest`):** `8 / 8 PASS` on live Android 16 (API 36) emulator.
  - **Android Lint (`:app:lintDebug`):** `0` Errors, `0` Fatals, `0` `NewApi`, `0` `InlinedApi` (`56` non-blocking warnings, `4` hints).
  - **Live Release APK Node & Focus Audit:** Executed across 22 screen/dialog states in Arabic RTL and English LTR, plus live switching across all 7 languages (`7 / 7 PASS`), keyboard `KEYCODE_TAB` traversal, fullscreen landscape controls, and live `TalkBackService` binding (`0` `FATAL EXCEPTION`, `0` app ANRs).

---

## 2. Complete Accessibility Defect Inventory

### Severity Summary

| Severity | Count | Fixed | Notes |
| :--- | :---: | :---: | :--- |
| **Critical** | 4 | 4 | Swallowed child buttons, duplicated TalkBack click action speech, seek bar missing spoken position/duration, hardcoded English bottom-sheet `"Drag handle"` |
| **High** | 9 | 9 | Missing Play/Pause state, Fullscreen exit/duplicate button, inaccessible hidden video surface, hardcoded `"ms"`/`"A: —"`/`#FFFFFFFF` hex codes, stray progress bars, disabled button semantics, duplicate Playlist Open & generic list button labels |
| **Medium** | 6 | 6 | Wrong chip roles (`Button` instead of `Tab`/`RadioButton`), fullscreen speed menu state, `< 48dp` dialog buttons & missing headings, Settings Accessibility & password bullets, Home/History spoken summaries, `liveRegion` wrapping buttons |
| **Low** | 3 | 3 | Missing dialog title `heading()`, French/Portuguese `"0 seconds"` announcing `"1 seconde"` / `"1 segundo"`, technical EQ Hz/dB documentation |
| **QA Asset** | 1 | 1 | `13_settings_accessibility_ar.png` previously showed Playlists instead of Accessibility Settings |

---

### Critical Issues

#### `A11Y-01` — `SurfaceCard` erased child interactive buttons from TalkBack
- **Severity:** Critical
- **Affected Screens & Components:** `Common.kt` (`SurfaceCard`), `LibraryScreen.kt` (`LibraryMediaCard`, Folder cards), `SearchScreen.kt` (`YouTubeResultCard`)
- **Original Behavior:** Whenever `SurfaceCard` received both `onClick` and `accessibilityLabel`, its inner `Column` applied `Modifier.clearAndSetSemantics {}`. This completely wiped out all child interactive buttons from the Android Accessibility / TalkBack tree: **Favorite** and **Add to Queue** on every audio/video item in Library, **Play Folder** on every folder card, and **Play** / **Open in YouTube** on every YouTube search result were unreachable via TalkBack swipe navigation.
- **Implemented Correction:** Added `clearChildrenSemantics: Boolean = true` to `SurfaceCard`, and refactored `LibraryMediaCard`, Library Folder cards, and `YouTubeResultCard` to use non-clickable `SurfaceCard` containers where the media/folder info area is an independent clickable sibling node alongside independent `SmallIconButton` (`Favorite` with `ToggleableState`, `Add to queue`, `Play folder`) or `Button` / `OutlinedButton` (`Play`, `Open in YouTube`) sibling nodes, each carrying media-title-qualified labels.
- **Verification Method:** `AccessibilitySemanticsTest` (`libraryMediaCard_exposesPlayFavoriteAndQueueAsIndependentNodes`, `youTubeResultCard_exposesPlayAndOpenExternalButtons`) + live Android 16 Release APK `uiautomator` audit across Video (`Favorite=5, AddToQueue=5`), Audio (`Favorite=5, AddToQueue=5`), and Folders (`Play-folder=5`).
- **Final Result:** **PASS (Fixed & Verified)**
- **Remaining Limitations:** None for accessibility tree exposure; spoken rhythm with TalkBack on a physical phone remains pending human listening.

#### `A11Y-02` — `accessibleActionSemantics` duplicated full `contentDescription` as `onClick` label
- **Severity:** Critical
- **Affected Screens & Components:** `Common.kt` (`accessibleActionSemantics`, `accessibleClick`) — affecting every custom clickable row, chip, combo selector, mini-player, and bottom sheet option across the entire app
- **Original Behavior:** `this.onClick(label = label)` passed the full `contentDescription` (e.g., `"Playback speed: 1.0×"`) as the action label, causing TalkBack to append repetitive speech such as `"Playback speed: 1.0×, Double-tap to Playback speed: 1.0×"`.
- **Implemented Correction:** Added optional `onClickLabel: String? = null` defaulting to `null` and passed `onClickLabel` to `this.onClick(label = onClickLabel)`. TalkBack now uses its concise native activation hint (`"Double-tap to activate"`) without echoing the full description twice.
- **Verification Method:** `AccessibilitySemanticsTest` (`noDuplicatedClickLabel` matcher on `LibraryMediaCard`, `SelectableChip`, and `PlaybackIconButton`).
- **Final Result:** **PASS (Fixed & Verified)**
- **Remaining Limitations:** None.

#### `A11Y-03` — Portrait and fullscreen seek bars omitted current position & total duration and read raw `MM:SS`
- **Severity:** Critical
- **Affected Screens & Components:** `PlayerScreen.kt` (`SeekRow`, `FullscreenOverlayControls`, `positionAnnouncement`)
- **Original Behavior:** Both seek sliders set `contentDescription` to percentage only (`"Seek slider: 12%"`) without exposing current playback position or total duration on the slider node; fullscreen `setProgress` did not emit a spoken announcement; and `position_announcement` passed raw `MM:SS` (`TimeFormat.formatTime`) instead of natural spoken durations (`TimeFormat.spokenDuration`).
- **Implemented Correction:** Added localized `seek_slider_title` (`"Playback position"` / `"موضع التشغيل"`) as `contentDescription` and `seek_slider_state` (`"{0} of {1}, {2}"` / `"{0} من {1}، {2}"`) as `stateDescription` using `TimeFormat.spokenDuration` for elapsed and total duration plus percentage on both portrait and fullscreen sliders. Enabled spoken `announceFullscreenPosition` inside fullscreen `setProgress`, and updated all `position_announcement` calls to use `TimeFormat.spokenDuration`.
- **Verification Method:** `AccessibilityCatalogTest` (all 7 languages placeholder & non-blank check) + live Android 16 Release APK audit on Portrait Audio Player and Fullscreen Landscape Video Player.
- **Final Result:** **PASS (Fixed & Verified)**
- **Remaining Limitations:** Real-time TalkBack speech cadence during rapid volume-key slider scrubbing requires human spoken verification on a physical device.

#### `A11Y-04` — Hardcoded English `"Drag handle"` inside Material 3 bottom sheets in non-English languages
- **Severity:** Critical
- **Affected Screens & Components:** `Common.kt` (`AppBottomSheetDragHandle`, `SheetHeaderWithClose`), `HomeScreen.kt` (`BrowseMediaSheet`), `OptionsMenu.kt` (`PlayerMoreOptionsSheet`), `HistoryScreen.kt` (`ItemOperationsSheet`)
- **Original Behavior:** Material 3's default `BottomSheetDefaults.DragHandle()` exposed system-locale English `"Drag handle"` inside Arabic and other non-English bottom sheets, and sheets lacked a dedicated localized Close button in the sheet header.
- **Implemented Correction:** Created `AppBottomSheetDragHandle()` (visual-only drag pill wrapped in `clearAndSetSemantics {}`) and `SheetHeaderWithClose(...)` pairing a `heading()` title with a `48dp` localized Close `SmallIconButton` (`str("close")`), applied across all 3 `ModalBottomSheet` surfaces.
- **Verification Method:** Live Android 16 Release APK `uiautomator` audit + visual inspection of `01_browse_media_sheet_ar.png` and `05_player_more_options_sheet_ar.png` (`Drag handle leaked=False`, localized Close button `"إغلاق"` present and functional).
- **Final Result:** **PASS for app controls (Fixed & Verified)**
- **Remaining Limitations:** Material 3's internal `ModalBottomSheet` scrim dismiss container still emits its library-internal `Close sheet` action string using the Android OS locale (English on an English-OS emulator even when the in-app JSON language is switched to Arabic; when Android OS itself is set to Arabic, Material 3 resolves its Arabic string automatically). Documented transparently rather than hidden.

---

### High Issues

#### `A11Y-05` — Play/Pause controls omitted live playback state (`Playing` / `Paused`)
- **Severity:** High
- **Affected Screens & Components:** `PlayerScreen.kt` (`TransportControlsBar`, `FullscreenOverlayControls`), `MiniPlayer.kt`
- **Original Behavior:** Play/Pause buttons exposed only the action label (`"Play"` / `"Pause"`) without `stateDescription`.
- **Implemented Correction:** Added `stateDescription = if (state.isPlaying) str("state_playing") else str("state_paused")` to Play/Pause in portrait transport controls, fullscreen overlay controls, and `MiniPlayer`.
- **Verification Method:** `AccessibilitySemanticsTest` (`disabledPlaybackButton_isAnnouncedAsDisabled_andPlayPauseExposesState`) + live Android 16 audit.
- **Final Result:** **PASS (Fixed & Verified)**

#### `A11Y-06` — Fullscreen toggle always announced `"Fullscreen"` even when active, plus duplicate Fullscreen button in portrait video
- **Severity:** High
- **Affected Screens & Components:** `PlayerScreen.kt` (`PlayerTopBar`, portrait video bottom scrim, `FullscreenOverlayControls`), `OptionsMenu.kt`
- **Original Behavior:** Exiting fullscreen still read `"Fullscreen"` (`"ملء الشاشة"`), and portrait video displayed two identical `"Fullscreen"` buttons simultaneously (top bar + video bottom scrim).
- **Implemented Correction:** Added `exit_fullscreen` across all 7 languages (`"Exit fullscreen"` / `"إنهاء ملء الشاشة"`), switched top bar, fullscreen overlay, and More Options sheet dynamically based on `fullscreen`, and removed the redundant Fullscreen icon button from the portrait video scrim (retaining Aspect and Rotate on the scrim, PiP and Fullscreen in `PlayerTopBar`).
- **Verification Method:** Live Android 16 Release APK audit (`Fullscreen button count = 1` in Portrait Video; `exit_fullscreen_label_found=True` with `"إنهاء ملء الشاشة"` in Fullscreen Landscape Video).
- **Final Result:** **PASS (Fixed & Verified)**

#### `A11Y-07` — Fullscreen & portrait video surfaces became inaccessible when controls auto-hid
- **Severity:** High
- **Affected Screens & Components:** `PlayerScreen.kt` (immersive fullscreen video box & portrait video box)
- **Original Behavior:** When `controlsVisible == false`, the video tap surface relied exclusively on raw `pointerInput(detectTapGestures)` with no accessibility click action or label.
- **Implemented Correction:** Added `show_controls` across all 7 languages and conditionally attached `.accessibleClick(label = str("show_controls"), action = { controlsVisible = true }, showFocusRing = false)` whenever `!controlsVisible`. (Note: controls also never auto-hide while TalkBack Touch Exploration is enabled.)
- **Verification Method:** Code review + live Android 16 fullscreen transition check (`clickables=1` when controls hid before reveal).
- **Final Result:** **PASS (Fixed & Verified)**

#### `A11Y-08` — Hardcoded `"ms"` unit in Arabic Audio Delay dialog and cryptic `−0.1 s` / `+0.1 s` step buttons
- **Severity:** High
- **Affected Screens & Components:** `AudioDialogs.kt` (`AudioDelayDialog`), `PlayerDialogs.kt` (`SubtitlesDialog`)
- **Original Behavior:** `AudioDelayDialog` rendered `"$rounded ms"` (appearing as `"ms 0"` in Arabic), and the `−0.1 s` / `+0.1 s` nudge buttons lacked context explaining which parameter they modified.
- **Implemented Correction:** Used existing localized `str("ms_short")` (`"مللي ثانية"` in Arabic) and added localized `decrease_audio_delay`, `increase_audio_delay`, `decrease_subtitle_offset`, and `increase_subtitle_offset` across all 7 languages as explicit button `contentDescription`s while clearing duplicate child `Text` semantics.
- **Verification Method:** `AccessibilitySemanticsTest` (`audioDelayDialog_arabicUsesLocalizedUnitsAndDescriptiveStepButtons`) + live Android 16 audit (`localized_ms=True, decrease_desc=True, increase_desc=True`) + visual verification of `08_audio_delay_dialog_ar.png`.
- **Final Result:** **PASS (Fixed & Verified)**

#### `A11Y-09` — Hardcoded Latin `"A: —"` / `"B: —"` / `"A–B:"` in A-B Loop dialog, status badges, and More Options sheet
- **Severity:** High
- **Affected Screens & Components:** `PlayerDialogs.kt` (`AbLoopDialog`), `OptionsMenu.kt` (`PlayerMoreOptionsSheet`), `PlayerScreen.kt` (`ActiveStatusBadges`)
- **Original Behavior:** `AbLoopDialog` displayed `"A: —"` and `"B: —"` in Arabic, left `"Clear A-B"` enabled even when unset, and `PlayerMoreOptionsSheet` omitted an `"Off"` state when inactive.
- **Implemented Correction:** Added localized `ab_point_a`, `ab_point_b`, `ab_not_set`, and `ab_loop_active` across all 7 languages; exposed spoken durations (`TimeFormat.spokenDuration`) on set points; disabled `"Clear A-B"` when neither A nor B is set; and displayed localized `"Off"` (`"متوقف"`) in `PlayerMoreOptionsSheet`.
- **Verification Method:** `AccessibilitySemanticsTest` (`abLoopDialog_arabicHasNoLatinPlaceholdersAndClearIsDisabledWhenUnset`, `abLoopDialog_clearEnabledWhenPointSet`) + live Android 16 audit (`point_a_ar=True, point_b_ar=True, clear_disabled=True`) + visual verification of `11_ab_loop_dialog_ar.png` and `05_player_more_options_sheet_ar.png`.
- **Final Result:** **PASS (Fixed & Verified)**

#### `A11Y-10` — Raw ARGB hex color codes (`#FFFFFFFF`, `#B3000000`) announced to TalkBack
- **Severity:** High
- **Affected Screens & Components:** `Common.kt` (`PaletteDialog`, `BackgroundPalette`, `localizedColorName`), `PlayerDialogs.kt` (`SubtitlesDialog`), `SettingsScreen.kt` (`ColorChoiceRow`)
- **Original Behavior:** Subtitle color pickers and Settings rows exposed raw hex strings like `"#FFFFFFFF"` and `"#B3000000"`, and `BackgroundPalette` contained a duplicate `#B3000000` swatch.
- **Implemented Correction:** Added 18 distinct localized human color names across all 7 languages (`color_white` through `color_semi_navy` + `color_transparent`), implemented `localizedColorName(hex)` in `Common.kt`, replaced the duplicate `#B3000000` swatch with `#FF000000` (solid black), and applied human color names in `PaletteDialog`, `SubtitlesDialog`, and `SettingsScreen.ColorChoiceRow`.
- **Verification Method:** `AccessibilityCatalogTest` (`colorNames_areDistinctPerLanguage`), `AccessibilitySemanticsTest` (`paletteDialogs_announceHumanColorNamesNotHexCodes`), live Android 16 audit (`أبيض` confirmed in Subtitles Dialog & Settings Subtitles; zero `#FF` leaks), and visual verification of `14_subtitles_dialog_ar.png` and `15_settings_subtitles_ar.png`.
- **Final Result:** **PASS (Fixed & Verified)**

#### `A11Y-11` — Stray unlabeled `LinearProgressIndicator` focus stops and incomplete MiniPlayer spoken metadata
- **Severity:** High
- **Affected Screens & Components:** `MiniPlayer.kt`, `HomeScreen.kt`, `IncompleteContentScreen.kt`
- **Original Behavior:** Decorative thin `LinearProgressIndicator` bars created unlabeled `ProgressBar` TalkBack focus stops, and `MiniPlayer`'s clickable title row omitted spoken elapsed time, duration, artist, and buffering state.
- **Implemented Correction:** Applied `Modifier.clearAndSetSemantics {}` to purely decorative `LinearProgressIndicator` bars while enriching `MiniPlayer`'s accessible label with artist, `TimeFormat.spokenDuration` elapsed/total, and buffering state, and merging `IncompleteMediaCard`'s summary cleanly into one spoken block with spoken durations and percentage.
- **Verification Method:** Live Android 16 Release APK audit across Home, Incomplete Content, and MiniPlayer (`true_unlabeled=0`).
- **Final Result:** **PASS (Fixed & Verified)**

#### `A11Y-12` — Disabled `PlaybackIconButton` stripped `disabled()` semantics
- **Severity:** High
- **Affected Screens & Components:** `Common.kt` (`PlaybackIconButton`)
- **Original Behavior:** `clearAndSetSemantics` in the `!enabled` branch omitted `disabled()`, so disabled playback controls appeared enabled to TalkBack.
- **Implemented Correction:** Added `disabled()` inside `clearAndSetSemantics` when `!enabled`.
- **Verification Method:** `AccessibilitySemanticsTest` (`disabledPlaybackButton_isAnnouncedAsDisabled_andPlayPauseExposesState`).
- **Final Result:** **PASS (Fixed & Verified)**

#### `A11Y-13` — Duplicate `"Open"` control on `PlaylistCard` and generic list action labels lacking item context
- **Severity:** High
- **Affected Screens & Components:** `PlaylistsScreen.kt` (`PlaylistCard`, `SmartPlaylistCard`, `QueueRow`), `HistoryScreen.kt` (`HistoryOperationCard`, `ItemOperationsSheet`), `IncompleteContentScreen.kt` (`IncompleteMediaCard`)
- **Original Behavior:** `PlaylistCard` combined a clickable `SurfaceCard(onClick = onOpen)` with an explicit `"Open"` button (duplicate actionable control); `SmartPlaylistCard`, `PlaylistCard`, `HistoryOperationCard`, `ItemOperationsSheet`, and `IncompleteMediaCard` buttons announced generic `"Play"`, `"Add to queue"`, `"Remove"` without identifying the target playlist, media title, or operation timestamp.
- **Implemented Correction:** Made `PlaylistCard` a non-clickable `SurfaceCard` with item-qualified `contentDescription`s on all 6 action buttons; refactored `QueueRow` with `selected = current`, track position, and spoken duration; and added playlist/title/operation timestamp context to all action buttons in `SmartPlaylistCard`, `HistoryOperationCard`, `ItemOperationsSheet`, and `IncompleteMediaCard`.
- **Verification Method:** Live Android 16 Release APK audit on Playlists, History, and Incomplete Content (`true_unlabeled=0`).
- **Final Result:** **PASS (Fixed & Verified)**

---

### Medium Issues

#### `A11Y-14` — Tab and radio-group chips exposed generic `Role.Button`
- **Severity:** Medium
- **Affected Screens & Components:** `Common.kt` (`SelectableChip`, `ChipRow`), `LibraryScreen.kt`, `SearchScreen.kt`, `AudioDialogs.kt`, `PlayerDialogs.kt`
- **Original Behavior:** View-switching tabs (`Video`, `Audio`, `Folders`, `YouTube`, `Device & App`) and single-select filter/sort/preset chips all exposed `Role.Button`.
- **Implemented Correction:** Added `role: Role = Role.Button` to `SelectableChip`/`ChipRow`; assigned `Role.Tab` to Library and Search view tabs and `Role.RadioButton` to sort, filter, equalizer preset, and sleep preset chips.
- **Verification Method:** `AccessibilitySemanticsTest` (`selectableChip_supportsTabRoleAndSelectedState`).
- **Final Result:** **PASS (Fixed & Verified)**

#### `A11Y-15` — Fullscreen speed dropdown omitted `selected` state, `Role.RadioButton`, and checkmark
- **Severity:** Medium
- **Affected Screens & Components:** `PlayerScreen.kt` (`FullscreenOverlayControls`)
- **Original Behavior:** Fullscreen speed `DropdownMenuItem`s did not expose `selected` or `Role.RadioButton` (unlike portrait `SpeedCombo`).
- **Implemented Correction:** Added `Modifier.semantics { selected = isSelected; role = Role.RadioButton }` and a visual checkmark `trailingIcon` matching portrait mode.
- **Verification Method:** Code verification + live fullscreen video build/launch verification.
- **Final Result:** **PASS (Fixed & Verified)**

#### `A11Y-16` — Several dialog action `TextButton`s lacked `48dp` minimum height, `"Export subtitles"` lacked `heading()`, and export chips read raw extensions
- **Severity:** Medium
- **Affected Screens & Components:** `Common.kt` (`ChoiceDialog`, `InputDialog`, `ConfirmDialog`, `PaletteDialog`), `PlayerDialogs.kt` (`SleepTimerDialog`, `SubtitlesDialog`, `BookmarksDialog`, `TracksDialog`, `AbLoopDialog`), `AudioDialogs.kt`, `RestoreDialog.kt`, `HomeScreen.kt`, `PlayerScreen.kt`, `SettingsScreen.kt`, `AppRoot.kt`
- **Original Behavior:** Several dialog buttons lacked `Modifier.heightIn(min = 48.dp)`, `"Export subtitles"` lacked `heading()`, and export chips displayed raw `"TXT"`/`"SRT"`/`"DOCX"`/`"PDF"` instead of localized descriptive names.
- **Implemented Correction:** Added `Modifier.heightIn(min = 48.dp)` across dialog buttons, added `heading()` to `"Export subtitles"`, and wired existing localized `export_txt`, `export_srt`, `export_docx`, and `export_pdf` strings to the export chips.
- **Verification Method:** Live Android 16 Release APK audit across Audio Delay, A-B Loop, and Subtitles dialogs (`0` unclipped `< 48dp` dialog buttons).
- **Final Result:** **PASS (Fixed & Verified)**

#### `A11Y-17` — Settings Accessibility `"Screen reader support"` row lacked explanation, and masked secrets announced 6 bullet characters
- **Severity:** Medium
- **Affected Screens & Components:** `SettingsScreen.kt` (`SEC_ACCESSIBILITY`, `SEC_NETWORK`), `Common.kt` (`ChoiceRow`)
- **Original Behavior:** `SettingRow(title = str("screen_reader"))` appeared with no subtitle or toggle (confusing blind users as to whether it was enabled), and configured API keys / proxy passwords displayed `"••••••"` without an accessible override, causing TalkBack to speak `"bullet bullet bullet..."`.
- **Implemented Correction:** Added localized `screen_reader_always_on_desc` subtitle explaining that screen reader support is always active and pointing to Android TalkBack settings; added `accessibilityValue` to `ChoiceRow` so masked fields announce localized `value_configured` (`"Configured"` / `"مضبوط"`).
- **Verification Method:** Live Android 16 Release APK audit + visual verification of `13_settings_accessibility_ar.png` and `14_settings_accessibility_en.png`.
- **Final Result:** **PASS (Fixed & Verified)**

#### `A11Y-18` — Bare badge number `"3"`, missing duration/type on Home recent cards, and duplicate HeroStat count in History
- **Severity:** Medium
- **Affected Screens & Components:** `Common.kt` (`ActionTile`), `HomeScreen.kt`, `HistoryScreen.kt`
- **Original Behavior:** Home's Incomplete tile read a bare digit (`"1"` / `"3"`) without `"items"`, Home recent file cards omitted media type and spoken duration, and History read `"Total recorded operations: N"` followed immediately by `"Total operations: N"`.
- **Implemented Correction:** Added `badgeAccessibilityLabel` to `ActionTile` using `itemsCountLabel(incompleteCount)`; added media type + `TimeFormat.spokenDuration` to Home recent cards; merged History `HeroStat` nodes and hid the duplicate total operations stat from TalkBack while preserving visual layout.
- **Verification Method:** Live Android 16 Release APK audit (confirmed Home Incomplete tile reads `"المحتوى غير المكتمل. عنصر واحد..."` and recent file reads `"qa_short_5s. ملف صوتي. 5 ثوانٍ"`).
- **Final Result:** **PASS (Fixed & Verified)**

#### `A11Y-19` — `liveRegion` wrapped interactive buttons in Search error card; raw `MM:SS` in Resume/Sleep/Bookmarks dialogs
- **Severity:** Medium
- **Affected Screens & Components:** `SearchScreen.kt`, `AppRoot.kt` (`ResumeDialog`), `PlayerDialogs.kt` (`SleepTimerDialog`, `BookmarksDialog`)
- **Original Behavior:** YouTube error card placed `liveRegion = LiveRegionMode.Polite` on the outer `Column` wrapping `Retry` and `Settings` buttons, and Resume/Sleep/Bookmarks announced raw `MM:SS` text.
- **Implemented Correction:** Scoped `liveRegion = LiveRegionMode.Polite` strictly to the error message text block, and added `TimeFormat.spokenDuration` accessibility labels to Resume, Sleep Timer remaining time, and Bookmarks timestamps.
- **Verification Method:** Code verification + build/unit test suite.
- **Final Result:** **PASS (Fixed & Verified)**

---

### Low Issues

#### `A11Y-20` — Dialog titles lacked `heading()` semantics
- **Severity:** Low
- **Affected Screens & Components:** `Common.kt`, `PlayerDialogs.kt`, `AudioDialogs.kt`, `RestoreDialog.kt`, `HomeScreen.kt`, `PlayerScreen.kt`, `SettingsScreen.kt`, `AppRoot.kt`
- **Original Behavior:** `AlertDialog` title `Text` composables lacked `Modifier.semantics { heading() }`, limiting TalkBack heading-by-heading navigation inside dialogs.
- **Implemented Correction:** Added `Modifier.semantics { heading() }` to all `AlertDialog` titles.
- **Verification Method:** `AccessibilitySemanticsTest` (`audioDelayDialog_arabicUsesLocalizedUnitsAndDescriptiveStepButtons` verifies `SemanticsProperties.Heading`).
- **Final Result:** **PASS (Fixed & Verified)**

#### `A11Y-21` — Equalizer frequency/gain labels (`Hz`, `kHz`, `dB`) use international SI symbols
- **Severity:** Low
- **Affected Screens & Components:** `AudioDialogs.kt` (`EqualizerDialog`)
- **Original Behavior:** Equalizer bands wrap `"60 Hz"` / `"+0.0 dB"` in Unicode LTR isolates (`\u2066...\u2069`) for RTL safety.
- **Implemented Correction:** Preserved standard SI units (`Hz`, `kHz`, `dB`) with LTR isolation (standard across Arabic audio hardware and Android TalkBack TTS engines) while adding `heading()` to dialog title, `Role.RadioButton` to preset chips, and `48dp` height to dialog buttons.
- **Verification Method:** Visual inspection of `07_equalizer_dialog_ar.png` + build verification.
- **Final Result:** **PASS (Verified & Documented)**

#### `A11Y-22` — `TimeFormat.spokenDuration(0, ...)` announced `"1 seconde"` (French), `"1 segundo"` (Portuguese), and `"minute"` without `"1"` (English)
- **Severity:** Low (Multilingual Speech Accuracy Bug)
- **Affected Screens & Components:** `util/TimeFormat.kt`
- **Original Behavior:** French and Portuguese used `if (count <= 1) words.singular`, causing `0 ms` to be spoken as `"1 seconde"` / `"1 segundo"`, and English singular words omitted `"1 "` (`"minute"` instead of `"1 minute"`).
- **Implemented Correction:** Changed `fr` and `pt` checks to `if (count == 1)` (yielding `"0 secondes"` / `"0 segundos"`) and updated English singular forms to `"1 hour"`, `"1 minute"`, `"1 second"`.
- **Verification Method:** New JVM unit tests in `TimeFormatTest.kt` (`spokenDuration_zeroUsesPluralNotSingular_allLanguages`, `spokenDuration_singularAndPluralForms`) covering all 7 languages.
- **Final Result:** **PASS (Fixed & Verified)**

---

### QA Asset Discrepancy Investigation (`SCR-01`)

#### `SCR-01` — `Android_Screenshots/Settings/13_settings_accessibility_ar.png` previously showed Playlists
- **Investigation Findings:**
  1. Visual inspection of all 67 prior screenshots confirmed that **only** `13_settings_accessibility_ar.png` was mismatched (the other 66/67 matched their filenames and claimed screens accurately).
  2. Source code inspection confirmed that an **Accessibility Settings screen genuinely exists** (`SEC_ACCESSIBILITY` in `SettingsScreen.kt`, titled `"الإتاحة"` in Arabic / `"Accessibility"` in English, containing the Screen Reader Support info row and toggles for position announcements, haptic feedback, and larger controls).
  3. Root cause: In the previous capture run, scrolling Settings placed the `"الإتاحة"` row near the bottom edge where the tap hit the bottom navigation bar's `"قوائم التشغيل"` (Playlists) tab instead.
- **Correction & Verification:**
  - Updated capture navigation to clamp target taps strictly above the bottom navigation bar (`max_y = 1750`) and programmatically assert screen header + content nodes (`دعم قارئ الشاشة`, `مفعّل دائمًا`, `نطق الموضع والوقت المتبقي`, `الاهتزاز اللمسي`, `أزرار أكبر`) before saving.
  - Recaptured `Android_Screenshots/Settings/13_settings_accessibility_ar.png` and added `Android_Screenshots/Settings/14_settings_accessibility_en.png`, visually inspecting both PNGs directly to confirm 100% accuracy.
  - Updated `SCREENSHOTS_INDEX.md` and rebuilt the QA ZIP archive.

---

## 3. Honest Summary of the TalkBack Experience

### Verified Programmatically & on Live Android 16 (API 36) Emulator
- **Accessibility Tree & Semantics (`AccessibilitySemanticsTest` — Automated Instrumented Tests):**
  - `8 / 8 PASS` covering independent TalkBack access to Library Favorite (`ToggleableState`), Library Add to Queue, Folder Play, and YouTube Play / Open in YouTube (`A11Y-01`), zero duplicated `OnClick` labels (`A11Y-02`), disabled `PlaybackIconButton` semantics (`A11Y-12`), human color names with zero `#` hex leaks (`A11Y-10`), localized Arabic Audio Delay units/buttons (`A11Y-08`), localized Arabic A-B Loop states (`A11Y-09`), and `Role.Tab` chips (`A11Y-14`).
- **Live Release APK Verification on Android 16 (API 36) Emulator (`Pixel_API_Test`):**
  - Zero unlabeled interactive app controls across 22 audited screens/dialogs in Arabic RTL and English LTR, plus live 7-language switching (`7 / 7 PASS`, `659 / 659` keys).
  - Logical RTL focus order verified via hardware `KEYCODE_TAB` on Arabic Home (`البحث` → `تصفح الوسائط` → `المكتبة` → `المحتوى غير المكتمل` → `السجل` → recent media item).
  - **Keyboard Dialog & Bottom-Sheet Focus Restoration (Phase 1 Emulator Verification):** Verified exact hardware keyboard focus restoration (`restored_exact = True`) when dismissing `LanguageSwitcherDialog` (`AlertDialog`, via both `KEYCODE_BACK` and `KEYCODE_ENTER` on `Cancel`), `BrowseMediaSheet` (`ModalBottomSheet`, via both `KEYCODE_BACK` and `KEYCODE_ENTER` on `Close`), and `PlayerMoreOptionsSheet` (`ModalBottomSheet`, via `KEYCODE_BACK`). Dismissing via touch tap enters Android touch mode (`focused = None`, standard Android platform behavior).
  - **200% System Font Scaling (`font_scale = 2.0`) & Larger Controls (`أزرار أكبر` ON) (Phase 1 Emulator Verification):** Verified across 18 Arabic RTL screens/dialogs plus English LTR Home, Accessibility Settings, Library Video, and Video More Options Sheet (`0` horizontal overflows, `0` unlabeled app clickables, `0` text overlaps, `0` crashes/ANRs). Confirmed Audio Player adapts cleanly with 3 stacked time rows (`Elapsed`, `Remaining`, `Total`), full-width stacked Speed (`351.2 × 89.1dp`) and Seek Step (`351.2 × 102.9dp`) selectors, and all 5 physical-LTR transport buttons fitting without clipping (`54.1 × 54.1dp` outer buttons, `70.1 × 70.1dp` Play/Pause). Confirmed via source inspection that all 8 feature dialogs (`SleepTimerDialog`, `SubtitlesDialog`, `BookmarksDialog`, `TracksDialog`, `EqualizerDialog`, `AudioDelayDialog`, `RestoreDialog`, `OpenStreamUrlDialog`) wrap body content in `.verticalScroll(rememberScrollState())`.
  - Live `TalkBackService` bound cleanly on Android 16 (`touchExplorationEnabled=true`, `FEEDBACK_SPOKEN|FEEDBACK_HAPTIC|FEEDBACK_AUDIBLE`) with `0` `FATAL EXCEPTION` and `0` app ANRs.
- **Static Verification (SDK & Compatibility):**
  - `minSdk = 23` (Android 6.0), `compileSdk = 37`, `targetSdk = 37`, core library desugaring (`2.1.5`), dual v1 (JAR) + v2 APK signing (`apksigner verify`), and `:app:lintDebug` with `0` Errors, `0` Fatals, `0` `NewApi`, and `0` `InlinedApi`.

### Remaining Limitations & Items Requiring Physical-Device Human Verification (**NOT VERIFIED**)

> **Hardware Availability Note:** No physical Android device was attached during this audit (`adb devices -l` empty), and only the **Android 16 (API 36)** emulator image (`android-36/google_apis/x86_64`) is installed locally. No API 23 or API 37 emulator image is installed. Full step-by-step, blind-tester-accessible manual verification procedures for every item below are provided in **`ANDROID_MANUAL_ACCEPTANCE_CHECKLIST.md`**.

1. **Physical-Device TalkBack Spoken Audio Output & Gesture Fluency in Arabic RTL & English LTR (`NOT VERIFIED`):** Automated semantics tests, `uiautomator` audits, and `TalkBackService` binding verify the exposed accessibility tree — NOT real synthesized Arabic/English speech cadence, pronunciation clarity, or one-finger swipe ergonomics on a physical phone. See `ANDROID_MANUAL_ACCEPTANCE_CHECKLIST.md` Suite A (`MT-A01`–`MT-A10`).
2. **Interactive TalkBack Accessibility-Cursor Focus Restoration After Dialog / Sheet Dismissal (`NOT VERIFIED`):** Hardware keyboard `KEYCODE_BACK`/`KEYCODE_ENTER` focus return passed on the Android 16 emulator (`restored_exact = True`), but Google TalkBack's touch-based accessibility focus cursor uses Android Accessibility Focus (distinct from keyboard input focus) and must be verified interactively on a physical device across all dialogs and bottom sheets. See `ANDROID_MANUAL_ACCEPTANCE_CHECKLIST.md` Suite B (`MT-B01`–`MT-B05`).
3. **Physical-Device Confirmation of 200% System Font Scaling & Larger Controls Under Live TalkBack (`NOT VERIFIED` on physical device; Emulator UI/bounds verified `PASS`):** Emulator inspection confirmed `0` horizontal overflows, enlarged `54dp`/`70dp` transport buttons, and scrollable dialog containers at `font_scale = 2.0`, but human TalkBack swipe-to-scroll verification across tall dialogs (`Subtitles`, `Sleep Timer`, `Equalizer`) and Explore-by-Touch ergonomics on a physical phone remain pending. See `ANDROID_MANUAL_ACCEPTANCE_CHECKLIST.md` Suite C (`MT-C01`–`MT-C04`).
4. **Android 6.0 (API 23) & Android 17 (API 37) Live Runtime Verification (`NOT VERIFIED`):** Verified via static analysis/compilation (`minSdk=23`, `compileSdk=37`, `targetSdk=37`, v1+v2 signing, `0` Lint `NewApi` errors) ONLY — NOT live runtime execution on Android 6.0 or Android 17 hardware/emulators. See `ANDROID_MANUAL_ACCEPTANCE_CHECKLIST.md` Suite D (`MT-D01`–`MT-D04`).
5. **Known Minor Platform / Visual Notes (Transparently Documented):**
   - **Material 3 Internal `ModalBottomSheet` Scrim String:** When Android's OS locale is English while the app's in-app language is switched to Arabic, Material 3's internal outside scrim exposes OS-locale `"Close sheet"` (our visible header Close button is localized `"إغلاق"`, and `"Drag handle"` is completely eliminated). On Arabic-OS devices, Material 3 resolves its localized string natively.
   - **Compact Button Visual Bounds in `SmartPlaylistCard` & `HistoryOperationCard` (`35–36dp` reported visual bounds):** Standard Material 3 `Button` vertical insets shrink visual height inside compact `FlowRow`/`IntrinsicSize.Max` rows while maintaining `48dp` minimum touch slop; confirm comfortable Explore-by-Touch ergonomics during physical testing.
   - **Bottom Navigation Label Ellipsis at 200% Font Scale:** Visually, long tab names (`قوائم التشغيل` → `قوائم ال..`, `Playlists` → `Playli...`, `Settings` → `Settin...`) ellipsize cleanly without overlapping neighboring tabs at `200%` font scale, while TalkBack continues to announce the complete full tab names.
