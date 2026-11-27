package de.ahgh.dentaku

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import de.ahgh.dentaku.settings.SharedPrefsStore
import de.ahgh.dentaku.sound.AudioTrackPlayer

/** Android-Hülle um [CalculatorController]: überlebt Drehungen, Ablage = SharedPreferences, Ton = AudioTrack. */
class CalcViewModel(app: Application) : AndroidViewModel(app) {
    val controller = CalculatorController(
        SharedPrefsStore(app.getSharedPreferences("dentaku", Context.MODE_PRIVATE)),
        AudioTrackPlayer(app),
    )

    override fun onCleared() {
        controller.release()
    }
}
