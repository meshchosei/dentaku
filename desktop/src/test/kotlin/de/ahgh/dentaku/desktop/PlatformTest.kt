package de.ahgh.dentaku.desktop

import de.ahgh.dentaku.CalculatorController
import de.ahgh.dentaku.engine.Key
import de.ahgh.dentaku.settings.PaletteId
import de.ahgh.dentaku.sound.PcmPlayer
import de.ahgh.dentaku.sound.SoundId
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class PlatformTest {
    private class SilentPlayer : PcmPlayer {
        val played = mutableListOf<SoundId>()
        override fun load(id: SoundId, pcm: ShortArray, sampleRate: Int) {}
        override fun play(id: SoundId) { played += id }
        override fun release() {}
    }

    @Test fun settingsSurviveRestartInPropertiesFile() {
        val file = Files.createTempDirectory("dentaku").resolve("cfg/settings.properties").toFile()
        val c1 = CalculatorController(PropertiesStore(file), SilentPlayer())
        c1.setPalette(PaletteId.WARM_PAPER)
        c1.setSoundOn(false)
        c1.setDecimals(2)
        assertTrue(file.isFile)
        val c2 = CalculatorController(PropertiesStore(file), SilentPlayer())
        assertEquals(PaletteId.WARM_PAPER, c2.settings.value.palette)
        assertFalse(c2.settings.value.soundOn)
        assertEquals(2, c2.settings.value.decimals)
    }

    @Test fun sharedControllerCalculatesAndPlaysSounds() {
        val player = SilentPlayer()
        val file = Files.createTempDirectory("dentaku").resolve("s.properties").toFile()
        val c = CalculatorController(PropertiesStore(file), player)
        listOf(Key.Digit(2), Key.Operator(de.ahgh.dentaku.engine.Op.ADD), Key.Digit(3), Key.Equals).forEach(c::press)
        assertEquals("5", c.state.value.displayText)
        assertTrue(SoundId.PAPER_FEED in player.played)
        c.clearTape()
        assertEquals(SoundId.PAPER_TEAR, player.played.last())
    }

    @Test fun pcmIsLittleEndian() {
        assertArrayEquals(
            byteArrayOf(0x34, 0x12, 0xFF.toByte(), 0xFF.toByte(), 0x00, 0x80.toByte()),
            JavaSoundPlayer.pcmToBytes(shortArrayOf(0x1234, -1, Short.MIN_VALUE))
        )
    }

    @Test fun defaultConfigLocation() {
        assertTrue(PropertiesStore.defaultFile().path.endsWith("dentaku/settings.properties"))
    }
}
