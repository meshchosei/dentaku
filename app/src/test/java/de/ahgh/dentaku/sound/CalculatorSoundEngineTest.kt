package de.ahgh.dentaku.sound

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorSoundEngineTest {
    private class FakePlayer : PcmPlayer {
        val loaded = mutableMapOf<SoundId, Int>()
        val played = mutableListOf<SoundId>()
        var released = 0
        override fun load(id: SoundId, pcm: ShortArray, sampleRate: Int) { loaded[id] = pcm.size }
        override fun play(id: SoundId) { played += id }
        override fun release() { released++ }
    }

    @Test fun soundIsOnByDefaultAndPlaysEachSound() {
        val p = FakePlayer()
        val e = CalculatorSoundEngine(p)
        assertTrue(e.enabled)
        e.keyClick(); e.paperFeed(); e.playPaperTear()
        assertEquals(listOf(SoundId.KEY_CLICK, SoundId.PAPER_FEED, SoundId.PAPER_TEAR), p.played)
    }

    @Test fun switchOffSilencesEverything() {
        val p = FakePlayer()
        val e = CalculatorSoundEngine(p, enabled = false)
        e.keyClick(); e.paperFeed(); e.playPaperTear()
        assertTrue(p.played.isEmpty())
        assertTrue("nichts synthetisiert, solange aus", p.loaded.isEmpty())
        e.enabled = true
        e.keyClick()
        assertEquals(listOf(SoundId.KEY_CLICK), p.played)
        e.enabled = false
        e.paperFeed()
        assertEquals(1, p.played.size)
    }

    @Test fun buffersAreSynthesizedOnceLazily() {
        val p = FakePlayer()
        val e = CalculatorSoundEngine(p)
        repeat(5) { e.keyClick() }
        assertEquals(3, p.loaded.size)
        assertEquals(SoundSynth.keyClick().size, p.loaded[SoundId.KEY_CLICK])
        assertEquals(SoundSynth.paperFeed().size, p.loaded[SoundId.PAPER_FEED])
        e.release()
        assertEquals(1, p.released)
    }
}
