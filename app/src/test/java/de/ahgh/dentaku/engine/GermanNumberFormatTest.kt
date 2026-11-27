package de.ahgh.dentaku.engine

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class GermanNumberFormatTest {
    private fun f(s: String) = GermanNumberFormat.format(BigDecimal(s))

    @Test fun thousandsAndDecimals() {
        assertEquals("0", f("0"))
        assertEquals("999", f("999"))
        assertEquals("1.000", f("1000"))
        assertEquals("1.234.567,89", f("1234567.89"))
        assertEquals("-1.234,5", f("-1234.50"))
        assertEquals("0,05", f("0.05"))
    }

    @Test fun roundingToTenDecimals() {
        assertEquals("0,3333333333", f("0.33333333333333"))
        assertEquals("1", f("0.99999999999999"))
        assertEquals("0", f("-0.00000000001"))   // keine "-0"
    }

    @Test fun scientificForHugeValues() {
        assertEquals("999.999.999.999.999", f("999999999999999"))
        assertEquals("1E15", f("1000000000000000"))
        assertEquals("1,234567891E20", f("123456789123456789123"))
        assertEquals("-2,5E18", f("-2500000000000000000"))
    }

    @Test fun entryFormatKeepsTypedShape() {
        assertEquals("12,", GermanNumberFormat.formatEntry("12."))
        assertEquals("1.234,50", GermanNumberFormat.formatEntry("1234.50"))
        assertEquals("-0,0", GermanNumberFormat.formatEntry("-0.0"))
        assertEquals("100.000", GermanNumberFormat.formatEntry("100000"))
    }

    @Test fun parseRoundTrip() {
        assertEquals(0, BigDecimal("1234567.89").compareTo(GermanNumberFormat.parse("1.234.567,89")))
    }
}
