package de.ahgh.dentaku.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import de.ahgh.dentaku.CalcViewModel
import de.ahgh.dentaku.settings.AppSettings
import kotlinx.coroutines.launch

/** Android-Hülle um [CalculatorUi]: Zurück-Taste schließt das Menü, Kopier-Toast, Tasten-Haptik. */
@Composable
fun CalculatorScreen(vm: CalcViewModel, settings: AppSettings, dark: Boolean) {
    val context = LocalContext.current
    val view = LocalView.current
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    BackHandler(enabled = drawerState.isOpen) { scope.launch { drawerState.close() } }

    CalculatorUi(
        vm = vm.controller,
        settings = settings,
        dark = dark,
        drawerState = drawerState,
        onCopied = { copied ->
            if (!copied) {
                Toast.makeText(context, "Tape is empty", Toast.LENGTH_SHORT).show()
            } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                // Ab Android 13 zeigt das System selbst eine Kopier-Bestätigung
                Toast.makeText(context, "Tape copied", Toast.LENGTH_SHORT).show()
            }
        },
        onKeyFeedback = { view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) },
    )
}
