package de.ahgh.dentaku.printer

import android.content.Context
import de.ahgh.dentaku.engine.TapeLine
import de.ahgh.dentaku.settings.KeyValueStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDateTime

/**
 * Android-Zustand des Bon-Druckers (lebt im ViewModel, übersteht also Drehungen): gespeicherter Drucker,
 * Scan-Ergebnisse, laufender Druck und kurze Statusmeldung.
 */
class PrinterController(context: Context, store: KeyValueStore, private val scope: CoroutineScope) {
    private val app = context.applicationContext
    private val prefs = PrinterPrefs(store)
    val registry = PrinterDriverRegistry.create(AndroidBleTransport(app))
    private val scanner = PrinterScanner(app, registry)

    private val _config = MutableStateFlow(prefs.load().let { it.copy(driver = registry.normalizeProfile(it.driver)) })
    val config: StateFlow<PrinterConfig> = _config.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _status = MutableStateFlow<String?>(null)
    val status: StateFlow<String?> = _status.asStateFlow()

    private val _found = MutableStateFlow<List<FoundPrinter>>(emptyList())
    val found: StateFlow<List<FoundPrinter>> = _found.asStateFlow()

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    private var scanJob: Job? = null
    private var statusJob: Job? = null

    // ---------------- Scan ----------------

    fun startScan() {
        scanJob?.cancel()
        _found.value = emptyList()
        _scanning.value = true
        scanJob = scope.launch {
            var failed = false
            withTimeoutOrNull(SCAN_MS) {
                scanner.scan(_config.value.driver)
                    .catch { failed = true; showStatus(it.message ?: "Scan failed") }
                    .collect { p ->
                        _found.value = (_found.value.filterNot { it.address == p.address } + p).sortedByDescending { it.rssi }
                    }
            }
            _scanning.value = false
            if (!failed && _found.value.isEmpty()) showStatus("No printer found – is it switched on?")
        }
    }

    fun stopScan() {
        scanJob?.cancel()
        scanJob = null
        _scanning.value = false
    }

    fun select(p: FoundPrinter) {
        stopScan()
        update { it.copy(address = p.address, name = p.name ?: p.driverName) }
        showStatus("Printer saved")
    }

    fun forget() {
        update { it.copy(address = null, name = null) }
    }

    fun setDensity(d: PrintDensity) = update { it.copy(density = d) }

    fun setDriver(profile: String) {
        update { it.copy(driver = registry.normalizeProfile(profile)) }
        // Die Trefferliste hängt vom Profil ab
        if (_scanning.value) startScan()
    }

    /** Treiber, mit dem der gespeicherte Drucker angesprochen wird. */
    fun activeDriver(c: PrinterConfig = _config.value): ThermalPrinterDriver = registry.resolve(c.driver, c.name, c.address)

    private fun update(f: (PrinterConfig) -> PrinterConfig) {
        val c = f(_config.value)
        _config.value = c
        prefs.save(c)
    }

    // ---------------- Drucken ----------------

    fun printTape(tape: List<TapeLine>) {
        if (tape.none { !it.isFeed }) {
            showStatus("Tape is empty")
            return
        }
        print { ReceiptRenderer.render(tape, LocalDateTime.now()) }
    }

    fun printTest() = print { ReceiptRenderer.renderTest(_config.value.density, LocalDateTime.now()) }

    private fun print(render: () -> MonoBitmap) {
        val c = _config.value
        val address = c.address ?: return showStatus("No printer selected")
        if (_busy.value) return
        stopScan()
        _busy.value = true
        statusJob?.cancel()
        _status.value = "Printing…"
        scope.launch {
            try {
                val driver = activeDriver(c)
                val bitmap = withContext(Dispatchers.Default) { render() }
                driver.printBitmap(address, bitmap, c.density) { s ->
                    _status.value = when (s) {
                        PrintStatus.Connecting -> "Connecting…"
                        is PrintStatus.Sending -> "Printing… ${s.percent} %"
                        PrintStatus.Finishing -> "Printing… 100 %"
                    }
                }
                showStatus("Printed")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showStatus(e.message ?: "Printing failed")
            } finally {
                _busy.value = false
            }
        }
    }

    private fun showStatus(text: String) {
        statusJob?.cancel()
        _status.value = text
        statusJob = scope.launch {
            delay(STATUS_MS)
            _status.value = null
        }
    }

    fun release() = stopScan()

    companion object {
        const val SCAN_MS = 12_000L
        const val STATUS_MS = 3_000L
    }
}
