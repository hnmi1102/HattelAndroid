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
