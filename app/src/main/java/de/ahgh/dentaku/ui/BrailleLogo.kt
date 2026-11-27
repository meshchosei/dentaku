package de.ahgh.dentaku.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color

/**
 * Punkt-Logo von dentaku: 3 Spalten × 3 Zeilen (9 Punkte) auf tiefem Anthrazit.
 * Links oben Gelb; rechte Spalte oben + Mitte Blau, unten Rot; alle übrigen fünf Punkte Dunkelgrau.
 */
object BrailleLogoSpec {
    const val BACKGROUND = 0xFF121212
    const val YELLOW = 0xFFF2B705
    const val BLUE = 0xFF1D5BA6
    const val RED = 0xFFD62828
    const val GREY = 0xFF3A3A3A

    const val COLS = 3
    const val ROWS = 3

    /** Mittelpunkte (Anteil der Kantenlänge) und Radius – rund 18 % kleiner als beim 2×3-Logo, luftiger Abstand. */
    val CENTERS = floatArrayOf(0.25f, 0.50f, 0.75f)
    const val RADIUS = 0.09f

    /** Farbe des Punkts in Spalte [col] (0 = links) und Zeile [row] (0 = oben). */
    fun dotColor(col: Int, row: Int): Long = when (col to row) {
        0 to 0 -> YELLOW
        2 to 0, 2 to 1 -> BLUE
        2 to 2 -> RED
        else -> GREY
    }

    val dots: List<Triple<Int, Int, Long>> = (0 until ROWS).flatMap { r -> (0 until COLS).map { c -> Triple(c, r, dotColor(c, r)) } }
}

/** Compose-Logo: nur die 9 Punkte, transparent auf dem jeweiligen Hintergrund (das Launcher-Icon behält Anthrazit). */
@Composable
fun BrailleLogo(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val s = size.minDimension
        val left = (size.width - s) / 2f
        val top = (size.height - s) / 2f
        val r = s * BrailleLogoSpec.RADIUS
        val pos = BrailleLogoSpec.CENTERS
        BrailleLogoSpec.dots.forEach { (c, row, color) ->
            drawCircle(Color(color), r, Offset(left + pos[c] * s, top + pos[row] * s))
        }
    }
}
