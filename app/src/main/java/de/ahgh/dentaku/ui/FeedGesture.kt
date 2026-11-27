package de.ahgh.dentaku.ui

/**
 * Wisch-Vorschub auf dem Bon: Zieht der Nutzer am unteren Ende des Bons weiter nach oben (Überzug, den die Liste
 * nicht mehr scrollen kann), löst jede volle [thresholdPx]-Strecke genau einen Papiervorschub aus – wie beim
 * Herausziehen des Papiers. Pro Geste werden höchstens [maxPerGesture] Zeilen vorgeschoben.
 */
class FeedGesture(private val thresholdPx: Float, private val maxPerGesture: Int = 3) {
    private var accumulated = 0f
    private var fired = 0
    private var lastMs: Long? = null

    /**
     * @param unconsumedDy nicht verbrauchte Scroll-Strecke in px (negativ = Finger bewegt sich nach oben).
     * @param nowMs Zeitstempel (optional) – für Mausrad/Touchpad ohne Fling-Ende.
     * @return Anzahl der jetzt auszulösenden Vorschübe.
     */
    fun onOverscroll(unconsumedDy: Float, nowMs: Long? = null): Int {
        // Mausrad kennt kein „Loslassen“: nach einer Pause von IDLE_RESET_MS beginnt eine neue Geste
        if (nowMs != null) {
            val last = lastMs
            if (last != null && nowMs - last > IDLE_RESET_MS) reset()
            lastMs = nowMs
        }
        if (unconsumedDy >= 0f) return 0          // nach unten ziehen löst nichts aus
        accumulated += -unconsumedDy
        var n = 0
        while (accumulated >= thresholdPx && fired < maxPerGesture) {
            accumulated -= thresholdPx
            fired++
            n++
        }
        return n
    }

    /** Geste beendet (Finger losgelassen). */
    fun reset() {
        accumulated = 0f
        fired = 0
    }

    companion object {
        const val IDLE_RESET_MS = 350L
    }
}
