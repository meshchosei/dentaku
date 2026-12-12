package de.ahgh.dentaku.printer

import de.ahgh.dentaku.engine.TapeLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDateTime

/** Kopf, Rechenstreifen und Fuß sind getrennte, austauschbare Bausteine. */
class ReceiptBrandingTest {
    private val now = LocalDateTime.of(2026, 12, 12, 14, 5)
    private val tape = listOf(
        TapeLine("", BigDecimal("200")),
        TapeLine("+", BigDecimal("38")),
        TapeLine("=", BigDecimal("238"), isResult = true),
    )

    /** Fester schwarzer Block mit bekannter Höhe. */
    private fun blockHeader(h: Int) = ReceiptHeader { bmp, top, _ -> bmp.fillRect(0, top, 10, h); top + h }
    private val noFooter = ReceiptFooter { bmp, top, _ -> bmp.ensureHeight(top); top }
    private val noHeader = ReceiptHeader { _, top, _ -> top }

    private fun rows(bmp: MonoBitmap, range: IntRange) = range.map { bmp.row(it).toList() }

    private fun bodyOnly(): MonoBitmap = ReceiptRenderer.render(tape, now, ReceiptBranding(noHeader, noFooter))

    @Test fun defaultBrandingMatchesExplicitBauhausParts() {
        val a = ReceiptRenderer.render(tape, now)
        val b = ReceiptRenderer.render(tape, now, ReceiptBranding(BauhausHeader(), BauhausFooter()))
        assertEquals(a.height, b.height)
        assertEquals(rows(a, 0 until a.height), rows(b, 0 until b.height))
    }

    @Test fun headerCanBeSwappedWithoutChangingBodyOrFooter() {
        val body = bodyOnly()
        val custom = ReceiptRenderer.render(tape, now, ReceiptBranding(blockHeader(40), noFooter))
        assertEquals(40 + body.height, custom.height)
        // Kopf ist genau der Block …
        assertTrue((0 until 40).all { y -> custom.row(y).count { it } == 10 })
        // … und der Rechenstreifen ist unverändert, nur verschoben
        assertEquals(rows(body, 0 until body.height), rows(custom, 40 until custom.height))
    }

    @Test fun footerCanBeSwappedWithoutChangingHeaderOrBody() {
        val withDefault = ReceiptRenderer.render(tape, now)
        val withNoFooter = ReceiptRenderer.render(tape, now, ReceiptBranding(footer = noFooter))
        val footerH = withDefault.height - withNoFooter.height
        // Standard-Fuß: Linien + Copyleft + 24 Vorschubzeilen
        assertTrue(footerH > BauhausFooter.TEAR_OFF_ROWS + 20)
        assertEquals(rows(withNoFooter, 0 until withNoFooter.height), rows(withDefault, 0 until withNoFooter.height))
    }

    @Test fun bauhausFooterOptions() {
        val bmp = MonoBitmap(384)
        val end = BauhausFooter(text = "", tearOffRows = 5).draw(bmp, 0, ReceiptInfo("", now))
        assertEquals(bmp.height, end)
        assertEquals(10 + 9 + 14 + 5, end)
        // Abschlusslinie, keine Schrift
        assertTrue(bmp.row(10).count { it } > 300)
        assertTrue((end - 5 until end).all { y -> bmp.row(y).none { it } })
    }

    @Test fun headerUsesTitleFromInfo() {
        val a = MonoBitmap(384)
        val b = MonoBitmap(384)
        val endA = BauhausHeader().draw(a, 0, ReceiptInfo(ReceiptRenderer.TITLE, now))
        val endB = BauhausHeader().draw(b, 0, ReceiptInfo(ReceiptRenderer.TEST_TITLE, now))
        assertEquals(endA, endB)
        assertFalse(rows(a, 0 until a.height) == rows(b, 0 until b.height))
        // Ohne Signet und Datum wird der Kopf kürzer
        assertTrue(BauhausHeader(showSignet = false, showDate = false).draw(MonoBitmap(384), 0, ReceiptInfo("X", now)) < endA)
    }

    @Test fun imageHeaderCentersTheGraphic() {
        val logo = MonoBitmap(100).apply { fillRect(0, 0, 100, 30) }
        val bmp = ReceiptRenderer.render(emptyList(), now, ReceiptBranding(ImageHeader(logo, padding = 4), noFooter))
        assertEquals(4 + 30 + 4, bmp.height)
        val row = bmp.row(10)
        assertEquals(100, row.count { it })
        assertTrue(row[142] && row[241] && !row[141] && !row[242])
        assertTrue(bmp.row(0).none { it })
    }

    @Test fun textHeaderPrintsAllLines() {
        val one = TextHeader(listOf("ACME")).draw(MonoBitmap(384), 0, ReceiptInfo("", now))
        val two = TextHeader(listOf("ACME", "BERLIN")).draw(MonoBitmap(384), 0, ReceiptInfo("", now))
        assertTrue(two > one)
    }
}
