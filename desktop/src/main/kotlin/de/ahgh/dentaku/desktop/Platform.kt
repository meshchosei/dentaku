package de.ahgh.dentaku.desktop

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import de.ahgh.dentaku.settings.KeyValueStore
import de.ahgh.dentaku.sound.PcmPlayer
import de.ahgh.dentaku.sound.SoundId
import de.ahgh.dentaku.ui.BrailleLogoSpec
import java.io.ByteArrayInputStream
import java.io.File
import java.util.Properties
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip

/**
 * Einstellungen als Properties-Datei unter `$XDG_CONFIG_HOME/dentaku/settings.properties`
 * (Standard `~/.config/dentaku/`), unter Windows in `%APPDATA%\dentaku\`. Jede Änderung wird sofort geschrieben.
 */
class PropertiesStore(private val file: File) : KeyValueStore {
    private val props = Properties().apply {
        if (file.isFile) runCatching { file.inputStream().use { load(it) } }
    }

    override fun getString(key: String): String? = props.getProperty(key)

    @Synchronized
    override fun putString(key: String, value: String?) {
        if (value == null) props.remove(key) else props.setProperty(key, value)
        runCatching {
            file.parentFile?.mkdirs()
            file.outputStream().use { props.store(it, "dentaku settings") }
        }
    }

    companion object {
        fun defaultFile(): File {
            val home = System.getProperty("user.home")
            val isWindows = System.getProperty("os.name").orEmpty().startsWith("Windows", ignoreCase = true)
            val envBase = if (isWindows) System.getenv("APPDATA") else System.getenv("XDG_CONFIG_HOME")
            val base = envBase?.takeIf { it.isNotBlank() }?.let(::File)
                ?: if (isWindows) File(home, "AppData/Roaming") else File(home, ".config")
            return File(base, "dentaku/settings.properties")
        }
    }
}

/**
 * Spielt die synthetisierten PCM-Puffer über `javax.sound.sampled.Clip` (fertig geladen → kurze Latenz).
 * Ohne Audiogerät bleibt die App einfach still.
 */
class JavaSoundPlayer : PcmPlayer {
    private val clips = mutableMapOf<SoundId, Clip>()

    override fun load(id: SoundId, pcm: ShortArray, sampleRate: Int) {
        runCatching {
            val format = AudioFormat(sampleRate.toFloat(), 16, 1, true, false)
            val bytes = pcmToBytes(pcm)
            val clip = AudioSystem.getClip()
            clip.open(AudioInputStream(ByteArrayInputStream(bytes), format, pcm.size.toLong()))
            clips.put(id, clip)?.close()
        }
    }

    override fun play(id: SoundId) {
        val clip = clips[id] ?: return
        runCatching {
            clip.stop()
            clip.flush()
            clip.framePosition = 0
            clip.start()
        }
    }

    override fun release() {
        clips.values.forEach { runCatching { it.close() } }
        clips.clear()
    }

    companion object {
        /** 16-Bit-PCM → Little-Endian-Bytes. */
        fun pcmToBytes(pcm: ShortArray): ByteArray = ByteArray(pcm.size * 2).also { b ->
            pcm.forEachIndexed { i, s ->
                b[2 * i] = (s.toInt() and 0xFF).toByte()
                b[2 * i + 1] = ((s.toInt() shr 8) and 0xFF).toByte()
            }
        }
    }
}

/** Fenster-Icon: das 3×3-Punktlogo auf Anthrazit, wie das Android-Launcher-Icon. */
object LogoPainter : Painter() {
    override val intrinsicSize: Size = Size(256f, 256f)

    override fun DrawScope.onDraw() {
        val s = size.minDimension
        drawRoundRect(Color(BrailleLogoSpec.BACKGROUND), Offset.Zero, Size(s, s), CornerRadius(s * 0.08f))
        val r = s * BrailleLogoSpec.RADIUS
        BrailleLogoSpec.dots.forEach { (c, row, color) ->
            drawCircle(Color(color), r, Offset(BrailleLogoSpec.CENTERS[c] * s, BrailleLogoSpec.CENTERS[row] * s))
        }
    }
}
