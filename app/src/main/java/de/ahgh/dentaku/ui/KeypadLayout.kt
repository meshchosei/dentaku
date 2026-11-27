package de.ahgh.dentaku.ui

import de.ahgh.dentaku.engine.Key
import de.ahgh.dentaku.engine.Op

/** Farbgruppe einer Taste; EQUALS = rote Akzenttaste (hier: das breite `+`). */
enum class KeyKind { DIGIT, FUNC, MEM, OP, EQUALS, CLEAR }

/** Eine Taste; [span] = Breite in Tastenspalten (`+` unten rechts ist 2 Spalten breit). */
data class KeySpec(val label: String, val kind: KeyKind, val key: Key, val desc: String, val span: Float = 1f)

/** Eine Tastenreihe; [height] = relative Höhe (die Speicherreihe ist schmaler). */
data class KeyRowSpec(val keys: List<KeySpec>, val height: Float = 1f)

/**
 * Gleichmäßiges 5-Spalten-Tastenfeld (zeilenweise):
 *
 * ```
 * MC   MR   M−   M+            (schmale Speicherreihe, 4 Tasten)
 * AC   C    ⌫    %    ÷
 * π    7    8    9    ×
 * √    4    5    6    −
 * +/−  1    2    3    =
 * 00   0    ,    [   +   ]     (+ zwei Spalten breit, rot)
 * ```
 */
object KeypadLayout {
    const val COLUMNS = 5
    const val MEMORY_ROW_HEIGHT = 0.62f

    private fun d(n: Int) = KeySpec(n.toString(), KeyKind.DIGIT, Key.Digit(n), n.toString())

    val rows: List<KeyRowSpec> = listOf(
        KeyRowSpec(
            listOf(
                KeySpec("MC", KeyKind.MEM, Key.MemClear, "Speicher löschen"),
                KeySpec("MR", KeyKind.MEM, Key.MemRecall, "Speicher abrufen"),
                KeySpec("M−", KeyKind.MEM, Key.MemMinus, "Speicher minus"),
                KeySpec("M+", KeyKind.MEM, Key.MemPlus, "Speicher plus"),
            ),
            height = MEMORY_ROW_HEIGHT
        ),
        KeyRowSpec(listOf(
            KeySpec("AC", KeyKind.CLEAR, Key.AllClear, "Alles löschen"),
            KeySpec("C", KeyKind.CLEAR, Key.Clear, "Eingabe löschen"),
            KeySpec("⌫", KeyKind.FUNC, Key.Back, "Rücktaste"),
            KeySpec("%", KeyKind.FUNC, Key.Percent, "Prozent"),
            KeySpec("÷", KeyKind.OP, Key.Operator(Op.DIV), "geteilt durch"),
        )),
        KeyRowSpec(listOf(
            KeySpec("π", KeyKind.FUNC, Key.Pi, "Pi"), d(7), d(8), d(9),
            KeySpec("×", KeyKind.OP, Key.Operator(Op.MUL), "mal"),
        )),
        KeyRowSpec(listOf(
            KeySpec("√", KeyKind.FUNC, Key.Sqrt, "Wurzel"), d(4), d(5), d(6),
            KeySpec("−", KeyKind.OP, Key.Operator(Op.SUB), "minus"),
        )),
        KeyRowSpec(listOf(
            KeySpec("+/−", KeyKind.FUNC, Key.Sign, "Vorzeichen wechseln"), d(1), d(2), d(3),
            KeySpec("=", KeyKind.OP, Key.Equals, "ergibt"),
        )),
        KeyRowSpec(listOf(
            KeySpec("00", KeyKind.DIGIT, Key.DoubleZero, "Null Null"), d(0),
            KeySpec(",", KeyKind.DIGIT, Key.Comma, "Komma"),
            KeySpec("+", KeyKind.EQUALS, Key.Operator(Op.ADD), "plus", span = 2f),
        )),
    )
}
