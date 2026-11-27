package de.ahgh.dentaku.sound

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Synthetisiert die Gerätegeräusche als 16-Bit-Mono-PCM – ohne Audiodateien, deterministisch (fester Seed).
 * - Tastenklick: trockener mechanischer Klick (~15 ms)
 * - Papiervorschub: kurzes, tiefes Rattern des Vorschubrads (~90 ms, tiefpassgefilterte Impulse)
 * - Papier-Abriss: knackiges, helles „Ratsch“ beim Abschneiden (~165 ms, hoch-/bandpassgefiltertes Rauschen)
 */
object SoundSynth {
    const val SAMPLE_RATE = 44_100
    const val KEY_CLICK_MS = 15
    const val PAPER_FEED_MS = 90
    const val PAPER_TEAR_MS = 165

    fun sampleCount(ms: Int, sampleRate: Int = SAMPLE_RATE): Int = sampleRate * ms / 1000

    fun keyClick(sampleRate: Int = SAMPLE_RATE, seed: Int = 11): ShortArray {
        val n = sampleCount(KEY_CLICK_MS, sampleRate)
        val rnd = Random(seed)
        val out = FloatArray(n) { i ->
            val t = i.toFloat() / sampleRate
            val noise = rnd.nextFloat() * 2f - 1f
            val snap = noise * exp(-t / 0.0007f)                       // harter Anschlag
            val body = (0.6f * sin(2 * PI * 2300 * t) + 0.3f * sin(2 * PI * 5100 * t)).toFloat() * exp(-t / 0.0018f)
            0.55f * (0.6f * snap + body)
        }
        return toPcm(out, fadeInSamples = 8, fadeOutSamples = sampleRate * 3 / 1000)
    }

    fun paperFeed(sampleRate: Int = SAMPLE_RATE, seed: Int = 23): ShortArray {
        val n = sampleCount(PAPER_FEED_MS, sampleRate)
        val rnd = Random(seed)
        val out = FloatArray(n)
        // Rumpeln: tiefpassgefiltertes Rauschen unter einer Sinus-Hüllkurve
        var lp = 0f
        for (i in 0 until n) {
            lp += 0.08f * ((rnd.nextFloat() * 2f - 1f) - lp)
            val env = sin(PI * i / n).toFloat()
            out[i] = 0.25f * lp * env
        }
        // Ratsch-Zähne des Vorschubrads: alle 9 ms ein kurzer Rauschimpuls
        val step = sampleRate * 9 / 1000
        val tickLen = sampleRate * 3 / 1000
        var start = sampleRate * 12 / 1000
        while (start + tickLen < n - sampleRate * 4 / 1000) {
            val amp = 0.60f + 0.20f * rnd.nextFloat()
            var tickLp = 0f
            for (j in 0 until tickLen) {
                val t = j.toFloat() / sampleRate
                // tiefpassgefiltert (~2 kHz): dumpfes mechanisches Rattern, klar tiefer als der Papier-Abriss
                tickLp += 0.25f * ((rnd.nextFloat() * 2f - 1f) - tickLp)
                out[start + j] += amp * tickLp * exp(-t / 0.0009f)
            }
            start += step
        }
        return toPcm(out, fadeInSamples = 16, fadeOutSamples = sampleRate * 4 / 1000)
    }

    /**
     * Papier-Abriss („Ratsch“): Rauschen durch Hochpass (2,5 kHz) plus Bandpass-Betonung um 5,5 kHz – hell und
     * papierig. Reißende Fasern erzeugen unregelmäßige Körner, die zum Ende hin schneller werden (der Riss
     * beschleunigt). Hüllkurve: kurzer Anstieg, Riss-Körper, sauberes exponentielles Ausklingen.
     */
    fun paperTear(sampleRate: Int = SAMPLE_RATE, seed: Int = 37): ShortArray {
        val n = sampleCount(PAPER_TEAR_MS, sampleRate)
        val rnd = Random(seed)
        val hp = Biquad.highPass(2500.0, 0.707, sampleRate)
        val bp = Biquad.bandPass(5500.0, 1.1, sampleRate)
        val out = FloatArray(n)
        var gain = 0f
        var nextGrain = 0
        val attack = sampleRate * 8 / 1000
        val fadeStart = (n * 0.62f).toInt()
        for (i in 0 until n) {
            val p = i.toFloat() / n
            if (i >= nextGrain) {
                // Faserkörner: 2,2 ms am Anfang → 0,6 ms am Ende (beschleunigender Riss)
                val grainMs = 2.2f - 1.6f * p
                nextGrain = i + (sampleRate * grainMs / 1000f).toInt().coerceAtLeast(1)
                gain = if (rnd.nextFloat() < 0.75f) 0.45f + 0.55f * rnd.nextFloat() else 0.12f
            }
            val x = rnd.nextFloat() * 2f - 1f
            val bright = hp.process(x)
            val v = 0.7f * bright + 0.6f * bp.process(bright)
            val env = when {
                i < attack -> i.toFloat() / attack
                i < fadeStart -> 0.85f + 0.15f * ((i - attack).toFloat() / (fadeStart - attack))
                else -> exp(-(i - fadeStart).toFloat() / (sampleRate * 0.018f))
            }
            out[i] = v * gain * env
        }
        // auf einheitliche Spitze bringen (knackig, aber nicht lauter als nötig)
        val peak = out.maxOf { kotlin.math.abs(it) }.coerceAtLeast(1e-6f)
        for (i in out.indices) out[i] *= 0.75f / peak
        return toPcm(out, fadeInSamples = 16, fadeOutSamples = sampleRate * 6 / 1000)
    }

    /**
     * „Helligkeit“ eines Klangs: Energie der ersten Differenz relativ zur Signalenergie (≈ 2 − 2·cos ω, wächst mit
     * der Frequenz). Weißes Rauschen ≈ 2, tiefe Klänge ≈ 0.
     */
    fun brightness(pcm: ShortArray): Double {
        var e = 0.0
        var d = 0.0
        for (i in 1 until pcm.size) {
            val a = pcm[i].toDouble()
            val b = pcm[i - 1].toDouble()
            e += a * a
            d += (a - b) * (a - b)
        }
        return if (e == 0.0) 0.0 else d / e
    }

    /** Begrenzt auf [-1, 1], blendet Anfang/Ende weich ein/aus (kein Knacken) und wandelt in 16 Bit. */
    fun toPcm(samples: FloatArray, fadeInSamples: Int, fadeOutSamples: Int): ShortArray {
        val n = samples.size
        return ShortArray(n) { i ->
            var v = samples[i].coerceIn(-1f, 1f)
            if (i < fadeInSamples) v *= i.toFloat() / fadeInSamples
            val fromEnd = n - 1 - i
            if (fromEnd < fadeOutSamples) v *= fromEnd.toFloat() / fadeOutSamples
            (v * Short.MAX_VALUE).roundToInt().toShort()
        }
    }
}

/** Biquad-Filter (RBJ-Kochbuch), Direktform I. */
internal class Biquad private constructor(
    private val b0: Double, private val b1: Double, private val b2: Double,
    private val a1: Double, private val a2: Double,
) {
    private var x1 = 0.0; private var x2 = 0.0; private var y1 = 0.0; private var y2 = 0.0

    fun process(x: Float): Float {
        val y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
        x2 = x1; x1 = x.toDouble(); y2 = y1; y1 = y
        return y.toFloat()
    }

    companion object {
        private fun make(b0: Double, b1: Double, b2: Double, a0: Double, a1: Double, a2: Double) =
            Biquad(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)

        fun highPass(f0: Double, q: Double, sr: Int): Biquad {
            val w = 2 * PI * f0 / sr; val c = kotlin.math.cos(w); val alpha = sin(w) / (2 * q)
            return make((1 + c) / 2, -(1 + c), (1 + c) / 2, 1 + alpha, -2 * c, 1 - alpha)
        }

        fun bandPass(f0: Double, q: Double, sr: Int): Biquad {
            val w = 2 * PI * f0 / sr; val c = kotlin.math.cos(w); val alpha = sin(w) / (2 * q)
            return make(alpha, 0.0, -alpha, 1 + alpha, -2 * c, 1 - alpha)
        }
    }
}
