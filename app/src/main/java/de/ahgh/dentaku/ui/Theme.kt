package de.ahgh.dentaku.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import de.ahgh.dentaku.settings.PaletteId

/** Farben der Oberfläche (Tasten, Anzeige, Hintergrund). */
@Immutable
data class Palette(
    val background: Color,
    val surface: Color,
    /** Kopfbereich des Seitenmenüs: dezent dunkler als [surface], nie rein schwarz. */
    val drawerHeader: Color,
    val ink: Color,
    val inkMuted: Color,
    val outline: Color,
    val display: Color,
    val displayInk: Color,
    val digitKey: Color,
    val digitInk: Color,
    val funcKey: Color,
    val funcInk: Color,
    val opKey: Color,
    val opInk: Color,
    val equalsKey: Color,
    val equalsInk: Color,
    val clearKey: Color,
    val clearInk: Color,
    val accent: Color,
)

private fun c(v: Long) = Color(v)

val LightPalette = Palette(
    background = c(0xFFECE9E2), surface = c(0xFFF7F4ED), drawerHeader = c(0xFFE3DFD5), ink = c(0xFF111111), inkMuted = c(0xFF5C5952), outline = c(0xFF111111),
    display = c(0xFF111111), displayInk = c(0xFFF4F1EA),
    digitKey = c(0xFFFFFFFF), digitInk = c(0xFF111111), funcKey = c(0xFFD8D4CA), funcInk = c(0xFF111111),
    opKey = c(0xFF1D4E9E), opInk = c(0xFFFFFFFF), equalsKey = c(0xFFD1281F), equalsInk = c(0xFFFFFFFF),
    clearKey = c(0xFFF0B91C), clearInk = c(0xFF111111), accent = c(0xFFD1281F),
)

val DarkPalette = Palette(
    background = c(0xFF121212), surface = c(0xFF1B1B1A), drawerHeader = c(0xFF161616), ink = c(0xFFF1EEE7), inkMuted = c(0xFFA9A59C), outline = c(0xFF5A5853),
    display = c(0xFF000000), displayInk = c(0xFFF1EEE7),
    digitKey = c(0xFF2A2927), digitInk = c(0xFFF1EEE7), funcKey = c(0xFF3B3934), funcInk = c(0xFFF1EEE7),
    opKey = c(0xFF2F62C4), opInk = c(0xFFFFFFFF), equalsKey = c(0xFFD9372C), equalsInk = c(0xFFFFFFFF),
    clearKey = c(0xFFE8B520), clearInk = c(0xFF111111), accent = c(0xFFFF6A5E),
)

private val WarmLight = Palette(
    background = c(0xFFEFE6D3), surface = c(0xFFF8F1E2), drawerHeader = c(0xFFE8DCC6), ink = c(0xFF2B2118), inkMuted = c(0xFF6E5E4C), outline = c(0xFF2B2118),
    display = c(0xFF2B2118), displayInk = c(0xFFF6E7C8),
    digitKey = c(0xFFFBF5E8), digitInk = c(0xFF2B2118), funcKey = c(0xFFDCCDB2), funcInk = c(0xFF2B2118),
    opKey = c(0xFF7A5230), opInk = c(0xFFFFFFFF), equalsKey = c(0xFFB5482B), equalsInk = c(0xFFFFFFFF),
    clearKey = c(0xFFE0A530), clearInk = c(0xFF2B2118), accent = c(0xFFE07A5F),
)

private val WarmDark = Palette(
    background = c(0xFF1A1612), surface = c(0xFF221D18), drawerHeader = c(0xFF1A1612), ink = c(0xFFF1E6D2), inkMuted = c(0xFFB3A48C), outline = c(0xFF5E5242),
    display = c(0xFF000000), displayInk = c(0xFFFFC46B),
    digitKey = c(0xFF2C251E), digitInk = c(0xFFF1E6D2), funcKey = c(0xFF3D342A), funcInk = c(0xFFF1E6D2),
    opKey = c(0xFF9A6A3E), opInk = c(0xFFFFFFFF), equalsKey = c(0xFFC9573A), equalsInk = c(0xFFFFFFFF),
    clearKey = c(0xFFE0A530), clearInk = c(0xFF1A1612), accent = c(0xFFFF8A65),
)

private val ContrastLight = Palette(
    background = c(0xFFFFFFFF), surface = c(0xFFFFFFFF), drawerHeader = c(0xFFE6E6E6), ink = c(0xFF000000), inkMuted = c(0xFF333333), outline = c(0xFF000000),
    display = c(0xFF000000), displayInk = c(0xFFFFFFFF),
    digitKey = c(0xFF000000), digitInk = c(0xFFFFFFFF), funcKey = c(0xFF3A3A3A), funcInk = c(0xFFFFFFFF),
    opKey = c(0xFF0038A8), opInk = c(0xFFFFFFFF), equalsKey = c(0xFFC00000), equalsInk = c(0xFFFFFFFF),
    clearKey = c(0xFFFFD400), clearInk = c(0xFF000000), accent = c(0xFFFF5252),
)

private val ContrastDark = Palette(
    background = c(0xFF000000), surface = c(0xFF161616), drawerHeader = c(0xFF0C0C0C), ink = c(0xFFFFFFFF), inkMuted = c(0xFFDDDDDD), outline = c(0xFFFFFFFF),
    display = c(0xFF000000), displayInk = c(0xFFFFFFFF),
    digitKey = c(0xFFFFFFFF), digitInk = c(0xFF000000), funcKey = c(0xFFD0D0D0), funcInk = c(0xFF000000),
    opKey = c(0xFF4D8DFF), opInk = c(0xFF000000), equalsKey = c(0xFFFF4040), equalsInk = c(0xFF000000),
    clearKey = c(0xFFFFD400), clearInk = c(0xFF000000), accent = c(0xFFFF4040),
)

private val MonoLight = Palette(
    background = c(0xFFE8E8E8), surface = c(0xFFF4F4F4), drawerHeader = c(0xFFE2E2E2), ink = c(0xFF111111), inkMuted = c(0xFF555555), outline = c(0xFF111111),
    display = c(0xFF111111), displayInk = c(0xFFEEEEEE),
    digitKey = c(0xFFFFFFFF), digitInk = c(0xFF111111), funcKey = c(0xFFCFCFCF), funcInk = c(0xFF111111),
    opKey = c(0xFF555555), opInk = c(0xFFFFFFFF), equalsKey = c(0xFF111111), equalsInk = c(0xFFFFFFFF),
    clearKey = c(0xFF9E9E9E), clearInk = c(0xFF111111), accent = c(0xFFFFFFFF),
)

private val MonoDark = Palette(
    background = c(0xFF121212), surface = c(0xFF1A1A1A), drawerHeader = c(0xFF141414), ink = c(0xFFEEEEEE), inkMuted = c(0xFF9E9E9E), outline = c(0xFF5E5E5E),
    display = c(0xFF000000), displayInk = c(0xFFE0E0E0),
    digitKey = c(0xFF2B2B2B), digitInk = c(0xFFEEEEEE), funcKey = c(0xFF3D3D3D), funcInk = c(0xFFEEEEEE),
    opKey = c(0xFF8A8A8A), opInk = c(0xFF000000), equalsKey = c(0xFFEEEEEE), equalsInk = c(0xFF111111),
    clearKey = c(0xFF5E5E5E), clearInk = c(0xFFEEEEEE), accent = c(0xFFFFFFFF),
)

fun paletteFor(id: PaletteId, dark: Boolean): Palette = when (id) {
    PaletteId.BAUHAUS_CLASSIC -> if (dark) DarkPalette else LightPalette
    PaletteId.WARM_PAPER -> if (dark) WarmDark else WarmLight
    PaletteId.HIGH_CONTRAST -> if (dark) ContrastDark else ContrastLight
    PaletteId.MONOCHROME -> if (dark) MonoDark else MonoLight
}

val LocalPalette = staticCompositionLocalOf { LightPalette }

/** Papierfarbe des Bons, per Doppeltipp umschaltbar. */
@Immutable
data class TapePaper(val paper: Color, val ink: Color, val muted: Color, val negative: Color)

/** Warmes Cremeweiß (nicht grellweiß) mit dunkler Schrift. */
val CreamPaper = TapePaper(paper = Color(0xFFF6F1E3), ink = Color(0xFF1E1D1A), muted = Color(0xFF6B665C), negative = Color(0xFFC62828))
val DarkPaper = TapePaper(paper = Color(0xFF1E1D1B), ink = Color(0xFFF1EEE7), muted = Color(0xFFA9A59C), negative = Color(0xFFEF5350))

@Composable
fun DentakuTheme(dark: Boolean, palette: PaletteId, content: @Composable () -> Unit) {
    val p = paletteFor(palette, dark)
    val scheme = if (dark) darkColorScheme(background = p.background, surface = p.surface, onSurface = p.ink)
    else lightColorScheme(background = p.background, surface = p.surface, onSurface = p.ink)
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
