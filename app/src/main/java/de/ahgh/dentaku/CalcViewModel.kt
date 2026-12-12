package de.ahgh.dentaku

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.ahgh.dentaku.printer.PrinterController
import de.ahgh.dentaku.settings.SharedPrefsStore
import de.ahgh.dentaku.sound.AudioTrackPlayer

/**
 * Android-Hülle um [CalculatorController]: überlebt Drehungen, Ablage = SharedPreferences, Ton = AudioTrack.
 * Dazu der Bluetooth-Bon-Drucker ([printer]), der nur auf Android existiert.
 */
class CalcViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SharedPrefsStore(app.getSharedPreferences("dentaku", Context.MODE_PRIVATE))

    val controller = CalculatorController(store, AudioTrackPlayer(app))

    val printer = PrinterController(app, store, viewModelScope)

    override fun onCleared() {
        printer.release()
        controller.release()
    }
}
