package de.ahgh.dentaku.printer

import de.ahgh.dentaku.ui.BrailleLogoSpec
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Was Kopf und Fuß über den aktuellen Bon wissen dürfen. */
data class ReceiptInfo(val title: String, val now: LocalDateTime, val width: Int = ReceiptRenderer.WIDTH)

/**
 * Kopfgrafik des Bons. Zeichnet ab Zeile [top] in [bmp] und liefert die Zeile, an der der Rechenstreifen beginnt.
 * Austauschbar, ohne Renderer oder Treiber anzufassen: [BauhausHeader] (Standard), [TextHeader], [ImageHeader].
 */
fun interface ReceiptHeader {
    fun draw(bmp: MonoBitmap, top: Int, info: ReceiptInfo): Int
}

/**
 * Fußgrafik des Bons, ab Zeile [top]. Liefert das Bon-Ende – einschließlich der Vorschubzeilen zum Abreißen.
 * Standard: [BauhausFooter].
 */
fun interface ReceiptFooter {
    fun draw(bmp: MonoBitmap, top: Int, info: ReceiptInfo): Int
}

/** Kopf + Fuß des Bons. Der Rechenstreifen dazwischen kommt immer vom [ReceiptRenderer]. */
data class ReceiptBranding(
    val header: ReceiptHeader = BauhausHeader(),
    val footer: ReceiptFooter = BauhausFooter(),
) {
    companion object {
        val DEFAULT = ReceiptBranding()
    }
}

// ---------------- Kopf ----------------

/** Standard-Kopf: geometrisches Bauhaus-Signet, Titel ([ReceiptInfo.title]), Datum/Uhrzeit, Doppellinie. */
class BauhausHeader(private val showSignet: Boolean = true, private val showDate: Boolean = true) : ReceiptHeader {
    override fun draw(bmp: MonoBitmap, top: Int, info: ReceiptInfo): Int {
        var y = top + 10
        if (showSignet) y = signet(bmp, y, info.width) + 16
        y = bmp.centeredText(info.title, y, 2, bold = true) + 10
        if (showDate) y = bmp.centeredText(info.now.format(DATE_FORMAT), y, 2) + 12
        return bauhausRule(bmp, y, info.width) + 14
    }

    /** 3×3-Punktlogo (Farbpunkte voll, graue Punkte als Ring) und geometrisches `+ −`, zentriert. */
    private fun signet(bmp: MonoBitmap, top: Int, width: Int): Int {
        val r = 9
        val pitch = 24
        val logoW = 2 * pitch + 2 * r + 1
        val bar = 30
        val thick = 6
        val total = logoW + 16 + bar + 10 + bar
        val left = (width - total) / 2
        BrailleLogoSpec.dots.forEach { (col, row, color) ->
            val cx = left + r + col * pitch
            val cy = top + r + row * pitch
            if (color == BrailleLogoSpec.GREY) bmp.circle(cx, cy, r, stroke = 2) else bmp.circle(cx, cy, r)
        }
        val midY = top + r + pitch
        val plusX = left + logoW + 16
        bmp.fillRect(plusX, midY - thick / 2, bar, thick)
        bmp.fillRect(plusX + (bar - thick) / 2, midY - bar / 2, thick, bar)
        bmp.fillRect(plusX + bar + 10, midY - thick / 2, bar, thick)
        val bottom = top + logoW
        bmp.ensureHeight(bottom)
        return bottom
    }

    companion object {
        val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy · HH:mm")
    }
}

/** Kopf nur aus Textzeilen (z. B. Firmenname, Adresse), zentriert, die erste fett, darunter die Bauhaus-Linie. */
class TextHeader(private val lines: List<String>, private val scale: Int = 2) : ReceiptHeader {
    override fun draw(bmp: MonoBitmap, top: Int, info: ReceiptInfo): Int {
        var y = top + 10
        lines.forEachIndexed { i, text -> y = bmp.centeredText(text, y, scale, bold = i == 0) + 8 }
        return bauhausRule(bmp, y + 4, info.width) + 14
    }
}

/** Kopf aus einer fertigen 1-Bit-Grafik (z. B. eigenes Logo), waagerecht zentriert. */
class ImageHeader(private val image: MonoBitmap, private val padding: Int = 10) : ReceiptHeader {
    override fun draw(bmp: MonoBitmap, top: Int, info: ReceiptInfo): Int {
        bmp.draw(image, ((info.width - image.width) / 2).coerceAtLeast(0), top + padding)
        val bottom = top + padding + image.height + padding
        bmp.ensureHeight(bottom)
        return bottom
    }
}

// ---------------- Fuß ----------------

/** Standard-Fuß: Abschlusslinie (fein über kräftig), Copyleft-Zeile und [tearOffRows] Vorschubzeilen. */
class BauhausFooter(
    private val text: String = TEXT,
    private val tearOffRows: Int = TEAR_OFF_ROWS,
) : ReceiptFooter {
    override fun draw(bmp: MonoBitmap, top: Int, info: ReceiptInfo): Int {
        var y = top + 10
        bmp.fillRect(MARGIN, y, info.width - 2 * MARGIN, 1)
        bmp.fillRect(MARGIN, y + 4, info.width - 2 * MARGIN, 5)
        y += 9 + 14
        if (text.isNotEmpty()) y = bmp.centeredText(text, y, 2)
        bmp.ensureHeight(y)
        bmp.feed(tearOffRows)
        return bmp.height
    }

    companion object {
        const val TEXT = "Copyleft 🄯 2026 AHGH"
        const val TEAR_OFF_ROWS = 24
    }
}

// ---------------- Zeichenhilfen ----------------

internal const val MARGIN = 8

/** Bauhaus-Trennlinie: kräftiger Balken über feiner Linie. Liefert die Unterkante. */
internal fun bauhausRule(bmp: MonoBitmap, y: Int, width: Int): Int {
    bmp.fillRect(MARGIN, y, width - 2 * MARGIN, 5)
    bmp.fillRect(MARGIN, y + 8, width - 2 * MARGIN, 1)
    return y + 9
}

/** Zentrierter Text in Punktmatrix; liefert die Unterkante. */
internal fun MonoBitmap.centeredText(text: String, y: Int, scale: Int, bold: Boolean = false): Int {
    val w = ReceiptFont.widthPx(text, scale)
    ReceiptFont.draw(this, text, ((width - w) / 2).coerceAtLeast(0), y, scale, bold)
    val bottom = y + ReceiptFont.heightPx(scale)
    ensureHeight(bottom)
    return bottom
}
