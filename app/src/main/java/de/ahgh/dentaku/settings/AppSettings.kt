package de.ahgh.dentaku.settings

import android.content.SharedPreferences
import de.ahgh.dentaku.engine.NumberMode
import de.ahgh.dentaku.engine.Rounding

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Farbschemata der Oberfläche (Namen erscheinen so im Menü). */
enum class PaletteId(val label: String) {
    BAUHAUS_CLASSIC("Bauhaus Classic"),
    WARM_PAPER("Warm Paper"),
    HIGH_CONTRAST("High Contrast"),
    MONOCHROME("Monochrome"),
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Tasten- und Papiervorschub-Ton, standardmäßig an. */
    val soundOn: Boolean = true,
    val palette: PaletteId = PaletteId.BAUHAUS_CLASSIC,
    /** Bon-Papier: `true` = Creme, `false` = dunkel, `null` = passend zum Hell-/Dunkelmodus. */
    val paperCream: Boolean? = null,
    /** Einmaliger Start-Hinweis zum Doppeltipp wurde erledigt (nach dem ersten Papier-Umschalten für immer `true`). */
    val hasSeenTapeHint: Boolean = false,
    /** Punktmatrix leuchtet in klassischem VFD-/Matrix-Grün statt der normalen Displayfarbe (Doppeltipp aufs Display). */
    val displayGreen: Boolean = false,
    /** Nachkommastellen: `null` = F (Fließkomma, Standard), sonst 0/2/3/4. */
    val decimals: Int? = null,
    /** Rundungsart (Standard 5/4 kaufmännisch). */
    val rounding: Rounding = Rounding.HALF_UP,
) {
    val numberMode: NumberMode get() = NumberMode(decimals, rounding)

    fun isDark(systemDark: Boolean): Boolean = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    fun isPaperCream(dark: Boolean): Boolean = paperCream ?: !dark

    /** Hinweis „Double-tap tape to switch paper color“ zeigen: nur solange nie umgeschaltet wurde und der Bon leer ist. */
    fun showTapeHint(tapeEmpty: Boolean): Boolean = !hasSeenTapeHint && tapeEmpty

    /** Doppeltipp aufs Display: zwischen Matrix-Grün und normaler Displayfarbe wechseln. */
    fun toggleDisplayGreen(): AppSettings = copy(displayGreen = !displayGreen)

    /** Doppeltipp auf den Bon: Papier umschalten und den Start-Hinweis dauerhaft abhaken. */
    fun togglePaper(dark: Boolean): AppSettings = copy(paperCream = !isPaperCream(dark), hasSeenTapeHint = true)
}

/** Minimale Schlüssel-Wert-Ablage (in der App SharedPreferences, in Tests eine Map). */
interface KeyValueStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String?)
}

class SharedPrefsStore(private val prefs: SharedPreferences) : KeyValueStore {
    override fun getString(key: String): String? = prefs.getString(key, null)
    override fun putString(key: String, value: String?) {
        prefs.edit().apply { if (value == null) remove(key) else putString(key, value) }.apply()
    }
}

/** Liest/schreibt [AppSettings] dauerhaft; unbekannte oder kaputte Werte fallen auf den Standard zurück. */
class SettingsRepository(private val store: KeyValueStore) {
    fun load(): AppSettings {
        val d = AppSettings()
        return AppSettings(
            themeMode = store.getString(K_THEME)?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: d.themeMode,
            soundOn = store.getString(K_SOUND)?.toBooleanStrictOrNull() ?: d.soundOn,
            palette = store.getString(K_PALETTE)?.let { runCatching { PaletteId.valueOf(it) }.getOrNull() } ?: d.palette,
            paperCream = store.getString(K_PAPER)?.toBooleanStrictOrNull(),
            hasSeenTapeHint = store.getString(K_TAPE_HINT)?.toBooleanStrictOrNull() ?: d.hasSeenTapeHint,
            displayGreen = store.getString(K_DISPLAY_GREEN)?.toBooleanStrictOrNull() ?: d.displayGreen,
            decimals = store.getString(K_DECIMALS)?.let { v ->
                if (v == DECIMALS_FLOAT) null else v.toIntOrNull()?.takeIf { it in NumberMode.DECIMAL_CHOICES }
            } ?: d.decimals,
            rounding = store.getString(K_ROUNDING)?.let { runCatching { Rounding.valueOf(it) }.getOrNull() } ?: d.rounding,
        )
    }

    fun save(s: AppSettings) {
        store.putString(K_THEME, s.themeMode.name)
        store.putString(K_SOUND, s.soundOn.toString())
        store.putString(K_PALETTE, s.palette.name)
        store.putString(K_PAPER, s.paperCream?.toString())
        store.putString(K_TAPE_HINT, s.hasSeenTapeHint.toString())
        store.putString(K_DISPLAY_GREEN, s.displayGreen.toString())
        store.putString(K_DECIMALS, s.decimals?.toString() ?: DECIMALS_FLOAT)
        store.putString(K_ROUNDING, s.rounding.name)
    }

    companion object {
        const val K_THEME = "theme_mode"
        const val K_SOUND = "sound_on"
        const val K_PALETTE = "palette"
        const val K_PAPER = "paper_cream_v2"
        const val K_TAPE_HINT = "has_seen_tape_hint"
        const val K_DISPLAY_GREEN = "display_green"
        const val K_DECIMALS = "decimals"
        const val K_ROUNDING = "rounding"
        const val DECIMALS_FLOAT = "F"
    }
}
