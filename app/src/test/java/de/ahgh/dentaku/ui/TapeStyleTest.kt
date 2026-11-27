package de.ahgh.dentaku.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import de.ahgh.dentaku.engine.CalcEngine
import de.ahgh.dentaku.engine.CalcState
import de.ahgh.dentaku.engine.Key
import de.ahgh.dentaku.engine.Op
import java.math.BigDecimal

class TapeStyleTest {
    private val ink = CreamPaper.ink
    private val red = CreamPaper.negative

    /** Die Zeile hat genau einen Farbbereich über den ganzen Text – und liefert dessen Farbe. */
    private fun singleColor(a: AnnotatedString): Color {
        assertEquals(1, a.spanStyles.size)
        val span = a.spanStyles.single()
        assertEquals(0, span.start)
        assertEquals(a.text.length, span.end)
        return span.item.color
    }

    @Test fun paperColors() {
        assertEquals(Color(0xFFC62828), CreamPaper.negative)
        assertEquals(Color(0xFFEF5350), DarkPaper.negative)
        assertEquals(Color(0xFFF6F1E3), CreamPaper.paper)
        assertEquals(Color(0xFF1E1D1A), CreamPaper.ink)
    }

    @Test fun negativeNumberIsRedIncludingMinusSign() {
        val a = TapeStyle.numberText(BigDecimal("-1234.5"), null, ink, red)
        assertEquals("−1.234,5", a.text)
        assertEquals(red, singleColor(a))   // Minus, Ziffern, Punkt und Komma: alles rot
    }

    @Test fun negativeOnDarkPaper() {
        val a = TapeStyle.numberText(BigDecimal("-7"), null, DarkPaper.ink, DarkPaper.negative)
        assertEquals("−7", a.text)
        assertEquals(DarkPaper.negative, singleColor(a))
    }

    @Test fun positiveNumberUsesInk() {
        val a = TapeStyle.numberText(BigDecimal("238"), null, ink, red)
        assertEquals("238", a.text)
        assertEquals(ink, singleColor(a))
    }

    @Test fun negativeBracketValueIsRedIncludingBrackets() {
        val a = TapeStyle.numberText(BigDecimal("-38"), null, CreamPaper.muted, red, bracket = true)
        assertEquals("[−38]", a.text)
        assertEquals(red, singleColor(a))
        assertEquals(CreamPaper.muted, singleColor(TapeStyle.numberText(BigDecimal("38"), null, CreamPaper.muted, red, bracket = true)))
    }

    @Test fun errorIsRed() {
        val a = TapeStyle.numberText(null, "Fehler", ink, red)
        assertEquals("Fehler", a.text)
        assertEquals(red, singleColor(a))
    }

    @Test fun roundedZeroIsNotNegative() {
        assertFalse(TapeStyle.isNegative(BigDecimal("-0.00000000001")))
        assertEquals(ink, singleColor(TapeStyle.numberText(BigDecimal("-0.00000000001"), null, ink, red)))
        assertTrue(TapeStyle.isNegative(BigDecimal("-0.5")))
        assertFalse(TapeStyle.isNegative(null))
    }

    @Test fun negativeResultFromEngineIsRed() {
        val s = de.ahgh.dentaku.engine.CalcEngine.pressAll(
            de.ahgh.dentaku.engine.CalcState(),
            listOf(
                de.ahgh.dentaku.engine.Key.Digit(3),
                de.ahgh.dentaku.engine.Key.Operator(de.ahgh.dentaku.engine.Op.SUB),
                de.ahgh.dentaku.engine.Key.Digit(9),
                de.ahgh.dentaku.engine.Key.Equals
            )
        )
        val result = s.tape.last()
        val a = TapeStyle.numberText(result.value, result.error, ink, red)
        assertEquals("−6", a.text)
        assertEquals(red, singleColor(a))
    }

    // ---------------- rote Zeilen (rotes Farbband) ----------------

    private fun tape(vararg keys: Key) = CalcEngine.pressAll(CalcState(), keys.toList()).tape

    @Test fun subtractionEntryIsRedEvenWhenPositive() {
        // 100 − 50 = 50  ->  "− 50" rot, Startwert und positives Ergebnis normal
        val t = tape(Key.Digit(1), Key.Digit(0), Key.Digit(0), Key.Operator(Op.SUB), Key.Digit(5), Key.Digit(0), Key.Equals)
        assertEquals(listOf("", "−", "="), t.map { it.symbol })
        assertFalse(TapeStyle.isRedLine(t[0]))
        assertTrue(TapeStyle.isRedLine(t[1]))
        assertEquals(red, TapeStyle.lineColor(t[1], ink, red))                   // Rechenzeichen „−“
        assertEquals(red, singleColor(TapeStyle.numberText(t[1].value, null, ink, red, forceRed = TapeStyle.isRedLine(t[1]))))
        assertFalse(TapeStyle.isRedLine(t[2]))
        assertEquals(ink, TapeStyle.lineColor(t[2], ink, red))
    }

    @Test fun negativeEntryAndNegativeResultAreRed() {
        // 5 +/− + 3 = −2  ->  Eingabe −5 und Ergebnis −2 rot, „+ 3“ normal
        val t = tape(Key.Digit(5), Key.Sign, Key.Operator(Op.ADD), Key.Digit(3), Key.Equals)
        assertEquals(listOf(true, false, true), t.map { TapeStyle.isRedLine(it) })
        assertEquals("−5", TapeStyle.numberText(t[0].value, null, ink, red).text)
        val result = TapeStyle.numberText(t[2].value, null, ink, red, forceRed = TapeStyle.isRedLine(t[2]))
        assertEquals("−2", result.text)
        assertEquals(red, singleColor(result))
    }

    @Test fun percentDiscountLineIsRedIncludingBracket() {
        // 200 − 15 % -> "− 15 % [30]" komplett rot, Ergebnis 170 normal
        val t = tape(Key.Digit(2), Key.Digit(0), Key.Digit(0), Key.Operator(Op.SUB), Key.Digit(1), Key.Digit(5), Key.Percent)
        val pct = t[1]
        assertTrue(pct.percent)
        assertTrue(TapeStyle.isRedLine(pct))
        val bracket = TapeStyle.numberText(pct.extra, null, CreamPaper.muted, red, bracket = true, forceRed = TapeStyle.isRedLine(pct))
        assertEquals("[30]", bracket.text)
        assertEquals(red, singleColor(bracket))
        assertFalse(TapeStyle.isRedLine(t.last()))
    }

    @Test fun memoryMinusIsRedMemoryPlusNot() {
        val t = tape(Key.Digit(4), Key.MemMinus, Key.Digit(4), Key.MemPlus)
        assertEquals(listOf("M−", "M+"), t.map { it.symbol })
        assertTrue(TapeStyle.isRedLine(t[0]))
        assertFalse(TapeStyle.isRedLine(t[1]))
    }

    @Test fun additionMultiplicationDivisionStayInk() {
        val t = tape(Key.Digit(8), Key.Operator(Op.ADD), Key.Digit(2), Key.Operator(Op.MUL), Key.Digit(3), Key.Operator(Op.DIV), Key.Digit(5), Key.Equals)
        assertTrue(t.none { TapeStyle.isRedLine(it) })
    }

    @Test fun errorLineIsRed() {
        val t = tape(Key.Digit(1), Key.Operator(Op.DIV), Key.Digit(0), Key.Equals)
        assertTrue(TapeStyle.isRedLine(t.last()))
    }

    @Test fun negativeRedRespectsFixedRounding() {
        val tiny = BigDecimal("-0.004")
        val two = de.ahgh.dentaku.engine.NumberMode(2)
        assertFalse(TapeStyle.isNegative(tiny, two))                       // wird zu 0,00
        val up = de.ahgh.dentaku.engine.NumberMode(2, de.ahgh.dentaku.engine.Rounding.UP)
        assertTrue(TapeStyle.isNegative(tiny, up))                          // wird zu −0,01
        val a = TapeStyle.numberText(BigDecimal("-1.5"), null, ink, red, fixed = two)
        assertEquals("−1,50", a.text)
        assertEquals(red, singleColor(a))
    }
}
