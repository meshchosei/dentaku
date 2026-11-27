package de.ahgh.dentaku.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class TitleFitTest {
    @Test fun spacingFillsWidthDifference() {
        val ls = TitleFit.letterSpacingPx(titleWidth = 100f, subWidth = 74f, chars = 14)
        assertEquals(2f, ls, 1e-6f)
        // sichtbare Breite = natürliche Breite + (n − 1) · Abstand = Titelbreite
        assertEquals(100f, 74f + 13 * ls, 1e-4f)
    }

    @Test fun widerSubtitleGetsNegativeSpacing() =
        assertEquals(-1f, TitleFit.letterSpacingPx(100f, 113f, 14), 1e-6f)

    @Test fun degenerateCases() {
        assertEquals(0f, TitleFit.letterSpacingPx(100f, 50f, 1), 0f)
        assertEquals(0f, TitleFit.letterSpacingPx(80f, 80f, 14), 0f)
    }

    @Test fun texts() {
        assertEquals("dentaku", TitleFit.TITLE)
        assertEquals("the calculator", TitleFit.SUBTITLE)
        assertEquals(0xFFD62828, TitleFit.SUBTITLE_RED_LIGHT)
    }

    @Test fun topBarSignetIsProportionallySmaller() {
        val d = SignetSize.Drawer
        val t = SignetSize.TopBar
        val f = SignetSize.TOP_BAR_SCALE
        assertEquals(d.logo.value * f, t.logo.value, 1e-4f)
        assertEquals(d.title.value * f, t.title.value, 1e-4f)
        assertEquals(d.subtitle.value * f, t.subtitle.value, 1e-4f)
        assertEquals(d.signetLen.value * f, t.signetLen.value, 1e-4f)
        assertEquals(d.signetBar.value * f, t.signetBar.value, 1e-4f)
        assertEquals(26f, d.title.value, 0f)
    }

    @Test fun signetGapHalvedInBothViews() {
        assertEquals(8f, SignetSize.Drawer.signetGap.value, 0f)
        assertEquals(8f * SignetSize.TOP_BAR_SCALE, SignetSize.TopBar.signetGap.value, 1e-4f)
    }

    @Test fun vfdGreen() = assertEquals(0xFF00E676, VFD_GREEN)
}
