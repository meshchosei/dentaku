package de.ahgh.dentaku.printer

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.content.Context
import android.os.Build
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.UUID

/**
 * Android-GATT-Umsetzung von [BleTransport] für alle Drucker-Treiber: verbinden (bei Fehler 133 ein zweiter
 * Versuch), MTU aushandeln, Dienste suchen und Schreibvorgänge strikt nacheinander abarbeiten.
 * Aufrufer stellen vorher `BLUETOOTH_CONNECT` (ab Android 12) sicher.
 */
@SuppressLint("MissingPermission")
class AndroidBleTransport(private val context: Context) : BleTransport {

    override suspend fun open(address: String, preferredServices: List<String>): BleLink = withContext(Dispatchers.IO) {
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
            ?: throw PrinterException("No Bluetooth on this device")
        if (!adapter.isEnabled) throw PrinterException("Bluetooth is off")
        val device = adapter.getRemoteDevice(address)

        val session = runCatching { openGatt(device) }.getOrElse { delay(RETRY_PAUSE_MS); openGatt(device) }
        val gatt = session.gatt
        try {
            val mtu = runCatching { session.op { gatt.requestMtu(DESIRED_MTU) } }.getOrDefault(DEFAULT_MTU)
            if (session.op { gatt.discoverServices() } != BluetoothGatt.GATT_SUCCESS) {
                throw PrinterException("Printer services not found")
            }
            Connection(session, preferredServices.map(UUID::fromString), mtu - 3)
        } catch (e: Throwable) {
            session.close()
            throw e
        }
    }

    private suspend fun openGatt(device: BluetoothDevice): GattSession {
        val session = GattSession()
        val gatt = device.connectGatt(context, false, session, BluetoothDevice.TRANSPORT_LE)
            ?: throw PrinterException("Cannot connect to printer")
        session.gatt = gatt
        try {
            withTimeout(CONNECT_TIMEOUT_MS) { session.connected.await() }
        } catch (e: Exception) {
            runCatching { gatt.close() }
            throw if (e is PrinterException) e else PrinterException("Printer not reachable – is it switched on?")
        }
        return session
    }

    private class Connection(
        private val session: GattSession,
        private val preferred: List<UUID>,
        override val maxWriteBytes: Int,
    ) : BleLink {
        private val gatt get() = session.gatt

        override suspend fun close() = session.close()

        private fun find(uuid: String): BluetoothGattCharacteristic? {
            val id = UUID.fromString(uuid)
            return preferred.mapNotNull { gatt.getService(it) }.firstNotNullOfOrNull { it.getCharacteristic(id) }
                ?: gatt.services.firstNotNullOfOrNull { it.getCharacteristic(id) }
        }

        override fun hasCharacteristic(uuid: String) = find(uuid) != null

        @Suppress("DEPRECATION")
        override suspend fun write(uuid: String, bytes: ByteArray) {
            val ch = find(uuid) ?: throw PrinterException("Characteristic missing")
            val type = if (ch.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0) {
                BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            } else {
                BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            }
            val status = session.op {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    gatt.writeCharacteristic(ch, bytes, type) == BluetoothStatusCodes.SUCCESS
                } else {
                    ch.writeType = type
                    ch.value = bytes
                    gatt.writeCharacteristic(ch)
                }
            }
            if (status != BluetoothGatt.GATT_SUCCESS) throw PrinterException("Write failed ($status)")
        }

        @Suppress("DEPRECATION")
        override suspend fun enableNotifications(uuid: String) {
            val ch = find(uuid) ?: return
            gatt.setCharacteristicNotification(ch, true)
            val cccd = ch.getDescriptor(UUID.fromString(CCCD_UUID)) ?: return
            val value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            session.op {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    gatt.writeDescriptor(cccd, value) == BluetoothStatusCodes.SUCCESS
                } else {
                    cccd.value = value
                    gatt.writeDescriptor(cccd)
                }
            }
        }
    }

    /** Verbindet die GATT-Rückrufe mit Coroutinen: immer genau eine offene Operation. */
    private class GattSession : BluetoothGattCallback() {
        lateinit var gatt: BluetoothGatt
        val connected = CompletableDeferred<Unit>()
        @Volatile private var pending: CompletableDeferred<Int>? = null
        /** Gesetzt, sobald der Drucker getrennt hat oder [close] lief. */
        @Volatile private var lost: PrinterException? = null

        /** Trennt und gibt die GATT-Verbindung frei; mehrfacher Aufruf ist unschädlich. */
        fun close() {
            if (lost == null) lost = PrinterException("Printer disconnected")
            runCatching { gatt.disconnect() }
            runCatching { gatt.close() }
        }

        /** Startet eine GATT-Operation und wartet auf ihren Rückruf (Status bzw. MTU). */
        suspend fun op(start: () -> Boolean): Int {
            lost?.let { throw it }
            val d = CompletableDeferred<Int>()
            pending = d
            if (!start()) {
                pending = null
                throw PrinterException("Bluetooth busy")
            }
            return try {
                withTimeout(OP_TIMEOUT_MS) { d.await() }
            } finally {
                pending = null
            }
        }

        private fun finish(value: Int) {
            pending?.complete(value)
        }

        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                connected.complete(Unit)
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED || status != BluetoothGatt.GATT_SUCCESS) {
                val e = PrinterException(if (connected.isCompleted) "Printer disconnected" else "Printer not reachable ($status)")
                if (lost == null) lost = e
                connected.completeExceptionally(e)
                pending?.completeExceptionally(e)
            }
        }

        override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) =
            finish(if (status == BluetoothGatt.GATT_SUCCESS) mtu else DEFAULT_MTU)

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) = finish(status)

        override fun onCharacteristicWrite(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) =
            finish(status)

        override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) =
            finish(status)
    }

    companion object {
        /** Client Characteristic Configuration Descriptor (Benachrichtigungen einschalten). */
        const val CCCD_UUID = "00002902-0000-1000-8000-00805f9b34fb"
        const val DESIRED_MTU = 247
        const val DEFAULT_MTU = 23
        const val CONNECT_TIMEOUT_MS = 12_000L
        const val OP_TIMEOUT_MS = 5_000L
        const val RETRY_PAUSE_MS = 600L
    }
}
