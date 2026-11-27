package de.ahgh.dentaku.ui

import de.ahgh.dentaku.settings.PaletteId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BrailleLogoTest {
    @Test fun nineDotsInThreeByThreeGrid() {
        val d = BrailleLogoSpec.dots
        assertEquals(9, d.size)
        assertEquals(9, d.map { it.first to it.second }.toSet().size)
        assertEquals(setOf(0, 1, 2), d.map { it.first }.toSet())
        assertEquals(setOf(0, 1, 2), d.map { it.second }.toSet())
        assertEquals(0xFF121212, BrailleLogoSpec.BACKGROUND)
    }

    @Test fun exactColorScheme() {
        // linke Spalte: Gelb, Grau, Grau
        assertEquals(0xFFF2B705, BrailleLogoSpec.dotColor(0, 0))
        assertEquals(0xFF3A3A3A, BrailleLogoSpec.dotColor(0, 1))
        assertEquals(0xFF3A3A3A, BrailleLogoSpec.dotColor(0, 2))
        // mittlere Spalte: alles Grau
        (0..2).forEach { assertEquals(0xFF3A3A3A, BrailleLogoSpec.dotColor(1, it)) }
        // rechte Spalte: Blau, Blau, Rot
        assertEquals(0xFF1D5BA6, BrailleLogoSpec.dotColor(2, 0))
        assertEquals(0xFF1D5BA6, BrailleLogoSpec.dotColor(2, 1))
        assertEquals(0xFFD62828, BrailleLogoSpec.dotColor(2, 2))
        assertEquals(5, BrailleLogoSpec.dots.count { it.third == BrailleLogoSpec.GREY })
    }

    @Test fun smallerAiryDots() {
        val c = BrailleLogoSpec.CENTERS
        val r = BrailleLogoSpec.RADIUS
        // 15–20 % kleiner als der bisherige Radius 0,11
        assertTrue(r in 0.11f * 0.80f..0.11f * 0.85f)
        // Lücke zwischen Nachbarpunkten größer als vorher (0,04) und alles innerhalb der Fläche
        assertTrue(c[1] - c[0] - 2 * r > 0.04f)
        assertTrue(c.first() - r > 0f && c.last() + r < 1f)
    }

    @Test fun palettesDifferInLightAndDark() {
        PaletteId.entries.forEach { assertNotEquals(it.name, paletteFor(it, false), paletteFor(it, true)) }
        assertEquals(4, PaletteId.entries.map { paletteFor(it, false) }.toSet().size)
        assertEquals(LightPalette, paletteFor(PaletteId.BAUHAUS_CLASSIC, false))
    }
}
