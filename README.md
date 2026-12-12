# MS Media Player

**مشغّل وسائط احترافي لنظامي Windows وAndroid — متاح بالكامل لذوي الاحتياجات الخاصة والمبصرين على حدّ سواء.**

[![Windows](https://img.shields.io/badge/Windows-10%2F11%20x64%20(v1.0.2)-0078D6?logo=windows&logoColor=white)](https://github.com/midomosad311-lang/MS-Media-Player/releases/tag/v1.0.2)
[![Android](https://img.shields.io/badge/Android-6.0%E2%80%9317%20(v4.1)-3DDC84?logo=android&logoColor=white)](https://github.com/midomosad311-lang/MS-Media-Player/releases/tag/android-v4.1-r2)
[![License](https://img.shields.io/badge/license-Proprietary-red)](LICENSE)

> يتوفر المشروع بإصدارين أصيلين مستقلين:
> - **نسخة Android (`M S Media Player 4.1`):** مبنية بـ **Kotlin + Jetpack Compose + Media3 (ExoPlayer)** في مجلد [`android/`](android/)، متوافقة ومختبَرة حيًا من **Android 6.0 (API 23) حتى Android 17 (API 37)**، بسبع لغات (`659` مفتاحًا) ودعم شامل لقارئ الشاشة **Google TalkBack** والواجهة العربية RTL، مع مكتبة وسائط محلية (`MediaStore`) وبحث يوتيوب حقيقي بالصور المصغّرة ومشغّل فيديو سينمائي.
> - **نسخة Windows (`MS Media Player 1.0.2`):** مبنية بـ **Python + PySide6 + محرّك VLC** في مجلد [`src/`](src/)، بستّ لغات (`575` رسالة) ودعم كامل لـ **NVDA / JAWS / Narrator** وتنقّل كامل بلوحة المفاتيح دون الحاجة إلى Python أو تثبيت VLC.

---

## التحميل المباشر

| المنصة / النسخة | الملف | الحجم | الرابط |
|---|---|---|---|
| **Android 4.1 (APK موقّع — موصى به)** | `M S Media Player 4.1 Release.apk` | `4.74` م.ب | [تحميل للأندرويد (v4.1-r2)](https://github.com/midomosad311-lang/MS-Media-Player/releases/download/android-v4.1-r2/M.S.Media.Player.4.1.Release.apk) · [صفحة الإصدار](https://github.com/midomosad311-lang/MS-Media-Player/releases/tag/android-v4.1-r2) |
| **Windows — المثبّت (موصى به)** | `MSMediaPlayer_Setup_1.0.2.exe` | ‎≈ `157.4` م.ب | [تحميل المثبّت (v1.0.2)](https://github.com/midomosad311-lang/MS-Media-Player/releases/download/v1.0.2/MSMediaPlayer_Setup_1.0.2.exe) · [صفحة الإصدار](https://github.com/midomosad311-lang/MS-Media-Player/releases/tag/v1.0.2) |
| **Windows — النسخة المحمولة** | `MSMediaPlayer.exe` | ‎≈ `157.7` م.ب | [تحميل المحمولة (v1.0.2)](https://github.com/midomosad311-lang/MS-Media-Player/releases/download/v1.0.2/MSMediaPlayer.exe) |

- **متطلبات Android:** نظام **Android 6.0 (API 23)** أو أحدث حتى **Android 17 (API 37)** (توقيع مزدوج v1 + v2). راجع [`android/INSTALL_AR.md`](android/INSTALL_AR.md) و[`android/CHANGELOG.md`](android/CHANGELOG.md).
- **متطلبات Windows:** نظام Windows 10 أو 11 (64-bit)؛ لا يحتاج Python ولا VLC ولا صلاحيات مدير، والمثبّت يدعم ستّ لغات واتفاقية ترخيص متاحة لقارئات الشاشة ومُلغِي تثبيت كاملاً. راجع [`CHANGELOG.md`](CHANGELOG.md).

### التحقق من سلامة الملفات (SHA-256)

```text
M S Media Player 4.1 Release.apk (Android — android-v4.1-r2)
d61cba2517a47102e978750062e59171428533df57935f05049b8f4fb1f7c56d

MSMediaPlayer_Setup_1.0.2.exe (Windows 1.0.2)
53263d3f0721212f1a0507db6fe08d729ea6664dbd721f510c2f6d6a3d0435dc

MSMediaPlayer.exe (Windows 1.0.2)
f13f1f276989cbcc9b469ca01e7f4c675a41694e9a577327c5cf85e72b30be80
```

---

## المزايا

- **ستّ لغات:** العربية، الإنجليزية، الإيطالية، الإسبانية، البرتغالية (البرازيل)، التركية — مع تبديل فوري دون إعادة تشغيل، واتجاه RTL تلقائي للعربية.
- **إتاحة كاملة:** توافق مع NVDA وJAWS وNarrator، وإعلان أسماء الأزرار واختصاراتها، وتنقّل كامل بلوحة المفاتيح، وثيمات عالية التباين.
- **تشغيل متقدّم:** سرعة من 0.25× إلى 4×، تقديم/تأخير قابل للضبط، تكرار A-B، علامات مرجعية (Bookmarks)، واستئناف التشغيل من حيث توقفت.
- **قوائم تشغيل:** دعم M3U، خلط عشوائي، تكرار، وإدارة قوائم متعددة.
- **صوت وفيديو:** مُعادل صوتي، مزامنة الصوت، ترجمات (SRT/ASS…)، تسريع عتاد، وتعديل حجم/لون الترجمة.
- **بثّ شبكي:** HTTP وRTSP وRTMP وHLS وDASH، مع دعم روابط يوتيوب عبر yt-dlp.
- **واجهة حديثة:** ثيمات فاتحة وداكنة وعالية التباين، وأزرار كبيرة مناسبة لضعاف البصر.
- **مستقل تمامًا:** محرّك VLC كامل (DLLs + plugins) داخل الملف التنفيذي.

---

## التثبيت والتشغيل

### الطريقة 1: المثبّت (الأسهل)

1. نزّل `MSMediaPlayer_Setup_1.0.2.exe` من [صفحة الإصدارات](https://github.com/midomosad311-lang/MS-Media-Player/releases/latest).
2. شغّله واختر اللغة، ثم وافق على اتفاقية الترخيص.
3. اختر مجلد التثبيت، ثم اضغط **تثبيت**.
4. شغّل **MS Media Player** من سطح المكتب أو قائمة ابدأ.

### الطريقة 2: النسخة المحمولة

نزّل `MSMediaPlayer.exe` وشغّله مباشرة — لا تثبيت ولا صلاحيات مدير.

### الطريقة 3: من المصدر

يتطلّب Python 3.9+ وVLC 3.x مثبّتًا على الجهاز:

```bash
git clone https://github.com/midomosad311-lang/MS-Media-Player.git
cd MS-Media-Player
python -m venv .venv
.venv\Scripts\activate
pip install -r requirements.txt
python run.py
```

أو ببساطة انقر `launch.bat` بعد تثبيت المتطلّبات.

---

## بناء الملف التنفيذي والمثبّت

يتطلّب: Python 3.12 (64-bit)، PyInstaller، VLC 3.x، وInno Setup 6.3+ (للمثبّت فقط).

```powershell
# 1) بناء MSMediaPlayer.exe في مجلد dist
powershell -ExecutionPolicy Bypass -File packaging\build_exe.ps1

# 2) بناء المثبّت
ISCC.exe /DExePath="dist\MSMediaPlayer.exe" packaging\installer.iss

# 3) اختبار ذاتي كامل للملف التنفيذي
dist\MSMediaPlayer.exe --selftest --selftest-log "%TEMP%\msmp_selftest.log"
```

التفاصيل الكاملة في [`packaging/README_BUILD.md`](packaging/README_BUILD.md).

---

## اختصارات لوحة المفاتيح

| الإجراء | الاختصار |
|---|---|
| تشغيل / إيقاف مؤقت | `Space` |
| إيقاف | `S` |
| التالي / السابق | `Ctrl+Right` / `Ctrl+Left` |
| تقديم / تأخير | `Right` / `Left` |
| رفع / خفض الصوت | `Up` / `Down` |
| كتم الصوت | `M` |
| ملء الشاشة | `F` |
| زيادة / خفض السرعة | `]` / `[` |
| السرعة الطبيعية | `\` |
| تكرار / خلط | `R` / `H` |
| فتح ملف | `Ctrl+O` |
| فتح رابط | `Ctrl+U` |
| الإعدادات | `Ctrl+P` |
| خروج | `Ctrl+Q` |

---

## الإتاحة (Accessibility)

- دعم كامل لقارئات الشاشة: **NVDA، JAWS، Narrator**.
- كل عنصر يعلن اسمه واختصاره ووصفه.
- ترتيب Tab واضح ومنطقي، وشريط التمرير عنصر مستقل يعلن المدة والمنقضي والمتبقي بالكلمات.
- ثيمات عالية التباين وخطوط قابلة للتكبير.
- لا يعتمد على السحب والإفلات (لتجنّب تعارضه مع قارئات الشاشة).

---

## اللغات

| اللغة | الرمز |
|---|---|
| العربية | `ar` |
| English | `en` |
| Italiano | `it` |
| Español | `es` |
| Português (Brasil) | `pt` |
| Türkçe | `tr` |

---

## بنية المشروع

```
src/
├── main.py                 # نقطة الدخول + وضع --selftest
├── core/                   # منطق التطبيق، الإعدادات، المسارات، الاختبار الذاتي
├── settings/               # إدارة الإعدادات
├── i18n/                   # الترجمة ومحتوى نافذة «حول»
├── accessibility/          # دعم قارئات الشاشة
├── media/                  # محرّك VLC، قوائم التشغيل، الترجمات، يوتيوب
├── ui/                     # الثيمات، العناصر، النوافذ، الحوارات
└── utils/
packaging/                  # PyInstaller + Inno Setup + اختبار المثبّت
resources/                  # الأيقونات وملفات الترجمة
tools/                      # أدوات توليد الأيقونة والترجمة والاتفاقية
```

---

## الترخيص والدعم

هذا المشروع **برنامج مجاني احتكاري** (Freeware — All Rights Reserved). الكود منشور للاطّلاع والمراجعة فقط، ولا يُسمح بنسخه أو تعديله أو إعادة توزيعه أو بيعه دون إذن كتابي مسبق. راجع [`LICENSE`](LICENSE) واتفاقية المستخدم النهائي [`packaging/EULA.txt`](packaging/EULA.txt).

- **المطوّر:** محمد مسعد — Mohamed Mosad
- **واتساب / تليجرام:** [+20 10 40 24 30 45](https://wa.me/201040243045)
- **الاقتراحات والبلاغات:** [GitHub Issues](https://github.com/midomosad311-lang/MS-Media-Player/issues)

---

## تطبيق أندرويد — M S Media Player 4.0

يتوفر إصدار أصيل لنظام **Android** (API 24+ حتى Android 16) في مجلد [`android/`](android/) مبني بـ **Kotlin + Jetpack Compose + Media3 (ExoPlayer)** بسبع لغات (`563` مفتاحاً) ودعم كامل لقارئ الشاشة **Google TalkBack** والواجهة العربية RTL.

- **تحميل ملف التثبيت (APK موقّع — `4.47` م.ب):** [M S Media Player 4.0 Release.apk](https://github.com/midomosad311-lang/MS-Media-Player/releases/download/android-v4.0/M.S.Media.Player.4.0.Release.apk)
- **صفحة إصدار أندرويد على GitHub:** [M S Media Player 4.0 (Android)](https://github.com/midomosad311-lang/MS-Media-Player/releases/tag/android-v4.0)
- **دليل التثبيت والاستخدام الكامل:** [`android/INSTALL_AR.md`](android/INSTALL_AR.md)
- **سجل التغييرات للإصدار 4.0:** [`android/CHANGELOG.md`](android/CHANGELOG.md)

---

# English

**MS Media Player** is a professional, fully accessible media player available natively for **Android (v4.0)** and **Windows (v1.0.0)**.

[![Windows](https://img.shields.io/badge/Windows-10%2F11%20x64%20(v1.0.0)-0078D6?logo=windows&logoColor=white)](https://github.com/midomosad311-lang/MS-Media-Player/releases/tag/v1.0.0)
[![Android](https://img.shields.io/badge/Android-7.0%2B%20(v4.0)-3DDC84?logo=android&logoColor=white)](https://github.com/midomosad311-lang/MS-Media-Player/releases/tag/android-v4.0)

- **Android (`android/`):** Native **Kotlin + Jetpack Compose + Media3 (ExoPlayer)** app with 7 languages, full Arabic RTL, and deep **Google TalkBack** accessibility.
- **Windows (`src/`):** Standalone **Python + PySide6 + bundled VLC** desktop app with 6 languages and full **NVDA / JAWS / Narrator** accessibility — no Python or VLC installation required.

## Download

| Platform / Edition | File | Size | Link |
|---|---|---|---|
| **Android 4.0 (Signed APK — recommended)** | `M S Media Player 4.0 Release.apk` | `4.47` MB | [Download Android APK (v4.0)](https://github.com/midomosad311-lang/MS-Media-Player/releases/download/android-v4.0/M.S.Media.Player.4.0.Release.apk) · [Release Page](https://github.com/midomosad311-lang/MS-Media-Player/releases/tag/android-v4.0) |
| **Windows — Installer (recommended)** | `MSMediaPlayer_Setup_1.0.0.exe` | ≈ `156.3` MB | [Download Installer (v1.0.0)](https://github.com/midomosad311-lang/MS-Media-Player/releases/latest/download/MSMediaPlayer_Setup_1.0.0.exe) |
| **Windows — Portable** | `MSMediaPlayer.exe` | ≈ `156.6` MB | [Download Portable (v1.0.0)](https://github.com/midomosad311-lang/MS-Media-Player/releases/latest/download/MSMediaPlayer.exe) |

- **Android requires:** Android 7.0+ (API 24, targeting Android 16 / API 36).
- **Windows requires:** Windows 10 or 11 (64-bit) — no Python, VLC, or admin privileges required.

### SHA-256 checksums

```text
M S Media Player 4.0 Release.apk (Android)
9ee6016a32f66120473f6460f53bc0131eadddecad7f9f8db6d533f3b7a37b4f

MSMediaPlayer_Setup_1.0.0.exe (Windows)
AEB789C385153EF4D0A389D1DEDAB38557718D3D9C78D1CB69096D529B34094E

MSMediaPlayer.exe (Windows)
13FE8379F8DD777B104FA924B7CC4F2DB5963FAC7E60D308622D0D9EE026C30F
```

## Features

- **Six languages:** Arabic, English, Italian, Spanish, Portuguese (Brazil) and Turkish — switched live, with automatic RTL for Arabic.
- **Full accessibility:** NVDA, JAWS and Narrator support; every control announces its name and shortcut; complete keyboard navigation; high-contrast themes.
- **Advanced playback:** 0.25×–4× speed, configurable seek intervals, A-B loop, bookmarks, and resume-where-you-left-off.
- **Playlists:** M3U support, shuffle, repeat, and multiple playlist windows.
- **Audio & video:** equalizer, audio sync, subtitles (SRT/ASS…), hardware acceleration, subtitle size/colour controls.
- **Network streaming:** HTTP, RTSP, RTMP, HLS, DASH, plus YouTube links via yt-dlp.
- **Modern UI:** light, dark and high-contrast themes with large accessible controls.
- **Fully standalone:** the complete VLC engine (DLLs + plugins) is bundled inside the executable.

## Install & run

### Installer (easiest)

1. Download `MSMediaPlayer_Setup_1.0.0.exe` from the [releases page](https://github.com/midomosad311-lang/MS-Media-Player/releases/latest).
2. Run it, choose a language, and accept the licence agreement.
3. Pick an install folder and click **Install**.
4. Launch **MS Media Player** from the desktop or Start menu.

### Portable

Download `MSMediaPlayer.exe` and run it directly — no installation or administrator rights required.

### From source

Requires Python 3.9+ and VLC 3.x installed:

```bash
git clone https://github.com/midomosad311-lang/MS-Media-Player.git
cd MS-Media-Player
python -m venv .venv
.venv\Scripts\activate
pip install -r requirements.txt
python run.py
```

Or simply run `launch.bat` after installing the requirements.

## Build the executable and installer

Requires Python 3.12 (64-bit), PyInstaller, VLC 3.x, and Inno Setup 6.3+ (installer only).

```powershell
# 1) Build dist\MSMediaPlayer.exe
powershell -ExecutionPolicy Bypass -File packaging\build_exe.ps1

# 2) Build the installer
ISCC.exe /DExePath="dist\MSMediaPlayer.exe" packaging\installer.iss

# 3) Full self-test of the built executable
dist\MSMediaPlayer.exe --selftest --selftest-log "%TEMP%\msmp_selftest.log"
```

See [`packaging/README_BUILD.md`](packaging/README_BUILD.md) for details.

## Keyboard shortcuts

| Action | Shortcut |
|---|---|
| Play / pause | `Space` |
| Stop | `S` |
| Next / previous | `Ctrl+Right` / `Ctrl+Left` |
| Seek forward / backward | `Right` / `Left` |
| Volume up / down | `Up` / `Down` |
| Mute | `M` |
| Fullscreen | `F` |
| Speed up / down | `]` / `[` |
| Normal speed | `\` |
| Repeat / shuffle | `R` / `H` |
| Open file | `Ctrl+O` |
| Open URL | `Ctrl+U` |
| Settings | `Ctrl+P` |
| Quit | `Ctrl+Q` |

## Accessibility

- Full screen-reader support: **NVDA, JAWS, Narrator**.
- Every control announces its name, shortcut and description.
- Logical Tab order; the seek slider is its own Tab stop and announces elapsed, total and remaining time in words.
- High-contrast themes and scalable fonts.
- No drag-and-drop dependency (avoids screen-reader conflicts).

## Project structure

```
src/
├── main.py                 # Entry point (also handles --selftest)
├── core/                   # Application controller, config, paths, self-test
├── settings/               # Settings manager
├── i18n/                   # Translation manager and About content
├── accessibility/          # Screen-reader support
├── media/                  # VLC engine, playlists, subtitles, YouTube
├── ui/                     # Themes, widgets, windows, dialogs
└── utils/
packaging/                  # PyInstaller + Inno Setup + installer tests
resources/                  # Icons and translation catalogues
tools/                      # Icon, translation and EULA generators
```

## Android App — M S Media Player 4.0

A native **Android** edition (API 24+ targeting Android 16) built with **Kotlin, Jetpack Compose, and Media3 (ExoPlayer)** is included in [`android/`](android/), featuring 7 languages (`563` keys), full Arabic RTL support, and comprehensive **Google TalkBack** accessibility.

- **Direct Signed APK Download (`4.47` MB):** [M S Media Player 4.0 Release.apk](https://github.com/midomosad311-lang/MS-Media-Player/releases/download/android-v4.0/M.S.Media.Player.4.0.Release.apk)
- **GitHub Release Page:** [M S Media Player 4.0 (Android)](https://github.com/midomosad311-lang/MS-Media-Player/releases/tag/android-v4.0)
- **Install & Usage Guide (Arabic):** [`android/INSTALL_AR.md`](android/INSTALL_AR.md)
- **Version 4.0 Changelog:** [`android/CHANGELOG.md`](android/CHANGELOG.md)

## Licence & support

This is **proprietary freeware** (All Rights Reserved). The source is published for viewing and review only; copying, modifying, redistributing or selling it requires prior written permission. See [`LICENSE`](LICENSE) and the end-user licence agreement in [`packaging/EULA.txt`](packaging/EULA.txt).

- **Developer:** Mohamed Mosad (محمد مسعد)
- **WhatsApp / Telegram:** [+20 10 40 24 30 45](https://wa.me/201040243045)
- **Feedback & bug reports:** [GitHub Issues](https://github.com/midomosad311-lang/MS-Media-Player/issues)
