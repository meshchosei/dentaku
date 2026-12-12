package de.ahgh.dentaku.printer

import de.ahgh.dentaku.engine.TapeLine
import de.ahgh.dentaku.settings.KeyValueStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDateTime

class ReceiptRendererTest {
    private val now = LocalDateTime.of(2026, 12, 12, 14, 5)

    private fun blackDots(bmp: MonoBitmap, rows: IntRange = 0 until bmp.height) =
        rows.sumOf { y -> bmp.row(y).count { it } }

    @Test fun receiptIs384WideAndEndsWith24BlankRows() {
        val bmp = ReceiptRenderer.render(ReceiptRenderer.sampleTape(), now)
        assertEquals(384, bmp.width)
        assertTrue(bmp.height > Mxw01Protocol.MIN_ROWS)
        val tail = bmp.height - BauhausFooter.TEAR_OFF_ROWS until bmp.height
        assertEquals(0, blackDots(bmp, tail))
        // direkt davor steht die Copyleft-Zeile
        assertTrue(blackDots(bmp, bmp.height - BauhausFooter.TEAR_OFF_ROWS - 3 until bmp.height - BauhausFooter.TEAR_OFF_ROWS) > 0)
    }

    @Test fun moreLinesMakeALongerReceipt() {
        val one = ReceiptRenderer.render(listOf(TapeLine("", BigDecimal.ONE)), now)
        val three = ReceiptRenderer.render(listOf(TapeLine("", BigDecimal.ONE), TapeLine("+", BigDecimal.TEN), TapeLine("=", BigDecimal("11"), isResult = true)), now)
        assertTrue(three.height > one.height)
    }

    @Test fun numbersAreRightAligned() {
        val bmp = ReceiptRenderer.render(listOf(TapeLine("", BigDecimal("8"))), now)
        val empty = ReceiptRenderer.render(emptyList(), now)
        // Die Zahlenzeile beginnt in der ersten Zeile, die sich vom leeren Bon unterscheidet
        val start = (0 until empty.height).first { y -> !bmp.row(y).contentEquals(empty.row(y)) }
        val numberRows = start until start + 28
        val xs = numberRows.flatMap { y -> bmp.row(y).withIndex().filter { it.value }.map { it.index } }
        assertTrue("Zahl gedruckt", xs.isNotEmpty())
        assertTrue("rechtsbündig: ${xs.min()}", xs.min() > 384 / 2)
    }

    @Test fun resultLineIsBolderThanInput() {
        val input = ReceiptRenderer.render(listOf(TapeLine("", BigDecimal("88"))), now)
        val result = ReceiptRenderer.render(listOf(TapeLine("=", BigDecimal("88"), isResult = true)), now)
        val base = ReceiptRenderer.render(emptyList(), now)
        val baseDots = blackDots(base)
        // „=“ ist kleiner als der Ergebnisstrich + Fettdruck zusammen
        assertTrue(blackDots(result) - baseDots > (blackDots(input) - baseDots) * 1.4)
    }

    @Test fun veryLongNumbersStayInsideThePaper() {
        val bmp = ReceiptRenderer.render(listOf(TapeLine("×", BigDecimal("123456789012345.1234567891"))), now)
        assertEquals(384, bmp.width)
        assertTrue(bmp.height > 0)
    }

    @Test fun testReceiptRenders() {
        val bmp = ReceiptRenderer.renderTest(PrintDensity.DARK, now)
        assertTrue(bmp.height > Mxw01Protocol.MIN_ROWS)
        // Lineal reicht über die volle Breite
        assertTrue((0 until bmp.height).any { y -> bmp.row(y)[0] && bmp.row(y)[383] })
    }

    @Test fun fontCoversReceiptTexts() {
        for (text in listOf(ReceiptRenderer.TITLE, ReceiptRenderer.TEST_TITLE, BauhausFooter.TEXT, "12.12.2026 · 14:05", "+−×÷=%√[]")) {
            text.codePoints().forEach { cp ->
                if (cp != ' '.code) assertTrue("Glyphe für ${String(Character.toChars(cp))}", ReceiptFont.glyph(cp).dotsOn > 0)
            }
        }
        assertEquals(7, ReceiptFont.glyph(ReceiptFont.COPYLEFT).width)
    }

    @Test fun fontScale4DrawsSeparateDots() {
        val bmp = MonoBitmap(384)
        ReceiptFont.draw(bmp, "-", 0, 0, 4)
        // Minus: Zeile 3, fünf Punkte à 3 px mit 1 px Lücke
        val row = bmp.row(12)
        assertTrue(row[0] && row[2] && !row[3] && row[4])
    }

    @Test fun printerPrefsRoundTrip() {
        val map = HashMap<String, String>()
        val store = object : KeyValueStore {
            override fun getString(key: String) = map[key]
            override fun putString(key: String, value: String?) { if (value == null) map.remove(key) else map[key] = value }
        }
        val prefs = PrinterPrefs(store)
        assertFalse(prefs.load().hasPrinter)
        assertEquals(PrintDensity.NORMAL, prefs.load().density)
        assertEquals(PrinterDriverRegistry.AUTO, prefs.load().driver)
        prefs.save(PrinterConfig("48:0F:57:AA:BB:CC", "MXW01", PrintDensity.LIGHT, Mxw01Driver.ID))
        assertEquals(PrinterConfig("48:0F:57:AA:BB:CC", "MXW01", PrintDensity.LIGHT, Mxw01Driver.ID), prefs.load())
        prefs.save(prefs.load().copy(address = null, name = null))
        assertNull(prefs.load().address)
        map[PrinterPrefs.K_ADDRESS] = "kaputt"
        map[PrinterPrefs.K_DENSITY] = "ULTRA"
        assertNull(prefs.load().address)
        assertEquals(PrintDensity.NORMAL, prefs.load().density)
    }
}
