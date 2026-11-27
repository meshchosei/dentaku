package de.ahgh.dentaku

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import de.ahgh.dentaku.engine.CalcEngine
import de.ahgh.dentaku.engine.CalcState
import de.ahgh.dentaku.engine.Key
import de.ahgh.dentaku.engine.Rounding
import de.ahgh.dentaku.engine.TapeText
import de.ahgh.dentaku.settings.AppSettings
import de.ahgh.dentaku.settings.PaletteId
import de.ahgh.dentaku.settings.SettingsRepository
import de.ahgh.dentaku.settings.SharedPrefsStore
import de.ahgh.dentaku.settings.ThemeMode
import de.ahgh.dentaku.sound.AudioTrackPlayer
import de.ahgh.dentaku.sound.CalculatorSoundEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Hält Rechnerzustand und Einstellungen über Drehungen hinweg; die Rechenlogik liegt in [CalcEngine]. */
class CalcViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = SettingsRepository(SharedPrefsStore(app.getSharedPreferences("dentaku", Context.MODE_PRIVATE)))
    private val _settings = MutableStateFlow(repo.load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val sound = CalculatorSoundEngine(AudioTrackPlayer(app), enabled = _settings.value.soundOn)

    private val _state = MutableStateFlow(CalcState(mode = _settings.value.numberMode))
    val state: StateFlow<CalcState> = _state.asStateFlow()

    fun press(key: Key) {
        val before = _state.value
        val after = CalcEngine.press(before, key)
        _state.value = after
        sound.keyClick()
        if (CalcEngine.linesPrinted(before, after) > 0) sound.paperFeed()
    }

    fun clearTape() {
        _state.update { CalcEngine.clearTape(it) }
        sound.playPaperTear()   // nur hier: Scheren-Icon
    }

    /** Papiervorschub (Feed-Icon oder Wisch nach oben): Leerzeile + Vorschub-Ton. */
    fun feedPaper() {
        _state.update { CalcEngine.feed(it) }
        sound.paperFeed()
    }

    fun tapeText(): String = TapeText.render(_state.value.tape)

    // ---------------- Einstellungen (dauerhaft) ----------------
    private fun change(f: (AppSettings) -> AppSettings) {
        val s = f(_settings.value)
        _settings.value = s
        sound.enabled = s.soundOn
        if (_state.value.mode != s.numberMode) _state.update { CalcEngine.setMode(it, s.numberMode) }
        repo.save(s)
    }

    fun setThemeMode(mode: ThemeMode) = change { it.copy(themeMode = mode) }
    fun setSoundOn(on: Boolean) = change { it.copy(soundOn = on) }
    fun setPalette(p: PaletteId) = change { it.copy(palette = p) }
    fun setDecimals(d: Int?) = change { it.copy(decimals = d) }
    fun setRounding(r: Rounding) = change { it.copy(rounding = r) }
    /** Doppeltipp aufs Punktmatrix-Display: Matrix-Grün an/aus. */
    fun toggleDisplayGreen() = change { it.toggleDisplayGreen() }

    /** Doppeltipp auf den Bon: Papier umschalten, Start-Hinweis dauerhaft ausblenden. */
    fun togglePaper(dark: Boolean) = change { it.togglePaper(dark) }

    override fun onCleared() {
        sound.release()
    }
}
