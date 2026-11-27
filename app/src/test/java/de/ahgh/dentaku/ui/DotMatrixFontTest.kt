package de.ahgh.dentaku.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class DotMatrixFontTest {
    private val requiredChars = "0123456789,.−-Ero +×÷M"

    @Test fun allRequiredCharactersHaveGlyphs() {
        requiredChars.forEach { assertTrue("Zeichen '$it'", it in DotMatrixFont.supported) }
    }

    @Test fun everyGlyphIsSevenRowsOfUniformWidth() {
        DotMatrixFont.supported.forEach { c ->
            val g = DotMatrixFont.glyph(c)
            assertEquals("Zeilen '$c'", DotMatrixFont.ROWS, g.rows.size)
            assertTrue("Breite '$c'", g.rows.all { it.length == g.width })
            assertTrue("nur 0/1 in '$c'", g.rows.all { r -> r.all { it == '0' || it == '1' } })
        }
    }

    @Test fun digitsAndSymbolsAreFiveWideSeparatorsNarrow() {
        "0123456789−-+×÷EroM ".forEach { assertEquals("'$it'", 5, DotMatrixFont.glyph(it).width) }
        assertEquals(2, DotMatrixFont.glyph(',').width)
        assertEquals(2, DotMatrixFont.glyph('.').width)
    }

    @Test fun glyphsAreDistinctAndVisible() {
        val visible = DotMatrixFont.supported.filter { it != ' ' && it != '-' && it != '−' }
        val shapes = visible.map { DotMatrixFont.glyph(it).rows }
        assertEquals(shapes.size, shapes.toSet().size)
        visible.forEach { assertTrue("'$it' leuchtet", DotMatrixFont.glyph(it).dotsOn > 0) }
        assertEquals(0, DotMatrixFont.glyph(' ').dotsOn)
    }

    @Test fun concreteBitmaps() {
        val one = DotMatrixFont.glyph('1')
        assertEquals(listOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"), one.rows)
        assertTrue(one.isOn(2, 0)); assertTrue(!one.isOn(0, 0))
        // Minus: genau die mittlere Zeile
        val minus = DotMatrixFont.glyph('−')
        assertEquals(5, minus.dotsOn)
        assertTrue((0 until 5).all { minus.isOn(it, 3) })
        assertSame(DotMatrixFont.glyph('-'), minus)
        // Punkt sitzt unten
        assertTrue(DotMatrixFont.glyph('.').isOn(0, 6))
    }

    @Test fun unknownCharacterIsBlank() = assertSame(DotMatrixFont.BLANK, DotMatrixFont.glyph('#'))

    @Test fun displayTextsAreFullySupported() {
        listOf("-1.234.567,89", "0,3333333333", "1,234567891E20", "Fehler", "Error", "123.456.789.012.345").forEach { t ->
            t.forEach { assertTrue("'$it' in $t", it in DotMatrixFont.supported) }
        }
    }

    @Test fun layoutPadsToMinimumCellsRightAligned() {
        val l = DotMatrixFont.layout("12,5", minCells = 10)
        // 3 volle Ziffern + Komma -> 7 Leerstellen davor
        assertEquals(11, l.size)
        assertTrue(l.take(7).all { it === DotMatrixFont.BLANK })
        assertSame(DotMatrixFont.glyph('5'), l.last())
        assertEquals(10 * 5 + 2 + 10 * DotMatrixFont.SPACING, DotMatrixFont.columns(l))
    }

    @Test fun longNumbersAreNotPadded() {
        val text = "123.456.789.012.345"
        val l = DotMatrixFont.layout(text, minCells = 10)
        assertEquals(text.length, l.size)
        assertEquals(15 * 5 + 4 * 2 + 18, DotMatrixFont.columns(l))
        assertEquals(0, DotMatrixFont.columns(emptyList()))
    }
}
