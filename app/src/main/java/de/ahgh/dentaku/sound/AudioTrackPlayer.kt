package de.ahgh.dentaku.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log

/**
 * Spielt PCM-Puffer über [AudioTrack] im `MODE_STATIC` (Puffer liegt fertig im Audiosystem → keine Latenz).
 * Im Lautlos-/Vibrationsmodus des Telefons bleibt es still.
 */
class AudioTrackPlayer(context: Context) : PcmPlayer {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val tracks = mutableMapOf<SoundId, AudioTrack>()

    override fun load(id: SoundId, pcm: ShortArray, sampleRate: Int) {
        runCatching {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(pcm.size * 2)
                .build()
            track.write(pcm, 0, pcm.size)
            tracks.put(id, track)?.release()
        }.onFailure { Log.w(TAG, "load $id", it) }
    }

    override fun play(id: SoundId) {
        if (audioManager?.ringerMode?.let { it != AudioManager.RINGER_MODE_NORMAL } == true) return
        val track = tracks[id] ?: return
        runCatching {
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.stop()
            track.reloadStaticData()
            track.play()
        }.onFailure { Log.w(TAG, "play $id", it) }
    }

    override fun release() {
        tracks.values.forEach { runCatching { it.release() } }
        tracks.clear()
    }

    private companion object { const val TAG = "dentaku-sound" }
}
