package de.ahgh.dentaku.printer

import de.ahgh.dentaku.ui.DotMatrixFont

/**
 * 5×7-Punktmatrix-Schrift für den Bon-Druck. Ziffern und Rechenzeichen kommen aus [DotMatrixFont], damit Bon und
 * Display gleich aussehen; ergänzt werden Buchstaben, Satzzeichen und das Copyleft-Zeichen `🄯`.
 */
object ReceiptFont {
    const val ROWS = DotMatrixFont.ROWS
    const val SPACING = DotMatrixFont.SPACING
    const val COPYLEFT = 0x1F12F

    private fun g(vararg rows: String) = DotMatrixFont.Glyph(rows.toList())

    private val extra: Map<Int, DotMatrixFont.Glyph> = mapOf(
        'A' to g("01110", "10001", "10001", "11111", "10001", "10001", "10001"),
        'B' to g("11110", "10001", "10001", "11110", "10001", "10001", "11110"),
        'C' to g("01110", "10001", "10000", "10000", "10000", "10001", "01110"),
        'D' to g("11100", "10010", "10001", "10001", "10001", "10010", "11100"),
        'G' to g("01110", "10001", "10000", "10111", "10001", "10001", "01111"),
        'H' to g("10001", "10001", "10001", "11111", "10001", "10001", "10001"),
        'I' to g("01110", "00100", "00100", "00100", "00100", "00100", "01110"),
        'J' to g("00111", "00010", "00010", "00010", "00010", "10010", "01100"),
        'K' to g("10001", "10010", "10100", "11000", "10100", "10010", "10001"),
        'L' to g("10000", "10000", "10000", "10000", "10000", "10000", "11111"),
        'N' to g("10001", "10001", "11001", "10101", "10011", "10001", "10001"),
        'O' to g("01110", "10001", "10001", "10001", "10001", "10001", "01110"),
        'P' to g("11110", "10001", "10001", "11110", "10000", "10000", "10000"),
        'Q' to g("01110", "10001", "10001", "10001", "10101", "10010", "01101"),
        'R' to g("11110", "10001", "10001", "11110", "10100", "10010", "10001"),
        'S' to g("01111", "10000", "10000", "01110", "00001", "00001", "11110"),
        'T' to g("11111", "00100", "00100", "00100", "00100", "00100", "00100"),
        'U' to g("10001", "10001", "10001", "10001", "10001", "10001", "01110"),
        'V' to g("10001", "10001", "10001", "10001", "10001", "01010", "00100"),
        'W' to g("10001", "10001", "10001", "10101", "10101", "10101", "01010"),
        'X' to g("10001", "10001", "01010", "00100", "01010", "10001", "10001"),
        'Y' to g("10001", "10001", "10001", "01010", "00100", "00100", "00100"),
        'Z' to g("11111", "00001", "00010", "00100", "01000", "10000", "11111"),
        'a' to g("00000", "00000", "01110", "00001", "01111", "10001", "01111"),
        'b' to g("10000", "10000", "10110", "11001", "10001", "10001", "11110"),
        'c' to g("00000", "00000", "01110", "10000", "10000", "10001", "01110"),
        'd' to g("00001", "00001", "01101", "10011", "10001", "10001", "01111"),
        'f' to g("00110", "01001", "01000", "11100", "01000", "01000", "01000"),
        'g' to g("00000", "01111", "10001", "10001", "01111", "00001", "01110"),
        'i' to g("00100", "00000", "01100", "00100", "00100", "00100", "01110"),
        'j' to g("00010", "00000", "00110", "00010", "00010", "10010", "01100"),
        'k' to g("10000", "10000", "10010", "10100", "11000", "10100", "10010"),
        'm' to g("00000", "00000", "11010", "10101", "10101", "10001", "10001"),
        'n' to g("00000", "00000", "10110", "11001", "10001", "10001", "10001"),
        'p' to g("00000", "00000", "11110", "10001", "11110", "10000", "10000"),
        'q' to g("00000", "00000", "01101", "10011", "01111", "00001", "00001"),
        's' to g("00000", "00000", "01110", "10000", "01110", "00001", "11110"),
        't' to g("01000", "01000", "11100", "01000", "01000", "01001", "00110"),
        'u' to g("00000", "00000", "10001", "10001", "10001", "10011", "01101"),
        'v' to g("00000", "00000", "10001", "10001", "10001", "01010", "00100"),
        'w' to g("00000", "00000", "10001", "10001", "10101", "10101", "01010"),
        'x' to g("00000", "00000", "10001", "01010", "00100", "01010", "10001"),
        'y' to g("00000", "00000", "10001", "10001", "01111", "00001", "01110"),
        'z' to g("00000", "00000", "11111", "00010", "00100", "01000", "11111"),
        ':' to g("00", "11", "11", "00", "11", "11", "00"),
        '·' to g("00", "00", "00", "11", "11", "00", "00"),
        '%' to g("11000", "11001", "00010", "00100", "01000", "10011", "00011"),
        '[' to g("111", "100", "100", "100", "100", "100", "111"),
        ']' to g("111", "001", "001", "001", "001", "001", "111"),
        '(' to g("001", "010", "100", "100", "100", "010", "001"),
        ')' to g("100", "010", "001", "001", "001", "010", "100"),
        '/' to g("00000", "00001", "00010", "00100", "01000", "10000", "00000"),
        '√' to g("00011", "00010", "00010", "00010", "10100", "01100", "00100"),
    ).mapKeys { it.key.code } + mapOf(
        // 🄯: Kreis mit gespiegeltem C
        COPYLEFT to g("0111110", "1000001", "1011101", "1000101", "1011101", "1000001", "0111110"),
    )

    fun glyph(codePoint: Int): DotMatrixFont.Glyph {
        extra[codePoint]?.let { return it }
        if (codePoint <= 0xFFFF && codePoint.toChar() in DotMatrixFont.supported) return DotMatrixFont.glyph(codePoint.toChar())
        return DotMatrixFont.BLANK
    }

    fun glyphs(text: String): List<DotMatrixFont.Glyph> = text.codePoints().toArray().map { glyph(it) }

    /** Breite in Punktspalten (ohne Skalierung). */
    fun columns(text: String): Int = DotMatrixFont.columns(glyphs(text))

    /** Breite in Pixeln bei Skalierung [scale]. */
    fun widthPx(text: String, scale: Int): Int = columns(text) * scale

    fun heightPx(scale: Int): Int = ROWS * scale

    /**
     * Zeichnet [text] mit der linken oberen Ecke bei ([x], [y]). Ab Skalierung 4 stehen die Punkte wie bei echter
     * Punktmatrix einzeln (1 px Lücke); [bold] verbreitert jeden Punkt um 1 px nach rechts.
     */
    fun draw(bmp: MonoBitmap, text: String, x: Int, y: Int, scale: Int, bold: Boolean = false) {
        val dot = if (scale >= 4) scale - 1 else scale
        val dotW = dot + if (bold) 1 else 0
        var cx = x
        for (gl in glyphs(text)) {
            for (r in 0 until ROWS) for (c in 0 until gl.width) {
                if (gl.isOn(c, r)) bmp.fillRect(cx + c * scale, y + r * scale, dotW, dot)
            }
            cx += (gl.width + SPACING) * scale
        }
    }
}
