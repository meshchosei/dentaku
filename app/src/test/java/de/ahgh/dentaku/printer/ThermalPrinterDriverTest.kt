package de.ahgh.dentaku.printer

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ThermalPrinterDriverTest {


    /** Minimaler zweiter Treiber, um die Registry unabhängig vom MXW01 zu prüfen. */
    private class DummyDriver(override val id: String, private val prefix: String) : ThermalPrinterDriver {
        override val displayName = "Dummy $prefix"
        override val widthPx = 384
        override fun matchesDevice(name: String?, serviceUuids: Collection<String>, address: String?) =
            name?.startsWith(prefix) == true
        override suspend fun printBitmap(deviceAddress: String, bitmap: MonoBitmap, darkness: PrintDensity, onStatus: (PrintStatus) -> Unit) = Unit
    }

    private val addr = "48:0F:57:AA:BB:CC"

    // ---------------- Registry ----------------

    @Test fun defaultRegistryHasMxw01AndAutoProfile() {
        val reg = PrinterDriverRegistry.create(FakeTransport())
        assertEquals(listOf(Mxw01Driver.ID), reg.drivers.map { it.id })
        assertEquals(listOf(PrinterDriverRegistry.AUTO, Mxw01Driver.ID), reg.profiles.map { it.id })
        assertEquals("Auto", reg.profiles.first().label)
        assertEquals("MKW01 · MXW01", reg.profiles[1].label)
    }

    @Test fun autoDetectsByNameServiceOrMac() {
        val reg = PrinterDriverRegistry.create(FakeTransport())
        assertEquals(Mxw01Driver.ID, reg.detect("MXW01", emptyList())?.id)
        assertEquals(Mxw01Driver.ID, reg.detect(null, listOf(Mxw01Protocol.SERVICE_UUID))?.id)
        assertEquals(Mxw01Driver.ID, reg.detect(null, emptyList(), "48:0f:57:00:00:01")?.id)
        assertNull(reg.detect("Speaker", emptyList(), "AA:BB:CC:DD:EE:FF"))
        assertTrue(reg.isCandidate(PrinterDriverRegistry.AUTO, "MKW01", emptyList(), null))
        assertFalse(reg.isCandidate(PrinterDriverRegistry.AUTO, "Speaker", emptyList(), "AA:BB:CC:DD:EE:FF"))
    }

    @Test fun registryPicksMatchingDriverAmongSeveral() {
        val a = DummyDriver("a", "ALPHA")
        val b = DummyDriver("b", "BETA")
        val reg = PrinterDriverRegistry(listOf(a, b))
        assertSame(b, reg.detect("BETA-7", emptyList()))
        assertSame(b, reg.resolve(PrinterDriverRegistry.AUTO, "BETA-7", null))
        // festes Profil erzwingt den Treiber auch für fremde Namen
        assertSame(a, reg.resolve("a", "BETA-7", null))
        // unbekanntes Gerät bei Auto → erster (Standard-)Treiber
        assertSame(a, reg.resolve(PrinterDriverRegistry.AUTO, "???", null))
        // Scan mit festem Profil zeigt nur dessen Geräte
        assertTrue(reg.isCandidate("b", "BETA", emptyList(), null))
        assertFalse(reg.isCandidate("b", "ALPHA", emptyList(), null))
        assertTrue(reg.isCandidate(PrinterDriverRegistry.AUTO, "ALPHA", emptyList(), null))
    }

    @Test fun unknownProfilesFallBackToAuto() {
        val reg = PrinterDriverRegistry.create(FakeTransport())
        assertEquals(PrinterDriverRegistry.AUTO, reg.normalizeProfile("gibtsnicht"))
        assertEquals(PrinterDriverRegistry.AUTO, reg.normalizeProfile(null))
        assertEquals(Mxw01Driver.ID, reg.normalizeProfile(Mxw01Driver.ID))
    }

    @Test fun registryRejectsDuplicateOrReservedIds() {
        for (drivers in listOf(emptyList(), listOf(DummyDriver("x", "X"), DummyDriver("x", "Y")), listOf(DummyDriver("auto", "A")))) {
            try {
                PrinterDriverRegistry(drivers)
                fail("erwartet: IllegalArgumentException für ${drivers.map { it.id }}")
            } catch (_: IllegalArgumentException) {
            }
        }
    }

    // ---------------- MXW01-Treiber über die Schnittstelle ----------------

    @Test fun mxw01DriverSendsExactSequenceWithDelays() = runBlocking {
        val t = FakeTransport()
        val sleeps = mutableListOf<Long>()
        val driver: ThermalPrinterDriver = Mxw01Driver(t) { sleeps += it }
        val statuses = mutableListOf<PrintStatus>()
        val bmp = MonoBitmap(384).apply { fillRect(0, 0, 1, 1); feed(9) }   // 10 Zeilen → 90

        driver.printBitmap(addr, bmp, PrintDensity.LIGHT) { statuses += it }

        assertEquals(addr, t.address)
        assertEquals(Mxw01Protocol.SERVICES, t.services)
        assertTrue(t.closed)
        assertEquals(listOf(Mxw01Protocol.NOTIFY_UUID), t.notified)

        assertEquals(3 + 90 + 1, t.writes.size)
        assertEquals(Mxw01Protocol.CONTROL_UUID, t.writes[0].first)
        assertArrayEquals(Mxw01Protocol.intensity(PrintDensity.LIGHT), t.writes[0].second)
        assertEquals(0x30, t.writes[0].second[6].toInt() and 0xFF)
        assertArrayEquals(Mxw01Protocol.init(), t.writes[1].second)
        assertArrayEquals(Mxw01Protocol.printRequest(90), t.writes[2].second)
        val rows = t.writes.subList(3, 93)
        assertTrue(rows.all { it.first == Mxw01Protocol.DATA_UUID && it.second.size == 48 })
        assertEquals(0x01, rows[0].second[0].toInt() and 0xFF)   // linker Punkt = Bit 0 (LSB zuerst)
        assertEquals(Mxw01Protocol.CONTROL_UUID, t.writes.last().first)
        assertArrayEquals(Mxw01Protocol.flush(), t.writes.last().second)

        assertEquals(listOf(50L, 50L, 100L) + List(90) { 15L } + Mxw01Protocol.FINISH_GRACE_MS, sleeps)

        assertEquals(PrintStatus.Connecting, statuses.first())
        assertEquals(PrintStatus.Finishing, statuses.last())
        assertEquals(PrintStatus.Sending(94, 94), statuses[statuses.size - 2])
    }

    @Test fun mxw01DriverChunksRowsOnSmallMtu() = runBlocking {
        val t = FakeTransport(maxWrite = 20)
        Mxw01Driver(t) {}.printBitmap(addr, MonoBitmap(384).apply { feed(1) }, PrintDensity.NORMAL)
        val data = t.writes.filter { it.first == Mxw01Protocol.DATA_UUID }
        // 90 Zeilen à 48 Bytes → je 20 + 20 + 8
        assertEquals(270, data.size)
        assertEquals(listOf(20, 20, 8), data.take(3).map { it.second.size })
        // Steuerpakete (9 bzw. 12 Bytes) bleiben ganz
        assertEquals(4, t.writes.count { it.first == Mxw01Protocol.CONTROL_UUID })
    }

    @Test fun mxw01DriverRejectsWrongDevice() = runBlocking {
        val t = FakeTransport(characteristics = setOf(Mxw01Protocol.CONTROL_UUID))
        try {
            Mxw01Driver(t) {}.printBitmap(addr, MonoBitmap(384), PrintDensity.NORMAL)
            fail("erwartet: PrinterException")
        } catch (_: PrinterException) {
        }
        assertTrue(t.writes.isEmpty())
        assertTrue(t.closed)
    }

    @Test(expected = IllegalArgumentException::class)
    fun mxw01DriverRejectsWrongWidth() = runBlocking {
        Mxw01Driver(FakeTransport()) {}.printBitmap(addr, MonoBitmap(576), PrintDensity.NORMAL)
    }

    @Test fun densityMapping() {
        assertEquals(0x30, Mxw01Protocol.densityValue(PrintDensity.LIGHT))
        assertEquals(0x5D, Mxw01Protocol.densityValue(PrintDensity.NORMAL))
        assertEquals(0x80, Mxw01Protocol.densityValue(PrintDensity.DARK))
    }
}
