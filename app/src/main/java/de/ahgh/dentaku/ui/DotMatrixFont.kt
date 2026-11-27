package de.ahgh.dentaku.ui

/**
 * 5×7-Punktmatrix-Zeichensatz im Stil klassischer Tischrechner-/VFD-Anzeigen.
 * Jede Glyphe hat 7 Zeilen (oben → unten); `1` = leuchtender Punkt. Ziffern, Buchstaben und
 * Rechenzeichen sind 5 Punkte breit, Komma und Punkt nur 2 (wie die schmalen Dezimalpunkte echter Anzeigen).
 */
object DotMatrixFont {
    const val ROWS = 7
    const val FULL_WIDTH = 5
    /** Leerspalte zwischen zwei Zeichen. */
    const val SPACING = 1

    class Glyph(val rows: List<String>) {
        val width: Int get() = rows.first().length
        fun isOn(col: Int, row: Int): Boolean = rows[row][col] == '1'
        val dotsOn: Int get() = rows.sumOf { r -> r.count { it == '1' } }
    }

    private fun g(vararg rows: String) = Glyph(rows.toList())

    private val MINUS = g("00000", "00000", "00000", "11111", "00000", "00000", "00000")

    private val glyphs: Map<Char, Glyph> = mapOf(
        '0' to g("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
        '1' to g("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
        '2' to g("01110", "10001", "00001", "00010", "00100", "01000", "11111"),
        '3' to g("11111", "00010", "00100", "00010", "00001", "10001", "01110"),
        '4' to g("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
        '5' to g("11111", "10000", "11110", "00001", "00001", "10001", "01110"),
        '6' to g("00110", "01000", "10000", "11110", "10001", "10001", "01110"),
        '7' to g("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
        '8' to g("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
        '9' to g("01110", "10001", "10001", "01111", "00001", "00010", "01100"),
        ',' to g("00", "00", "00", "00", "11", "11", "01"),
        '.' to g("00", "00", "00", "00", "00", "11", "11"),
        '-' to MINUS,
        '−' to MINUS,
        '+' to g("00000", "00100", "00100", "11111", "00100", "00100", "00000"),
        '×' to g("00000", "10001", "01010", "00100", "01010", "10001", "00000"),
        '÷' to g("00000", "00100", "00000", "11111", "00000", "00100", "00000"),
        '=' to g("00000", "00000", "11111", "00000", "11111", "00000", "00000"),
        'E' to g("11111", "10000", "10000", "11110", "10000", "10000", "11111"),
        'r' to g("00000", "00000", "10110", "11001", "10000", "10000", "10000"),
        'o' to g("00000", "00000", "01110", "10001", "10001", "10001", "01110"),
        'M' to g("10001", "11011", "10101", "10101", "10001", "10001", "10001"),
        // für die Fehlermeldung „Fehler“
        'F' to g("11111", "10000", "10000", "11110", "10000", "10000", "10000"),
        'e' to g("00000", "00000", "01110", "10001", "11111", "10000", "01110"),
        'h' to g("10000", "10000", "10110", "11001", "10001", "10001", "10001"),
        'l' to g("01100", "00100", "00100", "00100", "00100", "00100", "01110"),
        ' ' to g("00000", "00000", "00000", "00000", "00000", "00000", "00000"),
    )

    val BLANK: Glyph = glyphs.getValue(' ')

    val supported: Set<Char> get() = glyphs.keys

    /** Glyphe für [c]; unbekannte Zeichen werden als Leerstelle gezeigt. */
    fun glyph(c: Char): Glyph = glyphs[c] ?: BLANK

    /**
     * Zeichenkette für die Anzeige: links mit Leerstellen auf mindestens [minCells] volle Zeichenpositionen
     * aufgefüllt (rechtsbündig wie beim Tischrechner; schmale Zeichen zählen nicht als Position).
     */
    fun layout(text: String, minCells: Int): List<Glyph> {
        val glyphsOfText = text.map { glyph(it) }
        val fullCells = glyphsOfText.count { it.width == FULL_WIDTH }
        val pad = (minCells - fullCells).coerceAtLeast(0)
        return List(pad) { BLANK } + glyphsOfText
    }

    /** Gesamtbreite in Punktspalten inkl. Zwischenräumen. */
    fun columns(glyphs: List<Glyph>): Int =
        if (glyphs.isEmpty()) 0 else glyphs.sumOf { it.width } + SPACING * (glyphs.size - 1)
}
