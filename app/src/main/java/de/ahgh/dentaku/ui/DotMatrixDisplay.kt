package de.ahgh.dentaku.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.math.min

/**
 * Zeichnet [text] als 5×7-Punktmatrix, rechtsbündig und vertikal zentriert. Die Punktgröße passt sich
 * automatisch an, sodass auch lange Zahlen (bis 15 Stellen mit Trennzeichen) vollständig hineinpassen.
 * Inaktive Punkte jeder Zeichenposition werden in [offColor] dezent mitgezeichnet (Hardware-Look).
 *
 * @param minCells Mindestanzahl voller Zeichenpositionen (bestimmt die maximale Zeichengröße).
 */
@Composable
fun DotMatrixText(
    text: String,
    onColor: Color,
    offColor: Color,
    modifier: Modifier = Modifier,
    minCells: Int = 1,
) {
    val glyphs = remember(text, minCells) { DotMatrixFont.layout(text, minCells) }
    Canvas(modifier) {
        val cols = DotMatrixFont.columns(glyphs)
        if (cols == 0) return@Canvas
        val pitch = min(size.height / DotMatrixFont.ROWS, size.width / cols)
        val radius = pitch * 0.40f
        val glow = onColor.copy(alpha = onColor.alpha * 0.18f)
        val top = (size.height - pitch * DotMatrixFont.ROWS) / 2f
        var x = size.width - cols * pitch
        for (glyph in glyphs) {
            for (c in 0 until glyph.width) {
                val cx = x + (c + 0.5f) * pitch
                for (r in 0 until DotMatrixFont.ROWS) {
                    val center = Offset(cx, top + (r + 0.5f) * pitch)
                    if (glyph.isOn(c, r)) {
                        drawCircle(glow, radius * 1.45f, center)   // leichter Leuchtschein
                        drawCircle(onColor, radius, center)
                    } else {
                        drawCircle(offColor, radius, center)
                    }
                }
            }
            x += (glyph.width + DotMatrixFont.SPACING) * pitch
        }
    }
}
