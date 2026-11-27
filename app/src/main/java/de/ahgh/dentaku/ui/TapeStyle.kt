package de.ahgh.dentaku.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import de.ahgh.dentaku.engine.GermanNumberFormat
import de.ahgh.dentaku.engine.Op
import de.ahgh.dentaku.engine.TapeLine
import java.math.BigDecimal
import java.math.RoundingMode

/** Darstellungsregeln für den Bon. */
object TapeStyle {
    const val MINUS = '−'

    /** Negativ im Sinne der Anzeige (ein auf „0“ gerundeter Wert wird nicht rot). */
    fun isNegative(v: BigDecimal?): Boolean = v != null && v.setScale(10, RoundingMode.HALF_UP).signum() < 0

    /** Bon-Zahl im deutschen Format mit typografischem Minuszeichen (`−1.234,5`). */
    fun formatNumber(v: BigDecimal): String = GermanNumberFormat.format(v).let {
        if (it.startsWith("-")) MINUS + it.substring(1) else it
    }

    /** Symbole, deren Zeilen wie beim roten Farbband als Abzug gedruckt werden. */
    val SUBTRACTION_SYMBOLS: Set<String> = setOf(Op.SUB.symbol, "M−")

    /**
     * Rote Bon-Zeile („rotes Farbband“): negativer Wert (z. B. nach `+/−` oder als negatives Zwischen-/
     * Endergebnis), Subtraktions-Eingabe (`− 50`, `− 15 %`, `M−`) oder Fehler. Dann ist die **ganze**
     * Zeile rot – Rechenzeichen, Vorzeichen, Ziffern, `%` und Klammerwert.
     */
    fun isRedLine(line: TapeLine): Boolean =
        line.error != null || isNegative(line.value) || line.symbol in SUBTRACTION_SYMBOLS

    /** Farbe für Rechenzeichen und `%` der Zeile. */
    fun lineColor(line: TapeLine, ink: Color, negative: Color): Color = if (isRedLine(line)) negative else ink

    /**
     * Zahl als Text in einem einzigen Farbbereich (Minuszeichen, Ziffern und Trennzeichen gemeinsam):
     * rot bei negativem Wert, Fehler oder [forceRed] (rote Zeile), sonst [ink].
     */
    fun numberText(
        v: BigDecimal?, error: String?, ink: Color, negative: Color,
        bracket: Boolean = false, forceRed: Boolean = false
    ): AnnotatedString {
        val core = error ?: v?.let { formatNumber(it) } ?: ""
        val text = if (bracket && core.isNotEmpty()) "[$core]" else core
        val color = if (forceRed || error != null || isNegative(v)) negative else ink
        return buildAnnotatedString { withStyle(SpanStyle(color = color)) { append(text) } }
    }
}
