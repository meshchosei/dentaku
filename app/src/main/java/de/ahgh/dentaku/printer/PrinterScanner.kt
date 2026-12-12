package de.ahgh.dentaku.printer

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** Gefundener Bon-Drucker im BLE-Scan. */
data class FoundPrinter(val address: String, val name: String?, val rssi: Int, val driverName: String? = null)

/** Laufzeit-Berechtigungen und Bluetooth-Zustand (erst beim Antippen des Drucker-Symbols abgefragt). */
object BluetoothAccess {
    /**
     * Ab Android 12 `BLUETOOTH_SCAN` (neverForLocation) + `BLUETOOTH_CONNECT`. Bis Android 11 sind `BLUETOOTH`/
     * `BLUETOOTH_ADMIN` Installationsrechte; nur der BLE-Scan verlangt dort zusätzlich den Standort.
     */
    fun required(scan: Boolean): Array<String> = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        scan -> arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        else -> emptyArray()
    }

    fun missing(context: Context, scan: Boolean): Array<String> =
        required(scan).filter { context.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }.toTypedArray()

    fun isSupported(context: Context): Boolean = context.getSystemService(BluetoothManager::class.java)?.adapter != null

    fun isEnabled(context: Context): Boolean = context.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled == true
}

/**
 * BLE-Scan nach Bon-Druckern. Welche Geräte passen, entscheidet die [PrinterDriverRegistry]
 * (für das MKW01/MXW01: Service `AE30`/`AF30`, Name oder MAC-Präfix `48:0F:57`).
 */
@SuppressLint("MissingPermission")
class PrinterScanner(private val context: Context, private val registry: PrinterDriverRegistry) {
    fun scan(profile: String): Flow<FoundPrinter> = callbackFlow {
        val scanner = context.getSystemService(BluetoothManager::class.java)?.adapter?.bluetoothLeScanner
        if (scanner == null) {
            close(PrinterException("Bluetooth is off"))
            return@callbackFlow
        }
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val name = result.scanRecord?.deviceName ?: runCatching { result.device.name }.getOrNull()
                val uuids = result.scanRecord?.serviceUuids.orEmpty().map { it.uuid.toString() }
                val address = result.device.address
                if (registry.isCandidate(profile, name, uuids, address)) {
                    val driver = registry.byId(profile) ?: registry.detect(name, uuids, address)
                    trySend(FoundPrinter(address, name, result.rssi, driver?.displayName))
                }
            }

            override fun onBatchScanResults(results: MutableList<ScanResult>) = results.forEach { onScanResult(0, it) }

            override fun onScanFailed(errorCode: Int) {
                close(PrinterException("Scan failed ($errorCode)"))
            }
        }
        val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()
        scanner.startScan(null, settings, callback)
        awaitClose { runCatching { scanner.stopScan(callback) } }
    }
}
