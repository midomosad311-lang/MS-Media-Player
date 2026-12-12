"""
Automated verification suite for MS Media Player (Windows / PySide6 + libVLC).

Covers:
1. App metadata & version (1.0.2)
2. Audio playback engine & speed control (0.5x..2.0x + time-stretch pitch preservation)
3. Core managers (PlaylistManager, BookmarkManager)
4. NVDA / Qt Accessibility & keyboard navigation (QAccessible interfaces, names,
   focusPolicy, Arabic RTL layout direction, live retranslation, AboutDialog)
"""

import math
import os
import shutil
import struct
import sys
import tempfile
import unittest
import wave
from pathlib import Path

ROOT_DIR = Path(__file__).resolve().parent.parent
SRC_DIR = ROOT_DIR / "src"
if str(SRC_DIR) not in sys.path:
    sys.path.insert(0, str(SRC_DIR))

from core.paths import configure_bundled_vlc

configure_bundled_vlc()

from PySide6.QtCore import Qt
from PySide6.QtGui import QAccessible
from PySide6.QtTest import QTest
from PySide6.QtWidgets import QApplication, QPushButton

import core.config as _config_module
from accessibility.accessibility_manager import AccessibilityManager
from core.app_meta import APP_NAME, APP_VERSION
from core.application import MediaPlayerApplication
from core.config import ConfigManager
from i18n.translation_manager import TranslationManager
from media.bookmark_manager import BookmarkManager
from media.media_engine import PlaybackState
from media.playlist_manager import PlaylistManager, RepeatMode
from settings.settings_manager import SettingsManager
from ui.dialogs.about_dialog import AboutDialog


def _write_test_wav(path: Path, duration_sec: float = 4.0, freq_hz: float = 440.0) -> Path:
    rate = 44100
    n_samples = int(rate * duration_sec)
    buf = bytearray()
    for i in range(n_samples):
        val = int(12000 * math.sin(2.0 * math.pi * freq_hz * i / rate))
        buf.extend(struct.pack("<h", val))
    with wave.open(str(path), "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(rate)
        wf.writeframes(bytes(buf))
    return path


class TestWindowsMediaPlayer(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.qt_app = QApplication.instance() or QApplication([])
        cls.qt_app.setApplicationName(APP_NAME)
        cls.qt_app.setApplicationVersion(APP_VERSION)
        cls.tmp_dir = Path(tempfile.mkdtemp(prefix="msmp_unit_"))
        cls.wav_path = _write_test_wav(cls.tmp_dir / "tone_440hz.wav", duration_sec=4.0)

        cls._orig_user_config_dir = _config_module.user_config_dir
        _config_module.user_config_dir = (
            lambda appname=None, *a, **k: str(cls.tmp_dir / (appname or "MSMediaPlayer"))
        )

        cls.config = ConfigManager()
        cls.settings = SettingsManager(cls.config)
        cls.settings.set_language("en")
        cls.translation = TranslationManager(cls.settings)
        cls.accessibility = AccessibilityManager(cls.settings)
        cls.player = MediaPlayerApplication(
            app=cls.qt_app,
            config_manager=cls.config,
            settings_manager=cls.settings,
            translation_manager=cls.translation,
            accessibility_manager=cls.accessibility,
        )
        cls.player.register_shortcuts()
        cls.window = cls.player.create_window()
        cls.window.show()
        QTest.qWaitForWindowExposed(cls.window, 5000)
        QTest.qWait(250)

    @classmethod
    def tearDownClass(cls):
        try:
            cls.player.media_engine.stop()
        except Exception:
            pass
        try:
            cls.window.close()
            QTest.qWait(150)
        except Exception:
            pass
        try:
            cls.player.cleanup()
        except Exception:
            pass
        _config_module.user_config_dir = cls._orig_user_config_dir
        shutil.rmtree(cls.tmp_dir, ignore_errors=True)

    # ------------------------------------------------------------------
    # 1. Version & Engine Configuration
    # ------------------------------------------------------------------
    def test_app_metadata_version(self):
        self.assertEqual(APP_NAME, "MS Media Player")
        self.assertEqual(APP_VERSION, "1.0.2")

    def test_time_stretch_flags_enabled_in_media_engine(self):
        """Ensure VLC time-stretch (pitch-preserving speed) is configured globally and per-media."""
        engine = self.player.media_engine
        self.assertIsNotNone(engine.instance, "libVLC instance should be initialized")
        self.assertIsNotNone(engine.player, "libVLC player should be initialized")

        recorded = []

        class _DummyMedia:
            def add_option(self, opt: str):
                recorded.append(opt)

        prev_media = engine.media
        try:
            engine.media = _DummyMedia()
            engine._apply_media_options(None)
        finally:
            engine.media = prev_media
        self.assertIn(":audio-time-stretch", recorded)

    def test_playback_speed_matrix_and_clamping(self):
        """Verify 0.5x..2.0x speed matrix during live playback + UI combo sync + clamping."""
        engine = self.player.media_engine
        cp = self.window.control_panel

        self.assertTrue(engine.load_file(str(self.wav_path)))
        engine.play()
        QTest.qWait(700)
        self.assertEqual(engine.get_state(), PlaybackState.PLAYING)

        # Clamping checks
        engine.set_speed(0.05)
        self.assertAlmostEqual(engine.get_speed(), 0.25, places=2)
        engine.set_speed(9.9)
        self.assertAlmostEqual(engine.get_speed(), 4.0, places=2)

        # Speed matrix including 1.25x and 1.75x
        for rate in (0.5, 0.75, 1.0, 1.25, 1.5, 1.75, 2.0, 1.0):
            engine.set_speed(rate)
            QTest.qWait(180)
            self.assertAlmostEqual(engine.get_speed(), rate, places=2)
            combo_val = float(cp.speed_combo.currentText().replace("x", "").strip())
            self.assertAlmostEqual(combo_val, rate, places=2)

        engine.stop()
        QTest.qWait(150)
        self.assertEqual(engine.get_state(), PlaybackState.STOPPED)

    # ------------------------------------------------------------------
    # 2. Core Managers (Playlist & Bookmarks)
    # ------------------------------------------------------------------
    def test_playlist_navigation_and_repeat_modes(self):
        pm = PlaylistManager(self.settings)
        f1 = str(self.tmp_dir / "track1.mp3")
        f2 = str(self.tmp_dir / "track2.mp3")
        f3 = str(self.tmp_dir / "track3.mp3")
        pm.add_file(f1)
        pm.add_file(f2)
        pm.add_file(f3)
        self.assertEqual(pm.get_count(), 3)

        pm.set_current_index(0)
        self.assertEqual(pm.get_current_path(), f1)
        self.assertEqual(pm.next(), f2)
        self.assertEqual(pm.next(), f3)

        pm.set_repeat_mode(RepeatMode.ALL)
        self.assertEqual(pm.next(), f1)

        pm.set_repeat_mode(RepeatMode.OFF)
        self.assertEqual(pm.toggle_repeat(), RepeatMode.ONE)
        self.assertEqual(pm.toggle_repeat(), RepeatMode.ALL)
        self.assertEqual(pm.toggle_repeat(), RepeatMode.OFF)

        pm.set_current_index(1)
        self.assertEqual(pm.previous(), f1)

    def test_bookmark_crud(self):
        bm = BookmarkManager(self.settings)
        target = str(self.wav_path)
        bm.clear_bookmarks(target)
        added = bm.add_bookmark(target, 1.5, "Intro")
        self.assertEqual(added.name, "Intro")
        self.assertEqual(len(bm.get_bookmarks(target)), 1)

        bm.update_bookmark(target, 0, "Chorus")
        self.assertEqual(bm.get_bookmarks(target)[0].name, "Chorus")

        bm.remove_bookmark(target, 0)
        self.assertEqual(len(bm.get_bookmarks(target)), 0)

    # ------------------------------------------------------------------
    # 3. NVDA / Qt Accessibility, Keyboard Navigation & Arabic RTL
    # ------------------------------------------------------------------
    def test_nvda_accessible_interfaces_and_arabic_rtl(self):
        cp = self.window.control_panel

        # Switch to Arabic and verify RTL + localized accessible names via QAccessible
        self.translation.apply_language("ar")
        QTest.qWait(250)

        self.assertEqual(self.qt_app.layoutDirection(), Qt.RightToLeft)

        interactive_widgets = [
            cp.progress_slider, cp.prev_btn, cp.rewind_btn, cp.play_btn,
            cp.forward_btn, cp.next_btn, cp.stop_btn, cp.mute_btn,
            cp.volume_slider, cp.speed_combo, cp.seek_combo, cp.repeat_btn,
            cp.shuffle_btn, cp.fullscreen_btn, cp.playlist_btn, cp.subtitle_btn,
        ]
        for w in interactive_widgets:
            self.assertNotEqual(
                w.focusPolicy(),
                Qt.NoFocus,
                f"Interactive control {w.objectName() or type(w).__name__} must be keyboard-focusable",
            )
            iface = QAccessible.queryAccessibleInterface(w)
            self.assertIsNotNone(iface, f"QAccessible interface missing for {type(w).__name__}")
            name = (iface.text(QAccessible.Name) or w.accessibleName() or "").strip()
            self.assertTrue(bool(name), f"Empty NVDA accessible name for {type(w).__name__}")

        # Ensure transport buttons are localized to Arabic (no hardcoded English leftovers)
        english_only = {"Previous", "Rewind", "Play", "Pause", "Forward", "Next", "Stop", "Mute"}
        for btn in (cp.prev_btn, cp.rewind_btn, cp.play_btn, cp.forward_btn, cp.next_btn, cp.stop_btn, cp.mute_btn):
            self.assertNotIn(
                btn.accessibleName(),
                english_only,
                f"Button accessibleName stayed English in Arabic mode: {btn.accessibleName()!r}",
            )

        # Ensure visual-only time labels stay out of Tab order
        self.assertEqual(cp.position_label.focusPolicy(), Qt.NoFocus)
        self.assertEqual(cp.duration_label.focusPolicy(), Qt.NoFocus)

        # Verify menu bar menus have non-empty Arabic text
        menus = [act.menu() for act in self.window.menuBar().actions() if act.menu()]
        self.assertGreaterEqual(len(menus), 9)
        self.assertNotEqual(menus[0].title(), "&File")

        # Verify About dialog buttons have accessible names and keyboard focus
        dlg = AboutDialog(self.window, self.accessibility)
        buttons = dlg.findChildren(QPushButton)
        self.assertGreaterEqual(len(buttons), 2)
        for btn in buttons:
            self.assertNotEqual(btn.focusPolicy(), Qt.NoFocus)
            self.assertTrue(bool(btn.accessibleName() or btn.text()))
        dlg.close()

        # Restore English LTR
        self.translation.apply_language("en")
        QTest.qWait(200)
        self.assertEqual(self.qt_app.layoutDirection(), Qt.LeftToRight)

    def test_accessibility_manager_announcements(self):
        received = []
        self.accessibility.announce_requested.connect(received.append)
        try:
            self.accessibility.announce("Speed 1.5x")
            QTest.qWait(200)
            self.assertIn("Speed 1.5x", received)
        finally:
            self.accessibility.announce_requested.disconnect(received.append)

    def test_visual_focus_indicators_across_themes(self):
        """Ensure Light, Dark, and High Contrast QSS themes expose clear focus rings."""
        from ui.themes.theme_manager import ThemeManager

        tm = ThemeManager(self.settings)
        required_selectors = (
            "QPushButton:focus",
            "QPushButton:checked",
            "QComboBox:focus",
            "QSlider:focus",
            "QCheckBox:focus",
            "QTabBar::tab:focus",
            "QLineEdit:focus",
            "QListWidget:focus",
        )
        for theme_name, hc in (("light", False), ("dark", False), ("dark", True), ("light", True)):
            tm.apply_theme(theme_name, high_contrast=hc, app=self.qt_app)
            qss = self.qt_app.styleSheet()
            for selector in required_selectors:
                self.assertIn(selector, qss, f"Missing focus selector {selector} in {theme_name} hc={hc}")

    # ------------------------------------------------------------------
    # 4. Regression tests for comprehensive QA bug fixes
    # ------------------------------------------------------------------
    def test_high_contrast_and_reset_defaults(self):
        """High contrast toggle must update QApplication QSS; reset_to_defaults must restore factory defaults."""
        self.settings.set_theme("light")
        self.settings.set_volume(42)
        self.settings.set_high_contrast(True)
        QTest.qWait(100)
        qss_hc = self.qt_app.styleSheet()
        self.assertIn("#FF0000", qss_hc, "High Contrast Light focus ring should apply immediately")
        self.assertNotIn("background-color: #2d2d2d", self.window.control_panel.styleSheet())

        self.settings.reset_to_defaults()
        QTest.qWait(100)
        self.assertEqual(self.settings.get_theme(), "dark")
        self.assertFalse(self.settings.get_high_contrast())
        self.assertEqual(self.settings.get_volume(), 100)
        self.assertEqual(self.settings.get_language(), "ar")
        # Restore English for subsequent tests
        self.translation.apply_language("en")
        QTest.qWait(100)

    def test_subtitles_parse_sync_and_all_four_exports(self):
        """Parse SRT/VTT/ASS, confirm SubtitleOptionsDialog without crash, and export TXT/SRT/DOCX/PDF."""
        from media.subtitle_manager import SubtitleManager, SyncMode

        sm = self.window.subtitle_manager
        srt_file = self.tmp_dir / "sample.srt"
        srt_file.write_text(
            "1\n00:00:00,500 --> 00:00:02,500\nHello world\n\n"
            "2\n00:00:03,000 --> 00:00:05,000\nمرحباً بالعالم\n",
            encoding="utf-8",
        )
        self.assertTrue(sm.load_subtitle(str(srt_file)))
        self.assertEqual(sm.get_entries_count(), 2)
        self.assertEqual(sm.get_current_text(1.0), "Hello world")
        self.assertEqual(sm.get_current_text(4.0), "مرحباً بالعالم")

        # Confirm MainWindow._on_subtitle_options_confirmed accepts string sync_mode
        self.window._on_subtitle_options_confirmed({
            "enabled": True,
            "offset": 0.5,
            "sync_mode": SyncMode.PARAGRAPH_BY_PARAGRAPH.value,
            "subtitle_path": str(srt_file),
        })
        self.assertEqual(sm.sync_mode, SyncMode.PARAGRAPH_BY_PARAGRAPH)
        self.assertIsNotNone(self.window.subtitle_settings_panel)

        # Verify all 4 export formats succeed even without optional python-docx/fpdf packages
        for ext, fn in (
            ("txt", sm.export_to_txt),
            ("srt", sm.export_to_srt),
            ("docx", sm.export_to_docx),
            ("pdf", sm.export_to_pdf),
        ):
            out = self.tmp_dir / f"exported.{ext}"
            self.assertTrue(fn(str(out)), f"Export to {ext} failed")
            self.assertTrue(out.exists() and out.stat().st_size > 20, f"Empty {ext} export")

    def test_equalizer_ab_loop_bookmarks_and_recent_menu(self):
        """Verify libVLC equalizer presets/preamp, A-B loop, Bookmark _format_time, and Open Recent."""
        engine = self.player.media_engine
        self.assertTrue(engine.load_file(str(self.wav_path)))
        engine.play()
        QTest.qWait(600)

        # Equalizer presets & preamp
        presets = engine.get_equalizer_presets()
        self.assertGreaterEqual(len(presets), 10)
        engine.enable_equalizer(True)
        self.assertTrue(engine.set_equalizer_preset("Rock"))
        engine.set_equalizer_preamp(3.0)
        self.assertAlmostEqual(engine.get_equalizer_preamp(), 3.0, places=1)
        engine.enable_equalizer(False)

        # A-B loop cycle
        stage_a, a, _ = engine.toggle_ab_loop()
        self.assertEqual(stage_a, "set_a")
        self.assertIsNotNone(a)
        stage_b, a2, b2 = engine.toggle_ab_loop()
        self.assertEqual(stage_b, "set_b")
        self.assertGreater(b2, a2)
        stage_c, a3, b3 = engine.toggle_ab_loop()
        self.assertEqual(stage_c, "cleared")
        self.assertIsNone(a3)

        # MainWindow._format_time + _on_bookmark_selected (formerly AttributeError)
        self.assertEqual(self.window._format_time(65), "1:05")
        self.assertEqual(self.window._format_time(3661), "1:01:01")
        self.window._on_bookmark_selected(1.5)

        # Open Recent menu populated with loaded wav
        self.window._populate_recent_menu()
        recent_labels = [a.text() for a in self.window._recent_menu.actions()]
        self.assertIn("tone_440hz.wav", recent_labels)

        engine.stop()
        QTest.qWait(150)


if __name__ == "__main__":
    unittest.main(verbosity=2)
