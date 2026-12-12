package de.ahgh.dentaku.desktop

import de.ahgh.dentaku.printer.MonoBitmap
import de.ahgh.dentaku.printer.PrintDensity
import de.ahgh.dentaku.printer.ReceiptRenderer

import de.ahgh.dentaku.engine.TapeLine
import org.junit.Test
import java.awt.image.BufferedImage
import java.io.File
import java.math.BigDecimal
import java.time.LocalDateTime
import javax.imageio.ImageIO

/** Schreibt Vorschau-PNGs der Bons nach `desktop/build/receipts/` (zum Ansehen ohne Drucker). */
class ReceiptPreviewTest {
    private val now = LocalDateTime.of(2026, 12, 12, 14, 5)

    private fun save(bmp: MonoBitmap, name: String) {
        val img = BufferedImage(bmp.width, bmp.height, BufferedImage.TYPE_BYTE_BINARY)
        for (y in 0 until bmp.height) for (x in 0 until bmp.width) img.setRGB(x, y, if (bmp[x, y]) 0xFF000000.toInt() else -1)
        val dir = File("build/receipts").apply { mkdirs() }
        ImageIO.write(img, "png", File(dir, "$name.png"))
    }

    @Test fun writePreviews() {
        save(ReceiptRenderer.renderTest(PrintDensity.NORMAL, now), "testdruck")
        save(
            ReceiptRenderer.render(
                listOf(
                    TapeLine("", BigDecimal("200")),
                    TapeLine("+", BigDecimal("19"), percent = true, extra = BigDecimal("38")),
                    TapeLine("=", BigDecimal("238"), isResult = true),
                    TapeLine.feed(),
                    TapeLine("", BigDecimal("1234567.89")),
                    TapeLine("−", BigDecimal("1300000")),
                    TapeLine("=", BigDecimal("-65432.11"), isResult = true),
                    TapeLine("√", BigDecimal("2"), extra = BigDecimal("1.4142135624")),
                    TapeLine("M+", BigDecimal("238")),
                    TapeLine("×", BigDecimal("123456789012345.1234567891")),
                    TapeLine("=", null, isResult = true, error = "Fehler"),
                ),
                now
            ),
            "rechenstreifen"
        )
    }
}
