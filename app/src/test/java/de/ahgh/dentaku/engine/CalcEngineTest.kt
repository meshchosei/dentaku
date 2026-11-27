package de.ahgh.dentaku.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CalcEngineTest {

    /** Tippt eine Folge wie "200 + 19 %" (Leerzeichen trennen Tasten, Zahlen werden ziffernweise getippt). */
    private fun run(seq: String, start: CalcState = CalcState()): CalcState {
        var s = start
        for (tok in seq.trim().split(Regex("\\s+"))) {
            val keys: List<Key> = when (tok) {
                "+" -> listOf(Key.Operator(Op.ADD))
                "-", "−" -> listOf(Key.Operator(Op.SUB))
                "*", "×" -> listOf(Key.Operator(Op.MUL))
                "/", "÷" -> listOf(Key.Operator(Op.DIV))
                "=" -> listOf(Key.Equals)
                "%" -> listOf(Key.Percent)
                "±" -> listOf(Key.Sign)
                "<" -> listOf(Key.Back)
                "C" -> listOf(Key.Clear)
                "AC" -> listOf(Key.AllClear)
                "pi" -> listOf(Key.Pi)
                "sqrt" -> listOf(Key.Sqrt)
                "MC" -> listOf(Key.MemClear)
                "MR" -> listOf(Key.MemRecall)
                "M+" -> listOf(Key.MemPlus)
                "M-" -> listOf(Key.MemMinus)
                "00" -> listOf(Key.DoubleZero)
                else -> tok.map { c -> if (c == ',') Key.Comma else Key.Digit(c.digitToInt()) }
            }
            s = CalcEngine.pressAll(s, keys)
        }
        return s
    }

    private fun assertValue(expected: String, s: CalcState) =
        assertEquals("Anzeige", expected, s.displayText)

    // ---------------- Grundrechenarten ----------------

    @Test fun addition() = assertValue("5", run("2 + 3 ="))
    @Test fun subtraction() = assertValue("-7", run("3 − 10 ="))
    @Test fun multiplication() = assertValue("42", run("6 × 7 ="))
    @Test fun division() = assertValue("2,5", run("5 ÷ 2 ="))
    @Test fun decimalsAreExact() = assertValue("0,3", run("0,1 + 0,2 ="))
    @Test fun oneThirdTimesThreeIsOne() = assertValue("1", run("1 ÷ 3 × 3 ="))
    @Test fun repeatingDecimalIsRoundedForDisplay() = assertValue("0,6666666667", run("2 ÷ 3 ="))

    @Test fun chainIsEvaluatedLeftToRight() {
        // Tischrechner: kein Punkt-vor-Strich
        assertValue("20", run("2 + 3 × 4 ="))
    }

    @Test fun intermediateResultIsShownWhenNextOperatorIsPressed() =
        assertValue("5", run("2 + 3 ×"))

    @Test fun changingOperatorDoesNotCompute() = assertValue("6", run("2 + × 3 ="))

    @Test fun equalsWithoutSecondOperandUsesDisplayedValue() = assertValue("10", run("5 + ="))

    @Test fun resultCanBeContinued() = assertValue("15", run("2 + 3 = × 3 ="))

    @Test fun newNumberAfterResultStartsFreshCalculation() = assertValue("9", run("2 + 3 = 4 + 5 ="))

    @Test fun divisionByZeroGivesError() {
        val s = run("5 ÷ 0 =")
        assertEquals(CalcEngine.ERROR_TEXT, s.error)
        assertValue("Fehler", s)
        assertEquals("Fehler", s.tape.last().error)
    }

    @Test fun errorIsIgnoredUntilClearedAndDigitStartsFresh() {
        val err = run("5 ÷ 0 =")
        assertEquals(err, CalcEngine.press(err, Key.Operator(Op.ADD)))
        assertValue("7", run("4 + 3 =", err))
        assertNull(run("C", err).error)
    }

    // ---------------- Eingabe ----------------

    @Test fun doubleZeroAndComma() {
        assertValue("1.200", run("12 00"))
        assertValue("0,5", run(",5"))
        assertValue("0", run("00"))
        assertValue("3,", run("3 ,"))
        assertValue("3,1", run("3,1 ,"))   // zweites Komma ignoriert
    }

    @Test fun signToggle() {
        assertValue("-12", run("12 ±"))
        assertValue("12", run("12 ± ±"))
        assertValue("-5", run("2 + 3 = ±"))
        assertValue("-1", run("2 + 3 = ± + 4 ="))
    }

    @Test fun backspace() {
        assertValue("12", run("123 <"))
        assertValue("0", run("1 <"))
        assertValue("0", run("1 ± <"))
        assertValue("5", run("2 + 3 = <"))   // Ergebnis nicht bearbeitbar
    }

    @Test fun clearEntryKeepsCalculation() = assertValue("12", run("10 + 99 C 2 ="))

    @Test fun allClearResetsCalculationButKeepsMemoryAndTape() {
        val s = run("5 M+ 2 + 3 AC")
        assertValue("0", s)
        assertNull(s.op)
        assertTrue(s.memoryActive)
        assertTrue(s.tape.isNotEmpty())
    }

    @Test fun digitLimit() {
        assertValue("123.456.789.012.345", run("1234567890123456789"))
    }

    // ---------------- Tischrechner-Prozent ----------------

    @Test fun percentMarkup() {
        val s = run("200 + 19 %")
        assertValue("238", s)
        val pct = s.tape[s.tape.size - 2]
        assertEquals("+", pct.symbol)
        assertTrue(pct.percent)
        assertEquals(0, BigDecimal(19).compareTo(pct.value))
        assertEquals(0, BigDecimal(38).compareTo(pct.extra))
        assertTrue(s.tape.last().isResult)
        assertEquals(0, BigDecimal(238).compareTo(s.tape.last().value))
    }

    @Test fun percentDiscount() {
        val s = run("200 − 15 %")
        assertValue("170", s)
        assertEquals(0, BigDecimal(30).compareTo(s.tape[s.tape.size - 2].extra))
    }

    @Test fun percentOfValue() = assertValue("30", run("200 × 15 %"))

    @Test fun percentBaseValue() = assertValue("200", run("30 ÷ 15 %"))

    @Test fun percentWithoutOperatorDividesBy100() = assertValue("0,19", run("19 %"))

    @Test fun percentResultCanBeContinued() = assertValue("476", run("200 + 19 % × 2 ="))

    @Test fun percentDivideByZeroIsError() = assertEquals(CalcEngine.ERROR_TEXT, run("30 ÷ 0 %").error)

    @Test fun vatExampleWithDecimals() = assertValue("118,9881", run("99,99 + 19 %"))

    // ---------------- π und Wurzel ----------------

    @Test fun piKey() {
        assertValue("3,1415926536", run("pi"))
        assertValue("6,2831853072", run("2 × pi ="))
    }

    @Test fun sqrtKey() {
        assertValue("12", run("144 sqrt"))
        assertValue("1,4142135624", run("2 sqrt"))
        assertValue("2", run("2 sqrt × 2 sqrt ="))  // volle interne Genauigkeit
        assertValue("0", run("0 sqrt"))
        val s = run("144 sqrt")
        assertEquals("√", s.tape.last().symbol)
        assertEquals(0, BigDecimal(12).compareTo(s.tape.last().extra))
    }

    @Test fun sqrtAsOperand() = assertValue("13", run("1 + 144 sqrt ="))

    @Test fun sqrtOfNegativeIsError() = assertEquals(CalcEngine.ERROR_TEXT, run("9 ± sqrt").error)

    @Test fun sqrtHelperIsPrecise() {
        val r = CalcEngine.sqrt(BigDecimal(2))
        assertEquals(0, BigDecimal(2).compareTo(r.multiply(r, CalcEngine.MC).setScale(30, java.math.RoundingMode.HALF_UP)))
        assertEquals(0, BigDecimal("1E10").compareTo(CalcEngine.sqrt(BigDecimal("1E20"))))
    }

    // ---------------- Speicher ----------------

    @Test fun memoryPlusMinusRecallClear() {
        var s = run("10 M+ 4 M+ 3 M-")
        assertEquals(0, BigDecimal(11).compareTo(s.memory))
        assertTrue(s.memoryActive)
        s = run("MR", s)
        assertValue("11", s)
        s = run("MC", s)
        assertFalse(s.memoryActive)
        assertValue("0", run("MR", s))
    }

    @Test fun memoryPlusCompletesPendingCalculation() {
        val s = run("2 + 3 M+")
        assertEquals(0, BigDecimal(5).compareTo(s.memory))
        assertValue("5", s)
        assertNull(s.op)
        assertEquals("M+", s.tape.last().symbol)
        assertTrue(s.tape.any { it.isResult && it.value?.compareTo(BigDecimal(5)) == 0 })
    }

    @Test fun memoryRecallAsOperand() = assertValue("107", run("7 M+ AC 100 + MR ="))

    @Test fun memoryTotalOfInvoices() {
        // klassisch: mehrere Rechnungen sammeln
        val s = run("3 × 4 M+ 5 × 6 M+ MR")
        assertValue("42", s)
    }

    @Test fun memoryBecomesInactiveWhenZero() = assertFalse(run("5 M+ 5 M-").memoryActive)

    // ---------------- Bon ----------------

    @Test fun tapeRecordsCalculation() {
        val t = run("200 + 19 % ").tape
        assertEquals(3, t.size)
        assertEquals("", t[0].symbol)
        assertEquals(0, BigDecimal(200).compareTo(t[0].value))
        assertEquals("+", t[1].symbol)
        assertEquals("=", t[2].symbol)
    }

    @Test fun tapeDoesNotReprintResultWhenContinuing() {
        val t = run("2 + 3 = × 4 =").tape
        assertEquals(listOf("", "+", "=", "×", "="), t.map { it.symbol })
    }

    @Test fun takeValueFromTape() {
        val s = run("200 + 19 %")
        val pv = s.tape[1].extra!!
        val r = run("+ 2 =", CalcEngine.press(run("AC", s), Key.Take(pv)))
        assertValue("40", r)
    }

    @Test fun clearTapeKeepsCalculation() {
        val s = CalcEngine.clearTape(run("10 M+ 2 + 3"))
        assertTrue(s.tape.isEmpty())
        assertTrue(s.memoryActive)
        assertValue("5", run("=", s))
    }

    @Test fun tapeIsCapped() {
        var s = CalcState()
        repeat(CalcEngine.MAX_TAPE_LINES) { s = run("1 + 1 =", s) }
        assertEquals(CalcEngine.MAX_TAPE_LINES, s.tape.size)
    }

    @Test fun tapeTextIsAligned() {
        val text = TapeText.render(run("1200 + 19 %").tape)
        assertEquals(
            """
              1.200
            +    19 %  [228]
              -----
            = 1.428
            """.trimIndent(),
            text
        )
        assertEquals("", TapeText.render(emptyList()))
    }

    // ---------------- Papiervorschub (Ton) ----------------

    @Test fun linesPrintedDrivesPaperFeed() {
        val two = run("2")
        val plus = run("+", two)
        val a = run("3", plus)
        assertEquals(1, CalcEngine.linesPrinted(two, plus))
        assertEquals(0, CalcEngine.linesPrinted(plus, a))                   // Ziffern drucken nichts
        assertEquals(2, CalcEngine.linesPrinted(a, run("=", a)))            // "+ 3" und "= 5"
        assertEquals(0, CalcEngine.linesPrinted(a, CalcEngine.clearTape(a)))
    }

    @Test fun linesPrintedWhenTapeIsFull() {
        var s = CalcState()
        repeat(CalcEngine.MAX_TAPE_LINES) { s = run("1 + 1 =", s) }
        val next = run("1 +", s)
        assertEquals(CalcEngine.MAX_TAPE_LINES, next.tape.size)
        assertEquals(1, CalcEngine.linesPrinted(s, next))
    }

    // ---------------- Papiervorschub (Line Feed) ----------------

    @Test fun feedAppendsBlankLineWithoutTouchingCalculation() {
        val s = run("200 + 19")
        val fed = CalcEngine.feed(s)
        assertEquals(s.tape.size + 1, fed.tape.size)
        val blank = fed.tape.last()
        assertTrue(blank.isFeed)
        assertNull(blank.value)
        assertNull(blank.error)
        assertEquals("", blank.symbol)
        // Rechnung läuft unverändert weiter
        assertValue("19", fed)
        assertEquals(s.copy(tape = fed.tape), fed)
        assertValue("219", run("=", fed))
    }

    @Test fun feedSeparatesBlocksAndResultIsNotReprinted() {
        val s = CalcEngine.feed(CalcEngine.feed(run("2 + 3 =")))
        assertEquals(listOf("", "+", "=", "", ""), s.tape.map { it.symbol })
        assertEquals(2, s.tape.count { it.isFeed })
        // Weiterrechnen mit dem Ergebnis druckt die 5 nicht erneut
        val t = run("× 4 =", s).tape
        assertEquals(listOf("", "+", "=", "", "", "×", "="), t.map { it.symbol })
    }

    @Test fun feedCountsAsPrintedLineEvenWhenTapeIsFull() {
        val s = run("1 + 1 =")
        assertEquals(1, CalcEngine.linesPrinted(s, CalcEngine.feed(s)))
        var full = CalcState()
        repeat(CalcEngine.MAX_TAPE_LINES) { full = CalcEngine.feed(full) }
        val more = CalcEngine.feed(full)
        assertEquals(CalcEngine.MAX_TAPE_LINES, more.tape.size)
        assertEquals(1, CalcEngine.linesPrinted(full, more))
    }

    @Test fun feedLineIsBlankInCopiedText() {
        val text = TapeText.render(run("1 + 2 =", CalcEngine.feed(run("5 + 5 ="))).tape)
        val lines = text.lines()
        assertTrue(lines.contains(""))
        assertEquals(1, lines.count { it.isEmpty() })
        assertTrue(lines.last().startsWith("="))
    }
}
