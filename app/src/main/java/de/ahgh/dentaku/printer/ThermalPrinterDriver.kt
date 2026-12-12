package de.ahgh.dentaku.printer

/** Schwärzung des Thermodrucks, geräteneutral. Jeder Treiber bildet sie auf seine eigenen Werte ab. */
enum class PrintDensity(val label: String) {
    LIGHT("Light"),
    NORMAL("Normal"),
    DARK("Dark"),
}

/** Fortschritt eines Druckauftrags (für die kurze Statusanzeige). */
sealed interface PrintStatus {
    data object Connecting : PrintStatus
    data class Sending(val done: Int, val total: Int) : PrintStatus {
        val percent: Int get() = if (total <= 0) 100 else done * 100 / total
    }
    data object Finishing : PrintStatus
}

class PrinterException(message: String) : Exception(message)

/**
 * Treiber für einen günstigen BLE-Mini-Thermodrucker. Ein Treiber kennt nur sein Protokoll; das Funken erledigt
 * ein [BleTransport] (Android: `AndroidBleTransport`), der Bon kommt fertig gerastert als [MonoBitmap].
 *
 * Neue Drucker: Klasse implementieren und in [PrinterDriverRegistry.create] eintragen –
 * Oberfläche, Scanner und Bon-Renderer bleiben unverändert.
 */
interface ThermalPrinterDriver {
    /** Stabile Kennung, wird in den Einstellungen gespeichert (`printer_driver`). */
    val id: String

    /** Name im Drucker-Dialog. */
    val displayName: String

    /** Druckbreite in Punkten; der Bon muss genau so breit sein. */
    val widthPx: Int

    /** Gehört ein Scan-Treffer bzw. gespeichertes Gerät zu diesem Treiber? */
    fun matchesDevice(name: String?, serviceUuids: Collection<String>, address: String? = null): Boolean

    /** Druckt [bitmap] (1 Bit, `true` = schwarz, [widthPx] breit) auf dem Gerät [deviceAddress]. */
    suspend fun printBitmap(
        deviceAddress: String,
        bitmap: MonoBitmap,
        darkness: PrintDensity,
        onStatus: (PrintStatus) -> Unit = {},
    )
}

/**
 * Alle bekannten Treiber. Das Profil [AUTO] wählt den Treiber über [ThermalPrinterDriver.matchesDevice],
 * ein festes Profil (Treiber-[ThermalPrinterDriver.id]) erzwingt ihn auch für unbekannte Geräte.
 */
class PrinterDriverRegistry(val drivers: List<ThermalPrinterDriver>) {

    init {
        require(drivers.isNotEmpty()) { "Mindestens ein Treiber nötig" }
        require(drivers.none { it.id == AUTO }) { "Treiber-ID '$AUTO' ist reserviert" }
        val dup = drivers.groupBy { it.id }.filterValues { it.size > 1 }.keys
        require(dup.isEmpty()) { "Doppelte Treiber-IDs: $dup" }
    }

    /** Auswahl im Dialog: zuerst Auto, dann jeder Treiber. */
    val profiles: List<Profile> = listOf(Profile(AUTO, "Auto")) + drivers.map { Profile(it.id, it.displayName) }

    fun byId(id: String?): ThermalPrinterDriver? = drivers.firstOrNull { it.id == id }

    /** Unbekannte oder veraltete Profile fallen auf [AUTO] zurück. */
    fun normalizeProfile(id: String?): String = if (byId(id) != null) id!! else AUTO

    /** Erster Treiber, der das Gerät erkennt – oder `null`. */
    fun detect(name: String?, serviceUuids: Collection<String>, address: String? = null): ThermalPrinterDriver? =
        drivers.firstOrNull { it.matchesDevice(name, serviceUuids, address) }

    /** Soll ein Scan-Treffer im Dialog erscheinen? Bei festem Profil nur Geräte dieses Treibers. */
    fun isCandidate(profile: String, name: String?, serviceUuids: Collection<String>, address: String?): Boolean =
        byId(profile)?.matchesDevice(name, serviceUuids, address) ?: (detect(name, serviceUuids, address) != null)

    /**
     * Treiber für den Druck: festes Profil gewinnt; bei [AUTO] die Erkennung über Name/Adresse,
     * notfalls der erste (Standard-)Treiber.
     */
    fun resolve(profile: String, name: String?, address: String?): ThermalPrinterDriver =
        byId(profile) ?: detect(name, emptyList(), address) ?: drivers.first()

    data class Profile(val id: String, val label: String)

    companion object {
        const val AUTO = "auto"

        /** Die eingebauten Treiber. Hier neue Drucker eintragen. */
        fun create(transport: BleTransport): PrinterDriverRegistry = PrinterDriverRegistry(
            listOf(
                Mxw01Driver(transport),
            )
        )
    }
}

/**
 * Plattformneutrale BLE-Verbindung, damit Treiber reiner Kotlin-Code bleiben (und mit einem Fake testbar sind).
 * Android: `AndroidBleTransport`.
 */
interface BleTransport {
    /**
     * Verbindet mit [address] und sucht die Dienste (bevorzugt [preferredServices]). Die Verbindung bleibt offen,
     * bis [BleLink.close] aufgerufen wird.
     */
    suspend fun open(address: String, preferredServices: List<String>): BleLink

    /** Wie [open], führt [block] aus und trennt danach immer (ein Druckauftrag). */
    suspend fun <T> connect(address: String, preferredServices: List<String>, block: suspend (BleConnection) -> T): T {
        val link = open(address, preferredServices)
        try {
            return block(link)
        } finally {
            link.close()
        }
    }
}

/** Offene Verbindung, die der Aufrufer selbst schließt. */
interface BleLink : BleConnection {
    /** Trennt; mehrfacher Aufruf ist unschädlich. */
    suspend fun close()
}

interface BleConnection {
    /** Nutzbare Bytes pro Schreibvorgang (MTU − 3). */
    val maxWriteBytes: Int

    fun hasCharacteristic(uuid: String): Boolean

    /** Schreibt [bytes] an die Characteristic [uuid] (ohne Stückelung). */
    suspend fun write(uuid: String, bytes: ByteArray)

    /** Schaltet Benachrichtigungen ein; Fehler sind für einfache Drucker unkritisch. */
    suspend fun enableNotifications(uuid: String)
}
