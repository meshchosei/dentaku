package de.ahgh.dentaku.printer

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Mxw01ProtocolTest {

    private fun bytes(vararg v: Int) = ByteArray(v.size) { v[it].toByte() }

    // ---------------- CRC8 (Polynom 0x07, Init 0x00) ----------------

    @Test fun crc8StandardCheckValue() {
        // Prüfwert von CRC-8/SMBUS für "123456789"
        assertEquals(0xF4, Mxw01Protocol.crc8("123456789".toByteArray()))
    }

    @Test fun crc8SingleBytes() {
        assertEquals(0x00, Mxw01Protocol.crc8(bytes(0x00)))
        assertEquals(0x07, Mxw01Protocol.crc8(bytes(0x01)))
        assertEquals(0x94, Mxw01Protocol.crc8(bytes(0x5D)))
        assertEquals(0x90, Mxw01Protocol.crc8(bytes(0x30)))
        assertEquals(0x89, Mxw01Protocol.crc8(bytes(0x80)))
        assertEquals(0x00, Mxw01Protocol.crc8(ByteArray(0)))
    }

    // ---------------- Pakete 0x22 0x21 ----------------

    @Test fun intensityPacketsForAllDensities() {
        assertArrayEquals(bytes(0x22, 0x21, 0xA2, 0x00, 0x01, 0x00, 0x5D, 0x94, 0xFF), Mxw01Protocol.intensity(PrintDensity.NORMAL))
        assertArrayEquals(bytes(0x22, 0x21, 0xA2, 0x00, 0x01, 0x00, 0x30, 0x90, 0xFF), Mxw01Protocol.intensity(PrintDensity.LIGHT))
        assertArrayEquals(bytes(0x22, 0x21, 0xA2, 0x00, 0x01, 0x00, 0x80, 0x89, 0xFF), Mxw01Protocol.intensity(PrintDensity.DARK))
    }

    @Test fun initPacket() {
        assertArrayEquals(bytes(0x22, 0x21, 0xA1, 0x00, 0x01, 0x00, 0x00, 0x00, 0xFF), Mxw01Protocol.init())
    }

    @Test fun printRequestPacketLittleEndianRows() {
        assertArrayEquals(
            bytes(0x22, 0x21, 0xA9, 0x00, 0x04, 0x00, 0x5A, 0x00, 0x30, 0x00, 0x99, 0xFF),
            Mxw01Protocol.printRequest(90)
        )
        // 300 = 0x012C → lo 0x2C, hi 0x01
        assertArrayEquals(
            bytes(0x22, 0x21, 0xA9, 0x00, 0x04, 0x00, 0x2C, 0x01, 0x30, 0x00, 0xB4, 0xFF),
            Mxw01Protocol.printRequest(300)
        )
    }

    @Test fun flushPacket() {
        assertArrayEquals(bytes(0x22, 0x21, 0xAD, 0x00, 0x01, 0x00, 0x00, 0x00, 0xFF), Mxw01Protocol.flush())
    }

    @Test fun packetLengthFieldAndCrcCoverPayloadOnly() {
        val payload = ByteArray(300) { it.toByte() }
        val p = Mxw01Protocol.packet(0x42, payload)
        assertEquals(308, p.size)
        assertEquals(0x2C, p[4].toInt() and 0xFF)
        assertEquals(0x01, p[5].toInt() and 0xFF)
        assertEquals(Mxw01Protocol.crc8(payload), p[306].toInt() and 0xFF)
        assertEquals(0xFF, p[307].toInt() and 0xFF)
    }

    // ---------------- Bitpacking (48 Bytes, LSB zuerst) ----------------

    @Test fun packRowLsbFirst() {
        val dots = BooleanArray(384)
        dots[0] = true      // Byte 0, Bit 0
        dots[1] = true      // Byte 0, Bit 1
        dots[9] = true      // Byte 1, Bit 1
        dots[15] = true     // Byte 1, Bit 7
        dots[383] = true    // Byte 47, Bit 7
        val row = Mxw01Protocol.packRow(dots)
        assertEquals(48, row.size)
        assertEquals(0x03, row[0].toInt() and 0xFF)
        assertEquals(0x82, row[1].toInt() and 0xFF)
        assertEquals(0x80, row[47].toInt() and 0xFF)
        assertEquals(3, row.count { it.toInt() != 0 })
    }

    @Test fun packRowSingleDotPerBitPosition() {
        for (bit in 0..7) {
            val dots = BooleanArray(384).also { it[bit] = true }
            assertEquals(1 shl bit, Mxw01Protocol.packRow(dots)[0].toInt() and 0xFF)
        }
    }

    @Test fun packRowAllBlackAndShortRows() {
        assertTrue(Mxw01Protocol.packRow(BooleanArray(384) { true }).all { it == 0xFF.toByte() })
        // Kürzere Zeilen werden rechts weiß aufgefüllt
        val short = Mxw01Protocol.packRow(BooleanArray(10) { true })
        assertEquals(48, short.size)
        assertEquals(0xFF, short[0].toInt() and 0xFF)
        assertEquals(0x03, short[1].toInt() and 0xFF)
        assertEquals(0, short[2].toInt())
    }

    @Test(expected = IllegalArgumentException::class)
    fun packRowRejectsTooWide() {
        Mxw01Protocol.packRow(BooleanArray(385))
    }

    // ---------------- Mindestens 90 Zeilen ----------------

    @Test fun padRowsToMinimum90() {
        val rows = List(10) { ByteArray(48) { 0x55 } }
        val padded = Mxw01Protocol.padRows(rows)
        assertEquals(90, padded.size)
        assertTrue(padded.take(10).all { r -> r.all { it == 0x55.toByte() } })
        assertTrue(padded.drop(10).all { r -> r.size == 48 && r.all { it.toInt() == 0 } })
        assertEquals(0, Mxw01Protocol.padRows(emptyList()).count { r -> r.any { it.toInt() != 0 } })
        assertEquals(90, Mxw01Protocol.padRows(emptyList()).size)
    }

    @Test fun padRowsKeepsLongerJobs() {
        val rows = List(200) { ByteArray(48) }
        assertEquals(200, Mxw01Protocol.padRows(rows).size)
    }

    // ---------------- Druck-Sequenz ----------------

    @Test fun jobSequenceShortImageIsPaddedTo90() {
        val bmp = MonoBitmap(384).apply { fillRect(0, 0, 8, 1); feed(19) }   // 20 Zeilen
        val steps = Mxw01Protocol.job(bmp, PrintDensity.DARK)
        assertEquals(3 + 90 + 1, steps.size)

        assertEquals(Mxw01Protocol.Target.CONTROL, steps[0].target)
        assertArrayEquals(Mxw01Protocol.intensity(PrintDensity.DARK), steps[0].bytes)
        assertEquals(50L, steps[0].delayAfterMs)

        assertArrayEquals(Mxw01Protocol.init(), steps[1].bytes)
        assertEquals(50L, steps[1].delayAfterMs)

        assertArrayEquals(Mxw01Protocol.printRequest(90), steps[2].bytes)
        assertEquals(100L, steps[2].delayAfterMs)

        val rows = steps.subList(3, 93)
        assertTrue(rows.all { it.target == Mxw01Protocol.Target.DATA && it.bytes.size == 48 && it.delayAfterMs == 15L })
        assertEquals(0xFF, rows[0].bytes[0].toInt() and 0xFF)

        assertEquals(Mxw01Protocol.Target.CONTROL, steps.last().target)
        assertArrayEquals(Mxw01Protocol.flush(), steps.last().bytes)
    }

    @Test fun jobUsesRealRowCountAbove90() {
        val bmp = MonoBitmap(384).apply { feed(250) }
        val steps = Mxw01Protocol.job(bmp, PrintDensity.NORMAL)
        assertArrayEquals(Mxw01Protocol.printRequest(250), steps[2].bytes)
        assertEquals(250, steps.count { it.target == Mxw01Protocol.Target.DATA })
    }

    // ---------------- Geräteerkennung ----------------

    @Test fun printerCandidates() {
        assertTrue(Mxw01Protocol.matches("MXW01", "AA:BB:CC:DD:EE:FF", emptyList()))
        assertTrue(Mxw01Protocol.matches("mkw01-1234", null, emptyList()))
        assertTrue(Mxw01Protocol.matches(null, "48:0f:57:12:34:56", emptyList()))
        assertTrue(Mxw01Protocol.matches(null, "AA:BB:CC:DD:EE:FF", listOf(Mxw01Protocol.SERVICE_UUID)))
        assertTrue(Mxw01Protocol.matches(null, null, listOf(Mxw01Protocol.SERVICE_UUID_FALLBACK.uppercase())))
        assertFalse(Mxw01Protocol.matches("Headphones", "AA:BB:CC:DD:EE:FF", listOf("0000180f-0000-1000-8000-00805f9b34fb")))
    }
}
