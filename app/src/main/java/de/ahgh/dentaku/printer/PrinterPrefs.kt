package de.ahgh.dentaku.printer

import de.ahgh.dentaku.settings.KeyValueStore

/**
 * Gespeicherter Bon-Drucker: MAC-Adresse (z. B. `48:0F:57:…`), Anzeigename, Schwärzung, Treiber-Profil
 * ([PrinterDriverRegistry.AUTO] oder eine Treiber-ID).
 */
data class PrinterConfig(
    val address: String? = null,
    val name: String? = null,
    val density: PrintDensity = PrintDensity.NORMAL,
    val driver: String = PrinterDriverRegistry.AUTO,
) {
    val hasPrinter: Boolean get() = address != null
}

/** Liest/schreibt [PrinterConfig] dauerhaft (Android: SharedPreferences). */
class PrinterPrefs(private val store: KeyValueStore) {
    fun load(): PrinterConfig = PrinterConfig(
        address = store.getString(K_ADDRESS)?.takeIf { MAC.matches(it) },
        name = store.getString(K_NAME),
        density = store.getString(K_DENSITY)?.let { runCatching { PrintDensity.valueOf(it) }.getOrNull() } ?: PrintDensity.NORMAL,
        driver = store.getString(K_DRIVER)?.takeIf { it.isNotBlank() } ?: PrinterDriverRegistry.AUTO,
    )

    fun save(c: PrinterConfig) {
        store.putString(K_ADDRESS, c.address)
        store.putString(K_NAME, c.name)
        store.putString(K_DENSITY, c.density.name)
        store.putString(K_DRIVER, c.driver)
    }

    companion object {
        const val K_ADDRESS = "printer_address"
        const val K_NAME = "printer_name"
        const val K_DENSITY = "printer_density"
        const val K_DRIVER = "printer_driver"
        private val MAC = Regex("([0-9A-F]{2}:){5}[0-9A-F]{2}")
    }
}
