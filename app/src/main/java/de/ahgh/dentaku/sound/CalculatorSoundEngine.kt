package de.ahgh.dentaku.sound

enum class SoundId { KEY_CLICK, PAPER_FEED, PAPER_TEAR }

/** Abspielgerät für fertige PCM-Puffer (in der App: [AudioTrackPlayer], in Tests eine Attrappe). */
interface PcmPlayer {
    fun load(id: SoundId, pcm: ShortArray, sampleRate: Int)
    fun play(id: SoundId)
    fun release()
}

/**
 * Gerätegeräusche des Rechners. Die Töne werden beim ersten Abspielen einmalig synthetisiert und als
 * statische Puffer geladen (latenzfrei). [enabled] entspricht dem Ton-Schalter im Menü.
 */
class CalculatorSoundEngine(private val player: PcmPlayer, enabled: Boolean = true) {
    @Volatile var enabled: Boolean = enabled
    private var loaded = false

    fun keyClick() = play(SoundId.KEY_CLICK)
    fun paperFeed() = play(SoundId.PAPER_FEED)
    /** Papier-Abriss – nur beim Scheren-Icon (Bon abschneiden). */
    fun playPaperTear() = play(SoundId.PAPER_TEAR)

    private fun play(id: SoundId) {
        if (!enabled) return
        ensureLoaded()
        player.play(id)
    }

    @Synchronized
    private fun ensureLoaded() {
        if (loaded) return
        val sr = SoundSynth.SAMPLE_RATE
        player.load(SoundId.KEY_CLICK, SoundSynth.keyClick(sr), sr)
        player.load(SoundId.PAPER_FEED, SoundSynth.paperFeed(sr), sr)
        player.load(SoundId.PAPER_TEAR, SoundSynth.paperTear(sr), sr)
        loaded = true
    }

    fun release() {
        player.release()
        loaded = false
    }
}
