package de.ahgh.dentaku.desktop

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import de.ahgh.dentaku.CalculatorController
import de.ahgh.dentaku.ui.CalculatorUi
import de.ahgh.dentaku.ui.DentakuTheme
import kotlinx.coroutines.launch
import java.awt.Dimension

/**
 * dentaku für Linux: dieselbe Oberfläche und Logik wie die Android-App ([CalculatorUi], [CalculatorController]),
 * dazu PC-Tastatur/Nummernblock ([DesktopKeyMap]) und Ton über javax.sound ([JavaSoundPlayer]).
 */
fun main() = application {
    val controller = remember { CalculatorController(PropertiesStore(PropertiesStore.defaultFile()), JavaSoundPlayer()) }
    val settings by controller.settings.collectAsState()
    val windowState = rememberWindowState(size = DpSize(420.dp, 860.dp))   // Seitenmenü passt ohne Scrollen
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    Window(
        onCloseRequest = { controller.release(); exitApplication() },
        title = "dentaku",
        icon = LogoPainter,
        state = windowState,
        onPreviewKeyEvent = { e ->
            if (e.type != KeyEventType.KeyDown) return@Window false
            val action = DesktopKeyMap.map(e) ?: return@Window false
            when (action) {
                // Escape schließt zuerst ein offenes Menü, sonst AC
                DesktopKeyMap.Action.Escape ->
                    if (drawerState.isOpen) scope.launch { drawerState.close() }
                    else controller.press(de.ahgh.dentaku.engine.Key.AllClear)
                is DesktopKeyMap.Action.Press -> controller.press(action.key)
            }
            true
        },
    ) {
        LaunchedEffect(Unit) { window.minimumSize = Dimension(380, 820) }
        val dark = settings.isDark(isSystemInDarkTheme())
        DentakuTheme(dark = dark, palette = settings.palette) {
            // ≡ statt Punktlogo: die Titelleiste zeigt das Logo bereits als Fenster-Icon
            CalculatorUi(controller, settings, dark, drawerState, menuButton = true)
        }
    }
}
