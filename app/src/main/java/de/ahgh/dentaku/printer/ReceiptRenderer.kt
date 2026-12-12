package de.ahgh.dentaku.printer

import de.ahgh.dentaku.engine.TapeLine
import de.ahgh.dentaku.ui.TapeStyle
import java.math.BigDecimal
import java.time.LocalDateTime

/**
 * Bauhaus-Bon für den 384-px-Thermodrucker als 1-Bit-Raster, aus drei Bausteinen:
 * 1. Kopf ([ReceiptBranding.header], Standard [BauhausHeader]),
 * 2. Rechenstreifen in 5×7-Punktmatrix (Zahlen rechtsbündig, Ergebnisse fett unter einem Strich) – [body],
 * 3. Fuß ([ReceiptBranding.footer], Standard [BauhausFooter] mit 24 Vorschubzeilen).
 * Kein Bezug zu einem bestimmten Drucker: Treiber bekommen nur das fertige [MonoBitmap].
 */
object ReceiptRenderer {
    const val WIDTH = 384
    const val TITLE = "DENTAKU · RECHENSTREIFEN"
    const val TEST_TITLE = "DENTAKU · TESTDRUCK"

    /** Bevorzugte Schriftgrößen der Bonzeilen; zu lange Zahlen weichen auf die nächstkleinere aus. */
    private val LINE_SCALES = intArrayOf(4, 3, 2)
    private const val LINE_SCALE = 4
    private const val SYMBOL_COL = 52
    private const val PERCENT_COL = 26
    private const val LEADING = 10

    fun render(
        tape: List<TapeLine>,
        now: LocalDateTime,
        branding: ReceiptBranding = ReceiptBranding.DEFAULT,
        title: String = TITLE,
    ): MonoBitmap = compose(ReceiptInfo(title, now), branding) { bmp, top -> body(bmp, tape, top) }

    /** Testdruck-Bon: Beispielrechnung, Schwärzungsstufe und ein Lineal über die volle Breite. */
    fun renderTest(
        density: PrintDensity,
        now: LocalDateTime,
        branding: ReceiptBranding = ReceiptBranding.DEFAULT,
    ): MonoBitmap = compose(ReceiptInfo(TEST_TITLE, now), branding) { bmp, top ->
        var y = body(bmp, sampleTape(), top) + 14
        y = bmp.centeredText("SCHWAERZUNG: ${density.label.uppercase()}", y, 2, bold = true) + 12
        ruler(bmp, y) + 4
    }

    private inline fun compose(info: ReceiptInfo, branding: ReceiptBranding, middle: (MonoBitmap, Int) -> Int): MonoBitmap {
        val bmp = MonoBitmap(info.width)
        val bodyTop = branding.header.draw(bmp, 0, info)
        bmp.ensureHeight(bodyTop)
        val bodyBottom = middle(bmp, bodyTop)
        bmp.ensureHeight(bodyBottom)
        branding.footer.draw(bmp, bodyBottom, info)
        return bmp
    }

    fun sampleTape(): List<TapeLine> = listOf(
        TapeLine("", BigDecimal("1234.56")),
        TapeLine("+", BigDecimal("19"), percent = true, extra = BigDecimal("234.57")),
        TapeLine("=", BigDecimal("1469.13"), isResult = true),
        TapeLine("−", BigDecimal("99.99")),
        TapeLine("×", BigDecimal("2")),
        TapeLine("÷", BigDecimal("4")),
        TapeLine("=", BigDecimal("684.57"), isResult = true),
    )

    // ---------------- Rechenstreifen ----------------

    /** Zeichnet alle Zeilen des Rechenstreifens ab [top]; liefert die Unterkante. */
    fun body(bmp: MonoBitmap, tape: List<TapeLine>, top: Int): Int {
        var y = top
        tape.forEach { y = line(bmp, it, y) }
        return y
    }

    private fun line(bmp: MonoBitmap, l: TapeLine, top: Int): Int {
        var y = top
        val lineH = ReceiptFont.heightPx(LINE_SCALE) + LEADING
        if (l.isFeed) {
            bmp.ensureHeight(y + lineH)
            return y + lineH
        }
        if (l.isResult) {
            bmp.fillRect(MARGIN, y + 2, WIDTH - 2 * MARGIN, 3)
            y += 10
        }
        val bold = l.isResult
        val num = l.error ?: l.value?.let { TapeStyle.formatNumber(it, l.valueMode) } ?: ""
        val numRight = WIDTH - MARGIN - PERCENT_COL
        val numArea = numRight - MARGIN - SYMBOL_COL
        val glyphH = ReceiptFont.heightPx(LINE_SCALE)

        ReceiptFont.draw(bmp, l.symbol, MARGIN, y, LINE_SCALE, bold)
        if (l.percent) ReceiptFont.draw(bmp, "%", WIDTH - MARGIN - ReceiptFont.widthPx("%", 3), y + glyphH - ReceiptFont.heightPx(3), 3, bold)

        val scale = LINE_SCALES.firstOrNull { ReceiptFont.widthPx(num, it) <= numArea }
        if (scale != null) {
            // grundlinienbündig zur Symbolspalte
            ReceiptFont.draw(bmp, num, numRight - ReceiptFont.widthPx(num, scale), y + glyphH - ReceiptFont.heightPx(scale), scale, bold)
            y += lineH
        } else {
            // Überlange Zahl: eigene Zeile unter dem Rechenzeichen, volle Breite
            y += lineH
            val s = 2
            ReceiptFont.draw(bmp, num, (WIDTH - MARGIN - ReceiptFont.widthPx(num, s)).coerceAtLeast(MARGIN), y, s, bold)
            y += ReceiptFont.heightPx(s) + LEADING
        }
        l.extra?.let { ex ->
            val text = "[" + TapeStyle.formatNumber(ex, l.extraMode) + "]"
            val s = if (ReceiptFont.widthPx(text, 3) <= numRight - MARGIN) 3 else 2
            ReceiptFont.draw(bmp, text, (numRight - ReceiptFont.widthPx(text, s)).coerceAtLeast(MARGIN), y - 4, s)
            y += ReceiptFont.heightPx(s) + LEADING - 4
        }
        bmp.ensureHeight(y)
        return y
    }

    private fun ruler(bmp: MonoBitmap, top: Int): Int {
        bmp.fillRect(0, top + 14, WIDTH, 2)
        for (x in 0 until WIDTH step 8) {
            val h = when {
                x % 48 == 0 -> 14
                x % 24 == 0 -> 9
                else -> 5
            }
            bmp.fillRect(x, top + 14 - h, 1, h)
        }
        bmp.fillRect(WIDTH - 1, top, 1, 14)
        bmp.ensureHeight(top + 16)
        return top + 16
    }
}
