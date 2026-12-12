package de.ahgh.dentaku.printer

import kotlinx.coroutines.delay

/**
 * Treiber für den Mini-Thermodrucker `MKW01`/`MXW01` (MAC-Präfix `48:0F:57`, 384 px = 48 Bytes je Zeile).
 * Die Bytes und Pausen kommen aus [Mxw01Protocol.job]; hier werden sie über den [BleTransport] geschrieben.
 * [sleep] ist austauschbar, damit Tests die Pausen prüfen können, ohne zu warten.
 */
class Mxw01Driver(
    private val transport: BleTransport,
    private val sleep: suspend (Long) -> Unit = { delay(it) },
) : ThermalPrinterDriver {
    override val id = ID
    override val displayName = "MKW01 · MXW01"
    override val widthPx = Mxw01Protocol.WIDTH_PX

    override fun matchesDevice(name: String?, serviceUuids: Collection<String>, address: String?): Boolean =
        Mxw01Protocol.matches(name, address, serviceUuids)

    override suspend fun printBitmap(
        deviceAddress: String,
        bitmap: MonoBitmap,
        darkness: PrintDensity,
        onStatus: (PrintStatus) -> Unit,
    ) {
        checkWidth(bitmap)
        val steps = Mxw01Protocol.job(bitmap, darkness)
        onStatus(PrintStatus.Connecting)
        transport.connect(deviceAddress, Mxw01Protocol.SERVICES) { conn ->
            prepare(conn)
            send(conn, steps, onStatus)
            onStatus(PrintStatus.Finishing)
            // Ohne Rückmeldung gesendete Pakete liegen evtl. noch im Funkpuffer – nicht sofort trennen
            sleep(Mxw01Protocol.FINISH_GRACE_MS)
        }
    }

    private fun checkWidth(bitmap: MonoBitmap) =
        require(bitmap.width == widthPx) { "Bon muss $widthPx px breit sein, ist ${bitmap.width}" }

    private suspend fun prepare(conn: BleConnection) {
        if (!conn.hasCharacteristic(Mxw01Protocol.CONTROL_UUID) || !conn.hasCharacteristic(Mxw01Protocol.DATA_UUID)) {
            throw PrinterException("Not an MKW01 / MXW01 printer")
        }
        if (conn.hasCharacteristic(Mxw01Protocol.NOTIFY_UUID)) {
            runCatching { conn.enableNotifications(Mxw01Protocol.NOTIFY_UUID) }
        }
    }

    private suspend fun send(conn: BleConnection, steps: List<Mxw01Protocol.Step>, onStatus: (PrintStatus) -> Unit) {
        // Bei kleiner MTU (23) passt eine 48-Byte-Zeile nicht in ein Paket → stückeln
        val chunk = conn.maxWriteBytes.coerceIn(20, Mxw01Protocol.BYTES_PER_ROW)
        val total = steps.size
        steps.forEachIndexed { i, step ->
            val uuid = if (step.target == Mxw01Protocol.Target.CONTROL) Mxw01Protocol.CONTROL_UUID else Mxw01Protocol.DATA_UUID
            if (step.target == Mxw01Protocol.Target.DATA && step.bytes.size > chunk) {
                for (from in step.bytes.indices step chunk) {
                    conn.write(uuid, step.bytes.copyOfRange(from, minOf(from + chunk, step.bytes.size)))
                }
            } else {
                conn.write(uuid, step.bytes)
            }
            if (step.delayAfterMs > 0) sleep(step.delayAfterMs)
            if (i % 16 == 0 || i == total - 1) onStatus(PrintStatus.Sending(i + 1, total))
        }
    }

    companion object {
        const val ID = "mxw01"
    }
}

/**
 * Reines BLE-Protokoll des `MKW01`/`MXW01`.
 *
 * Paket: `[0x22, 0x21, cmd, 0x00, lenLo, lenHi, …payload…, crc8(payload), 0xFF]`, CRC8 mit Polynom `0x07`, Init `0x00`.
 * Ablauf ([job]): Schwärzung `0xA2` → Init `0xA1` → Raster-Job `0xA9` → Rasterzeilen an `0xAE03` → Flush `0xAD`.
 */
object Mxw01Protocol {
    const val SERVICE_UUID = "0000ae30-0000-1000-8000-00805f9b34fb"
    const val SERVICE_UUID_FALLBACK = "0000af30-0000-1000-8000-00805f9b34fb"
    val SERVICES = listOf(SERVICE_UUID, SERVICE_UUID_FALLBACK)
    const val CONTROL_UUID = "0000ae01-0000-1000-8000-00805f9b34fb"
    const val NOTIFY_UUID = "0000ae02-0000-1000-8000-00805f9b34fb"
    const val DATA_UUID = "0000ae03-0000-1000-8000-00805f9b34fb"

    const val MAC_PREFIX = "48:0F:57"
    val NAME_PREFIXES = listOf("MXW01", "MKW01")

    const val WIDTH_PX = 384
    const val BYTES_PER_ROW = WIDTH_PX / 8
    /** Kürzere Jobs füllt der Treiber mit Leerzeilen auf. */
    const val MIN_ROWS = 90
    const val MAX_ROWS = 0xFFFF

    const val CMD_INTENSITY = 0xA2
    const val CMD_INIT = 0xA1
    const val CMD_PRINT = 0xA9
    const val CMD_FLUSH = 0xAD

    const val DELAY_INTENSITY_MS = 50L
    const val DELAY_INIT_MS = 50L
    const val DELAY_PRINT_REQUEST_MS = 100L
    /** Pause je Rasterzeile, damit der Puffer des Druckers nicht überläuft. */
    const val DELAY_ROW_MS = 15L
    const val FINISH_GRACE_MS = 1_200L

    /** Payload von `0xA2`: hell `0x30`, normal `0x5D`, dunkel `0x80`. */
    fun densityValue(d: PrintDensity): Int = when (d) {
        PrintDensity.LIGHT -> 0x30
        PrintDensity.NORMAL -> 0x5D
        PrintDensity.DARK -> 0x80
    }

    /** CRC8, Polynom `0x07`, Init `0x00`, ohne Reflexion und ohne Abschluss-XOR. */
    fun crc8(data: ByteArray): Int {
        var crc = 0
        for (b in data) {
            crc = crc xor (b.toInt() and 0xFF)
            repeat(8) {
                crc = if (crc and 0x80 != 0) ((crc shl 1) xor 0x07) and 0xFF else (crc shl 1) and 0xFF
            }
        }
        return crc
    }

    /** Ein gerahmtes Befehlspaket für die Control-Characteristic `0xAE01`. */
    fun packet(cmd: Int, payload: ByteArray): ByteArray {
        require(cmd in 0..0xFF) { "cmd außerhalb eines Bytes: $cmd" }
        require(payload.size <= 0xFFFF) { "Payload zu lang: ${payload.size}" }
        val out = ByteArray(payload.size + 8)
        out[0] = 0x22
        out[1] = 0x21
        out[2] = cmd.toByte()
        out[3] = 0x00
        out[4] = (payload.size and 0xFF).toByte()
        out[5] = ((payload.size shr 8) and 0xFF).toByte()
        payload.copyInto(out, 6)
        out[out.size - 2] = crc8(payload).toByte()
        out[out.size - 1] = 0xFF.toByte()
        return out
    }

    fun intensity(density: PrintDensity): ByteArray = packet(CMD_INTENSITY, byteArrayOf(densityValue(density).toByte()))
    fun init(): ByteArray = packet(CMD_INIT, byteArrayOf(0x00))
    fun printRequest(totalRows: Int): ByteArray {
        require(totalRows in 1..MAX_ROWS) { "Zeilenzahl außerhalb 1..$MAX_ROWS: $totalRows" }
        return packet(
            CMD_PRINT,
            byteArrayOf((totalRows and 0xFF).toByte(), ((totalRows shr 8) and 0xFF).toByte(), 0x30, 0x00)
        )
    }
    fun flush(): ByteArray = packet(CMD_FLUSH, byteArrayOf(0x00))

    /**
     * Eine Pixelzeile (bis 384 Punkte, `true` = schwarz) → 48 Bytes, **LSB zuerst**: der linke Punkt eines
     * 8er-Blocks liegt in Bit 0. Der MKW01 druckt jedes Byte so; MSB-first käme spiegelverkehrt heraus.
     * Fehlende Punkte bleiben weiß.
     */
    fun packRow(dots: BooleanArray): ByteArray {
        require(dots.size <= WIDTH_PX) { "Zeile breiter als $WIDTH_PX px: ${dots.size}" }
        val out = ByteArray(BYTES_PER_ROW)
        for (x in dots.indices) {
            if (dots[x]) {
                val i = x shr 3
                out[i] = (out[i].toInt() or (1 shl (x and 7))).toByte()
            }
        }
        return out
    }

    fun packRaster(bitmap: MonoBitmap): List<ByteArray> = List(bitmap.height) { packRow(bitmap.row(it)) }

    /** Füllt mit weißen Zeilen auf mindestens [minRows] Zeilen auf. */
    fun padRows(rows: List<ByteArray>, minRows: Int = MIN_ROWS): List<ByteArray> =
        if (rows.size >= minRows) rows else rows + List(minRows - rows.size) { ByteArray(BYTES_PER_ROW) }

    /** Ziel eines Schreibvorgangs. */
    enum class Target { CONTROL, DATA }

    /** Ein Schreibschritt des Druckjobs mit anschließender Pause. */
    class Step(val target: Target, val bytes: ByteArray, val delayAfterMs: Long)

    /** Komplette Druck-Sequenz für [bitmap] in der gewählten [density]. */
    fun job(bitmap: MonoBitmap, density: PrintDensity): List<Step> =
        setup(density) + raster(padRows(packRaster(bitmap)))

    private fun setup(density: PrintDensity): List<Step> = listOf(
        Step(Target.CONTROL, intensity(density), DELAY_INTENSITY_MS),
        Step(Target.CONTROL, init(), DELAY_INIT_MS),
    )

    /** Raster-Job `A9` → Zeilen an `AE03` → Flush `AD`. */
    private fun raster(rows: List<ByteArray>): List<Step> {
        require(rows.size <= MAX_ROWS) { "Bon zu lang: ${rows.size} Zeilen" }
        return buildList {
            add(Step(Target.CONTROL, printRequest(rows.size), DELAY_PRINT_REQUEST_MS))
            rows.forEach { add(Step(Target.DATA, it, DELAY_ROW_MS)) }
            add(Step(Target.CONTROL, flush(), 0L))
        }
    }

    /** Gerät ist ein MKW01/MXW01: Service `AE30`/`AF30`, Name `MXW01…`/`MKW01…` oder MAC `48:0F:57:…`. */
    fun matches(name: String?, address: String?, serviceUuids: Collection<String>): Boolean {
        val n = name?.trim()?.uppercase().orEmpty()
        return serviceUuids.any { u -> SERVICES.any { it.equals(u, true) } } ||
            NAME_PREFIXES.any { n.startsWith(it) } ||
            address?.uppercase()?.startsWith(MAC_PREFIX) == true
    }
}
