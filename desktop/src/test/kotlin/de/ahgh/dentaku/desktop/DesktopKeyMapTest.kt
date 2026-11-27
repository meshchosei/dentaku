package de.ahgh.dentaku.desktop

import androidx.compose.ui.input.key.Key as UiKey
import de.ahgh.dentaku.desktop.DesktopKeyMap.Action
import de.ahgh.dentaku.engine.Key
import de.ahgh.dentaku.engine.Op
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DesktopKeyMapTest {
    private fun press(k: Key) = Action.Press(k)

    @Test fun digitsFromMainRowAndNumpad() {
        (0..9).forEach { assertEquals(press(Key.Digit(it)), DesktopKeyMap.map(UiKey.Unknown, '0' + it)) }
        assertEquals(press(Key.Digit(7)), DesktopKeyMap.map(UiKey.NumPad7, '7'))
        assertEquals(press(Key.Digit(7)), DesktopKeyMap.map(UiKey.NumPad7, null))   // ohne Zeichen
    }

    @Test fun commaAndPointBothMeanDecimalComma() {
        assertEquals(press(Key.Comma), DesktopKeyMap.map(UiKey.Comma, ','))
        assertEquals(press(Key.Comma), DesktopKeyMap.map(UiKey.Period, '.'))
        assertEquals(press(Key.Comma), DesktopKeyMap.map(UiKey.NumPadDot, null))
    }

    @Test fun operators() {
        assertEquals(press(Key.Operator(Op.ADD)), DesktopKeyMap.map(UiKey.Plus, '+'))
        assertEquals(press(Key.Operator(Op.SUB)), DesktopKeyMap.map(UiKey.Minus, '-'))
        assertEquals(press(Key.Operator(Op.MUL)), DesktopKeyMap.map(UiKey.NumPadMultiply, '*'))
        assertEquals(press(Key.Operator(Op.DIV)), DesktopKeyMap.map(UiKey.NumPadDivide, '/'))
        assertEquals(press(Key.Operator(Op.ADD)), DesktopKeyMap.map(UiKey.NumPadAdd, null))
        assertEquals(press(Key.Percent), DesktopKeyMap.map(UiKey.Five, '%'))
    }

    @Test fun controlKeys() {
        assertEquals(press(Key.Equals), DesktopKeyMap.map(UiKey.Enter, '\n'))
        assertEquals(press(Key.Equals), DesktopKeyMap.map(UiKey.NumPadEnter, null))
        assertEquals(press(Key.Equals), DesktopKeyMap.map(UiKey.Equals, '='))
        assertEquals(press(Key.Back), DesktopKeyMap.map(UiKey.Backspace, '\b'))
        assertEquals(press(Key.Clear), DesktopKeyMap.map(UiKey.Delete, null))
        assertEquals(Action.Escape, DesktopKeyMap.map(UiKey.Escape, null))
    }

    @Test fun otherKeysAreIgnored() {
        assertNull(DesktopKeyMap.map(UiKey.A, 'a'))
        assertNull(DesktopKeyMap.map(UiKey.Spacebar, ' '))
        assertNull(DesktopKeyMap.map(UiKey.F1, null))
    }
}
