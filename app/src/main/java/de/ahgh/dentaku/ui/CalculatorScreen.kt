package de.ahgh.dentaku.ui

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Build
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import de.ahgh.dentaku.CalcViewModel
import de.ahgh.dentaku.printer.BluetoothAccess
import de.ahgh.dentaku.settings.AppSettings
import kotlinx.coroutines.launch

/**
 * Android-Hülle um [CalculatorUi]: Zurück-Taste schließt das Menü, Kopier-Toast, Tasten-Haptik und der
 * Bluetooth-Bon-Drucker (Berechtigungen werden erst beim Antippen des Drucker-Symbols angefragt).
 */
@Composable
fun CalculatorScreen(vm: CalcViewModel, settings: AppSettings, dark: Boolean) {
    val context = LocalContext.current
    val view = LocalView.current
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    BackHandler(enabled = drawerState.isOpen) { scope.launch { drawerState.close() } }

    // ---------------- Bon-Drucker ----------------
    val printer = vm.printer
    val printerConfig by printer.config.collectAsState()
    val printerBusy by printer.busy.collectAsState()
    val printerStatus by printer.status.collectAsState()
    val found by printer.found.collectAsState()
    val scanning by printer.scanning.collectAsState()
    var showPrinterDialog by rememberSaveable { mutableStateOf(false) }

    // Aktion, die nach erteilter Berechtigung bzw. eingeschaltetem Bluetooth fortgesetzt wird
    val pending = remember { mutableStateOf<Pair<Boolean, () -> Unit>?>(null) }
    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    lateinit var withBluetooth: (scan: Boolean, action: () -> Unit) -> Unit
    val enableLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val next = pending.value
        pending.value = null
        if (BluetoothAccess.isEnabled(context)) next?.second?.invoke() else toast("Bluetooth is off")
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val next = pending.value
        pending.value = null
        if (result.values.all { it } && next != null) withBluetooth(next.first, next.second)
        else toast("Bluetooth permission is needed for the printer")
    }
    withBluetooth = { scan, action ->
        val missing = BluetoothAccess.missing(context, scan)
        when {
            !BluetoothAccess.isSupported(context) -> toast("No Bluetooth on this device")
            missing.isNotEmpty() -> { pending.value = scan to action; permissionLauncher.launch(missing) }
            !BluetoothAccess.isEnabled(context) -> {
                pending.value = scan to action
                runCatching { enableLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) }
                    .onFailure { pending.value = null; toast("Bluetooth is off") }
            }
            else -> action()
        }
    }
    val openPrinterMenu = { showPrinterDialog = true }
    val scan = { withBluetooth(true) { printer.startScan() } }
    val printTape = { withBluetooth(false) { printer.printTape(vm.controller.state.value.tape) } }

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
        printer = PrinterUi(
            // Erster Tipp ohne gespeicherten Drucker: Suche; danach druckt jeder Tipp sofort den Rechenstreifen
            onPrint = {
                when {
                    printerConfig.hasPrinter -> printTape()
                    else -> withBluetooth(true) { showPrinterDialog = true; printer.startScan() }
                }
            },
            onSettings = openPrinterMenu,
            busy = printerBusy,
            status = printerStatus,
        ),
    )

    if (showPrinterDialog) {
        PrinterDialog(
            config = printerConfig,
            profiles = printer.registry.profiles,
            activeDriverName = printer.activeDriver(printerConfig).displayName,
            found = found,
            scanning = scanning,
            busy = printerBusy,
            status = printerStatus,
            onScan = scan,
            onSelect = printer::select,
            onDensity = printer::setDensity,
            onDriver = printer::setDriver,
            onTestPrint = { withBluetooth(false) { printer.printTest() } },
            onPrintTape = { showPrinterDialog = false; printTape() },
            onForget = printer::forget,
            onDismiss = { printer.stopScan(); showPrinterDialog = false },
        )
    }
}
