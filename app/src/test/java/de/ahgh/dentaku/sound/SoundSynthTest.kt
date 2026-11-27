package de.ahgh.dentaku.sound

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SoundSynthTest {
    private val sr = SoundSynth.SAMPLE_RATE
    private fun ms(pcm: ShortArray) = pcm.size * 1000.0 / sr
    private fun peak(pcm: ShortArray) = pcm.maxOf { abs(it.toInt()) }
    private fun energy(pcm: ShortArray, from: Int, to: Int) = (from until to).sumOf { pcm[it].toDouble() * pcm[it] }

    @Test fun keyClickIsShortAndDry() {
        val pcm = SoundSynth.keyClick()
        assertTrue("Dauer ${ms(pcm)} ms", ms(pcm) in 12.0..18.0)
        assertTrue("hörbar", peak(pcm) > 3000)
        // trocken: die Energie sitzt am Anfang
        assertTrue(energy(pcm, 0, pcm.size / 3) > 4 * energy(pcm, pcm.size / 3, pcm.size))
    }

    @Test fun paperFeedLengthAndRatchetTicks() {
        val pcm = SoundSynth.paperFeed()
        assertTrue("Dauer ${ms(pcm)} ms", ms(pcm) in 70.0..110.0)
        assertTrue(peak(pcm) > 3000)
        // mehrere getrennte Ratsch-Impulse (Spitzen mit ≥ 5 ms Abstand)
        val threshold = peak(pcm) / 2
        var ticks = 0
        var last = -sr
        pcm.forEachIndexed { i, v -> if (abs(v.toInt()) >= threshold && i - last > sr * 5 / 1000) { ticks++; last = i } }
        assertTrue("Ticks: $ticks", ticks >= 5)
    }

    @Test fun paperTearIsCrispAndLongerThanFeed() {
        val pcm = SoundSynth.paperTear()
        assertEquals(SoundSynth.sampleCount(SoundSynth.PAPER_TEAR_MS), pcm.size)
        assertTrue("Dauer ${ms(pcm)} ms", ms(pcm) in 150.0..180.0)
        assertTrue(ms(pcm) > ms(SoundSynth.paperFeed()))
        assertTrue(peak(pcm) > 20000)
    }

    @Test fun paperTearIsClearlyBrighterThanDeepFeed() {
        val tear = SoundSynth.brightness(SoundSynth.paperTear())
        val feed = SoundSynth.brightness(SoundSynth.paperFeed())
        assertTrue("Abriss $tear vs. Vorschub $feed", tear > 3 * feed)
        assertTrue("Abriss hell (> 0,8)", tear > 0.8)
    }

    @Test fun paperTearFadesOutCleanly() {
        val pcm = SoundSynth.paperTear()
        val n = pcm.size
        // letzte 10 % deutlich leiser als der Riss-Körper
        assertTrue(energy(pcm, n * 9 / 10, n) * 20 < energy(pcm, n / 5, n * 3 / 10))
    }

    @Test fun brightnessReference() {
        assertEquals(0.0, SoundSynth.brightness(ShortArray(100)), 0.0)
        val alt = ShortArray(100) { if (it % 2 == 0) 1000 else -1000 }
        assertTrue(SoundSynth.brightness(alt) > 3.9)       // höchste Frequenz
        val dc = ShortArray(100) { 1000 }
        assertEquals(0.0, SoundSynth.brightness(dc), 1e-9)
    }

    @Test fun noClicksAtStartAndEnd() {
        listOf(SoundSynth.keyClick(), SoundSynth.paperFeed(), SoundSynth.paperTear()).forEach { pcm ->
            assertEquals(0, pcm.first().toInt())
            assertEquals(0, pcm.last().toInt())
        }
    }

    @Test fun deterministic() {
        assertArrayEquals(SoundSynth.keyClick(), SoundSynth.keyClick())
        assertArrayEquals(SoundSynth.paperFeed(), SoundSynth.paperFeed())
        assertArrayEquals(SoundSynth.paperTear(), SoundSynth.paperTear())
    }

    @Test fun otherSampleRatesScale() {
        assertEquals(SoundSynth.sampleCount(SoundSynth.KEY_CLICK_MS, 48_000), SoundSynth.keyClick(48_000).size)
        assertEquals(720, SoundSynth.sampleCount(15, 48_000))
    }

    @Test fun toPcmClampsAndFades() {
        val pcm = SoundSynth.toPcm(floatArrayOf(2f, 2f, 2f, -3f, 0.5f), fadeInSamples = 0, fadeOutSamples = 0)
        assertEquals(Short.MAX_VALUE, pcm[0])
        assertEquals((-Short.MAX_VALUE).toShort(), pcm[3])
        assertEquals(16384, pcm[4].toInt())
        val faded = SoundSynth.toPcm(FloatArray(10) { 1f }, fadeInSamples = 4, fadeOutSamples = 4)
        assertEquals(0, faded[0].toInt())
        assertEquals(Short.MAX_VALUE, faded[5])
        assertEquals(0, faded[9].toInt())
    }
}
