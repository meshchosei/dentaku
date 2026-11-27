package de.ahgh.dentaku.desktop

import androidx.compose.ui.input.key.Key as UiKey
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.utf16CodePoint
import de.ahgh.dentaku.engine.Key
import de.ahgh.dentaku.engine.Op

/**
 * PC-Tastatur und Nummernblock → Rechnertasten:
 * `0–9`, `,`/`.` (Komma), `+ - * /`, `%`, `Enter`/`=` (ergibt), `Backspace` (⌫), `Delete` (C), `Escape` (AC).
 * Tastenkombinationen mit Strg/Alt/Meta bleiben dem System überlassen.
 */
object DesktopKeyMap {
    sealed interface Action {
        data class Press(val key: Key) : Action
        /** Escape: offenes Menü schließen, sonst AC. */
        data object Escape : Action
    }

    fun map(e: KeyEvent): Action? {
        if (e.isCtrlPressed || e.isAltPressed || e.isMetaPressed) return null
        val cp = e.utf16CodePoint
        return map(e.key, if (cp > 0 && cp != 0xFFFF) cp.toChar() else null)
    }

    /** Reine Zuordnung (testbar): physische Taste [key] und erzeugtes Zeichen [char]. */
    fun map(key: UiKey, char: Char?): Action? {
        when (key) {
            UiKey.Enter, UiKey.NumPadEnter, UiKey.NumPadEquals -> return Action.Press(Key.Equals)
            UiKey.Backspace -> return Action.Press(Key.Back)
            UiKey.Delete -> return Action.Press(Key.Clear)
            UiKey.Escape -> return Action.Escape
        }
        charKey(char)?.let { return Action.Press(it) }
        // Nummernblock ohne Zeichen (z. B. Layout-Eigenheiten)
        return when (key) {
            UiKey.NumPad0 -> Key.Digit(0); UiKey.NumPad1 -> Key.Digit(1); UiKey.NumPad2 -> Key.Digit(2)
            UiKey.NumPad3 -> Key.Digit(3); UiKey.NumPad4 -> Key.Digit(4); UiKey.NumPad5 -> Key.Digit(5)
            UiKey.NumPad6 -> Key.Digit(6); UiKey.NumPad7 -> Key.Digit(7); UiKey.NumPad8 -> Key.Digit(8)
            UiKey.NumPad9 -> Key.Digit(9)
            UiKey.NumPadDot, UiKey.NumPadComma -> Key.Comma
            UiKey.NumPadAdd -> Key.Operator(Op.ADD)
            UiKey.NumPadSubtract -> Key.Operator(Op.SUB)
            UiKey.NumPadMultiply -> Key.Operator(Op.MUL)
            UiKey.NumPadDivide -> Key.Operator(Op.DIV)
            else -> null
        }?.let { Action.Press(it) }
    }

    private fun charKey(c: Char?): Key? = when (c) {
        null -> null
        in '0'..'9' -> Key.Digit(c - '0')
        ',', '.' -> Key.Comma
        '+' -> Key.Operator(Op.ADD)
        '-', '−' -> Key.Operator(Op.SUB)
        '*', 'x', 'X', '×' -> Key.Operator(Op.MUL)
        '/', ':', '÷' -> Key.Operator(Op.DIV)
        '%' -> Key.Percent
        '=' -> Key.Equals
        else -> null
    }
}
