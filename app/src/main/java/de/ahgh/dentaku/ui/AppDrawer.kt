package de.ahgh.dentaku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import kotlin.math.roundToInt
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.ahgh.dentaku.BuildConfig
import de.ahgh.dentaku.engine.NumberMode
import de.ahgh.dentaku.engine.Rounding
import de.ahgh.dentaku.settings.AppSettings
import de.ahgh.dentaku.settings.PaletteId
import de.ahgh.dentaku.settings.ThemeMode

/** Kantige Bauhaus-Form (wie bei meshchosei): 2 dp Ecken für alle Flächen im Menü. */
private val BauhausCorner = RoundedCornerShape(2.dp)

/** Schlankes Seitenmenü (Englisch): About oben; unten rahmenlos Hell/Dunkel + Ton, die Farbschemata als dreifarbige Striche und die Fußzeile „🄯2026 AHGH“. */
@Composable
fun AppDrawer(
    settings: AppSettings,
    dark: Boolean,
    onThemeMode: (ThemeMode) -> Unit,
    onSound: (Boolean) -> Unit,
    onPalette: (PaletteId) -> Unit,
    onDecimals: (Int?) -> Unit,
    onRounding: (Rounding) -> Unit,
    /** Klick auf den Menü-Kopf (Logo oben links) schließt das Menü wieder. */
    onClose: () -> Unit = {},
) {
    val p = LocalPalette.current
    ModalDrawerSheet(
        drawerShape = RectangleShape,
        drawerContainerColor = p.surface,
        drawerContentColor = p.ink,
        // Insets selbst behandeln, damit die dunklere Kopffläche bis unter die Statusleiste reicht
        windowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier.width(300.dp)
    ) {
        Column(Modifier.fillMaxHeight().navigationBarsPadding()) {
            // ---- Kopf: dezent dunklere Fläche bis zum oberen Trennstrich ----
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(p.drawerHeader)
                    .clickable(role = Role.Button, onClickLabel = "Close menu", onClick = onClose)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TitleSignet(dark, SignetSize.Drawer)
            }
            HorizontalDivider(color = p.outline, thickness = 1.dp)

            // ---- About (scrollbar, falls der Platz knapp wird) ----
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionLabel("ABOUT")
                Text("Version ${BuildConfig.VERSION_NAME}", color = p.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("Ad-free Bauhaus tape calculator with dot-matrix display.", color = p.ink, fontSize = 14.sp)
                Text("100% offline – no tracking, no ads, no permissions.", color = p.ink, fontSize = 14.sp)
                Spacer(Modifier.height(4.dp))
                SectionLabel("OPEN SOURCE")
                Text(
                    "Built with Kotlin, Jetpack Compose, AndroidX and Material Icons " +
                        "(© The Android Open Source Project / Google, Apache License 2.0).",
                    color = p.inkMuted, fontSize = 13.sp
                )
                Text("Dot-matrix font, sounds and logo are original to dentaku.", color = p.inkMuted, fontSize = 13.sp)
                Text("Licensed under the GNU General Public License v3.0 (GPL-3.0).", color = p.inkMuted, fontSize = 13.sp)
            }

            // ---- unten verankert (ohne Trennstrich darüber): Hell/Dunkel + Ton, darunter Farbschema ----
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
                // Tischrechner-Einstellungen: Nachkommastellen (F 0 2 3 4) und Rundung (5/4 ↑ ↓), rahmenlos
                ChoiceRow(
                    NumberMode.DECIMAL_CHOICES,
                    selected = settings.decimals,
                    label = { it?.toString() ?: "F" },
                    desc = { if (it == null) "Decimals: floating" else "Decimals: $it" },
                    onSelect = onDecimals,
                )
                ChoiceRow(
                    Rounding.entries,
                    selected = settings.rounding,
                    label = { it.label },
                    desc = {
                        when (it) {
                            Rounding.HALF_UP -> "Rounding: half up"
                            Rounding.UP -> "Rounding: up"
                            Rounding.DOWN -> "Rounding: down"
                        }
                    },
                    onSelect = onRounding,
                )
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ToggleBox(Icons.Filled.LightMode, "Light", active = !dark, tint = Color(BrailleLogoSpec.YELLOW)) { onThemeMode(ThemeMode.LIGHT) }
                    ToggleBox(Icons.Filled.DarkMode, "Dark", active = dark, tint = Color(BrailleLogoSpec.BLUE)) { onThemeMode(ThemeMode.DARK) }
                    ToggleBox(
                        if (settings.soundOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        if (settings.soundOn) "Sound on" else "Sound off",
                        active = settings.soundOn, tint = p.ink
                    ) { onSound(!settings.soundOn) }
                }
                // Farbschemata: je ein dreifarbiger waagerechter Strich, aktiv voll deckend, ungenutzt blass
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    PaletteId.entries.forEach { id ->
                        PaletteSwatch(id, selected = id == settings.palette, dark = dark, modifier = Modifier.weight(1f)) { onPalette(id) }
                    }
                }
                Text(
                    "\uD83C\uDD2F2026 AHGH",
                    color = p.inkMuted, fontSize = 11.sp, letterSpacing = 0.5.sp,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/**
 * Größen des Titel-Signets. [Drawer] ist das Original im Menü-Kopf, [TopBar] dieselbe Komposition
 * proportional verkleinert (Faktor [TOP_BAR_SCALE]) für die Haupt-Kopfzeile.
 */
data class SignetSize(
    val logo: Dp, val logoGap: Dp,
    val title: TextUnit, val subtitle: TextUnit,
    val signetGap: Dp, val signetLen: Dp, val signetBar: Dp, val signetSpace: Dp,
) {
    companion object {
        const val TOP_BAR_SCALE = 0.7f
        val Drawer = SignetSize(44.dp, 14.dp, 26.sp, 11.sp, 8.dp, 16.dp, 4.dp, 6.dp)   // Abstand Text → „+ −“ halbiert (16 → 8 dp)
        val TopBar = Drawer.scaled(TOP_BAR_SCALE)
    }

    fun scaled(f: Float) = SignetSize(
        logo * f, logoGap * f, (title.value * f).sp, (subtitle.value * f).sp,
        signetGap * f, signetLen * f, signetBar * f, signetSpace * f,
    )
}

/**
 * Komplettes Titel-Signet: 3×3-Punktlogo (ohne Hintergrund), `dentaku` mit dem roten `the calculator` in gleicher
 * Breite darunter und rechts daneben das geometrische `+` (Gelb/Blau) und `−` (Rot). Im Menü-Kopf und in der TopBar.
 */
@Composable
fun TitleSignet(dark: Boolean, size: SignetSize, modifier: Modifier = Modifier, showLogo: Boolean = true) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (showLogo) {
            BrailleLogo(Modifier.size(size.logo))
            Spacer(Modifier.width(size.logoGap))
        }
        SignetTitle(dark, size)
        Spacer(Modifier.width(size.signetGap))
        PlusMinusSignet(size)
    }
}

/**
 * Zweizeiliger Titel: `dentaku` (SemiBold) und darunter `the calculator` in Bauhaus-Rot.
 * Der Buchstabenabstand des Untertitels wird gemessen und so gesetzt, dass beide Zeilen exakt gleich breit sind
 * ([TitleFit]).
 */
@Composable
private fun SignetTitle(dark: Boolean, size: SignetSize) {
    val p = LocalPalette.current
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    // enge Zeilenhöhe, damit der Zweizeiler auch in die 48-dp-Kopfzeile passt
    val titleStyle = TextStyle(fontSize = size.title, lineHeight = size.title * 1.15f, fontWeight = FontWeight.SemiBold, color = p.ink)
    val subStyle = TextStyle(
        fontSize = size.subtitle, lineHeight = size.subtitle * 1.2f, fontWeight = FontWeight.Medium,
        color = Color(if (dark) TitleFit.SUBTITLE_RED_DARK else TitleFit.SUBTITLE_RED_LIGHT)
    )
    val spacingPx = remember(measurer, density, size) {
        val titleW = measurer.measure(TitleFit.TITLE, titleStyle).size.width.toFloat()
        val subW = measurer.measure(TitleFit.SUBTITLE, subStyle).size.width.toFloat()
        TitleFit.letterSpacingPx(titleW, subW, TitleFit.SUBTITLE.length)
    }
    Column {
        Text(TitleFit.TITLE, style = titleStyle, maxLines = 1)
        Text(
            TitleFit.SUBTITLE,
            style = subStyle.copy(letterSpacing = with(density) { spacingPx.toSp() }),
            maxLines = 1, softWrap = false,
            // Android verteilt letterSpacing je zur Hälfte vor und nach jedem Zeichen → linke Kante angleichen
            modifier = Modifier.offset { IntOffset(-(spacingPx / 2f).roundToInt(), 0) }
        )
    }
}

/** Geometrisches Signet: `+` (senkrecht Gelb, waagerecht Blau) und daneben `−` in Rot. Rein dekorativ. */
@Composable
private fun PlusMinusSignet(size: SignetSize) {
    val bar = size.signetBar
    val len = size.signetLen
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(len), contentAlignment = Alignment.Center) {
            Box(Modifier.width(bar).height(len).background(Color(BrailleLogoSpec.YELLOW)))
            Box(Modifier.width(len).height(bar).background(Color(BrailleLogoSpec.BLUE)))
        }
        Spacer(Modifier.width(size.signetSpace))
        Box(Modifier.width(len).height(bar).background(Color(BrailleLogoSpec.RED)))
    }
}

/** Reine Rechenregel für den Titel-Block (testbar). */
object TitleFit {
    const val TITLE = "dentaku"
    const val SUBTITLE = "the calculator"
    const val SUBTITLE_RED_LIGHT = 0xFFD62828
    const val SUBTITLE_RED_DARK = 0xFFEF5350

    /**
     * Buchstabenabstand (px), mit dem ein Text der natürlichen Breite [subWidth] aus [chars] Zeichen sichtbar
     * genau [titleWidth] breit wird: die Differenz verteilt sich auf die `chars − 1` Zwischenräume.
     */
    fun letterSpacingPx(titleWidth: Float, subWidth: Float, chars: Int): Float =
        if (chars < 2) 0f else (titleWidth - subWidth) / (chars - 1)
}

@Composable
private fun SectionLabel(text: String) {
    val p = LocalPalette.current
    Text(text, color = p.inkMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
}

/** Rahmenlose Auswahlzeile: aktiver Wert voll deckend und fett, die übrigen blass (wie die Paletten). */
@Composable
private fun <T> ChoiceRow(
    options: List<T>, selected: T, label: (T) -> String, desc: (T) -> String, onSelect: (T) -> Unit,
) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEach { o ->
            val active = o == selected
            Box(
                Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(BauhausCorner)
                    .clickable(role = Role.RadioButton) { onSelect(o) }
                    .semantics { contentDescription = desc(o); this.selected = active },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label(o), color = p.ink, fontSize = 16.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.alpha(if (active) 1f else UNUSED_PALETTE_ALPHA)
                )
            }
        }
    }
}

/** Rahmenloser Icon-Schalter: aktiv = volle Deckkraft, inaktiv = gedimmt (kein Rahmen, kein Unterstrich). */
@Composable
private fun androidx.compose.foundation.layout.RowScope.ToggleBox(
    icon: ImageVector, desc: String, active: Boolean, tint: Color, onClick: () -> Unit
) {
    Column(
        Modifier
            .weight(1f)
            .height(44.dp)
            .clip(BauhausCorner)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = desc; selected = active },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp).alpha(if (active) 1f else 0.4f))
    }
}

/**
 * Palette als waagerechter Balken (5 dp hoch, gleichmäßig über die Menübreite verteilt) aus drei gleich breiten, lückenlosen Segmenten in den drei
 * Akzentfarben der Palette (Löschen-, Rechenzeichen-, Akzenttaste). Aktiv voll deckend, ungenutzt blass.
 */
@Composable
private fun PaletteSwatch(id: PaletteId, selected: Boolean, dark: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val sample = paletteFor(id, dark)
    Box(
        modifier
            .clip(BauhausCorner)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = id.label; this.selected = selected }
            .padding(top = PALETTE_TOP_PAD, bottom = PALETTE_BOTTOM_PAD),   // Trefferfläche um den schmalen Balken (oben knapp: halber Abstand zu den Icons)
        contentAlignment = Alignment.Center
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(5.dp)
                .alpha(if (selected) 1f else UNUSED_PALETTE_ALPHA)
        ) {
            listOf(sample.clearKey, sample.opKey, sample.equalsKey).forEach { c ->
                Box(Modifier.weight(1f).fillMaxHeight().background(c))
            }
        }
    }
}

/** Oberer Innenabstand der Paletten-Balken: sichtbarer Abstand Icons → Balken = 11 dp (unter dem Icon) + 5 dp ≈ 16 dp (halbiert von 33 dp). */
private val PALETTE_TOP_PAD = 5.dp

/** Unterer Innenabstand = sichtbarer Abstand Balken → Fußzeile (halbiert von 24 dp auf 12 dp). */
private val PALETTE_BOTTOM_PAD = 12.dp

/** Deckkraft nicht genutzter Paletten (blass/ausgegraut). */
private const val UNUSED_PALETTE_ALPHA = 0.28f
