package de.ahgh.dentaku.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class RoundingTest {
    private fun run(seq: String, mode: NumberMode): CalcState {
        var s = CalcState(mode = mode)
        for (tok in seq.trim().split(Regex("\\s+"))) {
            val keys: List<Key> = when (tok) {
                "+" -> listOf(Key.Operator(Op.ADD)); "−" -> listOf(Key.Operator(Op.SUB))
                "×" -> listOf(Key.Operator(Op.MUL)); "÷" -> listOf(Key.Operator(Op.DIV))
                "=" -> listOf(Key.Equals); "%" -> listOf(Key.Percent); "±" -> listOf(Key.Sign)
                "sqrt" -> listOf(Key.Sqrt); "AC" -> listOf(Key.AllClear); "M+" -> listOf(Key.MemPlus); "MR" -> listOf(Key.MemRecall)
                else -> tok.map { c -> if (c == ',') Key.Comma else Key.Digit(c.digitToInt()) }
            }
            s = CalcEngine.pressAll(s, keys)
        }
        return s
    }

    private val F = NumberMode()
    private fun m(d: Int, r: Rounding = Rounding.HALF_UP) = NumberMode(d, r)

    // ---------------- F / 0 / 2 / 3 / 4 ----------------

    @Test fun floatingKeepsFullPrecisionAsBefore() {
        assertEquals("0,6666666667", run("2 ÷ 3 =", F).displayText)
        assertEquals("1", run("1 ÷ 3 × 3 =", F).displayText)
        assertEquals("5", run("2 + 3 =", F).displayText)
        assertNull(F.decimals)
        assertNull(F.fixedOrNull())
    }

    @Test fun zeroDecimals() {
        assertEquals("1", run("2 ÷ 3 =", m(0)).displayText)
        assertEquals("3", run("5 ÷ 2 =", m(0)).displayText)
        assertEquals("2", run("5 ÷ 2 =", m(0, Rounding.DOWN)).displayText)
    }

    @Test fun twoDecimalsAlwaysShowTwoPlaces() {
        assertEquals("3,33", run("10 ÷ 3 =", m(2)).displayText)
        assertEquals("0,67", run("2 ÷ 3 =", m(2)).displayText)
        assertEquals("5,00", run("2 + 3 =", m(2)).displayText)
        assertEquals("1.234,50", run("1234 + 0,5 =", m(2)).displayText)
    }

    @Test fun threeAndFourDecimals() {
        assertEquals("0,667", run("2 ÷ 3 =", m(3)).displayText)
        assertEquals("0,6667", run("2 ÷ 3 =", m(4)).displayText)
        assertEquals("0,6666", run("2 ÷ 3 =", m(4, Rounding.DOWN)).displayText)
    }

    @Test fun decimalChoices() = assertEquals(listOf(null, 0, 2, 3, 4), NumberMode.DECIMAL_CHOICES)

    // ---------------- 5/4 / ↑ / ↓ (inkl. negativer Zahlen) ----------------

    @Test fun halfUpUpDownPositive() {
        assertEquals("0,33", run("1 ÷ 3 =", m(2, Rounding.HALF_UP)).displayText)
        assertEquals("0,34", run("1 ÷ 3 =", m(2, Rounding.UP)).displayText)
        assertEquals("0,33", run("1 ÷ 3 =", m(2, Rounding.DOWN)).displayText)
        assertEquals("0,67", run("2 ÷ 3 =", m(2, Rounding.HALF_UP)).displayText)
        assertEquals("0,67", run("2 ÷ 3 =", m(2, Rounding.UP)).displayText)
        assertEquals("0,66", run("2 ÷ 3 =", m(2, Rounding.DOWN)).displayText)
    }

    @Test fun halfUpUpDownNegative() {
        // −1 ÷ 3 = −0,333…
        assertEquals("-0,33", run("1 ± ÷ 3 =", m(2, Rounding.HALF_UP)).displayText)
        assertEquals("-0,34", run("1 ± ÷ 3 =", m(2, Rounding.UP)).displayText)     // vom Nullpunkt weg
        assertEquals("-0,33", run("1 ± ÷ 3 =", m(2, Rounding.DOWN)).displayText)   // zum Nullpunkt hin
        // −2,345 genau auf der Hälfte
        assertEquals("-2,35", run("2,345 ± × 1 =", m(2, Rounding.HALF_UP)).displayText)
        assertEquals("-2,35", run("2,345 ± × 1 =", m(2, Rounding.UP)).displayText)
        assertEquals("-2,34", run("2,345 ± × 1 =", m(2, Rounding.DOWN)).displayText)
        assertEquals("-3", run("5 ± ÷ 2 =", m(0, Rounding.HALF_UP)).displayText)
    }

    @Test fun roundingModesMapToJava() {
        assertEquals(java.math.RoundingMode.HALF_UP, Rounding.HALF_UP.mode)
        assertEquals(java.math.RoundingMode.UP, Rounding.UP.mode)
        assertEquals(java.math.RoundingMode.DOWN, Rounding.DOWN.mode)
        assertEquals(listOf("5/4", "↑", "↓"), Rounding.entries.map { it.label })
    }

    // ---------------- Weiterrechnen, Prozent, Wurzel, Speicher ----------------

    @Test fun calculationContinuesWithRoundedResult() {
        assertEquals("0,99", run("1 ÷ 3 = × 3 =", m(2)).displayText)     // wie ein echter Tischrechner
        assertEquals("0,99", run("1 ÷ 3 × 3 =", m(2)).displayText)       // auch Zwischenergebnisse
        assertEquals(0, BigDecimal("0.33").compareTo(run("1 ÷ 3 =", m(2)).shown))
    }

    @Test fun percentAmountIsRounded() {
        val s = run("99,99 + 19 %", m(2))
        assertEquals("118,99", s.displayText)
        assertEquals(0, BigDecimal("19.00").compareTo(s.tape[1].extra))
        assertEquals("118,9881", run("99,99 + 19 %", F).displayText)
    }

    @Test fun sqrtResultIsRounded() {
        assertEquals("1,41", run("2 sqrt", m(2)).displayText)
        assertEquals("1,415", run("2 sqrt", m(3, Rounding.UP)).displayText)
    }

    @Test fun memoryUsesRoundedResult() {
        val s = run("1 ÷ 3 M+ AC MR", m(2))
        assertEquals("0,33", s.displayText)
        assertEquals(m(2), CalcEngine.press(s, Key.AllClear).mode)   // AC behält die Einstellung
    }

    // ---------------- Bon ----------------

    @Test fun tapeShowsTypedOperandsAsTypedAndResultsFixed() {
        val text = TapeText.render(run("1,5 + 1 =", m(2)).tape)
        val lines = text.lines()
        assertEquals("1,5", lines[0].trim())          // getippt bleibt getippt (nicht „1,50“)
        assertEquals("= 2,50", lines.last())
    }

    @Test fun tapeBracketAndResultUseFixedDecimals() {
        val text = TapeText.render(run("200 + 19 %", m(2)).tape)
        assertEquals(true, text.contains("[38,00]"))
        assertEquals(true, text.lines().last().endsWith("238,00"))
    }

    @Test fun changingModeKeepsPrintedTape() {
        val s = run("2 ÷ 3 =", m(2))
        val changed = CalcEngine.setMode(s, F)
        assertEquals(s.tape, changed.tape)
        assertEquals("= 0,67", TapeText.render(changed.tape).lines().last())
        assertEquals("0,67", changed.displayText)
    }

    @Test fun formatterFixedMode() {
        assertEquals("0,00", GermanNumberFormat.format(BigDecimal("-0.001"), m(2)))
        assertEquals("-0,01", GermanNumberFormat.format(BigDecimal("-0.001"), m(2, Rounding.UP)))
        assertEquals("12", GermanNumberFormat.format(BigDecimal("12.4"), m(0)))
        assertEquals("1.000,0000", GermanNumberFormat.format(BigDecimal("1000"), m(4)))
    }
}
