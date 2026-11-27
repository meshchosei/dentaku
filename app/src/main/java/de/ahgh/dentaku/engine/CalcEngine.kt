package de.ahgh.dentaku.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** Rundungsart der Tischrechner-Einstellung. */
enum class Rounding(val label: String, val mode: RoundingMode) {
    /** 5/4 – kaufmännisch */
    HALF_UP("5/4", RoundingMode.HALF_UP),
    /** ↑ – aufrunden (vom Nullpunkt weg, auch bei negativen Zahlen) */
    UP("↑", RoundingMode.UP),
    /** ↓ – abrunden (zum Nullpunkt hin, auch bei negativen Zahlen) */
    DOWN("↓", RoundingMode.DOWN),
}

/**
 * Nachkommastellen-/Rundungs-Einstellung. [decimals] `null` = **F** (Fließkomma, volle Genauigkeit wie bisher;
 * die Rundungsart wirkt dann nicht). Sonst werden Ergebnisse auf [decimals] Stellen gerundet, mit diesem Wert
 * wird weitergerechnet, und Display und Bon zeigen genau so viele Stellen.
 */
data class NumberMode(val decimals: Int? = null, val rounding: Rounding = Rounding.HALF_UP) {
    init { require(decimals == null || decimals in 0..GermanNumberFormat.MAX_DECIMALS) }

    val isFloating: Boolean get() = decimals == null

    /** Ergebnis runden (bei F unverändert). */
    fun round(v: BigDecimal): BigDecimal = decimals?.let { v.setScale(it, rounding.mode) } ?: v

    /** Für die Formatierung: `null` bei F (bisheriges Format), sonst dieser Modus. */
    fun fixedOrNull(): NumberMode? = if (isFloating) null else this

    companion object {
        /** Wählbare Nachkommastellen im Menü: F, 0, 2, 3, 4. */
        val DECIMAL_CHOICES: List<Int?> = listOf(null, 0, 2, 3, 4)
    }
}

/** Grundrechenarten mit ihrem Bon-Symbol. */
enum class Op(val symbol: String) { ADD("+"), SUB("−"), MUL("×"), DIV("÷") }

/** Eine Zeile auf dem Papierbon. */
data class TapeLine(
    /** Linke Spalte: `+`, `−`, `×`, `÷`, `=`, `√`, `M+`, `M−` oder leer (erster Wert). */
    val symbol: String,
    /** Der gedruckte Wert (volle Genauigkeit, antippbar); `null` bei einer Fehlerzeile. */
    val value: BigDecimal?,
    /** `%`-Zeile (Tischrechner-Prozentrechnung). */
    val percent: Boolean = false,
    /** Zusatzwert in eckigen Klammern, z. B. der Prozentbetrag `[38]` oder das Wurzelergebnis. */
    val extra: BigDecimal? = null,
    /** Ergebniszeile (`=`), wird hervorgehoben. */
    val isResult: Boolean = false,
    /** Fehlertext statt Wert, z. B. bei Division durch null. */
    val error: String? = null,
    /** Leerzeile durch Papiervorschub (Line Feed) – trennt Rechnungsblöcke optisch. */
    val isFeed: Boolean = false,
    /** Feste Nachkommastellen für [value] (berechnete Werte bei fester Einstellung); `null` = wie getippt/F. */
    val valueMode: NumberMode? = null,
    /** Feste Nachkommastellen für [extra]. */
    val extraMode: NumberMode? = null,
) {
    companion object {
        /** Eine Papiervorschub-Leerzeile (jeweils eigene Instanz, damit jede Zeile als „neu gedruckt“ zählt). */
        fun feed(): TapeLine = TapeLine("", null, isFeed = true)
    }
}

/** Tasten des Rechners. */
sealed interface Key {
    data class Digit(val d: Int) : Key { init { require(d in 0..9) } }
    data object DoubleZero : Key
    data object Comma : Key
    data class Operator(val op: Op) : Key
    data object Equals : Key
    data object Percent : Key
    data object Sign : Key
    data object Back : Key
    /** C: aktuelle Eingabe löschen. */
    data object Clear : Key
    /** AC: Rechnung komplett löschen (Speicher und Bon bleiben erhalten). */
    data object AllClear : Key
    data object Pi : Key
    data object Sqrt : Key
    data object MemClear : Key
    data object MemRecall : Key
    data object MemPlus : Key
    data object MemMinus : Key
    /** Wert vom Bon übernehmen (Antippen einer Zahl). */
    data class Take(val value: BigDecimal) : Key
}

/** Aktuelle Eingabe: getippt (Rohtext mit `.` als Dezimalpunkt) oder übernommen (π, √, MR, Bon). */
sealed interface Entry {
    val value: BigDecimal
    data class Typed(val raw: String) : Entry {
        override val value: BigDecimal get() = BigDecimal(if (raw.endsWith(".")) raw.dropLast(1) else raw)
    }
    data class Value(override val value: BigDecimal) : Entry
}

data class CalcState(
    /** Linker Operand bei laufender Kettenrechnung. */
    val acc: BigDecimal? = null,
    /** Ausstehende Rechenart. */
    val op: Op? = null,
    /** Aktuelle Eingabe; `null` = es wird [shown] angezeigt (Zwischen-/Endergebnis). */
    val entry: Entry? = null,
    val shown: BigDecimal = BigDecimal.ZERO,
    val memory: BigDecimal = BigDecimal.ZERO,
    val tape: List<TapeLine> = emptyList(),
    val error: String? = null,
    /** Der angezeigte Wert steht schon als Ergebnis auf dem Bon (nicht erneut drucken). */
    val fromResult: Boolean = false,
    /** Nachkommastellen/Rundung (Menü). */
    val mode: NumberMode = NumberMode(),
) {
    /** Wert, mit dem die nächste Operation rechnet. */
    val currentValue: BigDecimal get() = entry?.value ?: shown

    val memoryActive: Boolean get() = memory.signum() != 0

    /** Anzeige im deutschen Format. */
    val displayText: String
        get() = error ?: when (val e = entry) {
            is Entry.Typed -> GermanNumberFormat.formatEntry(e.raw)
            is Entry.Value -> GermanNumberFormat.format(e.value, mode.fixedOrNull())
            null -> GermanNumberFormat.format(shown, mode.fixedOrNull())
        }
}

/**
 * Rechenwerk eines klassischen Tischrechners (Kettenrechnung von links nach rechts, kein Punkt-vor-Strich),
 * rein funktional: [press] liefert aus Zustand + Taste den neuen Zustand.
 */
object CalcEngine {
    /** Interne Genauigkeit (34 signifikante Stellen, wie IEEE decimal128). */
    val MC: MathContext = MathContext.DECIMAL128
    const val MAX_DIGITS = 15
    const val MAX_TAPE_LINES = 2000
    const val ERROR_TEXT = "Fehler"
    val PI: BigDecimal = BigDecimal("3.141592653589793238462643383279503")
    private val HUNDRED = BigDecimal(100)
    private val TWO = BigDecimal(2)

    fun press(s: CalcState, key: Key): CalcState {
        if (s.error != null) {
            return when (key) {
                Key.Clear, Key.AllClear -> allClear(s)
                is Key.Digit, Key.DoubleZero, Key.Comma, Key.Pi, Key.MemRecall, is Key.Take -> press(allClear(s), key)
                Key.MemClear -> s.copy(memory = BigDecimal.ZERO)
                else -> s
            }
        }
        return when (key) {
            is Key.Digit -> typeDigits(s, key.d.toString())
            Key.DoubleZero -> typeDigits(s, "00")
            Key.Comma -> typeComma(s)
            is Key.Operator -> operator(s, key.op)
            Key.Equals -> equals(s)
            Key.Percent -> percent(s)
            Key.Sign -> sign(s)
            Key.Back -> back(s)
            Key.Clear -> s.copy(entry = Entry.Typed("0"), fromResult = false)
            Key.AllClear -> allClear(s)
            Key.Pi -> s.copy(entry = Entry.Value(PI), fromResult = false)
            Key.Sqrt -> sqrt(s)
            Key.MemClear -> s.copy(memory = BigDecimal.ZERO)
            Key.MemRecall -> s.copy(entry = Entry.Value(s.memory), fromResult = false)
            Key.MemPlus -> memory(s, plus = true)
            Key.MemMinus -> memory(s, plus = false)
            is Key.Take -> s.copy(entry = Entry.Value(key.value), fromResult = false)
        }
    }

    fun pressAll(s: CalcState, keys: List<Key>): CalcState = keys.fold(s) { acc, k -> press(acc, k) }

    /** Anzahl neu gedruckter Bon-Zeilen zwischen zwei Zuständen (für den Papiervorschub-Ton). */
    fun linesPrinted(before: CalcState, after: CalcState): Int = when {
        after.tape === before.tape || after.tape.isEmpty() -> 0
        after.tape.size > before.tape.size -> after.tape.size - before.tape.size
        after.tape.last() !== before.tape.lastOrNull() -> 1   // Bon voll: älteste Zeilen fallen heraus
        else -> 0
    }

    /**
     * Papiervorschub: hängt eine Leerzeile an den Bon an. Die laufende Rechnung, Anzeige und Speicher bleiben
     * unberührt (auch [CalcState.fromResult], damit ein Ergebnis danach nicht erneut gedruckt wird).
     */
    fun feed(s: CalcState): CalcState = s.copy(tape = print(s, TapeLine.feed()))

    /** Bon leeren – die laufende Rechnung und der Speicher bleiben unberührt. */
    fun clearTape(s: CalcState): CalcState = s.copy(tape = emptyList(), fromResult = false)

    // ---------------- Eingabe ----------------

    private fun typeDigits(s: CalcState, digits: String): CalcState {
        var raw = (s.entry as? Entry.Typed)?.raw ?: "0"
        for (c in digits) {
            if (raw.count { it.isDigit() } >= MAX_DIGITS) break
            raw = when (raw) {
                "0" -> c.toString()
                "-0" -> "-$c"
                else -> raw + c
            }
        }
        return s.copy(entry = Entry.Typed(raw), fromResult = false)
    }

    private fun typeComma(s: CalcState): CalcState {
        val raw = (s.entry as? Entry.Typed)?.raw ?: "0"
        return if (raw.contains('.')) s else s.copy(entry = Entry.Typed("$raw."), fromResult = false)
    }

    private fun sign(s: CalcState): CalcState = when (val e = s.entry) {
        is Entry.Typed -> s.copy(entry = Entry.Typed(if (e.raw.startsWith("-")) e.raw.substring(1) else "-" + e.raw))
        is Entry.Value -> s.copy(entry = Entry.Value(e.value.negate()))
        null -> s.copy(entry = Entry.Value(s.shown.negate()), fromResult = false)
    }

    private fun back(s: CalcState): CalcState {
        val e = s.entry as? Entry.Typed ?: return s
        val raw = e.raw.dropLast(1).let { if (it.isEmpty() || it == "-") "0" else it }
        return s.copy(entry = Entry.Typed(raw))
    }

    private fun allClear(s: CalcState) = CalcState(memory = s.memory, tape = s.tape, mode = s.mode)

    /** Nachkommastellen/Rundung ändern – gilt für alle folgenden Ergebnisse (bereits Gedrucktes bleibt). */
    fun setMode(s: CalcState, mode: NumberMode): CalcState = s.copy(mode = mode)

    // ---------------- Rechnen ----------------

    private fun apply(a: BigDecimal, op: Op, b: BigDecimal): BigDecimal? = when (op) {
        Op.ADD -> a.add(b, MC)
        Op.SUB -> a.subtract(b, MC)
        Op.MUL -> a.multiply(b, MC)
        Op.DIV -> if (b.signum() == 0) null else a.divide(b, MC)
    }

    private fun print(s: CalcState, vararg lines: TapeLine): List<TapeLine> =
        (s.tape + lines).let { if (it.size > MAX_TAPE_LINES) it.takeLast(MAX_TAPE_LINES) else it }

    private fun fail(s: CalcState, vararg lines: TapeLine): CalcState =
        CalcState(memory = s.memory, tape = print(s, *lines, TapeLine("=", null, isResult = true, error = ERROR_TEXT)), error = ERROR_TEXT, mode = s.mode)

    /** Druckformat eines Operanden: getippte Zahlen wie getippt, berechnete/abgerufene mit fester Stellenzahl. */
    private fun operandMode(s: CalcState): NumberMode? = if (s.entry is Entry.Typed) null else s.mode.fixedOrNull()

    private fun operator(s: CalcState, newOp: Op): CalcState {
        val v = s.entry?.value
        if (s.op != null && s.acc != null) {
            if (v == null) return s.copy(op = newOp)                 // nur Rechenart gewechselt
            val line = TapeLine(s.op.symbol, v, valueMode = operandMode(s))
            val r = s.mode.round(apply(s.acc, s.op, v) ?: return fail(s, line))   // Zwischenergebnis gerundet
            return s.copy(acc = r, op = newOp, entry = null, shown = r, tape = print(s, line), fromResult = false)
        }
        val start = v ?: s.shown
        val tape = if (v != null || !s.fromResult) print(s, TapeLine("", start, valueMode = operandMode(s))) else s.tape
        return s.copy(acc = start, op = newOp, entry = null, shown = start, tape = tape, fromResult = false)
    }

    /** Endergebnis: nach Einstellung gerundet, gedruckt und angezeigt; mit dem gerundeten Wert wird weitergerechnet. */
    private fun result(s: CalcState, raw: BigDecimal, vararg lines: TapeLine): CalcState {
        val r = s.mode.round(raw)
        val line = TapeLine("=", r, isResult = true, valueMode = s.mode.fixedOrNull())
        return s.copy(acc = null, op = null, entry = null, shown = r, tape = print(s, *lines, line), fromResult = true)
    }

    private fun equals(s: CalcState): CalcState {
        if (s.op != null && s.acc != null) {
            val v = s.currentValue
            val line = TapeLine(s.op.symbol, v, valueMode = operandMode(s))
            val r = apply(s.acc, s.op, v) ?: return fail(s, line)
            return result(s, r, line)
        }
        val e = s.entry ?: return s
        return result(s, e.value)
    }

    /**
     * Tischrechner-Prozent: `200 + 19 %` = 238 (Aufschlag), `200 − 15 %` = 170 (Abschlag),
     * `200 × 15 %` = 30 (Anteil), `30 ÷ 15 %` = 200 (Grundwert). Ohne Rechenart: Wert / 100.
     */
    private fun percent(s: CalcState): CalcState {
        val p = s.currentValue
        val acc = s.acc
        val op = s.op
        if (op == null || acc == null) return s.copy(entry = Entry.Value(p.divide(HUNDRED, MC)), fromResult = false)
        return when (op) {
            Op.ADD, Op.SUB -> {
                val pv = s.mode.round(acc.multiply(p, MC).divide(HUNDRED, MC))   // Prozentbetrag gerundet
                val r = if (op == Op.ADD) acc.add(pv, MC) else acc.subtract(pv, MC)
                result(s, r, TapeLine(op.symbol, p, percent = true, extra = pv, valueMode = operandMode(s), extraMode = s.mode.fixedOrNull()))
            }
            Op.MUL -> result(s, acc.multiply(p, MC).divide(HUNDRED, MC), TapeLine(op.symbol, p, percent = true, valueMode = operandMode(s)))
            Op.DIV -> {
                val line = TapeLine(op.symbol, p, percent = true, valueMode = operandMode(s))
                if (p.signum() == 0) fail(s, line) else result(s, acc.divide(p, MC).multiply(HUNDRED, MC), line)
            }
        }
    }

    private fun sqrt(s: CalcState): CalcState {
        val v = s.currentValue
        if (v.signum() < 0) return fail(s, TapeLine("√", v, valueMode = operandMode(s)))
        val r = s.mode.round(sqrt(v))
        val line = TapeLine("√", v, extra = r, valueMode = operandMode(s), extraMode = s.mode.fixedOrNull())
        return s.copy(entry = Entry.Value(r), tape = print(s, line), fromResult = false)
    }

    /** Quadratwurzel per Newton-Verfahren (BigDecimal.sqrt gibt es auf Android < 33 nicht). */
    fun sqrt(v: BigDecimal): BigDecimal {
        require(v.signum() >= 0)
        if (v.signum() == 0) return BigDecimal.ZERO
        val d = v.toDouble()
        var x = if (d.isFinite() && d > 0) BigDecimal(Math.sqrt(d)) else v.divide(TWO, MC)
        repeat(100) {
            val next = x.add(v.divide(x, MC), MC).divide(TWO, MC)
            if (next.compareTo(x) == 0) return next.stripTrailingZeros()
            x = next
        }
        return x.round(MC).stripTrailingZeros()
    }

    /** M+ / M−: schließt eine offene Rechnung erst ab (wie „=“), dann wird der Anzeigewert addiert/abgezogen. */
    private fun memory(s: CalcState, plus: Boolean): CalcState {
        val base = if (s.op != null && s.acc != null) equals(s) else s
        if (base.error != null) return base
        val v = base.currentValue
        val mem = if (plus) base.memory.add(v, MC) else base.memory.subtract(v, MC)
        return base.copy(
            memory = mem, entry = null, shown = v, acc = null, op = null,
            tape = print(base, TapeLine(if (plus) "M+" else "M−", v, valueMode = operandMode(base))), fromResult = true
        )
    }
}

/** Bon als sauberer, ausgerichteter Text (für die Zwischenablage). */
object TapeText {
    fun lineParts(l: TapeLine): Triple<String, String, String> {
        val num = l.error ?: l.value?.let { GermanNumberFormat.format(it, l.valueMode) } ?: ""
        val suffix = buildString {
            if (l.percent) append(" %")
            l.extra?.let { append("  [").append(GermanNumberFormat.format(it, l.extraMode)).append(']') }
        }
        return Triple(l.symbol, num, suffix)
    }

    fun render(tape: List<TapeLine>): String {
        if (tape.isEmpty()) return ""
        val parts = tape.map { lineParts(it) }
        val symW = parts.maxOf { it.first.length }.coerceAtLeast(1)
        val numW = parts.maxOf { it.second.length }
        return buildString {
            tape.forEachIndexed { i, l ->
                val (sym, num, suffix) = parts[i]
                if (l.isFeed) { append('\n'); return@forEachIndexed }
                if (l.isResult) append(" ".repeat(symW + 1)).append("-".repeat(numW)).append('\n')
                append(sym.padEnd(symW)).append(' ').append(num.padStart(numW)).append(suffix)
                append('\n')
            }
        }.trimEnd('\n')
    }
}
