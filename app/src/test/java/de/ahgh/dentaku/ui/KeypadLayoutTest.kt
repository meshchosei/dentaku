package de.ahgh.dentaku.ui

import de.ahgh.dentaku.engine.Key
import de.ahgh.dentaku.engine.Op
import org.junit.Assert.assertEquals
import org.junit.Test

class KeypadLayoutTest {
    private val rows = KeypadLayout.rows
    private fun labels(i: Int) = rows[i].keys.map { it.label }
    private fun key(label: String) = rows.flatMap { it.keys }.single { it.label == label }

    @Test fun sixRowsTwentyEightKeys() {
        assertEquals(6, rows.size)
        val all = rows.flatMap { it.keys }
        assertEquals(28, all.size)
        assertEquals(28, all.map { it.label }.toSet().size)
    }

    @Test fun rowContents() {
        assertEquals(listOf("MC", "MR", "M−", "M+"), labels(0))
        assertEquals(listOf("AC", "C", "⌫", "%", "÷"), labels(1))
        assertEquals(listOf("π", "7", "8", "9", "×"), labels(2))
        assertEquals(listOf("√", "4", "5", "6", "−"), labels(3))
        assertEquals(listOf("+/−", "1", "2", "3", "="), labels(4))
        assertEquals(listOf("00", "0", ",", "+"), labels(5))
    }

    @Test fun keyRowsSpanFiveColumns() {
        rows.drop(1).forEachIndexed { i, r ->
            assertEquals("Reihe ${i + 2}", KeypadLayout.COLUMNS.toFloat(), r.keys.sumOf { it.span.toDouble() }.toFloat(), 0f)
        }
        assertEquals(KeypadLayout.MEMORY_ROW_HEIGHT, rows[0].height, 0f)
    }

    @Test fun plusAndEqualsSwapped() {
        val eq = key("=")
        assertEquals(Key.Equals, eq.key)
        assertEquals(1f, eq.span, 0f)
        val plus = key("+")
        assertEquals(Key.Operator(Op.ADD), plus.key)
        assertEquals(2f, plus.span, 0f)
        assertEquals(KeyKind.EQUALS, plus.kind)   // rote Akzenttaste
    }

    @Test fun keyColors() {
        assertEquals(KeyKind.CLEAR, key("AC").kind)
        assertEquals(KeyKind.CLEAR, key("C").kind)
        listOf("÷", "×", "−").forEach { assertEquals(it, KeyKind.OP, key(it).kind) }
    }
}
