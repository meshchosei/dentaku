package de.ahgh.dentaku.printer

/** Zeichnet alles auf, was ein Treiber an den Drucker schicken würde (gemeinsam für die Drucker-Tests). */
internal class FakeTransport(
    val maxWrite: Int = 244,
    val characteristics: Set<String> = setOf(Mxw01Protocol.CONTROL_UUID, Mxw01Protocol.NOTIFY_UUID, Mxw01Protocol.DATA_UUID),
) : BleTransport {
    val writes = mutableListOf<Pair<String, ByteArray>>()
    val notified = mutableListOf<String>()
    var address: String? = null
    var services: List<String> = emptyList()
    var opens = 0
    var closes = 0
    var closed = false

    override suspend fun open(address: String, preferredServices: List<String>): BleLink {
        this.address = address
        services = preferredServices
        opens++
        closed = false
        return object : BleLink {
            override val maxWriteBytes = maxWrite
            override fun hasCharacteristic(uuid: String) = uuid in characteristics
            override suspend fun write(uuid: String, bytes: ByteArray) {
                if (closed) throw PrinterException("Printer disconnected")
                writes += uuid to bytes
            }
            override suspend fun enableNotifications(uuid: String) { notified += uuid }
            override suspend fun close() {
                closes++
                closed = true
            }
        }
    }
}
