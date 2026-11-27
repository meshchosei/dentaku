package de.ahgh.dentaku.ui

/**
 * Wisch-Vorschub auf dem Bon: Zieht der Nutzer am unteren Ende des Bons weiter nach oben (Überzug, den die Liste
 * nicht mehr scrollen kann), löst jede volle [thresholdPx]-Strecke genau einen Papiervorschub aus – wie beim
 * Herausziehen des Papiers. Pro Geste werden höchstens [maxPerGesture] Zeilen vorgeschoben.
 */
class FeedGesture(private val thresholdPx: Float, private val maxPerGesture: Int = 3) {
    private var accumulated = 0f
    private var fired = 0

    /**
     * @param unconsumedDy nicht verbrauchte Scroll-Strecke in px (negativ = Finger bewegt sich nach oben).
     * @return Anzahl der jetzt auszulösenden Vorschübe.
     */
    fun onOverscroll(unconsumedDy: Float): Int {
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
}
