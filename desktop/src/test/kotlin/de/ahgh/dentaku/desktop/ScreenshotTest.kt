package de.ahgh.dentaku.desktop

import androidx.compose.material3.DrawerValue
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import de.ahgh.dentaku.CalculatorController
import de.ahgh.dentaku.engine.Key
import de.ahgh.dentaku.engine.Op
import de.ahgh.dentaku.settings.ThemeMode
import de.ahgh.dentaku.sound.PcmPlayer
import de.ahgh.dentaku.sound.SoundId
import de.ahgh.dentaku.ui.CalculatorUi
import de.ahgh.dentaku.ui.DentakuTheme
import de.ahgh.dentaku.ui.PrinterUi
import org.jetbrains.skia.EncodedImageFormat
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * Rendert die Desktop-Oberfläche offscreen (ohne Display) als PNG nach `desktop/build/screenshots/`
 * – zur Sichtkontrolle des 1:1-Designs. Prüft dabei, dass Rendern nicht abstürzt.
 */
class ScreenshotTest {
    private object Silent : PcmPlayer {
        override fun load(id: SoundId, pcm: ShortArray, sampleRate: Int) {}
        override fun play(id: SoundId) {}
        override fun release() {}
    }

    private fun controller(dark: Boolean): CalculatorController {
        val file = Files.createTempDirectory("dentaku-shot").resolve("s.properties").toFile()
        return CalculatorController(PropertiesStore(file), Silent).apply {
            setThemeMode(if (dark) ThemeMode.DARK else ThemeMode.LIGHT)
            setDecimals(2)
            fun type(n: String) = n.forEach { c -> press(if (c == ',') Key.Comma else Key.Digit(c - '0')) }
            type("200"); press(Key.Operator(Op.ADD)); type("19"); press(Key.Percent)
            press(Key.Operator(Op.SUB)); type("50"); press(Key.Equals)
            press(Key.Operator(Op.MUL)); type("1"); press(Key.Sign); press(Key.Equals)
            feedPaper()
            type("12,5"); press(Key.Operator(Op.DIV)); type("3"); press(Key.Equals)
            press(Key.MemPlus)
        }
    }

    // Rendern auf dem AWT-Thread, auf dem auch Composes Recomposer läuft (sonst Deadlock)
    private fun shot(name: String, dark: Boolean, drawerOpen: Boolean = false, android: Boolean = false) =
        javax.swing.SwingUtilities.invokeAndWait { shotOnEdt(name, dark, drawerOpen, android) }

    /** [android]: schmales Telefon (360 dp) mit Punktlogo und Drucker-Symbol wie in der Android-Kopfzeile. */
    private fun shotOnEdt(name: String, dark: Boolean, drawerOpen: Boolean, android: Boolean) {
        val c = controller(dark)
        val out = File("build/screenshots").apply { mkdirs() }.resolve("$name.png")
        val w = if (android) 360 else 420
        ImageComposeScene(width = w * 2, height = 860 * 2, density = Density(2f)) {
            val settings by c.settings.collectAsState()
            val drawer = rememberDrawerState(if (drawerOpen) DrawerValue.Open else DrawerValue.Closed)
            DentakuTheme(dark = dark, palette = settings.palette) {
                if (android) CalculatorUi(c, settings, dark, drawer, printer = PrinterUi({}, {}, status = "Printed"))
                else CalculatorUi(c, settings, dark, drawer, menuButton = true)
            }
        }.use { scene ->
            var t = 0L
            repeat(30) { scene.render(t); t += 50_000_000L }   // Animationen (Scrollen) ablaufen lassen
            val png = scene.render(t).encodeToData(EncodedImageFormat.PNG)!!.bytes
            out.writeBytes(png)
        }
        assertTrue(out.length() > 10_000)
    }

    @Test fun lightCalculator() = shot("light", dark = false)
    @Test fun darkCalculator() = shot("dark", dark = true)
    @Test fun drawerOpen() = shot("drawer", dark = false, drawerOpen = true)
    @Test fun androidHeaderWithPrinter() = shot("android-printer", dark = false, android = true)
}
