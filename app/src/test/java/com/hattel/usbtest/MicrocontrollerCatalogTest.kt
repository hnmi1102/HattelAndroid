package com.hattel.usbtest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MicrocontrollerCatalogTest {
    @Test
    fun recognizesKnownMega328pSignature() {
        val result = MicrocontrollerCatalog.findBySignature(
            byteArrayOf(0x1E, 0x95.toByte(), 0x0F)
        )
        assertEquals("ATmega328P", result?.model)
        assertEquals(32 * 1024, result?.flashBytes)
    }

    @Test
    fun recognizesAdditionalMega48To328Variants() {
        assertEquals("ATmega48A", MicrocontrollerCatalog.findBySignature(byteArrayOf(0x1E, 0x92.toByte(), 0x05))?.model)
        assertEquals("ATmega88PA", MicrocontrollerCatalog.findBySignature(byteArrayOf(0x1E, 0x93.toByte(), 0x0F))?.model)
        assertEquals("ATmega168PA", MicrocontrollerCatalog.findBySignature(byteArrayOf(0x1E, 0x94.toByte(), 0x0B))?.model)
        assertEquals("ATmega328", MicrocontrollerCatalog.findBySignature(byteArrayOf(0x1E, 0x95.toByte(), 0x14))?.model)
    }

    @Test
    fun catalogProvidesVerifiedMemoryGeometryForMega48To328() {
        val mega48 = MicrocontrollerCatalog.findBySignature(byteArrayOf(0x1E, 0x92.toByte(), 0x05))
        assertEquals(256, mega48?.eepromBytes)
        assertEquals(512, mega48?.sramBytes)
        assertEquals(64, mega48?.flashPageBytes)
        assertEquals(4, mega48?.eepromPageBytes)

        val mega328 = MicrocontrollerCatalog.findBySignature(byteArrayOf(0x1E, 0x95.toByte(), 0x0F))
        assertEquals(1024, mega328?.eepromBytes)
        assertEquals(2048, mega328?.sramBytes)
        assertEquals(128, mega328?.flashPageBytes)
    }

    @Test
    fun rejectsUnknownOrWrongLengthSignature() {
        assertNull(MicrocontrollerCatalog.findBySignature(byteArrayOf(1, 2, 3)))
        assertNull(MicrocontrollerCatalog.findBySignature(byteArrayOf(0x1E, 0x95.toByte())))
    }

    @Test
    fun listsMainHattelFamilies() {
        assertEquals(
            listOf("AVR کلاسیک", "AVR کوچک", "AVR XMEGA", "8051 سریال"),
            MicrocontrollerCatalog.targets.map { it.family }
        )
    }
}
