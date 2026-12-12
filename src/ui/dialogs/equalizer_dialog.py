"""
Equalizer Dialog - Audio equalizer
"""

from PySide6.QtWidgets import (
    QDialog, QVBoxLayout, QHBoxLayout, QSlider, QLabel,
    QPushButton, QComboBox, QCheckBox, QDialogButtonBox,
    QGroupBox, QGridLayout
)
from PySide6.QtCore import Qt
from media.media_engine import MediaEngine
from settings.settings_manager import SettingsManager


class EqualizerDialog(QDialog):
    """Equalizer dialog"""

    def __init__(self, media_engine: MediaEngine, settings_manager: SettingsManager, parent=None):
        super().__init__(parent)
        self.media_engine = media_engine
        self.settings = settings_manager
        self.setWindowTitle(self.tr("Equalizer"))
        self.resize(500, 400)
        self.setModal(True)

        self.bands = []
        self._setup_ui()
        self._load_settings()

    def _setup_ui(self):
        """Setup UI"""
        layout = QVBoxLayout(self)

        # Enable checkbox
        self.enabled_check = QCheckBox(self.tr("Enable Equalizer"))
        self.enabled_check.toggled.connect(self._on_enabled_changed)
        layout.addWidget(self.enabled_check)

        # Preset (canonical VLC preset names paired with localized labels)
        preset_layout = QHBoxLayout()
        preset_layout.addWidget(QLabel(self.tr("Preset:")))
        self.preset_combo = QComboBox()
        self.preset_combo.setAccessibleName(self.tr("Equalizer Preset"))
        self._preset_entries = [
            ("Flat", self.tr("Flat")),
            ("Classical", self.tr("Classical")),
            ("Club", self.tr("Club")),
            ("Dance", self.tr("Dance")),
            ("Full bass", self.tr("Full Bass")),
            ("Full bass and treble", self.tr("Full Bass & Treble")),
            ("Full treble", self.tr("Full Treble")),
            ("Headphones", self.tr("Headphones")),
            ("Large Hall", self.tr("Large Hall")),
            ("Live", self.tr("Live")),
            ("Party", self.tr("Party")),
            ("Pop", self.tr("Pop")),
            ("Reggae", self.tr("Reggae")),
            ("Rock", self.tr("Rock")),
            ("Ska", self.tr("Ska")),
            ("Soft", self.tr("Soft")),
            ("Soft rock", self.tr("Soft Rock")),
            ("Techno", self.tr("Techno")),
            ("Custom", self.tr("Custom")),
        ]
        for canonical, label in self._preset_entries:
            self.preset_combo.addItem(label, canonical)
        self.preset_combo.currentIndexChanged.connect(self._on_preset_index_changed)
        preset_layout.addWidget(self.preset_combo)
        layout.addLayout(preset_layout)

        # Preamp
        preamp_layout = QHBoxLayout()
        preamp_layout.addWidget(QLabel(self.tr("Preamp:")))
        self.preamp_slider = QSlider(Qt.Horizontal)
        self.preamp_slider.setAccessibleName(self.tr("Preamp"))
        self.preamp_slider.setRange(-20, 20)
        self.preamp_slider.setValue(0)
        self.preamp_slider.setTickPosition(QSlider.TicksBelow)
        self.preamp_slider.setTickInterval(5)
        self.preamp_slider.valueChanged.connect(self._on_preamp_changed)
        preamp_layout.addWidget(self.preamp_slider)
        self.preamp_label = QLabel("0 dB")
        self.preamp_label.setMinimumWidth(50)
        preamp_layout.addWidget(self.preamp_label)
        layout.addLayout(preamp_layout)

        # Frequency bands
        bands_group = QGroupBox(self.tr("Frequency Bands"))
        bands_layout = QGridLayout(bands_group)

        frequencies = [
            (60, "Hz"), (170, "Hz"), (310, "Hz"), (600, "Hz"),
            (1, "kHz"), (3, "kHz"), (6, "kHz"), (12, "kHz"),
            (14, "kHz"), (16, "kHz")
        ]

        for i, (freq, unit) in enumerate(frequencies):
            band_layout = QVBoxLayout()

            # Frequency label
            freq_label = QLabel(f"{freq} {unit}")
            freq_label.setAlignment(Qt.AlignCenter)
            band_layout.addWidget(freq_label)

            # Slider
            slider = QSlider(Qt.Vertical)
            slider.setAccessibleName(f"{freq} {unit}")
            slider.setRange(-20, 20)
            slider.setValue(0)
            slider.setTickPosition(QSlider.TicksBothSides)
            slider.setTickInterval(5)
            slider.setFixedHeight(120)
            slider.valueChanged.connect(lambda v, idx=i: self._on_band_changed(idx, v))
            band_layout.addWidget(slider, alignment=Qt.AlignCenter)

            # Value label
            value_label = QLabel("0 dB")
            value_label.setAlignment(Qt.AlignCenter)
            value_label.setMinimumHeight(20)
            band_layout.addWidget(value_label)

            self.bands.append({
                "slider": slider,
                "value_label": value_label,
                "freq": freq,
                "unit": unit
            })

            bands_layout.addLayout(band_layout, 0, i)

        layout.addWidget(bands_group)

        # Buttons
        button_layout = QHBoxLayout()

        self.reset_btn = QPushButton(self.tr("Reset"))
        self.reset_btn.clicked.connect(self._reset_bands)
        button_layout.addWidget(self.reset_btn)

        self.flat_btn = QPushButton(self.tr("Flat"))
        self.flat_btn.clicked.connect(self._set_flat)
        button_layout.addWidget(self.flat_btn)

        button_layout.addStretch()

        button_box = QDialogButtonBox(
            QDialogButtonBox.Ok | QDialogButtonBox.Cancel | QDialogButtonBox.Apply
        )
        button_box.accepted.connect(self.accept)
        button_box.rejected.connect(self.reject)
        button_box.button(QDialogButtonBox.Apply).clicked.connect(self._apply_equalizer)
        button_layout.addWidget(button_box)

        layout.addLayout(button_layout)

    def _load_settings(self):
        """Load equalizer settings"""
        eq_settings = self.settings.get_equalizer_settings()
        enabled = bool(eq_settings.get("enabled", False))
        self.enabled_check.blockSignals(True)
        self.enabled_check.setChecked(enabled)
        self.enabled_check.blockSignals(False)
        self._on_enabled_changed(enabled)

        preset = str(eq_settings.get("preset", "Flat"))
        idx = -1
        for i in range(self.preset_combo.count()):
            data = str(self.preset_combo.itemData(i) or "")
            if data.lower() == preset.lower() or self.preset_combo.itemText(i).lower() == preset.lower():
                idx = i
                break
        if idx >= 0:
            self.preset_combo.blockSignals(True)
            self.preset_combo.setCurrentIndex(idx)
            self.preset_combo.blockSignals(False)

        preamp = int(eq_settings.get("preamp", 0))
        self.preamp_slider.blockSignals(True)
        self.preamp_slider.setValue(preamp)
        self.preamp_slider.blockSignals(False)
        self.preamp_label.setText(f"{preamp} dB")

        bands = eq_settings.get("bands", [0] * 10)
        for i, value in enumerate(bands):
            if i < len(self.bands):
                self.bands[i]["slider"].blockSignals(True)
                self.bands[i]["slider"].setValue(int(value))
                self.bands[i]["slider"].blockSignals(False)
                self.bands[i]["value_label"].setText(f"{int(value)} dB")

    def _on_enabled_changed(self, enabled: bool):
        """Handle enable/disable"""
        self.media_engine.enable_equalizer(enabled)
        for band in self.bands:
            band["slider"].setEnabled(enabled)
        self.preamp_slider.setEnabled(enabled)
        self.preset_combo.setEnabled(enabled)

    def _on_preset_index_changed(self, index: int):
        """Handle preset change using real libVLC presets."""
        canonical = self.preset_combo.itemData(index)
        if not canonical or canonical == "Custom":
            return
        if self.media_engine.set_equalizer_preset(canonical):
            preamp = int(round(self.media_engine.get_equalizer_preamp()))
            self.preamp_slider.blockSignals(True)
            self.preamp_slider.setValue(preamp)
            self.preamp_slider.blockSignals(False)
            self.preamp_label.setText(f"{preamp} dB")
            for i in range(min(10, len(self.bands))):
                value = int(round(self.media_engine.get_equalizer_band(i)))
                self.bands[i]["slider"].blockSignals(True)
                self.bands[i]["slider"].setValue(value)
                self.bands[i]["slider"].blockSignals(False)
                self.bands[i]["value_label"].setText(f"{value} dB")

    def _on_preamp_changed(self, value: int):
        """Handle preamp change"""
        self.preamp_label.setText(f"{value} dB")
        self.media_engine.set_equalizer_preamp(float(value))

    def _on_band_changed(self, index: int, value: int):
        """Handle band change"""
        self.bands[index]["value_label"].setText(f"{value} dB")
        self.media_engine.set_equalizer_band(index, float(value))

    def _reset_bands(self):
        """Reset all bands to 0"""
        for i, band in enumerate(self.bands):
            band["slider"].setValue(0)
            band["value_label"].setText("0 dB")
        self.preamp_slider.setValue(0)
        self.preamp_label.setText("0 dB")
        custom_idx = self.preset_combo.findData("Custom")
        if custom_idx >= 0:
            self.preset_combo.setCurrentIndex(custom_idx)

    def _set_flat(self):
        """Set flat response"""
        self._reset_bands()
        flat_idx = self.preset_combo.findData("Flat")
        if flat_idx >= 0:
            self.preset_combo.setCurrentIndex(flat_idx)
        self.media_engine.set_equalizer_preset("Flat")

    def _apply_equalizer(self):
        """Apply equalizer settings"""
        eq_settings = {
            "enabled": self.enabled_check.isChecked(),
            "preset": self.preset_combo.currentData() or self.preset_combo.currentText(),
            "preamp": self.preamp_slider.value(),
            "bands": [b["slider"].value() for b in self.bands]
        }
        self.settings.set_equalizer_settings(eq_settings)

    def accept(self):
        """Accept dialog"""
        self._apply_equalizer()
        super().accept()