# M S Media Player 4.1 (Android) — Manual Accessibility & Runtime Acceptance Checklist

**Application:** M S Media Player (Android)  
**Package Name:** `com.msmedia.player`  
**Version:** `4.1` (`versionCode = 41`)  
**Supported SDK Range:** `minSdk = 23` (Android 6.0) to `targetSdk = 37` (Android 17)  
**Release APK Filename:** `M S Media Player 4.1 Release.apk` (`4,953,544` bytes, v1 + v2 signed)  
**Release APK SHA-256:** `9f5d23b0973c7707100394d6f25f3f308109968dca9b144d8955901fc07122c0`  
**Audience:** Blind and sighted manual QA testers using Google TalkBack on physical Android devices.  
**Companion Files in Testing Package:**
- `ANDROID_DEVICE_INSTALLATION_GUIDE.md` — Blind-accessible APK installation, TalkBack setup, device/API identification, and Android 6.0 / 16 / 17 guidance.
- `ANDROID_PHYSICAL_TEST_RESULTS.md` — Dedicated blank physical-device test execution log and defect report form (all 23 cases currently `NOT VERIFIED`).

> **Zero-Sight Accessibility Design Guarantee:** This checklist does not rely on screenshots, colors, shapes, icon appearance, or visual coordinates. Every one of the 23 test cases (`MT-A01` through `MT-D04`) includes an explicit **Starting Point**, non-visual **Navigation Steps**, **Expected TalkBack Announcements (Arabic & English)**, **Expected Focus Behavior**, and unambiguous **`PASS` / `FAIL` / `NOT VERIFIED`** criteria so a blind tester can execute every single case independently using Google TalkBack alone.

---

## 1. How to Use This Checklist

### 1.1 Standard TalkBack Gestures Referenced Throughout

- **Move to next element:** Swipe right with one finger (in Android TalkBack, one-finger swipe right moves forward through logical accessibility order in both English LTR and Arabic RTL).
- **Move to previous element:** Swipe left with one finger.
- **Activate focused element:** Double-tap anywhere on the screen with one finger.
- **Adjust focused slider (Seek bar, Volume, Audio delay, Equalizer, Subtitle offset):** Swipe up or press **Volume Up** to increase; swipe down or press **Volume Down** to decrease.
- **Navigate by headings:** Swipe up-then-down (or three-finger swipe left/right on modern TalkBack) until TalkBack says `"Headings"` / `"العناوين"`, then swipe down to jump to the next heading or up to the previous heading.
- **Scroll a list or tall dialog:** Drag with two fingers up or down, or keep swiping right with one finger so TalkBack automatically scrolls to off-screen elements.
- **System Back gesture:** Swipe down-then-left (or down-then-right), or focus and double-tap the Android navigation **Back** button if 3-button navigation is enabled.
- **Explore by Touch:** Drag one finger slowly across the screen to hear the control directly under your finger without activating it; lift your finger and double-tap to activate.

### 1.2 Global Decision Status Criteria

Record exactly one status for every test case in `ANDROID_PHYSICAL_TEST_RESULTS.md` (and optionally in Section 6 below):

- **`PASS`:** Every numbered step executes cleanly on a physical Android device, every expected Arabic and English TalkBack announcement matches (exact or natural OS-localized equivalent role/hint), focus behaves as documented, and zero crashes, silent controls, or blocking issues occur.
- **`FAIL`:** Any required control is unreachable via TalkBack, announces an empty/unlabeled or misleading name, repeats its full label as an activation hint, omits required state/role/value announcements, traps or loses focus unpredictably, fails to scroll to controls at 200% font scaling, leaks raw `#` hex codes or wrong-language app text, or causes an app crash/freeze. Record every failure in the Defect Log.
- **`NOT VERIFIED`:** The test case was not executed (for example, because a physical Android 6.0 or Android 17 device, internet access, or an Arabic TTS voice was unavailable). Always record the exact reason.

### 1.3 Device & Media Preparation Before Starting

Follow `ANDROID_DEVICE_INSTALLATION_GUIDE.md` completely before beginning `MT-A01`:
1. Verify and install `M S Media Player 4.1 Release.apk` (`SHA-256: 9f5d23b0...c0`) on the physical Android device.
2. Enable Google TalkBack and verify both **Arabic** and **English** TTS voices speak clearly.
3. Record device model, Android OS version, Android API level, and TalkBack version in `ANDROID_PHYSICAL_TEST_RESULTS.md`.
4. Place at least **two local audio files** (one short ~5–15 seconds for completion testing and one > 1 minute with metadata) and **one local video file** (> 1 minute; plus an optional `.srt` subtitle file) in `Music/` and `Movies/`.
5. Connect to Wi-Fi or mobile data for YouTube search (`MT-A08`).

---

## 2. Suite A — Real TalkBack Spoken-Audio Verification (Arabic RTL & English LTR)

**Objective:** Verify real synthesized TalkBack speech clarity, phrasing, pause rhythm, semantic roles, live states, and zero duplicate action speech across all primary app screens in both **Arabic** and **English**.

---

### `MT-A01` — Home Screen, Bottom Navigation Bar, & Live Language Switching

**Starting Point:** Launch **M S Media Player** cleanly so the app opens on **Home** / **الرئيسية** with TalkBack enabled.

**Navigation Path & Steps:**
1. Swipe right continuously from the first element on **Home** through every control down to the last tab in the bottom navigation bar.
2. Swipe left back to the language switcher button (`"Switch language, Button"` in English or `"تغيير اللغة، زر"` in Arabic) and double-tap it.
3. In the Language Switcher dialog, swipe right until TalkBack announces `"العربية"` and double-tap to switch the app to Arabic without restarting.
4. Swipe right through the entire Arabic **Home** screen from the top heading down to the bottom navigation bar.
5. Swipe back to `"تغيير اللغة، زر"`, double-tap it, swipe right to `"English"`, and double-tap to switch back to English.

**Expected TalkBack Announcements:**
- **English Home Header & Actions:**
  - Heading: `"M S Media Player, Heading"`
  - Tagline: `"A fast, accessible media player for Android"`
  - Action buttons: `"Switch language, Button"` and `"Search, Button"` (must end with TalkBack's standard activation hint such as `"Double-tap to activate"`, NEVER repeating `"Double-tap to Switch language"`).
- **Arabic Home Header & Actions:**
  - Heading: `"M S Media Player، عنوان"`
  - Tagline: `"مشغّل وسائط سريع وسهل الوصول لأندرويد"`
  - Action buttons: `"تغيير اللغة، زر"` and `"البحث، زر"`.
- **Quick Actions Section:**
  - Heading: `"Quick actions, Heading"` / `"إجراءات سريعة، عنوان"`.
  - Four action buttons in logical order:
    1. `"Browse media. Files, folders, URLs & YouTube, Button"` / `"تصفح الوسائط. ملفات، مجلدات، روابط ويوتيوب، زر"`
    2. `"Library. <N> videos · <M> audio, Button"` (or `"Library. Videos, audio & folders on your device, Button"`) / `"المكتبة. <N> فيديو · <M> صوت، زر"`
    3. `"Incomplete content. <count> items. Resume items you started and have not finished, Button"` (if count >= 1, must say `"1 item"` / `"عنصر واحد"` or `"<N> items"` / `"<N> عنصرًا"`, NEVER a bare digit) / `"المحتوى غير المكتمل..."`
    4. `"History. History records, Button"` / `"السجل. سجلات التشغيل، زر"`
- **Recent Files (when present):** Announces filename, media type (`"Audio file"` / `"ملف صوتي"` or `"Video file"` / `"ملف فيديو"`), and natural spoken duration (e.g., `"2 minutes, 5 seconds"` / `"دقيقتان و5 ثوانٍ"`), not raw `"02:05"`.
- **Bottom Navigation Bar (5 tabs):**
  - English: `"Home, Tab, Selected"`, `"Library, Tab"`, `"Playlists, Tab"`, `"Search, Tab"`, `"Settings, Tab"`.
  - Arabic: `"الرئيسية، علامة تبويب، محدَّد"`, `"المكتبة، علامة تبويب"`, `"قوائم التشغيل، علامة تبويب"`, `"البحث، علامة تبويب"`, `"الإعدادات، علامة تبويب"`.
- **Must NOT appear on Home:** No `"Theme"` / `"المظهر"` button and no `"Continue where you left off"` / `"تابع من حيث توقفت"` card.

**Expected Focus Behavior:**
- One-finger swipe right traverses Home in clean logical order from top header to Quick Actions to Recent Files (if present) to all 5 bottom tabs in both Arabic RTL and English LTR.
- Selecting a language immediately refreshes all labels in place without restarting or losing the Home screen.

**PASS / FAIL / NOT VERIFIED Criteria:**
- **PASS:** All labels, roles, selected tab state, and Arabic/English spoken phrasing match with zero duplicate action speech and immediate language switching.
- **FAIL:** Any control is unlabeled, repeats its full label as an action hint, leaves untranslated English text while Arabic is active, announces a bare badge digit, or requires restarting to change language.
- **NOT VERIFIED:** Test was not executed on a physical device in both Arabic and English.

---

### `MT-A02` — Browse Media Bottom Sheet

**Starting Point:** On **Home** / **الرئيسية** (test first in **Arabic**, then repeat in **English**).

**Navigation Path & Steps:**
1. Swipe right to `"تصفح الوسائط..."` / `"Browse media..."` and double-tap to open the Browse Media bottom sheet.
2. Swipe right from the very first focusable element inside the sheet all the way to the last option.
3. Swipe to the Close button (`"إغلاق، زر"` / `"Close, Button"`) and double-tap to dismiss.

**Expected TalkBack Announcements:**
- **Zero `"Drag handle"` announcement** at the start of the sheet in either Arabic or English.
- Sheet heading: `"تصفح الوسائط، عنوان"` / `"Browse media, Heading"`, followed by `"اختر مصدر الوسائط الذي تريد فتحه أو تشغيله."` / `"Choose a media source to open or play."`.
- Close button: `"إغلاق، زر"` / `"Close, Button"`.
- Four media source buttons:
  1. `"فتح ملف. اختيار ملف صوت أو فيديو من جهازك، زر"` / `"Open file. Pick audio or video files from your device, Button"`
  2. `"فتح مجلد. فتح مجلد كامل وتشغيل ما يحتويه من وسائط، زر"` / `"Open folder. Open a folder and queue its media files, Button"`
  3. `"فتح رابط. تشغيل رابط بث مباشر أو ملف وسائط عبر الشبكة، زر"` / `"Open URL. Play a direct stream or network media URL, Button"`
  4. `"يوتيوب. البحث في يوتيوب أو تشغيل رابط يوتيوب مباشرة، زر"` / `"YouTube. Search YouTube or play a YouTube link directly, Button"`
- **Known OS-locale platform caveat (note if heard, do not confuse with `"Drag handle"`):** If Android's system language is English while the app is set to Arabic, Material 3's invisible outside scrim container may announce `"Close sheet"` in OS English if you explore outside the sheet. When Android OS itself is set to Arabic, Material 3 localizes this automatically.

**Expected Focus Behavior:**
- Opening the sheet moves TalkBack focus into the sheet; swiping stays inside the sheet across Close and all 4 source buttons without leaking focus to the Home screen behind it.

**PASS / FAIL / NOT VERIFIED Criteria:**
- **PASS:** `"Drag handle"` is never spoken, the localized Close button dismisses the sheet, and all 4 media source buttons announce clearly and accurately in Arabic and English.
- **FAIL:** `"Drag handle"` is spoken, Close is missing/unlabeled, focus escapes onto background Home elements while the sheet is open, or any source button cannot be activated.
- **NOT VERIFIED:** Not executed in both Arabic and English on a physical device.

---

### `MT-A03` — Media Library (Video, Audio, & Folders Tabs)

**Starting Point:** On **Home** / **الرئيسية** with local test audio and video files stored on the device and storage/media permissions granted.

**Navigation Path & Steps:**
1. Swipe to `"Library, Tab"` / `"المكتبة، علامة تبويب"` in the bottom bar and double-tap it.
2. Swipe across the three library tabs (`Video`, `Audio`, `Folders`) and the sort options (`Most recent`, `Name`, `Duration`, `Artist`).
3. Double-tap `"Audio (<M>), Tab"` / `"صوت (<M>)، علامة تبويب"`.
4. Swipe right across one audio track entry and verify all 3 independent controls on that item:
   - First stop: the media info / play button.
   - Second stop: the Favorite toggle button — double-tap it, listen for the updated state, then double-tap again if you want to restore it.
   - Third stop: the Add to queue button — double-tap it and confirm the polite snackbar confirmation is announced.
5. Swipe back to `"Folders (<K>), Tab"` / `"المجلدات (<K>)، علامة تبويب"`, double-tap it, and swipe across one folder entry to confirm you reach both the folder open button AND its separate Play folder button.
6. Repeat in both Arabic and English.

**Expected TalkBack Announcements:**
- **Tabs:**
  - English: `"Video (<N>), Tab, Selected"`, `"Audio (<M>), Tab"`, `"Folders (<K>), Tab"`.
  - Arabic: `"فيديو (<N>)، علامة تبويب، محدَّد"`, `"صوت (<M>)، علامة تبويب"`, `"المجلدات (<K>)، علامة تبويب"`.
- **Sort chips:** Announced with `Radio button` role and `Selected` / `Not selected` (`"Most recent"` / `"الأحدث"`, `"Name"` / `"الاسم"`, `"Duration"` / `"المدة"`, `"Artist"` / `"الفنان"`).
- **Audio/Video item (3 separate focusable siblings — verifies `A11Y-01`):**
  1. `"<Title>. Audio file. <Artist or Folder>. <Spoken duration>, Button"` / `"<Title>. ملف صوتي. <Artist or Folder>. <المدة المنطوقة>، زر"`.
  2. `"Add to favorites: <Title>, Not checked"` (switches to `"Remove from favorites: <Title>, Checked"` on activation) / `"إضافة إلى المفضلة: <Title>، غير محدَّد"` ↔ `"إزالة من المفضلة: <Title>، محدَّد"`.
  3. `"Add to queue: <Title>, Button"` / `"إضافة إلى القائمة: <Title>، زر"`.
- **Queue confirmation announcement:** `"Added to the queue"` / `"أُضيف إلى قائمة الانتظار"`.
- **Folder item (2 separate focusable siblings):**
  1. `"<Folder name>. <N> items, Button"` / `"<Folder name>. <N> عنصرًا، زر"`.
  2. `"Play: <Folder name>, Button"` / `"تشغيل: <Folder name>، زر"`.

**Expected Focus Behavior:**
- Swiping right visits every item's Play row, Favorite toggle, and Add-to-Queue button sequentially with no skipped or merged child buttons.
- Toggling Favorite keeps focus on the Favorite toggle so the new `Checked` / `Not checked` state is heard immediately.

**PASS / FAIL / NOT VERIFIED Criteria:**
- **PASS:** Tabs announce `Tab` + `Selected`, sort options announce `Radio button`, and every media/folder card exposes its sibling buttons independently with item titles and spoken durations.
- **FAIL:** Favorite, Add to queue, or Play folder cannot be focused independently, omits the media title, lacks `Checked`/`Not checked`, or speaks raw `"MM:SS"` instead of spoken duration.
- **NOT VERIFIED:** Not executed with local audio and video files in both languages on a physical device.

---

### `MT-A04` — Audio Player Screen, Seek Bar Scrubbing, Speed, Volume, & Transport Controls

**Starting Point:** On **Library → Audio tab**, with at least one audio file longer than 1 minute.

**Navigation Path & Steps:**
1. Focus an audio file longer than 1 minute and double-tap it to open the **Player** / **المشغّل** screen.
2. Swipe right from the top bar through every single element on the Audio Player down to the very last element.
3. Confirm video-only actions (`Picture in picture`, `Fullscreen`, `Video aspect`, `Subtitles`) are **not** announced on an audio file.
4. Swipe to the **Playback position** slider (`"Playback position"` / `"موضع التشغيل"`). Swipe up (or press **Volume Up**) once to scrub forward, wait for speech, then swipe down (or press **Volume Down**) once to scrub backward.
5. Swipe to `"Playback speed"` / `"سرعة التشغيل"`, double-tap it, select `1.5×`, and listen carefully to the actual audio playback for 5–10 seconds (verify clean, natural pitch-preserved sound without crackling, clicking, or robotic distortion). Also test `0.75×` and `2.0×`, then switch back to `1.0×`.
6. Swipe to `"Seek step"` / `"مقدار التقديم والإرجاع"`, double-tap it, select `15 s` / `15 ث`, then swipe down to the Rewind and Forward buttons to confirm their spoken names updated to 15 seconds.
7. Focus the **Volume** slider and adjust it up and down with swipe up/down.
8. Swipe through all 5 transport controls in order (`Previous`, `Rewind`, `Play/Pause`, `Forward`, `Next`) and double-tap **Play/Pause** twice to verify both `Playing` and `Paused` states.
9. Swipe right past `Next` and confirm the very last element on the entire Player screen is `"More options, Button"` / `"المزيد من الخيارات، زر"`.

**Expected TalkBack Announcements:**
- **Top bar:** `"Back, Button"` / `"رجوع، زر"`, heading `"Player, Heading"` / `"المشغّل، عنوان"`.
- **File title:** Announced once in full as a heading (cover artwork is silent and never repeats the filename).
- **Seek slider:**
  - English: `"Playback position, <elapsed> of <total>, <X>%, Seek control"`.
  - Arabic: `"موضع التشغيل، <المنقضي> من <الإجمالي>، <X>%، شريط تمرير"`.
  - After scrubbing (when **Announce position and time remaining** is enabled): speaks `"Position <elapsed>, <remaining> remaining."` / `"الموضع <المنقضي>، والمتبقي <المتبقي>."` in natural spoken units.
- **Time labels:** Separate readings for `"Elapsed"` / `"المنقضي"`, `"Remaining"` / `"المتبقي"`, and `"Total"` / `"الإجمالي"`.
- **Speed selector:** `"Playback speed: 1.0×, Drop-down list"` / `"سرعة التشغيل: 1.0×، قائمة منسدلة"` (setting name first, value second, no echo).
- **Seek step selector:** `"Seek step: 10 s, Drop-down list"` / `"مقدار التقديم والإرجاع: 10 ث، قائمة منسدلة"`.
- **Volume slider:** `"Volume: <X>%, Seek control"` / `"مستوى الصوت: <X>%، شريط تمرير"`.
- **5 Transport buttons (always traversed in order Previous → Rewind → Play/Pause → Forward → Next):**
  - `"Previous, Button"` / `"السابق، زر"` (adds `"Disabled"` / `"معطَّل"` if no previous track exists in a single-item queue).
  - `"Rewind 10 seconds, Button"` / `"ترجيع 10 ثوانٍ، زر"` (updates dynamically to `"Rewind 15 seconds"` / `"ترجيع 15 ثانية"` after changing seek step).
  - `"Pause, Playing, Button"` / `"إيقاف مؤقت، يعمل، زر"` while playing; `"Play, Paused, Button"` / `"تشغيل، متوقف مؤقتاً، زر"` while paused.
  - `"Forward 10 seconds, Button"` / `"تقديم 10 ثوانٍ، زر"`.
  - `"Next, Button"` / `"التالي، زر"` (adds `"Disabled"` / `"معطَّل"` if no next track exists).
- **Final control on screen:** `"More options, Button"` / `"المزيد من الخيارات، زر"`.

**Expected Focus Behavior:**
- Decorative cover artwork never receives TalkBack focus.
- One-finger swipe order visits Header → Title → Metadata → Seek slider → Times → Speed → Seek step → Volume → 5 Transport buttons → `"More options, Button"` (strictly last).

**PASS / FAIL / NOT VERIFIED Criteria:**
- **PASS:** Seek bar speaks position/total/percent and scrubs smoothly, audio speed changes (`0.75×`, `1.5×`, `2.0×`, `1.0×`) sound clean and pitch-preserved through headphones/speaker, Play/Pause announces live state, disabled Previous/Next announce Disabled, and `More options` is last.
- **FAIL:** Audio distorts or crackles at non-1.0× speed, seek bar omits position/duration, disabled buttons sound enabled, video tools appear for audio, or `More options` is not the final element.
- **NOT VERIFIED:** Not executed with live audio playback listening on a physical device.

---

### `MT-A05` — Player Audio Tools via More Options (A-B Loop, Audio Delay, Sleep Timer, Equalizer, Bookmarks)

**Starting Point:** Inside **Audio Player** with an audio track loaded (test in **Arabic** first to verify localization, then **English**).

**Navigation Path & Steps:**
1. Swipe to the final button `"المزيد من الخيارات، زر"` / `"More options, Button"` and double-tap it.
2. Verify heading `"المزيد من الخيارات، عنوان"` / `"More options, Heading"`, Close button `"إغلاق، زر"` / `"Close, Button"`, and zero `"Drag handle"`.
3. **A-B Loop:** Swipe to `"تكرار أ-ب: متوقف"` / `"A-B loop: Off"` and double-tap it.
   - Swipe through Point A, Point B, Set point A, Set point B, and Clear A-B (confirm Clear A-B announces Disabled while unset).
   - Double-tap `"تحديد النقطة أ"` / `"Set point A"`, confirm Point A announces a spoken duration and Clear A-B becomes enabled, then double-tap `"مسح أ-ب"` / `"Clear A-B"` and double-tap `"إغلاق"` / `"Close"`.
4. **Audio Delay:** Reopen `"المزيد من الخيارات"` / `"More options"` → activate `"تأخير الصوت"` / `"Audio delay"`.
   - Swipe through the heading, hint text, Offset slider, Reset, Decrease, Increase, Cancel, and Apply.
   - Double-tap the Increase button once, confirm the slider value changes, double-tap `"إعادة تعيين"` / `"Reset"`, then double-tap `"إلغاء"` / `"Cancel"`.
5. **Sleep Timer:** Reopen `"More options"` → activate `"مؤقت النوم: إيقاف"` / `"Sleep timer: Off"`.
   - Swipe through preset radio chips (`Off`, `15 minutes`, `30 minutes`, …), the custom Minutes edit box, Apply (Disabled when empty), Advanced heading, `"Fade out before stopping"` switch, and `"Stop after the current item"` switch, then activate `"Close"`.
6. **Equalizer:** Reopen `"More options"` → activate `"معادل الصوت"` / `"Equalizer"`.
   - Swipe through heading, `"Enable equalizer"` switch, preset radio chips (`Flat`, `Normal`, `Classical`, …), frequency band sliders (`60 Hz`, `230 Hz`, … with `+0.0 dB`), `"Reset bands"`, and `"Close"`.
7. **Bookmarks:** Reopen `"More options"` → activate `"العلامات المرجعية"` / `"Bookmarks"`.
   - Verify current position uses spoken duration (not raw `MM:SS`), double-tap `"إضافة علامة"` / `"Add bookmark"`, confirm default name, double-tap `"حفظ"` / `"Save"`, verify the created bookmark exposes item-named **Go to**, **Rename bookmark**, and **Delete bookmark** buttons, delete the test bookmark, then double-tap `"إغلاق"` / `"Close"`.

**Expected TalkBack Announcements:**
- **A-B Loop:**
  - Arabic: `"تكرار أ-ب، عنوان"`, `"النقطة أ: غير محددة"`, `"النقطة ب: غير محددة"`, `"تحديد النقطة أ، زر"`, `"تحديد النقطة ب، زر"`, `"مسح أ-ب، زر، معطَّل"` (ZERO Latin `"A: —"` or `"B: —"`).
  - English: `"A-B loop, Heading"`, `"Point A: Not set"`, `"Point B: Not set"`, `"Set point A, Button"`, `"Set point B, Button"`, `"Clear A-B, Button, Disabled"`.
- **Audio Delay:**
  - Arabic: `"تأخير الصوت، عنوان"`, `"الإزاحة (مللي ثانية): 0 مللي ثانية، شريط تمرير"` (ZERO English `"ms"`), `"إعادة تعيين، زر"`, `"تقليل تأخير الصوت بمقدار 0.1 ث، زر"`, `"زيادة تأخير الصوت بمقدار 0.1 ث، زر"`.
  - English: `"Audio delay, Heading"`, `"Offset (ms): 0 ms, Seek control"`, `"Reset, Button"`, `"Decrease audio delay by 0.1 s, Button"`, `"Increase audio delay by 0.1 s, Button"`.
- **Sleep Timer:** `"Sleep timer, Heading"` / `"مؤقت النوم، عنوان"`, preset chips with `Radio button` + `Selected`/`Not selected`, `"Minutes, Edit box"` / `"الدقائق، مربع تعديل"`, switches with `Switch` + `On`/`Off`.
- **Equalizer:** `"Equalizer, Heading"` / `"معادل الصوت، عنوان"`, `"Enable equalizer, Switch"` / `"تفعيل معادل الصوت، مفتاح تبديل"`, preset `Radio button`s, band sliders (e.g., `"60 Hz: +0.0 dB, Seek control"`).
- **Bookmarks:** `"Bookmarks, Heading"` / `"العلامات المرجعية، عنوان"`, `"Now playing: <spoken duration>"` / `"قيد التشغيل: <المدة المنطوقة>"`, and action buttons qualified with the bookmark name (e.g., `"Delete bookmark: <Name>, Button"` / `"حذف العلامة: <Name>، زر"`).

**Expected Focus Behavior:**
- Opening each dialog traps TalkBack swipes inside the dialog starting from its heading; swiping right continuously scrolls tall dialogs (`Sleep timer`, `Equalizer`) down to `"Close, Button"`.

**PASS / FAIL / NOT VERIFIED Criteria:**
- **PASS:** All 5 dialogs announce headings, localized units, descriptive step button names, proper Disabled/Enabled states, and spoken durations in Arabic and English.
- **FAIL:** `"ms"` or `"A: —"` leaks into Arabic, Clear A-B sounds enabled when unset, step buttons speak only `"-0.1"`, or any bookmark button lacks its bookmark name.
- **NOT VERIFIED:** One or more of the 5 dialogs was not tested in both languages on a physical device.

---

### `MT-A06` — Video Player (Portrait, Subtitles Dialog, & Fullscreen Landscape)

**Starting Point:** On **Library → Video tab** with a local video file longer than 1 minute.

**Navigation Path & Steps:**
1. Focus a video file longer than 1 minute and double-tap it to open **Portrait Video Player**.
2. Swipe right from the top bar past the video controls to confirm `"Fullscreen, Button"` / `"ملء الشاشة، زر"` appears **only once** (not duplicated).
3. Swipe to the bottom `"More options, Button"` / `"المزيد من الخيارات، زر"`, double-tap it, swipe to `"Subtitles"` / `"الترجمة"`, and double-tap to open the **Subtitles** dialog.
4. Swipe right through the **Subtitles** dialog:
   - Check switches (`Show subtitles`, `Auto-detect subtitles`, `Speak subtitles`).
   - Check Subtitle offset slider and `"Decrease subtitle offset by 0.1 s"` / `"Increase subtitle offset by 0.1 s"` buttons.
   - Check **Text color** and **Background** rows (must speak human localized color names, ZERO `#` hex strings).
   - Double-tap `"Text color"` / `"لون النص"` to open the palette dialog, swipe across at least 4 color options to verify human color names only, then double-tap `"Close"` / `"إغلاق"`, and close the Subtitles dialog.
5. Back in Portrait Video Player, swipe to `"Fullscreen, Button"` / `"ملء الشاشة، زر"` and double-tap it to enter **Fullscreen Landscape**.
6. Wait **6 full seconds** without touching the screen while TalkBack is enabled. Then swipe right **once** with one finger to confirm controls did **not** auto-hide (TalkBack must immediately speak an active player control, NOT `"Show player controls, Button"`).
7. Swipe through all Fullscreen controls: Back/Exit, Title heading, Video aspect, Rotate screen, Picture-in-Picture, Seek slider (adjust once with swipe up to hear spoken position update), Speed selector (open it and verify items announce `Radio button` + `Selected` state, then close), 5 transport buttons, **Exit fullscreen**, and **More options**.
8. Focus `"Exit fullscreen, Button"` / `"إنهاء ملء الشاشة، زر"` and double-tap to return to Portrait Video Player.

**Expected TalkBack Announcements:**
- Portrait Video: single `"Fullscreen, Button"` / `"ملء الشاشة، زر"`, plus `"Picture in picture, Button"` / `"صورة داخل صورة، زر"`.
- Subtitles Dialog (Arabic): `"الترجمة، عنوان"`, `"تقليل إزاحة الترجمة بمقدار 0.1 ث، زر"`, `"زيادة إزاحة الترجمة بمقدار 0.1 ث، زر"`, `"لون النص: أبيض، زر"`, `"الخلفية: أسود داكن شبه شفاف، زر"` (ZERO `#FFFFFFFF` or `#B3000000`).
- Subtitles Dialog (English): `"Subtitles, Heading"`, `"Decrease subtitle offset by 0.1 s, Button"`, `"Increase subtitle offset by 0.1 s, Button"`, `"Text color: White, Button"`, `"Background: Dark semi-transparent black, Button"`.
- Fullscreen Landscape: exit button speaks `"Exit fullscreen, Button"` / `"إنهاء ملء الشاشة، زر"` (NEVER `"Fullscreen"`). Fullscreen Seek bar speaks `"Playback position, <elapsed> of <total>, <X>%, Seek control"` and announces the updated spoken position when scrubbed.

**Expected Focus Behavior:**
- Controls remain continuously focusable in Fullscreen Landscape while TalkBack Touch Exploration is enabled (no unexpected auto-hide timeout).
- Exiting Fullscreen returns cleanly to Portrait Video Player without crashing or stopping playback.

**PASS / FAIL / NOT VERIFIED Criteria:**
- **PASS:** Single Fullscreen button in portrait, `"Exit fullscreen"` / `"إنهاء ملء الشاشة"` in fullscreen, controls never auto-hide under TalkBack after 6 seconds, fullscreen seek announces spoken position, and zero `#` hex codes appear in Subtitles.
- **FAIL:** Duplicate Fullscreen button exists, controls disappear during the 6-second wait under TalkBack, exit reads `"Fullscreen"`, or any `#` hex string is spoken.
- **NOT VERIFIED:** Not executed with a real video file in both portrait and fullscreen on a physical device.

---

### `MT-A07` — Playlists, Queue, History (12-Hour Arabic AM/PM), & Incomplete Content

**Starting Point:** On **Home** / **الرئيسية**, with at least one short audio file (5–15 seconds) and one longer audio file (> 1 minute) available in **Library**.

**Navigation Path & Steps:**
1. **Playlists:** Activate `"Playlists, Tab"` / `"قوائم التشغيل، علامة تبويب"` in the bottom bar.
   - Swipe through Import/Export M3U buttons, Smart Playlists (`Favorites`, `Most played`, `Recently added`, `Continue listening`), Current Queue items, and any Saved Playlist (create a test playlist if none exists).
   - Confirm every Smart Playlist action button speaks the playlist name, and confirm a Saved Playlist has **no duplicate Open button** (only one `"Open: <Name>"` button alongside Play, Add to queue, Rename, Delete).
2. **History (Independent Operations & 12-Hour AM/PM):**
   - Open the longer audio file from **Library**, let it play for 5 seconds, pause and navigate **Back** to **Home**.
   - Open that **same** audio file a **second time**, let it play for 5 seconds, pause and navigate **Back** to **Home**.
   - Switch to **Arabic** (`تغيير اللغة` → `العربية`), then activate `"السجل"` (`History`) on **Home**.
   - Swipe through the History list: confirm **two separate entries** exist for the same file (newest first), each announcing filename, type (`ملف صوتي`), date, and 12-hour time with `"صباحاً"` or `"مساءً"`.
   - Swipe to `"عمليات أخرى لهذا الملف"` / `"Other operations for this item"` on the item, double-tap it, verify the bottom sheet lists all recorded timestamped operations with localized `"إغلاق"` / `"Close"` button and zero `"Drag handle"`, then close it.
3. **Incomplete Content (Unfinished Tracking & Automatic Removal on Completion):**
   - Return to **Home** and activate `"المحتوى غير المكتمل"` / `"Incomplete content"`.
   - Swipe through the partially played item: confirm there is **no unlabeled progress bar focus stop**, and confirm all 3 action buttons carry the track title (`"Resume playback: <Title>"`, `"Start from the beginning: <Title>"`, `"Remove from incomplete content: <Title>"`).
   - Return to **Library**, play the **short audio file (5–15 seconds)** all the way to natural playback completion (wait until playback stops automatically at the end), then return to **Home → Incomplete content** and confirm the completed file was **automatically removed** from Incomplete Content while its entry remains in **History**.

**Expected TalkBack Announcements:**
- Playlists: `"Play: Recently added, Button"` / `"تشغيل: أُضيف حديثًا، زر"`, `"Add to queue: Recently added, Button"` / `"إضافة إلى القائمة: أُضيف حديثًا، زر"`.
- History (Arabic): `"السجل، عنوان"`, entry summary with filename + `"ملف صوتي"` + date + `"صباحاً"` / `"مساءً"`, `"عمليات أخرى لهذا الملف: <Title>، زر"`, `"تشغيل: <Title>..."`, `"إزالة من السجل: <Title>..."` (no duplicate total-operations count spoken twice in the header).
- Incomplete Content: `"Incomplete content, Heading"` / `"المحتوى غير المكتمل، عنوان"`, single merged progress summary with spoken durations and percentage, followed by title-qualified Resume, Restart, and Remove buttons.

**Expected Focus Behavior:**
- No decorative progress bar receives focus on Incomplete Content.
- All list action buttons are distinct, logically ordered, and carry unambiguous item context.

**PASS / FAIL / NOT VERIFIED Criteria:**
- **PASS:** Independent duplicate History entries + 12-hour Arabic AM/PM + Item Operations sheet work, Incomplete Content hides decorative progress bars and auto-removes naturally completed tracks, and all action buttons include item/playlist context.
- **FAIL:** Repeated playback overwrites old History timestamps, AM/PM is missing in Arabic, an unlabeled progress bar gets focus, finished tracks stay in Incomplete Content, or any button announces bare `"Play"`/`"Remove"` without item context.
- **NOT VERIFIED:** Not executed end-to-end (including natural completion of a short file) on a physical device.

---

### `MT-A08` — Search Screen & YouTube Search Results

**Starting Point:** On **Home** / **الرئيسية** with an active internet connection (Wi-Fi or mobile data).

**Navigation Path & Steps:**
1. Activate `"Search, Tab"` / `"البحث، علامة تبويب"` in the bottom navigation bar.
2. Swipe across `"YouTube, Tab"` / `"يوتيوب، علامة تبويب"` and `"Device & App, Tab"` / `"الجهاز والتطبيق، علامة تبويب"` to confirm `Tab` role and `Selected` state.
3. Ensure the **YouTube** tab is selected, swipe to `"Search YouTube, Edit box"` / `"البحث في يوتيوب، مربع تعديل"`, double-tap it, type a real query (for example `"classical piano"` or `"قرآن كريم"`), and activate `"Search, Button"` / `"بحث، زر"`.
4. Wait for search results to load, then swipe right across the first YouTube result card from start to end.
5. Confirm you focus all 3 distinct elements independently:
   - Result metadata summary (title, channel, spoken duration).
   - `"Play: <Video title>, Button"` / `"تشغيل: <Video title>، زر"`.
   - `"Open in YouTube: <Video title>, Button"` / `"فتح في يوتيوب: <Video title>، زر"`.
6. *(Optional offline check)* Enable Airplane Mode temporarily, trigger a search, verify the error text is announced once politely without re-reading the `"Retry"` and `"Settings"` buttons as part of the live announcement, then disable Airplane Mode.

**Expected TalkBack Announcements:**
- Tabs: `"YouTube, Tab, Selected"` / `"يوتيوب، علامة تبويب، محدَّد"`, `"Device & App, Tab"` / `"الجهاز والتطبيق، علامة تبويب"`.
- Result card (verifies `A11Y-01`):
  - Metadata summary including video title, channel name, and natural spoken duration (not raw `MM:SS`).
  - `"Play: <Video title>, Button"` / `"تشغيل: <Video title>، زر"`.
  - `"Open in YouTube: <Video title>, Button"` / `"فتح في يوتيوب: <Video title>، زر"`.
- Offline error (if tested): `"Could not search YouTube..."` / `"تعذر البحث في يوتيوب..."` announced politely once, followed by independently focusable `"Retry, Button"` / `"إعادة المحاولة، زر"`.

**Expected Focus Behavior:**
- Swiping right visits each YouTube result's summary, Play button, and Open in YouTube button in sequence with no swallowed child buttons.

**PASS / FAIL / NOT VERIFIED Criteria:**
- **PASS:** Real online YouTube results load and every result exposes independent, title-qualified `Play` and `Open in YouTube` buttons with natural spoken durations.
- **FAIL:** Search fails while online without a clear message, `Play` / `Open in YouTube` buttons are swallowed or unreachable via TalkBack, or error live-region repeatedly reads buttons.
- **NOT VERIFIED:** Device had no internet connection or test was not executed on a physical device.

---

### `MT-A09` — Settings Overview, Accessibility Settings, & Masked Network Credentials

**Starting Point:** On **Home** / **الرئيسية** (test in **Arabic** and **English**).

**Navigation Path & Steps:**
1. Activate `"Settings, Tab"` / `"الإعدادات، علامة تبويب"` in the bottom navigation bar.
2. Swipe through the Settings overview cards until TalkBack announces `"Accessibility"` / `"الإتاحة"`, then double-tap it.
3. Swipe right through every single item inside **Accessibility Settings** from top to bottom.
4. Double-tap `"Back, Button"` / `"رجوع، زر"` to return to Settings Overview.
5. Swipe to `"Network"` / `"الشبكة"`, double-tap it, and inspect `"YouTube Data API v3 Key"` and `"Proxy password"` (if unset, optionally enter a temporary dummy word in `"Proxy password"`, save, swipe onto the row to verify TalkBack's spoken value, then clear it back to empty).
6. Return to Settings Overview → open `"Subtitles"` / `"الترجمة"`, swipe to **Text color** and **Background**, and confirm human localized color names (zero `#` hex strings).

**Expected TalkBack Announcements:**
- **Accessibility Settings (English):**
  - `"Back, Button"`, `"Accessibility, Heading"`.
  - `"Screen reader support. Always enabled. Turn on TalkBack in Android accessibility settings."`
  - `"Announce position and time remaining, Switch, On/Off"`
  - `"Haptic feedback, Switch, On/Off"`
  - `"Larger controls, Switch, On/Off"`
- **Accessibility Settings (Arabic):**
  - `"رجوع، زر"`, `"الإتاحة، عنوان"`.
  - `"دعم قارئ الشاشة. مفعّل دائمًا. شغّل TalkBack من إعدادات إمكانية الوصول في أندرويد."`
  - `"نطق الموضع والوقت المتبقي، مفتاح تبديل، مفعّل/متوقف"`
  - `"الاهتزاز اللمسي، مفتاح تبديل، مفعّل/متوقف"`
  - `"أزرار أكبر، مفتاح تبديل، مفعّل/متوقف"`
- **Network masked secret (when set):** Announces `"Configured"` / `"مضبوط"` (NEVER `"bullet bullet bullet..."`).
- **Settings Subtitles:** Announces human color names (`"White"` / `"أبيض"`, `"Dark semi-transparent black"` / `"أسود داكن شبه شفاف"`), zero `#` hex strings.

**Expected Focus Behavior:**
- Toggling any switch in Accessibility Settings keeps focus on that switch and announces the updated On/Off state immediately.
- Navigating back returns cleanly to Settings Overview.

**PASS / FAIL / NOT VERIFIED Criteria:**
- **PASS:** Screen reader support explanation is clear, all 3 switches announce `Switch` + On/Off state, masked credentials announce `"Configured"` / `"مضبوط"`, and Subtitle settings announce human color names.
- **FAIL:** Any switch omits role or On/Off state, masked secrets read bullet characters, or raw `#` hex codes appear in Subtitles Settings.
- **NOT VERIFIED:** Not executed in both languages on a physical device.

---

### `MT-A10` — MiniPlayer Ergonomics Across Non-Player Screens

**Starting Point:** Start playing a local audio file in **Player**, then activate `"Back, Button"` / `"رجوع، زر"` to return to **Library** (and also check **Home** and **Settings**).

**Navigation Path & Steps:**
1. Swipe right down through the screen content until TalkBack reaches the **MiniPlayer** region positioned immediately before the bottom navigation bar.
2. Confirm there is **no unlabeled progress bar** focus stop directly before the MiniPlayer.
3. Swipe across all 4 interactive controls in the MiniPlayer:
   - MiniPlayer open-player summary button.
   - Play/Pause button (double-tap once to pause, verify `"Play, Paused"`, double-tap again to resume).
   - Next button.
   - Stop playback button (do not activate until after step 4, or test last).
4. Swipe back to the MiniPlayer open-player summary button and double-tap it to confirm it reopens the full **Player** screen.

**Expected TalkBack Announcements:**
- Open-player button:
  - English: `"Mini player: <Title>, <Artist if available>, Playing/Paused, <spoken elapsed> of <spoken total>, Button"`.
  - Arabic: `"المشغّل المصغّر: <Title>، يعمل/متوقف مؤقتاً، <المنقضي> من <الإجمالي>، زر"`.
- Play/Pause: `"Pause, Playing, Button"` ↔ `"Play, Paused, Button"` / `"إيقاف مؤقت، يعمل، زر"` ↔ `"تشغيل، متوقف مؤقتاً، زر"`.
- Next: `"Next, Button"` / `"التالي، زر"` (or `"Disabled"` if no next item).
- Stop: `"Stop playback, Button"` / `"إيقاف التشغيل، زر"`.

**Expected Focus Behavior:**
- Opening Home, Library, Playlists, or Settings while media is active does NOT force TalkBack focus onto the MiniPlayer (focus starts at the screen top as expected).
- Swiping right smoothly moves from screen content → MiniPlayer controls → 5 bottom navigation tabs without trapping focus.

**PASS / FAIL / NOT VERIFIED Criteria:**
- **PASS:** MiniPlayer speaks full metadata + spoken time + Play/Pause live state, has zero stray unlabeled progress bar stops, never steals initial focus, and opens the full Player reliably.
- **FAIL:** Unlabeled progress bar receives focus, MiniPlayer steals focus or traps navigation away from bottom tabs, or Play/Pause omits live state.
- **NOT VERIFIED:** Not executed during live active playback on a physical device.

---

## 3. Suite B — Dialog & Bottom-Sheet Focus Entry & Dismissal Restoration Under Live TalkBack

**Objective:** Verify that on a physical Android device with Google TalkBack active, every dialog and bottom sheet moves TalkBack accessibility focus inside the popup on open and returns TalkBack accessibility focus cleanly to the launching control or parent screen after dismissal via **both** Close/Cancel activation **and** the System Back gesture.

> **Why This Remains `NOT VERIFIED`:** Hardware keyboard `KEYCODE_BACK` and `KEYCODE_ENTER` tests on the Android 16 emulator confirmed exact keyboard focus return (`restored_exact = True`) for `LanguageSwitcherDialog`, `BrowseMediaSheet`, and `PlayerMoreOptionsSheet`. However, touch-based Google TalkBack uses Android Accessibility Focus (separate from keyboard input focus) and MUST be verified directly on a physical Android phone.

---

### `MT-B01` — Language Switcher Dialog Focus Restoration

**Starting Point:** On **Home** / **الرئيسية** with TalkBack focused on `"Switch language, Button"` / `"تغيير اللغة، زر"`.

**Navigation Path & Steps:**
1. Double-tap `"Switch language, Button"` / `"تغيير اللغة، زر"`. Listen carefully to the very first announcement after the dialog opens.
2. Swipe right to verify TalkBack stays strictly inside the language choices and `"Cancel, Button"` / `"إلغاء، زر"`.
3. Double-tap `"Cancel, Button"` / `"إلغاء، زر"`. Immediately note what TalkBack announces, then swipe right once and note the next element.
4. Swipe back to `"Switch language, Button"`, double-tap to reopen the dialog, then perform the **System Back gesture**. Note what TalkBack announces immediately and after one swipe right.

**Expected TalkBack Announcements:**
- On open: `"Switch language, Heading"` / `"تغيير اللغة، عنوان"` (or the first language item inside the dialog).
- On dismiss (both Cancel double-tap and Back gesture): announces `"Switch language, Button"` / `"تغيير اللغة، زر"` (or the immediately adjacent Home header control).

**Expected Focus Behavior:**
- While open, TalkBack cannot swipe onto Home content behind the dialog.
- After dismissing by either method, TalkBack focus lands predictably back on `"Switch language, Button"` (or the Home header) without going silent or jumping to the bottom navigation bar.

**PASS / FAIL / NOT VERIFIED Criteria:**
- **PASS:** Focus traps cleanly inside the dialog while open and returns predictably to `"Switch language"` / Home header on both `Cancel` and Back dismissal.
- **FAIL:** Focus leaks onto Home behind the dialog, goes completely silent requiring Explore-by-Touch recovery after close, or jumps randomly to an unrelated control.
- **NOT VERIFIED:** Not executed with live TalkBack on a physical phone.

---

### `MT-B02` — Browse Media Bottom Sheet Focus Restoration

**Starting Point:** On **Home** / **الرئيسية** with TalkBack focused on `"Browse media..."` / `"تصفح الوسائط..."`.

**Navigation Path & Steps:**
1. Double-tap `"Browse media"` / `"تصفح الوسائط"`. Note the first element TalkBack announces.
2. Swipe to `"Close, Button"` / `"إغلاق، زر"` and double-tap it. Note what TalkBack announces on dismissal and after one swipe right.
3. Reopen `"Browse media"`, then dismiss using the **System Back gesture**. Note what TalkBack announces on dismissal and after one swipe right.

**Expected TalkBack Announcements:**
- On open: `"Browse media, Heading"` / `"تصفح الوسائط، عنوان"` (zero `"Drag handle"`).
- On dismiss (both Close double-tap and Back gesture): `"Browse media..."` / `"تصفح الوسائط..."` (or the Home Quick Actions top region).

**Expected Focus Behavior:**
- Focus enters the sheet cleanly, does not read invisible sheet options after dismissal, and returns smoothly to `"Browse media"` / Quick Actions on Home.

**PASS / FAIL / NOT VERIFIED Criteria:**
- **PASS:** Both Close activation and Back gesture dismiss the sheet and return TalkBack focus cleanly to Home (`Browse media` or Quick Actions).
- **FAIL:** Focus remains stranded on invisible sheet items, goes silent with no swipe response, or navigates away from Home.
- **NOT VERIFIED:** Not executed with live TalkBack on a physical phone.

---

### `MT-B03` — Player More Options Bottom Sheet Focus Restoration

**Starting Point:** Inside **Audio Player** (or **Video Player**) with TalkBack focused on the bottom `"More options, Button"` / `"المزيد من الخيارات، زر"`.

**Navigation Path & Steps:**
1. Double-tap `"More options, Button"` / `"المزيد من الخيارات، زر"`. Note the initial TalkBack announcement.
2. Swipe to `"Close, Button"` / `"إغلاق، زر"` and double-tap it. Note where TalkBack focus lands on the Player screen.
3. Reopen `"More options, Button"`, then perform the **System Back gesture**. Note where TalkBack focus lands and confirm you are still inside the **Player** screen (NOT exited to Library/Home).

**Expected TalkBack Announcements:**
- On open: `"More options, Heading"` / `"المزيد من الخيارات، عنوان"` (zero `"Drag handle"`).
- On dismiss: announces `"More options, Button"` / `"المزيد من الخيارات، زر"` or an active Player control while remaining on **Player** / **المشغّل**.

**Expected Focus Behavior:**
- Dismissing via either Close or Back keeps you on the Player screen and restores active TalkBack navigation immediately.

**PASS / FAIL / NOT VERIFIED Criteria:**
- **PASS:** Both Close and Back dismiss the sheet cleanly, keep the user in Player, and restore responsive TalkBack focus.
- **FAIL:** Back gesture accidentally closes the Player screen too, focus becomes trapped/silent, or invisible sheet items remain focusable.
- **NOT VERIFIED:** Not executed with live TalkBack on a physical phone.

---

### `MT-B04` — Feature AlertDialogs Focus Restoration (7 Dialogs)

**Starting Point:** Inside **Player** (use a video file so **Subtitles** is available; also test **Open URL** from **Home → Browse media → Open URL**).

**Navigation Path & Steps:**
Test each of the following 7 AlertDialogs twice — once dismissing by double-tapping **Close/Cancel**, and once dismissing via the **System Back gesture**:
1. **Audio delay** (`Player → More options → Audio delay` → `Cancel` / Back)
2. **A-B loop** (`Player → More options → A-B loop` → `Close` / Back)
3. **Sleep timer** (`Player → More options → Sleep timer` → `Close` / Back)
4. **Equalizer** (`Player → More options → Equalizer` → `Close` / Back)
5. **Bookmarks** (`Player → More options → Bookmarks` → `Close` / Back)
6. **Subtitles** (`Video Player → More options → Subtitles` → `Close` / Back)
7. **Open URL** (`Home → Browse media → Open URL` → `Cancel` / Back)

**Expected TalkBack Announcements:**
- On open: each dialog announces its localized heading (`"Audio delay, Heading"` / `"تأخير الصوت، عنوان"`, `"A-B loop, Heading"` / `"تكرار أ-ب، عنوان"`, `"Sleep timer, Heading"` / `"مؤقت النوم، عنوان"`, `"Equalizer, Heading"` / `"معادل الصوت، عنوان"`, `"Bookmarks, Heading"` / `"العلامات المرجعية، عنوان"`, `"Subtitles, Heading"` / `"الترجمة، عنوان"`, `"Open URL, Heading"` / `"فتح رابط، عنوان"`).
- On dismiss: announces an active control on the underlying **Player** (for dialogs 1–6) or **Home** (for Open URL).

**Expected Focus Behavior:**
- Every dialog confines TalkBack focus inside itself while open and returns responsive TalkBack focus to the parent screen on both button and Back dismissal, never crashing or popping the parent screen.

**PASS / FAIL / NOT VERIFIED Criteria:**
- **PASS:** All 7 dialogs announce their heading on open, trap focus cleanly, and restore active parent-screen TalkBack focus on both Close/Cancel and Back dismissal.
- **FAIL:** Any of the 7 dialogs fails to trap focus, loses TalkBack responsiveness after dismissal, or pops the underlying Player screen.
- **NOT VERIFIED:** Fewer than all 7 dialogs were tested on a physical phone.

---

### `MT-B05` — Nested & Confirmation Dialogs Focus Restoration

**Starting Point:** Test these three multi-level or destructive-confirmation dialog flows with TalkBack enabled:
1. **Nested Palette Dialog:** On **Video Player → More options → Subtitles**, swipe to `"Text color..."` / `"لون النص..."` and double-tap it to open the color palette dialog on top of Subtitles.
   - Double-tap `"Close, Button"` / `"إغلاق، زر"` (and repeat with **System Back gesture**).
   - Confirm you are STILL inside the **Subtitles** dialog (swipe right to verify Subtitles controls remain active, NOT dismissed back to Player). Close Subtitles afterward.
2. **Clear History Confirmation:** On **Home → History**, swipe to `"Clear history, Button"` / `"مسح السجل، زر"`, double-tap it, verify the confirmation dialog opens, then double-tap `"Cancel, Button"` / `"إلغاء، زر"`. Confirm History items are preserved and focus returns to History.
3. **Clear Incomplete Content Confirmation:** On **Home → Incomplete content**, swipe to `"Clear incomplete content, Button"` / `"مسح قائمة المحتوى غير المكتمل، زر"`, double-tap it, verify the confirmation dialog opens, then double-tap `"Cancel, Button"` / `"إلغاء، زر"`. Confirm Incomplete items are preserved and focus returns to Incomplete Content.

**Expected TalkBack Announcements:**
- Nested palette open: `"Text color, Heading"` / `"لون النص، عنوان"`. After closing palette: TalkBack announces a control inside **Subtitles** (e.g., `"Text color..."` or `"Subtitles, Heading"`).
- Confirmation dialogs open: `"Clear history, Heading"` / `"مسح السجل، عنوان"` and `"Clear incomplete content, Heading"` / `"مسح قائمة المحتوى غير المكتمل، عنوان"`. After `Cancel`: focus returns to History / Incomplete Content with items intact.

**Expected Focus Behavior:**
- Closing the inner Color Palette dialog dismisses ONLY the inner dialog and leaves TalkBack focus cleanly inside the outer Subtitles dialog.
- Cancelling either destructive confirmation preserves all user data and restores focus to the parent screen.

**PASS / FAIL / NOT VERIFIED Criteria:**
- **PASS:** Inner palette closes without dismissing Subtitles, and both Cancel actions preserve data and restore focus cleanly.
- **FAIL:** Closing the color palette closes Subtitles too, Cancel deletes data, or focus is stranded after closing any dialog.
- **NOT VERIFIED:** Not executed with live TalkBack on a physical device.

---

## 4. Suite C — 200% System Font Scaling & Larger Controls Under Live TalkBack

**Objective:** Verify full TalkBack reachability, scrollability, unambiguous Explore-by-Touch targets, and crash-free stability when Android display font size is at **200%** (`font_scale = 2.0` / largest step) AND in-app **Larger controls** (`أزرار أكبر`) is switched **On**.

> **Why Physical Verification Remains Required:** Android 16 emulator inspection at `font_scale = 2.0` + Larger Controls ON verified `0` horizontal overflows, `0` unlabeled app clickables, `54.1dp`/`70.1dp` transport buttons, and `0` crashes/ANRs. Physical-device confirmation of continuous TalkBack swipe-scrolling and Explore-by-Touch comfort remains `NOT VERIFIED` until executed below.

### Setup Before `MT-C01`

1. In **M S Media Player**, open **Settings → Accessibility** (`الإعدادات ← الإتاحة`), swipe to `"Larger controls, Switch"` / `"أزرار أكبر، مفتاح تبديل"`, and double-tap if needed until TalkBack says `"On"` / `"مفعّل"`.
2. Open **Android Settings → Display → Display size and text** (or **Font size**), focus the **Font size** slider, and increase it to the **maximum (200% / largest setting)**.
3. Switch back to **M S Media Player** with TalkBack active.

---

### `MT-C01` — Home Screen & Bottom Navigation at 200% Font Scale

**Starting Point:** On **Home** / **الرئيسية** at **200% system font size** with **Larger controls ON** (test in **Arabic**, then switch to **English** and repeat).

**Navigation Path & Steps:**
1. Swipe right continuously from `"M S Media Player, Heading"` through the header buttons, all 4 Quick Actions (`Browse media`, `Library`, `Incomplete content`, `History`), recent items, and all 5 bottom navigation tabs.
2. Use **Explore by Touch** along the bottom edge of the screen across all 5 tabs to confirm each tab is easily distinguishable and announces its complete name.

**Expected TalkBack Announcements:**
- Every Quick Action button announces its full title and subtitle cleanly (`Browse media`, `Library`, `Incomplete content`, `History`).
- Every bottom navigation tab announces its **complete full name** even at 200% font size:
  - Arabic: `"الرئيسية"`, `"المكتبة"`, `"قوائم التشغيل"`, `"البحث"`, `"الإعدادات"` (must NEVER speak truncated `"قوائم ال.."`).
  - English: `"Home"`, `"Library"`, `"Playlists"`, `"Search"`, `"Settings"` (must NEVER speak truncated `"Playli..."` or `"Settin..."`).

**Expected Focus Behavior:**
- Continuous one-finger swiping auto-scrolls Home smoothly through all Quick Actions and recent items without getting stuck or skipping any card.

**PASS / FAIL / NOT VERIFIED Criteria:**
- **PASS:** Every Home action and bottom tab is reachable via swipe and Explore-by-Touch with complete full-word TalkBack announcements in both Arabic and English.
- **FAIL:** Any control becomes unreachable, TalkBack reads truncated ellipsis text on a tab, or touch targets collide so a tab cannot be activated reliably.
- **NOT VERIFIED:** Not executed at 200% system font scale on a physical phone.

---

### `MT-C02` — Audio Player & Video Player at 200% Font Scale + Larger Controls

**Starting Point:** At **200% system font size** with **Larger controls ON**, open an **Audio** file (> 1 minute) from **Library → Audio tab**.

**Navigation Path & Steps:**
1. Swipe right continuously from `"Back, Button"` through the entire Audio Player down to `"More options, Button"`.
2. Confirm TalkBack smoothly auto-scrolls to every single control: Title, Seek bar, Elapsed, Remaining, Total, Playback speed, Seek step, Volume slider, all 5 transport buttons (`Previous`, `Rewind`, `Play/Pause`, `Forward`, `Next`), and `"More options, Button"`.
3. Use **Explore by Touch** across the 5 transport buttons to verify each button has a spacious, distinct tap area that does not accidentally trigger a neighboring button.
4. Navigate **Back** to **Library → Video tab**, open a **Video** file (> 1 minute), verify Portrait Video controls are reachable, enter **Fullscreen**, verify `"Exit fullscreen, Button"` and transport controls are reachable at 200%, then exit Fullscreen.

**Expected TalkBack Announcements:**
- Audio Player: all 3 time fields (`Elapsed`, `Remaining`, `Total`), `Playback speed`, `Seek step`, `Volume`, all 5 transport buttons, and final `"More options, Button"` / `"المزيد من الخيارات، زر"` announce identically to 100% scale with zero truncation.
- Video Player: `"Fullscreen, Button"` / `"ملء الشاشة، زر"` in portrait and `"Exit fullscreen, Button"` / `"إنهاء ملء الشاشة، زر"` in fullscreen remain reachable and clearly spoken.

**Expected Focus Behavior:**
- One-finger swipe right scrolls automatically from top of Player all the way to `"More options, Button"` without getting blocked by enlarged text height.

**PASS / FAIL / NOT VERIFIED Criteria:**
- **PASS:** All Audio Player and Video Player (portrait + fullscreen) controls remain reachable, clearly announced, and cleanly separated under Explore-by-Touch at 200% + Larger Controls.
- **FAIL:** Any transport button, time label, selector, or `More options` becomes unreachable, overlaps an adjacent button on Explore-by-Touch, or causes a crash.
- **NOT VERIFIED:** Not executed at 200% + Larger Controls on a physical phone.

---

### `MT-C03` — Scrollable AlertDialogs at 200% Font Scale (`Subtitles`, `Sleep Timer`, `Equalizer`, `Audio Delay`, `A-B Loop`)

**Starting Point:** At **200% system font size** with **Larger controls ON**, inside **Video Player → More options**.

**Navigation Path & Steps:**
1. **Subtitles Dialog:** Open `"Subtitles"` / `"الترجمة"`. Keep swiping right with one finger (or two-finger scroll down) from `"Subtitles, Heading"` all the way past `"Subtitle offset"` through `"Decrease subtitle offset"`, `"Increase subtitle offset"`, `"Reset"`, `"Text size"`, `"Text color"`, `"Background"`, `"Sync mode"`, `"File encoding"`, `"Open subtitle file"`, and `"Close, Button"`. Double-tap `"Close, Button"`.
2. **Sleep Timer Dialog:** Reopen `"More options"` → open `"Sleep timer"` / `"مؤقت النوم"`. Keep swiping right through preset chips, `"Minutes, Edit box"`, `"Apply, Button"`, `"Advanced sleep options"`, `"Fade out before stopping, Switch"`, `"Stop after the current item, Switch"`, and `"Close, Button"`. Close dialog.
3. **Equalizer Dialog:** Reopen `"More options"` → open `"Equalizer"` / `"معادل الصوت"`. Keep swiping right through all frequency band sliders down to `"Reset bands, Button"` and `"Close, Button"`. Close dialog.
4. **Audio Delay & A-B Loop Dialogs:** Reopen `"More options"` → open `"Audio delay"` (swipe through `Reset`, `Decrease`, `Increase`, `Cancel`, `Apply`; tap `Cancel`), then open `"A-B loop"` (swipe through `Set point A`, `Set point B`, `Clear A-B`, `Close`; tap `Close`).

**Expected TalkBack Announcements:**
- Every control listed in steps 1–4 above is spoken in full as TalkBack scrolls through each dialog, including the bottom-most buttons (`Open subtitle file`, `Stop after the current item`, `Reset bands`, `Close`, `Cancel`, `Apply`).

**Expected Focus Behavior:**
- Continuous one-finger swiping right automatically scrolls inside every tall AlertDialog body without getting stuck halfway down, and always reaches the bottom action buttons (`Close` / `Cancel` / `Apply`).

**PASS / FAIL / NOT VERIFIED Criteria:**
- **PASS:** Every single control in all 5 dialogs — especially the bottom controls past the initial fold — is reachable and activatable via TalkBack at 200% font scale.
- **FAIL:** Any dialog fails to scroll under TalkBack, clips off a bottom button so it cannot be focused or activated, or freezes.
- **NOT VERIFIED:** Not executed across all 5 dialogs at 200% font scale on a physical phone.

---

### `MT-C04` — Restoring 100% System Font Size Without Crash or Stuck State

**Starting Point:** App open at **200% system font size** with media loaded (or on **Home**).

**Navigation Path & Steps:**
1. Switch to **Android Settings → Display → Font size** and reset **Font size** back to **Default (100%)**.
2. Switch back to **M S Media Player** via Recents or the launcher.
3. Swipe through the current screen (**Home** or **Player**) and verify normal navigation and active playback continuity.
4. Optionally open **Settings → Accessibility** and return `"Larger controls"` to your preferred setting (`On` or `Off`).

**Expected TalkBack Announcements:**
- Returning to the app announces `"M S Media Player"` and normal labels on the active screen with zero error dialogs or `"App keeps stopping"` messages.

**Expected Focus Behavior:**
- TalkBack traverses all controls smoothly immediately upon returning at 100% scale, without restarting the app or clearing the active playback queue.

**PASS / FAIL / NOT VERIFIED Criteria:**
- **PASS:** Returning to 100% font scale keeps the app responsive, preserves playback state, and exhibits zero crashes or broken focus.
- **FAIL:** App crashes, freezes, drops active playback state unexpectedly, or leaves TalkBack unable to swipe controls.
- **NOT VERIFIED:** Not executed on a physical device.

---

## 5. Suite D — Physical Device Runtime Verification on Android 6.0 (API 23) & Android 17 (API 37)

**Objective:** Verify real live runtime execution on the lowest supported OS (**Android 6.0 / API 23**) and the target newest OS (**Android 17 / API 37**). Both remain **`NOT VERIFIED`** for live runtime because only an Android 16 (API 36) emulator image was available in the development environment.

> **Note on Android 16 (API 36) Physical Devices:** If you are testing on a physical **Android 16 (API 36)** phone, execute Suites **A**, **B**, and **C** above and follow the Android 16 section in `ANDROID_DEVICE_INSTALLATION_GUIDE.md`; mark Suite D cases (`MT-D01`–`MT-D04`) as `NOT VERIFIED` with the note `"Tested on Android 16 (API 36) phone; API 23 / API 37 hardware unavailable"`.

---

### `MT-D01` — Android 6.0 (API 23) Installation, Legacy Storage Permission, & Core Playback

**Required Hardware:** Physical Android 6.0 (API 23) device (or verified Android 6.0 AVD).  
**Starting Point:** Signed `M S Media Player 4.1 Release.apk` copied to the Android 6.0 device, TalkBack enabled.

**Navigation Path & Steps:**
1. Follow `ANDROID_DEVICE_INSTALLATION_GUIDE.md` Section 7.1 (Android 6.0 installation steps) to install the APK (verifies v1 JAR signing compatibility).
2. Launch **M S Media Player** and open `"Library, Tab"` / `"المكتبة، علامة تبويب"`.
3. When prompted for permission, listen to the Android 6.0 system permission dialog (should request **Storage** / `READ_EXTERNAL_STORAGE`, NOT API 33+ granular permissions) and activate `"Allow"` / `"سماح"`.
4. Confirm local audio and video files populate in **Library** with zero crashes.
5. Open a local audio file, switch `"Playback speed"` across `0.5×`, `0.75×`, `1.0×`, `1.25×`, `1.5×`, `1.75×`, and `2.0×`, and listen for clean pitch-preserved audio.
6. Open a local video file, test Portrait playback, enter `"Fullscreen"`, scrub once, and activate `"Exit fullscreen"`.

**Expected TalkBack Announcements:**
- Installer announces `"App installed"` / `"تم تثبيت التطبيق"` (zero signature/parsing error).
- Permission prompt announces storage access (`"Allow M S Media Player to access photos, media, and files on your device?"`).
- Library announces discovered videos and audio tracks cleanly; Player announces speed changes and `"Exit fullscreen, Button"` cleanly.

**Expected Focus Behavior:**
- No crash, freeze, or missing-API dialog during permission grant, library load, speed switching, or fullscreen transition.

**PASS / FAIL / NOT VERIFIED Criteria:**
- **PASS:** Executed on real Android 6.0 (API 23) hardware/AVD with clean v1 install, working legacy storage permission, clean pitch-preserved speed playback (`0.5×`–`2.0×`), and smooth video fullscreen.
- **FAIL:** Signature parse failure, crash on API 23 (`NoSuchMethodError` / `ClassNotFoundException`), permission loop, or distorted speed audio.
- **NOT VERIFIED:** No Android 6.0 (API 23) device/AVD was available.

---

### `MT-D02` — Android 6.0 (API 23) TalkBack Navigation & Background Notification Controls

**Required Hardware:** Physical Android 6.0 (API 23) device with TalkBack enabled.  
**Starting Point:** **M S Media Player** installed and playing a local audio track on Android 6.0.

**Navigation Path & Steps:**
1. With TalkBack active, swipe through **Home**, **Library**, **Audio Player**, and **Settings → Accessibility**.
2. While audio is actively playing, press the system **Home** button so playback continues in the background.
3. Open the Android notification shade (two-finger swipe down from the top edge), swipe to the **M S Media Player** media notification, and activate **Pause**, **Play**, **Next**, and **Previous** controls using TalkBack.
4. Return to **M S Media Player**, open a video in **Fullscreen**, and adjust the **Playback position** slider once to confirm `AccessibilityLiveRegion` polite announcements work cleanly on API 23 without crashing.

**Expected TalkBack Announcements:**
- All in-app screens announce proper Arabic/English labels with zero unlabeled buttons.
- Notification shade exposes labeled media transport buttons (`Pause` / `Play`, `Previous`, `Next`) with track title.
- Fullscreen seek announces spoken position (`"Position <elapsed>, <remaining> remaining."` / `"الموضع <المنقضي>، والمتبقي <المتبقي>."`).

**Expected Focus Behavior:**
- Background playback persists smoothly when leaving the app; returning from the notification restores the active Player without losing TalkBack focus.

**PASS / FAIL / NOT VERIFIED Criteria:**
- **PASS:** Executed on real Android 6.0 (API 23) with working TalkBack navigation, working background notification controls, and crash-free polite live-region announcements.
- **FAIL:** Notification controls fail or lack labels, live-region crashes on API 23, or playback dies unexpectedly in background.
- **NOT VERIFIED:** No Android 6.0 (API 23) device/AVD was available.

---

### `MT-D03` — Android 17 (API 37) Installation, Granular Permissions, & Predictive Back

**Required Hardware:** Physical Android 17 (API 37) device or official Google Android 17 emulator image.  
**Starting Point:** Signed `M S Media Player 4.1 Release.apk` transferred to the Android 17 device, TalkBack enabled.

**Navigation Path & Steps:**
1. Follow `ANDROID_DEVICE_INSTALLATION_GUIDE.md` Section 7.3 (Android 17 steps) to install and launch **M S Media Player**.
2. Verify runtime prompts request **Notifications** (`POST_NOTIFICATIONS`) and granular **Audio** / **Photos and videos** access.
   - Test **partial access** first (`"Select photos and videos"` / `READ_MEDIA_VISUAL_USER_SELECTED`), confirm the selected items appear in **Library** without an infinite permission prompt loop, then grant full access (`"Allow all"`) and verify full library loading.
3. Test Android 17 **Predictive Back** gesture on all 4 paths:
   - **Fullscreen Video** → Predictive Back → returns to **Portrait Video**.
   - **Player** → Predictive Back → returns to **Library** (or **Home**).
   - **Settings → Accessibility** → Predictive Back → returns to **Settings Overview**.
   - **Home → History** (or **Incomplete content**) → Predictive Back → returns to **Home**.

**Expected TalkBack Announcements:**
- Installer succeeds with zero target-SDK incompatibility warnings.
- Permission dialogs announce Notifications and granular Audio/Video options clearly; partial photo/video selection loads chosen videos cleanly.
- Each Predictive Back transition announces the expected parent screen heading (`"Player"`, `"Library"`, `"Settings"`, `"M S Media Player"`).

**Expected Focus Behavior:**
- Predictive Back transitions smoothly one level up at a time without unexpectedly exiting the app, freezing the UI, or stranding TalkBack focus.

**PASS / FAIL / NOT VERIFIED Criteria:**
- **PASS:** Executed on real Android 17 (API 37) with clean install, working partial & full media permissions, working notification permission, and accurate Predictive Back on all 4 routes.
- **FAIL:** Install/targetSdk error, infinite permission prompt on partial selection, or Predictive Back exits app / freezes screen.
- **NOT VERIFIED:** No Android 17 (API 37) device or emulator image was available.

---

### `MT-D04` — Android 17 (API 37) Fullscreen, Resizable / Large-Screen Behavior, & TalkBack

**Required Hardware:** Physical Android 17 (API 37) device (phone, foldable, or tablet).  
**Starting Point:** **M S Media Player** installed and running on Android 17 (API 37) with TalkBack enabled.

**Navigation Path & Steps:**
1. Open a local video file and enter **Fullscreen**. If testing on a large screen (`sw >= 600dp`), tablet, foldable, or split-screen multi-window mode, resize or rotate the window and confirm playback continues smoothly without crashing or losing controls.
2. Start an audio track, press the system **Home** button, open the Android 17 notification shade / lock screen media widget, and test **Play/Pause**, **Previous**, and **Next** via TalkBack.
3. Execute a TalkBack spoken-audio smoke pass across **Home**, **Browse Media**, **Library**, **Audio Player** (including `1.5×` speed), **Video Fullscreen**, and **Settings → Accessibility** in both **Arabic** and **English**.

**Expected TalkBack Announcements:**
- Fullscreen exit announces `"Exit fullscreen, Button"` / `"إنهاء ملء الشاشة، زر"`; lock-screen/notification controls announce track title and Play/Pause/Next/Previous clearly; Arabic RTL and English LTR speech remain clean with zero English leaks in Arabic.

**Expected Focus Behavior:**
- Window resize, rotation, and background/foreground transitions preserve playback and keep TalkBack navigation responsive with zero crashes or ANRs.

**PASS / FAIL / NOT VERIFIED Criteria:**
- **PASS:** Executed on real Android 17 (API 37) with smooth fullscreen/resize handling, working background media controls, clean speed playback, and accessible TalkBack in Arabic & English.
- **FAIL:** Crash/ANR on resize or fullscreen, background foreground-service security exception, or broken TalkBack navigation on Android 17.
- **NOT VERIFIED:** No Android 17 (API 37) device or emulator image was available.

---

## 6. Quick Recording Reference

Record all official physical-device results, device metadata, and discovered defects inside the dedicated companion file **`ANDROID_PHYSICAL_TEST_RESULTS.md`** included in `ANDROID_PHYSICAL_DEVICE_TEST_PACKAGE/`. Do not invent results; leave any unexecuted test marked **`NOT VERIFIED`** with the exact reason.
