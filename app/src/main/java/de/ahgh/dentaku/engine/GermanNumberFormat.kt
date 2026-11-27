package de.ahgh.dentaku.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Deutsches Zahlenformat: Komma als Dezimaltrennzeichen, Punkt als Tausendertrennzeichen.
 * Intern wird mit voller Genauigkeit gerechnet; angezeigt werden höchstens [MAX_DECIMALS] Nachkommastellen.
 */
object GermanNumberFormat {
    const val MAX_DECIMALS = 10

    /** Ab dieser Größe (Betrag) wird in Exponentialschreibweise angezeigt, z. B. `1,2345E16`. */
    private val SCI_THRESHOLD = BigDecimal("1E15")

    /**
     * Formatiert einen berechneten Wert, z. B. `1234567.5` -> `1.234.567,5`.
     * Mit [fixed] (feste Nachkommastellen) wird mit dessen Rundungsart auf genau so viele Stellen gerundet und
     * aufgefüllt (`5` -> `5,00`); ohne (F) wie bisher höchstens [MAX_DECIMALS] Stellen ohne Endnullen.
     */
    fun format(value: BigDecimal, fixed: NumberMode? = null): String {
        val d = fixed?.decimals
        if (d != null) {
            val r = value.setScale(d, fixed.rounding.mode)
            if (r.abs() >= SCI_THRESHOLD) return formatScientific(value)
            return groupPlain(r.toPlainString())   // BigDecimal kennt kein −0 → „0,00“
        }
        val rounded = value.setScale(MAX_DECIMALS, RoundingMode.HALF_UP)
        if (rounded.signum() == 0) return "0"
        if (rounded.abs() >= SCI_THRESHOLD) return formatScientific(value)
        return groupPlain(rounded.stripTrailingZeros().toPlainString())
    }

    /**
     * Formatiert eine Eingabe, so wie sie getippt wurde (inkl. nachgestelltem Komma oder Nullen):
     * `-1234.50` -> `-1.234,50`, `12.` -> `12,`.
     */
    fun formatEntry(raw: String): String = groupPlain(raw)

    /** Wandelt eine deutsch formatierte Zahl zurück (für Tests und Bon-Text). */
    fun parse(text: String): BigDecimal = BigDecimal(text.replace(".", "").replace(',', '.'))

    private fun groupPlain(plain: String): String {
        val negative = plain.startsWith("-")
        val body = if (negative) plain.substring(1) else plain
        val dot = body.indexOf('.')
        val intPart = if (dot >= 0) body.substring(0, dot) else body
        val fracPart = if (dot >= 0) body.substring(dot + 1) else null
        val grouped = StringBuilder()
        intPart.forEachIndexed { i, c ->
            if (i > 0 && (intPart.length - i) % 3 == 0) grouped.append('.')
            grouped.append(c)
        }
        val sb = StringBuilder()
        if (negative) sb.append('-')
        sb.append(grouped)
        if (fracPart != null) sb.append(',').append(fracPart)
        return sb.toString()
    }

    private fun formatScientific(value: BigDecimal): String {
        val r = value.round(MathContext(10, RoundingMode.HALF_UP))
        val exponent = r.precision() - r.scale() - 1
        val mantissa = r.movePointLeft(exponent).stripTrailingZeros()
        return groupPlain(mantissa.toPlainString()) + "E" + exponent
    }
}
